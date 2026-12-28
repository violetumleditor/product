package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Color;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

import com.horstmann.violet.product.diagram.abstracts.node.INode;

/**
 * A flat convex face of the building seen in volume: its corners {x, y, altitude}, which of its sides are drawn as lines, its color
 * and what is painted on it (a window, a door)
 */
final class VolumeFace
{
    /**
     * @param points its corners, in order
     * @param outlined for each corner, true if the side from it to the next one is drawn
     * @param normal unit vector, outside of the building
     */
    VolumeFace(List<double[]> points, List<Boolean> outlined, double[] normal, Color color)
    {
        this.points = points;
        this.outlined = outlined;
        this.normal = normal;
        this.color = color;
        this.offset = points.isEmpty() ? 0 : -dot(normal, points.get(0));
    }

    List<double[]> getPoints()
    {
        return this.points;
    }

    boolean isOutlined(int side)
    {
        return this.outlined.get(side);
    }

    double[] getNormal()
    {
        return this.normal;
    }

    Color getColor()
    {
        return this.color;
    }

    List<VolumeFace> getDecals()
    {
        return this.decals;
    }

    /**
     * @return the plan it is made from: a level, or the roofs; null if none
     */
    PlanSheet getPlan()
    {
        return this.plan;
    }

    void setPlan(PlanSheet newValue)
    {
        this.plan = newValue;
    }

    /**
     * @return the element of the plans it shows, null if none
     */
    INode getNode()
    {
        return this.node;
    }

    void setNode(INode newValue)
    {
        this.node = newValue;
    }

    /**
     * Shows what covers it
     *
     * @param newSlope of the roof it lies in, null for a wall
     */
    void setCovering(SurfacePattern newCovering, RoofPlane newSlope)
    {
        this.covering = newCovering;
        this.slope = newSlope;
    }

    void copyCovering(VolumeFace face)
    {
        setCovering(face.covering, face.slope);
    }

    /**
     * @return what covers it, null if nothing is to be told
     */
    SurfacePattern getCovering()
    {
        return this.covering;
    }

    /**
     * @param detail see {@link SurfacePattern#getDetail(double)}
     * @return the lines of its tiles, two points each, computed once for each size of them
     */
    List<double[][]> getTiles(SurfacePattern.Detail detail)
    {
        if (this.covering == null || detail == null)
        {
            return List.of();
        }
        if (this.tiles == null || !detail.equals(this.tilesDetail))
        {
            if (this.slope == null)
            {
                this.tiles = createWallLines(detail);
                this.tilesDetail = detail;
                return this.tiles;
            }
            List<Point2D> corners = new ArrayList<Point2D>();
            this.points.forEach(p -> corners.add(new Point2D.Double(p[0], p[1])));
            List<double[][]> lines = new ArrayList<double[][]>();
            for (RoofPattern.Line aLine : new RoofPattern(this.covering).createLines(corners, this.slope.a(), this.slope.b(), detail))
            {
                lines.add(new double[][] { { aLine.x1(), aLine.y1(), this.slope.getTop(aLine.x1(), aLine.y1()) },
                        { aLine.x2(), aLine.y2(), this.slope.getTop(aLine.x2(), aLine.y2()) } });
            }
            this.tiles = lines;
            this.tilesDetail = detail;
        }
        return this.tiles;
    }

    /**
     * @return true for a wall, whatever covers it
     */
    boolean isWall()
    {
        return this.covering != null && this.slope == null;
    }

    private List<double[][]> createWallLines(SurfacePattern.Detail detail)
    {
        double[] n = this.normal;
        List<Point2D> corners = new ArrayList<Point2D>();
        this.points.forEach(p -> corners.add(new Point2D.Double(-p[0] * n[1] + p[1] * n[0], p[2])));
        double ahead = dot(n, this.points.get(0));
        List<double[][]> lines = new ArrayList<double[][]>();
        for (RoofPattern.Line aLine : new RoofPattern(this.covering).createLinesOnWall(corners, detail))
        {
            lines.add(new double[][] { { n[0] * ahead - n[1] * aLine.x1(), n[1] * ahead + n[0] * aLine.x1(), aLine.y1() },
                    { n[0] * ahead - n[1] * aLine.x2(), n[1] * ahead + n[0] * aLine.x2(), aLine.y2() } });
        }
        return lines;
    }

    void addDecal(VolumeFace decal)
    {
        if (decal.points.size() > 2)
        {
            this.decals.add(decal);
        }
    }

    /**
     * @return what is seen through it, the farthest first, where it is a hole in the wall it is painted on; only its part seen through
     *         this hole is drawn. Empty for the others
     */
    List<VolumeFace> getInside()
    {
        return this.inside;
    }

    void setInside(List<VolumeFace> newValue)
    {
        this.inside = newValue;
    }

    /**
     * @return how far a point lies in front of the plane of this face, in cm; negative behind it
     */
    double getDistance(double[] point)
    {
        return dot(this.normal, point) + this.offset;
    }

    /**
     * @return -1 if the face lies behind the plane of this one, 1 in front of it, 0 in it, 2 if it crosses it
     */
    int getSide(VolumeFace face)
    {
        boolean isInFront = false;
        boolean isBehind = false;
        for (double[] p : face.points)
        {
            double distance = getDistance(p);
            isInFront |= distance > EPSILON;
            isBehind |= distance < -EPSILON;
        }
        return isInFront ? isBehind ? 2 : 1 : isBehind ? -1 : 0;
    }

    /**
     * @param planeNormal of a plane
     * @param planeOffset of this plane: normal . p + offset = 0
     * @return the part of this face on the side the normal points to, with what is painted on it; without corner if there is none
     */
    VolumeFace clip(double[] planeNormal, double planeOffset)
    {
        List<double[]> newPoints = new ArrayList<double[]>();
        List<Boolean> newOutlined = new ArrayList<Boolean>();
        int size = this.points.size();
        for (int i = 0; i < size; i++)
        {
            double[] p = this.points.get(i);
            double[] q = this.points.get((i + 1) % size);
            double dp = dot(planeNormal, p) + planeOffset;
            double dq = dot(planeNormal, q) + planeOffset;
            if (dp >= -EPSILON)
            {
                newPoints.add(p);
                newOutlined.add((dq >= -EPSILON || dp > EPSILON) && this.outlined.get(i));
            }
            if ((dp > EPSILON && dq < -EPSILON) || (dp < -EPSILON && dq > EPSILON))
            {
                double t = dp / (dp - dq);
                newPoints.add(new double[] { p[0] + (q[0] - p[0]) * t, p[1] + (q[1] - p[1]) * t, p[2] + (q[2] - p[2]) * t });
                newOutlined.add(dp < 0 && this.outlined.get(i));
            }
        }
        VolumeFace clipped = new VolumeFace(newPoints.size() < 3 ? new ArrayList<double[]>() : newPoints, newOutlined, this.normal, this.color);
        clipped.plan = this.plan;
        clipped.node = this.node;
        clipped.setCovering(this.covering, this.slope);
        clipped.inside = this.inside;
        for (VolumeFace aDecal : this.decals)
        {
            clipped.addDecal(aDecal.clip(planeNormal, planeOffset));
        }
        return clipped;
    }

    /**
     * @param others faces, this one may be among them
     * @return this face, its sides drawn as lines only where none of the others goes on beyond them in the same plane
     */
    VolumeFace joinTo(List<VolumeFace> others)
    {
        List<VolumeFace> neighbors = new ArrayList<VolumeFace>();
        for (VolumeFace aFace : others)
        {
            if (aFace != this && aFace.color.equals(this.color) && dot(this.normal, aFace.normal) > 0.9999 && getSide(aFace) == 0)
            {
                neighbors.add(aFace);
            }
        }
        List<double[]> newPoints = new ArrayList<double[]>();
        List<Boolean> newOutlined = new ArrayList<Boolean>();
        for (int i = 0; i < this.points.size(); i++)
        {
            double[] p = this.points.get(i);
            double[] q = this.points.get((i + 1) % this.points.size());
            double[] outward = getOutward(i);
            if (outward == null)
            {
                continue; // no side: both corners are the same
            }
            double[] a = move(p, outward, BEYOND);
            double[] b = move(q, outward, BEYOND);
            List<double[]> covered = new ArrayList<double[]>();
            TreeSet<Double> cuts = new TreeSet<Double>(List.of(0.0, 1.0));
            for (VolumeFace aNeighbor : neighbors)
            {
                double[] interval = aNeighbor.getInterval(a, b);
                if (interval != null)
                {
                    covered.add(interval);
                    cuts.add(interval[0]);
                    cuts.add(interval[1]);
                }
            }
            double from = 0;
            for (double to : cuts.tailSet(0.0, false))
            {
                double middle = (from + to) / 2;
                newPoints.add(move(p, new double[] { q[0] - p[0], q[1] - p[1], q[2] - p[2] }, from));
                newOutlined.add(this.outlined.get(i) && covered.stream().noneMatch(c -> c[0] <= middle && middle <= c[1]));
                from = to;
            }
        }
        VolumeFace joined = new VolumeFace(newPoints, newOutlined, this.normal, this.color);
        joined.plan = this.plan;
        joined.node = this.node;
        joined.setCovering(this.covering, this.slope);
        joined.inside = this.inside;
        this.decals.forEach(joined::addDecal);
        return joined;
    }

    /**
     * @return the unit vector leaving the face across one of its sides, in its plane; null if the side has no length
     */
    private double[] getOutward(int side)
    {
        double[] p = this.points.get(side);
        double[] q = this.points.get((side + 1) % this.points.size());
        double[] d = { q[0] - p[0], q[1] - p[1], q[2] - p[2] };
        double length = Math.sqrt(dot(d, d));
        if (length < EPSILON)
        {
            return null;
        }
        double[] n = this.normal;
        double[] across = { (d[1] * n[2] - d[2] * n[1]) / length, (d[2] * n[0] - d[0] * n[2]) / length, (d[0] * n[1] - d[1] * n[0]) / length };
        double inside = 0;
        for (double[] aPoint : this.points)
        {
            inside += dot(across, aPoint) - dot(across, p);
        }
        return inside > 0 ? new double[] { -across[0], -across[1], -across[2] } : across;
    }

    /**
     * @return the part {from, to} of a segment of the plane of this face lying in it, as fractions of its length; null if there is none
     */
    private double[] getInterval(double[] a, double[] b)
    {
        double from = 0;
        double to = 1;
        for (int i = 0; i < this.points.size(); i++)
        {
            double[] outward = getOutward(i);
            if (outward == null)
            {
                continue;
            }
            double reach = dot(outward, this.points.get(i)) + EPSILON;
            double da = dot(outward, a) - reach;
            double db = dot(outward, b) - reach;
            if (da > 0 && db > 0)
            {
                return null;
            }
            if (da > 0)
            {
                from = Math.max(from, da / (da - db));
            }
            else if (db > 0)
            {
                to = Math.min(to, da / (da - db));
            }
        }
        return to - from > 1e-6 ? new double[] { from, to } : null;
    }

    private static double[] move(double[] p, double[] direction, double distance)
    {
        return new double[] { p[0] + direction[0] * distance, p[1] + direction[1] * distance, p[2] + direction[2] * distance };
    }

    /**
     * @return the parts of a face in front of the plane of this one and behind it
     */
    VolumeFace[] split(VolumeFace face)
    {
        return new VolumeFace[] { face.clip(this.normal, this.offset),
                face.clip(new double[] { -this.normal[0], -this.normal[1], -this.normal[2] }, -this.offset) };
    }

    private static double dot(double[] u, double[] v)
    {
        return u[0] * v[0] + u[1] * v[1] + u[2] * v[2];
    }

    private final List<double[]> points;

    private final List<Boolean> outlined;

    private final double[] normal;

    private final double offset;

    private final Color color;

    private PlanSheet plan;

    private INode node;

    private SurfacePattern covering;

    /** The slope the tiles lie on */
    private RoofPlane slope;

    private List<double[][]> tiles;

    private SurfacePattern.Detail tilesDetail;

    private List<VolumeFace> inside = List.of();

    private final List<VolumeFace> decals = new ArrayList<VolumeFace>();

    /** Closer than this to a plane (cm), a point lies in it */
    private static final double EPSILON = 0.05;

    /** How far beyond a side (cm) another face is looked for */
    private static final double BEYOND = 0.3;
}
