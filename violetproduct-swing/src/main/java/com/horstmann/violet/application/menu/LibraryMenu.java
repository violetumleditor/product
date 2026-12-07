package com.horstmann.violet.application.menu;

import javax.swing.JCheckBoxMenuItem;
import javax.swing.JMenu;
import javax.swing.JMenuItem;

import com.horstmann.violet.application.gui.MainFrame;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.injection.resources.ResourceBundleInjector;
import com.horstmann.violet.framework.injection.resources.annotation.ResourceBundleBean;
import com.horstmann.violet.framework.shape.ImportedShapeLibraries;
import com.horstmann.violet.framework.userpreferences.UserPreferencesService;

/**
 * Library menu: "Import from &gt; This device &gt; Visio library", the shapes of Visio stencils offered in the side bar of every
 * diagram, and "Show in tools", which shows or hides their section in every side bar (remembered). The same on the desktop and in
 * the browser.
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
        this.importVisioLibraryItem.addActionListener(e -> new ImportShapeLibraryCommand(this.mainFrame).execute());
        this.importFromDeviceMenu.add(this.importVisioLibraryItem);
        this.importMenu.add(this.importFromDeviceMenu);
        add(this.importMenu);
        addSeparator();
        this.showInToolsItem.setSelected(ImportedShapeLibraries.getInstance().isShownInTools());
        this.showInToolsItem.addActionListener(e -> {
            boolean isShown = this.showInToolsItem.isSelected();
            this.userPreferencesService.setImportedLibrariesShownInTools(isShown);
            ImportedShapeLibraries.getInstance().setShownInTools(isShown);
        });
        add(this.showInToolsItem);
    }

    private final MainFrame mainFrame;

    @InjectedBean
    private UserPreferencesService userPreferencesService;

    @ResourceBundleBean(key = "library.import")
    private JMenu importMenu;

    @ResourceBundleBean(key = "library.import_from_device")
    private JMenu importFromDeviceMenu;

    @ResourceBundleBean(key = "library.import_visio")
    private JMenuItem importVisioLibraryItem;

    @ResourceBundleBean(key = "library.show_in_tools")
    private JCheckBoxMenuItem showInToolsItem;

}
