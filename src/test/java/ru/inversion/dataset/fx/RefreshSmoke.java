package ru.inversion.dataset.fx;

import java.util.List;
import java.util.concurrent.*;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.collections.MapChangeListener;
import javafx.scene.control.Label;
import ru.inversion.dataset.*;
import ru.inversion.fx.app.ThreadPoolManager;
import ru.inversion.fx.form.*;
import ru.inversion.fx.form.controls.JInvTable;

import static ru.inversion.dataset.fx.ExclusiveQuerySmoke.*;

/** Offline: keep both JInvCommon forwarding methods and replace only the JDBC operation. */
public final class RefreshSmoke {
    enum Mode { LEGACY, SUCCESS, EMPTY, MISSING, ERROR, PARTIAL, REJECT,
        CLOSE_BEFORE, CLOSE_AFTER, RETIRE_BEFORE, RETIRE_AFTER,
        MODE_BEFORE, MODE_AFTER, STALE_BEFORE, STALE_AFTER }

    final Mode mode;
    final Form form = new Form();
    final DataSetObservableList<String> rows = new DataSetObservableList<>();
    final DataSetObservableList<String> replacement = new DataSetObservableList<>();
    final JInvTable<String> table = new JInvTable<>();
    final Label label = new Label("initial");
    final CountDownLatch entered = new CountDownLatch(1);
    final CountDownLatch release = new CountDownLatch(1);
    final CompletableFuture<Throwable> done = new CompletableFuture<>();
    final DataSetException problem = new DataSetException("refresh");
    final Adapter adapter = new Adapter();
    final Data data = new Data();
    int submissions, callbacks, changes, writes, releases, violations, waits;
    volatile boolean owned;

    boolean before() { return mode.name().endsWith("_BEFORE"); }
    boolean retire() { return mode.name().startsWith("RETIRE_"); }
    boolean stale() { return mode.name().startsWith("STALE_"); }
    boolean terminal() { return retire() || stale() || mode.name().startsWith("CLOSE_"); }

    void barrier() {
        entered.countDown();
        await(release);
    }

    final class Adapter extends DSFXAdapter<String> {
        void submitRefresh(Runnable job) {
            submissions++;
            if (mode == Mode.REJECT) throw new RejectedExecutionException();
            ThreadPoolManager.getInstance().fixedExecutor().execute(() -> {
                if (before()) barrier();
                job.run();
            });
        }
    }

    final class Data extends SQLDataSet<String> {
        int calls, sql, removals;
        void access() {
            if (owned && Platform.isFxApplicationThread()) violations++;
        }
        @Override public Class<String> getRowClass() { return String.class; }
        @Override protected List<String> rows() { access(); return RefreshSmoke.this.rows; }
        @Override public List<String> getRows() { return rows(); }
        @Override public int getCurrentRowNum() { access(); return super.getCurrentRowNum(); }
        @Override public boolean setCurrentRowNum(int index) { access(); return super.setCurrentRowNum(index); }
        @Override public void executeQuery(boolean all) { sql++; }
        @Override public void executeQuery() { sql++; }
        @Override public void removeDataSetListener(IDataSetListener listener) {
            access();
            removals++;
            super.removeDataSetListener(listener);
        }
        @Override public void refreshCurrentRowFromDB(boolean dependent, Consumer<SQLDataSet> missing)
                throws DataSetException {
            calls++;
            check(!dependent && missing == null, "wrong refresh overload");
            if (Platform.isFxApplicationThread()) {
                check(mode == Mode.LEGACY, "synchronous FX refresh " + mode);
                return;
            }
            owned = true;
            try {
                check(rows.isSuspended() && !Thread.holdsLock(adapter), "worker");
                check(getCurrentRowNum() == 1 && getCurrentRow() == rows.get(1), "wrong row");
                barrier();
                if (mode == Mode.ERROR) throw problem;
                if (mode == Mode.MISSING) {
                    // SQLDataSet wraps no-data without deleting the local row.
                    try {
                        ru.inversion.db.JInvDbException.throwNoDataFound("offline", List.of(1));
                    } catch (ru.inversion.db.DbNoDataFoundException cause) {
                        throw new DataSetException("refresh", cause);
                    }
                }
                if (mode == Mode.PARTIAL) {
                    rows.remove(1);
                    setCurrentRowNum(0);
                    throw problem;
                }
                rows.set(1, "updated");
            } finally {
                owned = false;
            }
        }
    }

    RefreshSmoke(Mode mode) throws Exception {
        this.mode = mode;
        if (mode != Mode.EMPTY) {
            rows.addAll(List.of("a", "b", "c"));
            data.setCurrentRowNum(1);
        }
        table.setReadOnly(true);
        table.setEditable(false);
        adapter.bindTable(data, table, false);
        if (!rows.isEmpty()) table.getSelectionModel().clearAndSelect(1);
        adapter.bindControl(label, null, row -> row, 0);
    }

    void start() {
        form.state.addListener((obs, old, value) -> waits++);
        label.textProperty().addListener(obs -> writes++);
        rows.addListener((javafx.beans.InvalidationListener) obs -> changes++);
        table.getProperties().addListener((MapChangeListener<Object,Object>) c -> {
            if (c.getValueRemoved() == adapter) {
                if (owned || rows.isSuspended() || data.removals != 1
                        || label.getProperties().containsKey(DSFXAdapter.PROPERTY_DATA_SET_ADAPTER)) violations++;
                releases++;
            }
        });
        if (mode != Mode.LEGACY) check(adapter.enableExclusiveRefresh(form, this::completed), "opt-in");
        adapter.refreshCurrentRowFromDB();
        if (mode == Mode.LEGACY || mode == Mode.EMPTY) {
            check(data.calls == (mode == Mode.LEGACY ? 1 : 0) && submissions == 0 && callbacks == 0
                    && waits == 0 && table.getItems() == rows, "legacy or empty");
            adapter.close();
        } else check(submissions == 1, "no submission");
    }

    void completed(Throwable error) {
        callbacks++;
        if (!Platform.isFxApplicationThread() || owned || rows.isSuspended()
                || (!retire() && (form.getState() != StateEnum.ACTIVE || waits != 2))
                || releases != (terminal() ? 1 : 0))
            done.completeExceptionally(new AssertionError("early cleanup " + mode));
        else done.complete(error);
    }

    void interrupt() {
        check(table.getItems() != rows && writes == 0 && form.getState() == StateEnum.WAIT, "detachment");
        adapter.refreshCurrentRowFromDB();
        check(!adapter.executeJInvQuery(new Form(), false, e -> callbacks++), "competing query");
        if (retire()) {
            try {
                var method = FormWait.class.getDeclaredMethod("retire");
                method.setAccessible(true);
                method.invoke(form.getFormWait());
            } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
        } else if (stale()) table.setItems(replacement);
        else if (terminal()) {
            adapter.close();
            adapter.close();
        } else if (mode == Mode.MODE_BEFORE) table.setReadOnly(false);
        else if (mode == Mode.MODE_AFTER) table.setEditable(true);
        check(submissions == 1 && callbacks == 0 && releases == 0 && data.removals == 0, "busy");
    }

    void verify(Throwable error) {
        check(data.sql == 0 && data.calls == (before() || mode == Mode.REJECT ? 0 : 1), "calls");
        check(violations == 0 && callbacks == 1 && changes == 0 && submissions == 1, "ownership");
        if (before()) check(error instanceof CancellationException, "cancel");
        else if (mode == Mode.REJECT) check(error instanceof RejectedExecutionException, "reject");
        else if (mode == Mode.MISSING) check(error instanceof DataSetException
                && error.getCause() instanceof ru.inversion.db.DbNoDataFoundException
                && rows.equals(List.of("a", "b", "c")), "missing");
        else if (mode == Mode.ERROR || mode == Mode.PARTIAL) check(error == problem, "error");
        else check(error == null, "unexpected " + error);
        if (terminal()) {
            check(releases == 1 && data.removals == 1 && table.getItems() != rows && writes == 0, "terminal");
            if (stale()) check(table.getItems() == replacement, "stale");
        } else {
            int cursor = mode == Mode.PARTIAL ? 0 : 1;
            String value = mode == Mode.PARTIAL ? "a" : mode == Mode.SUCCESS || mode == Mode.MODE_AFTER ? "updated" : "b";
            check(table.getItems() == rows && table.getSelectionModel().getSelectedIndex() == cursor
                    && data.getCurrentRowNum() == cursor && value.equals(rows.get(cursor))
                    && value.equals(label.getText()) && writes == 1, "projection " + mode);
            check(table.getProperties().get(DSFXAdapter.PROPERTY_DATA_SET_ADAPTER) == adapter, "owner");
            adapter.close();
        }
    }

    static void run(Mode mode) throws Exception {
        var task = new FutureTask<>(() -> new RefreshSmoke(mode));
        Platform.runLater(task);
        var fixture = task.get(10, TimeUnit.SECONDS);
        try {
            fx(fixture::start);
            if (mode != Mode.LEGACY && mode != Mode.EMPTY && mode != Mode.REJECT) {
                await(fixture.entered);
                fx(fixture::interrupt);
            }
        } finally {
            fixture.release.countDown();
        }
        if (mode != Mode.LEGACY && mode != Mode.EMPTY) {
            Throwable error = fixture.done.get(10, TimeUnit.SECONDS);
            fx(() -> fixture.verify(error));
        }
        System.out.println("PASS " + mode);
    }

    public static void main(String[] args) throws Exception {
        Platform.startup(() -> {});
        try {
            int failures = 0;
            for (Mode mode : Mode.values()) {
                try { run(mode); }
                catch (Exception | AssertionError error) {
                    failures++;
                    error.printStackTrace();
                }
            }
            check(failures == 0, "failed cases " + failures);
        } finally {
            ThreadPoolManager.getInstance().shutdown();
            Platform.exit();
        }
    }
}
