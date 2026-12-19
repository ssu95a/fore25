import java.lang.reflect.Proxy;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
import javafx.application.Platform;
import javafx.scene.control.TableView;
import javafx.stage.Stage;
import ru.inversion.dataset.*;
import ru.inversion.dataset.fx.DSFXAdapter;
import ru.inversion.fx.form.controls.progress.*;

public class FinalPageSmoke {
    static final class Pages implements IDataReader<String> {
        int calls;
        public boolean isEOF() { return calls == 3; }
        public List<String> getNextPage(int count) {
            return switch (++calls) {
                case 1 -> List.of("A", "B");
                case 2 -> List.of("C", "D", "D");
                case 3 -> List.of("E");
                default -> throw new AssertionError("extra page");
            };
        }
        public void close() {}
    }

    @SuppressWarnings("unchecked")
    static Runnable run(String mode) throws Exception {
        var pages = new Pages();
        var ds = new ReaderDataSet<>(String.class, ignored -> pages);
        var events = new ArrayList<Integer>();
        if (!mode.equals("legacy")) ds.setChangeListener(change -> events.add(change.getCurrentIndex()));
        ds.executeQuery(false);
        var adapter = DSFXAdapter.bind(ds, new TableView<>(), null, false);
        var search = DSFXAdapter.class.getDeclaredMethod("rowFinder", IDataSet.class, long.class,
                Stage.class, Predicate.class, Consumer.class, int.class);
        search.setAccessible(true);
        var seen = new ArrayList<String>();
        var callbacks = new ArrayList<Boolean>();
        int start = mode.equals("start") ? 4 : 1;
        String wanted = switch (mode) {
            case "first" -> "C";
            case "miss" -> "X";
            case "initial" -> "B";
            default -> "D";
        };
        Predicate<String> test = s -> { seen.add(s); return s.equals(wanted); };
        var task = (ProgressCallback<Void, DSFXAdapter<String>>) search.invoke(adapter, ds, 0L,
                null, test, (Consumer<Boolean>) callbacks::add, start);
        var progress = (IProgressInfo) Proxy.newProxyInstance(IProgressInfo.class.getClassLoader(),
                new Class<?>[]{IProgressInfo.class}, (p,m,a) -> m.getReturnType()==boolean.class
                        ? mode.equals("cancel") : null);
        task.call(progress, adapter);
        return () -> {
            int expected = switch (mode) {
                case "first" -> 2;
                case "initial" -> 1;
                case "start" -> 4;
                case "miss", "cancel" -> 0;
                default -> 3;
            };
            int reads = mode.equals("miss") ? 3 : expected <= 1 ? 1 : 2;
            var expectedSeen = List.of("A","B","C","D","D","E").subList(start,
                    mode.equals("miss") ? 6 : mode.equals("cancel") ? 2 : expected + 1);
            if (pages.calls != reads || ds.getCurrentRowNum() != expected || !seen.equals(expectedSeen)
                    || !callbacks.equals(List.of(expected != 0)))
                throw new AssertionError(pages.calls+" "+ds.getCurrentRowNum()+" "+seen+" "+callbacks+" "+events);
            adapter.close();
        };
    }

    public static void main(String[] args) throws Exception {
        var task = new FutureTask<Runnable>(() -> run(args[0]));
        Platform.startup(task);
        try {
            var check = new FutureTask<Void>(task.get(10, TimeUnit.SECONDS), null);
            Platform.runLater(check);
            check.get(10, TimeUnit.SECONDS);
            System.out.println("PASS "+args[0]);
        } finally { Platform.exit(); }
    }
}
