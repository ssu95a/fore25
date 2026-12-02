package ru.inversion.fx.form;

import javafx.beans.property.*;
import ru.inversion.fx.form.property.JInvIntegerProperty;
import ru.inversion.fx.form.property.ForeProperty;
import ru.inversion.fx.form.property.JInvLongProperty;
import ru.inversion.utils.converter.TypeConverter;

import java.math.BigDecimal;


/**
 *
 * @author ssu
 */
public class JInvPropertyFactory {
    static ForeProperty<String> createValidatedStringProperty(Object bean, String name, String initialValue) {
        return new ForeProperty<>(bean, name, String.class, initialValue, JInvPropertyFactory::canonicalSingleLine);
    }

    // TextFieldContent.insert uses JavaFX filterInput with both LF and TAB filtering enabled.
    static String canonicalSingleLine(String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        StringBuilder filtered = null;
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            if (character < ' ' || character == '\u007f') {
                if (filtered == null) {
                    filtered = new StringBuilder(value.length()).append(value, 0, i);
                }
            } else if (filtered != null) {
                filtered.append(character);
            }
        }
        return filtered == null ? value : filtered.isEmpty() ? null : filtered.toString();
    }

    /** */
    static public Property createProperty( Object bean, String name, Class<?> typeValue, Object initialValue ) {

        if( initialValue != null )
            initialValue = TypeConverter.convert( initialValue, typeValue );

        if( typeValue == Boolean.class )
            return initialValue == null ? new SimpleBooleanProperty( bean, name )
                                        : new SimpleBooleanProperty( bean, name, (Boolean)initialValue );

        if( typeValue == Long.class )
            return initialValue == null ? new JInvLongProperty( bean, name )
                                        : new JInvLongProperty( bean, name, (Long)initialValue );

        if( typeValue == String.class )
            return initialValue == null ? new SimpleStringProperty( bean, name )
                                        : new SimpleStringProperty( bean, name, (String)initialValue );

        if( typeValue == BigDecimal.class )
            return initialValue == null ? new SimpleObjectProperty<BigDecimal>( bean, name )
                                        : new SimpleObjectProperty<>( bean, name, (BigDecimal)initialValue );

        if( typeValue == Integer.class )
            return initialValue == null ? new JInvIntegerProperty( bean, name )
                                        : new JInvIntegerProperty( bean, name, (Integer)initialValue );

        if( typeValue == Double.class )
            return initialValue == null ? new SimpleDoubleProperty( bean, name )
                                        : new SimpleDoubleProperty( bean, name, (Double)initialValue );

        if( typeValue == Float.class )
            return initialValue == null ? new SimpleFloatProperty( bean, name )
                                        : new SimpleFloatProperty( bean, name, (Float)initialValue );

        return initialValue == null ? new SimpleObjectProperty<>( bean, name )
                                    : new SimpleObjectProperty<>( bean, name, initialValue );
    }
}
