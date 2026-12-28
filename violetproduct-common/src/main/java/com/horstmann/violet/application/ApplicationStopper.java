/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application;

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;

import javax.swing.ImageIcon;
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;

import com.horstmann.violet.application.gui.MainFrame;
import com.horstmann.violet.framework.dialog.DialogFactory;
import com.horstmann.violet.framework.file.IGraphFile;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.injection.resources.ResourceBundleInjector;
import com.horstmann.violet.framework.injection.resources.annotation.ResourceBundleBean;
import com.horstmann.violet.framework.userpreferences.LaunchingPreferences;
import com.horstmann.violet.framework.userpreferences.UserPreferencesService;
import com.horstmann.violet.workspace.IWorkspace;

public class ApplicationStopper
{

    public ApplicationStopper()
    {
        BeanInjector.getInjector().inject(this);
        ResourceBundleInjector.getInjector().inject(this);
    }

    /**
     * Exits the program if no graphs have been modified or if the user agrees to abandon modified graphs or save its.
     */
    public void exitProgram(MainFrame mainFrame)
    {
        // Ask password in a dialog box if in kiosk mode 
        if (this.launchingPreferences.isKioskMode())
        {
            JPasswordField passwordField = new JPasswordField();
            JOptionPane optionPane = new JOptionPane(new Object[]{this.kioskPasswordRequiredMessage, passwordField}, JOptionPane.CLOSED_OPTION, JOptionPane.OK_CANCEL_OPTION);
            this.dialogFactory.showDialog(optionPane, this.dialogExitTitle, true);
            String password = new String(passwordField.getPassword());
            if (!this.launchingPreferences.getAdminPassword().equals(password))
            {
                this.dialogFactory.showDialog(new JOptionPane(this.kioskPasswordWrongMessage, JOptionPane.ERROR_MESSAGE), this.dialogExitTitle, true);
                return;
            }
        }
        
        boolean ok = isItReadyToExit(mainFrame);
        if (ok)
        {
        	for (@SuppressWarnings("unused") IWorkspace workspace: mainFrame.getWorkspaceList())
        	{
        		// Perform what you want here before exit!!!
        	}
            System.exit(0);
        }
    }

    /**
     * Asks user to save changes before exit.
     * 
     * @return true is all is saved either false
     */
    private boolean isItReadyToExit(MainFrame mainFrame)
    {
        List<IWorkspace> dirtyWorkspaceList = new ArrayList<IWorkspace>();
        List<IWorkspace> workspaceList = mainFrame.getWorkspaceList();
        for (IWorkspace workspace: workspaceList)
        {
            IGraphFile graphFile = workspace.getGraphFile();
            if (graphFile.isSaveRequired())
            {
                dirtyWorkspaceList.add(workspace);
            }
        }
        IWorkspace activeWorkspace = mainFrame.getActiveWorkspace();

        // Auto-save temp-named diagrams silently (they live in the temp dir).
        // Real-named dirty files are counted to prompt the user.
        List<IWorkspace> realDirtyList = new ArrayList<IWorkspace>();
        for (IWorkspace aDirtyWorkspace : dirtyWorkspaceList)
        {
            IGraphFile graphFile = aDirtyWorkspace.getGraphFile();
            if (graphFile.isTemporaryFilename())
            {
                graphFile.save(false);
            }
            else
            {
                realDirtyList.add(aDirtyWorkspace);
            }
        }

        int unsavedCount = realDirtyList.size();
        if (unsavedCount > 0)
        {
            // ask user if it is ok to close
            String message = MessageFormat.format(this.dialogExitMessage, new Object[]
            {
                unsavedCount
            });
            JOptionPane optionPane = new JOptionPane(message, JOptionPane.CLOSED_OPTION, JOptionPane.YES_NO_CANCEL_OPTION,
                    this.dialogExitIcon);
            dialogFactory.showDialog(optionPane, this.dialogExitTitle, true);

            int result = JOptionPane.YES_OPTION;
            if (!JOptionPane.UNINITIALIZED_VALUE.equals(optionPane.getValue()))
            {
                result = ((Integer) optionPane.getValue()).intValue();
            }

            if (result == JOptionPane.CANCEL_OPTION)
            {
                return false;
            }
            if (result == JOptionPane.YES_OPTION)
            {
                for (IWorkspace aDirtyWorkspace : realDirtyList)
                {
                    aDirtyWorkspace.getGraphFile().save(true);
                }
            }
        }
        if (activeWorkspace != null)
        {
            this.userPreferencesService.setActiveDiagramFile(activeWorkspace.getGraphFile());
        }
        return true;
    }

    @ResourceBundleBean(key = "dialog.exit.icon")
    private ImageIcon dialogExitIcon;

    @ResourceBundleBean(key = "dialog.exit.ok")
    private String dialogExitMessage;

    @ResourceBundleBean(key = "dialog.exit.title")
    private String dialogExitTitle;

    @ResourceBundleBean(key = "dialog.kiosk.password.required")
    private String kioskPasswordRequiredMessage;

    @ResourceBundleBean(key = "dialog.kiosk.password.wrong")
    private String kioskPasswordWrongMessage;

    @InjectedBean
    private DialogFactory dialogFactory;

    @InjectedBean
    private UserPreferencesService userPreferencesService;

    @InjectedBean
    private LaunchingPreferences launchingPreferences;

}
