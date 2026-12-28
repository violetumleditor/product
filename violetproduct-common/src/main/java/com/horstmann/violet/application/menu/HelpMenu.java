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
import java.text.MessageFormat;

import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuItem;

import com.horstmann.violet.application.gui.MainFrame;
import com.horstmann.violet.application.help.AboutDialog;
import com.horstmann.violet.application.help.GettingStartedDialog;
import com.horstmann.violet.application.help.HelpManager;
import com.horstmann.violet.application.help.ShortcutDialog;
import com.horstmann.violet.application.product.IVioletProduct;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.injection.resources.ResourceBundleInjector;
import com.horstmann.violet.framework.injection.resources.annotation.ResourceBundleBean;

/**
 * Help menu
 * 
 * @author Alexandre de Pellegrin
 * 
 */
@ResourceBundleBean(resourceReference = MenuFactory.class)
public class HelpMenu extends JMenu
{

    /**
     * Default constructor
     * 
     * @param mainFrame where this menu is atatched
     * @param factory to access to external resources such as texts, icons
     */
    @ResourceBundleBean(key = "help")
    public HelpMenu(MainFrame mainFrame)
    {
        ResourceBundleInjector.getInjector().inject(this);
        BeanInjector.getInjector().inject(this);
        this.mainFrame = mainFrame;
        this.createMenu();
    }

    /**
     * Initializes menu
     */
    private void createMenu()
    {
        gettingStartedItem.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent e)
            {
                GettingStartedDialog.showGuide(mainFrame, product.createGettingStartedScenes());
            }
        });
        this.add(gettingStartedItem);


        userGuideItem.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent e)
            {
                HelpManager.getInstance().openUserGuide();
            }

        });
        this.add(userGuideItem);

        homepageItem.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent e)
            {
                HelpManager.getInstance().openHomepage(product.getHomePage());
            }

        });
        this.add(homepageItem);
        
        aboutItem.setText(MessageFormat.format(aboutItem.getText(), product.getName()));
        aboutItem.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent e)
            {
                AboutDialog dialog = new AboutDialog(mainFrame);
                dialog.setVisible(true);
            }

        });
        this.add(aboutItem);

        shortcutItem.addActionListener(new ActionListener()
        {
            @Override
            public void actionPerformed(ActionEvent e)
            {
                ShortcutDialog dialog = new ShortcutDialog(mainFrame);
                dialog.setVisible(true);
            }
        });
        this.add(shortcutItem);

    }

    

    /**
     * @return the user guide of the website
     */
    public JMenuItem getUserGuideItem()
    {
        return this.userGuideItem;
    }

    /** The application running: its name and guide */
    @InjectedBean
    private IVioletProduct product;

    /**
     * Main app frame where this menu is attached to
     */
    private JFrame mainFrame;
    
    @ResourceBundleBean(key = "help.gettingstarted")
    private JMenuItem gettingStartedItem;

    @ResourceBundleBean(key = "help.userguide")
    private JMenuItem userGuideItem;
    
    @ResourceBundleBean(key = "help.homepage")
    private JMenuItem homepageItem;
    
    @ResourceBundleBean(key = "help.about")
    private JMenuItem aboutItem;

    @ResourceBundleBean(key = "help.shortcut")
    private JMenuItem shortcutItem;



}
