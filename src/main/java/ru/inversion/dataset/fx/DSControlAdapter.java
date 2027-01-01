package ru.inversion.dataset.fx;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Control;
import javafx.util.Callback;
import ru.inversion.dataset.*;
import ru.inversion.fx.app.BaseApp;
import ru.inversion.fx.app.Tags;
import ru.inversion.fx.app.es.JInvErrorService;
import ru.inversion.fx.form.AbstractBaseController;
import ru.inversion.fx.form.FXFormLauncher;
import ru.inversion.fx.form.ViewContext;
import ru.inversion.fx.form.controls.Controls;
import ru.inversion.fx.form.controls.IFilterControl;
import ru.inversion.fx.form.controls.JInvRadioGroup;
import ru.inversion.fx.form.controls.treetableex.TSControlAdapter;
import ru.inversion.meta.EntityMetadataFactory;
import ru.inversion.meta.IEntityProperty;
import ru.inversion.utils.S;

import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import static ru.inversion.dataset.DataSetRowEvent.RowOperationEnum.UPDATE;
import static ru.inversion.dataset.fx.DSFXAdapter.PROPERTY_DATA_SET_ADAPTER;
import static ru.inversion.fx.form.AbstractBaseController.FormModeEnum.VM_SHOW;
import static ru.inversion.fx.form.controls.JInvTableColumn.*;

/**
 *
 * @author ssu
 * @param <T>
 */
public class DSControlAdapter<T> implements IDataSetRowListener<T>, IDataSetNavigationListener<T>, AutoCloseable {

    /**
     * impl
     */
    private class EntityPropertyCallback<T> implements Callback<T, Object> {

        /** */
        final private IEntityProperty ep;

        /** */
        public EntityPropertyCallback(IEntityProperty ep) {
            this.ep = ep;
        }

        /** */
        @Override
        public Object call(T pojo) {
            return pojo == null ? null : ep.invokeGetter(pojo);
        }
    }

    /** */
    protected volatile IDataSet<T> dataSet;

    private volatile long attachmentRevision;
    private volatile boolean closed;

    final void invalidateProjection() {
        attachmentRevision++;
    }

    // DSFXAdapter installs its DataSet directly.
    final void requireOpenAdapter() {
        if (closed) {
            throw new IllegalStateException("DataSet adapter is closed");
        }
    }

    /** */
    // Передача конкретной привязки дереву через существующий список.
    final protected List<BindControlInfo<T>> controlList = new ArrayList<>() {
        @Override public boolean remove(Object entry) {
            int index = indexOf(entry);
            if (index < 0) return false;
            Object target = get(index).getComponent();
            attachmentRevision++;
            release(target, properties(target));
            return true;
        }
    };

    /** */
    public DSControlAdapter() {

    }

    /** */
    public DSControlAdapter(IDataSet<T> dataSet) {

        replaceSource(dataSet, null);
    }

    private boolean changingSource;
    private Class<?> boundRowClass;

    // Не допускаем вложенную установку из методов слушателя.
    final synchronized void replaceSource(IDataSet<T> next, IDataSetListener extra) {
        requireOpenAdapter();
        if (changingSource) throw new IllegalStateException("Recursive DataSet installation");
        if (dataSet == next) return;
        changingSource = true;
        try {
            IDataSet<T> previous = dataSet;
            attachmentRevision++;
            dataSet = null;
            if (previous != null) detach(previous);
            requireOpenAdapter();
            if (next == null) return;
            dataSet = next;
            try {
                next.addNavigationListener(this);
                requireOpenAdapter();
                next.addRowListener(this);
                requireOpenAdapter();
                if (extra != null) next.addDataSetListener(extra);
                requireOpenAdapter();
            } catch (RuntimeException | Error failure) {
                dataSet = null;
                attachmentRevision++;
                try {
                    try {
                        if (extra != null) next.removeDataSetListener(extra);
                    } finally {
                        detach(next);
                    }
                } catch (RuntimeException | Error cleanup) {
                    if (cleanup != failure) failure.addSuppressed(cleanup);
                }
                throw failure;
            }
        } finally {
            changingSource = false;
        }
    }

    private void detach(IDataSet<T> previous) {
        try {
            previous.removeRowListener(this);
        } finally {
            previous.removeNavigationListener(this);
        }
    }

    /** */
    public List<BindControlInfo<T>> getBindedControls() {
        return controlList;
    }

    /**
     * Legacy source replacement. Prefer a new adapter for a new DataSet.
     * A closed adapter cannot be attached again.
     */
    @Deprecated
    public synchronized void setDataSet(IDataSet<T> ds) {
        requireOpenAdapter();

        if( this.dataSet == ds ) {
            return;
        }

        // Тип привязок сохраняется и при временном отключении источника.
        if (ds != null && !controlList.isEmpty()) {
            long revision = attachmentRevision;
            Class<?> type = ds.getRowClass();
            requireOpenAdapter();
            if (revision != attachmentRevision) return;
            if (boundRowClass != null && (type == null || !boundRowClass.isAssignableFrom(type)))
                throw new IllegalArgumentException("DataSet row type incompatible with bound controls");
        }
        replaceSource(ds, null);
    }

    /** */
    public IDataSet<T> getDataSet() { return dataSet; }

    /** */
    protected void afterBindControl(Control control, IEntityProperty<T,?> entityProperty, Callback<T, ? extends Object> callBack)
    { }

    /**
     * Связывание UI контрола с полем DataSet.
     * <p>
     * Заполняет временную Set с именами полей
     */
    public DSControlAdapter<T> bindControl( Object component, String columnName, Callback<T, ? extends Object> callBack, int order )
    {
        requireOpenAdapter();
        if( component == null ) {
            return this;
        }

        if( columnName == null && callBack == null ) {
            throw new IllegalArgumentException(Tags.PRODUCT_LABEL + "columnName and callBack is null");
        }

        long revision = attachmentRevision;
        IDataSet ds = getDataSet();
        if( ds == null ) {
            throw new IllegalStateException(Tags.PRODUCT_LABEL + "DataSet is not initialized.");
        }

        Class rowClass = ds.getRowClass();
        if( rowClass == null ) {
            throw new IllegalStateException(Tags.PRODUCT_LABEL + "RowClass in DataSet is not initialized.");
        }

        IEntityProperty<T,?> entityProperty = null;

        if (columnName != null) {

            entityProperty = EntityMetadataFactory.<T>getEntityMetaData(rowClass).getProperty(columnName);

            if (entityProperty == null) {
                throw new IllegalArgumentException(Tags.PRODUCT_LABEL + "Property '" + columnName + "' not found in class '" + rowClass.getSimpleName() + "'");
            }
        }

        if (callBack == null) {
            callBack = new EntityPropertyCallback<>(entityProperty);
        }

        boolean transientField = entityProperty != null && entityProperty.isTransient();
        IEntityProperty proxy = entityProperty == null ? null : entityProperty.getProxyFor();
        Object proxyName = proxy == null ? null : proxy.getColumnName();
        Map<Object, Object> props = properties(component);
        if (!isCurrentAttachment(ds, revision)) return this;
        if (props != null) {
            if (props.get(TSControlAdapter.class) instanceof Consumer<?> releaseTree) {
                ((Consumer<Object>) releaseTree).accept(component);
                if (props.containsKey(TSControlAdapter.class) || props.containsKey(PROPERTY_DATA_SET_ADAPTER))
                    return this;
            }
            Object owner = props.get(PROPERTY_DATA_SET_ADAPTER);
            if (owner instanceof DSControlAdapter<?> old) {
                if (old != this) old.attachmentRevision++;
                if (!old.release(component, props)) return this;
            } else if (owner != null) {
                throw new IllegalStateException("Foreign adapter marker");
            }
        }
        if (!isCurrentAttachment(ds, revision)) return this;
        controlList.removeIf(p -> p.getComponent() == component);
        if (controlList.isEmpty() || boundRowClass == null || boundRowClass.isAssignableFrom(rowClass))
            boundRowClass = rowClass;
        var info = new Binding<T>(columnName, component, callBack, order);
        controlList.add(info);
        attachmentRevision++;
        if (props == null) return this;
        props.put(PROPERTY_DATA_SET_ADAPTER, this);
        if (!(component instanceof Control control) || !owns(info, props)) return this;
        // Не присваиваем себе метаданные приложения.
        if (order == -1 && !props.containsKey(COLUMN_SHOW_IN_FILTER)) {
            info.hidden = true;
            props.put(COLUMN_SHOW_IN_FILTER, Boolean.FALSE);
            if (!owns(info, props)) return this;
        }
        if (transientField && !props.containsKey(COLUMN_TRANSIENT)) {
            info.transientField = true;
            props.put(COLUMN_TRANSIENT, Boolean.TRUE);
            if (!owns(info, props)) return this;
        }
        if (proxyName != null && !props.containsKey(COLUMN_PROXY_FOR)) {
            info.proxy = proxyName;
            props.put(COLUMN_PROXY_FOR, proxyName);
            if (!owns(info, props)) return this;
        }
        if (entityProperty != null) afterBindControl(control, entityProperty, callBack);
        return this;
    }

    private static final class Binding<T> extends BindControlInfo<T> {
        boolean hidden, transientField;
        Object proxy;

        Binding(String name, Object component, Callback<T, ?> callback, int order) {
            super(name, component, callback, order);
        }
    }

    private static Map<Object, Object> properties(Object target) {
        if (target instanceof Control control) return control.getProperties();
        if (target instanceof JInvRadioGroup group) return group.getProperties();
        return null;
    }

    private boolean owns(BindControlInfo<T> info, Map<Object, Object> props) {
        return !closed && props.get(PROPERTY_DATA_SET_ADAPTER) == this && controlList.contains(info);
    }

    private boolean release(Object target, Map<Object, Object> props) {
        for (int i = 0; i < controlList.size(); i++) {
            if (controlList.get(i).getComponent() == target) {
                var old = controlList.remove(i);
                if (props == null || props.get(PROPERTY_DATA_SET_ADAPTER) != this) return false;
                if (old instanceof Binding<?> b) {
                    if (b.hidden) props.remove(COLUMN_SHOW_IN_FILTER, Boolean.FALSE);
                    if (props.get(PROPERTY_DATA_SET_ADAPTER) != this) return false;
                    if (b.transientField) props.remove(COLUMN_TRANSIENT, Boolean.TRUE);
                    if (props.get(PROPERTY_DATA_SET_ADAPTER) != this) return false;
                    if (b.proxy != null && props.get(COLUMN_PROXY_FOR) == b.proxy)
                        props.remove(COLUMN_PROXY_FOR);
                }
                props.remove(PROPERTY_DATA_SET_ADAPTER, this);
                return !props.containsKey(PROPERTY_DATA_SET_ADAPTER);
            }
        }
        return false;
    }

    /**
     *
     */
    public DSControlAdapter<T> bindControl(Object component, String columnName, Callback<T, ? extends Object> callBack) {
        return bindControl(component, columnName, callBack, 0);
    }

    /**
     *
     */
    public DSControlAdapter<T> bindControl(Object control, Callback<T, ? extends Object> callBack) {

        if (callBack == null) {
            return bindControl(control);
        }

        String columnName = Controls.getFieldNameFromControl(control);
        if (S.isNotNullOrEmpty(columnName)) {
            return bindControl(control, columnName, callBack);
        }

        return bindControl(control, null, callBack, 0);
    }

    /** */
    public DSControlAdapter<T> bindControl(Object control, String columnName) {
        return bindControl(control, columnName, null, 0);
    }

    /** */
    public DSControlAdapter<T> bindControl( Object... controls ) {

        if( controls == null || controls.length == 0 )
            return this;

        for( Object control : controls ) {

            String controlFieldName = Controls.getFieldNameFromControl(control);

            if( S.isNotNullOrEmpty(controlFieldName) )
                bindControl(control, controlFieldName);
        }

        return this;
    }

    public DSControlAdapter<T> bindControl(String idF7FilterGroup, Object... controls) {
        requireOpenAdapter();

        if (controls != null && idF7FilterGroup != null) {
            Arrays.stream(controls).filter((Object t) -> t instanceof IFilterControl).
                forEach((Object t) -> {
                    ((IFilterControl) t).setIdF7FilterGroup(idF7FilterGroup);
                });
        }
        
        return bindControl(controls);
    }

    /**
     *
     */
    public void bindGroup(Node parentNode, String groupName) {
        throw new UnsupportedOperationException("bindGroup");
    }

    /**
     *
     */
    public void bindGroup(Node parentNode) {
        throw new UnsupportedOperationException("bindGroup.2");
    }

    /**
     *
     */
    @Override
    public void rowOperation(DataSetRowEvent<T> event) {
        if (event.getRowOperation() == UPDATE && !controlList.isEmpty()) {
            enqueueProjection(event.getSource(), event.getNewRow(), false);
        }
    }

    protected ViewContext getViewContext()
    {
        if( controlList != null && !controlList.isEmpty() )
        {
            final BindControlInfo< T > bci = controlList.get(0);
            //bci.getComponent()
            if( bci.getComponent() instanceof Node )
            {
                final Node n = (Node)bci.getComponent();

                final AbstractBaseController< ? > ctrl = Controls.getControllerFromControl( n );
                if( ctrl != null )
                    return ctrl.getViewContext();

                var scene = n.getScene();
                return scene == null || scene.getWindow() == null
                        ? null : ViewContext.of(scene.getWindow());
            }
        }
        return null;
    }

    /** */
    @Override
    public void navigated(DataSetNavigationEvent<T> event) {
        enqueueProjection(event.getSource(), event.getNewRow(), true);
    }

    private boolean isCurrentAttachment(Object source, long revision) {
        return !closed && source != null && dataSet == source
                && attachmentRevision == revision;
    }

    // Счётчик читается при доставке, поэтому обычные B и C остаются в FIFO.
    private long fxEvent;

    private void enqueueProjection(Object source, T row, boolean navigation) {
        long revision = attachmentRevision;
        if (!isCurrentAttachment(source, revision)) {
            return;
        }
        if (Platform.isFxApplicationThread()) fxEvent++;
        // Preserve the asynchronous delivery and event order of the legacy route.
        Platform.runLater(() -> {
            if (navigation) {
                try {
                    project(source, revision, row, true);
                } catch (Throwable ex) {
                    JInvErrorService.handleException(getViewContext(), ex);
                }
            } else {
                // Preserve the existing UPDATE error delivery boundary.
                project(source, revision, row, false);
            }
        });
    }

    boolean ownsProjection() {
        return true;
    }

    /** Final synchronous FX projection after exclusive source ownership returns. */
    final void projectCurrentRow(IDataSet<T> source, T row, BooleanSupplier current) {
        project(source, attachmentRevision, row, true, current);
    }

    private void project(Object source, long revision, T row, boolean navigation) {
        project(source, revision, row, navigation, () -> true);
    }

    private void project(Object source, long revision, T row, boolean navigation, BooleanSupplier current) {
        long started = fxEvent;
        for (int i = 0; started == fxEvent && isCurrentAttachment(source, revision) && ownsProjection()
                && i < controlList.size(); i++) {
            BindControlInfo<T> binding = controlList.get(i);
            Object component = binding.getComponent();
            var props = properties(component);
            if (props != null && props.get(PROPERTY_DATA_SET_ADAPTER) != this) continue;
            Callback<T, ?> callback = binding.getClbk();
            if (!current.getAsBoolean()) return;
            Object value = navigation && row == null ? null : callback.call(row);

            // A callback can synchronously close/rebind the adapter.
            if (started != fxEvent || !isCurrentAttachment(source, revision) || !ownsProjection()
                    || (props != null && props.get(PROPERTY_DATA_SET_ADAPTER) != this)
                    || i >= controlList.size()
                    || controlList.get(i) != binding
                    || binding.getComponent() != component
                    || binding.getClbk() != callback
                    || !current.getAsBoolean()) {
                return;
            }
            Controls.setValue(component, value);
        }
    }

    /** Terminal retirement. The DataSet and its context remain caller-owned. */
    @Override
    public void close() {
        IDataSet<T> previous;
        synchronized (this) {
            if (closed) {
                return;
            }
            closed = true;
            attachmentRevision++;
            previous = dataSet;
            dataSet = null;
        }
        try {
            if (previous != null) detach(previous);
        } finally {
            // Form resource cleanup may run on a worker thread.
            if (Platform.isFxApplicationThread()) {
                releaseControlBindings();
            } else if (!controlList.isEmpty()) {
                Platform.runLater(this::releaseControlBindings);
            }
        }
    }

    private void releaseControlBindings() {
        boundRowClass = null;
        while (!controlList.isEmpty()) {
            Object target = controlList.getFirst().getComponent();
            release(target, properties(target));
        }
    }

    /** */
    public void refreshCurrentRowFromDB() {
        if( dataSet != null && dataSet instanceof ISQLDataSet )
            try {
                ((ISQLDataSet)dataSet).refreshCurrentRowFromDB();
            } catch(DataSetException e) {
                JInvErrorService.handleException( getViewContext(), e );
            }
    }

    /** */
    public void refreshCurrentRowFromDB( boolean refreshDependentData ) {
        if( dataSet != null && dataSet instanceof ISQLDataSet )
            try {
                ((ISQLDataSet)dataSet).refreshCurrentRowFromDB(refreshDependentData);
            } catch(DataSetException e) {
                JInvErrorService.handleException( getViewContext(), e );
            }
    }

    /** */
    public <D extends DSControlAdapter> void refreshCurrentRowFromDB( boolean refreshDependentData, Consumer<D> onNoDataFound ) {

        final Consumer<SQLDataSet> nc = new Consumer< SQLDataSet >() {
            @Override
            public void accept( SQLDataSet notUse ) {
                onNoDataFound.accept( (D)DSControlAdapter.this );
            }
        };

        if( dataSet != null && dataSet instanceof SQLDataSet )

            try {
                ((SQLDataSet)dataSet).refreshCurrentRowFromDB(refreshDependentData, nc );
            } catch(DataSetException e) {
                JInvErrorService.handleException( getViewContext(), e );
            }
    }

    /** */
    public void showDSDialogInfo(ViewContext vc) {

        if (dataSet != null) {
            Map<String, Object> param = new HashMap<>();
            param.put("dataSet", dataSet);
            FXFormLauncher launcher = new FXFormLauncher(BaseApp.APP().getCommonTaskContext(), vc, "ru/inversion/fx/form/fxml/DSDialogInfo.fxml");
            launcher.modal(true)
                //                            .dataObject(text)
                .dialogMode(VM_SHOW)
                .initProperties(param)
                .bundle(ResourceBundle.getBundle("fore"))
                .show();
        }
    }
}
