package com.horstmann.violet.application.menu;

import javax.swing.JMenu;
import javax.swing.JMenuItem;

import com.horstmann.violet.application.gui.MainFrame;
import com.horstmann.violet.framework.injection.resources.ResourceBundleInjector;
import com.horstmann.violet.framework.injection.resources.annotation.ResourceBundleBean;

/**
 * Library menu: "Import from &gt; This device &gt; Visio library", the shapes of Visio stencils offered in the side bar of every
 * diagram. The same on the desktop and in the browser.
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
    }

    private final MainFrame mainFrame;

    @ResourceBundleBean(key = "library.import")
    private JMenu importMenu;

    @ResourceBundleBean(key = "library.import_from_device")
    private JMenu importFromDeviceMenu;

    @ResourceBundleBean(key = "library.import_visio")
    private JMenuItem importVisioLibraryItem;

}
