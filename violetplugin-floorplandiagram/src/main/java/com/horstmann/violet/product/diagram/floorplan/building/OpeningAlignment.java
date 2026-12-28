package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * How an opening lines up with those of the parallel walls, in front of it or on the level shown in shadow: by their middles, else
 * by their sides
 */
public class OpeningAlignment
{
    public OpeningAlignment(OpeningNode opening, Collection<OpeningNode> others)
    {
        this.opening = opening;
        WallNode wall = opening.getWall();
        if (wall == null)
        {
            return;
        }
        for (OpeningNode anOther : others)
        {
            WallNode otherWall = anOther.getWall();
            if (anOther != opening && otherWall != null && otherWall != wall && isParallel(wall, otherWall))
            {
                this.others.add(anOther);
            }
        }
    }

    private boolean isParallel(WallNode wall, WallNode other)
    {
        Point2D start = wall.getStartOnGraph();
        Point2D end = wall.getEndOnGraph();
        Point2D otherStart = other.getStartOnGraph();
        Point2D otherEnd = other.getEndOnGraph();
        double cross = (end.getX() - start.getX()) * (otherEnd.getY() - otherStart.getY())
                - (end.getY() - start.getY()) * (otherEnd.getX() - otherStart.getX());
        return Math.abs(cross) < 0.002 * start.distance(end) * otherStart.distance(otherEnd);
    }

    /**
     * @return how far to slide the opening along its wall so that it lines up, 0 if it doesn't come near any other one
     */
    public double findShift()
    {
        Double shift = findShift(MIDDLES, MIDDLE_REACH);
        shift = shift != null ? shift : findShift(SIDES, SIDE_REACH);
        return shift == null ? 0 : shift;
    }

    private Double findShift(double[][] pairs, double reach)
    {
        Double best = null;
        for (OpeningNode anOther : this.others)
        {
            for (double[] aPair : pairs)
            {
                double gap = getGap(anOther, aPair);
                if (Math.abs(gap) < (best == null ? reach : Math.abs(best)))
                {
                    best = gap;
                }
            }
        }
        return best;
    }

    /**
     * @param pair which place of the opening, and of the other one, from 0 (first side) to 1 (second side)
     * @return the distance between both, along the wall
     */
    private double getGap(OpeningNode other, double[] pair)
    {
        WallNode wall = this.opening.getWall();
        return wall.getPlaceOf(other.getCutPoint(pair[1])).getX() - wall.getPlaceOf(this.opening.getCutPoint(pair[0])).getX();
    }

    /**
     * Shows with which openings it lines up now: the nearest one by the middle, else by each side
     */
    public void addTo(PlanGuides guides)
    {
        if (!addNearest(guides, MIDDLES))
        {
            addNearest(guides, SIDES[0], SIDES[1]);
            addNearest(guides, SIDES[2], SIDES[3]);
        }
    }

    private boolean addNearest(PlanGuides guides, double[]... pairs)
    {
        Point2D point = null;
        Point2D target = null;
        for (OpeningNode anOther : this.others)
        {
            for (double[] aPair : pairs)
            {
                Point2D from = this.opening.getCutPoint(aPair[0]);
                Point2D to = anOther.getCutPoint(aPair[1]);
                if (Math.abs(getGap(anOther, aPair)) < ALIGNED && from.distance(to) > 1
                        && (target == null || from.distance(to) < point.distance(target)))
                {
                    point = from;
                    target = to;
                }
            }
        }
        if (target == null)
        {
            return false;
        }
        guides.add(point, target);
        return true;
    }

    private final OpeningNode opening;

    private final List<OpeningNode> others = new ArrayList<OpeningNode>();

    private static final double[][] MIDDLES = { { 0.5, 0.5 } };

    /** Both walls may be drawn either way: any side with any side, those of the first side first */
    private static final double[][] SIDES = { { 0, 0 }, { 0, 1 }, { 1, 0 }, { 1, 1 } };

    /** An opening goes to the centimeter, a middle may lie at half a centimeter */
    private static final double ALIGNED = 0.51;

    /** In cm */
    private static final double MIDDLE_REACH = 6;

    private static final double SIDE_REACH = 4;
}
