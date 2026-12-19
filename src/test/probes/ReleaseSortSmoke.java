import javafx.application.Platform;
import javafx.scene.control.*;
import java.util.concurrent.*;
import ru.inversion.dataset.*;
import ru.inversion.dataset.fx.*;
import ru.inversion.fx.form.controls.sortbutton.OrderByManager;
import static ru.inversion.fx.form.controls.JInvTableColumn.COLUMN_ORDERBY;

public class ReleaseSortSmoke extends DSFXAdapter<String> {
    final TableView<String> table = new TableView<>();
    int queries, writes;
    String order;
    final ISQLDataSet<String> source = (ISQLDataSet<String>) java.lang.reflect.Proxy.newProxyInstance(
            getClass().getClassLoader(), new Class<?>[]{ISQLDataSet.class}, (p,m,args) -> {
                if (m.getName().equals("setOrderBy")) { writes++; order=(String)args[0]; }
                return null;
            });
    public TableView<String> getTable(){return table;}
    public IDataSet<String> getDataSet(){return source;}
    OrderByManager<String> manager;
    @Override public void executeQuery(){ if (++queries==1) manager.sort(); }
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
        System.out.println("PASS");
    }
    public static void main(String[] args) throws Exception {
        var task=new FutureTask<Void>(() -> {new ReleaseSortSmoke().check();return null;});
        Platform.startup(task);
        try {task.get(10,TimeUnit.SECONDS);} finally {Platform.exit();}
    }
}
