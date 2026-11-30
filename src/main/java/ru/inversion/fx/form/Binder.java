package ru.inversion.fx.form;
import javafx.beans.Observable;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.Property;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Control;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextInputControl;
import javafx.util.StringConverter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.inversion.dataset.IDataSet;
import ru.inversion.db.entity.CheckPattern;
import ru.inversion.db.entity.CheckPatterns;
import ru.inversion.fx.app.Tags;
import ru.inversion.fx.app.es.JInvErrorService;
import ru.inversion.fx.form.controls.*;
import ru.inversion.fx.form.controls.IValidatableControl.RequiredStateEnum;
import ru.inversion.fx.form.controls.choicebox.DSChoiceBoxAdapter;
import ru.inversion.fx.form.controls.combobox.DSComboBoxAdapter;
import ru.inversion.fx.form.lov.AbstractLovBase;
import ru.inversion.fx.form.lov.JInvEntityLov;
import ru.inversion.fx.form.valid.*;
import ru.inversion.fx.form.valid.validators.LengthValidator;
import ru.inversion.fx.form.valid.validators.LovValidator;
import ru.inversion.fx.form.valid.validators.PatternValidator;
import ru.inversion.meta.IEntityProperty;
import ru.inversion.tc.TaskContext;
import ru.inversion.utils.S;
import ru.inversion.utils.U;
import ru.inversion.utils.converter.TypeConverter;
import ru.inversion.utils.scheck.JInvStringWorkerException;

import java.lang.annotation.Annotation;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Function;

import static ru.inversion.fx.form.AbstractBaseController.FormModeEnum.VM_EDIT;
import static ru.inversion.fx.form.AbstractBaseController.FormModeEnum.VM_INS;
import static ru.inversion.fx.form.valid.ValidMan.CONTROL_INTERNAL_VALIDATOR_CLASSES;

/**
 *
 * @author ssu @
 */
public class Binder {

    private static final Logger logger = LoggerFactory.getLogger(Binder.class);

    private static final ResourceBundle bundle = ResourceBundle.getBundle("fore");

    /** */
    public static void bind( IFXEntity fxEntity, List<? extends Node> controlList, AbstractBaseController ctrl) throws Exception {

        bind(fxEntity, controlList, ctrl, null);
    }

    static void bind(IFXEntity fxEntity, List<? extends Node> controlList, AbstractBaseController ctrl,
                     ManagedBindings managed) throws Exception {
        if (managed != null) {
            if (managed.retired) {
                throw new IllegalStateException("Managed binding owner is retired");
            }
            if (managed.installing) {
                throw new IllegalStateException("Reentrant managed binding");
            }
            managed.installing = true;
        }
        try {
            bindControls(fxEntity, controlList, ctrl, managed);
            if (managed != null && controlList != null && fxEntity != null) {
                managed.detachAbsentControls(controlList);
            }
        } finally {
            if (managed != null) {
                managed.installing = false;
            }
        }
    }

    private static void bindControls(IFXEntity fxEntity, List<? extends Node> controlList,
                                     AbstractBaseController ctrl, ManagedBindings managed) throws Exception {
        final List<Exception> listException = new ArrayList<>();

        if( !U.containsNull( controlList, fxEntity ) )
        {
            controlList.stream().filter((t) -> (t != null)).forEach((t) -> {
                try {
                    if (managed == null || !managed.bind(ctrl, fxEntity, t)) {
                        bindControl(ctrl, fxEntity, t, managed != null);
                    }
                } catch (Exception ex) {
                    listException.add(ex);
                }
            });
        }

        bindNonControlComponent( fxEntity, ctrl );

        if( !listException.isEmpty() ) {
            throw new Exception( bundle.getString("OSHIBKA_PRI_SVYAZYVANII_COMPONENTA_I_POLYA_IS_ZAPROSE"), listException.get(0) );
        }
    }

    /** Form-scoped storage for opted-in direct links. */
    static final class ManagedBindings {
        private static final Object LEGACY_VALUE_LINK = new Object();
        private final Map<Control, DirectLink> links = new IdentityHashMap<>();

        /**
         * The form affirms that no other caller attaches or detaches the same property pair.
         */
        private boolean installing;
        private boolean retired;

        boolean bind(AbstractBaseController<?> controller, IFXEntity<?> entity, Node node) {
            if (!(node instanceof JInvValueField<?> field)) {
                return false;
            }
            if (field.getProperties().containsKey(LEGACY_VALUE_LINK)) {
                return false;
            }
            DirectLink previous = links.get(field);
            if (field.getLOV() != null ||
                    S.isNotNullOrEmpty(field.getLovClassName())) {
                if (previous != null) {
                    throw new IllegalStateException("Managed binding cannot switch to a LOV route");
                }
                return false;
            }
            String name = Controls.getFieldNameFromControl(field);
            if (S.isNullOrEmpty(name)) {
                if (previous != null) {
                    links.remove(field);
                    previous.detach();
                    return true;
                }
                return false;
            }
            Property<?> model = entity.getProperty(name);
            IEntityProperty descriptor = entity.getPropertyDescriptor(name);
            if (descriptor == null || descriptor.getAnnotation(CheckPattern.class) != null ||
                    descriptor.getAnnotation(CheckPatterns.class) != null) {
                if (previous != null) {
                    throw new IllegalStateException("Managed binding cannot switch to a legacy route");
                }
                return false;
            }
            Property<?> endpoint = field.bindingProperty();
            if (endpoint != field.valueProperty()) {
                if (previous != null) {
                    throw new IllegalStateException("Managed endpoint changed to an unsupported property");
                }
                return false;
            }
            if (previous != null && previous.endpoint == endpoint && previous.model == model &&
                    previous.descriptor == descriptor) {
                return true;
            }
            if (endpoint == model || endpoint.isBound() || model.isBound()) {
                throw new IllegalStateException("Managed binding requires distinct writable endpoints");
            }

            List<Validator> validators = new ArrayList<>(getInternalValidatorsFromControl(field));
            if (descriptor.getLength() > 0) {
                validators.add(new LengthValidator(descriptor.getLength()));
            }
            DirectLink next = new DirectLink(field, endpoint, model, descriptor, controller.getValidMan(), validators);
            if (previous != null) {
                previous.detach();
                links.remove(field);
            }
            try {
                next.attach();
                if (retired) {
                    next.detach();
                    throw new IllegalStateException("Managed binding owner retired during installation");
                }
                links.put(field, next);
            } catch (RuntimeException | Error failure) {
                if (previous != null && !retired) {
                    try {
                        previous.attach();
                        links.put(field, previous);
                    } catch (RuntimeException | Error restoreFailure) {
                        failure.addSuppressed(restoreFailure);
                    }
                }
                throw failure;
            }
            return true;
        }

        void detachAbsentControls(List<? extends Node> controls) {
            if (links.isEmpty()) {
                return;
            }
            List<DirectLink> detached = null;
            for (Iterator<DirectLink> iterator = links.values().iterator(); iterator.hasNext();) {
                DirectLink link = iterator.next();
                boolean present = false;
                for (Node control : controls) {
                    if (control == link.field) {
                        present = true;
                        break;
                    }
                }
                if (!present) {
                    iterator.remove();
                    if (detached == null) {
                        detached = new ArrayList<>();
                    }
                    detached.add(link);
                }
            }
            if (detached != null) {
                releaseLinks(detached.iterator());
            }
        }

        void close() {
            retired = true;
            releaseLinks(links.values().iterator());
        }

        private static void releaseLinks(Iterator<DirectLink> iterator) {
            RuntimeException failure = null;
            while (iterator.hasNext()) {
                DirectLink link = iterator.next();
                iterator.remove();
                try {
                    link.detach();
                } catch (RuntimeException ex) {
                    if (failure == null) {
                        failure = ex;
                    } else {
                        failure.addSuppressed(ex);
                    }
                }
            }
            if (failure != null) {
                throw failure;
            }
        }
    }

    private static final class DirectLink {
        private final JInvValueField<?> field;
        private final Property<?> endpoint;
        private final Property<?> model;
        private final IEntityProperty descriptor;
        private final ValidMan manager;
        private final List<Validator> validators;
        private ObjectProperty<RequiredStateEnum> requiredState;
        private ChangeListener<RequiredStateEnum> requiredListener;
        private Runnable releaseValidators;
        private boolean linked;

        DirectLink(JInvValueField<?> field, Property<?> endpoint, Property<?> model, IEntityProperty descriptor,
                   ValidMan manager, List<Validator> validators) {
            this.field = field;
            this.endpoint = endpoint;
            this.model = model;
            this.descriptor = descriptor;
            this.manager = manager;
            this.validators = validators;
        }

        @SuppressWarnings({"rawtypes", "unchecked"})
        void attach() {
            try {
                ((Property) endpoint).bindBidirectional(model);
                linked = true;
                if (manager != null) {
                    requiredState = field.requiredStateProperty();
                    updateRequired(requiredState.get());
                    requiredListener = (observable, previous, state) -> updateRequired(state);
                    requiredState.addListener(requiredListener);
                    releaseValidators = manager.registerBinderValidators(field, validators);
                }
            } catch (RuntimeException | Error failure) {
                try {
                    detach();
                } catch (RuntimeException | Error cleanupFailure) {
                    failure.addSuppressed(cleanupFailure);
                }
                throw failure;
            }
        }

        private void updateRequired(RequiredStateEnum state) {
            manager.setBinderRequired(field, state == RequiredStateEnum.REQUIRED ||
                    (state == RequiredStateEnum.MODEL && descriptor.isRequired()));
        }

        @SuppressWarnings({"rawtypes", "unchecked"})
        void detach() {
            try {
                if (requiredState != null) {
                    if (requiredListener != null) {
                        requiredState.removeListener(requiredListener);
                    }
                    requiredListener = null;
                    requiredState = null;
                    manager.setBinderRequired(field, false);
                }
            } finally {
                try {
                    if (releaseValidators != null) {
                        Runnable release = releaseValidators;
                        releaseValidators = null;
                        release.run();
                    }
                } finally {
                    if (linked) {
                        linked = false;
                        ((Property) endpoint).unbindBidirectional(model);
                    }
                }
            }
        }
    }
    /** */
    private static <P> void bindControl(AbstractBaseController<P> formController, IFXEntity<P> fxEntity, Node node,
                                       boolean managedForm)
            throws Exception
    {
        if (node instanceof JInvValueField) {
            bindValueControl(formController, fxEntity, (JInvValueField<?>) node, managedForm);
        } else if (node instanceof DatePicker) {
            bindDatePicker(formController, fxEntity, (DatePicker) node);
        } else if (node instanceof CheckBox) {
            bindCheckBox(formController, fxEntity, (CheckBox) node);
        } else if (node instanceof TextInputControl) {
            bindTextField(formController, fxEntity, (TextInputControl) node);
        } else if (node instanceof JInvComboBox) {
            bindComboBox( formController, fxEntity, (JInvComboBox) node );
        } else if (node instanceof JInvChoiceBox) {
            bindChoiceBox(fxEntity, (JInvChoiceBox) node);
        } else if (node instanceof JInvListView) {
            bindListView(formController, fxEntity, (JInvListView) node);
        }
    }

    /** */
    private static <P> void bindValueControl(AbstractBaseController<P> ctrl, IFXEntity<P> fxEntity,
                                            JInvValueField<?> control, boolean managedForm)
            throws Exception
    {
        final String fieldName = Controls.getFieldNameFromControl(control);

        if( !S.isNullOrEmpty(fieldName) )
        {
            control.valueProperty().bindBidirectional( fxEntity.getProperty(fieldName) );
            if (managedForm) {
                // The legacy pair remains even if subsequent LOV or validation setup fails.
                control.getProperties().put(ManagedBindings.LEGACY_VALUE_LINK, true);
            }
            generateLov( control, ctrl.getTaskContext() );
            connectValidMan( ctrl, fxEntity.getPropertyDescriptor(fieldName), control  );
        }
        else
            generateLov( control, ctrl.getTaskContext() );
    }

    /** */
    static final private class TFSCnv extends StringConverter< Object > {

        static final private TFSCnv instance = new TFSCnv();

        @Override
        public String toString( Object v ) {

            if( v != null && v.getClass().isEnum() )
                return v.toString();

            return TypeConverter.convert( v, String.class );
        }

        @Override
        public Object fromString( String s ) {
            return s;
        }
    }

    /** */
    private static <P> void bindTextField( AbstractBaseController<P> ctrl, IFXEntity<P> fxEntity, TextInputControl control ) throws Exception
    {
        final String fieldName = Controls.getFieldNameFromControl(control);

        if( !S.isNullOrEmpty(fieldName) )
        {
            control.textProperty().bindBidirectional( fxEntity.getProperty(fieldName), TFSCnv.instance );

            if( control instanceof ILovValueControl )
                generateLov( (ILovValueControl)control, ctrl.getTaskContext() );

            connectValidMan(ctrl, fxEntity.getPropertyDescriptor(fieldName), control);
        }
        else
        if( control instanceof ILovValueControl )
            generateLov( (ILovValueControl)control, ctrl.getTaskContext() );

    }

    /**
     */
    private static void bindCheckBox(AbstractBaseController dialogController, IFXEntity fxEntity, CheckBox control) throws Exception {

        String fieldName = Controls.getFieldNameFromControl(control);

        if (!S.isNullOrEmpty(fieldName)) {

            try {

                if (control instanceof JInvCheckBoxString) {
                    ((JInvCheckBoxString) control).valueProperty().bindBidirectional(fxEntity.getProperty(fieldName));
                } else {
                    control.selectedProperty().bindBidirectional(fxEntity.getProperty(fieldName));
                }

                connectValidMan(dialogController, fxEntity.getPropertyDescriptor(fieldName), control);

            } catch (Throwable th) {
                throw new RuntimeException(Tags.PRODUCT_LABEL + "Error on bindCheckBox for field '" + fieldName + "'", th);
            }
        }
    }

    /**
     */
    private static void bindDatePicker(AbstractBaseController dialogController, IFXEntity fxEntity, DatePicker control) throws JInvStringWorkerException, NoSuchMethodException {
        String fieldName = Controls.getFieldNameFromControl(control);
        if (!S.isNullOrEmpty(fieldName)) {

            IEntityProperty descriptor = fxEntity.getPropertyDescriptor(fieldName);
            if (descriptor != null && descriptor.getType() != null && !(descriptor.getType().equals(LocalDate.class) || descriptor.getType().equals(LocalDateTime.class))) {
                throw new RuntimeException("Некорректный тип в модели при использовании календаря " + descriptor.getType());
            }

            if (control instanceof JInvCalendarTime) {
                ((JInvCalendarTime) control).dateTimeValueProperty().bindBidirectional(fxEntity.getProperty(fieldName));
            } else {
                control.valueProperty().bindBidirectional(fxEntity.getProperty(fieldName));
                control.valueProperty().addListener(new ValidInvalidationListener(control));
            }
            connectValidMan(dialogController, fxEntity.getPropertyDescriptor(fieldName), control);
        }
    }

    /**
     */
    public static <T, P> void bindComboBox(JInvComboBox<T, P> comboBox, IDataSet<T> dataSet, IFXEntity fxEntity, Function<T, P> valueGetter) throws Exception {
        DSComboBoxAdapter a = new DSComboBoxAdapter(dataSet, comboBox, fxEntity, valueGetter);
    }

    public static void connectValidMan(AbstractBaseController dialogController, IEntityProperty pd, Control control) {

        if (U.containsNull(dialogController, dialogController.getValidMan(), pd)) {
            return;
        }

        if (!(control instanceof IValidatableControl)) {
            return;
        }

        ValidMan validMan = dialogController.getValidMan();

//        if (control instanceof IStateControl) {
//            validMan.addValueControl((IStateControl) control);
//        }

        List<Validator> listValidators = new ArrayList<>();

        List<CheckPattern> checkPatternList = new ArrayList<>();

        Annotation annotationPattern = pd.getAnnotation( CheckPattern.class );
        if( annotationPattern != null )
            checkPatternList.add( (CheckPattern) annotationPattern );

        Annotation annotationPatterns = pd.getAnnotation( CheckPatterns.class );
        if(annotationPatterns != null)
            checkPatternList.addAll( Arrays.asList(((CheckPatterns) annotationPatterns).value()) );

        if( !checkPatternList.isEmpty() ){

            for( CheckPattern cp : checkPatternList) {

                //Использовать ли хранимые паттерны из StringWorker'а
                boolean useStoredPatterns = /*cp.pattern().isEmpty() &&*/ !cp.id().isEmpty();
                String pattern = useStoredPatterns ? cp.id() : cp.pattern();

                String errorMes = null;//JInvValidLocalized.getLocalMessage("REGEX_PATTERN_NOT_MATCHED");
                //Использовать ли своё сообщение об ошибке
                final boolean useBundleErrors = S.isNotNullOrEmpty(cp.descr_key()) && S.isNotNullOrEmpty(cp.descr_bundle());

                if( useBundleErrors)
                {
                    final ResourceBundle bundle = ResourceBundle.getBundle(cp.descr_bundle());

                    if (bundle != null && S.isNotNullOrEmpty(bundle.getString(cp.descr_key())))
                    {
                        final String description = bundle.getString(cp.descr_key());
                        errorMes = description;
                    }
                }

                if (S.isNotNullOrEmpty(pattern)) {
                    listValidators.add(new PatternValidator(pattern, cp.group(), useStoredPatterns, errorMes, cp.descr_key()));
                }
            }
            if (control instanceof IJInvControl) {
                IJInvControl ijInvControl = ((IJInvControl) control);
                ijInvControl.setToolTipText(((PatternValidator)listValidators.get(0)).getDescription());
                ijInvControl.setProperty(ValidMan.CONTROL_CHECK_PATTERN, ((PatternValidator)listValidators.get(0)).getDescr_key());
            }
        }
        listValidators.addAll(getInternalValidatorsFromControl(control));

        if (control instanceof JInvTextField) {

            JInvTextField textField = (JInvTextField) control;
            if (textField.isValidateFromLOV() && textField.getLOV() != null) {
                listValidators.add(new LovValidator(textField));
            }
        }

        IValidatableControl validatableControl = (IValidatableControl) control;
        RequiredStateEnum required = validatableControl.getRequiredState();
        switch (required) {
            case MODEL: {
                if (pd.isRequired()) {
                    validMan.addRequiredControl(control);
                }
            }
            break;
            case REQUIRED:
                validMan.addRequiredControl(control);
                break;
        }
        ObjectProperty<RequiredStateEnum> requiredStateProperty = validatableControl.requiredStateProperty();
        requiredStateProperty.addListener((ObservableValue<? extends RequiredStateEnum> ov, RequiredStateEnum t, RequiredStateEnum newValue) -> {
            try {
                switch (newValue) {
                    case MODEL: {
                        if (pd.isRequired()) {
                            validMan.addRequiredControl(control);
                            if (U.in(dialogController.getFormMode(), VM_INS, VM_EDIT)) {
                                validMan.getDecorator().markAndTrack(control, MarkType.REQUIRED );
                            }
                        }
                    }
                    break;
                    case REQUIRED:
                        validMan.addRequiredControl(control);
                        if (U.in(dialogController.getFormMode(), VM_INS, VM_EDIT)) {
                            validMan.getDecorator().markAndTrack(control, MarkType.REQUIRED );
                        }
                        break;
                    case NOT_REQUIRED: {
                        validMan.removeRequiredControl(control);
                        validMan.getDecorator().unmarkAndUntrack(MarkType.REQUIRED, control);
                    }
                    break;

                }
            } catch (Throwable ex) {
                JInvErrorService.handleException("", ex);
            }

        });

        //Валидатор на длину добавляется только если валидаторов на паттерн нету
        if ( pd.getLength() > 0 ) {
            listValidators.add(new LengthValidator(pd.getLength()));
        }

        if (!listValidators.isEmpty()) {
            validMan.getValidators( control ).addAll(listValidators);
        }
    }

    private static <T, R> void bindComboBox( AbstractBaseController dialogController, IFXEntity fxEntity, JInvComboBox<T, R> cb ) {

        String fieldName = cb.getFieldName();

        if (!U.containsNull(fieldName, fxEntity)) {

            if (cb.getValueFactory() != null) {

                bindMappedSelection(fxEntity, fieldName, cb.valueProperty(), observable -> {
                    Function<T, R> valueFactory = cb.getValueFactory();
                    fxEntity.getProperty(fieldName).setValue(valueFactory.apply((T) ((ObjectProperty) observable).get()));
                }, cb::setSelectedValue);

            } else {
                cb.valueProperty().bindBidirectional(fxEntity.getProperty(fieldName));
            }

            if (fxEntity.getProperty(fieldName) != null && fxEntity.getProperty(fieldName).getValue() != null) {
                cb.setSelectedValue((R) fxEntity.getProperty(fieldName).getValue());
            }
            connectValidMan(dialogController, fxEntity.getPropertyDescriptor(fieldName), cb);
        }
    }

    private static <T> void bindListView(AbstractBaseController dialogController, IFXEntity fxEntity, JInvListView<T> cb) {

        String fieldName =cb.getFieldName();
        if (!U.containsNull(fieldName, fxEntity)) {
            if (cb.getValueFactory() != null) {

                cb.valueProperty().addListener((Observable observable) -> {
                    Function<T, T> valueFactory = cb.getValueFactory();
                    fxEntity.getProperty(fieldName).setValue(valueFactory.apply((T) ((ObjectProperty) observable).get()));

                });

                fxEntity.getProperty(fieldName).addListener((ObservableValue observable, Object oldValue, Object newValue) -> {
                    cb.setSelectedValue((T) newValue);
                });
            } else {
                cb.valueProperty().bindBidirectional(fxEntity.getProperty(fieldName));
            }

            if (fxEntity.getProperty(fieldName) != null && fxEntity.getProperty(fieldName).getValue() != null) {
                cb.setSelectedValue((T) fxEntity.getProperty(fieldName).getValue());
            }

            connectValidMan(dialogController, fxEntity.getPropertyDescriptor(fieldName), cb);
        }
    }

    private static <T, R> void bindMappedSelection(IFXEntity<?> entity, String fieldName, ObjectProperty<T> selection,
                                                    Consumer<Observable> writeSelection, Consumer<R> selectKey) {
        selection.addListener((Observable observable) -> writeSelection.accept(observable));
        entity.<R>getProperty(fieldName).addListener((observable, oldValue, newValue) -> selectKey.accept(newValue));
    }

    public static <T, P> void bindChoiceBox(JInvChoiceBox<T, P> choiceBox, IDataSet<T> dataSet, IFXEntity fxEntity, Function<T, P> valueGetter) throws Exception {
        DSChoiceBoxAdapter a = new DSChoiceBoxAdapter(dataSet, choiceBox, fxEntity, valueGetter);
    }

    private static <T, R> void bindChoiceBox(IFXEntity fxEntity, JInvChoiceBox<T, R> cb) {
        String fieldName = cb.getFieldName();
        if (!U.containsNull(fieldName, fxEntity)) {

            if (cb.getValueFactory() != null) {

                bindMappedSelection(fxEntity, fieldName, cb.valueProperty(), observable -> {
                    Function<T, R> valueFactory = cb.getValueFactory();
                    T value = cb.getValue();
                    fxEntity.getProperty(fieldName).setValue(value == null ? null : valueFactory.apply(value));
                }, cb::setSelectedValue);

            } else {
                cb.valueProperty().bindBidirectional(fxEntity.getProperty(fieldName));
            }

            if (fxEntity.getProperty(fieldName) != null && fxEntity.getProperty(fieldName).getValue() != null) {
                cb.setSelectedValue((R) fxEntity.getProperty(fieldName).getValue());
            }
        }
    }

    /** */
    public static void generateLov( ILovValueControl control, TaskContext tc ) throws ClassNotFoundException {

        if( control instanceof JInvTextField )
        {
            final JInvTextField field = (JInvTextField) control;

            if( field.getLOV() == null && field.getLovClassName() != null && !field.getLovClassName().trim().isEmpty() ) {
                final AbstractLovBase<?> lov = JInvEntityLov.generateLov( field, tc, null );
                field.setLOV(lov);
            }
        }
    }

    /**
     * Связывание прикладных компонентов, которые есть на contentPane
     *
     * @param fxEntity
     * @param dialogController
     */
    private static void bindNonControlComponent(IFXEntity fxEntity, AbstractBaseController dialogController) {

        if (!U.containsNull(fxEntity, dialogController)) {

            List<Object> listNonControlComponents = Controls.findNonControlComponents(dialogController.getContentPane());
            listNonControlComponents.forEach((Object t) -> {
                if (t instanceof JInvRadioGroup) {
                    JInvRadioGroup group = ((JInvRadioGroup) t);

                    String fieldName = group.getFieldName();
                    Class clazz = fxEntity.getPropertyDescriptor(fieldName).getType();

                    group.valueProperty().bindBidirectional(fxEntity.getProperty(fieldName), new TypeStringConverter(clazz));

                    //чтобы не ругаться до привязки всех кнопок
                    group.setInitialized(true);
                }
            });

        }
    }

    public static Collection<Validator> getInternalValidatorsFromControl(Control control) {
        List<Validator> result = new ArrayList<>();

        if (control != null
                && control.getProperties().getOrDefault(CONTROL_INTERNAL_VALIDATOR_CLASSES, null) != null
                && control.getProperties().getOrDefault(CONTROL_INTERNAL_VALIDATOR_CLASSES, null) instanceof List) {

            List<Class> listClasses = (List<Class>) control.getProperties().getOrDefault(CONTROL_INTERNAL_VALIDATOR_CLASSES, null);
            listClasses.forEach(new Consumer<Class>() {
                @Override
                public void accept(Class t) {

                    try {
                        Object instance = t.getConstructor(Control.class).newInstance(control);
                        if (instance instanceof Validator) {
                            result.add((Validator) instance);
                        }
                    } catch (Throwable ex) {
                        Object instance;
                        try {
                            instance = t.newInstance();
                            if (instance instanceof Validator) {
                                result.add((Validator) instance);
                            }
                        } catch (Throwable ex1) {
                            logger.error("Error while getInternalValidatorsFromControl", ex1);
                        }

                    }
                }
            });
        }
        return result;
    }
}
