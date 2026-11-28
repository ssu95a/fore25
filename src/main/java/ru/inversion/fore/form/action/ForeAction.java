package ru.inversion.fore.form.action;

import javafx.event.ActionEvent;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import org.controlsfx.control.action.Action;
import ru.inversion.fx.app.AlertException;
import ru.inversion.fx.app.es.JInvErrorService;
import ru.inversion.fx.app.sec.SecurityStrategyEnum;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.function.Consumer;

/** Состояние одной операции и её представление для ControlsFX. */
public final class ForeAction extends Action {
    public enum Permission {
        UNRESTRICTED, UNKNOWN, ALLOWED, DENIED
    }

    private final StandardAction standardType;
    private Grant grant;
    private Object registries;
    private SecurityStrategyEnum securityStrategy = SecurityStrategyEnum.DISABLE;
    private ReadOnlyObjectWrapper<SecurityStrategyEnum> presentation;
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
            } else if (securityStrategy == SecurityStrategyEnum.ERROR_ON_ACTION) {
                String message = ResourceBundle.getBundle("fore").getString("ERROR_SECURITY_ACTION")
                        .formatted(getGrantId());
                JInvErrorService.handleException(event == null ? null : event.getSource(), new AlertException(message));
            }
        });
    }

    public SecurityStrategyEnum getSecurityStrategy() {
        return securityStrategy;
    }

    public void setSecurityStrategy(SecurityStrategyEnum strategy) {
        securityStrategy = Objects.requireNonNull(strategy, "strategy");
        publishPermission();
    }

    public Integer getGrantId() {
        return grant == null ? null : grant.id;
    }

    /** A new grant starts unresolved. Null explicitly declares an unrestricted action. */
    public void setGrantId(Integer id) {
        if (!Objects.equals(getGrantId(), id)) {
            grant = id == null ? null : new Grant(id, Permission.UNKNOWN);
            publishPermission();
        }
    }

    public Permission permission() {
        return grant == null ? Permission.UNRESTRICTED : grant.permission;
    }

    ReadOnlyObjectProperty<SecurityStrategyEnum> securityPresentation() {
        if (presentation == null) {
            presentation = new ReadOnlyObjectWrapper<>(presentationEffect());
        }
        return presentation.getReadOnlyProperty();
    }

    private SecurityStrategyEnum presentationEffect() {
        return switch (permission()) {
            case ALLOWED, UNRESTRICTED -> null;
            case UNKNOWN, DENIED -> securityStrategy;
        };
    }

    void publishPermission() {
        if (presentation != null) {
            presentation.set(presentationEffect());
        }
    }

    void registrationChanged() {
        if (invalidatePermission() != null && presentation != null) {
            // A property listener must not reenter the registry during its mutation.
            Platform.runLater(this::publishPermission);
        }
    }

    record Grant(Integer id, Permission permission) {}

    Grant invalidatePermission() {
        if (grant != null) {
            grant = new Grant(grant.id, Permission.UNKNOWN);
        }
        return grant;
    }

    void resolvePermission(Grant expected, boolean allowed) {
        if (grant == expected) {
            grant = new Grant(expected.id, allowed ? Permission.ALLOWED : Permission.DENIED);
        }
    }

    void register(ActionMap map) {
        if (registries == null) {
            registries = map;
        } else if (registries instanceof ActionMap old) {
            if (old == map) {
                return;
            }
            Set<ActionMap> shared = Collections.newSetFromMap(new IdentityHashMap<>());
            shared.add(old);
            shared.add(map);
            registries = shared;
        } else if (!sharedRegistries().add(map)) {
            return;
        }
        registrationChanged();
    }

    void unregister(ActionMap map) {
        if (registries == map) {
            registries = null;
        } else if (registries instanceof Set<?> && sharedRegistries().remove(map)) {
            if (sharedRegistries().size() == 1) {
                registries = sharedRegistries().iterator().next();
            }
        } else {
            return;
        }
        registrationChanged();
    }

    boolean registeredWithin(Set<ActionMap> maps) {
        return switch (registries) {
            case ActionMap map -> maps.contains(map);
            case Set<?> shared -> maps.containsAll(shared);
            case null, default -> false;
        };
    }

    @SuppressWarnings("unchecked")
    private Set<ActionMap> sharedRegistries() {
        return (Set<ActionMap>) registries;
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
