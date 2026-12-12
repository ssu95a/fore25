package ru.inversion.dataset.fx;

import java.util.*;
import java.util.concurrent.*;
import javafx.application.Platform;
import javafx.scene.control.*;
import ru.inversion.dataset.*;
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

    public static void main(String[] args) throws Exception {
        Platform.startup(() -> Platform.setImplicitExit(false));
        try {
            switch (args[0]) {
                case "failure", "table" -> fx(() -> failure(args[0].equals("table")));
                case "owner", "radio", "nested" -> fx(() -> owner(args[0]));
                case "callback", "setter", "queued", "fifo" -> events(args[0]);
                case "metadata", "detach" -> fx(() -> metadata(args[0].equals("detach")));
                default -> throw new AssertionError(args[0]);
            }
            System.out.println("PASS " + args[0]);
        } finally {
            Platform.exit();
        }
    }
}
