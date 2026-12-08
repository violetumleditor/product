package com.horstmann.violet.framework.file;


import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.JOptionPane;

import com.horstmann.violet.framework.dialog.DialogFactory;
import com.horstmann.violet.framework.file.chooser.IFileChooserService;
import com.horstmann.violet.framework.file.export.FileExportService;
import com.horstmann.violet.framework.file.naming.ExtensionFilter;
import com.horstmann.violet.framework.file.naming.FileNamingService;
import com.horstmann.violet.framework.file.persistence.IFilePersistenceService;
import com.horstmann.violet.framework.file.persistence.IFileReader;
import com.horstmann.violet.framework.file.persistence.IFileWriter;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.injection.resources.ResourceBundleInjector;
import com.horstmann.violet.framework.injection.resources.annotation.ResourceBundleBean;
import com.horstmann.violet.framework.printer.PrintEngine;
import com.horstmann.violet.framework.userpreferences.PreferredFile;
import com.horstmann.violet.framework.userpreferences.UserPreferencesService;
import com.horstmann.violet.product.diagram.abstracts.IGraph;

public class GraphFile implements IGraphFile
{
    /**
     * Creates a new graph file with a new graph instance
     *
     * @param graphClass
     */
    public GraphFile(Class<? extends IGraph> graphClass)
    {
        ResourceBundleInjector.getInjector().inject(this);
        BeanInjector.getInjector().inject(this);
        try
        {
            this.graph = graphClass.getDeclaredConstructor().newInstance();
        }
        catch (InstantiationException | IllegalAccessException | NoSuchMethodException | java.lang.reflect.InvocationTargetException e)
        {
            DialogFactory.getInstance().showErrorDialog(e.getMessage());
            throw new RuntimeException(e);
        }
        String extension = this.fileNamingService.getExtensionFilter().getExtension();
        this.currentFilename = TempFilenameGenerator.generate() + extension;
        this.currentDirectory = this.fileChooserService.getTempDirectory();
        this.hasTemporaryFilename = true;
    }

    /**
     * Constructs a graph file from an existing file
     *
     * @param file
     */
    public GraphFile(IFile file) throws IOException
    {
        ResourceBundleInjector.getInjector().inject(this);
        BeanInjector.getInjector().inject(this);
        read(file);
    }

    /**
     * Constructs a graph file from an existing file, read only once its graph is needed (see {@link #isLoaded()} and
     * {@link #load()}). Until then, it knows only the file's name and location, and needs no save. At startup, the diagrams
     * of the former session that are not displayed are opened this way: in a web browser, reading them all made the
     * application slower to start.
     *
     * @param file
     * @return the graph file, not read yet
     */
    public static GraphFile openLater(IFile file)
    {
        return new GraphFile(file, true);
    }

    private GraphFile(IFile file, boolean isReadLater)
    {
        ResourceBundleInjector.getInjector().inject(this);
        BeanInjector.getInjector().inject(this);
        this.fileToRead = file;
        this.currentFilename = file.getFilename();
        this.currentDirectory = file.getDirectory();
        this.hasTemporaryFilename = file.isTemporaryFilename();
    }

    /**
     * @return false while a graph file opened by {@link #openLater(IFile)} has not read its file yet
     */
    public synchronized boolean isLoaded()
    {
        return this.fileToRead == null;
    }

    /**
     * Reads the file of a graph file opened by {@link #openLater(IFile)}, nothing if it has already been read
     *
     * @throws IOException if the file can't be read
     */
    public synchronized void load() throws IOException
    {
        if (this.fileToRead == null)
        {
            return;
        }
        read(this.fileToRead);
        this.fileToRead = null;
    }

    private void read(IFile file) throws IOException
    {
        IFileReader fileOpener = fileChooserService.getFileReader(file);
        if (fileOpener == null)
        {
            throw new IOException("Open file action cancelled by user");
        }
        InputStream in = fileOpener.getInputStream();
        if (in != null)
        {
			this.graph = this.filePersistenceService.read(in);
			this.currentFilename = fileOpener.getFileDefinition().getFilename();
            this.currentDirectory = fileOpener.getFileDefinition().getDirectory();
            this.hasTemporaryFilename = file.isTemporaryFilename();
        }
        else
        {
            throw new IOException("Unable to read file " + fileOpener.getFileDefinition().getFilename() + " from location " +
                    fileOpener.getFileDefinition().getDirectory());
        }
    }

    @Override
    public IGraph getGraph()
    {
        try
        {
            load();
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
        return this.graph;
    }

    @Override
    public String getFilename()
    {
        return this.currentFilename;
    }

    @Override
    public String getDirectory()
    {
        return this.currentDirectory;
    }

    @Override
    public void setSaveRequired()
    {
        this.isSaveRequired = true;
        fireGraphModified();
    }

    @Override
    public boolean isSaveRequired()
    {
        return this.isSaveRequired;
    }

    @Override
    public boolean isTemporaryFilename()
    {
        return this.hasTemporaryFilename;
    }

    @Override
    public void delete()
    {
        if (this.currentDirectory == null || this.currentFilename == null)
        {
            return;
        }
        this.fileChooserService.getFileDeleter(this).delete();
    }

    @Override
    public synchronized void save(boolean allowNewLocation)
    {
        // ORDER MATTERS: the temporary-filename redirect must come BEFORE the isSaveRequired guard.
        // Auto-save (allowNewLocation=false) writes the temp file and clears isSaveRequired.
        // If the isSaveRequired guard were first, a subsequent user-initiated save (allowNewLocation=true)
        // would return immediately without ever prompting for a real filename.
        if (isTemporaryFilename() && allowNewLocation)
        {
            saveToNewLocation();
            return;
        }
        if (!this.isSaveRequired || this.isSaving)
        {
            // While saving, a save asked again by a listener of the same thread would write the file a second time, mixed
            // with the first: the change it comes for is saved by the next one
            return;
        }
        this.isSaving = true;
        try
        {
            // The diagram first: the writer of the desktop opens (so empties) the file as soon as it is made
            ByteArrayOutputStream content = writeInMemory();
            IFileWriter fileSaver = this.fileChooserService.getFileWriter(this);
            writeWhole(content, fileSaver);
            this.isSaveRequired = false;
            this.currentFilename = fileSaver.getFileDefinition().getFilename();
            this.currentDirectory = fileSaver.getFileDefinition().getDirectory();
            // Notify only once the location is up to date, so listeners record where the file really is
            fireGraphSaved();
        }
        catch (Exception e)
        {
            // Still to be saved: the file on disk is the former one, untouched if the diagram couldn't be written
            throw new RuntimeException(e);
        }
        finally
        {
            this.isSaving = false;
        }
    }

    /**
     * Writes the diagram, already written in memory, in the file at once: a diagram that can't be written (a bug, too little memory)
     * leaves the former file as it was, instead of a file emptied when opened for writing then cut where writing failed. In a web
     * browser, one write of the whole content is also much faster than the many small writes of the persistence services.
     *
     * @param fileSaver where to write
     * @throws IOException if the file can't be written
     */
    private void writeWhole(ByteArrayOutputStream content, IFileWriter fileSaver) throws IOException
    {
        try (OutputStream outputStream = fileSaver.getOutputStream())
        {
            content.writeTo(outputStream);
        }
    }

    /**
     * @return the file content of the diagram
     */
    private ByteArrayOutputStream writeInMemory()
    {
        ByteArrayOutputStream content = new ByteArrayOutputStream(64 * 1024);
        this.filePersistenceService.write(getGraph(), content);
        return content;
    }

    @Override
    public synchronized void saveToNewLocation()
    {
        // Remember the old temp location so we can clean it up after a successful save.
        final String oldFilename  = this.hasTemporaryFilename ? this.currentFilename  : null;
        final String oldDirectory = this.hasTemporaryFilename ? this.currentDirectory : null;

        try
        {
            IFileWriter fileSaver = getFileSaver(true);
            if (fileSaver == null)
            {
                // User cancelled the dialog — keep whatever state we have.
                return;
            }
            writeWhole(writeInMemory(), fileSaver);
            this.isSaveRequired = false;
            this.currentFilename = fileSaver.getFileDefinition().getFilename();
            this.currentDirectory = fileSaver.getFileDefinition().getDirectory();
            this.hasTemporaryFilename = false;
            fireGraphSaved();

            // Delete the old temp file now that the real file is saved, and forget it in user preferences.
            // Skipped when the user kept the temp name at the same location: it IS the real file now.
            boolean isSameLocation = oldFilename != null && oldFilename.equals(this.currentFilename)
                    && oldDirectory != null && oldDirectory.equals(this.currentDirectory);
            if (oldFilename != null && oldDirectory != null && !isSameLocation)
            {
                final String fd = oldDirectory;
                final String fn = oldFilename;
                IFile oldTempFile = new IFile() {
                    @Override public String getDirectory() { return fd; }
                    @Override public String getFilename()  { return fn; }
                };
                this.fileChooserService.getFileDeleter(oldTempFile).delete();
                this.userPreferencesService.removeRecentFile(oldTempFile);
                this.userPreferencesService.removeOpenedFile(oldTempFile);
            }
        }
        catch (IOException e1)
        {
            String message = MessageFormat.format(fileExportErrorMessage, e1.getMessage());
            JOptionPane.showMessageDialog(null, message, fileExportError, JOptionPane.ERROR_MESSAGE);
        }
    }

    @Override
    public void rename(String newFilename) throws IOException
    {
        // Read from its former name, before the file moves
        load();
        if (newFilename.equals(this.currentFilename))
        {
            return;
        }
        this.fileChooserService.renameFile(this, newFilename);
        IFile oldFile = new PreferredFile(this.currentDirectory, this.currentFilename);
        this.currentFilename = newFilename;
        this.hasTemporaryFilename = false;
        this.userPreferencesService.removeRecentFile(oldFile);
        this.userPreferencesService.removeOpenedFile(oldFile);
        // Also creates the file if it has never been written, and tells listeners about the new name
        this.isSaveRequired = true;
        save(false);
    }

    /**
     * Returns a IFileSaver instance. Then, this object allows to save graph content. If the graph has never been saved, the
     * FileChooserService<br/>
     * will open a dialog box to select a location. If not, the returned IFileSaver will automatically be bound to the last saving
     * location.<br/>
     * You can also force the FileChooserService to open the dialog box with the given argument.<br/>
     *
     * @param isAskedForNewLocation if true, then the FileChooser will open a dialog box to allow to choice a new location
     * @return f
     */
    private IFileWriter getFileSaver(boolean isAskedForNewLocation)
    {
        try
        {
            if (isAskedForNewLocation)
            {
                ExtensionFilter extensionFilter = this.fileNamingService.getExtensionFilter();
                String hint = this.hasTemporaryFilename ? this.currentFilename : null;
                return this.fileChooserService.chooseAndGetFileWriter(hint, extensionFilter);
            }
            return this.fileChooserService.getFileWriter(this);
        }
        catch (IOException e1)
        {
            String message = MessageFormat.format(fileExportErrorMessage, e1.getMessage());
            JOptionPane.showMessageDialog(null, message, fileExportError, JOptionPane.ERROR_MESSAGE);
            return null;
        }
    }

    @Override
    public void addListener(IGraphFileListener listener)
    {
        synchronized (listeners)
        {
            listeners.add(listener);
        }
    }

    @Override
    public void removeListener(IGraphFileListener listener)
    {
        synchronized (listeners)
        {
            listeners.remove(listener);
        }
    }

    /**
     * Sends an event to listeners each time the graph is modified
     */
    private void fireGraphModified()
    {
        synchronized (listeners)
        {
            for (IGraphFileListener listener : listeners)
            {
                listener.onFileModified();
            }
        }
    }

    /**
     * Sends an event to listeners when the graph has been saved
     */
    private void fireGraphSaved()
    {
        synchronized (listeners)
        {
            for (IGraphFileListener listener : listeners)
            {
                listener.onFileSaved();
            }
        }
    }

    @Override
    public void exportToClipboard()
    {
        FileExportService.exportToclipBoard(getGraph());
        JOptionPane optionPane = new JOptionPane();
        optionPane.setIcon(this.clipBoardDialogIcon);
        optionPane.setMessage(this.clipBoardDialogMessage);
        optionPane.setName(this.clipBoardDialogTitle);
        this.dialogFactory.showDialog(optionPane, this.clipBoardDialogTitle, true);
    }

    @Override
    public void exportImage(OutputStream out, String format)
    {
        if (!ImageIO.getImageWritersByFormatName(format).hasNext())
        {
            MessageFormat formatter = new MessageFormat(this.exportImageErrorMessage);
            String message = formatter.format(new Object[]
                    {
                            format
                    });
            JOptionPane optionPane = new JOptionPane();
            optionPane.setMessage(message);
            this.dialogFactory.showDialog(optionPane, this.exportImageDialogTitle, true);
            return;
        }
        try
        {

            try
            {
                ImageIO.write(FileExportService.getImage(getGraph()), format, out);
            }
            finally
            {
                out.close();
            }
        }
        catch (Exception e)
        {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void exportToPdf(OutputStream out)
    {
        FileExportService.exportToPdf(graph, out);
    }

    @Override
    public void exportToPrinter()
    {
        PrintEngine engine = new PrintEngine(getGraph());
        engine.start();
    }

    private IGraph graph;

    /**
     * Needed to identify the physical file used to save the graph
     */
    private String currentFilename;

    /**
     * Needed to identify the physical file used to save the graph
     */
    private String currentDirectory;

    private volatile boolean isSaveRequired = false;

    /** True while the file is written, see {@link #save(boolean)} */
    private boolean isSaving;

    /** True when the filename was auto-generated and the user has not yet chosen a real name. */
    private boolean hasTemporaryFilename = false;

    @ResourceBundleBean(key = "dialog.export_to_clipboard.icon")
    private ImageIcon clipBoardDialogIcon;

    @ResourceBundleBean(key = "dialog.export_to_clipboard.title")
    private String clipBoardDialogTitle;

    @ResourceBundleBean(key = "dialog.export_to_clipboard.ok")
    private String clipBoardDialogMessage;

    @ResourceBundleBean(key = "dialog.error.unsupported_image")
    private String exportImageErrorMessage;

    @ResourceBundleBean(key = "dialog.error.title")
    private String exportImageDialogTitle;

    @InjectedBean
    private IFileChooserService fileChooserService;

    @InjectedBean
    private FileNamingService fileNamingService;

    @InjectedBean
    private IFilePersistenceService filePersistenceService;

    @ResourceBundleBean(key = "file.export.error.message")
    private String fileExportErrorMessage;

    @ResourceBundleBean(key = "file.export.error")
    private String fileExportError;

    @InjectedBean
    private DialogFactory dialogFactory;

    @InjectedBean
    private UserPreferencesService userPreferencesService;

    /** File still to read, for a graph file opened by {@link #openLater(IFile)} */
    private IFile fileToRead;

    private List<IGraphFileListener> listeners = new ArrayList<IGraphFileListener>();

}
