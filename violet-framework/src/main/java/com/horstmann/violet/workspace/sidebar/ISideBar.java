/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.sidebar;

import java.awt.Component;

import com.horstmann.violet.workspace.sidebar.colortools.IColorChoiceBar;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;
import com.horstmann.violet.workspace.sidebar.thicknesstools.IThicknessChoiceBar;

/**
 * Side bar interface definition
 * 
 * @author Alexandre de Pellegrin
 * 
 */
public interface ISideBar
{

    /**
     * Registers a new swing element to the side bar. This element will be automatically embedded in a collapsible panel which has a
     * title
     * 
     * @param element new element to be added
     * @param title title of the collapsible panel embedding the component
     */
    public void addElement(ISideBarElement element, String title);
    
    
    /**
     * @return the graph tools bar
     */
    public IGraphToolsBar getGraphToolsBar();
    
    
    /**
     * @return the color choice bar
     */
    public IColorChoiceBar getColorChoiceBar();

    /**
     * @return the thickness choice bar
     */
    public IThicknessChoiceBar getThicknessChoiceBar();

    
    /**
     * @return the AWT component representing this side bar
     */
    public Component getAWTComponent();

    /**
     * @return the component pinned above the tools of the open side bar, which doesn't scroll with them: the tool search
     */
    public Component getHeaderAWTComponent();

    /**
     * @return the component pinned below the tools of the open side bar, which doesn't scroll with them: colors and thickness
     */
    public Component getFooterAWTComponent();

    /**
     * @return the component pinned below the tool icons of the reduced side bar: the button opening colors and thickness
     */
    public Component getCompactFooterAWTComponent();

}
