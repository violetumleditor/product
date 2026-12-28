package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TreeSet;

/**
 * Geometry shared by the elements of a building plan (unrelated classes): loops of an area, surfaces, intersections of lines
 */
public final class PlanGeometry
{
    private PlanGeometry()
    {
    }

    /**
     * @return the point without the noise of the arithmetic (a turn leaves 260.00000000000006 for 260): to the millionth of a
     *         centimeter, so that walls meant to meet meet exactly
     */
    public static Point2D clean(Point2D p)
    {
        return new Point2D.Double(Math.rint(p.getX() * 1e6) / 1e6, Math.rint(p.getY() * 1e6) / 1e6);
    }

    /**
     * @param shape any shape
     * @return its closed loops, curves flattened
     */
    public static List<List<Point2D>> getLoops(Shape shape)
    {
        List<List<Point2D>> loops = new ArrayList<List<Point2D>>();
        List<Point2D> current = null;
        double[] coordinates = new double[6];
        for (PathIterator it = shape.getPathIterator(null, 0.5); !it.isDone(); it.next())
        {
            int type = it.currentSegment(coordinates);
            if (type == PathIterator.SEG_MOVETO)
            {
                current = new ArrayList<Point2D>();
                loops.add(current);
                current.add(new Point2D.Double(coordinates[0], coordinates[1]));
            }
            else if (type == PathIterator.SEG_LINETO && current != null)
            {
                current.add(new Point2D.Double(coordinates[0], coordinates[1]));
            }
        }
        loops.removeIf(aLoop -> aLoop.size() < 3);
        return loops;
    }

    /**
     * @param loop a closed polygon
     * @return its area, positive when it turns clockwise on the screen (y down)
     */
    public static double getSignedArea(List<Point2D> loop)
    {
        double sum = 0;
        for (int i = 0; i < loop.size(); i++)
        {
            Point2D p = loop.get(i);
            Point2D q = loop.get((i + 1) % loop.size());
            sum += p.getX() * q.getY() - q.getX() * p.getY();
        }
        return sum / 2;
    }

    /**
     * @param corners of a polygon, clockwise on the screen
     * @return true if none of them points inside (a corner may lie on a straight side)
     */
    public static boolean isConvex(List<Point2D> corners)
    {
        for (int i = 0; i < corners.size(); i++)
        {
            Point2D p = corners.get(i);
            Point2D q = corners.get((i + 1) % corners.size());
            Point2D r = corners.get((i + 2) % corners.size());
            double cross = (q.getX() - p.getX()) * (r.getY() - q.getY()) - (q.getY() - p.getY()) * (r.getX() - q.getX());
            if (p.distance(q) < 1 || cross < -1e-4 * p.distance(q) * q.distance(r))
            {
                return false;
            }
        }
        return corners.size() >= 3 && getSignedArea(corners) > 1;
    }

    /**
     * @return a closed path through the points
     */
    public static Path2D.Double toPath(List<Point2D> points)
    {
        Path2D.Double path = new Path2D.Double();
        for (int i = 0; i < points.size(); i++)
        {
            if (i == 0)
            {
                path.moveTo(points.get(i).getX(), points.get(i).getY());
            }
            else
            {
                path.lineTo(points.get(i).getX(), points.get(i).getY());
            }
        }
        path.closePath();
        return path;
    }

    /**
     * @return the intersection of the line through p1 along d1 with the line through p2 along d2, null if they are (nearly)
     *         parallel
     */
    public static Point2D intersect(Point2D p1, Point2D d1, Point2D p2, Point2D d2)
    {
        double cross = d1.getX() * d2.getY() - d1.getY() * d2.getX();
        if (Math.abs(cross) < 1e-9)
        {
            return null;
        }
        double t = ((p2.getX() - p1.getX()) * d2.getY() - (p2.getY() - p1.getY()) * d2.getX()) / cross;
        return new Point2D.Double(p1.getX() + d1.getX() * t, p1.getY() + d1.getY() * t);
    }

    /**
     * @param a start of a segment
     * @param b end of a segment
     * @param shape a closed shape
     * @return the parts of the segment inside the shape, as fractions [from, to] of its length, in order
     */
    public static List<double[]> getInsideIntervals(Point2D a, Point2D b, Shape shape)
    {
        List<Double> cuts = new ArrayList<Double>();
        cuts.add(0.0);
        cuts.add(1.0);
        Point2D d = new Point2D.Double(b.getX() - a.getX(), b.getY() - a.getY());
        for (List<Point2D> aLoop : getLoops(shape))
        {
            for (int i = 0; i < aLoop.size(); i++)
            {
                Point2D p = aLoop.get(i);
                Point2D q = aLoop.get((i + 1) % aLoop.size());
                double[] t = intersectSegments(a, d, p, q);
                if (t != null)
                {
                    cuts.add(t[0]);
                }
            }
        }
        cuts.sort(null);
        List<double[]> intervals = new ArrayList<double[]>();
        for (int i = 0; i + 1 < cuts.size(); i++)
        {
            double from = cuts.get(i);
            double to = cuts.get(i + 1);
            if (to - from < 1e-9)
            {
                continue;
            }
            double middle = (from + to) / 2;
            if (shape.contains(a.getX() + d.getX() * middle, a.getY() + d.getY() * middle))
            {
                if (!intervals.isEmpty() && Math.abs(intervals.get(intervals.size() - 1)[1] - from) < 1e-9)
                {
                    intervals.get(intervals.size() - 1)[1] = to;
                }
                else
                {
                    intervals.add(new double[] { from, to });
                }
            }
        }
        return intervals;
    }

    /**
     * @return the fractions {t along a + t d, u along p → q} where the line a + t d crosses the segment pq, null if it doesn't
     */
    private static double[] intersectSegments(Point2D a, Point2D d, Point2D p, Point2D q)
    {
        double ex = q.getX() - p.getX();
        double ey = q.getY() - p.getY();
        double cross = d.getX() * ey - d.getY() * ex;
        if (Math.abs(cross) < 1e-12)
        {
            return null;
        }
        double t = ((p.getX() - a.getX()) * ey - (p.getY() - a.getY()) * ex) / cross;
        double u = ((p.getX() - a.getX()) * d.getY() - (p.getY() - a.getY()) * d.getX()) / cross;
        if (u < -1e-9 || u > 1 + 1e-9 || t < 0 || t > 1)
        {
            return null;
        }
        return new double[] { t, u };
    }

    /**
     * @param loop a polygon
     * @return the mean of its vertices
     */
    public static Point2D getCenter(List<Point2D> loop)
    {
        double x = 0;
        double y = 0;
        for (Point2D p : loop)
        {
            x += p.getX();
            y += p.getY();
        }
        return new Point2D.Double(x / loop.size(), y / loop.size());
    }

    /**
     * @param loop a simple polygon
     * @return its centroid (center of its surface), the mean of its vertices if it is flat
     */
    public static Point2D getCentroid(List<Point2D> loop)
    {
        double area = getSignedArea(loop);
        if (Math.abs(area) < 1e-6)
        {
            return getCenter(loop);
        }
        double cx = 0;
        double cy = 0;
        for (int i = 0; i < loop.size(); i++)
        {
            Point2D p = loop.get(i);
            Point2D q = loop.get((i + 1) % loop.size());
            double f = p.getX() * q.getY() - q.getX() * p.getY();
            cx += (p.getX() + q.getX()) * f;
            cy += (p.getY() + q.getY()) * f;
        }
        return new Point2D.Double(cx / (6 * area), cy / (6 * area));
    }

    /**
     * @return the points "x,y x,y ..." as written in a file
     */
    public static String formatPoints(List<Point2D> points)
    {
        StringBuilder text = new StringBuilder();
        for (Point2D p : points)
        {
            text.append(text.length() == 0 ? "" : " ").append(format(p.getX())).append(',').append(format(p.getY()));
        }
        return text.toString();
    }

    /**
     * @return the points written by {@link #formatPoints(List)}
     */
    public static List<Point2D> parsePoints(String text)
    {
        List<Point2D> points = new ArrayList<Point2D>();
        if (text == null || text.trim().isEmpty())
        {
            return points;
        }
        for (String aPoint : text.trim().split("\\s+"))
        {
            String[] coordinates = aPoint.split(",");
            if (coordinates.length == 2)
            {
                points.add(new Point2D.Double(Double.parseDouble(coordinates[0]), Double.parseDouble(coordinates[1])));
            }
        }
        return points;
    }

    private static String format(double value)
    {
        double rounded = Math.round(value * 100) / 100.0;
        return rounded == Math.rint(rounded) ? Long.toString((long) rounded) : Double.toString(rounded);
    }

    /**
     * @return an area from a polygon
     */
    public static Area toArea(List<Point2D> points)
    {
        return new Area(toPath(points));
    }

    /**
     * @return convex parts covering an area, side by side: horizontal strips, clockwise on the screen
     */
    public static List<List<Point2D>> getConvexParts(Area area)
    {
        List<List<Point2D>> parts = new ArrayList<List<Point2D>>();
        List<List<Point2D>> loops = getLoops(area);
        TreeSet<Double> ys = new TreeSet<Double>();
        loops.forEach(aLoop -> aLoop.forEach(p -> ys.add(p.getY())));
        List<Double> cuts = new ArrayList<Double>(ys);
        for (int i = 0; i + 1 < cuts.size(); i++)
        {
            double y1 = cuts.get(i);
            double y2 = cuts.get(i + 1);
            if (y2 - y1 < 0.5)
            {
                continue;
            }
            List<double[]> crossings = new ArrayList<double[]>();
            for (List<Point2D> aLoop : loops)
            {
                for (int j = 0; j < aLoop.size(); j++)
                {
                    Point2D p = aLoop.get(j);
                    Point2D q = aLoop.get((j + 1) % aLoop.size());
                    if (Math.min(p.getY(), q.getY()) < y1 + 1e-6 && Math.max(p.getY(), q.getY()) > y2 - 1e-6)
                    {
                        double slope = (q.getX() - p.getX()) / (q.getY() - p.getY());
                        crossings.add(new double[] { p.getX() + (y1 - p.getY()) * slope, p.getX() + (y2 - p.getY()) * slope });
                    }
                }
            }
            crossings.sort((c, d) -> Double.compare(c[0] + c[1], d[0] + d[1]));
            for (int j = 0; j + 1 < crossings.size(); j += 2)
            {
                double[] left = crossings.get(j);
                double[] right = crossings.get(j + 1);
                parts.add(List.of(new Point2D.Double(left[0], y1), new Point2D.Double(right[0], y1), new Point2D.Double(right[1], y2),
                        new Point2D.Double(left[1], y2)));
            }
        }
        return parts;
    }

    /**
     * @param part convex, clockwise on the screen
     * @return the half-planes {a, b, c}, a x + b y + c &gt;= 0, it is the common part of
     */
    public static List<double[]> getHalfPlanes(List<Point2D> part)
    {
        List<double[]> halves = new ArrayList<double[]>();
        for (int i = 0; i < part.size(); i++)
        {
            Point2D p = part.get(i);
            Point2D q = part.get((i + 1) % part.size());
            double length = p.distance(q);
            if (length > 1e-3)
            {
                double a = -(q.getY() - p.getY()) / length;
                double b = (q.getX() - p.getX()) / length;
                halves.add(new double[] { a, b, -a * p.getX() - b * p.getY() });
            }
        }
        return halves;
    }

    /**
     * @return the corners of the smallest convex shape holding all the points
     */
    public static List<Point2D> getConvexHull(List<Point2D> points)
    {
        List<Point2D> sorted = new ArrayList<Point2D>(points);
        sorted.sort((p, q) -> p.getX() != q.getX() ? Double.compare(p.getX(), q.getX()) : Double.compare(p.getY(), q.getY()));
        List<Point2D> hull = new ArrayList<Point2D>();
        for (int aSide = 0; aSide < 2; aSide++)
        {
            int start = hull.size();
            for (Point2D p : sorted)
            {
                while (hull.size() >= start + 2 && isTurningBack(hull.get(hull.size() - 2), hull.get(hull.size() - 1), p))
                {
                    hull.remove(hull.size() - 1);
                }
                hull.add(p);
            }
            hull.remove(hull.size() - 1);
            Collections.reverse(sorted);
        }
        return hull;
    }

    private static boolean isTurningBack(Point2D a, Point2D b, Point2D c)
    {
        return (b.getX() - a.getX()) * (c.getY() - a.getY()) - (b.getY() - a.getY()) * (c.getX() - a.getX()) <= 1e-9;
    }

    /**
     * @param part a convex polygon
     * @param half three numbers: what is kept is where a x + b y + c is positive
     * @return what is left of it, empty for nothing worth drawing
     */
    public static List<Point2D> clip(List<Point2D> part, double[] half)
    {
        List<Point2D> kept = new ArrayList<Point2D>();
        for (int i = 0; i < part.size(); i++)
        {
            Point2D p = part.get(i);
            Point2D q = part.get((i + 1) % part.size());
            double d = half[0] * p.getX() + half[1] * p.getY() + half[2];
            double e = half[0] * q.getX() + half[1] * q.getY() + half[2];
            if (d >= 0)
            {
                kept.add(p);
            }
            if (d * e < 0)
            {
                double share = d / (d - e);
                kept.add(new Point2D.Double(p.getX() + (q.getX() - p.getX()) * share, p.getY() + (q.getY() - p.getY()) * share));
            }
        }
        return kept.size() < 3 || Math.abs(getSignedArea(kept)) < 1 ? new ArrayList<Point2D>() : kept;
    }

    /**
     * @param part a convex polygon
     * @return the same one, each of its sides moved inside; empty if nothing is left
     */
    public static List<Point2D> inset(List<Point2D> part, double distance)
    {
        List<Point2D> left = new ArrayList<Point2D>(part);
        double way = Math.signum(getSignedArea(part));
        for (int i = 0; distance > 0 && i < part.size(); i++)
        {
            Point2D p = part.get(i);
            Point2D q = part.get((i + 1) % part.size());
            double length = p.distance(q);
            if (length > 1e-6)
            {
                double a = -(q.getY() - p.getY()) / length * way;
                double b = (q.getX() - p.getX()) / length * way;
                left = clip(left, new double[] { a, b, -a * p.getX() - b * p.getY() - distance });
            }
        }
        return left;
    }
}
