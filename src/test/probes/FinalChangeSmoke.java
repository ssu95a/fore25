import java.util.*;
import java.util.concurrent.*;
import javafx.application.Platform;
import javafx.collections.*;
import javafx.scene.control.TableView;
import ru.inversion.dataset.*;
import ru.inversion.dataset.fx.DSFXAdapter;
import static ru.inversion.dataset.IDataSet.InsertRowModeEnum.LAST;

/** Controlled single publisher. Only this fixture owns the slot and the raw storage. */
public class FinalChangeSmoke {
    static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    static class Rows extends ObservableListBase<String> {
        final List<String> storage = new ArrayList<>();
        public int size() { return storage.size(); }
        public String get(int i) { return storage.get(i); }
        public String set(int i, String row) { return storage.set(i,row); }
        public void add(int i, String row) { storage.add(i,row); }
        public String remove(int i) { return storage.remove(i); }

        void publish(DataSetChange<String> event) {
            check(Platform.isFxApplicationThread());
            beginChange();
            try {
                for (var r : event.getRanges()) {
                    int from = r.getFrom(), to = r.getTo();
                    switch (r.getKind()) {
                        case INSERT -> nextAdd(from,to);
                        case REMOVE -> nextRemove(from,r.getRemoved());
                        case UPDATE -> nextReplace(from,to,r.getRemoved());
                        case PERMUTE -> {
                            int[] order = new int[to-from];
                            for (int i=from; i<to; i++) order[i-from]=r.getNewIndex(i);
                            nextPermutation(from,to,order);
                        }
                    }
                }
            } finally { endChange(); }
        }
    }

    static void exercise() throws Exception {
        var rows = new Rows();
        String a = new String("a"), b = new String("b"), equal = new String("a");
        rows.storage.addAll(List.of(a,b,equal,"c","d"));
        var ds = new ArrayDataSet<>(String.class,rows,false);
        ds.setChangeListener(rows::publish);
        var first = new TableView<String>();
        var second = new TableView<String>();
        var left = DSFXAdapter.bind(ds, first,null,false);
        var right = DSFXAdapter.bind(ds, second,null,false);
        first.getSelectionModel().select(2);
        List<String> records = new ArrayList<>();
        List<String> removed = new ArrayList<>();
        rows.addListener((ListChangeListener<String>) change -> {
            check(change.getList()==rows && ds.getCurrentRowNum()<rows.size());
            while (change.next()) {
                int from=change.getFrom(),to=change.getTo();
                check(from>=0 && to>=from && to<=rows.size() && !change.wasUpdated());
                removed.addAll(change.getRemoved());
                String kind = change.wasPermutated() ? "P" : change.wasReplaced() ? "U"
                        : change.wasRemoved() ? "R" : "I";
                if (change.wasPermutated()) {
                    check(change.getPermutation(0)==2 && change.getPermutation(1)==1
                            && change.getPermutation(2)==0);
                } else {
                    check(change.getAddedSubList().equals(rows.subList(from,to)));
                }
                records.add(kind+from+":"+to+":"+change.getRemovedSize());
            }
        });
        ds.removeRows((item,x)->item==a || item==b || item.equals("c"), null);
        check(records.equals(List.of("R0:0:2","R1:1:1")) && removed.get(0)==a && removed.get(1)==b);
        check(ds.getCurrentRow()==equal && ds.getCurrentRowNum()==0);
        ds.insertRow("z",LAST,false);
        ds.sort(Comparator.reverseOrder());
        check(ds.getCurrentRow()==equal && ds.getCurrentRowNum()==2);
        ds.updateCurrentRow("new");
        check(removed.getLast()==equal && records.getLast().equals("U2:3:1"));
        ds.clear();
        check(ds.getCurrentRowNum()==-1 && rows.isEmpty() && records.getLast().equals("R0:0:3"));
        check(records.size()==6 && first.getItems()==rows && second.getItems()==rows);
        left.close();
        right.close();
        ds.setChangeListener(null);
        System.out.println("PASS explicit owned slot "+records);
    }

    public static void main(String[] args) throws Exception {
        var errors = new ArrayList<Throwable>();
        var task = new FutureTask<Void>(() -> {
            Thread.currentThread().setUncaughtExceptionHandler((t,e)->errors.add(e));
            exercise();
            if (!errors.isEmpty()) throw new AssertionError(errors.getFirst());
            return null;
        });
        Platform.startup(task);
        try { task.get(10,TimeUnit.SECONDS); } finally { Platform.exit(); }
    }
}
