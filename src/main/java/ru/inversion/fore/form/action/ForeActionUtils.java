package ru.inversion.fore.form.action;

import java.util.Objects;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.BooleanProperty;
import javafx.beans.value.ObservableBooleanValue;
import javafx.beans.value.ObservableValue;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.scene.control.Button;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.MenuItem;
import javafx.scene.control.RadioMenuItem;
import org.controlsfx.control.action.ActionUtils;
import ru.inversion.fx.app.sec.SecurityStrategyEnum;

/** Presentation for protected native actions. Use raw ControlsFX for conventional unprotected views. */
public final class ForeActionUtils {
    private static final Object CONFIGURATION = new Object();

    private ForeActionUtils() {}

    public static Button createButton(ForeAction action, ObservableBooleanValue disabled,
                                      ObservableBooleanValue visible, ObservableBooleanValue managed) {
        var button = new Button();
        configureButton(action, button, disabled, visible, managed);
        return button;
    }

    public static MenuItem createMenuItem(ForeAction action, ObservableBooleanValue disabled,
                                          ObservableBooleanValue visible) {
        var item = new MenuItem();
        configureMenuItem(action, item, disabled, visible);
        return item;
    }

    /**
     * The adapter owns the configured view properties and handler until detach.
     * Change functional state through the supplied independent inputs while attached.
     */
    public static void configureButton(ForeAction action, Button button, ObservableBooleanValue disabled,
                                       ObservableBooleanValue visible, ObservableBooleanValue managed) {
        validate(action, disabled, visible, managed);
        detachButton(button);
        requireUnbound(button.disableProperty(), button.visibleProperty(), button.managedProperty(),
                button.styleProperty(), button.textProperty(), button.graphicProperty(), button.tooltipProperty(),
                button.onActionProperty());
        requireIndependent(disabled, visible, managed, button.disableProperty(), button.visibleProperty(),
                button.managedProperty());
        EventHandler<ActionEvent> previous = button.getOnAction();
        ActionUtils.configureButton(action, button);
        Projection projection = new Projection(action, disabled, visible, button.disableProperty(), button.visibleProperty(),
                managed, button.managedProperty());
        button.setOnAction(event -> {
            if (!button.isDisabled() && button.isVisible()) {
                action.handle(event);
            }
        });
        button.getProperties().put(CONFIGURATION, (Runnable) () -> {
            projection.close();
            button.setOnAction(action);
            ActionUtils.unconfigureButton(button);
            projection.restoreFunctionalState();
            button.setOnAction(previous);
        });
    }

    public static void configureMenuItem(ForeAction action, MenuItem item, ObservableBooleanValue disabled,
                                         ObservableBooleanValue visible) {
        validate(action, disabled, visible);
        if (item instanceof CheckMenuItem || item instanceof RadioMenuItem) {
            throw new IllegalArgumentException("Use an ordinary MenuItem for native action projection");
        }
        detachMenuItem(item);
        requireUnbound(item.disableProperty(), item.visibleProperty(), item.styleProperty(), item.textProperty(),
                item.graphicProperty(), item.acceleratorProperty(), item.onActionProperty());
        requireIndependent(disabled, visible, null, item.disableProperty(), item.visibleProperty());
        EventHandler<ActionEvent> previous = item.getOnAction();
        ActionUtils.configureMenuItem(action, item);
        Projection projection = new Projection(action, disabled, visible, item.disableProperty(), item.visibleProperty(),
                null, null);
        item.setOnAction(event -> {
            if (!item.isDisable() && item.isVisible()) {
                action.handle(event);
            }
        });
        item.getProperties().put(CONFIGURATION, (Runnable) () -> {
            projection.close();
            item.setOnAction(action);
            ActionUtils.unconfigureMenuItem(item);
            projection.restoreFunctionalState();
            item.setOnAction(previous);
        });
    }

    public static void detachButton(Button button) {
        if (button.hasProperties() && button.getProperties().remove(CONFIGURATION) instanceof Runnable cleanup) {
            cleanup.run();
        }
    }

    public static void detachMenuItem(MenuItem item) {
        if (item.getProperties().remove(CONFIGURATION) instanceof Runnable cleanup) {
            cleanup.run();
        }
    }

    private static void validate(ForeAction action, ObservableBooleanValue... inputs) {
        Objects.requireNonNull(action, "action");
        for (var input : inputs) {
            Objects.requireNonNull(input, "functional input");
        }
    }

    private static void requireUnbound(javafx.beans.property.Property<?>... properties) {
        for (var property : properties) {
            if (property.isBound()) {
                throw new IllegalArgumentException("Externally bound view property: " + property.getName());
            }
        }
    }

    private static void requireIndependent(ObservableBooleanValue disabled, ObservableBooleanValue visible,
                                           ObservableBooleanValue managed, BooleanProperty... outputs) {
        for (var output : outputs) {
            if (output == disabled || output == visible || output == managed) {
                throw new IllegalArgumentException("Functional input must be independent of projected targets");
            }
        }
    }

    private record Projection(ObservableBooleanValue disabled, ObservableBooleanValue visible,
                              BooleanProperty disabledTarget, BooleanProperty visibleTarget,
                              ObservableBooleanValue managed, BooleanProperty managedTarget,
                              BooleanBinding disabledBinding, BooleanBinding visibleBinding,
                              BooleanBinding managedBinding) {
        Projection(ForeAction action, ObservableBooleanValue disabled, ObservableBooleanValue visible,
                   BooleanProperty disabledTarget, BooleanProperty visibleTarget,
                   ObservableBooleanValue managed, BooleanProperty managedTarget) {
            this(disabled, visible, disabledTarget, visibleTarget, managed, managedTarget,
                    disabledBinding(action, disabled), visibleBinding(action.securityPresentation(), visible),
                    managed == null ? null : visibleBinding(action.securityPresentation(), managed));
            disabledTarget.bind(disabledBinding);
            visibleTarget.bind(visibleBinding);
            if (managedTarget != null) {
                managedTarget.bind(managedBinding);
            }
        }

        private static BooleanBinding disabledBinding(ForeAction action, ObservableBooleanValue disabled) {
            var effect = action.securityPresentation();
            return Bindings.createBooleanBinding(
                    () -> disabled.get() || action.isDisabled() || effect.get() == SecurityStrategyEnum.DISABLE,
                    disabled, action.disabledProperty(), effect);
        }

        private static BooleanBinding visibleBinding(ObservableValue<SecurityStrategyEnum> effect,
                                                      ObservableBooleanValue functional) {
            return Bindings.createBooleanBinding(() -> functional.get() && effect.getValue() != SecurityStrategyEnum.HIDE,
                    functional, effect);
        }

        void close() {
            disabledTarget.unbind();
            visibleTarget.unbind();
            disabledBinding.dispose();
            visibleBinding.dispose();
            if (managedTarget != null) {
                managedTarget.unbind();
                managedBinding.dispose();
            }
        }

        void restoreFunctionalState() {
            disabledTarget.set(disabled.get());
            visibleTarget.set(visible.get());
            if (managedTarget != null) {
                managedTarget.set(managed.get());
            }
        }
    }
}
