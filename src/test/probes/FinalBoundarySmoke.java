import java.util.*;
import java.util.concurrent.*;
import javafx.application.Platform;
import javafx.collections.*;
import javafx.scene.control.TableView;
import ru.inversion.dataset.*;
import ru.inversion.dataset.fx.*;
import static ru.inversion.dataset.IDataSet.InsertRowModeEnum.LAST;

/** Diagnostic counterexamples. A reproduced limitation is not a release PASS. */
public class FinalBoundarySmoke {
    static void require(boolean value) { if (!value) throw new AssertionError(); }

    static void storage(String mode) throws Exception {
        List<String> rows = switch (mode) {
            case "plain" -> new ArrayList<>();
            case "observable" -> FXCollections.observableArrayList();
            default -> new LiveArrayListEx<>();
        };
        String a = new String("a"), b = new String("b"), equal = new String("a");
        rows.addAll(List.of(a, b, equal, "c"));
        var ds = new ArrayDataSet<>(String.class, rows, false);
        var first = new TableView<String>();
        var second = new TableView<String>();
        var exact = new ArrayList<DataSetChange<String>>();
        ds.setChangeListener(exact::add);
        if (mode.equals("rebind")) DSFXAdapter.bind(ds, first, null, false).close();
        var left = DSFXAdapter.bind(ds, first, null, false);
        var right = DSFXAdapter.bind(ds, second, null, false);
        first.getSelectionModel().select(2);
        var reads = new ArrayList<String>();
        var removed = new ArrayList<String>();
        ListChangeListener<String> listener = change -> {
            while (change.next()) {
                reads.add(change.getFrom()+".."+change.getTo()+" removed="+change.getRemoved()
                        +" added="+change.getAddedSubList()+" permutation="+change.wasPermutated()
                        +" update="+change.wasUpdated()+" size="+change.getList().size()
                        +" cursor="+ds.getCurrentRowNum());
                removed.addAll(change.getRemoved());
            }
        };
        first.getItems().addListener(listener);
        exact.clear();
        ds.removeRows((item, ignored) -> item == a || item == b || item.equals("c"), null);
        var change = exact.getLast();
        var ranges = change.getRanges();
        require(ranges.size()==2 && ranges.get(0).getFrom()==3 && ranges.get(0).getTo()==4
                && ranges.get(1).getFrom()==0 && ranges.get(1).getTo()==2
                && ranges.get(1).getRemoved().get(0)==a && ranges.get(1).getRemoved().get(1)==b);
        System.out.println("RESULT "+mode+" delete "+reads+" exactIndex="+change.getCurrentIndex()
                +" identity="+(change.getCurrentRow()==equal)+" selected="+first.getSelectionModel().getSelectedIndex());
        require(first.getItems().getFirst()==equal && second.getItems().getFirst()==equal);
        boolean deletePublished = removed.size()==3 && removed.get(0).equals("c")
                && removed.get(1)==a && removed.get(2)==b;
        reads.clear();
        ds.insertRows(List.of(b,a),LAST,false);
        ds.sort(Comparator.reverseOrder());
        require(ds.getCurrentRow()==equal && ds.getCurrentRowNum()==1);
        System.out.println("RESULT "+mode+" sort "+reads+" exact="+exact.getLast().getRanges().getFirst().getKind());
        reads.clear();
        first.getSelectionModel().select(0);
        require(ds.getCurrentRowNum()==0 && ds.getCurrentRow()==b);
        ds.clear();
        require(ds.getCurrentRowNum()==-1 && ds.getCurrentRow()==null);
        System.out.println("RESULT "+mode+" clear "+reads);
        left.close();
        right.close();
        int before=exact.size();
        ds.insertRow("z",LAST,false);
        require(exact.size()==before+1);
        ds.setChangeListener(event -> {});
        ds.insertRow("x",LAST,false);
        require(exact.size()==before+1);
        ds.setChangeListener(null);
        first.getItems().removeListener(listener);
        if (!deletePublished) throw new AssertionError("Missing or incorrect removed identities");
    }

    static Runnable history() throws Exception {
        var list = new LiveArrayListEx<String>();
        var events = new ArrayList<String>();
        list.addListener((ListChangeListener<String>) change -> {
            while(change.next()) events.add(change.getAddedSubList()+"/"+change.getRemoved());
        });
        CompletableFuture.runAsync(() -> {
            list.add("first");
            list.set(0,"later");
        }).get(5,TimeUnit.SECONDS);
        return () -> {
            System.out.println("RESULT worker "+events);
            require(events.equals(List.of("[first]/[]", "[later]/[first]")));
        };
    }

    public static void main(String[] args) throws Exception {
        var failures = new CopyOnWriteArrayList<Throwable>();
        var task = new FutureTask<Runnable>(() -> {
            Thread.currentThread().setUncaughtExceptionHandler((t,error) -> failures.add(error));
            if (args[0].equals("history")) return history();
            storage(args[0]);
            return () -> {};
        });
        Platform.startup(task);
        try {
            var barrier = new FutureTask<Void>(task.get(10,TimeUnit.SECONDS),null);
            Platform.runLater(barrier);
            barrier.get(5,TimeUnit.SECONDS);
            if (!failures.isEmpty()) throw new AssertionError(failures.getFirst());
        } finally { Platform.exit(); }
    }
}
