package ru.inversion.fx.form.lov;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.ObservableList;
import javafx.stage.FileChooser;
import ru.inversion.fx.form.FileChooserDialog;
import ru.inversion.fx.form.ViewContext;
import ru.inversion.fx.form.controls.JInvChoiceButton;
import ru.inversion.icons.enums.FontAwesome;
import ru.inversion.utils.S;

import java.io.File;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;

/**
 *
 * @author ssu
 */
public class JInvFileChooserLov extends AbstractLovBase<File> {

    static private final FileChooserDialog g_selectAllFileChooser = new FileChooserDialog();

    private FileChooserDialog fileChooser;
    private BiPredicate<File, Boolean> defaultCheck;

    final private BooleanProperty showSaveProperty = new SimpleBooleanProperty( this, "showSave", false );

    public JInvFileChooserLov() {
        super();
        setProperty( JInvChoiceButton.PROPERTY_CUSTOM_ICON, FontAwesome.fa_folder_open_o );
    }

    public JInvFileChooserLov( boolean showSave ) {
        super();
        if( !showSave )
            setProperty( JInvChoiceButton.PROPERTY_CUSTOM_ICON, FontAwesome.fa_folder_open_o );
        else
            setProperty( JInvChoiceButton.PROPERTY_CUSTOM_ICON, FontAwesome.fa_save );

        showSaveProperty.set( showSave );
    }

    /** */
    @Override
    public boolean isSmallLov( ) {
        return false;
    }

    /**
     * Признак, что диалог выбора показывается в режиме "Открытия" или "Сохранения" файла.
     * <p>
     * true - сохранение
     * false - открытие
     */
    public BooleanProperty showSaveProperty( ) {
        return showSaveProperty;
    }


    private void checkChooser()
    {
        if( fileChooser == null )
            fileChooser = new FileChooserDialog((String)getProperty("chooser_identifier"));
    }

    /**
     * Список фильтров для типов файлов.
     * @see FileChooser#getExtensionFilters()
     */
    public ObservableList<FileChooser.ExtensionFilter> getExtensionFilters() {
        checkChooser();
        return fileChooser.getExtensionFilters();
    }

    /**
     * Папка на которой открывается диалог выбора.
     * @see FileChooser#setInitialDirectory
     */
    public void setInitialDirectory( File initialDirectory ) {

        checkChooser();

        if( initialDirectory != null && initialDirectory.exists() && initialDirectory.isDirectory() &&  initialDirectory.canRead() ) {
            fileChooser.initialDirectory(initialDirectory);
        }
    }

    @Override
    public boolean checkValue( File value ) {
        if (getClass() == JInvFileChooserLov.class && usesDefaultCheck(defaultCheck)) {
            return isAllowedFile(value);
        }
        if( value != null )
        {
            if( !showSaveProperty.get() )
                return value.exists() && value.isDirectory();
            else
                return value.isFile() && value.exists();
        }
        return true;
    }

    @Override
    protected BiPredicate<File, Boolean> createDefaultCheck() {
        defaultCheck = super.createDefaultCheck();
        return defaultCheck;
    }

    @Override
    Boolean checkConcreteDefault(Object candidate, boolean publish, BiPredicate<File, Boolean> check) {
        if (getClass() != JInvFileChooserLov.class || (check != null && check != defaultCheck)) {
            return null;
        }
        File file;
        if (candidate == null || "".equals(candidate)) {
            file = null;
        } else if (candidate instanceof File path) {
            file = path.getPath().isEmpty() ? null : path;
        } else if (candidate instanceof String path) {
            file = new File(path);
        } else {
            return false;
        }
        if (!isAllowedFile(file)) {
            return false;
        }
        if (publish && !Objects.equals(file, getValue())) {
            setValue(file);
        }
        return true;
    }

    private boolean isAllowedFile(File file) {
        if (file == null || file.getPath().isEmpty() || file.isFile()) {
            return true;
        }
        File parent = file.getAbsoluteFile().getParentFile();
        return showSaveProperty.get() && !file.exists() && parent != null && parent.isDirectory();
    }

    /** */
    @Override
    public void showChoiceList( ViewContext vc, String filterString, BiConsumer<Boolean, ILov<File>> clb ) {
        launchChooser(vc, filterString, clb, null);
    }

    @Override
    public void showAttachedChoice(ViewContext vc, String filter, BiConsumer<Boolean, ILov<File>> clb,
            java.util.function.BooleanSupplier admission) {
        if (getClass() == JInvFileChooserLov.class) {
            if (admission == null || admission.getAsBoolean()) launchChooser(vc, filter, clb, admission);
            else completeSingleChoice(null, clb, admission);
        } else {
            super.showAttachedChoice(vc, filter, clb, admission);
        }
    }

    private void launchChooser(ViewContext vc, String filterString, BiConsumer<Boolean, ILov<File>> clb,
            java.util.function.BooleanSupplier admission) {
        FileChooserDialog fc = fileChooser == null ? g_selectAllFileChooser : fileChooser;

        fc.titleProperty().bind( titleProperty() );
        fc.setInitialFileName( filterString );

        if( S.isNotNullOrEmpty(filterString) ) {

            File path = new File(filterString).getAbsoluteFile();
            File directory = path.isDirectory() ? path : path.getParentFile();
            if (directory != null && directory.isDirectory()) {
                fc.initialDirectory(directory);
            }
        }

        File file = null;

        if( showSaveProperty.get() )
            file = fc.showSaveDialog( vc.getStageOrPrimaryStage() );
        else
            file = fc.showOpenDialog( vc.getStageOrPrimaryStage() );

        completeSingleChoice(file, clb, admission);
    }
}
