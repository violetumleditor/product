/*
 Violet UML Editor
 Copyright (C) 2002-2008 Cay S. Horstmann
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
import java.awt.geom.Point2D;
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
        Point2D currentLocation = getLocation();
        double x = currentLocation.getX();
        double y = currentLocation.getY();
        double w = DEFAULT_DIAMETER + 2 * DEFAULT_GAP;
        double h = DEFAULT_DIAMETER + 2 * DEFAULT_GAP;
        Rectangle2D currentBounds = new Rectangle2D.Double(x, y, w, h);
        Rectangle2D snappedBounds = getGraph().getGridSticker().snapSize(currentBounds);
        return snappedBounds;
    }

    @Override
    public boolean addConnection(IEdge e)
    {
        return e.getEndNode() != null && this != e.getEndNode();
    }

    @Override
    public void draw(Graphics2D g2)
    {
        super.draw(g2);

        // Backup current color;
        Color oldColor = g2.getColor();

        // Draw circles
        Ellipse2D circle = new Ellipse2D.Double(getBounds().getX(), getBounds().getY(), getBounds().getWidth(), getBounds()
                .getHeight());

        Rectangle2D bounds = getBounds();
        Ellipse2D inside = new Ellipse2D.Double(bounds.getX() + DEFAULT_GAP, bounds.getY() + DEFAULT_GAP, bounds.getWidth() - 2
                * DEFAULT_GAP, bounds.getHeight() - 2 * DEFAULT_GAP);
        g2.setColor(getBackgroundColor());
        g2.fill(circle);
        g2.setColor(getBorderColor());
        g2.fill(inside);
        g2.draw(circle);

        // Restore first color
        g2.setColor(oldColor);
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
