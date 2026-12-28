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
 * A final node (bull's eye) in an activity diagram.
 */
public class ScenarioEndNode extends EllipticalNode
{

	public ScenarioEndNode() {
		super();
		setBorderColor(DEFAULT_BORDER_COLOR);
		setBackgroundColor(DEFAULT_BACKGROUND_COLOR);
	}
	
	
    @Override
    public Rectangle2D getBounds()
    {
        double diameter = DEFAULT_DIAMETER + 2 * DEFAULT_GAP;
        return createBounds(diameter, diameter);
    }

    @Override
    public boolean addConnection(IEdge e)
    {
        return e.getEndNode() != null && this != e.getEndNode();
    }

    @Override
    public void draw(Graphics2D g2)
    {
        Rectangle2D area = getBounds();
        Ellipse2D circle = new Ellipse2D.Double();
        circle.setFrame(area);
        Ellipse2D disc = new Ellipse2D.Double();
        disc.setFrameFromCenter(area.getCenterX(), area.getCenterY(), area.getX() + DEFAULT_GAP, area.getY() + DEFAULT_GAP);
        Color formerColor = g2.getColor();
        g2.setColor(getBackgroundColor());
        g2.fill(circle);
        g2.setColor(getBorderColor());
        g2.fill(disc);
        g2.draw(circle);
        g2.setColor(formerColor);
    }

    @Override
    public ScenarioEndNode clone()
    {
        return (ScenarioEndNode) super.clone();
    }

    /** default node diameter */
    private static int DEFAULT_DIAMETER = 14;

    /** default gap between the main circle and the ring for a final node */
    private static int DEFAULT_GAP = 3;

    /** Default colors */
    private static Color DEFAULT_BORDER_COLOR = ColorChoice.PASTEL_GREY.getBorderColor();
    private static Color DEFAULT_BACKGROUND_COLOR = ColorChoice.PASTEL_GREY.getBackgroundColor();

}
