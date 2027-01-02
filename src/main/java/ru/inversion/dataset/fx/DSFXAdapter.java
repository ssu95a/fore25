package ru.inversion.dataset.fx;
import ru.inversion.fore.form.action.ActionMap;
import ru.inversion.fore.form.action.ActionInvocation;
import ru.inversion.fore.form.action.ForeAction;
import ru.inversion.fore.form.action.ForeActions;

import javafx.application.Platform;
import javafx.beans.property.*;
import javafx.beans.value.ChangeListener;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Callback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.inversion.dataset.*;
import ru.inversion.dataset.aggr.AggrFuncEnum;
import ru.inversion.dataset.aggr.IAggregator;
import ru.inversion.dataset.impl.XXIDsDao;
import ru.inversion.dataset.mark.IMarkable;
import ru.inversion.dataset.mark.MarkModeEnum;
import ru.inversion.db.entity.ContentTypeEnum;
import ru.inversion.fx.app.AppException;
import ru.inversion.fx.app.BaseApp;
import ru.inversion.fx.app.Tags;
import ru.inversion.fx.app.es.JInvErrorService;
import ru.inversion.fx.app.property.IAppProperties;
import ru.inversion.fx.app.property.PropertiesTypeEnum;
import ru.inversion.fx.form.*;
import ru.inversion.fx.form.action.JInvParallelAction;
import ru.inversion.fx.form.controls.*;
import ru.inversion.fx.form.controls.dsbar.DSInfoBar;
import ru.inversion.fx.form.controls.filter.JInvFilterToolBar;
import ru.inversion.fx.form.controls.filter.impl.FilterManager;
import ru.inversion.fx.form.controls.progress.ProgressCallback;
import ru.inversion.fx.form.controls.progress.ProgressTaskExecutor;
import ru.inversion.fx.form.controls.renderer.JInvCellFactoryProvider;
import ru.inversion.fx.form.controls.renderer.JInvCheckBoxCellEditor;
import ru.inversion.fx.form.controls.renderer.JInvTableCellMark;
import ru.inversion.fx.form.controls.sortbutton.OrderByManager;
import ru.inversion.fx.form.controls.sortbutton.JInvSortButton;
import ru.inversion.fx.form.controls.skin.JInvTableViewSkin;
import ru.inversion.icons.enums.FontAwesome;
import ru.inversion.meta.EntityMetadataFactory;
import ru.inversion.meta.IEntityMetaData;
import ru.inversion.meta.IEntityProperty;
import ru.inversion.tc.TaskContext;
import ru.inversion.utils.Holder;
import ru.inversion.utils.S;
import ru.inversion.utils.U;
import ru.inversion.utils.converter.TypeConverter;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.*;
import java.util.stream.Collectors;

import static javafx.scene.control.TableView.UNCONSTRAINED_RESIZE_POLICY;
import static ru.inversion.dataset.DataSetRowEvent.RowOperationEnum.INSERT;
import static ru.inversion.dataset.DataSetRowEvent.RowOperationEnum.UPDATE;
import static ru.inversion.fx.form.AbstractBaseController.FormModeEnum.VM_EDIT;
import static ru.inversion.fx.form.AbstractBaseController.FormReturnEnum.RET_OK;
import static ru.inversion.fx.form.controls.JInvTableColumn.*;

/**
 * Адаптер для связывания DataSet с JInvTable
 * @author sulimoff
 * @param <T> тип записи
 */
public class DSFXAdapter<T> extends DSControlAdapter<T> implements IDataSetListener, IDataSetMarkListener<T> {
    public static final String ACTION_MARK_CURRENT_ROW = "mark-current-row";
    private AdapterActionScope actionScope;

    /** Реестр операций адаптера текущей привязки. */
    public ActionMap getActionMap() {
        if (actionScope == null) {
            if (dataSet == null || tableView == null) {
                throw new IllegalStateException("Table adapter is not bound");
            }
            actionScope = new AdapterActionScope(tableView, this);
        }
        return actionScope.actions(true);
    }

    public ActionMap peekActionMap() {
        return actionScope == null ? null : actionScope.actions(false);
    }

    //static zone

    /** */
    private static final ResourceBundle bundle = ResourceBundle.getBundle("fore");

    /** */
    private static Logger logger = LoggerFactory.getLogger(DSFXAdapter.class);

    /** */
    public static final String PROPERTY_DATA_SET_ADAPTER = "ru.inversion.dsfx";

    /** */
    public static final String PROPERTY_ENABLE_FILTER = "ru.inversion.enableFilter";

    /** Ширина колонки с пометкой */
    public static final int MARK_COLUMN_WIDTH_DEFAULT = 40;

    /** */
    private final Object DATA_SET_LOCK = new Object();

    /**
     * Декоратор для фильтра F7/F8.
     * <p>
     * Вызываемых для таблиц.
     * Позволяет менять содержимое параметров фильтра, формируемое по умолчанию из класса строки DataSet,
     * для более тонкой настройки.
     * <p>
     * Имеет методы вызываемые перед показом диалога фильтра и вызываемые сразу после закрытия диалога.
     * Методы позволяют менять коллекцию и содержимое установленных элементов фильтра.
     *
     * @see F7FilterItem
     *
     * @author sulimoff
     */
    public interface IFilterModifier {

        /**
         * Метод вызываемый перед показом диалога фильтра.
         * <p>
         * @param filterList список фильтра, которые будут показаны на форме фильтра.
         * @return список после применения пользовательского обработчика
         */
        @Deprecated
        default List<F7FilterItem> modifyBefore(List<F7FilterItem> filterList) {
            return filterList;
        }

        /**
         * Метод вызываемый перед показом диалога фильтра.
         * <p>
         * @param filterMap карта, в которой ключи - группы фильтров, а значения - наборы включенных в оные элементов
         */
        default void modifyBefore ( Map<F7FilterGroup, Set<F7FilterItem>> filterMap ) {
            modifyBefore (filterMap.values ()
                                   .stream ()
                                   .flatMap (coll -> coll.stream ())
                                   .collect (Collectors.toList ()));
        }

        /**
         * Метод вызываемый после показа диалога фильтра.
         * <p>
         * @param filterList список фильтра, которые будут применены к установленному {@code ISQLDataSet}
         * @return список после применения пользовательского обработчика
         */
//        default List<F7FilterItem> modifyAfter(List<F7FilterItem> filterList) {
        default List<? extends IFilterItem> modifyAfter ( List<F7FilterItem> filterList ) {
            return filterList;
        }
    }

    /** Признак что будет использоваться пометка для таблицы. */
    private final BooleanProperty enableMarkProperty = new SimpleBooleanProperty( this, "enableMark", false );

    /** Свойство конца данных, при подкачке. */
    private volatile long workerAttachmentRevision;
    private final BooleanProperty eof = new SimpleBooleanProperty(false);

    /** Декоратор для фильтра. */
    private IFilterModifier filterModifier;

    /** Менеджер сортировки. */
    private OrderByManager<T> orderByManager;

    /** Список групп для F7 фильтра */
    private List<F7FilterGroup> listFilterGroup = new ArrayList<>();

    /** */
    private TableView<T> tableView;
    private EventHandler<KeyEvent> keyReleaseHandler;
    private EventHandler<KeyEvent> keyPressFilter;
    private EventHandler<MouseEvent> mouseRefreshFilter;
    private SwappingScrollBinding swappingScrollBinding;

    /** */
    private boolean enableF7FilterDialog = true;

    /** */
    private boolean ignoreCheckScrolling = false;

    /** Игнорируется ли проверка на видимость записи в таблице перед позиционированием */
    public boolean isIgnoreCheckScrolling() {
        return ignoreCheckScrolling;
    }

    /** Игнорировать ли проверку на видимость записи в таблице перед позиционированием */
    public void setIgnoreCheckScrolling(boolean ignoreCheckScrolling) {
        this.ignoreCheckScrolling = ignoreCheckScrolling;
    }

    /** */
    final private BooleanProperty savePrevMarkedRowsProperty = new SimpleBooleanProperty(this, "savePrevMarkedRows", true);

    /** Скрыть/показать тулбар с кнопками фильтра */
    private final BooleanProperty enableToolbarFilterProperty = new SimpleBooleanProperty( this, "enableToolbarFilter", false ){
        @Override
        protected void invalidated() {
            //перерисовываем таблицу
            if (getTable() != null) {
                getTable().refresh();
            }
        }
    };

    /** */
    final private BooleanProperty bulkAppend = new SimpleBooleanProperty( this, "bulkAppend", false );

    /** */
    public DSFXAdapter() {
        super();
    }

    public BooleanProperty enableToolbarFilterProperty() { return enableToolbarFilterProperty; }

    /** */
    public void setEnableFilter( boolean val ) 
    {
        this.enableToolbarFilterProperty.set( val );
        
// расширение автофильтров на формы с самогенерируемыми именами        
        if (getDataSet () != null && getDataSet ().getProperty ("form_name") == null)
        {
            JInvFXFormController<?> controllerFromControl = Controls.getControllerFromControl (tableView);
            if (controllerFromControl != null)
                getDataSet ().setProperty ("form_name", controllerFromControl.getViewContext ().getFormNameForFilter ());
        }
    }

    /**
     * Установка фильтра + задаем имя формы + имя блока.
     */
    public void setEnableFilter( boolean enable, String formName, String blockName ) {

        enableToolbarFilterProperty.set (enable);
//        setEnableFilter(enable);

        JInvFXFormController controllerFromControl = Controls.getControllerFromControl(tableView);

        if( controllerFromControl != null )
            controllerFromControl.getViewContext().setFormNameForFilter(formName);

        if( getDataSet() != null ) {
            getDataSet().setName(blockName);
            getDataSet().setProperty("form_name", formName);
        }
    }

    /** */
    public boolean isEnableFilter() {
        return this.enableToolbarFilterProperty.get();
    }

    /** */
    public void refresh() {
        getTable().refresh();
    }

    /** */
    public TableView<T> getTable() {
        return tableView;
    }

    /** */

    public boolean isEnableF7FilterDialog() {
        return enableF7FilterDialog;
    }
    /** */
    public void setEnableF7FilterDialog(boolean enableF7FilterDialog) {
        this.enableF7FilterDialog = enableF7FilterDialog;
    }

    /** */
    public TaskContext getTaskContext() {

        if( isSQL() )
            return ( (SQLDataSet<T>) getDataSet() ).getTaskContext();

        JInvFXFormController<?> controller = Controls.getControllerFromControl(tableView);
        if( controller != null )
            return controller.getTaskContext();

        return null;
    }

    /** */
    @Override
    protected void afterBindControl( Control control, IEntityProperty<T,?> entityProperty, Callback<T, ?> callBack )
    {
        addColumnToTableByControl( control, entityProperty, callBack );

        // Также добавляем колонки PK, если еще не добавлены

    }

    /**
     *
     */
    public DSFXAdapter bindTable(IDataSet<T> dataSet, TableView<T> tableView, boolean enableMark) throws Exception {
        return bindTable(dataSet, tableView, null, enableMark);
    }

    /** */
    public DSFXAdapter bindTable(IDataSet<T> dataSet, TableView<T> tableView, ICellValueChangeListener cellValueChangeListener) throws Exception {
        return bindTable(dataSet, tableView, cellValueChangeListener, false);
    }

    private ScrollBar findVerticalScrollBar() {
        if (tableView.getSkin() == null)
            return null;
        if (tableView.getSkin() instanceof JInvTableViewSkin<?> skin)
            return skin.getVerticalScrollBar();

        // Для обычного TableView берём только собственный scrollbar его VirtualFlow.
        Node flow = tableView.lookup(".virtual-flow");
        if (flow instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                if (child instanceof ScrollBar bar && bar.getOrientation() == Orientation.VERTICAL)
                    return bar;
            }
        }
        return null;
    }

    private final class SwappingScrollBinding {
        private ScrollBar scrollBar;
        private boolean activated;
        private boolean listening;

        private final ChangeListener<Object> refreshListener = (observable, oldValue, newValue) -> {
            if (observable == tableView.focusedProperty()) {
                activated = true;
            }
            if (observable != tableView.needsLayoutProperty() || Boolean.FALSE.equals(newValue)) {
                refresh();
            }
        };

        private final ChangeListener<Number> valueListener = (observable, oldValue, newValue) -> {
            IDataSet<T> source = dataSet;
            ScrollBar bar = scrollBar;
            if (bar == null || bulkAppend.get() || !current(source))
                return;

            double value = Double.isNaN(bar.getValue()) ? bar.getMax() : bar.getValue();
            if (bar.getMax() - value < 1.1 * bar.getVisibleAmount()) {
                if (triggerPage()) return;
                synchronized (DATA_SET_LOCK) {
                    try {
                        if (!current(source)) return;
                        boolean end = !source.swappingData();
                        if (current(source)) eof.set(end);
                    } catch (DataSetException ex) {
                        JInvErrorService.handleException(tableView.getScene().getWindow(), ex);
                    }
                }
            }
        };

        private void install() {
            activated = tableView.isFocused();
            // Все слушатели устанавливаются один раз при bind, а не при каждом layout.
            tableView.focusedProperty().addListener(refreshListener);
            tableView.skinProperty().addListener(refreshListener);
            tableView.needsLayoutProperty().addListener(refreshListener);
            bulkAppend.addListener(refreshListener);
            refresh();
        }

        private void uninstall() {
            tableView.focusedProperty().removeListener(refreshListener);
            tableView.skinProperty().removeListener(refreshListener);
            tableView.needsLayoutProperty().removeListener(refreshListener);
            bulkAppend.removeListener(refreshListener);
            if (listening) {
                scrollBar.valueProperty().removeListener(valueListener);
            }
            listening = false;
            scrollBar = null;
        }

        private boolean current(IDataSet<T> source) {
            return legacyFailure == null && !legacyBulk && query == null && invalidResult == null && source != null && dataSet == source && swappingScrollBinding == this && ownsProjection();
        }

        private void selectLastIfCurrent() {
            if (current(dataSet)) {
                tableView.getSelectionModel().selectLast();
            }
        }

        private ScrollBar refresh() {
            if (!current(dataSet)) return null;
            ScrollBar next = findVerticalScrollBar();
            boolean shouldListen = next != null && activated && !bulkAppend.get();
            if (scrollBar != next || listening != shouldListen) {
                if (listening)
                    scrollBar.valueProperty().removeListener(valueListener);
                scrollBar = next;
                listening = shouldListen;
                if (listening)
                    scrollBar.valueProperty().addListener(valueListener);
            }
            return scrollBar;
        }
    }

    /** */
    public DSFXAdapter bindTable( IDataSet<T> dataSet, TableView<T> tableView, ICellValueChangeListener cellValueChangeListener, boolean enableMark ) throws Exception {

        if( dataSet == null || tableView == null )
            throw new IllegalArgumentException("dataSet or table is null");

        if (!Platform.isFxApplicationThread())
            throw new IllegalStateException("Table binding requires the FX thread");
        synchronized (this) {
            requireOpenAdapter();
            if (this.dataSet != null || this.tableView != null)
                throw new IllegalStateException("Adapter already bound");
            if (tableView.getProperties().containsKey(PROPERTY_DATA_SET_ADAPTER))
                throw new IllegalStateException("Table already owned");
            this.tableView = tableView;
            installingTable = true;
        }
        try {
            // Reserve before registering listeners: a source hook may bind recursively.
            tableView.getProperties().put(PROPERTY_DATA_SET_ADAPTER, this);
            requireTableOwner();
            replaceSource(dataSet, this);
            requireTableOwner();
            installTable(dataSet, tableView, cellValueChangeListener, enableMark);
            synchronized (this) {
                requireTableOwner();
                installingTable = false;
            }
            return this;
        } catch (Exception | Error failure) {
            try {
                synchronized (this) {
                    installingTable = false;
                    close();
                }
            } catch (RuntimeException | Error cleanup) {
                if (cleanup != failure) failure.addSuppressed(cleanup);
            }
            throw failure;
        }
    }

    private void installTable(IDataSet<T> dataSet, TableView<T> tableView,
                              ICellValueChangeListener cellValueChangeListener, boolean enableMark) throws Exception {
        updateEmptyProperty();
        requireTableOwner();
        dataSet.setProperty( "ds.handleAutoFilter", autoFilterMaker( ViewContext.of( ViewContext.tryGetWindow(tableView)),getTaskContext()) );
        requireTableOwner();

        keyReleaseHandler = event -> refreshCurrentRow();
        tableView.addEventHandler(KeyEvent.KEY_RELEASED, keyReleaseHandler);
        mouseRefreshFilter = event -> refreshCurrentRow();
        tableView.addEventFilter(MouseEvent.MOUSE_RELEASED, mouseRefreshFilter);
        tableView.addEventFilter(MouseEvent.MOUSE_PRESSED, mouseRefreshFilter);
        tableView.addEventFilter(MouseEvent.DRAG_DETECTED, mouseRefreshFilter);

        final SwappingScrollBinding scrollBinding = new SwappingScrollBinding();
        swappingScrollBinding = scrollBinding;
        scrollBinding.install();
        requireTableOwner();

        keyPressFilter = event ->
        {
            //Подгружаем записи по PageDown, если вдруг оказались на последней записи
            if (!scrollBinding.current(dataSet)) return;
            ScrollBar vsb = scrollBinding.refresh();
            if ( event.getCode() == KeyCode.PAGE_DOWN && vsb != null && vsb.getValue() >= vsb.getMax() ) {
                if (triggerPage()) {
                    event.consume();
                    return;
                }
                try {
//            logger.info( " -- SWAPPING on PGDN --" );
                    if (!scrollBinding.current(dataSet)) return;
                    boolean isEof = !dataSet.swappingData();
                    if (!scrollBinding.current(dataSet)) return;
                    eof.set(isEof);
                    if (!isEof && scrollBinding.current(dataSet)) {
                        long revision = workerAttachmentRevision;
                        Platform.runLater(() -> {
                            if (revision == workerAttachmentRevision) scrollBinding.selectLastIfCurrent();
                        });
                    }
                } catch ( DataSetException ex ) {
                    JInvErrorService.handleException( tableView.getScene().getWindow(), ex );
                }
            }

            //Игнорим HOME/END
            if( event.getCode() == KeyCode.HOME || event.getCode() == KeyCode.END ) {
                event.consume();
            }
        };
        tableView.addEventFilter(KeyEvent.KEY_PRESSED, keyPressFilter);
        tableView.requestFocus();
        requireTableOwner();

        // Связывание данных
        List<T> rows = dataSet.getRows();

        if( !(rows instanceof ObservableList) ) {
              // для SceneBuilder'a
              // rows = new RowList();
            rows = FXCollections.observableList(rows == null ? new ArrayList<>() : rows );
        }

        final ObservableList<T> ol = (ObservableList)rows;

        requireTableOwner();
        this.tableView.setItems( ol );
        requireTableOwner();
        selectionListener = (observable, oldValue, newValue) -> {
            int index = newValue.intValue();
            if( legacyFailure == null && !legacyBulk && query == null && !insideInSetTableSelection && this.dataSet != null
                && index >= 0 && index < this.tableView.getItems().size() )
                refreshCurrentRow();
        };
        selectionIndex = tableView.getSelectionModel().selectedIndexProperty();
        selectionIndex.addListener(selectionListener);
        requireTableOwner();

        //после установки адаптера таблицы для statusbar
        setEnableMark( enableMark );
        requireTableOwner();

        if( dataSet instanceof ISQLDataSet )
            orderByManager = new OrderByManager<>(this);

        //
        bindColumns( cellValueChangeListener );
        requireTableOwner();

        //Менеджер колонок + статус бар
        if( tableView instanceof JInvTable )
        {
            JInvTable jtbl = (JInvTable) tableView;

            JInvFilterToolBar filterToolbar = jtbl.getFilterToolbar();

            if( filterToolbar != null )
            {
                filterToolbar.enablePrevMarkedRows(enableMark);

                if (enableMark) {
                    toolbarMarks = filterToolbar.savePrevMarkedRowsProperty();
                    toolbarMarks.bindBidirectional(savePrevMarkedRowsProperty);
                }
            }
        }
    }

    private BooleanProperty toolbarMarks;
    private boolean installingTable;
    private boolean closeRequested;

    private synchronized void requireTableOwner() {
        if (closeRequested) throw new IllegalStateException("Closed during table installation");
        requireOpenAdapter();
        if (!ownsProjection()) throw new IllegalStateException("Table owner changed during installation");
    }

    @Override
    boolean ownsProjection() {
        Query active = query;
        return (active == null || !active.closing)
                && (tableView == null || tableView.getProperties().get(PROPERTY_DATA_SET_ADAPTER) == this);
    }

    /** */
    @Override
    @Deprecated
    public void setDataSet( IDataSet<T> ds ) {
        throw new UnsupportedOperationException("Changing Dataset for a bound TableView adapter is unsupported");
    }

    /** */
    @Override
    public synchronized void close() {
        // A registration hook may close before it adds the listener. Let replaceSource
        // finish registration or rollback before detaching and publishing marker removal.
        if (installingTable) {
            closeRequested = true;
            return;
        }
        if (loadingLast) { closeAfterLoader = true; return; }
        if (legacyBulk) { closeAfterBulk = true; return; }
        if (query != null) {
            query.closing = true;
            return;
        }
        retireAttachment();
    }

    // Guarded by this. Off-FX close may already have queued the terminal cleanup.
    private boolean retiring;

    private void retireAttachment() {
        if (retiring) return;
        retiring = true;
        IDataSet<T> previous = dataSet;
        if (previous != null) workerAttachmentRevision++;
        try {
            super.close();
        } finally {
            try {
                if (previous != null) {
                    try {
                        previous.removeDataSetListener(this);
                    } finally {
                        if (previous instanceof XXIDataSet<T> xxi) xxi.removeMarkDataSetListener(this);
                    }
                }
            } finally {
                if (Platform.isFxApplicationThread()) releaseTable();
                else if (tableView != null || actionScope != null) Platform.runLater(this::releaseTable);
            }
        }
    }

    private javafx.beans.value.ChangeListener<Number> selectionListener;
    private javafx.beans.property.ReadOnlyIntegerProperty selectionIndex;

    private void releaseTable() {
        paging = null;
        refresh = null;
        finder = null;
        f7 = null;
        sorting = null;
        appliedKeys = List.of();
        invalidResult = null;
        if (toolbarMarks != null) {
            toolbarMarks.unbindBidirectional(savePrevMarkedRowsProperty);
            toolbarMarks = null;
        }
        if (actionScope != null) actionScope.retire();
        if (selectionIndex != null) {
            selectionIndex.removeListener(selectionListener);
            selectionIndex = null;
            selectionListener = null;
        }
        marking = null;
        legacyFailure = null;
        if (keyReleaseHandler != null) {
            tableView.removeEventHandler(KeyEvent.KEY_RELEASED, keyReleaseHandler);
            keyReleaseHandler = null;
        }
        if (keyPressFilter != null) {
            tableView.removeEventFilter(KeyEvent.KEY_PRESSED, keyPressFilter);
            keyPressFilter = null;
        }
        if (mouseRefreshFilter != null) {
            tableView.removeEventFilter(MouseEvent.MOUSE_RELEASED, mouseRefreshFilter);
            tableView.removeEventFilter(MouseEvent.MOUSE_PRESSED, mouseRefreshFilter);
            tableView.removeEventFilter(MouseEvent.DRAG_DETECTED, mouseRefreshFilter);
            mouseRefreshFilter = null;
        }
        if (swappingScrollBinding != null) {
            swappingScrollBinding.uninstall();
            swappingScrollBinding = null;
        }
        // Removal can synchronously hand the table to a new adapter.
        TableView<T> released = tableView;
        tableView = null;
        if (released != null && released.getProperties().get(PROPERTY_DATA_SET_ADAPTER) == this)
            released.getProperties().remove(PROPERTY_DATA_SET_ADAPTER);
    }

    /** */
    protected void initMarkColumn(TableView<T> table) throws AppException {

        final IDataSet<T> ds = getDataSet();

        if( ds != null && ds instanceof XXIDataSet && isEnableMark() ) {

            XXIDataSet<T> xxiDs = (XXIDataSet)ds;

            if( !xxiDs.isSupportMark() ) {
                logger.warn( "Marker not working, the DataSet with rowClass '" + ds.getRowClass() + "' does not support it!" );
                return;
            }

            xxiDs.addMarkDataSetListener(this);
            
            final TableColumn<T, Boolean> markColumn = new TableColumn<>();
            markColumn.setSortable(false);
            markColumn.getProperties().put(COLUMN_MARK, Boolean.TRUE);
            markColumn.setCellValueFactory((TableColumn.CellDataFeatures<T, Boolean> param) -> {
                T pojo = param.getValue();
                if( pojo instanceof IMarkable ) {
                    IMarkable markable = (IMarkable) pojo;
                    return new SimpleBooleanProperty( markable.isMark() );
                }
                return null;
            });

            markColumn.setCellFactory( col -> new JInvTableCellMark<>(this) );

            markColumn.setMaxWidth (MARK_COLUMN_WIDTH_DEFAULT);
            markColumn.setPrefWidth(MARK_COLUMN_WIDTH_DEFAULT);
            markColumn.setMinWidth (MARK_COLUMN_WIDTH_DEFAULT);

            ButtonBase btMarkAll = ActionFactory.createButton(FontAwesome.fa_check_square_o, e -> markAll());
            btMarkAll.setStyle(btMarkAll.getStyle().concat("-fx-padding:3;"));

            ButtonBase btUnMarkAll = ActionFactory.createButton(FontAwesome.fa_square_o, e -> unMarkAll());
            btUnMarkAll.setStyle(btUnMarkAll.getStyle().concat("-fx-padding:3;"));

            HBox box = new HBox(btMarkAll, btUnMarkAll);
            box.setStyle("-fx-alignment:center;");
            markColumn.setGraphic(box);

            if( BaseApp.APP().getViewPrefService().isMarkLeft() )
                markColumn.getProperties().put("order_by", -1 );
            else
                markColumn.getProperties().put("order_by", 10000 );

            if (table instanceof JInvTable)
            {
                ((JInvTable) table).setMarkColumn(markColumn);
            }
            else
            {
                if( BaseApp.APP().getViewPrefService().isMarkLeft() ) {
                    table.getColumns().add(0, markColumn);
                } else {
                    table.getColumns().add( markColumn );
                }
            }

            box.disableProperty().bind( emptyProperty() );

            BaseApp.APP().getViewPrefService().refreshTableColumn(markColumn);
        }//end if
    }

    private OptIn marking;
    private volatile boolean legacyBulk;
    private volatile LegacyProjection legacyFailure;
    private volatile boolean closeAfterBulk;

    /** Isolated read-only table and exclusive JDBC context, as for executeJInvQuery.
     * Only mark-all opts in. A failed mutation requires an explicit read, never a retry. */
    synchronized boolean enableExclusiveMarkAll(IFormStateListener form, Consumer<Throwable> completion) {
        if (!Platform.isFxApplicationThread()) throw new IllegalStateException("FX thread required");
        if (marking != null || completion == null || invalidResult != null
                || !markTable() || availableRows(form, true, true) == null
                || !((XXIDataSet<?>) dataSet).isSupportMark()) return false;
        marking = new OptIn(form, completion);
        workerAttachmentRevision++;
        return true;
    }

    private boolean markTable() {
        return dataSet instanceof XXIDataSet<?> && tableView instanceof JInvTable<?> table
                && isEnableMark() && !table.isBigTableMode();
    }

    synchronized void cancelExclusiveMarkAll() {
        if (query != null && query.kind == Operation.MARK) query.markCancelled = true;
    }

    void submitMark(Runnable job) {
        ru.inversion.fx.app.ThreadPoolManager.getInstance().fixedExecutor().execute(job);
    }

    private boolean markBlocked() {
        return operationBusy() || invalidResult != null || installingTable || retiring || !ownsProjection();
    }

    private void markAll(boolean doMark) {
        if (markBlocked() || !isEnableMark()) return;
        OptIn request = marking;
        if (doMark && request != null) {
            if (markTable()) startQuery(request.form(), true, false, request.completion(), Operation.MARK);
            return;
        }
        if (!(tableView instanceof JInvTable<?> table) || !(dataSet instanceof XXIDataSet<T> source)
                || table.isBigTableMode() && source.isEmpty()) return;
        legacyMark(source, table, doMark);
    }

    // Legacy supports ordinary lists too. Detach on FX even when silent suspension
    // is unavailable, and keep the original items wrapper for the final projection.
    private void legacyMark(XXIDataSet<T> source, JInvTable<?> table, boolean doMark) {
        LegacyProjection projection;
        synchronized (this) {
            if (markBlocked() || dataSet != source || tableView.getItems() == null
                    || tableView.itemsProperty().isBound() || tableView.getSelectionModel() == null) return;
            if (tableView.getItems() instanceof DataSetObservableList<?> list
                    && (list.isSuspended() || list.isPublishing())) return;
            projection = new LegacyProjection(source);
            legacyBulk = true;
            invalidateProjection();
        }
        launchBulk(projection, table, doMark);
    }

    private void launchBulk(LegacyProjection projection, JInvTable<?> table, boolean doMark) {
        try {
            var controller = table.getController();
            if (controller != null)
                projection.release = FormWait.acquire(controller, new ru.inversion.fx.form.action.JInvAction(), projection::revoke);
            if (projection.detach()) {
                submitBulk(() -> projection.run(doMark));
                return;
            }
        } catch (Throwable error) {
            projection.finish(error);
            return;
        }
        projection.finish(null);
    }

    void submitBulk(Runnable job) {
        ru.inversion.fx.app.ThreadPoolManager.getInstance().executeTask(job);
    }

    private final class LegacyProjection {
        final XXIDataSet<T> source;
        final TableView<T> view = tableView;
        final ObservableList<T> rows = view.getItems();
        final ObservableList<T> detached = FXCollections.observableArrayList();
        final Window owner = ViewContext.tryGetWindow(view);
        final boolean save = savePrevMarkedRowsProperty.get();
        final long revision = ++workerAttachmentRevision;
        Runnable release;
        DataSetObservableList<T> suspended;

        volatile boolean revoked;
        boolean releasing, recovery, attempted;
        MarkState state;
        BiConsumer<Boolean, Throwable> completion;
        final javafx.beans.InvalidationListener invalidate = ignored -> revoke();
        final javafx.collections.MapChangeListener<Object, Object> ownerChanged = change -> {
            if (PROPERTY_DATA_SET_ADAPTER.equals(change.getKey())
                    || JInvFXFormController.PROPERTY_CONTROLLER.equals(change.getKey())) revoke();
        };

        void revoke() {
            if (!releasing) revoked = true;
        }

        LegacyProjection(XXIDataSet<T> source) {
            this.source = source;
            appliedKeys = headerKeys();
        }

        boolean current(ObservableList<T> expected) {
            return !revoked && !closeAfterBulk && view == tableView && ownsProjection()
                    && view.getItems() == expected && !view.itemsProperty().isBound()
                    && view.getSelectionModel() != null
                    && view.getSelectionModel().selectedIndexProperty() == selectionIndex
                    && isCurrentBulkMarkOwner(source, revision, owner);
        }

        boolean detach() {
            if (!recovery) {
                if (!current(rows)) return false;
                replaceItems(view, detached);
            }
            view.itemsProperty().addListener(invalidate);
            view.selectionModelProperty().addListener(invalidate);
            view.parentProperty().addListener(invalidate);
            view.getProperties().addListener(ownerChanged);
            if (!current(detached)) return false;
            if (rows instanceof DataSetObservableList<T> list) {
                list.suspend();
                suspended = list;
            }
            return true;
        }

        void run(boolean doMark) {
            try {
                synchronized (DSFXAdapter.this) {
                    if (revoked || closeAfterBulk || dataSet != source || revision != workerAttachmentRevision) {
                        Platform.runLater(() -> finish(null));
                        return;
                    }
                }
                if (recovery) {
                    state.restore(source);
                    source.executeQuery(false);
                } else {
                    state = new MarkState(source.getOrderBy(), SortState.filters(source, true), SortState.filters(source, false));
                    if (revoked || closeAfterBulk) {
                        Platform.runLater(() -> finish(null));
                        return;
                    }
                    attempted = true;
                    if (doMark) source.markAllRows(save);
                    else source.unMarkAllRows(save);
                }
            } catch (Throwable error) {
                Platform.runLater(() -> finish(error));
                return;
            }
            Platform.runLater(() -> finish(null));
        }

        void restore(Throwable error) {
            view.itemsProperty().removeListener(invalidate);
            view.selectionModelProperty().removeListener(invalidate);
            view.parentProperty().removeListener(invalidate);
            view.getProperties().removeListener(ownerChanged);
            if (suspended != null) suspended.resume();
            suspended = null;
            if (!current(detached)) return;
            if (error != null && (attempted || recovery)) {
                legacyFailure = this;
                emptyProperty.set(true);
                if (current(detached)) projectCurrentRow(source, null, () -> current(detached));
                return;
            }
            legacyFailure = null;
            updateEmptyProperty();
            int cursor = source.getCurrentRowNum();
            if (!current(detached)) return;
            replaceItems(view, rows);
            if (!current(rows)) return;
            restoreHeader(List.of(), List.of());
            if (!current(rows)) return;
            boolean valid = cursor >= 0 && cursor < rows.size();
            if (valid) view.getSelectionModel().clearAndSelect(cursor);
            else view.getSelectionModel().clearSelection();
            if (current(rows)) view.refresh();
            if (current(rows)) projectCurrentRow(source, valid ? rows.get(cursor) : null, () -> current(rows));
        }

        void finish(Throwable error) {
            try {
                restore(error);
            } finally {
                try {
                    releasing = true;
                    if (release != null) release.run();
                } finally {
                    synchronized (DSFXAdapter.this) {
                        legacyBulk = false;
                        if (!current(legacyFailure == this ? detached : rows)) retireAttachment();
                    }
                }
            }
            var callback = completion;
            completion = null;
            if (callback != null && !retiring) callback.accept(error == null, error);
            else if (error != null) deliverBulkMarkError(source, revision, retiring ? null : owner, error);
        }
    }

    void deliverBulkMarkError(IDataSet<T> attachment, long revision, Window owner, Throwable error) {
        // Ошибка операции сохраняется, даже если её окно или привязка уже сняты.
        boolean current = owner != null && isCurrentBulkMarkOwner(attachment, revision, owner);
        JInvErrorService.handleException(current ? owner : null, error);
    }

    private boolean isCurrentBulkMarkOwner(IDataSet<T> attachment, long revision, Window owner) {
        return attachment != null && dataSet == attachment && workerAttachmentRevision == revision
                && ViewContext.tryGetWindow(tableView) == owner && (owner == null || owner.isShowing());
    }

    /** */
    public void markAll() {
        markAll(true);
    }

    /** */
    public void unMarkAll() {
        markAll(false);
    }

    /** */
    private void markRow( int rowNum, boolean doMark ) {
        if (markBlocked()) return;

        if( isEnableMark() && isXXI() )
        {
            try {
                if(doMark)
                    ((XXIDataSet)getDataSet()).markRow(rowNum);
                else
                    ((XXIDataSet)getDataSet()).unMarkRow(rowNum);
            }
            catch( Throwable th ) {
                throw new RuntimeException( Tags.PRODUCT_LABEL + "setMark in MarkerColumn error", th );
            }
        }
    }

    public void markRow( int rowNum ) {
        markRow(rowNum,true);
    }
    public void unMarkRow( int rowNum ) {
        markRow(rowNum,false);
    }

    /**
     * Инвертирует пометку на текущей строчке.
     */
    public void revertMarkCurrentRow() {
        if (markBlocked()) return;

        try {

            if( isEnableMark() )
            {
                XXIDataSet xxiDs = (XXIDataSet) getDataSet();

                if( xxiDs.isMarkCurrentRow() )
                    xxiDs.unMarkCurrentRow();
                else
                    xxiDs.markCurrentRow();
            }
        } catch (Throwable th) {
            JInvErrorService.handleException(getTable().getScene().getWindow(), th);
        }
    }

    /** Вызывает пометку текущей строки через общий реестр операций представлений. */
    public void invokeMarkCurrentRow() {
        if (markBlocked()) return;
        TableView<T> view = tableView;
        if (view == null) {
            revertMarkCurrentRow();
            return;
        }
        IDataSet<T> attachment = dataSet;
        long revision = workerAttachmentRevision;
        if (!ownsViewAttachment(view, attachment, revision)) {
            return;
        }
        ActionMap actions = getActionMap();
        ForeAction operation = actions.getLocal(ACTION_MARK_CURRENT_ROW);
        if (operation == null) {
            operation = ForeActions.custom(bundle.getString("MARK"), event -> {
                if (ownsViewAttachment(view, attachment, revision)) {
                    revertMarkCurrentRow();
                }
            });
            actions.put(ACTION_MARK_CURRENT_ROW, operation);
        }
        ActionInvocation.invoke(operation, ForeAction::handle, null);
    }

    private boolean ownsViewAttachment(TableView<T> view, IDataSet<T> attachment, long revision) {
        return attachment != null && dataSet == attachment && tableView == view && workerAttachmentRevision == revision
                && view.getProperties().get(PROPERTY_DATA_SET_ADAPTER) == this;
    }

    /** */
    private boolean marksUnavailable() {
        Query active = query;
        return legacyFailure != null || legacyBulk || (active != null && active.markingOperation()) || invalidResult != null;
    }

    public boolean hasMarkedRows( ) {

        if (!marksUnavailable() && isEnableMark()) {
            XXIDataSet xxiDs = (XXIDataSet) getDataSet();
            return xxiDs.hasMarkedRows();
        }

        return false;
    }

    /** */
    public long computeNumberMarkedRows() {
        if (!marksUnavailable() && isEnableMark()) {
            XXIDataSet xxiDs = (XXIDataSet) getDataSet();
            return xxiDs.computeNumberMarkedRows();
        }
        return -1L;
    }

    /** */
    public Long getMarkerID() {

        if (!marksUnavailable() && isEnableMark()) {
            XXIDataSet xxiDs = (XXIDataSet) getDataSet();
            return xxiDs.getMarkerID();
        }

        return null;
    }

    /** */
    public MarkModeEnum getMarkMode() {

        if (!marksUnavailable() && isEnableMark()) {
            XXIDataSet xxiDs = (XXIDataSet) getDataSet();
            return xxiDs.getMarkMode();
        }

        return MarkModeEnum.NONE;
    }

    /** */
    public void clearMark() {
        if (markBlocked()) return;
        try {
            if (isEnableMark()) {
                XXIDataSet xxiDs = (XXIDataSet) getDataSet();
                xxiDs.clearMark();
            }
        } catch (Throwable th) {
            JInvErrorService.handleException(getTable().getScene().getWindow(), th);
        }
    }

    /** Удаление текущей записи */
    public void removeCurrentRow( ) {
        try {

            if( isEnableMark() )
            {
                XXIDataSet xxiDs = (XXIDataSet) getDataSet();

                if( xxiDs.isMarkCurrentRow() )
                    xxiDs.unMarkCurrentRow();
            }

        } catch (Throwable th) {
            JInvErrorService.handleException( getTable().getScene().getWindow(), th );
        }
        getDataSet().removeCurrentRow();
    }

    /** Привязка столбцов к полям пожо */
    protected void bindColumns( ICellValueChangeListener<T> cellValueChangeListener) throws Exception {

        final Class<T> classEntity = getDataSet().getRowClass();

        if( classEntity == null )
            return;

        final TableView<T> table = getTable( );

        final List<TableColumn<T, ?>> listColumns = Controls.getLeafColumnsFromTable( table );

        if( listColumns == null || listColumns.isEmpty() ) {
            return;
        }

        final IEntityMetaData<T> entityMetaData = EntityMetadataFactory.getEntityMetaData(classEntity);

        for( TableColumn<T,?> column : listColumns )
        {
            String idColumn = Controls.getFieldNameFromTableColumn(column);

            if( S.isNullOrEmpty(idColumn) )
                continue;

            final IEntityProperty<T,?> pd = entityMetaData.getProperty(idColumn);

            if( pd == null )
                continue;

            if( column.isSortable() && orderByManager != null )
            {
                final String orderBy = pd.makeOrderBy( getTaskContext().dialect() );

                if( !S.isNullOrEmpty(orderBy) )
                     column.getProperties().put( COLUMN_ORDERBY, orderBy );
                else
                    column.setSortable( false );
            }

            if( pd.isTransient() )
            {
                column.getProperties().put( COLUMN_TRANSIENT, Boolean.TRUE );

                IEntityProperty<T, ?> proxyFor = pd.getProxyFor();

                if( proxyFor != null )
                    column.getProperties().put( COLUMN_PROXY_FOR, proxyFor.getColumnName() );
            }
            else
                trySetQueryExpr( pd, column );

            if( pd.getType() == Boolean.class )
            {
                final StubBooleanObservableValue obVal = new StubBooleanObservableValue(pd, cellValueChangeListener);

                if (column instanceof JInvTableColumnBoolean) {
                    column.setCellFactory(JInvCellFactoryProvider.getCellFactory(Boolean.class, column));
                } else {
                    column.setCellFactory((index) -> new JInvCheckBoxCellEditor());
                }
                column.setCellValueFactory( (param) -> obVal.setPojoInstance(((TableColumn.CellDataFeatures) param).getValue()));
            }
            else
            {
                Callback cellFactory;
                ContentTypeEnum typeInfo = pd.getContent();

                if( typeInfo != null )
                    cellFactory = JInvCellFactoryProvider.getCellFactory( typeInfo, column);
                else
                    cellFactory = JInvCellFactoryProvider.getCellFactory( pd.getType(), column);

                if( cellFactory != null )
                    column.setCellFactory(cellFactory);

                final StubObservableValue obVal = new StubObservableValue( pd, idColumn, cellValueChangeListener );
                column.setCellValueFactory((param) -> obVal.setPojoInstance(((TableColumn.CellDataFeatures) param).getValue()));
            }

        }//end for

        final AbstractBaseController<?> cntrlr = Controls.getControllerFromControl(table);

        if( cntrlr != null )
        {
            Controls.getAllColumnsFromTable(tableView).forEach( (TableColumn<T, ?> column) -> {
                if( column instanceof IViewChangeable )
                    ((IViewChangeable) column ).setViewPrefSaver( cntrlr.getViewContext().getViewPrefSaver());
            });
        }
        // пометка, если есть
        initMarkColumn(table);

    }

    private boolean insideInSetCurrentRow = false;
    private boolean insideInSetTableSelection = false;

    /** */
    public void setCurRow(T row) {
        insideInSetCurrentRow = true;
        try {
            dataSet.setCurrentRow(row);
        }
        finally {
            insideInSetCurrentRow = false;
        }
    }

    /** */
    public T getCurRow() {
        return dataSet.getCurrentRow();
    }

    /** */
    public List<T> getRows() {
        return dataSet.getRows();
    }

    @Override
    public void dataSetChanged( DataSetEvent e ) {
        if (legacyFailure != null || legacyBulk || query != null || invalidResult != null) return;
        IDataSet<T> attachment = dataSet;
        if (attachment == null || e.getSource() != attachment || !e.isAfter()) return;
        updateEmptyProperty();

        if (e.getEventType() == DataSetEvent.DataSetEventType.EXECUTE) {
            long revision = workerAttachmentRevision;
            Platform.runLater(() -> {
                if (revision == workerAttachmentRevision && dataSet == attachment && ownsProjection())
                    refresh();
            });
        }
    }

    /** */
    @Override
    public void navigated(DataSetNavigationEvent<T> e) {
        if (legacyFailure != null || legacyBulk || query != null || invalidResult != null) return;

        if (dataSet == null || e.getSource() != dataSet) return;
        if( !insideInSetCurrentRow ) {
            positionRow( e.getNewRowIndex() );
        }

        super.navigated(e);
    }

    /** */
    @Override
    public void rowOperation( DataSetRowEvent<T> event ) {
        if (legacyFailure != null || legacyBulk || query != null || invalidResult != null) return;
        if (dataSet == null || event.getSource() != dataSet) return;
        updateEmptyProperty();
        if (event.getSource() != dataSet) return;

        if( event.getRowOperation() == UPDATE ) {
            positionRow( event.getRowIndex() );
        }

        super.rowOperation( event );


        /*
        Platform.runLater( ()->
            {
                switch(event.getRowOperation()) {
                    case INSERT:
                        rowList.elementsAdded(event.getRowIndex(), event.getRowCount());
                        break;
                    case UPDATE:
                        rowList.elementsReplaced(event.getRowIndex());
                        super.rowOperation(event);
                        break;
                    case DELETE: {
                        if(event.getRowCount() == 1)
                            rowList.elementsRemoved(event.getRowIndex(), (T)event.getOldRow());
                        else
                            rowList.refresh();

                        super.rowOperation(event);
                    }
                    break;
                }
            }
        );
        */
    }

    public void refreshCurrentRowFromDB() {
        if (legacyFailure != null || invalidResult != null || legacyBulk || query != null) return;
        OptIn request = refresh;
        if (request != null) {
            startQuery(request.form(), true, false, request.completion(), Operation.REFRESH);
            return;
        }
        if( dataSet != null && dataSet instanceof ISQLDataSet ) {
            try {
                ((ISQLDataSet)dataSet).refreshCurrentRowFromDB();
            } catch(DataSetException e) {
                TableView tv = getTable();
                if( tv != null && tv instanceof JInvTable ) {
                    JInvTable jt = (JInvTable)tv;
                    if( jt.getController() != null )
                        jt.getController().handleException(e);
                    else
                        JInvErrorService.handleException( jt, e );
                }
            }
        }
    }

    /**
     *
     */
    public static <R> DSFXAdapter<R> bind(IDataSet<R> dataSet, TableView<R> tableView, ICellValueChangeListener cellValueChangeListener, boolean enableMark) throws Exception {
        DSFXAdapter adapter = new DSFXAdapter();
        return adapter.bindTable(dataSet, tableView, cellValueChangeListener, enableMark);
    }

    public static <R> DSFXAdapter<R> bind(IDataSet<R> dataSet, TableView<R> tableView) throws Exception {
        DSFXAdapter adapter = new DSFXAdapter();
        return adapter.bindTable(dataSet, tableView, null);
    }

    /** Поддержка DSInfoBar */
    private DSInfoBar infoBar;

    public void initInfoBar( DSInfoBar ib ) {
        if( ib != null ) {
            ib.init( this );
            infoBar = ib;
        }
    }

    protected ViewContext getViewContext()
    {
        ViewContext vc = null;

        if( isJInvTable() )
        {
            JInvFXFormController<?> controller = ((JInvTable)tableView).getController();

            if( controller != null )
                vc = controller.getViewContext();
        }

        if( vc == null && tableView != null )
            vc = ViewContext.of( tableView.getScene().getWindow() );

        return vc;
    }

    /** */
    public DSInfoBar getInfoBar() {
        return infoBar;
    }

    /** Признак, что записей нет */
    private ReadOnlyBooleanWrapper emptyProperty;

    /** Признак, что данных нет, нужно для засеривания контролов связанных с датасет */
    public ReadOnlyBooleanProperty emptyProperty( ) {

        if( emptyProperty == null ) {

            emptyProperty = new ReadOnlyBooleanWrapper( this, "emptyProperty",
                    getDataSet() == null || getDataSet().isEmpty() );
        }

        return emptyProperty.getReadOnlyProperty();
    }

    private void updateEmptyProperty() {
        if( emptyProperty != null )
            emptyProperty.set( getDataSet() == null || getDataSet().isEmpty() );
    }

    /** */
    public BooleanProperty enableMarkProperty() {
        return enableMarkProperty;
    }

    /** */
    public boolean isEnableMark() {
        return enableMarkProperty.get();
    }

    /** */
    public void setEnableMark(boolean enableMark) {
        this.enableMarkProperty.set(enableMark);
    }

    private volatile Query query;

    /**
     * FX-only opt-in for one exclusively owned source and one plain table.
     * Caller guarantees stable row storage, no master/detail, other consumers,
     * outstanding operations, editing or external access until completion.
     * Business listeners must be worker-safe. Keep FX and the pool alive.
     * False means no admission and no callback. Admission includes submission
     * failure, which can complete synchronously on FX.
     */
    boolean executeExclusiveQuery(IFormStateListener form, Consumer<Throwable> completion) {
        return startQuery(form, false, false, completion);
    }

    /**
     * Same exclusive ownership contract as executeExclusiveQuery, including the JDBC context.
     * Requires a dedicated read-only JInvTable with its standard selection model and
     * fixed configuration until completion. Only read-only current-row controls are allowed.
     * BigTable requires an XXI source and a confirmation owner. Cancellation is delivered
     * as CancellationException. No automatic fallback on refusal.
     */
    boolean executeJInvQuery(IFormStateListener form, boolean readAllRecords, Consumer<Throwable> completion) {
        return startQuery(form, true, readAllRecords, completion);
    }

    // Package-local seams keep the offline fixture on the real admission and query path.
    IAppProperties fullScanProperties() {
        var app = BaseApp.APP();
        return app == null ? null : app.getProperties(PropertiesTypeEnum.DB_GLOBAL);
    }

    boolean confirmFullScan(ViewContext owner, Integer records, boolean clearOrder) {
        if (records == null)
            return Alerts.yesNo(owner, null, bundle.getString("FULL_SEARCH_OF_DOCS"), bundle.getString("NUM_OF_DOCS"));
        return Alerts.yesNo(owner, null,
                java.text.MessageFormat.format(bundle.getString("QUERY_RET_NREC"), records),
                clearOrder ? bundle.getString("SORT_CANCELED") : "");
    }

    void submitFullScanTask(Runnable task) {
        ru.inversion.fx.app.ThreadPoolManager.getInstance().fixedExecutor().execute(task);
    }

    private record ScanConfig(String name, int maxRecords, int maxSorted,
                              JInvFXFormController<?> controller, ViewContext owner) {}

    private ScanConfig scanConfig(JInvTable<?> table) {
        if (!(dataSet instanceof XXIDataSet<?>)) return null;
        var controller = table.getController();
        String name = table.getBigTableName();
        if (controller == null || name == null || name.isBlank()) return null;
        var owner = controller.getViewContext();
        if (owner == null || owner.getStage() == null) return null;
        var properties = fullScanProperties();
        if (properties == null) return null;
        Integer records = properties.getIntegerProperty("BIG_T_MAX_RECORD", 100);
        Integer sorted = properties.getIntegerProperty("BIG_T_MAX_SORTED", 1000);
        return records == null || sorted == null ? null : new ScanConfig(name, records, sorted, controller, owner);
    }

    private boolean supportsJInvQuery(boolean marks) {
        if (!(tableView instanceof JInvTable<?> table)
                || !table.isReadOnly() || table.isEditable() || isEnableMark() != marks) return false;
        for (var binding : controlList) {
            Object component = binding.getComponent();
            if (component instanceof Label) continue;
            if (component instanceof IReadOnlyControl control && control.isReadOnly()) continue;
            if (component instanceof TextInputControl text && !text.isEditable()) continue;
            return false;
        }
        return true;
    }

    private enum Operation { MARK, QUERY, PAGE, REFRESH, FIND, FILTER, SORT }
    private record OptIn(IFormStateListener form, Consumer<Throwable> completion) {}
    private OptIn paging;
    private volatile OptIn refresh;
    private volatile OptIn finder;
    private OptIn f7;
    private OptIn sorting;
    private List<SortKey<T>> appliedKeys = List.of();

    // SortEvent arrives after the header/button has already changed. Column identity
    // alone cannot describe the order of the rows currently on screen.
    private record SortKey<E>(TableColumn<E, ?> column, TableColumn.SortType direction,
                              JInvSortButton button, JInvSortButton.SortStateEnum mode) {
        static <E> SortKey<E> capture(TableColumn<E, ?> column) {
            var button = (JInvSortButton) column.getProperties().get(JInvSortButton.SORT_BUTTON);
            var mode = button == null ? null : button.getSortMode();
            return new SortKey<>(column, mode == null ? column.getSortType() : mode.toSortType(), button, mode);
        }
    }

    private List<SortKey<T>> headerKeys() {
        return tableView.getSortOrder().stream().map(SortKey::capture).toList();
    }

    synchronized boolean enableExclusiveSort(IFormStateListener form, Consumer<Throwable> completion) {
        if (!Platform.isFxApplicationThread()) throw new IllegalStateException("FX thread required");
        if (sorting != null || completion == null || !(dataSet instanceof SQLDataSet<?>)
                || invalidResult != null || availableRows(form, true) == null
                || ((JInvTable<?>) tableView).isBigTableMode()) return false;
        appliedKeys = headerKeys();
        sorting = new OptIn(form, completion);
        workerAttachmentRevision++;
        return true;
    }

    private boolean updatingHeader;

    // setItems clears sortOrder and restoring keys raises nested SortEvents.
    private void replaceItems(TableView<T> view, ObservableList<T> items) {
        updatingHeader = true;
        try { view.setItems(items); }
        finally { updatingHeader = false; }
    }

    private void restoreHeader(List<SortKey<T>> previous, List<SortKey<T>> requested) {
        var view = tableView;
        var items = view.getItems();
        Query owner = query;
        java.util.function.BooleanSupplier current = () -> tableView == view && query == owner
                && ownsProjection() && view.getItems() == items && (owner == null ||
                (items == owner.detached || items == owner.rows) && owner.current(items));
        if (!current.getAsBoolean()) return;
        updatingHeader = true;
        try {
            var columns = appliedKeys.stream().map(SortKey::column).toList();
            for (var group : List.of(previous, requested, headerKeys())) {
                for (var key : group) {
                    if (key.button() != null && !columns.contains(key.column()))
                        key.button().setSortMode(JInvSortButton.SortStateEnum.NONE);
                    if (!current.getAsBoolean()) return;
                }
            }
            for (var key : appliedKeys) {
                key.column().setSortType(key.direction());
                if (!current.getAsBoolean()) return;
                if (key.button() != null) key.button().setSortMode(key.mode());
                if (!current.getAsBoolean()) return;
            }
            if (!view.getSortOrder().equals(columns)) view.getSortOrder().setAll(columns);
        } finally { updatingHeader = false; }
    }

    /** Called by OrderByManager on FX. Only an idle, non-opted-in table may use legacy sorting. */
    public boolean handleTableSort(OrderByManager<T> sender, String orderBy) {
        if (updatingHeader || installingTable || tableView == null || sender != orderByManager || !ownsProjection())
            return true;
        if (operationBusy() || invalidResult != null) {
            restoreHeader(List.of(), List.of());
            return true;
        }
        OptIn request = sorting;
        if (request == null) return false;
        if (!Platform.isFxApplicationThread()) throw new IllegalStateException("FX thread required");
        var view = tableView;
        var items = view.getItems();
        var selection = view.getSelectionModel();
        var keys = headerKeys();
        if (((JInvTable<?>) tableView).isBigTableMode()
                || !startQuery(request.form(), true, false, request.completion(), Operation.SORT, null, null,
                        new SortRequest<>(orderBy, keys))) {
            if (request == sorting && tableView == view && view.getItems() == items
                    && view.getSelectionModel() == selection && ownsProjection()) restoreHeader(List.of(), keys);
        }
        return true;
    }

    synchronized void cancelExclusiveSort() {
        if (query != null && query.sort != null) query.sort.cancelled.set(true);
    }

    void submitSort(Runnable job) {
        ru.inversion.fx.app.ThreadPoolManager.getInstance().fixedExecutor().execute(job);
    }

    private record SortRequest<E>(String expression, List<SortKey<E>> keys, AtomicBoolean cancelled) {
        SortRequest(String expression, List<SortKey<E>> keys) {
            this(expression, keys, new AtomicBoolean());
        }
    }

    // Startup failure removes pre predicates. Retain SQL predicates, not the F7 display objects.
    private record SortState<E>(SortRequest<E> request, List<String> temporary, List<String> other) {
        static List<String> filters(ISQLDataSet<?> source, boolean temporary) {
            return source.predicates().values().stream().filter(p -> p.isTemporary() == temporary)
                    .map(p -> temporary ? p.getFilterStr() : p.getType() + ":" + p.getFilterStr()).sorted().toList();
        }

        void restore(ISQLDataSet<?> source) {
            restoreFilters(source, temporary, other);
            source.setOrderBy(request.expression());
        }

        static void restoreFilters(ISQLDataSet<?> source, List<String> temporary, List<String> other) {
            if (!other.equals(filters(source, false)))
                throw new IllegalStateException("Non-F7 predicates changed during query");
            if (!temporary.equals(filters(source, true))) {
                source.clearFilter(false);
                for (String predicate : temporary) source.setFilter(predicate, false, true);
                if (!temporary.equals(filters(source, true)))
                    throw new IllegalStateException("Cannot restore F7 predicates");
            }
        }
    }

    // Keep ownership, but expose only an empty projection until an explicit query succeeds.
    private record MarkState(String order, List<String> temporary, List<String> other) {
        void restore(XXIDataSet<?> source) {
            if (!java.util.Objects.equals(order, source.getOrderBy()))
                throw new IllegalStateException("Order changed during mark-all");
            SortState.restoreFilters(source, temporary, other);
        }
    }

    private record InvalidResult<E>(DataSetObservableList<E> rows, ObservableList<E> placeholder,
                                    List<F7FilterItem> display, List<FilterValue> values, SortState<E> sort, MarkState mark) {}
    private volatile InvalidResult<T> invalidResult;

    synchronized boolean enableExclusiveF7(IFormStateListener form, Consumer<Throwable> completion) {
        if (!Platform.isFxApplicationThread()) throw new IllegalStateException("FX thread required");
        if (f7 != null || completion == null || !(dataSet instanceof SQLDataSet<?>)
                || availableRows(form, true) == null || !standardF7()) return false;
        f7 = new OptIn(form, completion);
        workerAttachmentRevision++;
        return true;
    }

    private boolean standardF7() {
        if (!(tableView instanceof JInvTable<?> table) || table.isBigTableMode()) return false;
        AbstractBaseController<?> owner = Controls.getControllerFromControl(table);
        try {
            return owner == null || owner.getClass().getMethod("onRefreshData", DSFXAdapter.class)
                    .getDeclaringClass() == AbstractBaseController.class;
        } catch (ReflectiveOperationException ex) {
            return false;
        }
    }

    public boolean isExclusiveF7() { return f7 != null; }

    // Only the SQL-facing interface crosses the thread boundary, including the proxy chain.
    private record FilterValue(String getColumn, Object getValue, Class getType, boolean isExpression,
                               IFilterItem getProxyFor, boolean isIgnore95LikeSym,
                               IFilterItem.ValueTypeEnum getValueType) implements IFilterItem {
        static FilterValue copy(IFilterItem item) {
            IFilterItem proxy = item.getProxyFor();
            return new FilterValue(item.getColumn(), copyValue(item.getValue()), item.getType(), item.isExpression(),
                    proxy == null ? null : copy(proxy), item.isIgnore95LikeSym(), item.getValueType());
        }

        private static Object copyValue(Object value) {
            if (value instanceof List<?> list) return list.stream().map(FilterValue::copyValue).toList();
            if (value instanceof java.util.Date date) value = date.clone();
            else if (value instanceof byte[] bytes) value = bytes.clone();
            else if (value != null && !(value instanceof String || value instanceof Boolean
                    || value instanceof Character || value instanceof Integer || value instanceof Long
                    || value instanceof Short || value instanceof Byte || value instanceof Float
                    || value instanceof Double || value instanceof java.math.BigDecimal
                    || value instanceof java.math.BigInteger || value instanceof java.util.UUID
                    || value instanceof java.time.LocalDate || value instanceof java.time.LocalTime
                    || value instanceof java.time.LocalDateTime || value instanceof java.time.Instant))
                throw new IllegalArgumentException("Unsupported F7 value type: " + value.getClass());
            return value;
        }
    }

    private boolean operationBusy() { return legacyFailure != null || legacyBulk || query != null || progressTaskExecutor != null; }
    public boolean isF7Busy() { return operationBusy(); }

    private record FilterRequest(List<FilterValue> values, AtomicBoolean cancelled,
                                 List<F7FilterItem> display) {
        // Preserve the dialog values separately from modifier output without retaining controls.
        static F7FilterItem snapshot(F7FilterItem item) {
            var copy = new F7FilterItem().column(item.getColumn()).type(item.getType())
                    .value(FilterValue.copyValue(item.getValue()));
            copy.setControlValue(FilterValue.copyValue(item.getControlValue()));
            copy.setValueType(item.getValueType());
            copy.setGeneratedExpression(item.isGeneratedExpression());
            return copy;
        }
    }

    /** Only for the F7 dialog. The cancellation token is installed before synchronous WAIT listeners run. */
    public boolean setFilterValues(List<? extends IFilterItem> items, List<F7FilterItem> display,
                                   AtomicBoolean cancelled,
                                   Consumer<Throwable> dialogFinished) {
        if (!Platform.isFxApplicationThread()) throw new IllegalStateException("FX thread required");
        OptIn request = f7;
        if (request == null || isF7Busy() || !standardF7()
                || cancelled.get()) return false;
        FilterRequest filter = new FilterRequest(items.stream().map(FilterValue::copy).toList(), cancelled,
                display.stream().map(FilterRequest::snapshot).toList());
        Consumer<Throwable> completion = error -> {
            try { dialogFinished.accept(error); }
            finally { request.completion().accept(error); }
        };
        return startQuery(request.form(), true, false, completion, Operation.FILTER, null, filter, null);
    }

    void submitRecovery(Runnable job) {
        ru.inversion.fx.app.ThreadPoolManager.getInstance().fixedExecutor().execute(job);
    }

    void submitFilter(Runnable job) {
        ru.inversion.fx.app.ThreadPoolManager.getInstance().fixedExecutor().execute(job);
    }

    /** Same exclusive attachment as paging. Predicate runs on the worker and must be FX-independent.
     * Completion receives failures (including cancellation); the public callback reports search results. */
    synchronized boolean enableExclusiveFind(IFormStateListener form, Consumer<Throwable> completion) {
        if (!Platform.isFxApplicationThread()) throw new IllegalStateException("FX thread required");
        if (finder != null || progressTaskExecutor != null || completion == null
                || !(dataSet instanceof ISQLDataSet) || availableRows(form, true) == null) return false;
        finder = new OptIn(form, completion);
        workerAttachmentRevision++;
        return true;
    }

    synchronized void cancelExclusiveFind() {
        if (query != null && query.search != null) query.search.cancelled = true;
    }

    void submitFind(Runnable job) {
        ru.inversion.fx.app.ThreadPoolManager.getInstance().fixedExecutor().execute(job);
    }

    /** Same exclusive read-only attachment as paging. An empty cursor or busy form skips the call. */
    synchronized boolean enableExclusiveRefresh(IFormStateListener form, Consumer<Throwable> completion) {
        if (!Platform.isFxApplicationThread()) throw new IllegalStateException("FX thread required");
        if (refresh != null || completion == null || !(dataSet instanceof ISQLDataSet)
                || availableRows(form, true) == null) return false;
        refresh = new OptIn(form, completion);
        workerAttachmentRevision++;
        return true;
    }

    void submitRefresh(Runnable job) {
        ru.inversion.fx.app.ThreadPoolManager.getInstance().fixedExecutor().execute(job);
    }

    /** Same exclusive reader and read-only form contract as executeJInvQuery, until close. */
    synchronized boolean enableExclusivePaging(IFormStateListener form, Consumer<Throwable> completion) {
        if (!Platform.isFxApplicationThread()) throw new IllegalStateException("FX thread required");
        if (paging != null || completion == null || !(dataSet instanceof ISQLDataSet)
                || availableRows(form, true) == null) return false;
        paging = new OptIn(form, completion);
        workerAttachmentRevision++;
        return true;
    }

    // Once opted in, even a refused trigger must never fall through to synchronous reading.
    private boolean triggerPage() {
        OptIn request = paging;
        if (request == null) return false;
        if (!eof.get()) startQuery(request.form(), true, false, request.completion(), Operation.PAGE);
        return true;
    }

    void submitPage(Runnable job) {
        ru.inversion.fx.app.ThreadPoolManager.getInstance().fixedExecutor().execute(job);
    }

    private DataSetObservableList<T> availableRows(IFormStateListener form, boolean jinv) {
        return availableRows(form, jinv, false);
    }

    private DataSetObservableList<T> availableRows(IFormStateListener form, boolean jinv, boolean marks) {
        if (installingTable || operationBusy()
                || dataSet == null || tableView == null || !ownsProjection()
                || (jinv ? !supportsJInvQuery(marks) : tableView instanceof JInvTable<?> || !controlList.isEmpty())
                || isEnableMark() != marks || tableView.isEditable()
                || tableView.itemsProperty().isBound() || tableView.getSelectionModel() == null
                || tableView.getSelectionModel().selectedIndexProperty() != selectionIndex
                || form == null || form.getFormWait() == null || form.getState() != StateEnum.ACTIVE
                || (invalidResult != null && tableView.getItems() != invalidResult.placeholder())
                || !((invalidResult == null ? tableView.getItems() : invalidResult.rows()) instanceof DataSetObservableList<T> rows)
                || rows.isSuspended() || rows.isPublishing() || dataSet.getRows() != rows)
            return null;
        return rows;
    }

    private boolean startQuery(IFormStateListener form, boolean jinv, boolean readAllRecords,
                               Consumer<Throwable> completion) {
        return startQuery(form, jinv, readAllRecords, completion, Operation.QUERY);
    }

    private boolean startQuery(IFormStateListener form, boolean jinv, boolean readAllRecords,
                               Consumer<Throwable> completion, Operation kind) {
        return startQuery(form, jinv, readAllRecords, completion, kind, null, null, null);
    }

    private boolean startQuery(IFormStateListener form, boolean jinv, boolean readAllRecords,
                               Consumer<Throwable> completion, Operation kind, Search search, FilterRequest filter, SortRequest<T> sort) {
        if (!Platform.isFxApplicationThread()) throw new IllegalStateException("FX thread required");
        java.util.Objects.requireNonNull(completion);
        Query operation;
        synchronized (this) {
            if (invalidResult != null && (!jinv || kind != Operation.QUERY && kind != Operation.FILTER)) return false;
            boolean marks = kind == Operation.MARK || invalidResult != null && invalidResult.mark() != null;
            if (marks && (marking == null || marking.form() != form || !markTable() || kind != Operation.MARK && kind != Operation.QUERY)) return false;
            DataSetObservableList<T> rows = availableRows(form, jinv, marks);
            boolean sortingRequest = sort != null || (invalidResult != null && invalidResult.sort() != null);
            if (rows == null || (marks && !((XXIDataSet<?>) dataSet).isSupportMark()) || (sortingRequest && (filter != null || ((JInvTable<?>) tableView).isBigTableMode()))
                    || (!marks && !sortingRequest && (filter != null || invalidResult != null) && !standardF7())) return false;
            ScanConfig scan = null;
            if (jinv && ((JInvTable<?>) tableView).isBigTableMode()) {
                scan = scanConfig((JInvTable<?>) tableView);
                if (scan == null) return false;
            }
            emptyProperty();
            operation = new Query(rows, jinv, scan, completion, kind, search, filter, sort);
            if (kind == Operation.REFRESH && operation.target == null) return false;
            if (sorting == null) appliedKeys = headerKeys();
            query = operation;
            workerAttachmentRevision++;
            invalidateProjection();
        }
        return operation.start(form, readAllRecords);
    }

    private final class Query {
        final IDataSet<T> source = dataSet;
        final TableView<T> view = tableView;
        final InvalidResult<T> recovery = invalidResult;
        final ObservableList<T> detached = recovery == null ? FXCollections.observableArrayList() : recovery.placeholder();
        final DataSetObservableList<T> rows;
        final Consumer<Throwable> completion;
        volatile boolean closing;
        Runnable releaseWait;
        boolean suspended;
        Throwable failure;

        final boolean jinv;
        final ScanConfig scan;

        final Operation kind;
        final Search search;
        final FilterRequest filter;
        final SortRequest<T> sort;
        SortState<T> sorted;
        final boolean saveMarks;
        volatile boolean markCancelled;
        MarkState attemptedMark;
        boolean markingOperation() { return kind == Operation.MARK || recovery != null && recovery.mark() != null; }
        boolean sortingOperation() { return sort != null || recovery != null && recovery.sort() != null; }
        final T target;
        final int savedCursor;
        Boolean pageEnd;

        Query(DataSetObservableList<T> rows, boolean jinv, ScanConfig scan, Consumer<Throwable> completion, Operation kind, Search search, FilterRequest filter, SortRequest<T> sort) {
            this.sort = sort;
            this.search = search;
            this.filter = filter;
            this.kind = kind;
            saveMarks = kind == Operation.MARK && savePrevMarkedRowsProperty.get();
            savedCursor = kind == Operation.QUERY ? -1 : source.getCurrentRowNum();
            target = kind == Operation.REFRESH && savedCursor >= 0 && savedCursor < rows.size()
                    ? rows.get(savedCursor) : null;
            this.scan = scan;
            this.jinv = jinv;
            this.rows = rows;
            this.completion = completion;
        }

        boolean current(ObservableList<T> expected) {
            return !closing && ownsProjection() && view.getItems() == expected
                    && !view.itemsProperty().isBound() && view.getSelectionModel() != null
                    && view.getSelectionModel().selectedIndexProperty() == selectionIndex;
        }

        private boolean releasingWait;

        private void waitRetired() {
            // FormWait also retires the registration on our own normal release.
            synchronized (DSFXAdapter.this) {
                if (!releasingWait && query == this) closing = true;
            }
        }

        boolean prepare(IFormStateListener form) {
            releaseWait = FormWait.acquire(form, new ru.inversion.fx.form.action.JInvAction(),
                    scan == null && kind == Operation.QUERY && recovery == null ? null : this::waitRetired);
            if (!current(recovery == null ? rows : detached) || form.getState() != StateEnum.WAIT)
                throw new IllegalStateException("Query preparation interrupted");
            if (jinv && !configurationCurrent()) return false;
            replaceItems(view, detached);
            if (current(detached) && (kind == Operation.PAGE || sorting != null && !sortingOperation() && scan == null))
                restoreHeader(List.of(), List.of());
            if (!current(detached)) throw new IllegalStateException("Table detached");
            // Both WAIT and setItems can synchronously switch the FullScan policy.
            return !jinv || (form.getState() == StateEnum.WAIT && configurationCurrent());
        }

        boolean start(IFormStateListener form, boolean readAllRecords) {
            boolean accepted = true;
            try {
                accepted = prepare(form);
                if (accepted) {
                    submit(readAllRecords);
                    return true;
                }
            } catch (Throwable error) {
                failure = error;
            }
            finish(accepted);
            return accepted;
        }

        void submit(boolean readAllRecords) {
            rows.suspend();
            suspended = true;
            if (kind != Operation.QUERY) {
                watch();
                if (kind == Operation.MARK) submitMark(this::markRows);
                else if (kind == Operation.REFRESH) submitRefresh(this::refreshRow);
                else if (sort != null) submitSort(this::sortRows);
                else if (filter != null) submitFilter(this::applyFilter);
                else if (search != null) submitFind(this::rowFinder);
                else submitPage(this::fetchPage);
            } else if (recovery != null) {
                watch();
                submitRecovery(() -> execute(readAllRecords, false));
            } else if (scan == null) {
                ru.inversion.fx.app.ThreadPoolManager.getInstance().fixedExecutor()
                        .execute(() -> execute(readAllRecords, false));
            } else {
                watch();
                submitFullScanTask(() -> checkScan(readAllRecords));
            }
        }

        boolean configurationCurrent() {
            return supportsJInvQuery(markingOperation()) && scanConfigurationCurrent() && (markingOperation() || sortingOperation() || (filter == null && recovery == null) || standardF7());
        }

        boolean scanConfigurationCurrent() {
            JInvTable<?> table = (JInvTable<?>) view;
            if (scan == null) return !table.isBigTableMode();
            return table.isBigTableMode() && scan.name().equals(table.getBigTableName())
                    && table.getController() == scan.controller()
                    && scan.controller().getViewContext() == scan.owner();
        }

        // FX changes after submission must invalidate a queued worker without FX reads on that worker.
        // A mode change revokes queued paging or refresh, but the same table still owns its rows.
        volatile boolean modeRevoked;
        final javafx.beans.InvalidationListener revokeMode = ignored -> modeRevoked = true;
        volatile boolean invalidated;
        private ReadOnlyObjectProperty<?> controllerProperty;
        final javafx.beans.InvalidationListener invalidate = ignored -> invalidated = true;
        final javafx.collections.MapChangeListener<Object, Object> ownership = change -> {
            Object key = change.getKey();
            if ((markingOperation() || isFilter() || recovering() || sortingOperation()) && JInvTable.PROPERTY_BIG_TABLE.equals(key)) {
                modeRevoked = true;
                return;
            }
            if (PROPERTY_DATA_SET_ADAPTER.equals(key) || JInvFXFormController.PROPERTY_CONTROLLER.equals(key)
                    || JInvTable.PROPERTY_BIG_TABLE.equals(key)
                    || JInvTable.PROPERTY_BIG_TABLE_NAME.equals(key)) invalidated = true;
        };

        boolean isFilter() { return filter != null; }
        boolean recovering() { return recovery != null; }

        void watch() {
            controllerProperty = ((JInvTable<?>) view).controllerProperty();
            if (controllerProperty != null) controllerProperty.addListener(invalidate);
            view.parentProperty().addListener(invalidate);
            if (kind != Operation.QUERY || recovery != null) {
                ((JInvTable<?>) view).readOnlyProperty().addListener(revokeMode);
                view.editableProperty().addListener(revokeMode);
                if (markingOperation()) enableMarkProperty.addListener(revokeMode);
            }
            view.itemsProperty().addListener(invalidate);
            view.selectionModelProperty().addListener(invalidate);
            view.getProperties().addListener(ownership);
        }

        void unwatch() {
            if (controllerProperty != null) controllerProperty.removeListener(invalidate);
            view.parentProperty().removeListener(invalidate);
            if (kind != Operation.QUERY || recovery != null) {
                ((JInvTable<?>) view).readOnlyProperty().removeListener(revokeMode);
                view.editableProperty().removeListener(revokeMode);
                if (markingOperation()) enableMarkProperty.removeListener(revokeMode);
            }
            view.itemsProperty().removeListener(invalidate);
            view.selectionModelProperty().removeListener(invalidate);
            view.getProperties().removeListener(ownership);
        }

        boolean eligible() {
            return query == this && !closing && !invalidated && !modeRevoked && !markCancelled && dataSet == source
                    && (sort == null || !sort.cancelled.get())
                    && (search == null || !search.cancelled) && (filter == null || !filter.cancelled.get());
        }

        void requireAdmission() {
            // This check linearizes admission with close(). Never hold the monitor across SQL.
            synchronized (DSFXAdapter.this) {
                if (!eligible()) throw new java.util.concurrent.CancellationException("Query no longer current");
            }
        }

        void checkScan(boolean readAllRecords) {
            try {
                requireAdmission();
                XXIDataSet<?> xds = (XXIDataSet<?>) source;
                Integer count = null;
                if (!xds.checkForFullScan(scan.name())) {
                    requireAdmission();
                    try (var aggregate = xds.createAggregatorBuilder(false, false).add("*", AggrFuncEnum.COUNT).build()) {
                        aggregate.execute();
                        count = TypeConverter.convert(aggregate.getValues().values().iterator().next(), Integer.class);
                        java.util.Objects.requireNonNull(count);
                    }
                }
                Integer records = count;
                Platform.runLater(() -> decide(records, readAllRecords));
            } catch (Throwable error) {
                failure = error;
                Platform.runLater(this::finish);
            }
        }

        void decide(Integer records, boolean readAllRecords) {
            try {
                boolean ask = records == null || records > scan.maxRecords();
                boolean reset = records == null || (ask && records > scan.maxSorted());
                if (!eligible() || !current(detached) || !configurationCurrent()
                        || (ask && !confirmFullScan(scan.owner(), records, reset))
                        || !eligible() || !current(detached) || !configurationCurrent())
                    throw new java.util.concurrent.CancellationException("FullScan cancelled");
                submitFullScanTask(() -> execute(readAllRecords, reset));
            } catch (Throwable error) {
                failure = error;
                finish();
            }
        }

        void execute(boolean readAllRecords, boolean reset) {
            try {
                if (scan != null || recovery != null) requireAdmission();
                // SQLDataSet removes pending predicates when reader startup fails.
                // Rebuild the temporary filter from the SQL snapshot, not the dialog display.
                if (markingOperation()) recovery.mark().restore((XXIDataSet<?>) source);
                else if (sortingOperation()) recovery.sort().restore((ISQLDataSet<?>) source);
                else if (recovery != null) applyFilterValues((ISQLDataSet<?>) source, recovery.values());
                if (reset) ((XXIDataSet<?>) source).setOrderBy(null);
                source.executeQuery(readAllRecords);
                querySucceeded = true;
            } catch (Throwable error) {
                failure = error;
            } finally {
                Platform.runLater(this::finish);
            }
        }

        void markRows() {
            try {
                requireAdmission();
                var xxi = (XXIDataSet<?>) source;
                var state = new MarkState(xxi.getOrderBy(), SortState.filters(xxi, true), SortState.filters(xxi, false));
                requireAdmission();
                attemptedMark = state;
                // Includes the query and MARK_ALL event. Never replay a possibly committed mutation.
                xxi.markAllRows(saveMarks);
                querySucceeded = true;
            } catch (Throwable error) {
                failure = error;
            } finally {
                Platform.runLater(this::finish);
            }
        }

        void sortRows() {
            try {
                requireAdmission();
                ISQLDataSet<?> sql = (ISQLDataSet<?>) source;
                var state = new SortState<>(sort, SortState.filters(sql, true), SortState.filters(sql, false));
                requireAdmission();
                sorted = state;
                sql.setOrderBy(sort.expression());
                source.executeQuery(false);
                querySucceeded = true;
            } catch (Throwable error) {
                failure = error;
            } finally {
                Platform.runLater(this::finish);
            }
        }

        boolean filterApplied;
        boolean querySucceeded;

        void applyFilter() {
            try {
                requireAdmission();
                // Once the filter changes, attempt its query exactly once, even on late cancellation.
                applyFilterValues((ISQLDataSet<?>) source, filter.values);
                filterApplied = true;
                source.executeQuery(false);
                querySucceeded = true;
            } catch (Throwable error) {
                failure = error;
            } finally {
                Platform.runLater(this::finish);
            }
        }

        void refreshRow() {
            try {
                requireAdmission();
                if (source.getCurrentRowNum() != savedCursor || source.getCurrentRow() != target)
                    throw new java.util.concurrent.CancellationException("Current row changed");
                ((ISQLDataSet<?>) source).refreshCurrentRowFromDB();
            } catch (Throwable error) {
                failure = error;
            } finally {
                Platform.runLater(this::finish);
            }
        }

        void rowFinder() {
            try {
                requireAdmission();
                int start = Math.max(0, search.start);
                while (true) {
                    int loaded = rows.size();
                    if (start < loaded && source.findRow(start, row -> {
                        requireAdmission();
                        boolean match = search.predicate.test(row);
                        requireAdmission();
                        return match;
                    })) {
                        search.found = true;
                        break;
                    }
                    requireAdmission();
                    if (search.atEnd || !source.swappingData()) {
                        requireAdmission();
                        pageEnd = true;
                        break;
                    }
                    requireAdmission();
                    start = Math.max(start, loaded);
                }
            } catch (Throwable error) {
                failure = error;
            } finally {
                Platform.runLater(this::finish);
            }
        }

        void fetchPage() {
            try {
                requireAdmission();
                pageEnd = !source.swappingData();
            } catch (Throwable error) {
                failure = error;
            } finally {
                Platform.runLater(this::finish);
            }
        }

        void restore() {
            if (kind == Operation.PAGE && suspended) cleanup(() -> {
                if (savedCursor >= 0 && savedCursor < rows.size() && source.getCurrentRowNum() != savedCursor)
                    source.setCurrentRowNum(savedCursor);
            });
            if (suspended) rows.resume();
            if (!current(detached) || invalidated || (scan != null && !(kind == Operation.QUERY ? configurationCurrent() : scanConfigurationCurrent()))) return;
            if (attemptedMark != null && !eligible()) querySucceeded = false;
            if (attemptedMark != null || filterApplied || recovery != null || sorted != null) {
                if (!querySucceeded) {
                    if (attemptedMark != null) invalidResult = new InvalidResult<>(rows, detached, null, null, null, attemptedMark);
                    else if (sorted != null) invalidResult = new InvalidResult<>(rows, detached, null, null, sorted, null);
                    else if (filterApplied)
                        invalidResult = new InvalidResult<>(rows, detached, filter.display, filter.values, null, null);
                    if (!markingOperation() && !sortingOperation()) view.getProperties().remove(JInvTable.PROPERTY_FILTER);
                    if (current(detached)) emptyProperty.set(true);
                    if (current(detached)) projectCurrentRow(source, null, () -> current(detached));
                    return;
                }
                invalidResult = null;
                if (!markingOperation() && !sortingOperation())
                    view.getProperties().put(JInvTable.PROPERTY_FILTER, filterApplied ? filter.display : recovery.display());
                if (!current(detached)) return;
            }
            if (pageEnd != null) eof.set(pageEnd);
            else if ((markingOperation() || kind == Operation.QUERY || filter != null || sort != null) && jinv && failure == null && suspended) eof.set(false);
            if (!current(detached)) return;
            updateEmptyProperty();
            int cursor = source.getCurrentRowNum();
            if (!current(detached)) return;
            var pending = sortingOperation() ? headerKeys() : List.<SortKey<T>>of();
            replaceItems(view, rows);
            if (!current(rows)) return;
            if (sortingOperation()) {
                // A rejected or cancelled submission leaves the previous rows in place.
                var requested = sort == null ? recovery.sort().request().keys() : sort.keys();
                var previous = appliedKeys;
                if (querySucceeded) appliedKeys = requested;
                restoreHeader(previous, requested);
            } else if (markingOperation() || kind == Operation.PAGE || sorting != null && scan == null) {
                restoreHeader(List.of(), pending);
            }
            if (!current(rows)) return;
            boolean valid = cursor >= 0 && cursor < rows.size();
            if (valid) view.getSelectionModel().clearAndSelect(cursor);
            else view.getSelectionModel().clearSelection();
            if (markingOperation() && current(rows)) view.refresh();
            if (jinv && current(rows))
                projectCurrentRow(source, valid ? rows.get(cursor) : null, () -> query == this && current(rows));
        }

        void cleanup(Runnable step) {
            try {
                step.run();
            } catch (Throwable error) {
                if (failure == null) failure = error;
                else if (failure != error) failure.addSuppressed(error);
            }
        }

        void finish() {
            finish(true);
        }

        void finish(boolean accepted) {
            if ((scan != null || kind != Operation.QUERY || recovery != null) && suspended) cleanup(this::unwatch);
            cleanup(this::restore);
            // ACTIVE listeners run synchronously. Keep admission closed through WAIT release.
            if (releaseWait != null) {
                releasingWait = true;
                cleanup(releaseWait);
            }
            if (accepted && sort != null && failure == null && eligible() && current(rows) && configurationCurrent() && !sort.keys().isEmpty())
                cleanup(() -> view.scrollToColumn(sort.keys().getFirst().column()));
            synchronized (DSFXAdapter.this) {
                // WAIT listeners can also replace items or transfer table ownership.
                if ((markingOperation() || filter != null || sort != null || recovery != null) && failure == null
                        && (!eligible() || !current(rows) || !configurationCurrent()))
                    failure = new java.util.concurrent.CancellationException("Table operation no longer current");
                if (!current(invalidResult == null ? rows : invalidResult.placeholder())) cleanup(DSFXAdapter.this::retireAttachment);
                query = null;
            }
            if (accepted && search != null && current(rows) && dataSet == source) {
                cleanup(() -> search.deliver(failure, view));
            }
            if (accepted) completion.accept(failure);
            else if (failure != null) throw new IllegalStateException("Query admission cleanup failed", failure);
        }
    }

    /** */
    public void executeQuery() {
        executeQuery(null);
    }

    /** */
    public void executeQuery( BiConsumer< Boolean, Throwable> clb) {
        executeQuery(clb, null, true);
    }

    /** */
    public void executeQuery( BiConsumer< Boolean, Throwable> clb, IFormStateListener stateListener, boolean parallel ) {
        executeQuery(clb, stateListener, parallel, false);
    }

    /** Проверка того при выполнении запроса возможен FullScan большой таблицы */
    private boolean checkForFullScan() throws DataSetException {

        if( U.containsNull(tableView, getDataSet()) || !(tableView instanceof JInvTable) || !(getDataSet() instanceof XXIDataSet)) {
            return true;
        }

        JInvTable table = (JInvTable) tableView;

        if (!table.isBigTableMode()) {
            return true;
        }

        JInvFXFormController<?> controller = table.getController();
        ViewContext vc = null;

        if (controller != null) {
            vc = controller.getViewContext();
        }

        if( vc != null ) {

            XXIDataSet xds = (XXIDataSet) getDataSet();

            if (xds.checkForFullScan(table.getBigTableName())) {

                if (Alerts.yesNo(vc,
                        null,
                        bundle.getString("FULL_SEARCH_OF_DOCS"),
                        bundle.getString("NUM_OF_DOCS"))) {
                    xds.setOrderBy(null);
                } else {
                    return false;
                }
            } else {

                IAppProperties dbProp = BaseApp.APP().getProperties(PropertiesTypeEnum.DB_GLOBAL);
                int maxRecordCount = dbProp.getIntegerProperty("BIG_T_MAX_RECORD", 100);
                int maxSortedCount = dbProp.getIntegerProperty("BIG_T_MAX_SORTED", 1000);

                IAggregator agr = xds.createAggregatorBuilder(false, false).add("*", AggrFuncEnum.COUNT).build();

                agr.execute();

                int recordCount = TypeConverter.convert(agr.getValues().values().toArray()[0], Integer.class);

                if (recordCount > maxRecordCount) {

                    boolean clearOrderBy = recordCount > maxSortedCount;

                    if (Alerts.yesNo(vc,
                            null,
                            java.text.MessageFormat.format(bundle.getString("QUERY_RET_NREC"), new Object[]{recordCount}),
                            clearOrderBy ? bundle.getString("SORT_CANCELED") : "")) {
                        if (clearOrderBy) {
                            xds.setOrderBy(null);
                        }
                    } else // return
                    {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    /** Проверка того при выполнении запроса возможен FullScan большой таблицы */
    private int checkForFullScan( Holder<Integer> recordCount ) throws DataSetException {

        if( U.containsNull( tableView, getDataSet() )
            ||
            !isXXI()
            ||
            !isJInvTable()
        )
            return 0;

        JInvTable table = (JInvTable)tableView;

        if( !table.isBigTableMode() || table.getController() == null )
            return 0;

        XXIDataSet xds = (XXIDataSet) getDataSet();

        if( xds.checkForFullScan( table.getBigTableName() ) ) {
            return 1;
        }
        else
        {
            IAppProperties dbProp = BaseApp.APP().getProperties(PropertiesTypeEnum.DB_GLOBAL);
            int maxRecordCount = dbProp.getIntegerProperty("BIG_T_MAX_RECORD", 100);
            int maxSortedCount = dbProp.getIntegerProperty("BIG_T_MAX_SORTED", 1000);

            IAggregator agr = xds.createAggregatorBuilder(false, false).add("*", AggrFuncEnum.COUNT).build();

            agr.execute();

            int nCount = TypeConverter.convert( agr.getValues().values().toArray()[0], Integer.class );

            if( nCount > maxRecordCount) {

                recordCount.set( nCount );

                return nCount > maxSortedCount ? 3 : 2;
            }
        }

        return 0;
    }

    /** Предупреждение о FullScan */
    private void alertFullScan( ViewContext vc, IFormStateListener stateListener, XXIDataSet xds, int value, int recordCount, Runnable run ) {

        boolean doRun = false;

        if( value == 1 )
        {
            if( Alerts.yesNo( vc, null, bundle.getString("FULL_SEARCH_OF_DOCS"), bundle.getString("NUM_OF_DOCS") ) )
            {
                xds.setOrderBy( null );
                doRun = true;
            }
        }
        else
        {
            if (Alerts.yesNo( vc,
                    null,
                    java.text.MessageFormat.format( bundle.getString("QUERY_RET_NREC"), new Object[]{recordCount}),
                    value == 3 ? bundle.getString("SORT_CANCELED") : ""))
            {
                if( value == 3 )
                    xds.setOrderBy(null);

                doRun = true;
            }
        }

        if( doRun ) {
            new JInvParallelAction( (e)->run.run(), stateListener ).handle();
        }
    }

    /** */
    public void executeQuery(BiConsumer< Boolean, Throwable> clb, IFormStateListener stateListener, boolean parallel, boolean readAllRecords ) {

        if (legacyBulk || query != null) throw new IllegalStateException("Exclusive query in progress");
        LegacyProjection failed = legacyFailure;
        if (failed != null) {
            if (!Platform.isFxApplicationThread() || !parallel || readAllRecords || !failed.current(failed.detached)
                    || !(tableView instanceof JInvTable<?> table)
                    || stateListener != null && table.getController() != stateListener)
                throw new IllegalStateException("Legacy mark recovery requires a standard refresh");
            legacyBulk = true;
            failed.recovery = true;
            failed.releasing = false;
            failed.release = null;
            failed.completion = clb;
            launchBulk(failed, table, false);
            return;
        }
        if (invalidResult != null) {
            // The standard controller refresh must not run a legacy query behind the placeholder.
            OptIn request = invalidResult.mark() != null ? marking : invalidResult.sort() == null ? f7 : sorting;
            if (!parallel || request == null || !Platform.isFxApplicationThread()
                    || (stateListener != null && stateListener != request.form()))
                throw new IllegalStateException("Table recovery requires the owning FX form and an asynchronous query");
            Consumer<Throwable> finished = clb == null ? request.completion() : error -> clb.accept(error == null, error);
            if (!startQuery(request.form(), true, readAllRecords, finished))
                throw new IllegalStateException("Table recovery refused");
            return;
        }
        if( getDataSet() == null ) {
            return;
        }

        final BiConsumer< Boolean, Throwable> callBack = (clb == null) ? ( t, th ) -> {
            if (!t && th != null) {
                Platform.runLater(() -> JInvErrorService.handleException(null, th));
            }
        } : clb;

        final IFormStateListener frmStateListener = stateListener != null ? stateListener : ((JInvTable) tableView).getController();

        Runnable executeRun = new Runnable() {
            @Override
            public void run() {
                try {
                    getDataSet( ).executeQuery( readAllRecords );
                    callBack.accept( true, null );
                } catch( Throwable th ) {
                    positionRow    ( 0 );
                    callBack.accept( false, th );
                }
            }
        };

        if( parallel )
        {

            // Сбрасываем пометку, перед запросом данных
            getTable().getSelectionModel().clearSelection();

            new JInvParallelAction( (e)->
                {
                    synchronized (DATA_SET_LOCK) {

                        try {

                            final Holder<Integer> recordCount = new Holder<>(0);

                            int value = checkForFullScan( recordCount );

                            if( value > 0 ) {

                                final ViewContext vc = ((JInvTable)getTable()).getController().getViewContext();

                                Platform.runLater (
                                    ()-> alertFullScan( vc, frmStateListener, (XXIDataSet)getDataSet(), value, recordCount.get(), executeRun )
                                );
                            }//end if
                            else
                            {
                                getDataSet( ).executeQuery( readAllRecords );
                                callBack.accept( true, null );
                            }
                        } catch( Throwable th ) {
                            positionRow    ( 0 );
                            callBack.accept( false, th );
                        }
                    }//end sync
                }, frmStateListener
            ).handle();
        }
        else
        {
            synchronized( DATA_SET_LOCK )
            {
                try {
                    try {
                        if (!checkForFullScan()) {
                            return;
                        }
                        getDataSet().executeQuery(readAllRecords);
                    } catch (Throwable th) {
                        callBack.accept(false, th);
                        return;
                    }
                    callBack.accept(true, null);
                } finally {
                    positionRow(0);
                }
            }
        }
    }

    /** Обновление записи */
    public void refreshRow(int index) {
        if (legacyFailure != null || legacyBulk || query != null || invalidResult != null) return;
        var attachment = dataSet;
        long revision = workerAttachmentRevision;
        if (attachment == null) return;
        Platform.runLater(() -> {
            var table = getTable();
            if (table == null || !ownsViewAttachment(table, attachment, revision)) return;
            var items = table.getItems();
            if (index >= 0 && index < items.size()) {
                int focused = table.getSelectionModel().getFocusedIndex();
                T row = items.get(index);
                if (!ownsViewAttachment(table, attachment, revision) || table.getItems() != items) return;
                items.set(index, row);
                // Слушатель списка может синхронно снять привязку.
                if (ownsViewAttachment(table, attachment, revision) && table.getItems() == items)
                    table.getSelectionModel().focus(focused);
            }
        });
    }

    /** Позиционирование текущей записи */
    private void positionRow( int index ) {
        positionRow(index, dataSet);
    }

    private void positionRow(int index, IDataSet<T> attachment) {
        if (attachment == null)
            return;
        long revision = workerAttachmentRevision;
        Platform.runLater(() -> {
            if (revision != workerAttachmentRevision || dataSet != attachment || !ownsProjection())
                return;

            //rowList.refresh();

            if( index >= 0 && getTable().getItems().size() > index )
            {
                if( isJInvTable() )
                {
                    JInvTable jtbl = (JInvTable) tableView;

                    if( ignoreCheckScrolling || !jtbl.isVisibleRow(index) ) {
                        tableView.scrollTo(index);
                    }
                }
                else
                {
                    tableView.scrollTo(index);
                }

                if (revision != workerAttachmentRevision || dataSet != attachment || !ownsProjection()) return;
                if( tableView.getSelectionModel() != null ) {
                    boolean previous = insideInSetTableSelection;
                    insideInSetTableSelection = true;
                    try {
                        tableView.getSelectionModel().select(index);
                    }
                    finally {
                        insideInSetTableSelection = previous;
                    }
                }
            }
//logger.debug("exit LA positionRow: index - {}", index );
        });
//logger.debug("exit positionRow: index - {}", index );

    }

    /**
     * Установить модификатор фильтра,
     * позволяющий динамически добавлять поля фильтрации и
     * изменять введенные пользователем условия отбора
     *
     * @param filterModifier
     */
    public void setFilterModifier(IFilterModifier filterModifier) {
        this.filterModifier = filterModifier;
    }

    public IFilterModifier getFilterModifier() {
        return this.filterModifier;
    }

    /**
     * Принимает мапу значений для фильтра.
     * @param filterValues
     * @throws ru.inversion.dataset.DataSetException
     */
    public void setFilterValues ( List<? extends IFilterItem> filterValues ) throws DataSetException
    {
        if (isF7Busy() || invalidResult != null) return;
        IDataSet ds = getDataSet ();

        if( isSQL() )
        {
            ISQLDataSet<?> sds = (ISQLDataSet) ds;

            applyFilterValues(sds, filterValues);

            if( !savePrevMarkedRowsProperty.get() )
                clearMark ();

        }//end if
    }


    private static void applyFilterValues(ISQLDataSet<?> source, List<? extends IFilterItem> values)
            throws DataSetException {
        if (source.setFilter(values, false, false) == 0) source.clearFilter(false);
    }

    @Deprecated
    public boolean getFilterMode() {
        return false;
    }

    /**
     * Показывает диалог фильтра F7/F8
     * @param stage
     */
    public void showFilterDialog ( Stage stage ){
        if (!isF7Busy()) showFilterDialog(ViewContext.of( stage ));
    }

    /**
     * Показывает диалог фильтра F7/F8
     */
    public void showFilterDialog ( ViewContext viewContext )
    {
        if (isF7Busy() || (f7 != null && !standardF7())) return;
        if( !isSQL() )
            return;

        boolean exclusive = isExclusiveF7();
        new FXFormLauncher<> (getTaskContext (), viewContext, F7DialogFormController.class)
            .dialogMode (VM_EDIT)
            .dataObject (this)
            .callback((ok, ctrl) -> afterF7(ok, exclusive))
            .doModal ();
    }

    void afterF7(AbstractBaseController.FormReturnEnum result, boolean exclusive) {
        if (result != RET_OK || exclusive || isF7Busy()) return;
        final TableView<T> table = getTable();
        table.getSelectionModel().clearSelection();
        table.getFocusModel().focus(-1);
        final AbstractBaseController<?> controller = Controls.getControllerFromControl(table);
        if (controller != null) controller.onRefreshData(this);
        else executeQuery();
    }

    /** Признак что DataSet is SQLDataSet */
    public boolean isSQL() {
        return getDataSet() != null && getDataSet() instanceof SQLDataSet;
    }

    /** Признак что DataSet is XXIDataSet */
    public boolean isXXI() {
        return getDataSet() != null && getDataSet() instanceof XXIDataSet;
    }

    /** Признак что TableView is JInvTable */
    public boolean isJInvTable() { return tableView != null && tableView instanceof JInvTable; }


    /** */
    @Override
    public void markAction(DataSetMarkEvent<T> event) {
        if (legacyFailure != null || legacyBulk || query != null || invalidResult != null) return;
        if( event.getIndex() != -1 ) {
            refreshRow( event.getIndex() );
            //tableView.requestFocus();
        }
    }

    public boolean isEnd() {
        return eof.get();
    }

    public void setEnd(boolean val) {
        eof.set(val);
    }

    /**
     * Свойство конца данных при подкачке
     */
    public BooleanProperty endProperty() {
        return eof;
    }

    /**
     * Метод выполняется после инициализации адаптера.
     * @
     * В частности после первого executeQuery
     */
    public void afterInit() {
        if (actionScope != null) {
            actionScope.actions(false);
        }

        if( !isControlsWithOrderAdded() ) {
            changeControlsOrderFromSceneGraph();
        }

        Collections.sort( controlList );
    }

    private boolean isControlsWithOrderAdded() {
        boolean result = false;
        for (BindControlInfo info : controlList) {
            if (info.getOrder() != 0) {
                result = true;
                break;
            }
        }
        return result;
    }

    private void changeControlsOrderFromSceneGraph() {

        if (tableView != null && tableView instanceof JInvTable) {
            JInvFXFormController controller = ((JInvTable) tableView).getController();
            if (controller != null) {
                Parent parent = controller.getContentPane();
                List<Control> listControls = Controls.getControlList(parent, null);

                int order = 0;
                int countFind = 0;

                for (Control control : listControls) {

                    if (countFind == controlList.size()) {
                        break;
                    }

                    for (BindControlInfo info : controlList) {

                        if (info.getComponent() != null && info.getComponent().equals(control)) {
                            info.setOrder(order);
                            countFind++;
                            order++;
                            break;
                        }
                    }
                }
            }
        }
    }

    public OrderByManager getOrderByManager() {
        return orderByManager;
    }

    public void setOrderByManager(OrderByManager sortButtonManager) {
        this.orderByManager = sortButtonManager;
    }

    /** */
    private void refreshCurrentRow() {
        if (legacyBulk || query != null || dataSet == null || !ownsProjection()) return;

        insideInSetCurrentRow = true;

        try {
            dataSet.setCurrentRowNum( tableView.getSelectionModel().getSelectedIndex() );
        }
        finally {
            insideInSetCurrentRow = false;
        }
    }

    /** */
    private void addColumnToTableByControl( Control control, IEntityProperty<T,?> pd, Callback<T, ?> callback )
    {
        if( !U.containsNull( pd, control, tableView )
            && tableView.isTableMenuButtonVisible()
            && tableView.getColumnResizePolicy().equals(UNCONSTRAINED_RESIZE_POLICY)
            && !checkColumnWithFieldNameExists(pd.getColumnName())
        )
        {
            StringProperty title = new SimpleStringProperty( pd.getPropertyName() );
            StringProperty label = control instanceof IJInvControl inv ? inv.labelTextProperty() : null;

            if( label != null)
            {
                AbstractBaseController<?> controller = Controls.getControllerFromControl(control);

                // пробуем вытащить название столбца из бандла по имени поля из БД
                // даже если нет привязанного лейбла
                if ( S.isNullOrEmpty(label.getValue()) && controller != null )
                {
                    String bundleString = S.EMPTY_STRING;

                    if( pd.getProxyFor() != null )
                        bundleString = controller.getBundleString(pd.getProxyFor().getPropertyName());

                    if( S.isNullOrEmpty(bundleString) )
                        bundleString = controller.getBundleString(pd.getPropertyName());

                    label.setValue(bundleString);
                }

                title = label;
            }

            JInvTableColumn<T,?> column = Controls.createColumnByClass( pd.getType(), pd.getPropertyName(), title );
            //column.setFieldName( pd.getPropertyName() );

            TaskContext context = getTaskContext();
            String orderBy = context == null ? null : pd.makeOrderBy(context.dialect());

            if( !S.isNullOrEmpty(orderBy) )
                column.getProperties().put(COLUMN_ORDERBY, orderBy);

            column.setSortable( !S.isNullOrEmpty(orderBy) );

            if( pd.isTransient() )
                column.getProperties().put(COLUMN_TRANSIENT, Boolean.TRUE);

            if (context != null) trySetQueryExpr(pd, column);

            IEntityProperty<T,?> proxyFor = pd.getProxyFor();
            if (proxyFor != null) {
                column.getProperties().put(COLUMN_PROXY_FOR, proxyFor.getColumnName() );
            }

            Callback cellFactory;
            ContentTypeEnum typeInfo = pd.getContent();

            if (typeInfo != null) {
                cellFactory = JInvCellFactoryProvider.getCellFactory(typeInfo, column);
            } else {
                cellFactory = JInvCellFactoryProvider.getCellFactory(pd.getType(), column);
            }

            if (cellFactory != null) {
                column.setCellFactory(cellFactory);
            }

            final StubCallbackValue<T> obVal = new StubCallbackValue<>(callback);
            column.setCellValueFactory((param) -> obVal.setPojoInstance((T) ((TableColumn.CellDataFeatures) param).getValue()));
            column.setVisible(false);

            tableView.getColumns().add(column);

            column.getProperties().put( COLUMN_SHOW_IN_FILTER, Boolean.FALSE );
            var controller = Controls.getControllerFromControl(tableView);
            if (controller != null && controller.getViewContext() != null) {
                column.setViewPrefSaver(controller.getViewContext().getViewPrefSaver());
                column.applyViewPrefs();
            }

        }
    }//end for

    /** */
    private void trySetQueryExpr( final IEntityProperty<T,?> pd, final TableColumn<T,?> column ) {
        if( pd.getColumnInfo() != null && pd.getColumnInfo().getQueryExpr() != null ) {
            column.getProperties().put( COLUMN_QUERY_EXPR, pd.getColumnInfo().makeQueryExpr( getTaskContext().dialect() ) );
        }
    }

    /** */
    private boolean checkColumnWithFieldNameExists( String columnName )
    {
        return Controls.getLeafColumnsFromTable(tableView).stream()
                .map(column -> (String) column.getProperties().get(COLUMN_FIELD_NAME))
                .filter(fieldName -> !S.isNullOrEmpty(fieldName))
                .anyMatch(fieldName -> fieldName.equals(columnName));
    }

    @Deprecated
    public DSFXAdapter bindControl(Object control, Callback<T, ? extends Object> clbk)
    {
        return (DSFXAdapter) super.bindControl(control, clbk);
    }
    @Deprecated
    public DSFXAdapter bindControl(Object component, String columnName, Callback<T, ? extends Object> callBack) {
        return (DSFXAdapter) super.bindControl(component, columnName, callBack);
    }

    /** Возвращает список групп для F7 фильтра */
    public List<F7FilterGroup> getListFilterGroup() {
        return listFilterGroup;
    }

    /** Устанавливает список групп для F7 фильтра */
    public void setListFilterGroup(List<F7FilterGroup> listFilterGroup) {
        this.listFilterGroup = listFilterGroup;
    }

    /** */
    public void setFilterGroups(F7FilterGroup... args) {
        if( args != null && args.length > 0 )
            listFilterGroup.addAll( Arrays.asList(args) );
    }

    private volatile ProgressTaskExecutor<Void, DSFXAdapter<T>> progressTaskExecutor;

    // Task.cancel(true) may close the dialog while the reader is still in JDBC.
    // Only the last of dialog exit and callback exit releases the shared busy marker.
    private final class LegacyFindLifetime {
        private boolean closed;
        private boolean running;

        synchronized boolean enter() {
            if (closed) return false;
            running = true;
            return true;
        }

        synchronized void workerReturned() {
            running = false;
            if (closed) progressTaskExecutor = null;
        }

        synchronized void dialogClosed() {
            closed = true;
            if (!running) progressTaskExecutor = null;
        }
    }

    /** */
    final private BooleanProperty wasCanceled = new SimpleBooleanProperty( this, "wasCanceled", false );

    /** */
    private void check4Valid() {
        if( U.containsNull( getTable(), getDataSet() ) )
            throw new IllegalStateException(Tags.PRODUCT_LABEL + bundle.getString("NOT_VALID_DSFXADAPTER") );
    }

    /** */
    public <P> boolean findRow( BiPredicate<T, P> predicat, P arg2) {
        if (!U.containsNull(getTable(), getDataSet())) {
            return getDataSet().findRow(predicat, arg2);
        }
        throw new IllegalStateException(Tags.PRODUCT_LABEL + bundle.getString("NOT_VALID_DSFXADAPTER"));
    }

    /** */
    @Deprecated
    public <P> boolean findRow(BiPredicate<T, P> predicat, P arg2, boolean ignoreCheckScrolling) {
        return findRow(predicat, arg2);
    }

    /**
     Поиск записи c прогрессбаром по условию в наборе записей внутри DataSet.
     Если запись не найдена, отобразится сообщение о неудаче
     @param predicate условие поиска
     */
    public void findRow( Predicate<T> predicate ) {
        findRow( predicate, null, 0 );
    }

    /**
     Поиск записи c прогрессбаром по условию в наборе записей внутри DataSet.
     @param predicate условие поиска
     @param onSearchResult Результат поиска: найдено или нет
     */
    public void findRow( Predicate<T> predicate, Consumer<Boolean> onSearchResult ) {
        findRow( predicate, onSearchResult, 0 );
    }

    /**
     Поиск записи c прогрессбаром по условию в наборе записей внутри DataSet.
     @param predicate условие поиска
     @param onSearchResult Результат поиска: найдено или нет
     @param startRowIndex Строка, с которой начинать искать
     */
    public void findRow( Predicate<T> predicate, Consumer<Boolean> onSearchResult, int startRowIndex )
    {
        if (invalidResult != null || operationBusy()) return;
        OptIn request = finder;
        if (request != null) {
            if (!Platform.isFxApplicationThread()) throw new IllegalStateException("FX thread required");
            startQuery(request.form(), true, false, request.completion(), Operation.FIND,
                    new Search(predicate, onSearchResult, startRowIndex), null, null);
            return;
        }
        check4Valid( );

        IDataSet<T> attachment = getDataSet();
        long revision = workerAttachmentRevision;

        var lifetime = new LegacyFindLifetime();
        try {
            var owner = (Stage)getTable().getScene().getWindow();
            if (sorting == null) appliedKeys = headerKeys();
            progressTaskExecutor = new ProgressTaskExecutor<>();
            var callback = rowFinder(attachment, revision, owner, predicate, onSearchResult, startRowIndex);
            executeLegacyFinder(owner, (progress, parameter) -> {
                if (!lifetime.enter()) return null;
                try {
                    return progress.isCancelled() ? null : callback.call(progress, parameter);
                } finally {
                    lifetime.workerReturned();
                }
            });
            progressTaskExecutor.isDone();
        } finally {
            lifetime.dialogClosed();
        }
    }

    /** Запуск закачки данных из DataSet */
    void executeLoader(ProgressCallback<Void, DSFXAdapter<T>> callback) {
        progressTaskExecutor.allowCancel(true)
                .stage((Stage)getTable().getScene().getWindow(), bundle.getString("LOAD_ROWS"), false)
                .callback(callback).indicator(false).execute();
    }

    private boolean loadingLast;
    private volatile boolean closeAfterLoader;

    public void moveToLast() {
        if (operationBusy() || invalidResult != null) return;
        check4Valid();
        var attachment = dataSet;
        long revision = workerAttachmentRevision;
        var callback = rowLoader(attachment, revision);
        // Only the second exit (dialog or actual callback) schedules terminal FX cleanup.
        class Lifetime {
            boolean closed, running;
            synchronized boolean enter() {
                if (closed) return false;
                running = true;
                return true;
            }
            synchronized void returned() {
                running = false;
                if (closed) Platform.runLater(this::finish);
            }
            void closed() {
                synchronized (this) {
                    closed = true;
                    if (running) return;
                }
                finish();
            }
            void finish() {
                try {
                    if (closeAfterLoader || workerAttachmentRevision != revision || dataSet != attachment) return;
                    attachment.addNavigationListener(DSFXAdapter.this);
                    int index = attachment.getLoadedRowCount() - (wasCanceled.get() ? 51 : 1);
                    positionRow(index, attachment);
                } finally {
                    try { bulkAppend.setValue(false); }
                    finally {
                        synchronized (DSFXAdapter.this) {
                            progressTaskExecutor = null;
                            loadingLast = false;
                            if (closeAfterLoader) retireAttachment();
                        }
                    }
                }
            }
        }
        var lifetime = new Lifetime();
        synchronized (this) {
            if (operationBusy() || dataSet != attachment) return;
            loadingLast = true;
            progressTaskExecutor = new ProgressTaskExecutor<>();
        }
        try {
            attachment.removeNavigationListener(this);
            bulkAppend.setValue(true);
            executeLoader((progress, parameter) -> {
                if (!lifetime.enter()) return null;
                try { return callback.call(progress, parameter); }
                finally { lifetime.returned(); }
            });
            progressTaskExecutor.isDone();
        } finally { lifetime.closed(); }
    }

    /** */
    private ProgressCallback<Void, DSFXAdapter<T>> rowLoader(IDataSet<T> attachment, long revision) {
        return (progress, p) -> {
            // Чтение поколения допускает вызов, но закрытие не прерывает уже начатую загрузку.
            if (closeAfterLoader || workerAttachmentRevision != revision) return null;
            long totalRowCount = attachment.getTotalRowCount();
            if (closeAfterLoader || workerAttachmentRevision != revision) return null;

            if (totalRowCount <= 0)
                progress.before("wait ...");
            else
                progress.begin(0L, totalRowCount, "wait ... ");

            while (!progress.isCancelled() && !closeAfterLoader && workerAttachmentRevision == revision && attachment.swappingData()) {
                if (closeAfterLoader || workerAttachmentRevision != revision) return null;
                int loaded = attachment.getLoadedRowCount();
                if (closeAfterLoader || workerAttachmentRevision != revision) return null;
                if (totalRowCount < 0L) {
                    progress.updateMessage(loaded + " ...");
                } else {
                    int displayedCount = attachment.getLoadedRowCount();
                    if (closeAfterLoader || workerAttachmentRevision != revision) return null;
                    progress.process(loaded, totalRowCount, displayedCount + " из " + totalRowCount);
                }
            }

            if (closeAfterLoader || workerAttachmentRevision != revision) return null;
            boolean completed = !progress.isCancelled();
            progress.end("end");
            boolean cancelled = progress.isCancelled();

            Platform.runLater(() -> {
                if (closeAfterLoader || workerAttachmentRevision != revision || dataSet != attachment) return;
                if (completed) eof.set(true);
                if (workerAttachmentRevision != revision || dataSet != attachment) return;
                wasCanceled.setValue(cancelled);
                tableView.getSelectionModel().selectLast();
                Platform.runLater(() -> {
                    if (!closeAfterLoader && workerAttachmentRevision == revision && dataSet == attachment)
                        attachment.setCurrentRow(tableView.getSelectionModel().getSelectedItem());
                });
            });

            return null;
        };
    }

    /** */
    void executeLegacyFinder(Stage owner, ProgressCallback<Void, DSFXAdapter<T>> callback) {
        progressTaskExecutor.allowCancel(true)
                .stage(owner, bundle.getString("FIND_ROWS"), false)
                .callback(callback).indicator(false).execute();
    }

    private final class Search {
        final Predicate<T> predicate;
        final Consumer<Boolean> result;
        final int start;
        final boolean atEnd = eof.get();
        final Window owner = tableView.getScene() == null ? null : tableView.getScene().getWindow();
        volatile boolean cancelled;
        boolean found;

        Search(Predicate<T> predicate, Consumer<Boolean> result, int start) {
            this.predicate = java.util.Objects.requireNonNull(predicate);
            this.result = result;
            this.start = start;
        }

        void deliver(Throwable error, TableView<T> view) {
            boolean interrupted = error instanceof java.util.concurrent.CancellationException;
            wasCanceled.set(interrupted);
            if (error != null && !interrupted) return;
            if (result != null) result.accept(found);
            else if (!found && !interrupted && owner != null && owner.isShowing()
                    && view.getScene() != null && view.getScene().getWindow() == owner)
                Alerts.info(owner, bundle.getString("RECORD_NOT_FOUND"));
        }
    }

    private ProgressCallback<Void, DSFXAdapter<T>> rowFinder(IDataSet<T> attachment, long revision, Stage owner,
            Predicate<T> predicate, Consumer<Boolean> onSearchResult, int startRowIndex) {
        return (progress, p) -> {
            if (workerAttachmentRevision != revision) return null;
            long totalRowCount = attachment.getTotalRowCount();
            if (workerAttachmentRevision != revision) return null;

            if (totalRowCount <= 0)
                progress.before("wait ...");
            else
                progress.begin(0L, totalRowCount, "wait ... ");

            if (workerAttachmentRevision != revision) return null;
            final AtomicBoolean found = new AtomicBoolean(attachment.findRow(startRowIndex, predicate));

            if (workerAttachmentRevision == revision) {
                IDataSetRowListener<T> rowListener = event -> {
                    if (event.getRowOperation() == INSERT && !found.get() && workerAttachmentRevision == revision
                            && attachment.findRow(event.getRowIndex() + 1, predicate)) {
                        found.set(true);
                    }
                };
                attachment.addRowListener(rowListener);
                Throwable searchFailure = null;
                try {
                    boolean exhausted = false;
                    while (!found.get() && !progress.isCancelled() && workerAttachmentRevision == revision) {
                        if (!attachment.swappingData()) {
                            exhausted = true;
                            break;
                        }
                        if (workerAttachmentRevision != revision) break;
                        int loaded = attachment.getLoadedRowCount();
                        if (workerAttachmentRevision != revision) break;
                        if (totalRowCount < 0L) {
                            progress.updateMessage(loaded + " ...");
                        } else {
                            int displayedCount = attachment.getLoadedRowCount();
                            if (workerAttachmentRevision != revision) break;
                            progress.process(loaded, totalRowCount, displayedCount + " из " + totalRowCount);
                        }
                    }

                    if (workerAttachmentRevision == revision) {
                        progress.end("end");
                    } else if (!exhausted && !found.get()) {
                        // Прерванный поиск без результата не равнозначен отсутствию записи.
                        return null;
                    }
                } catch (Throwable failure) {
                    searchFailure = failure;
                    throw failure;
                } finally {
                    try {
                        attachment.removeRowListener(rowListener);
                    } catch (RuntimeException | Error cleanupFailure) {
                        if (searchFailure == null) throw cleanupFailure;
                        if (searchFailure != cleanupFailure) searchFailure.addSuppressed(cleanupFailure);
                    }
                }
            } else if (!found.get()) {
                return null;
            }

            boolean cancelled = progress.isCancelled();
            Platform.runLater(() -> {
                if (workerAttachmentRevision == revision && dataSet == attachment)
                    wasCanceled.setValue(cancelled);
                if (onSearchResult != null) {
                    onSearchResult.accept(found.get());
                } else if (!found.get() && workerAttachmentRevision == revision && dataSet == attachment) {
                    // Уведомление принадлежит окну, из которого запустили поиск.
                    var scene = tableView.getScene();
                    if (scene != null && scene.getWindow() == owner && owner.isShowing()) {
                        Alerts.info(owner, bundle.getString("RECORD_NOT_FOUND"));
                    }
                }
            });

            return null;
        };
    }

    public static BiFunction<String,String,XXIDsDao.FilterData> autoFilterMaker( ViewContext vc, TaskContext tc )
    {
        return new BiFunction< String, String, XXIDsDao.FilterData >() {
            @Override
            public XXIDsDao.FilterData apply( String formName, String dataSetName ) {
                return FilterManager.getAutoFilter( vc, tc, formName, dataSetName );
            }
        };
    }

}
