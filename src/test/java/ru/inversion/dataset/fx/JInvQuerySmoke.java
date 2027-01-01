package ru.inversion.dataset.fx;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.collections.MapChangeListener;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import ru.inversion.dataset.ArrayDataSet;
import ru.inversion.fx.app.ThreadPoolManager;
import ru.inversion.fx.form.StateEnum;
import ru.inversion.fx.form.controls.JInvTable;

import static ru.inversion.dataset.fx.ExclusiveQuerySmoke.*;

public final class JInvQuerySmoke {
    enum Case { PAGE, ALL, EMPTY, INVALID, ERROR, CLOSE, ITEMS, MODEL, REJECT }

    static final class Rows extends ArrayDataSet<String> {
        final CountDownLatch cleanup = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        final RuntimeException error = new IllegalArgumentException("partial");
        final Case mode;
        volatile boolean finished;
        boolean all;
        int calls, events, swaps, cursorWrites;
        Thread worker;

        Rows(Case mode, List<String> rows) {
            super(String.class, rows, false);
            this.mode = mode;
            rows.addAll(List.of("old", "stale"));
            setCurrentRowNum(0);
            addNavigationListener(e -> {
                if (Thread.currentThread() == worker) events++;
            });
        }

        @Override public boolean swappingData() {
            swaps++;
            return false;
        }

        @Override public boolean setCurrentRowNum(int index) {
            if (worker != null && Platform.isFxApplicationThread()) cursorWrites++;
            return super.setCurrentRowNum(index);
        }

        @Override public int getCurrentRowNum() {
            return finished && mode == Case.INVALID ? 99 : super.getCurrentRowNum();
        }

        @Override public void executeQuery(boolean readAll) {
            worker = Thread.currentThread();
            calls++;
            all = readAll;
            try {
                check(!Platform.isFxApplicationThread(), "FX query");
                var rows = (DataSetObservableList<String>) getRows();
                check(rows.isSuspended(), "active list");
                setCurrentRowNum(0);
                rows.clear();
                if (mode == Case.EMPTY) return;
                rows.add("first");
                if (mode == Case.ERROR) throw error;
                rows.add("last");
                setCurrentRowNum(1);
            } finally {
                cleanup.countDown();
                await(release);
                finished = true;
            }
        }
    }

    final JInvTable<String> view = new JInvTable<>();
    final Label secondLabel = new Label("untouched");
    int secondCalls;
    boolean markerHeld;

    boolean replacing() {
        return source.mode == Case.ITEMS || source.mode == Case.MODEL;
    }

    final Label label = new Label("initial");
    final DSFXAdapter<String> adapter = new DSFXAdapter<>();
    final Form form = new Form();
    final DataSetObservableList<String> rows = new DataSetObservableList<>();
    final Rows source;
    final AtomicInteger writes = new AtomicInteger();
    final AtomicInteger wrongThread = new AtomicInteger();
    final CompletableFuture<Throwable> result = new CompletableFuture<>();
    int changes, waits, callbacks, projections, releases;
    final DSFXAdapter<String> next = new DSFXAdapter<>();
    final DataSetObservableList<String> replacement = new DataSetObservableList<>();

    JInvQuerySmoke(Case mode) throws Exception {
        source = new Rows(mode, rows);
        view.setReadOnly(true);
        view.setEditable(false);
        adapter.bindTable(source, view, false);
        adapter.bindControl(label, null, row -> {
            projections++;
            if (mode == Case.ITEMS) view.setItems(replacement);
            if (mode == Case.MODEL)
                view.setSelectionModel(new javafx.scene.control.TableView<String>().getSelectionModel());
            markerHeld = view.getProperties().get(DSFXAdapter.PROPERTY_DATA_SET_ADAPTER) == adapter;
            return row;
        }, 0);
        if (replacing()) adapter.bindControl(secondLabel, null, row -> {
            secondCalls++;
            return row;
        }, 1);
        label.textProperty().addListener(obs -> {
            writes.incrementAndGet();
            if (!Platform.isFxApplicationThread()) wrongThread.incrementAndGet();
        });
        view.itemsProperty().addListener(obs -> changes++);
        form.state.addListener(obs -> waits++);
        view.getProperties().addListener((MapChangeListener<Object,Object>) c -> {
            if (mode == Case.CLOSE && c.getValueRemoved() == adapter) {
                check(source.finished && !rows.isSuspended()
                        && !label.getProperties().containsKey(DSFXAdapter.PROPERTY_DATA_SET_ADAPTER), "early release");
                try {
                    var second = new Rows(Case.PAGE, replacement);
                    next.bindTable(second, view, false);
                    next.bindControl(label, null, row -> "new " + row, 0);
                    view.getSelectionModel().clearAndSelect(1);
                    releases++;
                } catch (Exception ex) {
                    result.completeExceptionally(ex);
                }
            }
        });
    }

    boolean start(boolean all, Consumer<Throwable> done) {
        return adapter.executeJInvQuery(form, all, done);
    }

    void refuse() {
        int before = changes, states = waits;
        check(!start(false, e -> callbacks++), "unexpected admission");
        check(changes == before && waits == states && callbacks == 0, "refusal side effects");
    }

    void negatives() {
        view.setBigTableMode(true);
        refuse();
        view.setBigTableMode(false);
        view.setEditable(true);
        refuse();
        view.setEditable(false);
        view.setReadOnly(false);
        refuse();
        view.setReadOnly(true);
        adapter.setEnableMark(true);
        refuse();
        adapter.setEnableMark(false);
        view.setItems(replacement);
        refuse();
        view.setItems(rows);
        var editor = new TextField();
        adapter.bindControl(editor, null, row -> row, 0);
        refuse();
        check(source.calls == 0 && view.getItems() == rows && !rows.isSuspended(), "negative");
    }

    void late(boolean onWait) {
        if (onWait) form.state.addListener(obs -> {
            if (form.getState() == StateEnum.WAIT) view.setBigTableMode(true);
        });
        else view.itemsProperty().addListener(obs -> view.setBigTableMode(true));
        check(!start(false, e -> callbacks++), "late BigTable accepted");
        check(view.isBigTableMode() && source.calls == 0 && callbacks == 0 && !rows.isSuspended()
                && view.getItems() == rows && form.getState() == StateEnum.ACTIVE, "late cleanup");
    }

    void run() throws Exception {
        Case mode = source.mode;
        try {
            fx(() -> {
                source.setCurrentRowNum(1);
                adapter.refreshRow(0);
                check(start(mode == Case.ALL, failure -> {
                    callbacks++;
                    if (!Platform.isFxApplicationThread() || rows.isSuspended()
                            || form.getState() != StateEnum.ACTIVE || mode != Case.REJECT && !source.finished
                            || replacing() && adapter.getDataSet() != null
                            || !replacing() && mode != Case.CLOSE && (view.getItems() != rows || writes.get() != 1))
                        result.completeExceptionally(new AssertionError("completion ordering"));
                    else result.complete(failure);
                }), "ordinary JInvTable refused: " + mode);
            });
            if (mode != Case.REJECT) {
                await(source.cleanup);
                fx(() -> {
                    check(form.getState() == StateEnum.WAIT && view.getItems() != rows
                            && writes.get() == 0 && projections == 0 && !result.isDone(), "worker projection");
                    refuse();
                    if (mode == Case.CLOSE) {
                        adapter.close();
                        adapter.close();
                        check(releases == 0 && adapter.getDataSet() == source, "early close");
                    }
                });
            }
        } finally {
            source.release.countDown();
        }
        Throwable failure = result.get(10, TimeUnit.SECONDS);
        fx(() -> {
            check(callbacks == 1 && wrongThread.get() == 0 && source.cursorWrites == 0
                    && source.swaps == 0 && waits == 2, "lifecycle");
            if (mode == Case.REJECT) {
                check(failure instanceof RejectedExecutionException && source.calls == 0, "rejection");
            } else {
                check(source.calls == 1 && source.all == (mode == Case.ALL) && source.events > 0, "worker flags");
                check(failure == (mode == Case.ERROR ? source.error : null), "error identity: " + failure);
            }
            if (mode == Case.CLOSE) {
                adapter.close();
                check(releases == 1 && view.getItems() == replacement && projections == 0
                        && view.getProperties().get(DSFXAdapter.PROPERTY_DATA_SET_ADAPTER) == next
                        && label.getProperties().get(DSFXAdapter.PROPERTY_DATA_SET_ADAPTER) == next
                        && view.getSelectionModel().getSelectedIndex() == 1
                        && writes.get() == 1 && "new stale".equals(label.getText()), "close handoff");
                return;
            }
            if (replacing()) {
                check(projections == 1 && markerHeld && writes.get() == 0 && secondCalls == 0
                        && "initial".equals(label.getText()) && "untouched".equals(secondLabel.getText()),
                        mode + " stale writes=" + writes.get() + " second callbacks=" + secondCalls);
                check(!view.getProperties().containsKey(DSFXAdapter.PROPERTY_DATA_SET_ADAPTER)
                        && !label.getProperties().containsKey(DSFXAdapter.PROPERTY_DATA_SET_ADAPTER)
                        && !secondLabel.getProperties().containsKey(DSFXAdapter.PROPERTY_DATA_SET_ADAPTER),
                        "ownership retained");
                return;
            }
            int expected = switch (mode) {
                case EMPTY, INVALID -> -1;
                case ERROR -> 0;
                default -> 1;
            };
            check(adapter.emptyProperty().get() == (mode == Case.EMPTY), "empty");
            check(view.getSelectionModel().getSelectedIndex() == expected, "selection");
            check(label.getText().equals(expected < 0 ? "" : rows.get(expected))
                    && projections == (expected < 0 ? 0 : 1) && writes.get() == 1, "final control");
        });
    }

    static JInvQuerySmoke create(Case mode) throws Exception {
        var task = new FutureTask<>(() -> new JInvQuerySmoke(mode));
        Platform.runLater(task);
        return task.get(10, TimeUnit.SECONDS);
    }

    public static void main(String[] args) throws Exception {
        Platform.startup(() -> {});
        try {
            var failures = new ArrayList<Throwable>();
            for (Case mode : Case.values()) {
                if (mode == Case.REJECT) {
                    try {
                        var negative = create(Case.PAGE);
                        fx(negative::negatives);
                        for (boolean wait : List.of(true, false)) {
                            var late = create(Case.PAGE);
                            fx(() -> late.late(wait));
                        }
                        System.out.println("PASS unsupported, BigTable, WAIT and items listeners");
                    } catch (Exception | AssertionError error) {
                        failures.add(error);
                        error.printStackTrace();
                    }
                    ThreadPoolManager.getInstance().fixedExecutor().shutdown();
                }
                try {
                    create(mode).run();
                    System.out.println("PASS " + mode);
                } catch (Exception | AssertionError error) {
                    failures.add(error);
                    error.printStackTrace();
                }
            }
            check(failures.isEmpty(), failures.toString());
        } finally {
            ThreadPoolManager.getInstance().shutdown();
            Platform.exit();
        }
    }
}