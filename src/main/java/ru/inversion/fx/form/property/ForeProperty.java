package ru.inversion.fx.form.property;

import javafx.beans.property.SimpleObjectProperty;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/** A property whose write entry points share the same runtime type check. */
public final class ForeProperty<T> extends SimpleObjectProperty<T> {
    private final Class<T> type;
    private final UnaryOperator<T> normalize;
    private Consumer<T> writeGuard;

    public interface WriteGuard<T> extends Consumer<T> {
        void rejectType();
    }

    /** Installs the scoped managed editor's guard for canonical writes. */
    public void setWriteGuard(Consumer<T> writeGuard) {
        if (this.writeGuard != null) {
            throw new IllegalStateException("Write guard already installed for " + getName());
        }
        this.writeGuard = Objects.requireNonNull(writeGuard, "writeGuard");
    }

    public ForeProperty(Object bean, String name, Class<T> type, T initialValue) {
        this(bean, name, type, initialValue, UnaryOperator.identity());
    }

    public ForeProperty(Object bean, String name, Class<T> type, T initialValue, UnaryOperator<T> normalize) {
        super(bean, name);
        this.type = Objects.requireNonNull(type, "type");
        this.normalize = Objects.requireNonNull(normalize, "normalize");
        applyValue(initialValue);
    }

    @Override
    public void set(T value) {
        applyValue(value);
    }

    @Override
    public void setValue(T value) {
        applyValue(value);
    }

    public void applyValue(Object value) {
        if (!tryApplyValue(value)) {
            throw new IllegalArgumentException("Expected " + type.getTypeName() + " for " + getName());
        }
    }

    public boolean tryApplyValue(Object value) {
        if (value != null && !type.isInstance(value)) {
            if (writeGuard instanceof WriteGuard<?> guard) {
                guard.rejectType();
            }
            return false;
        }
        T candidate = normalize.apply(type.cast(value));
        if (writeGuard != null) {
            writeGuard.accept(candidate);
        }
        if (isBound() || !Objects.equals(get(), candidate)) {
            super.set(candidate);
        }
        return true;
    }
}
