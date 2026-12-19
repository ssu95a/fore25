import javafx.application.Platform;
import ru.inversion.fx.app.BaseApp;
import ru.inversion.fx.app.service.ViewPrefAppService;
import javafx.scene.control.*;
import java.util.concurrent.*;
import ru.inversion.dataset.*;
import ru.inversion.dataset.fx.*;
import ru.inversion.fx.form.controls.sortbutton.OrderByManager;
import static ru.inversion.fx.form.controls.JInvTableColumn.COLUMN_ORDERBY;

public class ReleaseSortSmoke extends DSFXAdapter<String> {
    private static final class App extends BaseApp {
        static void install() { g_app = new App(); }
        @Override public String getAppID() { return "ReleaseSortSmoke"; }
        @Override public ViewPrefAppService getViewPrefService() {
            return new ViewPrefAppService() {
                @Override public Boolean isVectorIcons() { return true; }
            };
        }
    }

    final TableView<String> table = new TableView<>();
    int queries, writes;
    String order;
    Runnable duringOrder;
    final ISQLDataSet<String> source = (ISQLDataSet<String>) java.lang.reflect.Proxy.newProxyInstance(
            getClass().getClassLoader(), new Class<?>[]{ISQLDataSet.class}, (p,m,args) -> {
                if (m.getName().equals("setOrderBy")) { writes++; order=(String)args[0];
                    if (duringOrder!=null) {
                        var change=duringOrder;
                        duringOrder=null;
                        change.run();
                    } }
                return null;
            });
    public TableView<String> getTable(){return table;}
    public IDataSet<String> getDataSet(){return source;}
    OrderByManager<String> manager;
    Runnable nested;
    @Override public void executeQuery(){
        if (++queries==1) manager.sort();
        if (nested!=null) {
            var change=nested;
            nested=null;
            change.run();
        }
    }
    void check(){
        var col = new TableColumn<String,String>();
        col.getProperties().put(COLUMN_ORDERBY,"ID");
        table.getColumns().add(col);
        table.getSortOrder().add(col);
        manager=new OrderByManager<>(this);
        manager.sort();
        if (queries!=1 || writes!=1 || !"ID".equals(order)) throw new AssertionError(queries+"/"+writes+"/"+order);
        manager.sort();
        if (queries!=2 || writes!=2) throw new AssertionError();
        nested=()->col.setSortType(TableColumn.SortType.DESCENDING);
        manager.sort();
        if (queries!=4 || writes!=4 || !"ID DESC".equals(order.trim()))
            throw new AssertionError("changed request "+queries+"/"+writes+"/"+order);
        duringOrder=()->col.setSortType(TableColumn.SortType.ASCENDING);
        manager.sort();
        if (queries!=5 || writes!=6 || !"ID".equals(order)) throw new AssertionError("obsolete query "+order);
        var button = new ru.inversion.fx.form.controls.sortbutton.JInvSortButton();
        button.setOrderBy("NAME");
        button.setSortMode(ru.inversion.fx.form.controls.sortbutton.JInvSortButton.SortStateEnum.ASC);
        manager.buttonHandle(button,false);
        if (queries!=6 || writes!=7 || !"NAME".equals(order)) throw new AssertionError(queries+"/"+writes+"/"+order);
        button.setSortMode(ru.inversion.fx.form.controls.sortbutton.JInvSortButton.SortStateEnum.DESC);
        manager.buttonHandle(button,false);
        if (queries!=7 || writes!=8 || !"NAME DESC".equals(order)) throw new AssertionError(queries+"/"+writes+"/"+order);
        var derived = new TableColumn<String,String>();
        derived.setId("NOT_SQL");
        derived.getProperties().put(ru.inversion.fx.form.controls.JInvTableColumn.COLUMN_TRANSIENT, true);
        table.getColumns().add(derived);
        table.getSortOrder().add(derived);
        if (queries!=8 || writes!=9 || !"NAME DESC".equals(order)) throw new AssertionError("transient "+order);

    }
    public static void main(String[] args) throws Exception {
        var failures = new CopyOnWriteArrayList<Throwable>();
        var task = new FutureTask<Void>(() -> {
            Thread.currentThread().setUncaughtExceptionHandler((thread,error) -> failures.add(error));
            App.install();
            new ReleaseSortSmoke().check();
            return null;
        });
        Platform.startup(task);
        try {
            task.get(10,TimeUnit.SECONDS);
            var barrier = new FutureTask<Void>(() -> null);
            Platform.runLater(barrier);
            barrier.get(5,TimeUnit.SECONDS);
            if (!failures.isEmpty()) throw new AssertionError(failures.getFirst());
            System.out.println("PASS");
        } finally {Platform.exit();}
    }
}
