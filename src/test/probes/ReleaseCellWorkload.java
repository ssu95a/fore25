import java.lang.management.ManagementFactory;
import java.util.concurrent.*;
import javafx.application.Platform;
import javafx.beans.value.WritableValue;
import javafx.collections.FXCollections;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import ru.inversion.dataset.ArrayDataSet;
import ru.inversion.dataset.fx.*;

public class ReleaseCellWorkload {
    static final com.sun.management.ThreadMXBean allocations =
            (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
    static volatile Object sink;

    static void run(int size) throws Exception {
        var rows = FXCollections.<ReleaseCellSmoke.Row>observableArrayList();
        for (int i=0; i<size; i++) rows.add(new ReleaseCellSmoke.Row("r"+i));
        var ds = new ArrayDataSet<>(ReleaseCellSmoke.Row.class, rows, false);
        var table = new TableView<ReleaseCellSmoke.Row>();
        var column = new TableColumn<ReleaseCellSmoke.Row,String>();
        column.setId("id");
        table.getColumns().add(column);
        int[] delivered = {0}, changes = {0};
        ReleaseCellSmoke.Row[] notified = {null};
        ICellValueChangeListener<ReleaseCellSmoke.Row> listener = (r,k,old,value) -> {
            delivered[0]++;
            notified[0]=r;
        };
        long start=System.nanoTime(), before=allocations.getCurrentThreadAllocatedBytes();
        var adapter=DSFXAdapter.bind(ds,table,listener,false);
        long bind=System.nanoTime()-start, bindBytes=allocations.getCurrentThreadAllocatedBytes()-before;
        int wrong=0;
        try {
            for (int pass=0;pass<4;pass++) {
                long tick=System.nanoTime(), initial=allocations.getCurrentThreadAllocatedBytes();
                for(int page=0;page<2500;page++) {
                    int offset=(page*39)%(size-40);
                    for(int i=0;i<40;i++) sink=column.getCellObservableValue(offset+i);
                }
                long bytes=allocations.getCurrentThreadAllocatedBytes()-initial;
                System.out.printf("rows=%d bindNs=%d bindBytes=%d pass=%d lookups=100000 bytes=%d ns=%d%n",
                        size,bind,bindBytes,pass,bytes,System.nanoTime()-tick);
            }
            for(int i=0;i<500;i++) {
                var a=rows.get(i); var b=rows.get(size-1-i);
                var handle=column.getCellObservableValue(a);
                javafx.beans.value.ChangeListener<String> changed=(o,x,y) -> changes[0]++;
                handle.addListener(changed);
                sink=column.getCellObservableValue(b);
                String value="edit"+i;
                ((WritableValue<String>)handle).setValue(value);
                handle.removeListener(changed);
                if(!value.equals(a.id) || value.equals(b.id) || notified[0]!=a) wrong++;
            }
        } finally {adapter.close();}
        long tick=System.nanoTime();
        for(int i=0;i<20;i++) DSFXAdapter.bind(ds,table,listener,false).close();
        System.out.printf("rows=%d wrong=%d callbacks=%d changes=%d rebind20ns=%d%n",
                size,wrong,delivered[0],changes[0],System.nanoTime()-tick);
        if(wrong!=0 || delivered[0]!=500) throw new AssertionError("retargeted "+wrong);
    }
    public static void main(String[] args) throws Exception {
        var task=new FutureTask<Void>(() -> {run(Integer.parseInt(args[0]));return null;});
        Platform.startup(task);
        try {task.get(40,TimeUnit.SECONDS);} finally {Platform.exit();}
    }
}
