package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Area;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Where a building is cut for its section, found from its plans: along a line crossing as much of it as possible, near its middle
 * and never along a wall. The parts of the building this line misses (a wing, a garage) are cut along others, parallel to it, so
 * that the section shows them all: it is a stepped one, as the drawing standards allow.
 */
final class SectionCuts
{
    /**
     * One of the lines, and the parts of the section it gives: distances {from, to} from its start
     */
    record Cut(SectionLine line, List<double[]> ranges)
    {
        boolean contains(double t)
        {
            return this.ranges.stream().anyMatch(aRange -> t >= aRange[0] && t <= aRange[1]);
        }
    }

    /**
     * @param angle direction from the left end of the section to its right one, in degrees on the plans
     * @param room where the only line has to go through, null to let it go where it tells the most
     */
    SectionCuts(IBuilding building, double angle, Area room)
    {
        this.room = room;
        this.dx = Math.cos(Math.toRadians(angle));
        this.dy = Math.sin(Math.toRadians(angle));
        List<List<Point2D>> loops = new ArrayList<List<Point2D>>();
        for (PlanLevel aLevel : building.getLevels())
        {
            WallLayout layout = aLevel.getWallLayout();
            List<List<Point2D>> levelLoops = PlanGeometry.getLoops(layout.getSolidUnion());
            if (!levelLoops.isEmpty())
            {
                loops.addAll(levelLoops);
                this.footprints.add(layout.getFootprint());
                this.walls.add(layout.getSolidUnion());
            }
        }
        double lowest = Double.MAX_VALUE;
        double highest = -Double.MAX_VALUE;
        double from = Double.MAX_VALUE;
        double to = -Double.MAX_VALUE;
        List<double[]> extents = new ArrayList<double[]>();
        for (List<Point2D> aLoop : loops)
        {
            double[] extent = { Double.MAX_VALUE, -Double.MAX_VALUE };
            for (Point2D aPoint : aLoop)
            {
                double across = -aPoint.getX() * this.dy + aPoint.getY() * this.dx;
                lowest = Math.min(lowest, across);
                highest = Math.max(highest, across);
                extent[0] = Math.min(extent[0], getAlong(aPoint));
                extent[1] = Math.max(extent[1], getAlong(aPoint));
            }
            extents.add(extent);
            from = Math.min(from, extent[0] - ROOM_BESIDE_WALLS);
            to = Math.max(to, extent[1] + ROOM_BESIDE_WALLS);
        }
        if (loops.isEmpty() || Math.max(highest - lowest, to - from - 2 * ROOM_BESIDE_WALLS) < 1)
        {
            return;
        }
        for (RoofPiece aSlope : building.getRoofs().getRoofModel().getVisiblePieces())
        {
            for (Point2D aPoint : aSlope.getPoints())
            {
                from = Math.min(from, getAlong(aPoint) - ROOM_BESIDE_ROOFS);
                to = Math.max(to, getAlong(aPoint) + ROOM_BESIDE_ROOFS);
            }
        }
        for (PlanLevel aLevel : building.getLevels())
        {
            for (PlacedNode aNode : PlacedNode.findAll(aLevel, PlacedNode.class))
            {
                if (aNode.isOutside())
                {
                    for (Point2D aPoint : PlanGeometry.getLoops(aNode.getArea()).get(0))
                    {
                        from = Math.min(from, getAlong(aPoint) - ROOM_BESIDE_WALLS);
                        to = Math.max(to, getAlong(aPoint) + ROOM_BESIDE_WALLS);
                    }
                }
                else if (aNode instanceof StairsNode || aNode instanceof VoidNode)
                {
                    this.stairs.add(aNode.getArea());
                }
            }
        }
        this.start = from;
        this.length = to - from;
        List<double[]> missing = new ArrayList<double[]>();
        for (double[] anExtent : extents)
        {
            missing = add(missing, new double[] { anExtent[0] - from, anExtent[1] - from });
        }
        double ridge = getRidge(building);
        this.isThroughStairs = Double.isNaN(ridge);
        findCuts(lowest, highest, ridge, missing);
    }

    /**
     * @return how far the highest ridge lies across the direction of the lines, not a number if it doesn't go along them
     */
    private double getRidge(IBuilding building)
    {
        double top = -Double.MAX_VALUE;
        double lowest = Double.NaN;
        double highest = Double.NaN;
        for (RoofPiece aSlope : building.getRoofs().getRoofModel().getVisiblePieces())
        {
            for (Point2D aPoint : aSlope.getPoints())
            {
                double altitude = aSlope.getPlane().getTop(aPoint.getX(), aPoint.getY());
                double across = -aPoint.getX() * this.dy + aPoint.getY() * this.dx;
                if (altitude > top + 1)
                {
                    lowest = across;
                    highest = across;
                }
                else if (altitude > top - 1)
                {
                    lowest = Math.min(lowest, across);
                    highest = Math.max(highest, across);
                }
                top = Math.max(top, altitude);
            }
        }
        return highest - lowest < MIN_STEP ? (lowest + highest) / 2 : Double.NaN;
    }

    private void findCuts(double lowest, double highest, double ridge, List<double[]> building)
    {
        // Below the ridge, or in the middle
        double middle = ridge > lowest + INSET && ridge < highest - INSET ? ridge : (lowest + highest) / 2;
        double step = Math.max(MIN_STEP, (highest - lowest) / STEPS);
        List<Candidate> candidates = new ArrayList<Candidate>();
        candidates.add(new Candidate(middle, 0));
        for (double distance = step; distance < highest - lowest; distance += step)
        {
            for (double anOffset : new double[] { middle + distance, middle - distance })
            {
                if (anOffset > lowest + INSET && anOffset < highest - INSET)
                {
                    candidates.add(new Candidate(anOffset, distance));
                }
            }
        }
        double left = building.get(0)[0];
        double right = building.get(building.size() - 1)[1];
        List<double[]> missing = building;
        double[] across = this.room == null ? null : getExtentAcross(this.room);
        if (across != null)
        {
            candidates.clear();
            double center = (across[0] + across[1]) / 2;
            for (double distance = 0; distance == 0 || distance < (across[1] - across[0]) / 2 - INSET; distance += INSET)
            {
                candidates.add(new Candidate(center + distance, distance));
                candidates.add(new Candidate(center - distance, distance));
            }
        }
        while (this.cuts.size() < (across == null ? MAX_CUTS : 1) && !missing.isEmpty())
        {
            Candidate best = null;
            double bestScore = 0;
            for (Candidate aCandidate : candidates)
            {
                double score = aCandidate.getScore(missing);
                if (best == null || score > bestScore + 1e-6)
                {
                    best = aCandidate;
                    bestScore = score;
                }
            }
            List<double[]> covered = new ArrayList<double[]>();
            for (List<double[]> aLevel : best.levels)
            {
                for (double[] anInterval : aLevel)
                {
                    covered = add(covered, anInterval);
                }
            }
            if (!this.cuts.isEmpty())
            {
                covered = intersect(covered, missing);
                covered.removeIf(aRange -> aRange[1] - aRange[0] < MIN_RANGE);
                if (covered.isEmpty())
                {
                    break;
                }
            }
            missing = subtract(missing, covered);
            missing.removeIf(aRange -> aRange[1] - aRange[0] < MIN_RANGE);
            this.cuts.add(new Cut(best.line, covered));
        }
        // The first one gives all the others leave, those at an end of the building go on beyond it, with their roof
        List<double[]> others = new ArrayList<double[]>();
        for (int i = 1; i < this.cuts.size(); i++)
        {
            for (double[] aRange : this.cuts.get(i).ranges())
            {
                aRange[0] = aRange[0] < left + 1 ? -BEYOND : aRange[0];
                aRange[1] = aRange[1] > right - 1 ? BEYOND : aRange[1];
                others = add(others, aRange);
            }
        }
        this.cuts.set(0, new Cut(this.cuts.get(0).line(), subtract(List.of(new double[] { -BEYOND, BEYOND }), others)));
    }

    /**
     * A line that may cut the building
     */
    private final class Candidate
    {
        Candidate(double offset, double distance)
        {
            this.distance = distance;
            Point2D a = getPoint(SectionCuts.this.start, offset);
            Point2D b = getPoint(SectionCuts.this.start + SectionCuts.this.length, offset);
            this.line = new SectionLine(a, b);
            for (Area aFootprint : SectionCuts.this.footprints)
            {
                this.levels.add(getIntervals(a, b, aFootprint));
            }
            if (SectionCuts.this.room != null)
            {
                this.inRoom.addAll(getIntervals(a, b, SectionCuts.this.room));
            }
            for (Area aStaircase : SectionCuts.this.isThroughStairs ? SectionCuts.this.stairs : List.<Area> of())
            {
                this.inStairs.addAll(getIntervals(a, b, aStaircase));
            }
            for (Area aSolid : SectionCuts.this.walls)
            {
                for (double[] anInterval : getIntervals(a, b, aSolid))
                {
                    if (anInterval[1] - anInterval[0] > WALL_WIDTH)
                    {
                        this.alongWalls.add(anInterval);
                    }
                }
            }
        }

        private List<double[]> getIntervals(Point2D a, Point2D b, Area area)
        {
            List<double[]> intervals = new ArrayList<double[]>();
            for (double[] anInterval : PlanGeometry.getInsideIntervals(a, b, area))
            {
                intervals.add(new double[] { anInterval[0] * SectionCuts.this.length, anInterval[1] * SectionCuts.this.length });
            }
            return intervals;
        }

        /**
         * @return how much it tells about parts of the section, in cm
         */
        double getScore(List<double[]> parts)
        {
            double score = -this.distance * DISTANCE_WEIGHT - getLength(intersect(this.alongWalls, parts));
            // Through the room asked for, where it is the longest
            score += ROOM_WEIGHT * getLength(this.inRoom);
            // A staircase cut tells more than any room
            score += STAIRS_WEIGHT * getLength(intersect(this.inStairs, parts));
            for (List<double[]> aLevel : this.levels)
            {
                score += getLength(intersect(aLevel, parts));
            }
            return score;
        }

        private final double distance;

        private final SectionLine line;

        private final List<List<double[]>> levels = new ArrayList<List<double[]>>();

        private final List<double[]> inStairs = new ArrayList<double[]>();

        private final List<double[]> inRoom = new ArrayList<double[]>();

        private final List<double[]> alongWalls = new ArrayList<double[]>();
    }

    private double[] getExtentAcross(Area area)
    {
        double[] extent = null;
        for (List<Point2D> aLoop : PlanGeometry.getLoops(area))
        {
            for (Point2D aPoint : aLoop)
            {
                double across = -aPoint.getX() * this.dy + aPoint.getY() * this.dx;
                extent = extent == null ? new double[] { across, across }
                        : new double[] { Math.min(extent[0], across), Math.max(extent[1], across) };
            }
        }
        return extent;
    }

    private Point2D getPoint(double along, double across)
    {
        return new Point2D.Double(this.dx * along - this.dy * across, this.dy * along + this.dx * across);
    }

    private double getAlong(Point2D point)
    {
        return point.getX() * this.dx + point.getY() * this.dy;
    }

    /**
     * @return the lines, the main one first; none while no wall is drawn
     */
    List<Cut> getCuts()
    {
        return this.cuts;
    }

    /**
     * @return intervals in order, one more added, those touching each other joined
     */
    static List<double[]> add(List<double[]> intervals, double[] added)
    {
        List<double[]> result = new ArrayList<double[]>();
        double from = added[0];
        double to = added[1];
        for (double[] anInterval : intervals)
        {
            if (anInterval[1] < from - TOUCHING || anInterval[0] > to + TOUCHING)
            {
                result.add(anInterval);
            }
            else
            {
                from = Math.min(from, anInterval[0]);
                to = Math.max(to, anInterval[1]);
            }
        }
        result.add(new double[] { from, to });
        result.sort((i, j) -> Double.compare(i[0], j[0]));
        return result;
    }

    static List<double[]> intersect(List<double[]> first, List<double[]> second)
    {
        List<double[]> result = new ArrayList<double[]>();
        for (double[] anInterval : first)
        {
            for (double[] another : second)
            {
                double from = Math.max(anInterval[0], another[0]);
                double to = Math.min(anInterval[1], another[1]);
                if (to > from)
                {
                    result.add(new double[] { from, to });
                }
            }
        }
        return result;
    }

    static List<double[]> subtract(List<double[]> intervals, List<double[]> removed)
    {
        List<double[]> result = new ArrayList<double[]>(intervals);
        for (double[] aHole : removed)
        {
            List<double[]> remaining = new ArrayList<double[]>();
            for (double[] anInterval : result)
            {
                if (aHole[1] <= anInterval[0] || aHole[0] >= anInterval[1])
                {
                    remaining.add(anInterval);
                    continue;
                }
                if (aHole[0] > anInterval[0])
                {
                    remaining.add(new double[] { anInterval[0], aHole[0] });
                }
                if (aHole[1] < anInterval[1])
                {
                    remaining.add(new double[] { aHole[1], anInterval[1] });
                }
            }
            result = remaining;
        }
        return result;
    }

    private static double getLength(List<double[]> intervals)
    {
        return intervals.stream().mapToDouble(anInterval -> anInterval[1] - anInterval[0]).sum();
    }

    private final Area room;

    private final double dx;

    private final double dy;

    /** Of the levels having walls */
    private final List<Area> footprints = new ArrayList<Area>();

    private final List<Area> walls = new ArrayList<Area>();

    /** The stairs inside */
    private final List<Area> stairs = new ArrayList<Area>();

    /** False when the lines go along the ridge, which the section must show */
    private boolean isThroughStairs;

    private double start;

    private double length;

    private final List<Cut> cuts = new ArrayList<Cut>();

    /** The lines go beyond the walls and the roofs, for what is written beside the section */
    private static final double ROOM_BESIDE_WALLS = 100;

    private static final double ROOM_BESIDE_ROOFS = 40;

    /** Beyond any point of a section */
    private static final double BEYOND = 1e5;

    private static final double TOUCHING = 0.5;

    /** How far inside the building its lines stay */
    private static final double INSET = 10;

    private static final double MIN_STEP = 20;

    private static final int STEPS = 40;

    private static final int MAX_CUTS = 5;

    /** A narrower part missed by the lines is only seen in elevation */
    private static final double MIN_RANGE = 40;

    /** Longer than this inside the walls, a line goes along one of them */
    private static final double WALL_WIDTH = 70;

    private static final double STAIRS_WEIGHT = 2;

    private static final double ROOM_WEIGHT = 5;

    /** What is gained must be worth going away from the middle */
    private static final double DISTANCE_WEIGHT = 0.1;
}
