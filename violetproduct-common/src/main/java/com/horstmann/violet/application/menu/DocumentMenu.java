/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.menu;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.swing.Icon;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.MenuElement;
import javax.swing.MenuSelectionManager;
import javax.swing.SwingUtilities;

import com.horstmann.violet.application.gui.MainFrame;
import com.horstmann.violet.framework.file.GraphFile;
import com.horstmann.violet.framework.file.IGraphFile;
import com.horstmann.violet.framework.file.chooser.IFileChooserService;
import com.horstmann.violet.framework.file.persistence.IFileReader;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.injection.resources.ResourceBundleInjector;
import com.horstmann.violet.framework.injection.resources.annotation.ResourceBundleBean;
import com.horstmann.violet.framework.plugin.IDiagramPlugin;
import com.horstmann.violet.framework.plugin.PluginRegistry;
import com.horstmann.violet.framework.swingextension.ShapeIcon;
import com.horstmann.violet.framework.swingextension.ToolShapes;
import com.horstmann.violet.workspace.IWorkspace;

@ResourceBundleBean(resourceReference = MenuFactory.class)
public class DocumentMenu extends JMenu
{

    /**
     * Default constructor
     *
     * @param mainFrame where is attached this menu
     * @param fileMenu which knows how to close a diagram
     */
    @ResourceBundleBean(key = "document")
    public DocumentMenu(final MainFrame mainFrame, FileMenu fileMenu)
    {
        ResourceBundleInjector.getInjector().inject(this);
        BeanInjector.getInjector().inject(this);
        this.mainFrame = mainFrame;
        this.fileMenu = fileMenu;
        List<IWorkspace> workspaceList = this.mainFrame.getWorkspaceList();
        setEnabled(!workspaceList.isEmpty());
    }

    public void updateMenuItem() {
        List<IWorkspace> workspaceList = this.mainFrame.getWorkspaceList();
        setEnabled(!workspaceList.isEmpty());
        IWorkspace activeWorkspace = this.mainFrame.getActiveWorkspace();
        removeAll();
        for (final IWorkspace aWorkspace : workspaceList) {
            String title = aWorkspace.getTitle();
            final JMenuItem menuItem = new DocumentMenuItem(title, () -> getDiagramType(aWorkspace), () -> closeFromMenu(aWorkspace),
                    this.closeToolTip);
            add(menuItem);
            menuItem.addActionListener(new ActionListener()
            {

                @Override
                public void actionPerformed(ActionEvent e)
                {
                    mainFrame.setActiveWorkspace(aWorkspace);
                    menuItem.setIcon(activeWorkspaceIcon);

                }
            });
            if (aWorkspace.equals(activeWorkspace)) {
                menuItem.setIcon(activeWorkspaceIcon);
            }
        }
        if (!workspaceList.isEmpty()) {
            addSeparator();
            add(getCloseAllItem());
        }
        if (getPopupMenu().isVisible()) {
            refreshOpenPopup();
        }
    }

    /**
     * Closes a diagram from the cross of its entry, keeping the menu open while other diagrams remain
     *
     * @param workspace of the diagram to close
     */
    private void closeFromMenu(IWorkspace workspace)
    {
        MenuSelectionManager menuSelectionManager = MenuSelectionManager.defaultManager();
        if (workspace.getGraphFile().isSaveRequired())
        {
            // The question about unsaved changes needs the menu closed first
            menuSelectionManager.clearSelectedPath();
            SwingUtilities.invokeLater(() -> this.fileMenu.closeWorkspace(workspace));
            return;
        }
        this.fileMenu.closeWorkspace(workspace);
        if (this.mainFrame.getWorkspaceList().isEmpty())
        {
            menuSelectionManager.clearSelectedPath();
        }
    }

    /**
     * @param workspace
     * @return the name of the type of its diagram ("Diagramme de classe"), or an empty text if unknown. Asked only when the menu
     *         shows the entry, so a diagram not read yet (see {@link GraphFile#openLater}) is read only then, and only for its
     *         type, remembered for the next times.
     */
    private String getDiagramType(IWorkspace workspace)
    {
        IGraphFile graphFile = workspace.getGraphFile();
        if (!(graphFile instanceof GraphFile) || ((GraphFile) graphFile).isLoaded())
        {
            return getPluginName(getElementName(graphFile.getGraph().getClass()));
        }
        return this.typesOfFilesNotRead.computeIfAbsent(workspace, aWorkspace -> getPluginName(readRootElementName(graphFile)));
    }

    /**
     * @return the root element a file gives this graph class ("classDiagramGraph")
     */
    private String getElementName(Class<?> graphClass)
    {
        String simpleName = graphClass.getSimpleName();
        return Character.toLowerCase(simpleName.charAt(0)) + simpleName.substring(1);
    }

    /**
     * @return the name of the plugin of this root element, without its menu order prefix ("1."), or an empty text if unknown
     */
    private String getPluginName(String rootElementName)
    {
        IDiagramPlugin plugin = this.pluginRegistry.findDiagramPlugin(rootElementName);
        return plugin != null ? plugin.getName().replaceFirst("^\\d+\\.", "") : "";
    }

    /**
     * @return the first element of the XML content of a diagram file ("classDiagramGraph"), which names its graph class, or null
     *         if it can't be read. The content block is searched from the end, after the images of a downloaded file.
     */
    private String readRootElementName(IGraphFile graphFile)
    {
        try
        {
            IFileReader fileReader = this.fileChooserService.getFileReader(graphFile);
            if (fileReader == null)
            {
                return null;
            }
            String html;
            try (InputStream in = fileReader.getInputStream())
            {
                if (in == null)
                {
                    return null;
                }
                // One byte per character: the marks searched are ASCII, and a found element name too
                html = new String(in.readAllBytes(), StandardCharsets.ISO_8859_1);
            }
            int contentStart = html.lastIndexOf(CONTENT_MARK);
            if (contentStart < 0)
            {
                return null;
            }
            Matcher matcher = ROOT_ELEMENT_PATTERN.matcher(html);
            matcher.region(contentStart, html.length());
            return matcher.lookingAt() ? matcher.group(1) : null;
        }
        catch (IOException | RuntimeException e)
        {
            return null;
        }
    }

    /**
     * Fits the open popup to its new entries, and forgets the removed entry which was selected
     */
    private void refreshOpenPopup()
    {
        MenuSelectionManager menuSelectionManager = MenuSelectionManager.defaultManager();
        MenuElement[] selectedPath = menuSelectionManager.getSelectedPath();
        for (int i = 0; i < selectedPath.length; i++)
        {
            if (selectedPath[i] == getPopupMenu())
            {
                menuSelectionManager.setSelectedPath(Arrays.copyOf(selectedPath, i + 1));
                break;
            }
        }
        getPopupMenu().pack();
        getPopupMenu().repaint();
    }

    /**
     * @return the entry which closes every diagram
     */
    private JMenuItem getCloseAllItem()
    {
        if (this.closeAllItem == null)
        {
            this.closeAllItem = new JMenuItem(this.closeAllText, new ShapeIcon(ToolShapes.CLOSE, ACTIVE_ICON_SIZE));
            this.closeAllItem.addActionListener(e -> this.fileMenu.closeAllWorkspaces());
        }
        return this.closeAllItem;
    }


    /**
     * Current editor frame
     */
    private MainFrame mainFrame;

    @InjectedBean
    private PluginRegistry pluginRegistry;

    @InjectedBean
    private IFileChooserService fileChooserService;

    /** Types of the diagrams whose file has not been read yet, read once for the menu */
    private final Map<IWorkspace, String> typesOfFilesNotRead = new WeakHashMap<IWorkspace, String>();

    /** Start of the attribute naming the block that holds the diagram's XML content */
    private static final String CONTENT_MARK = "id=\"content\"";

    /** The content block, from its id, up to its first element */
    private static final Pattern ROOT_ELEMENT_PATTERN = Pattern.compile(
            "id=\"content\"[^>]*>\\s*<!\\[CDATA\\[\\s*(?:<\\?xml[^>]*\\?>\\s*)?<([A-Za-z_][\\w.\\-]*)",
            Pattern.CASE_INSENSITIVE);

    private FileMenu fileMenu;

    private JMenuItem closeAllItem;

    @ResourceBundleBean(key = "document.close_all.text")
    private String closeAllText;

    @ResourceBundleBean(key = "document.close.tooltip")
    private String closeToolTip;

    private static final int ACTIVE_ICON_SIZE = 16;

    private final Icon activeWorkspaceIcon = new ShapeIcon(ToolShapes.DOT, ACTIVE_ICON_SIZE, null, true);
}
