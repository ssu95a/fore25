package ru.inversion.dataset.fx;

import java.util.*;
import java.util.concurrent.*;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.stage.Stage;
import ru.inversion.dataset.*;
import ru.inversion.dataset.impl.*;
import ru.inversion.fx.app.ThreadPoolManager;
import ru.inversion.fx.form.*;
import ru.inversion.fx.form.controls.*;
import ru.inversion.fx.form.controls.progress.*;
import ru.inversion.fx.form.controls.sortbutton.*;
import static ru.inversion.dataset.fx.ExclusiveQuerySmoke.*;

/** Real manager, SQL builder, order invalidation and predicate lifecycle with an offline reader. */
public final class SortSmoke {
    enum Mode { LEGACY, ASC, DESC, DIRECT, RESET, MULTI, BUTTON, BUTTON_DIRECT, LEGACY_FIND, BUSY_PAGE,
        REJECT, CANCEL_BEFORE, CANCEL_AFTER, CLOSE_BEFORE, CLOSE_AFTER, STALE_BEFORE,
        STALE_AFTER, MODE_BEFORE, MODE_AFTER, FAIL_START, FAIL_CLEAR, FAIL_PARTIAL, REFUSE, BUSY_OPT, BIG }
    final Mode mode;
    final JInvSortButton key = new JInvSortButton();
    List<TableColumn<String, ?>> prior;
    boolean paging() { return mode == Mode.BUSY_PAGE || mode == Mode.BUSY_OPT; }
    boolean seeded() { return paging() || mode == Mode.LEGACY_FIND || mode == Mode.REFUSE || mode == Mode.REJECT || mode == Mode.CANCEL_BEFORE; }
    final Form form = new Form();
    final DataSetObservableList<String> rows = new DataSetObservableList<>();
    final DataSetObservableList<String> replacement = new DataSetObservableList<>();
    final JInvTable<String> table = new JInvTable<>();
    final TableColumn<String,String> name = new TableColumn<>("Name");
    final TableColumn<String,String> id = new TableColumn<>("Id");
    final Label label = new Label("initial");
    final CountDownLatch entered = new CountDownLatch(1);
    final CountDownLatch release = new CountDownLatch(1);
    final BlockingQueue<Optional<Throwable>> results = new LinkedBlockingQueue<>();
    final DataSetException problem = new DataSetException("offline");
    final Adapter adapter = new Adapter();
    final Data data = new Data();
    final OrderByManager<String> manager;
    final List<F7FilterItem> saved = List.of(new F7FilterItem().column("NAME").type(String.class).value("abc"));
    volatile boolean owned;
    int submissions, callbacks, violations, waits, releases, scrolls, writes, legacy, changes;
    boolean before() { return mode.name().endsWith("_BEFORE"); }
    boolean stale() { return mode.name().startsWith("STALE"); }
    boolean terminal() { return stale() || mode.name().startsWith("CLOSE"); }
    boolean failure() { return mode.name().startsWith("FAIL"); }
    boolean legacy() { return mode == Mode.LEGACY || mode == Mode.BUSY_PAGE; }
    void barrier() { entered.countDown(); await(release); }

    final class Adapter extends DSFXAdapter<String> {
        void submitSort(Runnable job) {
            submissions++;
            if (mode == Mode.REJECT) throw new RejectedExecutionException();
            ThreadPoolManager.getInstance().fixedExecutor().execute(() -> {
                if (before()) barrier();
                job.run();
            });
        }
        @Override public void executeQuery() {
            if (failure() && data.queries == 1) super.executeQuery();
            else legacy++;
        }
        @Override void executeLegacyFinder(Stage owner, ProgressCallback<Void, DSFXAdapter<String>> callback) {
            var progress = (IProgressInfo) java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class<?>[]{IProgressInfo.class}, (p,m,a) -> m.getReturnType() == boolean.class ? false : null);
            ThreadPoolManager.getInstance().fixedExecutor().execute(() -> {
                try { callback.call(progress, this); }
                catch (Exception e) { violations++; }
                finally { Platform.runLater(() -> Platform.exitNestedEventLoop(this, null)); }
            });
            Platform.enterNestedEventLoop(this);
        }
    }

    final class Data extends SQLDataSet<String> {
        int orders, queries, competitors, removals;
        String raw;
        final List<String> sql = new ArrayList<>();
        void access() { if (owned && Platform.isFxApplicationThread()) violations++; }
        void seed() throws DataSetException {
            super.setOrderBy(seeded() ? "ID DESC,NAME" : "OLD");
            super.setFilter(saved, false, false);
            needReCreateReader.setValue(false);
        }
        @Override public Class<String> getRowClass() { return String.class; }
        @Override protected List<String> rows() { access(); return SortSmoke.this.rows; }
        @Override public List<String> getRows() { return rows(); }
        @Override public int getCurrentRowNum() { access(); return super.getCurrentRowNum(); }
        @Override public boolean setCurrentRowNum(int index) { access(); return super.setCurrentRowNum(index); }
        @Override public void clear() { super.clear(); rows().clear(); }
        @Override public int getTotalRowCount() { return 2; }
        @Override public boolean findRow(int i, java.util.function.Predicate<String> predicate) {
            owned = true;
            try {
                Platform.runLater(() -> {
                    try { refusedInputs(); } catch (AssertionError e) { violations++; }
                    finally { release.countDown(); }
                });
                await(release);
                return true;
            } finally { owned = false; }
        }
        @Override public void removeDataSetListener(IDataSetListener listener) {
            access();
            removals++;
            super.removeDataSetListener(listener);
        }
        @Override public void setOrderBy(String value) {
            access();
            orders++;
            raw = value;
            if (Platform.isFxApplicationThread() && mode != Mode.LEGACY) violations++;
            super.setOrderBy(value);
        }
        @Override protected SelectBuilder getSelectBuilder() {
            return new SQLSelectBuilder("select ID, NAME from OFFLINE_ROWS");
        }
        @Override public void executeQuery(boolean all) throws DataSetException {
            queries++;
            check(!Platform.isFxApplicationThread() && !all && !Thread.holdsLock(adapter)
                    && rows.isSuspended(), "worker contract");
            if (queries == 1) check(needReCreateReader.getValue(), "reader not invalidated");
            owned = true;
            try {
                String statement = prepareCompletedSql(ISQLDataSet.PrepareSQLModeEnum.SHOW);
                sql.add(statement);
                dataReader = new ISQLDataReader<>() {
                    public void executeQuery(IParameters p) throws DataSetException {
                        if (queries == 1 && mode == Mode.FAIL_START) throw problem;
                    }
                    public boolean isEOF() { return false; }
                    public void close() {}
                    public List<String> getNextPage(int size) {
                        if (queries == 1 && mode == Mode.FAIL_PARTIAL) rows.add("partial");
                        if (queries == 1 && failure()) throw new IllegalStateException("page");
                        return List.of("sorted", "next");
                    }
                };
                needReCreateReader.setValue(false);
                if (queries == 1) barrier();
                super.executeQuery(false);
            } finally { owned = false; }
        }
        @Override public void refreshCurrentRowFromDB(boolean dependent) { competitors++; }
        @Override public boolean swappingData() {
            if (paging()) {
                owned = true;
                try { barrier(); } finally { owned = false; }
            } else competitors++;
            return false;
        }
    }

    SortSmoke(Mode mode) throws Exception {
        this.mode = mode;
        rows.addAll(List.of("a", "b"));
        data.seed();
        data.setCurrentRowNum(1);
        table.setReadOnly(true);
        table.setEditable(false);
        if (mode == Mode.LEGACY_FIND) new Scene(table);
        name.getProperties().put(JInvTableColumn.COLUMN_ORDERBY, "NAME");
        id.getProperties().put(JInvTableColumn.COLUMN_ORDERBY, "ID");
        id.setSortType(TableColumn.SortType.DESCENDING);
        if (mode == Mode.DESC) name.setSortType(TableColumn.SortType.DESCENDING);
        table.getColumns().add(name);
        table.getColumns().add(id);
        adapter.bindTable(data, table, false);
        table.getSelectionModel().clearAndSelect(1);
        adapter.bindControl(label, null, row -> row, 0);
        manager = adapter.getOrderByManager();
        // The offline fixture has no BaseApp icon service. Keep the real mode listener and graphics.
        for (String field : List.of("arrowUp", "arrowDown")) {
            var icon = JInvSortButton.class.getDeclaredField(field);
            icon.setAccessible(true);
            icon.set(key, new Label(field));
        }
        key.setOrderBy("NAME");
        if (seeded() || mode == Mode.BUTTON_DIRECT) {
            table.setOnSort(event -> event.consume());
            if (seeded()) table.getSortOrder().add(id);
            key.setSortMode(JInvSortButton.SortStateEnum.ASC);
            manager.buttonHandle(key, true);
            prior = List.copyOf(table.getSortOrder());
            table.setOnSort(manager);
        }
        if (!legacy()) check(adapter.enableExclusiveSort(form, this::completed), "opt-in");
        check(adapter.enableExclusivePaging(form, this::completed), "page");
        table.getProperties().put(JInvTable.PROPERTY_FILTER, saved);
        if (mode == Mode.BIG) table.setBigTableMode(true);
        table.addEventFilter(ScrollToEvent.scrollToColumn(), e -> scrolls++);
        form.state.addListener((o,a,b) -> waits++);
        label.textProperty().addListener(obs -> writes++);
        rows.addListener((javafx.beans.InvalidationListener) obs -> changes++);
        table.getProperties().addListener((javafx.collections.MapChangeListener<Object,Object>) c -> {
            if (c.getValueRemoved() == adapter) {
                if (owned || rows.isSuspended() || data.removals != 1) violations++;
                releases++;
            }
        });
    }

    void completed(Throwable error) {
        if (owned || rows.isSuspended() || !Platform.isFxApplicationThread() || form.getState() != StateEnum.ACTIVE)
            violations++;
        callbacks++;
        results.add(Optional.ofNullable(error));
    }

    @SuppressWarnings("unchecked")
    void page() {
        try {
            var key = (javafx.event.EventHandler<KeyEvent>) PagingSmoke.field(adapter, DSFXAdapter.class, "keyPressFilter");
            var bar = ((ru.inversion.fx.form.controls.skin.JInvTableViewSkin<?>) table.getSkin()).getVerticalScrollBar();
            bar.setValue(bar.getMax());
            key.handle(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.PAGE_DOWN, false, false, false, false));
        } catch (Exception e) { throw new AssertionError(e); }
    }

    void unchanged(String phase) {
        check(data.orders == 0 && data.queries == 0 && data.sql.isEmpty() && submissions == 0 && legacy == 0
                && table.getSortOrder().equals(prior) && id.getSortType() == TableColumn.SortType.DESCENDING
                && key.getSortMode() == JInvSortButton.SortStateEnum.ASC, phase + " " + mode);
    }

    void refusedInputs() {
        key.setSortMode(JInvSortButton.SortStateEnum.DESC);
        manager.buttonHandle(key, true);
        unchanged("button");
        id.setSortType(TableColumn.SortType.ASCENDING);
        unchanged("direction");
        table.getSortOrder().setAll(List.of(name));
        unchanged("keys");
    }

    void trigger() {
        if (mode == Mode.REFUSE) {
            table.setEditable(true);
            refusedInputs();
            table.setEditable(false);
            unchanged("after refusal");
            check(waits == 0 && callbacks == 0, "started");
            return;
        }
        if (paging()) { page(); return; }
        if (mode == Mode.LEGACY_FIND) {
            adapter.findRow(row -> true, ignored -> {}, 0);
            unchanged("after find");
            check(data.orders == 0 && legacy == 0 && submissions == 0 && violations == 0, "legacy find bypass");
            return;
        }
        if (mode == Mode.REJECT) {
            table.getSortOrder().setAll(List.of(name));
        } else if (mode == Mode.CANCEL_BEFORE || mode == Mode.BUTTON_DIRECT) {
            key.setSortMode(JInvSortButton.SortStateEnum.DESC);
            manager.buttonHandle(key, true);
        } else if (mode == Mode.BUTTON) {
            key.setOrderBy("NAME,ID");
            key.setSortMode(JInvSortButton.SortStateEnum.DESC);
            manager.buttonHandle(key, true);
        } else if (mode == Mode.RESET) manager.sort();
        else if (mode == Mode.MULTI) table.getSortOrder().addAll(List.of(id, name));
        else if (mode == Mode.DIRECT) {
            table.setOnSort(event -> event.consume());
            table.getSortOrder().add(name);
            table.setOnSort(manager);
            manager.sort();
        } else table.getSortOrder().add(name);
        if (mode == Mode.LEGACY) check(data.orders == 1 && legacy == 1, "legacy");
        else if (mode == Mode.BIG) check(data.orders == 0 && legacy == 0 && submissions == 0, "big");
        else check(legacy == 0 && violations == 0 && submissions == 1, "synchronous sort " + mode);
    }

    void busy() {
        manager.sort();
        if (paging()) {
            refusedInputs();
            check(data.orders == 0 && legacy == 0 && violations == 0, "legacy sort entered paging");
            return;
        }
        if (mode == Mode.ASC) name.setSortType(TableColumn.SortType.DESCENDING);
        if (mode == Mode.BUTTON_DIRECT) {
            key.setSortMode(JInvSortButton.SortStateEnum.ASC);
            manager.buttonHandle(key, true);
        }
        adapter.findRow(row -> true, value -> violations++, 0);
        check(!adapter.executeJInvQuery(new Form(), false, e -> violations++), "competing query");
        adapter.refreshCurrentRowFromDB();
        page();
        if (mode.name().startsWith("CANCEL")) adapter.cancelExclusiveSort();
        if (mode.name().startsWith("MODE")) table.setEditable(true);
        if (stale()) table.setItems(replacement);
        else if (terminal()) { adapter.close(); adapter.close(); }
        check(table.getItems() != rows && writes == 0 && rows.isSuspended() && data.competitors == 0
                && callbacks == 0 && releases == 0 && submissions == 1 && form.getState() == StateEnum.WAIT, "busy");
    }

    String expected() {
        return switch (mode) {
            case DESC -> "NAME DESC ";
            case MULTI -> "ID DESC ,NAME";
            case RESET -> null;
            case BUTTON_DIRECT -> "NAME DESC";
            case BUTTON -> "NAME DESC,ID DESC";
            default -> "NAME";
        };
    }

    void verify(Throwable error) {
        check(callbacks == 1 && waits == 2 && changes == 0 && violations == 0 && data.competitors == 0, "cleanup");
        if (paging()) { unchanged("after paging"); adapter.close(); return; }
        boolean skipped = before() || mode == Mode.REJECT;
        check(data.orders == (skipped ? 0 : 1) && data.queries == (skipped ? 0 : 1), "calls");
        if (!skipped) check(Objects.equals(data.raw, expected()), "ORDER BY " + data.raw);
        if (mode == Mode.REJECT) check(error instanceof RejectedExecutionException, "reject");
        else if (failure()) check(error != null, "failure");
        else if (before() || mode.name().endsWith("_AFTER")) check(error instanceof CancellationException, "cancel " + error);
        else check(error == null, "error " + error);
        if (terminal()) {
            check(releases == 1 && writes == 0 && scrolls == 0 && table.getItems() != rows, "terminal");
            if (stale()) check(table.getItems() == replacement, "stale");
        } else if (failure()) {
            check(table.getItems() != rows && table.getItems().isEmpty() && scrolls == 0
                    && table.getSelectionModel().isEmpty() && adapter.emptyProperty().get(), "invalid");
            page();
            check(data.competitors == 0 && waits == 2, "invalid reader");
            new JInvFXFormController<>().onRefreshData(adapter);
            return;
        } else {
            check(table.getItems() == rows && table.getSelectionModel().getSelectedIndex() == (skipped ? 1 : 0)
                    && label.getText().equals(skipped ? "b" : "sorted") && releases == 0, "projection");
            if (seeded()) {
                check(data.sql.isEmpty() && rows.equals(List.of("a", "b"))
                        && table.getSortOrder().equals(prior) && id.getSortType() == TableColumn.SortType.DESCENDING
                        && key.getSortMode() == JInvSortButton.SortStateEnum.ASC, "lost previous order " + mode);
            }
            if (mode == Mode.ASC || mode == Mode.BUTTON_DIRECT) {
                check(rows.equals(List.of("sorted", "next")) && data.sql.size() == 1, "worker result");
                if (mode == Mode.ASC) check(name.getSortType() == TableColumn.SortType.ASCENDING
                        && !data.sql.getFirst().toUpperCase().contains("NAME DESC"), "ASC indicator changed");
                else check(key.getSortMode() == JInvSortButton.SortStateEnum.DESC
                        && table.getSortOrder().getFirst().getSortType() == TableColumn.SortType.DESCENDING,
                        "button direction changed");
            }
            if (error != null) check(scrolls == 0, "late scroll");
            else {
                check(table.getSortOrder().size() == (mode == Mode.RESET ? 0 : mode == Mode.MULTI ? 2 : 1)
                        && (mode != Mode.MULTI || table.getSortOrder().equals(List.of(id, name))),
                        "sort keys lost " + mode + " " + table.getSortOrder());
                check(scrolls == (mode == Mode.RESET ? 0 : 1), "scrolls " + scrolls);
                String sql = data.sql.getFirst().toUpperCase();
                check(mode == Mode.RESET ? !sql.contains("ORDER BY") :
                        sql.replace(" ", "").contains("ORDERBY" + expected().replace(" ", "")), "SQL " + sql);
            }
        }
        adapter.close();
    }

    void recovered(Throwable error) {
        check(error == null && callbacks == 2 && data.queries == 2 && waits == 4 && violations == 0, "recovery " + error);
        check(data.sql.size() == 2 && data.sql.getFirst().equals(data.sql.getLast())
                && data.sql.getLast().contains("abc") && data.sql.getLast().toUpperCase().contains("ORDER BY NAME"),
                "recovery SQL " + data.sql);
        check(table.getSortOrder().equals(List.of(name)) && table.getProperties().get(JInvTable.PROPERTY_FILTER) == saved && table.getItems() == rows
                && table.getSelectionModel().getSelectedIndex() == 0 && label.getText().equals("sorted"), "recovery UI");
        adapter.close();
    }

    static void run(Mode mode) throws Exception {
        var task = new FutureTask<>(() -> new SortSmoke(mode));
        Platform.runLater(task);
        var f = task.get(10, TimeUnit.SECONDS);
        try {
            fx(f::trigger);
            if (mode == Mode.REFUSE || mode == Mode.LEGACY || mode == Mode.LEGACY_FIND || mode == Mode.BIG) {
                fx(f.adapter::close);
                return;
            }
            if (mode != Mode.REJECT) { await(f.entered); fx(f::busy); }
        } finally { f.release.countDown(); }
        var result = f.results.poll(10, TimeUnit.SECONDS).orElse(null);
        fx(() -> f.verify(result));
        if (f.failure()) {
            var second = f.results.poll(10, TimeUnit.SECONDS).orElse(null);
            fx(() -> f.recovered(second));
        }
    }

    public static void main(String[] args) throws Exception {
        Platform.startup(() -> {});
        try {
            int failures = 0;
            for (Mode mode : Mode.values()) {
                try { run(mode); System.out.println("PASS " + mode); }
                catch (Exception | AssertionError error) { failures++; error.printStackTrace(); }
            }
            check(failures == 0, "failed cases " + failures);
        } finally {
            ThreadPoolManager.getInstance().shutdown();
            Platform.exit();
        }
    }
}
