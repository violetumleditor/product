/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.sidebar.graphtools;

/**
 * Listener to be implmenented and registered by each class that needs to know toolbar actions
 * 
 * @author Alexandre de Pellegrin
 * 
 */
public interface IGraphToolsBarListener
{

    /**
     * Invoked when a tool is selected
     * 
     * @param selectedNodeOrEdge the selected tool
     */
    void toolSelectionChanged(GraphTool selectedTool);

}