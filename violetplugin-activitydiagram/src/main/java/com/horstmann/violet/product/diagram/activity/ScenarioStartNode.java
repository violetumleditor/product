/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.activity;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;

import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.EllipticalNode;
import com.horstmann.violet.workspace.sidebar.colortools.ColorChoice;

/**
 * An initial node (bull's eye) in an activity diagram.
 */
public class ScenarioStartNode extends EllipticalNode
{

	public ScenarioStartNode() {
		super();
		setBorderColor(DEFAULT_BORDER_COLOR);
	}
	
	
    @Override
    public Rectangle2D getBounds()
    {
        return createBounds(DEFAULT_DIAMETER, DEFAULT_DIAMETER);
    }

    @Override
    public boolean addConnection(IEdge e)
    {
        return e.getEndNode() != null && this != e.getEndNode();
    }

    @Override
    public void draw(Graphics2D g2)
    {
        Ellipse2D disc = new Ellipse2D.Double();
        disc.setFrame(getBounds());
        Color formerColor = g2.getColor();
        g2.setColor(getBorderColor());
        g2.fill(disc);
        g2.setColor(formerColor);
    }

    @Override
    public ScenarioStartNode clone()
    {
        return (ScenarioStartNode) super.clone();
    }

    /** default node diameter */
    private static int DEFAULT_DIAMETER = 19;
    
    /** Default color */
    private static Color DEFAULT_BORDER_COLOR = ColorChoice.PASTEL_GREY.getBorderColor();

}
