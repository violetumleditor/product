package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.workspace.editorpart.behavior.BehaviorUtils;

/**
 * Where a point of a plan goes under the mouse: to the centimeter, attracted by the ends of the walls (of the level in shadow too), by the angles of 15°
 * from the previous point, by the alignment with the walls, then by the grid; never held back (Alt: none of them). The faces of a
 * wall being placed ({@link #setPlacedWall}) line up with the faces of the others, insulation included, its axis with their axes.
 * Also tells what a point lines up with, to show it ({@link #addGuides}).
 */
public class PlanSnapper
{
    /**
     * @param graph the plan
     * @param zoom the zoom of the editor (attractions are measured on the screen)
     * @param ignored the elements whose points don't attract (those being moved)
     */
    public PlanSnapper(IGraph graph, double zoom, Collection<? extends INode> ignored)
    {
        this.graph = graph;
        this.zoom = zoom;
        for (INode aNode : graph.getAllNodes())
        {
            if (aNode instanceof WallNode && !ignored.contains(aNode))
            {
                addTargets((WallNode) aNode);
            }
        }
        // Then those of the level in shadow below the plan, so that the levels lie exactly upon each other
        if (graph instanceof IBuilding && ((IBuilding) graph).getActiveSheet() instanceof PlanLevel)
        {
            for (Point2D aCorner : ((PlanLevel) ((IBuilding) graph).getActiveSheet()).getSilhouetteCorners())
            {
                addCorner(aCorner, true, true);
            }
        }
        // A roof goes onto the walls of any level, and onto the other roofs
        if (graph instanceof IBuilding && ((IBuilding) graph).getActiveSheet() instanceof PlanRoofs)
        {
            for (PlanLevel aLevel : ((IBuilding) graph).getLevels())
            {
                PlanGeometry.getLoops(aLevel.getFootprint()).forEach(aLoop -> aLoop.forEach(p -> addCorner(p, true, true)));
            }
            for (RoofNode aRoof : ((IBuilding) graph).getRoofs().getRoofNodes())
            {
                if (!ignored.contains(aRoof))
                {
                    aRoof.getOutlineOnGraph().forEach(p -> addCorner(p, true, true));
                }
            }
        }
    }

    private void addTargets(WallNode wall)
    {
        // An exterior wall is traced by its outside face, the others by their axis
        boolean isAxis = isTracedByAxis(wall.getFaceOffsets());
        addCorner(wall.getStartOnGraph(), !isAxis, isAxis);
        addCorner(wall.getEndOnGraph(), !isAxis, isAxis);
        for (List<Point2D> aLoop : PlanGeometry.getLoops(wall.getOutline()))
        {
            for (Point2D aCorner : aLoop)
            {
                this.targets.add(new Target(aCorner, true, false, FACE_PIXELS));
            }
        }
    }

    private void addCorner(Point2D corner, boolean isFace, boolean isAxis)
    {
        this.corners.add(corner);
        this.targets.add(new Target(corner, isFace, isAxis, ALIGN_PIXELS));
    }

    private boolean isTracedByAxis(double[] faces)
    {
        return Math.abs(faces[0]) > ALIGNED && Math.abs(faces[1]) > ALIGNED;
    }

    /**
     * Tells which wall the points belong to, so that its faces line up
     *
     * @param isStart true if the points are its start, false for its end
     */
    public void setPlacedWall(WallNode wall, boolean isStart)
    {
        setPlacedFaces(wall.getFaceOffsets(), isStart);
    }

    /**
     * Same for anything as thick as a wall
     */
    void setPlacedFaces(double[] faces, boolean isStart)
    {
        // Seen from its end toward its start, its right side is on the left
        this.placedFaces = isStart ? new double[] { -faces[0], -faces[1] } : faces;
    }

    /**
     * @param isVertical true for the vertical lines (x), false for the horizontal ones (y)
     * @param ux the direction of the wall toward the point, 0, 0 if it isn't known yet
     * @return the lines of the placed element that may line up, by their distance from its point
     */
    private List<OwnLine> getOwnLines(boolean isVertical, double ux, double uy)
    {
        if (this.placedFaces == null)
        {
            return List.of(new OwnLine(0, true, true, 1));
        }
        boolean isKnown = ux != 0 || uy != 0;
        boolean isHorizontalWall = isKnown && Math.abs(uy) < STRAIGHT;
        boolean isVerticalWall = isKnown && Math.abs(ux) < STRAIGHT;
        if (isKnown && !isHorizontalWall && !isVerticalWall)
        {
            return List.of(new OwnLine(0, true, true, 1));
        }
        boolean isByAxis = isTracedByAxis(this.placedFaces);
        List<OwnLine> lines = new ArrayList<OwnLine>();
        if (isVertical ? isVerticalWall : isHorizontalWall)
        {
            // Across the wall: faces with faces, axis with axis
            double normal = isVertical ? -Math.signum(uy) : Math.signum(ux);
            lines.add(new OwnLine(normal * this.placedFaces[0], true, false, 1));
            lines.add(new OwnLine(normal * this.placedFaces[1], true, false, 1));
            if (isByAxis)
            {
                lines.add(new OwnLine(0, false, true, 1));
            }
            return lines;
        }
        // Along the wall: its end; or any side of a wall not turned yet
        lines.add(new OwnLine(0, false, true, 1));
        lines.add(new OwnLine(0, true, false, isKnown || !isByAxis ? 1 : 2));
        if (isByAxis)
        {
            // The faces of the wall that starts there, or that is joined there
            lines.add(new OwnLine(this.placedFaces[0], true, false, 1));
            lines.add(new OwnLine(this.placedFaces[1], true, false, 1));
        }
        return lines;
    }

    /**
     * @return the points that attract
     */
    public List<Point2D> getCorners()
    {
        return this.corners;
    }

    /**
     * @param raw the point under the mouse
     * @param from the previous point of the line being drawn, or null
     * @param isFree true to keep the point as it is (Alt), only rounded to the centimeter
     * @return the point to use
     */
    public Point2D snap(Point2D raw, Point2D from, boolean isFree)
    {
        if (isFree)
        {
            return round(raw);
        }
        double reach = CORNER_PIXELS / this.zoom;
        for (Point2D aCorner : this.corners)
        {
            if (aCorner.distance(raw) < reach)
            {
                return aCorner;
            }
        }
        if (from != null && from.distance(raw) > 1)
        {
            double dx = raw.getX() - from.getX();
            double dy = raw.getY() - from.getY();
            double angle = Math.atan2(dy, dx);
            double step = Math.toRadians(ANGLE_STEP);
            double snapped = Math.round(angle / step) * step;
            double length = Math.hypot(dx, dy);
            // Within a few pixels across, the line follows the angle; its length stays to the centimeter
            if (Math.abs(Math.sin(angle - snapped)) * length < ANGLE_PIXELS / this.zoom)
            {
                double cos = Math.cos(snapped);
                double sin = Math.sin(snapped);
                Point2D aligned = alignOnRay(from, cos, sin, length);
                if (aligned != null)
                {
                    return aligned;
                }
                length = Math.round(length);
                return new Point2D.Double(clean(from.getX() + cos * length), clean(from.getY() + sin * length));
            }
        }
        double[] direction = getDirection(from, raw);
        Double shiftX = findAlignment(raw, true, direction[0], direction[1]);
        Double shiftY = findAlignment(raw, false, direction[0], direction[1]);
        // What lines up stays exactly there (half the thickness of a partition isn't a whole centimeter)
        Point2D free = snapToGrid(raw);
        return new Point2D.Double(shiftX == null ? free.getX() : clean(raw.getX() + shiftX),
                shiftY == null ? free.getY() : clean(raw.getY() + shiftY));
    }

    /**
     * @return the point of the grid near a point, else the nearest centimeter
     */
    public Point2D snapToGrid(Point2D raw)
    {
        return round(BehaviorUtils.attractToGrid(this.graph, raw, this.zoom));
    }

    private double[] getDirection(Point2D from, Point2D to)
    {
        double length = from == null ? 0 : from.distance(to);
        return length < 1 ? new double[] { 0, 0 }
                : new double[] { (to.getX() - from.getX()) / length, (to.getY() - from.getY()) / length };
    }

    /**
     * @return the point of the ray from a point along a direction lining up with a wall, near the given length; null if none
     */
    private Point2D alignOnRay(Point2D from, double cos, double sin, double length)
    {
        Point2D best = null;
        double bestGap = Double.MAX_VALUE;
        boolean isSlanting = Math.abs(cos) > 1e-6 && Math.abs(sin) > 1e-6;
        for (Target aTarget : this.targets)
        {
            if (isSlanting)
            {
                // Straight in front of a corner, for a slanting line
                double t = (aTarget.point.getX() - from.getX()) * cos + (aTarget.point.getY() - from.getY()) * sin;
                double gap = Math.abs(t - length);
                if (t > 1 && gap < aTarget.reach / this.zoom && gap < bestGap)
                {
                    bestGap = gap;
                    best = new Point2D.Double(from.getX() + cos * t, from.getY() + sin * t);
                }
            }
            for (boolean isVertical : new boolean[] { true, false })
            {
                double along = isVertical ? cos : sin;
                if (Math.abs(along) < 1e-6)
                {
                    continue;
                }
                for (OwnLine aLine : getOwnLines(isVertical, cos, sin))
                {
                    double place = getPlace(aTarget.point, isVertical) - aLine.offset;
                    double t = (place - getPlace(from, isVertical)) / along;
                    double gap = Math.abs(t - length);
                    if (aLine.isMatching(aTarget) && t > 1 && gap < aTarget.reach / this.zoom && gap * aLine.weight < bestGap)
                    {
                        bestGap = gap * aLine.weight;
                        best = isVertical ? new Point2D.Double(clean(place), clean(from.getY() + sin * t))
                                : new Point2D.Double(clean(from.getX() + cos * t), clean(place));
                    }
                }
            }
        }
        return best;
    }

    private double getPlace(Point2D point, boolean isVertical)
    {
        return isVertical ? point.getX() : point.getY();
    }

    /**
     * @param from the other end of the wall the point ends, or null
     * @param isVertical true to line up on a vertical line (same x), false on a horizontal one (same y)
     * @return how far to move a point so that it, or a face of its wall, lines up with another wall; null if none is near
     */
    public Double findAlignment(Point2D raw, Point2D from, boolean isVertical)
    {
        double[] direction = getDirection(from, raw);
        return findAlignment(raw, isVertical, direction[0], direction[1]);
    }

    private Double findAlignment(Point2D raw, boolean isVertical, double ux, double uy)
    {
        Double best = null;
        double bestGap = Double.MAX_VALUE;
        for (OwnLine aLine : getOwnLines(isVertical, ux, uy))
        {
            for (Target aTarget : this.targets)
            {
                double shift = getPlace(aTarget.point, isVertical) - aLine.offset - getPlace(raw, isVertical);
                double gap = Math.abs(shift);
                if (aLine.isMatching(aTarget) && gap < aTarget.reach / this.zoom && gap * aLine.weight < bestGap)
                {
                    bestGap = gap * aLine.weight;
                    best = shift;
                }
            }
        }
        return best;
    }

    /**
     * Shows what a point, or a face of its wall, lines up with, if anything: the nearest corner on its vertical, on its horizontal
     * and, for the end of a slanting line, straight in front of it
     *
     * @param from the other end of the line it ends, which tells nothing by itself, or null
     */
    public void addGuides(PlanGuides guides, Point2D point, Point2D from)
    {
        double[] direction = getDirection(from, point);
        for (boolean isVertical : new boolean[] { true, false })
        {
            Point2D bestPoint = null;
            Point2D bestTarget = null;
            double bestScore = Double.MAX_VALUE;
            for (OwnLine aLine : getOwnLines(isVertical, direction[0], direction[1]))
            {
                Point2D own = new Point2D.Double(point.getX() + (isVertical ? aLine.offset : 0),
                        point.getY() + (isVertical ? 0 : aLine.offset));
                for (Target aTarget : this.targets)
                {
                    double gap = Math.abs(getPlace(aTarget.point, isVertical) - getPlace(own, isVertical));
                    double score = aTarget.point.distance(own) * aLine.weight;
                    if (gap < ALIGNED && aLine.isMatching(aTarget) && isTelling(aTarget.point, point, from)
                            && score < bestScore - ALIGNED)
                    {
                        bestScore = score;
                        bestPoint = own;
                        bestTarget = aTarget.point;
                    }
                }
            }
            if (bestTarget != null)
            {
                guides.add(bestPoint, bestTarget);
            }
        }
        if (Math.abs(direction[0]) > STRAIGHT && Math.abs(direction[1]) > STRAIGHT)
        {
            addGuideInFront(guides, point, from, direction);
        }
    }

    private void addGuideInFront(PlanGuides guides, Point2D point, Point2D from, double[] direction)
    {
        Point2D nearest = null;
        for (Target aTarget : this.targets)
        {
            double gap = (aTarget.point.getX() - point.getX()) * direction[0] + (aTarget.point.getY() - point.getY()) * direction[1];
            if (Math.abs(gap) < ALIGNED && isTelling(aTarget.point, point, from)
                    && (nearest == null || aTarget.point.distance(point) < nearest.distance(point)))
            {
                nearest = aTarget.point;
            }
        }
        if (nearest != null)
        {
            guides.add(point, nearest);
        }
    }

    /**
     * @return false for the corners of the walls joined at either end of the placed one, which always line up with it
     */
    private boolean isTelling(Point2D target, Point2D point, Point2D from)
    {
        double near = this.placedFaces == null ? 1 : 1 + Math.abs(this.placedFaces[1] - this.placedFaces[0]);
        return target.distance(point) > near && (from == null || target.distance(from) > near);
    }

    private Point2D round(Point2D p)
    {
        return new Point2D.Double(Math.round(p.getX()), Math.round(p.getY()));
    }

    /**
     * @return a coordinate without the noise of the trigonometry (a horizontal line stays exactly horizontal)
     */
    private double clean(double value)
    {
        double rounded = Math.rint(value);
        return Math.abs(rounded - value) < 1e-6 ? rounded : value;
    }

    private final IGraph graph;

    private final double zoom;

    private final List<Point2D> corners = new ArrayList<Point2D>();

    /** What the points line up with: the ends of the walls and the corners of their faces */
    private final List<Target> targets = new ArrayList<Target>();

    /** The faces of the wall being placed, from its line, on the right of its way toward the placed point; null for no wall */
    private double[] placedFaces;

    /**
     * A point others line up with
     *
     * @param isFace true if it lies on a face of a wall
     * @param isAxis true if it lies on the axis of a wall
     * @param reach how far it attracts, in pixels
     */
    private record Target(Point2D point, boolean isFace, boolean isAxis, double reach)
    {
    }

    /**
     * A vertical or horizontal line of what is placed
     *
     * @param offset its distance from the placed point
     * @param weight 1, more for an alignment that gives way to the others
     */
    private record OwnLine(double offset, boolean isFace, boolean isAxis, double weight)
    {
        boolean isMatching(Target target)
        {
            return (this.isFace && target.isFace) || (this.isAxis && target.isAxis);
        }
    }

    /** A direction is horizontal or vertical below this sine */
    private static final double STRAIGHT = 1e-3;

    /** Two points this near from a same line are aligned, in cm */
    private static final double ALIGNED = 0.02;

    private static final double CORNER_PIXELS = 10;

    private static final double ANGLE_PIXELS = 8;

    private static final double ALIGN_PIXELS = 8;

    private static final double FACE_PIXELS = 6;

    private static final double ANGLE_STEP = 15;
}
