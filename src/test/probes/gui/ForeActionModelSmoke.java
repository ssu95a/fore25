import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.event.ActionEvent;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import org.controlsfx.control.action.ActionUtils;
import ru.inversion.fore.form.action.ForeActions;
import ru.inversion.fore.form.action.StandardAction;
import ru.inversion.fx.form.ActionFactory;
import ru.inversion.fx.app.ThreadPoolManager;

public final class ForeActionModelSmoke {
    static void check(boolean condition, String name) {
        if (!condition) throw new AssertionError(name);
    }

    static void run(Cleanup cleanup) throws Exception {
        batchGrants();
        protectedPresentation();
        shownForms(cleanup);
        var received = new ArrayList<ActionEvent>();
        var action = ForeActions.create(StandardAction.REFRESH, received::add);
        var independent = ForeActions.create(StandardAction.REFRESH, e -> {});
        check(action != independent && action.standardType() == StandardAction.REFRESH
                && action.getText().equals(StandardAction.REFRESH.text())
                && action.getLongText().equals(StandardAction.REFRESH.tooltip()), "independent standard metadata");
        check(action.getAccelerator().equals(new KeyCodeCombination(KeyCode.F8))
                && ActionFactory.ActionTypeEnum.REFRESH.getHotKey().isEmpty(), "native and legacy F8 defaults");
        var custom = ForeActions.custom("custom", received::add);
        check(custom.standardType() == null && custom.getGraphic() == null && custom.hotkeys().isEmpty(), "custom defaults");

        var first = new KeyCodeCombination(KeyCode.F2);
        var secondary = new KeyCodeCombination(KeyCode.F6);
        var replacement = new KeyCodeCombination(KeyCode.F4);
        var input = new ArrayList<>(List.of(first, secondary));
        custom.setHotkeys(input);
        input.clear();
        check(custom.hotkeys().equals(List.of(first, secondary)), "immutable snapshot");
        try {
            custom.hotkeys().clear();
            throw new AssertionError("mutable hotkeys");
        } catch (UnsupportedOperationException expected) {
            check(custom.hotkeys().size() == 2, "immutable hotkeys");
        }
        custom.setAccelerator(replacement);
        check(custom.hotkeys().equals(List.of(replacement, secondary)), "inherited primary setter");
        custom.setAccelerator(null);
        check(custom.hotkeys().equals(List.of(secondary)), "clear primary only");
        custom.acceleratorProperty().bind(new SimpleObjectProperty<>(replacement));
        try {
            custom.setHotkeys(List.of(first));
            throw new AssertionError("bound accelerator write");
        } catch (RuntimeException expected) {
            check(custom.hotkeys().equals(List.of(replacement, secondary)), "bound write rollback");
        }
        custom.acceleratorProperty().unbind();

        var button = ActionUtils.createButton(action);
        var item = ActionUtils.createMenuItem(action);
        check(button.getGraphic() != item.getGraphic() && button.getGraphic() != action.getGraphic(),
                "new graphics for views");
        var stage = new Stage();
        var scene = new Scene(new VBox(button), 260, 90);
        scene.getStylesheets().add(ForeActionModelSmoke.class.getResource("/style/style.css").toExternalForm());
        stage.setScene(scene);
        stage.show();
        try {
            scene.getRoot().applyCss();
            check(((Text) button.getGraphic()).getFont().getFamily().equals(action.icon().fontFamily()), "bundled font CSS");
            action.setText("updated");
            action.setLongText("hint");
            action.setDisabled(true);
            button.fire();
            item.fire();
            check(received.isEmpty() && button.isDisabled() && item.isDisable()
                    && independent.getText().equals(StandardAction.REFRESH.text()), "disabled and independent");
            action.setDisabled(false);
            button.fire();
            item.fire();
            var direct = new ActionEvent();
            custom.handle(direct);
            check(received.size() == 3 && received.get(0).getSource() == button
                    && received.get(1).getSource() == item && received.getLast() == direct, "view sources and direct identity");
            check(button.getTooltip().getText().equals("hint") && item.getText().equals("updated"), "observable view updates");
            var actions = new ru.inversion.fore.form.action.ActionMap();
            actions.put(42, action);
            check(action.permission() == ru.inversion.fore.form.action.ForeAction.Permission.UNRESTRICTED
                    && action.getGrantId() == null, "integer registry ID is independent of grant");
            action.setGrantId(100);
            check(action.permission() == ru.inversion.fore.form.action.ForeAction.Permission.UNKNOWN
                    && !action.isDisabled(), "protected metadata leaves functional enablement intact");
            button.fire();
            item.fire();
            action.handle(direct);
            action.setHandler(received::add);
            action.handle(direct);
            check(received.size() == 3, "unresolved grant blocks existing and replacement handlers");
            action.setGrantId(200);
            check(action.getGrantId() == 200 && action.permission() == ru.inversion.fore.form.action.ForeAction.Permission.UNKNOWN
                    && action.standardType() == StandardAction.REFRESH, "changing grant invalidates admission");
            action.setGrantId(null);
            action.handle(direct);
            check(received.size() == 4 && received.getLast() == direct, "explicitly unrestricted action executes");
            ActionUtils.unconfigureButton(button);
            ActionUtils.unconfigureMenuItem(item);
            action.setText("detached");
            check(!button.getText().equals("detached") && !item.getText().equals("detached"), "view detach");
            action.setIcon(null);
            check(action.icon() == null && action.getGraphic() == null, "optional icon");
        } finally {
            stage.hide();
        }
    }

    private static void protectedPresentation() {
        var action = ForeActions.custom("protected view", event -> { throw new AssertionError("unavailable action ran"); });
        action.setGrantId(5);
        var map = new ru.inversion.fore.form.action.ActionMap();
        map.put("view", action);
        var disabled = new javafx.beans.property.SimpleBooleanProperty();
        var functionalVisibility = new javafx.beans.property.SimpleBooleanProperty(true);
        var visible = new javafx.beans.property.SimpleBooleanProperty();
        visible.bind(functionalVisibility);
        var managed = new javafx.beans.property.SimpleBooleanProperty(true);
        var button = new javafx.scene.control.Button();
        var menu = ru.inversion.fore.form.action.ForeActionUtils.createMenuItem(action, disabled, visible);
        ru.inversion.fore.form.action.ForeActionUtils.configureButton(action, button, disabled, visible, managed);
        check(button.isDisabled() && menu.isDisable() && !action.isDisabled(), "independent disabled projection");
        action.setSecurityStrategy(ru.inversion.fx.app.sec.SecurityStrategyEnum.HIDE);
        check(!button.isVisible() && !button.isManaged() && !menu.isVisible(), "hide/unmanage multiple protected views");
        functionalVisibility.set(false);
        managed.set(false);
        var manager = new ru.inversion.fore.form.action.ActionSecurityManager(grants -> grants.put(5, true));
        manager.resolve(List.of(map));
        menu.fire();
        check(!button.isVisible() && !button.isManaged() && !menu.isVisible(), "allow preserves same-value functional writes");
        functionalVisibility.set(true);
        managed.set(true);
        disabled.set(true);
        check(button.isVisible() && menu.isVisible() && button.isManaged() && button.isDisabled() && menu.isDisable(),
                "allow restores functional inputs only");
        menu.fire();
        var other = ForeActions.custom("replacement", event -> {});
        ru.inversion.fore.form.action.ForeActionUtils.configureButton(other, button, disabled, visible, managed);
        action.setGrantId(6);
        check(button.isVisible() && !menu.isVisible(), "reconfigure releases stale action listeners");
        ru.inversion.fore.form.action.ForeActionUtils.detachButton(button);
        ru.inversion.fore.form.action.ForeActionUtils.detachMenuItem(menu);
        check(!button.visibleProperty().isBound() && !menu.visibleProperty().isBound() && menu.isVisible()
                && visible.isBound() && button.getOnAction() == null && menu.getOnAction() == null, "detach restores functional ownership");
        button.visibleProperty().bind(visible);
        try {
            ru.inversion.fore.form.action.ForeActionUtils.configureButton(action, button, disabled, visible, managed);
            throw new AssertionError("foreign binding accepted");
        } catch (IllegalArgumentException expected) {
            check(button.visibleProperty().isBound() && button.getOnAction() == null, "foreign binding preserved");
        }
    }

    private static final class OfflineApp extends ru.inversion.fx.app.BaseApp {
        final List<java.util.Set<Integer>> batches = new ArrayList<>();
        boolean fail;
        final ru.inversion.fore.form.action.ActionSecurityManager manager =
                new ru.inversion.fore.form.action.ActionSecurityManager(grants -> {
                    batches.add(java.util.Set.copyOf(grants.keySet()));
                    if (fail) {
                        throw new IllegalStateException("offline grant failure");
                    }
                    grants.replaceAll((id, ignored) -> true);
                });

        void install() { g_app = this; }
        void uninstall() { g_app = null; }
        @Override public String getAppID() { return "ForeSecuritySmoke"; }
        @Override public ru.inversion.fore.form.action.ActionSecurityManager getActionSecurityManager() { return manager; }
        @Override public ru.inversion.fx.app.service.ViewPrefAppService getViewPrefService() {
            return new ru.inversion.fx.app.service.ViewPrefAppService() {
                @Override public java.util.Optional<javafx.scene.paint.Color> getIndicatorColor(ru.inversion.tc.TaskContext tc) {
                    return java.util.Optional.empty();
                }
            };
        }
    }

    private static final class SecurityForm extends ru.inversion.fx.form.JInvFXFormController<Object> {
        final CompletableFuture<Void> resourcesReleased = new CompletableFuture<>();
        final CompletableFuture<Void> disposed = new CompletableFuture<>();
        final Stage stage = new Stage();
        final VBox root = new VBox();
        final ru.inversion.dataset.fx.DSFXAdapter<Object> adapter = new ru.inversion.dataset.fx.DSFXAdapter<>();
        final javafx.scene.control.TableView<Object> table = new javafx.scene.control.TableView<>();
        final boolean protectedForm;
        ru.inversion.fore.form.action.ForeAction command;
        ru.inversion.fore.form.action.ForeAction adapterCommand;
        int executions;

        SecurityForm(boolean protectedForm) { this.protectedForm = protectedForm; }
        @Override public void initViewSettings() {}
        @Override public ru.inversion.tc.TaskContext getTaskContext() { return null; }
        @Override protected void closeResources() throws Exception {
            try {
                super.closeResources();
                resourcesReleased.complete(null);
            } catch (Exception | Error failure) {
                resourcesReleased.completeExceptionally(failure);
                throw failure;
            }
        }
        @Override protected void afterInit() {
            if (!protectedForm) {
                return;
            }
            command = ForeActions.custom("form", event -> executions++);
            command.setGrantId(41);
            command.setAccelerator(new KeyCodeCombination(KeyCode.F11));
            getActionMap().put("form", command);
            adapterCommand = ForeActions.custom("adapter", event -> executions++);
            adapterCommand.setGrantId(42);
            adapterCommand.setAccelerator(new KeyCodeCombination(KeyCode.F12));
            adapter.getActionMap().put("adapter", adapterCommand);
            command.handle(null);
            adapterCommand.handle(null);
            check(executions == 0, "form init cannot execute unresolved grants");
        }

        void show() throws Exception {
            root.getChildren().add(table);
            root.getProperties().put(PROPERTY_CONTROLLER, new SimpleObjectProperty<>(this));
            stage.setScene(new Scene(root, 280, 110));
            if (protectedForm) {
                adapter.bindTable(new ru.inversion.dataset.ArrayDataSet<>(Object.class, new ArrayList<>(), false),
                        table, null, false);
            }
            initFormController(null, ru.inversion.fx.form.ViewContext.of(stage), FormModeEnum.VM_EDIT,
                    null, null, java.util.Map.of(), null, null);
            stage.show();
            check(stage.isShowing() && getLifeCycleState() == ru.inversion.fx.form.LifeCycleStateEnum.RUNTIME,
                    "actual SDI initialization reached runtime");
        }

        void dispose() {
            try {
                try {
                    if (getViewContext() == null) {
                        resourcesReleased.completeExceptionally(new AssertionError("form was never initialized"));
                    } else {
                        setDisableSavedDimensions(true);
                        internalActionsOnClose();
                    }
                } finally {
                    stage.hide();
                    if (adapterCommand != null) {
                        adapter.close();
                    }
                }
                disposed.complete(null);
            } catch (Exception | Error failure) {
                disposed.completeExceptionally(failure);
            }
        }
    }

    private static void shownForms(Cleanup cleanup) throws Exception {
        var app = new OfflineApp();
        app.install();
        var empty = new SecurityForm(false);
        var first = new SecurityForm(true);
        var second = new SecurityForm(true);
        cleanup.app = app;
        cleanup.forms = CompletableFuture.allOf(empty.resourcesReleased, first.resourcesReleased, second.resourcesReleased,
                empty.disposed, first.disposed, second.disposed);
        try {
            empty.show();
            first.show();
            second.show();
            check(app.batches.equals(List.of(java.util.Set.of(41, 42), java.util.Set.of(41, 42))),
                    "zero empty-form queries and separate SDI batches including adapter");
            first.command.handle(null);
            first.adapterCommand.handle(null);
            check(first.executions == 2 && app.batches.size() == 2, "resolved form and adapter use the in-memory result");
            var fallback = new java.util.concurrent.atomic.AtomicInteger();
            first.stage.getScene().getAccelerators().put(new KeyCodeCombination(KeyCode.F12), fallback::incrementAndGet);
            press(first.root, KeyCode.F11);
            press(first.table, KeyCode.F12);
            check(first.executions == 4 && second.executions == 0 && fallback.get() == 0 && app.batches.size() == 2,
                    "SDI initializes native dispatch using local form and adapter permissions");
            try (var restriction = ru.inversion.fore.form.action.ActionKeyBinder.attach(
                    first.stage.getScene(), action -> action != first.command)) {
                press(first.root, KeyCode.F11);
                check(first.executions == 4, "explicit Scene restriction still governs the SDI route");
            }
            press(first.root, KeyCode.F11);
            check(first.executions == 5, "closing the explicit restriction leaves SDI activation owned by the form");
            app.fail = true;
            try {
                first.refreshActionPermissions();
                throw new AssertionError("provider exception swallowed");
            } catch (IllegalStateException expected) {
                first.command.handle(null);
                first.adapterCommand.handle(null);
                press(first.table, KeyCode.F12);
                second.command.handle(null);
                check(first.executions == 5 && fallback.get() == 0 && second.executions == 1 && app.batches.size() == 3,
                        "failed refresh reserves the native shortcut without exceeding the form's grant scope");
            }
        } finally {
            empty.dispose();
            first.dispose();
            second.dispose();
        }
        second.command.handle(null);
        second.adapterCommand.handle(null);
        press(second.table, KeyCode.F12);
        check(second.executions == 1, "SDI close revokes both scopes");
    }

    private static void press(javafx.scene.Node target, KeyCode key) {
        javafx.event.Event.fireEvent(target, new javafx.scene.input.KeyEvent(javafx.scene.input.KeyEvent.KEY_PRESSED,
                "", "", key, false, false, false, false));
    }

    private static final class Cleanup implements AutoCloseable {
        volatile OfflineApp app;
        volatile CompletableFuture<Void> forms = CompletableFuture.completedFuture(null);

        @Override public void close() throws Exception {
            try {
                forms.get(7, TimeUnit.SECONDS);
                check(app != null, "shown form cleanup was registered");
                System.out.println("SEC-004 CLEANUP PASS (3 form resource-release callbacks)");
            } finally {
                try {
                    var pool = ThreadPoolManager.getInstance();
                    pool.shutdown();
                    check(pool.isShutdown(), "standalone executor shutdown");
                } finally {
                    if (app != null) {
                        app.uninstall();
                    }
                    Platform.exit();
                }
            }
        }
    }

    private static void batchGrants() {
        var form = new ru.inversion.fore.form.action.ActionMap();
        var adapter = new ru.inversion.fore.form.action.ActionMap();
        var other = new ru.inversion.fore.form.action.ActionMap();
        var calls = new ArrayList<java.util.Set<Integer>>();
        var effects = new java.util.concurrent.atomic.AtomicInteger();
        var behavior = new java.util.concurrent.atomic.AtomicReference<
                java.util.function.Consumer<java.util.Map<Integer, Boolean>>>(grants ->
                grants.replaceAll((id, ignored) -> id % 2 == 0));
        var manager = new ru.inversion.fore.form.action.ActionSecurityManager(grants -> {
            calls.add(java.util.Set.copyOf(grants.keySet()));
            behavior.get().accept(grants);
        });
        manager.resolve(List.of(form));
        check(calls.isEmpty(), "empty scope avoids provider");
        for (int id = 0; id < 100; id++) {
            var action = ForeActions.custom("grant", event -> effects.incrementAndGet());
            action.setGrantId(id);
            form.put(id, action);
        }
        var allowed = form.getLocal(2);
        adapter.put("shared", allowed);
        form.put("alias", allowed);
        var duplicate = ForeActions.custom("same grant", event -> {});
        duplicate.setGrantId(2);
        adapter.put("duplicate", duplicate);
        check(calls.isEmpty(), "registration and metadata do not resolve");
        manager.resolve(List.of(form, adapter, form));
        check(calls.size() == 1 && calls.getFirst().size() == 100, "one batch for one hundred distinct grants");
        allowed.handle(null);
        form.getLocal(1).handle(null);
        check(effects.get() == 1 && calls.size() == 1, "allowed and denied use in-memory decision");

        var late = ForeActions.custom("late", event -> effects.incrementAndGet());
        late.setGrantId(102);
        adapter.put("late", late);
        late.handle(null);
        check(effects.get() == 1 && calls.size() == 1, "late action stays unresolved");
        manager.resolve(List.of(form, adapter));
        check(calls.getLast().size() == 101 && calls.size() == 2, "explicit refresh includes late grant");
        var separate = ForeActions.custom("independent form", event -> {});
        separate.setGrantId(2);
        other.put("separate", separate);
        manager.resolve(List.of(other));
        check(calls.size() == 3 && calls.getLast().equals(java.util.Set.of(2)), "separate scope queries independently");
        other.retire();
        check(separate.permission() == ru.inversion.fore.form.action.ForeAction.Permission.UNKNOWN, "retired registry revokes");
        var reopened = new ru.inversion.fore.form.action.ActionMap();
        reopened.put("reopened", separate);
        manager.resolve(List.of(reopened));
        check(calls.size() == 4, "reopen resolves again");
        reopened.put("foreign", allowed);
        try {
            manager.resolve(List.of(form, adapter));
            throw new AssertionError("foreign registration was accepted");
        } catch (IllegalStateException expected) {
            check(calls.size() == 4 && allowed.permission() == ru.inversion.fore.form.action.ForeAction.Permission.UNKNOWN,
                    "cross-form shared action invalidates without provider");
        }
        reopened.remove("foreign");
        behavior.set(grants -> grants.put(2, true));
        try {
            manager.resolve(List.of(form, adapter));
            throw new AssertionError("partial response accepted");
        } catch (IllegalStateException expected) {
            allowed.handle(null);
            late.handle(null);
            check(effects.get() == 1, "partial response publishes no grants");
        }
        var failure = new IllegalArgumentException("provider failure");
        behavior.set(grants -> { throw failure; });
        try {
            manager.resolve(List.of(reopened));
            throw new AssertionError("provider failure swallowed");
        } catch (IllegalArgumentException expected) {
            check(expected == failure && separate.permission() == ru.inversion.fore.form.action.ForeAction.Permission.UNKNOWN,
                    "failed refresh invalidates previous allowance");
        }
        behavior.set(grants -> {
            allowed.setGrantId(500);
            adapter.retire();
            grants.replaceAll((id, ignored) -> true);
        });
        manager.resolve(List.of(form, adapter));
        late.handle(null);
        allowed.handle(null);
        check(effects.get() == 1, "retirement or grant change during batch rejects stale results");
    }

    public static void main(String[] args) throws Exception {
        var cleanup = new Cleanup();
        var work = new FutureTask<Void>(() -> { run(cleanup); return null; });
        Platform.startup(() -> { Platform.setImplicitExit(false); Platform.runLater(work); });
        try (cleanup) {
            work.get(35, TimeUnit.SECONDS);
        }
        System.out.println("ACT-003 PASS");
    }
}
