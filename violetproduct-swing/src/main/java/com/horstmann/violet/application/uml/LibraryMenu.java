/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.uml;

import java.text.MessageFormat;
import java.util.List;

import javax.swing.JCheckBoxMenuItem;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.MenuSelectionManager;
import javax.swing.SwingUtilities;
import javax.swing.event.MenuEvent;
import javax.swing.event.MenuListener;

import com.horstmann.violet.application.gui.MainFrame;
import com.horstmann.violet.application.menu.MenuFactory;
import com.horstmann.violet.application.menu.DocumentMenuItem;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.injection.resources.ResourceBundleInjector;
import com.horstmann.violet.framework.injection.resources.annotation.ResourceBundleBean;
import com.horstmann.violet.framework.shape.library.common.UserLibraries;
import com.horstmann.violet.framework.shape.library.common.UserLibraries.UserLibrary;
import com.horstmann.violet.framework.userpreferences.UserPreferencesService;
import com.horstmann.violet.workspace.IWorkspace;
import com.horstmann.violet.workspace.sidebar.ISideBar;
import com.horstmann.violet.workspace.sidebar.SideBar;
import com.horstmann.violet.workspace.sidebar.graphtools.UserLibraryActions;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphToolsBar;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;
import com.horstmann.violet.workspace.sidebar.graphtools.UserLibraryPanel;

/**
 * Library menu, the same on the desktop and in the browser: "New library" (empty, filled by dragging elements of a diagram onto
 * its section of the side bar), "Import from &gt; This device &gt; Visio library" and "Export to &gt;
 * This device &gt; Visio library", then the custom libraries (a click opens its shapes, the cross at the right end removes it once
 * confirmed), then "Show in tools", which shows or hides their section in every side bar (remembered). The list is read again
 * each time the menu opens.
 */
@ResourceBundleBean(resourceReference = MenuFactory.class)
public class LibraryMenu extends JMenu
{

    /**
     * @param mainFrame where this menu is attached
     */
    @ResourceBundleBean(key = "library")
    public LibraryMenu(MainFrame mainFrame)
    {
        ResourceBundleInjector.getInjector().inject(this);
        BeanInjector.getInjector().inject(this);
        this.mainFrame = mainFrame;
        createMenu();
    }

    /**
     * Initializes menu
     */
    private void createMenu()
    {
        this.newLibraryItem.addActionListener(e -> createLibrary());
        this.importVisioLibraryItem.addActionListener(e -> new ImportShapeLibraryCommand(this.mainFrame).execute());
        this.importFromDeviceMenu.add(this.importVisioLibraryItem);
        this.importMenu.add(this.importFromDeviceMenu);
        this.exportVisioLibraryItem.addActionListener(e -> getActions().chooseAndExport(getChosenLibrary()));
        this.exportToDeviceMenu.add(this.exportVisioLibraryItem);
        this.exportMenu.add(this.exportToDeviceMenu);
        this.showInToolsItem.addActionListener(e -> {
            boolean isShown = this.showInToolsItem.isSelected();
            this.userPreferencesService.setCustomLibrariesShownInTools(isShown);
            UserLibraries.getInstance().setShownInTools(isShown);
        });
        addMenuListener(new MenuListener()
        {
            @Override
            public void menuSelected(MenuEvent e)
            {
                refresh();
            }

            @Override
            public void menuDeselected(MenuEvent e)
            {
                // Nothing to do
            }

            @Override
            public void menuCanceled(MenuEvent e)
            {
                // Nothing to do
            }
        });
        refresh();
    }

    /**
     * Builds the menu again: the libraries may have been imported, renamed or removed since it was last shown
     */
    private void refresh()
    {
        removeAll();
        add(this.newLibraryItem);
        addSeparator();
        add(this.importMenu);
        add(this.exportMenu);
        List<UserLibrary> libraries = UserLibraries.getInstance().getLibraries();
        this.exportVisioLibraryItem.setEnabled(!libraries.isEmpty());
        if (!libraries.isEmpty())
        {
            addSeparator();
            for (UserLibrary aLibrary : libraries)
            {
                JMenuItem item = new DocumentMenuItem(aLibrary.getName(),
                        () -> MessageFormat.format(this.shapeCountText, aLibrary.getShapes().size()), () -> removeFromMenu(aLibrary),
                        this.removeToolTip);
                item.addActionListener(e -> openLibrary(aLibrary));
                add(item);
            }
        }
        addSeparator();
        this.showInToolsItem.setSelected(UserLibraries.getInstance().isShownInTools());
        add(this.showInToolsItem);
        if (getPopupMenu().isVisible())
        {
            getPopupMenu().pack();
        }
    }

    /**
     * Creates an empty library, chosen in the side bar of the diagram shown
     */
    private void createLibrary()
    {
        UserLibraryPanel panel = getUserLibraryPanel();
        if (panel != null)
        {
            panel.createLibrary();
        }
        else
        {
            getActions().create();
        }
    }

    /**
     * Removes a library from the cross of its entry: the confirmation needs the menu closed first
     */
    private void removeFromMenu(UserLibrary library)
    {
        MenuSelectionManager.defaultManager().clearSelectedPath();
        SwingUtilities.invokeLater(() -> getActions().remove(library));
    }

    /**
     * Opens the shapes of a library, which also becomes the library chosen in the side bar of the diagram shown
     */
    private void openLibrary(UserLibrary library)
    {
        UserLibraryPanel panel = getUserLibraryPanel();
        if (panel != null)
        {
            panel.openBrowser(library);
        }
    }

    /**
     * @return the library chosen in the side bar of the diagram shown, null if none
     */
    private UserLibrary getChosenLibrary()
    {
        UserLibraryPanel panel = getUserLibraryPanel();
        return panel == null ? null : panel.getChosenLibrary();
    }

    /**
     * @return the section of the custom libraries in the side bar of the diagram shown, null without diagram
     */
    private UserLibraryPanel getUserLibraryPanel()
    {
        IWorkspace workspace = this.mainFrame.getActiveWorkspace();
        if (workspace == null)
        {
            return null;
        }
        ISideBar sideBar = workspace.getSideBar();
        IGraphToolsBar toolsBar = sideBar instanceof SideBar ? ((SideBar) sideBar).getGraphToolsBar() : null;
        return toolsBar instanceof GraphToolsBar ? ((GraphToolsBar) toolsBar).getUserLibraryPanel() : null;
    }

    private UserLibraryActions getActions()
    {
        if (this.actions == null)
        {
            this.actions = new UserLibraryActions();
        }
        return this.actions;
    }

    private final MainFrame mainFrame;

    private UserLibraryActions actions;

    @InjectedBean
    private UserPreferencesService userPreferencesService;

    @ResourceBundleBean(key = "library.new")
    private JMenuItem newLibraryItem;

    @ResourceBundleBean(key = "library.import")
    private JMenu importMenu;

    @ResourceBundleBean(key = "library.import_from_device")
    private JMenu importFromDeviceMenu;

    @ResourceBundleBean(key = "library.import_visio")
    private JMenuItem importVisioLibraryItem;

    @ResourceBundleBean(key = "library.export")
    private JMenu exportMenu;

    @ResourceBundleBean(key = "library.export_to_device")
    private JMenu exportToDeviceMenu;

    @ResourceBundleBean(key = "library.export_visio")
    private JMenuItem exportVisioLibraryItem;

    @ResourceBundleBean(key = "library.show_in_tools")
    private JCheckBoxMenuItem showInToolsItem;

    @ResourceBundleBean(key = "library.shape_count")
    private String shapeCountText;

    @ResourceBundleBean(key = "library.remove.tooltip")
    private String removeToolTip;

}
