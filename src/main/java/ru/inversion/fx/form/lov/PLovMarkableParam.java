package ru.inversion.fx.form.lov;

public class PLovMarkableParam<T> extends PLovParam {

    private final Class<T> rowClass;
    private final boolean stageReturn;

    public PLovMarkableParam(Class<T> rowClass, JInvLOV lov, String filter) {
        this(rowClass, lov, filter, false);
    }

    public PLovMarkableParam(Class<T> rowClass, JInvLOV lov, String filter, boolean stageReturn) {
        super(lov, filter, stageReturn);
        this.stageReturn = stageReturn;
        this.rowClass = rowClass;
    }

    public Class<T> getRowClass() {
        return rowClass;
    }

    boolean stagesReturn() {
        return stageReturn;
    }

    public PLovMarkableParam(Class<T> rowClass, JInvLOV lov, String filter,
            java.util.function.BooleanSupplier admission) {
        super(lov, filter, true, admission);
        this.rowClass = rowClass;
        this.stageReturn = true;
    }
}
