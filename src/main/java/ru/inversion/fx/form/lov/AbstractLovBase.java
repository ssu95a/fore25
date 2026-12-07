package ru.inversion.fx.form.lov;

import javafx.beans.property.*;
import javafx.util.Pair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.inversion.dataset.IParameters;
import ru.inversion.dataset.ParametersByIndex;
import ru.inversion.dataset.ParametersByName;
import ru.inversion.fx.app.AppException;
import ru.inversion.fx.app.BaseApp;
import ru.inversion.fx.app.Tags;
import ru.inversion.fx.app.es.JInvErrorService;
import ru.inversion.fx.form.controls.IBaseControl;
import ru.inversion.utils.S;

import java.lang.invoke.MethodHandles;
import java.util.HashMap;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.function.BiPredicate;

/**
 *
 * @author ssu
 */
public abstract class AbstractLovBase<T> implements ILov<T> {

    /** */
    final static protected Logger logger = LoggerFactory.getLogger( MethodHandles.lookup().lookupClass() );

    /** */
    final static protected ResourceBundle fore = ResourceBundle.getBundle("fore");

    /** */
    public static final String SKIP_FILTER_STRING = "skip_filter_string";

    /** */
    protected static int SMALL_LOV_MAX_ROWS_COUNT = 25;

    static {
        try {
            SMALL_LOV_MAX_ROWS_COUNT = BaseApp.APP().getViewPrefService().getLovSmallCountRows();
        } catch( AppException ex ) {
            logger.error( Tags.PRODUCT_LABEL + "Ошибка при инициализации 'SMALL_LOV_MAX_ROWS_COUNT'", ex );
        }
    }

    /**
     * Меленький лов
     */
    private BooleanProperty smallLovProperty;

    public BooleanProperty smallLovProperty( ) {
        if (smallLovProperty == null) {
            smallLovProperty = new SimpleBooleanProperty(this, "smallLov");
        }
        return smallLovProperty;
    }
    public boolean isSmallLov() {
        return smallLovProperty != null && smallLovProperty.get();
    }

    private ObjectProperty< IBaseControl > controlForProperty;

    public ObjectProperty< IBaseControl > controlForProperty() {
        if( controlForProperty == null )
            controlForProperty = new SimpleObjectProperty<>();
        return controlForProperty;
    }
    public IBaseControl getControlFor() {
        return controlForProperty == null ? null : controlForProperty.get();
    }
    public void setControlFor( IBaseControl controlFor ) {
        this.controlForProperty().set(controlFor);
    }

    /** */
    static private class LOVParameters implements IParameters {

        final private IParameters parameters;

        public LOVParameters( IParameters parameters ) {
            this.parameters = parameters;
        }
        @Override
        public boolean hasParameter( String parameterName ) {
            if( "lov_parameter".equals(parameterName) )
                return false;
            return parameters.hasParameter(parameterName);
        }
        @Override
        public boolean hasParameter( int parameterIndex ) {
            return parameters.hasParameter(parameterIndex);
        }
        @Override
        public Object getParameter(String parameterName) {
            return parameters.getParameter(parameterName);
        }
        @Override
        public Object getParameter(int parameterIndex) {
            return parameters.getParameter(parameterIndex);
        }
        @Override
        public void setParameter(int parameterIndex, Object value) {
            parameters.setParameter(parameterIndex, value);
        }
        @Override
        public void setParameter(String parameterName, Object value) {
            parameters.setParameter(parameterName, value);
        }
    }

    // Получение заголовка для LOV
    private StringProperty title;
    private String initialTitle;

    private String displayTitle(String rawTitle) {
        if (S.isNotNullOrEmpty(rawTitle)) {
            return rawTitle;
        }
        ResourceBundle rb = getResourceBundle();
        if (rb != null && rb.containsKey("LOV_TITLE")) {
            String localized = rb.getString("LOV_TITLE");
            if (!"LOV_TITLE".equals(localized)) {
                return localized;
            }
        }
        return fore.getString("VYBOR_IZ_SPISKA");
    }

    /** */
    protected final ObjectProperty<T> value = new SimpleObjectProperty<>( this, "value" );

    private IParameters             parameters;
    private BiPredicate<T, Boolean> fnCheck;
    private ResourceBundle          bundle;
    private Map<String,Object>      properties;

    /** */
    public ObjectProperty<T> valueProperty() { return value; }

    public final void setValue(T value) {
        if (!loadExplicitValue(value, fnCheck)) {
            valueProperty().set(value);
        }
    }

    final void completeSingleChoice(T chosen, java.util.function.BiConsumer<Boolean, ILov<T>> completion,
            java.util.function.BooleanSupplier admission) {
        boolean accepted = chosen != null && (admission == null || admission.getAsBoolean());
        if (accepted) {
            setValue(chosen);
        }
        if (completion != null) {
            completion.accept(accepted && (admission == null || admission.getAsBoolean()), this);
        }
    }

    boolean loadExplicitValue(T value, BiPredicate<T, Boolean> check) {
        return false;
    }
    @Override
    public final T getValue( ) { return valueProperty( ).get( ); }

	/** Заголовок LOV */
    public final StringProperty titleProperty() {
        if (title == null) {
            title = new SimpleStringProperty(this, "title", initialTitle) {
                @Override
                public String get() {
                    return displayTitle(super.get());
                }
            };
            initialTitle = null;
        }
        return title;
    }

    public final String getTitle() {
        return title == null ? displayTitle(initialTitle) : title.get();
    }

    public final void setTitle(String value) {
        if (title == null) {
            initialTitle = value;
        } else {
            title.set(value);
        }
    }

    public final AbstractLovBase< T > title( String v ) { setTitle(v); return this; }

    /** */
    public void setResourceBundle( ResourceBundle bundle ) {
        this.bundle = bundle;
    }

    public void setSkipFilterString ( boolean val ) {
        setProperty (AbstractLovBase.SKIP_FILTER_STRING, val);
    }
    public boolean isSkipFilterString () {
        Object o = getProperty (AbstractLovBase.SKIP_FILTER_STRING);
        return o != null && (Boolean) o;
    }

    public ResourceBundle getResourceBundle( ) {
        return bundle;
    }

    /** */
	public void setParameters( IParameters p ) {
		if( p == null || ( p instanceof LOVParameters ) )
            this.parameters = p;
        else
            this.parameters = new LOVParameters(p);
	}
	public IParameters getParameters( ) {
		return parameters;
	}

    /** */
	public void setParameters( ParametersByIndex pi ) {
        setParameters((IParameters)pi);
	}
	public void setParameters( ParametersByName pn ) { setParameters((IParameters)pn); }
    public AbstractLovBase<T> parameters( ParametersByName pn ) { setParameters(pn); return this; }

    /** */
    @Override
    public boolean checkValue( T value ) {
        return checkValue( value, true );
    }
    /** */
    public boolean checkValue( T value, boolean doSetValue ) {

        Boolean concrete = checkConcreteDefault(value, doSetValue, fnCheck);
        if (concrete != null) {
            return concrete;
        }

        if (value != null && checkEqualCandidate(value, fnCheck)) {
            return getCheck().test(value, doSetValue);
        }

        // Если значение для проверки не совпадает с текущим значением, то проверяем
        if( getValue()!=null && !getValue().equals(value) )
        {
             return getCheck().test(value, doSetValue);
        }else if(getValue()==null && value!=null) {
             return getCheck().test(value, doSetValue);
        }
        return true;
    }

    /** Validates for an attachment that can be retired by synchronous callbacks. */
    public boolean checkAttachedValue(T candidate, boolean publish, java.util.function.BooleanSupplier admission) {
        return admission.getAsBoolean() && checkValue(candidate, publish) && admission.getAsBoolean();
    }

    interface StartupAdmission extends java.util.function.BooleanSupplier {
        void beginScalarWrite();
        void endScalarWrite();
    }

    boolean checkEqualCandidate(T candidate, BiPredicate<T, Boolean> check) {
        return false;
    }

    Boolean checkConcreteDefault(Object candidate, boolean publish, BiPredicate<T, Boolean> check) {
        return null;
    }

    final boolean usesDefaultCheck(BiPredicate<T, Boolean> defaultCheck) {
        return fnCheck == null || fnCheck == defaultCheck;
    }

    void resetDefaultCheckResult() {
    }

    /** */
    protected BiPredicate<T, Boolean> createDefaultCheck( ) {
        return (candidate, doSetValue) -> {
            if (Boolean.TRUE.equals(doSetValue)) {
                setValue(candidate);
            }
            return true;
        };
    }

    /** */
    public void setCheck( BiPredicate<T, Boolean> fnCheck ) {
        resetDefaultCheckResult();
        this.fnCheck = fnCheck;
    }

    /** */
    public BiPredicate<T, Boolean> getCheck() {
        if( fnCheck == null ) {
            fnCheck = createDefaultCheck( );
        }
        return fnCheck;
    }

    /** */
    public void setProperty( String property, Object value ) {
        if( properties == null )
            properties = new HashMap<>();
        properties.put(property, value);
    }

    /** */
    public Object getProperty( String property ) {
        return properties == null ? null : properties.get( property );
    }

    protected Integer getMaxCountRow() {
        return SMALL_LOV_MAX_ROWS_COUNT;
    }


    /**
     * Координаты относительно TextField
     */
    private Pair<Integer,Integer> position;

    /**
     * Установка позиции окна для маленького лова
     * @param x
     * @param y
     */
    public void setPosition(int x, int y) {
        this.position = new Pair<>(x,y);
    }

    /**
     * Получение позиции окна для маленткого лова
     * @return
     */
    public Pair<Integer,Integer> getPosition(){
        return position;
    }

}

