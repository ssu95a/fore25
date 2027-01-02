package ru.inversion.dataset.fx;

import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.collections.MapChangeListener;
import javafx.event.EventHandler;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollBar;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import ru.inversion.dataset.*;
import ru.inversion.fx.app.ThreadPoolManager;
import ru.inversion.fx.form.StateEnum;
import ru.inversion.fx.form.controls.JInvTable;
import ru.inversion.fx.form.controls.skin.JInvTableViewSkin;

import static ru.inversion.dataset.fx.ExclusiveQuerySmoke.*;

/** Unshown JInvTable, installed handlers and the real SQLDataSet page implementation. */
public final class PagingSmoke {
    enum Mode { LEGACY, SCROLL, PAGE, EOF, REJECT, ERROR, PARTIAL,
        CLOSE_BEFORE, STALE_BEFORE, CLOSE_AFTER, STALE_AFTER, READ_ONLY, EDITABLE, NEW_SCROLL, NEW_PAGE }

    final Mode mode;
    final Form form = new Form();
    final DataSetObservableList<String> rows = new DataSetObservableList<>();
    final DataSetObservableList<String> replacement = new DataSetObservableList<>();
    final JInvTable<String> table = new JInvTable<>();
    final Label label = new Label("initial");
    final CountDownLatch entered = new CountDownLatch(1);
    final CountDownLatch release = new CountDownLatch(1);
    CompletableFuture<Throwable> done = new CompletableFuture<>();
    final RuntimeException problem = new IllegalStateException("page");
    final AtomicInteger violations = new AtomicInteger();
    final Adapter adapter = new Adapter();
    final Data source;
    final ScrollBar bar;
    final EventHandler<KeyEvent> page;
    int waits, callbacks, writes, releases, submissions, notifications;
    volatile boolean owned;

    boolean renew() { return mode == Mode.NEW_SCROLL || mode == Mode.NEW_PAGE; }
    boolean before() { return mode == Mode.READ_ONLY || mode == Mode.EDITABLE || mode == Mode.CLOSE_BEFORE || mode == Mode.STALE_BEFORE; }
    boolean stale() { return mode == Mode.STALE_BEFORE || mode == Mode.STALE_AFTER; }
    boolean terminal() { return mode == Mode.CLOSE_BEFORE || mode == Mode.STALE_BEFORE || mode == Mode.CLOSE_AFTER || mode == Mode.STALE_AFTER; }

    void block() {
        entered.countDown();
        await(release);
    }

    final class Adapter extends DSFXAdapter<String> {
        boolean competingFind;
        int lookups;
        @Override public IDataSet<String> getDataSet() {
            if (competingFind && ++lookups == 2)
                throw new AssertionError("legacy find captured the busy dataset after check4Valid");
            return super.getDataSet();
        }

        void submitPage(Runnable job) {
            submissions++;
            if (mode == Mode.REJECT) throw new RejectedExecutionException();
            ThreadPoolManager.getInstance().fixedExecutor().execute(() -> {
                if (before()) block();
                job.run();
            });
        }
    }

    final class Data extends SQLDataSet<String> {
        int calls, reads, refreshes, sql, opens, closes, removals;
        final Reader reader = new Reader();
        Reader next;
        final class Reader implements ISQLDataReader<String> {
            public void executeQuery(IParameters parameters) { opens++; }
            public boolean isEOF() { return mode == Mode.EOF || renew() && this == reader; }
            public void close() { closes++; }
            public List<String> getNextPage(int size) {
                reads++;
                check(size == 2, "page size " + size);
                if (mode == Mode.ERROR) throw problem;
                return List.of("d", "e");
            }
        }
        Data() {
            dataReader = reader;
            setPageSize(2);
            setCurrentRowNum(1);
        }
        void access() {
            if (owned && Platform.isFxApplicationThread()) violations.incrementAndGet();
        }
        @Override public Class<String> getRowClass() { return String.class; }
        @Override protected List<String> rows() { access(); return PagingSmoke.this.rows; }
        @Override public List<String> getRows() { return rows(); }
        @Override public int getCurrentRowNum() { access(); return super.getCurrentRowNum(); }
        @Override public boolean setCurrentRowNum(int index) { access(); return super.setCurrentRowNum(index); }
        @Override public void refreshCurrentRowFromDB(boolean dependent) { refreshes++; }
        @Override public void executeQuery(boolean all) {
            sql++;
            if (renew()) dataReader = next = new Reader();
        }
        @Override public void executeQuery() { sql++; }
        @Override public void removeDataSetListener(IDataSetListener listener) {
            access();
            removals++;
            super.removeDataSetListener(listener);
        }
        @Override public boolean swappingData() throws DataSetException {
            calls++;
            if (Platform.isFxApplicationThread()) {
                if (mode != Mode.LEGACY) violations.incrementAndGet();
                return super.swappingData();
            }
            owned = true;
            try {
                check(rows.isSuspended() && !Thread.holdsLock(adapter), "worker");
                if (!renew() || next != null) block();
                boolean more = super.swappingData();
                if (more) setCurrentRowNum(4); // exercise restoration even on partial failure
                if (mode == Mode.PARTIAL) throw problem;
                return more;
            } finally {
                owned = false;
            }
        }
        boolean unchangedReader() { return (renew() ? next == dataReader && sql == 1 : reader == dataReader && sql == 0) && opens == 0 && closes == 0; }
    }

    static Object field(Object owner, Class<?> type, String name) throws Exception {
        var f = type.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(owner);
    }

    @SuppressWarnings("unchecked")
    PagingSmoke(Mode mode) throws Exception {
        this.mode = mode;
        rows.addAll(List.of("a", "b", "c"));
        source = new Data();
        table.setReadOnly(true);
        table.setEditable(false);
        adapter.bindTable(source, table, false);
        table.getSelectionModel().clearAndSelect(1);
        adapter.bindControl(label, null, row -> row, 0);
        bar = ((JInvTableViewSkin<?>) table.getSkin()).getVerticalScrollBar();
        bar.setMax(100);
        bar.setVisibleAmount(10);
        bar.setValue(mode == Mode.SCROLL ? 0 : 100);
        var binding = field(adapter, DSFXAdapter.class, "swappingScrollBinding");
        var activate = (ChangeListener<Object>) field(binding, binding.getClass(), "refreshListener");
        activate.changed(table.focusedProperty(), false, true);
        page = (EventHandler<KeyEvent>) field(adapter, DSFXAdapter.class, "keyPressFilter");
    }

    void pageDown() {
        page.handle(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.PAGE_DOWN, false, false, false, false));
    }

    void trigger() {
        form.state.addListener(obs -> waits++);
        label.textProperty().addListener(obs -> writes++);
        rows.addListener((javafx.beans.InvalidationListener) obs -> notifications++);
        table.getProperties().addListener((MapChangeListener<Object,Object>) c -> {
            if (c.getValueRemoved() == adapter) {
                if (owned || rows.isSuspended() || label.getProperties().containsKey(DSFXAdapter.PROPERTY_DATA_SET_ADAPTER))
                    violations.incrementAndGet();
                releases++;
            }
        });
        if (mode != Mode.LEGACY) {
            check(adapter.enableExclusivePaging(form, this::completed), "opt-in");
        }
        if (mode == Mode.SCROLL) bar.setValue(100);
        else pageDown();
        if (mode != Mode.LEGACY) check(violations.get() == 0 && submissions == 1, "legacy FX read " + mode);
    }

    void completed(Throwable error) {
        callbacks++;
        if (!Platform.isFxApplicationThread() || owned || rows.isSuspended()
                || form.getState() != StateEnum.ACTIVE || waits != 2)
            done.completeExceptionally(new AssertionError("early completion"));
        else done.complete(error);
    }

    void mixed() {
        bar.setValue(0);
        bar.setValue(100);
        pageDown();
    }

    void busy() {
        check(table.getItems() != rows && writes == 0 && form.getState() == StateEnum.WAIT, "not detached");
        mixed();
        check(!adapter.executeJInvQuery(new Form(), false, e -> callbacks++), "competing query");
        if (mode == Mode.PAGE) {
            check(owned && rows.isSuspended(), "paging worker not holding rows");
            adapter.competingFind = true;
            try {
                adapter.findRow(row -> true, found -> callbacks++, 0);
            } finally {
                adapter.competingFind = false;
            }
            check(adapter.lookups == 0, "busy find accessed dataset");
            adapter.refreshCurrentRowFromDB(); // refresh opt-in deliberately disabled
            check(source.refreshes == 0 && source.sql == 0, "legacy refresh entered busy dataset: " + source.refreshes);
            check(owned && rows.isSuspended() && table.getItems() != rows && form.getState() == StateEnum.WAIT,
                    "refresh disturbed paging");
        }
        if (mode == Mode.READ_ONLY) table.setReadOnly(false);
        else if (mode == Mode.EDITABLE) table.setEditable(true);
        else if (stale()) table.setItems(replacement);
        else if (terminal()) {
            adapter.close();
            adapter.close();
        }
        check(submissions == 1 && callbacks == 0 && releases == 0 && source.removals == 0, "busy");
    }

    void verify(Throwable error) {
        check(source.unchangedReader(), "reader reopened");
        if (mode == Mode.LEGACY) {
            check(source.calls == 1 && source.reads == 1 && table.getSelectionModel().getSelectedIndex() == 4
                    && source.getCurrentRowNum() == 4, "legacy selectLast");
            adapter.close();
            return;
        }
        if (mode == Mode.READ_ONLY || mode == Mode.EDITABLE)
            check(source.calls == 0 && source.reads == 0, "queued read after " + mode);
        check(violations.get() == 0 && callbacks == 1 && notifications == 0 && submissions == 1, "ownership");
        boolean skipped = before() || mode == Mode.REJECT;
        check(source.calls == (renew() ? 2 : skipped ? 0 : 1) && source.reads == (skipped || mode == Mode.EOF ? 0 : 1), "reads");
        if (mode == Mode.REJECT) check(error instanceof RejectedExecutionException, "reject");
        else if (before()) check(error instanceof CancellationException, "cancel");
        else if (mode == Mode.PARTIAL) check(error == problem, "partial error");
        else if (mode == Mode.ERROR) check(error == problem || error != null && error.getCause() == problem, "reader error " + error);
        else check(error == null, "unexpected " + error);
        check(rows.size() == (skipped || mode == Mode.EOF || mode == Mode.ERROR ? 3 : 5), "row count");
        check(source.getCurrentRowNum() == 1, "cursor");
        if (mode == Mode.READ_ONLY || mode == Mode.EDITABLE) {
            check(releases == 0 && source.removals == 0
                    && table.getProperties().get(DSFXAdapter.PROPERTY_DATA_SET_ADAPTER) == adapter,
                    "lost ownership after " + mode + ", releases=" + releases + ", removals=" + source.removals);
        }
        if (terminal()) {
            check(releases == 1 && source.removals == 1 && table.getItems() != rows && writes == 0, "terminal");
            if (stale()) check(table.getItems() == replacement, "stale");
        } else {
            check(table.getItems() == rows && table.getSelectionModel().getSelectedIndex() == 1
                    && "b".equals(label.getText()), "projection");
            check(adapter.isEnd() == (mode == Mode.EOF), "EOF");
            if (mode == Mode.EOF) {
                mixed();
                check(submissions == 1 && source.calls == 1, "read after EOF");
            }
            adapter.close();
        }
    }

    void newQuery() throws Exception {
        check(done.get(10, TimeUnit.SECONDS) == null, "EOF error");
        CompletableFuture<Throwable> result = new CompletableFuture<>();
        fx(() -> {
            check(adapter.isEnd() && source.calls == 1 && source.reads == 0, "missing EOF");
            check(adapter.executeJInvQuery(form, false, result::complete), "query refused");
        });
        check(result.get(10, TimeUnit.SECONDS) == null, "query error");
        fx(() -> {
            check(source.sql == 1 && source.next != null && callbacks == 1 && waits == 4, "new reader");
            done = new CompletableFuture<>();
            waits = callbacks = submissions = writes = 0;
            if (mode == Mode.NEW_SCROLL) {
                bar.setValue(0);
                bar.setValue(100);
            } else pageDown();
            check(!adapter.isEnd() && submissions == 1, "old EOF blocked " + mode);
        });
    }

    static void run(Mode mode) throws Exception {
        var task = new FutureTask<>(() -> new PagingSmoke(mode));
        Platform.runLater(task);
        var p = task.get(10, TimeUnit.SECONDS);
        try {
            fx(p::trigger);
            if (p.renew()) p.newQuery();
            if (mode != Mode.LEGACY && mode != Mode.REJECT) {
                await(p.entered);
                fx(p::busy);
            }
        } finally {
            p.release.countDown();
        }
        Throwable result = mode == Mode.LEGACY ? null : p.done.get(10, TimeUnit.SECONDS);
        fx(() -> p.verify(result));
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