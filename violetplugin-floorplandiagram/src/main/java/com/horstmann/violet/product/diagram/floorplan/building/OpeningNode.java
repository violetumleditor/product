package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

import com.horstmann.violet.framework.propertyeditor.IDynamicPropertyBean;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.node.RectangularNode;

/**
 * A joinery laid in a wall: window, French window, sliding bay, entry door, interior door, garage door. It is a child of its
 * wall, placed by its distance from the start of the wall, so it follows the wall wherever it goes; dragged, it slides along it,
 * and dragged onto another wall it is drawn there at once (a preview, {@link #showIn}), then moves into it when released. Dragged
 * from the tool bar, it lies on the graph by itself until it comes near a wall. Its width and height are those of the joinery (written on the dimension chain
 * of an exterior wall, "140" above "215"); a window lies on its sill (lintel at 2,15 m unless chosen otherwise). Its leaves swing
 * inside, hinged on the right or the left as seen from the side where one pushes them. Its shutters, in an outside wall, are laid by
 * themselves.
 */
public class OpeningNode extends RectangularNode implements IDynamicPropertyBean
{
    /**
     * A window at its usual size, or the one its dormer gives it: nothing is set, as a file read tells only what was chosen
     */
    public OpeningNode()
    {
        this.kind = OpeningKind.WINDOW;
    }

    public OpeningNode(OpeningKind kind, int width, int height, int leaves)
    {
        this.kind = kind;
        this.width = width;
        this.height = height;
        this.leaves = leaves;
    }

    /**
     * @return a window of a dormer that takes its place and its size from it
     */
    static OpeningNode createAutomatic()
    {
        return new OpeningNode();
    }

    /**
     * @return true for a window of a dormer whose size and place the user left to it
     */
    boolean isAutomatic()
    {
        return this.width == null && this.offset == null;
    }

    /**
     * Makes the place and the width its dormer gives it its own
     */
    void keepPlace()
    {
        double place = getOffsetAlong();
        this.width = getWidth();
        this.offset = place;
    }

    /**
     * @return the dormer it is laid in the front of, null if it is in a wall of a level
     */
    RoofElementNode getDormer()
    {
        WallNode wall = this.previewWall;
        return wall instanceof DormerFront ? ((DormerFront) wall).getDormer()
                : wall == null && getParent() instanceof RoofElementNode ? (RoofElementNode) getParent() : null;
    }

    public OpeningKind getKind()
    {
        return this.kind == null ? OpeningKind.WINDOW : this.kind;
    }

    /**
     * @return the width of the joinery, in cm
     */
    public int getWidth()
    {
        RoofElementNode dormer = getDormer();
        if (dormer != null)
        {
            return this.width == null ? dormer.getWindowWidth() : Math.max(MIN_SIZE, Math.min(this.width, dormer.getWidth() - 2 * MIN_JAMB));
        }
        return this.width == null ? getKind() == OpeningKind.WINDOW ? USUAL_WIDTH : getKind().getStandardWidths()[0] : this.width;
    }

    public void setWidth(int newValue)
    {
        this.width = Math.max(MIN_SIZE, Math.min(MAX_WIDTH, newValue));
    }

    /**
     * @return the height of the joinery, in cm
     */
    public int getHeight()
    {
        if (getKind() == OpeningKind.PORTHOLE)
        {
            return getWidth();
        }
        if (this.height == null && getDormer() != null)
        {
            int itsSill = !getKind().hasSill() ? 0 : this.sill == null ? DORMER_SILL : this.sill;
            return Math.max(MIN_SIZE, getDormer().getHeight() - itsSill - DORMER_SILL);
        }
        return this.height == null ? getKind() == OpeningKind.WINDOW ? USUAL_HEIGHT : getKind().getStandardHeights()[0] : this.height;
    }

    public void setHeight(int newValue)
    {
        this.height = Math.max(MIN_SIZE, Math.min(MAX_HEIGHT, newValue));
    }

    /**
     * @return the width offered in the dialog with the standard widths of its kind
     */
    public StandardSize getWidthSize()
    {
        return new StandardSize(getWidth(), getKind().getStandardWidths());
    }

    public void setWidthSize(StandardSize newValue)
    {
        if (newValue != null)
        {
            setWidth(newValue.getValue());
        }
    }

    public StandardSize getHeightSize()
    {
        return new StandardSize(getHeight(), getKind().getStandardHeights());
    }

    public void setHeightSize(StandardSize newValue)
    {
        if (newValue != null)
        {
            setHeight(newValue.getValue());
        }
    }

    /**
     * @return the height of the bottom of a window above the floor, in cm (by default its lintel at 2,15 m); 0 for the others
     */
    public Integer getSill()
    {
        if (!getKind().hasSill())
        {
            return 0;
        }
        return this.sill == null ? findSill() : this.sill;
    }

    /**
     * @return where it lies until its sill is chosen: its lintel in line with those of the doors, lower where the roof leaves no room
     *         there; a triangle goes up below the roof
     */
    private int findSill()
    {
        boolean isLow = getArch() == ArchKind.TRIANGLE || getArch() == ArchKind.SLOPED;
        int usual = getDormer() != null ? DORMER_SILL : isLow ? LOW_SILL : Math.max(0, DEFAULT_LINTEL - getHeight());
        double lowerRoof = getDormer() != null ? Double.NEGATIVE_INFINITY : getTopOfLowerRoof();
        if (lowerRoof > getFloorAltitude() + usual - ABOVE_ROOF)
        {
            // Never into the roof of a lower part of the house standing against this wall
            usual = (int) Math.ceil((lowerRoof + ABOVE_ROOF - getFloorAltitude()) / 5) * 5;
        }
        RoofOverWall roof = getRoofOver();
        if (roof.isEmpty())
        {
            return usual;
        }
        double floor = getFloorAltitude();
        if (getArch() == ArchKind.TRIANGLE)
        {
            double tip = getWidth() * getTriangleTip(roof);
            double lowest = Math.min(Math.min(roof.getAltitude(0), roof.getAltitude(getWidth())), roof.getAltitude(tip) - getTriangleHeight());
            return (int) Math.max(0, Math.floor(lowest - floor));
        }
        double room = roof.getHighest() - floor;
        return room >= usual + MIN_SEEN ? usual : (int) Math.max(0, Math.floor(room - Math.max(MIN_SEEN, isLow ? 0 : getHeight())));
    }

    /**
     * @return how high the roof of a lower part of the building comes against its wall, right outside it, tiles included; minus
     *         infinity if there is none
     */
    private double getTopOfLowerRoof()
    {
        double highest = Double.NEGATIVE_INFINITY;
        WallNode wall = getWall();
        PlanLevel level = wall != null && wall.getGraph() instanceof PlanLevel ? (PlanLevel) wall.getGraph() : null;
        IBuilding building = level == null ? null : level.getBuilding();
        if (building == null || building.getLevels().indexOf(level) < 1 || building.getRoofs().getRoofNodes().isEmpty())
        {
            return highest;
        }
        RoofModel model = building.getRoofs().getRoofModel();
        Area footprint = level.getFootprint();
        Frame f = new Frame();
        for (double anOffset : new double[] { f.face0 - BESIDE_WALL, f.face1 + BESIDE_WALL })
        {
            for (double anAlong : new double[] { f.along, f.along + getWidth() / 2.0, f.along + getWidth() })
            {
                Point2D p = f.at(anAlong, anOffset);
                for (RoofBody aBody : footprint.contains(p) ? List.<RoofBody> of() : model.getRoofBodies())
                {
                    boolean isLower = building.getLevels().indexOf(model.getLevel(aBody.getRoof())) < building.getLevels().indexOf(level);
                    if (isLower && aBody.contains(p.getX(), p.getY()))
                    {
                        highest = Math.max(highest, aBody.getTop(p.getX(), p.getY()));
                    }
                }
            }
        }
        return highest;
    }

    /**
     * @return the altitude of the floor it stands on
     */
    double getFloorAltitude()
    {
        WallNode wall = getWall();
        if (getDormer() != null)
        {
            return getDormer().getFootAltitude();
        }
        PlanLevel level = wall != null && wall.getGraph() instanceof PlanLevel ? (PlanLevel) wall.getGraph() : null;
        return level == null ? 0 : level.getElevation() + level.getFloorOffset(this);
    }

    /**
     * @return the altitude of its bottom
     */
    double getBottomAltitude()
    {
        return getFloorAltitude() + getSill();
    }

    /**
     * @return the roofs right above it, which cut its head
     */
    RoofOverWall getRoofOver()
    {
        WallNode wall = getWall();
        if (getDormer() != null)
        {
            Frame f = new Frame();
            return getDormer().getRoofOver(f.at(f.along, f.face0), f.at(f.along + getWidth(), f.face0));
        }
        IBuilding building = wall != null && wall.getGraph() instanceof PlanLevel ? ((PlanLevel) wall.getGraph()).getBuilding() : null;
        if (building == null || building.getRoofs().getRoofNodes().isEmpty())
        {
            return new RoofOverWall(null, List.of(), List.of());
        }
        RoofModel model = building.getRoofs().getRoofModel();
        List<RoofBody> roofs = new ArrayList<RoofBody>(model.getCeiling((PlanLevel) wall.getGraph()));
        roofs.removeIf(aBody -> aBody.getDormer() != null);
        Frame f = new Frame();
        return new RoofOverWall(model, roofs, List.of(new Point2D[] { f.at(f.along, f.face0), f.at(f.along + getWidth(), f.face0) },
                new Point2D[] { f.at(f.along, f.face1), f.at(f.along + getWidth(), f.face1) }));
    }

    /**
     * @return where the tip of a triangle lies along its width, from 0 to 1: at the end the roof rises to, in the middle below a ridge
     */
    double getTriangleTip(RoofOverWall roof)
    {
        double rise = roof.isEmpty() ? 0 : getRise(roof);
        return rise > 0 ? 1 : rise < 0 ? 0 : 0.5;
    }

    /**
     * @return the slope of the roof above it if it only rises one way, positive from its first side to its second one; else 0
     */
    private double getRise(RoofOverWall roof)
    {
        double lowest = roof.getLines().stream().mapToDouble(aLine -> aLine[0]).min().orElse(0);
        double highest = roof.getLines().stream().mapToDouble(aLine -> aLine[0]).max().orElse(0);
        return lowest > MIN_RISE ? lowest : highest < -MIN_RISE ? highest : 0;
    }

    /**
     * @return the height of a triangle, by default the one that makes its sides parallel to the roof
     */
    public Integer getTriangleHeight()
    {
        if (this.triangleHeight != null)
        {
            return this.triangleHeight;
        }
        RoofOverWall roof = getRoofOver();
        double rise = Math.abs(getRise(roof));
        if (rise > 0)
        {
            return (int) Math.round(getWidth() * rise);
        }
        double slope = roof.getLines().stream().mapToDouble(aLine -> Math.abs(aLine[0])).max().orElse(0);
        return (int) Math.round(getWidth() / 2.0 * (slope > MIN_RISE ? slope : 1));
    }

    public void setTriangleHeight(Integer newValue)
    {
        this.triangleHeight = null;
        this.triangleHeight = newValue == null || newValue <= 0 || newValue.equals(getTriangleHeight()) ? null : (Integer) Math.min(MAX_HEIGHT, newValue);
    }

    public void setSill(Integer newValue)
    {
        this.sill = newValue == null ? null : Math.max(0, newValue);
    }

    /**
     * @return how many leaves close it, from 1 to 4
     */
    public Integer getLeaves()
    {
        return this.leaves != null ? this.leaves : getKind() == OpeningKind.SLIDING_BAY || getDormer() != null && getWidth() >= TWO_LEAVES ? 2 : 1;
    }

    public void setLeaves(Integer newValue)
    {
        this.leaves = newValue == null ? null : Math.max(1, Math.min(getKind() == OpeningKind.ENTRY_DOOR ? 2 : MAX_LEAVES, newValue));
    }

    /**
     * @return the same for a door, which has one or two of them: the choices its dialog offers
     */
    public Integer getDoorLeaves()
    {
        return getLeaves();
    }

    public void setDoorLeaves(Integer newValue)
    {
        setLeaves(newValue);
    }

    /**
     * @return the same for a sliding bay, which has two of them or more
     */
    public Integer getBayLeaves()
    {
        return getLeaves();
    }

    public void setBayLeaves(Integer newValue)
    {
        setLeaves(newValue);
    }

    /**
     * @return the form of its head
     */
    public ArchKind getArch()
    {
        return this.arch == null || !getKind().hasArch() ? ArchKind.STRAIGHT : this.arch;
    }

    public void setArch(ArchKind newValue)
    {
        this.arch = newValue == ArchKind.STRAIGHT ? null : newValue;
    }

    /**
     * @return how much higher the middle of a low arch is than its ends, in cm
     */
    public Integer getArchHeight()
    {
        return (int) Math.round(this.archHeight == null ? getWidth() * LOW_ARCH : this.archHeight);
    }

    public void setArchHeight(Integer newValue)
    {
        this.archHeight = null;
        this.archHeight = newValue == null || newValue <= 0 || newValue.equals(getArchHeight()) ? null : newValue;
    }

    /**
     * @return the height of its arch, whatever its form: part of its own height; 0 below a straight lintel
     */
    double getArchRise()
    {
        if (getArch() != ArchKind.LOW && getArch() != ArchKind.ROUND)
        {
            return 0;
        }
        double half = getWidth() / 2.0;
        return Math.min(getHeight(), getArch() == ArchKind.ROUND ? half : Math.min(half, getArchHeight()));
    }

    /**
     * @return its shutters, chosen for an outside wall
     */
    public ShutterKind getShutters()
    {
        return this.shutters == null || !getKind().hasShutters() || getArch() == ArchKind.TRIANGLE ? ShutterKind.NONE : this.shutters;
    }

    public void setShutters(ShutterKind newValue)
    {
        this.shutters = newValue == ShutterKind.NONE ? null : newValue;
    }

    /**
     * @return the shutters drawn: none where it doesn't open to the outside
     */
    ShutterKind getShownShutters()
    {
        return isInOutsideWall() ? getShutters() : ShutterKind.NONE;
    }

    private boolean isInOutsideWall()
    {
        return getWall() != null && getWall().getKind() == WallKind.EXTERIOR;
    }

    /**
     * @return where it lies in the thickness of an outside wall, level with its inside face unless something else was chosen
     */
    public JoineryPosition getJoinery()
    {
        return this.joinery == null ? JoineryPosition.INSIDE : this.joinery;
    }

    public void setJoinery(JoineryPosition newValue)
    {
        this.joinery = newValue == JoineryPosition.INSIDE ? null : newValue;
    }

    /**
     * @return true if it is placed in the thickness of its wall: not in a partition, nor in the thin front of a dormer, nor without
     *         joinery
     */
    private boolean isJoineryPlaced(WallNode wall)
    {
        return wall != null && wall.getKind() == WallKind.EXTERIOR && !(wall instanceof DormerFront) && getKind() != OpeningKind.DOORWAY;
    }

    /**
     * @return between which offsets from the line of its wall its frame lies
     */
    private double[] getJoineryRange(Frame f)
    {
        double middle = (f.face0 + f.face1) / 2;
        if (!isJoineryPlaced(f.wall))
        {
            return new double[] { middle - THIN_JOINERY / 2, middle + THIN_JOINERY / 2 };
        }
        double thickness = Math.min(JOINERY_THICKNESS, f.face1 - f.face0);
        if (getJoinery() == JoineryPosition.MIDDLE)
        {
            return new double[] { middle - thickness / 2, middle + thickness / 2 };
        }
        boolean isAtSecondFace = f.insideSign > 0 == (getJoinery() == JoineryPosition.INSIDE);
        return isAtSecondFace ? new double[] { f.face1 - thickness, f.face1 } : new double[] { f.face0, f.face0 + thickness };
    }

    /**
     * @return between which parts of the thickness of its wall its frame lies, from 0 at the first face to 1 at the second one; null
     *         if it isn't placed in it
     */
    double[] getJoineryPlace()
    {
        Frame f = new Frame();
        if (!isJoineryPlaced(f.wall))
        {
            return null;
        }
        double[] range = getJoineryRange(f);
        return new double[] { (range[0] - f.face0) / (f.face1 - f.face0), (range[1] - f.face0) / (f.face1 - f.face0) };
    }

    /**
     * @param nx where a face of the building looks to
     * @param ny where a face of the building looks to
     * @return how far behind this face its frame lies, in cm
     */
    double getRevealDepth(double nx, double ny)
    {
        Frame f = new Frame();
        if (!isJoineryPlaced(f.wall))
        {
            return 0;
        }
        double[] range = getJoineryRange(f);
        return -nx * f.dy + ny * f.dx > 0 ? f.face1 - range[1] : range[0] - f.face0;
    }

    /**
     * @return the offset its leaves are hinged at
     */
    private double getSwingFace(Frame f)
    {
        boolean isAtSecondFace = getSwingSign(f) > 0;
        if (isJoineryPlaced(f.wall))
        {
            return getJoineryRange(f)[isAtSecondFace ? 1 : 0];
        }
        return isAtSecondFace ? f.face1 : f.face0;
    }

    /**
     * Swinging shutters follow the leaves: a panel for each of them, two for a wide one. Those of a same side fold upon each other.
     *
     * @return how many panels are hinged on its first side and on its second one
     */
    int[] getShutterPanels()
    {
        int itsLeaves = getLeaves();
        double leaf = getWidth() / (double) itsLeaves;
        int panels = (int) Math.ceil(leaf / MAX_PANEL - 1e-6);
        boolean isAtEnd = isHingeAtEnd(getSwingSign(new Frame()));
        switch (itsLeaves)
        {
        case 1:
            if (panels == 1)
            {
                return isAtEnd ? new int[] { 0, 1 } : new int[] { 1, 0 };
            }
            int half = (int) Math.ceil(leaf / 2 / MAX_PANEL - 1e-6);
            return new int[] { half, half };
        case 3:
            return isAtEnd ? new int[] { panels, 2 * panels } : new int[] { 2 * panels, panels };
        default:
            return new int[] { panels * itsLeaves / 2, panels * itsLeaves / 2 };
        }
    }

    double getShutterPanelWidth()
    {
        int[] panels = getShutterPanels();
        return getWidth() / (double) (panels[0] + panels[1]);
    }

    /**
     * @return the height of the box of its roller, built in the masonry above it; 0 for none
     */
    double getRollerBoxHeight()
    {
        return getShownShutters() == ShutterKind.ROLLING ? ROLLER_BOX : 0;
    }

    /**
     * @return all that changes how it looks from the front or in a section, but where it lies and the roof above it (which asks for
     *         the walls, so for this key)
     */
    List<Object> getFaceKey()
    {
        return Arrays.asList(getWidth(), getHeight(), this.sill, getLeaves(), getArch(), getArchHeight(), this.triangleHeight, getShownShutters(), getHand(), getOutward(),
                getJoinery());
    }

    /**
     * @return its width as written on a plan
     */
    String getWidthText()
    {
        String text = PlanDrawing.formatCentimeters(getWidth());
        return getKind() == OpeningKind.PORTHOLE ? "\u00d8 " + text : text;
    }

    /**
     * @return its height as written below its width, with what else the makers must know; empty for a porthole
     */
    public String getHeightText()
    {
        if (getKind() == OpeningKind.PORTHOLE)
        {
            return "";
        }
        OpeningFace face = new OpeningFace(this);
        boolean isSlanted = getArchRise() == 0 && getArch() != ArchKind.TRIANGLE && face.getTop() - face.getLowTop() > 1;
        String text = PlanDrawing.formatCentimeters(Math.round(face.getTop()));
        text = isSlanted ? PlanDrawing.formatCentimeters(Math.round(face.getLowTop())) + "\u2013" + text : text;
        text += getArch() == ArchKind.STRAIGHT ? "" : " " + PlanDrawing.getString("plan.arch." + getArch().name().toLowerCase(Locale.ROOT));
        text += getArch() == ArchKind.LOW ? " " + PlanDrawing.formatCentimeters(Math.round(getArchRise())) : "";
        return text + (getGrille() ? " " + PlanDrawing.getString("plan.grille") : "");
    }

    public Hand getHand()
    {
        return this.hand == null ? Hand.RIGHT : this.hand;
    }

    public void setHand(Hand newValue)
    {
        this.hand = Hand.RIGHT.equals(newValue) ? null : newValue;
    }

    /**
     * @return true if its leaves swing out of the building (out of the right side of an interior wall)
     */
    public Boolean getOutward()
    {
        return Boolean.TRUE.equals(this.outward);
    }

    public void setOutward(Boolean newValue)
    {
        this.outward = Boolean.TRUE.equals(newValue) ? Boolean.TRUE : null;
    }

    /**
     * @return true for a window with a grille (written beside its height)
     */
    public Boolean getGrille()
    {
        return Boolean.TRUE.equals(this.grille);
    }

    public void setGrille(Boolean newValue)
    {
        this.grille = Boolean.TRUE.equals(newValue) ? Boolean.TRUE : null;
    }

    /**
     * @return the distance between the start of its wall and its first side, in cm
     */
    public Double getPosition()
    {
        return getOffsetAlong();
    }

    public void setPosition(Double newValue)
    {
        if (newValue != null)
        {
            this.offset = (double) Math.round(newValue);
        }
    }

    /**
     * @return the same distance as it is kept: null for a window its dormer places
     */
    Double getOffset()
    {
        return this.offset;
    }

    /**
     * @return the same distance as it was set, even beyond the end of a wall made shorter since
     */
    public double getStoredOffset()
    {
        return this.offset == null ? 0 : this.offset;
    }

    /**
     * @return the distance between the start of the wall it is drawn in and its first side, kept within the wall
     */
    public double getOffsetAlong()
    {
        if (this.previewWall != null)
        {
            return this.previewOffset;
        }
        WallNode wall = getParentWall();
        if (wall == null)
        {
            return 0;
        }
        double value = this.offset != null ? this.offset : wall instanceof DormerFront ? getDormer().getWindowOffset(this) : 0;
        return Math.max(0, Math.min(Math.max(0, wall.getLength() - getWidth()), value));
    }

    /**
     * @return the wall it is drawn in: the wall it is dragged onto while it is ({@link #showIn}), else the wall it is laid in;
     *         null while it lies on the graph by itself
     */
    public WallNode getWall()
    {
        return this.previewWall != null ? this.previewWall : getParentWall();
    }

    /**
     * @return the wall it is laid in (its parent), null while it isn't
     */
    public WallNode getParentWall()
    {
        return getParent() instanceof WallNode ? (WallNode) getParent()
                : getParent() instanceof RoofElementNode ? ((RoofElementNode) getParent()).getFront() : null;
    }

    /**
     * Places it in a wall, centered on the point of the wall nearest to a point
     */
    public void placeAt(WallNode wall, Point2D center)
    {
        this.previewWall = null;
        this.offset = getOffsetIn(wall, center);
    }

    /**
     * @return its distance from the start of a wall once centered on the point of the wall nearest to a point
     */
    private double getOffsetIn(WallNode wall, Point2D center)
    {
        Point2D s = wall.getStartOnGraph();
        Point2D e = wall.getEndOnGraph();
        double length = s.distance(e);
        if (length < 1e-9)
        {
            return 0;
        }
        double dx = (e.getX() - s.getX()) / length;
        double dy = (e.getY() - s.getY()) / length;
        double along = (center.getX() - s.getX()) * dx + (center.getY() - s.getY()) * dy;
        return getOffsetFrom(wall, along - getWidth() / 2.0);
    }

    /**
     * @return a distance from the start of a wall, drawn to its middle when close to it, rounded to the cm, kept within the wall
     */
    private double getOffsetFrom(WallNode wall, double start)
    {
        double length = wall.getLength();
        // The middle of the wall is a magnet
        double middle = (length - getWidth()) / 2.0;
        if (Math.abs(start - middle) < MIDDLE_MAGNET)
        {
            start = middle;
        }
        return Math.round(Math.max(0, Math.min(Math.max(0, length - getWidth()), start)));
    }

    /**
     * While it is dragged: drawn in another wall than its own, where it will go once released (the graph asks it at each step of
     * the drag); null or its own wall to draw it where it is
     */
    public void showIn(WallNode wall)
    {
        if (wall == null || wall == getParentWall())
        {
            this.previewWall = null;
            return;
        }
        this.previewOffset = getOffsetIn(wall, getWantedCenter());
        this.previewWall = wall;
    }

    /**
     * Places its middle at a point of the plan, brought back onto its wall if it lies in one
     */
    public void moveTo(Point2D center)
    {
        this.previewWall = null;
        this.wantedCenter = new Point2D.Double(center.getX(), center.getY());
        WallNode wall = getParentWall();
        if (wall != null)
        {
            this.offset = getOffsetIn(wall, center);
        }
        else
        {
            super.setLocation(this.wantedCenter);
        }
    }

    /**
     * Puts it at a distance from the start of the wall it lies in, as it is: neither rounded nor attracted
     */
    public void putAt(Double newOffset)
    {
        this.previewWall = null;
        this.wantedCenter = null;
        this.offset = newOffset;
    }

    /**
     * @return where it lies in its wall and what its size and height are, for an undo
     */
    List<Object> getPlaceState()
    {
        return Arrays.asList(this.offset, this.width, this.sill, super.getLocation());
    }

    void setPlaceState(Object state)
    {
        List<?> values = (List<?>) state;
        putAt((Double) values.get(0));
        this.width = (Integer) values.get(1);
        this.sill = (Integer) values.get(2);
        if (getParentWall() == null)
        {
            super.setLocation((Point2D) values.get(3));
        }
    }

    /**
     * @return true while it is drawn in another wall than its own, where it is being dragged
     */
    public boolean isShownInAnotherWall()
    {
        return this.previewWall != null;
    }

    /**
     * While it is dragged: slides a little along its wall to line up with the openings in front of it; the middle of its wall
     * comes first
     */
    public void alignWith(Collection<OpeningNode> others)
    {
        WallNode wall = getWall();
        if (wall == null)
        {
            return;
        }
        double room = wall.getLength() - getWidth();
        double aligned = Math.round(getOffsetAlong() + new OpeningAlignment(this, others).findShift());
        // Not near the middle either: a location set again later (redo) would go there
        if (Math.abs(getOffsetAlong() - room / 2) < 1 || Math.abs(aligned - room / 2) < MIDDLE_MAGNET || aligned < 0
                || aligned > room)
        {
            return;
        }
        if (this.previewWall != null)
        {
            this.previewOffset = aligned;
        }
        else
        {
            this.offset = aligned;
        }
    }

    /**
     * @param share from 0 (its first side) to 1 (its second side)
     * @return this point of its cut, in the middle of the thickness of its wall
     */
    public Point2D getCutPoint(double share)
    {
        Frame f = new Frame();
        return f.at(f.along + getWidth() * share, (f.face0 + f.face1) / 2);
    }

    /**
     * @return where the last move asked its middle to be, on the graph, before it was brought back onto its wall: where it is
     *         dragged to
     */
    public Point2D getWantedCenter()
    {
        if (this.wantedCenter != null)
        {
            return new Point2D.Double(this.wantedCenter.getX(), this.wantedCenter.getY());
        }
        return getCutCenter(new Frame());
    }

    private Point2D getCutCenter(Frame f)
    {
        return f.at(f.along + getWidth() / 2.0, (f.face0 + f.face1) / 2);
    }

    /**
     * Its frame of drawing: the line of its wall, or of a wall of its own while it lies in none
     */
    private final class Frame
    {
        /**
         * Where it is drawn: in the wall it is dragged onto, else in its own wall, else on the graph
         */
        Frame()
        {
            this(getWall(), getOffsetAlong());
        }

        /**
         * In a wall, at a distance from its start; on the graph by itself (centered on the point its location keeps) for no wall
         */
        Frame(WallNode wall, double along)
        {
            this.wall = wall;
            if (wall != null)
            {
                this.start = wall.getStartOnGraph();
                Point2D end = wall.getEndOnGraph();
                double length = this.start.distance(end);
                this.dx = length < 1e-9 ? 1 : (end.getX() - this.start.getX()) / length;
                this.dy = length < 1e-9 ? 0 : (end.getY() - this.start.getY()) / length;
                double[] offsets = wall.getFaceOffsets();
                this.face0 = offsets[0];
                this.face1 = offsets[1];
                this.insideSign = wall.getInsideSign();
                this.along = along;
            }
            else
            {
                Point2D center = OpeningNode.super.getLocation();
                this.start = new Point2D.Double(center.getX() - getWidth() / 2.0, center.getY());
                this.dx = 1;
                this.dy = 0;
                this.face0 = -FREE_WALL_THICKNESS / 2;
                this.face1 = FREE_WALL_THICKNESS / 2;
                this.insideSign = 1;
                this.along = 0;
            }
        }

        Point2D at(double a, double offset)
        {
            return new Point2D.Double(this.start.getX() + this.dx * a - this.dy * offset,
                    this.start.getY() + this.dy * a + this.dx * offset);
        }

        final WallNode wall;

        final Point2D start;

        final double dx;

        final double dy;

        final double face0;

        final double face1;

        final int insideSign;

        final double along;
    }

    /**
     * @return the side of the normal of the wall its leaves swing to
     */
    private int getSwingSign(Frame f)
    {
        return f.insideSign * (getOutward() ? -1 : 1);
    }

    /**
     * @return its cut across its wall, on the graph
     */
    Shape getCutShape()
    {
        return getCut(new Frame());
    }

    private Shape getCut(Frame f)
    {
        double a = f.along;
        double b = a + getWidth();
        List<Point2D> points = new ArrayList<Point2D>();
        points.add(f.at(a, f.face0));
        points.add(f.at(b, f.face0));
        points.add(f.at(b, f.face1));
        points.add(f.at(a, f.face1));
        return PlanGeometry.toPath(points);
    }

    /**
     * @return the room its leaves sweep; for a sliding bay or a garage door, which sweep none, its cut in the wall (never an empty
     *         rectangle, which lies at 0, 0 and would stretch the bounds up to there)
     */
    private Shape getSwingArea(Frame f)
    {
        if (!getKind().isSwinging() || f.wall instanceof DormerFront)
        {
            return getCut(f);
        }
        int sign = getSwingSign(f);
        double face = getSwingFace(f);
        double leaf = getWidth() / (double) getLeaves();
        List<Point2D> points = new ArrayList<Point2D>();
        points.add(f.at(f.along, face));
        points.add(f.at(f.along + getWidth(), face));
        points.add(f.at(f.along + getWidth(), face + sign * leaf));
        points.add(f.at(f.along, face + sign * leaf));
        return PlanGeometry.toPath(points);
    }

    /**
     * @return the box of the label written beside an opening the dimension chains don't tell (interior door, interior wall)
     */
    private Shape getLabelBox(Frame f)
    {
        if (!isLabelShown(f))
        {
            return null;
        }
        return PlanDrawing.getCenteredTextBox(getLabel(), LABEL_SIZE, false, getLabelCenter(f), getLabelAngle(f));
    }

    private boolean isLabelShown(Frame f)
    {
        WallNode wall = f.wall;
        return wall != null && !(wall instanceof DormerFront) && (wall.getKind() != WallKind.EXTERIOR || !wall.getDimensions());
    }

    private String getLabel()
    {
        String name = PlanDrawing.getString("plan.opening.short." + getKind().name().toLowerCase(Locale.ROOT));
        String size = getWidthText();
        if (getKind() != OpeningKind.INTERIOR_DOOR && getKind() != OpeningKind.PORTHOLE && getArch() != ArchKind.TRIANGLE
                && getArch() != ArchKind.SLOPED)
        {
            size = size + "/" + PlanDrawing.formatCentimeters(getHeight());
        }
        return name + " " + size;
    }

    private Point2D getLabelCenter(Frame f)
    {
        int sign = -getSwingSign(f);
        double face = sign > 0 ? f.face1 : f.face0;
        return f.at(f.along + getWidth() / 2.0, face + sign * (LABEL_SIZE * 0.9 + 2));
    }

    private double getLabelAngle(Frame f)
    {
        return PlanDrawing.getReadableAngle(Math.atan2(f.dy, f.dx));
    }

    /**
     * @return its bounds on the graph: cut, leaves and label
     */
    public Rectangle2D getBoundsOnGraph()
    {
        if (isToolIcon())
        {
            Point2D location = super.getLocation();
            return new Rectangle2D.Double(location.getX(), location.getY(), TOOL_ICON_SIZE, TOOL_ICON_SIZE);
        }
        return getBoundsOnGraph(new Frame());
    }

    /**
     * @return its bounds on the graph when drawn in a frame; not rounded, so that they slide along the wall exactly as it does
     */
    private Rectangle2D getBoundsOnGraph(Frame f)
    {
        Rectangle2D bounds = getCut(f).getBounds2D();
        bounds.add(getSwingArea(f).getBounds2D());
        getShutterShapes(f).forEach(aPanel -> bounds.add(aPanel.getBounds2D()));
        Shape label = getLabelBox(f);
        if (label != null)
        {
            bounds.add(label.getBounds2D());
        }
        return new Rectangle2D.Double(bounds.getX() - 2, bounds.getY() - 2, bounds.getWidth() + 4, bounds.getHeight() + 4);
    }

    /**
     * @return the top left corner of its bounds where it is drawn, relative to its wall (on the graph while it lies in none)
     */
    @Override
    public Point2D getLocation()
    {
        if (isToolIcon())
        {
            return super.getLocation();
        }
        Rectangle2D bounds = getBoundsOnGraph();
        INode parent = getParent();
        if (parent == null)
        {
            return new Point2D.Double(bounds.getX(), bounds.getY());
        }
        Point2D parentLocation = parent.getLocationOnGraph();
        return new Point2D.Double(bounds.getX() - parentLocation.getX(), bounds.getY() - parentLocation.getY());
    }

    /**
     * In a wall, slides along it: its bounds would start at the given point (as {@link #getLocation} tells it, relative to its
     * wall), brought back onto the wall; the point asked is kept as {@link #getWantedCenter}. Moved into the wall it was dragged
     * onto, it stays where it was shown there. On the graph by itself, it goes there.
     */
    @Override
    public void setLocation(Point2D aPoint)
    {
        if (isToolIcon())
        {
            super.setLocation(aPoint);
            return;
        }
        WallNode wall = getParentWall();
        if (wall != null && this.previewWall == wall)
        {
            // Dropped into the wall it was shown in
            this.offset = this.previewOffset;
            this.previewWall = null;
            return;
        }
        this.previewWall = null;
        INode parent = getParent();
        Point2D origin = parent == null ? new Point2D.Double() : parent.getLocationOnGraph();
        double x = origin.getX() + aPoint.getX();
        double y = origin.getY() + aPoint.getY();
        if (wall == null)
        {
            Frame f = new Frame(null, 0);
            Rectangle2D bounds = getBoundsOnGraph(f);
            Point2D center = getCutCenter(f);
            this.wantedCenter = new Point2D.Double(center.getX() + x - bounds.getX(), center.getY() + y - bounds.getY());
            super.setLocation(this.wantedCenter);
            return;
        }
        // The bounds slide along the wall with it: the distance from the start of the wall is the move along it from 0
        Frame f = new Frame(wall, 0);
        Rectangle2D bounds = getBoundsOnGraph(f);
        double tx = x - bounds.getX();
        double ty = y - bounds.getY();
        double along = tx * f.dx + ty * f.dy;
        double across = -tx * f.dy + ty * f.dx;
        Point2D center = getCutCenter(f);
        this.wantedCenter = new Point2D.Double(center.getX() + f.dx * along - f.dy * across,
                center.getY() + f.dy * along + f.dx * across);
        this.offset = getOffsetFrom(wall, along);
    }

    @Override
    public void translate(double dx, double dy)
    {
        Point2D location = getLocation();
        setLocation(new Point2D.Double(location.getX() + dx, location.getY() + dy));
    }

    @Override
    public Rectangle2D getBounds()
    {
        Rectangle2D bounds = getBoundsOnGraph();
        Point2D location = getLocation();
        return new Rectangle2D.Double(location.getX(), location.getY(), bounds.getWidth(), bounds.getHeight());
    }

    @Override
    public boolean contains(Point2D p)
    {
        if (getWall() == null)
        {
            return getBoundsOnGraph().contains(p);
        }
        Frame f = new Frame();
        Area area = new Area(getCut(f));
        area.add(new Area(getSwingArea(f)));
        getShutterShapes(f).forEach(aPanel -> area.add(new Area(aPanel)));
        Shape label = getLabelBox(f);
        if (label != null)
        {
            area.add(new Area(label));
        }
        // A little room around a thin cut
        return area.contains(p) || area.intersects(p.getX() - 3, p.getY() - 3, 6, 6);
    }

    /**
     * @return what it draws: its cut in the wall and the quarter discs its leaves sweep (shown when it is selected)
     */
    @Override
    public Shape getShape()
    {
        Frame f = new Frame();
        Area area = new Area(getCut(f));
        getShutterShapes(f).forEach(aPanel -> area.add(new Area(aPanel)));
        if (!getKind().isSwinging() || f.wall instanceof DormerFront)
        {
            return area;
        }
        WallPoint p = f::at;
        int swing = getSwingSign(f);
        double swingFace = getSwingFace(f);
        double leaf = getWidth() / (double) getLeaves();
        for (Point2D[] aLeaf : getLeafPoints(p, f.along, f.along + getWidth(), swingFace, swing))
        {
            Point2D hinge = aLeaf[0];
            area.add(new Area(new Arc2D.Double(hinge.getX() - leaf, hinge.getY() - leaf, 2 * leaf, 2 * leaf,
                    getArcStart(aLeaf), getArcExtent(aLeaf), Arc2D.PIE)));
        }
        return area;
    }

    /**
     * @return for each leaf, its hinge, its free end when open (across the wall) and when closed (along the wall)
     */
    private List<Point2D[]> getLeafPoints(WallPoint p, double a, double b, double swingFace, int swing)
    {
        int leaves = getLeaves();
        double leaf = (b - a) / leaves;
        // They close in pairs; one left alone lies on the side of the hand it hasn't
        boolean isHingeAtEnd = isHingeAtEnd(swing);
        List<Point2D[]> points = new ArrayList<Point2D[]>();
        for (int i = 0; i < leaves; i++)
        {
            int rank = leaves == 3 && isHingeAtEnd ? i + 1 : i;
            boolean atEnd = leaves == 1 ? isHingeAtEnd : leaves == 3 && i == (isHingeAtEnd ? 0 : 2) ? i == 2 : rank % 2 == 1;
            double hingeAlong = a + leaf * (atEnd ? i + 1 : i);
            double freeAlong = atEnd ? hingeAlong - leaf : hingeAlong + leaf;
            points.add(new Point2D[] { p.at(hingeAlong, swingFace), p.at(hingeAlong, swingFace + swing * leaf),
                    p.at(freeAlong, swingFace) });
        }
        return points;
    }

    /**
     * @return true if it is hinged on its second side: the hinges are on the right as seen from the side one pushes from, looking
     *         toward the swing
     */
    private boolean isHingeAtEnd(int swing)
    {
        return swing < 0 == (getHand() == Hand.RIGHT);
    }

    /**
     * @return the panels of its swinging shutters on the plan, folded back upon the facade
     */
    private List<Shape> getShutterShapes(Frame f)
    {
        List<Shape> shapes = new ArrayList<Shape>();
        if (getShownShutters() != ShutterKind.SWINGING)
        {
            return shapes;
        }
        int[] panels = getShutterPanels();
        double panel = getShutterPanelWidth();
        double facade = f.insideSign > 0 ? f.face0 : f.face1;
        for (int i = 0; i < 2; i++)
        {
            double jamb = f.along + (i == 0 ? 0 : getWidth());
            double end = jamb + (i == 0 ? -panel : panel);
            for (int j = 0; j < panels[i]; j++)
            {
                double near = facade - f.insideSign * (SHUTTER_GAP + j * (SHUTTER_THICKNESS + SHUTTER_GAP));
                double far = near - f.insideSign * SHUTTER_THICKNESS;
                shapes.add(PlanGeometry.toPath(List.of(f.at(jamb, near), f.at(end, near), f.at(end, far), f.at(jamb, far))));
            }
        }
        return shapes;
    }

    private void paintShutters(Graphics2D g2, Frame f)
    {
        g2.setStroke(new BasicStroke(0.8f));
        for (Shape aPanel : getShutterShapes(f))
        {
            g2.setColor(Color.WHITE);
            g2.fill(aPanel);
            g2.setColor(PlanDrawing.INK);
            g2.draw(aPanel);
        }
        if (getShownShutters() == ShutterKind.ROLLING)
        {
            // Its box above the opening, in the thickness of the wall
            double facade = f.insideSign > 0 ? f.face0 : f.face1;
            double a = f.along;
            double b = a + getWidth();
            double near = facade + f.insideSign * 2;
            double far = facade + f.insideSign * Math.min(ROLLER_DEPTH, f.face1 - f.face0 - 2);
            g2.setColor(PlanDrawing.INK);
            g2.setStroke(new BasicStroke(0.7f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 6, 4 }, 0));
            g2.draw(PlanGeometry.toPath(List.of(f.at(a, near), f.at(b, near), f.at(b, far), f.at(a, far))));
        }
    }

    private double getArcStart(Point2D[] leaf)
    {
        return -Math.toDegrees(Math.atan2(leaf[1].getY() - leaf[0].getY(), leaf[1].getX() - leaf[0].getX()));
    }

    private double getArcExtent(Point2D[] leaf)
    {
        double endAngle = -Math.toDegrees(Math.atan2(leaf[2].getY() - leaf[0].getY(), leaf[2].getX() - leaf[0].getX()));
        return Math.IEEEremainder(endAngle - getArcStart(leaf), 360);
    }

    @Override
    public List<Point2D> getSelectionPoints()
    {
        return new ArrayList<Point2D>();
    }

    @Override
    public boolean addConnection(IEdge e)
    {
        return false;
    }

    @Override
    public int getZ()
    {
        return getDormer() == null ? OPENING_Z : ON_ROOF_Z;
    }

    @Override
    public void draw(Graphics2D g2)
    {
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        AffineTransform oldTransform = g2.getTransform();
        if (isToolIcon())
        {
            new PlanToolIcons(g2).drawOpening(getKind(), super.getLocation());
        }
        else
        {
            Frame f = new Frame();
            if (getWall() == null)
            {
                // Not in a wall (while dropped from the tool bar): a piece of wall around it
                g2.setColor(PlanDrawing.THIN);
                g2.setStroke(new BasicStroke(1f));
                g2.draw(new Line2D.Double(f.at(-10, f.face0), f.at(getWidth() + 10, f.face0)));
                g2.draw(new Line2D.Double(f.at(-10, f.face1), f.at(getWidth() + 10, f.face1)));
            }
            if (f.wall instanceof DormerFront)
            {
                // From above, below the edge of the roof
                g2.setColor(RoofElementNode.GLASS);
                g2.fill(getCut(f));
                g2.setColor(PlanDrawing.INK);
                g2.setStroke(new BasicStroke(1f));
                g2.draw(getCut(f));
            }
            else
            {
                paintOpening(g2, f);
            }
            paintShutters(g2, f);
            Shape label = getLabelBox(f);
            if (label != null)
            {
                PlanDrawing.drawText(g2, getLabel(), LABEL_SIZE, false, getLabelCenter(f), getLabelAngle(f), PlanDrawing.INK);
            }
        }
        g2.setTransform(oldTransform);
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    /**
     * Draws the joinery where it lies in the thickness of its wall
     */
    private void paintOpening(Graphics2D g2, Frame f)
    {
        WallPoint p = f::at;
        double face0 = f.face0;
        double face1 = f.face1;
        int insideSign = f.insideSign;
        double w = getWidth();
        double a = f.along;
        double b = a + w;
        double[] frame = getJoineryRange(f);
        boolean isPlaced = isJoineryPlaced(f.wall);
        double middle = (frame[0] + frame[1]) / 2;
        int swing = getSwingSign(f);
        double swingFace = getSwingFace(f);
        float thin = 0.7f;
        float medium = 1.1f;
        float thick = 1.8f;
        // The jambs
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(new BasicStroke(thin));
        g2.draw(new Line2D.Double(p.at(a, face0), p.at(a, face1)));
        g2.draw(new Line2D.Double(p.at(b, face0), p.at(b, face1)));
        if (isPlaced)
        {
            // Its frame, and the edge of the sill where the wall goes on outside
            double outside = insideSign > 0 ? face0 : face1;
            g2.draw(new Line2D.Double(p.at(a, frame[0]), p.at(b, frame[0])));
            g2.draw(new Line2D.Double(p.at(a, frame[1]), p.at(b, frame[1])));
            g2.draw(new Line2D.Double(p.at(a, outside), p.at(b, outside)));
        }
        switch (getKind())
        {
        case SLIDING_BAY:
        {
            // On two rails, each leaf going a little beyond the next one when it slides before it; the two middle ones of four meet
            int count = getLeaves();
            double overlap = w * 0.05;
            g2.setStroke(new BasicStroke(thick));
            for (int i = 0; i < count; i++)
            {
                boolean isMeetingBefore = count == 4 && i == 2;
                boolean isMeetingAfter = count == 4 && i == 1;
                double rail = middle + (i % 3 == 0 || count == 3 && i == 2 ? -2 : 2);
                g2.draw(new Line2D.Double(p.at(a + w * i / count - (i == 0 || isMeetingBefore ? 0 : overlap), rail),
                        p.at(a + w * (i + 1) / count + (i == count - 1 || isMeetingAfter ? 0 : overlap), rail)));
            }
            if (count == 4)
            {
                g2.setStroke(new BasicStroke(medium));
                g2.draw(new Line2D.Double(p.at(a + w / 2, middle - 1), p.at(a + w / 2, middle + 5)));
            }
            g2.setStroke(new BasicStroke(thin));
            g2.draw(new Line2D.Double(p.at(a, middle), p.at(b, middle)));
            break;
        }
        case DOORWAY:
        {
            // Nothing but the lintel above
            g2.setStroke(new BasicStroke(thin, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 6, 4 }, 0));
            g2.draw(new Line2D.Double(p.at(a, face0), p.at(b, face0)));
            g2.draw(new Line2D.Double(p.at(a, face1), p.at(b, face1)));
            break;
        }
        case PORTHOLE:
        {
            paintGlass(g2, p, a, b, frame, isPlaced);
            break;
        }
        case GARAGE_DOOR:
        {
            g2.setStroke(new BasicStroke(thick));
            g2.draw(new Line2D.Double(p.at(a, middle), p.at(b, middle)));
            g2.setStroke(new BasicStroke(thin, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 6, 4 }, 0));
            double inside = insideSign > 0 ? face1 : face0;
            g2.draw(new Line2D.Double(p.at(a, inside + insideSign * GARAGE_TRACK), p.at(b, inside + insideSign * GARAGE_TRACK)));
            g2.draw(new Line2D.Double(p.at(a, inside), p.at(a, inside + insideSign * GARAGE_TRACK)));
            g2.draw(new Line2D.Double(p.at(b, inside), p.at(b, inside + insideSign * GARAGE_TRACK)));
            break;
        }
        default:
        {
            boolean isWindow = getKind() == OpeningKind.WINDOW || getKind() == OpeningKind.FRENCH_WINDOW;
            if (isWindow)
            {
                paintGlass(g2, p, a, b, frame, isPlaced);
            }
            double leaf = w / getLeaves();
            for (Point2D[] aLeaf : getLeafPoints(p, a, b, swingFace, swing))
            {
                Point2D hinge = aLeaf[0];
                g2.setStroke(new BasicStroke(isWindow ? medium : thick));
                g2.draw(new Line2D.Double(hinge, aLeaf[1]));
                g2.setStroke(new BasicStroke(thin));
                g2.draw(new Arc2D.Double(hinge.getX() - leaf, hinge.getY() - leaf, 2 * leaf, 2 * leaf, getArcStart(aLeaf),
                        getArcExtent(aLeaf), Arc2D.OPEN));
            }
            if (!isWindow)
            {
                // The sill of a door, across the wall
                g2.setStroke(new BasicStroke(thin));
                g2.draw(new Line2D.Double(p.at(a, swingFace), p.at(b, swingFace)));
            }
            break;
        }
        }
    }

    /**
     * @param frame between which offsets its frame lies
     * @param isFrameDrawn true if this frame is drawn already
     */
    private void paintGlass(Graphics2D g2, WallPoint p, double a, double b, double[] frame, boolean isFrameDrawn)
    {
        double middle = (frame[0] + frame[1]) / 2;
        g2.setStroke(new BasicStroke(0.7f));
        for (double anOffset : isFrameDrawn ? new double[] { middle } : frame)
        {
            g2.draw(new Line2D.Double(p.at(a, anOffset), p.at(b, anOffset)));
        }
    }

    /**
     * A point given by its distance along a wall and its offset across it
     */
    private interface WallPoint
    {
        Point2D at(double along, double offset);
    }

    @Override
    public boolean isPropertyShown(String propertyName)
    {
        switch (propertyName)
        {
        case "heightSize":
            return getKind() != OpeningKind.PORTHOLE && getArch() != ArchKind.TRIANGLE && getArch() != ArchKind.SLOPED;
        case "triangleHeight":
            return getArch() == ArchKind.TRIANGLE;
        case "sill":
            return getKind().hasSill();
        case "grille":
            return getKind() == OpeningKind.WINDOW;
        case "leaves":
            return getKind() == OpeningKind.WINDOW || getKind() == OpeningKind.FRENCH_WINDOW;
        case "doorLeaves":
            return getKind() == OpeningKind.ENTRY_DOOR;
        case "bayLeaves":
            return getKind() == OpeningKind.SLIDING_BAY;
        case "arch":
            return getKind().hasArch();
        case "archHeight":
            return getArch() == ArchKind.LOW;
        case "shutters":
            return getKind().hasShutters() && getArch() != ArchKind.TRIANGLE && isInOutsideWall();
        case "joinery":
            return isJoineryPlaced(getWall());
        case "hand":
        case "outward":
            return getKind().isSwinging();
        default:
            return true;
        }
    }

    @Override
    public String getPropertyTitle(String propertyName)
    {
        if ("widthSize".equals(propertyName) && getKind() == OpeningKind.PORTHOLE)
        {
            return PlanDrawing.getString("plan.property.diameter");
        }
        return PlanDrawing.getString("plan.property." + (propertyName.endsWith("Leaves") ? "leaves" : propertyName.toLowerCase(Locale.ROOT)));
    }

    /**
     * Makes this node drawn as an icon of the tool bar (only for its prototype)
     */
    public void enableToolIcon()
    {
        this.toolIcon = true;
    }

    private boolean isToolIcon()
    {
        return this.toolIcon;
    }

    @Override
    public boolean addChild(INode n, Point2D p)
    {
        return false;
    }

    @Override
    public OpeningNode clone()
    {
        OpeningNode cloned = (OpeningNode) super.clone();
        cloned.toolIcon = false;
        cloned.previewWall = null;
        cloned.wantedCenter = null;
        return cloned;
    }

    private OpeningKind kind;

    private Integer width;

    private Integer height;

    private Integer sill;

    private Integer leaves;

    private Hand hand;

    private Boolean outward;

    private Boolean grille;

    private ArchKind arch;

    private Integer archHeight;

    private Integer triangleHeight;

    private ShutterKind shutters;

    /** Null for the usual one */
    private JoineryPosition joinery;

    private Double offset;

    private transient boolean toolIcon;

    /** The wall it is dragged onto, where it is drawn until it is released into it; null otherwise */
    private transient WallNode previewWall;

    /** Its distance from the start of that wall */
    private transient double previewOffset;

    /** Where the last move asked its middle to be, on the graph */
    private transient Point2D wantedCenter;

    /** A window whose size wasn't chosen */
    private static final int USUAL_WIDTH = 60;

    private static final int USUAL_HEIGHT = 95;

    /** Height of the lintels of the doors and French windows, where the windows end by default */
    public static final int DEFAULT_LINTEL = 215;

    /** Where a triangle or a head following the roof starts by default */
    private static final int LOW_SILL = 100;

    /** Height of the sill of a window above the slope in front of its dormer, and of what is left above it */
    private static final int DORMER_SILL = 10;

    /** What is left of the front of a dormer beside its windows, at least */
    private static final int MIN_JAMB = 10;

    /** A window as wide closes with two leaves unless the user chose, in a dormer */
    private static final int TWO_LEAVES = 100;

    /** What an opening keeps in sight below a low roof, in cm */
    private static final int MIN_SEEN = 40;

    /** Between a lower roof and the sill of a window above it, in cm */
    private static final double ABOVE_ROOF = 10;

    /** How far outside its wall a lower roof is looked for, in cm */
    private static final double BESIDE_WALL = 2;

    /** A roof rising less than that along the wall is level */
    private static final double MIN_RISE = 0.03;

    private static final int MAX_LEAVES = 4;

    /** Height of a low arch, compared to its width */
    private static final double LOW_ARCH = 0.15;

    /** A panel of a shutter isn't wider, in cm */
    private static final double MAX_PANEL = 80;

    private static final double SHUTTER_THICKNESS = 3;

    /** Thickness of the frame of an outside window or door, in cm */
    private static final double JOINERY_THICKNESS = 6;

    /** The same where it isn't placed in the thickness of the wall */
    private static final double THIN_JOINERY = 4;

    private static final double SHUTTER_GAP = 1;

    private static final double ROLLER_BOX = 25;

    private static final double ROLLER_DEPTH = 22;

    private static final int MIN_SIZE = 20;

    private static final int MAX_WIDTH = 1000;

    private static final int MAX_HEIGHT = 500;

    private static final double MIDDLE_MAGNET = 5;

    private static final double FREE_WALL_THICKNESS = 32;

    private static final double GARAGE_TRACK = 60;

    private static final double LABEL_SIZE = 12;

    private static final int TOOL_ICON_SIZE = 40;

    /** Above the walls, below the furniture */
    static final int OPENING_Z = -5;

    /** Above the roofs */
    private static final int ON_ROOF_Z = 1;
}
