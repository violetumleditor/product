package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.function.Supplier;

import com.horstmann.violet.product.diagram.abstracts.node.INode;

/**
 * Finds where an element of the building laid on the section goes on the plans: a window in the facade, the wall or the dormer seen
 * there, else in a dormer made for it on the slope; a door in the wall cut there; what lies on a roof upon the slope; a wall across
 * the room, or on a slope as the front of a dormer; a room, stairs, a terrace, a roof on the level at that height.
 */
final class SectionDrop
{
    /**
     * Where an element goes
     *
     * @param shape what it takes on the section: distance along it, altitude upwards
     * @param laying lays it on its plan, and gives what was laid there: a dormer for a wall laid on a slope
     */
    record Place(Shape shape, Supplier<INode> laying)
    {
    }

    SectionDrop(PlanSection section)
    {
        this.building = section.getBuilding();
        this.isFacade = section instanceof PlanFacade;
        this.drawing = section.getDrawing();
        this.space = new SectionSpace(section);
    }

    /**
     * @return true for the elements that go on the plans, not on the section itself
     */
    static boolean isForPlans(INode node)
    {
        return !PlanSite.isForSite(node) && (node instanceof WallNode || node instanceof OpeningNode || node instanceof RoomNode || node instanceof PlacedNode
                || node instanceof BeamNode || node instanceof RoofNode || node instanceof RoofElementNode);
    }

    /**
     * @param t distance along the section
     * @return where it goes, null if it can't lie there
     */
    Place find(INode node, double t, double altitude)
    {
        if (node instanceof OpeningNode)
        {
            return findForOpening((OpeningNode) node, t, altitude);
        }
        if (node instanceof RoofElementNode)
        {
            RoofElementNode element = (RoofElementNode) node;
            Point2D point = findOnRoof(t, altitude);
            // A dormer stands on the point of the slope where it is laid
            double bottom = element.getKind() == RoofElementKind.DORMER ? altitude : altitude - element.getHeight() / 2.0;
            return point == null ? null : new Place(new Rectangle2D.Double(t - element.getWidth() / 2.0, bottom,
                    element.getWidth(), element.getHeight()), () -> layOnRoofs(element, point));
        }
        if (node instanceof RoofNode)
        {
            return findForRoof((RoofNode) node, t, altitude);
        }
        if (node instanceof WallNode)
        {
            return findForWall((WallNode) node, t, altitude);
        }
        if (node instanceof BeamNode)
        {
            return null; // its two ends are told on a plan
        }
        PlanLevel level = findLevel(altitude);
        Point2D point = level == null ? null : getPlanPoint(t, altitude);
        if (point == null)
        {
            return null;
        }
        double floor = level.getFloorAt(point);
        if (node instanceof RoomNode)
        {
            Area room = findRoom(level, point);
            double[] range = room == null ? null : getRange(room, point, true);
            return range == null ? null : new Place(new Rectangle2D.Double(range[0], floor, range[1] - range[0], level.getCeilingHeight()),
                    () -> layOn(level, node, point));
        }
        return findForPlaced((PlacedNode) node, level, point, t, altitude, floor);
    }

    private Place findForOpening(OpeningNode opening, double t, double altitude)
    {
        Place inCutWall = findInCutWall(opening, t, altitude);
        if (opening.getKind() == OpeningKind.INTERIOR_DOOR || inCutWall != null)
        {
            return inCutWall;
        }
        for (SectionTarget aTarget : this.drawing.getTargets())
        {
            if (aTarget.face() == null || !aTarget.shape().contains(t, altitude))
            {
                continue;
            }
            INode node = aTarget.node();
            boolean isOnRoofs = node instanceof RoofNode || node instanceof RoofElementNode;
            if (isOnRoofs && RoofElementNode.isForDormer(opening.getKind()))
            {
                Point2D point = this.space.getPointOn(aTarget.face(), t, altitude);
                return this.building.getRoofs().canAddNode(opening, point)
                        ? new Place(createShape(opening, t, altitude - opening.getHeight() / 2.0, opening.getWidth()),
                                () -> layOn(this.building.getRoofs(), opening, point))
                        : null;
            }
            if (node instanceof WallNode && this.isFacade)
            {
                return createPlaceInWall(opening, (WallNode) node, this.space.getPointOn(aTarget.face(), t, altitude), t, altitude);
            }
        }
        // A slope seen from its side
        Point2D onRoof = RoofElementNode.isForDormer(opening.getKind()) ? findOnRoof(t, altitude) : null;
        return onRoof == null || !this.building.getRoofs().canAddNode(opening, onRoof) ? null
                : new Place(createShape(opening, t, altitude - opening.getHeight() / 2.0, CUT_WIDTH),
                        () -> layOn(this.building.getRoofs(), opening, onRoof));
    }

    private Place findInCutWall(OpeningNode opening, double t, double altitude)
    {
        for (SectionTarget aTarget : this.drawing.getTargets())
        {
            Rectangle2D bounds = aTarget.shape().getBounds2D();
            if (aTarget.face() == null && aTarget.node() instanceof WallNode && t > bounds.getMinX() - CUT_REACH && t < bounds.getMaxX() + CUT_REACH
                    && altitude > bounds.getMinY() && altitude < bounds.getMaxY())
            {
                WallNode wall = (WallNode) aTarget.node();
                return createPlaceInWall(opening, wall, this.space.getCutPoint(bounds.getCenterX()), bounds.getCenterX(), altitude);
            }
        }
        return null;
    }

    private Place createPlaceInWall(OpeningNode opening, WallNode wall, Point2D point, double t, double altitude)
    {
        if (!(wall.getGraph() instanceof PlanLevel) || !wall.canAddChild(opening))
        {
            return null;
        }
        PlanLevel level = (PlanLevel) wall.getGraph();
        double floor = level.getFloorAt(point);
        boolean hasSill = opening.getKind().hasSill();
        double usualSill = hasSill ? Math.max(0, OpeningNode.DEFAULT_LINTEL - opening.getHeight()) : 0;
        double sill = Math.max(0, Math.round(altitude - floor - opening.getHeight() / 2.0));
        // Lined up with the doors unless it is clearly wanted elsewhere
        Integer chosenSill = !hasSill || Math.abs(sill - usualSill) < SILL_REACH ? null : (int) sill;
        Point2D start = wall.getStartOnGraph();
        Point2D end = wall.getEndOnGraph();
        double share = Math.abs(this.space.getShareAlong(end.getX() - start.getX(), end.getY() - start.getY()));
        return new Place(createShape(opening, t, floor + (chosenSill == null ? usualSill : chosenSill), Math.max(CUT_WIDTH, opening.getWidth() * share)),
                () -> {
                    level.addNode(opening, point);
                    if (chosenSill != null)
                    {
                        opening.setSill(chosenSill);
                    }
                    return opening;
                });
    }

    private Shape createShape(OpeningNode opening, double t, double bottom, double width)
    {
        return opening.getKind() == OpeningKind.PORTHOLE && width > CUT_WIDTH
                ? new Ellipse2D.Double(t - width / 2, bottom, width, opening.getHeight())
                : new Rectangle2D.Double(t - width / 2, bottom, width, opening.getHeight());
    }

    private INode layOn(PlanSheet sheet, INode node, Point2D point)
    {
        sheet.addNode(node, point);
        return node;
    }

    private INode layOnRoofs(RoofElementNode element, Point2D point)
    {
        this.building.getRoofs().addNode(element, point);
        element.layAt(point);
        element.setFollowingMouse(false);
        return element;
    }

    /**
     * @return the point of the plans of a slope seen or cut there, null if there is none
     */
    private Point2D findOnRoof(double t, double altitude)
    {
        for (SectionTarget aTarget : this.drawing.getTargets())
        {
            if (aTarget.face() != null && aTarget.node() instanceof RoofNode && aTarget.shape().contains(t, altitude)
                    && aTarget.face().getNormal()[2] > 0.01)
            {
                return this.space.getPointOn(aTarget.face(), t, altitude);
            }
        }
        Point2D point = this.space.getCutPoint(t);
        RoofModel.Host host = this.building.getRoofs().getRoofModel().findHost(point);
        double top = host == null ? 0 : host.plane().getTop(point.getX(), point.getY());
        return host != null && altitude > top - ROOF_REACH_BELOW && altitude < top + ROOF_REACH_ABOVE ? point : null;
    }

    /**
     * @return the point of the plans where the section is cut, or right behind what is seen on a facade
     */
    private Point2D getPlanPoint(double t, double altitude)
    {
        for (SectionTarget aTarget : this.isFacade ? this.drawing.getTargets() : List.<SectionTarget> of())
        {
            if (aTarget.face() != null && aTarget.shape().contains(t, altitude))
            {
                return this.space.move(this.space.getPointOn(aTarget.face(), t, altitude), 0, BEHIND_FACADE);
            }
        }
        return this.space.getCutPoint(t);
    }

    private Place findForRoof(RoofNode roof, double t, double altitude)
    {
        Point2D point = getPlanPoint(t, altitude);
        PlanLevel highest = null;
        for (PlanLevel aLevel : this.building.getLevels())
        {
            highest = aLevel.getFootprint().contains(point) ? aLevel : highest;
        }
        double[] range = highest == null ? null : getRange(highest.getFootprint(), point, true);
        if (range == null)
        {
            return null;
        }
        double low = highest.getElevation() + highest.getStructureHeight();
        double half = (range[1] - range[0]) / 2;
        Shape shape = roof.getKind() == RoofKind.FLAT ? new Rectangle2D.Double(range[0], low, 2 * half, FLAT_HEIGHT)
                : PlanGeometry.toPath(List.of(new Point2D.Double(range[0], low), new Point2D.Double(range[0] + half, low + half * RoofSide.DEFAULT_PITCH / 100),
                        new Point2D.Double(range[1], low)));
        return new Place(shape, () -> {
            this.building.getRoofs().addNode(roof, point);
            this.building.getRoofs().settle();
            return roof;
        });
    }

    /**
     * Across the room, from one of its sides to the other; on a slope, the front of a dormer
     */
    private Place findForWall(WallNode wall, double t, double altitude)
    {
        PlanLevel level = findLevel(altitude);
        Point2D point = this.space.getCutPoint(t);
        Area room = level == null || altitude > level.getElevation() + level.getStructureHeight() ? null : findRoom(level, point);
        if (room != null)
        {
            double[] range = getRange(room, point, false);
            if (range == null || range[1] - range[0] < MIN_WALL)
            {
                return null;
            }
            double thickness = wall.getThickness();
            double floor = level.getFloorAt(point);
            // A bearing wall goes into those it stops on, a partition does so by itself
            double beyond = wall.getKind() == WallKind.PARTITION ? 0 : INSULATION_REACH;
            Point2D start = this.space.move(point, 0, range[0] - beyond);
            Point2D end = this.space.move(point, 0, range[1] + beyond);
            return new Place(new Rectangle2D.Double(t - thickness / 2, floor, thickness, level.getCeilingHeight()), () -> {
                wall.setGraph(level);
                wall.setEndsOnGraph(PlanGeometry.clean(start), PlanGeometry.clean(end));
                level.addNode(wall, wall.getLocation());
                return wall;
            });
        }
        Point2D onRoof = wall.getKind() == WallKind.PARTITION ? null : findOnRoof(t, altitude);
        RoofModel.Host host = onRoof == null ? null : this.building.getRoofs().getRoofModel().findHost(onRoof);
        if (host == null || host.plane().getSlope() < 1e-6)
        {
            return null;
        }
        double slope = host.plane().getSlope();
        double x = -host.plane().b() / slope * FRONT / 2;
        double y = host.plane().a() / slope * FRONT / 2;
        double seen = Math.max(CUT_WIDTH, FRONT * Math.abs(this.space.getShareAlong(x, y)));
        return new Place(new Rectangle2D.Double(t - seen / 2, altitude, seen, FRONT_HEIGHT), () -> {
            RoofElementNode dormer = this.building.getRoofs().createDormer(new Point2D.Double(onRoof.getX() - x, onRoof.getY() - y),
                    new Point2D.Double(onRoof.getX() + x, onRoof.getY() + y));
            if (dormer != null)
            {
                this.building.getRoofs().addNode(dormer, dormer.getLocation());
            }
            return dormer;
        });
    }

    private Place findForPlaced(PlacedNode node, PlanLevel level, Point2D cutPoint, double t, double altitude, double floor)
    {
        Point2D point = cutPoint;
        if ((node instanceof PlatformNode || node instanceof CanopyNode || node instanceof StairsNode && this.isFacade) && level.getFootprint().contains(cutPoint))
        {
            // Before the facade seen there
            point = null;
            for (SectionTarget aTarget : this.drawing.getTargets())
            {
                if (aTarget.face() != null && aTarget.node() instanceof WallNode && aTarget.node().getGraph() == level
                        && aTarget.shape().contains(t, altitude))
                {
                    point = this.space.move(this.space.getPointOn(aTarget.face(), t, altitude), 0, -BEFORE_FACADE);
                    break;
                }
            }
        }
        // The furniture is only seen on the plans
        if (point == null || node instanceof FurnitureNode || node instanceof BoxNode && findRoom(level, point) == null)
        {
            return null;
        }
        Point2D laid = point;
        double width = node instanceof PlatformNode ? PLATFORM_WIDTH : node instanceof PostNode ? PostNode.SIZE : STAIRS_WIDTH;
        double canopy = node instanceof CanopyNode ? ((CanopyNode) node).getHeight() : 0;
        Shape shape = canopy > 0 ? new Rectangle2D.Double(t - PLATFORM_WIDTH / 2, floor + canopy, PLATFORM_WIDTH, CanopyNode.THICKNESS)
                : node instanceof StairsNode || node instanceof ClosetNode || node instanceof PostNode ? new Rectangle2D.Double(t - width / 2, floor, width, level.getCeilingHeight())
                : new Rectangle2D.Double(t - width / 2, floor - level.getFloorThickness(), width, level.getFloorThickness());
        return new Place(shape, () -> {
            level.addNode(node, laid);
            node.setFollowingMouse(false);
            return node;
        });
    }

    /**
     * @return the level at an altitude: its floor included, up to the floor above; null below the building
     */
    private PlanLevel findLevel(double altitude)
    {
        PlanLevel found = null;
        for (PlanLevel aLevel : this.building.getLevels())
        {
            if (altitude >= aLevel.getElevation() - aLevel.getFloorThickness() && !aLevel.getFootprint().isEmpty())
            {
                found = aLevel;
            }
        }
        return found != null && altitude < found.getElevation() + found.getStructureHeight() + ABOVE_WALLS ? found : null;
    }

    private Area findRoom(PlanLevel level, Point2D point)
    {
        for (Area aRoom : level.getWallLayout().getRooms())
        {
            if (aRoom.contains(point))
            {
                return aRoom;
            }
        }
        return null;
    }

    /**
     * @param isAlong true along the section, else in the direction one looks at
     * @return the part of a line through a point lying in an area: distances along the section, or from the point; null if none
     */
    private double[] getRange(Area area, Point2D point, boolean isAlong)
    {
        Point2D from = isAlong ? this.space.move(point, -FAR, 0) : this.space.move(point, 0, -FAR);
        Point2D to = isAlong ? this.space.move(point, FAR, 0) : this.space.move(point, 0, FAR);
        for (double[] anInterval : PlanGeometry.getInsideIntervals(from, to, area))
        {
            double start = anInterval[0] * 2 * FAR - FAR;
            double end = anInterval[1] * 2 * FAR - FAR;
            if (start <= 0 && end >= 0)
            {
                double place = isAlong ? this.space.getPlace(point) : 0;
                return new double[] { place + start, place + end };
            }
        }
        return null;
    }

    private final IBuilding building;

    private final boolean isFacade;

    private final SectionNode drawing;

    private final SectionSpace space;

    private static final double FAR = 1e4;

    /** How far from a wall cut an opening still goes into it */
    private static final double CUT_REACH = 15;

    /** What an opening in a wall seen from its side takes at least */
    private static final double CUT_WIDTH = 20;

    /** How far from its usual height an opening has to be laid to have a height of its own */
    private static final double SILL_REACH = 30;

    private static final double ROOF_REACH_BELOW = 50;

    private static final double ROOF_REACH_ABOVE = 150;

    private static final double ABOVE_WALLS = 20;

    private static final double FLAT_HEIGHT = 30;

    private static final double MIN_WALL = 30;

    /** Beyond the face of the insulation, up to the blocks */
    private static final double INSULATION_REACH = 12;

    /** Front of a dormer raised by a wall laid on a slope, in cm */
    private static final double FRONT = 240;

    private static final double FRONT_HEIGHT = 140;

    private static final double BEFORE_FACADE = 60;

    /** Inside the building, beyond its outside walls */
    private static final double BEHIND_FACADE = 60;

    private static final double PLATFORM_WIDTH = 300;

    private static final double STAIRS_WIDTH = 90;
}
