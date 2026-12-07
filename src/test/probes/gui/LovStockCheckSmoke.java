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
import ru.inversion.fx.form.ViewContext;
import ru.inversion.fx.form.AbstractBaseController.FormReturnEnum;
import ru.inversion.fx.form.controls.JInvTextField;
import ru.inversion.fx.form.lov.ILov;
import ru.inversion.fx.form.lov.JInvEntityLov;
import ru.inversion.fx.form.lov.JInvFileChooserLov;
import ru.inversion.fx.form.lov.JInvLOV;
import ru.inversion.fx.form.lov.JInvLOVChoiceDialog;
import ru.inversion.fx.form.lov.JInvDirectoryChooserLov;
import ru.inversion.fx.form.lov.PLovParam;
import ru.inversion.fx.form.lov.PLovMarkableParam;
import ru.inversion.fx.form.lov.ViewLovController;
import ru.inversion.fx.form.lov.exceptions.JInvLovException;
import ru.inversion.fx.form.valid.validators.LovValidator;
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
        Runnable beforeResult = () -> {};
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
                        beforeResult.run();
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
        if (mode.startsWith("admission-")) {
            scalarAdmission(context, jdbc, mode);
            return;
        }
        if (mode.startsWith("binding-proof-")) {
            bindingProof(context, jdbc, mode);
            return;
        }
        if (mode.equals("prepared-check")) {
            preparedCheck(context, jdbc);
            return;
        }

        if (mode.equals("scalar-dispatch")) {
            scalarDispatch(context, jdbc);
            return;
        }
        if (mode.equals("scalar-context")) {
            scalarContext(context, jdbc);
            return;
        }
        if (mode.equals("file-dispatch")) {
            fileDispatch();
            return;
        }
        if (mode.equals("legacy-dispatch")) {
            legacyDispatch(context, jdbc);
            return;
        }
        if (mode.equals("scalar-no-row")) {
            scalarNoRow();
            return;
        }
        if (mode.equals("entity-null-callback")) {
            entityNullCallback();
            return;
        }
        if (mode.equals("chooser-relative")) {
            chooserRelative();
            return;
        }
        if (mode.equals("choice-completion")) {
            choiceCompletion();
            return;
        }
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

    private static void scalarAdmission(TaskContext context, Jdbc jdbc, String mode) throws Exception {
        var lov = new JInvLOV();
        lov.setTaskContext(context);
        var source = "select ID from LOV_SOURCE where DEP = :dep and :dep = DEP";
        lov.setSqlSelect(source);
        lov.addColumn("ID", Long.class, "ID", 80, null);
        lov.setParameters(ParametersByName.of(Map.of("dep", "initial")));
        var field = new JInvTextField();
        field.setLOV(lov, true);
        var validator = new LovValidator(field);
        require(validator.validate(1L) == null && jdbc.binds.size() == 1
                && Long.valueOf(1).equals(lov.getValue()), "configured scalar establishes prior value");
        switch (mode) {
            case "admission-sql", "admission-context" -> {
                if (mode.equals("admission-sql")) {
                    lov.setSqlSelect(" ");
                } else {
                    lov.setTaskContext(null);
                }
                boolean rejected = validator.validateOnOk(1L) != null;
                rejected &= validator.validateOnOk(2L) != null;
                rejected &= validator.validate(1L) != null;
                rejected &= validator.validate(2L) != null;
                System.out.printf("invalid configuration: rejected=%s value=%s queries=%d%n",
                        rejected, lov.getValue(), jdbc.binds.size());
                require(rejected && jdbc.binds.size() == 1 && Long.valueOf(1).equals(lov.getValue()),
                        "invalid configuration rejects both true and false, equal and unequal");
                require(validator.validateOnOk(null) == null && jdbc.binds.size() == 1
                        && Long.valueOf(1).equals(lov.getValue()), "optional live null check needs no query");
                require(validator.validate(null) == null && lov.getValue() == null && jdbc.binds.size() == 1,
                        "optional live null publication clears without a query");
            }
            case "admission-null-publication" -> {
                require(lov.checkValue(null, false) && Long.valueOf(1).equals(lov.getValue()),
                        "null check without publication preserves the prior scalar");
                require(lov.checkValue(null, true) && lov.getValue() == null,
                        "ordinary null publication clears the scalar");
                lov.setValue(1L);
                lov.valueProperty().addListener((observable, before, value) -> {
                    if (value == null) {
                        lov.setValue(2L);
                    }
                });
                boolean rejected = validator.validate(null) != null;
                System.out.printf("null publication: rejected=%s value=%s queries=%d%n",
                        rejected, lov.getValue(), jdbc.binds.size());
                require(rejected && Long.valueOf(2).equals(lov.getValue()) && jdbc.binds.size() == 1,
                        "null publication rejects a restored nonnull scalar without SQL or rollback");
            }
            case "admission-closed-null" -> {
                lov.close();
                lov.setTaskContext(null);
                require(validator.validate(null) != null && validator.validateOnOk(null) != null
                        && validator.validate(2L) != null && Long.valueOf(1).equals(lov.getValue())
                        && jdbc.binds.size() == 1, "closed stock scalar rejects null and invalid configuration without publishing");
            }
            case "admission-bind" -> {
                for (String mutation : List.of("SQL", "context", "column", "parameters")) {
                    lov.setSqlSelect(source);
                    lov.setTaskContext(context);
                    lov.getColumnList().getFirst().setColumnName("ID");
                    int[] invocations = {0};
                    lov.setParameters(ParametersByName.of(name -> {
                        if (++invocations[0] == 1) {
                            switch (mutation) {
                                case "SQL" -> lov.setSqlSelect("select ID from REPLACEMENT");
                                case "context" -> lov.setTaskContext(null);
                                case "column" -> lov.getColumnList().getFirst().setColumnName("OTHER");
                                case "parameters" -> lov.setParameters(ParametersByName.of(Map.of("dep", "new")));
                            }
                        }
                        return "old";
                    }));
                    boolean rejected = validator.validate(2L) != null;
                    System.out.printf("bind mutation %s: rejected=%s calls=%d queries=%d value=%s%n",
                            mutation, rejected, invocations[0], jdbc.binds.size(), lov.getValue());
                    require(rejected && invocations[0] > 0 && invocations[0] <= 2 && jdbc.binds.size() == 1
                            && Long.valueOf(1).equals(lov.getValue()) && jdbc.prepares == jdbc.closes,
                            "bind mutation stops stale " + mutation + " before SQL and closes owned statement");
                }
            }
            case "admission-publication" -> {
                lov.valueProperty().addListener((observable, before, value) -> {
                    try {
                        lov.close();
                    } catch (Exception failure) {
                        throw new AssertionError(failure);
                    }
                });
                boolean rejected = validator.validate(2L) != null;
                System.out.printf("retirement during publication: rejected=%s queries=%d value=%s%n",
                        rejected, jdbc.binds.size(), lov.getValue());
                require(rejected && jdbc.binds.size() == 2 && Long.valueOf(2).equals(lov.getValue())
                        && jdbc.prepares == jdbc.closes, "postpublication retirement rejects success without rollback");
                require(validator.validateOnOk(2L) != null && jdbc.binds.size() == 2, "closed provider does not reopen");
            }
            case "admission-query" -> {
                jdbc.beforeResult = () -> lov.setSqlSelect("select ID from REPLACEMENT");
                require(validator.validate(2L) != null && jdbc.binds.size() == 2
                        && Long.valueOf(1).equals(lov.getValue()) && jdbc.prepares == jdbc.closes,
                        "change after execute rejects success before scalar publication");
            }
            case "admission-dynamic" -> {
                int[] invocations = {0};
                lov.setParameters(ParametersByName.of(name -> "dynamic-" + ++invocations[0]));
                require(validator.validateOnOk(2L) == null && invocations[0] == 2
                        && jdbc.binds.size() == 2 && jdbc.binds.getLast().equals(List.of("dynamic-1", "dynamic-2", 2L))
                        && Long.valueOf(1).equals(lov.getValue()) && jdbc.prepares == jdbc.closes,
                        "unchanged definition evaluates once per actual bind without publishing on false");
            }
            default -> throw new AssertionError(mode);
        }
        require(jdbc.connectionCloses == 0, "borrowed context connection stays open");
        System.out.printf("LOV-004A PASS %s queries=%d prepares=%d closes=%d%n",
                mode, jdbc.binds.size(), jdbc.prepares, jdbc.closes);
    }

    private static void scalarDispatch(TaskContext context, Jdbc jdbc) throws Exception {
        var lov = new JInvLOV();
        lov.setTaskContext(context);
        lov.setSqlSelect("select ID from LOV_SOURCE where DEP = :dep and :dep = DEP");
        lov.addColumn("ID", Long.class, "ID", 80, null);
        var dep = new AtomicReference<>("A");
        lov.setParameters(ParametersByName.of(name -> dep.get()));
        var field = new JInvTextField();
        field.setLOV(lov, true);
        var validator = new LovValidator(field);
        lov.setValue(1L);
        jdbc.miss = true;
        require(!lov.checkValue("1") && jdbc.binds.size() == 1 && Long.valueOf(1).equals(lov.getValue()),
                "direct scalar lookup rejects miss without publication");
        require(jdbc.sql.getLast().startsWith("select 1 where exists"), "installed PostgreSQL mode omits dual");
        require(validator.validateOnOk("1") != null && jdbc.binds.size() == 2,
                "scalar validator checks and rejects equal-key miss");
        require(validator.validate("2") != null && jdbc.binds.size() == 3 && Long.valueOf(1).equals(lov.getValue()),
                "normal scalar validation rejects an unequal miss without publication");
        jdbc.miss = false;
        dep.set("B");
        require(validator.validateOnOk("2") == null && jdbc.binds.getLast().equals(List.of("B", "B", 2L))
                && Long.valueOf(1).equals(lov.getValue()), "actual bind order and false do not publish");
        require(validator.validate("2") == null && Long.valueOf(2).equals(lov.getValue()),
                "successful true validation publishes converted scalar");
        int queries = jdbc.binds.size();
        require(validator.validateOnOk(null) == null && jdbc.binds.size() == queries, "scalar optional null avoids SQL");
        field.setAppendFromLOV(true);
        require(validator.validateOnOk("\"3\", 4") == null && jdbc.binds.size() == queries + 2
                && Long.valueOf(2).equals(lov.getValue()), "quoted append validates each candidate without publication");
        field.setAppendFromLOV(false);
        field.setValidateFromLOV(false);
        require(validator.isDisabled(), "control disable flag reaches validator");
        field.setValidateFromLOV(true);
        lov.setCheck((value, publish) -> false);
        require(validator.validateOnOk("9") != null && jdbc.binds.size() == queries + 2,
                "custom scalar predicate keeps control");
        lov.setCheck(null);
        lov.setSqlSelect("select ID from REPLACEMENT where DEP = :other");
        lov.setParameters(ParametersByName.of(Map.of("other", "C")));
        require(validator.validateOnOk("2") == null && jdbc.sql.getLast().contains("REPLACEMENT")
                && jdbc.binds.getLast().equals(List.of("C", 2L)), "replacement SQL and parameters reach JDBC");
        jdbc.reject = true;
        require(validator.validate("3") != null && Long.valueOf(2).equals(lov.getValue()), "query exception does not publish");
        jdbc.reject = false;
        require(jdbc.prepares == jdbc.closes, "locally owned statements close exactly once");
        lov.close();
        lov.close();
        require(validator.validateOnOk("2") != null && jdbc.prepares == jdbc.closes && jdbc.connectionCloses == 0,
                "closed owner cannot reopen actor statement or close borrowed connection");
        System.out.printf("LOV-004 SCALAR PASS queries=%d prepares=%d closes=%d%n", jdbc.binds.size(), jdbc.prepares, jdbc.closes);
    }

    private static void scalarContext(TaskContext context, Jdbc original) throws Exception {
        var lov = new JInvLOV();
        lov.setTaskContext(context);
        lov.setSqlSelect("select ID, OTHER from LOV_SOURCE where DEP = :dep");
        lov.addColumn("ID", Long.class, "ID", 80, null);
        lov.setParameters(ParametersByName.of(Map.of("dep", "original")));
        var field = new JInvTextField();
        field.setLOV(lov, true);
        var validator = new LovValidator(field);
        require(validator.validate("1") == null && original.binds.size() == 1, "initial context is used");

        var replacement = new Jdbc();
        var connection = replacement.connection();
        lov.setTaskContext(new TaskContext() {
            @Override public Connection getConnection() { return connection; }
        });
        lov.getColumnList().clear();
        lov.addColumn("OTHER", Long.class, "Other", 80, null);
        var notifications = new ArrayList<Object>();
        lov.valueProperty().addListener((observable, before, value) -> notifications.add(value));
        require(validator.validate("1") == null && replacement.binds.size() == 1 && original.binds.size() == 1
                && replacement.sql.getLast().contains("q.OTHER") && notifications.isEmpty(),
                "new context and column are used without an equal scalar notification");
        lov.setParameters(ParametersByName.of(name -> {
            try {
                lov.close();
            } catch (Exception failure) {
                throw new AssertionError(failure);
            }
            return "retired";
        }));
        require(validator.validate("2") != null && replacement.binds.size() == 1
                && replacement.prepares == replacement.closes && notifications.isEmpty(),
                "retirement from a bind callback stops execution and closes the owned statement");
        require(validator.validateOnOk("2") != null && replacement.connectionCloses == 0,
                "closed instance cannot reopen and leaves replacement connection borrowed");
        System.out.println("LOV-004 CONTEXT PASS");
    }

    private static void fileDispatch() throws Exception {
        var folder = java.nio.file.Files.createTempDirectory(java.nio.file.Path.of("target/lov-004"), "file-");
        var file = java.nio.file.Files.createFile(folder.resolve("existing.txt")).toFile();
        var missing = folder.resolve("new.txt").toFile();
        var noParent = folder.resolve("missing/new.txt").toFile();
        var lov = new JInvFileChooserLov();
        var field = new JInvTextField();
        field.setLOV(lov, true);
        var validator = new LovValidator(field);
        require(validator.validateOnOk(missing.getPath()) != null && lov.getValue() == null,
                "file validator rejects a nonexistent Open path");
        require(lov.checkValue(file) && !lov.checkValue(folder.toFile()), "direct file Open accepts a regular file only");
        require(validator.validateOnOk(file) == null && validator.validateOnOk(file.getPath()) == null
                && lov.getValue() == null, "typed and String file checks do not publish on OK");
        require(validator.validate(file.getPath()) == null && lov.getValue().equals(file), "true publishes a typed File");
        require(validator.validateOnOk(null) == null && validator.validateOnOk("") == null
                && lov.checkValue(new java.io.File("")) && lov.getValue().equals(file),
                "optional file checks are nonpublishing");
        lov.showSaveProperty().set(true);
        require(lov.checkValue(missing) && validator.validateOnOk(missing.getPath()) == null
                && validator.validateOnOk(noParent.getPath()) != null
                && validator.validateOnOk(folder.toString()) != null && !missing.exists(), "Save semantics do not create files");
        require(validator.validateOnOk(123) != null, "unsupported type is rejected");
        lov.setCheck((candidate, publish) -> false);
        require(validator.validateOnOk(file) == null && validator.validateOnOk(missing) != null,
                "custom file predicate retains legacy equal-value shortcut");
        System.out.println("LOV-004 FILE PASS");
    }

    private static void legacyDispatch(TaskContext context, Jdbc jdbc) throws Exception {
        var field = new JInvTextField();
        var validator = new LovValidator(field);
        var one = new JInvLOV() {
            @Override public boolean checkValue(Object value) { return false; }
        };
        field.setLOV(one, true);
        require(!one.checkValue("x") && validator.validateOnOk("x") == null,
                "external one-argument override retains inherited two-argument semantics");
        var two = new JInvLOV() {
            @Override public boolean checkValue(Object value, boolean publish) { return publish; }
        };
        field.setLOV(two, true);
        require(validator.validate("x") == null && validator.validateOnOk("x") != null,
                "external two-argument override retains validator dispatch");
        var both = new JInvLOV() {
            @Override public boolean checkValue(Object value) { return true; }
            @Override public boolean checkValue(Object value, boolean publish) { return false; }
        };
        field.setLOV(both, true);
        require(both.checkValue("x") && validator.validate("x") != null,
                "external overloads remain independent");

        var hidden = new JInvLOV();
        hidden.setTaskContext(context);
        hidden.setSqlSelect("select ID, SHOWN from LOV_SOURCE");
        hidden.addColumn("ID", Long.class, "ID", 0, null);
        hidden.addColumn("SHOWN", Long.class, "SHOWN", 80, null);
        field.setLOV(hidden, true);
        require(validator.validateOnOk("x") == null && jdbc.binds.isEmpty()
                && "SHOWN".equals(hidden.getValueColumn().getColumnName()),
                "hidden-first mismatch remains on legacy two-argument route");
        hidden.getColumnList().removeLast();
        require(validator.validateOnOk("x") == null && hidden.getValueColumn() == null && jdbc.binds.isEmpty(),
                "all-hidden layout retains legacy two-argument route");
        hidden.close();
        require(validator.validateOnOk("x") == null && jdbc.binds.isEmpty(),
                "deferred all-hidden layout stays outside stock admission");

        var markableType = Class.forName("ru.inversion.fx.form.controls.filter.impl.ChoiceFilterController$JInvLOVMarkable");
        var ctor = markableType.getDeclaredConstructor(Class.class);
        ctor.setAccessible(true);
        var markable = (JInvLOV) ctor.newInstance(Row.class);
        markable.setTaskContext(context);
        markable.setSqlSelect("select ID from LOV_SOURCE");
        markable.addColumn("ID", Long.class, "ID", 80, null);
        field.setLOV(markable, true);
        require(validator.validateOnOk("x") == null && jdbc.binds.isEmpty(),
                "local markable keeps its specialized legacy route");
        System.out.println("LOV-004 LEGACY PASS");
    }

    private static final class ScalarRows extends SQLDataSet<Object[]> {
        Object[] selected;
        @Override public boolean isEmpty() { return selected == null; }
        @Override public Object[] getCurrentRow() { return selected; }
    }

    private static void scalarNoRow() throws Exception {
        var provider = new JInvLOV();
        provider.addColumn("ID", Long.class, "ID", 80, null);
        var target = new SimpleStringProperty("before");
        provider.addColumn("TITLE", String.class, "Title", 80, target);
        var constructor = PLovParam.class.getDeclaredConstructor(JInvLOV.class, String.class);
        constructor.setAccessible(true);
        var data = constructor.newInstance(provider, "");
        var controller = new JInvLOVChoiceDialog();
        controller.setDataObject(data);
        setFixtureField(ViewLovController.class, controller, "paramObject", data);
        setFixtureField(ViewLovController.class, controller, "lov", provider);
        var rows = new ScalarRows();
        setFixtureField(JInvLOVChoiceDialog.class, controller, "dataSet", rows);
        var onOK = ViewLovController.class.getDeclaredMethod("onOK");
        onOK.setAccessible(true);
        require(!(boolean) onOK.invoke(controller) && "before".equals(target.get()),
                "ordinary scalar OK without a row is vetoed");
        rows.selected = new Object[]{null, "selected"};
        require((boolean) onOK.invoke(controller) && data.getResult() == null && "before".equals(target.get()),
                "a real row with a null return is staged without dependent writes");
        var terminal = JInvLOV.class.getDeclaredMethod("completeChoice", FormReturnEnum.class,
                PLovParam.class, BiConsumer.class);
        terminal.setAccessible(true);
        var outcomes = new ArrayList<Boolean>();
        BiConsumer<Boolean, ILov<Object>> callback = (accepted, source) -> outcomes.add(accepted);
        terminal.invoke(provider, FormReturnEnum.RET_OK, data, callback);
        require(provider.getValue() == null && "selected".equals(target.get()) && outcomes.equals(List.of(true)),
                "accepted completion publishes the selected row even with a null return");
        System.out.println("LOV-004 SCALAR ROW PASS");
    }

    private static void setFixtureField(Class<?> type, Object owner, String name, Object value)
            throws ReflectiveOperationException {
        var field = type.getDeclaredField(name);
        field.setAccessible(true);
        field.set(owner, value);
    }

    private static void entityNullCallback() throws Exception {
        var lov = new JInvEntityLov<Row, String>(Row.class, "ID", Row::getId);
        var row = new Row();
        row.setId("K");
        var complete = JInvEntityLov.class.getDeclaredMethod("choiceResult", boolean.class, Object.class, BiConsumer.class);
        complete.setAccessible(true);
        complete.invoke(lov, true, row, null);
        require(lov.getEntityValue() == row && "K".equals(lov.getValue()), "null callback permits entity publication");
        var results = new ArrayList<Boolean>();
        BiConsumer<Boolean, ILov<String>> callback = (accepted, source) -> results.add(accepted);
        complete.invoke(lov, false, null, callback);
        require(lov.getEntityValue() == row && results.equals(List.of(false)), "entity cancel reports once without writes");
        System.out.println("LOV-004 ENTITY COMPLETION PASS");
    }

    private static void chooserRelative() {
        var reachedNativeBoundary = new IllegalStateException("before native chooser");
        var view = new ViewContext(new javafx.stage.Stage()) {
            @Override public javafx.stage.Stage getStageOrPrimaryStage() { throw reachedNativeBoundary; }
        };
        var missing = "lov-004-relative-" + java.util.UUID.randomUUID() + ".txt";
        int reached = 0;
        for (var provider : List.of(new JInvFileChooserLov(), new JInvDirectoryChooserLov())) {
            try {
                provider.showChoiceList(view, missing, null);
                throw new AssertionError("native boundary was not reached");
            } catch (RuntimeException failure) {
                if (failure == reachedNativeBoundary) {
                    reached++;
                } else {
                    System.out.println(provider.getClass().getSimpleName() + ": " + failure);
                }
            }
        }
        require(reached == 2, "relative path reaches both native boundaries without showing");
        System.out.println("LOV-004 CHOOSER PATH PASS");
    }

    private static void choiceCompletion() throws Exception {
        var scalar = new JInvLOV();
        scalar.addColumn("ID", Long.class, "ID", 80, null);
        scalar.setValue(1L);
        var constructor = PLovParam.class.getDeclaredConstructor(JInvLOV.class, String.class);
        constructor.setAccessible(true);
        var data = constructor.newInstance(scalar, "");
        var terminal = JInvLOV.class.getDeclaredMethod("completeChoice", FormReturnEnum.class,
                PLovParam.class, BiConsumer.class);
        terminal.setAccessible(true);
        var scalarResults = new ArrayList<String>();
        BiConsumer<Boolean, ILov<Object>> scalarCallback =
                (ok, provider) -> scalarResults.add(ok + ":" + provider.getValue());
        terminal.invoke(scalar, FormReturnEnum.RET_CANCEL, data, scalarCallback);
        require(scalarResults.equals(List.of("false:1")), "normal scalar cancel reports once with prior value");
        terminal.invoke(scalar, FormReturnEnum.RET_OK, data, scalarCallback);
        require(scalarResults.equals(List.of("false:1", "true:null")), "accepted null row value publishes before callback");
        data.setResult("4");
        terminal.invoke(scalar, FormReturnEnum.RET_OK, data, null);
        require(Long.valueOf(4).equals(scalar.getValue()), "null scalar callback still publishes converted result");
        scalar.valueProperty().bind(new javafx.beans.property.SimpleObjectProperty<>(7L));
        try {
            terminal.invoke(scalar, FormReturnEnum.RET_OK, data, scalarCallback);
            throw new AssertionError("scalar publication failure expected");
        } catch (java.lang.reflect.InvocationTargetException failure) {
            require(failure.getCause() instanceof RuntimeException && scalarResults.size() == 2,
                    "publication failure does not report success");
        }
        scalar.valueProperty().unbind();
        var callbackFailure = new IllegalStateException("fixture callback failed");
        BiConsumer<Boolean, ILov<Object>> throwing = (ok, provider) -> {
            scalarResults.add("thrown:" + ok);
            throw callbackFailure;
        };
        try {
            terminal.invoke(scalar, FormReturnEnum.RET_OK, data, throwing);
            throw new AssertionError("callback exception expected");
        } catch (java.lang.reflect.InvocationTargetException failure) {
            require(failure.getCause() == callbackFailure && scalarResults.size() == 3
                    && "thrown:true".equals(scalarResults.getLast()), "callback failure never produces a second outcome");
        }

        var directory = new JInvDirectoryChooserLov();
        directory.setFileName("child.txt");
        var selected = new java.io.File("target/lov-004").getAbsoluteFile();
        var directoryTerminal = JInvDirectoryChooserLov.class.getDeclaredMethod("completeChoice", java.io.File.class,
                BiConsumer.class);
        directoryTerminal.setAccessible(true);
        var directoryResults = new ArrayList<Boolean>();
        BiConsumer<Boolean, ILov<java.io.File>> directoryCallback = (ok, provider) -> directoryResults.add(ok);
        directoryTerminal.invoke(directory, selected, directoryCallback);
        directoryTerminal.invoke(directory, null, directoryCallback);
        require(directoryResults.equals(List.of(true, false))
                && directory.getValue().equals(new java.io.File(selected, "child.txt")),
                "directory selection retains optional file name and cancel reports false once");

        var markableType = Class.forName("ru.inversion.fx.form.controls.filter.impl.ChoiceFilterController$JInvLOVMarkable");
        var markableCtor = markableType.getDeclaredConstructor(Class.class);
        markableCtor.setAccessible(true);
        var markable = (JInvLOV) markableCtor.newInstance(Row.class);
        var markableData = new PLovMarkableParam<>(Row.class, markable, "");
        markableData.setResult("13");
        var markerTerminal = markableType.getDeclaredMethod("completeChoice", FormReturnEnum.class,
                PLovMarkableParam.class, BiConsumer.class);
        markerTerminal.setAccessible(true);
        var markableResults = new ArrayList<String>();
        BiConsumer<Boolean, ILov<Object>> markerCallback =
                (ok, provider) -> markableResults.add(ok + ":" + provider.getValue());
        markerTerminal.invoke(markable, FormReturnEnum.RET_OK, markableData, markerCallback);
        markerTerminal.invoke(markable, FormReturnEnum.RET_CANCEL, markableData, markerCallback);
        require(markableResults.equals(List.of("true:13", "false:13")) && Long.valueOf(13).equals(markable.getValue()),
                "markable retains Long marker semantics and reports cancel once");
        System.out.println("LOV-004 TERMINAL PASS");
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
            require(!lov.checkValue("K", true) && jdbc.binds.size() == 2 && lov.getEntityValue() == previous
                    && "first".equals(target.get()) && lov.getValueCallback() == replacement,
                    "genuine callback replacement rejects stale success before writes");
            require(lov.checkValue("K", true) && jdbc.binds.size() == 3 && lov.getEntityValue() != previous
                    && "fresh".equals(target.get()),
                    "next check queries and publishes with the replacement");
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

    private static void bindingProof(TaskContext context, Jdbc jdbc, String mode) {
        var lov = new JInvEntityLov<Row, String>(Row.class, "ID", Row::getId);
        lov.setTaskContext(context);
        var first = new SimpleStringProperty("before");
        var target = new SimpleStringProperty("before");
        int[] counts = new int[4];
        first.addListener((o, a, b) -> counts[2]++);
        target.addListener((o, a, b) -> counts[3]++);
        boolean[] mutate = {false};
        javafx.util.Callback<Row, String> replacement = row -> {
            counts[1]++;
            return "replacement:" + row.getTitle();
        };
        lov.bindProperty(first, row -> {
            counts[0]++;
            if (mutate[0] && mode.equals("binding-proof-prepare")) lov.bindProperty(target, replacement);
            return row.getTitle();
        });
        if (!mode.equals("binding-proof-add")) lov.bindProperty(target, Row::getTitle);
        require(lov.checkValue("K", true) && lov.checkValue("K", true)
                && jdbc.binds.size() == 1 && counts[0] == 1, "initial check publishes and reuses proof");
        var previous = lov.getEntityValue();
        jdbc.title = "fresh";
        if (mode.equals("binding-proof-add") || mode.equals("binding-proof-rebind")) {
            lov.bindProperty(target, replacement);
            boolean accepted = lov.checkValue("K", true);
            System.out.printf("%s accepted=%s queries=%d callbacks=%d/%d notifications=%d/%d target=%s%n",
                    mode, accepted, jdbc.binds.size(), counts[0], counts[1], counts[2], counts[3], target.get());
            require(accepted && jdbc.binds.size() == 2 && counts[0] == 2 && counts[1] == 1
                    && counts[2] == 2 && counts[3] == (mode.endsWith("-add") ? 1 : 2)
                    && "replacement:fresh".equals(target.get()) && lov.getEntityValue() != previous,
                    "changed property binding invalidates proof and publishes once");
        } else {
            if (mode.equals("binding-proof-apply")) {
                first.addListener((o, a, b) -> {
                    if (mutate[0]) lov.bindProperty(target, replacement);
                });
            }
            mutate[0] = true;
            boolean rejected = false;
            try {
                lov.setValue("K");
            } catch (JInvLovException expected) {
                rejected = true;
            }
            boolean apply = mode.equals("binding-proof-apply");
            require(rejected && jdbc.binds.size() == 2 && counts[0] == 2 && counts[1] == 0
                    && counts[2] == (apply ? 2 : 1) && counts[3] == 1
                    && (apply ? "fresh" : "first").equals(first.get()) && "first".equals(target.get())
                    && (lov.getEntityValue() != previous) == apply, "mutation stops stale publication");
            mutate[0] = false;
            require(lov.checkValue("K", true) && jdbc.binds.size() == 3 && counts[0] == 3 && counts[1] == 1
                    && counts[2] == 2 && counts[3] == 2 && "replacement:fresh".equals(target.get()),
                    "next check queries and applies replacement once");
            System.out.printf("%s queries=%d callbacks=%d/%d notifications=%d/%d target=%s%n",
                    mode, jdbc.binds.size(), counts[0], counts[1], counts[2], counts[3], target.get());
        }
    }

    private static void preparedCheck(TaskContext context, Jdbc jdbc) {
        var lov = new JInvEntityLov<Row, String>(Row.class, "ID", Row::getId);
        lov.setTaskContext(context);
        var target = new SimpleStringProperty("untouched");
        int[] calls = {0};
        boolean[] reject = {false};
        lov.bindProperty(target, row -> {
            calls[0]++;
            if (reject[0]) throw new IllegalArgumentException("projection");
            return row.getTitle();
        });
        require(lov.checkValue("K", false) && jdbc.binds.size() == 1 && calls[0] == 0
                && lov.getEntityValue() == null && "untouched".equals(target.get()),
                "existence only does not project returns");
        require(lov.checkValue("K", true) && jdbc.binds.size() == 2 && calls[0] == 1
                && "first".equals(target.get()), "publishing check prepares once");
        require(lov.checkValue("K", true) && jdbc.binds.size() == 2 && calls[0] == 1, "initial proof reused");
        var prior = lov.getEntityValue();
        reject[0] = true;
        jdbc.title = "fresh";
        expectSetterFailure(lov, "K");
        require(jdbc.binds.size() == 3 && calls[0] == 2 && lov.getEntityValue() == prior
                && "first".equals(target.get()), "explicit same-key preparation failure preserves row and target");
        reject[0] = false;
        require(lov.checkValue("K", true) && jdbc.binds.size() == 4 && calls[0] == 3
                && "fresh".equals(target.get()) && lov.getEntityValue() != prior, "failed preparation clears proof");
        System.out.printf("LOV-005 PREPARED CHECK PASS queries=%d callbacks=%d prepares=%d closes=%d%n",
                jdbc.binds.size(), calls[0], jdbc.prepares, jdbc.closes);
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
            boolean accepted = false;
            boolean reportedFailure = false;
            try {
                accepted = lov.checkValue("K");
            } catch (JInvLovException failure) {
                if (!mode.equals("publication-failure")) throw failure;
                reportedFailure = true;
            }
            require(jdbc.binds.size() == 2, "same key makes one additional lookup");
            if (mode.equals("publication-success")) {
                require(lov.getEntityValue() != first && "fresh".equals(lov.getEntityValue().getTitle()),
                        "same key loads a different row");
                require(accepted && lov.checkValue("K") && jdbc.binds.size() == 3,
                        "successful non-cacheable publication stays successful");
            } else {
                if (mode.equals("publication-nested")) require(nested.equals(List.of(false)), "nested rejected once");
                if (mode.equals("publication-failure")) {
                    require(reportedFailure && errors.isEmpty(), "known bound write fails outside the FX listener");
                }
                require(!accepted && lov.getEntityValue() == first && "K".equals(lov.getValue()),
                        "interrupted or invalid preparation keeps the prior row and key: " + mode);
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
