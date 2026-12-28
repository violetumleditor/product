package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Area;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A straight face of what is built on a plan, against which a staircase or a terrace may stand: an outside face of the walls, a side
 * of a terrace, the wall of a room
 *
 * @param nx the way it looks at, a unit vector
 */
record PlanFace(Point2D p, Point2D q, double nx, double ny)
{
    /**
     * @return the faces around an area, seen from outside, or from inside it
     */
    static List<PlanFace> around(Area area, boolean isSeenFromInside)
    {
        List<PlanFace> faces = new ArrayList<PlanFace>();
        for (List<Point2D> aLoop : PlanGeometry.getLoops(area))
        {
            List<Point2D> corners = removeStraight(aLoop);
            for (int i = 0; i < corners.size(); i++)
            {
                Point2D p = corners.get(i);
                Point2D q = corners.get((i + 1) % corners.size());
                double length = p.distance(q);
                if (length < 1)
                {
                    continue;
                }
                double nx = (q.getY() - p.getY()) / length;
                double ny = -(q.getX() - p.getX()) / length;
                boolean isIn = area.contains((p.getX() + q.getX()) / 2 + nx, (p.getY() + q.getY()) / 2 + ny);
                double sign = isIn == isSeenFromInside ? 1 : -1;
                faces.add(new PlanFace(p, q, nx * sign, ny * sign));
            }
        }
        return faces;
    }

    private static List<Point2D> removeStraight(List<Point2D> loop)
    {
        List<Point2D> corners = new ArrayList<Point2D>(loop);
        for (int i = 0; i < corners.size() && corners.size() > 3; i++)
        {
            Point2D before = corners.get((i + corners.size() - 1) % corners.size());
            Point2D after = corners.get((i + 1) % corners.size());
            if (corners.get(i).distance(after) < 0.01 || Line2D.ptSegDist(before.getX(), before.getY(), after.getX(), after.getY(), corners.get(i).getX(), corners.get(i).getY()) < 0.05)
            {
                corners.remove(i--);
            }
        }
        return corners.size() < 3 ? Collections.<Point2D> emptyList() : corners;
    }

    /**
     * @return what remains of it where nothing stands right in front of it
     */
    List<PlanFace> getFreeParts(Area obstacles)
    {
        Point2D a = new Point2D.Double(this.p.getX() + this.nx * IN_FRONT, this.p.getY() + this.ny * IN_FRONT);
        Point2D b = new Point2D.Double(this.q.getX() + this.nx * IN_FRONT, this.q.getY() + this.ny * IN_FRONT);
        List<PlanFace> parts = new ArrayList<PlanFace>();
        double length = getLength();
        List<double[]> free = SectionCuts.subtract(List.of(new double[] { 0, 1 }), PlanGeometry.getInsideIntervals(a, b, obstacles));
        for (double[] aPart : free)
        {
            if ((aPart[1] - aPart[0]) * length > MIN_LENGTH)
            {
                parts.add(new PlanFace(getPoint(aPart[0] * length), getPoint(aPart[1] * length), this.nx, this.ny));
            }
        }
        return parts;
    }

    double getLength()
    {
        return this.p.distance(this.q);
    }

    /**
     * @return how far along it a point lies, from its start
     */
    double getAlong(Point2D point)
    {
        double length = getLength();
        return ((point.getX() - this.p.getX()) * (this.q.getX() - this.p.getX()) + (point.getY() - this.p.getY()) * (this.q.getY() - this.p.getY()))
                / length;
    }

    /**
     * @return how far in front of its line a point lies, negative behind it
     */
    double getAhead(Point2D point)
    {
        return (point.getX() - this.p.getX()) * this.nx + (point.getY() - this.p.getY()) * this.ny;
    }

    double getDistance(Point2D point)
    {
        return Line2D.ptSegDist(this.p.getX(), this.p.getY(), this.q.getX(), this.q.getY(), point.getX(), point.getY());
    }

    Point2D getPoint(double along)
    {
        double length = getLength();
        return new Point2D.Double(this.p.getX() + (this.q.getX() - this.p.getX()) * along / length,
                this.p.getY() + (this.q.getY() - this.p.getY()) * along / length);
    }

    /**
     * @return the angle an element standing against it has, its back to it: 0 when it looks down the plan
     */
    double getAngle()
    {
        return PlacedNode.normalize(Math.toDegrees(Math.atan2(-this.nx, this.ny)));
    }

    private static final double IN_FRONT = 2;

    private static final double MIN_LENGTH = 3;
}
