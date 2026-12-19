import java.util.*;
import java.util.concurrent.*;
import javafx.application.Platform;
import javafx.beans.value.WritableValue;
import javafx.collections.FXCollections;
import javafx.scene.control.*;
import ru.inversion.dataset.ArrayDataSet;
import ru.inversion.dataset.fx.*;

public class ReleaseHandleSmoke {
    @javax.persistence.Entity public static class Row {
        String id;
        Runnable onWrite;
        @Override public boolean equals(Object other){return other instanceof Row r && Objects.equals(id,r.id);}
        @Override public int hashCode(){return Objects.hashCode(id);}
        Boolean flag;
        public Row() {}
        Row(String id){this.id=id;}
        @javax.persistence.Id @javax.persistence.Column(name="ID") public String getId(){return id;}
        public void setId(String s){id=s;if(onWrite!=null)onWrite.run();}
        @javax.persistence.Column(name="FLAG") public Boolean getFlag(){return flag;}
        public void setFlag(Boolean b){flag=b;}
    }

    static void run(String mode) throws Exception {
        Row a=new Row("A"), b=new Row("B");
        var rows=FXCollections.observableArrayList(a,b);
        var source=new ArrayDataSet<>(Row.class,rows,false);
        var view=new TableView<Row>();
        var scalar=new TableColumn<Row,String>();
        scalar.setId("id");
        var flag=new TableColumn<Row,Boolean>();
        flag.setId("flag");
        view.getColumns().addAll(List.of(scalar,flag));
        var events=new ArrayList<String>();
        var owner=DSFXAdapter.bind(source,view,(row,name,old,value)->{
            if(row!=a) throw new AssertionError("retarget");
            events.add(old+"->"+value);
        },false);
        var x=(WritableValue<String>)scalar.getCellObservableValue(a);
        var y=(WritableValue<Boolean>)flag.getCellObservableValue(a);
        scalar.getCellObservableValue(b);
        flag.getCellObservableValue(b);
        x.setValue("X");
        y.setValue(true);
        if(!"X".equals(a.id)||!a.flag||!"B".equals(b.id)||b.flag!=null||events.size()!=2)
            throw new AssertionError("active "+events);
        switch(mode){
            case "close" -> owner.close();
            case "replace" -> {
                owner.close();
                DSFXAdapter.bind(source,view,null,false);
            }
            case "remove" -> rows.remove(0);
            case "equal" -> rows.set(0,new Row("X"));
            case "reentrant" -> {
                a.onWrite=owner::close;
                x.setValue("entered");
                y.setValue(false);
                if(!"entered".equals(a.id)||!a.flag||events.size()!=2)throw new AssertionError(events);
                return;
            }
            case "custom" -> {
                var property=ru.inversion.meta.EntityMetadataFactory.<Row>getEntityMetaData(Row.class).getProperty("id");
                var independent=new StubObservableValue(property,"ID",null).setPojoInstance(a);
                scalar.setCellValueFactory(param -> independent);
                owner.close();
                ((WritableValue<String>)scalar.getCellObservableValue(a)).setValue("custom");
                if(!"custom".equals(a.id)||events.size()!=2)throw new AssertionError(events);
                return;
            }
            case "active" -> {
                y.setValue(true);
                if(!events.equals(List.of("A->X","null->true"))) throw new AssertionError(events);
                return;
            }
            default -> throw new AssertionError(mode);
        }
        x.setValue("stale");
        y.setValue(false);
        if(!"X".equals(a.id)||!a.flag||events.size()!=2) throw new AssertionError(mode+" "+events);
    }

    public static void main(String[] args) throws Exception {
        var task=new FutureTask<Void>(() -> {run(args[0]);return null;});
        Platform.startup(task);
        try {task.get(10,TimeUnit.SECONDS); System.out.println("PASS "+args[0]);}
        finally {Platform.exit();}
    }
}
