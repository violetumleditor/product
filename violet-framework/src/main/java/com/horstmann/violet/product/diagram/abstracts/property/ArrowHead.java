/*
 Violet - A program for editing UML diagrams.

 Copyright (C) 2007 Cay S. Horstmann (http://horstmann.com)
 Alexandre de Pellegrin (http://alexdp.free.fr);

 This program is free software; you can redistribute it and/or modify
 it under the terms of the GNU General Public License as published by
 the Free Software Foundation; either version 2 of the License, or
 (at your option) any later version.

 This program is distributed in the hope that it will be useful,
 but WITHOUT ANY WARRANTY; without even the implied warranty of
 MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 GNU General Public License for more details.

 You should have received a copy of the GNU General Public License
 along with this program; if not, write to the Free Software
 Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA  02111-1307  USA
 */

package com.horstmann.violet.product.diagram.abstracts.property;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.GeneralPath;
import java.awt.geom.Point2D;

import com.horstmann.violet.framework.graphics.Path;
import com.horstmann.violet.framework.graphics.Point;
import com.horstmann.violet.framework.util.SerializableEnumeration;

/**
 * This class defines arrow heads of various shapes.
 */
public class ArrowHead extends SerializableEnumeration
{

    /**
     * Draws the arrowhead of a line of the default width.
     *
     * @param g2 the graphics context
     * @param p a point on the axis of the arrow head
     * @param q the end point of the arrow head
     */
    public void draw(Graphics2D g2, Point2D p, Point2D q)
    {
        draw(g2, p, q, 1.0f);
    }

    /**
     * Draws the arrowhead of a line of the given width. Its visible tip is the end point, outline included.
     *
     * @param g2 the graphics context
     * @param p a point on the axis of the arrow head, usually the other end of the last segment
     * @param q the end point of the arrow head
     * @param lineWidth the width of the line
     */
    public void draw(Graphics2D g2, Point2D p, Point2D q, float lineWidth)
    {
        GeneralPath path = getPath(p, q, lineWidth);
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        float strokeWidth = (float) getOutlineWidth(lineWidth);
        if (lineWidth <= 1 && oldStroke instanceof BasicStroke)
        {
            // The tool bar sets a stroke of one pixel whatever the scale of its icon
            strokeWidth = ((BasicStroke) oldStroke).getLineWidth();
        }
        g2.setStroke(new BasicStroke(strokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (this == BLACK_DIAMOND || this == BLACK_TRIANGLE)
        {
            g2.fill(path);
        }
        else if (this == DIAMOND || this == TRIANGLE)
        {
            g2.setColor(Color.WHITE);
            g2.fill(path);
        }
        g2.setColor(oldColor);
        g2.draw(path);
        g2.setStroke(oldStroke);
    }

    /**
     * Draws the arrowhead with the framework graphics abstraction.
     *
     * @param g2 the graphics context
     * @param p a point on the axis of the arrow head
     * @param q the end point of the arrow head
     */
    public void draw(com.horstmann.violet.framework.graphics.Graphics2D g2, Point p, Point q)
    {
        draw(g2, p, q, 1.0f);
    }

    /**
     * Draws the arrowhead with the framework graphics abstraction.
     *
     * @param g2 the graphics context
     * @param p a point on the axis of the arrow head, usually the other end of the last segment
     * @param q the end point of the arrow head
     * @param lineWidth the width of the line
     */
    public void draw(com.horstmann.violet.framework.graphics.Graphics2D g2, Point p, Point q, float lineWidth)
    {
        Path path = getPath(p, q, lineWidth);
        com.horstmann.violet.framework.graphics.Color oldColor = g2.getColor();
        com.horstmann.violet.framework.graphics.Stroke oldStroke = g2.getStroke();
        float strokeWidth = (float) getOutlineWidth(lineWidth);
        g2.setStroke(new com.horstmann.violet.framework.graphics.Stroke(strokeWidth,
                com.horstmann.violet.framework.graphics.Stroke.CAP_ROUND,
                com.horstmann.violet.framework.graphics.Stroke.JOIN_ROUND, 10.0f, null, 0.0f));
        if (this == BLACK_DIAMOND || this == BLACK_TRIANGLE)
        {
            g2.fill(path);
        }
        else if (this == DIAMOND || this == TRIANGLE)
        {
            g2.setColor(com.horstmann.violet.framework.graphics.Color.WHITE);
            g2.fill(path);
        }
        g2.setColor(oldColor);
        g2.draw(path);
        g2.setStroke(oldStroke);
    }

    /**
     * Gets the path of the arrowhead of a line of the default width.
     *
     * @param p a point on the axis of the arrow head
     * @param q the end point of the arrow head
     * @return the path
     */
    public GeneralPath getPath(Point2D p, Point2D q)
    {
        return getPath(p, q, 1.0f);
    }

    /**
     * Gets the path of the arrowhead of a line of the given width: the middle of its outline.
     *
     * @param p a point on the axis of the arrow head
     * @param q the end point of the arrow head
     * @param lineWidth the width of the line
     * @return the path
     */
    public GeneralPath getPath(Point2D p, Point2D q, float lineWidth)
    {
        GeneralPath path = new GeneralPath();
        if (this == NONE || this == HALF_V) return path;
        double outline = getOutlineWidth(lineWidth);
        double tip = outline / 2;
        double length = getTotalLength(lineWidth) - outline;
        double base = tip + length;
        double angle = Math.atan2(q.getY() - p.getY(), q.getX() - p.getX());
        if (this == V)
        {
            double halfHeight = length * HALF_HEIGHT;
            moveTo(path, q, angle, base, -halfHeight);
            lineTo(path, q, angle, tip, 0);
            lineTo(path, q, angle, base, halfHeight);
        }
        else if (this == TRIANGLE || this == BLACK_TRIANGLE)
        {
            double halfHeight = length * HALF_HEIGHT;
            moveTo(path, q, angle, tip, 0);
            lineTo(path, q, angle, base, -halfHeight);
            lineTo(path, q, angle, base, halfHeight);
            path.closePath();
        }
        else
        {
            double middle = tip + length / 2;
            moveTo(path, q, angle, tip, 0);
            lineTo(path, q, angle, middle, -length / 2);
            lineTo(path, q, angle, base, 0);
            lineTo(path, q, angle, middle, length / 2);
            path.closePath();
        }
        return path;
    }

    /**
     * Gets the path of the arrowhead of a line of the default width with framework points.
     *
     * @param p a point on the axis of the arrow head
     * @param q the end point of the arrow head
     * @return the path
     */
    public Path getPath(Point p, Point q)
    {
        return getPath(p, q, 1.0f);
    }

    /**
     * Gets the path of the arrowhead of a line of the given width with framework points.
     *
     * @param p a point on the axis of the arrow head
     * @param q the end point of the arrow head
     * @param lineWidth the width of the line
     * @return the path
     */
    public Path getPath(Point p, Point q, float lineWidth)
    {
        Path path = new Path();
        if (this == NONE || this == HALF_V) return path;
        double outline = getOutlineWidth(lineWidth);
        double tip = outline / 2;
        double length = getTotalLength(lineWidth) - outline;
        double base = tip + length;
        double angle = Math.atan2(q.y() - p.y(), q.x() - p.x());
        if (this == V)
        {
            double halfHeight = length * HALF_HEIGHT;
            moveTo(path, q, angle, base, -halfHeight);
            lineTo(path, q, angle, tip, 0);
            lineTo(path, q, angle, base, halfHeight);
        }
        else if (this == TRIANGLE || this == BLACK_TRIANGLE)
        {
            double halfHeight = length * HALF_HEIGHT;
            moveTo(path, q, angle, tip, 0);
            lineTo(path, q, angle, base, -halfHeight);
            lineTo(path, q, angle, base, halfHeight);
            path.closePath();
        }
        else
        {
            double middle = tip + length / 2;
            moveTo(path, q, angle, tip, 0);
            lineTo(path, q, angle, middle, -length / 2);
            lineTo(path, q, angle, base, 0);
            lineTo(path, q, angle, middle, length / 2);
            path.closePath();
        }
        return path;
    }

    private void moveTo(GeneralPath path, Point2D q, double angle, double back, double side)
    {
        path.moveTo(q.getX() - back * Math.cos(angle) - side * Math.sin(angle),
                q.getY() - back * Math.sin(angle) + side * Math.cos(angle));
    }

    private void lineTo(GeneralPath path, Point2D q, double angle, double back, double side)
    {
        path.lineTo(q.getX() - back * Math.cos(angle) - side * Math.sin(angle),
                q.getY() - back * Math.sin(angle) + side * Math.cos(angle));
    }

    private void moveTo(Path path, Point q, double angle, double back, double side)
    {
        path.moveTo(q.x() - back * Math.cos(angle) - side * Math.sin(angle),
                q.y() - back * Math.sin(angle) + side * Math.cos(angle));
    }

    private void lineTo(Path path, Point q, double angle, double back, double side)
    {
        path.lineTo(q.x() - back * Math.cos(angle) - side * Math.sin(angle),
                q.y() - back * Math.sin(angle) + side * Math.cos(angle));
    }

    /**
     * The length depends on the line width only, whatever the length of the last segment, so that all the heads have the same size,
     * and grows much slower than it (see {@link #getHeadWidth(float)}). Heads whose outline has the width of the line are a bit
     * longer, so that they stay hollow, and the black diamond is as long as the white one.
     *
     * @return the length of the head along its axis, outline included, 0 without head
     */
    public double getTotalLength(float lineWidth)
    {
        if (this == NONE || this == HALF_V) return 0;
        double headWidth = getHeadWidth(lineWidth);
        if (this == V || this == BLACK_TRIANGLE)
        {
            return BASE_LENGTH + 2 * headWidth;
        }
        else if (this == TRIANGLE)
        {
            // As long as the other arrows for a thin line
            return BASE_LENGTH - 0.7 + 2.7 * headWidth;
        }
        return BASE_LENGTH + 2.7 * headWidth;
    }

    /**
     * The width the head is drawn for: the width of the line up to 1, then growing at half its pace, so that a medium line doesn't get
     * a big head, nor a hollow head a heavy outline; but never under 60 % of it, so that the head of a thick line still shows on both
     * sides of the line.
     *
     * @param lineWidth the width of the line
     * @return the width the size and the outline of the head follow
     */
    private double getHeadWidth(float lineWidth)
    {
        return lineWidth <= 1 ? lineWidth : Math.max(1 + HEAD_GROWTH * (lineWidth - 1), MIN_HEAD_WIDTH_RATIO * lineWidth);
    }

    /**
     * @return the width of the outline: the one the head is drawn for, but thin around a black triangle, which is filled
     */
    private double getOutlineWidth(float lineWidth)
    {
        double headWidth = getHeadWidth(lineWidth);
        return this == BLACK_TRIANGLE ? Math.min(headWidth, 1.5) : headWidth;
    }

    /**
     * Returns how far from the end point the line has to stop, so that it doesn't show beyond the head nor inside a hollow one. The
     * line of an open head goes up to its tip.
     *
     * @param p a point on the axis of the arrow head
     * @param q the end point of the arrow head
     * @param lineWidth the width of the line
     * @return the distance, 0 without head, at most the length of the segment
     */
    public double getLineCut(Point2D p, Point2D q, float lineWidth)
    {
        if (this == NONE || this == HALF_V) return 0;
        double outline = getOutlineWidth(lineWidth);
        // The end of the line is square: it extends by half of its width, which may be more than the outline's
        double cut = this == V ? lineWidth : getTotalLength(lineWidth) - outline + lineWidth / 2;
        return Math.min(p.distance(q), cut);
    }

    /**
     * Returns how far from the end point the line has to stop, with framework points.
     *
     * @param p a point on the axis of the arrow head
     * @param q the end point of the arrow head
     * @param lineWidth the width of the line
     * @return the distance, 0 without head, at most the length of the segment
     */
    public double getLineCut(Point p, Point q, float lineWidth)
    {
        if (this == NONE || this == HALF_V) return 0;
        double outline = getOutlineWidth(lineWidth);
        double cut = this == V ? lineWidth : getTotalLength(lineWidth) - outline + lineWidth / 2;
        return Math.min(distance(p, q), cut);
    }

    private double distance(Point p, Point q)
    {
        double dx = p.x() - q.x();
        double dy = p.y() - q.y();
        return Math.sqrt(dx * dx + dy * dy);
    }

    /** Same opening for the open, white and black arrows, in proportion to their length */
    private static final double HALF_HEIGHT = 0.5;

    /** Length of a head, outline included, before it grows with the width (7 px for a line of 1, as office tools draw it) */
    private static final double BASE_LENGTH = 5;

    /** How fast the head grows with the width of the line, beyond 1 */
    private static final double HEAD_GROWTH = 0.5;

    /** The head of a thick line is drawn for 60 % of its width at least */
    private static final double MIN_HEAD_WIDTH_RATIO = 0.6;

    /** Array head type : this head has no shape */
    public static final ArrowHead NONE = new ArrowHead();

    /** Array head type : this head is a triangle */
    public static final ArrowHead TRIANGLE = new ArrowHead();

    /** Array head type : this head is a black filled triangle */
    public static final ArrowHead BLACK_TRIANGLE = new ArrowHead();

    /** Array head type : this head is a V */
    public static final ArrowHead V = new ArrowHead();

    /** Array head type : this head is a half V */
    public static final ArrowHead HALF_V = new ArrowHead();

    /** Array head type : this head is a diamond */
    public static final ArrowHead DIAMOND = new ArrowHead();

    /** Array head type : this head is black filled diamond */
    public static final ArrowHead BLACK_DIAMOND = new ArrowHead();

    /** Internal Java UID */
    private static final long serialVersionUID = -3824887997763775890L;

}
