package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The underside of the roofs above a part of a wall, as pieces of straight lines: an opening stays below each of them where it lies,
 * a little space being kept between its head and the roof, where the rafters lie
 */
final class RoofOverWall
{
    /**
     * @param roofs those above this wall
     * @param faces the part of each face of the wall, from its first side to its second one
     */
    RoofOverWall(RoofModel model, List<RoofBody> roofs, List<Point2D[]> faces)
    {
        for (Point2D[] aFace : faces)
        {
            for (RoofModel.Span aSpan : model.getSpans(roofs, aFace[0], aFace[1]))
            {
                double slope = (aSpan.undersideTo() - aSpan.undersideFrom()) / Math.max(1e-9, aSpan.to() - aSpan.from());
                double lift = -GAP * Math.sqrt(1 + slope * slope);
                this.lines.add(new double[] { slope, aSpan.undersideFrom() - slope * aSpan.from() + lift, aSpan.from(), aSpan.to() });
                this.highest = Math.max(this.highest, Math.max(aSpan.undersideFrom(), aSpan.undersideTo()) + lift);
            }
        }
    }

    boolean isEmpty()
    {
        return this.lines.isEmpty();
    }

    /**
     * Cuts an opening along the roofs, only where it would go into them: the slope of a gable starting above a door says nothing of
     * the roof beside it, nor of a door that stays below (user's report, 2026-12-27)
     *
     * @param shape convex, x from its first side, y upwards from its bottom
     * @param bottom the altitude of its bottom
     * @return what is left, convex too
     */
    List<Point2D> cut(List<Point2D> shape, double bottom)
    {
        List<double[]> flattestFirst = new ArrayList<double[]>(this.lines);
        flattestFirst.sort(Comparator.comparingDouble(aLine -> Math.abs(aLine[0])));
        List<Point2D> left = shape;
        for (double[] aLine : flattestFirst)
        {
            double[] below = { aLine[0], -1, aLine[1] - bottom };
            List<Point2D> part = PlanGeometry.clip(PlanGeometry.clip(left, new double[] { 1, 0, -aLine[2] }), new double[] { -1, 0, aLine[3] });
            if (part.stream().anyMatch(p -> below[0] * p.getX() + below[1] * p.getY() + below[2] < -TOUCHING))
            {
                left = PlanGeometry.clip(left, below);
            }
        }
        return left;
    }

    /**
     * @return for each line its slope along the wall, its altitude at the first side, already below the roof by the space kept, and
     *         the part of the wall it lies above
     */
    List<double[]> getLines()
    {
        return this.lines;
    }

    /**
     * @return the altitude an opening may reach
     */
    double getHighest()
    {
        return this.highest;
    }

    /**
     * @return the altitude an opening may reach at a distance from its first side
     */
    double getAltitude(double x)
    {
        return this.lines.stream().filter(aLine -> x >= aLine[2] - TOUCHING && x <= aLine[3] + TOUCHING).mapToDouble(aLine -> aLine[0] * x + aLine[1]).min().orElse(Double.POSITIVE_INFINITY);
    }

    private final List<double[]> lines = new ArrayList<double[]>();

    private double highest = -Double.MAX_VALUE;

    /** Nearer than this, in cm, an opening only touches the roof */
    private static final double TOUCHING = 0.01;

    /** Between the head of an opening and the roof, across it, in cm */
    static final double GAP = 12;
}
