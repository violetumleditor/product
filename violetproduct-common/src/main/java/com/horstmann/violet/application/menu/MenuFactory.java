/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.menu;

import com.horstmann.violet.application.browser.BrowserFileMenuCustomizerCommand;
import com.horstmann.violet.application.gui.MainFrame;
import com.horstmann.violet.application.product.IVioletProduct;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.ManagedBean;
import com.horstmann.violet.framework.userpreferences.LaunchingPreferences;

/**
 * Menu factory
 * 
 * Be careful, it is not a singleton
 * 
 * @author Alexandre de Pellegrin
 * 
 */
@ManagedBean
public class MenuFactory
{

    /**
     * @param mainFrame
     * @return edit menu
     */
    public EditMenu getEditMenu(MainFrame mainFrame)
    {
        if (this.editMenu == null)
        {
            this.editMenu = new EditMenu(mainFrame);
        }
        return this.editMenu;
    }

    /**
     * @param editorFrame
     * @return file menu
     */
    public FileMenu getFileMenu(MainFrame editorFrame)
    {
        if (this.fileMenu == null)
        {
            boolean isBrowserMode = this.launchingPreferences.isBrowserMode();
            this.fileMenu = new FileMenu(editorFrame);
            if (isBrowserMode)  {
                BrowserFileMenuCustomizerCommand command = new BrowserFileMenuCustomizerCommand(this.fileMenu);
                this.fileMenu = command.execute();
            }
            this.product.customizeFileMenu(this.fileMenu);
        }
        return this.fileMenu;
    }

    /**
     * @param editorFrame
     * @return help menu
     */
    public HelpMenu getHelpMenu(MainFrame editorFrame)
    {
        if (this.helpMenu == null)
        {
            this.helpMenu = new HelpMenu(editorFrame);
            this.product.customizeHelpMenu(this.helpMenu);
        }
        return this.helpMenu;
    }

    /**
     * @param editorFrame
     * @return window menu
     */    
    public DocumentMenu getDocumentMenu(MainFrame editorFrame)
    {
        if (this.documentMenu == null)
        {
            this.documentMenu = new DocumentMenu(editorFrame, getFileMenu(editorFrame));
        }
        return this.documentMenu;
    }


    @InjectedBean
    private LaunchingPreferences launchingPreferences;

    /** Adapts the menus to the application running */
    @InjectedBean
    private IVioletProduct product;

    private EditMenu editMenu;
    private FileMenu fileMenu;
    private HelpMenu helpMenu;
    private DocumentMenu documentMenu;

}
