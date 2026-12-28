/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.common;

import java.awt.Shape;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

/**
 * A big arrow of the common tools, with one end or more: one gives a plain arrow, two a double arrow, three or more ends spread
 * evenly around the center, the first one to the right. The number of ends is chosen in its properties; the arrow points elsewhere
 * by its rotation handle. Its corners stay sharp.
 * <p>
 * An amber handle at the base of the head of the first end sets the length of the heads (along) and the width of the shafts
 * (across), saved in {@code handles} as shares of the half width of a head: {@code h} and {@code w}. The arrow fills its
 * bounds, so that it can be resized freely.
 * </p>
 */
public class BasicArrowNode extends AbstractBasicShapeNode
{
    @Override
    protected String getToolTipKey()
    {
        return "basicarrownode.tooltip";
    }

    @Override
    protected double getDefaultWidth()
    {
        return DEFAULT_WIDTH;
    }

    @Override
    protected double getDefaultHeight()
    {
        return DEFAULT_HEIGHT;
    }

    @Override
    protected Shape getOutline(double width, double height)
    {
        return roundedPolygon(new Geometry(width, height).corners, getCornerRadius());
    }

    /**
     * Sharp corners: the angle style is not offered for the arrow
     */
    @Override
    protected double getCornerRadius()
    {
        return 0;
    }

    @Override
    protected List<Point2D> getLocalHandles(double width, double height)
    {
        return List.of(new Geometry(width, height).handle);
    }

    @Override
    protected void moveLocalHandle(int index, Point2D location, double width, double height)
    {
        Geometry geometry = new Geometry(width, height);
        // Back to the arrow before it was fitted into its bounds; the first end points to the right
        double along = (location.getX() - width / 2) / geometry.fit;
        double across = (location.getY() - height / 2) / geometry.fit;
        double head = (geometry.firstLength - along) / geometry.headHalfWidth;
        double shaft = -across / geometry.headHalfWidth;
        setHandleValue(HEAD_KEY, Math.max(MIN_HEAD, Math.min(MAX_HEAD, head)), DEFAULT_HEAD);
        setHandleValue(SHAFT_KEY, Math.max(MIN_SHAFT, Math.min(MAX_SHAFT, shaft)), DEFAULT_SHAFT);
    }

    /**
     * The corners of the arrow and its handle at a size
     */
    private class Geometry
    {
        Geometry(double width, double height)
        {
            int count = getEnds();
            double a = width / 2;
            double b = height / 2;
            double between = 2 * Math.PI / count;
            double head = getHandleValue(HEAD_KEY, DEFAULT_HEAD);
            double[] lengths = new double[count];
            double shortest = Double.MAX_VALUE;
            for (int i = 0; i < count; i++)
            {
                lengths[i] = radius(a, b, i * between);
                shortest = Math.min(shortest, lengths[i]);
            }
            if (count <= 2)
            {
                this.headHalfWidth = radius(a, b, Math.PI / 2);
            }
            else
            {
                // Two neighboring heads never meet: the base of a head (at length - head x half width) leaves room for its half
                // width within the angle between two ends
                double tangent = Math.tan(between / 2);
                this.headHalfWidth = SPREAD_HEAD_ROOM * shortest * tangent / (1 + head * tangent);
            }
            double shaftHalfWidth = getHandleValue(SHAFT_KEY, DEFAULT_SHAFT) * this.headHalfWidth;
            double headLength = head * this.headHalfWidth;
            // Every head leaves room for the shafts meeting at the center
            for (int i = 0; i < count; i++)
            {
                double limit = count == 1 ? 0.9 * (lengths[i] + radius(a, b, Math.PI))
                        : lengths[i] - (count >= 3 ? shaftHalfWidth / Math.tan(between / 2) : 0) - 1;
                headLength = Math.min(headLength, limit);
            }
            headLength = Math.max(1, headLength);
            this.firstLength = lengths[0];
            List<Point2D> points = new ArrayList<Point2D>();
            if (count == 1)
            {
                double tail = radius(a, b, Math.PI);
                double base = lengths[0] - headLength;
                points.add(point(a, b, 0, -tail, -shaftHalfWidth));
                addHead(points, a, b, 0, lengths[0], base, shaftHalfWidth);
                points.add(point(a, b, 0, -tail, shaftHalfWidth));
            }
            else
            {
                double junction = shaftHalfWidth / Math.sin(between / 2);
                for (int i = 0; i < count; i++)
                {
                    double angle = i * between;
                    addHead(points, a, b, angle, lengths[i], lengths[i] - headLength, shaftHalfWidth);
                    points.add(point(a, b, angle + between / 2, junction, 0));
                }
            }
            Point2D handlePoint = point(a, b, 0, lengths[0] - headLength, -shaftHalfWidth);
            // Never out of the bounds: shrunk around the center if needed
            double reachX = 0;
            double reachY = 0;
            for (Point2D aPoint : points)
            {
                reachX = Math.max(reachX, Math.abs(aPoint.getX() - a));
                reachY = Math.max(reachY, Math.abs(aPoint.getY() - b));
            }
            this.fit = Math.min(1, Math.min(reachX > 0 ? a / reachX : 1, reachY > 0 ? b / reachY : 1));
            this.corners = new ArrayList<Point2D>();
            for (Point2D aPoint : points)
            {
                this.corners.add(shrink(aPoint, a, b));
            }
            this.handle = shrink(handlePoint, a, b);
        }

        /**
         * Adds the head of an end: shaft side, head corner, tip, head corner, shaft side
         */
        private void addHead(List<Point2D> points, double a, double b, double angle, double length, double base, double shaft)
        {
            points.add(point(a, b, angle, base, -shaft));
            points.add(point(a, b, angle, base, -this.headHalfWidth));
            points.add(point(a, b, angle, length, 0));
            points.add(point(a, b, angle, base, this.headHalfWidth));
            points.add(point(a, b, angle, base, shaft));
        }

        /**
         * @return the point at a distance along a direction from the center, and across it (positive: clockwise side)
         */
        private Point2D point(double a, double b, double angle, double along, double across)
        {
            return new Point2D.Double(a + along * Math.cos(angle) - across * Math.sin(angle),
                    b + along * Math.sin(angle) + across * Math.cos(angle));
        }

        private Point2D shrink(Point2D aPoint, double a, double b)
        {
            return new Point2D.Double(a + (aPoint.getX() - a) * this.fit, b + (aPoint.getY() - b) * this.fit);
        }

        /**
         * @return the distance from the center to the ellipse filling the bounds, in a direction: the ends touch the bounds
         */
        private double radius(double a, double b, double angle)
        {
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            return a * b / Math.sqrt(b * cos * b * cos + a * sin * a * sin);
        }

        final List<Point2D> corners;
        final Point2D handle;
        final double firstLength;
        final double headHalfWidth;
        final double fit;
    }

    /**
     * @return the number of ends, 1 by default
     */
    public Integer getEnds()
    {
        if (this.ends == null)
        {
            return DEFAULT_ENDS;
        }
        return Math.max(MIN_ENDS, Math.min(MAX_ENDS, this.ends));
    }

    /**
     * @param newValue the number of ends, from 1 to 8; the default (1) saves nothing
     */
    public void setEnds(Integer newValue)
    {
        this.ends = newValue == null || newValue == DEFAULT_ENDS ? null : newValue;
    }

    /** Number of ends; null for one (not written in files) */
    private Integer ends;

    public static final int MIN_ENDS = 1;
    public static final int MAX_ENDS = 8;
    private static final int DEFAULT_ENDS = 1;

    private static final char HEAD_KEY = 'h';
    private static final char SHAFT_KEY = 'w';
    private static final double DEFAULT_HEAD = 1.2;
    private static final double DEFAULT_SHAFT = 0.5;
    private static final double MIN_HEAD = 0.2;
    private static final double MAX_HEAD = 4;
    private static final double MIN_SHAFT = 0.1;
    private static final double MAX_SHAFT = 1;

    /** With three ends or more, the share of the room between two ends a head takes */
    private static final double SPREAD_HEAD_ROOM = 0.8;

    private static final double DEFAULT_WIDTH = 140;
    private static final double DEFAULT_HEIGHT = 70;
}
