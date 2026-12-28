/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.data;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

import com.horstmann.violet.product.diagram.abstracts.edge.SegmentedLineEdge;
import com.horstmann.violet.product.diagram.abstracts.property.ArrowHead;
import com.horstmann.violet.framework.util.LineThickness;

/**
 * A relationship between two tables, its cardinalities drawn at its ends in the crow's foot notation (see {@link Cardinality}).
 * Solid by default; dotted for a relationship that doesn't identify the rows of the table (its key doesn't hold the foreign key).
 * The diagram offers it as several tools, one per usual pair of cardinalities: same class, other properties.
 */
public class RelationshipEdge extends SegmentedLineEdge
{

    @Override
    public ArrowHead getStartArrowHead()
    {
        return ArrowHead.NONE;
    }

    @Override
    public ArrowHead getEndArrowHead()
    {
        return ArrowHead.NONE;
    }

    @Override
    public void draw(Graphics2D g2)
    {
        super.draw(g2);
        List<Point2D> points = getPoints();
        if (points.size() < 2)
        {
            return;
        }
        double length = 0;
        for (int i = 1; i < points.size(); i++)
        {
            length += points.get(i - 1).distance(points.get(i));
        }
        // On a short line (the icon of the tool), both ends keep their room
        double scale = Math.min(1, length / (2 * MARK_LENGTH + 8));
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.setStroke(new BasicStroke(LineThickness.getDrawnWidth(getBorderWidth()), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        drawCardinality(g2, getStartCardinality(), points.get(1), points.get(0), scale);
        drawCardinality(g2, getEndCardinality(), points.get(points.size() - 2), points.get(points.size() - 1), scale);
        g2.setStroke(oldStroke);
        g2.setColor(oldColor);
    }

    /**
     * Draws the marks of a cardinality at an end of the line
     *
     * @param from a point before the end, giving the direction of the line
     * @param end where the line touches the table
     * @param scale of the marks, 1 at most
     */
    private void drawCardinality(Graphics2D g2, Cardinality cardinality, Point2D from, Point2D end, double scale)
    {
        double distance = from.distance(end);
        if (distance == 0)
        {
            return;
        }
        // Unit vector from the table along the line, and its normal
        double ux = (from.getX() - end.getX()) / distance;
        double uy = (from.getY() - end.getY()) / distance;
        double nx = -uy;
        double ny = ux;
        double half = HALF_WIDTH * scale;
        double outer;
        if (cardinality.isMany())
        {
            double foot = FOOT_LENGTH * scale;
            Point2D joint = along(end, ux, uy, foot);
            g2.setColor(getBorderColor());
            g2.draw(new Line2D.Double(joint, new Point2D.Double(end.getX() + nx * half, end.getY() + ny * half)));
            g2.draw(new Line2D.Double(joint, new Point2D.Double(end.getX() - nx * half, end.getY() - ny * half)));
            outer = (FOOT_LENGTH + 6) * scale;
        }
        else
        {
            drawBar(g2, along(end, ux, uy, 8 * scale), nx, ny, half);
            outer = 15 * scale;
        }
        if (cardinality.isOptional())
        {
            double radius = CIRCLE_RADIUS * scale;
            Point2D center = along(end, ux, uy, outer + radius);
            Ellipse2D circle = new Ellipse2D.Double(center.getX() - radius, center.getY() - radius, 2 * radius, 2 * radius);
            g2.setColor(getBackgroundColor());
            g2.fill(circle);
            g2.setColor(getBorderColor());
            g2.draw(circle);
        }
        else
        {
            drawBar(g2, along(end, ux, uy, outer), nx, ny, half);
        }
    }

    private void drawBar(Graphics2D g2, Point2D center, double nx, double ny, double half)
    {
        g2.setColor(getBorderColor());
        g2.draw(new Line2D.Double(center.getX() + nx * half, center.getY() + ny * half, center.getX() - nx * half, center.getY()
                - ny * half));
    }

    private Point2D along(Point2D p, double ux, double uy, double distance)
    {
        return new Point2D.Double(p.getX() + ux * distance, p.getY() + uy * distance);
    }

    /**
     * The marks of the cardinalities are part of the edge
     */
    @Override
    public Rectangle2D getBounds()
    {
        Rectangle2D bounds = super.getBounds();
        bounds.add(new Rectangle2D.Double(bounds.getX() - HALF_WIDTH, bounds.getY() - HALF_WIDTH, bounds.getWidth() + 2 * HALF_WIDTH,
                bounds.getHeight() + 2 * HALF_WIDTH));
        return bounds;
    }

    /**
     * @return the cardinality at the start of the line, one by default
     */
    public Cardinality getStartCardinality()
    {
        if (this.startCardinality == null)
        {
            this.startCardinality = Cardinality.ONE;
        }
        return this.startCardinality;
    }

    public void setStartCardinality(Cardinality newValue)
    {
        this.startCardinality = newValue;
    }

    /**
     * @return the cardinality at the end of the line, zero or many by default
     */
    public Cardinality getEndCardinality()
    {
        if (this.endCardinality == null)
        {
            this.endCardinality = Cardinality.ZERO_OR_MANY;
        }
        return this.endCardinality;
    }

    public void setEndCardinality(Cardinality newValue)
    {
        this.endCardinality = newValue;
    }

    private Cardinality startCardinality;

    private Cardinality endCardinality;

    /** Length of the crow's foot along the line */
    private static final double FOOT_LENGTH = 12;

    /** Half the width of a bar, or of the crow's foot where it touches the table */
    private static final double HALF_WIDTH = 7;

    private static final double CIRCLE_RADIUS = 4;

    /** Room taken by the marks of one end along the line, at most */
    private static final double MARK_LENGTH = FOOT_LENGTH + 6 + 2 * CIRCLE_RADIUS;

}
