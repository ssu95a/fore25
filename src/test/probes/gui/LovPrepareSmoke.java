import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;

import ru.inversion.dataset.mark.OARowIDMarkable;
import ru.inversion.dataset.SQLDataSet;
import ru.inversion.dataset.XXIDataSet;
import ru.inversion.fx.app.BaseApp;
import ru.inversion.fx.app.service.ViewPrefAppService;
import ru.inversion.fx.form.AbstractBaseController.FormReturnEnum;
import ru.inversion.fx.form.controls.ICustomValueControl;
import ru.inversion.fx.form.controls.JInvLongField;
import ru.inversion.fx.form.lov.JInvEntityLov;
import ru.inversion.fx.form.lov.JInvLOV;
import ru.inversion.fx.form.lov.JInvLOVChoiceDialog;
import ru.inversion.fx.form.lov.JInvLOVChoiceDialogMarkable;
import ru.inversion.fx.form.lov.PLovMarkableParam;
import ru.inversion.fx.form.lov.PLovParam;
import ru.inversion.fx.form.lov.ViewLovController;

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.List;

public final class LovPrepareSmoke {
    private static final class App extends BaseApp {
        static void install() { g_app = new App(); }
        @Override public ViewPrefAppService getViewPrefService() {
            return new ViewPrefAppService();
        }
    }
    public static void main(String[] args) throws Exception {
        var test = new FutureTask<Void>(() -> {
            if (args.length == 0) run();
            else if (args[0].startsWith("entity-")) entity(args[0]);
            else if (args[0].startsWith("markable-")) markable(args[0]);
            else scalar(args[0]);
            return null;
        });
        Platform.startup(() -> Platform.runLater(test));
        try {
            test.get(15, TimeUnit.SECONDS);
        } finally {
            Platform.exit();
        }
    }

    private static void run() {
        App.install();
        var lov = new JInvEntityLov<LovStockCheckSmoke.Row, String>(
                LovStockCheckSmoke.Row.class, "ID", LovStockCheckSmoke.Row::getId);
        var old = new LovStockCheckSmoke.Row();
        old.setId("old");
        old.setTitle("old title");
        var next = new LovStockCheckSmoke.Row();
        next.setId("next");
        next.setTitle("next title");
        var first = new SimpleStringProperty();
        var last = new SimpleStringProperty();
        var calls = new int[2];
        lov.bindProperty(first, row -> { calls[0]++; return row.getTitle(); });
        lov.bindProperty(last, row -> {
            calls[1]++;
            if (row == next) {
                throw new IllegalArgumentException("projection rejected");
            }
            return row.getTitle();
        });
        lov.setEntityValue(old);
        var reports = new int[1];
        Thread.currentThread().setUncaughtExceptionHandler((thread, failure) -> reports[0]++);
        boolean rejected = false;
        try {
            lov.setEntityValue(next);
        } catch (RuntimeException failure) {
            rejected = true;
        }
        System.out.printf("row=%s scalar=%s first=%s last=%s calls=%d/%d reports=%d rejected=%s%n",
                lov.getEntityValue().getId(), lov.getValue(), first.get(), last.get(),
                calls[0], calls[1], reports[0], rejected);
        if (!rejected || lov.getEntityValue() != old || !"old".equals(lov.getValue())
                || !"old title".equals(first.get()) || !"old title".equals(last.get())
                || calls[0] != 2 || calls[1] != 2) {
            throw new AssertionError("Unexpected publication state");
        }
    }

    private static void entity(String mode) throws Exception {
        App.install();
        var lov = new JInvEntityLov<LovStockCheckSmoke.Row, String>(
                LovStockCheckSmoke.Row.class, "ID", LovStockCheckSmoke.Row::getId);
        var old = new LovStockCheckSmoke.Row();
        old.setId("old");
        old.setTitle("old title");
        var next = new LovStockCheckSmoke.Row();
        next.setId("next");
        next.setTitle("next title");
        lov.setEntityValue(old);
        var first = new Label("before");
        var last = new SimpleStringProperty("before");
        var changes = new int[1];
        first.textProperty().addListener((o, a, b) -> changes[0]++);
        lov.bindControl(first, row -> { throw new AssertionError("replaced binding ran"); });
        lov.bindControl(first, LovStockCheckSmoke.Row::getTitle);
        lov.bindProperty(last, LovStockCheckSmoke.Row::getTitle);
        var calls = new int[1];
        switch (mode) {
            case "entity-projection" -> lov.setValueCallback(row -> { throw new IllegalArgumentException("projection"); });
            case "entity-control" -> lov.bindControl(new DatePicker(), row -> "invalid-date");
            case "entity-callback" -> lov.bindControl(new Label(), row -> {
                throw new IllegalArgumentException("control callback");
            });
            case "entity-bound" -> last.bind(new SimpleStringProperty("before"));
            case "entity-stock-field-bound" -> {
                var field = new JInvLongField();
                field.valueProperty().bind(new SimpleObjectProperty<>(7L));
                lov.bindControl(field, row -> "8");
            }
            case "entity-custom-field" -> {
                var field = new JInvLongField() {
                    @Override public void setValue(Long value) {
                        if (!Long.valueOf(8).equals(value)) throw new AssertionError("typed conversion");
                        calls[0]++;
                    }
                };
                field.valueProperty().bind(new SimpleObjectProperty<>(7L));
                lov.bindControl(field, row -> "8");
            }
            case "entity-unsupported" -> lov.bindControl(new Pane(), row -> "unsupported");
            case "entity-choice" -> lov.bindProperty(last, row -> { throw new IllegalArgumentException("choice"); });
            case "entity-mutation" -> lov.bindProperty(last, row -> {
                lov.unBindControl(first);
                calls[0]++;
                return row.getTitle();
            });
            case "entity-apply" -> lov.bindControl(new ICustomValueControl<Object>() {
                @Override public Object getCustomValue() { return null; }
                @Override public void setCustomValue(Object value) {
                    calls[0]++;
                    throw new IllegalStateException("custom setter");
                }
            }, LovStockCheckSmoke.Row::getTitle);
            case "entity-success", "entity-raw" -> lov.bindProperty(last, row -> {
                calls[0]++;
                return row.getTitle();
            });
            default -> throw new AssertionError(mode);
        }
        boolean rejected = false;
        var callbacks = new ArrayList<Boolean>();
        try {
            if (mode.equals("entity-choice")) {
                var complete = JInvEntityLov.class.getDeclaredMethod("choiceResult", boolean.class,
                        Object.class, BiConsumer.class);
                complete.setAccessible(true);
                BiConsumer<Boolean, Object> callback = (accepted, source) -> callbacks.add(accepted);
                complete.invoke(lov, true, next, callback);
            } else if (mode.equals("entity-raw")) {
                var property = lov.entityValueProperty();
                property.set(next);
                if (property != lov.entityValueProperty()) throw new AssertionError("property identity");
            } else {
                lov.setEntityValue(next);
            }
        } catch (RuntimeException | InvocationTargetException failure) {
            rejected = true;
        }
        System.out.printf("%s row=%s scalar=%s first=%s last=%s changes=%d callbackCalls=%d completion=%s rejected=%s%n",
                mode, lov.getEntityValue().getId(), lov.getValue(), first.getText(), last.get(), changes[0],
                calls[0], callbacks, rejected);
        boolean success = mode.equals("entity-success") || mode.equals("entity-raw")
                || mode.equals("entity-custom-field");
        boolean applied = mode.equals("entity-apply");
        if (rejected == success || lov.getEntityValue() != (success || applied ? next : old)
                || !lov.getValue().equals(success || applied ? "next" : "old")
                || !first.getText().equals(success || applied ? "next title" : "before")
                || !last.get().equals(success ? "next title" : "before")
                || changes[0] != (success || applied ? 1 : 0)
                || calls[0] != (success || applied || mode.equals("entity-mutation") ? 1 : 0)
                || !callbacks.isEmpty()) {
            throw new AssertionError("Unexpected entity publication state");
        }
    }

    private static void scalar(String mode) throws Exception {
        App.install();
        var lov = new JInvLOV();
        var first = new SimpleStringProperty("before");
        lov.addColumn("ID", mode.equals("primary") ? Long.class : String.class, "ID", 0,
                mode.equals("primary") ? null : first);
        lov.addColumn("DEPENDENT", mode.equals("primary") ? String.class : Long.class, "Dependent", 80,
                mode.equals("primary") ? first : new SimpleObjectProperty<>());
        var paramType = PLovParam.class;
        var constructor = paramType.getDeclaredConstructor(lov.getClass(), String.class);
        constructor.setAccessible(true);
        var param = constructor.newInstance(lov, "");
        var controller = new JInvLOVChoiceDialog();
        controller.setDataObject(param);
        boolean good = mode.startsWith("scalar-");
        if (good) lov.addColumn("DUPLICATE", String.class, "Duplicate", 80, first);
        Object[] selection = good
                ? new Object[]{null, 8L, "last write"}
                : new Object[] {"invalid-long", mode.equals("primary") ? "changed" : "invalid-long"};
        var rows = new SQLDataSet<Object[]>() {
            @Override public boolean isEmpty() { return false; }
            @Override public Object[] getCurrentRow() { return selection; }
        };
        setField(controller.getClass(), controller, "dataSet", rows);
        var parent = ViewLovController.class;
        setField(parent, controller, "paramObject", param);
        setField(parent, controller, "lov", lov);
        var onOK = parent.getDeclaredMethod("onOK");
        onOK.setAccessible(true);
        var resultType = FormReturnEnum.class;
        var complete = lov.getClass().getDeclaredMethod("completeChoice", resultType, paramType,
                BiConsumer.class);
        complete.setAccessible(true);
        var callbacks = new ArrayList<Boolean>();
        BiConsumer<Boolean, Object> callback = (accepted, source) -> callbacks.add(accepted);
        boolean rejected = false;
        try {
            if ((boolean) onOK.invoke(controller)) {
                if (good && !"before".equals(first.get())) {
                    throw new AssertionError("onOK wrote a target before accepted completion");
                }
                if (mode.equals("scalar-stale")) selection[2] = "changed";
                var outcome = mode.equals("scalar-cancel")
                        ? FormReturnEnum.RET_CANCEL
                        : FormReturnEnum.RET_OK;
                complete.invoke(lov, outcome,
                        param, callback);
            }
        } catch (InvocationTargetException failure) {
            System.out.println("failure=" + failure.getCause());
            rejected = true;
        }
        System.out.printf("mode=%s first=%s scalar=%s callbacks=%s rejected=%s%n",
                mode, first.get(), lov.getValue(), callbacks, rejected);
        boolean success = mode.equals("scalar-success");
        boolean cancel = mode.equals("scalar-cancel");
        if (rejected == (success || cancel) || !(success ? "last write" : "before").equals(first.get())
                || lov.getValue() != null || !callbacks.equals(success ? List.of(true)
                        : cancel ? List.of(false) : List.of())) {
            throw new AssertionError("Unexpected publication state");
        }
    }

    private static void markable(String mode) throws Exception {
        App.install();
        var type = Class.forName("ru.inversion.fx.form.controls.filter.impl.ChoiceFilterController$JInvLOVMarkable");
        var constructor = type.getDeclaredConstructor(Class.class);
        constructor.setAccessible(true);
        var rowType = OARowIDMarkable.class;
        var lov = (JInvLOV) constructor.newInstance(rowType);
        lov.setValue(7L);
        var first = new SimpleStringProperty("before");
        lov.addColumn("ID", String.class, "ID", 80, first);
        boolean invalid = mode.equals("markable-invalid");
        lov.addColumn("LATE", Long.class, "Late", 80, new SimpleObjectProperty<>());
        var param = markableParameter(rowType, lov);
        var controller = new JInvLOVChoiceDialogMarkable<
                OARowIDMarkable>();
        controller.setDataObject(param);
        var row = new OARowIDMarkable();
        row.setData(new Object[]{"selected", invalid ? "invalid-long" : 8L});
        var rows = new XXIDataSet<OARowIDMarkable>() {
            @Override public boolean isEmpty() { return mode.equals("markable-empty"); }
            @Override public OARowIDMarkable getCurrentRow() { return row; }
            @Override public Long getMarkerID() { return 13L; }
        };
        setField(controller.getClass(), controller, "dataSet", rows);
        setField(controller.getClass(), controller, "paramObject", param);
        var parent = ViewLovController.class;
        setField(parent, controller, "paramObject", param);
        setField(parent, controller, "lov", lov);
        var onOK = parent.getDeclaredMethod("onOK");
        onOK.setAccessible(true);
        var resultType = FormReturnEnum.class;
        var terminal = type.getDeclaredMethod("completeChoice", resultType,
                PLovMarkableParam.class, BiConsumer.class);
        terminal.setAccessible(true);
        var outcomes = new ArrayList<Boolean>();
        BiConsumer<Boolean, Object> callback = (accepted, source) -> outcomes.add(accepted);
        boolean rejected = false;
        try {
            if (!(boolean) onOK.invoke(controller) || !"before".equals(first.get()) || !Long.valueOf(7).equals(lov.getValue())) {
                throw new AssertionError("markable OK must stage return");
            }
            terminal.invoke(lov, FormReturnEnum.RET_OK, param, callback);
        } catch (InvocationTargetException failure) {
            System.out.println("failure=" + failure.getCause());
            rejected = true;
        }
        System.out.printf("%s marker=%s first=%s completion=%s rejected=%s%n",
                mode, lov.getValue(), first.get(), outcomes, rejected);
        if (rejected != invalid || !Long.valueOf(invalid ? 7 : 13).equals(lov.getValue())
                || !(invalid || mode.equals("markable-empty") ? "before" : "selected").equals(first.get())
                || !outcomes.equals(invalid ? List.of() : List.of(true))) {
            throw new AssertionError("Unexpected markable publication state");
        }
    }

    @SuppressWarnings("unchecked")
    private static PLovMarkableParam<OARowIDMarkable> markableParameter(
            Class<OARowIDMarkable> rowType, JInvLOV lov) throws Exception {
        try {
            var constructor = PLovMarkableParam.class.getConstructor(Class.class, JInvLOV.class,
                    String.class, boolean.class);
            return constructor.newInstance(rowType, lov, "", true);
        } catch (NoSuchMethodException baseline) {
            return new PLovMarkableParam<>(rowType, lov, "");
        }
    }

    private static void setField(Class<?> type, Object owner, String name, Object value) throws Exception {
        var field = type.getDeclaredField(name);
        field.setAccessible(true);
        field.set(owner, value);
    }
}
