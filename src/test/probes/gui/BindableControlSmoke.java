import javafx.application.Platform;
import javafx.beans.property.Property;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXMLLoader;
import ru.inversion.fx.form.controls.*;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

public final class BindableControlSmoke {
    private static int assertions;

    private static void check(boolean condition, String detail) {
        if (!condition) {
            throw new AssertionError(detail);
        }
        assertions++;
    }

    private static <T> Property<T> endpoint(IBindableControl control, Property<T> existing) {
        check(control.bindingProperty() == existing, control.getClass().getSimpleName() + " existing endpoint");
        check(control.bindingProperty() == existing, control.getClass().getSimpleName() + " stable identity");
        return existing;
    }

    private static <T> void verifyBinding(Property<T> property, Property<T> peer, T next) {
        T seed = peer.getValue();
        property.bindBidirectional(peer);
        try {
            check(Objects.equals(property.getValue(), seed), "initial projection");
            property.setValue(next);
            check(Objects.equals(peer.getValue(), next), "control-to-peer projection");
            peer.setValue(seed);
            check(Objects.equals(property.getValue(), seed), "peer-to-control projection");
        } finally {
            property.unbindBidirectional(peer);
        }
        peer.setValue(next);
        check(Objects.equals(property.getValue(), seed), "detached peer");
    }

    private static void exercise() throws Exception {
        var text = new JInvTextField();
        var textEndpoint = endpoint(text, text.textProperty());
        verifyBinding(textEndpoint, new SimpleStringProperty("seed"), "edit");
        textEndpoint.setValue("");
        check("".equals(text.getText()) && Controls.getValue(text) == null, "empty raw text and legacy null");
        var area = new JInvTextArea();
        endpoint(area, area.textProperty());
        var password = new JInvPasswordField();
        endpoint(password, password.textProperty());
        var inherited = new JInvRegExpTextField();
        endpoint(inherited, inherited.textProperty());

        var integer = new JInvIntegerField();
        var numberEndpoint = endpoint(integer, integer.valueProperty());
        check(integer.bindingProperty() != integer.textProperty(), "typed endpoint is distinct from editor text");
        verifyBinding(numberEndpoint, new SimpleObjectProperty<>(7), 12);
        integer.clear();
        check(numberEndpoint.getValue() == null, "typed clear retains null semantics");
        var formatted = new JInvTextFieldFormatted();
        endpoint(formatted, formatted.valueProperty());
        check(formatted.bindingProperty() != formatted.textProperty(), "formatted String has typed value endpoint");

        var checkBox = new JInvCheckBox();
        endpoint(checkBox, checkBox.selectedProperty());
        var stringBox = new JInvCheckBoxString();
        endpoint(stringBox, stringBox.valueProperty());
        check(stringBox.bindingProperty() != stringBox.selectedProperty(), "String checkbox endpoint is distinct");

        var calendar = new JInvCalendar();
        endpoint(calendar, calendar.valueProperty());
        var dateTime = new JInvCalendarTime();
        var dateTimeEndpoint = endpoint(dateTime, dateTime.dateTimeValueProperty());
        check(dateTime.bindingProperty() != dateTime.valueProperty(), "date-time endpoint is distinct from date");
        LocalDateTime seed = LocalDate.of(2026, 4, 2).atTime(14, 15);
        verifyBinding(dateTimeEndpoint, new SimpleObjectProperty<>(seed), seed.plusDays(1));

        Object[] excluded = {new JInvComboBox<>(), new JInvChoiceBox<>(), new JInvListView<>(),
                new javafx.scene.control.TextField(), new javafx.scene.control.TableView<>()};
        for (Object control : excluded) {
            check(!(control instanceof IBindableControl), control.getClass().getSimpleName() + " remains excluded");
        }
        String fxml = """
                <?import ru.inversion.fx.form.controls.JInvTextField?>
                <JInvTextField xmlns:fx="http://javafx.com/fxml/1" fieldName="sample" text="seed"/>
                """;
        JInvTextField loaded = new FXMLLoader().load(new ByteArrayInputStream(fxml.getBytes(StandardCharsets.UTF_8)));
        check("sample".equals(loaded.getFieldName()) && "seed".equals(loaded.getText()), "existing FXML setters");
        endpoint(loaded, loaded.textProperty());
    }

    public static void main(String[] args) throws Exception {
        var asyncFailure = new AtomicReference<Throwable>();
        Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            asyncFailure.compareAndSet(null, error);
            error.printStackTrace();
        });
        var task = new FutureTask<Void>(() -> {
            exercise();
            return null;
        });
        try {
            Platform.startup(() -> Platform.runLater(task));
            task.get(15, TimeUnit.SECONDS);
            if (asyncFailure.get() != null) {
                throw new AssertionError(asyncFailure.get());
            }
            System.out.println("BND-004 PASS assertions=" + assertions);
        } finally {
            Platform.exit();
            Thread.setDefaultUncaughtExceptionHandler(previous);
        }
    }
}
