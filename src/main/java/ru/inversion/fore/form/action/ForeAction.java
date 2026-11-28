package ru.inversion.fore.form.action;

import javafx.event.ActionEvent;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import org.controlsfx.control.action.Action;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/** Состояние одной операции и её представление для ControlsFX. */
public final class ForeAction extends Action {
    public enum Permission {
        UNRESTRICTED, UNKNOWN, ALLOWED, DENIED
    }

    private final StandardAction standardType;
    private Grant grant;
    private IconSpec icon;
    private List<KeyCombination> alternatives = List.of();

    ForeAction(StandardAction type, String text, Consumer<ActionEvent> handler) {
        super(text, Objects.requireNonNull(handler, "handler"));
        standardType = type;
        if (type != null) {
            setLongText(type.tooltip());
            setIcon(type.icon());
            setHotkeys(type.hotkeys());
        }
    }

    /** Заменяет функциональный обработчик, не меняя состояние представления. */
    public void setHandler(Consumer<ActionEvent> handler) {
        setEventHandler(Objects.requireNonNull(handler, "handler"));
    }

    // ControlsFX calls this virtual setter from its constructor and uses its result in final handle().
    @Override
    protected void setEventHandler(Consumer<ActionEvent> handler) {
        super.setEventHandler(handler == null ? null : event -> {
            Permission permission = permission();
            if (permission == Permission.UNRESTRICTED || permission == Permission.ALLOWED) {
                ActionInvocation.invoke(handler, Consumer::accept, event);
            }
        });
    }

    public Integer getGrantId() {
        return grant == null ? null : grant.id;
    }

    /** A new grant starts unresolved. Null explicitly declares an unrestricted action. */
    public void setGrantId(Integer id) {
        if (!Objects.equals(getGrantId(), id)) {
            grant = id == null ? null : new Grant(id);
        }
    }

    public Permission permission() {
        return grant == null ? Permission.UNRESTRICTED : grant.permission;
    }

    private static final class Grant {
        private final Integer id;
        private final Permission permission = Permission.UNKNOWN;

        private Grant(Integer id) {
            this.id = id;
        }
    }

    /** Возвращает стандартный тип или null для пользовательской операции. */
    public StandardAction standardType() {
        return standardType;
    }

    public IconSpec icon() {
        return icon;
    }

    /** null убирает графику операции. */
    public void setIcon(IconSpec icon) {
        setGraphic(icon == null ? null : icon.newGraphic());
        this.icon = icon;
    }

    /** Основная клавиша берётся из accelerator, остальные хранятся отдельно. */
    public List<KeyCombination> hotkeys() {
        KeyCombination primary = getAccelerator();
        if (primary == null) {
            return alternatives;
        }
        if (alternatives.isEmpty()) {
            return List.of(primary);
        }
        var keys = new ArrayList<KeyCombination>(alternatives.size() + 1);
        keys.add(primary);
        keys.addAll(alternatives);
        return List.copyOf(keys);
    }

    boolean matches(KeyEvent event) {
        KeyCombination primary = getAccelerator();
        if (primary != null && primary.match(event)) {
            return true;
        }
        for (int index = 0; index < alternatives.size(); index++) {
            if (alternatives.get(index).match(event)) {
                return true;
            }
        }
        return false;
    }

    /** Первая клавиша задаёт accelerator. Прямая запись accelerator меняет только первую клавишу. */
    public void setHotkeys(List<? extends KeyCombination> hotkeys) {
        List<KeyCombination> keys = List.copyOf(hotkeys);
        List<KeyCombination> previous = alternatives;
        alternatives = keys.size() < 2 ? List.of() : List.copyOf(keys.subList(1, keys.size()));
        try {
            setAccelerator(keys.isEmpty() ? null : keys.getFirst());
        } catch (RuntimeException | Error failure) {
            alternatives = previous;
            throw failure;
        }
    }
}
