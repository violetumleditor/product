/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.editorpart;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JComponent;
import javax.swing.plaf.PanelUI;

import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.workspace.editorpart.behavior.IEditorPartBehavior;

public class EditorPartUI extends PanelUI
{
    
    
    @Override
    public void installUI(JComponent c)
    {
        super.installUI(c);
        c.setBackground(Color.WHITE);
    }

    
    
    
    @Override
    public void paint(Graphics g, JComponent c)
    {
        IEditorPart editor = (IEditorPart) c;
        IGraph graph = editor.getGraph();
        double zoom = editor.getZoomFactor();
        IGrid grid = editor.getGrid();
        super.paint(g, c);
        Graphics2D g2 = (Graphics2D) g;
        grid.paint(g2);
        g2.scale(zoom, zoom);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graph.draw(g2);
        for (IEditorPartBehavior paintableBehaviour : editor.getBehaviorManager().getBehaviors()) {
            paintableBehaviour.onPaint(g2);
        }
    }

    

    
}
