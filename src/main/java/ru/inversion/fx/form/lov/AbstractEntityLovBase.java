package ru.inversion.fx.form.lov;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.Property;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.beans.value.WritableValue;
import javafx.scene.Node;
import javafx.util.Callback;
import javafx.util.Pair;
import ru.inversion.dataset.IParameters;
import ru.inversion.dataset.SQLDataSet;
import ru.inversion.db.dialect.SqlDialect;
import ru.inversion.fx.form.AbstractBaseController;
import ru.inversion.fx.form.controls.Controls;
import ru.inversion.fx.form.controls.IBaseControl;
import ru.inversion.fx.form.controls.IJInvControl;
import ru.inversion.fx.form.lov.exceptions.JInvLovException;
import ru.inversion.meta.EntityMetadataFactory;
import ru.inversion.meta.IEntityMetaData;
import ru.inversion.meta.IEntityProperty;
import ru.inversion.tc.TaskContext;
import ru.inversion.utils.ResourceBundleFactory;
import ru.inversion.utils.S;
import ru.inversion.utils.U;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.function.BiPredicate;

import static ru.inversion.dataset.IDataSet.DataQueryModeEnum.SINGLE_ROW;

/**
 *
 * @author ssu
 * @param <P> - класс с записью отображаемой в Lov
 * @param <T> - Тип атрибута который будет возвращен при выборе
 */
public abstract class AbstractEntityLovBase<P,T> extends AbstractLovBase<T> implements AutoCloseable {

    /** */
    final private ObjectProperty<P> entityValue = new SimpleObjectProperty<>( this, "entityValue" );

    /** */
    final private StringProperty choiceOrderBy = new SimpleStringProperty( this, "choiceOrderBy" );

    /** */
    final private StringProperty wherePredicate = new SimpleStringProperty( this, "wherePredicate" );

    /** */
    final private StringProperty nativeQueryName = new SimpleStringProperty( this, "nativeQueryName" );

    /** */
    final private StringProperty queryAlias = new SimpleStringProperty( this, "queryAlias" );

    /**
     * Для хранения имени столбца.
     * Для установки фильтра valueColumnName + " = :lov_parameter"
     */
    protected String valueColumnName;

    /** */
    private Pair<String,Boolean> filterData;

    /** Взамен установки wherePredicate */
    private String filterString;

    /** */
    final private Class<? extends P> entityClass;

    /** */
    private TaskContext	taskContext;

    /** */
    private Callback<P,T> valueCallback;

    /** */
    private List< Pair<Object, Callback<P,Object>> > boundControls;
    private List< Pair<WritableValue<?>, Callback<P, ?>> > boundProperties;

    /** */
    protected SQLDataSet<P> valueDataSet;

    private ConfigDataSet configurator;
    private boolean installingConfigurator;
    private boolean closed;
    private StockCheck stockCheck;
    private EntityPublication entityPublication;

    private static final String QUERY_ALIAS_PROPERTY = "ru.inversion.dataset.query_alias";

    private IJInvControl ctrl;

    /**
     * @param entityClass класс entity
     * @param valueColumnName имя поле в БД
     */
    protected AbstractEntityLovBase( Class<? extends P> entityClass, String valueColumnName ) {
        this(entityClass,valueColumnName,null);
    }

    protected AbstractEntityLovBase( Class<? extends P> entityClass) {
        this(entityClass,null,null);
    }

    protected AbstractEntityLovBase( Class<? extends P> entityClass, String valueColumnName, Callback<P,T> valueCallback ) {

        Objects.requireNonNull( entityClass, "'entityClass' is null" );

        this.entityClass     = entityClass;
        this.valueColumnName = valueColumnName;
        this.valueCallback   = valueCallback;

        if (usesStockCheck()) {
            // A new row may compare equal to the old one. Keep ordinary ChangeListener semantics.
            entityValue.addListener(observable -> {
                P row = entityValue.get();
                if (entityPublication == null) {
                    publishEntity(row);
                } else if (!entityPublication.writingEntity || row != entityPublication.row) {
                    entityPublication.interrupted = true;
                }
            });
        } else {
            entityValue.addListener((observable, oldValue, newValue) -> publishEntity(newValue));
        }

        if( this.valueCallback == null )
        {
            final IEntityMetaData<P> em = EntityMetadataFactory.getEntityMetaData( (Class<P>)entityClass );
            final IEntityProperty<P,?> property;
            if( S.isNullOrEmpty( valueColumnName ) )
                property = em.getIDList().get(0);
            else
                property = em.getProperty(valueColumnName);

            this.valueCallback = (P param) -> {
                try {
                    return param == null ? null : (T) property.invokeGetter(param);
                } catch (Throwable th) {
                    throw new JInvLovException(java.text.MessageFormat.format( fore.getString("OSHIBKA_PRI_POLUCHENII_ZNACHENIYA_STOLBCA"), new Object[]{getValueColumnName()}), th);
                }
            };
        }
     }

    /** */
    public String getValueColumnName() {

        if( S.isNullOrEmpty(valueColumnName) )
        {
            IEntityMetaData<P> entityMetaData = EntityMetadataFactory.getEntityMetaData((Class<P>) entityClass);
            if( !entityMetaData.getIDList().isEmpty() )
                //valueColumnName = entityMetaData.getIDList().get(0).getColumnName(getTaskContext().dialect());
                return entityMetaData.getIDList().get(0).getColumnName(getTaskContext().dialect());
        }
        return valueColumnName;
    }

    private void publishEntity(P row) {
        if (closed) return;
        StockCheck check = stockCheck;
        boolean checking = check != null && check.checking;
        if (checking) {
            if (check.publicationStarted) {
                check.invalidate();
            }
            check.publicationStarted = true;
        }

        T projected = null;
        if (row == null && checking && check.clearing) {
            valueProperty().set(null);
        } else {
            Callback<P, T> callback = getValueCallback();
            if (callback != null) {
                projected = callback.call(row);
                valueProperty().set(projected);
            } else if (checking) {
                projected = getValue();
            }
        }
        notifyBoundControls(row);
        notifyBoundProperties(row);
        if (checking) {
            check.publicationComplete = Objects.equals(projected, getValue());
        }
    }

    /** */
    protected void init( ) {
        requireOpen();
        if (configurator != null && !installingConfigurator) {
            legacyConfiguration(true);
        }
    }

    /** */
    public void bindControl( Object control, Callback<P,Object> clbk ) {

        if( control == null || clbk == null )
            return;

        if( boundControls == null )
            boundControls = new ArrayList<>();
        else
            boundControls.removeIf( (p)-> p.getKey() == control );

        boundControls.add( new Pair<>(control, clbk) );
        returnBindingsChanged();
    }

    /**
     * @param control
     * @param clbk
     * @return */
    public AbstractEntityLovBase< P, T > bindCtrl( Object control, Callback<P,Object> clbk ) {
        bindControl( control, clbk );
        return this;
    }

    /**
     * @param control */
    public void unBindControl( Object control ) {
        if (boundControls != null && control != null
                && boundControls.removeIf(p -> p.getKey() == control)) {
            returnBindingsChanged();
        }
    }

    /**
     * @param entityValue */
    protected void notifyBoundControls( P entityValue ) {
        if( boundControls != null )
            boundControls.forEach( (p)-> Controls.setValue( p.getKey(), entityValue != null ? p.getValue().call( entityValue ) : null ) );
    }

    /** */
    public void bindProperty ( WritableValue<?> property, Callback<P, ?> clbk ) {

        if( property == null || clbk == null )
            return;

        if( boundProperties == null )
            boundProperties = new ArrayList<> ();
        else
            boundProperties.removeIf ((p)-> p.getKey () == property );

        boundProperties.add ( new Pair<> (property, clbk) );
        returnBindingsChanged();
    }

    /**  */
    public AbstractEntityLovBase< P, T > bindPrpt ( WritableValue<?> property, Callback<P, ?> clbk ) {
        bindProperty( property, clbk );
        return this;
    }

    /** */
    public void unBindProperty ( WritableValue<?> property ) {

        if( boundProperties != null )
        {
            if (boundProperties.removeIf(p -> p.getKey() == property)) {
                returnBindingsChanged();
            }

            if( boundProperties.isEmpty() )
                boundProperties = null;
        }
    }

    /**
     *
     * @param entityValue
     */
    @SuppressWarnings("unchecked")
    protected void notifyBoundProperties ( P entityValue ) {
        if (boundProperties != null)
            boundProperties.forEach ((p)-> {
                ((WritableValue) p.getKey ()).setValue (entityValue != null ? p.getValue ().call (entityValue) : null);});
    }

    /** */
    public ObjectProperty<P> entityValueProperty( ) { return entityValue; }

    /** */
    public final void setEntityValue(P ev) {
        requireOpen();
        if (!usesStockCheck()) {
            entityValueProperty().set(ev);
            return;
        }
        publishStockEntity(ev, false);
    }

    final boolean publishAttachedEntity(P row, java.util.function.BooleanSupplier admission) {
        if (closed || !admission.getAsBoolean()) return false;
        try {
            publishStockEntity(row, false, admission);
            return !closed && admission.getAsBoolean();
        } catch (InterruptedPublication failure) {
            if (closed || !admission.getAsBoolean()) return false;
            throw failure;
        }
    }

    private void publishStockEntity(P row, boolean clearScalar) {
        publishStockEntity(row, clearScalar, null);
    }

    private void publishStockEntity(P row, boolean clearScalar, java.util.function.BooleanSupplier admission) {
        if (entityPublication != null) {
            entityPublication.interrupted = true;
            throw new IllegalStateException("Reentrant LOV entity publication");
        }
        if (row == getEntityValue() && !clearScalar) {
            return;
        }
        StockCheck check = stockCheck;
        boolean checking = check != null && check.checking;
        if (check != null) {
            check.checkedValue = null;
            if (checking) {
                if (check.publicationStarted) {
                    check.invalidate();
                }
                check.publicationStarted = true;
            }
        }
        EntityPublication publication = new EntityPublication(row, checking ? check : null, admission);
        entityPublication = publication;
        try {
            publication.apply(clearScalar);
            if (checking) {
                check.publicationComplete = true;
            }
        } finally {
            entityPublication = null;
        }
    }

    private final class EntityPublication {
        private final P row;
        private final StockCheck check;
        private final java.util.function.BooleanSupplier admission;
        private CheckConfiguration<P> configuration;
        private final List<Pair<Object, Callback<P, Object>>> controls =
                boundControls == null ? List.of() : List.copyOf(boundControls);
        private final List<Pair<WritableValue<?>, Callback<P, ?>>> properties =
                boundProperties == null ? List.of() : List.copyOf(boundProperties);
        private boolean writingEntity;
        private boolean interrupted;

        private EntityPublication(P row, StockCheck check, java.util.function.BooleanSupplier admission) {
            this.admission = admission;
            this.row = row;
            this.check = check;
        }

        private void apply(boolean clearScalar) {
            P previousRow = getEntityValue();
            T previousValue = getValue();
            configuration = checkConfiguration();
            Callback<P, T> callback = clearScalar ? null : getValueCallback();
            requireEntityWritable(previousRow, clearScalar || callback != null);
            T projected = clearScalar ? null : callback == null ? previousValue : callback.call(row);
            requireCurrent(previousRow, previousValue, callback, clearScalar);
            int size = controls.size() + properties.size();
            List<Controls.LovValueWrite> writes = size == 0 ? List.of() : new ArrayList<>(size);
            for (var binding : controls) {
                Object value = row == null ? null : binding.getValue().call(row);
                writes.add(Controls.prepareLovValue(binding.getKey(), value));
                requireCurrent(previousRow, previousValue, callback, clearScalar);
            }
            for (var binding : properties) {
                Object value = row == null ? null : binding.getValue().call(row);
                writes.add(prepareWritable(binding.getKey(), value));
                requireCurrent(previousRow, previousValue, callback, clearScalar);
            }
            writes.forEach(Controls.LovValueWrite::requireWritable);
            requireEntityWritable(previousRow, clearScalar || callback != null);
            requireCurrent(previousRow, previousValue, callback, clearScalar);
            if (previousRow != row) {
                writingEntity = true;
                try {
                    entityValue.set(row);
                } finally {
                    writingEntity = false;
                }
                requireCurrent(row, previousValue, callback, clearScalar);
            }
            if (clearScalar || callback != null) {
                StartupAdmission startup = check != null && check.admitted instanceof StartupAdmission current
                        ? current : null;
                if (startup != null) startup.beginScalarWrite();
                try {
                    valueProperty().set(projected);
                } finally {
                    if (startup != null) startup.endScalarWrite();
                }
                requireCurrent(row, projected, callback, clearScalar);
            }
            for (Controls.LovValueWrite write : writes) {
                write.requireWritable();
                write.setter().run();
                requireCurrent(row, projected, callback, clearScalar);
            }
        }

        private void requireEntityWritable(P previousRow, boolean writesScalar) {
            if ((previousRow != row && entityValue.isBound()) || (writesScalar && valueProperty().isBound())) {
                throw new IllegalStateException("LOV entity or scalar property is bound");
            }
        }

        private void requireCurrent(P expectedRow, T expectedValue, Callback<P, T> callback, boolean clearScalar) {
            if (!configuration.matches(checkConfiguration())
                    || !controls.equals(boundControls == null ? List.of() : boundControls)
                    || !properties.equals(boundProperties == null ? List.of() : boundProperties)
                    || (!clearScalar && callback != valueCallback)
                    || getEntityValue() != expectedRow || !Objects.equals(getValue(), expectedValue)
                    || closed || interrupted || (admission != null && !admission.getAsBoolean())
                    || (check != null && !check.stillAdmitted())) {
                throw new InterruptedPublication();
            }
        }
    }

    private static final class InterruptedPublication extends IllegalStateException {
        private InterruptedPublication() {
            super("LOV entity publication was interrupted");
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static Controls.LovValueWrite prepareWritable(WritableValue target, Object value) {
        Property<?> property = target instanceof Property<?> p ? p : null;
        return new Controls.LovValueWrite(property, () -> target.setValue(value));
    }

    public final P getEntityValue( ) { return entityValueProperty( ).get( ); }

    /** */
    public StringProperty choiceOrderByProperty( ) { return choiceOrderBy; }
    public void setChoiceOrderBy( String orderBy ) { choiceOrderByProperty( ).set( orderBy ); }
    public String getChoiceOrderBy( ) { return choiceOrderByProperty( ).get( ); }

    /**
     @see ru.inversion.dataset.ISQLDataSet#setFilter(String, boolean, boolean)
     */
    public void setFilter(String filterString){
        this.filterString = filterString;
    }
    public String getFilter() {
        return filterString;
    }

    /** */
    public StringProperty nativeQueryNameProperty( ) { return nativeQueryName; }
    public void setNativeQueryName( String v ) { nativeQueryName.set( v ); }
    public String getNativeQueryName( ) { return nativeQueryName.get( ); }
    public AbstractEntityLovBase< P, T > nativeQueryName( String v ) { setNativeQueryName(v); return this; }

    public StringProperty queryAliasProperty( ) { return queryAlias; }
    public void setQueryAlias( String v ) { queryAlias.set( v ); }
    public String getQueryAlias( ) { return queryAlias.get( ); }
    public AbstractEntityLovBase< P, T > queryAlias( String v ) { setQueryAlias(v); return this; }

    /** */
    public StringProperty wherePredicatProperty( ) { return wherePredicate; }
    /**
     @see ru.inversion.dataset.ISQLDataSet#setWherePredicat(String)
     */
    public void setWherePredicat( String wherePredicatStr ) { wherePredicatProperty( ).set( wherePredicatStr ); }
    public String getWherePredicat( ) { return wherePredicatProperty( ).get( ); }

    /** */
	public void setTaskContext( TaskContext taskContext ) { this.taskContext = taskContext; }
    public AbstractEntityLovBase<P,T> taskContext( TaskContext taskContext ) { setTaskContext(taskContext); return this; }

    /** */
	public TaskContext getTaskContext()
    {
        if( taskContext == null )
        {
            IBaseControl c1 = ctrl;
            IBaseControl c2 = getControlFor();

            if( c1 == null && c2 == null )
                logger.debug("LOV: getTaskContext() return null. class лова {} не связан с каким либо control. entity pojo: {} ", this.getClass().getName(), U.callIfNotNull(getEntityClass(), Class::getName));
            else
            {
                AbstractBaseController<?> cn = null;
                if (c1 != null)
                    cn = Controls.getControllerFromControl((Node) c1);
                if (cn == null && c2 != null)
                    cn = Controls.getControllerFromControl((Node) c2);

                if( cn == null )
                    logger.debug("LOV: getTaskContext() return null. class лова {}, control {} в control не установлен Controller", this.getClass().getName(), U.nvl(c1, c2).getClass());
                else
                    taskContext = cn.getTaskContext();
            }
        }
        return taskContext;
    }

    /**
     * @param filter
     * @param fixed */
    public void setChoiceFilter( String filter, boolean fixed ) {
        filterData = new Pair<> ( filter, fixed );
    }
    public Pair<String, Boolean> getChoiceFilter( ) {
        return filterData;
    }

    /** for textField setLOV @param valueCallback */
    public void setValueCallback( Callback<P,T> valueCallback ) {
        this.valueCallback = valueCallback;
        resetDefaultCheckResult();
    }

    final void restoreDefaultValueCallback(Callback<P, T> defaultCallback) {
        if (valueCallback == null) {
            // The caller's reset already invalidated the check. Resolving the default is part of publication.
            valueCallback = defaultCallback;
        }
    }



    private String sceneFileName;

    /**
     * Предоставляется возможность нарисовать часть сцены и отобразить её в основном контроллере лова,
     * предполагается что это JInvTable.
     * Можно не устанавливать, движок сам попытается проверить наличие файла соответствующего энтити
     *
     * @param sceneFileName имя файла сцены
     */
    public void setSceneFileName ( String sceneFileName ) {
        this.sceneFileName = sceneFileName;
    }
    public String getSceneFileName () {
        return sceneFileName;
    }


    /** */
    private String getColumnAsParameter( )
    {
        return getTaskContext().dialect().columnName( getValueColumnName() );
    }

    @SuppressWarnings("unchecked")
    public Callback<P,T> getValueCallback()
    {
        return this.valueCallback;
    }

    /**
     * @return  */
    public Class<? extends P> getEntityClass() {
        return entityClass;
    }

    /**
     * @return  */
    @Override
    public ResourceBundle getResourceBundle( ) {

        ResourceBundle rb = super.getResourceBundle();

        if( rb == null ) {
            rb = ResourceBundleFactory.INSTANCE().getBundle( getEntityClass() );
            setResourceBundle(rb);
        }

        return rb;
    }

    @Override
    protected BiPredicate<T, Boolean> createDefaultCheck() {

        if (usesStockCheck()) {
            if (stockCheck == null) {
                stockCheck = new StockCheck();
            }
            return stockCheck;
        }
        return (value, publish) -> !closed && !installingConfigurator
                && legacyConfiguration(false).test(value, publish);
    }

    private ConfigDataSet legacyConfiguration(boolean refresh) {
        if (configurator == null || refresh) {
            installingConfigurator = true;
            try {
                CheckConfiguration<P> current = checkConfiguration();
                requireOpen();
                if (configurator != null && current.matches(configurator.configuration)) return configurator;
                try {
                    retireConfigurator();
                    requireOpen();
                    configurator = new ConfigDataSet(current);
                } catch (Exception failure) {
                    throw new JInvLovException(failure);
                }
            } finally {
                installingConfigurator = false;
            }
        }
        return configurator;
    }

    private void retireConfigurator() throws Exception {
        ConfigDataSet previous = configurator;
        configurator = null;
        if (previous != null) {
            previous.close();
        }
    }

    final boolean isRetired() {
        return closed;
    }

    private void requireOpen() {
        if (closed) {
            throw new IllegalStateException("LOV is retired");
        }
    }

    @Override
    public void close() throws Exception {
        if (closed) {
            return;
        }
        closed = true;
        ctrl = null;
        retireConfigurator();
        if (stockCheck != null) {
            stockCheck.invalidate();
            if (!stockCheck.checking) {
                stockCheck.releaseDataSet();
            }
        }
    }

    @Override
    Boolean checkConcreteDefault(Object candidate, boolean publish, BiPredicate<T, Boolean> check) {
        return closed || installingConfigurator ? Boolean.FALSE : null;
    }

    public SQLDataSet<P> createDataSet(){

        SQLDataSet<P> tempDataSet = new SQLDataSet<>();
        tempDataSet.setRowClass(getEntityClass());
        tempDataSet.setTaskContext(getTaskContext());
        tempDataSet.setCallbackParameters(getParameters());
        tempDataSet.setWherePredicat(wherePredicate.getValue());
        tempDataSet.setFilter(filterString, true, true);
        tempDataSet.setNativeQueryName( getNativeQueryName() );
        if (getProperty(QUERY_ALIAS_PROPERTY) != null){
            tempDataSet.setQueryAlias((String) getProperty(QUERY_ALIAS_PROPERTY));
        }
        return tempDataSet;

    }

    @Override
    public void onSetLov(IJInvControl ctrl) {
        this.ctrl = ctrl;
    }

    public IJInvControl getControl(){
        return ctrl;
    }


    private void returnBindingsChanged() {
        if (usesStockCheck()) {
            resetDefaultCheckResult();
        }
    }

    private boolean usesStockCheck() {
        // A subclass can supply its own factory, dataset and check predicate.
        return getClass() == JInvEntityLov.class;
    }

    @Override
    public boolean checkAttachedValue(T candidate, boolean publish, java.util.function.BooleanSupplier admitted) {
        if (!usesStockCheck() || !usesDefaultCheck(stockCheck)) {
            return super.checkAttachedValue(candidate, publish, admitted);
        }
        if (closed || !admitted.getAsBoolean()) return false;
        if ((candidate == null || !checkEqualCandidate(candidate, stockCheck)) && Objects.equals(candidate, getValue())) {
            return true;
        }
        getCheck();
        return stockCheck.execute(candidate, publish, false, admitted);
    }

    private boolean usesStockPredicate(BiPredicate<T, Boolean> check) {
        return usesStockCheck() && (check == null || check == stockCheck);
    }

    @Override
    boolean loadExplicitValue(T value, BiPredicate<T, Boolean> check) {
        if (!usesStockPredicate(check)) {
            return false;
        }
        getCheck();
        if (!stockCheck.execute(value, true, true)) {
            throw new JInvLovException(fore.getString("OSHIBKA_PRI_PROVERKE_ZNACHENIYA"));
        }
        return true;
    }

    @Override
    boolean checkEqualCandidate(T candidate, BiPredicate<T, Boolean> check) {
        return usesStockPredicate(check)
                && (!(candidate instanceof String text) || !text.isEmpty());
    }

    @Override
    void resetDefaultCheckResult() {
        if (entityPublication != null) {
            entityPublication.interrupted = true;
        }
        if (stockCheck != null) {
            stockCheck.invalidate();
        }
    }

    private record CheckConfiguration<P>(Class<? extends P> rowClass, TaskContext context,
            SqlDialect dialect, String column, IParameters parameters, String where, String filter,
            String query, String alias) {
        boolean matches(CheckConfiguration<P> other) {
            return other != null && context == other.context && dialect == other.dialect
                    && parameters == other.parameters && rowClass == other.rowClass
                    && Objects.equals(column, other.column) && Objects.equals(where, other.where)
                    && Objects.equals(filter, other.filter) && Objects.equals(query, other.query)
                    && Objects.equals(alias, other.alias);
        }
    }

    private CheckConfiguration<P> checkConfiguration() {
        TaskContext context = getTaskContext();
        SqlDialect dialect = context == null ? null : context.dialect();
        String column = dialect == null ? valueColumnName : dialect.columnName(getValueColumnName());
        Object legacyAlias = getProperty(QUERY_ALIAS_PROPERTY);
        String alias = legacyAlias == null ? getQueryAlias() : (String) legacyAlias;
        return new CheckConfiguration<>(getEntityClass(), context, dialect, column, getParameters(),
                getWherePredicat(), getFilter(), getNativeQueryName(), alias);
    }

    private final class StockCheck implements BiPredicate<T, Boolean> {
        private CheckConfiguration<P> configuration;
        private SQLDataSet<P> ownedDataSet;
        private T checkedValue;
        private boolean checking;
        private boolean interrupted;
        private boolean publicationStarted;
        private boolean publicationComplete;
        private boolean clearing;
        private java.util.function.BooleanSupplier admitted;

        private StockCheck() {
            valueProperty().addListener(observable -> {
                checkedValue = null;
                if (checking && publicationComplete) {
                    invalidate();
                }
                getValue();
            });
            entityValueProperty().addListener(observable -> {
                checkedValue = null;
                getEntityValue();
            });
        }

        private void invalidate() {
            checkedValue = null;
            interrupted |= checking;
        }

        @Override
        public boolean test(T candidate, Boolean publish) {
            return execute(candidate, publish, false);
        }

        private boolean execute(T candidate, Boolean publish, boolean refresh) {
            return execute(candidate, publish, refresh, null);
        }

        private boolean execute(T candidate, Boolean publish, boolean refresh,
                java.util.function.BooleanSupplier admission) {
            if (closed) {
                return false;
            }
            if (entityPublication != null) {
                entityPublication.interrupted = true;
                invalidate();
                return false;
            }
            if (checking) {
                invalidate();
                return false;
            }
            if (refresh && (valueProperty().isBound() || entityValueProperty().isBound())) {
                return false;
            }
            checking = true;
            admitted = admission;
            interrupted = false;
            publicationStarted = false;
            publicationComplete = false;
            try {
                if (!stillAdmitted()) return false;
                if (candidate == null) {
                    return !publish || clear(refresh);
                }

                CheckConfiguration<P> current = checkConfiguration();
                if (!current.matches(configuration) || valueDataSet != ownedDataSet) {
                    replaceDataSet(current);
                }
                if (!stillAdmitted()) {
                    return false;
                }
                if (!refresh && checkedValue != null && checkedValue.equals(candidate)) {
                    return true;
                }
                checkedValue = null;
                ownedDataSet.setParameter("lov_parameter", candidate);
                if (!stillAdmitted()) return false;
                ownedDataSet.executeQuery();
                if (!isCurrent(current) || publicationStarted || ownedDataSet.isEmpty()) {
                    return false;
                }
                if (publish) {
                    P row = ownedDataSet.getRow(0);
                    setEntityValue(row);
                    if (!publicationComplete || !isCurrent(current) || getEntityValue() != row) {
                        return false;
                    }
                    if (mayReuse(current, candidate) && candidate.equals(getValue())) {
                        checkedValue = candidate;
                    }
                }
                return true;
            } catch (InterruptedPublication failure) {
                invalidate();
                return false;
            } catch (Throwable failure) {
                try {
                    releaseDataSet();
                } catch (Throwable closeFailure) {
                    if (closeFailure != failure) {
                        failure.addSuppressed(closeFailure);
                    }
                }
                throw new JInvLovException(failure);
            } finally {
                clearing = false;
                admitted = null;
                checking = false;
                if (closed && ownedDataSet != null) {
                    try {
                        releaseDataSet();
                    } catch (Exception failure) {
                        throw new JInvLovException(failure);
                    }
                }
            }
        }

        private boolean stillAdmitted() {
            return !closed && !interrupted && (admitted == null || admitted.getAsBoolean());
        }

        private boolean isCurrent(CheckConfiguration<P> current) {
            if (!stillAdmitted() || valueDataSet != ownedDataSet) {
                return false;
            }
            // Reading configuration can call a user-supplied TaskContext.
            return current.matches(checkConfiguration()) && stillAdmitted() && valueDataSet == ownedDataSet;
        }

        private boolean clear(boolean refresh) {
            checkedValue = null;
            clearing = refresh;
            if (getEntityValue() != null) {
                publishStockEntity(null, refresh);
            } else if (refresh && getValue() != null) {
                publishStockEntity(null, true);
            } else {
                return true;
            }
            return publicationComplete && stillAdmitted() && getEntityValue() == null;
        }

        private boolean mayReuse(CheckConfiguration<P> current, T candidate) {
            // The installed reader resolves callbacks during binding, including repeated placeholders.
            // Only reuse when the dataset has no external parameter source and the candidate is immutable.
            return current.parameters() == null && current.context() != null
                    && current.context().getClass() == TaskContext.class
                    && (candidate instanceof String || candidate instanceof Long || candidate instanceof Integer
                    || candidate instanceof Short || candidate instanceof Byte || candidate instanceof Boolean);
        }

        private void replaceDataSet(CheckConfiguration<P> current) throws Exception {
            releaseDataSet();

            SQLDataSet<P> next = new SQLDataSet<>();
            try {
                next.setRowClass(current.rowClass());
                next.setTaskContext(current.context());
                next.setCallbackParameters(current.parameters());
                next.setWherePredicat(current.where());
                next.setFilter(current.filter(), true, true);
                next.setNativeQueryName(current.query());
                if (current.alias() != null) {
                    next.setQueryAlias(current.alias());
                }
                next.setDataQueryModeEnum(SINGLE_ROW);
                String sql = next.getSQL();
                if ((sql == null || !sql.contains(":lov_parameter")) && !S.isNullOrEmpty(current.column())) {
                    next.setFilter(current.column() + " = :lov_parameter", true, true);
                }
            } catch (RuntimeException | Error failure) {
                try {
                    next.close();
                } catch (Throwable closeFailure) {
                    if (closeFailure != failure) {
                        failure.addSuppressed(closeFailure);
                    }
                }
                throw failure;
            }
            ownedDataSet = next;
            valueDataSet = next;
            configuration = current;
        }

        private void releaseDataSet() throws Exception {
            SQLDataSet<P> previous = ownedDataSet;
            checkedValue = null;
            configuration = null;
            ownedDataSet = null;
            if (valueDataSet == previous) {
                valueDataSet = null;
            }
            if (previous != null) {
                previous.close();
            }
        }
    }

    private final class ConfigDataSet implements ChangeListener<String>, AutoCloseable {
        private CheckConfiguration<P> configuration;
        private final SQLDataSet<P> owned;
        private boolean reading;
        private boolean retired;

        ConfigDataSet(CheckConfiguration<P> configuration) throws Exception {
            this.configuration = configuration;
            owned = createDataSet();
            try {
                owned.setDataQueryModeEnum(SINGLE_ROW);
                String sql = owned.getSQL();
                if (sql == null || !sql.contains(":lov_parameter")) {
                    String column = getColumnAsParameter();
                    if (!S.isNullOrEmpty(column)) {
                        owned.setFilter(column + " = :lov_parameter", true, true);
                    }
                }
                requireOpen();
            } catch (RuntimeException | Error failure) {
                try {
                    owned.close();
                } catch (Exception cleanup) {
                    if (cleanup != failure) failure.addSuppressed(cleanup);
                }
                throw failure;
            }
            valueDataSet = owned;
            wherePredicate.addListener(this);
        }

        @Override
        public void changed(ObservableValue<? extends String> observable, String oldValue, String newValue) {
            if (!retired) {
                owned.setWherePredicat(newValue);
            }
        }

        boolean test(T candidate, boolean publish) {
            if (retired || reading) {
                return false;
            }
            reading = true;
            try {
                if (candidate == null) {
                    if (publish) setEntityValue(null);
                    return !retired;
                }
                owned.setParameter("lov_parameter", candidate);
                if (retired) return false;
                owned.executeQuery();
                if (retired || owned.isEmpty()) return false;
                if (publish) setEntityValue(owned.getRow(0));
                return !retired;
            } catch (Exception failure) {
                throw new JInvLovException(failure);
            } finally {
                reading = false;
                if (retired) {
                    try {
                        owned.close();
                    } catch (Exception failure) {
                        throw new JInvLovException(failure);
                    }
                }
            }
        }

        @Override
        public void close() throws Exception {
            if (retired) return;
            retired = true;
            wherePredicate.removeListener(this);
            if (valueDataSet == owned) {
                valueDataSet = null;
            }
            if (!reading) {
                owned.close();
            }
        }
    }
}
