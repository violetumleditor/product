/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.abstracts.node;

import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import com.horstmann.violet.product.diagram.abstracts.Direction;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.framework.util.LineThickness;

/**
 * An elliptical (or circular) node.
 */
public abstract class EllipticalNode extends RectangularNode
{

    @Override
    public boolean isConnectionPointFixed()
    {
        return true;
    }

    /**
     * The point of the outline toward the edge, a bit further for a thick line so that it doesn't overlap the node; the center when
     * the edge goes nowhere yet
     */
    @Override
    public Point2D getConnectionPoint(IEdge e)
    {
        Direction toEdge = e.getDirection(this).turn(180);
        Rectangle2D bounds = getBounds();
        // How many times the outline is passed when going by one unit toward the edge
        double outlines = Math.hypot(2 * toEdge.getX() / bounds.getWidth(), 2 * toEdge.getY() / bounds.getHeight());
        double distance = outlines > 0 && !Double.isInfinite(outlines) ? 1 / outlines + LineThickness.getLinkEndOffset(this, e) : 0;
        return new Point2D.Double(bounds.getCenterX() + distance * toEdge.getX(), bounds.getCenterY() + distance * toEdge.getY());
    }

    /**
     * One pixel smaller than the bounds, for the border to stay inside
     */
    @Override
    public Shape getShape()
    {
        Rectangle2D bounds = getBounds();
        Ellipse2D ellipse = new Ellipse2D.Double();
        ellipse.setFrame(bounds.getX(), bounds.getY(), bounds.getWidth() - 1, bounds.getHeight() - 1);
        return ellipse;
    }
}
