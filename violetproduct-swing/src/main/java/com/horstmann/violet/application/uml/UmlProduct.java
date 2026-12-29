/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.uml;

import java.awt.Shape;
import java.util.List;
import java.util.ResourceBundle;

import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JMenu;

import com.horstmann.violet.application.ai.AiSkill;
import com.horstmann.violet.application.gui.MainFrame;
import com.horstmann.violet.application.help.GettingStartedScenes;
import com.horstmann.violet.application.menu.FileMenu;
import com.horstmann.violet.application.menu.HelpMenu;
import com.horstmann.violet.application.menu.MenuFactory;
import com.horstmann.violet.application.product.IVioletProduct;
import com.horstmann.violet.application.product.ProductFamily;
import com.horstmann.violet.framework.plugin.IDiagramPlugin;
import com.horstmann.violet.application.product.VioletFlower;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.ManagedBean;

/**
 * Violet UML Editor: every kind of diagram but the plans of houses, with the libraries of shapes of the user
 */
@ManagedBean(registeredManually = true)
public class UmlProduct implements IVioletProduct
{
    @Override
    public String getName()
    {
        return ProductFamily.UML_EDITOR;
    }

    @Override
    public String getHomePage()
    {
        return ResourceBundle.getBundle(MenuFactory.class.getName()).getString("help.homepage.url");
    }

    @Override
    public String getPreferencesNode()
    {
        // Where they have always been
        return null;
    }

    @Override
    public boolean isUsingShapeLibraries()
    {
        return true;
    }

    @Override
    public List<JMenu> createMenus(MainFrame mainFrame, MenuFactory menuFactory)
    {
        return List.of(menuFactory.getFileMenu(mainFrame), menuFactory.getEditMenu(mainFrame),
                menuFactory.getDocumentMenu(mainFrame), new LibraryMenu(mainFrame), menuFactory.getHelpMenu(mainFrame));
    }

    @Override
    public void customizeFileMenu(FileMenu fileMenu)
    {
        // The whole menu
    }

    @Override
    public void customizeHelpMenu(HelpMenu helpMenu)
    {
        // The whole menu
    }

    @Override
    public Shape getLogo()
    {
        return VioletFlower.create();
    }

    @Override
    public Icon getSplashPicture()
    {
        return new ImageIcon(UmlProduct.class.getResource("about-violet.png"));
    }

    @Override
    public Icon getBanner()
    {
        return new ImageIcon(UmlProduct.class.getResource("about-violet-banner.png"));
    }

    @Override
    public GettingStartedScenes createGettingStartedScenes()
    {
        return new UmlGettingStartedScenes();
    }

    @Override
    public List<IDiagramPlugin> getPluginsOfOtherProducts()
    {
        return List.of(new HousePlanPlugin());
    }

    @Override
    public AiSkill getSkill()
    {
        return new AiSkill("violet-uml-editor", "violet-uml-editor-skill-", List.of(),
                ResourceBundle.getBundle(UmlProduct.class.getPackageName() + ".UmlSkill"), new ClassDiagramSketch());
    }

    @Override
    public void onNothingOpened(FileMenu fileMenu)
    {
        // The user chooses the kind of diagram
    }
}
