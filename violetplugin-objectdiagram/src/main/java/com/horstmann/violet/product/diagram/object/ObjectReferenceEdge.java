/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.object;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;

import com.horstmann.violet.framework.util.LineThickness;
import com.horstmann.violet.product.diagram.abstracts.Direction;
import com.horstmann.violet.product.diagram.abstracts.edge.ShapeEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.property.ArrowHead;
import com.horstmann.violet.workspace.sidebar.colortools.ColorChoice;

/**
 * The reference held by a field: a curve from its value to the left side of an object further on the right, else to its right side,
 * by turning back
 */
public class ObjectReferenceEdge extends ShapeEdge
{
    /** Straight part at each end, before the curve */
    private static final int STRAIGHT_LENGTH = 10;

    /** Length of the axis given to the arrow head: long enough not to shorten it */
    private static final int HEAD_AXIS = 100;

    private static final ArrowHead HEAD = ArrowHead.BLACK_TRIANGLE;

    @Override
    public void draw(Graphics2D g2)
    {
        float width = LineThickness.getDrawnWidth(getBorderWidth());
        Point2D tip = getConnectionPoints().getP2();
        // The curve comes from the left, or from the right after turning back
        int side = isTurningBack() ? 1 : -1;
        Point2D before = new Point2D.Double(tip.getX() + side * HEAD_AXIS, tip.getY());

        Color formerColor = g2.getColor();
        Stroke formerStroke = g2.getStroke();
        // In the color of the other edges
        g2.setColor(ColorChoice.DEFAULT_EDGE_COLOR);
        if (width > 1)
        {
            g2.setStroke(new BasicStroke(width, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        }
        // The straight end of the curve is under the head
        double cut = Math.min(STRAIGHT_LENGTH, HEAD.getLineCut(before, tip, width));
        g2.draw(createCurve(tip.getX() + side * cut));
        g2.setStroke(formerStroke);
        HEAD.draw(g2, before, tip, width);
        g2.setColor(formerColor);
    }

    @Override
    public Shape getShape()
    {
        return createCurve(getConnectionPoints().getX2());
    }

    /**
     * Two halves, which meet halfway down
     *
     * @param lastX where the curve ends, at the height of the end of the edge
     */
    private Shape createCurve(double lastX)
    {
        Line2D ends = getConnectionPoints();
        double top = ends.getY1();
        double bottom = ends.getY2();
        double halfway = (top + bottom) / 2;
        double leaving;
        double arriving;
        double meeting;
        double firstBend;
        double secondBend;
        if (isTurningBack())
        {
            leaving = Math.max(ends.getX1(), ends.getX2()) + STRAIGHT_LENGTH;
            arriving = leaving;
            meeting = leaving + STRAIGHT_LENGTH;
            firstBend = meeting;
            secondBend = meeting;
        }
        else
        {
            leaving = ends.getX1() + STRAIGHT_LENGTH;
            arriving = ends.getX2() - STRAIGHT_LENGTH;
            meeting = (ends.getX1() + ends.getX2()) / 2;
            firstBend = (leaving + meeting) / 2;
            secondBend = (arriving + meeting) / 2;
        }
        Path2D curve = new Path2D.Double();
        curve.moveTo(ends.getX1(), top);
        curve.lineTo(leaving, top);
        curve.quadTo(firstBend, top, meeting, halfway);
        curve.quadTo(secondBend, bottom, arriving, bottom);
        curve.lineTo(lastX, bottom);
        return curve;
    }

    /**
     * @return true when the object isn't far enough on the right of the value for a curve to reach its left side
     */
    private boolean isTurningBack()
    {
        INode field = getStartNode();
        double startX = field.getLocationOnGraph().getX() + field.getConnectionPoint(this).getX();
        return getEndNode().getBounds().getX() < startX + 2 * STRAIGHT_LENGTH;
    }

    @Override
    public Direction getDirection(INode node)
    {
        return node.equals(getStartNode()) || isTurningBack() ? Direction.WEST : Direction.EAST;
    }
}
