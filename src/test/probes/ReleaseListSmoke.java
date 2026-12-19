import javafx.application.Platform;
import javafx.collections.ListChangeListener;
import java.util.*;
import java.util.concurrent.*;
import ru.inversion.dataset.fx.LiveArrayListEx;

public class ReleaseListSmoke {
    public static void main(String[] args) throws Exception {
        var list = new LiveArrayListEx<String>();
        var events = new ArrayList<String>();
        var task = new FutureTask<Void>(() -> {
            boolean added = list.addAll(List.of("a","b","a","c"));
            boolean removed = list.removeAll(List.of("a"));
            System.out.println(added+" "+removed+" "+list);
            if (!added || !removed || !list.equals(List.of("b","c"))) throw new AssertionError();
            if (list.addAll(List.of()) || list.removeAll(List.of("z"))) throw new AssertionError();
            list.addListener((ListChangeListener<String>) change -> {
                while(change.next()) events.add(Platform.isFxApplicationThread()+":"+change.getFrom()+":"+change.getRemoved());
            });
            CompletableFuture.runAsync(() -> {
                list.add("d");
                list.retainAll(List.of("b","d"));
            }).get(5,TimeUnit.SECONDS);
            return null;
        });
        Platform.startup(task);
        try {
            task.get(10,TimeUnit.SECONDS);
            var barrier = new FutureTask<Void>(() -> null);
            Platform.runLater(barrier);
            barrier.get(5,TimeUnit.SECONDS);
            if (!events.equals(List.of("true:2:[]","true:1:[c]"))) throw new AssertionError(events);
            System.out.println("PASS "+events);
        } finally { Platform.exit(); }
    }
}
