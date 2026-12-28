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

import com.horstmann.violet.workspace.IWorkspace;

/**
 * An element displayed on a side bar. Usually, this is a JPanel
 * 
 * @author Alexandre de Pellegrin
 * 
 */
public interface ISideBarElement
{

    /**
     * Method invoked when this element is added to a sidebar
     * 
     * @param workspace
     */
    public void install(IWorkspace workspace);


    /**
     * @return the AWT component representing this side bar
     */
    public Component getAWTComponent();

}
