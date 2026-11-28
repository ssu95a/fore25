import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.controlsfx.control.action.ActionUtils;
import ru.inversion.fore.form.action.ForeActions;

public final class ForeActionInvocationSmoke {
    static void check(boolean condition, String what) {
        if (!condition) throw new AssertionError(what);
    }

    static void run() {
        var received = new ArrayList<ActionEvent>();
        var action = ForeActions.custom("native", received::add);
        var button = ActionUtils.createButton(action);
        var item = ActionUtils.createMenuItem(action);
        var stage = new Stage();
        stage.setScene(new Scene(new VBox(button), 250, 100));
        stage.show();
        try {
            var direct = new ActionEvent(button, button);
            action.handle(direct);
            action.handle(null);
            button.fire();
            item.fire();
            check(received.size() == 4 && received.getFirst() == direct && received.get(1) == null
                    && received.get(2).getSource() == button && received.get(3).getSource() == item, "original events");
            action.setDisabled(true);
            action.handle(direct);
            button.fire();
            item.fire();
            check(received.size() == 4, "disabled bypasses invocation");
            var error = new IllegalStateException("original");
            action.setHandler(e -> { throw error; });
            action.setDisabled(false);
            try {
                action.handle(direct);
                throw new AssertionError("exception propagated");
            } catch (IllegalStateException reported) {
                check(reported == error, "original failure");
            }
            var replacement = new ArrayList<ActionEvent>();
            action.setHandler(replacement::add);
            item.fire();
            check(received.size() == 4 && replacement.size() == 1 && replacement.getFirst().getSource() == item,
                    "live replacement in configured view");
            var scope = new ru.inversion.fore.form.action.ActionMap();
            action.setGrantId(42);
            scope.put("protected", action);
            var grants = new java.util.concurrent.atomic.AtomicInteger();
            var manager = new ru.inversion.fore.form.action.ActionSecurityManager(request -> {
                int call = grants.incrementAndGet();
                request.put(42, call == 2);
            });
            manager.resolve(java.util.List.of(scope));
            item.fire();
            button.fire();
            action.handle(direct);
            check(replacement.size() == 1 && grants.get() == 1, "resolved denial blocks all attempts without DB");
            manager.resolve(java.util.List.of(scope));
            item.fire();
            button.fire();
            action.handle(direct);
            check(replacement.size() == 4 && grants.get() == 2, "allowed routes preserve all original sources");
            action.setDisabled(true);
            item.fire();
            action.handle(direct);
            check(replacement.size() == 4 && grants.get() == 2, "granted action still honors functional disabled");
        } finally {
            stage.hide();
        }
    }

    private static void localError() throws Exception {
        var result = new CompletableFuture<Void>();
        Platform.runLater(() -> {
            try {
                var action = ForeActions.custom("protected", event -> result.completeExceptionally(
                        new AssertionError("unauthorized handler executed")));
                action.setGrantId(9123);
                action.setSecurityStrategy(ru.inversion.fx.app.sec.SecurityStrategyEnum.ERROR_ON_ACTION);
                action.setDisabled(true);
                action.handle(null);
                action.setDisabled(false);
                action.handle(null);
                Platform.runLater(() -> {
                    try {
                        var dialogs = Window.getWindows().stream()
                                .filter(window -> window.getScene().getRoot() instanceof DialogPane)
                                .toList();
                        check(dialogs.size() == 1, "one local error for one functionally enabled attempt");
                        var dialog = (DialogPane) dialogs.getFirst().getScene().getRoot();
                        check(dialog.getHeaderText().contains("9123"), "localized grant message");
                        ((Button) dialog.lookupButton(ButtonType.OK)).fire();
                        result.complete(null);
                    } catch (Throwable failure) {
                        result.completeExceptionally(failure);
                    }
                });
            } catch (Throwable failure) {
                result.completeExceptionally(failure);
            }
        });
        result.get(15, TimeUnit.SECONDS);
    }

    public static void main(String[] args) throws Exception {
        var task = new FutureTask<Void>(() -> { run(); return null; });
        Platform.startup(() -> { Platform.setImplicitExit(false); Platform.runLater(task); });
        try {
            task.get(35, TimeUnit.SECONDS);
            localError();
            System.out.println("ACT-004 PASS");
        } finally {
            Platform.exit();
        }
    }
}
