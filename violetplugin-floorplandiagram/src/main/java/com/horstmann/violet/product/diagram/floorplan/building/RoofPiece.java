package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

/**
 * A convex part of a slope, seen from above: its corners on the plan, what each of its sides is, and the plane it lies in
 */
final class RoofPiece
{
    RoofPiece(List<Point2D> points, List<Side> sides, RoofPlane plane, RoofBody body)
    {
        this.points = points;
        this.sides = sides;
        this.plane = plane;
        this.body = body;
    }

    /**
     * What a side of a piece is: the edge of the roof (its overhang included), a ridge, hip or valley, or the seam between two
     * pieces of the same slope, which is not drawn
     */
    enum Side
    {
        BORDER, FOLD, SEAM
    }

    List<Point2D> getPoints()
    {
        return this.points;
    }

    Side getSide(int index)
    {
        return this.sides.get(index);
    }

    RoofPlane getPlane()
    {
        return this.plane;
    }

    RoofBody getBody()
    {
        return this.body;
    }

    double getSurface()
    {
        return this.points.size() < 3 ? 0 : Math.abs(PlanGeometry.getSignedArea(this.points));
    }

    boolean isEmpty()
    {
        return getSurface() < MIN_SURFACE;
    }

    Path2D.Double toPath()
    {
        return PlanGeometry.toPath(this.points);
    }

    /**
     * @return the same without the noise of the arithmetic: joined to others, the sides they share really are the same ones
     */
    Path2D.Double toCleanPath()
    {
        List<Point2D> cleaned = new ArrayList<Point2D>();
        this.points.forEach(p -> cleaned.add(PlanGeometry.clean(p)));
        return PlanGeometry.toPath(cleaned);
    }

    boolean contains(double x, double y)
    {
        double sign = Math.signum(PlanGeometry.getSignedArea(this.points));
        for (int i = 0; i < this.points.size(); i++)
        {
            Point2D p = this.points.get(i);
            Point2D q = this.points.get((i + 1) % this.points.size());
            double cross = (q.getX() - p.getX()) * (y - p.getY()) - (q.getY() - p.getY()) * (x - p.getX());
            if (cross * sign < -1e-6)
            {
                return false;
            }
        }
        return true;
    }

    /**
     * @param half {a, b, c}: the half-plane a x + b y + c &gt;= 0
     * @param cutSide what the new side is, along the cut
     * @return the part of this piece inside the half-plane
     */
    RoofPiece clip(double[] half, Side cutSide)
    {
        List<Point2D> newPoints = new ArrayList<Point2D>();
        List<Side> newSides = new ArrayList<Side>();
        int size = this.points.size();
        double scale = Math.max(1e-12, Math.hypot(half[0], half[1]));
        for (int i = 0; i < size; i++)
        {
            Point2D p = this.points.get(i);
            Point2D q = this.points.get((i + 1) % size);
            double dp = (half[0] * p.getX() + half[1] * p.getY() + half[2]) / scale;
            double dq = (half[0] * q.getX() + half[1] * q.getY() + half[2]) / scale;
            boolean isInside = dp >= -EPSILON;
            boolean isNextInside = dq >= -EPSILON;
            if (isInside)
            {
                newPoints.add(p);
                // Leaving right at this point: the cut begins here
                newSides.add(isNextInside || dp > EPSILON ? this.sides.get(i) : cutSide);
            }
            if (isInside != isNextInside && Math.abs(dp) > EPSILON && Math.abs(dq) > EPSILON)
            {
                double t = dp / (dp - dq);
                newPoints.add(new Point2D.Double(p.getX() + (q.getX() - p.getX()) * t, p.getY() + (q.getY() - p.getY()) * t));
                newSides.add(isInside ? cutSide : this.sides.get(i));
            }
        }
        return new RoofPiece(newPoints, newSides, this.plane, this.body);
    }

    /**
     * @param halves the half-planes whose common part hides this piece
     * @return what is left of it, in convex parts
     */
    List<RoofPiece> subtract(List<double[]> halves)
    {
        List<RoofPiece> left = new ArrayList<RoofPiece>();
        RoofPiece hidden = this;
        for (double[] aHalf : halves)
        {
            hidden = hidden.clip(aHalf, Side.FOLD);
            if (hidden.isEmpty())
            {
                left.add(this);
                return left;
            }
        }
        RoofPiece rest = this;
        for (double[] aHalf : halves)
        {
            RoofPiece outside = rest.clip(new double[] { -aHalf[0], -aHalf[1], -aHalf[2] }, Side.SEAM);
            if (!outside.isEmpty())
            {
                left.add(outside.markFold(aHalf, hidden));
                rest = rest.clip(aHalf, Side.SEAM);
            }
        }
        return left;
    }

    /**
     * The side cut along a half-plane touches the hidden part on some length only: there it is a fold, a seam elsewhere
     */
    private RoofPiece markFold(double[] half, RoofPiece hidden)
    {
        double scale = Math.max(1e-12, Math.hypot(half[0], half[1]));
        double dx = -half[1] / scale;
        double dy = half[0] / scale;
        double from = Double.MAX_VALUE;
        double to = -Double.MAX_VALUE;
        for (Point2D p : hidden.points)
        {
            if (Math.abs(half[0] * p.getX() + half[1] * p.getY() + half[2]) / scale < 1e-3)
            {
                from = Math.min(from, p.getX() * dx + p.getY() * dy);
                to = Math.max(to, p.getX() * dx + p.getY() * dy);
            }
        }
        if (to - from < 1e-3)
        {
            return this;
        }
        List<Point2D> newPoints = new ArrayList<Point2D>();
        List<Side> newSides = new ArrayList<Side>();
        for (int i = 0; i < this.points.size(); i++)
        {
            Point2D p = this.points.get(i);
            Point2D q = this.points.get((i + 1) % this.points.size());
            newPoints.add(p);
            if (this.sides.get(i) != Side.SEAM || Math.abs(half[0] * p.getX() + half[1] * p.getY() + half[2]) / scale > 1e-3
                    || Math.abs(half[0] * q.getX() + half[1] * q.getY() + half[2]) / scale > 1e-3)
            {
                newSides.add(this.sides.get(i));
                continue;
            }
            double tp = p.getX() * dx + p.getY() * dy;
            double tq = q.getX() * dx + q.getY() * dy;
            double direction = Math.signum(tq - tp);
            double first = direction > 0 ? Math.max(tp, from) : Math.min(tp, to);
            double last = direction > 0 ? Math.min(tq, to) : Math.max(tq, from);
            if ((last - first) * direction < 1e-3)
            {
                newSides.add(Side.SEAM);
                continue;
            }
            if (Math.abs(first - tp) > 1e-3)
            {
                newSides.add(Side.SEAM);
                newPoints.add(new Point2D.Double(p.getX() + dx * (first - tp), p.getY() + dy * (first - tp)));
            }
            newSides.add(Side.FOLD);
            if (Math.abs(last - tq) > 1e-3)
            {
                newPoints.add(new Point2D.Double(p.getX() + dx * (last - tp), p.getY() + dy * (last - tp)));
                newSides.add(Side.SEAM);
            }
        }
        return new RoofPiece(newPoints, newSides, this.plane, this.body);
    }

    private final List<Point2D> points;

    private final List<Side> sides;

    private final RoofPlane plane;

    private final RoofBody body;

    private static final double EPSILON = 1e-6;

    /** Smaller than this (cm²), a piece is only the noise of the arithmetic */
    private static final double MIN_SURFACE = 1;
}
