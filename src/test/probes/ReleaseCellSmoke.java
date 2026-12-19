import javafx.application.Platform;
import javafx.scene.control.*;
import javafx.beans.value.WritableValue;
import java.util.*;
import java.util.concurrent.*;
import ru.inversion.dataset.*;
import ru.inversion.dataset.fx.*;

public class ReleaseCellSmoke extends DSFXAdapter<ReleaseCellSmoke.Row> {
    @javax.persistence.Entity public static class Row {
        String id;
        public Row() {}
        Row(String id) { this.id = id; }
        @javax.persistence.Id @javax.persistence.Column(name="ID") public String getId(){ return id; }
        public void setId(String s){ id=s; }
    }
    final TableView<Row> view = new TableView<>();
    final ArrayDataSet<Row> ds = new ArrayDataSet<>(Row.class,new ArrayList<>(),false);
    public TableView<Row> getTable(){ return view; }
    public IDataSet<Row> getDataSet(){ return ds; }
    static volatile Object sink;
    void check() throws Exception {
        var col = new TableColumn<Row,String>();
        col.setId("id");
        view.getColumns().add(col);
        bindColumns(null);
        Row a=new Row("A"), b=new Row("B");
        view.getItems().addAll(a,b);
        var first=col.getCellObservableValue(a);
        var second=col.getCellObservableValue(b);
        var mx=(com.sun.management.ThreadMXBean)java.lang.management.ManagementFactory.getThreadMXBean();
        for(int count:new int[]{10000,100000,100000}) {
            long start=System.nanoTime(), bytes=mx.getCurrentThreadAllocatedBytes();
            for(int i=0;i<count;i++) sink=col.getCellObservableValue((i&1)==0?a:b);
            System.out.println("calls="+count+" bytes="+(mx.getCurrentThreadAllocatedBytes()-bytes)+" ns="+(System.nanoTime()-start));
        }
        ((WritableValue<String>)first).setValue("X");
        if (!"X".equals(a.id)||!"B".equals(b.id)||first==second) throw new AssertionError(a.id+" "+b.id);
        ((WritableValue<String>)second).setValue("Y");
        if (!"X".equals(first.getValue())||!"Y".equals(b.id)) throw new AssertionError();
        System.out.println("PASS");
    }
    public static void main(String[] args) throws Exception {
        var task=new FutureTask<Void>(() -> {new ReleaseCellSmoke().check();return null;});
        Platform.startup(task);
        try {task.get(15,TimeUnit.SECONDS);} finally {Platform.exit();}
    }
}
