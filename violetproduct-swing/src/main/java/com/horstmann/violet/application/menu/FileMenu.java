/*
 Violet - A program for editing UML diagrams.

 Copyright (C) 2007 Cay S. Horstmann (http://horstmann.com)
 Alexandre de Pellegrin (http://alexdp.free.fr);

 This program is free software; you can redistribute it and/or modify
 it under the terms of the GNU General Public License as published by
 the Free Software Foundation; either version 2 of the License, or
 (at your option) any later version.

 This program is distributed in the hope that it will be useful,
 but WITHOUT ANY WARRANTY; without even the implied warranty of
 MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 GNU General Public License for more details.

 You should have received a copy of the GNU General Public License
 along with this program; if not, write to the Free Software
 Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA  02111-1307  USA
 */

package com.horstmann.violet.application.menu;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.FileAlreadyExistsException;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.ImageIcon;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.event.MenuEvent;
import javax.swing.event.MenuListener;

import com.horstmann.violet.application.ApplicationStopper;
import com.horstmann.violet.application.gui.MainFrame;
import com.horstmann.violet.application.ai.ArtificialIntelligenceDialog;
import com.horstmann.violet.application.product.IVioletProduct;
import com.horstmann.violet.application.product.ProductFamily;
import com.horstmann.violet.framework.dialog.DialogFactory;
import com.horstmann.violet.framework.file.export.IPagedGraph;
import com.horstmann.violet.framework.file.GraphFile;
import com.horstmann.violet.framework.file.IFile;
import com.horstmann.violet.framework.file.IGraphFile;
import com.horstmann.violet.framework.file.export.FileExportService;
import com.horstmann.violet.framework.file.chooser.IFileChooserService;
import com.horstmann.violet.framework.file.naming.ExtensionFilter;
import com.horstmann.violet.framework.file.naming.FileNamingService;
import com.horstmann.violet.framework.file.persistence.IFilePersistenceService;
import com.horstmann.violet.framework.file.persistence.IFileReader;
import com.horstmann.violet.framework.file.persistence.IFileWriter;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.injection.resources.ResourceBundleInjector;
import com.horstmann.violet.framework.injection.resources.annotation.ResourceBundleBean;
import com.horstmann.violet.framework.plugin.IDiagramPlugin;
import com.horstmann.violet.framework.plugin.OtherProductDiagramException;
import com.horstmann.violet.framework.plugin.PluginRegistry;
import com.horstmann.violet.framework.userpreferences.LaunchingPreferences;
import com.horstmann.violet.framework.userpreferences.UserPreferencesService;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.workspace.IWorkspace;
import com.horstmann.violet.workspace.Workspace;

/**
 * Represents the file menu on the editor frame
 *
 * @author Alexandre de Pellegrin
 */
@ResourceBundleBean(resourceReference = MenuFactory.class)
public class FileMenu extends JMenu
{

    /**
     * Default constructor
     *
     * @param mainFrame
     */
    @ResourceBundleBean(key = "file")
    public FileMenu(MainFrame mainFrame)
    {
        ResourceBundleInjector.getInjector().inject(this);
        BeanInjector.getInjector().inject(this);
        this.mainFrame = mainFrame;
        createMenu();
        addWindowsClosingListener();
    }


    public MainFrame getMainFrame() {
        return mainFrame;
    }

    /**
     * @return 'new file' menu
     */
    public JMenu getFileNewMenu()
    {
        return this.fileNewMenu;
    }

    /**
     * @return the items writing the diagram in the format of other diagram editors (draw.io, Visio)
     */
    public List<JMenuItem> getFileExportToOtherEditorItems()
    {
        return List.of(this.fileExportToDrawioItem, this.fileExportToVisioItem);
    }

    /**
     * @return recently opened file menu
     */
    public JMenu getFileRecentMenu()
    {
        return this.fileRecentMenu;
    }

    public JMenuItem getFileSaveItem()
    {
        return this.fileSaveItem;
    }

    public JMenu getFileExportMenu()
    {
        return this.fileExportMenu;
    }

    /**
     * @return the menu "Export to > This device"
     */
    public JMenu getFileExportToDeviceMenu()
    {
        return this.fileExportToDeviceMenu;
    }

    public JMenuItem getFileExportToImageItem()
    {
        return this.fileExportToImageItem;
    }

    public JMenuItem getFileExportToPdfItem()
    {
        return this.fileExportToPdfItem;
    }

    public JMenuItem getFilePrintItem() {
        return this.filePrintItem;
    }

    public JMenuItem getFileOpenItem() {
        return this.fileOpenItem;
    }

    public JMenuItem getFileCloseItem() {
        return this.fileCloseItem;
    }

    public JMenuItem getFileExitItem() {
        return this.fileExitItem;
    }

    /**
     * Initialize the menu
     */
    private void createMenu()
    {
        initFileNewMenu();
        initFileOpenItem();
        initFileCloseItem();
        initFileRecentMenu();
        initFileSaveItem();
        initFileSaveAsItem();
        initFileExportMenu();
        initFilePrintItem();
        
        this.add(this.fileNewMenu);
        this.add(this.fileOpenItem);
        this.add(this.fileCloseItem);
        this.add(this.fileRecentMenu);
        this.add(this.fileSaveItem);
        this.add(this.fileSaveAsItem);
        this.add(this.fileExportMenu);
        this.add(this.filePrintItem);
        initFileArtificialIntelligenceItem();
        this.add(this.fileArtificialIntelligenceItem);
        
        if (!this.launchingPreferences.isKioskMode()) {
            initFileExitItem();
            this.add(this.fileExitItem);
        }
    }

    /**
     * Add frame listener to detect closing request
     */
    private void addWindowsClosingListener()
    {
        this.mainFrame.addWindowListener(new WindowAdapter()
        {
            public void windowClosing(WindowEvent event)
            {
                stopper.exitProgram(mainFrame);
            }
        });
    }

    /**
     * Init exit menu entry
     */
    private void initFileExitItem()
    {
        this.fileExitItem.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent e)
            {
                stopper.exitProgram(mainFrame);
            }
        });
        if (this.fileChooserService == null) this.fileExitItem.setEnabled(false);
    }

    /**
     * Init export submenu
     */
    private void initFileExportMenu()
    {
        initFileExportToImageItem();
        initFileExportToClipboardItem();
        initFileExportToPdfItem();
        initFileExportToOtherEditorItems();
        initFileExportToJavaItem();
        initFileExportToPythonItem();

        // "Export to > This device > Image file / PDF file / draw.io file / Visio file", the clipboard beside it (the browser
        // version adds "Diagram file")
        this.fileExportToDeviceMenu.add(this.fileExportToImageItem);
        this.fileExportToDeviceMenu.add(this.fileExportToPdfItem);
        this.fileExportToDeviceMenu.add(this.fileExportToDrawioItem);
        this.fileExportToDeviceMenu.add(this.fileExportToVisioItem);
        this.fileExportMenu.add(this.fileExportToDeviceMenu);
        this.fileExportMenu.add(this.fileExportToClipBoardItem);
        // this.fileExportMenu.add(this.fileExportToJavaItem);
        // this.fileExportMenu.add(this.fileExportToPythonItem);

        if (this.fileChooserService == null) this.fileExportMenu.setEnabled(false);
    }

    /**
     * Init export to python menu entry
     */
    private void initFileExportToPythonItem()
    {
        this.fileExportToPythonItem.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent e)
            {
                IWorkspace workspace = (Workspace) mainFrame.getActiveWorkspace();
                if (workspace != null)
                {
                }
            }
        });
    }

    /**
     * Init export to java menu entry
     */
    private void initFileExportToJavaItem()
    {
        this.fileExportToJavaItem.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent e)
            {
                IWorkspace workspace = (Workspace) mainFrame.getActiveWorkspace();
                if (workspace != null)
                {
                }
            }
        });
    }

    /**
     * Init export to clipboard menu entry
     */
    private void initFileExportToClipboardItem()
    {
        this.fileExportToClipBoardItem.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent e)
            {
                IWorkspace workspace = (Workspace) mainFrame.getActiveWorkspace();
                if (workspace != null)
                {
                    workspace.getGraphFile().exportToClipboard();
                }
            }
        });
    }

    /**
     * Init export to image menu entry
     */
    private void initFileExportToImageItem()
    {
        this.fileExportToImageItem.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent e)
            {
                IWorkspace workspace = (Workspace) mainFrame.getActiveWorkspace();
                if (workspace != null)
                {
                    try
                    {
                        IGraph exportedGraph = workspace.getGraphFile().chooseExportedGraph();
                        if (exportedGraph == null)
                        {
                            return;
                        }
                        ExtensionFilter exportFilter = fileNamingService.getImageExportExtensionFilter();
                        String filename = fileNamingService.getExportFilename(workspace.getGraphFile().getFilename(), exportFilter);
                        IFileWriter fileSaver = fileChooserService.chooseAndGetFileWriter(filename, exportFilter);
                        if (fileSaver == null)
                        {
                            // Action cancelled by user
                            return;
                        }
                        OutputStream out = fileSaver.getOutputStream();
                        if (out != null)
                        {
                            String format = exportFilter.getExtension().replace(".", "");
                            workspace.getGraphFile().exportImage(exportedGraph, out, format);
                        }
                    }
                    catch (Exception e1)
                    {
                        throw new RuntimeException(e1);
                    }
                }
            }
        });
    }

    private void initFileExportToPdfItem()
    {
        this.fileExportToPdfItem.addActionListener(new ActionListener()
        {
            @Override
            public void actionPerformed(ActionEvent e)
            {
                IWorkspace workspace = (Workspace) mainFrame.getActiveWorkspace();
                if (workspace != null)
                {
                    try {
                        // A graph composing its pages gives a whole document: nothing to choose
                        IGraph graph = workspace.getGraphFile().getGraph();
                        boolean isPaged = graph instanceof IPagedGraph && !((IPagedGraph) graph).getPages().isEmpty();
                        IGraph exportedGraph = isPaged ? graph : workspace.getGraphFile().chooseExportedGraph();
                        if (exportedGraph == null)
                        {
                            return;
                        }
                        ExtensionFilter extensionFilter = fileNamingService.getPdfExtensionFilter();
                        String filename = fileNamingService.getExportFilename(workspace.getGraphFile().getFilename(), extensionFilter);
                        IFileWriter fileSaver = fileChooserService.chooseAndGetFileWriter(filename, extensionFilter);
                        if (fileSaver == null)
                        {
                            // Action cancelled by user
                            return;
                        }
                        // Closed in any case: in the browser, that is what gives the file to the user
                        try (OutputStream out = fileSaver.getOutputStream())
                        {
                            if(null == out)
                            {
                                throw new IOException("Unable to get output stream for extension "
                                                        + extensionFilter.getExtension());
                            }
                            workspace.getGraphFile().exportToPdf(exportedGraph, out);
                        }
                    }
                    catch (IOException | java.io.UncheckedIOException e1)
                    {
                        String message = MessageFormat.format(fileExportErrorMessage, e1.getMessage());
                        dialogFactory.showDialog(new JOptionPane(message, JOptionPane.ERROR_MESSAGE), fileExportError, true);
                    }

                }
            }
        });
    }

    /**
     * "draw.io file" and "Visio file": the diagram for another editor, its shapes drawn as Violet draws them, its texts editable,
     * its links attached to their nodes
     */
    private void initFileExportToOtherEditorItems()
    {
        this.fileExportToDrawioItem.addActionListener(e -> exportToOtherEditor(this.fileNamingService.getDrawioExtensionFilter(),
                (graph, title, out) -> FileExportService.exportToDrawio(graph, title, out)));
        this.fileExportToVisioItem.addActionListener(e -> exportToOtherEditor(this.fileNamingService.getVisioExtensionFilter(),
                (graph, title, out) -> FileExportService.exportToVisio(graph, title, out)));
    }

    /** Writes a diagram in the format of another editor */
    private interface OtherEditorExport
    {
        void write(IGraph graph, String title, OutputStream out) throws IOException;
    }

    /**
     * Asks where to write the active diagram, then writes it
     */
    private void exportToOtherEditor(ExtensionFilter extensionFilter, OtherEditorExport export)
    {
        IWorkspace workspace = this.mainFrame.getActiveWorkspace();
        if (workspace == null)
        {
            return;
        }
        IGraph exportedGraph = workspace.getGraphFile().chooseExportedGraph();
        if (exportedGraph == null)
        {
            return;
        }
        try
        {
            String filename = this.fileNamingService.getExportFilename(workspace.getGraphFile().getFilename(), extensionFilter);
            IFileWriter fileSaver = this.fileChooserService.chooseAndGetFileWriter(filename, extensionFilter);
            if (fileSaver == null)
            {
                // Action cancelled by user
                return;
            }
            String title = filename.endsWith(extensionFilter.getExtension())
                    ? filename.substring(0, filename.length() - extensionFilter.getExtension().length()) : filename;
            try (OutputStream out = fileSaver.getOutputStream())
            {
                if (out == null)
                {
                    throw new IOException("Unable to get output stream for extension " + extensionFilter.getExtension());
                }
                export.write(exportedGraph, title, out);
            }
        }
        catch (IOException | RuntimeException e1)
        {
            String message = MessageFormat.format(this.fileExportErrorMessage, e1.getMessage());
            this.dialogFactory.showDialog(new JOptionPane(message, JOptionPane.ERROR_MESSAGE), this.fileExportError, true);
        }
    }

    /**
     * Asks for a new name for the active diagram. On the desktop, a diagram which still has a temporary name lives in the temporary
     * directory: it needs a real location, not only a name.
     */
    public void renameActiveFile()
    {
        IWorkspace workspace = this.mainFrame.getActiveWorkspace();
        if (workspace == null)
        {
            return;
        }
        IGraphFile graphFile = workspace.getGraphFile();
        if (graphFile.isTemporaryFilename() && !this.launchingPreferences.isBrowserMode())
        {
            graphFile.saveToNewLocation();
            return;
        }
        ExtensionFilter filter = this.fileNamingService.getExtensionFilter();
        String editedName = this.fileNamingService.getEditableFilename(graphFile.getFilename(), filter);
        boolean isDone = false;
        while (!isDone)
        {
            editedName = askFilename(editedName);
            isDone = editedName == null || tryToRename(graphFile, editedName, filter);
        }
    }

    /**
     * @param filename the name to start from
     * @return the name typed by the user, or null if the dialog has been cancelled or the name left empty
     */
    private String askFilename(String filename)
    {
        JOptionPane optionPane = new JOptionPane(this.dialogRenameMessage, JOptionPane.PLAIN_MESSAGE, JOptionPane.OK_CANCEL_OPTION);
        optionPane.setWantsInput(true);
        optionPane.setInitialSelectionValue(filename);
        this.dialogFactory.showDialog(optionPane, this.dialogRenameTitle, true);
        Object value = optionPane.getValue();
        Object input = optionPane.getInputValue();
        boolean isConfirmed = value instanceof Integer && ((Integer) value).intValue() == JOptionPane.OK_OPTION;
        if (!isConfirmed || !(input instanceof String) || ((String) input).trim().isEmpty())
        {
            return null;
        }
        return (String) input;
    }

    /**
     * @param graphFile
     * @param editedName the name typed by the user
     * @param filter the filter of the diagram type
     * @return true if there is no need to ask again for a name
     */
    private boolean tryToRename(IGraphFile graphFile, String editedName, ExtensionFilter filter)
    {
        String filename = this.fileNamingService.getFilenameFromEdition(editedName, filter);
        if (filename == null)
        {
            this.dialogFactory.showWarningDialog(MessageFormat.format(this.dialogRenameInvalidMessage, editedName));
            return false;
        }
        try
        {
            graphFile.rename(filename);
            return true;
        }
        catch (FileAlreadyExistsException e)
        {
            this.dialogFactory.showWarningDialog(MessageFormat.format(this.dialogRenameExistsMessage, filename));
            return false;
        }
        catch (IOException e)
        {
            this.dialogFactory.showErrorDialog(MessageFormat.format(this.dialogRenameFailedMessage, filename));
            return false;
        }
    }

    /**
     * Init 'save as' menu entry
     */
    private void initFileSaveAsItem()
    {
        this.fileSaveAsItem.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent e)
            {
                IWorkspace workspace = (Workspace) mainFrame.getActiveWorkspace();
                if (workspace != null)
                {
                    IGraphFile graphFile = workspace.getGraphFile();
                    graphFile.saveToNewLocation();
                    userPreferencesService.addRecentFile(graphFile);
                }
            }
        });
        if (this.fileChooserService == null) this.fileSaveAsItem.setEnabled(false);
    }

    /**
     * Init save menu entry
     */
    private void initFileSaveItem()
    {
        this.fileSaveItem.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent e)
            {
                IWorkspace workspace = mainFrame.getActiveWorkspace();
                if (workspace != null)
                {
                    IGraphFile graphFile = workspace.getGraphFile();
                    graphFile.save(true);
                    userPreferencesService.addRecentFile(graphFile);
                }
            }
        });
        if (this.fileChooserService == null || (this.fileChooserService != null && this.fileChooserService.isWebStart()))
        {
            this.fileSaveItem.setEnabled(false);
        }
    }

    /**
     * Init print menu entry
     */
    /**
     * File &gt; Artificial intelligence: what an AI assistant does with Violet, its server and its skill
     */
    private void initFileArtificialIntelligenceItem()
    {
        this.fileArtificialIntelligenceItem.addActionListener(e -> new ArtificialIntelligenceDialog(this.mainFrame, this.product.getSkill()).setVisible(true));
    }

    private void initFilePrintItem()
    {
        this.filePrintItem.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent e)
            {
                IWorkspace workspace = (Workspace) mainFrame.getActiveWorkspace();
                if (workspace != null)
                {
                    workspace.getGraphFile().exportToPrinter();
                }
            }
        });
        if (this.fileChooserService == null) this.filePrintItem.setEnabled(false);
    }

    /**
     * Init close menu entry
     */
    private void initFileCloseItem()
    {
        this.fileCloseItem.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent event)
            {
                IWorkspace workspace = null;
                try
                {
                    workspace = (Workspace) mainFrame.getActiveWorkspace();
                }
                catch (RuntimeException e)
                {
                    // If no diagram is opened, close app
                    stopper.exitProgram(mainFrame);
                }
                if (workspace != null)
                {
                    closeWorkspace(workspace);
                }
            }
        });
    }

    /**
     * Closes a diagram, after asking whether to save it when it has unsaved changes
     *
     * @param workspace of the diagram to close
     * @return false if the user cancelled, so the diagram stays open
     */
    public boolean closeWorkspace(IWorkspace workspace)
    {
        IGraphFile graphFile = workspace.getGraphFile();
        boolean isClosed = false;
        if (graphFile.isSaveRequired())
        {
            // Shown first, so the user knows which diagram the question is about
            this.mainFrame.setActiveWorkspace(workspace);
            JOptionPane optionPane = new JOptionPane();
            optionPane.setMessage(this.dialogCloseMessage);
            optionPane.setOptionType(JOptionPane.YES_NO_CANCEL_OPTION);
            optionPane.setIcon(this.dialogCloseIcon);
            this.dialogFactory.showDialog(optionPane, this.dialogCloseTitle, true);

            int result = JOptionPane.CANCEL_OPTION;
            if (!JOptionPane.UNINITIALIZED_VALUE.equals(optionPane.getValue()) && optionPane.getValue() instanceof Integer)
            {
                result = ((Integer) optionPane.getValue()).intValue();
            }
            if (result == JOptionPane.YES_OPTION)
            {
                if (graphFile.getFilename() == null)
                {
                    graphFile.saveToNewLocation();
                    this.userPreferencesService.addRecentFile(graphFile);
                }
                else
                {
                    graphFile.save(true);
                }
                isClosed = !graphFile.isSaveRequired();
            }
            if (result == JOptionPane.NO_OPTION)
            {
                isClosed = true;
            }
        }
        else
        {
            isClosed = true;
        }
        if (isClosed)
        {
            this.mainFrame.removeWorkspace(workspace);
            this.userPreferencesService.removeOpenedFile(graphFile);
        }
        if (this.mainFrame.getWorkspaceList().isEmpty())
        {
            this.mainFrame.requestFocus();
        }
        return isClosed;
    }

    /**
     * Closes every diagram, stopping at the first one the user decides to keep open
     */
    public void closeAllWorkspaces()
    {
        List<IWorkspace> workspaceList = new ArrayList<IWorkspace>(this.mainFrame.getWorkspaceList());
        for (IWorkspace aWorkspace : workspaceList)
        {
            if (!closeWorkspace(aWorkspace))
            {
                return;
            }
        }
    }

    /**
     * Init open menu entry
     */
    private void initFileOpenItem()
    {
        this.fileOpenItem.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent event)
            {
                IFile selectedFile = null;
                try
                {
                    ExtensionFilter[] filters = fileNamingService.getFileFilters();
                    IFileReader fileOpener = fileChooserService.chooseAndGetFileReader(filters);
                    if (fileOpener == null)
                    {
                        // Action cancelled by user
                        return;
                    }
                    selectedFile = fileOpener.getFileDefinition();
                    IGraphFile graphFile = new GraphFile(selectedFile);
                    IWorkspace workspace = new Workspace(graphFile);
                    mainFrame.addWorkspace(workspace);
                    userPreferencesService.addOpenedFile(graphFile);
                    userPreferencesService.addRecentFile(graphFile);
                }
                catch (Exception e)
                {
                    dialogFactory.showErrorDialog(getOpenErrorMessage(e));
                }
            }
        });
        if (this.fileChooserService == null) this.fileOpenItem.setEnabled(false);
    }

    /**
     * Init new menu entry: File &gt; New lists each diagram at the end of its path of menus (Software &amp; IT &gt; UML diagram &gt; Class
     * diagram); a diagram with an empty path is right in File &gt; New. At each level, menus and diagrams are sorted by name, order
     * prefixes included ("1.Software & IT", "2.Process & Organization"), then shown without them; a diagram with an empty path
     * comes first. A diagram still in preview ({@link IDiagramPlugin#isPreview()}) shows a "Preview" pill after its name.
     */
    public void initFileNewMenu()
    {
        List<IDiagramPlugin> plugins = new ArrayList<IDiagramPlugin>(this.pluginRegistry.getDiagramPlugins());
        plugins.sort(Comparator.comparing(aPlugin -> String.join("\0", aPlugin.getPath()) + "\0" + aPlugin.getName()));
        Map<List<String>, JMenu> menus = new HashMap<List<String>, JMenu>();
        for (IDiagramPlugin aPlugin : plugins)
        {
            List<String> path = aPlugin.getPath();
            JMenu parent = this.fileNewMenu;
            for (int i = 1; i <= path.size(); i++)
            {
                JMenu menu = menus.get(path.subList(0, i));
                if (menu == null)
                {
                    menu = new JMenu(withoutOrderPrefix(path.get(i - 1)));
                    if (i > 1)
                    {
                        Dimension preferredSize = menu.getPreferredSize();
                        menu.setPreferredSize(new Dimension((int) preferredSize.getWidth() + 30, (int) preferredSize.getHeight()));
                    }
                    parent.add(menu);
                    menus.put(List.copyOf(path.subList(0, i)), menu);
                }
                parent = menu;
            }
            parent.add(createNewDiagramItem(aPlugin));
        }
    }

    /**
     * @return a menu item creating a new diagram of the plugin
     */
    private JMenuItem createNewDiagramItem(final IDiagramPlugin plugin)
    {
        final String label = withoutOrderPrefix(plugin.getName());
        JMenuItem item = plugin.isPreview() ? createPreviewItem(label) : new JMenuItem(label);
        item.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent event)
            {
                createNewDiagram(plugin);
            }
        });
        return item;
    }

    /**
     * Creates a new diagram of this kind and shows it
     */
    public void createNewDiagram(IDiagramPlugin plugin)
    {
        IGraphFile graphFile = new GraphFile(plugin.getGraphClass());
        IWorkspace diagramPanel = new Workspace(graphFile);
        diagramPanel.setTitle(this.unsavedPrefix + " " + withoutOrderPrefix(plugin.getName()).toLowerCase());
        this.mainFrame.addWorkspace(diagramPanel);
    }

    /**
     * @param error raised by the opening of a file
     * @return what to tell the user: for a diagram of another application of the family, the name of that application
     */
    public String getOpenErrorMessage(Throwable error)
    {
        OtherProductDiagramException otherProduct = OtherProductDiagramException.findIn(error);
        if (otherProduct == null)
        {
            return this.dialogOpenFileErrorMessage + " : " + error.getMessage();
        }
        IDiagramPlugin plugin = otherProduct.getPlugin();
        return MessageFormat.format(this.dialogOpenOtherProductMessage, withoutOrderPrefix(plugin.getName()),
                this.product.getName(), ProductFamily.getProductOffering(plugin));
    }

    /**
     * @return a menu item whose "Preview" pill is painted at its right end, not set as its icon: the look and feel lays the
     *         icons of a menu out in a column of their own on the left, which put the name out of line with the other items
     */
    private JMenuItem createPreviewItem(String label)
    {
        final PreviewBadgeIcon badge = new PreviewBadgeIcon(this.previewBadgeText);
        return new JMenuItem(label)
        {
            @Override
            public Dimension getPreferredSize()
            {
                Dimension size = super.getPreferredSize();
                if (isPreferredSizeSet())
                {
                    return size;
                }
                return new Dimension(size.width + badge.getIconWidth() + PREVIEW_BADGE_MARGIN,
                        Math.max(size.height, badge.getIconHeight() + 4));
            }

            @Override
            protected void paintComponent(Graphics g)
            {
                super.paintComponent(g);
                int x = getWidth() - getInsets().right - PREVIEW_BADGE_MARGIN - badge.getIconWidth();
                int y = (getHeight() - badge.getIconHeight()) / 2;
                badge.paintIcon(this, g, x, y);
            }
        };
    }

    /** Space between the "Preview" pill and the right end of its menu item */
    private static final int PREVIEW_BADGE_MARGIN = 8;

    /**
     * @return the label without its order prefix ("1.Class diagram" gives "Class diagram")
     */
    private String withoutOrderPrefix(String label)
    {
        return label.replaceFirst("[0-9]*\\.", "");
    }


    /**
     * Init recent menu entry
     */
    public void initFileRecentMenu()
    {
        // Set entries on startup
        refreshFileRecentMenu();
        // Refresh recent files list each time the file menu is opened (a JMenu never gets the
        // keyboard focus, so a FocusListener would never fire). The list changes behind the
        // menu's back, e.g. when auto-save first writes a new diagram under its temp name.
        this.addMenuListener(new MenuListener()
        {

            public void menuSelected(MenuEvent e)
            {
                refreshFileRecentMenu();
            }

            public void menuDeselected(MenuEvent e)
            {
                // Nothing to do
            }

            public void menuCanceled(MenuEvent e)
            {
                // Nothing to do
            }

        });
        if (this.fileChooserService == null || (this.fileChooserService != null && this.fileChooserService.isWebStart()))
        {
            this.fileRecentMenu.setEnabled(false);
        }
    }

    /**
     * Updates file recent menu
     */
    private void refreshFileRecentMenu()
    {
        fileRecentMenu.removeAll();
        for (final IFile aFile : userPreferencesService.getRecentFiles())
        {
            String name = aFile.getFilename();
            JMenuItem item = new JMenuItem(name);
            fileRecentMenu.add(item);
            item.addActionListener(new ActionListener()
            {
                public void actionPerformed(ActionEvent event)
                {
                    try
                    {
                        IGraphFile graphFile = new GraphFile(aFile);
                        IWorkspace workspace = new Workspace(graphFile);
                        mainFrame.addWorkspace(workspace);
                        userPreferencesService.addOpenedFile(aFile);
                        userPreferencesService.addRecentFile(aFile);
                    }
                    catch (Exception e)
                    {
                        dialogFactory.showErrorDialog(getOpenErrorMessage(e));
                        userPreferencesService.removeOpenedFile(aFile);
                        userPreferencesService.removeRecentFile(aFile);
                    }
                }
            });
        }
    }

    /**
     * The file chooser to use with with menu
     */
    @InjectedBean
    private IFileChooserService fileChooserService;

    /**
     * Application stopper
     */
    private ApplicationStopper stopper = new ApplicationStopper();

    /** The application running: its name and its skill */
    @InjectedBean
    private IVioletProduct product;

    @ResourceBundleBean(key = "dialog.open_file_of_other_product.text")
    private String dialogOpenOtherProductMessage;

    /**
     * Plugin registry
     */
    @InjectedBean
    private PluginRegistry pluginRegistry;

    /**
     * DialogBox handler
     */
    @InjectedBean
    private DialogFactory dialogFactory;

    /**
     * Access to user preferences
     */
    @InjectedBean
    private UserPreferencesService userPreferencesService;

    /**
     * File services
     */
    @InjectedBean
    private FileNamingService fileNamingService;

    /**
     * Service to convert IGraph to XML content (and XML to IGraph of course)
     */
    @InjectedBean
    private IFilePersistenceService filePersistenceService;


    /**
     * Launching preferences
     */
    @InjectedBean
    private LaunchingPreferences launchingPreferences;


    /**
     * Application main frame
     */
    private MainFrame mainFrame;

    @ResourceBundleBean(key = "file.new")
    private JMenu fileNewMenu;


    @ResourceBundleBean(key = "file.open")
    private JMenuItem fileOpenItem;

    @ResourceBundleBean(key = "file.recent")
    private JMenu fileRecentMenu;

    @ResourceBundleBean(key = "file.close")
    private JMenuItem fileCloseItem;

    @ResourceBundleBean(key = "file.save")
    private JMenuItem fileSaveItem;

    @ResourceBundleBean(key = "file.save_as")
    private JMenuItem fileSaveAsItem;

    @ResourceBundleBean(key = "file.export_to_pdf")
    private JMenuItem fileExportToPdfItem;

    @ResourceBundleBean(key = "file.export_to_drawio")
    private JMenuItem fileExportToDrawioItem;

    @ResourceBundleBean(key = "file.export_to_visio")
    private JMenuItem fileExportToVisioItem;

    @ResourceBundleBean(key = "file.export_to_image")
    private JMenuItem fileExportToImageItem;

    @ResourceBundleBean(key = "file.export_to_clipboard")
    private JMenuItem fileExportToClipBoardItem;

    @ResourceBundleBean(key = "file.export_to_java")
    private JMenuItem fileExportToJavaItem;

    @ResourceBundleBean(key = "file.export_to_python")
    private JMenuItem fileExportToPythonItem;

    @ResourceBundleBean(key = "file.export")
    private JMenu fileExportMenu;

    @ResourceBundleBean(key = "file.export_to_device")
    private JMenu fileExportToDeviceMenu;

    @ResourceBundleBean(key = "file.print")
    private JMenuItem filePrintItem;

    @ResourceBundleBean(key = "file.ai")
    private JMenuItem fileArtificialIntelligenceItem;

    @ResourceBundleBean(key = "file.exit")
    private JMenuItem fileExitItem;

    @ResourceBundleBean(key = "dialog.close.title")
    private String dialogCloseTitle;

    @ResourceBundleBean(key = "dialog.close.ok")
    private String dialogCloseMessage;

    @ResourceBundleBean(key = "dialog.close.icon")
    private ImageIcon dialogCloseIcon;

    @ResourceBundleBean(key = "dialog.open_file_failed.text")
    private String dialogOpenFileErrorMessage;

    @ResourceBundleBean(key = "dialog.open_file_content_incompatibility.text")
    private String dialogOpenFileIncompatibilityMessage;

    @ResourceBundleBean(key = "dialog.rename.title")
    private String dialogRenameTitle;

    @ResourceBundleBean(key = "dialog.rename.message")
    private String dialogRenameMessage;

    @ResourceBundleBean(key = "dialog.rename.invalid")
    private String dialogRenameInvalidMessage;

    @ResourceBundleBean(key = "dialog.rename.exists")
    private String dialogRenameExistsMessage;

    @ResourceBundleBean(key = "dialog.rename.failed")
    private String dialogRenameFailedMessage;

    @ResourceBundleBean(key = "workspace.unsaved_prefix")
    private String unsavedPrefix;

    @ResourceBundleBean(key = "file.new.preview")
    private String previewBadgeText;

    @ResourceBundleBean(key = "file.export.error")
    private String fileExportError;

    @ResourceBundleBean(key = "file.export.error.message")
    private String fileExportErrorMessage;

}
