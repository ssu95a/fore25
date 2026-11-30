import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Parent;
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
import ru.inversion.fx.form.controls.IValidatableControl.RequiredStateEnum;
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
        @Column(name = "SECOND_VALUE")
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
            @Override public JInvFrameMode getFrameMode() { return JInvFrameMode.SDI; }
            @Override public void refreshViewSettingsRoot(Parent root) {}
        }; }
    }

    private static final class Form extends AbstractBaseController<Bean> {
        final FXEntity<Bean> entity = new FXEntity<>(new Bean());
        final JInvIntegerField first = new JInvIntegerField();
        final JInvIntegerField second = new JInvIntegerField();
        final VBox root = new VBox(first, second);

        Form() {
            first.setFieldName("first");
            second.setFieldName("first");
        }

        @Override protected boolean isManagedBindingEnabled() { return true; }
        @Override public Parent getContentPane() { return root; }
        @Override public FXEntity<Bean> getFXEntity() { return entity; }
        @Override public FormModeEnum getFormMode() { return FormModeEnum.VM_NONE; }
        @Override public ru.inversion.tc.TaskContext getTaskContext() { return null; }
        void bind() throws Exception { bindControls(); }
    }

    private static void check(boolean condition, String label) {
        if (!condition) {
            throw new AssertionError(label);
        }
        System.out.println("assert " + ++checks + " " + label);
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
            exercise();
            return null;
        });
        try {
            Platform.startup(() -> Platform.runLater(task));
            task.get(15, TimeUnit.SECONDS);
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
