/*
 Violet UML Editor
 Copyright (C) 2002-2008 Cay S. Horstmann
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.common;

import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.AbstractNode;

/**
 * An inivisible node that is used in the toolbar to draw an edge, and in notes to serve as an end point of the node connector.
 */
public class PointNode extends AbstractNode
{
    public boolean contains(Point2D p)
    {
        final double THRESHOLD = 5;
        return getLocation().distance(p) < THRESHOLD;
    }

    public Rectangle2D getBounds()
    {
        return new Rectangle2D.Double(getLocation().getX(), getLocation().getY(), 0, 0);
    }

    @Override
    public Point2D getLocation()
    {
        if (tempLocation != null) return tempLocation;
        else return super.getLocation();
    }
    
    public void setBounds(Rectangle2D bounds)
    {
        if (tempLocation != null) tempLocation.setLocation(bounds.getX(), bounds.getY());
    }
    
    public Point2D getConnectionPoint(IEdge e)
    {
        return getLocation();
    }
    
    @Override
    public void translate(double dx, double dy)
    {
        super.translate(dx, dy);
        tempLocation = null; 
    }
    
    private Point2D.Double tempLocation = new Point2D.Double(); 
    // Legacy grief--some versions of the XML encoder wrote calls to setBounds
    // We use the location set by setBounds until the first call to translate.

    @Override
    public void draw(Graphics2D g2)
    {
        // Invisible node
    }
}
