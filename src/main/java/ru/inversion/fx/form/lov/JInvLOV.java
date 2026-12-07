package ru.inversion.fx.form.lov;

import javafx.beans.property.Property;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import ru.inversion.dataset.IParameters;
import ru.inversion.dataset.parser.SQLParser;
import ru.inversion.fx.app.BaseApp;
import ru.inversion.fx.app.es.JInvErrorService;
import ru.inversion.fx.form.AbstractBaseController;
import ru.inversion.fx.form.FXFormLauncher;
import ru.inversion.fx.form.ViewContext;
import ru.inversion.fx.form.lov.exceptions.JInvLovException;
import ru.inversion.tc.TaskContext;
import ru.inversion.utils.U;
import ru.inversion.utils.converter.TypeConverter;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Function;

/**
 *
 * @author antonovdi
 */
public class JInvLOV extends AbstractLovBase<Object> implements AutoCloseable {

    protected static final ResourceBundle fore = ResourceBundle.getBundle("fore");

	private final StringProperty sqlSelect	= new SimpleStringProperty( );

	private TaskContext	taskContext;

	//private IParameters	parameters;

	private List< JInvLOVColumn > columnList;

	/**
     * @param taskContext */
	public void setTaskContext( TaskContext taskContext ) {
		this.taskContext = taskContext;
	}
	public TaskContext getTaskContext( ) {
		return taskContext;
	}

	/**
     * @return  */
	public final String getSqlSelect( ) {
		return sqlSelect.get();
	}
	public final void setSqlSelect( String sqlSelect ) {
		this.sqlSelect.set(sqlSelect);
	}
	public final StringProperty sqlSelectProperty() {
		return sqlSelect;
	}

	/**
     * @param columnName
     * @param columnClass
     * @param title
     * @param size
     * @param bindProperty */
	public void addColumn( String columnName, Class columnClass, String title, int size, Property<?> bindProperty ) {
		if( columnList == null )
			columnList = new ArrayList<>();
		columnList.add( new JInvLOVColumn( columnName, columnClass, title, size, bindProperty ));
	}

    /** */
	public JInvLOVColumn getValueColumn() {

		for( JInvLOVColumn c : getColumnList() ) {
			if( c.getWidth() != 0 ) {
                return c;
            }
		}
		return null;
	}

	public List<JInvLOVColumn> getColumnList() {
		return U.nvl( columnList, Collections.<JInvLOVColumn>emptyList() );
	}


    @Override
    public void showChoiceList(ViewContext vc, String filterString, BiConsumer<Boolean,ILov<Object>> clb) {
        launchChoice(vc, filterString, clb, null);
    }

    @Override
    public void showAttachedChoice(ViewContext vc, String filterString, BiConsumer<Boolean, ILov<Object>> clb,
            java.util.function.BooleanSupplier admission) {
        if (getClass() == JInvLOV.class) {
            launchChoice(vc, filterString, clb, admission);
        } else {
            super.showAttachedChoice(vc, filterString, clb, admission);
        }
    }

    private void launchChoice(ViewContext vc, String filterString, BiConsumer<Boolean, ILov<Object>> clb,
            java.util.function.BooleanSupplier admission) {
        if (!canOpenChoice(admission, clb)) return;
        try {
            if (getColumnList().isEmpty()) {
                throw new IllegalStateException(fore.getString("NE_OPREDELENY_STOLBCY_DLYA_LOV"));
            }

			if( isSkipFilterString ())
				filterString = "%";

			final PLovParam lovParam = new PLovParam(this, filterString, getClass() == JInvLOV.class, admission);

			new FXFormLauncher<PLovParam>(getTaskContext(), vc, "ru/inversion/fx/form/lov/fxml/ViewLov.fxml")
					.bundle(BaseApp.APP().getCommonResourceBundle())
					.dataObject(lovParam)
					.dialogMode(AbstractBaseController.FormModeEnum.VM_CHOICE)
					.callback((formReturnEnum, controller) -> completeChoice(formReturnEnum, lovParam, clb))
					.modal(true)
					.show();

//            JInvLOVChoiceDialog lovDialog = new JInvLOVChoiceDialog(vc.getStage(), this, filterString);
//
//            /**
//             * если маленький лов устанавливаем позицию окна
//             */
//            if (this.isSmallLov()) {
//                Rectangle2D primaryScreenBounds = Screen.getPrimary().getVisualBounds();
//                lovDialog.setX(primaryScreenBounds.getMinX() + this.getPosition().getKey());
//                lovDialog.setY(primaryScreenBounds.getMinY() + this.getPosition().getValue()+1);
//            }
//
//            Optional<Object> op = lovDialog.showAndWait();
//			op.ifPresent(o -> setValue(TypeConverter.convert(o, getColumnList().get(0).getColumnClass())));
//            clb.accept(op.isPresent(), this);

        } catch (Throwable th) {
            JInvErrorService.handleException(vc.getStage(), th);
        }

    }


    private void completeChoice(AbstractBaseController.FormReturnEnum result, PLovParam data,
            BiConsumer<Boolean, ILov<Object>> callback) {
        completeChoiceReturn(result, data, callback, getClass() == JInvLOV.class, null);
    }

    protected final void completeChoiceReturn(AbstractBaseController.FormReturnEnum result, PLovParam data,
            BiConsumer<Boolean, ILov<Object>> callback, boolean reportsCancel, Class<?> legacyType) {
        if (result == AbstractBaseController.FormReturnEnum.RET_OK) {
            if (closed || !data.admitsReturn()) {
                data.setResult(null);
            } else if (!data.publishPreparedChoice()) {
                Class<?> type = legacyType == null ? getColumnList().getFirst().getColumnClass() : legacyType;
                setValue(TypeConverter.convert(data.getResult(), type));
            }
            if (callback != null) {
                callback.accept(!closed && data.admitsReturn(), this);
            }
        } else if (reportsCancel && result == AbstractBaseController.FormReturnEnum.RET_CANCEL) {
            data.setResult(null);
            if (callback != null) {
                callback.accept(false, this);
            }
        }
    }

    protected final boolean canOpenChoice(java.util.function.BooleanSupplier admission,
            BiConsumer<Boolean, ILov<Object>> callback) {
        if (!closed && (admission == null || admission.getAsBoolean())) return true;
        if (callback != null) callback.accept(false, this);
        return false;
    }

    private BiPredicate<Object, Boolean> defaultCheck;
    private boolean closed;

    private boolean publishingChoice;
    private boolean choiceInterrupted;

    final void runChoiceOperation(Runnable operation) {
        if (publishingChoice) {
            choiceInterrupted = true;
            throw new IllegalStateException("Reentrant LOV choice publication");
        }
        publishingChoice = true;
        choiceInterrupted = false;
        try {
            operation.run();
        } finally {
            publishingChoice = false;
        }
    }

    final boolean isChoiceInterrupted() {
        return closed || choiceInterrupted;
    }

    @Override
    protected BiPredicate<Object, Boolean> createDefaultCheck() {
        defaultCheck = super.createDefaultCheck();
        return defaultCheck;
    }

    @Override
    Boolean checkConcreteDefault(Object candidate, boolean publish, BiPredicate<Object, Boolean> check) {
        return checkConcreteDefault(candidate, publish, check, null);
    }

    @Override
    public boolean checkAttachedValue(Object candidate, boolean publish, java.util.function.BooleanSupplier admission) {
        if (!admitted(admission)) return false;
        if (usesDefaultCheck(defaultCheck)) {
            Boolean concrete = checkConcreteDefault(candidate, publish, defaultCheck, admission);
            if (concrete != null) return concrete;
        }
        return super.checkAttachedValue(candidate, publish, admission);
    }

    private Boolean checkConcreteDefault(Object candidate, boolean publish, BiPredicate<Object, Boolean> check,
            java.util.function.BooleanSupplier admission) {
        if (getClass() != JInvLOV.class || (check != null && check != defaultCheck)) {
            return null;
        }
        JInvLOVColumn column = getValueColumn();
        if (!isCoherentColumn(column)) {
            return null;
        }
        if (closed) {
            throw checkFailure(new IllegalStateException("LOV is closed"));
        }
        if (!admitted(admission)) return false;
        if (candidate == null) {
            if (publish && getValue() != null) {
                setValue(null);
                if (!admitted(admission)) return false;
                if (closed) {
                    throw checkFailure(new IllegalStateException("LOV is closed"));
                }
                if (getValue() != null) {
                    throw checkFailure(new IllegalStateException("LOV value changed during publication"));
                }
            }
            return true;
        }
        return queryValue(candidate, publish, admission);
    }

    @Override
    public boolean checkValue(Object candidate) {
        return queryValue(candidate, false, null);
    }

    private static boolean admitted(java.util.function.BooleanSupplier admission) {
        return admission == null || admission.getAsBoolean();
    }

    private boolean queryValue(Object candidate, boolean publish, java.util.function.BooleanSupplier admission) {
        try {
            requireOpen();
            JInvLOVColumn column = getValueColumn();
            if (column == null) {
                throw new IllegalStateException(fore.getString("NE_OPREDELENY_STOLBCY_DLYA_LOV"));
            }
            QueryDefinition definition = null;
            if (getClass() == JInvLOV.class && isCoherentColumn(column) && usesDefaultCheck(defaultCheck)) {
                definition = new QueryDefinition(getTaskContext(), column, column.getColumnName(),
                        column.getColumnClass(), getSqlSelect(), getParameters());
                if (definition.context() == null || definition.sql() == null || definition.sql().isBlank()) {
                    throw new IllegalStateException("LOV requires a task context and SQL");
                }
            }
            Object value = TypeConverter.convert(candidate, column.getColumnClass());
            List<Function> parameters = new ArrayList<>();
            String source = new SQLParser(definition == null ? getSqlSelect() : definition.sql())
                    .prepareActualSqlEx(definition == null ? getParameters() : definition.parameters(), parameters);
            TaskContext context = definition == null ? getTaskContext() : definition.context();
            String selectExists = getClass() == JInvLOV.class && context.isPostgreSql()
                    ? "select 1 where exists " : "select 1 from dual where exists ";
            String sql = selectExists + "( select 1 from (" + source
                    + ") q where q." + (definition == null ? column.getColumnName() : definition.columnName()) + "= ?)";
            boolean found;
            requireCurrent(definition);
            if (!admitted(admission)) return false;
            try (PreparedStatement statement = context.getConnection().prepareStatement(sql)) {
                int index = 1;
                for (Function parameter : parameters) {
                    if (!admitted(admission)) return false;
                    Object parameterValue = parameter.apply(null);
                    if (!admitted(admission)) return false;
                    statement.setObject(index++, parameterValue);
                }
                statement.setObject(index, value);
                requireCurrent(definition);
                if (!admitted(admission)) return false;
                try (ResultSet result = statement.executeQuery()) {
                    found = result.next();
                }
            }
            if (!admitted(admission)) return false;
            requireCurrent(definition);
            if (!admitted(admission)) return false;
            if (found && publish) {
                if (!Objects.equals(value, getValue())) {
                    if (!admitted(admission)) return false;
                    setValue(value);
                    if (!admitted(admission)) return false;
                }
                if (!Objects.equals(value, getValue())) {
                    throw new IllegalStateException("LOV value changed during publication");
                }
                requireCurrent(definition);
            }
            return found && admitted(admission);
        } catch (Throwable failure) {
            throw checkFailure(failure);
        }
    }

    private record QueryDefinition(TaskContext context, JInvLOVColumn column, String columnName,
            Class<?> columnClass, String sql, IParameters parameters) {
    }

    private boolean isCoherentColumn(JInvLOVColumn column) {
        return column != null && !getColumnList().isEmpty() && getColumnList().getFirst() == column;
    }

    private void requireCurrent(QueryDefinition definition) {
        requireOpen();
        if (definition == null) {
            return;
        }
        JInvLOVColumn column = getValueColumn();
        if (definition.context() != getTaskContext() || !isCoherentColumn(column)
                || definition.column() != column || !Objects.equals(definition.columnName(), column.getColumnName())
                || definition.columnClass() != column.getColumnClass()
                || !Objects.equals(definition.sql(), getSqlSelect()) || definition.parameters() != getParameters()
                || !usesDefaultCheck(defaultCheck)) {
            throw new IllegalStateException("LOV configuration changed during validation");
        }
        requireOpen();
    }

    private JInvLovException checkFailure(Throwable failure) {
        return new JInvLovException(fore.getString("OSHIBKA_PRI_PROVERKE_ZNACHENIYA"), failure);
    }

    private void requireOpen() {
        if (closed) {
            throw new IllegalStateException("LOV is closed");
        }
    }

    @Override
    public void close() throws Exception {
        closed = true;
    }
}
