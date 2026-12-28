/*
 Violet UML Editor
 Copyright (C) 2002-2008 Cay S. Horstmann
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
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import com.horstmann.violet.product.diagram.abstracts.Direction;
import com.horstmann.violet.product.diagram.abstracts.edge.ShapeEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.property.ArrowHead;
import com.horstmann.violet.workspace.sidebar.colortools.ColorChoice;
import com.horstmann.violet.framework.util.LineThickness;

/**
 * An S- or C-shaped edge with an arrowhead.
 */
public class ObjectReferenceEdge extends ShapeEdge
{
    public void draw(Graphics2D g2)
    {
        Line2D line = getConnectionPoints();
        double x1;
        double x2 = line.getX2();
        double y = line.getY2();
        if (isSShaped()) x1 = x2 - HEAD_AXIS;
        else x1 = x2 + HEAD_AXIS;
        Point2D axis = new Point2D.Double(x1, y);
        Point2D tip = new Point2D.Double(x2, y);
        Stroke oldStroke = g2.getStroke();
        Color oldColor = g2.getColor();
        // In the color of the other edges
        g2.setColor(ColorChoice.DEFAULT_EDGE_COLOR);
        if (LineThickness.getDrawnWidth(getBorderWidth()) > 1)
        {
            g2.setStroke(new BasicStroke(LineThickness.getDrawnWidth(getBorderWidth()), BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        }
        // The straight end of the curve is under the head
        double cut = Math.min(ENDSIZE, ArrowHead.BLACK_TRIANGLE.getLineCut(axis, tip, LineThickness.getDrawnWidth(getBorderWidth())));
        g2.draw(getPath(isSShaped() ? x2 - cut : x2 + cut));
        g2.setStroke(oldStroke);
        ArrowHead.BLACK_TRIANGLE.draw(g2, axis, tip, LineThickness.getDrawnWidth(getBorderWidth()));
        g2.setColor(oldColor);
    }

    public Shape getShape()
    {
        return getPath(getConnectionPoints().getX2());
    }

    private Shape getPath(double endX)
    {
        Line2D line = getConnectionPoints();

        double y1 = line.getY1();
        double y2 = line.getY2();
        double xmid = (line.getX1() + line.getX2()) / 2;
        double ymid = (line.getY1() + line.getY2()) / 2;
        GeneralPath p = new GeneralPath();
        if (isSShaped())
        {
            double x1 = line.getX1() + ENDSIZE;
            double x2 = line.getX2() - ENDSIZE;

            p.moveTo((float) line.getX1(), (float) y1);
            p.lineTo((float) x1, (float) y1);
            p.quadTo((float) ((x1 + xmid) / 2), (float) y1, (float) xmid, (float) ymid);
            p.quadTo((float) ((x2 + xmid) / 2), (float) y2, (float) x2, (float) y2);
            p.lineTo((float) endX, (float) y2);
        }
        else
        // reverse C shaped
        {
            double x1 = Math.max(line.getX1(), line.getX2()) + ENDSIZE;
            double x2 = x1 + ENDSIZE;
            p.moveTo((float) line.getX1(), (float) y1);
            p.lineTo((float) x1, (float) y1);
            p.quadTo((float) x2, (float) y1, (float) x2, (float) ymid);
            p.quadTo((float) x2, (float) y2, (float) x1, (float) y2);
            p.lineTo((float) endX, (float) y2);
        }
        return p;
    }

    
    @Override
    public Direction getDirection(INode node) {
        // Case 1 : start node
        if (node.equals(getStartNode())) {
            return Direction.WEST;
        }
        // Case 2 : end node
        if (isSShaped()) {
            return Direction.EAST;
        }
        return Direction.WEST;
    }

    /**
     * Tests whether the node should be S- or C-shaped.
     * 
     * @return true if the node should be S-shaped
     */
    private boolean isSShaped()
    {
        Rectangle2D b = getEndNode().getBounds();
        Point2D startLocationOnGraph = getStartNode().getLocationOnGraph();
        Point2D startRelativeConnectionPoint = getStartNode().getConnectionPoint(this);
        return b.getX() >= startLocationOnGraph.getX() + startRelativeConnectionPoint.getX() + 2 * ENDSIZE;
    }

    private static final int ENDSIZE = 10;

    /** Length of the axis given to the arrow head: long enough not to shorten it */
    private static final int HEAD_AXIS = 100;
}
