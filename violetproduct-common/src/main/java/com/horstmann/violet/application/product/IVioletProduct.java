/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.product;

import java.awt.Shape;
import java.net.URL;
import java.util.List;

import javax.swing.Icon;
import javax.swing.JMenu;

import com.horstmann.violet.application.ai.AiSkill;
import com.horstmann.violet.application.gui.MainFrame;
import com.horstmann.violet.application.help.AboutDialog;
import com.horstmann.violet.application.help.GettingStartedScenes;
import com.horstmann.violet.application.menu.FileMenu;
import com.horstmann.violet.application.menu.HelpMenu;
import com.horstmann.violet.application.menu.MenuFactory;
import com.horstmann.violet.framework.plugin.IDiagramPlugin;

/**
 * An application of the family: Violet UML Editor (package {@code application.uml}) or Violet Home Editor (package
 * {@code application.home}). Everything that differs from one to the other is told here, and only here: the rest of the code is
 * shared and never asks which application runs. The one running is a bean, registered by {@link VioletLauncher}.
 */
public interface IVioletProduct
{
    /**
     * @return the name shown to the user (windows, about box, menus), one of {@link ProductFamily}
     */
    String getName();

    /**
     * @return the address of its website, in the language of the interface
     */
    String getHomePage();

    /**
     * @return true if this kind of diagram is created and opened by this application; every plugin is offered by exactly one
     */
    default boolean isOffering(IDiagramPlugin plugin)
    {
        return getName().equals(ProductFamily.getProductOffering(plugin));
    }

    /**
     * @return where its preferences are kept (opened and recent files, theme...), or null for the historical place
     */
    String getPreferencesNode();

    /**
     * @return the kinds of diagrams of the other applications of the family, if their plugins aren't in the jars of this one: their
     *         files are then told from unknown ones, with the name of the application which opens them
     */
    default List<IDiagramPlugin> getPluginsOfOtherProducts()
    {
        return List.of();
    }

    /**
     * @return true if the side bar shows the libraries of shapes of the user
     */
    boolean isUsingShapeLibraries();

    /**
     * @return the menus of the menu bar, in order
     */
    List<JMenu> createMenus(MainFrame mainFrame, MenuFactory menuFactory);

    /**
     * Adapts the File menu, once complete (that of the browser version included)
     */
    void customizeFileMenu(FileMenu fileMenu);

    /**
     * Adapts the Help menu
     */
    void customizeHelpMenu(HelpMenu helpMenu);

    /**
     * @return the drawing of its icon, on a 24 x 24 grid, filled with one color
     */
    Shape getLogo();

    /**
     * @return the picture of the splash screen and of the about box
     */
    Icon getSplashPicture();

    /**
     * @return the banner above the authors in the about box, as wide as the picture
     */
    Icon getBanner();

    /**
     * @return the text of the license, in the about box
     */
    default URL getLicense()
    {
        return AboutDialog.class.getResource("license.txt");
    }

    /**
     * @return a new course for the getting started guide
     */
    GettingStartedScenes createGettingStartedScenes();

    /**
     * @return the skill given to AI assistants
     */
    AiSkill getSkill();

    /**
     * Called at startup when there is no diagram to show again
     */
    void onNothingOpened(FileMenu fileMenu);
}
