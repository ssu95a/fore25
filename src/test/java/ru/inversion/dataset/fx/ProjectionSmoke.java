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

    public static void main(String[] args) throws Exception {
        Platform.startup(() -> Platform.setImplicitExit(false));
        try {
            switch (args[0]) {
                case "failure", "table" -> fx(() -> failure(args[0].equals("table")));
                default -> throw new AssertionError(args[0]);
            }
            System.out.println("PASS " + args[0]);
        } finally {
            Platform.exit();
        }
    }
}
