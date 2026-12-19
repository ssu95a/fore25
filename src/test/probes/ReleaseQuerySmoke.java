import java.util.*;
import java.util.concurrent.*;
import javafx.application.Platform;
import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.scene.control.TableView;
import ru.inversion.dataset.ArrayDataSet;
import ru.inversion.dataset.fx.DSFXAdapter;
import ru.inversion.fx.form.IFormStateListener;
import ru.inversion.fx.form.StateEnum;

public class ReleaseQuerySmoke {
    static class Rows extends ArrayDataSet<String> {
        Rows(){super(String.class,FXCollections.observableArrayList("A","B"),false);}
        Runnable nested;
        final List<Boolean> flags=new CopyOnWriteArrayList<>();
        int calls;
        @Override public void executeQuery(boolean all){
            flags.add(all);
            calls++;
            if(nested!=null){
                var run=nested;
                nested=null;
                run.run();
            }
        }
    }
    static Runnable start() throws Exception {
        var rows=new Rows();
        var view=new TableView<String>();
        var adapter=DSFXAdapter.bind(rows,view,null,false);
        var listener = listener();
        var calls=new ArrayList<String>();
        rows.nested=()->adapter.executeQuery((ok,error)->{
            calls.add("current:"+ok);
            view.getSelectionModel().select(1);
        },listener,false,true);
        adapter.executeQuery((ok,error)->calls.add("obsolete:"+ok),listener,false,false);
        return () -> {
            int index=view.getSelectionModel().getSelectedIndex();
            if(rows.calls!=2 || !calls.equals(List.of("current:true")) || index!=1 || rows.getCurrentRowNum()!=1)
                throw new AssertionError(rows.calls+" "+calls+" selection="+index+" cursor="+rows.getCurrentRowNum());
            adapter.close();
        };
    }
    static IFormStateListener listener(){
        return new IFormStateListener() {
            private final SimpleObjectProperty<StateEnum> state = new SimpleObjectProperty<>();
            private final SimpleStringProperty text = new SimpleStringProperty();
            public SimpleObjectProperty<StateEnum> stateProperty() { return state; }
            public SimpleStringProperty stateTextProperty() { return text; }
        };
    }

    static void parallel() throws Exception {
        var rows=new Rows();
        var result=new CompletableFuture<Boolean>();
        var callbacks=new CopyOnWriteArrayList<String>();
        var dispatch=new FutureTask<Void>(() -> {
            var adapter=DSFXAdapter.bind(rows,new TableView<>(),null,false);
            var lock=DSFXAdapter.class.getDeclaredField("DATA_SET_LOCK");
            lock.setAccessible(true);
            synchronized(lock.get(adapter)){
                adapter.executeQuery((ok,err)->callbacks.add("obsolete"),listener(),true,false);
                adapter.executeQuery((ok,err)->{
                    callbacks.add("current");
                    result.complete(ok);
                },listener(),true,true);
            }
            return null;
        });
        Platform.startup(dispatch);
        try {
            dispatch.get(10,TimeUnit.SECONDS);
            if(!result.get(10,TimeUnit.SECONDS)) throw new AssertionError("query failed");
        } finally {
            ru.inversion.fx.app.ThreadPoolManager.getInstance().shutdown();
            Platform.exit();
        }
        if(!rows.flags.equals(List.of(true)) || !callbacks.equals(List.of("current")))
            throw new AssertionError(rows.flags+" "+callbacks);
        System.out.println("PASS deferred query "+rows.flags+" "+callbacks);
    }

    public static void main(String[] args) throws Exception {
        if(args.length!=0){parallel();return;}
        var task=new FutureTask<Runnable>(ReleaseQuerySmoke::start);
        Platform.startup(task);
        try {
            var check=new FutureTask<Void>(task.get(10,TimeUnit.SECONDS),null);
            Platform.runLater(check);
            check.get(5,TimeUnit.SECONDS);
            System.out.println("PASS current query");
        } finally {Platform.exit();}
    }
}
