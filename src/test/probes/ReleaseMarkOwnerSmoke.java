import java.util.List;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.stage.Stage;
import ru.inversion.dataset.XXIDataSet;
import ru.inversion.dataset.fx.DSFXAdapter;
import ru.inversion.dataset.mark.IMarkable;
import ru.inversion.fx.app.BaseApp;
import ru.inversion.fx.app.service.ViewPrefAppService;
import ru.inversion.fx.form.controls.JInvTable;

public final class ReleaseMarkOwnerSmoke {
    private static final class App extends BaseApp {
        @Override public Stage getPrimaryStage() { return null; }
        static void install() { g_app = new App(); }
        @Override public String getAppID() { return "ForeMarkSmoke"; }

        @Override
        public ViewPrefAppService getViewPrefService() {
            return new ViewPrefAppService() {
                @Override
                public void refreshTableColumn(javafx.scene.control.TableColumnBase<?,?> column) {}
                @Override public Boolean isMarkLeft() { return true; }
            };
        }
    }

    private static final class Row implements IMarkable {
        boolean marked;
        @Override public boolean isMark() { return marked; }
        @Override public void setMark(boolean marked) { this.marked = marked; }
        @Override public Object getMarkID1() { return 1; }
    }

    private static final class Rows extends XXIDataSet<Row> {
        final List<Row> data = FXCollections.observableArrayList(new Row());
        @Override protected List<Row> rows() { return data; }
        @Override public List<Row> getRows() { return data; }
        @Override public Class<Row> getRowClass() { return Row.class; }
        @Override public boolean isSupportMark() { return true; }
        @Override public boolean isMarkCurrentRow() { return data.getFirst().isMark(); }
        @Override public void markCurrentRow() { data.getFirst().setMark(true); }
        @Override public void unMarkCurrentRow() { data.getFirst().setMark(false); }
    }


    public static void main(String[] args) throws Exception {
        var test = new FutureTask<Void>(() -> {
            App.install();
            javafx.scene.control.TableView<Row> view = args[0].equals("plain")
                    ? new javafx.scene.control.TableView<>() : new JInvTable<>();
            var column = new javafx.scene.control.TableColumn<Row,String>("keep");
            view.getColumns().add(column);
            var ds = new Rows();
            var a = DSFXAdapter.bind(ds,view,null,true);
            if(view.getColumns().size()!=2) throw new AssertionError("mark setup");
            a.close();
            if(!view.getColumns().equals(List.of(column))) throw new AssertionError("old mark column");
            var b = DSFXAdapter.bind(ds,view,null,true);
            if(view.getColumns().size()!=2) throw new AssertionError("mark rebind");
            b.close();
            return null;
        });
        Platform.startup(test);
        try {test.get(10,TimeUnit.SECONDS); System.out.println("PASS "+args[0]);}
        finally {Platform.exit();}
    }
}
