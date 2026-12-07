package com.horstmann.violet.workspace.sidebar.graphtools;

import java.io.IOException;
import java.io.OutputStream;
import java.text.MessageFormat;
import java.util.List;

import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

import com.horstmann.violet.framework.dialog.DialogFactory;
import com.horstmann.violet.framework.file.chooser.IFileChooserService;
import com.horstmann.violet.framework.file.naming.ExtensionFilter;
import com.horstmann.violet.framework.file.persistence.IFileWriter;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.injection.resources.ResourceBundleInjector;
import com.horstmann.violet.framework.injection.resources.annotation.ResourceBundleBean;
import com.horstmann.violet.framework.shape.ImportedShapeLibraries;
import com.horstmann.violet.framework.shape.ImportedShapeLibraries.ImportedLibrary;
import com.horstmann.violet.framework.shape.visio.VisioStencilWriter;
import com.horstmann.violet.workspace.sidebar.SideBar;

/**
 * What the user does to a custom library (the libraries imported from Visio stencils), from the menu of its section in the side
 * bar or from the Library menu: rename it, export it as a Visio stencil, remove it once confirmed.
 */
@ResourceBundleBean(resourceReference = SideBar.class)
public class CustomLibraryActions
{

    public CustomLibraryActions()
    {
        ResourceBundleInjector.getInjector().inject(this);
        BeanInjector.getInjector().inject(this);
    }

    /**
     * Removes a library once the user confirmed it: it can't be undone
     *
     * @return true if it was removed
     */
    public boolean remove(ImportedLibrary library)
    {
        JOptionPane optionPane = new JOptionPane(MessageFormat.format(this.removeConfirmText, library.getName()),
                JOptionPane.WARNING_MESSAGE, JOptionPane.OK_CANCEL_OPTION);
        optionPane.setInitialValue(Integer.valueOf(JOptionPane.CANCEL_OPTION));
        this.dialogFactory.showDialog(optionPane, this.removeText, true);
        if (!isOk(optionPane))
        {
            return false;
        }
        try
        {
            ImportedShapeLibraries.getInstance().remove(library);
            return true;
        }
        catch (IOException | RuntimeException e)
        {
            this.dialogFactory.showErrorDialog(e.getMessage());
            return false;
        }
    }

    /**
     * Asks a new name for a library and gives it
     *
     * @return the library renamed, null if the user cancelled or the name was refused
     */
    public ImportedLibrary rename(ImportedLibrary library)
    {
        JTextField field = new JTextField(library.getName(), 24);
        field.selectAll();
        JPanel message = new JPanel();
        message.setLayout(new BoxLayout(message, BoxLayout.PAGE_AXIS));
        message.setOpaque(false);
        JLabel label = new JLabel(this.renamePrompt);
        label.setAlignmentX(0);
        field.setAlignmentX(0);
        message.add(label);
        message.add(field);
        JOptionPane optionPane = new JOptionPane(message, JOptionPane.QUESTION_MESSAGE, JOptionPane.OK_CANCEL_OPTION)
        {
            private static final long serialVersionUID = 1L;

            @Override
            public void selectInitialValue()
            {
                field.requestFocusInWindow();
            }
        };
        field.addActionListener(e -> optionPane.setValue(Integer.valueOf(JOptionPane.OK_OPTION)));
        this.dialogFactory.showDialog(optionPane, this.renameText, true);
        String name = field.getText().replaceAll("[\\r\\n]+", " ").trim();
        if (!isOk(optionPane) || name.isEmpty() || name.equals(library.getName()))
        {
            return null;
        }
        ImportedLibrary other = ImportedShapeLibraries.getInstance().findLibrary(name);
        if (other != null && other != library)
        {
            this.dialogFactory.showErrorDialog(MessageFormat.format(this.renameTakenText, name));
            return null;
        }
        try
        {
            return ImportedShapeLibraries.getInstance().rename(library, name);
        }
        catch (IOException | RuntimeException e)
        {
            this.dialogFactory.showErrorDialog(e.getMessage());
            return null;
        }
    }

    /**
     * Asks which library to export (all of them in a list, the given one chosen first), then exports it
     *
     * @param chosen the library chosen first, null for the first one
     */
    public void chooseAndExport(ImportedLibrary chosen)
    {
        List<ImportedLibrary> libraries = ImportedShapeLibraries.getInstance().getLibraries();
        if (libraries.isEmpty())
        {
            this.dialogFactory.showDialog(new JOptionPane(this.exportNoneText, JOptionPane.INFORMATION_MESSAGE),
                    this.exportChooseTitle, true);
            return;
        }
        JComboBox<ImportedShapesPanel.LibraryItem> choice = new JComboBox<ImportedShapesPanel.LibraryItem>();
        for (ImportedLibrary aLibrary : libraries)
        {
            ImportedShapesPanel.LibraryItem item = new ImportedShapesPanel.LibraryItem(aLibrary);
            choice.addItem(item);
            if (aLibrary == chosen)
            {
                choice.setSelectedItem(item);
            }
        }
        JPanel message = new JPanel();
        message.setLayout(new BoxLayout(message, BoxLayout.PAGE_AXIS));
        message.setOpaque(false);
        JLabel label = new JLabel(this.exportChooseText);
        label.setAlignmentX(0);
        choice.setAlignmentX(0);
        message.add(label);
        message.add(choice);
        JOptionPane optionPane = new JOptionPane(message, JOptionPane.QUESTION_MESSAGE, JOptionPane.OK_CANCEL_OPTION);
        this.dialogFactory.showDialog(optionPane, this.exportChooseTitle, true);
        Object item = choice.getSelectedItem();
        if (isOk(optionPane) && item instanceof ImportedShapesPanel.LibraryItem)
        {
            export(((ImportedShapesPanel.LibraryItem) item).library());
        }
    }

    /**
     * Writes a library as a Visio stencil (.vssx) where the user chooses: a file on the desktop, a download in the browser
     */
    public void export(ImportedLibrary library)
    {
        try
        {
            byte[] stencil = VisioStencilWriter.write(library.getName(), library.getShapes());
            ExtensionFilter filter = new ExtensionFilter(this.exportFilterText, VisioStencilWriter.EXTENSION);
            IFileWriter writer = this.fileChooserService.chooseAndGetFileWriter(VisioStencilWriter.getFileName(library.getName()),
                    filter);
            if (writer == null)
            {
                // Cancelled by the user
                return;
            }
            try (OutputStream out = writer.getOutputStream())
            {
                if (out == null)
                {
                    throw new IOException("no output stream");
                }
                out.write(stencil);
            }
        }
        catch (IOException | RuntimeException e)
        {
            this.dialogFactory.showErrorDialog(MessageFormat.format(this.exportErrorText, e.getMessage()));
        }
    }

    private boolean isOk(JOptionPane optionPane)
    {
        Object value = optionPane.getValue();
        return value instanceof Integer && ((Integer) value).intValue() == JOptionPane.OK_OPTION;
    }

    @InjectedBean
    private DialogFactory dialogFactory;

    @InjectedBean
    private IFileChooserService fileChooserService;

    @ResourceBundleBean(key = "imported.remove")
    private String removeText;

    @ResourceBundleBean(key = "imported.remove.confirm")
    private String removeConfirmText;

    @ResourceBundleBean(key = "imported.rename")
    private String renameText;

    @ResourceBundleBean(key = "imported.rename.prompt")
    private String renamePrompt;

    @ResourceBundleBean(key = "imported.rename.taken")
    private String renameTakenText;

    @ResourceBundleBean(key = "imported.export.choose.title")
    private String exportChooseTitle;

    @ResourceBundleBean(key = "imported.export.choose")
    private String exportChooseText;

    @ResourceBundleBean(key = "imported.export.none")
    private String exportNoneText;

    @ResourceBundleBean(key = "imported.export.filter")
    private String exportFilterText;

    @ResourceBundleBean(key = "imported.export.error")
    private String exportErrorText;

}
