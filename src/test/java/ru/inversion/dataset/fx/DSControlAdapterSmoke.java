package ru.inversion.dataset.fx;

import javafx.application.Platform;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.util.Callback;
import ru.inversion.dataset.ArrayDataSet;
import ru.inversion.fx.form.controls.Controls;
import ru.inversion.fx.form.controls.ICustomValueControl;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** Standalone, unshown FX smoke. Run main; no Stage or real database. */
public final class DSControlAdapterSmoke {
    private static final String MARKER = DSFXAdapter.PROPERTY_DATA_SET_ADAPTER;

    private static final class Rows extends ArrayDataSet<String> {
        int closes;
        Rows(String prefix) {
            super(String.class, new ArrayList<>(List.of(prefix + "0", prefix + "1")), false);
            setCurrentRowNum(0);
        }
        @Override public void close() { closes++; }
    }

    private static final class Sink implements ICustomValueControl<String> {
        final List<String> writes = new ArrayList<>();
        @Override public String getCustomValue() {
            return writes.isEmpty() ? null : writes.getLast();
        }
        @Override public void setCustomValue(String value) { writes.add(value); }
    }

    private static void require(boolean condition, String detail) {
        if (!condition) throw new AssertionError(detail);
    }

    private static void fx(Runnable action) throws Exception {
        var task = new FutureTask<Void>(action, null);
        Platform.runLater(task);
        task.get(10, TimeUnit.SECONDS);
    }

    private static void rejects(Runnable action, String detail) {
        try {
            action.run();
        } catch (IllegalStateException expected) {
            return;
        }
        throw new AssertionError(detail);
    }

    private static void active() throws Exception {
        Rows rows = new Rows("A");
        var adapter = new DSControlAdapter<>(rows);
        var sink = new Sink();
        fx(() -> {
            adapter.bindControl(sink, null, row -> row, 0);
            require(rows.setCurrentRowNum(1), "navigation");
            rows.updateCurrentRow("A2");
        });
        fx(() -> {
            require(sink.writes.equals(List.of("A1", "A2")), "event order: " + sink.writes);
            adapter.close();
            require(rows.closes == 0, "borrowed dataset closed");
        });
    }

    private static void queuedClose(boolean worker) throws Exception {
        Rows rows = new Rows("A");
        var adapter = new DSControlAdapter<>(rows);
        var sink = new Sink();
        AtomicInteger callbacks = new AtomicInteger();
        fx(() -> {
            adapter.bindControl(sink, null, row -> {
                callbacks.incrementAndGet();
                return row;
            }, 0);
            rows.setCurrentRowNum(1);
            rows.updateCurrentRow("A2");
            if (worker) {
                // close must not wait for the FX cleanup while on a worker.
                CompletableFuture.runAsync(adapter::close).orTimeout(5, TimeUnit.SECONDS).join();
            } else {
                adapter.close();
            }
            adapter.close();
            rows.setCurrentRowNum(0);
        });
        fx(() -> {
            require(callbacks.get() == 0 && sink.writes.isEmpty(), "stale delivery after close");
            require(adapter.getDataSet() == null && adapter.getBindedControls().isEmpty(), "retirement");
            require(rows.closes == 0, "borrowed dataset closed");
            rejects(() -> adapter.setDataSet(rows), "closed adapter reattached");
            rejects(() -> adapter.bindControl(sink, null, row -> row, 0), "closed adapter bound");
        });
    }

    @SuppressWarnings("deprecation")
    private static void replacement() throws Exception {
        Rows a = new Rows("A"), b = new Rows("B");
        var adapter = new DSControlAdapter<>(a);
        var sink = new Sink();
        fx(() -> {
            adapter.bindControl(sink, null, row -> row, 0);
            a.setCurrentRowNum(1);
            adapter.setDataSet(b);
            b.setCurrentRowNum(1);
            adapter.setDataSet(a);
            a.setCurrentRowNum(0);
        });
        fx(() -> {
            require(sink.writes.equals(List.of("A0")), "stale ABA: " + sink.writes);
            adapter.close();
            require(a.closes == 0 && b.closes == 0, "borrowed dataset closed");
        });
    }

    private static void closeInsideCallback() throws Exception {
        Rows rows = new Rows("A");
        var adapter = new DSControlAdapter<>(rows);
        var first = new Sink();
        var second = new Sink();
        AtomicInteger calls = new AtomicInteger();
        fx(() -> {
            adapter.bindControl(first, null, row -> {
                calls.incrementAndGet();
                adapter.close();
                return row;
            }, 0);
            adapter.bindControl(second, null, row -> row, 0);
            rows.setCurrentRowNum(1);
        });
        fx(() -> {
            require(calls.get() == 1, "callback did not run");
            require(first.writes.isEmpty() && second.writes.isEmpty(), "write after retirement");
            require(adapter.getBindedControls().isEmpty(), "bindings retained");
        });
    }

    private static void markerAndOverload() throws Exception {
        fx(() -> {
            Rows rows = new Rows("A");
            var adapter = new DSControlAdapter<>(rows);
            var owned = new Label();
            var transferred = new Label();
            adapter.bindControl(owned, null, row -> row, 0);
            adapter.bindControl(transferred, null, row -> row, 0);
            // Seed marker state directly: this isolates cleanup/ownership from metadata.
            Object otherOwner = new Object();
            owned.getProperties().put(MARKER, adapter);
            transferred.getProperties().put(MARKER, otherOwner);
            adapter.close();
            require(!owned.getProperties().containsKey(MARKER), "owned marker retained");
            require(transferred.getProperties().get(MARKER) == otherOwner, "foreign marker removed");

            AtomicInteger binds = new AtomicInteger();
            var probe = new DSControlAdapter<String>() {
                @Override public DSControlAdapter<String> bindControl(Object component,
                        String column, Callback<String, ?> callback, int order) {
                    binds.incrementAndGet();
                    return this;
                }
            };
            var label = new Label();
            label.getProperties().put(Controls.CONTROL_FIELD_NAME, "NAME");
            probe.bindControl(label, (Callback<String, ?>) null);
            require(binds.get() == 1, "null callback dispatched twice: " + binds);
            probe.close();

            var tableAdapter = new DSFXAdapter<String>();
            tableAdapter.close();
            try {
                tableAdapter.bindTable(rows, new TableView<>(), false);
                throw new AssertionError("closed DSFXAdapter reattached");
            } catch (IllegalStateException expected) {
                // terminal retirement guard
            } catch (Exception unexpected) {
                throw new AssertionError(unexpected);
            }
        });
    }

    public static void main(String[] args) throws Exception {
        Platform.startup(() -> Platform.setImplicitExit(false));
        try {
            active();
            queuedClose(false);
            queuedClose(true);
            replacement();
            closeInsideCallback();
            markerAndOverload();
            System.out.println("DSC-001 PASS (6 groups)");
        } finally {
            Platform.exit();
        }
    }
}
