package ru.inversion.dataset.fx;

import java.util.*;
import java.util.concurrent.*;
import javafx.application.Platform;
import javafx.scene.control.*;
import ru.inversion.dataset.*;
import ru.inversion.tds.*;
import ru.inversion.fx.form.controls.treetableex.*;
import ru.inversion.fx.form.controls.*;

@SuppressWarnings({"unchecked", "deprecation", "rawtypes"})
public class ProjectionSmoke {
    static class Rows extends ArrayDataSet<String> {
        Rows() {
            super(String.class, new ArrayList<>(List.of("A", "B", "C")), false);
            setCurrentRowNum(0);
        }
    }

    static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    static void fx(Runnable action) throws Exception {
        var task = new FutureTask<Void>(action, null);
        Platform.runLater(task);
        task.get(10, TimeUnit.SECONDS);
    }

    static void failure(boolean table) {
        var rows = new Rows() {
            boolean attached;
            @Override public void addNavigationListener(IDataSetNavigationListener<String> l) {
                super.addNavigationListener(l);
                attached = true;
                throw new IllegalStateException("install");
            }
            @Override public void removeNavigationListener(IDataSetNavigationListener<String> l) {
                super.removeNavigationListener(l);
                attached = false;
            }
        };
        var adapter = table ? new DSFXAdapter<String>() : new DSControlAdapter<String>();
        try {
            if (table) ((DSFXAdapter<String>) adapter).bindTable(rows, new TableView<>(), false);
            else adapter.setDataSet(rows);
            throw new AssertionError("no error");
        } catch (Exception e) {
            check("install".equals(e.getMessage()), e.toString());
        }
        check(!rows.attached && adapter.getDataSet() == null, "partial attachment");
    }

    static void owner(String mode) {
        var a = new DSControlAdapter<>(new Rows());
        var b = new DSControlAdapter<>(new Rows());
        var label = new Label();
        Object control = mode.equals("radio") ? new JInvRadioGroup("G", new javafx.scene.layout.VBox()) : label;
        var props = label.getProperties();
        String key = DSFXAdapter.PROPERTY_DATA_SET_ADAPTER;
        if (mode.equals("nested")) {
            props.addListener((javafx.collections.MapChangeListener<Object,Object>) ch -> {
                if (key.equals(ch.getKey()) && ch.getValueAdded() == a)
                    b.bindControl(label, null, row -> row, 0);
            });
        }
        a.bindControl(control, null, row -> row, -1);
        if (!mode.equals("nested")) b.bindControl(control, null, row -> row, 2);
        check(a.getBindedControls().isEmpty(), "former owner");
        a.close();
        check(b.getBindedControls().size() == 1, "new owner");
        if (control == label) {
            check(props.get(key) == b && Controls.getDsAdapterFromControl(label) == null, "typed marker");
            check(!props.containsKey(JInvTableColumn.COLUMN_SHOW_IN_FILTER), "stale F7");
            props.put(JInvTableColumn.COLUMN_SHOW_IN_FILTER, false);
            b.bindControl(label, null, row -> row, -1);
            b.close();
            check(Boolean.FALSE.equals(props.get(JInvTableColumn.COLUMN_SHOW_IN_FILTER)), "borrowed F7");
        } else b.close();
    }

    static class Sink implements ICustomValueControl<String> {
        List<String> writes = new ArrayList<>();
        Runnable action;
        public String getCustomValue() { return writes.isEmpty() ? null : writes.getLast(); }
        public void setCustomValue(String value) {
            writes.add(value);
            if (action != null) action.run();
        }
    }

    static void events(String mode) throws Exception {
        var rows = new Rows();
        var a = new DSControlAdapter<>(rows);
        var first = new Sink();
        var last = new Sink();
        fx(() -> {
            a.bindControl(first, null, row -> {
                if ("B".equals(row) && mode.equals("callback")) rows.setCurrentRowNum(2);
                return row;
            }, 0);
            a.bindControl(last, null, row -> row, 0);
            if (mode.equals("setter")) first.action = () -> { first.action = null; rows.setCurrentRowNum(2); };
            rows.setCurrentRowNum(1);
            if (mode.equals("queued")) a.bindControl(last, null, row -> "new" + row, 0);
            if (mode.equals("fifo") || mode.equals("queued")) rows.setCurrentRowNum(2);
        });
        fx(() -> {});
        fx(() -> {
            var expected = switch (mode) {
                case "fifo" -> List.of("B", "C");
                case "queued" -> List.of("newC");
                default -> List.of("C");
            };
            check(last.writes.equals(expected), "last " + last.writes);
            if (mode.equals("callback")) check(first.writes.equals(expected), "first " + first.writes);
            a.close();
        });
    }

    @javax.persistence.Entity
    public static class Row {
        @javax.persistence.Id @javax.persistence.Column(name = "ID")
        public String getId() { return "id"; }
        public void setId(String id) {}
    }

    static void metadata(boolean detach) {
        var rows = new ArrayDataSet<>(Row.class, new ArrayList<Row>(), false);
        var a = new DSControlAdapter<>(rows) {
            int hooks;
            @Override protected void afterBindControl(Control control, ru.inversion.meta.IEntityProperty<Row, ?> ep,
                                                      javafx.util.Callback<Row, ?> callback) {
                hooks++;
            }
        };
        var label = new Label();
        a.bindControl(label, "id");
        check(a.hooks == 1 && a.getViewContext() == null, "hook or scene");
        try {
            a.bindControl(label, "absent");
            throw new AssertionError("missing field");
        } catch (IllegalArgumentException expected) {
            check(a.getBindedControls().size() == 1, "failed bind replaced control");
        }
        if (detach) a.setDataSet(null);
        try {
            a.setDataSet((IDataSet) new Rows());
            throw new AssertionError("incompatible getter admitted");
        } catch (IllegalArgumentException expected) {
            check(a.getDataSet() == (detach ? null : rows), "source changed");
        }
        a.setDataSet(rows);
        a.close();
    }

    static class Tree extends SQLTreeDataSet<String> {
        Tree() { super(String.class); }
        @Override protected ITreeDataSetItemFactory getItemFactory() {
            return new ITreeDataSetItemFactory() {
                public <P> ITreeDataSetItem<P> createItem(ITreeDataSetItem<P> parent, P value) {
                    return new TreeDataSetItem<>(parent, value, true);
                }
                public <P> ITreeDataSetItem<P> createRootItem(ITreeDataSet<P> ds, P value) {
                    return new TreeDataSetItem<>(ds, value);
                }
            };
        }
        void clearCursor() { clearCurrentItem(); }
    }

    static class Details extends TSControlAdapter<String> {
        Details(Tree rows) { super(rows); }
        int count() { return controlList.size(); }
    }

    static void tree(String mode) throws Exception {
        var rows = new Tree();
        var a = new Details(rows);
        var sink = new Sink();
        rows.createRoot("left", "right");
        var left = rows.getRootList().get(0);
        var right = rows.getRootList().get(1);
        fx(() -> {
            if (mode.equals("treeOwner")) {
                var control = new Label();
                a.bindControl(control, null, x -> x, 0);
                var b = new Details(rows);
                b.bindControl(control, null, x -> x, 0);
                check(a.count() == 0 && b.count() == 1, "two tree owners");
                b.close();
            }
            a.bindControl(sink, null, x -> {
                if (mode.equals("treeCallback")) a.close();
                return x;
            }, 0);
            rows.setCurrentItem(left);
            switch (mode) {
                case "treeClose" -> CompletableFuture.runAsync(a::close).join();
                case "treeOther" -> right.setValue("wrong");
                case "treeUpdate" -> left.setValue("changed");
                case "treeNull" -> rows.clearCursor();
                case "treeRebind" -> a.bindControl(sink, null, x -> "late", 0);
            }
        });
        fx(() -> {
            List<String> expected = switch (mode) {
                case "treeClose", "treeCallback", "treeRebind" -> List.of();
                case "treeUpdate" -> List.of("left", "changed");
                case "treeNull" -> Arrays.asList("left", null);
                default -> List.of("left");
            };
            check(sink.writes.equals(expected), "tree " + sink.writes);
            a.close();
            a.close();
            check(a.count() == 0 && rows.getRootList().size() == 2, "cleanup");
        });
    }

    static void selection(boolean retire) throws Exception {
        var rows = new SQLTreeDataSet<Row>(Row.class) {
            @Override protected ITreeDataSetItemFactory getItemFactory() {
                return new ITreeDataSetItemFactory() {
                    public <P> ITreeDataSetItem<P> createItem(ITreeDataSetItem<P> parent, P value) {
                        throw new UnsupportedOperationException();
                    }
                    public <P> ITreeDataSetItem<P> createRootItem(ITreeDataSet<P> ds, P value) {
                        return new TreeViewItemAdapter<>(ds, value);
                    }
                };
            }
        };
        rows.createRoot(new Row());
        var item = (TreeViewItemAdapter<Row>) rows.getRootList().getFirst();
        var view = new CompletableFuture<JInvTreeTableEx<Row>>();
        var adapter = new CompletableFuture<TSFXAdapter<Row>>();
        fx(() -> {
            var v = new JInvTreeTableEx<Row>();
            view.complete(v);
            var a = TSFXAdapter.<Row>newBuilder().treeTable(v).treeDataSet(rows)
                    .markMode(TSFXAdapter.ItemMarkMode.NONE).bind();
            adapter.complete(a);
            v.getRoot().getChildren().add(item);
            v.getRoot().setExpanded(true);
            rows.setCurrentItem(item);
            if (retire) a.close();
        });
        fx(() -> {
            var v = view.join();
            check(v.getSelectionModel().getSelectedItem() == (retire ? null : item), "selection");
            adapter.join().close();
            check(!v.getProperties().containsKey(DSFXAdapter.PROPERTY_DATA_SET_ADAPTER), "tree marker");
        });
    }

    static void cross() {
        var label = new Label();
        var ds = new DSControlAdapter<>(new Rows());
        var ts = new Details(new Tree());
        ds.bindControl(label, null, x -> x, -1);
        ts.bindControl(label, null, x -> x, 0);
        check(ds.getBindedControls().isEmpty(), "DS retained");
        ds.bindControl(label, null, x -> x, 0);
        check(ts.count() == 0, "TS retained");
        ts.close();
        ds.close();
    }

    static void tableLifecycle(String mode) throws Exception {
        var rows = new Rows();
        var a = new DSFXAdapter<String>();
        var v = new CompletableFuture<TableView<String>>();
        var b = new DSFXAdapter<String>();
        fx(() -> {
            var view = new TableView<String>();
            v.complete(view);
            if (mode.equals("installClose")) view.itemsProperty().addListener(obs -> a.close());
            try {
                a.bindTable(rows, view, false);
                if (mode.equals("installClose")) throw new AssertionError("closed bind succeeded");
                rows.setCurrentRowNum(1);
                if (mode.equals("replaceView")) {
                    a.close();
                    b.bindTable(new Rows(), view, false);
                }
            } catch (IllegalStateException ex) {
                if (!mode.equals("installClose") || a.getDataSet() != null) throw ex;
            } catch (Exception ex) {
                throw new AssertionError(ex);
            }
        });
        fx(() -> {
            var view = v.join();
            check(view.getSelectionModel().getSelectedIndex() == (mode.equals("position") ? 1 : -1),
                    "stale table position " + view.getSelectionModel().getSelectedIndex());
            a.close();
            if (mode.equals("replaceView")) check(Controls.getDsAdapterFromControl(view) == (Object) b, "replacement");
            b.close();
            check(Controls.getDsAdapterFromControl(view) == null, "table marker");
        });
    }

    static void plainLabel() {
        var rows = new ArrayDataSet<>(Row.class, new ArrayList<Row>(), false);
        var a = new DSFXAdapter<Row>();
        var v = new TableView<Row>();
        v.setTableMenuButtonVisible(true);
        v.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        try {
            a.bindTable(rows, v, false);
            var label = new Label();
            a.bindControl(label, "id");
            check(a.getBindedControls().size() == 1, "plain label");
        } catch (Exception ex) {
            throw new AssertionError(ex);
        } finally {
            a.close();
        }
    }

    public static void main(String[] args) throws Exception {
        Platform.startup(() -> Platform.setImplicitExit(false));
        try {
            switch (args[0]) {
                case "failure", "table" -> fx(() -> failure(args[0].equals("table")));
                case "owner", "radio", "nested" -> fx(() -> owner(args[0]));
                case "callback", "setter", "queued", "fifo" -> events(args[0]);
                case "metadata", "detach" -> fx(() -> metadata(args[0].equals("detach")));
                case "treeOwner", "treeClose", "treeOther", "treeCallback", "treeUpdate",
                     "treeNull", "treeRebind" -> tree(args[0]);
                case "select", "retire" -> selection(args[0].equals("retire"));
                case "cross" -> fx(ProjectionSmoke::cross);
                case "installClose", "position", "replaceView" -> tableLifecycle(args[0]);
                case "label" -> fx(ProjectionSmoke::plainLabel);
                default -> throw new AssertionError(args[0]);
            }
            System.out.println("PASS " + args[0]);
        } finally {
            Platform.exit();
        }
    }
}
