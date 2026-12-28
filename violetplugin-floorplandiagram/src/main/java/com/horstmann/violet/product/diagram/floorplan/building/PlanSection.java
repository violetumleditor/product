package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;

import com.horstmann.violet.product.diagram.abstracts.node.INode;

/**
 * The sheet of the section of the building: the section drawn from its plans, always there, and what the user lays upon it
 * (dimensions, texts). It shows the building cut where it tells most ({@link SectionCuts}), as asked for a building permit, with the
 * volumes seen beyond ({@link SectionElevation}); the openings of the facades are on their own drawings ({@link PlanFacade}). The user only chooses whether
 * it goes across the building or along it, and from which side it is seen.
 */
public class PlanSection extends PlanSheet
{
    /**
     * @return true if the building is cut along its ridge, false across it
     */
    public boolean isLengthwise()
    {
        return this.lengthwise != null;
    }

    public void setLengthwise(boolean newValue)
    {
        this.lengthwise = newValue ? Boolean.TRUE : null;
    }

    /**
     * @return true if it is seen from the back or from the right, false from the front or from the left
     */
    public boolean isFromOtherSide()
    {
        return this.fromOtherSide != null;
    }

    public void setFromOtherSide(boolean newValue)
    {
        this.fromOtherSide = newValue ? Boolean.TRUE : null;
    }

    /**
     * @return what the user chose, for an undo
     */
    List<Object> getChoice()
    {
        return Arrays.asList(isLengthwise(), isFromOtherSide(), this.through);
    }

    void setChoice(List<Object> choice)
    {
        setLengthwise((Boolean) choice.get(0));
        setFromOtherSide((Boolean) choice.get(1));
        this.through = (String) choice.get(2);
    }

    /**
     * @return the room the user wants it to go through, null to let it go where it tells the most
     */
    public RoomNode getThroughRoom()
    {
        if (this.through != null && getBuilding() != null)
        {
            for (PlanLevel aLevel : getBuilding().getLevels())
            {
                for (INode aNode : aLevel.getAllNodes())
                {
                    if (aNode instanceof RoomNode && this.through.equals(aNode.getId().getValue()))
                    {
                        return (RoomNode) aNode;
                    }
                }
            }
        }
        return null;
    }

    public void setThroughRoom(RoomNode room)
    {
        this.through = room == null ? null : room.getId().getValue();
    }

    /**
     * @return where the building is cut, from one side of it to the other, for most of the section; null while no wall is drawn
     */
    public SectionLine getLine()
    {
        List<SectionCuts.Cut> cuts = getCuts();
        return cuts.isEmpty() ? null : cuts.get(0).line();
    }

    /**
     * @return all the lines the building is cut along, the main one first; none while no wall is drawn
     */
    List<SectionCuts.Cut> getCuts()
    {
        if (getBuilding() == null)
        {
            return List.of();
        }
        List<Object> key = new ArrayList<Object>(getChoice());
        key.add(getBuilding().getRoofs().getRoofModel());
        key.add(getDrawing().getGround());
        RoomNode room = getThroughRoom();
        key.add(room == null ? null : room.getLocationOnGraph());
        for (PlanLevel aLevel : getBuilding().getLevels())
        {
            key.add(aLevel.getWallLayout());
            key.add(aLevel.getPlacedKey());
            key.add(aLevel.getSettings());
        }
        if (!key.equals(this.cutsKey))
        {
            this.cuts = computeCuts();
            this.cutsKey = key;
        }
        return this.cuts;
    }

    List<SectionCuts.Cut> computeCuts()
    {
        RoomNode room = getThroughRoom();
        return new SectionCuts(getBuilding(), computeAngle(), room == null ? null : room.getEnclosure()).getCuts();
    }

    /**
     * @return what is told while there is nothing to draw
     */
    String getEmptyText()
    {
        return PlanDrawing.getString("plan.section.noline");
    }

    private double computeAngle()
    {
        Rectangle2D bounds = new Rectangle2D.Double();
        for (PlanLevel aLevel : getBuilding().getLevels())
        {
            Rectangle2D levelBounds = aLevel.getWallLayout().getSolidUnion().getBounds2D();
            bounds = bounds.isEmpty() ? levelBounds : levelBounds.isEmpty() ? bounds : bounds.createUnion(levelBounds);
        }
        double angle = getAngleAcross(getBuilding().getRoofs().getRoofModel().getVisiblePieces(), bounds) + (isLengthwise() ? 90 : 0);
        // From left to right on the plans, else downwards: seen from the front, else from the left
        angle = Math.round((((angle % 180) + 180) % 180) * 10) / 10.0;
        angle = angle > 135 ? angle + 180 : angle;
        return isFromOtherSide() ? (angle + 180) % 360 : angle;
    }

    /**
     * @return where it is seen from: "front", "back", "left" or "right"; the bottom of the plans is the front
     */
    String getSide()
    {
        SectionLine line = getLine();
        Point2D view = line == null ? new Point2D.Double(isFromOtherSide() ? -1 : 1, 0) : line.getViewDirection();
        return Math.abs(view.getY()) > Math.abs(view.getX()) + 1e-6 ? view.getY() < 0 ? "front" : "back" : view.getX() > 0 ? "left" : "right";
    }

    /**
     * @return where it is seen from, in words
     */
    public String getSideText()
    {
        return PlanDrawing.getString("plan.section.from." + getSide());
    }

    /**
     * @return the direction telling most about the building: down its largest slope, so across the ridge; without roof, across its
     *         length
     */
    private double getAngleAcross(List<RoofPiece> slopes, Rectangle2D bounds)
    {
        RoofPiece largest = null;
        for (RoofPiece aSlope : slopes)
        {
            if (aSlope.getPlane().getSlope() > 1e-6 && (largest == null || aSlope.getSurface() > largest.getSurface() + 1))
            {
                largest = aSlope;
            }
        }
        if (largest == null)
        {
            return bounds.getWidth() >= bounds.getHeight() ? 90 : 0;
        }
        return Math.toDegrees(Math.atan2(largest.getPlane().b(), largest.getPlane().a()));
    }

    /**
     * @return the drawing of the section
     */
    public SectionNode getDrawing()
    {
        if (this.drawing == null)
        {
            this.drawing = new SectionNode();
        }
        if (this.drawing.getGraph() != this)
        {
            this.drawing.setGraph(this);
        }
        return this.drawing;
    }

    @Override
    List<Object> getDrawingKey()
    {
        List<Object> key = super.getDrawingKey();
        key.add(getDrawing().getDrawingKey());
        return key;
    }

    @Override
    PlanSheet findPlan(Point2D point)
    {
        return getDrawing().findPlan(point);
    }

    /**
     * Only the building itself, without what is written around it
     */
    @Override
    Rectangle2D getFrameBounds()
    {
        return getDrawing().getFrameBounds();
    }

    @Override
    void drawInFrame(Graphics2D g2, double scale)
    {
        getDrawing().drawInFrame(g2, scale, getBuilding().getSelectedPlan());
    }

    @Override
    public String getTitle()
    {
        return PlanDrawing.getString("plan.section.title");
    }

    @Override
    public Collection<INode> getAllNodes()
    {
        List<INode> nodes = new ArrayList<INode>(super.getAllNodes());
        nodes.add(getDrawing()); // below all the others
        return nodes;
    }

    /**
     * Nothing while there is no wall to cut
     */
    @Override
    public Rectangle2D getOwnBounds()
    {
        return getLine() == null && super.getAllNodes().isEmpty() ? null : getClipBounds();
    }

    @Override
    public Rectangle2D getClipBounds()
    {
        Rectangle2D bounds = getDrawing().getBounds();
        if (!super.getAllNodes().isEmpty())
        {
            bounds.add(super.getClipBounds());
        }
        return bounds;
    }

    @Override
    protected void drawAutomaticDimensions(Graphics2D g2)
    {
        getDrawing().draw(g2);
    }

    @Override
    public void draw(Graphics2D g2, Predicate<Object> isDrawn)
    {
        if (isDrawn == null || isDrawn.test(getDrawing()))
        {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            getDrawing().draw(g2);
        }
        super.draw(g2, isDrawn);
    }

    /**
     * Draws it on a page, its texts larger if its scale is small
     */
    void drawForPage(Graphics2D g2, int scale)
    {
        getDrawing().setTextScale(Math.max(1, Math.min(MAX_TEXT_SCALE, scale / USUAL_SCALE)));
        try
        {
            draw(g2);
        }
        finally
        {
            getDrawing().setTextScale(1);
        }
    }

    /** The texts are made for 1/75 */
    private static final double USUAL_SCALE = 75;

    private static final double MAX_TEXT_SCALE = 1.7;

    /**
     * The drawing of the section is always there
     */
    @Override
    public void removeNode(INode... nodesToRemove)
    {
        List<INode> others = new ArrayList<INode>(Arrays.asList(nodesToRemove));
        others.remove(getDrawing());
        if (!others.isEmpty())
        {
            super.removeNode(others.toArray(new INode[0]));
        }
    }

    /**
     * Its drawing, which was never removed, may be put back by an undo. An element of the building goes on its plan.
     */
    @Override
    public boolean addNode(INode newNode, Point2D p)
    {
        if (newNode == getDrawing())
        {
            return true;
        }
        if (!SectionDrop.isForPlans(newNode))
        {
            return super.addNode(newNode, p);
        }
        SectionDrop.Place place = findPlace(newNode, p);
        this.laidNode = place == null ? null : place.laying().get();
        return this.laidNode != null;
    }

    @Override
    public boolean canAddNode(INode newNode, Point2D p)
    {
        return SectionDrop.isForPlans(newNode) ? findPlace(newNode, p) != null : super.canAddNode(newNode, p);
    }

    private SectionDrop.Place findPlace(INode node, Point2D p)
    {
        double[] place = getLine() == null ? null : getDrawing().toSection(p);
        return place == null ? null : new SectionDrop(this).find(node, place[0], place[1]);
    }

    /**
     * An element of the building is shown where it would lie on the section
     */
    @Override
    public Shape getDropShape(INode node, Point2D p)
    {
        SectionDrop.Place place = SectionDrop.isForPlans(node) ? findPlace(node, p) : null;
        return place == null ? null : getDrawing().toGraph(place.shape());
    }

    /**
     * @return what the last element dropped here laid on the plans; null once it is asked
     */
    INode takeLaidNode()
    {
        INode node = this.laidNode;
        this.laidNode = null;
        return node;
    }

    /**
     * The drawing itself is no element to choose: what it shows is ({@link EditSectionBehavior})
     */
    @Override
    public INode findNodeUnderMarkers(Point2D p)
    {
        INode node = super.findNodeUnderMarkers(p);
        return node == getDrawing() ? null : node;
    }

    @Override
    public INode findNode(Point2D p)
    {
        INode node = super.findNode(p);
        return node == getDrawing() ? null : node;
    }

    /**
     * The section stays below all the others
     */
    @Override
    public void changeParent(INode node, INode newParent, int rank)
    {
        if (node != getDrawing())
        {
            super.changeParent(node, newParent, rank);
        }
    }

    @Override
    protected boolean isAccepting(INode node)
    {
        return super.isAccepting(node) || SectionDrop.isForPlans(node);
    }

    private SectionNode drawing;

    /** On another sheet */
    private transient INode laidNode;

    /** Null = across the ridge */
    private Boolean lengthwise;

    /** Null = from the front or from the left */
    private Boolean fromOtherSide;

    /** Identifier of the label of the room it goes through, null = where it tells the most */
    private String through;

    private transient List<SectionCuts.Cut> cuts = List.of();

    /** What they were computed from */
    private transient List<Object> cutsKey;
}
