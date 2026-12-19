import java.util.concurrent.*;
import javafx.application.Platform;
import javafx.scene.control.TableView;
import ru.inversion.dataset.fx.DSFXAdapter;
import ru.inversion.fx.app.ThreadPoolManager;

/** Isolate publication during a synchronous worker query, without concurrent writes. */
public class FinalWorkerSmoke extends ReleaseQuerySmoke {
    public static void main(String[] args) throws Exception {
        var entered = new CountDownLatch(1);
        var proceed = new CountDownLatch(1);
        var finished = new CompletableFuture<Boolean>();
        // Plain storage avoids invoking an ObservableList listener from the worker.
        var plain = new ru.inversion.dataset.ArrayDataSet<String>(
                String.class,new java.util.ArrayList<>(java.util.List.of("A","B")),false) {
            @Override public void executeQuery(boolean all) {
                if (Platform.isFxApplicationThread()) throw new AssertionError();
                getRows().set(0,"intermediate");
                entered.countDown();
                try {
                    if (!proceed.await(5,TimeUnit.SECONDS)) throw new AssertionError("timeout");
                } catch (InterruptedException ex) { throw new AssertionError(ex); }
                getRows().set(0,"completed");
            }
        };
        var task = new FutureTask<String>(() -> {
            var view = new TableView<String>();
            var adapter = DSFXAdapter.bind(plain,view,null,false);
            adapter.executeQuery((ok,err)->finished.complete(ok),listener(),true,true);
            if (!entered.await(5,TimeUnit.SECONDS)) throw new AssertionError("worker unavailable");
            try { return view.getItems().getFirst(); }
            finally { proceed.countDown(); }
        });
        Platform.startup(task);
        try {
            String observed = task.get(10,TimeUnit.SECONDS);
            if (!finished.get(5,TimeUnit.SECONDS)) throw new AssertionError("query failed");
            System.out.println("RESULT FX read during admitted query="+observed);
            if ("intermediate".equals(observed)) throw new AssertionError("FX sees unfinished worker writes");
        } finally {
            proceed.countDown();
            ThreadPoolManager.getInstance().shutdown();
            Platform.exit();
        }
    }
}
