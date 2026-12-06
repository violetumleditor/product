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

package com.horstmann.violet.framework.util;

import java.awt.Shape;
import java.awt.geom.Line2D;
import java.awt.geom.PathIterator;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RectangularShape;

/**
 * Miscellaneous geometry utilities.
 */
public class GeometryUtils
{
    /**
     * Moves this rectangle by a given x- and y-offset
     * @param r the rectangle to move
     * @param dx the x-offset
     * @param dy the y-offset
     */
    public static void translate(RectangularShape r, double dx, double dy)
    {
        r.setFrame(r.getX() + dx, r.getY() + dy, r.getWidth(), r.getHeight()); 
    }
    
    public static Point2D getMin(RectangularShape r)
    {
        return new Point2D.Double(r.getX(), r.getY());
    }

    /**
     * @param center the center of a node
     * @param onContour a point of its contour
     * @param offset how far to go on
     * @return the point of the contour moved outward, away from the center, by the offset (so that a thick line or border doesn't
     *         go into the node)
     */
    public static Point2D moveAwayFrom(Point2D center, Point2D onContour, double offset)
    {
        double distance = center.distance(onContour);
        if (offset == 0 || distance == 0)
        {
            return onContour;
        }
        double ratio = offset / distance;
        return new Point2D.Double(onContour.getX() + (onContour.getX() - center.getX()) * ratio,
                onContour.getY() + (onContour.getY() - center.getY()) * ratio);
    }

    /**
     * @param outline a closed shape
     * @param center a point inside it
     * @param target where a link goes
     * @return the last point where the ray from the center toward the target leaves the outline (the contour point a link
     *         reaches), or null if the target is the center or the ray never crosses it
     */
    public static Point2D getContourPointToward(Shape outline, Point2D center, Point2D target)
    {
        double dx = target.getX() - center.getX();
        double dy = target.getY() - center.getY();
        if (dx == 0 && dy == 0)
        {
            return null;
        }
        return getCrossing(outline, center, target, false);
    }

    /**
     * @param outline a shape
     * @param from a point outside it
     * @param through a point the ray goes through
     * @return the first point where the ray from the point, through the other one and on across the shape, meets the outline
     *         (where a line coming from there reaches it), or null if it never does
     */
    public static Point2D getFirstPointToward(Shape outline, Point2D from, Point2D through)
    {
        if (from.distance(through) == 0)
        {
            return null;
        }
        return getCrossing(outline, from, through, true);
    }

    /**
     * @return the crossing of the ray (origin, toward the target, far enough to cross the whole shape) with the outline the closest
     *         to its origin if first, else the farthest; null if none
     */
    private static Point2D getCrossing(Shape outline, Point2D origin, Point2D target, boolean first)
    {
        double dx = target.getX() - origin.getX();
        double dy = target.getY() - origin.getY();
        double length = Math.hypot(dx, dy);
        Rectangle2D outlineBounds = outline.getBounds2D();
        double reach = Math.max(length, outlineBounds.getWidth() + outlineBounds.getHeight()
                + Point2D.distance(origin.getX(), origin.getY(), outlineBounds.getCenterX(), outlineBounds.getCenterY()));
        // Far enough to cross the whole shape
        Line2D ray = new Line2D.Double(origin.getX(), origin.getY(), origin.getX() + dx / length * reach,
                origin.getY() + dy / length * reach);
        double bestDistance = first ? Double.MAX_VALUE : -1;
        Point2D best = null;
        PathIterator it = outline.getPathIterator(null, 0.5);
        double[] coords = new double[6];
        double startX = 0;
        double startY = 0;
        double lastX = 0;
        double lastY = 0;
        while (!it.isDone())
        {
            int type = it.currentSegment(coords);
            if (type == PathIterator.SEG_MOVETO)
            {
                startX = lastX = coords[0];
                startY = lastY = coords[1];
            }
            else
            {
                double x = type == PathIterator.SEG_CLOSE ? startX : coords[0];
                double y = type == PathIterator.SEG_CLOSE ? startY : coords[1];
                Point2D p = getSegmentIntersection(ray, lastX, lastY, x, y);
                if (p != null && (first ? p.distance(origin) < bestDistance : p.distance(origin) > bestDistance))
                {
                    bestDistance = p.distance(origin);
                    best = p;
                }
                lastX = x;
                lastY = y;
            }
            it.next();
        }
        return best;
    }

    private static Point2D getSegmentIntersection(Line2D ray, double x1, double y1, double x2, double y2)
    {
        double rx = ray.getX2() - ray.getX1();
        double ry = ray.getY2() - ray.getY1();
        double sx = x2 - x1;
        double sy = y2 - y1;
        double den = rx * sy - ry * sx;
        if (Math.abs(den) < 1e-9)
        {
            return null;
        }
        double t = ((x1 - ray.getX1()) * sy - (y1 - ray.getY1()) * sx) / den;
        double u = ((x1 - ray.getX1()) * ry - (y1 - ray.getY1()) * rx) / den;
        // A little tolerance on the segment, so that a ray through a vertex never slips between its two segments
        if (t < 0 || t > 1 || u < -1e-9 || u > 1 + 1e-9)
        {
            return null;
        }
        return new Point2D.Double(ray.getX1() + rx * t, ray.getY1() + ry * t);
    }
}
