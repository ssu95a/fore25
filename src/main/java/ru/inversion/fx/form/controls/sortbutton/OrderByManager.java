package ru.inversion.fx.form.controls.sortbutton;

import javafx.application.Platform;
import javafx.collections.ObservableList;
import javafx.event.EventHandler;
import javafx.scene.control.SortEvent;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import org.slf4j.Logger;
import ru.inversion.dataset.ISQLDataSet;
import ru.inversion.dataset.fx.DSFXAdapter;
import ru.inversion.dataset.parser.OrderByParser;
import ru.inversion.fx.app.es.JInvErrorService;
import ru.inversion.fx.form.controls.Controls;
import ru.inversion.utils.S;

import java.lang.invoke.MethodHandles;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import static org.slf4j.LoggerFactory.getLogger;
import static ru.inversion.fx.form.controls.JInvTableColumn.COLUMN_ORDERBY;
import static ru.inversion.fx.form.controls.JInvTableColumn.COLUMN_TRANSIENT;
import static ru.inversion.fx.form.controls.sortbutton.JInvSortButton.SORT_BUTTON;
import static ru.inversion.fx.form.controls.sortbutton.JInvSortButton.SortStateEnum.NONE;

/**
 *
 * @author antonovdi
 *         Sulimoff
 */
public class OrderByManager<T> implements EventHandler<SortEvent<TableView<T>>> {

    final private DSFXAdapter<T> dsAdapter;

    public OrderByManager( DSFXAdapter<T> dsAdapter ) {

        this.dsAdapter = Objects.requireNonNull( dsAdapter, "'dsAdapter' is null");

        if( getTable() != null )
            getTable().setOnSort( this );
    }

    /** */
    public void buttonHandle( JInvSortButton bt, boolean shiftDown )
    {
        final TableColumn<T, ?> tc = bt.toTableColumn();
        final ObservableList< TableColumn< T, ? > > sortOrder = getTable().getSortOrder();

        boolean doSort = false;

        if( shiftDown )
        {
            if( bt.getSortMode() == NONE )
            {
                if(!sortOrder.isEmpty() )
                    sortOrder.remove(tc);
            }
            else
            {
                if( !sortOrder.contains(tc) )
                     sortOrder.add(tc);
                else
                    doSort = true;
            }
        }
        else
        {
            sortOrder.stream()
                .filter( (t)->t.getProperties().get(SORT_BUTTON) != null && t != tc )
                     .forEach((t)->((JInvSortButton)t.getProperties().get(SORT_BUTTON)).setSortMode(NONE) );

            sortOrder.setAll(java.util.Collections.singletonList(tc));
        }

        if( doSort )
            sort();
    }

    /** */
    private String prepareOrderBy( String expr, boolean desc ) {
        
        List<String> l = OrderByParser.parseAndGetColumnsList( expr );
        if( !l.isEmpty() ) {
             return l.stream().map( (s)-> s += ( desc ? " DESC" : " ASC" ) ).collect( Collectors.joining(",") );
        }
        return expr;
    }

    private boolean ownsTable(TableView<T> table) {
        Object owner = table.getProperties().get(DSFXAdapter.PROPERTY_DATA_SET_ADAPTER);
        return owner == dsAdapter || (owner == null && table.getOnSort() == this);
    }

    private boolean sorting;
    private boolean sortRequested;

    public void sort() {
        if (sorting) {
            sortRequested = true;
            return;
        }
        var table = getTable();
        var source = getDataSet();
        if (source == null || table == null || !ownsTable(table)) return;
        sorting = true;
        try {
            // Coalesce synchronous sort events into the latest effective SQL order.
            // A callback that keeps changing its own order must not spin the FX thread.
            String order = getOrderByFromTable();
            for (int pass = 0; pass < 2; pass++) {
                sortRequested = false;
                source.setOrderBy(order.isEmpty() ? null : order);
                if (getDataSet() != source || getTable() != table || !ownsTable(table)) return;
                String next = sortRequested ? getOrderByFromTable() : order;
                if (order.equals(next)) {
                    sortRequested = false;
                    dsAdapter.executeQuery();
                    if (getDataSet() != source || getTable() != table || !ownsTable(table)) return;
                    next = sortRequested ? getOrderByFromTable() : order;
                    if (order.equals(next)) {
                        Platform.runLater(() -> {
                            if (getDataSet() == source && getTable() == table && ownsTable(table))
                                table.getSortOrder().stream().findFirst().ifPresent(table::scrollToColumn);
                        });
                        return;
                    }
                }
                order = next;
            }
            throw new IllegalStateException("Sort order did not stabilize during query dispatch");
        } catch (Throwable ex) {
            JInvErrorService.handleException(table.getScene() == null ? null : table.getScene().getWindow(), ex);
        } finally {
            sorting = false;
            sortRequested = false;
        }
    }

    /** */
    private ISQLDataSet getDataSet() {
        return (ISQLDataSet) dsAdapter.getDataSet();
    }

    /** */
    private TableView<T> getTable() {
        return dsAdapter.getTable();
    }

    @Override
    public void handle( SortEvent<TableView<T>> event ) {

        sort();

        event.consume();
    }

    /** */
    private String getColumnSortExpr( TableColumn tableColumn ) {

        TableColumn.SortType st = null;
        String s = null;

        if( tableColumn.hasProperties()  )
        {
            final JInvSortButton b = (JInvSortButton)tableColumn.getProperties().get(SORT_BUTTON);

            if( b != null )
            {
                st= b.getSortMode() == NONE ? null : b.getSortMode().toSortType();

                if( st != null )
                {
                    if( st == TableColumn.SortType.DESCENDING )
                        s = prepareOrderBy( b.getOrderBy(), true );
                    else
                        s = b.getOrderBy();
                }
            }
            else
            {
                s = (String)tableColumn.getProperties().get( COLUMN_ORDERBY );

                if (S.isNullOrEmpty(s)) {
                    if (Boolean.TRUE.equals(tableColumn.getProperties().get(COLUMN_TRANSIENT))) return "";
                    s = Controls.getFieldNameFromTableColumn(tableColumn);
                }

                st = tableColumn.getSortType();

                if( !S.isNullOrEmpty(s) && st == TableColumn.SortType.DESCENDING )
                     s +=  " DESC ";
            }
        }

        if( S.isNullOrEmpty(s) || st == null )
            return null;//S.EMPTY_STRING;

        return s;
    }


    /** */
    private String getOrderByFromTable() {

        return
            getTable()
                .getSortOrder()
                .stream()
                .map( (t)->getColumnSortExpr(t) )
                .filter(S::isNotNullOrEmpty)
                .collect(Collectors.joining(","));
    }
}
