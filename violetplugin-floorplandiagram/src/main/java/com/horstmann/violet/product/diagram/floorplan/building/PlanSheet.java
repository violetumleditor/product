package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Graphics2D;
import java.awt.geom.Area;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.beans.Transient;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;

import com.horstmann.violet.product.diagram.abstracts.AbstractGraph;
import com.horstmann.violet.product.diagram.abstracts.IGridSticker;
import com.horstmann.violet.product.diagram.abstracts.Id;
import com.horstmann.violet.product.diagram.abstracts.ToolCategory;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.IContainingNode;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.common.FreeTextNode;
import com.horstmann.violet.product.diagram.common.IStrokeNode;
import com.horstmann.violet.product.diagram.common.ShapeNode;

/**
 * A sheet of the plans of a building, chosen in the panel of the building: the plan of a level, a section, or all of them. Each one is a graph of its
 * own, holding what is drawn on it, so that its elements only see each other; the building ({@link IBuilding}) shows one at a time.
 */
public abstract class PlanSheet extends AbstractGraph implements IBuildingPlan
{
    /**
     * @return its name
     */
    public abstract String getTitle();

    @Override
    public IBuilding getBuilding()
    {
        return this.building;
    }

    /**
     * @return what its drawing depends on, compared to know whether its small picture is still right ({@link BuildingPicture})
     */
    List<Object> getDrawingKey()
    {
        List<Object> key = new ArrayList<Object>();
        key.add(getWallLayout());
        for (INode aNode : getAllNodes())
        {
            key.add(aNode);
            key.add(aNode.getLocationOnGraph());
            key.add(aNode.getBounds());
            if (aNode instanceof PlacedNode)
            {
                key.add(((PlacedNode) aNode).getUndoState());
            }
        }
        return key;
    }

    /**
     * @return how the user wants its automatic dimensions to be drawn
     */
    DimensionStyles getDimensionStyles()
    {
        if (this.styles == null)
        {
            this.styles = new DimensionStyles();
            this.styles.readText(this.dimensionStyles);
        }
        return this.styles;
    }

    /**
     * @return these choices as they are saved, null for none
     */
    String getDimensionStylesText()
    {
        return getDimensionStyles().toText();
    }

    void setDimensionStylesText(String newValue)
    {
        getDimensionStyles().readText(newValue);
        this.dimensionStyles = newValue;
    }

    /**
     * @return every dimension of this sheet, automatic or laid by the user, those not printed included
     */
    List<DrawnDimension> getDrawnDimensions()
    {
        return PlanCache.get(this, "dimensions", () -> {
            List<DrawnDimension> found = new ArrayList<DrawnDimension>(getDimensionStyles().find(this::drawAutomaticDimensions));
            for (INode aNode : getAllNodes())
            {
                if (aNode instanceof DimensionNode)
                {
                    DimensionNode dimension = (DimensionNode) aNode;
                    Point2D[] line = dimension.getDimensionLine();
                    found.add(new DrawnDimension(null, null, new Line2D.Double(line[0], line[1]), dimension.getStyle(), DimensionStyle.NORMAL,
                            null, dimension));
                }
            }
            return found;
        });
    }

    /**
     * Draws its automatic dimensions, maybe with other things: only asked to know which ones there are
     */
    protected void drawAutomaticDimensions(Graphics2D g2)
    {
        // None by default
    }

    /**
     * @return the part of it shown in a small frame
     */
    Rectangle2D getFrameBounds()
    {
        return getClipBounds();
    }

    /**
     * Draws it in a small frame
     *
     * @param scale of this frame
     */
    void drawInFrame(Graphics2D g2, double scale)
    {
        draw(g2);
    }

    /**
     * @param point a point of this sheet
     * @return the plan of the part of the building seen there (a level or the roofs), null if none
     */
    PlanSheet findPlan(Point2D point)
    {
        return null;
    }

    /**
     * Makes it a sheet of a building
     */
    public void setBuilding(IBuilding newValue)
    {
        this.building = newValue;
    }

    /**
     * Once a file is read, its elements are given the building as their graph: they are told again that they belong to this sheet
     */
    private void adoptNodes()
    {
        for (INode aNode : super.getAllNodes())
        {
            if (aNode.getGraph() != this)
            {
                aNode.setGraph(this);
            }
        }
    }

    @Override
    public Collection<INode> getAllNodes()
    {
        adoptNodes();
        return super.getAllNodes();
    }

    @Override
    public Rectangle2D getClipBounds()
    {
        adoptNodes();
        return super.getClipBounds();
    }

    /**
     * @return the place taken by what is drawn on it, null if it is empty
     */
    public Rectangle2D getOwnBounds()
    {
        return getAllNodes().isEmpty() ? null : super.getClipBounds();
    }

    @Override
    public List<INode> getNodePrototypes()
    {
        return this.building == null ? new ArrayList<INode>() : this.building.getNodePrototypes();
    }

    @Override
    public List<IEdge> getEdgePrototypes()
    {
        return this.building == null ? new ArrayList<IEdge>() : this.building.getEdgePrototypes();
    }

    @Override
    public List<ToolCategory> getToolCategories()
    {
        return this.building == null ? new ArrayList<ToolCategory>() : this.building.getToolCategories();
    }

    @Override
    @Transient
    public IGridSticker getGridSticker()
    {
        return this.building == null ? super.getGridSticker() : this.building.getGridSticker();
    }

    @Override
    public WallLayout getWallLayout()
    {
        return PlanCache.get(this, "walls", this::findWallLayout);
    }

    private WallLayout findWallLayout()
    {
        List<WallNode> walls = new ArrayList<WallNode>();
        List<OpeningNode> openings = new ArrayList<OpeningNode>();
        StringBuilder signature = new StringBuilder();
        for (INode aNode : getAllNodes())
        {
            if (aNode instanceof WallNode)
            {
                WallNode aWall = (WallNode) aNode;
                walls.add(aWall);
                signature.append(System.identityHashCode(aWall)).append(aWall.getStartOnGraph()).append(aWall.getEndOnGraph())
                        .append(aWall.getReversed()).append(aWall.getKind())
                        .append(aWall.getBlockThickness()).append(',').append(aWall.getInsulationThickness())
                        .append(aWall.getPartition()).append(aWall.getInsulationSide()).append(aWall.getDimensions())
                        .append(aWall.isUnlinked(true)).append(aWall.isUnlinked(false)).append(';');
            }
            else if (aNode instanceof OpeningNode)
            {
                OpeningNode anOpening = (OpeningNode) aNode;
                openings.add(anOpening);
                signature.append(System.identityHashCode(anOpening)).append(System.identityHashCode(anOpening.getWall()))
                        .append(anOpening.getKind()).append(anOpening.getWidth()).append(',').append(anOpening.getHeight())
                        .append(',').append(anOpening.getPosition()).append(anOpening.getGrille()).append(anOpening.getFaceKey()).append(';');
            }
        }
        String key = signature.toString();
        if (this.wallLayout == null || !key.equals(this.wallLayoutKey))
        {
            this.wallLayout = new WallLayout(walls, openings);
            this.wallLayout.setOutsideShapes(this::getOutsideShapes);
            this.wallLayout.setStairsShapes(this::getStairsShapes);
            this.wallLayout.setLowerStorey(this::getLowerStorey);
            this.wallLayout.setDimensionStyles(getDimensionStyles());
            this.wallLayoutKey = key;
        }
        return this.wallLayout;
    }

    /**
     * @return the stairs seen inside
     */
    protected List<Area> getStairsShapes()
    {
        List<Area> shapes = new ArrayList<Area>();
        PlacedNode.findAll(this, StairsNode.class).stream().filter(aNode -> !aNode.isOutside()).forEach(aNode -> shapes.add(aNode.getArea()));
        return shapes;
    }

    /**
     * @return what stands outside against the walls
     */
    protected List<Area> getOutsideShapes()
    {
        List<Area> shapes = new ArrayList<Area>();
        PlacedNode.findAll(this, PlacedNode.class).stream().filter(PlacedNode::isOutside).forEach(aNode -> shapes.add(aNode.getArea()));
        return shapes;
    }

    /**
     * @return what the storey below covers, empty if there is none above the ground
     */
    protected Area getLowerStorey()
    {
        return new Area();
    }

    @Override
    public boolean isPaintingWalls()
    {
        return this.isPaintingWalls;
    }

    @Override
    public void paintWallsOnce(Graphics2D g2)
    {
        if (this.isPaintingWalls && !this.areWallsPainted)
        {
            this.areWallsPainted = true;
            getWallLayout().paint(g2, null, getRoomsWithoutDimensions());
        }
    }

    @Override
    public List<RoomDimension> getRoomDimensions()
    {
        return getWallLayout().getRoomDimensions(getRoomsWithoutDimensions());
    }

    /**
     * @return the points of the rooms whose label hides their inside dimensions
     */
    protected List<Point2D> getRoomsWithoutDimensions()
    {
        List<Point2D> roomsWithoutDimensions = new ArrayList<Point2D>();
        for (INode aNode : getAllNodes())
        {
            if (aNode instanceof RoomNode && !((RoomNode) aNode).getDimensions())
            {
                roomsWithoutDimensions.add(((RoomNode) aNode).getSeed());
            }
        }
        return roomsWithoutDimensions;
    }

    /**
     * The first wall drawn draws them all, so that they merge at their corners
     */
    @Override
    public void draw(Graphics2D g2, Predicate<Object> isDrawn)
    {
        adoptNodes();
        boolean wasPaintingWalls = this.isPaintingWalls;
        boolean wereWallsPainted = this.areWallsPainted;
        this.isPaintingWalls = true;
        this.areWallsPainted = false;
        try
        {
            super.draw(g2, isDrawn);
        }
        finally
        {
            this.isPaintingWalls = wasPaintingWalls;
            this.areWallsPainted = wereWallsPainted;
        }
    }

    private Rectangle2D getBoundsOnGraph(INode node)
    {
        Rectangle2D bounds = node.getBounds();
        Point2D location = node.getLocationOnGraph();
        return new Rectangle2D.Double(location.getX(), location.getY(), bounds.getWidth(), bounds.getHeight());
    }

    /**
     * @param point a point of the plan
     * @return the wall nearest to the point within reach (an opening dropped there goes into it), null if none
     */
    public WallNode findWallNear(Point2D point)
    {
        WallNode found = null;
        double foundDistance = Double.MAX_VALUE;
        for (INode aNode : getAllNodes())
        {
            if (!(aNode instanceof WallNode))
            {
                continue;
            }
            WallNode aWall = (WallNode) aNode;
            Point2D s = aWall.getStartOnGraph();
            Point2D e = aWall.getEndOnGraph();
            double[] faces = aWall.getFaceOffsets();
            double length = Math.max(s.distance(e), 1e-9);
            double dx = (e.getX() - s.getX()) / length;
            double dy = (e.getY() - s.getY()) / length;
            double along = (point.getX() - s.getX()) * dx + (point.getY() - s.getY()) * dy;
            double across = -(point.getX() - s.getX()) * dy + (point.getY() - s.getY()) * dx;
            if (along < -WALL_REACH || along > length + WALL_REACH)
            {
                continue;
            }
            double middle = (faces[0] + faces[1]) / 2;
            double distance = Math.max(0, Math.abs(across - middle) - (faces[1] - faces[0]) / 2);
            if (distance < WALL_REACH && distance < foundDistance)
            {
                found = aWall;
                foundDistance = distance;
            }
        }
        return found;
    }

    @Override
    public boolean addNode(INode newNode, Point2D p)
    {
        if (!isAccepting(newNode))
        {
            return false;
        }
        if (newNode.getParent() == null && getRank(newNode) >= 0)
        {
            newNode.setLocation(p); // already there
            return true;
        }
        if (newNode instanceof OpeningNode)
        {
            WallNode wall = findWallNear(p);
            newNode.setId(new Id());
            newNode.setGraph(this);
            if (wall == null)
            {
                // Dragged from the tool bar, it lies on the graph by itself until it comes near a wall, so that it is seen
                changeParent(newNode, null, -1);
                newNode.setLocation(p);
                return true;
            }
            wall.addChild(newNode, wall.getChildren().size());
            ((OpeningNode) newNode).placeAt(wall, p);
            return true;
        }
        if (isBuildingElement(newNode))
        {
            newNode.setId(new Id());
            newNode.setGraph(this);
            if (newNode instanceof RoofNode)
            {
                ((RoofNode) newNode).startFitting();
            }
            newNode.setLocation(p);
            changeParent(newNode, null, -1);
            return true;
        }
        return super.addNode(newNode, p);
    }

    @Override
    public boolean connect(IEdge e, INode start, Point2D startLocation, INode end, Point2D endLocation)
    {
        return getAllEdges().contains(e) || super.connect(e, start, startLocation, end, endLocation);
    }

    @Override
    public boolean canAddNode(INode newNode, Point2D p)
    {
        if (!isAccepting(newNode))
        {
            return false;
        }
        if (newNode instanceof OpeningNode)
        {
            return findWallNear(p) != null;
        }
        return isBuildingElement(newNode) || super.canAddNode(newNode, p);
    }

    /**
     * @return false for an element that has no place on this kind of sheet (a wall on a section)
     */
    protected boolean isAccepting(INode node)
    {
        return !(node instanceof SectionNode) && !isRoofElement(node) && !PlanSite.isForSite(node);
    }

    /**
     * @return true for the elements of the building that always go on the graph itself (walls, rooms, roofs...)
     */
    private boolean isBuildingElement(INode node)
    {
        return node instanceof TwoPointNode || node instanceof RoomNode || isRoofElement(node) || node instanceof SurfaceTableNode
                || node instanceof PlacedNode;
    }

    /**
     * @return true for a roof and what lies on it, which are only drawn on the sheet of the roofs
     */
    protected boolean isRoofElement(INode node)
    {
        return node instanceof RoofNode || node instanceof RoofElementNode;
    }

    /**
     * The section is no element of its sheet: it holds no link
     */
    @Override
    protected boolean isGenericEdgeAllowed(INode start, INode end)
    {
        return !isWithoutLink(start) && !isWithoutLink(end);
    }

    private boolean isWithoutLink(INode node)
    {
        return node instanceof SectionNode || isRoofElement(node) || node instanceof PlacedNode;
    }

    @Override
    protected boolean isMovedByDrop(INode node)
    {
        return node instanceof OpeningNode;
    }

    /**
     * An opening dragged onto another wall is drawn there at once, and moves into it when released: the wall nearest to where it
     * is dragged, unless it is still upon its own wall
     */
    @Override
    public INode findNewParentOnDrop(INode draggedNode, Point2D p)
    {
        if (!(draggedNode instanceof OpeningNode))
        {
            return null;
        }
        OpeningNode opening = (OpeningNode) draggedNode;
        Point2D center = opening.getWantedCenter();
        WallNode ownWall = opening.getParentWall();
        WallNode wall = findWallNear(center);
        if (ownWall != null && (wall == null || ownWall.getDistanceTo(center) <= OWN_WALL_REACH))
        {
            wall = ownWall;
        }
        opening.showIn(wall);
        opening.alignWith(getFacingOpenings());
        return wall;
    }

    /**
     * Shows an opening where it is dragged: in the wall near it, else on the plan by itself. Once out of its wall, it goes into the
     * wall it is shown in ({@link OpeningNode#getWall}) when it is released.
     *
     * @param center where its middle is dragged to
     */
    public void dragOpening(OpeningNode opening, Point2D center)
    {
        WallNode ownWall = opening.getParentWall();
        WallNode wall = ownWall != null && ownWall.getDistanceTo(center) <= OWN_WALL_REACH ? ownWall : findWallNear(center);
        if (ownWall != null && wall != ownWall)
        {
            changeParent(opening, null, -1);
        }
        opening.moveTo(center);
        opening.showIn(wall);
        opening.alignWith(getFacingOpenings());
    }

    /**
     * @return the openings a dragged one may line up with: those of this sheet
     */
    public List<OpeningNode> getFacingOpenings()
    {
        List<OpeningNode> openings = new ArrayList<OpeningNode>();
        for (INode aNode : getAllNodes())
        {
            if (aNode instanceof OpeningNode)
            {
                openings.add((OpeningNode) aNode);
            }
        }
        return openings;
    }

    /**
     * Only the drawing of an element catches the mouse, not the box around it (a slanting wall, the arc of a door): first the
     * openings, then the dimensions, the other elements, the walls, the stairs and terraces, and last the elements lying in background
     * (a section, grouping areas), the smallest first
     */
    @Override
    public INode findNodeUnderMarkers(Point2D p)
    {
        INode opening = null;
        INode line = null;
        INode other = null;
        INode wall = null;
        PlacedNode placed = null;
        IContainingNode smallestContainer = null;
        INode beam = null;
        for (INode n : getAllNodes())
        {
            if (n instanceof IStrokeNode)
            {
                continue;
            }
            if (IContainingNode.isContaining(n))
            {
                if (getBoundsOnGraph(n).contains(p)
                        && (smallestContainer == null || ((IContainingNode) n).getArea() < smallestContainer.getArea()))
                {
                    smallestContainer = (IContainingNode) n;
                }
                continue;
            }
            if (n instanceof OpeningNode || n instanceof PostNode)
            {
                if (opening == null && n.contains(p))
                {
                    opening = n;
                }
            }
            else if (n instanceof BeamNode)
            {
                if (beam == null && n.contains(p))
                {
                    beam = n;
                }
            }
            else if (n instanceof DimensionNode)
            {
                if (line == null && n.contains(p))
                {
                    line = n;
                }
            }
            else if (n instanceof WallNode)
            {
                if (wall == null && n.contains(p))
                {
                    wall = n;
                }
            }
            else if (n instanceof PlacedNode)
            {
                // The steps before the terrace they lie upon
                if ((placed == null || placed instanceof PlatformNode && !(n instanceof PlatformNode) || n instanceof CanopyNode) && n.contains(p))
                {
                    placed = (PlacedNode) n;
                }
            }
            else if (other == null && isUnder(n, p))
            {
                other = n;
            }
        }
        if (other instanceof FreeTextNode)
        {
            return other;
        }
        for (INode aFound : new INode[] { opening, line, other, wall, beam, placed })
        {
            if (aFound != null)
            {
                return aFound;
            }
        }
        return smallestContainer;
    }

    private boolean isUnder(INode node, Point2D p)
    {
        if (node instanceof ShapeNode || node instanceof FreeTextNode)
        {
            return node.contains(p) || (node.getOutsideLabelBounds() != null && node.getOutsideLabelBounds().contains(p));
        }
        return getBoundsOnGraph(node).contains(p);
    }

    private transient IBuilding building;

    /** What the user chose for some automatic dimensions, null for nothing */
    private String dimensionStyles;

    private transient DimensionStyles styles;

    private transient WallLayout wallLayout;

    private transient String wallLayoutKey;

    private transient boolean isPaintingWalls;

    private transient boolean areWallsPainted;

    /** How far from a wall an opening dropped still goes into it */
    private static final double WALL_REACH = 60;

    /** Distance from its own wall within which a dragged opening stays in it, even nearer to another wall (at a corner) */
    private static final double OWN_WALL_REACH = 20;
}
