/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.abstracts.edge;

import java.awt.BasicStroke;
import java.awt.Shape;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.common.ContainerNode;

/**
 * An edge known by the line it draws: its bounds, and whether a point is on it, follow from it
 */
public abstract class ShapeEdge extends AbstractEdge
{
    /**
     * @return the line this edge draws, texts excepted
     */
    public abstract Shape getShape();

    @Override
    public Rectangle2D getBounds()
    {
        Shape line = getShape();
        return line.getBounds();
    }

    /**
     * A line is thin: it is found up to HIT_DISTANCE from it, but never inside the nodes it links, which keep their clicks, nor
     * right at its ends, where a node may be tiny
     */
    @Override
    public boolean contains(Point2D aPoint)
    {
        Line2D ends = getConnectionPoints();
        double distanceToEnds = Math.min(ends.getP1().distance(aPoint), ends.getP2().distance(aPoint));
        return distanceToEnds > END_POINT_DISTANCE && !isInsideLinkedNode(aPoint)
                && HIT_AREA.createStrokedShape(getShape()).contains(aPoint);
    }

    /**
     * @return true if the point lies in the start or the end node of this edge, a grouping area excepted (an edge can run inside
     *         it, as it is a background)
     */
    protected boolean isInsideLinkedNode(Point2D aPoint)
    {
        for (INode aNode : new INode[] { getStartNode(), getEndNode() })
        {
            if (aNode == null || aNode instanceof ContainerNode)
            {
                continue;
            }
            Point2D locationOnGraph = aNode.getLocationOnGraph();
            Rectangle2D bounds = aNode.getBounds();
            Rectangle2D boundsOnGraph = new Rectangle2D.Double(locationOnGraph.getX(), locationOnGraph.getY(), bounds.getWidth(),
                    bounds.getHeight());
            if (boundsOnGraph.contains(aPoint))
            {
                return true;
            }
        }
        return false;
    }

    /** Distance from the line under which a point is on the edge */
    private static final float HIT_DISTANCE = 6;

    private static final BasicStroke HIT_AREA = new BasicStroke(2 * HIT_DISTANCE, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

    /** Distance from an end point under which a point is never on the edge */
    private static final double END_POINT_DISTANCE = 3;
}
