package ru.inversion.dataset.fx;

import javafx.application.Platform;
import javafx.beans.property.*;
import javafx.collections.ListChangeListener;
import javafx.scene.control.TableView;
import ru.inversion.dataset.*;
import ru.inversion.fx.app.ThreadPoolManager;
import ru.inversion.fx.form.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Standalone JVM. The last case shuts down the real pool to force rejection. */
public final class ExclusiveQuerySmoke {
    static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    static void await(CountDownLatch latch) {
        try {
            check(latch.await(10, TimeUnit.SECONDS), "timeout");
        } catch (InterruptedException ex) {
            throw new AssertionError(ex);
        }
    }

    static void fx(Runnable action) throws Exception {
        var task = new FutureTask<Void>(action, null);
        Platform.runLater(task);
        task.get(15, TimeUnit.SECONDS);
    }

    static final class Form implements IFormStateListener {
        final FormWait wait = new FormWait(this);
        final ObjectProperty<StateEnum> state = new SimpleObjectProperty<>(StateEnum.ACTIVE);
        final StringProperty text = new SimpleStringProperty();
        public ObjectProperty<StateEnum> stateProperty() { return state; }
        public StringProperty stateTextProperty() { return text; }
        public FormWait getFormWait() { return wait; }
    }

    static final List<String> regressions = new ArrayList<>();

    static void regression(String name, boolean passed) {
        System.out.println((passed ? "PASS " : "FAIL ") + name);
        if (!passed) regressions.add(name);
    }

    enum Mode { SUCCESS, EMPTY, ERROR, CLOSE, REPLACE, REJECT }

    static final class Run {
        final Mode mode;
        final RuntimeException error = new IllegalArgumentException("partial");
        final CountDownLatch cleanup = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        final CompletableFuture<Throwable> result = new CompletableFuture<>();
        volatile boolean finished;
        final javafx.collections.ObservableList<String> replacement = javafx.collections.FXCollections.observableArrayList("other");
        boolean readAll;
        int calls;
        int callbacks;
        int events;
        Run(Mode mode) { this.mode = mode; }
    }

    static final class Source extends ArrayDataSet<String> {
        Run run;
        volatile boolean owned;
        volatile Thread worker;
        final AtomicInteger violations = new AtomicInteger();
        int removals;

        Source(List<String> rows) {
            super(String.class, rows, false);
            check(getRows() == rows, "backing identity");
            rows.addAll(List.of("old", "stale", "third"));
            setCurrentRowNum(0);
            addNavigationListener(event -> {
                if (owned && Thread.currentThread() == worker) run.events++;
            });
        }

        @Override public List<String> getRows() {
            if (owned && Thread.currentThread() != worker) violations.incrementAndGet();
            return super.getRows();
        }

        @Override public boolean setCurrentRowNum(int index) {
            if (run != null && Platform.isFxApplicationThread()) violations.incrementAndGet();
            return super.setCurrentRowNum(index);
        }

        @Override public void removeDataSetListener(IDataSetListener listener) {
            if (owned) violations.incrementAndGet();
            removals++;
            super.removeDataSetListener(listener);
        }

        @Override public void executeQuery(boolean all) {
            worker = Thread.currentThread();
            owned = true;
            run.calls++;
            try {
                check(!Platform.isFxApplicationThread(), "worker");
                run.readAll = all;
                var rows = (DataSetObservableList<String>) getRows();
                check(rows.isSuspended(), "suspend");
                setCurrentRowNum(0);
                rows.clear();
                if (run.mode == Mode.EMPTY) {
                    setCurrentRowNum(-1);
                    return;
                }
                rows.add("first");
                setCurrentRowNum(0);
                if (run.mode == Mode.ERROR) throw run.error;
                rows.add("last");
                setCurrentRowNum(1);
            } finally {
                run.cleanup.countDown();
                await(run.release);
                owned = false;
                run.finished = true;
            }
        }
    }

    final Form form = new Form();
    final DSFXAdapter<String> adapter = new DSFXAdapter<>();
    final AtomicInteger scrolls = new AtomicInteger();
    final TableView<String> table = new TableView<>() {
        @Override public void scrollTo(int index) {
            scrolls.incrementAndGet();
            super.scrollTo(index);
        }
    };
    final DataSetObservableList<String> rows = new DataSetObservableList<>();
    final Source source;
    final AtomicInteger changes = new AtomicInteger();
    final AtomicInteger wrongThread = new AtomicInteger();

    ExclusiveQuerySmoke(boolean legacy) {
        source = new Source(legacy ? new ArrayList<>() : rows);
        try {
            adapter.bindTable(source, table, false);
        } catch (Exception ex) {
            throw new AssertionError(ex);
        }
        rows.addListener((ListChangeListener<String>) c -> changes.incrementAndGet());
        table.itemsProperty().addListener(obs -> {
            if (!Platform.isFxApplicationThread()) wrongThread.incrementAndGet();
        });
        adapter.emptyProperty().addListener(obs -> {
            if (!Platform.isFxApplicationThread()) wrongThread.incrementAndGet();
        });
    }

    void exercise(Mode mode) throws Exception {
        Run run = new Run(mode);
        var attempts = new AtomicInteger();
        var admitted = new AtomicInteger();
        if (mode == Mode.REJECT) {
            fx(() -> form.state.addListener((obs, previous, state) -> {
                if (state == StateEnum.ACTIVE && attempts.incrementAndGet() == 1
                        && adapter.executeExclusiveQuery(new Form(), failure -> {}))
                    admitted.incrementAndGet();
            }));
        }
        try {
            fx(() -> {
                source.setCurrentRowNum(source.getRows().size() - 1);
                adapter.refreshRow(0);
                source.run = run;
                check(adapter.executeExclusiveQuery(form, failure -> {
                    run.callbacks++;
                    if (!Platform.isFxApplicationThread() || form.getState() != StateEnum.ACTIVE
                            || rows.isSuspended() || (mode != Mode.REJECT && !run.finished)
                            || (mode != Mode.CLOSE && mode != Mode.REPLACE && table.getItems() != rows))
                        run.result.completeExceptionally(new AssertionError("completion ordering"));
                    else run.result.complete(failure);
                }), "admission");
            });
            if (mode != Mode.REJECT) {
                await(run.cleanup);
                fx(() -> {
                    check(table.getItems() != rows && table.getItems().isEmpty(), "detached");
                    check(form.getState() == StateEnum.WAIT && !run.result.isDone(), "early completion");
                    if (mode == Mode.REPLACE) table.setItems(run.replacement);
                    if (mode == Mode.CLOSE) {
                        adapter.close();
                        check(source.removals == 0, "early cleanup");
                    }
                    check(!adapter.executeExclusiveQuery(new Form(), e -> run.callbacks++), "busy");
                });
            }
        } finally {
            run.release.countDown();
        }
        Throwable result = run.result.get(10, TimeUnit.SECONDS);
        fx(() -> {
            if (mode == Mode.REJECT)
                regression("ACTIVE reentry", attempts.get() == 1 && admitted.get() == 0);
            else
                regression("first page", !run.readAll);
            check(run.callbacks == 1 && run.calls == (mode == Mode.REJECT ? 0 : 1), "once");
            check(scrolls.get() == 0 && changes.get() == 0 && wrongThread.get() == 0 && source.violations.get() == 0, "access");
            if (mode == Mode.REJECT) check(result instanceof RejectedExecutionException, "reject");
            else if (mode == Mode.ERROR) check(result == run.error && rows.equals(List.of("first")), "error");
            else check(result == null, "unexpected " + result);
            if (mode == Mode.REPLACE) {
                check(table.getItems() == run.replacement, "replaced binding");
                int cursor = source.getCurrentRowNum();
                table.getSelectionModel().clearAndSelect(0);
                regression("replacement navigation", source.getCurrentRowNum() == cursor
                        && source.violations.get() == 0 && source.removals == 1
                        && adapter.getDataSet() == null && table.getItems() == run.replacement);
            } else if (mode == Mode.CLOSE) {
                check(source.removals == 1 && table.getItems() != rows && rows.size() == 2, "close");
                check(!adapter.executeExclusiveQuery(form, e -> run.callbacks++), "closed");
            } else {
                int expected = switch (mode) {
                    case EMPTY -> -1;
                    case ERROR -> 0;
                    case REJECT -> 2;
                    default -> 1;
                };
                check(table.getSelectionModel().getSelectedIndex() == expected, "selection");
                check(rows.isEmpty() == adapter.emptyProperty().get(), "empty");
                if (mode == Mode.SUCCESS) {
                    check(run.events > 0 && rows.equals(List.of("first", "last")), "business");
                    check(source.getCurrentRowNum() == 1, "cursor");
                }
            }
            source.run = null;
        });
        System.out.println("PASS " + mode);
    }

    static ExclusiveQuerySmoke create(boolean legacy) throws Exception {
        var task = new FutureTask<>(() -> new ExclusiveQuerySmoke(legacy));
        Platform.runLater(task);
        return task.get(10, TimeUnit.SECONDS);
    }

    public static void main(String[] args) throws Exception {
        Platform.startup(() -> {});
        try {
            var first = create(false);
            first.exercise(Mode.SUCCESS);
            first.exercise(Mode.EMPTY);
            fx(first.adapter::close);
            var partial = create(false);
            partial.exercise(Mode.ERROR);
            fx(partial.adapter::close);
            create(false).exercise(Mode.CLOSE);
            var replaced = create(false);
            replaced.exercise(Mode.REPLACE);
            fx(replaced.adapter::close);
            var legacy = create(true);
            fx(() -> {
                check(!legacy.adapter.executeExclusiveQuery(legacy.form, e -> {}), "legacy");
                legacy.adapter.close();
            });
            System.out.println("PASS LEGACY");
            var rejected = create(false);
            ThreadPoolManager.getInstance().fixedExecutor().shutdown();
            rejected.exercise(Mode.REJECT);
            fx(rejected.adapter::close);
            fx(() -> {
                var view = new ru.inversion.fx.form.controls.JInvTable<String>();
                var rows = new DataSetObservableList<String>();
                var source = new Source(rows);
                var adapter = new DSFXAdapter<String>();
                try {
                    adapter.bindTable(source, view, false);
                    var form = new Form();
                    var callbacks = new AtomicInteger();
                    boolean accepted = adapter.executeExclusiveQuery(form, e -> callbacks.incrementAndGet());
                    regression("JInvTable refused", !accepted && callbacks.get() == 0
                            && view.getItems() == rows && !rows.isSuspended()
                            && form.getState() == StateEnum.ACTIVE);
                } catch (Exception ex) {
                    throw new AssertionError(ex);
                } finally {
                    adapter.close();
                }
            });
            check(regressions.isEmpty(), "regressions " + regressions);
        } finally {
            ThreadPoolManager.getInstance().shutdown();
            Platform.exit();
        }
    }
}