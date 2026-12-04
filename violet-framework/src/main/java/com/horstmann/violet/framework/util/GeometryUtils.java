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
        // Far enough to cross the whole shape
        double length = Math.hypot(dx, dy);
        Rectangle2D outlineBounds = outline.getBounds2D();
        double reach = Math.max(length, outlineBounds.getWidth() + outlineBounds.getHeight());
        Line2D ray = new Line2D.Double(center.getX(), center.getY(), center.getX() + dx / length * reach,
                center.getY() + dy / length * reach);
        double bestDistance = -1;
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
                if (p != null && p.distance(center) > bestDistance)
                {
                    bestDistance = p.distance(center);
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
        if (t < 0 || t > 1 || u < 0 || u > 1)
        {
            return null;
        }
        return new Point2D.Double(ray.getX1() + rx * t, ray.getY1() + ry * t);
    }
}
