package ru.inversion.fx.form.lov;

import javafx.beans.property.Property;
import ru.inversion.dataset.IParameters;
import ru.inversion.tc.TaskContext;
import ru.inversion.utils.converter.TypeConverter;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;

public class PLovParam {

    private final JInvLOV lov;

    private final String filter;
    private final BooleanSupplier admission;

    private Object result;
    private PreparedChoice prepared;
    private boolean requiresPreparedChoice;
    private int resultVersion;

    PLovParam(JInvLOV lov, String filter) {
        this(lov, filter, false);
    }

    PLovParam(JInvLOV lov, String filter, boolean requiresPreparedChoice) {
        this(lov, filter, requiresPreparedChoice, null);
    }

    PLovParam(JInvLOV lov, String filter, boolean requiresPreparedChoice, BooleanSupplier admission) {
        this.lov = lov;
        this.filter = filter;
        this.requiresPreparedChoice = requiresPreparedChoice;
        this.admission = admission;
    }

    boolean admitsReturn() {
        return admission == null || admission.getAsBoolean();
    }

    public JInvLOV getLov() {
        return lov;
    }

    public String getFilter() {
        return filter;
    }

    public Object getResult() {
        return result;
    }

    public void setResult(Object result) {
        prepared = null;
        this.result = result;
        resultVersion++;
    }

    void prepareChoice(Object[] row, Object primary, Class<?> primaryType, BooleanSupplier selectionCurrent) {
        setResult(primary);
        requiresPreparedChoice = true;
        lov.runChoiceOperation(() -> prepared = new PreparedChoice(row, primary, primaryType, selectionCurrent));
    }

    boolean publishPreparedChoice() {
        PreparedChoice choice = prepared;
        prepared = null;
        if (choice == null) {
            if (requiresPreparedChoice) {
                throw new IllegalStateException("LOV choice has no prepared return");
            }
            return false;
        }
        lov.runChoiceOperation(choice::apply);
        return true;
    }

    private record Column(JInvLOVColumn definition, String name, int width, Class<?> type, Property<?> target) {
        Column(JInvLOVColumn column) {
            this(column, column.getColumnName(), column.getWidth(), column.getColumnClass(), column.getProperty());
        }

        boolean matches(JInvLOVColumn column) {
            return definition == column && Objects.equals(name, column.getColumnName())
                    && width == column.getWidth() && type == column.getColumnClass() && target == column.getProperty();
        }
    }

    private record ReturnValue(Property<?> target, Object value) {
        @SuppressWarnings({"rawtypes", "unchecked"})
        void write() {
            requireWritable(target);
            ((Property) target).setValue(value);
        }
    }

    private final class PreparedChoice {
        private final List<Column> columns = lov.getColumnList().stream().map(Column::new).toList();
        private final Object initialValue = lov.getValue();
        private final int version = resultVersion;
        private final String sql = lov.getSqlSelect();
        private final TaskContext context = lov.getTaskContext();
        private final IParameters parameters = lov.getParameters();
        private final BooleanSupplier selectionCurrent;
        private final List<ReturnValue> writes = new ArrayList<>();
        private final Object value;

        PreparedChoice(Object[] row, Object primary, Class<?> primaryType, BooleanSupplier selectionCurrent) {
            this.selectionCurrent = selectionCurrent;
            requireCurrent(initialValue);
            if (row != null) {
                for (int i = 0; i < columns.size(); i++) {
                    Column column = columns.get(i);
                    if (column.target() != null) {
                        requireWritable(column.target());
                        Object converted = TypeConverter.convert(row[i], column.type());
                        writes.add(new ReturnValue(column.target(), converted));
                        requireCurrent(initialValue);
                    }
                }
            }
            value = TypeConverter.convert(primary, primaryType);
            requireCurrent(initialValue);
        }

        void apply() {
            if (!admitsReturn()) return;
            requireCurrent(initialValue);
            for (ReturnValue write : writes) {
                requireWritable(write.target());
            }
            Object expectedValue = initialValue;
            for (ReturnValue write : writes) {
                if (!admitsReturn()) return;
                write.write();
                if (!admitsReturn()) return;
                if (write.target() == lov.valueProperty()) {
                    expectedValue = write.value();
                }
                requireCurrent(expectedValue);
            }
            if (admitsReturn()) {
                lov.setValue(value);
                if (admitsReturn()) requireCurrent(value);
            }
        }

        private void requireCurrent(Object expectedValue) {
            List<JInvLOVColumn> actual = lov.getColumnList();
            if (actual.size() != columns.size()) {
                throw new IllegalStateException("LOV choice columns changed");
            }
            for (int i = 0; i < columns.size(); i++) {
                if (!columns.get(i).matches(actual.get(i))) {
                    throw new IllegalStateException("LOV choice columns changed");
                }
            }
            requireWritable(lov.valueProperty());
            if (version != resultVersion || !selectionCurrent.getAsBoolean() || lov.isChoiceInterrupted()
                    || !Objects.equals(sql, lov.getSqlSelect()) || context != lov.getTaskContext()
                    || parameters != lov.getParameters() || !Objects.equals(expectedValue, lov.getValue())) {
                throw new IllegalStateException("LOV choice publication was interrupted");
            }
        }
    }

    private static void requireWritable(Property<?> target) {
        if (target.isBound()) {
            throw new IllegalStateException("LOV return target is bound: " + target.getName());
        }
    }
}
