package ru.inversion.dataset.fx;

import java.util.List;
import java.util.concurrent.*;
import javafx.application.Platform;
import javafx.scene.control.Label;
import ru.inversion.dataset.*;
import ru.inversion.fx.app.ThreadPoolManager;
import ru.inversion.fx.form.*;
import ru.inversion.fx.form.controls.JInvTable;
import static ru.inversion.dataset.fx.ExclusiveQuerySmoke.*;
import static ru.inversion.fx.form.AbstractBaseController.FormReturnEnum.RET_OK;

public final class F7Smoke {
    enum Mode { RECOVER_INTERNAL, RECOVER_PUBLIC, RECOVER_REJECT, RECOVER_CLOSE, RECOVER_STALE, RECOVER_MODE, RECOVER_CLOSE_READING, RECOVER_STALE_READING, LEGACY, LEGACY_BUSY, CANCEL_MUTATED, APPLY, RESET, LIST, CANCEL_WAIT, REJECT, FILTER_ERROR, QUERY_ERROR, QUERY_UNCHANGED, QUERY_CLEAR, QUERY_PARTIAL,
        CANCEL_BEFORE, CANCEL_AFTER, CLOSE_BEFORE, CLOSE_AFTER, MODE_BEFORE, MODE_AFTER,
        STALE_BEFORE, STALE_AFTER, BIG, CUSTOM, LEGACY_FIND }
    final Mode mode;
    boolean reading() { return mode.name().endsWith("_READING"); }
    boolean recovery() { return mode.name().startsWith("RECOVER_"); }
    final CountDownLatch queued = new CountDownLatch(1);
    final CountDownLatch allow = new CountDownLatch(1);
    final BlockingQueue<Throwable> outcomes = new LinkedBlockingQueue<>();
    final Throwable success = new Throwable("success");
    int recoveryJobs;
    final List<String> mutableValues = new java.util.ArrayList<>(List.of("abc","def"));
    final Form form = new Form();
    final DataSetObservableList<String> rows = new DataSetObservableList<>();
    final DataSetObservableList<String> replacement = new DataSetObservableList<>();
    final JInvTable<String> table = new JInvTable<>();
    final Label label = new Label("initial");
    final Adapter adapter = new Adapter();
    final Data data = new Data();
    final CountDownLatch entered = new CountDownLatch(1);
    final CountDownLatch release = new CountDownLatch(1);
    final CompletableFuture<Throwable> done = new CompletableFuture<>();
    final DataSetException problem = new DataSetException("offline");
    final Controller controller = new Controller();
    final Dialog dialog;
    int submissions, callbacks, ok, writes, releases, waits, violations, changes;
    volatile boolean owned;

    boolean before() { return mode == Mode.CANCEL_WAIT || mode.name().endsWith("_BEFORE"); }
    boolean terminal() { return mode.name().startsWith("CLOSE") || stale(); }
    boolean stale() { return mode.name().startsWith("STALE"); }
    boolean brokenReader() { return mode.name().startsWith("QUERY_"); }
    boolean hasOldFilter() { return cancel() || brokenReader(); }
    final CompletableFuture<Throwable> failedRetry = new CompletableFuture<>();
    final CompletableFuture<Throwable> fresh = new CompletableFuture<>();
    final CompletableFuture<Throwable> paged = new CompletableFuture<>();
    boolean cancel() { return mode.name().startsWith("CANCEL"); }
    boolean refused() { return mode == Mode.BIG || mode == Mode.CUSTOM || mode == Mode.LEGACY_FIND; }

    final class Controller extends F7DialogFormController {
        @Override public ru.inversion.tc.TaskContext getTaskContext() { return null; }
        @Override public DSFXAdapter<?> getDataObject() { return adapter; }
        @Override public void close(FormReturnEnum code) {
            check(code == RET_OK && dialog.apply(), "RET_OK");
            ok++;
            adapter.afterF7(code, true);
        }
    }

    final class Dialog extends F7FilterDialog {
        final F7FilterItem item = new F7FilterItem().column("NAME").type(String.class);
        Dialog() {
            super(controller);
            if (mode == Mode.RESET) return;
            var input = new javafx.scene.control.TextField();
            item.setControl(input);
            input.setText("abc");
            ru.inversion.fx.form.valid.ValidMan.setControlValueChanged(input, true);
            getMapGroupItems().values().iterator().next().add(item);
            getControls().put("NAME", input);
        }
        boolean apply() { return onOk(); }
        void cancelDialog() { cancelPendingFilter(); }
    }

    void barrier() { entered.countDown(); await(release); }

    final class Adapter extends DSFXAdapter<String> {
        @Override void executeLegacyFinder(javafx.stage.Stage owner,
                ru.inversion.fx.form.controls.progress.ProgressCallback<Void, DSFXAdapter<String>> callback) {
            var progress = (ru.inversion.fx.form.controls.progress.IProgressInfo) java.lang.reflect.Proxy.newProxyInstance(
                    getClass().getClassLoader(), new Class<?>[]{ru.inversion.fx.form.controls.progress.IProgressInfo.class},
                    (proxy, method, args) -> method.getReturnType() == boolean.class ? false : null);
            ThreadPoolManager.getInstance().fixedExecutor().execute(() -> {
                try { callback.call(progress, this); }
                catch (Throwable ex) { violations++; }
                finally { Platform.runLater(() -> Platform.exitNestedEventLoop(this, null)); }
            });
            Platform.enterNestedEventLoop(this);
        }
        void submitFilter(Runnable job) {
            submissions++;
            if (mode == Mode.REJECT) throw new RejectedExecutionException();
            ThreadPoolManager.getInstance().fixedExecutor().execute(() -> {
                if (before() || mode == Mode.LIST) barrier();
                job.run();
            });
        }
        @Override public void executeQuery() {
            if (recovery()) super.executeQuery();
            else data.legacyQueries++;
        }
        void submitRecovery(Runnable job) {
            recoveryJobs++;
            if (recoveryJobs == 1 && mode == Mode.RECOVER_REJECT) throw new RejectedExecutionException();
            ThreadPoolManager.getInstance().fixedExecutor().execute(() -> {
                if (recoveryJobs == 1 && (mode == Mode.RECOVER_CLOSE || mode == Mode.RECOVER_STALE
                        || mode == Mode.RECOVER_MODE)) {
                    queued.countDown();
                    await(allow);
                }
                job.run();
            });
        }
    }

    final class Data extends SQLDataSet<String> {
        int filters, clears, queries, legacyQueries, competitors, removals;
        String activeFilter = "old";
        final List<String> sqlFilters = new java.util.ArrayList<>();
        // Run the real SQLDataSet startup/rollback logic with an offline reader.
        void readerQuery() throws DataSetException {
            dataReader = new ISQLDataReader<>() {
                public void executeQuery(IParameters parameters) throws DataSetException {
                    var predicates = predicates().values();
                    String sql = predicates.size() == 1 ? predicates.iterator().next().getFilterStr() : "UNFILTERED";
                    sqlFilters.add(sql);
                    if (reading() && queries == 2 && rows.isSuspended()) {
                        queued.countDown();
                        await(allow);
                    }
                    if (queries == 1 || mode == Mode.RECOVER_PUBLIC && queries == 2 && rows.isSuspended()) throw problem;
                }
                public List<String> getNextPage(int size) { return List.of("row:" + sqlFilters.getLast()); }
                public boolean isEOF() { return false; }
                public void close() {}
            };
            needReCreateReader.setValue(false);
            super.executeQuery(false);
        }
        boolean snapshot;
        void access() { if (owned && Platform.isFxApplicationThread()) violations++; }
        @Override public int getTotalRowCount() { return 2; }
        @Override public boolean findRow(int index, java.util.function.Predicate<String> predicate) {
            owned = true;
            try {
                Platform.runLater(() -> {
                    try {
                        if (dialog.apply() || submissions != 0 || filters != 0) violations++;
                        entered.countDown();
                    } finally { release.countDown(); }
                });
                await(release);
                return true;
            } finally { owned = false; }
        }
        @Override public Class<String> getRowClass() { return String.class; }
        @Override protected List<String> rows() { access(); return F7Smoke.this.rows; }
        @Override public List<String> getRows() { return rows(); }
        // AbstractDataSetBase.clear writes its private list; this fixture supplies rows() instead.
        @Override public void clear() {
            super.clear();
            rows().clear();
        }
        @Override public int getCurrentRowNum() { access(); return super.getCurrentRowNum(); }
        @Override public boolean setCurrentRowNum(int index) { access(); return super.setCurrentRowNum(index); }
        @Override public void removeDataSetListener(IDataSetListener listener) {
            access();
            removals++;
            super.removeDataSetListener(listener);
        }
        @Override public int setFilter(List<? extends IFilterItem> values, boolean execute, boolean refresh)
                throws DataSetException {
            filters++;
            if (execute || refresh) violations++;
            if (Platform.isFxApplicationThread()) return 1;
            owned = true;
            check(rows.isSuspended() && !Thread.holdsLock(adapter), "filter ownership");
            if (recovery()) {
                int id = super.setFilter(values, execute, refresh);
                check(predicates().get(id).isPre(), "missing pending predicate");
                return id;
            }
            if (mode == Mode.FILTER_ERROR) { owned = false; throw problem; }
            snapshot = values.isEmpty() || values.size() == 1 && !(values.get(0) instanceof F7FilterItem)
                    && "NAME".equals(values.get(0).getColumn()) && "abc".equals(values.get(0).getValue())
                    && values.get(0).getValueType() == IFilterItem.ValueTypeEnum.VALUE;
            if (mode == Mode.LIST) snapshot = List.of("abc", "def").equals(values.get(0).getValue())
                    && values.get(0).getValueType() == IFilterItem.ValueTypeEnum.LIST;
            activeFilter = values.isEmpty() ? null : String.valueOf(values.get(0).getValue());
            if (mode == Mode.CANCEL_MUTATED) barrier();
            return values.isEmpty() ? 0 : 1;
        }
        @Override public void clearFilter(boolean execute) {
            if (execute || Platform.isFxApplicationThread()) violations++;
            clears++;
        }
        @Override public void executeQuery(boolean all) throws DataSetException {
            queries++;
            try {
                if (recovery()) {
                    if (queries == 1) barrier();
                    if (!rows.isSuspended()) violations++;
                    readerQuery();
                    return;
                }
                check(!all && !Platform.isFxApplicationThread() && rows.isSuspended(), "query contract");
                if (queries == 2 && mode == Mode.QUERY_PARTIAL) throw problem;
                if (queries >= 2 && brokenReader()) {
                    rows.clear();
                    rows.addAll(List.of("fresh:" + activeFilter, "current"));
                    setCurrentRowNum(1);
                    return;
                }
                check(owned, "filter ownership");
                if (mode != Mode.CANCEL_MUTATED) barrier();
                if (mode == Mode.QUERY_UNCHANGED) throw problem;
                rows.clear();
                if (mode == Mode.QUERY_CLEAR) throw problem;
                if (mode == Mode.QUERY_PARTIAL) {
                    rows.add("partial");
                    throw problem;
                }
                rows.addAll(List.of("new:" + activeFilter, "result"));
                setCurrentRowNum(1);
                if (mode == Mode.QUERY_ERROR) throw problem;
            } finally { owned = false; }
        }
        @Override public void executeQuery() { competitors++; }
        @Override public void refreshCurrentRowFromDB(boolean dependent) { competitors++; }
        @Override public boolean swappingData() {
            if (mode != Mode.LEGACY_BUSY) { competitors++; return false; }
            owned = true;
            try { barrier(); return false; }
            finally { owned = false; }
        }
    }

    F7Smoke(Mode mode) throws Exception {
        this.mode = mode;
        rows.addAll(List.of("a", "b"));
        data.setCurrentRowNum(0);
        table.setReadOnly(true);
        table.setEditable(false);
        adapter.bindTable(data, table, false);
        table.getSelectionModel().clearAndSelect(0);
        adapter.bindControl(label, null, row -> row, 0);
        if (mode != Mode.LEGACY && mode != Mode.LEGACY_BUSY) check(adapter.enableExclusiveF7(form, this::completed), "opt-in");
        if (mode == Mode.LEGACY_FIND) new javafx.scene.Scene(table);
        dialog = new Dialog();
        if (hasOldFilter()) table.getProperties().put(JInvTable.PROPERTY_FILTER,
                List.of(new F7FilterItem().column("NAME").value("old")));
        if (mode == Mode.LIST) adapter.setFilterModifier(new DSFXAdapter.IFilterModifier() {
            @Override public List<? extends IFilterItem> modifyAfter(List<F7FilterItem> values) {
                if (!Platform.isFxApplicationThread()) violations++;
                values.get(0).setValue(mutableValues);
                values.get(0).setValueType(IFilterItem.ValueTypeEnum.LIST);
                return values;
            }
        });
        if (mode == Mode.BIG) table.setBigTableMode(true);
        if (mode == Mode.CUSTOM) {
            var custom = new JInvFXFormController<String>() {
                @Override public void onRefreshData(DSFXAdapter<?> adapter) { violations++; }
            };
            table.getProperties().put(JInvFXFormController.PROPERTY_CONTROLLER,
                    new javafx.beans.property.SimpleObjectProperty<>(custom));
        }
    }

    void completed(Throwable error) {
        callbacks++;
        if (owned || rows.isSuspended() || !Platform.isFxApplicationThread() || form.getState() != StateEnum.ACTIVE)
            violations++;
        if (recovery() && callbacks > 1) outcomes.add(error == null ? success : error);
        done.complete(error);
    }

    void start() {
        if (mode == Mode.LEGACY_FIND) adapter.findRow(row -> true, ignored -> {}, 0);
        if (mode == Mode.LEGACY_FIND) {
            check(entered.getCount() == 0 && violations == 0, "legacy find bypass");
            adapter.close();
            return;
        }
        if (!refused() && mode != Mode.LEGACY)
            check(adapter.enableExclusivePaging(form, e -> { if (!paged.complete(e)) violations++; }), "page opt-in");
        form.state.addListener((o, a, b) -> waits++);
        label.textProperty().addListener(obs -> writes++);
        rows.addListener((javafx.beans.InvalidationListener) obs -> changes++);
        table.getProperties().addListener((javafx.collections.MapChangeListener<Object,Object>) c -> {
            if (c.getValueRemoved() == adapter) {
                if (owned || rows.isSuspended() || data.removals != 1) violations++;
                releases++;
            }
        });
        if (mode == Mode.CANCEL_WAIT) form.state.addListener((o, a, b) -> {
            if (b == StateEnum.WAIT) dialog.cancelDialog();
        });
        boolean result = dialog.apply();
        if (mode == Mode.LEGACY) {
            check(result && data.filters == 1, "legacy filter");
            adapter.afterF7(RET_OK, false);
            check(data.legacyQueries == 1, "legacy query");
            adapter.close();
        } else if (refused()) {
            check(!result && !dialog.isDisabled() && submissions == 0 && callbacks == 0
                    && data.filters == 0 && data.queries == 0 && waits == 0 && violations == 0, "refusal " + mode);
            adapter.close();
        } else check(!result && submissions == 1, "F7 applied on FX before admission " + mode);
    }

    @SuppressWarnings("unchecked")
    void pageDown() {
        try {
            var key = (javafx.event.EventHandler<javafx.scene.input.KeyEvent>)
                    PagingSmoke.field(adapter, DSFXAdapter.class, "keyPressFilter");
            var bar = ((ru.inversion.fx.form.controls.skin.JInvTableViewSkin<?>) table.getSkin()).getVerticalScrollBar();
            bar.setValue(bar.getMax());
            key.handle(new javafx.scene.input.KeyEvent(javafx.scene.input.KeyEvent.KEY_PRESSED, "", "",
                    javafx.scene.input.KeyCode.PAGE_DOWN, false, false, false, false));
        } catch (Exception ex) { throw new AssertionError(ex); }
    }

    void busy() {
        check(dialog.isDisabled() && rows.isSuspended() && table.getItems() != rows && writes == 0
                && form.getState() == StateEnum.WAIT && !dialog.apply(), "not detached");
        adapter.findRow(row -> true, value -> violations++, 0);
        check(!adapter.executeJInvQuery(new Form(), false, e -> violations++), "concurrent query");
        adapter.refreshCurrentRowFromDB();
        pageDown();
        if (mode == Mode.LIST) mutableValues.clear();
        else if (cancel()) dialog.cancelDialog();
        else if (stale()) table.setItems(replacement);
        else if (terminal()) { adapter.close(); adapter.close(); }
        else if (mode == Mode.MODE_BEFORE) table.setReadOnly(false);
        else if (mode == Mode.MODE_AFTER) table.setEditable(true);
        check(!adapter.executeJInvQuery(new Form(), false, e -> violations++), "early admission");
        check(submissions == 1 && callbacks == 0 && releases == 0 && data.removals == 0
                && data.competitors == 0 && table.getProperties().containsKey(JInvTable.PROPERTY_FILTER) == hasOldFilter(), "busy");
    }

    void verify(Throwable error) {
        boolean success = mode == Mode.APPLY || mode == Mode.RESET || mode == Mode.LIST;
        boolean read = !before() && mode != Mode.REJECT && mode != Mode.FILTER_ERROR;
        if (brokenReader()) {
            check(error == problem && callbacks == 1 && waits == 2 && ok == 0 && !rows.isSuspended()
                    && violations == 0 && data.filters == 1 && data.queries == 1 && data.legacyQueries == 0
                    && "abc".equals(data.activeFilter), "query error delivery");
            check(!table.getProperties().containsKey(JInvTable.PROPERTY_FILTER)
                    && table.getItems() != rows && table.getItems().isEmpty() && table.getSelectionModel().isEmpty()
                    && (label.getText() == null || label.getText().isEmpty()) && adapter.emptyProperty().get(),
                    "untrusted result published " + mode);
            check(releases == 0 && data.removals == 0 && table.getProperties().get(
                    DSFXAdapter.PROPERTY_DATA_SET_ADAPTER) == adapter, "lost recovery owner " + mode);
            pageDown();
            adapter.findRow(row -> true, value -> violations++, 0);
            adapter.refreshCurrentRowFromDB();
            check(!paged.isDone() && data.competitors == 0 && data.queries == 1 && waits == 2
                    && form.getState() == StateEnum.ACTIVE, "invalid reader admitted");
            if (mode == Mode.QUERY_PARTIAL)
                check(adapter.executeJInvQuery(form, false, failedRetry::complete), "retry refused");
            else check(adapter.executeJInvQuery(form, false, fresh::complete), "fresh query refused");
            return;
        }
        if (hasOldFilter()) {
            String expected = before() ? "old" : "abc";
            var saved = (List<?>) table.getProperties().get(JInvTable.PROPERTY_FILTER);
            Object value = ((IFilterItem) saved.get(0)).getValue();
            check(expected.equals(data.activeFilter) && expected.equals(value)
                    && rows.equals(before() ? List.of("a", "b") : List.of("new:abc", "result"))
                    && data.queries == (before() ? 0 : 1) && ok == 0,
                    mode + " filter=" + data.activeFilter + " rows=" + rows + " property=" + value + " queries=" + data.queries);
        }
        check(callbacks == 1 && waits == 2 && changes == 0 && violations == 0
                && data.competitors == 0 && data.legacyQueries == 0 && !rows.isSuspended(), "cleanup " + mode);
        check(data.filters == (before() || mode == Mode.REJECT ? 0 : 1)
                && data.clears == (mode == Mode.RESET ? 1 : 0) && data.queries == (read ? 1 : 0), "counts");
        check(!read || data.snapshot, "filter snapshot");
        check(ok == (success ? 1 : 0) && table.getProperties().containsKey(JInvTable.PROPERTY_FILTER) == (success || hasOldFilter() || mode == Mode.MODE_AFTER),
                "success publication " + mode);
        if (success) check(error == null, "unexpected " + error);
        else if (mode == Mode.REJECT) check(error instanceof RejectedExecutionException, "reject");
        else if (mode == Mode.FILTER_ERROR || mode == Mode.QUERY_ERROR) check(error == problem, "error");
        else check(error instanceof CancellationException, "cancel " + mode + " " + error);
        if (terminal()) {
            check(releases == 1 && data.removals == 1 && table.getItems() != rows && writes == 0, "terminal");
            if (stale()) check(table.getItems() == replacement, "replacement");
        } else {
            int cursor = read ? 1 : 0;
            check(table.getItems() == rows && table.getSelectionModel().getSelectedIndex() == cursor
                    && data.getCurrentRowNum() == cursor && rows.get(cursor).equals(label.getText())
                    && releases == 0 && writes == 1, "projection " + mode);
            if (cancel()) check(adapter.enableExclusiveRefresh(form, e -> violations++), "admission not restored");
            adapter.close();
        }
    }

    void refresh() {
        controller.onRefreshData(adapter);
        check(form.getState() == StateEnum.WAIT || !outcomes.isEmpty(), "public refresh bypassed ownership");
    }

    void checkInvalid() {
        check(data.predicates().isEmpty() && table.getItems().isEmpty() && table.getItems() != rows
                && !table.getProperties().containsKey(JInvTable.PROPERTY_FILTER)
                && form.getState() == StateEnum.ACTIVE && !rows.isSuspended(), "failed startup retained result");
        pageDown();
        check(!paged.isDone() && data.competitors == 0, "reader exposed");
    }

    void recover(Throwable first) throws Exception {
        fx(() -> {
            check(first != null && data.queries == 1 && callbacks == 1 && data.sqlFilters.size() == 1
                    && data.sqlFilters.getFirst().contains("abc"), "startup " + data.sqlFilters + " " + first);
            checkInvalid();
            if (mode == Mode.RECOVER_INTERNAL) {
                check(adapter.executeJInvQuery(form, false, e -> outcomes.add(e == null ? success : e)), "internal");
            } else refresh();
        });
        if (reading() || mode == Mode.RECOVER_STALE || mode == Mode.RECOVER_CLOSE || mode == Mode.RECOVER_MODE) {
            try {
                await(queued);
                fx(() -> {
                    if (mode == Mode.RECOVER_STALE || mode == Mode.RECOVER_STALE_READING) table.setItems(replacement);
                    if (mode == Mode.RECOVER_CLOSE || mode == Mode.RECOVER_CLOSE_READING) adapter.close();
                    check(releases == 0 && callbacks == 1 && data.removals == 0, "early cleanup");
                    if (mode == Mode.RECOVER_MODE) table.setReadOnly(false);
                });
            } finally { allow.countDown(); }
        }
        Throwable result = outcomes.poll(10, TimeUnit.SECONDS);
        if (reading() || mode == Mode.RECOVER_CLOSE || mode == Mode.RECOVER_STALE) {
            check(result instanceof CancellationException, "terminal error");
            fx(() -> check(data.queries == (reading() ? 2 : 1) && data.filters == data.queries
                    && releases == 1 && data.removals == 1 && callbacks == 2 && !rows.isSuspended()
                    && table.getItems() != rows && !table.getProperties().containsKey(JInvTable.PROPERTY_FILTER)
                    && (!mode.name().contains("STALE") || table.getItems() == replacement), "terminal recovery"));
            return;
        }
        if (mode != Mode.RECOVER_INTERNAL) {
            check(result != null && result != success, "expected recovery failure " + result);
            if (mode == Mode.RECOVER_REJECT) check(result instanceof RejectedExecutionException, "reject");
            if (mode == Mode.RECOVER_MODE) check(result instanceof CancellationException, "mode");
            fx(() -> {
                checkInvalid();
                int attempts = mode == Mode.RECOVER_PUBLIC ? 2 : 1;
                check(data.queries == attempts, "automatic retry");
                try {
                    adapter.executeQuery((ok, error) -> violations++, form, false, false);
                    throw new AssertionError("synchronous bypass");
                } catch (IllegalStateException refused) {
                    check(data.queries == attempts && violations == 0, "SQL before refusal");
                }
                table.setReadOnly(true);
                refresh();
            });
            result = outcomes.poll(10, TimeUnit.SECONDS);
        }
        check(result == success, "explicit recovery " + result);
        fx(() -> {
            String predicate = data.sqlFilters.getFirst();
            check(data.sqlFilters.size() == (mode == Mode.RECOVER_PUBLIC ? 3 : 2)
                    && data.sqlFilters.stream().allMatch(predicate::equals), "predicate lost " + data.sqlFilters);
            check(data.filters == data.queries && data.queries == data.sqlFilters.size()
                    && callbacks == (mode == Mode.RECOVER_INTERNAL ? 1 : 3), "attempt count");
            check(data.predicates().size() == 1 && data.predicates().values().iterator().next().isFinal()
                    && table.getItems() == rows && rows.equals(List.of("row:" + predicate))
                    && table.getSelectionModel().getSelectedIndex() == 0 && rows.getFirst().equals(label.getText())
                    && "abc".equals(((IFilterItem)((List<?>)table.getProperties().get(JInvTable.PROPERTY_FILTER))
                        .getFirst()).getValue()) && violations == 0 && ok == 0 && outcomes.isEmpty(), "result " + rows);
            adapter.close();
        });
    }

    static void run(Mode mode) throws Exception {
        var task = new FutureTask<>(() -> new F7Smoke(mode));
        Platform.runLater(task);
        var fixture = task.get(10, TimeUnit.SECONDS);
        if (mode == Mode.LEGACY_BUSY) {
            try {
                fx(() -> {
                    check(fixture.adapter.enableExclusivePaging(fixture.form, fixture::completed), "paging");
                    fixture.pageDown();
                });
                await(fixture.entered);
                fx(() -> {
                    check(fixture.owned && fixture.rows.isSuspended(), "worker not held");
                    boolean ok = fixture.dialog.apply();
                    if (ok) fixture.adapter.afterF7(RET_OK, false);
                    try { fixture.adapter.setFilterValues(List.of()); }
                    catch (DataSetException e) { throw new AssertionError(e); }
                    var source = fixture.data;
                    check(!ok && source.filters == 0 && source.clears == 0 && source.queries == 0
                            && source.legacyQueries == 0 && !fixture.table.getProperties().containsKey(JInvTable.PROPERTY_FILTER),
                            "busy legacy filter calls=" + source.filters + " queries=" + source.legacyQueries);
                });
            } finally { fixture.release.countDown(); }
            check(fixture.done.get(10, TimeUnit.SECONDS) == null, "paging");
            fx(() -> {
                check(fixture.callbacks == 1 && fixture.violations == 0 && fixture.dialog.apply()
                        && fixture.data.filters == 1, "idle legacy");
                fixture.adapter.close();
            });
            System.out.println("PASS " + mode);
            return;
        }
        try {
            fx(fixture::start);
            if (!fixture.refused() && mode != Mode.LEGACY && mode != Mode.REJECT && mode != Mode.FILTER_ERROR) {
                await(fixture.entered);
                fx(fixture::busy);
            }
        } finally { fixture.release.countDown(); }
        if (!fixture.refused() && mode != Mode.LEGACY) {
            Throwable error = fixture.done.get(10, TimeUnit.SECONDS);
            if (fixture.recovery()) {
                fixture.recover(error);
                System.out.println("PASS " + mode);
                return;
            }
            fx(() -> fixture.verify(error));
            if (fixture.brokenReader()) {
                boolean retry = mode == Mode.QUERY_PARTIAL;
                if (retry) {
                    check(fixture.failedRetry.get(10, TimeUnit.SECONDS) == fixture.problem, "retry error");
                    fx(() -> {
                        fixture.pageDown();
                        check(fixture.table.getItems().isEmpty() && fixture.data.competitors == 0
                                && !fixture.table.getProperties().containsKey(JInvTable.PROPERTY_FILTER)
                                && fixture.form.getState() == StateEnum.ACTIVE, "failed retry exposed rows");
                        check(fixture.adapter.executeJInvQuery(fixture.form, false, fixture.fresh::complete), "fresh refused");
                    });
                }
                check(fixture.fresh.get(10, TimeUnit.SECONDS) == null, "fresh query failed");
                fx(() -> {
                    var saved = (List<?>) fixture.table.getProperties().get(JInvTable.PROPERTY_FILTER);
                    check(fixture.data.queries == (retry ? 3 : 2) && fixture.callbacks == 1
                            && fixture.ok == 0 && fixture.table.getItems() == fixture.rows
                            && fixture.rows.equals(List.of("fresh:abc", "current"))
                            && fixture.table.getSelectionModel().getSelectedIndex() == 1
                            && "current".equals(fixture.label.getText()) && !fixture.adapter.emptyProperty().get()
                            && "abc".equals(((IFilterItem) saved.get(0)).getValue()), "fresh projection");
                    fixture.pageDown();
                });
                check(fixture.paged.get(10, TimeUnit.SECONDS) == null, "page after fresh query");
                fx(() -> {
                    check(fixture.data.competitors == 1 && fixture.violations == 0 && fixture.waits == (retry ? 8 : 6)
                            && fixture.data.queries == (retry ? 3 : 2) && fixture.callbacks == 1, "page admission");
                    fixture.adapter.close();
                });
            }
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
