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
            if (args.length == 1 && args[0].startsWith("r0")) {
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
