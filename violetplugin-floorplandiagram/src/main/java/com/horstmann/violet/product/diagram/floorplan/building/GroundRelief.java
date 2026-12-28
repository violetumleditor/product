package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Area;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.TreeSet;
import java.util.function.ToDoubleFunction;

/**
 * The ground of a plot that isn't flat, made of triangles going through the levels the user told ({@link GroundLevelNode}), in
 * centimeters from the natural ground (0). Before the walls of the building it lies at 0 unless a level told beside them says
 * otherwise; a corner of the plot nothing is told of takes the height of what lies the nearest to it.
 */
final class GroundRelief
{
    /**
     * @param levels those whose height was told, one at least
     */
    GroundRelief(List<Point2D> plot, Area wholeHouse, List<GroundLevelNode> levels)
    {
        Area house = fill(wholeHouse);
        for (List<Point2D> aLoop : PlanGeometry.getLoops(house))
        {
            addOutline(aLoop, levels, HOUSE_REACH, HOUSE_STEP, aCorner -> 0);
        }
        List<double[]> known = new ArrayList<double[]>();
        for (GroundLevelNode aLevel : levels)
        {
            if (!house.contains(aLevel.getAnchor()))
            {
                known.add(new double[] { aLevel.getAnchor().getX(), aLevel.getAnchor().getY(), aLevel.getHeight() });
            }
        }
        List<double[]> beside = new ArrayList<double[]>(this.points);
        // Beside a wall the ground before the wall is the one that counts
        this.taken = house;
        addOutline(plot, levels, PLOT_REACH, PLOT_STEP, aCorner -> guess(aCorner, known, beside));
        this.taken = null;
        known.forEach(this::add);
        triangulate();
    }

    /**
     * @return an area without its holes
     */
    static Area fill(Area area)
    {
        Area filled = new Area();
        PlanGeometry.getLoops(area).forEach(aLoop -> filled.add(PlanGeometry.toArea(aLoop)));
        return filled;
    }

    /**
     * Adds what is known along the walls or the boundaries: straight from a corner to the next one, by the levels told in between
     *
     * @param unknown height of a corner nothing is told of
     */
    private void addOutline(List<Point2D> corners, List<GroundLevelNode> levels, double reach, double step, ToDoubleFunction<Point2D> unknown)
    {
        int size = corners.size();
        double[] heights = new double[size];
        for (int i = 0; i < size; i++)
        {
            GroundLevelNode nearest = findNearest(corners.get(i), levels, reach);
            heights[i] = nearest == null ? unknown.applyAsDouble(corners.get(i)) : nearest.getHeight();
        }
        for (int i = 0; i < size; i++)
        {
            Point2D p = corners.get(i);
            Point2D q = corners.get((i + 1) % size);
            PlanFace side = new PlanFace(p, q, 0, 0);
            if (side.getLength() < 1)
            {
                continue; // twice the same corner
            }
            List<double[]> knots = new ArrayList<double[]>();
            knots.add(new double[] { 0, heights[i] });
            for (GroundLevelNode aLevel : levels)
            {
                double along = side.getAlong(aLevel.getAnchor());
                if (side.getDistance(aLevel.getAnchor()) < reach && along > 1 && along < side.getLength() - 1
                        && aLevel.getAnchor().distance(p) >= reach && aLevel.getAnchor().distance(q) >= reach)
                {
                    knots.add(new double[] { along, aLevel.getHeight() });
                }
            }
            knots.add(new double[] { side.getLength(), heights[(i + 1) % size] });
            knots.sort((a, b) -> Double.compare(a[0], b[0]));
            for (int j = 0; j + 1 < knots.size(); j++)
            {
                double[] from = knots.get(j);
                double[] to = knots.get(j + 1);
                int parts = (int) Math.max(1, Math.ceil((to[0] - from[0]) / step));
                for (int k = 0; k < parts; k++)
                {
                    double share = k / (double) parts;
                    Point2D point = side.getPoint(from[0] + share * (to[0] - from[0]));
                    add(new double[] { point.getX(), point.getY(), from[1] + share * (to[1] - from[1]) });
                }
            }
        }
    }

    private GroundLevelNode findNearest(Point2D point, List<GroundLevelNode> levels, double reach)
    {
        GroundLevelNode nearest = null;
        for (GroundLevelNode aLevel : levels)
        {
            double distance = aLevel.getAnchor().distance(point);
            nearest = distance < (nearest == null ? reach : nearest.getAnchor().distance(point)) ? aLevel : nearest;
        }
        return nearest;
    }

    /**
     * @return the height of a place nothing is told of: nearly the one of the nearest place known
     */
    private double guess(Point2D point, List<double[]> known, List<double[]> beside)
    {
        List<double[]> all = new ArrayList<double[]>(known);
        double[] nearest = null;
        for (double[] aPoint : beside)
        {
            nearest = nearest == null || point.distance(aPoint[0], aPoint[1]) < point.distance(nearest[0], nearest[1]) ? aPoint : nearest;
        }
        if (nearest != null)
        {
            all.add(nearest);
        }
        double sum = 0;
        double weights = 0;
        for (double[] aPoint : all)
        {
            double weight = 1 / Math.pow(Math.max(1, point.distance(aPoint[0], aPoint[1])), 4);
            sum += weight * aPoint[2];
            weights += weight;
        }
        return weights == 0 ? 0 : sum / weights;
    }

    private void add(double[] point)
    {
        if (this.taken != null && this.taken.intersects(point[0] - HOUSE_REACH, point[1] - HOUSE_REACH, 2 * HOUSE_REACH, 2 * HOUSE_REACH))
        {
            return;
        }
        if (this.points.stream().noneMatch(p -> Math.hypot(p[0] - point[0], p[1] - point[1]) < 1))
        {
            // Never exactly in line nor on the same circle, which would leave the triangles undecided
            this.points.add(new double[] { point[0] + this.random.nextDouble() * TINY, point[1] + this.random.nextDouble() * TINY, point[2] });
        }
    }

    /**
     * Joins the points by the Delaunay triangles: none has another point in the circle around it
     */
    private void triangulate()
    {
        Rectangle2D box = new Rectangle2D.Double(this.points.get(0)[0], this.points.get(0)[1], 0, 0);
        this.points.forEach(p -> box.add(p[0], p[1]));
        List<double[]> known = new ArrayList<double[]>(this.points);
        double[][] far = new double[4][];
        for (int i = 0; i < 4; i++)
        {
            Point2D corner = new Point2D.Double(i == 0 || i == 3 ? box.getMinX() - AROUND : box.getMaxX() + AROUND,
                    i < 2 ? box.getMinY() - AROUND : box.getMaxY() + AROUND);
            far[i] = new double[] { corner.getX(), corner.getY(), guess(corner, known, List.of()) };
        }
        this.triangles.add(new Triangle(far[0], far[1], far[2]));
        this.triangles.add(new Triangle(far[0], far[2], far[3]));
        for (double[] aPoint : this.points)
        {
            List<Triangle> around = new ArrayList<Triangle>();
            for (Triangle aTriangle : this.triangles)
            {
                if (aTriangle.isInCircle(aPoint))
                {
                    around.add(aTriangle);
                }
            }
            this.triangles.removeAll(around);
            for (Triangle aTriangle : around)
            {
                for (int i = 0; i < 3; i++)
                {
                    double[] a = aTriangle.corners[i];
                    double[] b = aTriangle.corners[(i + 1) % 3];
                    if (around.stream().noneMatch(another -> another != aTriangle && another.hasSide(a, b)))
                    {
                        this.triangles.add(new Triangle(a, b, aPoint));
                    }
                }
            }
        }
    }

    private static final class Triangle
    {
        Triangle(double[] a, double[] b, double[] c)
        {
            this.corners = new double[][] { a, b, c };
            double d = 2 * (a[0] * (b[1] - c[1]) + b[0] * (c[1] - a[1]) + c[0] * (a[1] - b[1]));
            double aa = a[0] * a[0] + a[1] * a[1];
            double bb = b[0] * b[0] + b[1] * b[1];
            double cc = c[0] * c[0] + c[1] * c[1];
            this.x = (aa * (b[1] - c[1]) + bb * (c[1] - a[1]) + cc * (a[1] - b[1])) / d;
            this.y = (aa * (c[0] - b[0]) + bb * (a[0] - c[0]) + cc * (b[0] - a[0])) / d;
            this.radius = Math.hypot(a[0] - this.x, a[1] - this.y);
        }

        boolean isInCircle(double[] p)
        {
            return Math.hypot(p[0] - this.x, p[1] - this.y) < this.radius;
        }

        boolean hasSide(double[] a, double[] b)
        {
            boolean hasA = this.corners[0] == a || this.corners[1] == a || this.corners[2] == a;
            boolean hasB = this.corners[0] == b || this.corners[1] == b || this.corners[2] == b;
            return hasA && hasB;
        }

        /**
         * @return the shares of its corners in a point, all positive inside it
         */
        double[] getShares(double px, double py)
        {
            double[] a = this.corners[0];
            double[] b = this.corners[1];
            double[] c = this.corners[2];
            double whole = (b[1] - c[1]) * (a[0] - c[0]) + (c[0] - b[0]) * (a[1] - c[1]);
            double first = ((b[1] - c[1]) * (px - c[0]) + (c[0] - b[0]) * (py - c[1])) / whole;
            double second = ((c[1] - a[1]) * (px - c[0]) + (a[0] - c[0]) * (py - c[1])) / whole;
            return new double[] { first, second, 1 - first - second };
        }

        double getHeight(double px, double py)
        {
            double[] shares = getShares(px, py);
            return shares[0] * this.corners[0][2] + shares[1] * this.corners[1][2] + shares[2] * this.corners[2][2];
        }

        double[] getNormal()
        {
            double[] a = this.corners[0];
            double origin = getHeight(a[0], a[1]);
            double x = origin - getHeight(a[0] + 1, a[1]);
            double y = origin - getHeight(a[0], a[1] + 1);
            double size = Math.sqrt(1 + x * x + y * y);
            return new double[] { x / size, y / size, 1 / size };
        }

        List<Point2D> getOutline()
        {
            List<Point2D> outline = new ArrayList<Point2D>();
            for (double[] aCorner : this.corners)
            {
                outline.add(new Point2D.Double(aCorner[0], aCorner[1]));
            }
            return outline;
        }

        private final double[][] corners;

        /** Center and radius of the circle through its corners */
        private final double x;

        private final double y;

        private final double radius;
    }

    /**
     * @return the height of the ground at a point of the plan
     */
    double getHeight(Point2D point)
    {
        Triangle found = null;
        double best = -Double.MAX_VALUE;
        for (Triangle aTriangle : this.triangles)
        {
            double[] shares = aTriangle.getShares(point.getX(), point.getY());
            double least = Math.min(shares[0], Math.min(shares[1], shares[2]));
            if (least > best)
            {
                best = least;
                found = aTriangle;
            }
            if (best >= 0)
            {
                break;
            }
        }
        return found.getHeight(point.getX(), point.getY());
    }

    /**
     * @return {distance from the first point, height} wherever the slope of the ground changes between two points of the plan, both
     *         included
     */
    List<double[]> getProfile(Point2D p, Point2D q)
    {
        double length = p.distance(q);
        double dx = q.getX() - p.getX();
        double dy = q.getY() - p.getY();
        TreeSet<Double> places = new TreeSet<Double>(List.of(0.0, length));
        for (Triangle aTriangle : this.triangles)
        {
            for (int i = 0; i < 3; i++)
            {
                double[] a = aTriangle.corners[i];
                double[] b = aTriangle.corners[(i + 1) % 3];
                double cross = dx * (b[1] - a[1]) - dy * (b[0] - a[0]);
                if (Math.abs(cross) < 1e-9)
                {
                    continue;
                }
                double t = ((a[0] - p.getX()) * (b[1] - a[1]) - (a[1] - p.getY()) * (b[0] - a[0])) / cross;
                double u = ((a[0] - p.getX()) * dy - (a[1] - p.getY()) * dx) / cross;
                if (t > 0 && t < 1 && u >= 0 && u <= 1)
                {
                    places.add(t * length);
                }
            }
        }
        List<double[]> profile = new ArrayList<double[]>();
        for (double aPlace : places)
        {
            double share = length < 1e-9 ? 0 : aPlace / length;
            if (profile.isEmpty() || aPlace - profile.get(profile.size() - 1)[0] > 1 || aPlace == length)
            {
                addTo(profile, new double[] { aPlace, getHeight(new Point2D.Double(p.getX() + share * dx, p.getY() + share * dy)) });
            }
        }
        return profile;
    }

    /**
     * Adds a point to a profile, the former one left out when it lies on the way
     */
    private void addTo(List<double[]> profile, double[] point)
    {
        int size = profile.size();
        if (size > 1)
        {
            double[] a = profile.get(size - 2);
            double[] b = profile.get(size - 1);
            double straight = a[1] + (point[1] - a[1]) * (b[0] - a[0]) / Math.max(1e-9, point[0] - a[0]);
            if (Math.abs(straight - b[1]) < STRAIGHT)
            {
                profile.remove(size - 1);
            }
        }
        profile.add(point);
    }

    /**
     * A flat piece of the ground
     *
     * @param points {x, y, height}
     * @param normal of its plane, upwards
     * @param isOutline for each point, true if the side starting there belongs to the outline asked for
     */
    record Patch(List<double[]> points, double[] normal, List<Boolean> isOutline)
    {
    }

    /**
     * @return the ground of an area of the plan
     */
    List<Patch> getPatches(Area area)
    {
        return getPatches(area, area);
    }

    /**
     * @param outline whose sides are told by the patches
     * @return the ground of an area of the plan
     */
    List<Patch> getPatches(Area area, Area outline)
    {
        List<Patch> patches = new ArrayList<Patch>();
        Rectangle2D box = area.getBounds2D();
        for (Triangle aTriangle : this.triangles)
        {
            Area part = PlanGeometry.toArea(aTriangle.getOutline());
            if (!part.getBounds2D().intersects(box))
            {
                continue;
            }
            part.intersect(area);
            boolean isWhole = PlanGeometry.getLoops(part).size() == 1 && part.isPolygonal();
            for (List<Point2D> aPart : isWhole && PlanGeometry.isConvex(clockwise(PlanGeometry.getLoops(part).get(0)))
                    ? PlanGeometry.getLoops(part) : PlanGeometry.getConvexParts(part))
            {
                if (Math.abs(PlanGeometry.getSignedArea(aPart)) < 1)
                {
                    continue;
                }
                List<double[]> corners = new ArrayList<double[]>();
                List<Boolean> isOutline = new ArrayList<Boolean>();
                for (int i = 0; i < aPart.size(); i++)
                {
                    Point2D p = aPart.get(i);
                    Point2D q = aPart.get((i + 1) % aPart.size());
                    corners.add(new double[] { p.getX(), p.getY(), aTriangle.getHeight(p.getX(), p.getY()) });
                    isOutline.add(isOnOutline(outline, p, q));
                }
                patches.add(new Patch(corners, aTriangle.getNormal(), isOutline));
            }
        }
        return patches;
    }

    private List<Point2D> clockwise(List<Point2D> loop)
    {
        List<Point2D> result = new ArrayList<Point2D>(loop);
        if (PlanGeometry.getSignedArea(loop) < 0)
        {
            Collections.reverse(result);
        }
        return result;
    }

    private boolean isOnOutline(Area area, Point2D p, Point2D q)
    {
        double length = Math.max(1e-6, p.distance(q));
        double nx = (q.getY() - p.getY()) / length / 2;
        double ny = -(q.getX() - p.getX()) / length / 2;
        // All along: a side cutting the area may go on along its outline
        for (double aShare : new double[] { 0.1, 0.5, 0.9 })
        {
            double x = p.getX() + aShare * (q.getX() - p.getX());
            double y = p.getY() + aShare * (q.getY() - p.getY());
            if (area.contains(x + nx, y + ny) == area.contains(x - nx, y - ny))
            {
                return false;
            }
        }
        return true;
    }

    /**
     * @return the lowest and the highest ground of an area, null where nothing is left of it
     */
    double[] getRange(Area area)
    {
        double[] range = null;
        for (Patch aPatch : getPatches(area))
        {
            for (double[] p : aPatch.points())
            {
                range = range == null ? new double[] { p[2], p[2] } : new double[] { Math.min(range[0], p[2]), Math.max(range[1], p[2]) };
            }
        }
        return range;
    }

    /**
     * @return the lines of the ground at a height
     */
    List<Line2D> getContour(double height)
    {
        List<Line2D> lines = new ArrayList<Line2D>();
        for (Triangle aTriangle : this.triangles)
        {
            List<Point2D> ends = new ArrayList<Point2D>();
            for (int i = 0; i < 3; i++)
            {
                double[] a = aTriangle.corners[i];
                double[] b = aTriangle.corners[(i + 1) % 3];
                if (a[2] < height != b[2] < height)
                {
                    double share = (height - a[2]) / (b[2] - a[2]);
                    ends.add(new Point2D.Double(a[0] + share * (b[0] - a[0]), a[1] + share * (b[1] - a[1])));
                }
            }
            if (ends.size() == 2)
            {
                lines.add(new Line2D.Double(ends.get(0), ends.get(1)));
            }
        }
        return lines;
    }

    private final List<double[]> points = new ArrayList<double[]>();

    /** Where nothing more is told while the boundaries are added */
    private Area taken;

    private final List<Triangle> triangles = new ArrayList<Triangle>();

    /** Always the same ones, so that the same ground is always drawn the same */
    private final Random random = new Random(7);

    /** A level told as near a wall as this gives the ground before it */
    static final double HOUSE_REACH = 150;

    private static final double PLOT_REACH = 50;

    /** Points close enough along the walls and boundaries for the triangles never to go across them */
    private static final double HOUSE_STEP = 200;

    private static final double PLOT_STEP = 400;

    /** The ground goes on beyond the plot */
    private static final double AROUND = 3000;

    private static final double TINY = 0.002;

    private static final double STRAIGHT = 0.05;
}
