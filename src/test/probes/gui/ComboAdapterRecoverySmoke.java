import javafx.application.Platform;
import ru.inversion.dataset.ArrayDataSet;
import ru.inversion.fx.form.controls.JInvComboBox;
import ru.inversion.fx.form.controls.combobox.DSComboBoxAdapter;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

public class ComboAdapterRecoverySmoke {
    public record Row(String name) {}

    private static final class Data extends ArrayDataSet<Row> {
        boolean reject;
        Data() {
            super(Row.class, new ArrayList<>(List.of(new Row("first"), new Row("second"))), false);
        }
        @Override public boolean setCurrentRowNum(int row) {
            if (reject) {
                throw new IllegalStateException("fixture navigation failure");
            }
            return super.setCurrentRowNum(row);
        }
    }

    public static void main(String[] args) throws Exception {
        var unexpected = new AtomicReference<Throwable>();
        var injected = new AtomicReference<Throwable>();
        var previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            if (error.getClass() == IllegalStateException.class && "fixture navigation failure".equals(error.getMessage())) {
                injected.compareAndSet(null, error);
            } else {
                unexpected.compareAndSet(null, error);
                error.printStackTrace();
            }
        });
        var completion = new CompletableFuture<Void>();
        try {
            Platform.startup(() -> Platform.runLater(() -> {
                try {
                    var data = new Data();
                    var combo = new JInvComboBox<Row, String>();
                    new DSComboBoxAdapter<>(data, combo, null, Row::name);
                    data.reject = true;
                    combo.getSelectionModel().select(0);
                    data.reject = false;
                    if (injected.get() == null) {
                        throw new AssertionError("injected selection callback was not observed");
                    }
                    data.setCurrentRowNum(1);
                    Platform.runLater(() -> {
                        if (combo.getSelectionModel().getSelectedIndex() != 1) {
                            completion.completeExceptionally(new AssertionError("later DataSet navigation was suppressed"));
                        } else {
                            completion.complete(null);
                        }
                    });
                } catch (Throwable error) {
                    completion.completeExceptionally(error);
                }
            }));
            completion.get(15, TimeUnit.SECONDS);
            if (unexpected.get() != null) {
                throw new AssertionError(unexpected.get());
            }
            System.out.println("BND-006B PASS assertions=2");
        } finally {
            Platform.exit();
            Thread.setDefaultUncaughtExceptionHandler(previous);
        }
    }
}
