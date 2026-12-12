package ru.inversion.fx.form.controls.treetableex;

import javafx.application.Platform;
import javafx.scene.control.Control;
import javafx.util.Callback;
import ru.inversion.dataset.fx.DSControlAdapter;
import ru.inversion.dataset.fx.DSFXAdapter;
import ru.inversion.fx.app.BaseApp;
import ru.inversion.fx.form.FXFormLauncher;
import ru.inversion.fx.form.ViewContext;
import ru.inversion.fx.form.controls.Controls;
import ru.inversion.fx.form.controls.IFilterControl;
import ru.inversion.fx.form.controls.JInvRadioGroup;
import ru.inversion.meta.EntityMetadataFactory;
import ru.inversion.meta.IEntityProperty;
import ru.inversion.tds.*;
import ru.inversion.utils.Pair;
import ru.inversion.utils.S;
import ru.inversion.utils.Tags;


import java.util.*;

import static ru.inversion.fx.form.AbstractBaseController.FormModeEnum.VM_SHOW;


/** */
public class TSControlAdapter<P>
        implements ITreeDataSetItemListener<P>, ITreeDataSetNavigationListener<P>, AutoCloseable {

    /**
     * impl
     */
    private static class EntityPropertyCallback<P> implements Callback<P, Object> {
        /** */
        final private IEntityProperty<P,?> ep;
        /** */
        public EntityPropertyCallback(IEntityProperty<P,?> ep) {
            this.ep = ep;
        }
        /** */
        @Override
        public Object call(P pojo) {
            return pojo == null ? null : ep.invokeGetter(pojo);
        }
    }

    protected volatile ITreeDataSet<P> treeDataSet;
    private volatile long revision;
    private long fxEvent;
    // Один обработчик на дерево, без маркера табличного DSFXAdapter.
    private final java.util.function.Consumer<Object> releaseTree = this::release;

    /** */
    final protected List< Pair<Object,Callback<P,?>> > controlList = new ArrayList<>();

    /** */
    public TSControlAdapter( ITreeDataSet<P> dataSet ) {
        this.treeDataSet = Objects.requireNonNull(dataSet, "'dataSet' is null");
        try {
            dataSet.addItemListener(this);
            requireOpen();
            dataSet.addNavigationListener(this);
            requireOpen();
        } catch (RuntimeException | Error failure) {
            treeDataSet = null;
            try {
                detach(dataSet);
            } catch (RuntimeException | Error cleanup) {
                if (cleanup != failure) failure.addSuppressed(cleanup);
            }
            throw failure;
        }
    }

    /** */
    public ITreeDataSet<P> getTreeDataSet() {
        return treeDataSet;
    }

    /** */
    protected void afterBindControl(Control control, IEntityProperty<P,?> entityProperty, Callback<P, ? extends Object> callBack)
    { }

    /**
     * Связывание UI контрола с полем TreeDataSet.
     */
    public TSControlAdapter<P> bindControl( Object component, String columnName, Callback<P,?> callBack, int order )  {

        requireOpen();
        long started = revision;
        try {

            if( component == null )
                return this;

            if( columnName == null && callBack == null )
                throw new IllegalArgumentException( Tags.PRODUCT_LABEL + "columnName and callBack is null." );

            Class<P> rowClass = treeDataSet.getRowClass();

            if( rowClass == null )
                throw new IllegalStateException( Tags.PRODUCT_LABEL + "RowClass in DataSet is not initialized.");

            IEntityProperty<P,?> entityProperty = null;

            if( columnName != null )
            {
                entityProperty = EntityMetadataFactory.<P>getEntityMetaData(rowClass).getProperty(columnName);

                if( entityProperty == null )
                    throw new IllegalArgumentException(Tags.PRODUCT_LABEL + "Property '" + columnName + "' not found in class '" + rowClass.getSimpleName() + "'");
            }

            if( callBack == null )
                callBack = new EntityPropertyCallback<>(entityProperty);

            var props = properties(component);
            if (treeDataSet == null || revision != started) return this;
            if (props != null) {
                if (props.get(DSFXAdapter.PROPERTY_DATA_SET_ADAPTER) instanceof DSControlAdapter<?> old) {
                    var entries = old.getBindedControls();
                    for (var entry : entries) {
                        if (entry.getComponent() == component) {
                            entries.remove(entry);
                            break;
                        }
                    }
                    if (props.containsKey(DSFXAdapter.PROPERTY_DATA_SET_ADAPTER)
                            || props.containsKey(TSControlAdapter.class)) return this;
                }
                if (props.get(TSControlAdapter.class) instanceof java.util.function.Consumer<?> previous) {
                    ((java.util.function.Consumer<Object>) previous).accept(component);
                    if (props.containsKey(TSControlAdapter.class)
                            || props.containsKey(DSFXAdapter.PROPERTY_DATA_SET_ADAPTER)) return this;
                }
            } else remove(component);
            requireOpen();

            var binding = new Pair<Object, Callback<P, ?>>(component, callBack);
            controlList.add(binding);
            revision++;
            if (props != null) props.put(TSControlAdapter.class, releaseTree);
            if (entityProperty != null && component instanceof Control control && treeDataSet != null
                    && props.get(TSControlAdapter.class) == releaseTree && controlList.contains(binding))
                afterBindControl(control, entityProperty, callBack);

            return this;

        } catch ( Exception e ) {
            throw new RuntimeException( Tags.PRODUCT_LABEL + "Error on bind component to column '" + columnName + "' to dataSet", e );
        }
    }

    /** */
    public TSControlAdapter<P> bindControl( Object component, String columnName, Callback<P,?> callBack)  {
        return bindControl(component, columnName, callBack, 0);
    }

    /** */
    public TSControlAdapter<P> bindControl( Object control, Callback<P, ? > callBack) {

        if( callBack == null )
            return bindControl(control);

        final String columnName = Controls.getFieldNameFromControl(control);

        if( S.isNotNullOrEmpty(columnName) )
            return bindControl( control, columnName, callBack );

        return bindControl(control, null, callBack, 0);
    }

    /** */
    public TSControlAdapter<P> bindControl( Object control, String columnName )
    {
        return bindControl( control, columnName, null, 0 );
    }

    /* */
    public TSControlAdapter<P> bindControlList( List controls) {

        if( controls == null || controls.isEmpty())
            return this;

        for (Object control : controls) {

            String dsPropertyName = Controls.getFieldNameFromControl(control);

            if( S.isNotNullOrEmpty(dsPropertyName) )
                bindControl(control, dsPropertyName);
        }

        return this;
    }

    /* */
    public TSControlAdapter<P> bindControl( Object... controls) {

        if( controls == null || controls.length == 0 )
            return this;

        return  bindControlList( Arrays.asList(controls) );

//        for (Object control : controls) {
//
//            String dsPropertyName = Controls.getFieldNameFromControl(control);
//
//            if (S.isNotNullOrEmpty(dsPropertyName)) {
//                bindControl(control, dsPropertyName);
//            }
//        }
//
//        return this;
    }

    /** */
    public TSControlAdapter<P> bindControl( String idF7FilterGroup, Object... controls) {

        requireOpen();
        if (controls != null && idF7FilterGroup != null)
        {
            Arrays.stream(controls).filter(( Object t) -> t instanceof IFilterControl).
                    forEach((Object t) -> {
                        ((IFilterControl) t).setIdF7FilterGroup(idF7FilterGroup);
                    });
        }

        return bindControl(controls);
    }

    private void requireOpen() {
        if (treeDataSet == null) throw new IllegalStateException("Tree adapter closed");
    }

    private static Map<Object, Object> properties(Object target) {
        if (target instanceof Control control) return control.getProperties();
        if (target instanceof JInvRadioGroup group) return group.getProperties();
        return null;
    }

    private void release(Object target) {
        remove(target);
        var props = properties(target);
        if (props != null) props.remove(TSControlAdapter.class, releaseTree);
    }

    private void remove(Object target) {
        if (controlList.removeIf(p -> p.first == target)) revision++;
    }

    @Override
    public void itemChanged(TreeDataSetItemEvent<P> event) {
        var source = treeDataSet;
        if (source != null && source == event.getSource() && event.isAfter()
                && event.getEventType() == TreeDataSetItemEvent.ItemEventType.CHANGE_VALUE
                && event.getTreeItem() != null && event.getTreeItem() == source.getCurrentItem())
            enqueue(source, event.getNewValue());
    }

    @Override
    public void navigated(TreeDataSetNavigationEvent<P> event) {
        var source = treeDataSet;
        var item = event.getNewItem();
        if (source != null && source == event.getSource() && (item == null || item.getDataSet() == source))
            enqueue(source, item == null ? null : item.getValue());
    }

    // Запоминаем значение узла до следующего CHANGE_VALUE.
    private void enqueue(ITreeDataSet<P> source, P value) {
        long attached = revision;
        if (Platform.isFxApplicationThread()) fxEvent++;
        Platform.runLater(() -> {
            long started = fxEvent;
            for (int i = 0; treeDataSet == source && attached == revision && started == fxEvent
                    && i < controlList.size(); i++) {
                var binding = controlList.get(i);
                Object target = binding.first;
                var callback = binding.second;
                var props = properties(target);
                if (props != null && props.get(TSControlAdapter.class) != releaseTree) continue;
                Object result = value == null ? null : callback.call(value);
                if (treeDataSet != source || attached != revision || started != fxEvent
                        || i >= controlList.size() || controlList.get(i) != binding
                        || target != binding.first || callback != binding.second
                        || (props != null && props.get(TSControlAdapter.class) != releaseTree)) return;
                Controls.setValue(target, result);
            }
        });
    }

    private void detach(ITreeDataSet<P> source) {
        try {
            source.removeItemListener(this);
        } finally {
            source.removeNavigationListener(this);
        }
    }

    @Override
    public void close() {
        ITreeDataSet<P> previous;
        synchronized (this) {
            previous = treeDataSet;
            if (previous == null) return;
            treeDataSet = null;
            revision++;
        }
        try {
            detach(previous);
        } finally {
            if (Platform.isFxApplicationThread()) releaseControls();
            else if (!controlList.isEmpty()) Platform.runLater(this::releaseControls);
        }
    }

    private void releaseControls() {
        while (!controlList.isEmpty()) {
            var props = properties(controlList.removeLast().first);
            if (props != null) props.remove(TSControlAdapter.class, releaseTree);
        }
    }

    /** */
    public void showDSDialogInfo( ViewContext vc ) {
        if (treeDataSet != null) {
            Map<String, Object> param = new HashMap<>();
            param.put("dataSet", treeDataSet);
            FXFormLauncher launcher = new FXFormLauncher(BaseApp.APP().getCommonTaskContext(), vc, "ru/inversion/fx/form/fxml/DSDialogInfo.fxml");
            launcher.modal(true)
                    .dialogMode(VM_SHOW)
                    .initProperties(param)
                    .bundle(ResourceBundle.getBundle("fore"))
                    .show();
        }
    }
}
