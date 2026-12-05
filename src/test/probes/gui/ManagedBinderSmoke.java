import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.VBox;
import ru.inversion.fx.app.BaseApp;
import ru.inversion.fx.app.property.IAppProperties;
import ru.inversion.fx.app.property.LOCAL_AppProperties;
import ru.inversion.fx.app.property.PropertiesTypeEnum;
import ru.inversion.fx.app.frame.JInvMainFrame.JInvFrameMode;
import ru.inversion.fx.app.service.ViewPrefAppService;
import ru.inversion.fx.form.AbstractBaseController;
import ru.inversion.fx.form.FXEntity;
import ru.inversion.fx.form.FXFormLauncher;
import ru.inversion.fx.form.JInvFXFormController;
import ru.inversion.fx.form.controls.JInvIntegerField;
import ru.inversion.fx.form.controls.JInvTextField;
import ru.inversion.fx.form.property.ForeProperty;
import ru.inversion.fx.form.controls.IValidatableByChangeValueControl;
import ru.inversion.fx.form.controls.IValidatableControl.RequiredStateEnum;
import ru.inversion.fx.form.valid.ValidMan;
import ru.inversion.fx.form.valid.Validator;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ResourceBundle;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

public final class ManagedBinderSmoke {
    private static int checks;

    @Entity
    public static class Bean {
        private Integer first = 7;
        private Integer second = 12;

        @Id @Column(name = "ID")
        public Integer getId() { return 1; }
        public void setId(Integer id) {}
        @Column(name = "FIRST_VALUE")
        public Integer getFirst() { return first; }
        public void setFirst(Integer value) { first = value; }
        @Column(name = "SECOND_VALUE", nullable = false)
        public Integer getSecond() { return second; }
        public void setSecond(Integer value) { second = value; }
    }

    private static final class OfflineApp extends BaseApp {
        static void install() { g_app = new OfflineApp(); }
        @Override public void reportGuiLaunch() {}
        @Override public Stage getPrimaryStage() { return null; }
        @Override public IAppProperties getProperties(PropertiesTypeEnum type) {
            return new LOCAL_AppProperties(this, type) {
                @Override protected Object doLoadProperty(String name) { return null; }
                @Override public void setProperty(String name, Object value) {
                    throw new AssertionError("Unexpected preference write: " + name);
                }
            };
        }
        @Override public ViewPrefAppService getViewPrefService() { return new ViewPrefAppService() {
            @Override public boolean isShowValidatable() { return true; }
            @Override public ru.inversion.fx.form.valid.ValidViewDecorator.LabelStyleEnum getStyleValidLabels() {
                return ru.inversion.fx.form.valid.ValidViewDecorator.LabelStyleEnum.BOLD;
            }
            @Override public JInvFrameMode getFrameMode() { return JInvFrameMode.SDI; }
            @Override public void refreshViewSettingsRoot(Parent root) {}
        }; }
    }

    private static final class Form extends AbstractBaseController<Bean> {
        final FXEntity<Bean> entity = new FXEntity<>(new Bean());
        final JInvIntegerField first;
        final JInvIntegerField second = new JInvIntegerField();
        final VBox root;
        FormModeEnum mode = FormModeEnum.VM_NONE;

        Form() {
            this(new JInvIntegerField());
        }

        Form(JInvIntegerField first) {
            this.first = first;
            root = new VBox(first, second);
            first.setFieldName("first");
            second.setFieldName("first");
        }

        @Override protected boolean isManagedBindingEnabled() { return true; }
        @Override public Parent getContentPane() { return root; }
        @Override public FXEntity<Bean> getFXEntity() { return entity; }
        @Override public FormModeEnum getFormMode() { return mode; }
        @Override public ru.inversion.tc.TaskContext getTaskContext() { return null; }
        void bind() throws Exception { bindControls(); }
    }

    private static void check(boolean condition, String label) {
        if (!condition) {
            throw new AssertionError(label);
        }
        System.out.println("assert " + ++checks + " " + label);
    }

    @Entity
    public static class StringBean {
        private String first = "";
        private String second = "two";
        private boolean rejectFirstWrite;

        @Id @Column(name = "ID")
        public Integer getId() { return 1; }
        public void setId(Integer id) {}
        @Column(name = "FIRST_VALUE")
        public String getFirst() { return first; }
        public void setFirst(String value) {
            if (rejectFirstWrite) {
                throw new IllegalStateException("setter failure");
            }
            first = value;
        }
        @Column(name = "SECOND_VALUE")
        public String getSecond() { return second; }
        public void setSecond(String value) { second = value; }
    }

    private static final class StringForm extends AbstractBaseController<StringBean> {
        final FXEntity<StringBean> entity = new FXEntity<>(new StringBean());
        final JInvTextField first = new JInvTextField();
        final JInvTextField second = new JInvTextField();
        final VBox root = new VBox(first, second);
        boolean selected = true;
        int okCalls;

        StringForm() {
            first.setFieldName("first");
            second.setFieldName("second");
        }

        @Override protected boolean isManagedBindingEnabled() { return true; }
        @Override protected boolean usesValidatedStringEditor(JInvTextField editor) { return selected; }
        @Override public Parent getContentPane() { return root; }
        @Override public FXEntity<StringBean> getFXEntity() { return entity; }
        @Override public ru.inversion.tc.TaskContext getTaskContext() { return null; }
        void bind() throws Exception { bindControls(); }
        @Override protected boolean onOK() {
            okCalls++;
            return false;
        }
        boolean requestLocalOK() {
            returnProperty.setValue(FormReturnEnum.RET_OK);
            var event = new javafx.event.Event(javafx.event.Event.ANY);
            internalOnClose(event);
            return event.isConsumed();
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void verifyValidatedStringBinding() throws Exception {
        var form = new StringForm();
        form.entity.getBaseEntity().setSecond("t\tw\no\r");
        form.bind();
        var model = form.entity.<String>getProperty("first");
        check(model instanceof ForeProperty && model.getValue() == null && "".equals(form.first.getText()),
                "canonical empty initial model and ordinary editor projection");
        check("two".equals(form.second.getText()), "distinct participating item has its own projection");
        check("two".equals(form.entity.getInitialValue("second")), "initial snapshot uses the stock canonical value");
        var changes = new int[1];
        model.addListener((observable, before, after) -> changes[0]++);
        var typed = (ForeProperty<String>) model;
        check(!typed.tryApplyValue(1), "wrong type is explicitly rejected");
        try {
            ((javafx.beans.property.Property) model).setValue(1);
            throw new AssertionError("Raw wrong type was accepted");
        } catch (IllegalArgumentException expected) {
            check(model.getValue() == null && changes[0] == 0, "raw setValue rejection preserves notifications");
        }
        form.first.setText("editor");
        check("editor".equals(model.getValue()), "ordinary editor projects to technical model");
        form.first.clear();
        check(model.getValue() == null, "clearing the editor projects canonical null");
        model.setValue("model");
        check("model".equals(form.first.getText()), "technical model projects to stock editor");
        model.setValue("");
        check(model.getValue() == null && "".equals(form.first.getText()), "empty model write projects null");
        var observed = new java.util.ArrayList<String>();
        model.addListener((observable, before, after) -> observed.add(after));
        var discarded = new StringBuilder();
        for (char c = 0; c < 32; c++) {
            discarded.append(c);
        }
        discarded.append((char) 127);
        String controls = discarded.toString();
        String visible = " A" + (char) 128 + (char) 159 + "é😀 ";
        form.first.setText(controls + visible + controls);
        check(visible.equals(form.first.getText()) && visible.equals(model.getValue()),
                "stock editor removes exact character domain and preserves spaces and C1");
        check(observed.equals(java.util.List.of(visible)), "editor publishes canonical content once");
        typed.set(controls + visible);
        typed.applyValue(visible + controls);
        check(typed.tryApplyValue(controls + visible) && observed.size() == 1,
                "set, apply and tryApply are no-ops for equal canonical content");
        form.entity.setValue("first", "a\nb\rc\td");
        check("abcd".equals(form.first.getText()) && observed.equals(java.util.List.of(visible, "abcd")),
                "FXEntity publishes the canonical single-line candidate once");
        model.setValue(controls);
        check(model.getValue() == null && "".equals(form.first.getText()) && observed.size() == 3 &&
                        observed.get(2) == null, "normalized-empty raw write projects null once");
        form.bind();
        check(model == form.entity.<String>getProperty("first"), "idempotent bind preserves property identity");
        form.selected = false;
        try {
            form.bind();
            throw new AssertionError("Live validated link was replaced by the legacy route");
        } catch (Exception expected) {
            check(expected.getCause() instanceof IllegalStateException &&
                            expected.getCause().getMessage().contains("validated attachment"),
                    "dropping opt-in cannot replace a live validated link");
        }
        form.selected = true;
        var unsupported = new StringForm();
        var typedEditor = new JInvIntegerField();
        typedEditor.setFieldName("first");
        unsupported.root.getChildren().setAll(typedEditor);
        try {
            unsupported.bind();
            throw new AssertionError("Explicitly selected typed field was enrolled");
        } catch (Exception expected) {
            check(expected.getCause() instanceof IllegalArgumentException,
                    "explicitly selected typed editor fails closed");
        }
        form.root.getChildren().remove(form.first);
        form.bind();
        int notificationsBeforeDetach = changes[0];
        for (Runnable write : java.util.List.<Runnable>of(
                () -> model.setValue("detached"),
                () -> typed.set("detached"),
                () -> typed.applyValue("detached"),
                () -> typed.tryApplyValue("detached"),
                () -> form.entity.setValue("first", "detached"))) {
            try {
                write.run();
                throw new AssertionError("Detached write succeeded");
            } catch (IllegalStateException expected) {
                check(model.getValue() == null && "abcd".equals(form.entity.getValue("first")) &&
                                changes[0] == notificationsBeforeDetach && "".equals(form.first.getText()),
                        "detached write preserves technical, accepted, editor and notification state");
            }
        }
        form.root.getChildren().add(form.first);
        form.bind();
        check("".equals(form.first.getText()) && model == form.entity.<String>getProperty("first"),
                "reattach projects the unchanged model on the same property");
        form.second.setFieldName("first");
        try {
            form.bind();
            throw new AssertionError("Duplicate selected item was attached");
        } catch (Exception expected) {
            check(expected.getCause() instanceof IllegalStateException, "duplicate selected item fails closed");
        }
        var legacy = new StringForm();
        legacy.selected = false;
        legacy.bind();
        check(!(legacy.entity.getProperty("first") instanceof ForeProperty), "legacy keeps original property type");

        var preExposed = new StringForm();
        var legacyProperty = preExposed.entity.getProperty("first");
        try {
            preExposed.bind();
            throw new AssertionError("Previously exposed property was enrolled");
        } catch (Exception expected) {
            check(legacyProperty == preExposed.entity.getProperty("first"), "failed enrollment keeps exposed property identity");
        }

        var divergent = new StringForm();
        divergent.second.setCaseSensitiveMode(ru.inversion.db.entity.RegisterEnum.UPPER_CASE);
        try {
            divergent.bind();
            throw new AssertionError("Divergent initial projection was enrolled");
        } catch (Exception expected) {
            check(expected.getCause() instanceof IllegalArgumentException, "divergent stock case projection fails closed");
        }
        var secondModel = divergent.entity.<String>getProperty("second");
        divergent.second.setText("unlinked");
        check("two".equals(secondModel.getValue()), "failed projection releases the exact JavaFX pair");
        divergent.second.setCaseSensitiveMode(ru.inversion.db.entity.RegisterEnum.UNKNOWN_CASE);
        // The rejected control never enrolled, so use a fresh form after
        // explicitly exposing its legacy model property above.
        divergent = new StringForm();
        divergent.bind();
        check("two".equals(divergent.second.getText()), "retry after correcting projection acquires the same property");

        var caseForm = new StringForm();
        caseForm.bind();
        var caseModel = caseForm.entity.<String>getProperty("first");
        caseForm.first.setText("editor");
        caseForm.first.setCaseSensitiveMode(ru.inversion.db.entity.RegisterEnum.UPPER_CASE);
        caseForm.first.setText("unsupported");
        check("editor".equals(caseModel.getValue()), "case change invalidates before editor writes");
        caseForm.first.setCaseSensitiveMode(ru.inversion.db.entity.RegisterEnum.UNKNOWN_CASE);
        caseForm.bind();
        check("editor".equals(caseForm.first.getText()), "supported configuration can rebind after invalidation");

        var replacement = new StringForm();
        replacement.bind();
        var replacementModel = replacement.entity.<String>getProperty("second");
        var stock = (ru.inversion.fx.form.controls.textfield.impl.CaseSensitiveFormatter)
                replacement.second.getTextFormatter();
        replacement.second.setTextFormatter(new javafx.scene.control.TextFormatter<>(
                new javafx.util.converter.DefaultStringConverter(), "replacement"));
        check("two".equals(replacementModel.getValue()), "replacement cannot publish its initial value");
        replacement.second.setTextFormatter(stock);
        replacement.bind();
        stock.setInnerTextFormatter(new javafx.scene.control.TextFormatter<String>(change -> {
            change.setText("filtered");
            return change;
        }));
        replacement.second.setText("unsupported");
        check("two".equals(replacementModel.getValue()), "inner formatter invalidates before editor writes");

        stock.setInnerTextFormatter(null);
        replacement.bind();
        var operator = (ru.inversion.fx.form.controls.textfield.impl.CaseSensitiveOperator) stock.getFilter();
        operator.setInnerFormatter(new javafx.scene.control.TextFormatter<String>(change -> {
            change.setText("direct mutation");
            return change;
        }));
        replacement.second.setText("unsupported");
        check("two".equals(replacementModel.getValue()), "direct stock operator mutation detaches before writing");
        operator.setInnerFormatter(null);
        replacement.bind();
        replacement.second.replaceText(1, 2, "W");
        check("tWo".equals(replacementModel.getValue()) && replacement.second.getCaretPosition() == 2 &&
                        replacement.second.getSelection().getLength() == 0,
                "supported replacement preserves the JavaFX caret and selection");

        var reentrant = new StringForm();
        reentrant.second.textProperty().addListener((observable, before, after) -> {
            if ("two".equals(after)) {
                try {
                    reentrant.bind();
                    throw new AssertionError("Unexpected successful reentrant bind");
                } catch (IllegalStateException expected) {
                    check("Reentrant managed binding".equals(expected.getMessage()), "reject reentrant installation");
                } catch (Exception failure) {
                    throw new AssertionError(failure);
                }
            }
        });
        reentrant.bind();
        check("two".equals(reentrant.second.getText()), "outer installation remains attached after nested rejection");
    }

    private static void verifyValidatedStringWhitespace() throws Exception {
        OfflineApp.install();
        Platform.setImplicitExit(false);
        var form = new StringForm();
        form.bind();
        var stage = new Stage();
        stage.setTitle("FP-014B stock String whitespace");
        stage.setScene(new Scene(form.root, 360, 140));
        var result = new CompletableFuture<Void>();
        var timer = new javafx.animation.AnimationTimer() {
            long start;
            boolean traversed;

            @Override
            public void handle(long now) {
                if (start == 0) {
                    start = now;
                }
                try {
                    if (now - start > 3_000_000_000L) {
                        throw new AssertionError("Focus sequence incomplete, window=" + stage.isFocused() +
                                ", first=" + form.first.isFocused() + ", second=" + form.second.isFocused());
                    }
                    if (!traversed && stage.isFocused() && form.first.isFocused()) {
                        form.first.setText("  keep spaces across focus loss  ");
                        check("  keep spaces across focus loss  ".equals(form.entity.getValue("first")),
                                "focused editor publishes leading and trailing spaces");
                        form.second.setText("   ");
                        check("   ".equals(form.entity.getProperty("second").getValue()),
                                "all-space technical value is distinct from null");
                        check("two".equals(form.entity.getValue("second")),
                                "unfocused second editor keeps its preceding accepted value");
                        traversed = true;
                        var tab = javafx.scene.input.KeyCode.TAB;
                        form.first.fireEvent(new javafx.scene.input.KeyEvent(
                                javafx.scene.input.KeyEvent.KEY_PRESSED, "", "", tab, false, false, false, false));
                    } else if (traversed && stage.isFocused() && form.second.isFocused() && !form.first.isFocused()) {
                        check("  keep spaces across focus loss  ".equals(form.first.getText()) &&
                                        form.first.getText().equals(form.entity.getValue("first")),
                                "actual focus loss preserves editor and model spaces");
                        check("   ".equals(form.second.getText()) && "   ".equals(form.entity.getValue("second")),
                                "focus transfer preserves and exposes the all-space candidate");
                        form.second.clear();
                        check(form.entity.getValue("second") == null, "empty text canonicalizes to null");
                        stop();
                        stage.hide();
                        result.complete(null);
                    }
                } catch (Throwable failure) {
                    stop();
                    stage.hide();
                    result.completeExceptionally(failure);
                }
            }
        };
        stage.show();
        timer.start();
        whitespaceResult = result;
    }

    private static CompletableFuture<Void> whitespaceResult;

    private static void verifyLegacyRoute() throws Exception {
        var editor = new JInvIntegerField() {
            boolean direct;
            final SimpleObjectProperty<Integer> alternate = new SimpleObjectProperty<>();
            @Override public javafx.beans.property.Property<?> bindingProperty() {
                return direct ? super.bindingProperty() : alternate;
            }
        };
        installBinderValidator(editor);
        var form = new Form(editor);
        form.bind();
        form.entity.setValue("first", 21);
        check(editor.getValue() == 21, "R01 legacy route binds the real value property");
        editor.direct = true;
        form.bind();
        form.bind();
        int registrations = form.getValidMan().getValidators(editor).size();
        form.root.getChildren().remove(editor);
        form.bind();
        form.entity.setValue("first", 22);
        check(editor.getValue() == 22, "R01 legacy link still propagates after removal");
        editor.setRequiredState(RequiredStateEnum.NOT_REQUIRED);
        editor.setRequiredState(RequiredStateEnum.REQUIRED);
        check(registrations > 0 && form.getValidMan().getValidators(editor).size() == registrations,
                "R01 removal does not release a managed registration for the legacy control");
        var directForm = new Form();
        installBinderValidator(directForm.first);
        directForm.bind();
        directForm.first.setLovClassName("unsupported-while-managed");
        try {
            directForm.bind();
            throw new AssertionError("R01 managed link must reject a switch to LOV");
        } catch (Exception expected) {
            check(expected.getCause() instanceof IllegalStateException, "R01 managed-to-LOV switch rejected");
        }
        directForm.entity.setValue("first", 23);
        check(directForm.first.getValue() == 23 && directForm.getValidMan().getValidators(directForm.first).size() == 1,
                "R01 rejected switch leaves one managed registration and the existing link");
        directForm.root.getChildren().remove(directForm.first);
        directForm.bind();
        directForm.entity.setValue("first", 24);
        check(directForm.first.getValue() == 23, "R01 rejected switch leaves no legacy link after detach");
    }

    private static final class ImmediateEditor extends JInvIntegerField
            implements IValidatableByChangeValueControl {}

    public static final class PassValidator implements Validator<Object> {
        @Override public Result validate(Object value) { return null; }
    }

    private static void installBinderValidator(JInvIntegerField editor) {
        editor.getProperties().put(ValidMan.CONTROL_INTERNAL_VALIDATOR_CLASSES,
                java.util.List.of(PassValidator.class));
    }

    private static void verifyManagerReuse() throws Exception {
        var editor = new ImmediateEditor();
        installBinderValidator(editor);
        var oldForm = new Form(editor);
        oldForm.bind();
        check(Boolean.TRUE.equals(editor.getProperties().get(ValidMan.CONTROL_FOCUS_LISTENER)),
                "R02 marker installed");
        oldForm.root.getChildren().remove(editor);
        oldForm.bind();
        ValidMan.setControlValueChanged(editor, false);
        editor.setValue(41);
        boolean released = !Boolean.TRUE.equals(editor.getProperties().get(ValidMan.CONTROL_FOCUS_LISTENER));
        boolean oldCallback = oldForm.getValidMan().isControlValidated(editor)
                || ValidMan.isControlValueChanged(editor);
        var nextForm = new Form(editor);
        nextForm.bind();
        int[] calls = {0};
        nextForm.getValidMan().bindValidators2Control(editor, (Validator<Object>) value -> {
            calls[0]++;
            return null;
        });
        editor.setValue(42);
        check(released && !oldCallback && calls[0] == 1,
                "R02 exact release and one callback from the new manager (released=" + released
                        + ", former callback=" + oldCallback + ", new callbacks=" + calls[0] + ")");

        for (boolean applicationFirst : new boolean[]{true, false}) {
            var mixed = new ImmediateEditor();
            var manager = new Form(mixed).getValidMan();
            Validator<Object> application = value -> null;
            Runnable release = manager.registerBinderValidators(mixed, java.util.List.of(new PassValidator()));
            manager.getValidators(mixed).add(application);
            if (applicationFirst) {
                manager.getValidators(mixed).remove(application);
            } else {
                release.run();
            }
            check(Boolean.TRUE.equals(mixed.getProperties().get(ValidMan.CONTROL_FOCUS_LISTENER)),
                    "R02 retain listeners while either validator owner remains");
            if (applicationFirst) {
                release.run();
            } else {
                manager.getValidators(mixed).remove(application);
            }
            check(!mixed.getProperties().containsKey(ValidMan.CONTROL_FOCUS_LISTENER),
                    "R02 last validator owner releases Binder-acquired listeners");
        }

        var calculated = new ImmediateEditor();
        var manager = new Form(calculated).getValidMan();
        Runnable release = manager.registerBinderValidators(calculated, java.util.List.of(new PassValidator()));
        int[] calculations = {0};
        manager.bindControls2Calculator((Integer value, javafx.scene.control.Control control) -> calculations[0]++,
                calculated);
        release.run();
        calculated.setValue(43);
        check(calculations[0] == 1, "R02 independent calculator keeps its callback");
    }

    private static void verifyDynamicRequired() throws Exception {
        var form = new Form();
        installBinderValidator(form.first);
        form.bind();
        form.first.setRequiredState(RequiredStateEnum.REQUIRED);
        check(!form.first.getStyleClass().contains("required"), "R03 no dynamic mark in VM_NONE");
        form.first.setRequiredState(RequiredStateEnum.NOT_REQUIRED);
        form.mode = AbstractBaseController.FormModeEnum.VM_EDIT;
        form.first.setRequiredState(RequiredStateEnum.REQUIRED);
        check(form.first.getStyleClass().contains("required"), "R03 dynamic Required mark in VM_EDIT");
        form.first.setRequiredState(RequiredStateEnum.MODEL);
        check(!form.first.getStyleClass().contains("required"), "R03 optional MODEL removes Binder mark");
        form.first.setEditable(false);
        check(!form.first.getStyleClass().contains("validatable"), "R03 validatable tracking hides when read-only");
        form.first.setEditable(true);
        check(form.first.getStyleClass().contains("validatable"), "R03 validatable mark returns on editability");
        form.mode = AbstractBaseController.FormModeEnum.VM_INS;
        form.first.setRequiredState(RequiredStateEnum.REQUIRED);
        check(form.first.getStyleClass().contains("required"), "R03 dynamic Required mark in VM_INS");
        form.getValidMan().addRequiredControl(form.first);
        form.first.setRequiredState(RequiredStateEnum.NOT_REQUIRED);
        check(form.first.getStyleClass().contains("required"), "R03 application Required preserves mark");
        form.getValidMan().removeRequiredControl(form.first);
        check(!form.first.getStyleClass().contains("required"), "R03 final application release clears mark");
        form.getValidMan().addRequiredControl(form.first);
        form.first.setRequiredState(RequiredStateEnum.REQUIRED);
        form.getValidMan().removeRequiredControl(form.first);
        check(form.first.getStyleClass().contains("required"), "R03 Binder Required preserves mark");
        form.root.getChildren().remove(form.first);
        form.bind();
        check(!form.first.getStyleClass().contains("required"), "R03 managed removal clears mark");
        form.root.getChildren().add(form.first);
        form.bind();
        check(form.first.getStyleClass().contains("required"), "R03 reattach restores mark");
        check(form.entity.getPropertyDescriptor("second").isRequired(), "R03 second descriptor is required");
        form.first.setRequiredState(RequiredStateEnum.NOT_REQUIRED);
        form.first.setFieldName("second");
        form.bind();
        form.first.setRequiredState(RequiredStateEnum.MODEL);
        check(form.first.getStyleClass().contains("required"), "R03 required MODEL adds mark");
    }

    private static boolean requiredMember(ValidMan manager, JInvIntegerField editor) {
        String key = ru.inversion.fx.form.valid.ReqValidator.CUSTOM_CONTROL_VALIDATOR;
        manager.setCustomReqValidator(editor, control -> true);
        boolean member = editor.getProperties().containsKey(key);
        if (member) {
            manager.setCustomReqValidator(editor, null);
        }
        return member;
    }

    private static void verifyPriorRequiredMark() throws Exception {
        int failures = 0;
        for (boolean hasValidator : new boolean[]{false, true}) {
            for (boolean applicationFirst : new boolean[]{false, true}) {
                var form = new Form();
                var editor = form.first;
                var label = new javafx.scene.control.Label("Value");
                editor.setLabel(label);
                var manager = form.getValidMan();
                Validator<Object> validator = value -> null;
                if (hasValidator) {
                    manager.getValidators(editor).add(validator);
                }
                manager.addRequiredControl(editor);
                manager.markControls();
                String requiredLabelStyle = label.getStyle();
                check(requiredMember(manager, editor) && editor.getStyleClass().contains("required")
                        && !requiredLabelStyle.isEmpty(), "R03E application Required marked before binding");
                form.mode = AbstractBaseController.FormModeEnum.VM_EDIT;
                editor.setRequiredState(RequiredStateEnum.REQUIRED);
                form.bind();
                if (applicationFirst) {
                    manager.removeRequiredControl(editor);
                } else {
                    editor.setRequiredState(RequiredStateEnum.NOT_REQUIRED);
                }
                editor.setEditable(false);
                check(!editor.getStyleClass().contains("required") && label.getStyle().isEmpty(),
                        "R03E remaining owner's mark hides in read-only state");
                editor.setEditable(true);
                check(requiredMember(manager, editor) && editor.getStyleClass().contains("required")
                        && requiredLabelStyle.equals(label.getStyle()), "R03E remaining owner restores Required");
                if (applicationFirst) {
                    editor.setRequiredState(RequiredStateEnum.NOT_REQUIRED);
                } else {
                    manager.removeRequiredControl(editor);
                }
                check(!requiredMember(manager, editor) && !editor.getStyleClass().contains("required")
                        && label.getStyle().isEmpty(), "R03E last owner removes membership and current mark");
                editor.setEditable(false);
                boolean validatableHidden = !editor.getStyleClass().contains("validatable");
                editor.setEditable(true);
                boolean staleRequired = editor.getStyleClass().contains("required") || !label.getStyle().isEmpty();
                boolean validatable = editor.getStyleClass().contains("validatable");
                if (staleRequired || !validatableHidden || validatable != hasValidator) {
                    failures++;
                }
                System.out.printf("R03E appFirst=%s validator=%s staleRequired=%s validatableHidden=%s validatable=%s%n",
                        applicationFirst, hasValidator, staleRequired, validatableHidden, validatable);
                check(manager.getValidators(editor).contains(validator) == hasValidator,
                        "R03E independent validator registration preserved");
            }
        }
        check(failures == 0, "R03E all four cases preserve correct decoration after last owner");
    }

    private static void verifyFocusReuse() throws Exception {
        var result = new CompletableFuture<Void>();
        Platform.runLater(() -> {
            Stage stage = null;
            try {
                OfflineApp.install();
                var editor = new JInvIntegerField();
                installBinderValidator(editor);
                var oldForm = new Form(editor);
                oldForm.bind();
                oldForm.root.getChildren().remove(editor);
                oldForm.bind();
                var nextForm = new Form(editor);
                nextForm.bind();
                int[] calls = {0};
                nextForm.getValidMan().bindValidators2Control(editor, (Validator<Object>) value -> {
                    calls[0]++;
                    return null;
                });
                stage = new Stage();
                stage.setScene(new Scene(nextForm.root, 360, 180));
                Stage window = stage;
                var timer = new javafx.animation.AnimationTimer() {
                    private boolean requestedEditorFocus;
                    private boolean leftEditor;

                    @Override public void handle(long now) {
                        try {
                            if (!window.isFocused()) {
                                return;
                            }
                            if (!requestedEditorFocus) {
                                requestedEditorFocus = true;
                                editor.requestFocus();
                            } else if (!leftEditor && editor.isFocused()) {
                                editor.setValue(49);
                                leftEditor = true;
                                nextForm.second.requestFocus();
                            } else if (leftEditor && nextForm.second.isFocused()) {
                                check(calls[0] == 1, "R02 focus loss validates once in the new form");
                                check(nextForm.getValidMan().isControlValidated(editor)
                                                && !ValidMan.isControlValueChanged(editor),
                                        "R02 focus validation updates changed and validated flags");
                                stop();
                                window.hide();
                                result.complete(null);
                            }
                        } catch (Throwable failure) {
                            stop();
                            window.hide();
                            result.completeExceptionally(failure);
                        }
                    }
                };
                stage.show();
                timer.start();
            } catch (Throwable failure) {
                if (stage != null) {
                    stage.hide();
                }
                result.completeExceptionally(failure);
            }
        });
        result.get(12, TimeUnit.SECONDS);
    }

    private static void exercise() throws Exception {
        OfflineApp.install();
        verifyMixedRegistrations();
        verifyFailedInstall();
        var form = new Form();
        var first = form.first;
        var second = form.second;
        var model = form.entity.<Integer>getProperty("first");
        var peer = new SimpleObjectProperty<Integer>(4);
        first.valueProperty().bindBidirectional(peer);
        first.setRequiredState(RequiredStateEnum.REQUIRED);
        Validator<Object> independent = value -> null;
        form.getValidMan().bindValidators2Control(first, independent);
        form.getValidMan().addRequiredControl(first);
        form.bind();
        check(first.getValue() == 7 && second.getValue() == 7 && peer.get() == 7,
                "projection reaches both editors and independent peer");
        form.bind();
        form.getValidMan().removeRequiredControl(first);
        check(form.getValidMan().getValidators(first).contains(independent), "application validator retained");
        form.getValidMan().addRequiredControl(first);
        first.setFieldName("second");
        form.bind();
        check(first.getValue() == 12 && peer.get() == 12 && model.getValue() == 7 && second.getValue() == 7,
                "rebind to different field preserves old model and its other editor");
        first.setFieldName(null);
        form.bind();
        form.entity.setValue("second", 24);
        check(first.getValue() == 12 && peer.get() == 12, "detaches exact source after metadata cleared");
        peer.set(18);
        check(first.getValue() == 18 && form.entity.<Integer>getValue("second") == 24, "foreign peer stays attached");
        check(form.getValidMan().getValidators(first).contains(independent), "managed detach leaves application validator");
        model.setValue(31);
        check(second.getValue() == 31, "another editor retains its exact link");
        form.root.getChildren().remove(second);
        form.bind();
        model.setValue(32);
        check(second.getValue() == 31, "removed control releases exact pair after successful traversal");
        form.root.getChildren().add(second);
        form.bind();
        check(second.getValue() == 32, "reattached control projects current model");
    }

    private static void verifyMixedRegistrations() {
        var form = new Form();
        var editor = form.first;
        var manager = form.getValidMan();
        String key = ru.inversion.fx.form.valid.ReqValidator.CUSTOM_CONTROL_VALIDATOR;
        manager.addRequiredControl(editor);
        manager.setBinderRequired(editor, true);
        manager.removeRequiredControl(editor);
        manager.setCustomReqValidator(editor, control -> true);
        check(editor.getProperties().containsKey(key), "Binder Required remains after application release");
        manager.setCustomReqValidator(editor, null);
        manager.setBinderRequired(editor, false);
        manager.setCustomReqValidator(editor, control -> true);
        check(!editor.getProperties().containsKey(key), "last Binder Required contribution released");
        manager.setBinderRequired(editor, true);
        manager.addRequiredControl(editor);
        manager.setBinderRequired(editor, false);
        manager.setCustomReqValidator(editor, control -> true);
        check(editor.getProperties().containsKey(key), "application Required remains after Binder release");
        manager.setCustomReqValidator(editor, null);
        manager.removeRequiredControl(editor);

        Validator<Object> shared = value -> null;
        manager.bindValidators2Control(editor, shared);
        Runnable release = manager.registerBinderValidators(editor, java.util.List.of(shared));
        check(manager.getValidators(editor).size() == 2, "same validator has independent registrations");
        release.run();
        release.run();
        var remaining = manager.getValidators(editor);
        check(remaining.size() == 1 && remaining.getFirst() == shared,
                "idempotent release removes only Binder registration");
    }

    private static void verifyFailedInstall() throws Exception {
        var form = new Form();
        var broken = new JInvIntegerField() {
            @Override
            public javafx.beans.property.ObjectProperty<RequiredStateEnum> requiredStateProperty() {
                throw new IllegalStateException("fixture required state failure");
            }
        };
        broken.setFieldName("first");
        form.root.getChildren().set(0, broken);
        var peer = new SimpleObjectProperty<Integer>(4);
        broken.valueProperty().bindBidirectional(peer);
        try {
            form.bind();
            throw new AssertionError("partial registration failure expected");
        } catch (Exception failure) {
            check(failure.getCause() instanceof IllegalStateException &&
                    "fixture required state failure".equals(failure.getCause().getMessage()), "partial setup failure reported");
        }
        form.entity.setValue("first", 26);
        check(broken.getValue() == 7 && peer.get() == 7 && form.second.getValue() == 26,
                "failed attachment releases its link only, keeping initial callback effects");
        peer.set(19);
        check(broken.getValue() == 19 && form.entity.<Integer>getValue("first") == 26,
                "independent peer remains linked after rollback");
    }

    public static final class CloseForm extends JInvFXFormController<Bean> {
        private final FXEntity<Bean> entity = new FXEntity<>(new Bean());
        @FXML private JInvIntegerField editor;
        @Override protected boolean isManagedBindingEnabled() { return true; }
        @Override public FXEntity<Bean> getFXEntity() { return entity; }
        @Override public ru.inversion.tc.TaskContext getTaskContext() { return null; }
    }

    private static void closeScenario() throws Exception {
        Path output = Path.of(ManagedBinderSmoke.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        Files.writeString(output.resolve("managed-binder.fxml"), """
                <?import javafx.scene.layout.VBox?>
                <?import ru.inversion.fx.form.controls.JInvIntegerField?>
                <VBox xmlns:fx="http://javafx.com/fxml/1" fx:controller="ManagedBinderSmoke$CloseForm">
                  <JInvIntegerField fx:id="editor" fieldName="first"/>
                </VBox>
                """);
        var done = new CompletableFuture<Void>();
        var owner = new AtomicReference<CloseForm>();
        Platform.runLater(() -> {
            try {
                OfflineApp.install();
                new FXFormLauncher<Bean>(null, null, "managed-binder.fxml")
                        .bundle(ResourceBundle.getBundle("fore"))
                        .dialogMode(AbstractBaseController.FormModeEnum.VM_NONE)
                        .disableSavedDimensions(true)
                        .disableHandleInitException(true)
                        .controllerCallback(controller -> owner.set((CloseForm) controller))
                        .closeCallback(result -> Platform.runLater(() -> {
                            try {
                                var form = owner.get();
                                check(result.getException() == null, "form closed without reported error");
                                form.entity.setValue("first", 42);
                                check(form.editor.getValue() == 7, "actual retirement detached managed pair");
                                done.complete(null);
                            } catch (Throwable error) {
                                done.completeExceptionally(error);
                            }
                        }))
                        .show();
                Platform.runLater(() -> {
                    try {
                        var form = owner.get();
                        check(form != null && form.editor.getValue() == 7, "FXML form entered managed binding path");
                        Stage stage = form.getViewContext().getStage();
                        stage.fireEvent(new WindowEvent(stage, WindowEvent.WINDOW_CLOSE_REQUEST));
                    } catch (Throwable error) {
                        done.completeExceptionally(error);
                    }
                });
            } catch (Throwable error) {
                done.completeExceptionally(error);
            }
        });
        done.get(20, TimeUnit.SECONDS);
    }

    private static void verifyValidatedStringAcceptance() throws Exception {
        var form = new StringForm();
        form.bind();
        var manager = form.getValidMan();
        var first = form.entity.<String>getProperty("first");
        var second = form.entity.<String>getProperty("second");
        var events = new java.util.ArrayList<String>();
        manager.bindValidators2Control(form.first, (Validator<String>) value -> {
            events.add("validate first " + value);
            check(java.util.Objects.equals(value, form.entity.getValue("first")),
                    "active validator reads its own candidate");
            if ("reject".equals(value)) {
                return new Validator.Result("rejected");
            }
            if ("mutate".equals(value)) {
                first.setValue("corrected");
            }
            return null;
        });
        manager.bindControls2Calculator((String value, javafx.scene.control.Control control) -> {
            events.add("calculate first " + value);
            if ("cascade".equals(value)) {
                form.entity.setValue("second", "nested");
            }
            if ("cycle".equals(value)) {
                try {
                    form.entity.setValue("first", "illegal");
                } catch (IllegalStateException expected) {
                    events.add("caught cycle");
                }
            }
        }, form.first);
        manager.bindControls2Calculator((String value, javafx.scene.control.Control control) ->
                events.add("calculate second " + value), form.second);
        first.setValue("pending");
        check(events.isEmpty() && form.entity.getValue("first") == null,
                "raw write is pending and accepted remains visible without focus");
        form.entity.setValue("first", "pending");
        check(events.equals(java.util.List.of("validate first pending", "calculate first pending")),
                "same technical value is validated and calculated once");
        events.clear();
        form.entity.setValue("first", "\tpending\n");
        check(events.isEmpty(), "equal accepted canonical set is a no-op");
        try {
            form.entity.setValue("first", "reject");
            throw new AssertionError("Rejected candidate was accepted");
        } catch (IllegalArgumentException expected) {
            check("reject".equals(first.getValue()) && "pending".equals(form.entity.getValue("first")),
                    "business rejection retains pending but preserves accepted");
        }
        form.entity.setValue("first", "mutate");
        check("corrected".equals(form.entity.getValue("first")) && events.contains("calculate first corrected"),
                "accept and calculate the actual post-validation value");
        second.setValue("unrelated");
        form.entity.setValue("first", "cascade");
        check("nested".equals(form.entity.getValue("second")) && events.contains("calculate second nested"),
                "programmatic acceptance cascades synchronously across distinct items");
        try {
            form.entity.setValue("first", "cycle");
            throw new AssertionError("Caught cycle reported success");
        } catch (IllegalStateException expected) {
            check("cycle".equals(first.getValue()) && events.contains("caught cycle"),
                    "caught changed reentry latches failure and preserves the active value");
        }
    }

    private static void verifyValidatedFormAdmission() throws Exception {
        var form = new StringForm();
        form.bind();
        form.entity.getProperty("first").setValue("ready");
        form.getValidMan().addFormValidator((Validator<Object>) controller -> {
            form.first.setTextFormatter(new javafx.scene.control.TextFormatter<String>(change -> change));
            return null;
        });
        check(!form.getValidMan().validate(),
                "OK is vetoed when its form validator detaches an enrolled editor");
        check(!form.getValidMan().validate(), "repeated OK still vetoes configured detached items");

        var allDetached = new StringForm();
        allDetached.bind();
        allDetached.root.getChildren().clear();
        allDetached.bind();
        check(!allDetached.getValidMan().validate(), "OK vetoes enrollment with no live attachments");
        check(allDetached.requestLocalOK() && allDetached.okCalls == 0,
                "controller vetoes local OK before invoking onOK side effects");
        allDetached.root.getChildren().setAll(allDetached.first, allDetached.second);
        allDetached.bind();
        check(allDetached.getValidMan().validate(), "safe reattachment restores OK admission");
        check(allDetached.requestLocalOK() && allDetached.okCalls == 1,
                "controller reaches local onOK after safe reattachment");

        var rebound = new StringForm();
        rebound.bind();
        var property = rebound.entity.getProperty("first");
        rebound.getValidMan().addFormValidator((Validator<Object>) controller -> {
            var formatter = rebound.first.getTextFormatter();
            rebound.first.setTextFormatter(new javafx.scene.control.TextFormatter<String>(change -> change));
            rebound.first.setTextFormatter(formatter);
            try {
                rebound.bind();
            } catch (Exception failure) {
                throw new AssertionError(failure);
            }
            return null;
        });
        check(!rebound.getValidMan().validate() && property == rebound.entity.getProperty("first"),
                "OK rejects replacement of the original token even with the same model property");

        var pending = new StringForm();
        pending.bind();
        pending.entity.getProperty("first").setValue("ready");
        check(pending.getValidMan().validate() && "ready".equals(pending.entity.getValue("first")),
                "OK flushes a pending candidate on the original token");
        pending.getValidMan().addFormValidator((Validator<Object>) controller -> {
            pending.entity.getProperty("second").setValue("after flush");
            return null;
        });
        check(!pending.getValidMan().validate() && "two".equals(pending.entity.getValue("second")),
                "OK vetoes a raw write made by a form validator after the flush");
    }

    private static void verifyUncheckedReattachment() throws Exception {
        var violations = new java.util.ArrayList<String>();
        for (boolean rejectBeforeDetach : new boolean[]{false, true}) {
            var form = new StringForm();
            form.bind();
            var entity = form.entity;
            entity.setAutoCommit(false);
            entity.setValue("first", "accepted");
            var property = entity.getProperty("first");
            int[] notifications = {0};
            int[] commits = {0};
            int[] calculations = {0};
            property.addListener((observable, oldValue, newValue) -> notifications[0]++);
            entity.addListener(new ru.inversion.fx.form.IFXEntity.IFXEntityListener<StringBean>() {
                @Override public void onCommit(ru.inversion.fx.form.IFXEntity<StringBean> source,
                        java.util.Map<String, ru.inversion.utils.Pair<Object, Object>> changes) {
                    commits[0]++;
                }
            });
            boolean[] reject = {true};
            var manager = form.getValidMan();
            manager.bindValidators2Control(form.first, (Validator<String>) value ->
                    reject[0] ? new Validator.Result("reject", "unchecked equal candidate") : null);
            manager.bindControls2Calculator((String value, javafx.scene.control.Control control) ->
                    calculations[0]++, form.first);
            form.root.getChildren().remove(form.first);
            form.bind();
            form.root.getChildren().add(0, form.first);
            form.bind();
            check(manager.validate(), "clean same-item reattachment remains admitted");
            if (rejectBeforeDetach) {
                property.setValue("intermediate");
                property.setValue("accepted");
                check(!manager.validate(), "business rejection leaves the equal A-B-A candidate unchecked");
                var formatter = form.first.getTextFormatter();
                form.first.setTextFormatter(new javafx.scene.control.TextFormatter<String>(change -> change));
                form.first.setTextFormatter(formatter);
            } else {
                property.setValue("accepted\u0001");
                check(notifications[0] == 0, "canonical-equal raw write fires no notification");
                form.root.getChildren().remove(form.first);
                form.bind();
                form.root.getChildren().add(0, form.first);
            }
            form.bind();
            check(property == entity.getProperty("first") && "accepted".equals(property.getValue())
                            && "accepted".equals(entity.getValue("first")),
                    "reattachment preserves property identity and equal technical/accepted values");
            try {
                entity.commit();
                violations.add("commit admitted unchecked reattachment, prior rejection=" + rejectBeforeDetach);
            } catch (IllegalStateException expected) {
                check("".equals(entity.getBaseEntity().getFirst()) && commits[0] == 0,
                        "pending commit veto precedes setter and onCommit");
            }
            if (!form.requestLocalOK() || form.okCalls != 0) {
                violations.add("onOK reached without business validation, prior rejection=" + rejectBeforeDetach);
            }
            reject[0] = false;
            check(manager.validate() && calculations[0] == 0,
                    "successful equal validation admits the item without calculation");
            int previousOK = form.okCalls;
            form.requestLocalOK();
            check(form.okCalls == previousOK + 1, "local onOK is available after successful validation");
            entity.commit();
            check("accepted".equals(entity.getBaseEntity().getFirst()) && commits[0] >= 1,
                    "business admission permits normal persistence");
        }
        check(violations.isEmpty(), "unchecked state survives reattachment: " + violations);
    }

    private static void verifyValidatedLocalPersistence() throws Exception {
        var form = new StringForm();
        form.bind();
        var entity = form.entity;
        var property = entity.getProperty("first");
        property.setValue("pending");
        try {
            entity.commit();
            throw new AssertionError("Pending item was persisted");
        } catch (IllegalStateException expected) {
            check("".equals(entity.getBaseEntity().getFirst()), "pending veto precedes bean writes");
        }
        entity.setValue("first", "accepted");
        var listener = new ru.inversion.fx.form.IFXEntity.IFXEntityListener<StringBean>() {
            @Override
            public void onCommit(ru.inversion.fx.form.IFXEntity<StringBean> source,
                    java.util.Map<String, ru.inversion.utils.Pair<Object, Object>> changes) {
                check(source.getInitialValue("first") == null &&
                                "accepted".equals(source.getBaseEntity().getFirst()) &&
                                "accepted".equals(changes.get("first").second),
                        "commit listener sees bean and change map before advancing the initial snapshot");
                throw new IllegalStateException("listener failure");
            }
        };
        entity.addListener(listener);
        try {
            entity.commit();
            throw new AssertionError("Failing commit listener reported success");
        } catch (IllegalStateException expected) {
            check("listener failure".equals(expected.getMessage()) && entity.getInitialValue("first") == null,
                    "failed commit retains the preceding snapshot");
        }
        entity.removeListener(listener);
        try {
            entity.commit();
            throw new AssertionError("Latched failure allowed retry");
        } catch (IllegalStateException expected) {
            check(entity.getInitialValue("first") == null, "failed commit blocks retry until explicit recovery");
        }
        entity.rollback();
        check(entity.getBaseEntity().getFirst() == null && entity.getValue("first") == null &&
                        property == entity.getProperty("first"),
                "explicit rollback restores bean, accepted and original property");
        entity.setValue("first", "next");
        var changes = entity.commit();
        check(changes.get("first").first == null && "next".equals(changes.get("first").second) &&
                        "next".equals(entity.getInitialValue("first")),
                "local commit advances the snapshot after successful completion");
        var replacement = new StringBean();
        replacement.setFirst("new\nentity");
        entity.resetBaseEntity(replacement);
        check(entity.getBaseEntity() == replacement && "newentity".equals(entity.getValue("first")) &&
                        "newentity".equals(entity.getInitialValue("first")) && entity.getProperty("first") == property,
                "reload restores canonical technical, accepted and initial values on the same property");
        for (var mode : java.util.List.of(AbstractBaseController.FormModeEnum.VM_INS,
                AbstractBaseController.FormModeEnum.VM_EDIT)) {
            try {
                new ru.inversion.fx.form.EntityDBHandler<>(entity, null, null, mode);
                throw new AssertionError("Validated DAO mode was admitted");
            } catch (IllegalStateException expected) {
                check(expected.getMessage().contains("local persistence only"),
                        "validated " + mode + " is rejected before resolving a DAO or transaction");
            }
        }

        form.first.setState(ru.inversion.fx.form.controls.IStateControl.State.ERROR);
        try {
            entity.commit();
            throw new AssertionError("ERROR item was admitted for commit");
        } catch (IllegalStateException expected) {
            check("new\nentity".equals(replacement.getFirst()), "ERROR veto precedes writes to the reloaded bean");
        }
        entity.rollback();
        entity.setValue("first", "after recovery");
        replacement.rejectFirstWrite = true;
        try {
            entity.commit();
            throw new AssertionError("Failing setter reported success");
        } catch (RuntimeException expected) {
            check("newentity".equals(entity.getInitialValue("first")), "setter failure preserves the initial snapshot");
        }
        try {
            entity.rollback();
            throw new AssertionError("Failing rollback reported success");
        } catch (RuntimeException expected) {
            check("after recovery".equals(entity.getValue("first")) &&
                            "newentity".equals(entity.getInitialValue("first")),
                    "failed recovery preserves accepted and initial snapshots");
        }
        replacement.rejectFirstWrite = false;
        entity.rollback();
        check("newentity".equals(entity.getValue("first")) && entity.commit().isEmpty(),
                "successful later rollback clears the failure and admits a clean commit");

        var legacy = new FXEntity<>(new StringBean());
        var legacyProperty = legacy.getProperty("first");
        legacy.setValue("first", "legacy");
        var legacyChanges = legacy.commit();
        check("legacy".equals(legacy.getBaseEntity().getFirst()) &&
                        "".equals(legacyChanges.get("first").first) &&
                        legacy.getProperty("first") == legacyProperty,
                "legacy local commit preserves its property and change-map semantics");
    }

    private static void verifyStockFormatterProvenance() throws Exception {
        var custom = new StringForm();
        var foreignOperator = new ru.inversion.fx.form.controls.textfield.impl.CaseSensitiveOperator() {
            @Override
            public javafx.scene.control.TextFormatter.Change apply(javafx.scene.control.TextFormatter.Change change) {
                return null;
            }
        };
        custom.first.setTextFormatter(new ru.inversion.fx.form.controls.textfield.impl.CaseSensitiveFormatter(foreignOperator));
        try {
            custom.bind();
            throw new AssertionError("Custom operator enrolled");
        } catch (Exception expected) {
            check(expected.getCause() instanceof IllegalArgumentException,
                    "foreign CaseSensitiveFormatter with an overridable operator fails closed");
        }
    }

    private static void verifyNestedAdmissionFailure() throws Exception {
        for (String mode : java.util.List.of("wrong type", "detached", "bound", "failed", "raw wrong type")) {
            var form = new StringForm();
            form.bind();
            if ("detached".equals(mode)) {
                form.root.getChildren().remove(form.second);
                form.bind();
            } else if ("bound".equals(mode)) {
                form.entity.<String>getProperty("second").bind(new SimpleObjectProperty<>("two"));
            } else if ("failed".equals(mode)) {
                form.getValidMan().bindControls2Calculator((value, control) -> {
                    throw new IllegalStateException("calculator failure");
                }, form.second);
                try {
                    form.entity.setValue("second", "failed");
                    throw new AssertionError("Inner setup did not fail");
                } catch (IllegalStateException expected) {
                    check("calculator failure".equals(expected.getMessage()), "inner setup latches calculator failure");
                }
            }
            int[] later = {0};
            form.getValidMan().bindControls2Calculator((value, control) -> {
                if ("raw wrong type".equals(mode)) {
                    var property = (ForeProperty<?>) form.entity.getProperty("second");
                    check(!property.tryApplyValue(1), "raw type mismatch retains the explicit false result");
                    return;
                }
                try {
                    form.entity.setValue("second", "wrong type".equals(mode) ? 1 : "rejected");
                    throw new AssertionError("Expected nested " + mode + " rejection");
                } catch (IllegalStateException | IllegalArgumentException expected) {
                    // A callback that handles the exception cannot admit the failed cascade.
                }
            }, form.first);
            form.getValidMan().bindControls2Calculator((value, control) -> later[0]++, form.first);
            try {
                form.entity.setValue("first", "outer");
                throw new AssertionError("Caught nested " + mode + " reported success");
            } catch (IllegalStateException expected) {
                check(later[0] == 0, "caught nested " + mode + " stops further calculations");
            }
        }
    }

    public static void main(String[] args) throws Exception {
        var async = new AtomicReference<Throwable>();
        var previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            async.compareAndSet(null, error);
            error.printStackTrace();
        });
        var task = new FutureTask<Void>(() -> {
            if (args.length == 1 && "focus-reuse".equals(args[0])) {
                return null;
            }
            if (args.length == 1 && "fp014b-whitespace".equals(args[0])) {
                verifyValidatedStringWhitespace();
            } else if (args.length == 1 && "fp014b".equals(args[0])) {
                OfflineApp.install();
                verifyValidatedStringBinding();
            } else if (args.length == 1 && "fp014c".equals(args[0])) {
                OfflineApp.install();
                verifyValidatedStringAcceptance();
            } else if (args.length == 1 && "fp014c-admission".equals(args[0])) {
                OfflineApp.install();
                verifyValidatedFormAdmission();
            } else if (args.length == 1 && "fp014r2".equals(args[0])) {
                OfflineApp.install();
                verifyUncheckedReattachment();
            } else if (args.length == 1 && "fp014d".equals(args[0])) {
                OfflineApp.install();
                verifyValidatedLocalPersistence();
            } else if (args.length == 1 && "fp014r-nested".equals(args[0])) {
                OfflineApp.install();
                verifyNestedAdmissionFailure();
            } else if (args.length == 1 && "fp014r-formatter".equals(args[0])) {
                OfflineApp.install();
                verifyStockFormatterProvenance();
            } else if (args.length == 1 && args[0].startsWith("r0")) {
                OfflineApp.install();
                switch (args[0]) {
                    case "r01" -> verifyLegacyRoute();
                    case "r02" -> verifyManagerReuse();
                    case "r03" -> verifyDynamicRequired();
                    case "r03e" -> verifyPriorRequiredMark();
                    default -> throw new IllegalArgumentException(args[0]);
                }
            } else {
                exercise();
            }
            return null;
        });
        try {
            Platform.startup(() -> Platform.runLater(task));
            task.get(15, TimeUnit.SECONDS);
            if (whitespaceResult != null) {
                whitespaceResult.get(10, TimeUnit.SECONDS);
            }
            if (args.length == 1 && "focus-reuse".equals(args[0])) {
                verifyFocusReuse();
            }
            if (args.length == 1 && "close".equals(args[0])) {
                closeScenario();
            }
            if (async.get() != null) {
                throw new AssertionError(async.get());
            }
            System.out.println("BND-005 PASS assertions=" + checks);
        } finally {
            Platform.exit();
            Thread.setDefaultUncaughtExceptionHandler(previous);
        }
    }
}
