package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Area;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

import com.horstmann.violet.framework.propertyeditor.IDynamicPropertyBean;
import com.horstmann.violet.framework.util.ScreenDrawing;
import com.horstmann.violet.product.diagram.abstracts.node.INode;

/**
 * The plan of a level of the building (basement, ground floor, upper floor), with its ceiling height, the technical space between
 * this ceiling and the floor above, the thickness of its floor (its rooms may have another floor or ceiling, see {@link RoomNode})
 * and, for the lowest level, the crawl space below it. The levels lie upon each other at the same coordinates: while a level is
 * drawn, the one below (or above, for a basement) shows in shadow under it, on the screen only, and its corners attract the points
 * drawn.
 */
public class PlanLevel extends PlanSheet implements IDynamicPropertyBean
{
    /**
     * @return the name given by the user, else the one of its place: "Ground floor", "1st floor", "Basement"
     */
    public String getName()
    {
        return this.name == null ? getAutomaticName() : this.name;
    }

    public void setName(String newValue)
    {
        String trimmed = newValue == null ? "" : newValue.trim();
        this.name = trimmed.isEmpty() || trimmed.equals(getAutomaticName()) ? null : trimmed;
    }

    private String getAutomaticName()
    {
        return getBuilding() == null ? "" : isAttic() ? PlanDrawing.getString("plan.level.attic")
                : getAutomaticName(getBuilding().getLevelNumber(this));
    }

    /**
     * @param number 0 for the ground floor, 1 and more above, -1 and less below
     * @return the name of a level at this place
     */
    public static String getAutomaticName(int number)
    {
        if (number == 0)
        {
            return PlanDrawing.getString("plan.level.ground");
        }
        String key = number > 0 ? "plan.level.floor" : "plan.level.basement";
        int rank = Math.abs(number);
        return rank == 1 ? PlanDrawing.getString(key + ".first")
                : MessageFormat.format(PlanDrawing.getString(key + ".other"), Integer.toString(rank));
    }

    @Override
    public String getTitle()
    {
        return getName();
    }

    /**
     * @return the altitude of its finished floor, in cm, from the ground floor's
     */
    public int getElevation()
    {
        return getBuilding() == null ? 0 : getBuilding().getElevation(this);
    }

    /**
     * @return the altitude of its floor, in cm from the natural ground, which is always the level 0 of what the plans tell
     */
    public int getAltitude()
    {
        return getBuilding() == null ? getElevation() : getElevation() - getBuilding().getSection().getDrawing().getGround();
    }

    /**
     * @return true for the rooms under the roof: it lies on the walls of the level below, and cuts the walls and partitions of this
     *         one. Only the highest level may be one.
     */
    public Boolean getAttic()
    {
        return Boolean.TRUE.equals(this.attic) && canBeAttic();
    }

    public void setAttic(Boolean newValue)
    {
        this.attic = Boolean.TRUE.equals(newValue) ? Boolean.TRUE : null;
    }

    boolean isAttic()
    {
        return getAttic();
    }

    private boolean canBeAttic()
    {
        return getBuilding() != null && getLevelAbove() == null && getBuilding().getLevelNumber(this) > 0;
    }

    /**
     * @return the ground its walls cover, with all they enclose
     */
    Area getFootprint()
    {
        return getWallLayout().getFootprint();
    }

    /**
     * @return the height under its ceiling, in cm
     */
    public Integer getCeilingHeight()
    {
        return this.ceilingHeight == null ? DEFAULT_CEILING_HEIGHT : this.ceilingHeight;
    }

    public void setCeilingHeight(Integer newValue)
    {
        this.ceilingHeight = newValue == null || newValue == DEFAULT_CEILING_HEIGHT ? null : Math.max(100, newValue);
    }

    /**
     * @return the height of the space between its ceiling and the floor above, for the ducts and pipes, in cm (0 for none)
     */
    public Integer getTechnicalSpace()
    {
        return this.technicalSpace == null ? 0 : this.technicalSpace;
    }

    public void setTechnicalSpace(Integer newValue)
    {
        this.technicalSpace = newValue == null || newValue <= 0 ? null : newValue;
    }

    /**
     * @return the height of its walls, from its floor up to the floor above: its ceiling height and its technical space, in cm
     */
    public int getStructureHeight()
    {
        return getCeilingHeight() + getTechnicalSpace();
    }

    /**
     * @param room the surface of a room its walls enclose
     * @return the label laid in it, null if there is none
     */
    RoomNode findRoomNode(Area room)
    {
        for (INode aNode : getAllNodes())
        {
            if (aNode instanceof RoomNode && room.contains(((RoomNode) aNode).getSeed()))
            {
                return (RoomNode) aNode;
            }
        }
        return null;
    }

    List<StairsNode> getStairs()
    {
        return PlacedNode.findAll(this, StairsNode.class);
    }

    List<CanopyNode> getCanopies()
    {
        return PlacedNode.findAll(this, CanopyNode.class);
    }

    List<PlatformNode> getPlatforms()
    {
        return PlacedNode.findAll(this, PlatformNode.class);
    }

    /**
     * @return what its stairs and terraces are drawn from, to know whether they changed
     */
    List<Object> getPlacedKey()
    {
        List<Object> key = new ArrayList<Object>();
        for (PlacedNode aNode : PlacedNode.findAll(this, PlacedNode.class))
        {
            if (aNode instanceof FurnitureNode)
            {
                continue; // seen on its plan only
            }
            key.add(aNode);
            key.add(aNode.getUndoState());
        }
        for (BeamNode aBeam : getBeams())
        {
            key.add(aBeam);
            key.add(aBeam.getUndoState());
            key.add(aBeam.getWidth());
            key.add(aBeam.getHeight());
        }
        if (!key.isEmpty())
        {
            // They go from the floor of a room to another one
            for (PlanLevel aLevel : new PlanLevel[] { this, getLevelAbove() })
            {
                for (RoomNode aRoom : aLevel == null ? List.<RoomNode> of() : aLevel.getShiftedRooms())
                {
                    key.add(aRoom.getSeed());
                    key.add(aRoom.getFloorOffset());
                }
            }
        }
        return key;
    }

    /**
     * @return the level it carries, null for the highest one
     */
    PlanLevel getLevelAbove()
    {
        return getNeighbor(1);
    }

    /**
     * @return the level carrying it, null for the lowest one
     */
    PlanLevel getLevelBelow()
    {
        return getNeighbor(-1);
    }

    /**
     * @return its stairs, those coming up to it from the level below, and its fixed cupboards
     */
    @Override
    protected List<Area> getStairsShapes()
    {
        return PlanCache.get(this, "stairs", this::findStairsShapes);
    }

    private List<Area> findStairsShapes()
    {
        List<Area> shapes = super.getStairsShapes();
        PlacedNode.findAll(this, ClosetNode.class).forEach(aCloset -> shapes.add(aCloset.getArea()));
        if (getLevelBelow() != null)
        {
            shapes.addAll(getLevelBelow().getStairs().stream().filter(aNode -> !aNode.isOutside()).map(PlacedNode::getArea).toList());
        }
        return shapes;
    }

    @Override
    protected Area getLowerStorey()
    {
        PlanLevel below = getLevelBelow();
        return below == null || getBuilding().getLevelNumber(this) < 1 ? new Area() : below.getFootprint();
    }

    /**
     * @return what its walls have before them, the lower part of the building included: its roof is seen there
     */
    @Override
    protected List<Area> getOutsideShapes()
    {
        return PlanCache.get(this, "outside", this::findOutsideShapes);
    }

    private List<Area> findOutsideShapes()
    {
        List<Area> shapes = super.getOutsideShapes();
        Area lower = getLowerStorey();
        if (!lower.isEmpty())
        {
            shapes.add(lower);
        }
        return shapes;
    }

    /**
     * @return the altitude of the underside of what lies above a point of this level: its ceiling structure inside, a canopy or a roof
     *         outside
     */
    double getUndersideAbove(Point2D p)
    {
        double structure = getElevation() + getStructureHeight();
        double lowest = getFootprint().contains(p) ? structure : Double.POSITIVE_INFINITY;
        for (CanopyNode aCanopy : getCanopies())
        {
            lowest = aCanopy.getArea().contains(p) ? Math.min(lowest, aCanopy.getUnderside()) : lowest;
        }
        for (RoofBody aBody : getBuilding() == null || getBuilding().getRoofs().getRoofNodes().isEmpty() ? List.<RoofBody> of()
                : getBuilding().getRoofs().getRoofModel().getRoofBodies())
        {
            double underside = aBody.contains(p.getX(), p.getY()) ? aBody.getUnderside(p.getX(), p.getY()) : 0;
            lowest = underside > getElevation() + HEAD ? Math.min(lowest, underside) : lowest;
        }
        return lowest == Double.POSITIVE_INFINITY ? structure : lowest;
    }

    List<PostNode> getPosts()
    {
        return PlacedNode.findAll(this, PostNode.class);
    }

    List<BeamNode> getBeams()
    {
        return PlacedNode.findAll(this, BeamNode.class);
    }

    private PlanLevel getNeighbor(int step)
    {
        List<PlanLevel> levels = getBuilding() == null ? List.of() : getBuilding().getLevels();
        int index = levels.indexOf(this);
        return index < 0 || index + step < 0 || index + step >= levels.size() ? null : levels.get(index + step);
    }

    /**
     * @return all the holes of its floor
     */
    Area getStairwell()
    {
        return new Area(PlanCache.get(this, "wells", this::findStairwell));
    }

    private Area findStairwell()
    {
        Area wells = getStairsWell();
        wells.add(getVoid());
        return wells;
    }

    /**
     * @return what is left open in its floor, whatever the stairs
     */
    Area getVoid()
    {
        Area open = new Area();
        getVoidNodes().forEach(aVoid -> open.add(aVoid.getHole(this)));
        return open;
    }

    /**
     * @return those opening its floor, laid on it or on the level below
     */
    private List<VoidNode> getVoidNodes()
    {
        List<VoidNode> voids = new ArrayList<VoidNode>();
        for (PlanLevel aLevel : new PlanLevel[] { getLevelBelow(), this })
        {
            if (aLevel != null)
            {
                voids.addAll(PlacedNode.findAll(aLevel, VoidNode.class));
            }
        }
        voids.removeIf(aVoid -> aVoid.getOpenedLevel() != this);
        return voids;
    }

    /**
     * @return where nothing separates its rooms from the roof
     */
    Area getCeilingVoid()
    {
        Area open = new Area();
        for (VoidNode aVoid : PlacedNode.findAll(this, VoidNode.class))
        {
            if (aVoid.getOpenCeiling())
            {
                open.add(aVoid.getHole(this));
            }
        }
        return open;
    }

    /**
     * @return the sides of the holes of its floor one could fall from, where guard rails stand: neither along the walls nor where the
     *         stairs arrive
     */
    List<PlanFace> getWellRails()
    {
        List<PlanFace> rails = new ArrayList<PlanFace>();
        Area wells = getStairwell();
        if (!wells.isEmpty())
        {
            Area obstacles = new Area(getWallLayout().getSolidUnion());
            if (getLevelBelow() != null)
            {
                getLevelBelow().getStairs().stream().filter(aStaircase -> !aStaircase.isOutside())
                        .forEach(aStaircase -> obstacles.add(aStaircase.getRailGaps()));
            }
            PlanFace.around(wells, false).forEach(aFace -> rails.addAll(aFace.getFreeParts(obstacles)));
        }
        return rails;
    }

    void drawWellRails(Graphics2D g2)
    {
        getWellRails().forEach(aRail -> PlacedNode.drawRail(g2, aRail.p(), aRail.q()));
    }

    /**
     * @return the holes the stairs of the level below open in its floor
     */
    Area getStairsWell()
    {
        Area wells = new Area();
        PlanLevel below = getLevelBelow();
        if (below != null)
        {
            below.getStairs().forEach(aStaircase -> wells.add(aStaircase.getStairwell()));
        }
        return wells;
    }

    /**
     * @return the altitude of the floor at a point: the one of the room it lies in
     */
    double getFloorAt(Point2D point)
    {
        double elevation = getElevation();
        for (RoomNode aRoom : getShiftedRooms())
        {
            Area enclosure = aRoom.getEnclosure();
            if (enclosure != null && enclosure.contains(point))
            {
                return elevation + aRoom.getFloorOffset();
            }
        }
        return elevation;
    }

    private List<RoomNode> getShiftedRooms()
    {
        return PlanCache.get(this, "shifted", this::findShiftedRooms);
    }

    private List<RoomNode> findShiftedRooms()
    {
        List<RoomNode> shifted = new ArrayList<RoomNode>();
        for (INode aNode : getAllNodes())
        {
            if (aNode instanceof RoomNode && ((RoomNode) aNode).getFloorOffset() != 0)
            {
                shifted.add((RoomNode) aNode);
            }
        }
        return shifted;
    }

    /**
     * @return how much higher than the floor of this level an opening stands, in cm: on the floor of its room, on the higher one
     *         between two rooms
     */
    int getFloorOffset(OpeningNode opening)
    {
        WallNode wall = opening.getWall();
        Shape cut = wall == null || getShiftedRooms().isEmpty() ? null : getWallLayout().getOpeningCut(opening);
        if (cut == null)
        {
            return 0;
        }
        Point2D p = wall.getStartOnGraph();
        Point2D q = wall.getEndOnGraph();
        double length = Math.max(1e-9, p.distance(q));
        Point2D center = PlanGeometry.getCenter(PlanGeometry.getLoops(cut).get(0));
        Integer offset = null;
        for (int aSide : new int[] { -1, 1 })
        {
            Area room = null;
            for (int distance = 5; distance <= ROOM_REACH && room == null; distance += 5)
            {
                Point2D beside = new Point2D.Double(center.getX() - (q.getY() - p.getY()) / length * distance * aSide,
                        center.getY() + (q.getX() - p.getX()) / length * distance * aSide);
                room = getWallLayout().getRooms().stream().filter(aRoom -> aRoom.contains(beside)).findFirst().orElse(null);
            }
            if (room != null)
            {
                RoomNode label = findRoomNode(room);
                int itsOffset = label == null ? 0 : label.getFloorOffset();
                offset = offset == null ? itsOffset : Math.max(offset, itsOffset);
            }
        }
        return offset == null ? 0 : offset;
    }

    /**
     * @return the thickness of its floor, in cm
     */
    public Integer getFloorThickness()
    {
        return this.floorThickness == null ? DEFAULT_FLOOR_THICKNESS : this.floorThickness;
    }

    public void setFloorThickness(Integer newValue)
    {
        this.floorThickness = newValue == null || newValue == DEFAULT_FLOOR_THICKNESS ? null : Math.max(5, newValue);
    }

    /**
     * @return the height of the crawl space below the lowest level, in cm (0 for none)
     */
    public Integer getCrawlSpace()
    {
        return this.crawlSpace == null ? DEFAULT_CRAWL_SPACE : this.crawlSpace;
    }

    public void setCrawlSpace(Integer newValue)
    {
        this.crawlSpace = newValue == null || newValue == DEFAULT_CRAWL_SPACE ? null : Math.max(0, newValue);
    }

    /**
     * @return its settings, for {@link #setSettings(List)}
     */
    public List<Object> getSettings()
    {
        List<Object> settings = new ArrayList<Object>();
        settings.add(this.name);
        settings.add(this.ceilingHeight);
        settings.add(this.floorThickness);
        settings.add(this.crawlSpace);
        settings.add(this.technicalSpace);
        settings.add(this.attic);
        return settings;
    }

    public void setSettings(List<Object> settings)
    {
        this.name = (String) settings.get(0);
        this.ceilingHeight = (Integer) settings.get(1);
        this.floorThickness = (Integer) settings.get(2);
        this.crawlSpace = (Integer) settings.get(3);
        this.technicalSpace = (Integer) settings.get(4);
        this.attic = (Boolean) settings.get(5);
    }

    @Override
    public boolean isPropertyShown(String propertyName)
    {
        if ("attic".equals(propertyName))
        {
            return canBeAttic();
        }
        return !"crawlSpace".equals(propertyName) || getBuilding() == null || getBuilding().getLevels().get(0) == this;
    }

    @Override
    public String getPropertyTitle(String propertyName)
    {
        return PlanDrawing.getString(
                "name".equals(propertyName) ? "plan.property.levelname" : "plan.property." + propertyName.toLowerCase(Locale.ROOT));
    }

    /**
     * Copies the outside walls of another level, without their openings: where the walls of this one most often stand
     */
    public void copyOutsideWalls(PlanLevel other)
    {
        for (INode aNode : new ArrayList<INode>(other.getAllNodes()))
        {
            if (aNode instanceof WallNode && ((WallNode) aNode).getKind() == WallKind.EXTERIOR)
            {
                WallNode wall = ((WallNode) aNode).clone();
                for (INode aChild : new ArrayList<INode>(wall.getChildren()))
                {
                    wall.removeChild(aChild);
                }
                wall.forgetInsideDimensions();
                wall.leaveGroup();
                addNode(wall, aNode.getLocation());
            }
        }
    }

    /**
     * @return the points of the levels in shadow that attract those drawn: the ends of their walls
     */
    public List<Point2D> getSilhouetteCorners()
    {
        List<Point2D> corners = new ArrayList<Point2D>();
        if (getBuilding() == null)
        {
            return corners;
        }
        for (PlanLevel aLevel : getBuilding().getSilhouettes(this))
        {
            for (INode aNode : aLevel.getAllNodes())
            {
                if (aNode instanceof WallNode)
                {
                    corners.add(((WallNode) aNode).getStartOnGraph());
                    corners.add(((WallNode) aNode).getEndOnGraph());
                }
            }
        }
        return corners;
    }

    /**
     * Also those of the level in shadow, so that the windows lie exactly above each other
     */
    @Override
    public List<OpeningNode> getFacingOpenings()
    {
        List<OpeningNode> openings = super.getFacingOpenings();
        if (getBuilding() != null)
        {
            for (PlanLevel aLevel : getBuilding().getSilhouettes(this))
            {
                for (INode aNode : aLevel.getAllNodes())
                {
                    if (aNode instanceof OpeningNode)
                    {
                        openings.add((OpeningNode) aNode);
                    }
                }
            }
        }
        return openings;
    }

    /**
     * What comes up from the level below counts too
     */
    @Override
    List<Object> getDrawingKey()
    {
        List<Object> key = super.getDrawingKey();
        PlanLevel below = getLevelBelow();
        key.add(getBuilding() == null ? 0 : getBuilding().getSection().getDrawing().getGround());
        key.add(getSettings());
        if (below != null)
        {
            key.add(below.getPlacedKey());
            key.add(below.getSettings());
            key.add(getBuilding().getRoofs().getRoofNodes().isEmpty() ? 0 : getBuilding().getRoofs().getRoofModel());
        }
        if (getLevelAbove() != null)
        {
            key.add(getLevelAbove().getPlacedKey());
        }
        return key;
    }

    /**
     * The walls of every level count, so that the view doesn't move from one level to the next
     */
    @Override
    public Rectangle2D getClipBounds()
    {
        Rectangle2D bounds = getOwnBounds();
        if (getBuilding() != null)
        {
            for (PlanLevel aLevel : getBuilding().getLevels())
            {
                Rectangle2D walls = aLevel == this ? null : aLevel.getWallLayout().getSolidUnion().getBounds2D();
                if (walls != null && !walls.isEmpty())
                {
                    bounds = bounds == null ? walls : bounds.createUnion(walls);
                }
            }
        }
        return bounds == null ? new Rectangle2D.Double() : bounds;
    }

    @Override
    protected void drawAutomaticDimensions(Graphics2D g2)
    {
        getWallLayout().paintDimensions(g2, getRoomsWithoutDimensions());
        for (StairsNode aStaircase : PlacedNode.findAll(this, StairsNode.class))
        {
            if (aStaircase.getDimensions())
            {
                new StairsDimensions(aStaircase).draw(g2);
            }
        }
    }

    @Override
    public void draw(Graphics2D g2, Predicate<Object> isDrawn)
    {
        IBuilding building = getBuilding();
        if (building == null)
        {
            super.draw(g2, isDrawn);
            return;
        }
        // In layers, what lies around the elements goes with those that don't change
        boolean isWithSurroundings = isDrawn == null || isDrawn.test(this);
        if (isWithSurroundings && !isAttic() && getLevelBelow() != null && !getWallLayout().getSolidUnion().isEmpty())
        {
            drawRoofsBelow(g2);
        }
        if (isWithSurroundings && isAttic() && ScreenDrawing.isOnScreen(g2))
        {
            building.getRoofs().drawShadow(g2);
        }
        if (isWithSurroundings && building.getActiveSheet() == this && ScreenDrawing.isOnScreen(g2))
        {
            for (PlanLevel aLevel : building.getSilhouettes(this))
            {
                aLevel.drawSilhouette(g2, aLevel != getLevelBelow());
            }
        }
        if (isWithSurroundings && getLevelBelow() != null)
        {
            getVoidNodes().stream().filter(aVoid -> aVoid.getLevel() != this).forEach(aVoid -> aVoid.drawFromAbove(g2));
            getLevelBelow().getStairs().forEach(aStaircase -> aStaircase.drawFromAbove(g2));
            drawRoofTerraces(g2);
            drawWellRails(g2);
            drawRailWalls(g2);
        }
        if (isWithSurroundings && getLevelAbove() != null)
        {
            getLevelAbove().getVoidNodes().stream().filter(aVoid -> aVoid.getLevel() != this).forEach(aVoid -> aVoid.drawFromBelow(g2));
        }
        super.draw(g2, isDrawn);
        if (isWithSurroundings)
        {
            if (building.getLevelNumber(this) == 0)
            {
                drawPosts(g2);
            }
            drawRoofAbove(g2);
        }
    }

    /**
     * Draws the roofs of the lower storeys, seen around this one: pale, with their tiles and ridges
     */
    private void drawRoofsBelow(Graphics2D g2)
    {
        PlanRoofs roofs = getBuilding().getRoofs();
        if (roofs.getRoofNodes().isEmpty())
        {
            return;
        }
        List<RoofPiece> pieces = new ArrayList<RoofPiece>(roofs.getRoofModel().getBuiltPieces());
        int number = getBuilding().getLevelNumber(this);
        pieces.removeIf(aPiece -> aPiece.getBody().getRoof() == null || getBuilding().getLevelNumber(aPiece.getBody().getRoof().findLevel()) >= number);
        if (pieces.isEmpty())
        {
            return;
        }
        Shape oldClip = g2.getClip();
        Area around = new Area(new Rectangle2D.Double(-AROUND, -AROUND, 2 * AROUND, 2 * AROUND));
        around.subtract(getFootprint());
        g2.clip(around);
        RoofNode.drawPalePieces(g2, pieces);
        g2.setClip(oldClip);
    }

    /**
     * @return the partitions of the level below standing between the flights of its stairs: they go on up to a guard rail
     */
    Area getRailWalls()
    {
        Area walls = new Area();
        PlanLevel below = getLevelBelow();
        if (below == null)
        {
            return walls;
        }
        for (StairsNode aStaircase : below.getStairs())
        {
            Area between = aStaircase.getStairwell();
            between.subtract(aStaircase.getStepsArea());
            if (between.isEmpty())
            {
                continue;
            }
            for (INode aNode : below.getAllNodes())
            {
                if (aNode instanceof WallNode && ((WallNode) aNode).getKind() != WallKind.EXTERIOR)
                {
                    Area part = new Area(below.getWallLayout().getOutline((WallNode) aNode));
                    part.intersect(between);
                    walls.add(part);
                }
            }
        }
        return walls;
    }

    private void drawRailWalls(Graphics2D g2)
    {
        Area walls = getRailWalls();
        if (walls.isEmpty())
        {
            return;
        }
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.setColor(RAIL_WALL);
        g2.fill(walls);
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(new BasicStroke(1.4f));
        g2.draw(walls);
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    /**
     * Draws the flat roofs one walks out onto from this level
     */
    private void drawRoofTerraces(Graphics2D g2)
    {
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        for (RoofNode aRoof : getBuilding().getRoofs().getRoofNodes())
        {
            List<PlacedNode.Rail> rails = aRoof.findLevel() == getLevelBelow() ? new RoofTerrace(aRoof).getRails() : List.of();
            if (!rails.isEmpty())
            {
                Area terrace = PlanGeometry.toArea(aRoof.getOutlineOnGraph());
                terrace.subtract(getFootprint());
                g2.setColor(PlanDrawing.INK);
                g2.setStroke(new BasicStroke(1f));
                g2.draw(terrace);
                rails.forEach(aRail -> PlacedNode.drawRail(g2, aRail.p(), aRail.q()));
            }
        }
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    /**
     * Draws the posts of the roofs and storeys coming out of the walls, and dashed what they carry
     */
    private void drawPosts(Graphics2D g2)
    {
        List<RoofPosts.Post> posts = RoofPosts.find(getBuilding());
        if (posts.isEmpty())
        {
            return;
        }
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Area carried = new Area();
        for (RoofPosts.Post aPost : posts)
        {
            if (aPost.roof() != null)
            {
                carried.add(PlanGeometry.toArea(aPost.roof().getOutlineOnGraph()));
            }
        }
        carried.subtract(getFootprint());
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 8, 4 }, 0));
        g2.draw(carried);
        g2.setStroke(new BasicStroke(1.2f));
        for (RoofPosts.Post aPost : posts)
        {
            g2.setColor(PlanDrawing.CONCRETE);
            g2.fill(aPost.shape());
            g2.setColor(PlanDrawing.INK);
            g2.draw(aPost.shape());
        }
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    /**
     * @return where the roof is too low to live under it: the part of the rooms that counts in no surface
     */
    Area getLowZone()
    {
        return new Area(PlanCache.get(this, "lowzone", this::findLowZone));
    }

    private Area findLowZone()
    {
        if (getBuilding() == null || getBuilding().getRoofs().getRoofNodes().isEmpty())
        {
            return new Area();
        }
        RoofModel model = getBuilding().getRoofs().getRoofModel();
        Area low = new Area(model.getLowZone(this, RoofModel.LIVING_HEIGHT));
        for (RoomNode aRoom : getShiftedRooms())
        {
            Area enclosure = aRoom.getEnclosure();
            if (enclosure != null)
            {
                // Measured from its own floor
                Area itsLow = new Area(model.getLowZone(this, RoofModel.LIVING_HEIGHT + aRoom.getFloorOffset()));
                itsLow.intersect(enclosure);
                low.subtract(enclosure);
                low.add(itsLow);
            }
        }
        return low;
    }

    /**
     * The surfaces of a room, in cm²
     *
     * @param habitable where one can stand: without what is lower than 1.80 m, nor the steps and what is that low under them, the posts
     *            and the fixed cupboards
     * @param total all its floor
     */
    record RoomSurfaces(double habitable, double total)
    {
        /**
         * @return true if they are written differently
         */
        boolean isVaried()
        {
            return !PlanDrawing.formatArea(this.habitable).equals(PlanDrawing.formatArea(this.total));
        }
    }

    /**
     * @param room what the walls enclose
     * @param label the name laid in it, null if there is none
     * @return its surfaces, without the holes of its floor
     */
    RoomSurfaces measureRoom(Area room, RoomNode label)
    {
        Area floor = new Area(room);
        floor.subtract(getStairwell());
        int ceiling = label == null ? getCeilingHeight() : label.getCeilingHeight();
        Area living = new Area(floor);
        if (ceiling < RoofModel.LIVING_HEIGHT)
        {
            living.reset();
        }
        for (StairsNode aStaircase : getStairs())
        {
            if (!aStaircase.isOutside() && aStaircase.isStartingIn(room))
            {
                floor.subtract(aStaircase.getLowPart()); // its flight, not a floor under it
            }
        }
        getPosts().forEach(aPost -> floor.subtract(aPost.getArea()));
        living.subtract(getLowZone());
        PlacedNode.findAll(this, ClosetNode.class).forEach(aCloset -> living.subtract(aCloset.getArea()));
        getPosts().forEach(aPost -> living.subtract(aPost.getArea()));
        getStairs().stream().filter(aStaircase -> !aStaircase.isOutside()).forEach(aStaircase -> living.subtract(aStaircase.getLowPart()));
        return new RoomSurfaces(PlanDrawing.getSurface(living), PlanDrawing.getSurface(floor));
    }

    /**
     * Draws, in dashes, the line under which the roof is lower than 1.80 m in the rooms, and what opens the roof above this level
     */
    private void drawRoofAbove(Graphics2D g2)
    {
        if (getBuilding().getRoofs().getRoofNodes().isEmpty())
        {
            return;
        }
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        RoofModel model = getBuilding().getRoofs().getRoofModel();
        Area inside = getFootprint();
        inside.subtract(getWallLayout().getSolidUnion());
        Area low = new Area(getLowZone());
        g2.setColor(LOW);
        g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 10, 4, 2, 4 }, 0));
        Line2D longest = null;
        for (List<Point2D> aLoop : PlanGeometry.getLoops(low))
        {
            for (int i = 0; i < aLoop.size(); i++)
            {
                Point2D p = aLoop.get(i);
                Point2D q = aLoop.get((i + 1) % aLoop.size());
                // Only the line of the 1.80 m, not the edge of the roof outside the walls
                for (double[] anInterval : PlanGeometry.getInsideIntervals(p, q, inside))
                {
                    Line2D line = new Line2D.Double(p.getX() + (q.getX() - p.getX()) * anInterval[0],
                            p.getY() + (q.getY() - p.getY()) * anInterval[0], p.getX() + (q.getX() - p.getX()) * anInterval[1],
                            p.getY() + (q.getY() - p.getY()) * anInterval[1]);
                    g2.draw(line);
                    longest = longest == null || line.getP1().distance(line.getP2()) > longest.getP1().distance(longest.getP2()) + 1
                            ? line
                            : longest;
                }
            }
        }
        if (longest != null && longest.getP1().distance(longest.getP2()) > 60)
        {
            double angle = PlanDrawing.getReadableAngle(Math.atan2(longest.getY2() - longest.getY1(), longest.getX2() - longest.getX1()));
            double along = 0.25;
            Point2D place = new Point2D.Double(longest.getX1() + (longest.getX2() - longest.getX1()) * along + Math.sin(angle) * 8,
                    longest.getY1() + (longest.getY2() - longest.getY1()) * along - Math.cos(angle) * 8);
            PlanDrawing.drawText(g2, "h = 1,80", 11, false, place, angle, LOW);
        }
        for (RoofElementNode anElement : getBuilding().getRoofs().getElements())
        {
            RoofModel.Host host = anElement.findHost();
            if (host != null && model.getLevel(host.body().getRoof()) == this)
            {
                anElement.drawAbove(g2);
            }
        }
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    /**
     * Draws its walls, open where its openings are, its terraces and its stairs, in shadow
     *
     * @param isWithStairs false when they are seen through the hole they open in the floor above
     */
    void drawSilhouette(Graphics2D g2, boolean isWithStairs)
    {
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        Composite oldComposite = g2.getComposite();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Area walls = new Area(getWallLayout().getSolidUnion());
        walls.subtract(getWallLayout().getOpeningCuts());
        g2.setColor(SILHOUETTE);
        g2.fill(walls);
        g2.setColor(SILHOUETTE_OUTLINE);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(walls);
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
        getPlatforms().forEach(aPlatform -> aPlatform.draw(g2));
        getStairs().stream().filter(aStaircase -> isWithStairs || aStaircase.isOutside()).forEach(aStaircase -> aStaircase.draw(g2));
        g2.setComposite(oldComposite);
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    private String name;

    private Integer ceilingHeight;

    private Integer floorThickness;

    private Integer crawlSpace;

    private Integer technicalSpace;

    private Boolean attic;

    public static final int DEFAULT_CEILING_HEIGHT = 250;

    /** What lies lower than this above the floor isn't above the head */
    private static final double HEAD = 100;

    private static final double AROUND = 1e5;

    /** Low, so lighter than a partition cut by the plan */
    private static final Color RAIL_WALL = new Color(0xD5D5D5);

    public static final int DEFAULT_FLOOR_THICKNESS = 20;

    public static final int DEFAULT_CRAWL_SPACE = 60;

    /** How far from the middle of a wall its rooms are looked for, in cm */
    private static final int ROOM_REACH = 80;

    /** The line of the 1.80 m under the roof */
    private static final Color LOW = new Color(0x9A5B2E);

    private static final Color SILHOUETTE = new Color(0xDDDBE8);

    private static final Color SILHOUETTE_OUTLINE = new Color(0xB4B0C8);
}
