import java.util.ArrayList;
import java.util.List;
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

public final class ForeActionModelSmoke {
    static void check(boolean condition, String name) {
        if (!condition) throw new AssertionError(name);
    }

    static void run() {
        batchGrants();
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
        var work = new FutureTask<Void>(() -> { run(); return null; });
        Platform.startup(() -> { Platform.setImplicitExit(false); Platform.runLater(work); });
        try {
            work.get(35, TimeUnit.SECONDS);
            System.out.println("ACT-003 PASS");
        } finally {
            Platform.exit();
        }
    }
}
