package ru.inversion.dataset.fx;

import java.util.List;
import java.util.concurrent.*;
import javafx.stage.Stage;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import ru.inversion.fx.form.controls.progress.*;
import javafx.application.Platform;
import javafx.collections.MapChangeListener;
import javafx.scene.control.Label;
import ru.inversion.dataset.*;
import ru.inversion.fx.app.ThreadPoolManager;
import ru.inversion.fx.form.*;
import ru.inversion.fx.form.controls.JInvTable;

import static ru.inversion.dataset.fx.ExclusiveQuerySmoke.*;

/** Real public entry and SQLDataSet paging with an offline reader and unshown table. */
public final class FindSmoke {
    enum Mode { LEGACY, MEMORY, PAGE, OFFSET, MISS, CANCEL_BEFORE, CANCEL_BETWEEN, ERROR, REJECT,
        CLOSE_BEFORE, CLOSE_AFTER, RETIRE_BEFORE, RETIRE_AFTER,
        MODE_BEFORE, MODE_AFTER, STALE_BEFORE, STALE_AFTER }

    enum Contender { PAGE, QUERY, REFRESH }
    Contender contender;
    boolean probing;
    int accesses;
    Throwable probeFailure;
    final Mode mode;
    final Form form = new Form();
    final DataSetObservableList<String> rows = new DataSetObservableList<>();
    final DataSetObservableList<String> replacement = new DataSetObservableList<>();
    final JInvTable<String> table = new JInvTable<>();
    final Label label = new Label("initial");
    final CountDownLatch entered = new CountDownLatch(1);
    final CountDownLatch release = new CountDownLatch(1);
    final CompletableFuture<Throwable> done = new CompletableFuture<>();
    final RuntimeException problem = new IllegalStateException("read");
    int results;
    Boolean found;
    final List<String> tested = new java.util.ArrayList<>();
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
        @Override void executeLegacyFinder(Stage owner, ProgressCallback<Void, DSFXAdapter<String>> callback) {
            IProgressInfo progress = (IProgressInfo) java.lang.reflect.Proxy.newProxyInstance(
                    getClass().getClassLoader(), new Class<?>[]{IProgressInfo.class},
                    (proxy, method, args) -> method.getReturnType() == boolean.class ? false : null);
            if (contender != null) {
                // Model showAndWait without showing a window. Only the FX loop may release the worker.
                ThreadPoolManager.getInstance().fixedExecutor().execute(() -> {
                    Throwable failure = null;
                    try { callback.call(progress, this); }
                    catch (Throwable error) { failure = error; }
                    Throwable result = failure;
                    Platform.runLater(() -> Platform.exitNestedEventLoop(this, result));
                });
                Object error = Platform.enterNestedEventLoop(this);
                if (error != null) throw new AssertionError(error);
                return;
            }
            try {
                ThreadPoolManager.getInstance().fixedExecutor().submit(() -> callback.call(progress, this))
                        .get(10, TimeUnit.SECONDS);
            } catch (Exception e) { throw new AssertionError(e); }
        }
        @Override void submitFind(Runnable job) {
            submissions++;
            if (mode == Mode.REJECT) throw new RejectedExecutionException();
            ThreadPoolManager.getInstance().fixedExecutor().execute(() -> {
                if (before()) barrier();
                job.run();
            });
        }
    }

    final class Data extends SQLDataSet<String> {
        int calls, sql, removals, reads, opens, refreshes;
        final ISQLDataReader<String> reader = new ISQLDataReader<>() {
            public void executeQuery(IParameters parameters) { opens++; }
            public boolean isEOF() { return reads >= (mode == Mode.OFFSET || mode == Mode.CANCEL_BETWEEN ? 2 : 1); }
            public void close() { throw new AssertionError("closed reader"); }
            public List<String> getNextPage(int size) {
                reads++;
                check(size == 2, "page size");
                if (mode == Mode.ERROR) throw problem;
                return reads == 1 ? List.of("d", "e") : List.of("f", "g");
            }
        };
        Data() {
            setPageSize(2);
            dataReader = reader;
        }
        @Override public int getTotalRowCount() { return 5; }
        @Override public void refreshCurrentRowFromDB(boolean dependent) { refreshes++; }
        // The fixture supplies its own observable rows without replacing the global list factory.
        @Override public boolean findRow(int start, java.util.function.Predicate<String> predicate) {
            for (int i = Math.max(start, 0); i < rows.size(); i++)
                if (predicate.test(rows.get(i))) return setCurrentRowNum(i);
            return false;
        }
        void access() {
            if (probing && Platform.isFxApplicationThread()) accesses++;
            if (owned && Platform.isFxApplicationThread()) violations++;
        }
        @Override public Class<String> getRowClass() { return String.class; }
        @Override protected List<String> rows() { access(); return FindSmoke.this.rows; }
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
        boolean sameReader() { return dataReader == reader && opens == 0; }
        @Override public boolean swappingData() throws DataSetException {
            check(!Platform.isFxApplicationThread() && !Thread.holdsLock(adapter), "worker");
            calls++;
            owned = true;
            try {
                check(rows.isSuspended(), "not suspended");
                if (calls == 1 && mode != Mode.CANCEL_BETWEEN && contender == null) barrier();
                return super.swappingData();
            } finally {
                owned = false;
            }
        }
    }

    FindSmoke(Mode mode) throws Exception {
        this.mode = mode;
        rows.addAll(List.of("a", "b", "c"));
        data.setCurrentRowNum(1);
        if (mode == Mode.LEGACY) new javafx.scene.Scene(table);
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
        if (mode != Mode.LEGACY) check(adapter.enableExclusiveFind(form, this::completed), "opt-in");
        adapter.findRow(row -> {
            check(!Platform.isFxApplicationThread(), "predicate on FX");
            tested.add(row);
            if (mode == Mode.CANCEL_BETWEEN && row.equals("e")) barrier();
            if (mode == Mode.OFFSET) return row.equals("f");
            if (mode == Mode.MEMORY || mode == Mode.LEGACY) return row.equals("c");
            return mode == Mode.PAGE && row.equals("d");
        }, value -> {
            if (!Platform.isFxApplicationThread() || rows.isSuspended() || table.getItems() != rows
                    || form.getState() != StateEnum.ACTIVE) violations++;
            results++;
            found = value;
        }, mode == Mode.OFFSET ? 4 : 1);
        if (mode != Mode.LEGACY) check(submissions == 1, "no submission");
    }

    void completed(Throwable error) {
        callbacks++;
        if (!Platform.isFxApplicationThread() || owned || rows.isSuspended()
                || (!retire() && (form.getState() != StateEnum.ACTIVE || waits != 2))
                || releases != (terminal() ? 1 : 0))
            done.completeExceptionally(new AssertionError("early cleanup " + mode));
        else done.complete(error);
    }

    @SuppressWarnings("unchecked")
    void firePageDown(javafx.event.EventHandler<?> key) {
        ((javafx.event.EventHandler<KeyEvent>) key).handle(
                new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.PAGE_DOWN, false, false, false, false));
    }

    void interrupt() {
        check(table.getItems() != rows && writes == 0 && form.getState() == StateEnum.WAIT, "detachment");
        adapter.findRow(row -> true, unused -> results++, 0);
        adapter.refreshCurrentRowFromDB();
        try {
            var key = (javafx.event.EventHandler<?>) PagingSmoke.field(adapter, DSFXAdapter.class, "keyPressFilter");
            var bar = ((ru.inversion.fx.form.controls.skin.JInvTableViewSkin<?>) table.getSkin()).getVerticalScrollBar();
            bar.setValue(bar.getMax());
            firePageDown(key);
        } catch (Exception e) { throw new AssertionError(e); }
        check(!adapter.executeJInvQuery(new Form(), false, e -> callbacks++), "competing query");
        if (mode == Mode.CANCEL_BEFORE || mode == Mode.CANCEL_BETWEEN) adapter.cancelExclusiveFind();
        else if (retire()) {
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
        check(data.sql == 0 && data.refreshes == 0 && data.sameReader(), "unexpected SQL");
        if (mode == Mode.LEGACY) {
            check(callbacks == 0 && waits == 0 && results == 1 && found && data.calls == 0
                    && data.getCurrentRowNum() == 2, "idle legacy");
            adapter.close();
            return;
        }
        boolean skipped = before() || mode == Mode.REJECT;
        int reads = skipped || mode == Mode.MEMORY ? 0 : mode == Mode.OFFSET ? 2 : 1;
        check(data.calls == (mode == Mode.MISS ? 2 : reads) && data.reads == reads, "reads " + mode);
        check(violations == 0 && callbacks == 1 && changes == 0 && submissions == 1, "ownership");
        boolean cancelled = before() || mode == Mode.CANCEL_BETWEEN || mode.name().endsWith("_AFTER");
        if (cancelled) check(error instanceof CancellationException, "cancel " + mode + " " + error);
        else if (mode == Mode.REJECT) check(error instanceof RejectedExecutionException, "reject");
        else if (mode == Mode.ERROR) check(error == problem || error.getCause() == problem, "error");
        else check(error == null, "unexpected " + error);
        check(adapter.isEnd() == (mode == Mode.MISS), "EOF " + mode);
        check(results == (terminal() || mode == Mode.ERROR || mode == Mode.REJECT ? 0 : 1), "result " + mode);
        if (results == 1) check(found == (mode == Mode.PAGE || mode == Mode.OFFSET || mode == Mode.MEMORY), "found");
        List<String> expected = skipped ? List.of() : mode == Mode.OFFSET ? List.of("e", "f")
                : mode == Mode.MISS || mode == Mode.CANCEL_BETWEEN ? List.of("b", "c", "d", "e")
                : mode == Mode.PAGE ? List.of("b", "c", "d") : List.of("b", "c");
        check(tested.equals(expected), "predicate order " + tested);
        if (terminal()) {
            check(releases == 1 && data.removals == 1 && table.getItems() != rows && writes == 0, "terminal");
            if (stale()) check(table.getItems() == replacement, "stale");
        } else {
            int cursor = mode == Mode.MEMORY ? 2 : mode == Mode.PAGE ? 3 : mode == Mode.OFFSET ? 5 : 1;
            String value = rows.get(cursor);
            check(table.getItems() == rows && table.getSelectionModel().getSelectedIndex() == cursor
                    && data.getCurrentRowNum() == cursor && value.equals(rows.get(cursor))
                    && value.equals(label.getText()) && writes == 1, "projection " + mode);
            check(table.getProperties().get(DSFXAdapter.PROPERTY_DATA_SET_ADAPTER) == adapter, "owner");
            adapter.close();
        }
    }

    void contenderDone(Throwable error) {
        callbacks++;
        if (probing) release.countDown();
        else done.complete(error);
    }

    void compete() {
        switch (contender) {
            case QUERY -> adapter.executeJInvQuery(form, false, this::contenderDone);
            case REFRESH -> adapter.refreshCurrentRowFromDB();
            case PAGE -> {
                try {
                    firePageDown((javafx.event.EventHandler<?>) PagingSmoke.field(adapter, DSFXAdapter.class, "keyPressFilter"));
                } catch (Exception e) { throw new AssertionError(e); }
            }
        }
    }

    void holdLegacy() {
        check(adapter.enableExclusivePaging(form, this::contenderDone), "enable page");
        check(adapter.enableExclusiveRefresh(form, this::contenderDone), "enable refresh");
        adapter.findRow(row -> {
            check(!Platform.isFxApplicationThread(), "legacy worker");
            Platform.runLater(() -> {
                probing = true;
                try {
                    compete();
                    if (form.getState() == StateEnum.ACTIVE) release.countDown();
                } catch (Throwable error) {
                    probeFailure = error;
                    release.countDown();
                }
            });
            await(release);
            return true;
        }, value -> { if (value) results++; }, 2);
        probing = false;
        if (probeFailure != null) throw new AssertionError(probeFailure);
        int tasks = data.calls + data.sql + data.refreshes;
        check(accesses == 0 && tasks == 0 && callbacks == 0,
                contender + " during legacy find: FX accesses=" + accesses + ", worker calls=" + tasks);
        check(results == 1 && data.getCurrentRowNum() == 2 && table.getItems() == rows
                && !rows.isSuspended() && form.getState() == StateEnum.ACTIVE, "legacy ownership");
        compete();
    }

    static void reverse(Contender contender) throws Exception {
        var task = new FutureTask<>(() -> {
            var fixture = new FindSmoke(Mode.LEGACY);
            fixture.contender = contender;
            var bar = ((ru.inversion.fx.form.controls.skin.JInvTableViewSkin<?>) fixture.table.getSkin()).getVerticalScrollBar();
            bar.setValue(bar.getMax());
            fixture.holdLegacy();
            return fixture;
        });
        Platform.runLater(task);
        var fixture = task.get(15, TimeUnit.SECONDS);
        check(fixture.done.get(10, TimeUnit.SECONDS) == null, "free operation failed");
        fx(() -> {
            Data source = fixture.data;
            check(fixture.callbacks == 1 && source.calls + source.sql + source.refreshes == 1
                    && fixture.table.getItems() == fixture.rows && !fixture.rows.isSuspended(), "free admission");
            fixture.adapter.close();
        });
        System.out.println("PASS LEGACY_FIRST_" + contender);
    }

    static void run(Mode mode) throws Exception {
        var task = new FutureTask<>(() -> new FindSmoke(mode));
        Platform.runLater(task);
        var fixture = task.get(10, TimeUnit.SECONDS);
        try {
            fx(fixture::start);
            if (mode != Mode.LEGACY && mode != Mode.MEMORY && mode != Mode.REJECT) {
                await(fixture.entered);
                fx(fixture::interrupt);
            }
        } finally {
            fixture.release.countDown();
        }
        if (mode != Mode.LEGACY) {
            Throwable error = fixture.done.get(10, TimeUnit.SECONDS);
            fx(() -> fixture.verify(error));
        } else fx(() -> fixture.verify(null));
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
            for (Contender contender : Contender.values()) {
                try { reverse(contender); }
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
