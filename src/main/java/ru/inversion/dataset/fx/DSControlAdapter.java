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
import ru.inversion.meta.EntityMetadataFactory;
import ru.inversion.meta.IEntityProperty;
import ru.inversion.utils.S;
import ru.inversion.utils.U;

import java.util.*;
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

    // DSFXAdapter installs its DataSet directly.
    final void requireOpenAdapter() {
        if (closed) {
            throw new IllegalStateException("DataSet adapter is closed");
        }
    }

    /** */
    final protected List< BindControlInfo<T>> controlList = new ArrayList<>();

    /** */
    public DSControlAdapter() {

    }

    /** */
    public DSControlAdapter(IDataSet<T> dataSet) {

        replaceSource(dataSet, null);
    }

    private boolean changingSource;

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

        if (!controlList.isEmpty()
            && !U.containsNull(ds, this.dataSet)
            && !U.containsNull(ds.getRowClass(), this.dataSet.getRowClass())) {

            if( ds.getRowClass() != this.dataSet.getRowClass()) {
                //throw new IllegalArgumentException(Tags.PRODUCT_LABEL + "The record type in both DataSet must be the same.");
                System.out.println( Tags.PRODUCT_LABEL + "wrn: different types of records in dataSets." );
            }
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

        requireOpenAdapter();
        controlList.removeIf((p) -> p.getComponent() == component);

        if (component instanceof Control && order == -1) {
            ((Control) component).getProperties().put(COLUMN_SHOW_IN_FILTER, Boolean.FALSE);
        }

        BindControlInfo info = new BindControlInfo<>(columnName, component, callBack, order);

        controlList.add(info);

        if (entityProperty != null && component instanceof Control) {
//            Class clazz = getDataSet( ).getRowClass( );
//            
//            IEntityProperty property = EntityMetadataFactory.<T>getEntityMetaData(clazz).getProperty(columnName);

            Control control = (Control) component;

            if (entityProperty.isTransient()) {
                control.getProperties().put(COLUMN_TRANSIENT, Boolean.TRUE);
            }

            IEntityProperty proxyFor = entityProperty.getProxyFor();
            if (proxyFor != null) {
                control.getProperties().put(COLUMN_PROXY_FOR, proxyFor.getColumnName());
            }

            control.getProperties().put(PROPERTY_DATA_SET_ADAPTER, this);

            afterBindControl(control, entityProperty, callBack);

        } else {
            if (component instanceof JInvRadioGroup) {
                ((JInvRadioGroup) component).getProperties().put(PROPERTY_DATA_SET_ADAPTER, this);
            }
        }

        return this;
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

        return this;
        //throw new IllegalArgumentException(Tags.PRODUCT_LABEL + "Control without FIELD_NAME");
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

    private void enqueueProjection(Object source, T row, boolean navigation) {
        long revision = attachmentRevision;
        if (!isCurrentAttachment(source, revision)) {
            return;
        }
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

    private void project(Object source, long revision, T row, boolean navigation) {
        for (int i = 0; isCurrentAttachment(source, revision)
                && i < controlList.size(); i++) {
            BindControlInfo<T> binding = controlList.get(i);
            Object component = binding.getComponent();
            Callback<T, ?> callback = binding.getClbk();
            Object value = navigation && row == null ? null : callback.call(row);

            // A callback can synchronously close/rebind the adapter.
            if (!isCurrentAttachment(source, revision)
                    || i >= controlList.size()
                    || controlList.get(i) != binding
                    || binding.getComponent() != component
                    || binding.getClbk() != callback) {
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
        if (controlList.isEmpty()) {
            return;
        }
        List<BindControlInfo<T>> bindings = new ArrayList<>(controlList);
        controlList.clear();
        for (BindControlInfo<T> binding : bindings) {
            Object component = binding.getComponent();
            Map<Object, Object> properties = null;
            if (component instanceof Control control && control.hasProperties()) {
                properties = control.getProperties();
            } else if (component instanceof JInvRadioGroup group) {
                properties = group.getProperties();
            }
            // Never remove a marker already transferred to another adapter.
            if (properties != null && properties.get(PROPERTY_DATA_SET_ADAPTER) == this) {
                properties.remove(PROPERTY_DATA_SET_ADAPTER);
            }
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
