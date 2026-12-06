import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.Parent;
import javafx.scene.layout.VBox;
import ru.inversion.dataset.ParametersByIndex;
import ru.inversion.dataset.ParametersByName;
import ru.inversion.dataset.ISQLDataReader;
import ru.inversion.dataset.SQLDataSet;
import ru.inversion.db.session.SessionEnvironment;
import ru.inversion.fx.app.BaseApp;
import ru.inversion.fx.app.service.ViewPrefAppService;
import ru.inversion.fx.form.Binder;
import ru.inversion.fx.form.FXEntity;
import ru.inversion.fx.form.JInvFXFormController;
import ru.inversion.fx.form.controls.JInvTextField;
import ru.inversion.fx.form.lov.ILov;
import ru.inversion.fx.form.lov.JInvEntityLov;
import ru.inversion.fx.form.lov.exceptions.JInvLovException;
import ru.inversion.tc.TaskContext;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.NamedNativeQueries;
import javax.persistence.NamedNativeQuery;
import javax.persistence.Table;
import javax.sql.DataSource;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.sql.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;

public final class LovStockCheckSmoke {
    @Entity @Table(name = "LOV_SOURCE")
    @NamedNativeQueries({
        @NamedNativeQuery(name = "named", query = "select ID, TITLE from LOV_SOURCE where ID = :lov_parameter and :dep = :dep"),
        @NamedNativeQuery(name = "indexed", query = "select ID, TITLE from LOV_SOURCE where ID = :lov_parameter and ? = 7")
    })
    public static class Row {
        private String id;
        private String title;
        @Id @Column(name = "ID") public String getId() { return id; }
        public void setId(String value) { id = value; }
        @Column(name = "TITLE") public String getTitle() { return title; }
        public void setTitle(String value) { title = value; }
        @Override public boolean equals(Object other) {
            return other instanceof Row row && Objects.equals(id, row.id);
        }
        @Override public int hashCode() { return Objects.hashCode(id); }
    }

    private static final class App extends BaseApp {
        static void install() { g_app = new App(); }
        @Override public ViewPrefAppService getViewPrefService() { return new ViewPrefAppService(); }
    }

    private static final class Jdbc {
        final List<List<Object>> binds = new ArrayList<>();
        final List<String> sql = new ArrayList<>();
        int prepares;
        int closes;
        int connectionCloses;
        boolean miss;
        boolean reject;
        String id = "K";
        String title = "first";

        Connection connection() {
            return proxy(Connection.class, (p, m, a) -> switch (m.getName()) {
                case "prepareStatement" -> statement((String) a[0]);
                case "getMetaData" -> proxy(DatabaseMetaData.class, (mp, mm, ma) -> switch (mm.getName()) {
                    case "getDatabaseProductName" -> "PostgreSQL";
                    case "getURL" -> "jdbc:fixture";
                    default -> defaultValue(mm.getReturnType());
                });
                case "close" -> { connectionCloses++; yield null; }
                case "commit", "rollback" -> throw new AssertionError(m.getName());
                default -> defaultValue(m.getReturnType());
            });
        }

        private PreparedStatement statement(String query) {
            boolean session = query.contains("USERENV");
            var values = new HashMap<Integer, Object>();
            if (!session) {
                prepares++;
                sql.add(query);
            }
            return proxy(PreparedStatement.class, (p, m, a) -> switch (m.getName()) {
                case "setObject" -> { values.put((Integer) a[0], a[1]); yield null; }
                case "executeQuery" -> {
                    if (!session) {
                        var ordered = new ArrayList<Object>();
                        for (int i = 1; i <= values.size(); i++) ordered.add(values.get(i));
                        binds.add(ordered);
                        if (reject) throw new SQLException("fixture query failure");
                    }
                    yield rows(session);
                }
                case "close" -> { if (!session) closes++; yield null; }
                default -> defaultValue(m.getReturnType());
            });
        }

        private ResultSet rows(boolean session) {
            int[] next = {0};
            return proxy(ResultSet.class, (p, m, a) -> switch (m.getName()) {
                case "next" -> ++next[0] == 1 && (session || !miss);
                case "getLong" -> 1L;
                case "getString", "getObject" -> a[0].equals(1) || a[0].toString().equalsIgnoreCase("ID") ? id : title;
                case "findColumn" -> a[0].toString().equalsIgnoreCase("ID") ? 1 : 2;
                case "getMetaData" -> proxy(ResultSetMetaData.class, (mp, mm, ma) -> switch (mm.getName()) {
                    case "getColumnCount" -> 2;
                    case "getColumnLabel", "getColumnName" -> ma[0].equals(1) ? "ID" : "TITLE";
                    case "getColumnType" -> Types.VARCHAR;
                    case "getColumnClassName" -> String.class.getName();
                    default -> defaultValue(mm.getReturnType());
                });
                default -> defaultValue(m.getReturnType());
            });
        }
    }

    private static <T> T proxy(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler));
    }

    private static Object defaultValue(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        return null;
    }

    private static void require(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
        System.out.println(label);
    }

    private static void run(String mode) throws Exception {
        App.install();
        var jdbc = new Jdbc();
        SessionEnvironment.initialize(proxy(DataSource.class, (p, m, a) -> {
            if (m.getName().equals("getConnection")) return jdbc.connection();
            return defaultValue(m.getReturnType());
        }));
        var context = new TaskContext();
        var lov = new JInvEntityLov<Row, String>(Row.class, "ID", row -> row == null ? null : row.getId());
        lov.setTaskContext(context);
        if (mode.equals("lazy")) {
            lov.getColumnList();
            lov.getColumnList();
            require(checkDataSet(lov) == null, "column preparation allocates no check dataset");
            return;
        }
        if (mode.equals("ownership")) {
            ownership(lov, jdbc);
            return;
        }
        if (mode.startsWith("publication-")) {
            publication(lov, jdbc, mode);
            return;
        }
        if (mode.equals("explicit")) {
            explicitSetter(lov, jdbc);
            return;
        }
        if (mode.startsWith("callback-")) {
            callbackRestoration(lov, jdbc, mode);
            return;
        }

        lov.valueProperty().set("K");
        require(lov.checkValue("K", true) && jdbc.binds.size() == 1 && lov.getEntityValue() != null,
                "external scalar cannot substitute for a successful check");
        require(lov.checkValue("K", true) && jdbc.binds.size() == 1, "unchanged proven input reuses success");
        lov.setEntityValue(new Row());
        require(lov.checkValue("K", false) && jdbc.binds.size() == 2 && lov.getEntityValue().getId() == null,
                "false queries without publishing");
        require(lov.checkValue("K", true) && jdbc.binds.size() == 3 && "K".equals(lov.getEntityValue().getId()),
                "true following false publishes through a fresh query");
        var first = lov.getEntityValue();
        lov.setWherePredicat("1 = 1");
        jdbc.title = "second";
        require(lov.checkValue("K", true) && jdbc.binds.size() == 4 && "second".equals(lov.getEntityValue().getTitle())
                && lov.getEntityValue() != first, "changed WHERE refreshes same key");
        require(jdbc.binds.getLast().containsAll(List.of(1, "K")), "effective WHERE reaches JDBC");
        require(jdbc.prepares == jdbc.closes, "SINGLE_ROW reader closed its statements");

        var input = new AtomicReference<Object>("A");
        lov.setWherePredicat(null);
        lov.setNativeQueryName("named");
        lov.setParameters(ParametersByName.of(name -> input.get()));
        require(lov.checkValue("K", true) && jdbc.binds.getLast().equals(List.of("K", "A", "A")),
                "reserved key and repeated named parameters bind through JDBC");
        var dynamicDataSet = checkDataSet(lov);
        lov.getColumnList();
        lov.getColumnList();
        require(checkDataSet(lov) == dynamicDataSet, "column refresh preserves active check dataset");
        input.set("B");
        require(lov.checkValue("K", true) && jdbc.binds.getLast().equals(List.of("K", "B", "B")),
                "same dynamic source uses its current named inputs");
        int prepared = jdbc.prepares;
        input.set(null);
        require(lov.checkValue("K", true) && jdbc.binds.getLast().equals(Arrays.asList("K", null, null)),
                "explicit callback null is bound");
        require(jdbc.prepares == prepared + 1 && checkDataSet(lov) == dynamicDataSet,
                "dynamic inputs use existing dataset across executions");
        lov.setParameters(ParametersByName.of(Map.of("dep", "C")));
        require(lov.checkValue("K", true) && jdbc.binds.getLast().equals(List.of("K", "C", "C")),
                "replacement named callback reaches dataset");
        require(checkDataSet(lov) != dynamicDataSet, "callback identity replacement rebuilds dataset");
        lov.setParameters(ParametersByName.of(Map.of()));
        try {
            lov.checkValue("K", true);
            throw new AssertionError("absent named input must fail binding");
        } catch (ru.inversion.fx.form.lov.exceptions.JInvLovException expected) {
            require(checkDataSet(lov) == null, "absent input differs from explicit null");
        }
        var mutable = new byte[]{1};
        lov.setParameters(ParametersByName.of(Map.of("dep", mutable)));
        int beforeMutable = jdbc.binds.size();
        require(lov.checkValue("K", true), "mutable callback input checked");
        mutable[0] = 2;
        require(lov.checkValue("K", true) && jdbc.binds.size() == beforeMutable + 2
                && ((byte[]) jdbc.binds.getLast().get(1))[0] == 2, "mutable callback input is rebound");
        lov.setNativeQueryName("indexed");
        lov.setParameters(ParametersByIndex.of(List.of(7)));
        require(lov.checkValue("K", true) && jdbc.binds.getLast().contains(7),
                "indexed callback remains bound by installed parser");
        jdbc.miss = true;
        var previous = lov.getEntityValue();
        require(!lov.checkValue("K", true) && lov.getEntityValue() == previous, "miss retains prior entity");
        jdbc.miss = false;
        jdbc.reject = true;
        try {
            lov.checkValue("K", true);
            throw new AssertionError("query exception expected");
        } catch (ru.inversion.fx.form.lov.exceptions.JInvLovException expected) {
            require(lov.getEntityValue() == previous, "query failure retains prior entity");
            require(checkDataSet(lov) == null, "failed owned dataset released");
        }
        jdbc.reject = false;
        require(lov.checkValue("K", true) && lov.getEntityValue() != previous, "recovery queries and publishes");
        int queries = jdbc.binds.size();
        require(lov.checkValue(null, true) && lov.getEntityValue() == null && jdbc.binds.size() == queries,
                "null clears without querying");
        lov.valueProperty().set("");
        require(lov.checkValue("", true) && jdbc.binds.size() == queries,
                "equal empty scalar preserves the legacy no-query path");
        require(jdbc.connectionCloses == 0, "borrowed connection was never closed");
        System.out.printf("LOV-003 PASS queries=%d prepares=%d closes=%d%n", queries, jdbc.prepares, jdbc.closes);
    }

    private static void callbackRestoration(JInvEntityLov<Row, String> lov, Jdbc jdbc, String mode)
            throws ReflectiveOperationException {
        var target = new SimpleStringProperty();
        var changes = new ArrayList<String>();
        target.addListener((observable, before, value) -> changes.add(value));
        lov.bindProperty(target, Row::getTitle);
        lov.setValue("K");
        var previous = lov.getEntityValue();
        require(jdbc.binds.size() == 1 && previous != null && "first".equals(target.get())
                && "K".equals(lov.getValue()), "prior row, scalar and target published");
        jdbc.title = "fresh";

        if (mode.equals("callback-replacement")) {
            javafx.util.Callback<Row, String> replacement = Row::getId;
            lov.setValueCallback(row -> {
                lov.setValueCallback(replacement);
                return row.getId();
            });
            require(!lov.checkValue("K", true) && jdbc.binds.size() == 2 && lov.getEntityValue() != previous
                    && "fresh".equals(target.get()) && lov.getValueCallback() == replacement,
                    "genuine callback replacement rejects stale success");
            require(lov.checkValue("K", true) && jdbc.binds.size() == 3,
                    "next check queries with the replacement");
            System.out.println("LOV-003B CALLBACK PASS " + mode);
            return;
        }

        var configuredCallback = ru.inversion.fx.form.lov.AbstractEntityLovBase.class
                .getDeclaredField("valueCallback");
        configuredCallback.setAccessible(true);
        lov.setValueCallback(null);
        int before = jdbc.binds.size();
        boolean explicit = mode.equals("callback-refresh");
        if (!explicit) {
            before++;
            require(lov.checkValue("K", false) && jdbc.binds.size() == before
                    && lov.getEntityValue() == previous && changes.equals(List.of("first"))
                    && configuredCallback.get(lov) == null, "false check queries without publication or restoration");
        }
        boolean accepted = false;
        JInvLovException failure = null;
        try {
            if (explicit) {
                lov.setValue("K");
                accepted = true;
            } else {
                accepted = lov.checkValue("K", true);
            }
        } catch (JInvLovException ex) {
            failure = ex;
        }
        var restored = configuredCallback.get(lov);
        require(jdbc.binds.size() == before + 1 && lov.getEntityValue() != previous
                && "K".equals(lov.getValue()) && changes.equals(List.of("first", "fresh"))
                && restored != null, "restored callback published the new row and target once");
        System.out.printf("result=%s exception=%s queries=%d%n", accepted,
                failure == null ? "none" : failure.getClass().getSimpleName(), jdbc.binds.size() - before);
        require(accepted && failure == null, "lazy default restoration must report success: " + mode);
        require(lov.getValueCallback() == restored, "restored default instance stays configured");

        before = jdbc.binds.size();
        lov.setValueCallback(null);
        if (explicit) {
            lov.setValue(null);
            require(configuredCallback.get(lov) == null, "explicit null does not initialize the callback");
        } else {
            require(lov.checkValue(null, true) && configuredCallback.get(lov) != null,
                    "publishing null can restore the standard callback");
        }
        require(jdbc.binds.size() == before && lov.getEntityValue() == null && lov.getValue() == null
                && target.get() == null && changes.size() == 3, "null clears once without SQL");
        System.out.println("LOV-003B CALLBACK PASS " + mode);
    }

    private static void explicitSetter(JInvEntityLov<Row, String> lov, Jdbc jdbc) throws Exception {
        var bean = new Row();
        bean.setId("target");
        var entity = new FXEntity<>(bean);
        var field = new JInvTextField();
        field.setFieldName("title");
        var root = new VBox(field);
        var form = new JInvFXFormController<Row>() {
            @Override public Parent getContentPane() { return root; }
            @Override public TaskContext getTaskContext() { return null; }
        };
        Binder.bind(entity, List.of(field), form);
        var property = new SimpleStringProperty();
        var notifications = new ArrayList<String>();
        field.textProperty().addListener((observable, oldValue, value) -> notifications.add("control=" + value));
        property.addListener((observable, oldValue, value) -> notifications.add("property=" + value));
        lov.bindControl(field, Row::getTitle);
        lov.bindProperty(property, Row::getTitle);
        var entityChanges = new ArrayList<Row>();
        var entityProperty = lov.entityValueProperty();
        var valueProperty = lov.valueProperty();
        entityProperty.addListener((observable, oldValue, value) -> entityChanges.add(value));

        lov.setValue("K");
        var first = lov.getEntityValue();
        require(jdbc.binds.size() == 1 && first != null && entityChanges.size() == 1
                && notifications.equals(List.of("control=first", "property=first")),
                "explicit setter looks up and publishes once");
        jdbc.title = "fresh";
        notifications.clear();
        lov.setValue("K");
        var fresh = lov.getEntityValue();
        entity.commit();
        require(jdbc.binds.size() == 2 && fresh != first && fresh.equals(first) && entityChanges.size() == 1
                && notifications.equals(List.of("control=fresh", "property=fresh"))
                && "fresh".equals(bean.getTitle()), "equal fresh row updates both targets once without a fake change event");
        require(lov.entityValueProperty() == entityProperty && lov.valueProperty() == valueProperty,
                "property identities are stable");
        require(lov.checkValue("K") && jdbc.binds.size() == 2, "known successful explicit query may prove an ordinary check");

        jdbc.id = "L";
        jdbc.title = "different";
        lov.setValue("L");
        var different = lov.getEntityValue();
        require(jdbc.binds.size() == 3 && jdbc.binds.getLast().contains("L")
                && "L".equals(lov.getValue()) && different != fresh, "different key performs one lookup");
        jdbc.miss = true;
        expectSetterFailure(lov, "missing");
        jdbc.miss = false;
        jdbc.reject = true;
        expectSetterFailure(lov, "error");
        jdbc.reject = false;
        require(jdbc.binds.size() == 5 && lov.getEntityValue() == different && "L".equals(lov.getValue())
                && "different".equals(property.get()), "miss and query failure preserve the published state");
        jdbc.title = "recovered";
        lov.setValue("L");
        require(jdbc.binds.size() == 6 && "recovered".equals(property.get()), "explicit setter recovers");

        notifications.clear();
        lov.setValue(null);
        lov.setValue(null);
        require(jdbc.binds.size() == 6 && lov.getEntityValue() == null && lov.getValue() == null
                && notifications.size() == 2 && property.get() == null, "null clears targets once without SQL");
        lov.valueProperty().set("raw");
        require(lov.getEntityValue() == null && jdbc.binds.size() == 6, "raw scalar write is not a lookup");
        lov.setValue(null);
        require(lov.getValue() == null && jdbc.binds.size() == 6 && notifications.size() == 2,
                "explicit null clears a raw scalar with an already-null entity");
        valueProperty.bind(new SimpleStringProperty("bound"));
        expectSetterFailure(lov, "K");
        require("bound".equals(lov.getValue()) && lov.getEntityValue() == null && jdbc.binds.size() == 6,
                "bound scalar stays a raw route and rejects explicit refresh before SQL");
        valueProperty.unbind();
        lov.setValue(null);

        var selected = new Row();
        selected.setId("L");
        selected.setTitle("choice");
        var choice = JInvEntityLov.class.getDeclaredMethod("choiceResult", boolean.class, Object.class, BiConsumer.class);
        choice.setAccessible(true);
        var callbacks = new ArrayList<Boolean>();
        BiConsumer<Boolean, ILov<String>> callback = (accepted, source) -> callbacks.add(accepted);
        choice.invoke(lov, true, selected, callback);
        require(jdbc.binds.size() == 6 && callbacks.equals(List.of(true)) && lov.getEntityValue() == selected
                && "L".equals(lov.getValue()) && "choice".equals(property.get()),
                "choice installs its existing row without SQL");
        selected = new Row();
        selected.setId("L");
        selected.setTitle("existing");
        lov.setEntityValue(selected);
        require(jdbc.binds.size() == 6 && lov.getEntityValue() == selected && "existing".equals(property.get()),
                "direct entity assignment updates equal-key dependents without SQL");
        lov.setCheck((value, publish) -> { throw new AssertionError("explicit custom setter invoked the predicate"); });
        lov.setValue("custom");
        var subclass = new JInvEntityLov<Row, String>(Row.class, "ID", Row::getId) {};
        subclass.setValue("extension");
        require(jdbc.binds.size() == 6 && "custom".equals(lov.getValue()) && lov.getEntityValue() == selected
                && "extension".equals(subclass.getValue()) && subclass.getEntityValue() == null,
                "custom predicate and external subclass retain scalar-only setter behavior");
        System.out.printf("LOV-003A EXPLICIT PASS queries=%d prepares=%d closes=%d%n",
                jdbc.binds.size(), jdbc.prepares, jdbc.closes);
    }

    private static void expectSetterFailure(JInvEntityLov<Row, String> lov, String key) {
        try {
            lov.setValue(key);
            throw new AssertionError("explicit setter should reject " + key);
        } catch (JInvLovException expected) {
            // The caller can distinguish failure from successful publication.
        }
    }

    private static void publication(JInvEntityLov<Row, String> lov, Jdbc jdbc, String mode) {
        require(lov.checkValue("K"), "initial row published");
        var first = lov.getEntityValue();
        jdbc.title = "fresh";
        lov.setWherePredicat("2 = 2");
        var nested = new ArrayList<Boolean>();
        var errors = new ArrayList<Throwable>();
        var thread = Thread.currentThread();
        var handler = thread.getUncaughtExceptionHandler();
        thread.setUncaughtExceptionHandler((source, failure) -> errors.add(failure));
        try {
            switch (mode) {
                case "publication-config" -> lov.setValueCallback(row -> {
                    lov.setWherePredicat("3 = 3");
                    return row.getId();
                });
                case "publication-nested" -> lov.bindProperty(new SimpleStringProperty(), row -> {
                    nested.add(lov.checkValue("K"));
                    return row.getTitle();
                });
                case "publication-failure" -> {
                    var target = new SimpleStringProperty();
                    target.bind(new SimpleStringProperty("locked"));
                    lov.bindProperty(target, Row::getTitle);
                }
                case "publication-success" -> {
                    lov.setNativeQueryName("named");
                    lov.setParameters(ParametersByName.of(Map.of("dep", "dynamic")));
                }
                default -> throw new AssertionError(mode);
            }
            boolean accepted = lov.checkValue("K");
            require(jdbc.binds.size() == 2 && lov.getEntityValue() != first
                    && "fresh".equals(lov.getEntityValue().getTitle()), "same key loads a different row");
            if (mode.equals("publication-success")) {
                require(accepted && lov.checkValue("K") && jdbc.binds.size() == 3,
                        "successful non-cacheable publication stays successful");
            } else {
                if (mode.equals("publication-nested")) require(nested.equals(List.of(false)), "nested rejected once");
                if (mode.equals("publication-failure")) require(errors.size() == 1, "FX reports incomplete internal publication");
                require(!accepted, "interrupted or incomplete publication must report false: " + mode);
            }
            System.out.println("LOV-003A PUBLICATION PASS " + mode);
        } finally {
            thread.setUncaughtExceptionHandler(handler);
        }
    }

    private static void ownership(JInvEntityLov<Row, String> lov, Jdbc jdbc) throws Exception {
        require(lov.checkValue("K"), "one-argument stock dispatch");
        var initial = checkDataSet(lov);
        int[] oldCloses = {0};
        installReader(initial, oldCloses, false);
        var borrowed = new SQLDataSet<Row>();
        int[] borrowedCloses = {0};
        installReader(borrowed, borrowedCloses, false);
        dataSetField().set(lov, borrowed);
        lov.setQueryAlias("typed_alias");
        require(lov.checkValue("K") && oldCloses[0] == 1 && borrowedCloses[0] == 0,
                "rebuild closes only displaced owned reader");
        require(jdbc.sql.getLast().contains("typed_alias"), "typed alias reaches SQL");

        var active = checkDataSet(lov);
        int[] failedCloses = {0};
        installReader(active, failedCloses, true);
        lov.setProperty("ru.inversion.dataset.query_alias", "legacy_alias");
        try {
            lov.checkValue("K");
            throw new AssertionError("close exception expected");
        } catch (ru.inversion.fx.form.lov.exceptions.JInvLovException expected) {
            require(failedCloses[0] == 1 && checkDataSet(lov) == null, "close failure clears exactly one owned handle");
        }
        require(lov.checkValue("K") && failedCloses[0] == 1, "fresh dataset recovers without closing again");
        require(jdbc.sql.getLast().contains("legacy_alias"), "property alias takes precedence");
        var beforeFilter = checkDataSet(lov);
        lov.setFilter("TITLE <> 'excluded'");
        require(lov.checkValue("K") && checkDataSet(lov) != beforeFilter
                && jdbc.binds.getLast().contains("excluded"), "changed filter reaches JDBC");
        var column = ru.inversion.fx.form.lov.AbstractEntityLovBase.class.getDeclaredField("valueColumnName");
        column.setAccessible(true);
        column.set(lov, "TITLE");
        require(lov.checkValue("K") && jdbc.sql.getLast().contains("TITLE = ?"),
                "effective protected value column reaches JDBC");
        column.set(lov, "ID");
        var beforeContext = checkDataSet(lov);
        lov.setTaskContext(new TaskContext());
        require(lov.checkValue("K") && checkDataSet(lov) != beforeContext,
                "borrowed context identity change replaces dataset");
        int queries = jdbc.binds.size();
        lov.setCheck((value, publish) -> { throw new AssertionError("custom equality shortcut"); });
        require(lov.checkValue("K") && jdbc.binds.size() == queries, "custom equal check keeps legacy shortcut");
        lov.setCheck(null);
        require(lov.checkValue("K") && jdbc.binds.size() == queries + 1, "default reset requires fresh proof");

        lov.setNativeQueryName("missing_native_query");
        require(lov.checkValue("K") && jdbc.sql.getLast().contains("FROM LOV_SOURCE"),
                "unknown native query retains the installed dataset's SQL fallback");
        var row = lov.getEntityValue();
        lov.setProperty("ru.inversion.dataset.query_alias", new Object());
        try {
            lov.checkValue("K");
            throw new AssertionError("invalid alias expected");
        } catch (ru.inversion.fx.form.lov.exceptions.JInvLovException expected) {
            require(checkDataSet(lov) == null && lov.getEntityValue() == row,
                    "failed configuration leaves no published dataset or result");
        }
        lov.setProperty("ru.inversion.dataset.query_alias", null);
        lov.setNativeQueryName("named");
        lov.setParameters(ParametersByName.of(name -> {
            require(!lov.checkValue("K"), "reentrant check is conservatively rejected");
            return "value";
        }));
        require(!lov.checkValue("K") && lov.getEntityValue() == row, "interrupted check cannot publish");
        require(jdbc.connectionCloses == 0, "ownership paths leave borrowed connection alone");
        System.out.printf("LOV-003 OWNERSHIP PASS owned=%d failed=%d borrowed=%d%n",
                oldCloses[0], failedCloses[0], borrowedCloses[0]);
    }

    private static void installReader(SQLDataSet<?> dataSet, int[] closes, boolean fail)
            throws ReflectiveOperationException {
        var reader = SQLDataSet.class.getDeclaredField("dataReader");
        reader.setAccessible(true);
        reader.set(dataSet, proxy(ISQLDataReader.class, (p, m, a) -> {
            if (!m.getName().equals("close")) throw new AssertionError(m.getName());
            closes[0]++;
            if (fail) throw new IllegalStateException("simulated owned reader close failure");
            return null;
        }));
    }

    private static SQLDataSet<?> checkDataSet(JInvEntityLov<?, ?> lov) throws ReflectiveOperationException {
        return (SQLDataSet<?>) dataSetField().get(lov);
    }

    private static java.lang.reflect.Field dataSetField() throws ReflectiveOperationException {
        var field = ru.inversion.fx.form.lov.AbstractEntityLovBase.class.getDeclaredField("valueDataSet");
        field.setAccessible(true);
        return field;
    }

    public static void main(String[] args) throws Exception {
        var test = new FutureTask<Void>(() -> { run(args[0]); return null; });
        Platform.startup(() -> Platform.runLater(test));
        try {
            test.get(15, TimeUnit.SECONDS);
        } finally {
            Platform.exit();
        }
    }
}
