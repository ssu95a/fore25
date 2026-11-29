import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.control.skin.TextFieldSkin;
import javafx.scene.layout.VBox;
import ru.inversion.fx.form.controls.Controls;
import ru.inversion.fx.form.controls.JInvTextField;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;

public final class ControlsTraversalSmoke {
    private static int assertions;

    private static <T extends Node> T named(T node, String id) {
        node.setId(id);
        return node;
    }

    private static List<String> names(List<? extends Node> nodes) {
        return nodes.stream().map(Node::getId).toList();
    }

    private static void check(String caseName, List<? extends Node> actual, Node... expected) {
        if (!actual.equals(List.of(expected))) {
            throw new AssertionError(caseName + " actual=" + names(actual) + " expected=" + names(List.of(expected)));
        }
        assertions++;
        System.out.println(caseName + " " + names(actual));
    }

    private static void exercise() {
        var field = named(new JInvTextField(), "editor");
        field.setSkin(new TextFieldSkin(field));
        var hidden = named(new Button(), "hidden");
        var tabs = named(new TabPane(new Tab("first", field), new Tab("hidden", hidden), new Tab("empty")), "tabs");
        var leaf = named(new Button(), "leaf");
        var scroll = named(new ScrollPane(leaf), "scroll");
        var empty = named(new ScrollPane(), "empty-scroll");
        var split = named(new SplitPane(scroll, empty), "split");
        var titled = named(new TitledPane("title", split), "titled");
        var boundary = named(new VBox(titled), "nested-scope");
        var bar = named(new ButtonBar(), "bar");
        var root = named(new VBox(tabs, boundary, bar), "root");

        check("default controls", Controls.getControlList(root, null), tabs, field, hidden, titled, split, scroll, leaf, empty);
        check("default nodes", Controls.getNodeList(root, null), root, tabs, field, hidden, boundary, titled, split, scroll, leaf, empty, bar);
        check("accepted control root", Controls.getControlList(field, null), field);
        check("excluded control root", Controls.getControlList(bar, null));
        check("node root admission", Controls.getNodeList(bar, null), bar);
        check("null control root", Controls.getControlList(null, control -> { throw new AssertionError(); }));
        check("null node root", Controls.getNodeList(null, node -> { throw new AssertionError(); }));

        var events = new ArrayList<Node>();
        Predicate<Node> scope = node -> { events.add(node); return node != boundary; };
        Predicate<Node> select = node -> { events.add(node); return node != tabs; };
        check("scoped nodes", Controls.getNodeList(root, select, scope), root, field, hidden, bar);
        check("scope then selection trace", events, root, root, tabs, tabs, field, field, hidden, hidden, boundary, bar, bar);
        events.clear();
        check("control select", Controls.getControlList(root, control -> { events.add(control); return control == hidden; }), hidden);
        check("control predicate trace", events, tabs, field, hidden, titled, split, scroll, leaf, empty);

        var nestedRoot = named(new VBox(named(new Label(), "nested-leaf")), "nested-root");
        var added = named(new Button(), "added");
        var mutable = named(new VBox(), "mutable");
        check("reentrant mutation before child dispatch", Controls.getNodeList(mutable, node -> {
            if (node == mutable) {
                check("reentrant result", Controls.getNodeList(nestedRoot, null), nestedRoot, nestedRoot.getChildren().getFirst());
                mutable.getChildren().add(added);
            }
            return true;
        }), mutable, added);
    }

    public static void main(String[] args) throws Exception {
        var error = new AtomicReference<Throwable>();
        var previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, failure) -> {
            error.compareAndSet(null, failure);
            failure.printStackTrace();
        });
        var task = new FutureTask<Void>(() -> {
            exercise();
            return null;
        });
        try {
            Platform.startup(() -> Platform.runLater(task));
            task.get(15, TimeUnit.SECONDS);
            if (error.get() != null) {
                throw new AssertionError(error.get());
            }
            System.out.println("BND-004A.1 PASS assertions=" + assertions);
        } finally {
            Platform.exit();
            Thread.setDefaultUncaughtExceptionHandler(previous);
        }
    }
}
