/*
 Violet UML Editor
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
 * A place without anything to see: an end for the edges drawn in the tool bar, which link nothing
 */
public class PointNode extends AbstractNode
{
    /** How far from it a click is still for it */
    private static final double REACH = 5;

    @Override
    public Rectangle2D getBounds()
    {
        Point2D place = getLocation();
        return new Rectangle2D.Double(place.getX(), place.getY(), 0, 0);
    }

    @Override
    public boolean contains(Point2D click)
    {
        return click.distance(getLocation()) < REACH;
    }

    @Override
    public Point2D getConnectionPoint(IEdge e)
    {
        return getLocation();
    }

    @Override
    public void draw(Graphics2D g2)
    {
        // Nothing to see
    }
}
