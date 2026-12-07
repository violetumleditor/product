package com.horstmann.violet.application.menu;

import java.awt.Component;
import java.awt.Cursor;
import java.io.File;
import java.io.InputStream;
import java.text.MessageFormat;
import java.util.concurrent.ExecutionException;

import javax.swing.JOptionPane;
import javax.swing.SwingWorker;

import com.horstmann.violet.framework.dialog.DialogFactory;
import com.horstmann.violet.framework.file.chooser.IFileChooserService;
import com.horstmann.violet.framework.file.naming.ExtensionFilter;
import com.horstmann.violet.framework.file.persistence.IFileReader;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.injection.resources.ResourceBundleInjector;
import com.horstmann.violet.framework.injection.resources.annotation.ResourceBundleBean;
import com.horstmann.violet.framework.shape.ImportedShapeLibraries;
import com.horstmann.violet.framework.shape.visio.VisioLibraryImporter;
import com.horstmann.violet.workspace.IWorkspace;
import com.horstmann.violet.workspace.sidebar.ISideBar;
import com.horstmann.violet.workspace.sidebar.SideBar;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphToolsBar;
import com.horstmann.violet.application.gui.MainFrame;

/**
 * File &gt; Import from &gt; Visio library: picks a Visio stencil on the computer (or the phone, in the browser), turns its masters
 * into shapes ({@link VisioLibraryImporter}) and keeps them as an imported library ({@link ImportedShapeLibraries}), offered from
 * then on in a section of the side bar of every diagram. The conversion runs out of the event thread (a stencil may hold hundreds
 * of masters), then a message tells what was imported.
 */
@ResourceBundleBean(resourceReference = MenuFactory.class)
public class ImportShapeLibraryCommand
{
    /** The stencils of Visio, whatever their variant, in one filter */
    static final class VisioStencilFilter extends ExtensionFilter
    {
        VisioStencilFilter(String description)
        {
            super(description, String.join(",", VisioLibraryImporter.EXTENSIONS));
        }

        @Override
        public boolean accept(File f)
        {
            return f.isDirectory() || VisioLibraryImporter.isStencilFileName(f.getName());
        }
    }

    /**
     * @param mainFrame whose cursor waits during the conversion, and whose diagrams show the library imported
     */
    public ImportShapeLibraryCommand(MainFrame mainFrame)
    {
        ResourceBundleInjector.getInjector().inject(this);
        BeanInjector.getInjector().inject(this);
        this.mainFrame = mainFrame;
    }

    /**
     * Asks the stencil, then imports it
     */
    public void execute()
    {
        IFileReader reader;
        byte[] data;
        String fileName;
        try
        {
            reader = this.fileChooserService.chooseAndGetFileReader(new VisioStencilFilter(this.filterDescription));
            if (reader == null)
            {
                return;
            }
            fileName = reader.getFileDefinition() == null ? null : reader.getFileDefinition().getFilename();
            try (InputStream in = reader.getInputStream())
            {
                data = in.readAllBytes();
            }
        }
        catch (Exception e)
        {
            // Cancelled in the browser, or unreadable
            return;
        }
        importStencil(data, fileName);
    }

    /**
     * Converts a stencil out of the event thread, then keeps it and tells the user
     */
    void importStencil(byte[] data, String fileName)
    {
        Component frame = this.mainFrame;
        if (frame != null)
        {
            frame.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        }
        new SwingWorker<VisioLibraryImporter.Result, Void>()
        {
            @Override
            protected VisioLibraryImporter.Result doInBackground() throws Exception
            {
                return VisioLibraryImporter.convert(data, fileName);
            }

            @Override
            protected void done()
            {
                if (frame != null)
                {
                    frame.setCursor(null);
                }
                try
                {
                    keep(get());
                }
                catch (ExecutionException e)
                {
                    showFailure(e.getCause());
                }
                catch (InterruptedException e)
                {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void keep(VisioLibraryImporter.Result result)
    {
        try
        {
            boolean isReplacing = ImportedShapeLibraries.getInstance().findLibrary(result.name()) != null;
            showLibraryInSideBars(result.name());
            ImportedShapeLibraries.getInstance().add(result.name(), result.text());
            String message = MessageFormat.format(isReplacing ? this.replacedMessage : this.doneMessage, result.name(),
                    result.shapeCount(), result.skippedCount());
            showMessage(message, JOptionPane.INFORMATION_MESSAGE);
        }
        catch (Exception e)
        {
            showMessage(MessageFormat.format(this.writeFailedMessage, e.getMessage()), JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Makes the side bars of the open diagrams show the library imported, once they read the libraries again
     */
    private void showLibraryInSideBars(String libraryName)
    {
        if (this.mainFrame == null)
        {
            return;
        }
        for (IWorkspace aWorkspace : this.mainFrame.getWorkspaceList())
        {
            ISideBar sideBar = aWorkspace.getSideBar();
            if (sideBar instanceof SideBar && ((SideBar) sideBar).getGraphToolsBar() instanceof GraphToolsBar)
            {
                GraphToolsBar toolsBar = (GraphToolsBar) ((SideBar) sideBar).getGraphToolsBar();
                if (toolsBar.getImportedShapesPanel() != null)
                {
                    toolsBar.getImportedShapesPanel().showLibraryOnNextRefresh(libraryName);
                }
            }
        }
    }

    private void showFailure(Throwable cause)
    {
        String message = this.unreadableMessage;
        if (cause instanceof VisioLibraryImporter.ImportException)
        {
            switch (((VisioLibraryImporter.ImportException) cause).getProblem())
            {
            case BINARY_VISIO:
                message = this.binaryMessage;
                break;
            case NO_SHAPE:
                message = this.noShapeMessage;
                break;
            case NOT_A_STENCIL:
                message = this.notAStencilMessage;
                break;
            default:
                message = this.unreadableMessage;
                break;
            }
        }
        showMessage(message, JOptionPane.WARNING_MESSAGE);
    }

    private void showMessage(String message, int messageType)
    {
        JOptionPane optionPane = new JOptionPane(message, messageType);
        this.dialogFactory.showDialog(optionPane, this.dialogTitle, true);
    }

    private final MainFrame mainFrame;

    @InjectedBean
    private IFileChooserService fileChooserService;

    @InjectedBean
    private DialogFactory dialogFactory;

    @ResourceBundleBean(key = "file.import_visio_library.filter")
    private String filterDescription;

    @ResourceBundleBean(key = "dialog.import_library.title")
    private String dialogTitle;

    @ResourceBundleBean(key = "dialog.import_library.done")
    private String doneMessage;

    @ResourceBundleBean(key = "dialog.import_library.replaced")
    private String replacedMessage;

    @ResourceBundleBean(key = "dialog.import_library.binary")
    private String binaryMessage;

    @ResourceBundleBean(key = "dialog.import_library.not_a_stencil")
    private String notAStencilMessage;

    @ResourceBundleBean(key = "dialog.import_library.unreadable")
    private String unreadableMessage;

    @ResourceBundleBean(key = "dialog.import_library.no_shape")
    private String noShapeMessage;

    @ResourceBundleBean(key = "dialog.import_library.write_failed")
    private String writeFailedMessage;
}
