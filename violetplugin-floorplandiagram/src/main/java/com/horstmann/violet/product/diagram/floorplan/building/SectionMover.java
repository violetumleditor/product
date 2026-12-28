package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import com.horstmann.violet.product.diagram.abstracts.node.INode;

/**
 * Moves an element of the plans dragged on the section: an opening along its wall and up or down, what lies on a roof upon its slope,
 * a wall across the section with the walls linked to it, stairs and terraces along the section, a roof up or down. Every step starts
 * again from where it was at the beginning.
 */
final class SectionMover
{
    /**
     * @param zoom of the view: what attracts does so from the same distance on the screen
     */
    SectionMover(PlanSection section, INode node, double zoom)
    {
        this.section = section;
        this.node = node;
        this.zoom = zoom;
        this.space = new SectionSpace(section);
        if (node instanceof OpeningNode)
        {
            OpeningNode opening = (OpeningNode) node;
            this.stateBefore = opening.getPlaceState();
            this.pointBefore = opening.getCutPoint(0.5);
            this.sillBefore = opening.getSill();
            Point2D first = opening.getCutPoint(0);
            Point2D second = opening.getCutPoint(1);
            this.dx = (second.getX() - first.getX()) / Math.max(1e-9, first.distance(second));
            this.dy = (second.getY() - first.getY()) / Math.max(1e-9, first.distance(second));
        }
        else if (node instanceof RoofElementNode)
        {
            this.pointBefore = ((RoofElementNode) node).getAnchor();
            this.host = ((RoofElementNode) node).findHost();
        }
        else if (node instanceof WallNode && node.getGraph() instanceof PlanLevel)
        {
            this.links = new WallLinks(node.getGraph(), List.of((WallNode) node));
            this.pointBefore = ((WallNode) node).getStartOnGraph();
            this.endBefore = ((WallNode) node).getEndOnGraph();
            double length = Math.max(1e-9, this.pointBefore.distance(this.endBefore));
            this.dx = -(this.endBefore.getY() - this.pointBefore.getY()) / length;
            this.dy = (this.endBefore.getX() - this.pointBefore.getX()) / length;
        }
        else if (node instanceof PlacedNode)
        {
            PlacedNode placed = (PlacedNode) node;
            this.stateBefore = placed.getUndoState();
            this.pointBefore = placed.getCenter();
            this.wasOutside = placed.isOutside();
            this.wasStanding = placed.findBackFace() != null;
            findSteps(placed);
        }
        else if (node instanceof RoofNode)
        {
            this.sillBefore = ((RoofNode) node).getStart();
        }
        findMagnets();
    }

    /**
     * The steps standing against a terrace go with it
     */
    private void findSteps(PlacedNode platform)
    {
        for (StairsNode aStaircase : platform instanceof PlatformNode ? platform.getLevel().getStairs() : List.<StairsNode> of())
        {
            if (aStaircase.isOutside() && aStaircase.findPlatform() == platform)
            {
                this.steps.add(aStaircase);
                this.stepPlaces.add(platform.toOwn(aStaircase.getAnchor()));
                this.stepAngles.add(aStaircase.getAngle() - platform.getAngle());
            }
        }
    }

    /**
     * What may attract it: the middles, the tops and the bottoms of the openings and dormers seen, and the middle of the building
     */
    private void findMagnets()
    {
        for (SectionTarget aTarget : this.section.getDrawing().getTargets())
        {
            boolean isSame = aTarget.node() == this.node || aTarget.node().getParent() == this.node || this.node.getParent() == aTarget.node();
            if (!isSame && (aTarget.node() instanceof OpeningNode || aTarget.node() instanceof RoofElementNode))
            {
                Rectangle2D bounds = aTarget.shape().getBounds2D();
                this.places.add(new Point2D.Double(bounds.getCenterX(), bounds.getCenterY()));
                if (aTarget.node() instanceof OpeningNode)
                {
                    this.heights.add(new Point2D.Double(bounds.getCenterX(), bounds.getMinY()));
                    this.heights.add(new Point2D.Double(bounds.getCenterX(), bounds.getMaxY()));
                }
            }
        }
        double[] extent = this.section.getDrawing().getExtent();
        this.places.add(new Point2D.Double((extent[0] + extent[1]) / 2, 0));
    }

    /**
     * @return true if it moves along the section
     */
    boolean isMovedAlong()
    {
        if (this.node.getGraph() instanceof PlanSite)
        {
            return false; // the plot and what stands on it are laid on their own plan
        }
        return this.node instanceof RoofElementNode ? this.host != null
                : this.node instanceof PlacedNode || (this.node instanceof OpeningNode || this.links != null) && Math.abs(getShare()) > MIN_SHARE;
    }

    /**
     * @return true if it moves up and down
     */
    boolean isMovedUp()
    {
        return this.node instanceof RoofNode || this.node instanceof OpeningNode && ((OpeningNode) this.node).getKind().hasSill()
                || this.node instanceof RoofElementNode && this.host != null && getFacing() != 0;
    }

    /**
     * @return how much of its way goes along the section
     */
    private double getShare()
    {
        return this.space.getShareAlong(this.dx, this.dy);
    }

    /**
     * @return how much its slope rises in the direction one looks at, 0 where the section goes up the slope itself
     */
    private double getFacing()
    {
        RoofPlane plane = this.host.plane();
        double rise = plane.a() * this.space.getView().getX() + plane.b() * this.space.getView().getY();
        return Math.abs(rise) > MIN_SHARE * plane.getSlope() ? rise : 0;
    }

    /**
     * Moves it from where it was at the beginning
     *
     * @param distance along the section
     * @param isFree true for no magnet
     */
    void move(double distance, double up, boolean isFree)
    {
        this.isFree = isFree;
        if (this.node instanceof OpeningNode)
        {
            moveOpening((OpeningNode) this.node, distance, up);
        }
        else if (this.node instanceof RoofElementNode && this.host != null)
        {
            moveOnRoof((RoofElementNode) this.node, distance, up);
        }
        else if (this.links != null && isMovedAlong())
        {
            moveWall((WallNode) this.node, distance / getShare());
        }
        else if (this.node instanceof PlacedNode && isMovedAlong())
        {
            PlacedNode placed = (PlacedNode) this.node;
            placed.setUndoState(this.stateBefore);
            placed.dragTo(this.space.move(this.pointBefore, distance, 0), this.wasOutside, this.wasStanding, isFree ? 0 : getReach());
            for (int i = 0; i < this.steps.size(); i++)
            {
                this.steps.get(i).setAngle(placed.getAngle() + this.stepAngles.get(i));
                this.steps.get(i).layAt(placed.toPlan(this.stepPlaces.get(i).getX(), this.stepPlaces.get(i).getY()));
            }
        }
        else if (this.node instanceof RoofNode)
        {
            int start = Math.max(0, (int) Math.round(this.sillBefore + up));
            RoofNode roof = (RoofNode) this.node;
            roof.setStart(null);
            // On the walls, where a roof lies unless it is wanted elsewhere
            if (isFree || Math.abs(start - roof.getStart()) > getReach())
            {
                roof.setStart(!isFree && start < getReach() ? 0 : start);
            }
        }
    }

    private double getReach()
    {
        return REACH_PIXELS / this.zoom;
    }

    private void moveOpening(OpeningNode opening, double distance, double up)
    {
        opening.setPlaceState(this.stateBefore);
        if (isMovedAlong())
        {
            double way = distance / getShare();
            double place = this.space.getPlace(this.pointBefore) + distance;
            way += this.isFree ? 0 : getCorrection(this.places, place, true) / getShare();
            if (way != 0)
            {
                opening.moveTo(new Point2D.Double(this.pointBefore.getX() + this.dx * way, this.pointBefore.getY() + this.dy * way));
            }
        }
        if (!isMovedUp() || up == 0)
        {
            return;
        }
        double sill = this.sillBefore + up;
        double floor = opening.getFloorAltitude();
        double top = new OpeningFace(opening).getTop();
        double toTop = getCorrection(this.heights, floor + sill + top, false);
        double toBottom = getCorrection(this.heights, floor + sill, false);
        sill += this.isFree ? 0 : toTop == 0 || toBottom != 0 && Math.abs(toBottom) < Math.abs(toTop) ? toBottom : toTop;
        opening.setSill(null);
        // Its usual height comes first: in line with the doors
        if (this.isFree || Math.abs(opening.getSill() - sill) > getReach())
        {
            opening.setSill((int) Math.max(0, Math.round(sill)));
        }
    }

    /**
     * @return what brings a place, or an altitude, onto the nearest magnet; 0 if none is near
     */
    private double getCorrection(List<Point2D> magnets, double value, boolean isAlong)
    {
        double best = 0;
        double nearest = getReach();
        for (Point2D aMagnet : magnets)
        {
            double correction = (isAlong ? aMagnet.getX() : aMagnet.getY()) - value;
            if (Math.abs(correction) < nearest)
            {
                nearest = Math.abs(correction);
                best = correction;
            }
        }
        return best;
    }

    private void moveOnRoof(RoofElementNode element, double distance, double up)
    {
        RoofPlane plane = this.host.plane();
        double place = this.space.getPlace(this.pointBefore) + distance;
        double wayAlong = distance + (this.isFree || getFacing() == 0 && plane.getSlope() > 1e-6 ? 0 : getCorrection(this.places, place, true));
        double rise = (plane.a() * this.space.getAlong().getX() + plane.b() * this.space.getAlong().getY()) * wayAlong;
        double ahead = getFacing() == 0 ? 0 : (up - rise) / getFacing();
        Point2D former = element.getAnchor();
        element.layAt(PlanGeometry.clean(this.space.move(this.pointBefore, wayAlong, ahead)));
        if (element.findHost() == null)
        {
            element.layAt(former); // beyond the edge of the roof
        }
    }

    private void moveWall(WallNode wall, double way)
    {
        double corrected = way;
        if (!this.isFree)
        {
            corrected = Math.round(way);
            PlanSnapper snapper = new PlanSnapper(wall.getGraph(), this.zoom, this.links.getChangedWalls());
            boolean isVertical = Math.abs(this.dx) > Math.abs(this.dy);
            double part = isVertical ? this.dx : this.dy;
            for (boolean isStart : new boolean[] { true, false })
            {
                snapper.setPlacedWall(wall, isStart);
                Double toAlignment = Math.abs(part) < 0.999 ? null
                        : snapper.findAlignment(translate(isStart ? this.pointBefore : this.endBefore, way),
                                translate(isStart ? this.endBefore : this.pointBefore, way), isVertical);
                if (toAlignment != null)
                {
                    corrected = way + toAlignment / part;
                    break;
                }
            }
        }
        this.links.moveEnds(wall, translate(this.pointBefore, corrected), translate(this.endBefore, corrected));
        this.links.follow();
    }

    private Point2D translate(Point2D point, double way)
    {
        return new Point2D.Double(point.getX() + this.dx * way, point.getY() + this.dy * way);
    }

    /**
     * Once it is released
     */
    void settle()
    {
        if (this.links != null)
        {
            this.links.settle();
        }
    }

    /**
     * @return what it lines up with now
     */
    PlanGuides findGuides()
    {
        PlanGuides guides = new PlanGuides();
        SectionNode drawing = this.section.getDrawing();
        Rectangle2D bounds = null;
        for (SectionTarget aTarget : drawing.getTargets())
        {
            if (aTarget.node() == this.node)
            {
                Rectangle2D r = aTarget.shape().getBounds2D();
                bounds = bounds == null ? r : bounds.createUnion(r);
            }
        }
        if (bounds == null || !(this.node instanceof OpeningNode || this.node instanceof RoofElementNode))
        {
            return guides;
        }
        for (Point2D aPlace : isMovedAlong() ? this.places.subList(0, this.places.size() - 1) : List.<Point2D> of())
        {
            if (Math.abs(aPlace.getX() - bounds.getCenterX()) < SAME)
            {
                guides.add(drawing.toGraphPoint(bounds.getCenterX(), bounds.getCenterY()), drawing.toGraphPoint(bounds.getCenterX(), aPlace.getY()));
            }
        }
        for (Point2D aHeight : isMovedUp() && this.node instanceof OpeningNode ? this.heights : List.<Point2D> of())
        {
            for (double anAltitude : new double[] { bounds.getMinY(), bounds.getMaxY() })
            {
                if (Math.abs(aHeight.getY() - anAltitude) < SAME)
                {
                    guides.add(drawing.toGraphPoint(bounds.getCenterX(), anAltitude), drawing.toGraphPoint(aHeight.getX(), anAltitude));
                }
            }
        }
        return guides;
    }

    private final PlanSection section;

    private final INode node;

    private final double zoom;

    private final SectionSpace space;

    private Object stateBefore;

    private Point2D pointBefore;

    private Point2D endBefore;

    /** Sill of an opening, start of a roof */
    private int sillBefore;

    /** The way an opening or a wall goes on the plans, a unit vector */
    private double dx;

    private double dy;

    private RoofModel.Host host;

    private WallLinks links;

    private boolean wasOutside;

    private boolean wasStanding;

    private boolean isFree;

    private final List<StairsNode> steps = new ArrayList<StairsNode>();

    private final List<Point2D> stepPlaces = new ArrayList<Point2D>();

    private final List<Double> stepAngles = new ArrayList<Double>();

    /** Middles of the others, the one of the building last */
    private final List<Point2D> places = new ArrayList<Point2D>();

    private final List<Point2D> heights = new ArrayList<Point2D>();

    private static final double REACH_PIXELS = 7;

    /** Seen from its end, a wall or an opening doesn't move along the section */
    private static final double MIN_SHARE = 0.2;

    private static final double SAME = 0.6;
}
