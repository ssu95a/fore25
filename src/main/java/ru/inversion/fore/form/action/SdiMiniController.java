package ru.inversion.fore.form.action;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Opt-in FX-thread bindings for one adapter action map. Supply the actual row
 * or tree item, never its ordinal. The form owns validation, confirmation,
 * persistence and disposal. Close before releasing the adapter.
 */
public final class SdiMiniController<R> implements AutoCloseable {
    private final ActionMap actions;
    private final Supplier<R> current;
    private final Map<Comparable<?>, ForeAction> installed = new LinkedHashMap<>();
    private boolean busy;
    private boolean closed;

    public SdiMiniController(ActionMap actions, Supplier<R> current) {
        this.actions = Objects.requireNonNull(actions);
        this.current = Objects.requireNonNull(current);
    }

    /** The guard is synchronous. Pending validation must return false. */
    public ForeAction bind(StandardAction key, BooleanSupplier guard, Consumer<R> operation) {
        return install(key, null, key != StandardAction.CREATE && key != StandardAction.REFRESH, guard, operation);
    }

    /** Use the form's existing save/cancel keys, labels and policies. */
    public ForeAction bind(String key, String label, boolean requiresRow,
                           BooleanSupplier guard, Consumer<R> operation) {
        return install(key, Objects.requireNonNull(label), requiresRow, guard, operation);
    }

    private ForeAction install(Comparable<?> key, String label, boolean requiresRow,
                               BooleanSupplier guard, Consumer<R> operation) {
        checkThread();
        Objects.requireNonNull(key);
        Objects.requireNonNull(guard);
        Objects.requireNonNull(operation);
        if (closed || actions.getLocal(key) != null || installed.containsKey(key))
            throw new IllegalStateException("Unavailable action slot " + key);
        Consumer<ActionEvent> handler = event -> {
            checkThread();
            if (busy || closed) return;
            busy = true;
            try {
                ForeAction action = installed.get(key);
                if (action == null || actions.getLocal(key) != action) return;
                R row = current.get();
                if ((requiresRow && row == null) || closed || !guard.getAsBoolean()) return;
                if (closed || current.get() != row) return;
                if (closed || actions.getLocal(key) != action || action.isDisabled()) return;
                var permission = action.permission();
                if (permission == ForeAction.Permission.UNRESTRICTED || permission == ForeAction.Permission.ALLOWED)
                    operation.accept(row);
            } finally {
                busy = false;
            }
        };
        ForeAction action = key instanceof StandardAction type
                ? ForeActions.create(type, handler) : ForeActions.custom(label, handler);
        actions.put(key, action);
        installed.put(key, action);
        return action;
    }

    private static void checkThread() {
        if (!Platform.isFxApplicationThread()) throw new IllegalStateException("FX thread required");
    }

    @Override public void close() {
        checkThread();
        if (closed) return;
        closed = true;
        installed.forEach((key, action) -> {
            action.setHandler(event -> {});
            if (actions.getLocal(key) == action) actions.remove(key);
        });
        installed.clear();
    }
}
