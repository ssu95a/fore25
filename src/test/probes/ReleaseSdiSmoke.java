import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.scene.control.TableView;
import java.util.concurrent.*;
import ru.inversion.dataset.ArrayDataSet;
import ru.inversion.dataset.fx.DSFXAdapter;
import ru.inversion.fore.form.action.*;
import ru.inversion.fx.form.valid.ValidMan;
import ru.inversion.meta.IEntityDao;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;

public class ReleaseSdiSmoke {
    static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    static void run() throws Exception {
        var calls = new ArrayList<String>();
        var connection = (Connection) Proxy.newProxyInstance(ReleaseSdiSmoke.class.getClassLoader(),
                new Class<?>[]{Connection.class}, (proxy, method, args) -> {
                    calls.add(method.getName());
                    return null;
                });
        var dao = (IEntityDao<String,String>) Proxy.newProxyInstance(ReleaseSdiSmoke.class.getClassLoader(),
                new Class<?>[]{IEntityDao.class}, (proxy, method, args) -> {
                    calls.add(method.getName()+":"+args[0]);
                    if (method.getName().equals("insert")) throw new IllegalStateException("DAO");
                    return null;
                });
        var ds = new ArrayDataSet<String>(String.class,FXCollections.observableArrayList("A","B"),false) {
            int registrations;
            @Override public void addNavigationListener(ru.inversion.dataset.IDataSetNavigationListener<String> l) {
                super.addNavigationListener(l);
                registrations++;
            }
            @Override public void removeNavigationListener(ru.inversion.dataset.IDataSetNavigationListener<String> l) {
                super.removeNavigationListener(l);
                registrations--;
            }
        };
        var adapter = DSFXAdapter.bind(ds,new TableView<>());
        var map = adapter.getActionMap();
        var event = new ActionEvent();
        int[] writes={0};
        boolean[] valid={false};
        ds.setCurrentRowNum(0);
        try (var form = SdiMiniController.forTable(adapter)) {
            int before = ds.registrations;
            int[] checks={0}, daoCalls={0};
            var validation = new ValidMan(null, ignored -> {
                if (++checks[0] == 1) {
                    ds.setCurrentRowNum(1);
                    ds.setCurrentRowNum(0);
                }
                return null;
            });
            var checked = form.bind("checked", "Save validated", true, validation::validate, row -> {dao.update(row); daoCalls[0]++;});
            checked.handle(event);
            if (daoCalls[0]!=0 || checks[0]!=1) throw new AssertionError("ABA writes="+daoCalls[0]+" checks="+checks[0]);
            checked.handle(event);
            check(daoCalls[0]==1 && checks[0]==2);
            check(ds.registrations==before && calls.equals(List.of("update:A")));
            var unchanged = form.bind("unchanged", "Unchanged", true, () -> false, dao::update);
            unchanged.handle(event);
            var invalid = form.bind("invalid", "Invalid", true, () -> {throw new IllegalArgumentException("reference");}, dao::update);
            try {invalid.handle(event);throw new AssertionError();}
            catch (IllegalArgumentException ex) {check("reference".equals(ex.getMessage()));}
            check(ds.registrations==before && calls.equals(List.of("update:A")));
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
            boolean[] confirmed={false};
            var delete=form.bind(StandardAction.DELETE,()->confirmed[0],dao::delete);
            delete.handle(event);
            check(calls.equals(List.of("update:A")));
            confirmed[0]=true;
            delete.handle(event);
            check(calls.equals(List.of("update:A","delete:B")));
            var cancel=form.bind("cancel","Cancel",false,()->true,row->writes[0]++);
            cancel.handle(event);
            check(writes[0]==2);
            var create=form.bind(StandardAction.CREATE,()->true,row->{writes[0]++;dao.insert("new");});
            try {create.handle(event);throw new AssertionError();}
            catch (IllegalStateException ex) {check("DAO".equals(ex.getMessage()));}
            check(writes[0]==3);
            check(calls.equals(List.of("update:A","delete:B","insert:new")));
            check(ds.registrations==before);
            ds.clear();
            save.handle(event);
            check(writes[0]==3);
            var refresh=form.bind(StandardAction.REFRESH,()->true,row->writes[0]++);
            refresh.handle(event);
            check(writes[0]==4);
            map.put("cancel", ForeActions.custom("Replacement", e->{}));
            var retiring = form.bind("retiring","Close",false,()->{form.close();return true;},row->{throw new AssertionError();});
            retiring.handle(event);
            cancel.handle(event);
            check(writes[0]==4 && map.getLocal("cancel")!=null && map.getLocal("save")==null);
        } finally {adapter.close();}
        check(ds.registrations==0 && calls.equals(List.of("update:A","delete:B","insert:new")));
        connection.rollback();
        check(calls.getLast().equals("rollback"));
        System.out.println("PASS "+calls);
    }
    public static void main(String[] args) throws Exception {
        var task=new FutureTask<Void>(() -> {run();return null;});
        Platform.startup(task);
        try {task.get(15,TimeUnit.SECONDS);} finally {Platform.exit();}
    }
}
