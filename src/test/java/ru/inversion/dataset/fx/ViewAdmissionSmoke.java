package ru.inversion.dataset.fx;

import java.util.*;
import java.util.concurrent.*;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.collections.*;
import javafx.event.EventHandler;
import javafx.geometry.Orientation;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.control.skin.TableViewSkin;
import javafx.scene.input.*;
import ru.inversion.dataset.*;
import ru.inversion.fx.form.controls.treetableex.*;
import ru.inversion.tds.*;

import static ru.inversion.dataset.fx.ProjectionSmoke.check;
import static ru.inversion.dataset.fx.ProjectionSmoke.fx;

/** Unshown FX probes. No window, native input or focus acquisition. */
public class ViewAdmissionSmoke {
    static final String KEY = DSFXAdapter.PROPERTY_DATA_SET_ADAPTER;

    static final class Rows extends ArrayDataSet<String> {
        int swaps, closes;
        Rows(String name) {
            super(String.class, FXCollections.observableArrayList(name+"0", name+"1", name+"2"), false);
            setCurrentRowNum(0);
        }
        void executeEvent() { fireDataSetEvent(DataSetEvent.DataSetEventType.EXECUTE, false); }
        @Override public boolean swappingData() {
            swaps++;
            return true;
        }
        @Override public void close() { closes++; }
    }

    static final class Adapter extends DSFXAdapter<String> {
        int refreshes;
        @Override public void refresh() { refreshes++; super.refresh(); }
        void bind(Rows rows, TableView<String> view) {
            try { bindTable(rows, view, false); }
            catch (Exception ex) { throw new AssertionError(ex); }
        }
    }

    static Object field(Object object, Class<?> type, String key) {
        try {
            var f = type.getDeclaredField(key);
            f.setAccessible(true);
            return f.get(object);
        } catch (ReflectiveOperationException ex) { throw new AssertionError(ex); }
    }

    @SuppressWarnings("unchecked")
    static EventHandler<KeyEvent> pageFilter(Adapter adapter) {
        // Invoke the installed filter alone, excluding the skin's default PageDown action.
        var filter = (EventHandler<KeyEvent>) field(adapter, DSFXAdapter.class, "keyPressFilter");
        return filter;
    }

    static void page(EventHandler<KeyEvent> filter) {
        filter.handle(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.PAGE_DOWN, false,false,false,false));
    }

    @SuppressWarnings("unchecked")
    static ScrollBar activate(Adapter adapter, TableView<String> view) {
        view.setSkin(new TableViewSkin<>(view));
        var flow = (Parent) view.lookup(".virtual-flow");
        var bar = (ScrollBar) flow.getChildrenUnmodifiable().stream()
                .filter(n -> n instanceof ScrollBar b && b.getOrientation() == Orientation.VERTICAL)
                .findFirst().orElseThrow();
        bar.setMax(100);
        bar.setVisibleAmount(10);
        bar.setValue(0);
        // Deliver the existing listener's activation signal without moving focus.
        Object binding = field(adapter, DSFXAdapter.class, "swappingScrollBinding");
        var listener = (ChangeListener<Object>) field(binding, binding.getClass(), "refreshListener");
        listener.changed(view.focusedProperty(), false, true);
        return bar;
    }

    static void rebind(Adapter previous, Adapter next, Rows rows, TableView<String> view) {
        previous.close();
        next.bind(rows, view);
    }

    static void table(String mode) throws Exception {
        Rows a = new Rows("a"), b = new Rows("b");
        var first = new Adapter();
        var next = new Adapter();
        var result = new CompletableFuture<TableView<String>>();
        var errors = new CopyOnWriteArrayList<Throwable>();
        int[] signals = {0};
        var sequence = new ArrayList<String>();
        fx(() -> {
            Thread.currentThread().setUncaughtExceptionHandler((thread, error) -> errors.add(error));
            var v = new TableView<String>();
            result.complete(v);
            first.bind(a,v);
            if (mode.endsWith("Cursor")) {
                v.getSelectionModel().selectedItemProperty().addListener((o,old,row) -> sequence.add(row));
                a.setCurrentRowNum(1);
                if (mode.equals("fifoCursor")) {
                    a.executeEvent();
                    a.setCurrentRowNum(2);
                }
                if (mode.equals("lateCursor")) v.getSelectionModel().select(2);
            } else if (mode.equals("cursor")) {
                v.itemsProperty().addListener(obs -> v.getSelectionModel().select(1));
                rebind(first, next, b, v);
            } else if (mode.startsWith("page")) {
                var bar = activate(first,v);
                var retained = pageFilter(first);
                if (mode.equals("pageWorker")) {
                    CompletableFuture.runAsync(first::close).orTimeout(4,TimeUnit.SECONDS).join();
                } else if (mode.equals("pageOld")) {
                    rebind(first, next, b, v);
                }
                bar.setValue(bar.getMax());
                try { page(retained); } catch (RuntimeException e) { errors.add(e); }
                if (mode.equals("pageQueued")) rebind(first, next, b, v);
                if (mode.equals("pageSelection")) v.getSelectionModel().select(1);
                if (mode.equals("pageABA")) {
                    v.getSelectionModel().select(1);
                    v.getSelectionModel().clearSelection();
                }
                if (mode.equals("pageRequery")) v.getItems().set(2, new String("a2"));
            } else {
                first.refreshRow(0);
                a.executeEvent();
                if (mode.equals("replace")) rebind(first, next, b, v);
                v.getItems().addListener((ListChangeListener<String>) change -> {
                    signals[0]++;
                    if (mode.equals("during")) {
                        rebind(first, next, b, v);
                        v.getFocusModel().focus(2);
                    }
                });
            }
        });
        fx(() -> {
            var v = result.join();
            int selected = v.getSelectionModel().getSelectedIndex();
            int focused = v.getFocusModel().getFocusedIndex();
            System.out.printf("RESULT %s signals=%d refresh=%d swaps=%d/%d selected=%d focus=%d cursor=%d errors=%s%n",
                    mode,signals[0],first.refreshes,a.swaps,b.swaps,selected,focused,a.getCurrentRowNum(),errors);
            check(errors.isEmpty(), errors.toString());
            switch (mode) {
                case "active" -> check(signals[0]==1 && first.refreshes==1, "active refresh");
                case "replace" -> check(signals[0]==0 && first.refreshes==0, "obsolete refresh");
                case "during" -> check(signals[0]==1 && focused==2 && first.refreshes==0, "focus/execute");
                case "fifoCursor" -> check(sequence.equals(List.of("a1","a2")) && selected==2, "FIFO "+sequence);
                case "lateCursor" -> check(a.getCurrentRowNum()==2 && selected==2, "stale navigation");
                case "liveCursor" -> check(a.getCurrentRowNum()==1 && selected==1, "current navigation");
                case "cursor" -> check(a.getCurrentRowNum()==0 && selected==1, "old cursor");
                case "pageSelection" -> check(a.swaps==2 && selected==1 && a.getCurrentRowNum()==1, "new selection");
                case "pageABA", "pageRequery" -> check(a.swaps==2 && selected==-1, "replaced last row");
                case "pageActive" -> check(a.swaps==2 && selected==2, "paging");
                case "pageQueued" -> check(a.swaps==2 && selected==-1, "queued selection");
                case "pageOld", "pageWorker" -> check(a.swaps==0 && selected==-1, "obsolete paging");
                default -> throw new AssertionError(mode);
            }
            first.close();
            if (next.getDataSet()!=null) check(v.getProperties().get(KEY)==next, "replacement erased");
            next.close();
            check(a.closes+b.closes==0, "borrowed dataset");
        });
    }

    static final class TreeRows extends SQLTreeDataSet<ProjectionSmoke.Row> {
        final RuntimeException failure = new IllegalArgumentException("install rows");
        final RuntimeException cleanup = new IllegalStateException("cleanup rows");
        int items, nav, data, rows, closes;
        boolean fail, failData, suppress;
        TSFXAdapter<?> registered;
        TreeRows() { super(ProjectionSmoke.Row.class); }

        @Override public void addItemListener(ITreeDataSetItemListener<ProjectionSmoke.Row> l) {
            super.addItemListener(l);
            if (l instanceof TSFXAdapter<?> adapter) {
                registered = adapter;
                items++;
            }
        }
        @Override public void removeItemListener(ITreeDataSetItemListener<ProjectionSmoke.Row> l) {
            super.removeItemListener(l);
            if (l instanceof TSFXAdapter<?>) items--;
        }
        @Override public void addNavigationListener(ITreeDataSetNavigationListener<ProjectionSmoke.Row> l) {
            super.addNavigationListener(l);
            if (l instanceof TSFXAdapter<?>) nav++;
        }
        @Override public void removeNavigationListener(ITreeDataSetNavigationListener<ProjectionSmoke.Row> l) {
            super.removeNavigationListener(l);
            if (l instanceof TSFXAdapter<?>) nav--;
        }
        @Override public void addDataSetListener(ITreeDataSetListener<ProjectionSmoke.Row> l) {
            super.addDataSetListener(l);
            if (l instanceof TSFXAdapter<?>) {
                data++;
                if (failData) throw failure;
            }
        }
        @Override public void removeDataSetListener(ITreeDataSetListener<ProjectionSmoke.Row> l) {
            super.removeDataSetListener(l);
            if (l instanceof TSFXAdapter<?>) data--;
        }
        @Override public void addRowsListener(ITreeDataSetRowsListener<ProjectionSmoke.Row> l) {
            super.addRowsListener(l);
            if (l instanceof TSFXAdapter<?>) {
                rows++;
                if (fail) throw failure;
            }
        }
        @Override public void removeRowsListener(ITreeDataSetRowsListener<ProjectionSmoke.Row> l) {
            super.removeRowsListener(l);
            if (l instanceof TSFXAdapter<?>) {
                rows--;
                if (suppress) throw cleanup;
            }
        }
        @Override public void close() { closes++; }
        List<Integer> counts() { return List.of(items,nav,data,rows); }
    }

    static TSFXAdapter<ProjectionSmoke.Row> bindTree(TreeRows source, JInvTreeTableEx<ProjectionSmoke.Row> view) {
        return TSFXAdapter.<ProjectionSmoke.Row>newBuilder().treeTable(view).treeDataSet(source)
                .markMode(TSFXAdapter.ItemMarkMode.NONE).bind();
    }

    static Runnable treeSdi() {
        var source = new SQLTreeDataSet<ProjectionSmoke.Row>(ProjectionSmoke.Row.class) {
            int registrations;
            @Override public void addNavigationListener(ITreeDataSetNavigationListener<ProjectionSmoke.Row> l) {
                super.addNavigationListener(l);
                registrations++;
            }
            @Override public void removeNavigationListener(ITreeDataSetNavigationListener<ProjectionSmoke.Row> l) {
                super.removeNavigationListener(l);
                registrations--;
            }
            @Override protected ITreeDataSetItemFactory getItemFactory() {
                return new ITreeDataSetItemFactory() {
                    public <P> ITreeDataSetItem<P> createItem(ITreeDataSetItem<P> parent, P value) {
                        throw new UnsupportedOperationException();
                    }
                    public <P> ITreeDataSetItem<P> createRootItem(ITreeDataSet<P> ds, P value) {
                        return new TreeViewItemAdapter<>(ds, value);
                    }
                };
            }
        };
        source.createRoot(new ProjectionSmoke.Row(), new ProjectionSmoke.Row());
        var left = (TreeViewItemAdapter<ProjectionSmoke.Row>) source.getRootList().getFirst();
        var right = (TreeViewItemAdapter<ProjectionSmoke.Row>) source.getRootList().getLast();
        var view = new JInvTreeTableEx<ProjectionSmoke.Row>();
        var adapter = TSFXAdapter.<ProjectionSmoke.Row>newBuilder().treeTable(view).treeDataSet(source)
                .markMode(TSFXAdapter.ItemMarkMode.NONE).bind();
        view.getRoot().getChildren().addAll(List.of(left, right));
        view.getRoot().setExpanded(true);
        source.setCurrentItem(left);
        int before = source.registrations;
        try (var form = ru.inversion.fore.form.action.SdiMiniController.forTree(adapter)) {
            int[] checks = {0}, writes = {0};
            var save = form.bind("save", "Save", true, () -> {
                if (++checks[0] == 1) {
                    source.setCurrentItem(right);
                    source.setCurrentItem(left);
                }
                return true;
            }, item -> {
                check(item == left, "noncurrent tree write");
                writes[0]++;
            });
            save.handle(new javafx.event.ActionEvent());
            check(writes[0] == 0 && source.registrations == before, "tree ABA");
            save.handle(new javafx.event.ActionEvent());
            check(writes[0] == 1 && source.registrations == before, "tree positive");
        }
        int[] stale = {0};
        ITreeDataSetNavigationListener<ProjectionSmoke.Row> watcher = event -> stale[0]++;
        source.addNavigationListener(watcher);
        return () -> {
            try {
                check(view.getRoot().isExpanded() && view.getSelectionModel().getSelectedItem() == left, "tree selection");
                check(source.getCurrentItem() == left && stale[0] == 0, "queued stale navigation " + stale[0]);
            } finally {
                source.removeNavigationListener(watcher);
                adapter.close();
            }
            check(source.registrations == 0, "tree listener leak");
        };
    }

    static void tree(String mode) {
        if (mode.equals("treeLateMark")) {
            class CountView extends JInvTreeTableEx<ProjectionSmoke.Row> {
                int refreshes;
                @Override public void refresh() { refreshes++; super.refresh(); }
            }
            var counted = new CountView();
            var source = new TreeRows();
            var adapter = bindTree(source, counted);
            var item = (ru.inversion.tds.ITreeDataSetItem<ProjectionSmoke.Row>)
                    java.lang.reflect.Proxy.newProxyInstance(ViewAdmissionSmoke.class.getClassLoader(),
                            new Class<?>[]{ru.inversion.tds.ITreeDataSetItem.class}, (o,m,args) -> m.getReturnType()==boolean.class ? false : null);
            var event = new ru.inversion.tds.TreeDataSetMarkEvent<>(source, ru.inversion.dataset.DataSetMarkEvent.MarkActionEnum.MARK_ROW, item, false, 1);
            int before = counted.refreshes;
            adapter.markAction(event);
            check(counted.refreshes == before + 1, "active mark");
            adapter.close();
            int closed = counted.refreshes;
            adapter.markAction(event);
            check(counted.refreshes == closed, "late mark");
            return;
        }
        var view = new JInvTreeTableEx<ProjectionSmoke.Row>();
        var a = new TreeRows();
        var b = new TreeRows();
        var owner = new CompletableFuture<TSFXAdapter<ProjectionSmoke.Row>>();
        var replacement = new CompletableFuture<TSFXAdapter<ProjectionSmoke.Row>>();
        view.getProperties().addListener((MapChangeListener<Object,Object>) change -> {
            if (change.wasAdded() && KEY.equals(change.getKey()) && owner.complete(view.getTSFXAdapter())
                    && mode.equals("treeMarker")) owner.join().close();
        });
        view.rootProperty().addListener((obs,old,root) -> {
            if (old != null || root == null) return;
            if (mode.equals("treeRoot")) view.getTSFXAdapter().close();
            if (mode.equals("treeReplace")) replacement.complete(bindTree(b,view));
        });
        a.fail = mode.equals("treeFail") || mode.equals("treeSuppressed");
        a.suppress = mode.equals("treeSuppressed");
        a.failData = mode.equals("treeDataFail");
        RuntimeException failure = null;
        try { bindTree(a,view); }
        catch (RuntimeException ex) { failure = ex; }
        var adapter = a.registered;
        check(adapter != null, "base listener never installed");
        boolean selected = field(adapter, TSFXAdapter.class, "selectionListener") != null;
        System.out.printf("RESULT %s counts=%s borrowed=%d markerA=%s selectedListener=%s cause=%s suppressed=%d%n",
                mode,a.counts(),a.closes,view.getTSFXAdapter()==adapter,selected,failure,
                failure==null ? 0 : failure.getSuppressed().length);
        if (mode.equals("treeNormal")) {
            check(failure==null && selected && view.getTSFXAdapter()==adapter && a.counts().equals(List.of(1,1,1,1)),
                    "normal install");
        } else {
            if (a.fail || a.failData) {
                check(failure==a.failure,"lost cause");
                if (a.suppress) check(Arrays.asList(failure.getSuppressed()).contains(a.cleanup),"lost suppression");
            } else check(failure instanceof IllegalStateException,"interrupted install returned or wrong exception");
            check(!selected && adapter.getTreeDataSet()==null && a.counts().equals(List.of(0,0,0,0)), "leak");
        }
        adapter.close();
        adapter.close();
        check(a.counts().equals(List.of(0,0,0,0)) && a.closes==0, "terminal cleanup");
        if (mode.equals("treeReplace")) {
            check(replacement.isDone() && view.getTSFXAdapter()==replacement.join()
                    && b.counts().equals(List.of(1,1,1,1)), "replacement");
            replacement.join().close();
        }
        check(view.getTSFXAdapter()==null && b.closes==0, "final marker");
    }

    public static void main(String[] args) throws Exception {
        var uncaught = new CopyOnWriteArrayList<Throwable>();
        Platform.startup(() -> {
            Platform.setImplicitExit(false);
            Thread.currentThread().setUncaughtExceptionHandler((thread,error) -> uncaught.add(error));
        });
        try {
            if (args[0].equals("treeSdi")) {
                var after = new CompletableFuture<Runnable>();
                fx(() -> after.complete(treeSdi()));
                fx(after.join());
            } else if (args[0].startsWith("tree")) fx(() -> tree(args[0]));
            else table(args[0]);
            check(uncaught.isEmpty(), uncaught.toString());
            System.out.println("PASS "+args[0]);
        } finally { Platform.exit(); }
    }
}
