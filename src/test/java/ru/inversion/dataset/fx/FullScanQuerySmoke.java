package ru.inversion.dataset.fx;

import java.lang.reflect.Proxy;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import javafx.application.Platform;
import javafx.scene.control.Label;
import ru.inversion.dataset.XXIDataSet;
import ru.inversion.dataset.aggr.*;
import ru.inversion.fx.app.ThreadPoolManager;
import ru.inversion.fx.app.property.IAppProperties;
import ru.inversion.fx.form.*;
import ru.inversion.fx.form.controls.JInvTable;

import static ru.inversion.dataset.fx.ExclusiveQuerySmoke.*;

/** Isolated FX process. No window is shown and no JDBC connection is used. */
public final class FullScanQuerySmoke {
    enum Mode {
        DIRECT, BELOW, LIMIT, ABOVE, SORT_LIMIT, SORT_ABOVE, CUSTOM, INVERTED,
        NO, DISMISS, CHECK_ERROR, COUNT_ERROR, PROMPT_ERROR, SQL_ERROR,
        REJECT_CHECK, REJECT_SQL, CLOSE_CHECK, STALE_CHECK, CLOSE_BEFORE, STALE_BEFORE,
        CLOSE_PROMPT, STALE_PROMPT, CLOSE_QUEUE, STALE_QUEUE, STALE_CONTROLLER_QUEUE, CLOSE_SQL, RETIRE_PROMPT, RETIRE_QUEUE
    }

    final Mode mode;
    final IFormStateListener form;
    int removals;
    final DataSetObservableList<String> rows = new DataSetObservableList<>();
    final DataSetObservableList<String> replacement = new DataSetObservableList<>();
    final Label label = new Label("old");
    final RuntimeException problem = new IllegalArgumentException("fixture");
    final CountDownLatch entered = new CountDownLatch(1);
    final CountDownLatch release = new CountDownLatch(1);
    final CompletableFuture<Throwable> result = new CompletableFuture<>();
    final AtomicInteger writes = new AtomicInteger();
    final List<String> trace = new CopyOnWriteArrayList<>();
    final ViewContext context = new ViewContext(new javafx.stage.Stage());
    final JInvFXFormController<String> controller = new JInvFXFormController<>() {
        @Override public void removeWaitAction(ru.inversion.fx.form.action.JInvAction action) {
            removals++;
            super.removeWaitAction(action);
        }
        @Override public ViewContext getViewContext() { return context; }
    };
    final javafx.beans.property.SimpleObjectProperty<JInvFXFormController<?>> owner =
            new javafx.beans.property.SimpleObjectProperty<>(controller);
    final JInvTable<String> table = new JInvTable<>();
    int markerReleases;
    int prompts, countCalls, checks, queries, resets, callbacks, submissions, waits, items;
    boolean all;
    volatile boolean returned;
    final Source source;
    final Adapter adapter = new Adapter();

    int count() {
        return switch (mode) {
            case BELOW -> 99;
            case LIMIT -> 100;
            case ABOVE -> 101;
            case SORT_LIMIT -> 1000;
            case CUSTOM -> 8;
            case INVERTED -> 25;
            default -> 1001;
        };
    }

    boolean closing() { return mode.name().startsWith("CLOSE_"); }
    boolean stale() { return mode.name().startsWith("STALE_"); }
    boolean direct() { return mode == Mode.DIRECT; }
    boolean prompt() { return mode != Mode.BELOW && mode != Mode.LIMIT && mode != Mode.INVERTED; }
    boolean reset() { return prompt() && mode != Mode.ABOVE && mode != Mode.SORT_LIMIT; }

    void worker(String step) {
        check(!Platform.isFxApplicationThread() && rows.isSuspended()
                && !Thread.holdsLock(adapter), "bad worker " + step);
        trace.add(step);
    }

    void barrier() {
        entered.countDown();
        await(release);
    }

    boolean retiring() { return mode == Mode.RETIRE_PROMPT || mode == Mode.RETIRE_QUEUE; }

    void retireFormWait() {
        // Isolate the exact internalActionsOnClose hook from preferences and window cleanup.
        try {
            var retire = FormWait.class.getDeclaredMethod("retire");
            retire.setAccessible(true);
            retire.invoke(controller.getFormWait());
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError(ex);
        }
        check(table.getController() == controller && table.getProperties().get(
                DSFXAdapter.PROPERTY_DATA_SET_ADAPTER) == adapter && !result.isDone(), "owner changed");
    }

    void interrupt() {
        if (retiring()) {
            retireFormWait();
            return;
        }
        if (closing()) {
            adapter.close();
            adapter.close();
        } else if (mode == Mode.STALE_CONTROLLER_QUEUE) owner.set(null);
        else table.setItems(replacement);
    }

    final class Source extends XXIDataSet<String> {
        @Override protected List<String> rows() { return FullScanQuerySmoke.this.rows; }
        @Override public List<String> getRows() { return rows(); }
        @Override public Class<String> getRowClass() { return String.class; }

        @Override public boolean checkForFullScan(String name) {
            worker("check");
            checks++;
            check("DOCS".equals(name), "name");
            if (mode == Mode.CHECK_ERROR) throw problem;
            if (mode == Mode.CLOSE_CHECK || mode == Mode.STALE_CHECK) barrier();
            return direct();
        }

        @Override public IAggregatorBuilder<String> createAggregatorBuilder(boolean a, boolean b) {
            worker("builder");
            check(!a && !b, "COUNT options");
            return new IAggregatorBuilder<>() {
                public Source getDataSet() { return Source.this; }
                public Source buildDataSet() { throw new AssertionError("unexpected buildDataSet"); }
                @Override public IAggregatorBuilder<String> add(String column, AggrFuncEnum fn, String alias) {
                    check("*".equals(column) && fn == AggrFuncEnum.COUNT, "COUNT(*)");
                    trace.add("add");
                    return this;
                }
                @Override public IAggregatorBuilder<String> addWherePredicate(String predicate) {
                    throw new AssertionError(predicate);
                }
                @Override public IAggregator<String> build() {
                    return new IAggregator<>() {
                        public Source getDataSet() { return Source.this; }
                        public void addListener(IAggregatorListener<String> l) {}
                        public void removeListener(IAggregatorListener<String> l) {}
                        public void close() { trace.add("countClosed"); }
                        public void execute() {
                            worker("count");
                            countCalls++;
                            if (mode == Mode.COUNT_ERROR) throw problem;
                        }
                        public Map<String,Object> getValues() {
                            if (mode == Mode.CLOSE_BEFORE || mode == Mode.STALE_BEFORE)
                                Platform.runLater(FullScanQuerySmoke.this::interrupt);
                            return Map.of("n", count());
                        }
                    };
                }
            };
        }

        @Override public void setOrderBy(String value) {
            worker("reset");
            check(value == null, "ORDER BY");
            resets++;
        }

        @Override public void executeQuery(boolean readAll) {
            worker("sql");
            queries++;
            all = readAll;
            try {
                if (mode == Mode.CLOSE_SQL) barrier();
                rows().clear();
                rows().add("new");
                setCurrentRowNum(0);
                if (mode == Mode.SQL_ERROR) throw problem;
            } finally {
                returned = true;
            }
        }
    }

    final class Adapter extends DSFXAdapter<String> {
        IAppProperties fullScanProperties() {
            check(Platform.isFxApplicationThread(), "properties thread");
            return (IAppProperties) Proxy.newProxyInstance(IAppProperties.class.getClassLoader(),
                    new Class<?>[]{IAppProperties.class}, (proxy, method, args) -> {
                check(Platform.isFxApplicationThread(), "threshold thread");
                boolean first = "BIG_T_MAX_RECORD".equals(args[0]);
                check(first || "BIG_T_MAX_SORTED".equals(args[0]), "key");
                check(args[1].equals(first ? 100 : 1000), "defaults");
                if (mode == Mode.CUSTOM) return first ? 5 : 7;
                if (mode == Mode.INVERTED) return first ? 30 : 10;
                return args[1];
            });
        }

        boolean confirmFullScan(ViewContext owner, Integer records, boolean clearOrder) {
            check(Platform.isFxApplicationThread() && context == owner, "prompt thread/owner");
            check(Objects.equals(records, direct() ? null : Integer.valueOf(count()))
                    && clearOrder == reset(), "prompt reason");
            check(rows.isSuspended() && table.getItems() != rows && form.getState() == StateEnum.WAIT
                    && resets == 0 && queries == 0 && writes.get() == 0, "prompt lifecycle");
            check(!executeJInvQuery(form, false, e -> callbacks++), "nested query");
            prompts++;
            trace.add("prompt");
            if (mode == Mode.PROMPT_ERROR) throw problem;
            if (mode == Mode.CLOSE_PROMPT || mode == Mode.STALE_PROMPT || mode == Mode.RETIRE_PROMPT) interrupt();
            // The production yes/no dialog maps both No and window close to false.
            return mode != Mode.NO && mode != Mode.DISMISS;
        }

        void submitFullScanTask(Runnable job) {
            int phase = ++submissions;
            if (phase == 1 && mode == Mode.REJECT_CHECK || phase == 2 && mode == Mode.REJECT_SQL)
                throw new RejectedExecutionException("phase " + phase);
            ThreadPoolManager.getInstance().fixedExecutor().execute(() -> {
                if (phase == 2 && (mode == Mode.CLOSE_QUEUE || mode == Mode.STALE_QUEUE || mode == Mode.STALE_CONTROLLER_QUEUE || mode == Mode.RETIRE_QUEUE)) barrier();
                job.run();
            });
        }
    }

    FullScanQuerySmoke(Mode mode) throws Exception {
        this.mode = mode;
        form = retiring() ? controller : new Form();
        form.setState(StateEnum.ACTIVE);
        rows.add("old");
        source = new Source();
        check(source.setCurrentRowNum(0), "initial cursor");
        table.getProperties().put(JInvFXFormController.PROPERTY_CONTROLLER, owner);
        table.setReadOnly(true);
        table.setEditable(false);
        table.setBigTableMode(true);
        table.setBigTableName("DOCS");
        adapter.bindTable(source, table, false);
        adapter.bindControl(label, null, row -> row, 0);
        label.textProperty().addListener(obs -> writes.incrementAndGet());
        form.stateProperty().addListener(obs -> waits++);
        table.itemsProperty().addListener(obs -> items++);
        table.getProperties().addListener((javafx.collections.MapChangeListener<Object,Object>) c -> {
            if (c.getValueRemoved() == adapter) {
                if (Platform.isFxApplicationThread() && !rows.isSuspended()
                        && !label.getProperties().containsKey(DSFXAdapter.PROPERTY_DATA_SET_ADAPTER))
                    markerReleases++;
            }
        });
    }

    void start() {
        owner.set(null);
        check(!adapter.executeJInvQuery(form, false, e -> callbacks++), "missing controller");
        owner.set(controller);
        table.setBigTableName("");
        check(!adapter.executeJInvQuery(form, false, e -> callbacks++), "missing name");
        table.setBigTableName("DOCS");
        check(waits == 0 && items == 0 && checks == 0 && callbacks == 0, "early effects");
        check(adapter.executeJInvQuery(form, mode.ordinal() % 2 == 0, error -> {
            callbacks++;
            if (!Platform.isFxApplicationThread() || rows.isSuspended() || waits != (retiring() ? 1 : 2)
                    || (!retiring() && form.getState() != StateEnum.ACTIVE) || queries > 0 && !returned)
                result.completeExceptionally(new AssertionError("early completion"));
            else result.complete(error);
        }), "configured BigTable refused " + mode);
    }

    void verify(Throwable failure) {
        boolean cancelled = retiring() || mode == Mode.NO || mode == Mode.DISMISS || stale()
                || closing() && mode != Mode.CLOSE_SQL;
        boolean rejected = mode == Mode.REJECT_CHECK || mode == Mode.REJECT_SQL;
        boolean error = mode.name().endsWith("_ERROR");
        boolean sql = !cancelled && !rejected && (!error || mode == Mode.SQL_ERROR);
        if (retiring()) {
            check(queries == 0 && resets == 0, mode + " late SQL=" + queries + " resets=" + resets);
            check(removals == 1 && submissions == (mode == Mode.RETIRE_PROMPT ? 1 : 2), "WAIT removal/phase");
        }
        check(callbacks == 1 && waits == (retiring() ? 1 : 2) && !rows.isSuspended(), "once");
        check(cancelled ? failure instanceof CancellationException :
                rejected ? failure instanceof RejectedExecutionException :
                error ? failure == problem : failure == null, mode + " failure " + failure);
        check(queries == (sql ? 1 : 0) && resets == (sql && reset() ? 1 : 0), "SQL/order " + trace);
        if (sql && reset()) check(trace.indexOf("reset") == trace.indexOf("sql") - 1
                && trace.indexOf("prompt") < trace.indexOf("reset"), "reset order");
        if (sql) check(all == (mode.ordinal() % 2 == 0), "readAllRecords");
        check(checks == (mode == Mode.REJECT_CHECK ? 0 : 1), "checks");
        if (direct()) check(countCalls == 0, "direct COUNT");
        if (!direct() && checks == 1 && mode != Mode.CHECK_ERROR
                && mode != Mode.CLOSE_CHECK && mode != Mode.STALE_CHECK)
            check(countCalls == 1 && trace.contains("add"), "COUNT");
        boolean asked = switch (mode) {
            case REJECT_CHECK, CHECK_ERROR, COUNT_ERROR, CLOSE_CHECK, STALE_CHECK, CLOSE_BEFORE, STALE_BEFORE -> false;
            default -> prompt();
        };
        check(prompts == (asked ? 1 : 0), "prompt count " + trace);
        if (closing() || stale() || retiring()) {
            check(adapter.getDataSet() == null && !table.getProperties().containsKey(DSFXAdapter.PROPERTY_DATA_SET_ADAPTER)
                    && writes.get() == 0 && table.getItems() != rows, "terminal");
            check(markerReleases == 1, "marker order");
            if (stale() && mode != Mode.STALE_CONTROLLER_QUEUE)
                check(table.getItems() == replacement, "replacement");
        } else {
            check(adapter.getDataSet() == source && markerReleases == 0
                    && table.getProperties().get(DSFXAdapter.PROPERTY_DATA_SET_ADAPTER) == adapter,
                    "normal WAIT release retired the adapter");
            check(table.getItems() == rows && writes.get() == (sql ? 1 : 0)
                    && label.getText().equals(sql ? "new" : "old"), "projection " + label.getText());
            adapter.close();
        }
    }

    static void run(Mode mode) throws Exception {
        var task = new FutureTask<>(() -> new FullScanQuerySmoke(mode));
        Platform.runLater(task);
        var probe = task.get(10, TimeUnit.SECONDS);
        fx(probe::start);
        if (EnumSet.of(Mode.CLOSE_CHECK, Mode.STALE_CHECK, Mode.CLOSE_QUEUE,
                Mode.STALE_QUEUE, Mode.STALE_CONTROLLER_QUEUE, Mode.CLOSE_SQL, Mode.RETIRE_QUEUE).contains(mode)) {
            try {
                await(probe.entered);
                fx(() -> {
                    check(!probe.result.isDone() && probe.table.getItems() != probe.rows
                            && probe.writes.get() == 0, "premature projection");
                    probe.interrupt();
                    check(probe.adapter.getDataSet() == probe.source, "premature detach");
                });
            } finally {
                probe.release.countDown();
            }
        }
        Throwable result = probe.result.get(10, TimeUnit.SECONDS);
        fx(() -> probe.verify(result));
        System.out.println("PASS " + mode);
    }

    public static void main(String[] args) throws Exception {
        Platform.startup(() -> {});
        try {
            int failures = 0;
            for (Mode mode : Mode.values()) {
                try {
                    run(mode);
                } catch (Exception | AssertionError error) {
                    failures++;
                    error.printStackTrace();
                }
            }
            check(failures == 0, "failed cases: " + failures);
        } finally {
            ThreadPoolManager.getInstance().shutdown();
            Platform.exit();
        }
    }
}