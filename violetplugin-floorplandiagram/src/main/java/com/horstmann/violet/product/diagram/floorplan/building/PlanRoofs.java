package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import com.horstmann.violet.framework.util.ScreenDrawing;
import com.horstmann.violet.product.diagram.abstracts.Id;
import com.horstmann.violet.product.diagram.abstracts.node.INode;

/**
 * The sheet of the roofs of the building, seen from above: the roofs of all its levels, cutting each other, with the roof windows,
 * dormers and chimneys lying on them, upon the walls of the levels in dashes.
 */
public class PlanRoofs extends PlanSheet
{
    @Override
    public String getTitle()
    {
        return PlanDrawing.getString("plan.sheet.roofs");
    }

    /**
     * @return the roofs
     */
    public List<RoofNode> getRoofNodes()
    {
        List<RoofNode> roofs = new ArrayList<RoofNode>();
        for (INode aNode : getAllNodes())
        {
            if (aNode instanceof RoofNode)
            {
                roofs.add((RoofNode) aNode);
            }
        }
        return roofs;
    }

    /**
     * @return what lies on them
     */
    public List<RoofElementNode> getElements()
    {
        List<RoofElementNode> elements = new ArrayList<RoofElementNode>();
        for (INode aNode : getAllNodes())
        {
            if (aNode instanceof RoofElementNode)
            {
                elements.add((RoofElementNode) aNode);
            }
        }
        return elements;
    }

    /**
     * What was following the mouse is dropped: each roof keeps its outline from now on
     */
    public void settle()
    {
        for (RoofNode aRoof : getRoofNodes())
        {
            aRoof.settle();
        }
        for (RoofElementNode anElement : getElements())
        {
            anElement.setFollowingMouse(false);
        }
    }

    /**
     * @return the roofs as they cut each other, computed once while nothing they depend on changes
     */
    RoofModel getRoofModel()
    {
        return PlanCache.get(this, "roofs", this::findRoofModel);
    }

    private RoofModel findRoofModel()
    {
        List<Object> key = new ArrayList<Object>();
        for (RoofNode aRoof : getRoofNodes())
        {
            key.add(aRoof);
            key.add(aRoof.getUndoState());
        }
        for (RoofElementNode anElement : getElements())
        {
            key.add(anElement);
            key.add(anElement.getRoofKey());
        }
        if (!key.isEmpty() && getBuilding() != null)
        {
            for (PlanLevel aLevel : getBuilding().getLevels())
            {
                key.add(aLevel.getWallLayout());
                key.add(aLevel.getElevation());
                key.add(aLevel.getStructureHeight());
                key.add(aLevel.isAttic());
            }
        }
        if (this.roofModel == null || !key.equals(this.roofModelKey))
        {
            this.roofModel = new RoofModel(getBuilding(), getRoofNodes(), getElements());
            this.roofModelKey = key;
        }
        return this.roofModel;
    }

    /**
     * @return the dimensions of what is laid on the roofs, made again once something changed
     */
    RoofDimensions getDimensions()
    {
        List<Object> key = new ArrayList<Object>();
        key.add(getRoofModel());
        getRoofNodes().forEach(aRoof -> key.add(aRoof.getDimensions()));
        getElements().forEach(anElement -> key.add(anElement.getDimensions()));
        if (this.dimensions == null || !key.equals(this.dimensionsKey))
        {
            this.dimensions = new RoofDimensions(this);
            this.dimensionsKey = key;
        }
        return this.dimensions;
    }

    @Override
    protected boolean isAccepting(INode node)
    {
        if (node instanceof OpeningNode)
        {
            return RoofElementNode.isForDormer(((OpeningNode) node).getKind());
        }
        if (node instanceof WallNode)
        {
            return ((WallNode) node).getKind() != WallKind.PARTITION;
        }
        return !(node instanceof SectionNode) && !(node instanceof RoomNode) && !(node instanceof PlacedNode)
                && !(node instanceof BeamNode);
    }

    /**
     * A window goes into the dormer it is dropped on; on a slope, a dormer is made around it. A wall is only drawn there, from a point
     * to another ({@link #createDormer}).
     */
    @Override
    public boolean canAddNode(INode newNode, Point2D p)
    {
        if (newNode instanceof WallNode)
        {
            return false;
        }
        if (newNode instanceof OpeningNode)
        {
            return isAccepting(newNode) && (findDormerNear(p) != null || isOnSlope(p));
        }
        return super.canAddNode(newNode, p);
    }

    @Override
    public boolean addNode(INode newNode, Point2D p)
    {
        if (!(newNode instanceof OpeningNode))
        {
            return !(newNode instanceof WallNode) && super.addNode(newNode, p);
        }
        OpeningNode window = (OpeningNode) newNode;
        if (window.getGraph() == this && window.getParent() instanceof RoofElementNode)
        {
            // Put back
            RoofElementNode dormer = (RoofElementNode) window.getParent();
            if (!dormer.getChildren().contains(window))
            {
                dormer.addChild(window, dormer.getChildren().size());
            }
            return true;
        }
        if (!canAddNode(window, p))
        {
            return false;
        }
        window.setId(new Id());
        RoofElementNode dormer = findDormerNear(p);
        if (dormer != null)
        {
            putInto(dormer, window, p);
            return true;
        }
        dormer = new RoofElementNode(window.getWidth() > WIDE_DORMER ? DormerKind.SHED : DormerKind.GABLED);
        dormer.setWidth(window.getWidth() + 2 * JAMB);
        if (window.getArch() != ArchKind.TRIANGLE)
        {
            dormer.setHeight(window.getHeight() + HEIGHT_AROUND);
        }
        dormer.addChild(window, 0);
        dormer.setGraph(this);
        dormer.layAt(p);
        dormer.setFollowingMouse(false);
        window.placeAt(dormer.getFront(), p);
        super.addNode(dormer, dormer.getLocation());
        return true;
    }

    /**
     * Lays a window in the front of a dormer, in place of those that place themselves and lie there
     */
    private void putInto(RoofElementNode dormer, OpeningNode window, Point2D p)
    {
        double middle = dormer.getFront().getPlaceOf(p).getX();
        List<OpeningNode> windows = dormer.getWindows();
        List<Boolean> areAutomatic = windows.stream().map(OpeningNode::isAutomatic).toList();
        // Those that stay keep the place they have
        windows.forEach(OpeningNode::keepPlace);
        for (int i = 0; i < windows.size(); i++)
        {
            OpeningNode aWindow = windows.get(i);
            double from = aWindow.getOffsetAlong();
            double to = from + aWindow.getWidth();
            if (areAutomatic.get(i) && middle + window.getWidth() / 2.0 > from && middle - window.getWidth() / 2.0 < to)
            {
                dormer.removeChild(aWindow);
            }
        }
        dormer.addChild(window, dormer.getChildren().size());
        window.placeAt(dormer.getFront(), p);
    }

    /**
     * @return the dormer at a point, or the one whose front is near it
     */
    private RoofElementNode findDormerNear(Point2D p)
    {
        RoofElementNode found = null;
        double nearest = FRONT_REACH;
        for (RoofElementNode anElement : getElements())
        {
            if (anElement.getKind() == RoofElementKind.DORMER)
            {
                double distance = anElement.contains(p) ? 0 : anElement.getFront().getDistanceTo(p);
                if (distance < nearest)
                {
                    nearest = distance;
                    found = anElement;
                }
            }
        }
        return found;
    }

    private boolean isOnSlope(Point2D p)
    {
        RoofModel.Host host = getRoofNodes().isEmpty() ? null : getRoofModel().findHost(p);
        return host != null && host.plane().getSlope() > 1e-6;
    }

    /**
     * A wall drawn on a slope is the front of a dormer, which gets its roof and windows by itself: two slopes, or only one for a wide
     * one
     *
     * @return the dormer, not added yet; null for a wall that goes up the slope (its side, which follows from its front) or lies on
     *         no slope
     */
    RoofElementNode createDormer(Point2D from, Point2D to)
    {
        Point2D middle = new Point2D.Double((from.getX() + to.getX()) / 2, (from.getY() + to.getY()) / 2);
        if (!isOnSlope(middle) || from.distance(to) < MIN_FRONT)
        {
            return null;
        }
        RoofPlane plane = getRoofModel().findHost(middle).plane();
        double slope = plane.getSlope();
        double up = ((to.getX() - from.getX()) * plane.a() + (to.getY() - from.getY()) * plane.b()) / slope;
        double across = Math.abs((to.getX() - from.getX()) * plane.b() - (to.getY() - from.getY()) * plane.a()) / slope;
        if (Math.abs(up) > across || across < MIN_FRONT)
        {
            return null;
        }
        RoofElementNode dormer = new RoofElementNode(across > WIDE_DORMER ? DormerKind.SHED : DormerKind.GABLED);
        dormer.setWidth((int) Math.round(across));
        dormer.layAt(middle);
        dormer.setFollowingMouse(false);
        dormer.setGraph(this);
        if (dormer.getForm() == DormerKind.SHED)
        {
            // Its roof goes into the slope before the ridge, if it stays high enough
            RoofBody body = getRoofModel().findHost(middle).body();
            double toRidge = (getRoofModel().getRidgeAltitude(body) - body.getTop(middle.getX(), middle.getY())) / slope;
            int height = (int) Math.floor(toRidge * (slope - dormer.getPitch() / 100.0));
            if (height < dormer.getHeight() && height >= MIN_RAISE)
            {
                dormer.setHeight(height);
            }
        }
        return dormer;
    }

    /**
     * A window stays in the front of a dormer: its own, or the one it is dragged near
     */
    @Override
    public void dragOpening(OpeningNode opening, Point2D center)
    {
        RoofElementNode dormer = findDormerNear(center);
        DormerFront ownFront = opening.getParent() instanceof RoofElementNode ? ((RoofElementNode) opening.getParent()).getFront() : null;
        DormerFront front = dormer == null ? ownFront : dormer.getFront();
        opening.moveTo(center);
        opening.showIn(front == ownFront ? null : front);
        opening.alignWith(getFacingOpenings());
    }

    /**
     * @return true if rooms may be laid under the roofs: one can at least go there, on all fours
     */
    boolean isRoomUnder()
    {
        PlanLevel attic = getBuilding().getAttic();
        for (RoofNode aRoof : attic == null ? getRoofNodes() : List.<RoofNode> of())
        {
            RoofBody body = getRoofModel().getBody(aRoof);
            PlanLevel level = getRoofModel().getLevel(aRoof);
            double floor = level.getElevation() + level.getStructureHeight() + PlanLevel.DEFAULT_FLOOR_THICKNESS;
            if (aRoof.getKind() != RoofKind.FLAT && getRoofModel().getRidgeAltitude(body) > floor + MIN_ATTIC_HEIGHT)
            {
                return true;
            }
        }
        return attic != null;
    }

    /**
     * Draws the slopes, pale, under the plan of the rooms they cover
     */
    void drawShadow(Graphics2D g2)
    {
        if (getRoofNodes().isEmpty())
        {
            return;
        }
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setStroke(new BasicStroke(1f));
        for (RoofPiece aPiece : getRoofModel().getVisiblePieces())
        {
            g2.setColor(SHADOW);
            g2.fill(aPiece.toCleanPath());
        }
        g2.setColor(SHADOW_LINE);
        for (RoofPiece aPiece : getRoofModel().getVisiblePieces())
        {
            List<Point2D> points = aPiece.getPoints();
            for (int i = 0; i < points.size(); i++)
            {
                if (aPiece.getSide(i) != RoofPiece.Side.SEAM)
                {
                    g2.draw(new Line2D.Double(points.get(i), points.get((i + 1) % points.size())));
                }
            }
        }
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    /**
     * Draws the partitions and the names of the rooms under the roofs, through them
     */
    private void drawRoomsUnder(Graphics2D g2)
    {
        PlanLevel attic = getBuilding().getAttic();
        if (attic == null || getBuilding().getActiveSheet() != this || !ScreenDrawing.isOnScreen(g2))
        {
            return;
        }
        for (INode aNode : attic.getAllNodes())
        {
            if (aNode instanceof WallNode && ((WallNode) aNode).getKind() != WallKind.EXTERIOR)
            {
                g2.setColor(THROUGH);
                g2.fill(attic.getWallLayout().getOutline((WallNode) aNode));
            }
            else if (aNode instanceof RoomNode)
            {
                PlanDrawing.drawText(g2, ((RoomNode) aNode).getPlainName(), 14, false, ((RoomNode) aNode).getSeed(), 0, THROUGH);
            }
        }
    }

    private Rectangle2D getWallsBounds()
    {
        Rectangle2D bounds = null;
        if (getBuilding() != null)
        {
            for (PlanLevel aLevel : getBuilding().getLevels())
            {
                Rectangle2D walls = aLevel.getFootprint().getBounds2D();
                bounds = walls.isEmpty() ? bounds : bounds == null ? walls : bounds.createUnion(walls);
            }
        }
        return bounds;
    }

    /**
     * The walls count, so that a roof can be laid on them
     */
    @Override
    public Rectangle2D getClipBounds()
    {
        Rectangle2D own = super.getOwnBounds();
        Rectangle2D walls = getWallsBounds();
        return own == null ? walls == null ? new Rectangle2D.Double() : walls : walls == null ? own : own.createUnion(walls);
    }

    @Override
    protected void drawAutomaticDimensions(Graphics2D g2)
    {
        getDimensions().draw(g2);
    }

    @Override
    public void draw(Graphics2D g2, Predicate<Object> isDrawn)
    {
        boolean isWithSurroundings = getBuilding() != null && (isDrawn == null || isDrawn.test(this));
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        if (isWithSurroundings)
        {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            for (PlanLevel aLevel : getBuilding().getLevels())
            {
                g2.setColor(WALLS);
                g2.fill(aLevel.getWallLayout().getSolidUnion());
            }
            g2.setColor(oldColor);
        }
        super.draw(g2, isDrawn);
        if (isWithSurroundings)
        {
            g2.setColor(PlanDrawing.THIN);
            g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 8, 5 }, 0));
            for (PlanLevel aLevel : getBuilding().getLevels())
            {
                g2.draw(aLevel.getFootprint());
            }
            drawRoomsUnder(g2);
            g2.setColor(oldColor);
            g2.setStroke(oldStroke);
            getDimensions().draw(g2);
        }
    }

    /**
     * What lies on a roof is found before it; a roof by what it covers, not by the box around it
     */
    @Override
    public INode findNodeUnderMarkers(Point2D p)
    {
        for (RoofElementNode anElement : getElements())
        {
            for (OpeningNode aWindow : anElement.getWindows())
            {
                if (aWindow.contains(p))
                {
                    return aWindow;
                }
            }
            if (anElement.contains(p))
            {
                return anElement;
            }
        }
        INode found = super.findNodeUnderMarkers(p);
        if (found != null && !(found instanceof RoofNode))
        {
            return found;
        }
        if (getRoofNodes().isEmpty())
        {
            return null;
        }
        RoofModel.Host host = getRoofModel().findHost(p);
        return host == null ? null : host.body().getRoof();
    }

    private transient RoofModel roofModel;

    private transient List<Object> roofModelKey;

    private transient RoofDimensions dimensions;

    private transient List<Object> dimensionsKey;

    /** Beside a window a dormer is made for, on each side, in cm */
    private static final int JAMB = 20;

    private static final int HEIGHT_AROUND = 20;

    /** Above this width, a dormer has a roof of one slope by default */
    private static final int WIDE_DORMER = 250;

    private static final double MIN_FRONT = 40;

    /** A lower raise isn't worth having windows */
    private static final int MIN_RAISE = 80;

    /** How far from the front of a dormer a window still goes into it */
    private static final double FRONT_REACH = 60;

    private static final Color WALLS = new Color(0xE4E2EC);

    private static final Color SHADOW = new Color(0xFBF3EE);

    private static final Color SHADOW_LINE = new Color(0xDDB9A6);

    private static final Color THROUGH = new Color(60, 50, 110, 110);

    /** Under the ridge, in cm: a lower attic only holds the insulation */
    private static final double MIN_ATTIC_HEIGHT = 80;
}
