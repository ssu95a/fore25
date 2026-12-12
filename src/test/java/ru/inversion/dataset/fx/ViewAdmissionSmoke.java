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
    static void page(Adapter adapter) {
        // Invoke the installed filter alone, excluding the skin's default PageDown action.
        var filter = (EventHandler<KeyEvent>) field(adapter, DSFXAdapter.class, "keyPressFilter");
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

    static void table(String mode) throws Exception {
        Rows a = new Rows("a"), b = new Rows("b");
        var first = new Adapter();
        var next = new Adapter();
        var result = new CompletableFuture<TableView<String>>();
        var errors = new CopyOnWriteArrayList<Throwable>();
        int[] signals = {0};
        fx(() -> {
            Thread.currentThread().setUncaughtExceptionHandler((thread, error) -> errors.add(error));
            var v = new TableView<String>();
            result.complete(v);
            first.bind(a,v);
            if (mode.equals("cursor")) {
                v.itemsProperty().addListener(obs -> v.getSelectionModel().select(1));
                next.bind(b,v);
            } else if (mode.startsWith("page")) {
                var bar = activate(first,v);
                if (mode.equals("pageWorker")) {
                    CompletableFuture.runAsync(first::close).orTimeout(4,TimeUnit.SECONDS).join();
                } else if (mode.equals("pageOld")) {
                    next.bind(b,v);
                }
                bar.setValue(bar.getMax());
                try { page(first); } catch (RuntimeException e) { errors.add(e); }
                if (mode.equals("pageQueued")) next.bind(b,v);
            } else {
                first.refreshRow(0);
                a.executeEvent();
                if (mode.equals("replace")) next.bind(b,v);
                v.getItems().addListener((ListChangeListener<String>) change -> {
                    signals[0]++;
                    if (mode.equals("during")) {
                        next.bind(b,v);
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
                case "cursor" -> check(a.getCurrentRowNum()==0 && selected==1, "old cursor");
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

    public static void main(String[] args) throws Exception {
        var uncaught = new CopyOnWriteArrayList<Throwable>();
        Platform.startup(() -> {
            Platform.setImplicitExit(false);
            Thread.currentThread().setUncaughtExceptionHandler((thread,error) -> uncaught.add(error));
        });
        try {
            table(args[0]);
            check(uncaught.isEmpty(), uncaught.toString());
            System.out.println("PASS "+args[0]);
        } finally { Platform.exit(); }
    }
}
