/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.activity;

import java.awt.geom.Point2D;

import com.horstmann.violet.product.diagram.abstracts.Direction;
import com.horstmann.violet.product.diagram.abstracts.edge.SegmentedLineEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.property.ArrowHead;

/**
 * An edge that is shaped like a line with up to three segments with an arrowhead
 */
public class ActivityTransitionEdge extends SegmentedLineEdge
{


    @Override
    public ArrowHead getEndArrowHead()
    {
        return ArrowHead.V;
    }
    
    @Override
    public Direction getDirection(INode node)
    {
        Direction directionAcrossBar = getDirectionAcrossBar(node);
        if (directionAcrossBar != null)
        {
            return directionAcrossBar;
        }
        Direction direction = new ActivityRouteChooser(this).getDirection(node);
        return direction != null ? direction : super.getDirection(node);
    }

    /**
     * A transition reaches a horizontal synchronization bar by its top or bottom side, a vertical one by its left or right side,
     * and leaves the node at its other end by the side facing the bar.
     * 
     * @return the direction of the transition at the given node when it starts or ends at a synchronization bar, null otherwise
     */
    private Direction getDirectionAcrossBar(INode node)
    {
        INode start = getStartNode();
        INode end = getEndNode();
        if (start == null || end == null || start.equals(end))
        {
            return null;
        }
        INode other = node.equals(start) ? end : start;
        SynchronizationBarNode bar = null;
        if (node instanceof SynchronizationBarNode)
        {
            bar = (SynchronizationBarNode) node;
        }
        else if (other instanceof SynchronizationBarNode)
        {
            bar = (SynchronizationBarNode) other;
        }
        if (bar == null)
        {
            return null;
        }
        Point2D p1 = node.getLocationOnGraph();
        Point2D p2 = other.getLocationOnGraph();
        if (bar.isVertical())
        {
            if (p1.getX() < p2.getX())
            {
                return Direction.WEST;
            }
            if (p1.getX() > p2.getX())
            {
                return Direction.EAST;
            }
            return null;
        }
        if (p1.getY() < p2.getY())
        {
            return Direction.NORTH;
        }
        if (p1.getY() > p2.getY())
        {
            return Direction.SOUTH;
        }
        return null;
    }

}
