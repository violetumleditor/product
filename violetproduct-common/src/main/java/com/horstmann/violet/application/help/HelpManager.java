/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.help;

import java.awt.Toolkit;
import java.text.MessageFormat;

import javax.swing.ImageIcon;
import javax.swing.JOptionPane;

import com.horstmann.violet.application.browser.BrowserInterfaceService;
import com.horstmann.violet.application.menu.MenuFactory;
import com.horstmann.violet.framework.dialog.DialogFactory;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.injection.resources.ResourceBundleInjector;
import com.horstmann.violet.framework.injection.resources.annotation.ResourceBundleBean;
import com.horstmann.violet.framework.util.BrowserLauncher;
import com.horstmann.violet.framework.util.ClipboardPipe;

@ResourceBundleBean(resourceReference = MenuFactory.class)
public class HelpManager
{
    private static HelpManager instance;
    
    private HelpManager() {
        ResourceBundleInjector.getInjector().inject(this);
    }

    public static HelpManager getInstance() {
        if (instance == null) {
            instance = new HelpManager();
        }
        return instance;
    }
    




    /**
     * Opens online help
     */
    public void openUserGuide()
    {
        // Try using the JS bridge first; call openUrl directly and fall back
        // to the desktop launcher if it fails. This attempts the native bridge
        // even if availability check earlier returned false due to timing.
        try {
            BrowserInterfaceService.openUrl(this.userGuideURL);
            return;
        } catch (Exception ex) {
            // fall back to desktop behavior
        }
        boolean isOK = BrowserLauncher.openURL(this.userGuideURL);
        if (!isOK)
        {
            showErrorMessage(this.userGuideURL);
        }

    }

    /**
     * Goes to the website of the application
     * 
     * @param url its address
     */
    public void openHomepage(String url)
    {
        // Try using the JS bridge first; call openUrl directly and fall back
        // to the desktop launcher if it fails. This attempts the native bridge
        // even if availability check earlier returned false due to timing.
        try {
            BrowserInterfaceService.openUrl(url);
            return;
        } catch (Exception ex) {
            // fall back to desktop behavior
        }
        boolean isOK = BrowserLauncher.openURL(url);
        if (!isOK)
        {
            showErrorMessage(url);
        }

    }

    /**
     * Launch web browser or copy url to clipoard if failed
     * 
     * @param url
     */
    private void showErrorMessage(String url)
    {
        String message = MessageFormat.format(this.errorMessageTemplate, new Object[]
        {
            url
        });
        JOptionPane optionPane = new JOptionPane();
        optionPane.setMessage(message);
        optionPane.setIcon(this.errorImageIcon);
        ClipboardPipe pipe = new ClipboardPipe(url);
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(pipe, null);
        getDialogFactory().showDialog(optionPane, this.errorDialogBoxTitle, true);
    }

    private DialogFactory getDialogFactory()
    {
        if (this.dialogFactory == null)
        {
            BeanInjector.getInjector().inject(this);
        }
        return this.dialogFactory;
    }

    @InjectedBean
    private DialogFactory dialogFactory;

    @ResourceBundleBean(key = "help.userguide.url")
    private String userGuideURL;
    
    @ResourceBundleBean(key = "dialog.open_url_failed.ok")
    private String errorMessageTemplate;
    
    @ResourceBundleBean(key = "dialog.open_url_failed.title")
    private String errorDialogBoxTitle;
    
    @ResourceBundleBean(key = "dialog.open_url_failed.icon")
    private ImageIcon errorImageIcon;
    
}
