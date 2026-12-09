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

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Arrays;

import com.horstmann.violet.framework.graphics.Point;
import com.horstmann.violet.framework.util.SerializableEnumeration;

/**
 * A style for a segmented line that indicates the number and sequence of bends.
 */
public class BentStyle extends SerializableEnumeration
{

    /**
     * Default constructor
     */
    private BentStyle()
    {
    }

    /**
     * Gets the points at which a line joining two rectangles is bent according to a bent style.
     * 
     * @param connectionPoints the points to use (starting point, optional middle points and ending points merged in an array of
     *            points)
     * @return an array list of points at which to bend the segmented line joining the two rectangles
     */
    public ArrayList<Point2D> getPath(Point2D... connectionPoints)
    {
        if (connectionPoints.length < 2)
        {
            throw new RuntimeException("BentStyle need at least two points to process the path of an edge");
        }

        Point2D startingPoint = connectionPoints[0];
        Point2D endingPoint = connectionPoints[connectionPoints.length - 1];

        ArrayList<Point2D> r = null;

        // Try to get current path
        if (this == STRAIGHT) r = getStraightPath(startingPoint, endingPoint);
        else if (this == FREE) r = getFreePath(connectionPoints);
        else if (this == HV) r = getHVPath(startingPoint, endingPoint);
        else if (this == VH) r = getVHPath(startingPoint, endingPoint);
        else if (this == HVH) r = getHVHPath(startingPoint, endingPoint);
        else if (this == VHV) r = getVHVPath(startingPoint, endingPoint);
        if (r != null) return r;

        // Try to inverse path
        if (startingPoint.equals(endingPoint)) r = getSelfPath(startingPoint);
        else if (this == HVH) r = getVHVPath(startingPoint, endingPoint);
        else if (this == VHV) r = getHVHPath(startingPoint, endingPoint);
        else if (this == HV) r = getVHPath(startingPoint, endingPoint);
        else if (this == VH) r = getHVPath(startingPoint, endingPoint);
        else if (this == FREE) r = getFreePath(connectionPoints);
        if (r != null) return r;

        // Ends nearly aligned: one straight horizontal or vertical segment rather than a slanting one
        if (this == HV || this == VH) r = getNearlyAlignedPath(startingPoint, endingPoint);
        if (r != null) return r;

        // Return default path
        return getStraightPath(startingPoint, endingPoint);
    }

    /**
     * Gets the points at which a line joining points is bent according to a bent style, with framework points.
     *
     * @param connectionPoints the points to use (starting point, optional middle points and ending point)
     * @return the bent path points
     */
    public ArrayList<Point> getPath(Point... connectionPoints)
    {
        if (connectionPoints.length < 2)
        {
            throw new RuntimeException("BentStyle need at least two points to process the path of an edge");
        }

        Point startingPoint = connectionPoints[0];
        Point endingPoint = connectionPoints[connectionPoints.length - 1];

        ArrayList<Point> path = null;

        if (this == STRAIGHT) path = getStraightPath(startingPoint, endingPoint);
        else if (this == FREE) path = getFreePath(connectionPoints);
        else if (this == HV) path = getHVPath(startingPoint, endingPoint);
        else if (this == VH) path = getVHPath(startingPoint, endingPoint);
        else if (this == HVH) path = getHVHPath(startingPoint, endingPoint);
        else if (this == VHV) path = getVHVPath(startingPoint, endingPoint);
        if (path != null) return path;

        if (startingPoint.equals(endingPoint)) path = getSelfPath(startingPoint);
        else if (this == HVH) path = getVHVPath(startingPoint, endingPoint);
        else if (this == VHV) path = getHVHPath(startingPoint, endingPoint);
        else if (this == HV) path = getVHPath(startingPoint, endingPoint);
        else if (this == VH) path = getHVPath(startingPoint, endingPoint);
        else if (this == FREE) path = getFreePath(connectionPoints);
        if (path != null) return path;

        if (this == HV || this == VH) path = getNearlyAlignedPath(startingPoint, endingPoint);
        if (path != null) return path;

        return getStraightPath(startingPoint, endingPoint);
    }

    /**
     * A bend needs both ends apart by MIN_SEGMENT along both axes. When they are less apart along one of them (nodes off the grid,
     * placed by the magnets of a drag, can be a few pixels apart), the path is a single horizontal or vertical segment: the end
     * whose side runs along it slides on its side (as HVH and VHV do), instead of a slanting line.
     *
     * @return the segment, null if both ends are close along both axes
     */
    private ArrayList<Point2D> getNearlyAlignedPath(Point2D startingPoint, Point2D endingPoint)
    {
        double x1 = startingPoint.getX();
        double y1 = startingPoint.getY();
        double x2 = endingPoint.getX();
        double y2 = endingPoint.getY();
        boolean isNearlyVertical = Math.abs(x1 - x2) < MIN_SEGMENT && Math.abs(y1 - y2) >= MIN_SEGMENT;
        boolean isNearlyHorizontal = Math.abs(y1 - y2) < MIN_SEGMENT && Math.abs(x1 - x2) >= MIN_SEGMENT;
        if (!isNearlyVertical && !isNearlyHorizontal)
        {
            return null;
        }
        ArrayList<Point2D> r = new ArrayList<Point2D>();
        if (isNearlyVertical)
        {
            // The end on a horizontal side slides: the ending one for HV, the starting one for VH
            double x = this == HV ? x1 : x2;
            r.add(new Point2D.Double(x, y1));
            r.add(new Point2D.Double(x, y2));
        }
        else
        {
            // The end on a vertical side slides: the starting one for HV, the ending one for VH
            double y = this == HV ? y2 : y1;
            r.add(new Point2D.Double(x1, y));
            r.add(new Point2D.Double(x2, y));
        }
        return r;
    }

    private ArrayList<Point> getNearlyAlignedPath(Point startingPoint, Point endingPoint)
    {
        double x1 = startingPoint.x();
        double y1 = startingPoint.y();
        double x2 = endingPoint.x();
        double y2 = endingPoint.y();
        boolean isNearlyVertical = Math.abs(x1 - x2) < MIN_SEGMENT && Math.abs(y1 - y2) >= MIN_SEGMENT;
        boolean isNearlyHorizontal = Math.abs(y1 - y2) < MIN_SEGMENT && Math.abs(x1 - x2) >= MIN_SEGMENT;
        if (!isNearlyVertical && !isNearlyHorizontal)
        {
            return null;
        }
        ArrayList<Point> path = new ArrayList<Point>();
        if (isNearlyVertical)
        {
            double x = this == HV ? x1 : x2;
            path.add(new Point(x, y1));
            path.add(new Point(x, y2));
        }
        else
        {
            double y = this == HV ? y2 : y1;
            path.add(new Point(x1, y));
            path.add(new Point(x2, y));
        }
        return path;
    }

    /**
     * Gets an Vertical-Horizontal-Vertival path
     * 
     * @param startingRectangle
     * @param endingRectangle
     * @return an array list of points
     */
    private ArrayList<Point2D> getVHVPath(Point2D startingPoint, Point2D endingPoint)
    {

        ArrayList<Point2D> r = new ArrayList<Point2D>();
        double x1 = startingPoint.getX();
        double x2 = endingPoint.getX();
        double y1;
        double y2;
        if (startingPoint.getY() + 2 * MIN_SEGMENT <= endingPoint.getY())
        {
            y1 = startingPoint.getY();
            y2 = endingPoint.getY();
        }
        else if (endingPoint.getY() + 2 * MIN_SEGMENT <= startingPoint.getY())
        {
            y1 = startingPoint.getY();
            y2 = endingPoint.getY();

        }
        else return null;
        if (Math.abs(x1 - x2) <= MIN_SEGMENT)
        {
            r.add(new Point2D.Double(x2, y1));
            r.add(new Point2D.Double(x2, y2));
        }
        else
        {
            r.add(new Point2D.Double(x1, y1));
            r.add(new Point2D.Double(x1, (y1 + y2) / 2));
            r.add(new Point2D.Double(x2, (y1 + y2) / 2));
            r.add(new Point2D.Double(x2, y2));
        }
        return r;
    }

    private ArrayList<Point> getVHVPath(Point startingPoint, Point endingPoint)
    {
        ArrayList<Point> path = new ArrayList<Point>();
        double x1 = startingPoint.x();
        double x2 = endingPoint.x();
        double y1;
        double y2;
        if (startingPoint.y() + 2 * MIN_SEGMENT <= endingPoint.y())
        {
            y1 = startingPoint.y();
            y2 = endingPoint.y();
        }
        else if (endingPoint.y() + 2 * MIN_SEGMENT <= startingPoint.y())
        {
            y1 = startingPoint.y();
            y2 = endingPoint.y();
        }
        else return null;
        if (Math.abs(x1 - x2) <= MIN_SEGMENT)
        {
            path.add(new Point(x2, y1));
            path.add(new Point(x2, y2));
        }
        else
        {
            path.add(new Point(x1, y1));
            path.add(new Point(x1, (y1 + y2) / 2));
            path.add(new Point(x2, (y1 + y2) / 2));
            path.add(new Point(x2, y2));
        }
        return path;
    }

    /**
     * Gets an Horizontal-Vertical-Horizontal path
     * 
     * @param startingRectangle
     * @param endingRectangle
     * @return an array list of points
     */
    private ArrayList<Point2D> getHVHPath(Point2D startingPoint, Point2D endingPoint)
    {
        ArrayList<Point2D> r = new ArrayList<Point2D>();
        double x1;
        double x2;
        double y1 = startingPoint.getY();
        double y2 = endingPoint.getY();
        if (startingPoint.getX() + 2 * MIN_SEGMENT <= endingPoint.getX())
        {
            x1 = startingPoint.getX();
            x2 = endingPoint.getX();
        }
        else if (endingPoint.getX() + 2 * MIN_SEGMENT <= startingPoint.getX())
        {
            x1 = startingPoint.getX();
            x2 = endingPoint.getX();
        }
        else return null;
        if (Math.abs(y1 - y2) <= MIN_SEGMENT)
        {
            r.add(new Point2D.Double(x1, y2));
            r.add(new Point2D.Double(x2, y2));
        }
        else
        {
            r.add(new Point2D.Double(x1, y1));
            r.add(new Point2D.Double((x1 + x2) / 2, y1));
            r.add(new Point2D.Double((x1 + x2) / 2, y2));
            r.add(new Point2D.Double(x2, y2));
        }
        return r;
    }

    private ArrayList<Point> getHVHPath(Point startingPoint, Point endingPoint)
    {
        ArrayList<Point> path = new ArrayList<Point>();
        double x1;
        double x2;
        double y1 = startingPoint.y();
        double y2 = endingPoint.y();
        if (startingPoint.x() + 2 * MIN_SEGMENT <= endingPoint.x())
        {
            x1 = startingPoint.x();
            x2 = endingPoint.x();
        }
        else if (endingPoint.x() + 2 * MIN_SEGMENT <= startingPoint.x())
        {
            x1 = startingPoint.x();
            x2 = endingPoint.x();
        }
        else return null;
        if (Math.abs(y1 - y2) <= MIN_SEGMENT)
        {
            path.add(new Point(x1, y2));
            path.add(new Point(x2, y2));
        }
        else
        {
            path.add(new Point(x1, y1));
            path.add(new Point((x1 + x2) / 2, y1));
            path.add(new Point((x1 + x2) / 2, y2));
            path.add(new Point(x2, y2));
        }
        return path;
    }

    /**
     * Gets a Vertical-Horizontal path
     * 
     * @param startingRectangle
     * @param endingRectangle
     * @return an array list of points
     */
    private ArrayList<Point2D> getVHPath(Point2D startingPoint, Point2D endingPoint)
    {
        ArrayList<Point2D> r = new ArrayList<Point2D>();
        double x1 = startingPoint.getX();
        double x2;
        double y1;
        double y2 = endingPoint.getY();
        if (x1 + MIN_SEGMENT <= endingPoint.getX()) x2 = endingPoint.getX();
        else if (x1 - MIN_SEGMENT >= endingPoint.getX()) x2 = endingPoint.getX();
        else return null;
        if (y2 + MIN_SEGMENT <= startingPoint.getY()) y1 = startingPoint.getY();
        else if (y2 - MIN_SEGMENT >= startingPoint.getY()) y1 = startingPoint.getY();
        else return null;
        r.add(new Point2D.Double(x1, y1));
        r.add(new Point2D.Double(x1, y2));
        r.add(new Point2D.Double(x2, y2));
        return r;
    }

    private ArrayList<Point> getVHPath(Point startingPoint, Point endingPoint)
    {
        ArrayList<Point> path = new ArrayList<Point>();
        double x1 = startingPoint.x();
        double x2;
        double y1;
        double y2 = endingPoint.y();
        if (x1 + MIN_SEGMENT <= endingPoint.x()) x2 = endingPoint.x();
        else if (x1 - MIN_SEGMENT >= endingPoint.x()) x2 = endingPoint.x();
        else return null;
        if (y2 + MIN_SEGMENT <= startingPoint.y()) y1 = startingPoint.y();
        else if (y2 - MIN_SEGMENT >= startingPoint.y()) y1 = startingPoint.y();
        else return null;
        path.add(new Point(x1, y1));
        path.add(new Point(x1, y2));
        path.add(new Point(x2, y2));
        return path;
    }

    /**
     * Gets an Horizontal-Vertical path
     * 
     * @param startingRectangle
     * @param endingRectangle
     * @return an array list of points
     */
    private ArrayList<Point2D> getHVPath(Point2D startingPoint, Point2D endingPoint)
    {
        ArrayList<Point2D> r = new ArrayList<Point2D>();
        double x1;
        double x2 = endingPoint.getX();
        double y1 = startingPoint.getY();
        double y2;
        if (x2 + MIN_SEGMENT <= startingPoint.getX()) x1 = startingPoint.getX();
        else if (x2 - MIN_SEGMENT >= startingPoint.getX()) x1 = startingPoint.getX();
        else return null;
        if (y1 + MIN_SEGMENT <= endingPoint.getY()) y2 = endingPoint.getY();
        else if (y1 - MIN_SEGMENT >= endingPoint.getY()) y2 = endingPoint.getY();
        else return null;
        r.add(new Point2D.Double(x1, y1));
        r.add(new Point2D.Double(x2, y1));
        r.add(new Point2D.Double(x2, y2));
        return r;
    }

    private ArrayList<Point> getHVPath(Point startingPoint, Point endingPoint)
    {
        ArrayList<Point> path = new ArrayList<Point>();
        double x1;
        double x2 = endingPoint.x();
        double y1 = startingPoint.y();
        double y2;
        if (x2 + MIN_SEGMENT <= startingPoint.x()) x1 = startingPoint.x();
        else if (x2 - MIN_SEGMENT >= startingPoint.x()) x1 = startingPoint.x();
        else return null;
        if (y1 + MIN_SEGMENT <= endingPoint.y()) y2 = endingPoint.y();
        else if (y1 - MIN_SEGMENT >= endingPoint.y()) y2 = endingPoint.y();
        else return null;
        path.add(new Point(x1, y1));
        path.add(new Point(x2, y1));
        path.add(new Point(x2, y2));
        return path;
    }

    /**
     * Gets a straight path
     * 
     * @param startingRectangle
     * @param endingRectangle
     * @return an array list of points
     */
    private ArrayList<Point2D> getStraightPath(Point2D startingPoint, Point2D endingPoint)
    {
        ArrayList<Point2D> r = new ArrayList<Point2D>();
        r.add(startingPoint);
        r.add(endingPoint);
        return r;
    }

    private ArrayList<Point> getStraightPath(Point startingPoint, Point endingPoint)
    {
        ArrayList<Point> path = new ArrayList<Point>();
        path.add(startingPoint);
        path.add(endingPoint);
        return path;
    }

    /**
     * Gets a free path
     * 
     * @param connectionPoints
     * @return
     */
    private ArrayList<Point2D> getFreePath(Point2D... connectionPoints)
    {
        ArrayList<Point2D> r = new ArrayList<Point2D>();
        r.addAll(Arrays.asList(connectionPoints));
        return r;
    }

    private ArrayList<Point> getFreePath(Point... connectionPoints)
    {
        ArrayList<Point> path = new ArrayList<Point>();
        path.addAll(Arrays.asList(connectionPoints));
        return path;
    }

    /**
     * Gets the points at which a line joining two rectangles is bent according to a bent style.
     * 
     * @param s the starting and ending rectangle
     */
    private ArrayList<Point2D> getSelfPath(Point2D p)
    {
        ArrayList<Point2D> r = new ArrayList<Point2D>();
        double x1 = p.getX() + SELF_WIDTH * 3 / 4;
        double y1 = p.getY();
        double y2 = p.getY() - SELF_HEIGHT;
        double x2 = p.getX() + 2 * SELF_WIDTH;
        double y3 = p.getY() + SELF_HEIGHT / 4;
        double x3 = p.getX() + SELF_WIDTH;
        r.add(new Point2D.Double(x1, y1));
        r.add(new Point2D.Double(x1, y2));
        r.add(new Point2D.Double(x2, y2));
        r.add(new Point2D.Double(x2, y3));
        r.add(new Point2D.Double(x3, y3));
        return r;
    }

    private ArrayList<Point> getSelfPath(Point p)
    {
        ArrayList<Point> path = new ArrayList<Point>();
        double x1 = p.x() + SELF_WIDTH * 3 / 4;
        double y1 = p.y();
        double y2 = p.y() - SELF_HEIGHT;
        double x2 = p.x() + 2 * SELF_WIDTH;
        double y3 = p.y() + SELF_HEIGHT / 4;
        double x3 = p.x() + SELF_WIDTH;
        path.add(new Point(x1, y1));
        path.add(new Point(x1, y2));
        path.add(new Point(x2, y2));
        path.add(new Point(x2, y3));
        path.add(new Point(x3, y3));
        return path;
    }

    /** minimum segment size */
    private static final int MIN_SEGMENT = 10;
    /** width on self path */
    private static final int SELF_WIDTH = 30;
    /** height on self path */
    private static final int SELF_HEIGHT = 25;

    /** straight bent style */
    public static final BentStyle STRAIGHT = new BentStyle();
    /** free bent style */
    public static final BentStyle FREE = new BentStyle();
    /** Horizontal-Vertical bent style */
    public static final BentStyle HV = new BentStyle();
    /** Vertical-Horizontal bent style */
    public static final BentStyle VH = new BentStyle();
    /** Horizontal-Vertical-Horizontal bent style */
    public static final BentStyle HVH = new BentStyle();
    /** Vertical-Horizontal-Vertical bent style */
    public static final BentStyle VHV = new BentStyle();
    /** Automatic bent style */
    public static final BentStyle AUTO = new BentStyle();

}
