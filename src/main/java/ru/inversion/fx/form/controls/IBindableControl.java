package ru.inversion.fx.form.controls;

import javafx.beans.property.Property;

/**
 * Exposes a control's existing direct binding endpoint without attaching it to a model.
 */
public interface IBindableControl {
    /**
     * Returns the same writable property on repeated calls. Its normal lazy
     * initialization may occur. Specialized bindings may require a different route.
     */
    Property<?> bindingProperty();
}
