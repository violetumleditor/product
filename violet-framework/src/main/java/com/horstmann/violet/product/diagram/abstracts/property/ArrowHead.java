/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.abstracts.property;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.GeneralPath;
import java.awt.geom.Point2D;

import com.horstmann.violet.framework.util.SerializableEnumeration;

/**
 * What an end of a line looks like: nothing, an arrow, a triangle, a diamond
 */
public class ArrowHead extends SerializableEnumeration
{
    private ArrowHead(Shape shape, boolean isBlack)
    {
        this.shape = shape;
        this.isBlack = isBlack;
    }

    /**
     * Paints the head of a line one pixel wide, see {@link #draw(Graphics2D, Point2D, Point2D, float)}
     */
    public void draw(Graphics2D g2, Point2D p, Point2D q)
    {
        draw(g2, p, q, 1.0f);
    }

    /**
     * Paints the head in the current color, white inside if it is hollow. Its visible tip is the end of the line, outline
     * included.
     *
     * @param p where the last segment comes from
     * @param q where the line ends
     * @param lineWidth how thick the line is
     */
    public void draw(Graphics2D g2, Point2D p, Point2D q, float lineWidth)
    {
        Graphics2D canvas = (Graphics2D) g2.create();
        float strokeWidth = (float) getOutlineWidth(lineWidth);
        if (lineWidth <= 1 && canvas.getStroke() instanceof BasicStroke)
        {
            // The tool bar sets a stroke of one pixel whatever the scale of its icon
            strokeWidth = ((BasicStroke) canvas.getStroke()).getLineWidth();
        }
        canvas.setStroke(new BasicStroke(strokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Color lineColor = canvas.getColor();
        GeneralPath outline = getPath(p, q, lineWidth);
        if (this.shape != Shape.NOTHING && this.shape != Shape.OPEN)
        {
            canvas.setColor(this.isBlack ? lineColor : Color.WHITE);
            canvas.fill(outline);
            canvas.setColor(lineColor);
        }
        canvas.draw(outline);
        canvas.dispose();
    }

    /**
     * The head of a line one pixel wide, see {@link #getPath(Point2D, Point2D, float)}
     */
    public GeneralPath getPath(Point2D p, Point2D q)
    {
        return getPath(p, q, 1.0f);
    }

    /**
     * The middle of the outline of the head
     *
     * @param p where the last segment comes from
     * @param q where the line ends
     * @param lineWidth how thick the line is
     * @return an empty path when there is no head
     */
    public GeneralPath getPath(Point2D p, Point2D q, float lineWidth)
    {
        GeneralPath path = new GeneralPath();
        double outline = getOutlineWidth(lineWidth);
        // Lies on the axis of the segment, its tip at the origin, then goes to the end point
        AffineTransform place = AffineTransform.getTranslateInstance(q.getX(), q.getY());
        place.rotate(Math.atan2(q.getY() - p.getY(), q.getX() - p.getX()));
        place.translate(-outline / 2, 0);
        double length = getTotalLength(lineWidth) - outline;
        for (double[] corner : this.shape.corners)
        {
            Point2D point = place.transform(new Point2D.Double(-corner[0] * length, corner[1] * length), null);
            if (path.getCurrentPoint() == null)
            {
                path.moveTo(point.getX(), point.getY());
            }
            else
            {
                path.lineTo(point.getX(), point.getY());
            }
        }
        if (this.shape != Shape.NOTHING && this.shape != Shape.OPEN)
        {
            path.closePath();
        }
        return path;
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
        if (this.shape == Shape.NOTHING) return 0;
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
     * How much shorter the line has to be, so that it doesn't show beyond the head nor inside a hollow one. The line of an open
     * head goes up to its tip.
     *
     * @param p where the last segment comes from
     * @param q where the line ends
     * @param lineWidth how thick the line is
     * @return the distance, 0 without head, at most the length of the segment
     */
    public double getLineCut(Point2D p, Point2D q, float lineWidth)
    {
        if (this.shape == Shape.NOTHING) return 0;
        double outline = getOutlineWidth(lineWidth);
        // The end of the line is square: it extends by half of its width, which may be more than the outline's
        double cut = this == V ? lineWidth : getTotalLength(lineWidth) - outline + lineWidth / 2;
        return Math.min(p.distance(q), cut);
    }

    /** Length of a head, outline included, before it grows with the width (7 px for a line of 1, as office tools draw it) */
    private static final double BASE_LENGTH = 5;

    /** How fast the head grows with the width of the line, beyond 1 */
    private static final double HEAD_GROWTH = 0.5;

    /** The head of a thick line is drawn for 60 % of its width at least */
    private static final double MIN_HEAD_WIDTH_RATIO = 0.6;

    /** The corners of a head, from its tip: how far back, then aside, for a length of 1. Same opening for all the arrows. */
    private enum Shape
    {
        NOTHING(new double[0][]),
        OPEN(new double[][] { { 1, -0.5 }, { 0, 0 }, { 1, 0.5 } }),
        TRIANGLE(new double[][] { { 0, 0 }, { 1, -0.5 }, { 1, 0.5 } }),
        DIAMOND(new double[][] { { 0, 0 }, { 0.5, -0.5 }, { 1, 0 }, { 0.5, 0.5 } });

        private final double[][] corners;

        Shape(double[][] corners)
        {
            this.corners = corners;
        }
    }

    private final transient Shape shape;

    /** True for a head filled in the color of the line, false for a white one */
    private final transient boolean isBlack;

    /** No head */
    public static final ArrowHead NONE = new ArrowHead(Shape.NOTHING, false);

    /** Generalization */
    public static final ArrowHead TRIANGLE = new ArrowHead(Shape.TRIANGLE, false);

    public static final ArrowHead BLACK_TRIANGLE = new ArrowHead(Shape.TRIANGLE, true);

    /** Two strokes */
    public static final ArrowHead V = new ArrowHead(Shape.OPEN, false);

    /** Not drawn any more, but may be found in files */
    public static final ArrowHead HALF_V = new ArrowHead(Shape.NOTHING, false);

    /** Aggregation */
    public static final ArrowHead DIAMOND = new ArrowHead(Shape.DIAMOND, false);

    /** Composition */
    public static final ArrowHead BLACK_DIAMOND = new ArrowHead(Shape.DIAMOND, true);

    /** Internal Java UID */
    private static final long serialVersionUID = -3824887997763775890L;

}
