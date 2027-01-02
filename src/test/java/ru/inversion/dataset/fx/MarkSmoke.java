package ru.inversion.dataset.fx;

import java.util.*;
import java.util.concurrent.*;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import ru.inversion.dataset.*;
import ru.inversion.dataset.impl.*;
import ru.inversion.fx.app.ThreadPoolManager;
import ru.inversion.fx.form.*;
import ru.inversion.fx.form.controls.*;
import ru.inversion.fx.form.controls.progress.*;
import static ru.inversion.dataset.fx.ExclusiveQuerySmoke.*;

import ru.inversion.dataset.mark.IMarkable;
import ru.inversion.fx.app.BaseApp;
import ru.inversion.fx.app.service.ViewPrefAppService;
import javafx.scene.layout.HBox;

public final class MarkSmoke {
    private static final class App extends BaseApp {
        public Stage getPrimaryStage() { return null; }
        static void install() { g_app = new App(); }
        @Override public String getAppID() { return "ForeMarkSmoke"; }

        @Override
        public ViewPrefAppService getViewPrefService() {
            return new ViewPrefAppService() {
                @Override
                public void refreshTableColumn(TableColumnBase<?,?> column) {}
                @Override public Boolean isMarkLeft() { return true; }
            };
        }
    }

    private static final class Row implements IMarkable {
        boolean marked;
        @Override public boolean isMark() { return marked; }
        @Override public void setMark(boolean marked) { this.marked = marked; }
        @Override public Object getMarkID1() { return 1; }
    }


    enum Mode { LOAD_CLOSE, ERROR_CLOSE, ERROR_STALE, LOADER, RETIRE, SWAP, RETIRE_UN, SWAP_UN, BROKEN, LAST_LEGACY, LAST_OPT, PROJECTION, PLAIN, LEGACY, UNMARK, PARTIAL, KEEP, REPLACE, REJECT, CANCEL_BEFORE, CANCEL_AFTER, CLOSE, STALE, FAILURE, BIG, FIND }
    final CountDownLatch projected = new CountDownLatch(1);
    int removals, loaderStarts, workerNotifications, projections, attachments;
    final javafx.collections.ObservableList<Row> plain = javafx.collections.FXCollections.observableArrayList();
    javafx.collections.ObservableList<Row> original() { return mode == Mode.PLAIN ? plain : rows; }
    boolean projectionTest() { return mode == Mode.PROJECTION || mode == Mode.PLAIN; }
    int submissions, writes, changes;
    final DataSetObservableList<Row> replacement = new DataSetObservableList<>();
    final DataSetException failed = new DataSetException("offline reader failure");
    final Mode mode;
    final Form form = new Form();
    final DataSetObservableList<Row> rows = new DataSetObservableList<>();
    final JInvTable<Row> table = new JInvTable<>();
    final CountDownLatch entered = new CountDownLatch(1), release = new CountDownLatch(1),
            retired = new CountDownLatch(1), returned = new CountDownLatch(1);
    final BlockingQueue<Optional<Throwable>> results = new LinkedBlockingQueue<>();
    final Data data = new Data();
    final Adapter adapter = new Adapter();
    final ButtonBase button;
    final Label label = new Label();
    final javafx.beans.property.BooleanProperty flag;
    volatile boolean owned;
    int mutations, reads, events, competing, violations, callbacks, waits, releases;
    boolean received;
    int unmarks;

    int pages;
    boolean terminalError() { return mode == Mode.ERROR_CLOSE || mode == Mode.ERROR_STALE; }
    boolean extra() { return mode.ordinal() <= Mode.BROKEN.ordinal(); }
    volatile boolean cancelled;
    Runnable queued;
    int errors;
    final CountDownLatch delivered = new CountDownLatch(1);
    final JInvFXFormController<Row> controller = new JInvFXFormController<>();
    class Adapter extends DSFXAdapter<Row> {
        @Override void deliverBulkMarkError(IDataSet<Row> ds, long rev, javafx.stage.Window owner, Throwable e) {
            if (terminalError() && (owner != null || e == null || !Platform.isFxApplicationThread())) violations++;
            errors++;
            delivered.countDown();
        }
        @Override void submitBulk(Runnable job) {
            if (extra() && !terminalError() && mode != Mode.BROKEN) queued = job;
            else super.submitBulk(job);
        }
        @Override void executeLoader(ProgressCallback<Void, DSFXAdapter<Row>> callback) {
            var progress = (IProgressInfo) java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class<?>[]{IProgressInfo.class}, (p,m,a) -> m.getReturnType() == boolean.class && cancelled);
            ThreadPoolManager.getInstance().fixedExecutor().execute(() -> {
                try { callback.call(progress, this); }
                catch (Exception e) { violations++; }
                finally { returned.countDown(); }
            });
            await(entered);
            cancelled = mode != Mode.LOAD_CLOSE;
        }
        @Override void submitMark(Runnable job) {
            submissions++;
            if (mode == Mode.KEEP || mode == Mode.REPLACE) flag.set(!flag.get());
            if (mode == Mode.REJECT) throw new RejectedExecutionException();
            super.submitMark(() -> {
                if (mode == Mode.CANCEL_BEFORE) { entered.countDown(); await(release); }
                job.run();
            });
        }
        @Override void executeLegacyFinder(Stage owner, ProgressCallback<Void, DSFXAdapter<Row>> callback) {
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

    class Data extends XXIDataSet<Row> {
        @Override public boolean findRow(int i, java.util.function.Predicate<Row> predicate) {
            if (mode != Mode.FIND) { competing++; return true; }
            owned = true;
            try {
                Platform.runLater(() -> {
                    try { button.fire(); adapter.unMarkAll(); adapter.markRow(0); }
                    finally { release.countDown(); }
                });
                await(release);
                return true;
            } finally { owned = false; }
        }
        @Override public boolean swappingData() {
            pages++;
            entered.countDown();
            await(release);
            return mode == Mode.LOAD_CLOSE && pages == 1;
        }
        void access() { if (owned && Platform.isFxApplicationThread()) violations++; }
        @Override public Class<Row> getRowClass() { return Row.class; }
        @Override protected List<Row> rows() { access(); return original(); }
        @Override public List<Row> getRows() { return rows(); }
        @Override public int getCurrentRowNum() { access(); return super.getCurrentRowNum(); }
        @Override public boolean hasMarkedRows() { access(); return true; }
        @Override public long computeNumberMarkedRows() { access(); return 2; }
        @Override public boolean isSupportMark() { return true; }
        @Override public void clear() { super.clear(); rows().clear(); }
        @Override public int getTotalRowCount() {
            if (owned && Thread.currentThread() != markingThread) loaderStarts++;
            return 2;
        }
        volatile Thread markingThread;
        @Override public void removeNavigationListener(IDataSetNavigationListener<Row> listener) {
            if (owned && Platform.isFxApplicationThread()) {
                removals++;
                // Stop a broken baseline before it can open the progress dialog.
                throw new AssertionError("moveToLast removed listener during " + mode);
            }
            super.removeNavigationListener(listener);
        }
        @Override public void refreshCurrentRowFromDB(boolean dependent) { competing++; }
        @Override public void markRow(int index) { competing++; }
        @Override public void unMarkRow(int index) { competing++; }
        @Override public void unMarkAllRows(boolean save) {
            if (mode != Mode.UNMARK) { competing++; return; }
            unmarks++;
            owned = true;
            try { entered.countDown(); await(release); }
            finally { owned = false; returned.countDown(); }
        }
        @Override public void markCurrentRow() { competing++; }
        @Override public void unMarkCurrentRow() { competing++; }
        @Override protected ru.inversion.tc.TaskContext getTaskContextForUse() { return null; }
        // Null marker ID makes the static DAO return before JDBC. The real markAllRows
        // still invalidates its reader, dispatches executeQuery(false) and fires MARK_ALL.
        @Override public Long getOrCreateMarkerID() { return null; }
        @Override protected String prepareCompletedSql(ISQLDataSet.PrepareSQLModeEnum prepare) {
            return "select ID from OFFLINE";
        }
        @Override public void markAllRows(boolean save) throws DataSetException {
            markingThread = Thread.currentThread();
            mutations++;
            received = save;
            owned = true;
            try {
                needReCreateReader.setValue(false);
                super.markAllRows(save);
            } finally { owned = false; returned.countDown(); }
        }
        @Override protected void fireMarkDataSetEvent(DataSetMarkEvent.MarkActionEnum event) {
            if (event == DataSetMarkEvent.MarkActionEnum.MARK_ALL) events++;
            super.fireMarkDataSetEvent(event);
        }
        @Override public void executeQuery(boolean all) throws DataSetException {
            reads++;
            check("ID DESC".equals(getOrderBy()) && predicates().values().stream()
                    .anyMatch(item -> item.getFilterStr().contains("ID > 0")), "filter/order");
            check(!Platform.isFxApplicationThread() && !all && !Thread.holdsLock(adapter), "worker");
            if (reads == 1) check(needReCreateReader.getValue(), "recreate");
            dataReader = new ISQLDataReader<>() {
                public void executeQuery(IParameters p) throws DataSetException {
                    if (mode == Mode.FAILURE && reads == 1) {
                        entered.countDown();
                        await(release);
                        throw failed;
                    }
                }
                public boolean isEOF() { return false; }
                public void close() {}
                public List<Row> getNextPage(int size) {
                    if (reads == 1 && !projectionTest()) { entered.countDown(); await(release); }
                    if ((terminalError() || mode == Mode.PARTIAL || mode == Mode.BROKEN) && reads == 1) {
                        rows.add(new Row());
                        throw new IllegalStateException("partial page");
                    }
                    Row first = new Row(), second = new Row();
                    first.setMark(true);
                    second.setMark(true);
                    return List.of(first, second);
                }
            };
            needReCreateReader.setValue(false);
            super.executeQuery(false);
            if (projectionTest()) { entered.countDown(); await(release); }
        }
    }

    MarkSmoke(Mode mode) throws Exception {
        this.mode = mode;
        original().addAll(List.of(new Row(), new Row()));
        data.setCurrentRowNum(1);
        data.setFilter("ID > 0", false, false);
        data.setOrderBy("ID DESC");
        if (mode == Mode.FIND) new Scene(table);
        table.setReadOnly(true);
        table.setEditable(false);
        table.getColumns().add(new TableColumn<>("ID"));
        adapter.bindTable(data, table, true);
        table.getSelectionModel().clearAndSelect(1);
        adapter.bindControl(label, null, row -> {
            if (terminalError() || projectionTest() || mode == Mode.LAST_LEGACY || mode == Mode.BROKEN) {
                if (owned || !Platform.isFxApplicationThread()) violations++;
                projections++;
                projected.countDown();
            }
            return row.isMark() ? "marked" : "old";
        }, 0);
        if (projectionTest()) {
            javafx.collections.ListChangeListener<Row> observe = change -> {
                if (!Platform.isFxApplicationThread()) workerNotifications++;
            };
            table.getItems().addListener(observe);
            table.itemsProperty().addListener((obs, old, next) -> {
                old.removeListener(observe);
                next.addListener(observe);
                if (next == original()) attachments++;
            });
        }
        button = (ButtonBase)((HBox)table.getMarkColumn().getGraphic()).getChildren().getFirst();
        var field = DSFXAdapter.class.getDeclaredField("savePrevMarkedRowsProperty");
        field.setAccessible(true);
        flag = (javafx.beans.property.BooleanProperty) field.get(adapter);
        if (mode.name().startsWith("RETIRE"))
            table.getProperties().put(JInvFXFormController.PROPERTY_CONTROLLER,
                    new javafx.beans.property.SimpleObjectProperty<>(controller));
        flag.set(mode != Mode.REPLACE);
        if (!extra() && mode != Mode.LEGACY && mode != Mode.LAST_LEGACY && !projectionTest()) {
            check(adapter.enableExclusiveMarkAll(form, error -> {
                if (owned || rows.isSuspended() || !Platform.isFxApplicationThread()
                        || form.getState() != StateEnum.ACTIVE) violations++;
                callbacks++;
                results.add(Optional.ofNullable(error));
            }), "admission");
            rows.addListener((javafx.beans.InvalidationListener) obs -> changes++);
            label.textProperty().addListener(obs -> writes++);
        }
        form.state.addListener((o,b,c) -> waits++);
        table.getProperties().addListener((javafx.collections.MapChangeListener<Object,Object>) c -> {
            if (c.getValueRemoved() == adapter) {
                if (owned || rows.isSuspended()) violations++;
                releases++;
                retired.countDown();
            }
        });
    }

    void reverse() throws Exception {
        if (mode == Mode.LOAD_CLOSE || terminalError()) {
            try {
                fx(() -> {
                    if (terminalError()) button.fire(); else adapter.moveToLast();
                });
                await(entered);
                fx(() -> {
                    if (mode == Mode.ERROR_STALE) table.setItems(replacement);
                    else { adapter.close(); adapter.close(); }
                    check(releases == 0 && adapter.isF7Busy(), "premature cleanup");
                });
            } finally { release.countDown(); }
            await(returned);
            await(retired);
            fx(() -> {
                check(releases == 1 && violations == 0 && !adapter.isF7Busy(), "terminal cleanup");
                if (!terminalError()) check(!cancelled && pages == 1, "read after close: " + pages);
                else {
                    check(errors == 1, "lost terminal failure " + mode);
                    check(mutations == 1 && reads == 1 && projections == 0 && callbacks == 0
                            && table.getItems() != rows && !rows.isSuspended(), "stale result");
                    if (mode == Mode.ERROR_STALE) check(table.getItems() == replacement, "replacement");
                }
            });
            return;
        }
        if (mode == Mode.LOADER) {
            try {
                fx(() -> {
                    adapter.moveToLast();
                    button.fire();
                    adapter.unMarkAll();
                    check(queued == null && !rows.isSuspended(), "loader lost ownership");
                });
            } finally { release.countDown(); }
            await(returned);
            fx(() -> { check(!adapter.isF7Busy(), "loader leaked"); adapter.close(); });
            return;
        }
        if (mode == Mode.BROKEN) {
            fx(button::fire);
            await(entered);
            release.countDown();
            await(returned);
            await(delivered);
            fx(() -> {
                check(errors == 1 && rows.size() == 1 && table.getItems().isEmpty()
                        && table.getItems() != rows && adapter.emptyProperty().get(), "partial rows exposed");
                adapter.markAll();
                check(mutations == 1 && reads == 1, "mutation retried");
                controller.onRefreshData(adapter);
            });
            await(projected);
            fx(() -> { verifyProjection(); check(reads == 2 && mutations == 1, "recovery"); adapter.close(); });
            return;
        }
        fx(() -> {
            if (mode.name().endsWith("_UN")) adapter.unMarkAll(); else button.fire();
            check(queued != null && rows.isSuspended(), "not queued");
            if (mode.name().startsWith("RETIRE")) {
                try {
                    var retire = controller.getFormWait().getClass().getDeclaredMethod("retire");
                    retire.setAccessible(true);
                    retire.invoke(controller.getFormWait());
                } catch (Exception e) { throw new AssertionError(e); }
            } else table.setItems(replacement);
        });
        release.countDown();
        ThreadPoolManager.getInstance().fixedExecutor().submit(queued).get(10, TimeUnit.SECONDS);
        fx(() -> check(mutations == 0 && competing == 0 && releases == 1 && !rows.isSuspended()
                && errors == 0, "queued mutation or cleanup " + mode + " " + mutations + "/" + competing + "/" + releases));
    }

    void held() throws Exception {
        fx(button::fire);
        try {
            await(entered);
            fx(() -> {
                if (projectionTest()) {
                    check(workerNotifications == 0 && table.getItems() != original() && projections == 0,
                            "live items during " + mode + ": worker notifications=" + workerNotifications);
                } else {
                    adapter.moveToLast();
                    check(removals == 0 && loaderStarts == 0 && violations == 0 && reads == 1, "row loader");
                }
            });
        } finally { release.countDown(); }
        await(returned);
        if (projectionTest()) {
            await(projected);
            fx(() -> {
                check(projections == 1 && attachments == 1 && workerNotifications == 0 && violations == 0,
                        "legacy projection " + projections + "/" + attachments);
                verifyProjection();
            });
        } else if (mode == Mode.LAST_OPT) check(result() == null, "opt-in completion");
        else await(projected);
        fx(adapter::close);
        check(releases == 1 && mutations == 1 && reads == 1 && loaderStarts == 0, "return");
    }

    void legacy() throws Exception {
        fx(button::fire);
        try {
            await(entered);
            fx(() -> {
                adapter.refreshCurrentRowFromDB();
                adapter.markRow(0);
                adapter.close();
                adapter.close();
                check(releases == 0 && competing == 0, "legacy worker lost ownership: releases=" + releases + " competitors=" + competing);
            });
        } finally { release.countDown(); }
        await(returned);
        await(retired);
        check(mutations == 1 && reads == 1 && events == 1 && releases == 1 && violations == 0, "legacy cleanup");
    }

    void verifyProjection() {
        int cursor = data.getCurrentRowNum();
        check(table.getItems() == original() && original().size() == 2 && cursor == 0
                && table.getSelectionModel().getSelectedIndex() == cursor && "marked".equals(label.getText()),
                "projection " + cursor + " " + label.getText());
        for (Row row : original()) check(row.isMark() && Boolean.TRUE.equals(table.getMarkColumn()
                .getCellObservableValue(row).getValue()), "indicator");
    }

    Throwable result() throws Exception {
        return results.poll(10, TimeUnit.SECONDS).orElse(null);
    }

    void exclusive() throws Exception {
        if (mode == Mode.UNMARK) {
            fx(() -> {
                adapter.markRow(0);
                check(competing == 1, "idle single mark");
                ((ButtonBase)((HBox)table.getMarkColumn().getGraphic()).getChildren().get(1)).fire();
            });
            try {
                await(entered);
                fx(() -> {
                    button.fire();
                    adapter.unMarkRow(0);
                    adapter.close();
                    check(releases == 0 && submissions == 0 && competing == 1, "unmark ownership");
                });
            } finally { release.countDown(); }
            await(returned);
            await(retired);
            check(unmarks == 1 && callbacks == 0 && mutations == 0 && reads == 0 && violations == 0, "legacy unmark");
            return;
        }
        if (mode == Mode.FIND || mode == Mode.BIG) {
            fx(() -> {
                if (mode == Mode.FIND) adapter.findRow(row -> true, ignored -> {}, 0);
                else { table.setBigTableMode(true); button.fire(); }
                check(mutations == 0 && competing == 0 && submissions == 0 && callbacks == 0
                        && waits == 0 && violations == 0, "denied");
                adapter.close();
            });
            return;
        }
        try {
            fx(button::fire);
            if (mode != Mode.REJECT) {
                await(entered);
                fx(() -> {
                    check(table.getItems() != rows && rows.isSuspended() && form.getState() == StateEnum.WAIT,
                            "detached");
                    flag.set(!flag.get());
                    try {
                        adapter.executeQuery();
                        throw new AssertionError("parallel legacy query");
                    } catch (IllegalStateException expected) { /* held by marking */ }
                    adapter.markAll();
                    adapter.unMarkAll();
                    adapter.markRow(0);
                    adapter.unMarkRow(0);
                    adapter.revertMarkCurrentRow();
                    check(!adapter.hasMarkedRows() && adapter.computeNumberMarkedRows() == -1L, "mark access");
                    adapter.refreshCurrentRowFromDB();
                    adapter.findRow(row -> true);
                    check(!adapter.executeJInvQuery(form, false, e -> violations++), "query");
                    if (mode == Mode.CANCEL_BEFORE || mode == Mode.CANCEL_AFTER) adapter.cancelExclusiveMarkAll();
                    if (mode == Mode.CLOSE) { adapter.close(); adapter.close(); }
                    if (mode == Mode.STALE) table.setItems(replacement);
                    check(submissions == 1 && callbacks == 0 && releases == 0 && writes == 0
                            && competing == 0 && rows.isSuspended(), "premature return");
                });
            }
        } finally { release.countDown(); }
        Throwable error = result();
        boolean broken = mode == Mode.FAILURE || mode == Mode.PARTIAL;
        boolean recovery = broken || mode == Mode.CANCEL_AFTER;
        fx(() -> {
            boolean skipped = mode == Mode.REJECT || mode == Mode.CANCEL_BEFORE;
            check(submissions == 1 && callbacks == 1 && waits == 2 && changes == 0 && violations == 0, "cleanup");
            check(mutations == (skipped ? 0 : 1) && reads == mutations
                    && events == (broken ? 0 : mutations), "worker counts");
            if (!skipped) check(received == (mode != Mode.REPLACE), "flag");
            if (mode == Mode.REJECT) check(error instanceof RejectedExecutionException, "reject");
            else if (broken) check(error != null && !(error instanceof CancellationException), "reader failure");
            else if (mode == Mode.KEEP || mode == Mode.REPLACE) check(error == null, "unexpected " + error);
            else check(error instanceof CancellationException, "cancel " + error);
            if (skipped) check(table.getItems() == rows && !rows.getFirst().isMark()
                    && table.getSelectionModel().getSelectedIndex() == 1, "unchanged");
            else if (mode == Mode.CLOSE || mode == Mode.STALE) {
                check(releases == 1 && writes == 0 && table.getItems() != rows, "terminal");
                if (mode == Mode.STALE) check(table.getItems() == replacement, "stale");
            } else if (recovery) {
                if (mode == Mode.PARTIAL) check(rows.size() == 1, "partial page not reached");
                if (mode == Mode.FAILURE) check(data.predicates().isEmpty(), "startup pre predicate");
                check(table.getItems() != rows && table.getItems().isEmpty() && table.getSelectionModel().isEmpty()
                        && adapter.emptyProperty().get(), "invalid");
                adapter.markAll();
                adapter.unMarkAll();
                adapter.markRow(0);
                check(submissions == 1 && competing == 0 && reads == 1, "retry");
                new JInvFXFormController<>().onRefreshData(adapter);
            } else verifyProjection();
        });
        if (recovery) {
            Throwable second = result();
            fx(() -> {
                check(second == null && mutations == 1 && reads == 2 && callbacks == 2 && waits == 4
                        && violations == 0 && changes == 0, "explicit recovery " + second);
                verifyProjection();
            });
        }
        fx(adapter::close);
        check(releases == 1, "marker");
    }

    public static void main(String[] args) throws Exception {
        Platform.startup(() -> {});
        try {
            fx(App::install);
            int failures = 0;
            for (var mode : Mode.values()) {
                try {
                var create = new FutureTask<>(() -> new MarkSmoke(mode));
                Platform.runLater(create);
                var f = create.get(10, TimeUnit.SECONDS);
                if (f.extra()) f.reverse();
                else if (mode == Mode.LEGACY) f.legacy();
                else if (f.projectionTest() || mode.name().startsWith("LAST")) f.held();
                else f.exclusive();
                System.out.println("PASS " + mode);
                } catch (Exception | AssertionError e) { failures++; e.printStackTrace(); }
            }
            check(failures == 0, "failures " + failures);
        } finally {
            ThreadPoolManager.getInstance().shutdown();
            Platform.exit();
        }
    }
}
