/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.sidebar.optionaltools;

import java.awt.Component;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.JButton;
import javax.swing.JPanel;

import com.horstmann.violet.framework.injection.resources.ResourceBundleInjector;
import com.horstmann.violet.framework.injection.resources.annotation.ResourceBundleBean;
import com.horstmann.violet.workspace.IWorkspace;
import com.horstmann.violet.workspace.sidebar.ISideBarElement;
import com.horstmann.violet.workspace.sidebar.SideBar;

@ResourceBundleBean(resourceReference=SideBar.class)
public class OptionalToolsPanel extends JPanel implements ISideBarElement
{

    /**
     * Default contructor
     */
    public OptionalToolsPanel()
    {
        ResourceBundleInjector.getInjector().inject(this);
        this.setUI(new OptionalToolsPanelUI(this));
    }

    /*
     * (non-Javadoc)
     * 
     * @see com.horstmann.violet.framework.display.clipboard.sidebar.ISideBarElement#install(com.horstmann.violet.framework.display.clipboard.IDiagramPanel)
     */
    public void install(IWorkspace diagramPanel)
    {
        this.diagramPanel = diagramPanel;
    }

    /*
     * (non-Javadoc)
     * 
     * @see com.horstmann.violet.framework.display.clipboard.sidebar.ISideBarElement#getAWTComponent()
     */
    public Component getAWTComponent()
    {
        return this;
    }


    protected JButton getExportToClipboardButton()
    {
        bExportToClipboard.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent e)
            {
                diagramPanel.getGraphFile().exportToClipboard();
            }
        });
        return bExportToClipboard;
    }

    protected JButton getPrintButton()
    {
        bPrint.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent e)
            {
                diagramPanel.getGraphFile().exportToPrinter();
            }
        });
        return bPrint;
    }

    protected JButton getHelpButton()
    {
        bHelp.addActionListener(new ActionListener()
        {
            public void actionPerformed(ActionEvent e)
            {
                //TODO : open online support page
            }
        });
        return bHelp;
    }

    /**
     * Current diagram panel
     */
    private IWorkspace diagramPanel;

    @ResourceBundleBean(key="share_document")
    private JButton bShareDocument;
    
    @ResourceBundleBean(key="export_to_clipboard")
    private JButton bExportToClipboard;
    
    @ResourceBundleBean(key="print")
    private JButton bPrint;

    @ResourceBundleBean(key="help")
    private JButton bHelp;



}
