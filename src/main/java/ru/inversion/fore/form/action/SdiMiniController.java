package ru.inversion.fore.form.action;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import ru.inversion.dataset.IDataSetNavigationListener;
import ru.inversion.dataset.fx.DSFXAdapter;
import ru.inversion.fx.form.controls.treetableex.TSFXAdapter;
import ru.inversion.tds.ITreeDataSetItem;
import ru.inversion.tds.ITreeDataSetNavigationListener;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;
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
    private final Predicate<BooleanSupplier> validate;
    private boolean busy;
    private boolean closed;

    /** A plain supplier only detects final identity changes. Prefer the adapter factories for navigation guards. */
    public SdiMiniController(ActionMap actions, Supplier<R> current) {
        this(actions, current, BooleanSupplier::getAsBoolean);
    }

    private SdiMiniController(ActionMap actions, Supplier<R> current, Predicate<BooleanSupplier> validate) {
        this.validate = validate;
        this.actions = Objects.requireNonNull(actions);
        this.current = Objects.requireNonNull(current);
    }

    /** Observe navigation only during validation, including a return to the original row. */
    public static <T> SdiMiniController<T> forTable(DSFXAdapter<T> adapter) {
        checkThread();
        var source = Objects.requireNonNull(adapter.getDataSet());
        return new SdiMiniController<>(adapter.getActionMap(), source::getCurrentRow, guard -> {
            AtomicBoolean moved = new AtomicBoolean();
            IDataSetNavigationListener<T> listener = event -> moved.set(true);
            try {
                source.addNavigationListener(listener);
                return adapter.getDataSet() == source && guard.getAsBoolean()
                        && !moved.get() && adapter.getDataSet() == source;
            } finally {
                source.removeNavigationListener(listener);
            }
        });
    }

    public static <T> SdiMiniController<ITreeDataSetItem<T>> forTree(TSFXAdapter<T> adapter) {
        checkThread();
        var source = Objects.requireNonNull(adapter.getTreeDataSet());
        return new SdiMiniController<>(adapter.getActionMap(), source::getCurrentItem, guard -> {
            AtomicBoolean moved = new AtomicBoolean();
            ITreeDataSetNavigationListener<T> listener = event -> moved.set(true);
            try {
                source.addNavigationListener(listener);
                return adapter.getTreeDataSet() == source && guard.getAsBoolean()
                        && !moved.get() && adapter.getTreeDataSet() == source;
            } finally {
                source.removeNavigationListener(listener);
            }
        });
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
                if ((requiresRow && row == null) || closed || !validate.test(guard)) return;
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
