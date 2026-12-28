/*
 Violet UML Editor
 Copyright (C) 2002-2008 Cay S. Horstmann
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

    @Override
    public Point2D getConnectionPoint(IEdge e)
    {
        Direction d = e.getDirection(this).turn(180);
        Rectangle2D bounds = getBounds();
        double a = bounds.getWidth() / 2;
        double b = bounds.getHeight() / 2;
        double x = d.getX();
        double y = d.getY();
        double cx = bounds.getCenterX();
        double cy = bounds.getCenterY();

        if (a != 0 && b != 0 && !(x == 0 && y == 0))
        {
            double t = Math.sqrt((x * x) / (a * a) + (y * y) / (b * b));
            double px = cx + x / t;
            double py = cy + y / t;

            // Offset outward so thick strokes don't overlap the node.
            double offset = LineThickness.getLinkEndOffset(this, e);
            px += offset * d.getX();
            py += offset * d.getY();

            return new Point2D.Double(px, py);
        }
        else
        {
            return new Point2D.Double(cx, cy);
        }
    }

    /*
     * (non-Javadoc)
     * 
     * @see com.horstmann.violet.framework.AbstractNode#getShape()
     */
    public Shape getShape()
    {
        return new Ellipse2D.Double(getBounds().getX(), getBounds().getY(), getBounds().getWidth() - 1, getBounds().getHeight() - 1);
    }

}
