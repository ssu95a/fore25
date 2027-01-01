package ru.inversion.dataset.fx;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import ru.inversion.fx.form.controls.JInvTable;
import ru.inversion.fx.form.controls.filter.JInvFilterToolBar;
import javafx.collections.MapChangeListener;
import javafx.scene.control.TableView;
import ru.inversion.dataset.*;
import ru.inversion.fx.app.ThreadPoolManager;
import ru.inversion.fx.form.StateEnum;

import static ru.inversion.dataset.fx.ExclusiveQuerySmoke.*;

/** Standalone, unshown FX tests. All scheduling barriers are test-only. */
public final class TableOwnershipSmoke {
    private static final String KEY = DSFXAdapter.PROPERTY_DATA_SET_ADAPTER;

    static final class Rows extends ArrayDataSet<String> {
        int added;
        Runnable onAdd;
        boolean registered, rolledBack, failAfterAdd;
        final IllegalStateException failure = new IllegalStateException("late registration failure");
        Rows() {
            super(String.class, new DataSetObservableList<>(), false);
            getRows().addAll(List.of("a", "b", "c"));
            setCurrentRowNum(0);
        }

        @Override public void addNavigationListener(IDataSetNavigationListener<String> l) {
            added++;
            if (onAdd != null) onAdd.run();
            super.addNavigationListener(l);
            registered = true;
            if (failAfterAdd) throw failure;
        }

        @Override public void removeNavigationListener(IDataSetNavigationListener<String> l) {
            super.removeNavigationListener(l);
            rolledBack = registered;
            registered = false;
        }

        @Override public void addRowListener(IDataSetRowListener<String> l) {
            added++;
            super.addRowListener(l);
        }

        @Override public void addDataSetListener(IDataSetListener l) {
            added++;
            super.addDataSetListener(l);
        }
    }

    final TableView<String> view = new TableView<>();
    final DSFXAdapter<String> first = new DSFXAdapter<>();
    final DSFXAdapter<String> next = new DSFXAdapter<>();
    final Rows other = new Rows();
    final List<Throwable> errors = new CopyOnWriteArrayList<>();
    final AtomicInteger releases = new AtomicInteger();
    int itemChanges;
    int newOwnerChanges;
    boolean handoff;
    Rows watchRollback;

    TableOwnershipSmoke() {
        view.itemsProperty().addListener(obs -> itemChanges++);
        view.getProperties().addListener((MapChangeListener<Object,Object>) change -> {
            if (KEY.equals(change.getKey()) && change.getValueRemoved() == first) {
                try {
                    check(Platform.isFxApplicationThread(), "marker thread");
                    releases.incrementAndGet();
                    for (String name : List.of("selectionIndex", "selectionListener", "keyPressFilter",
                            "keyReleaseHandler", "mouseRefreshFilter", "swappingScrollBinding")) {
                        var field = DSFXAdapter.class.getDeclaredField(name);
                        field.setAccessible(true);
                        check(field.get(first) == null, "early marker release: " + name);
                    }
                    if (watchRollback != null)
                        check(watchRollback.rolledBack && !watchRollback.registered, "marker before rollback");
                    if (handoff) rebind();
                } catch (Throwable ex) {
                    errors.add(ex);
                }
            }
        });
    }

    void bind(DSFXAdapter<String> adapter, IDataSet<String> data) {
        try {
            adapter.bindTable(data, view, false);
        } catch (RuntimeException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new AssertionError(ex);
        }
    }

    void refuse(DSFXAdapter<String> adapter) {
        var items = view.getItems();
        var selection = view.getSelectionModel();
        int index = selection.getSelectedIndex();
        int changes = itemChanges;
        var source = adapter.getDataSet();
        try {
            bind(adapter, other);
            throw new AssertionError("bind accepted");
        } catch (IllegalStateException expected) {
            check(adapter.getDataSet() == source && other.added == 0, "source side effects");
            check(view.getProperties().get(KEY) == first && view.getItems() == items
                    && changes == itemChanges && view.getSelectionModel() == selection
                    && selection.getSelectedIndex() == index && releases.get() == 0, "table side effects");
        }
    }

    void rebind() {
        check(errors.isEmpty() && releases.get() == 1, "cleanup " + errors);
        check(!view.getProperties().containsKey(KEY), "marker retained");
        bind(next, other);
        // Equal rows may preserve the previous selection across setItems.
        view.getSelectionModel().clearSelection();
        view.getSelectionModel().select(1);
        view.getSelectionModel().selectedIndexProperty().addListener(obs -> newOwnerChanges++);
        view.getItems().addListener((javafx.beans.InvalidationListener) obs -> newOwnerChanges++);
        view.itemsProperty().addListener(obs -> newOwnerChanges++);
        first.close();
        verifyNewOwner();
    }

    void verifyNewOwner() {
        check(view.getProperties().get(KEY) == next && view.getItems() == other.getRows()
                && view.getSelectionModel().getSelectedIndex() == 1 && other.getCurrentRowNum() == 1
                && newOwnerChanges == 0 && other.added == 3 && releases.get() == 1 && errors.isEmpty(), "new owner " + errors);
    }

    void idle(String mode) {
        Rows rows = new Rows();
        if (mode.equals("nested")) rows.onAdd = () -> refuse(next);
        bind(first, rows);
        view.getSelectionModel().clearAndSelect(1);
        if (mode.equals("bind")) {
            refuse(first);
            refuse(next);
            view.getSelectionModel().clearAndSelect(2);
            check(rows.getCurrentRowNum() == 2, "lost listener");
        }
        // Both notifications remain queued until this FX turn returns.
        rows.setCurrentRowNum(0);
        first.refreshRow(0);
        if (mode.equals("pending")) {
            // Complete the non-FX close while FX delivery is still queued.
            CompletableFuture.runAsync(first::close).orTimeout(5, TimeUnit.SECONDS).join();
            check(first.getDataSet() == null, "source still attached");
            refuse(next);
            first.close();
            refuse(next);
        } else {
            handoff = mode.equals("stale");
            first.close();
            if (!handoff) rebind();
        }
    }

    void worker(Mode mode) throws Exception {
        var rows = new DataSetObservableList<String>();
        var source = new Source(rows);
        var run = new Run(mode);
        var form = new Form();
        source.run = run;
        try {
            fx(() -> {
                bind(first, source);
                check(first.executeExclusiveQuery(form, failure -> {
                    run.callbacks++;
                    if (!Platform.isFxApplicationThread() || !run.finished || rows.isSuspended()
                            || form.getState() != StateEnum.ACTIVE || source.removals != 1
                            || releases.get() != 1 || view.getItems() == rows)
                        run.result.completeExceptionally(new AssertionError("early completion"));
                    else run.result.complete(failure);
                }), "admission");
            });
            await(run.cleanup);
            fx(() -> {
                refuse(first);
                refuse(next);
                first.close();
                first.close();
                refuse(next);
                check(source.removals == 0 && !run.result.isDone(), "concurrent cleanup");
            });
        } finally {
            run.release.countDown();
        }
        check(run.result.get(10, TimeUnit.SECONDS) == (mode == Mode.ERROR ? run.error : null), "error identity");
        fx(() -> {
            rebind();
            check(source.violations.get() == 0 && source.removals == 1 && run.callbacks == 1, "duplicate cleanup");
        });
    }

    void registrationClose(boolean fail) {
        var rows = new Rows();
        rows.onAdd = () -> {
            first.refreshRow(0);
            first.close();
            first.close();
            refuse(next);
        };
        handoff = true;
        watchRollback = rows;
        rows.failAfterAdd = fail;
        try {
            bind(first, rows);
            throw new AssertionError("closed installation succeeded");
        } catch (IllegalStateException expected) {
            check(!fail || expected == rows.failure, "registration error lost");
        }
        check(rows.rolledBack && !rows.registered && first.getDataSet() == null, "rollback");
        first.close();
        rows.setCurrentRowNum(2);
        verifyNewOwner();
    }

    private static BooleanProperty marks(DSFXAdapter<String> adapter) throws ReflectiveOperationException {
        var field = DSFXAdapter.class.getDeclaredField("savePrevMarkedRowsProperty");
        field.setAccessible(true);
        return (BooleanProperty) field.get(adapter);
    }

    void toolbar() {
        class Table extends JInvTable<String> {
            JInvFilterToolBar<String> current = new JInvFilterToolBar<>();
            @Override public JInvFilterToolBar<String> getFilterToolbar() { return current; }
        }
        var table = new Table();
        var original = table.current;
        var selected = original.savePrevMarkedRowsProperty();
        try {
            first.bindTable(new Rows(), table, true);
            var old = marks(first);
            old.set(false);
            check(!selected.get(), "missing initial binding");
            selected.set(true);
            check(old.get(), "missing reverse binding");
            table.current = new JInvFilterToolBar<>();
            var detachedAtRelease = new AtomicInteger();
            table.getProperties().addListener((MapChangeListener<Object,Object>) event -> {
                if (KEY.equals(event.getKey()) && event.getValueRemoved() == first) {
                    old.set(false);
                    if (selected.get()) detachedAtRelease.incrementAndGet();
                    old.set(true);
                }
            });
            first.close();
            table.current = original;
            next.bindTable(other, table, true);
            var current = marks(next);
            first.close();
            old.set(false);
            check(selected.get() && current.get(), "old adapter changed new toolbar");
            check(detachedAtRelease.get() == 1, "binding still present at marker removal");
            selected.set(false);
            selected.set(true);
            check(current.get() && !old.get(), "toolbar changed retired adapter");
            current.set(false);
            check(!selected.get(), "new binding lost");
        } catch (Exception ex) {
            throw new AssertionError(ex);
        } finally {
            first.close();
            next.close();
        }
    }

    static void scenario(String mode) throws Exception {
        var task = new FutureTask<>(TableOwnershipSmoke::new);
        Platform.runLater(task);
        var probe = task.get(10, TimeUnit.SECONDS);
        if (mode.equals("toolbar")) {
            fx(probe::toolbar);
            System.out.println("PASS toolbar");
            return;
        }
        if (mode.startsWith("registration")) fx(() -> probe.registrationClose(mode.endsWith("Error")));
        else if (mode.equals("success") || mode.equals("error"))
            probe.worker(mode.equals("success") ? Mode.SUCCESS : Mode.ERROR);
        else fx(() -> probe.idle(mode));
        if (mode.equals("pending")) fx(probe::rebind);
        fx(() -> {
            probe.verifyNewOwner();
            probe.next.close();
        });
        System.out.println("PASS " + mode);
    }

    public static void main(String[] args) throws Exception {
        Platform.startup(() -> {});
        try {
            var failures = new ArrayList<Throwable>();
            for (String mode : List.of("bind", "nested", "pending", "stale", "success", "error",
                    "registrationClose", "registrationError", "toolbar")) {
                try {
                    scenario(mode);
                } catch (Exception | AssertionError ex) {
                    failures.add(ex);
                    ex.printStackTrace();
                }
            }
            check(failures.isEmpty(), failures.toString());
        } finally {
            ThreadPoolManager.getInstance().shutdown();
            Platform.exit();
        }
    }
}