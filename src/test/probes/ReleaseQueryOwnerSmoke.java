import java.util.List;
import java.util.concurrent.*;
import javafx.application.Platform;
import javafx.scene.control.TableView;
import ru.inversion.dataset.IDataSetNavigationListener;
import ru.inversion.dataset.fx.DSFXAdapter;
import ru.inversion.fx.app.ThreadPoolManager;

public class ReleaseQueryOwnerSmoke extends ReleaseQuerySmoke {
    static class Source extends Rows {
        int added, removed;
        Runnable adding, removing;
        @Override public void addNavigationListener(IDataSetNavigationListener<String> listener) {
            super.addNavigationListener(listener);
            added++;
            if (adding != null) adding.run();
        }
        @Override public void removeNavigationListener(IDataSetNavigationListener<String> listener) {
            super.removeNavigationListener(listener);
            removed++;
            if (removing != null) removing.run();
        }
    }

    static void reject(Source rows, TableView<String> table) {
        int before = rows.added;
        try {
            DSFXAdapter.bind(rows, table, null, false);
            throw new AssertionError("second bind accepted");
        } catch (IllegalStateException expected) {
            if (rows.added != before) throw new AssertionError("rejected source touched");
        } catch (Exception ex) { throw new AssertionError(ex); }
    }

    static void bind(Source rows, TableView<String> table) {
        try { DSFXAdapter.bind(rows, table, null, false); }
        catch (Exception ex) { throw new AssertionError(ex); }
    }

    static Runnable exercise(String mode) throws Exception {
        var rows = new Source();
        var next = new Source();
        var table = new TableView<String>();
        var callbacks = new CopyOnWriteArrayList<Boolean>();
        Runnable conflict = () -> reject(next, table);
        if (mode.equals("attach")) rows.adding = conflict;
        if (mode.equals("detach")) rows.removing = conflict;
        if (mode.equals("cleanupFailure")) {
            var owner = DSFXAdapter.bind(rows, table, null, false);
            rows.removing = () -> { throw new IllegalStateException("detach"); };
            try {
                owner.close();
                throw new AssertionError("detach failure swallowed");
            } catch (IllegalStateException ex) {
                if (!"detach".equals(ex.getMessage())) throw ex;
            }
            owner.close();
            conflict.run();
            return () -> {};
        }
        if (mode.equals("reserve")) {
            var owner = new DSFXAdapter<String>();
            rows.adding = () -> { owner.close(); conflict.run(); };
            try {
                owner.bindTable(rows, table, false);
                throw new AssertionError("closed during install");
            } catch (IllegalStateException ex) {
                if (owner.getDataSet() != null) throw ex;
            }
            bind(next, table);
            return () -> {};
        }
        if (mode.equals("failure")) {
            rows.adding = () -> { throw new IllegalStateException("install"); };
            try {
                DSFXAdapter.bind(rows, table, null, false);
                throw new AssertionError("failure swallowed");
            } catch (IllegalStateException ex) {
                if (!"install".equals(ex.getMessage()) || rows.removed != 1) throw ex;
            }
            bind(next, table);
            return () -> {};
        }
        var old = DSFXAdapter.bind(rows, table, null, false);
        try {
            old.bindTable(next, new TableView<>(), false);
            throw new AssertionError("active adapter rebound");
        } catch (IllegalStateException expected) {
            if (next.added != 0) throw new AssertionError("repeat touched source");
        }
        var items = table.getItems();
        var actions = old.getActionMap();
        var columns = List.copyOf(table.getColumns());
        rows.setCurrentRowNum(1);
        switch (mode) {
            case "same", "other" -> {
                reject(mode.equals("same") ? rows : next, table);
                if (old.getDataSet() != rows || old.getActionMap() != actions || table.getItems() != items
                        || !columns.equals(table.getColumns()) || rows.getCurrentRowNum() != 1
                        || rows.removed != 0 || table.getProperties().get(DSFXAdapter.PROPERTY_DATA_SET_ADAPTER) != old)
                    throw new AssertionError("changed owner");
            }
            case "nested" -> rows.nested = () -> { old.close(); bind(next, table); };
            case "selection" -> {
                table.getSelectionModel().select(1);
                table.getSelectionModel().selectedIndexProperty().addListener((p, before, after) -> {
                    if (after.intValue() == -1) { old.close(); bind(next, table); }
                });
            }
        }
        var field = DSFXAdapter.class.getDeclaredField("DATA_SET_LOCK");
        field.setAccessible(true);
        synchronized (field.get(old)) {
            old.executeQuery((ok, error) -> callbacks.add(ok), listener(), !mode.equals("nested"), true);
            switch (mode) {
                case "worker", "repeat" -> {
                    CompletableFuture.runAsync(old::close).get(4, TimeUnit.SECONDS);
                    if (mode.equals("repeat")) old.close();
                    conflict.run();
                }
                case "close", "detach", "attach" -> { old.close(); bind(next, table); }
            }
        }
        return () -> {
            boolean live = List.of("same", "other", "live").contains(mode);
            if (mode.equals("worker") || mode.equals("repeat")) bind(next, table);
            if (!rows.flags.equals(live || mode.equals("nested") ? List.of(true) : List.of())
                    || !callbacks.equals(live ? List.of(true) : List.of()))
                throw new AssertionError(mode + " queries=" + rows.flags + " callbacks=" + callbacks);
            Object current = table.getProperties().get(DSFXAdapter.PROPERTY_DATA_SET_ADAPTER);
            old.close();
            if (!live && (current == null || current != table.getProperties().get(DSFXAdapter.PROPERTY_DATA_SET_ADAPTER)))
                throw new AssertionError("stale close removed current owner");
            try {
                old.bindTable(rows, new TableView<>(), false);
                throw new AssertionError("closed adapter rebound");
            } catch (IllegalStateException expected) {
                // Terminal close.
            } catch (Exception ex) { throw new AssertionError(ex); }
            if (!live && (next.added != 1 || next.removed != 0 || rows.removed != 1
                    || table.getProperties().get(DSFXAdapter.PROPERTY_DATA_SET_ADAPTER) == old))
                throw new AssertionError(mode + " stale cleanup");
        };
    }

    public static void main(String[] args) throws Exception {
        var dispatch = new FutureTask<Runnable>(() -> exercise(args[0]));
        Platform.startup(dispatch);
        try {
            Runnable verify;
            try {
                verify = dispatch.get(10, TimeUnit.SECONDS);
            } finally {
                ThreadPoolManager.getInstance().shutdown();
            }
            var check = new FutureTask<Void>(verify, null);
            Platform.runLater(check);
            check.get(10, TimeUnit.SECONDS);
            System.out.println("PASS " + args[0]);
        } finally {
            Platform.exit();
        }
    }
}
