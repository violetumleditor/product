/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.abstracts.property;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.horstmann.violet.framework.util.SerializableEnumeration;

/**
 * How the line of an edge goes from one end to the other: straight, through points of its own, or by horizontal (H) and vertical (V)
 * segments, in the order of the letters of its name.
 */
public class BentStyle extends SerializableEnumeration
{
    /** A single segment, slanting if needed */
    public static final BentStyle STRAIGHT = new BentStyle();
    /** Through all the points given */
    public static final BentStyle FREE = new BentStyle();
    public static final BentStyle HV = new BentStyle();
    public static final BentStyle VH = new BentStyle();
    public static final BentStyle HVH = new BentStyle();
    public static final BentStyle VHV = new BentStyle();
    /** Left to the edge, which chooses among the others */
    public static final BentStyle AUTO = new BentStyle();

    /** Shorter segments would hide under the arrow heads */
    private static final double SHORTEST_SEGMENT = 10;

    /** The loop of an edge from a point to itself, from this point: up, to the right, down, then back to the left */
    private static final double[][] LOOP = { { 22, 0 }, { 22, -25 }, { 60, -25 }, { 60, 6 }, { 30, 6 } };

    private BentStyle()
    {
    }

    /**
     * Joins two points in this style. When they are too close for its bends, the opposite order of segments is tried, then a single
     * segment.
     *
     * @param points the start, the end, and between them the points a free line goes through
     * @return the points of the line, ends included
     */
    public ArrayList<Point2D> getPath(Point2D... points)
    {
        if (points.length < 2)
        {
            throw new IllegalArgumentException("A line needs a start and an end");
        }
        if (this == FREE)
        {
            return new ArrayList<Point2D>(Arrays.asList(points));
        }
        Point2D start = points[0];
        Point2D end = points[points.length - 1];
        List<Point2D> path = this == STRAIGHT ? null : getBentPath(start, end);
        return new ArrayList<Point2D>(path == null ? Arrays.asList(start, end) : path);
    }

    /**
     * @return null if only a straight line can join these points
     */
    private List<Point2D> getBentPath(Point2D start, Point2D end)
    {
        if (start.equals(end))
        {
            return getLoop(start);
        }
        boolean isHorizontalFirst = this == HV || this == HVH;
        if (this == HVH || this == VHV)
        {
            List<Point2D> path = getPathWithTwoBends(start, end, isHorizontalFirst);
            return path == null ? getPathWithTwoBends(start, end, !isHorizontalFirst) : path;
        }
        if (this == HV || this == VH)
        {
            // The two orders have a bend in the same cases
            List<Point2D> path = getPathWithOneBend(start, end, isHorizontalFirst);
            return path == null ? getNearlyAlignedPath(start, end) : path;
        }
        return null;
    }

    /**
     * An angle: along one axis, then along the other
     *
     * @return null if one of its sides would be too short
     */
    private static List<Point2D> getPathWithOneBend(Point2D start, Point2D end, boolean isHorizontalFirst)
    {
        if (getGap(start, end, true) < SHORTEST_SEGMENT || getGap(start, end, false) < SHORTEST_SEGMENT)
        {
            return null;
        }
        return Arrays.asList(copy(start), getCorner(start, end, isHorizontalFirst), copy(end));
    }

    /**
     * A step: half of the way along one axis, across, then the other half. Without enough to step across, a single segment: the start
     * slides on its side to face the end.
     *
     * @return null if one of the halves would be too short
     */
    private static List<Point2D> getPathWithTwoBends(Point2D start, Point2D end, boolean isHorizontalFirst)
    {
        if (getGap(start, end, isHorizontalFirst) < 2 * SHORTEST_SEGMENT)
        {
            return null;
        }
        if (getGap(start, end, !isHorizontalFirst) <= SHORTEST_SEGMENT)
        {
            return Arrays.asList(getCorner(start, end, !isHorizontalFirst), copy(end));
        }
        Point2D middle = new Point2D.Double((start.getX() + end.getX()) / 2, (start.getY() + end.getY()) / 2);
        return Arrays.asList(copy(start), getCorner(start, middle, isHorizontalFirst), getCorner(end, middle, isHorizontalFirst), copy(end));
    }

    /**
     * A bend needs both ends apart by SHORTEST_SEGMENT along both axes. When they are less apart along one of them (nodes off the
     * grid, placed by the magnets of a drag, can be a few pixels apart), the path is a single horizontal or vertical segment: the end
     * whose side runs along it slides on its side (as HVH and VHV do), instead of a slanting line.
     *
     * @return the segment, null if both ends are close along both axes
     */
    private List<Point2D> getNearlyAlignedPath(Point2D start, Point2D end)
    {
        boolean isWide = getGap(start, end, true) >= SHORTEST_SEGMENT;
        boolean isHigh = getGap(start, end, false) >= SHORTEST_SEGMENT;
        if (isWide == isHigh)
        {
            return null;
        }
        // On a horizontal side: the ending one for HV, the starting one for VH; on a vertical side: the other one
        boolean isStartMoved = isWide == (this == HV);
        return isStartMoved ? Arrays.asList(getCorner(start, end, isHigh), copy(end))
                : Arrays.asList(copy(start), getCorner(end, start, isHigh));
    }

    private static List<Point2D> getLoop(Point2D point)
    {
        List<Point2D> loop = new ArrayList<Point2D>();
        for (double[] step : LOOP)
        {
            loop.add(new Point2D.Double(point.getX() + step[0], point.getY() + step[1]));
        }
        return loop;
    }

    /**
     * @return where a line from a point, horizontal or vertical, comes level with another one
     */
    private static Point2D getCorner(Point2D from, Point2D level, boolean isHorizontal)
    {
        return isHorizontal ? new Point2D.Double(level.getX(), from.getY()) : new Point2D.Double(from.getX(), level.getY());
    }

    private static double getGap(Point2D one, Point2D other, boolean isHorizontal)
    {
        return Math.abs(isHorizontal ? one.getX() - other.getX() : one.getY() - other.getY());
    }

    private static Point2D copy(Point2D point)
    {
        return new Point2D.Double(point.getX(), point.getY());
    }
}
