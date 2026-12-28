/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.editorpart.behavior;

import java.awt.event.MouseEvent;

import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

public class ResetGraphToolBarOnRightClickBehavior extends AbstractEditorPartBehavior
{

    public ResetGraphToolBarOnRightClickBehavior(IGraphToolsBar graphToolsBar)
    {
    	this.graphToolsBar = graphToolsBar;
    }
    
    
    @Override
    public void onMouseClicked(MouseEvent event) {
    	boolean isButton3Clicked = (event.getButton() == MouseEvent.BUTTON3);
        if (event.getClickCount() == 1 && isButton3Clicked)
        {
            this.graphToolsBar.reset();
        }
    }

    private IGraphToolsBar graphToolsBar;

  
}
