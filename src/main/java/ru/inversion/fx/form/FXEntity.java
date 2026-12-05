package ru.inversion.fx.form;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.Property;
import javafx.beans.property.SimpleObjectProperty;
import ru.inversion.fx.app.Tags;
import ru.inversion.fx.form.property.ForeProperty;
import ru.inversion.fx.form.valid.ValidMan;
import ru.inversion.meta.EntityMetadataFactory;
import ru.inversion.meta.IEntityProperty;
import ru.inversion.utils.Pair;
import ru.inversion.utils.S;
import ru.inversion.utils.U;
import ru.inversion.utils.converter.TypeConverter;

import java.util.*;


/**
 *
 * @author ssu
 * @param <T>
 */
public class FXEntity<T> implements IFXEntity<T> {

    private static final ResourceBundle fore = ResourceBundle.getBundle("fore");

    private class Item {
        public Property             property;
        public IEntityProperty<T,?> propertyDescriptor;
        public Object               initialValue;
        public boolean              wasChanged = false;
        ValidatedString validatedString;
    };

    static final class ValidatedString implements ForeProperty.WriteGuard<String> {
        final ForeProperty<String> property;
        String accepted;
        ValidMan.StringAttachment owner;
        boolean failed;
        boolean pendingWhenDetached;

        ValidatedString(ForeProperty<String> property) {
            this.property = property;
            this.accepted = property.getValue();
            property.setWriteGuard(this);
        }

        @Override
        public void accept(String candidate) {
            if (owner == null) {
                ValidMan.latchNestedStringFailure();
                throw new IllegalStateException("Validated editor is detached: " + property.getName());
            }
            owner.beforeWrite(candidate);
        }

        @Override
        public void rejectType() {
            ValidMan.latchNestedStringFailure();
        }
    }

    final private ObjectProperty<T>           baseEntityProperty;
    final private Map<String,Item>            mapProperty = new HashMap<>();

    private List<IFXEntityListener<T>>        listeners;

    private Map<String, Pair<Object, Object>> lastChangeMap;

    private boolean autoCommit = true;
    private boolean persisting;
    private boolean persistenceInterrupted;

    /** @param entityBase */
    public FXEntity( T entityBase )
    {
        baseEntityProperty = new SimpleObjectProperty<>( this, "baseEntity", Objects.requireNonNull( entityBase, "entityBase is null") );
    }

    @Override
    public boolean isAutoCommit() {
        return autoCommit;
    }

    @Override
    public void setAutoCommit( boolean autoCommit ) {
        this.autoCommit = autoCommit;
    }

    /** */
    @Override
    public T getBaseEntity() {
        return baseEntityProperty.get();
    }

    /** */
    @Override
    public <V> void setValue( String name, V value ) {
        final Property<V> property = getProperty(name);
        ValidatedString selected = mapProperty.get(name).validatedString;
        if (selected == null) {
            property.setValue(value);
            return;
        }
        requireIdlePersistence();
        if (value != null && !(value instanceof String)) {
            ValidMan.latchNestedStringFailure();
            throw new IllegalArgumentException("Expected String for " + name);
        }
        if (selected.owner == null) {
            ValidMan.latchNestedStringFailure();
            throw new IllegalStateException("Validated editor is detached: " + name);
        }
        selected.owner.setValue(JInvPropertyFactory.canonicalSingleLine((String) value));
    }

    /** */
    @Override
    public <V> V getValue( String name ) {
        Property<V> property = getProperty(name);
        ValidatedString selected = mapProperty.get(name).validatedString;
        if (selected == null) {
            return property.getValue();
        }
        return (V) (selected.owner == null ? selected.accepted : selected.owner.readValue());
    }
    
    /** */
    @Override
    public <V> V getInitialValue( String name ) {

        if( S.isNullOrEmpty(name) )
            throw new IllegalArgumentException( Tags.PRODUCT_LABEL + "'name' is null or empty" );
        
        Item item = mapProperty.get(name);
        if( item != null )
            return (V)item.initialValue;
        
        return null;
    }

    /** */
    public void resetBaseEntity( T newBaseInstance ) {

        Objects.requireNonNull( newBaseInstance, Tags.PRODUCT_LABEL + "'newBaseInstance' is null" );
        if (hasValidatedItems()) {
            recover(newBaseInstance, false);
            return;
        }

        baseEntityProperty.set( newBaseInstance );

        for( Map.Entry<String,Item> e : mapProperty.entrySet() ) {

            Item item = e.getValue();

            item.initialValue = item.propertyDescriptor.invokeGetter( newBaseInstance );
            item.property.setValue( item.initialValue );

            item.wasChanged = false;
        }//end for
    }

    /** */
    @Override
    public <V> Property<V> getProperty( String name ) {

        if( S.isNullOrEmpty(name) )
            throw new IllegalArgumentException( Tags.PRODUCT_LABEL + "'name' is null or empty" );
    
        Item item = mapProperty.get(name);

        if( item != null )
            return (Property<V>)item.property;
        
        return (Property<V>) createItem(name, false).property;
    }

    ValidatedString prepareValidatedString(String name) {
        requireIdlePersistence();
        Item item = mapProperty.get(name);
        if (item == null) {
            item = createItem(name, true);
        }
        if (item.validatedString == null) {
            throw new IllegalStateException("Property already exposed before validated enrollment: " + name);
        }
        return item.validatedString;
    }

    private Item createItem(String name, boolean validatedString) {
        IEntityProperty<T,?> pd = EntityMetadataFactory.getEntityMetaData( (Class<T>)getBaseEntity().getClass() ).getProperty(name);
        if( pd == null )
            throw new IllegalArgumentException( Tags.PRODUCT_LABEL + "Not found property '" + name + "' for class: " + getBaseEntity().getClass().getName() );

        Object initialValue = pd.invokeGetter( getBaseEntity() );

        Item item = new Item();
        item.initialValue       = initialValue;
        item.propertyDescriptor = pd;
        if (validatedString) {
            if (pd.getType() != String.class || pd.isReadOnly()) {
                throw new IllegalArgumentException("Validated editor requires a writable String descriptor: " + name);
            }
            item.validatedString = new ValidatedString(
                    JInvPropertyFactory.createValidatedStringProperty(this, name, (String) initialValue));
            item.property = item.validatedString.property;
            item.initialValue = item.validatedString.accepted;
        } else {
            item.property = JInvPropertyFactory.createProperty(this, name, pd.getType(), initialValue);
        }
        
        mapProperty.put( name, item );

        if( listeners != null ) {
            final Property<?> p = item.property;
            listeners.forEach( (IFXEntityListener l)->l.onCreateProperty( p ) );
        }
        return item;
    }
    
    /** */    
    @Override
    public <V> IEntityProperty<V,?> getPropertyDescriptor(String name) {
        
        if( S.isNullOrEmpty(name) )
            throw new IllegalArgumentException("'name' is null or empty");
        
        Item item = mapProperty.get(name);
        if( item != null )
            return (IEntityProperty<V,?>)item.propertyDescriptor;
        else 
        {
            getProperty(name);
            
            item = mapProperty.get(name);
            if( item != null )
                return (IEntityProperty<V,?>) item.propertyDescriptor;
        }
        
        return null;
    }
    
    /** */
    @Override
    public Map<String,Pair<Object,Object>> commit( ) {
        if (!hasValidatedItems()) {
            return commitItems(null);
        }
        requireIdlePersistence();
        Map<Item, ValidMan.StringAttachment> participants = persistenceParticipants();
        requireAdmitted(participants);
        persisting = true;
        persistenceInterrupted = false;
        try {
            return commitItems(participants);
        } catch (RuntimeException | Error failure) {
            failPersistence(participants);
            throw failure;
        } finally {
            persisting = false;
        }
    }

    private Map<String,Pair<Object,Object>> commitItems(Map<Item, ValidMan.StringAttachment> participants) {
        
        lastChangeMap = null;               
        
        Map<String,Pair<Object,Object>> changeMap = new HashMap<>();
        
        Object value = null;
        
        for( Map.Entry<String,Item> e : mapProperty.entrySet() ) {
            Item item = e.getValue();
            if (item.validatedString != null) {
                requireAdmitted(participants);
                String accepted = item.validatedString.accepted;
                if (!Objects.equals(item.initialValue, accepted)) {
                    changeMap.put(e.getKey(), new Pair<>(item.initialValue, accepted));
                    item.propertyDescriptor.invokeSetter(getBaseEntity(), accepted);
                    item.wasChanged = true;
                }
                continue;
            }
            value = item.property.getValue();

            if( e.getValue().wasChanged || !U.equals( e.getValue().initialValue, value) ) {

                IEntityProperty<T,?> p = e.getValue().propertyDescriptor;
                        
                if( p != null && !p.isReadOnly() )
                {
                    try
                    {
                        Object o1 = TypeConverter.convert( value, p.getType() );

                        if( o1 != null && o1.getClass() == String.class && S.isNullOrEmpty((String)o1) )
                            o1 = null;

                        if( !U.equals( e.getValue().initialValue, o1 ) )
                        {
                            changeMap.put( e.getKey(), new Pair( e.getValue().initialValue, o1 ) );

                            p.invokeSetter( getBaseEntity(), o1 );
                        
                            e.getValue().wasChanged = true;
                        }
                    }
                    catch( Throwable th ) {
                        throw new RuntimeException( Tags.PRODUCT_LABEL + fore.getString("OSHIBKA_PRI_USTANOVKE_SVOJSTVA"), th );
                    }
                }//end if
            }
        }//end for
        
        if (participants != null) {
            requireAdmitted(participants);
        }
        if( listeners != null )
            listeners.forEach( (IFXEntityListener l)->l.onCommit(this,changeMap) );
        if (participants != null) {
            requireAdmitted(participants);
            participants.keySet().forEach(item -> item.initialValue = item.validatedString.accepted);
        }
        
        // после коммита текущие 
        // значения становятся исходными
        mapProperty.entrySet().stream().filter(e -> e.getValue().validatedString == null &&
                changeMap.containsKey(e.getKey())).forEach((e) -> {
            e.getValue().initialValue = changeMap.get( e.getKey() ).second;
        }); //end for    
        
        lastChangeMap = changeMap;
        
        return changeMap;
    }

    /** */
    @Override
    public void rollback( ) {
        if (hasValidatedItems()) {
            recover(getBaseEntity(), true);
            return;
        }
        
        T baseEntity = this.getBaseEntity( );

        if( baseEntity == null )
            return;

        lastChangeMap = null;               
        
        for( Map.Entry<String,Item> e : mapProperty.entrySet() ) {

            IEntityProperty p = e.getValue().propertyDescriptor;
            
            if( p != null && !p.isReadOnly() ) 
            {
                try {
                    p.invokeSetter( baseEntity, e.getValue().initialValue );
                }
                catch( Throwable th ) {
                    throw new RuntimeException( Tags.PRODUCT_LABEL + "Error on set FXEntity property '" + e.getKey() + "' to initial value", th );
                }
                
                e.getValue().property.setValue( e.getValue().initialValue );
                
            }//end if
        }//end for

        if( listeners != null )
            listeners.forEach( (IFXEntityListener l)->l.onRollback(this) );
    }

    boolean hasValidatedItems() {
        return mapProperty.values().stream().anyMatch(item -> item.validatedString != null);
    }

    public boolean hasDetachedValidatedItems() {
        return mapProperty.values().stream().anyMatch(item ->
                item.validatedString != null && item.validatedString.owner == null);
    }

    private Map<Item, ValidMan.StringAttachment> persistenceParticipants() {
        Map<Item, ValidMan.StringAttachment> participants = new LinkedHashMap<>();
        for (Item item : mapProperty.values()) {
            if (item.validatedString != null) {
                var owner = item.validatedString.owner;
                if (owner == null) {
                    throw new IllegalStateException("Validated editor is detached: " + item.property.getName());
                }
                participants.put(item, owner);
            }
        }
        return participants;
    }

    private void requireIdlePersistence() {
        if (persisting) {
            persistenceInterrupted = true;
            throw new IllegalStateException("Validated persistence is already in progress");
        }
    }

    private void requireAdmitted(Map<Item, ValidMan.StringAttachment> participants) {
        if (persistenceInterrupted || participants.entrySet().stream().anyMatch(entry ->
                entry.getKey().validatedString.owner != entry.getValue() || !entry.getValue().admitted())) {
            throw new IllegalStateException("Validated String items are not ready for local commit");
        }
    }

    private void failPersistence(Map<Item, ValidMan.StringAttachment> participants) {
        participants.keySet().forEach(item -> item.validatedString.failed = true);
    }

    private void recover(T bean, boolean rollback) {
        requireIdlePersistence();
        Map<Item, ValidMan.StringAttachment> participants = persistenceParticipants();
        if (participants.values().stream().anyMatch(owner -> !owner.canRestorePersistedValue())) {
            throw new IllegalStateException("Validated editor is busy or bound");
        }
        Map<Item, Object> snapshots = new LinkedHashMap<>();
        persisting = true;
        persistenceInterrupted = false;
        try {
            if (rollback) {
                lastChangeMap = null;
            }
            if (!rollback) {
                baseEntityProperty.set(bean);
            }
            for (Item item : mapProperty.values()) {
                Object value = rollback ? item.initialValue : item.propertyDescriptor.invokeGetter(bean);
                if (rollback && item.propertyDescriptor.isReadOnly()) {
                    continue;
                }
                if (rollback) {
                    item.propertyDescriptor.invokeSetter(bean, value);
                }
                var owner = participants.get(item);
                if (owner != null) {
                    value = JInvPropertyFactory.canonicalSingleLine((String) value);
                    owner.restorePersistedValue((String) value);
                } else {
                    item.property.setValue(value);
                }
                snapshots.put(item, value);
            }
            if (rollback && listeners != null) {
                listeners.forEach(listener -> listener.onRollback(this));
            }
            if (persistenceInterrupted || participants.entrySet().stream().anyMatch(entry -> {
                Item item = entry.getKey();
                return item.validatedString.owner != entry.getValue() ||
                        !entry.getValue().isRestoredTo((String) snapshots.get(item));
            })) {
                throw new IllegalStateException("Validated recovery was interrupted");
            }
            snapshots.forEach((item, value) -> {
                item.initialValue = value;
                if (!rollback || item.validatedString != null) {
                    item.wasChanged = false;
                }
                if (item.validatedString != null) {
                    item.validatedString.accepted = (String) value;
                    item.validatedString.failed = false;
                }
            });
        } catch (RuntimeException | Error failure) {
            failPersistence(participants);
            throw failure;
        } finally {
            persisting = false;
            persistenceInterrupted = false;
        }
    }
    
    /** */
    @Override
    public void addListener(IFXEntityListener listener) {
        
        if( listener == null )
            return;
        
        if( listeners == null )
            listeners = new ArrayList<>();
        else
            if( listeners.contains(listener) )
                return;
        
        listeners.add(listener);
    }
    
    /** */
    @Override
    public void removeListener(IFXEntityListener listener) {

        if( listener != null ) {

            listeners.remove(listener);

            if( listeners.isEmpty() )
                listeners = null;
        }
    }
    
    /** */
    @Override
    public Map<String, Pair<Object, Object>> getLastChangeMap() {
        return lastChangeMap;
    }


}
