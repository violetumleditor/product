package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

/**
 * The tiles, slates or sheets of a slope, as lines on the plan: the rows at the same heights on every slope of the roof, so that they
 * meet at the hips and valleys as they do on a real one. Whatever draws the slope (the plan, a facade, the volume) places these lines
 * its own way.
 */
final class RoofPattern
{
    /**
     * A line of the plan, from a point to another
     */
    record Line(double x1, double y1, double x2, double y2)
    {
    }

    RoofPattern(SurfacePattern covering)
    {
        this.covering = covering;
    }

    /**
     * @param corners a convex part of a slope, seen from above
     * @param a how much the slope rises along x, 1 for 100 %
     * @param b how much it rises along y
     */
    List<Line> createLines(List<Point2D> corners, double a, double b, SurfacePattern.Detail detail)
    {
        double slope = Math.hypot(a, b);
        // On the plan, a row is as much shorter as the slope is steep
        return slope < MIN_SLOPE ? List.of() : createLines(corners, new double[] { a / slope, b / slope }, 1 / Math.sqrt(1 + slope * slope), detail);
    }

    /**
     * @param corners a convex part of a wall, seen from the front, the altitudes going up
     */
    List<Line> createLinesOnWall(List<Point2D> corners, SurfacePattern.Detail detail)
    {
        return createLines(corners, new double[] { 0, 1 }, 1, detail);
    }

    private List<Line> createLines(List<Point2D> corners, double[] upwards, double flat, SurfacePattern.Detail detail)
    {
        List<Line> lines = new ArrayList<Line>();
        if (corners.size() < 3)
        {
            return lines;
        }
        double row = this.covering.getRow() * detail.rough() * flat;
        double joint = this.covering.getJoint() * detail.rough();
        double upX = upwards[0];
        double upY = upwards[1];
        double lowest = Double.MAX_VALUE;
        double highest = -Double.MAX_VALUE;
        double from = Double.MAX_VALUE;
        double to = -Double.MAX_VALUE;
        for (Point2D p : corners)
        {
            double up = p.getX() * upX + p.getY() * upY;
            double along = p.getX() * -upY + p.getY() * upX;
            lowest = Math.min(lowest, up);
            highest = Math.max(highest, up);
            from = Math.min(from, along);
            to = Math.max(to, along);
        }
        for (long i = row > 0 ? (long) Math.ceil(lowest / row) : 1; row > 0 && (i - 1) * row < highest; i++)
        {
            if (detail.isRound())
            {
                addRoundEdges(lines, corners, new double[] { upX, upY }, i * row, new double[] { from, to }, joint, row);
            }
            else
            {
                addLine(lines, corners, new Point2D.Double(upX * i * row - upY * (from - 1), upY * i * row + upX * (from - 1)),
                        new Point2D.Double(upX * i * row - upY * (to + 1), upY * i * row + upX * (to + 1)));
            }
        }
        if (joint > 0)
        {
            boolean isStaggered = this.covering.isStaggered() && row > 0;
            long first = isStaggered ? (long) Math.floor(lowest / row) : 0;
            long last = isStaggered ? (long) Math.floor(highest / row) : 0;
            for (long i = first; i <= last; i++)
            {
                double bottom = isStaggered ? i * row : lowest - 1;
                double top = isStaggered ? bottom + row : highest + 1;
                double shift = isStaggered && Math.floorMod(i, 2L) == 1 ? joint / 2 : 0;
                for (long j = (long) Math.ceil((from - shift) / joint); j * joint + shift < to; j++)
                {
                    double along = j * joint + shift;
                    addLine(lines, corners, new Point2D.Double(upX * bottom - upY * along, upY * bottom + upX * along),
                            new Point2D.Double(upX * top - upY * along, upY * top + upX * along));
                }
            }
        }
        return lines;
    }

    /**
     * Adds the lower edges of a row of tiles, each one an arc
     *
     * @param place of the row up the slope
     * @param range along the row
     */
    private void addRoundEdges(List<Line> lines, List<Point2D> corners, double[] up, double place, double[] range, double joint, double row)
    {
        for (long j = (long) Math.floor(range[0] / joint); j * joint < range[1]; j++)
        {
            Point2D last = null;
            for (int k = 0; k <= ARC_STEPS; k++)
            {
                double share = (double) k / ARC_STEPS;
                double along = (j + share) * joint;
                double height = place - 4 * share * (1 - share) * row * ROUNDNESS;
                Point2D p = new Point2D.Double(up[0] * height - up[1] * along, up[1] * height + up[0] * along);
                if (last != null)
                {
                    addLine(lines, corners, last, p);
                }
                last = p;
            }
        }
    }

    /**
     * Adds the part of a line lying inside the corners
     */
    private void addLine(List<Line> lines, List<Point2D> corners, Point2D p, Point2D q)
    {
        double sign = Math.signum(PlanGeometry.getSignedArea(corners));
        double from = 0;
        double to = 1;
        for (int i = 0; i < corners.size(); i++)
        {
            Point2D c = corners.get(i);
            Point2D d = corners.get((i + 1) % corners.size());
            double nx = -(d.getY() - c.getY()) * sign;
            double ny = (d.getX() - c.getX()) * sign;
            double insideP = (p.getX() - c.getX()) * nx + (p.getY() - c.getY()) * ny;
            double insideQ = (q.getX() - c.getX()) * nx + (q.getY() - c.getY()) * ny;
            if (insideP < 0 && insideQ < 0)
            {
                return;
            }
            if (insideP < 0)
            {
                from = Math.max(from, insideP / (insideP - insideQ));
            }
            else if (insideQ < 0)
            {
                to = Math.min(to, insideP / (insideP - insideQ));
            }
        }
        if (to > from)
        {
            double dx = q.getX() - p.getX();
            double dy = q.getY() - p.getY();
            lines.add(new Line(p.getX() + dx * from, p.getY() + dy * from, p.getX() + dx * to, p.getY() + dy * to));
        }
    }

    private final SurfacePattern covering;

    private static final double MIN_SLOPE = 1e-6;

    private static final int ARC_STEPS = 4;

    /** How far down the edge of a tile goes in its middle, compared with its length */
    private static final double ROUNDNESS = 0.22;
}
