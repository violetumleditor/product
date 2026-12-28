package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.node.INode;

/**
 * A straight wall of a building plan, between two points, in centimeters. An exterior wall is drawn along its outside face, its
 * thickness (blocks, then insulation inside) going to the right of the way it was drawn (inside a building drawn clockwise);
 * an interior wall and a partition are drawn along their axis. Walls whose ends meet merge at their corner, their layers
 * continuing into each other (see {@link WallLayout}, which draws all the walls of the plan at once), and follow each
 * other when one of them moves ({@link WallLinks}), unless the user unlinked them. Its height, used by the
 * sections and façades, is the one of its level unless it has its own.
 */
public class WallNode extends TwoPointNode
{
    public WallNode()
    {
        this(WallKind.EXTERIOR);
    }

    public WallNode(WallKind kind)
    {
        this.kind = kind;
    }

    public WallKind getKind()
    {
        return this.kind == null ? WallKind.EXTERIOR : this.kind;
    }

    /**
     * @return the thickness of the blocks (of the partition), in cm
     */
    public Integer getBlockThickness()
    {
        if (this.blockThickness != null)
        {
            return this.blockThickness;
        }
        return getKind() == WallKind.PARTITION ? getPartition().getThickness() : getKind().getDefaultBlockThickness();
    }

    public void setBlockThickness(Integer newValue)
    {
        keepEndsInPlace(() -> this.blockThickness = newValue == null ? null : Math.max(1, Math.min(MAX_THICKNESS, newValue)));
    }

    /**
     * @return what a partition is made of
     */
    public PartitionKind getPartition()
    {
        return this.partition == null ? PartitionKind.SIMPLE : this.partition;
    }

    /**
     * It takes the usual thickness of its kind
     */
    public void setPartition(PartitionKind newValue)
    {
        if (newValue != getPartition())
        {
            keepEndsInPlace(() -> {
                this.partition = newValue == PartitionKind.SIMPLE ? null : newValue;
                this.blockThickness = null;
            });
        }
    }

    /**
     * @return true for a partition keeping the warmth of the rooms from the garage
     */
    public boolean isInsulatedPartition()
    {
        return getKind() == WallKind.PARTITION && getPartition() == PartitionKind.INSULATED;
    }

    /**
     * @return the thickness of the insulation of an exterior or bearing wall, in cm (0 for a partition, all its thickness being told
     *         at once)
     */
    public Integer getInsulationThickness()
    {
        if (getKind() == WallKind.PARTITION)
        {
            return 0;
        }
        return this.insulationThickness == null ? getKind().getDefaultInsulationThickness() : this.insulationThickness;
    }

    public void setInsulationThickness(Integer newValue)
    {
        keepEndsInPlace(
                () -> this.insulationThickness = newValue == null ? null : Math.max(0, Math.min(MAX_THICKNESS, newValue)));
    }

    public InsulationSide getInsulationSide()
    {
        return this.insulationSide == null ? InsulationSide.INSIDE : this.insulationSide;
    }

    public void setInsulationSide(InsulationSide newValue)
    {
        this.insulationSide = InsulationSide.INSIDE.equals(newValue) ? null : newValue;
    }

    /**
     * @return true if the thickness of an exterior wall goes to the left of the way it was drawn (a building drawn
     *         counterclockwise); for a bearing wall, if its insulation lies at the left of this way
     */
    public Boolean getReversed()
    {
        return Boolean.TRUE.equals(this.reversed);
    }

    public void setReversed(Boolean newValue)
    {
        this.reversed = Boolean.TRUE.equals(newValue) ? Boolean.TRUE : null;
    }

    /**
     * @return what its outside is covered with
     */
    public WallCladding getCladding()
    {
        return this.cladding == null ? WallCladding.RENDER : this.cladding;
    }

    public void setCladding(WallCladding newValue)
    {
        this.cladding = newValue == WallCladding.RENDER ? null : newValue;
    }

    /**
     * @return its own height in cm, null for the height of its level
     */
    public Integer getHeight()
    {
        return this.height;
    }

    public void setHeight(Integer newValue)
    {
        this.height = newValue == null || newValue <= 0 ? null : newValue;
    }

    /**
     * @return true if the dimensions of an exterior wall are written outside it (its length, its openings and piers)
     */
    public Boolean getDimensions()
    {
        return !Boolean.FALSE.equals(this.dimensions);
    }

    public void setDimensions(Boolean newValue)
    {
        this.dimensions = Boolean.FALSE.equals(newValue) ? Boolean.FALSE : null;
    }

    /**
     * @return how the dimensions of an exterior wall are drawn: as usual, lighter, or only on the screen (not printed)
     */
    public DimensionStyle getDimensionStyle()
    {
        return DimensionStyle.of(this.dimensionStyle);
    }

    public void setDimensionStyle(DimensionStyle newValue)
    {
        this.dimensionStyle = DimensionStyle.NORMAL.equals(newValue) ? null : newValue;
    }

    /**
     * @return its length, in cm, along the line it was drawn on (its outside face for an exterior wall)
     */
    public Double getLength()
    {
        return getDistance();
    }

    /**
     * Changes its length, its start staying where it is: its end moves along the wall, and the walls joined to its end follow
     */
    public void setLength(Double newValue)
    {
        if (newValue == null || newValue < 1)
        {
            return;
        }
        Point2D start = getStartOnGraph();
        Point2D end = getEndOnGraph();
        double length = start.distance(end);
        double dx = length < 1e-9 ? 1 : (end.getX() - start.getX()) / length;
        double dy = length < 1e-9 ? 0 : (end.getY() - start.getY()) / length;
        Point2D newEnd = new Point2D.Double(start.getX() + dx * newValue, start.getY() + dy * newValue);
        WallLinks links = new WallLinks(getGraph(), List.of(this));
        links.moveEnds(this, start, newEnd);
        links.follow();
        links.settle();
    }

    /**
     * @return its start or its end, on the graph
     */
    public Point2D getEnd(boolean isStart)
    {
        return isStart ? getStartOnGraph() : getEndOnGraph();
    }

    /**
     * @return true if the user unlinked this end from the walls it touches: it neither joins nor follows them
     */
    public boolean isUnlinked(boolean isStart)
    {
        return Boolean.TRUE.equals(isStart ? this.startUnlinked : this.endUnlinked);
    }

    public void setUnlinked(boolean isStart, boolean isUnlinked)
    {
        Boolean value = isUnlinked ? Boolean.TRUE : null;
        if (isStart)
        {
            this.startUnlinked = value;
        }
        else
        {
            this.endUnlinked = value;
        }
    }

    /**
     * @return true if one of its ends and an end of another wall are linked: at the same place, none of them unlinked by the user
     */
    public boolean isLinkedAtCorner(boolean isStart, WallNode other, boolean isOtherStart)
    {
        return !isUnlinked(isStart) && !other.isUnlinked(isOtherStart) && isAtCorner(isStart, other, isOtherStart);
    }

    private boolean isAtCorner(boolean isStart, WallNode other, boolean isOtherStart)
    {
        return getEnd(isStart).distance(other.getEnd(isOtherStart)) < JOINT_TOLERANCE;
    }

    /**
     * @return true if one of its ends stops on another wall, between the ends of that one, and wasn't unlinked by the user
     */
    public boolean isLinkedAlong(boolean isStart, WallNode host)
    {
        return !isUnlinked(isStart) && isStoppingOn(isStart, host);
    }

    private boolean isStoppingOn(boolean isStart, WallNode host)
    {
        if (isAtCorner(isStart, host, true) || isAtCorner(isStart, host, false) || getDistance() < 1 || host.getDistance() < 1)
        {
            return false;
        }
        double reach = getKind() == WallKind.PARTITION ? WallLayout.ABUTMENT_REACH : JOINT_TOLERANCE;
        if (host.getDistanceTo(getEnd(isStart)) > reach)
        {
            return false;
        }
        // Not a wall going along it
        double across = host.getPlaceOf(getEndOnGraph()).getY() - host.getPlaceOf(getStartOnGraph()).getY();
        return Math.abs(across) / getDistance() >= WallLayout.ABUTMENT_SINE;
    }

    /**
     * @return true if one of its ends lies at an end of another wall or stops on it, linked or not
     */
    public boolean isTouching(boolean isStart, WallNode other)
    {
        return isAtCorner(isStart, other, true) || isAtCorner(isStart, other, false) || isStoppingOn(isStart, other);
    }

    /**
     * @return true if one of its ends is linked to another wall
     */
    public boolean isLinked(boolean isStart)
    {
        for (WallNode aWall : WallLinks.findWalls(getGraph()))
        {
            if (aWall != this && (isLinkedAtCorner(isStart, aWall, true) || isLinkedAtCorner(isStart, aWall, false)
                    || isLinkedAlong(isStart, aWall)))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * @return where a point lies from its start: x along the wall, y across it, along the normal at the right of its way
     */
    public Point2D getPlaceOf(Point2D point)
    {
        Point2D s = getStartOnGraph();
        Point2D e = getEndOnGraph();
        double length = Math.max(s.distance(e), 1e-9);
        double dx = (e.getX() - s.getX()) / length;
        double dy = (e.getY() - s.getY()) / length;
        double x = point.getX() - s.getX();
        double y = point.getY() - s.getY();
        return new Point2D.Double(x * dx + y * dy, -x * dy + y * dx);
    }

    /**
     * Moves what is placed from its start (openings, dimensions inside the rooms), as its start moved
     */
    public void shiftAlong(double distance)
    {
        for (INode aChild : getChildren())
        {
            if (aChild instanceof OpeningNode)
            {
                OpeningNode opening = (OpeningNode) aChild;
                opening.setPosition(Math.max(0, opening.getStoredOffset() + distance));
            }
        }
        keepInsideDimensions(0, Double.MAX_VALUE, distance);
    }

    /**
     * Takes the choices of the dimensions inside the rooms of another wall, merged with this one
     */
    public void addInsideDimensions(WallNode other)
    {
        if (other.insideDimensions != null)
        {
            this.insideDimensions = this.insideDimensions == null ? other.insideDimensions
                    : this.insideDimensions + ";" + other.insideDimensions;
        }
    }

    /**
     * Keeps only the choices of the dimensions inside the rooms anchored in a part of this wall, moved along it
     */
    public void keepInsideDimensions(double from, double to, double distance)
    {
        if (this.insideDimensions == null)
        {
            return;
        }
        StringBuilder entries = new StringBuilder();
        for (String anEntry : this.insideDimensions.split(";"))
        {
            java.util.regex.Matcher matcher = INSIDE_DIMENSION.matcher(anEntry);
            if (!matcher.matches())
            {
                continue;
            }
            double anchor = Double.parseDouble(matcher.group(2));
            if (anchor < from || anchor >= to)
            {
                continue;
            }
            entries.append(entries.length() == 0 ? "" : ";").append(matcher.group(1)).append('@')
                    .append(formatNumber(anchor + distance));
            if (matcher.group(3) != null)
            {
                // A dimension across the room lies along the wall, a chain at a distance from it
                double value = Double.parseDouble(matcher.group(3));
                entries.append(':').append(formatNumber(matcher.group(1).endsWith("A") ? value + distance : value));
            }
            if (matcher.group(4) != null)
            {
                entries.append('!').append(matcher.group(4));
            }
        }
        this.insideDimensions = entries.length() == 0 ? null : entries.toString();
    }

    /**
     * @param point a point of the plan
     * @return the distance from the point to the band of the wall (between its faces, from its start to its end), 0 inside it
     */
    public double getDistanceTo(Point2D point)
    {
        Point2D s = getStartOnGraph();
        Point2D e = getEndOnGraph();
        double length = Math.max(s.distance(e), 1e-9);
        double dx = (e.getX() - s.getX()) / length;
        double dy = (e.getY() - s.getY()) / length;
        double along = (point.getX() - s.getX()) * dx + (point.getY() - s.getY()) * dy;
        double across = -(point.getX() - s.getX()) * dy + (point.getY() - s.getY()) * dx;
        double[] faces = getFaceOffsets();
        double outAlong = Math.max(0, Math.max(-along, along - length));
        double outAcross = Math.max(0, Math.max(faces[0] - across, across - faces[1]));
        return Math.hypot(outAlong, outAcross);
    }

    /**
     * @return the total thickness, in cm
     */
    public double getThickness()
    {
        return getBlockThickness() + getInsulationThickness();
    }

    /**
     * @return the offsets of both faces from the line it was drawn on, along the normal at the right of its way (y down): the
     *         thickness goes to that side for an exterior wall, around the line otherwise
     */
    public double[] getFaceOffsets()
    {
        double t = getThickness();
        if (getKind() == WallKind.EXTERIOR)
        {
            return getReversed() ? new double[] { -t, 0 } : new double[] { 0, t };
        }
        if (getInsulationThickness() > 0)
        {
            // Its blocks stay around its line, whatever covers them
            double half = getBlockThickness() / 2.0;
            return getReversed() ? new double[] { half - t, half } : new double[] { -half, t - half };
        }
        return new double[] { -t / 2, t / 2 };
    }

    /**
     * @return the sign of the normal (at the right of its way) pointing inside the building: the side of the thickness of an
     *         exterior wall, the right side for the others
     */
    public int getInsideSign()
    {
        return getKind() == WallKind.EXTERIOR && getReversed() ? -1 : 1;
    }

    /**
     * @return its layers, from one face to the other: {from offset, to offset, material} with the material 0 for blocks, 1 for
     *         insulation, 2 for a partition
     */
    public List<double[]> getLayers()
    {
        List<double[]> layers = new ArrayList<double[]>();
        double block = getBlockThickness();
        double insulation = getInsulationThickness();
        if (getKind() == WallKind.PARTITION)
        {
            // Insulated: between two plasterboards
            double core = isInsulatedPartition() ? Math.max(0, block / 2 - PLASTERBOARD) : 0;
            addLayer(layers, -block / 2, -core, MATERIAL_PARTITION);
            addLayer(layers, -core, core, MATERIAL_INSULATION);
            addLayer(layers, core, block / 2, MATERIAL_PARTITION);
            return layers;
        }
        if (getKind() == WallKind.INTERIOR)
        {
            layers.add(new double[] { -block / 2, block / 2, MATERIAL_BLOCK });
            double side = getReversed() ? -1 : 1;
            addLayer(layers, side * block / 2, side * (block / 2 + insulation), MATERIAL_INSULATION);
            return layers;
        }
        int sign = getInsideSign();
        boolean isInsulationInside = getInsulationSide() == InsulationSide.INSIDE;
        double firstThickness = isInsulationInside ? block : insulation;
        double secondThickness = isInsulationInside ? insulation : block;
        double firstMaterial = isInsulationInside ? MATERIAL_BLOCK : MATERIAL_INSULATION;
        double secondMaterial = isInsulationInside ? MATERIAL_INSULATION : MATERIAL_BLOCK;
        addLayer(layers, 0, sign * firstThickness, firstMaterial);
        addLayer(layers, sign * firstThickness, sign * (firstThickness + secondThickness), secondMaterial);
        return layers;
    }

    private void addLayer(List<double[]> layers, double from, double to, double material)
    {
        if (Math.abs(to - from) > 1e-9)
        {
            layers.add(new double[] { Math.min(from, to), Math.max(from, to), material });
        }
    }

    @Override
    protected double getMargin()
    {
        return Math.ceil((getThickness() + 2) / 10.0) * 10;
    }

    @Override
    public boolean contains(Point2D p)
    {
        Shape outline = getOutline();
        return outline != null && outline.contains(p);
    }

    /**
     * @return its outline as drawn, its corners merged with the walls joined to it
     */
    public Shape getOutline()
    {
        WallLayout layout = getLayout();
        return layout == null ? new WallLayout(List.of(this), List.of()).getOutline(this) : layout.getOutline(this);
    }

    @Override
    public Shape getShape()
    {
        return getOutline();
    }

    /**
     * @return the box of its dimension chains, written outside it, and of the dimensions inside the rooms, drawn with the walls:
     *         drawn whenever they show (each tile of the view)
     */
    @Override
    public Rectangle2D getOutsideLabelBounds()
    {
        if (isToolIcon())
        {
            return null;
        }
        WallLayout layout = getLayout();
        return layout == null ? null : layout.getDrawnBounds(this);
    }

    private WallLayout getLayout()
    {
        IGraph graph = getGraph();
        return graph instanceof IBuildingPlan ? ((IBuildingPlan) graph).getWallLayout() : null;
    }

    @Override
    public int getZ()
    {
        return WALL_Z;
    }

    @Override
    public void draw(Graphics2D g2)
    {
        if (isToolIcon())
        {
            new PlanToolIcons(g2).drawWall(getKind(), getLocation());
            return;
        }
        IGraph graph = getGraph();
        if (graph instanceof IBuildingPlan && ((IBuildingPlan) graph).isPaintingWalls())
        {
            // The first wall drawn draws all the walls, so that they merge
            ((IBuildingPlan) graph).paintWallsOnce(g2);
            return;
        }
        new WallLayout(List.of(this), List.of()).paint(g2, null);
    }

    @Override
    protected String getOwnUndoState()
    {
        StringBuilder offsets = new StringBuilder();
        for (INode aChild : getChildren())
        {
            offsets.append(offsets.length() == 0 ? "" : ",")
                    .append(aChild instanceof OpeningNode ? ((OpeningNode) aChild).getStoredOffset() : 0);
        }
        return getReversed() + "|" + isUnlinked(true) + "|" + isUnlinked(false) + "|" + offsets + "|"
                + (this.insideDimensions == null ? "" : this.insideDimensions);
    }

    @Override
    protected void setOwnUndoState(String state)
    {
        String[] values = state.split("\\|", 5);
        setReversed(Boolean.parseBoolean(values[0]));
        setUnlinked(true, Boolean.parseBoolean(values[1]));
        setUnlinked(false, Boolean.parseBoolean(values[2]));
        String[] offsets = values[3].split(",");
        for (int i = 0; i < offsets.length && offsets.length == getChildren().size(); i++)
        {
            if (getChildren().get(i) instanceof OpeningNode)
            {
                ((OpeningNode) getChildren().get(i)).setPosition(Double.parseDouble(offsets[i]));
            }
        }
        this.insideDimensions = values[4].isEmpty() ? null : values[4];
    }

    /**
     * @param faceAndKind the face of the wall and the kind of a dimension drawn inside a room along it ("1A": face 1, across the
     *            room; "0C": face 0, chain of the openings)
     * @param from start of the side of the room, along this wall from its start
     * @param to end of that side
     * @return what the user chose for that dimension: {anchor along this wall, where it lies (NaN: its default place), style
     *         index}; null if nothing. A choice belongs to the side holding its anchor, so it stays with its side whatever
     *         changes elsewhere, and is forgotten when its side is gone.
     */
    public double[] getInsideDimension(String faceAndKind, double from, double to)
    {
        for (double[] anEntry : parseInsideDimensions(faceAndKind))
        {
            if (anEntry[0] >= Math.min(from, to) - ANCHOR_TOLERANCE && anEntry[0] <= Math.max(from, to) + ANCHOR_TOLERANCE)
            {
                return anEntry;
            }
        }
        return null;
    }

    /**
     * Keeps what the user chose for a dimension drawn inside a room along one of its faces, in place of what was kept for the same
     * side
     *
     * @param anchor a point of the side, along this wall from its start
     * @param value where it lies, null for its default place
     * @param style index of its style, 0 for the usual one
     */
    public void setInsideDimension(String faceAndKind, double from, double to, double anchor, Double value, int style)
    {
        StringBuilder entries = new StringBuilder();
        if (this.insideDimensions != null)
        {
            for (String anEntry : this.insideDimensions.split(";"))
            {
                double[] parsed = parseInsideDimension(anEntry, faceAndKind);
                boolean isSameSide = parsed != null && parsed[0] >= Math.min(from, to) - ANCHOR_TOLERANCE
                        && parsed[0] <= Math.max(from, to) + ANCHOR_TOLERANCE;
                if (!anEntry.isEmpty() && !isSameSide)
                {
                    entries.append(entries.length() == 0 ? "" : ";").append(anEntry);
                }
            }
        }
        if (value != null || style != 0)
        {
            entries.append(entries.length() == 0 ? "" : ";").append(faceAndKind).append('@').append(formatNumber(anchor));
            if (value != null)
            {
                entries.append(':').append(formatNumber(value));
            }
            if (style != 0)
            {
                entries.append('!').append(style);
            }
        }
        this.insideDimensions = entries.length() == 0 ? null : entries.toString();
    }

    private List<double[]> parseInsideDimensions(String faceAndKind)
    {
        List<double[]> parsed = new ArrayList<double[]>();
        if (this.insideDimensions != null)
        {
            for (String anEntry : this.insideDimensions.split(";"))
            {
                double[] entry = parseInsideDimension(anEntry, faceAndKind);
                if (entry != null)
                {
                    parsed.add(entry);
                }
            }
        }
        return parsed;
    }

    /**
     * @return {anchor, value or NaN, style} of an entry "1A@450:470!2" of this face and kind, null otherwise or if unreadable
     */
    private double[] parseInsideDimension(String entry, String faceAndKind)
    {
        java.util.regex.Matcher matcher = INSIDE_DIMENSION.matcher(entry);
        if (!matcher.matches() || !matcher.group(1).equals(faceAndKind))
        {
            return null;
        }
        return new double[] { Double.parseDouble(matcher.group(2)),
                matcher.group(3) == null ? Double.NaN : Double.parseDouble(matcher.group(3)),
                matcher.group(4) == null ? 0 : Integer.parseInt(matcher.group(4)) };
    }

    private String formatNumber(double value)
    {
        double rounded = Math.rint(value * 10) / 10;
        return rounded == Math.rint(rounded) ? String.valueOf((long) rounded) : String.valueOf(rounded);
    }

    @Override
    public boolean isPropertyShown(String propertyName)
    {
        switch (propertyName)
        {
        case "insulationThickness":
        case "reversed":
            return getKind() != WallKind.PARTITION;
        case "partition":
            return getKind() == WallKind.PARTITION;
        case "insulationSide":
        case "cladding":
        case "dimensions":
        case "dimensionStyle":
            return getKind() == WallKind.EXTERIOR;
        default:
            return true;
        }
    }

    @Override
    public String getPropertyTitle(String propertyName)
    {
        if ("blockThickness".equals(propertyName) && getKind() == WallKind.PARTITION)
        {
            return PlanDrawing.getString("plan.property.thickness");
        }
        if ("reversed".equals(propertyName) && getKind() == WallKind.INTERIOR)
        {
            return PlanDrawing.getString("plan.property.insulationreversed");
        }
        return super.getPropertyTitle(propertyName);
    }

    /**
     * Its doors and windows are its children
     */
    @Override
    public boolean canAddChild(INode node)
    {
        return node instanceof OpeningNode;
    }

    /**
     * Puts an opening in it, centered on the point of the wall nearest to the given point (relative to the wall)
     */
    @Override
    public boolean addChild(INode node, Point2D point)
    {
        if (!canAddChild(node))
        {
            return false;
        }
        addChild(node, getChildren().size());
        Point2D location = getLocationOnGraph();
        ((OpeningNode) node).placeAt(this, new Point2D.Double(location.getX() + point.getX(), location.getY() + point.getY()));
        return true;
    }

    /**
     * Puts the dimensions of the rooms along it back to their places (a copy on another level, whose rooms are others)
     */
    public void forgetInsideDimensions()
    {
        this.insideDimensions = null;
    }

    @Override
    public WallNode clone()
    {
        return (WallNode) super.clone();
    }

    private WallKind kind;

    private Integer blockThickness;

    private PartitionKind partition;

    private Integer insulationThickness;

    private InsulationSide insulationSide;

    private Boolean reversed;

    private Integer height;

    private WallCladding cladding;

    /** True once the user unlinked its start from the walls it touches, null otherwise */
    private Boolean startUnlinked;

    /** Same for its end */
    private Boolean endUnlinked;

    private Boolean dimensions;

    private DimensionStyle dimensionStyle;

    /**
     * What the user chose for the dimensions drawn inside the rooms along its faces: "1A@450:470!2;0C@300:40", face and kind @
     * anchor along the wall : where it lies ! style; null for none
     */
    private String insideDimensions;

    /** An entry of the dimensions inside the rooms: face and kind, anchor, where it lies, style */
    private static final java.util.regex.Pattern INSIDE_DIMENSION = java.util.regex.Pattern
            .compile("([01][AC])@(-?[0-9.]+)(?::(-?[0-9.]+))?(?:!([0-9]))?");

    /** An anchor this near the ends of a side still belongs to it */
    private static final double ANCHOR_TOLERANCE = 0.5;

    /** Two ends closer than this are joined */
    public static final double JOINT_TOLERANCE = 0.5;

    public static final double MATERIAL_BLOCK = 0;

    public static final double MATERIAL_INSULATION = 1;

    public static final double MATERIAL_PARTITION = 2;

    private static final int MAX_THICKNESS = 100;

    /** Thickness of each side of an insulated partition, in cm */
    private static final double PLASTERBOARD = 2.5;

    /** Below the openings, furniture and texts, above the rooms */
    static final int WALL_Z = -10;
}
