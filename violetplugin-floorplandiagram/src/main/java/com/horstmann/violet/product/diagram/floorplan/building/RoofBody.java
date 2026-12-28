package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

/**
 * A simple roof, or the roof of a dormer: slopes rising from the sides of a convex outline and cutting each other, so that the roof
 * lies at each point at the lowest of its planes. Any other roof is made of several of them, at each point the highest one.
 */
final class RoofBody
{
    /**
     * @param halves its outline with its overhangs: the half-planes {a, b, c}, a x + b y + c &gt;= 0, it is the common part of
     * @param gables true for each half-plane along which the wall rises up to the roof
     */
    RoofBody(RoofNode roof, RoofElementNode dormer, List<double[]> halves, List<Boolean> gables, List<RoofPlane> planes, double parapet)
    {
        this.roof = roof;
        this.dormer = dormer;
        this.halves = halves;
        this.gables = gables;
        this.planes = planes;
        this.parapet = parapet;
        this.cuts = new double[halves.size()];
        List<Point2D> points = new ArrayList<Point2D>(List.of(new Point2D.Double(-FAR, -FAR), new Point2D.Double(FAR, -FAR),
                new Point2D.Double(FAR, FAR), new Point2D.Double(-FAR, FAR)));
        List<RoofPiece.Side> sides = new ArrayList<RoofPiece.Side>();
        for (int i = 0; i < points.size(); i++)
        {
            sides.add(RoofPiece.Side.BORDER);
        }
        RoofPiece whole = new RoofPiece(points, sides, planes.get(0), this);
        for (double[] aHalf : halves)
        {
            whole = whole.clip(aHalf, RoofPiece.Side.BORDER);
        }
        this.domain = whole;
    }

    /**
     * @param side one of its sides
     * @param distance in cm, from the edge of this side
     * @return the same roof, stopped before this side
     */
    RoofBody stopBefore(int side, double distance)
    {
        List<double[]> newHalves = new ArrayList<double[]>(this.halves);
        double[] half = this.halves.get(side);
        newHalves.set(side, new double[] { half[0], half[1], half[2] - distance });
        RoofBody stopped = new RoofBody(this.roof, this.dormer, newHalves, this.gables, this.planes, this.parapet);
        System.arraycopy(this.cuts, 0, stopped.cuts, 0, this.cuts.length);
        stopped.cuts[side] += distance;
        return stopped;
    }

    RoofNode getRoof()
    {
        return this.roof;
    }

    /**
     * @return what covers a slope of it: metal sheets follow the arc of a rounded dormer
     */
    RoofCovering getCovering(RoofPlane plane)
    {
        boolean isArched = this.dormer != null && this.dormer.getForm() == DormerKind.ARCHED;
        return isArched ? RoofCovering.METAL : this.roof.getCovering(plane);
    }

    /**
     * @return the dormer it covers, null for a roof
     */
    RoofElementNode getDormer()
    {
        return this.dormer;
    }

    List<RoofPlane> getPlanes()
    {
        return this.planes;
    }

    List<double[]> getHalves()
    {
        return this.halves;
    }

    double getParapet()
    {
        return this.parapet;
    }

    /**
     * @return all it covers, with its overhangs
     */
    RoofPiece getDomain()
    {
        return this.domain;
    }

    boolean contains(double x, double y)
    {
        for (double[] aHalf : this.halves)
        {
            if (aHalf[0] * x + aHalf[1] * y + aHalf[2] < -1e-6)
            {
                return false;
            }
        }
        return true;
    }

    /**
     * @return the plane the roof lies in at a point: the lowest one
     */
    RoofPlane getPlaneAt(double x, double y)
    {
        RoofPlane lowest = this.planes.get(0);
        for (RoofPlane aPlane : this.planes)
        {
            lowest = aPlane.getTop(x, y) < lowest.getTop(x, y) ? aPlane : lowest;
        }
        return lowest;
    }

    double getUnderside(double x, double y)
    {
        double lowest = Double.MAX_VALUE;
        for (RoofPlane aPlane : this.planes)
        {
            lowest = Math.min(lowest, aPlane.getUnderside(x, y));
        }
        return lowest;
    }

    double getTop(double x, double y)
    {
        double lowest = Double.MAX_VALUE;
        for (RoofPlane aPlane : this.planes)
        {
            lowest = Math.min(lowest, aPlane.getTop(x, y));
        }
        return lowest;
    }

    /**
     * @return true if the side of this roof nearest to the point is a gable, whose wall rises up to the roof
     */
    boolean isNearGable(double x, double y)
    {
        double nearest = Double.MAX_VALUE;
        boolean isGable = false;
        for (int i = 0; i < this.gables.size(); i++)
        {
            double[] half = this.halves.get(i);
            double distance = half[0] * x + half[1] * y + half[2] + this.cuts[i] - this.overhangs(i);
            if (distance < nearest)
            {
                nearest = distance;
                isGable = this.gables.get(i);
            }
        }
        return isGable;
    }

    private double overhangs(int side)
    {
        return this.dormer != null ? 0 : this.roof.getSides().get(side).overhang();
    }

    /**
     * @return its slopes seen from above, without what other roofs hide of them
     */
    List<RoofPiece> createPieces()
    {
        List<RoofPiece> pieces = new ArrayList<RoofPiece>();
        for (int i = 0; i < this.planes.size(); i++)
        {
            RoofPlane plane = this.planes.get(i);
            RoofPiece piece = new RoofPiece(this.domain.getPoints(), getSides(this.domain), plane, this);
            for (int j = 0; j < this.planes.size() && !piece.isEmpty(); j++)
            {
                RoofPlane other = this.planes.get(j);
                if (i == j)
                {
                    continue;
                }
                if (plane.isSame(other))
                {
                    piece = j < i ? new RoofPiece(List.of(), List.of(), plane, this) : piece;
                    continue;
                }
                piece = piece.clip(getDifference(other, plane, 0), RoofPiece.Side.FOLD);
            }
            if (!piece.isEmpty())
            {
                pieces.add(piece);
            }
        }
        return this.parapet > 0 ? addParapet(pieces) : pieces;
    }

    private List<RoofPiece.Side> getSides(RoofPiece piece)
    {
        List<RoofPiece.Side> sides = new ArrayList<RoofPiece.Side>();
        for (int i = 0; i < piece.getPoints().size(); i++)
        {
            sides.add(piece.getSide(i));
        }
        return sides;
    }

    /**
     * Raises a strip along each side of a flat roof
     */
    private List<RoofPiece> addParapet(List<RoofPiece> pieces)
    {
        List<RoofPiece> all = new ArrayList<RoofPiece>();
        for (RoofPiece aPiece : pieces)
        {
            RoofPiece rest = aPiece;
            RoofPlane plane = aPiece.getPlane();
            RoofPlane raised = new RoofPlane(plane.a(), plane.b(), plane.c(), plane.lift() + this.parapet);
            for (double[] aHalf : this.halves)
            {
                RoofPiece strip = rest.clip(new double[] { -aHalf[0], -aHalf[1], PARAPET_WIDTH - aHalf[2] }, RoofPiece.Side.FOLD);
                if (!strip.isEmpty())
                {
                    all.add(new RoofPiece(strip.getPoints(), getSides(strip), raised, this));
                }
                rest = rest.clip(new double[] { aHalf[0], aHalf[1], aHalf[2] - PARAPET_WIDTH }, RoofPiece.Side.FOLD);
            }
            if (!rest.isEmpty())
            {
                all.add(rest);
            }
        }
        return all;
    }

    /**
     * @param plane of a slope of another roof
     * @param isBefore true if this roof wins where both lie at the same height
     * @return the half-planes whose common part this roof hides of that slope
     */
    List<double[]> getHiding(RoofPlane plane, boolean isBefore)
    {
        List<double[]> hiding = new ArrayList<double[]>(this.halves);
        for (RoofPlane aPlane : this.planes)
        {
            hiding.add(getDifference(aPlane, plane, isBefore ? TIE : -TIE));
        }
        return hiding;
    }

    /**
     * @return the half-plane where the first plane lies above the second one by more than -margin
     */
    private double[] getDifference(RoofPlane first, RoofPlane second, double margin)
    {
        double a = first.a() - second.a();
        double b = first.b() - second.b();
        double c = first.c() + first.lift() - second.c() - second.lift() + margin;
        if (Math.hypot(a, b) < 1e-9)
        {
            // Parallel: everywhere, or nowhere
            return new double[] { 0, 0, c >= 0 ? 1 : -1 };
        }
        return new double[] { a, b, c };
    }

    private final RoofNode roof;

    private final RoofElementNode dormer;

    private final List<double[]> halves;

    private final List<Boolean> gables;

    private final List<RoofPlane> planes;

    private final double parapet;

    /** How far before its edge each side is stopped, in cm */
    private final double[] cuts;

    private final RoofPiece domain;

    static final double PARAPET_WIDTH = 20;

    private static final double FAR = 1e6;

    private static final double TIE = 0.01;
}
