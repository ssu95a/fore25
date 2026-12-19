import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.scene.control.TableView;
import java.util.concurrent.*;
import ru.inversion.dataset.ArrayDataSet;
import ru.inversion.dataset.fx.DSFXAdapter;
import ru.inversion.fore.form.action.*;

public class ReleaseSdiSmoke {
    static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    static void run() throws Exception {
        var ds = new ArrayDataSet<>(String.class,FXCollections.observableArrayList("A","B"),false);
        var adapter = DSFXAdapter.bind(ds,new TableView<>());
        var map = adapter.getActionMap();
        var event = new ActionEvent();
        int[] writes={0};
        boolean[] valid={false};
        ds.setCurrentRowNum(0);
        try (var form = new SdiMiniController<String>(map,ds::getCurrentRow)) {
            var save = form.bind("save","Save",true,()->valid[0], row -> {
                check(row.equals("A"));
                writes[0]++;
                map.get("save").handle(event);
            });
            save.handle(event);
            check(writes[0]==0);
            valid[0]=true;
            save.handle(event);
            check(writes[0]==1);
            var edit=form.bind(StandardAction.UPDATE,()->{ds.setCurrentRowNum(1);return true;},row->{throw new AssertionError();});
            edit.handle(event);
            var delete=form.bind(StandardAction.DELETE,()->false,row->{throw new AssertionError();});
            delete.handle(event);
            var cancel=form.bind("cancel","Cancel",false,()->true,row->writes[0]++);
            cancel.handle(event);
            check(writes[0]==2);
            var create=form.bind(StandardAction.CREATE,()->true,row->{writes[0]++;throw new IllegalStateException("DAO");});
            try {create.handle(event);throw new AssertionError();}
            catch (IllegalStateException ex) {check("DAO".equals(ex.getMessage()));}
            check(writes[0]==3);
            ds.clear();
            save.handle(event);
            check(writes[0]==3);
            var refresh=form.bind(StandardAction.REFRESH,()->true,row->writes[0]++);
            refresh.handle(event);
            check(writes[0]==4);
            map.put("cancel", ForeActions.custom("Replacement", e->{}));
            form.close();
            cancel.handle(event);
            check(writes[0]==4 && map.getLocal("cancel")!=null && map.getLocal("save")==null);
        } finally {adapter.close();}
        System.out.println("PASS");
    }
    public static void main(String[] args) throws Exception {
        var task=new FutureTask<Void>(() -> {run();return null;});
        Platform.startup(task);
        try {task.get(15,TimeUnit.SECONDS);} finally {Platform.exit();}
    }
}
