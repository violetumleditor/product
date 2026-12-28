package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Area;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.horstmann.violet.product.diagram.abstracts.node.INode;

/**
 * The figures asked by a French building permit, measured on the plans of a building as they are now: its floor surface ("surface
 * de plancher"), the ground it covers ("emprise au sol"), its heights above the natural ground. Surfaces in cm², heights in cm.
 */
public final class BuildingSurfaces
{
    /**
     * A room of a level
     *
     * @param area where it lies on the plan
     * @param label the name laid in it, null if there is none
     * @param surfaces as written on the plan
     */
    record Room(Area area, RoomNode label, PlanLevel.RoomSurfaces surfaces)
    {
        /**
         * @return true for a garage, which doesn't count in the floor surface
         */
        boolean isGarage()
        {
            return this.label != null && this.label.getGarage();
        }
    }

    public BuildingSurfaces(IBuilding building)
    {
        List<PlanLevel> levels = building.getLevels();
        Area covered = new Area();
        double top = Double.NaN;
        for (int i = 0; i < levels.size(); i++)
        {
            PlanLevel level = levels.get(i);
            Area footprint = level.getFootprint();
            List<Room> itsRooms = findRooms(level);
            this.rooms.put(level, itsRooms);
            this.floorSurfaces.put(level, footprint.isEmpty() ? 0 : measureFloor(building, i, footprint, itsRooms));
            if (building.getLevelNumber(level) >= 0 && !footprint.isEmpty())
            {
                covered.add(footprint);
                top = level.getElevation() + level.getStructureHeight();
            }
        }
        double ground = building.getSection().getDrawing().getGround();
        for (PlanLevel aLevel : levels)
        {
            addWhatStandsOut(covered, aLevel, ground);
        }
        for (RoofNode aRoof : building.getRoofs().getRoofNodes())
        {
            // An awning or a porch under the roof of the house, held by its walls: only what goes beyond them doesn't count
            covered.add(new Area(PlanGeometry.toPath(aRoof.getOutlineOnGraph())));
        }
        this.groundSurface = PlanDrawing.getSurface(covered);
        RoofModel.Heights roof = building.getRoofs().getRoofModel().getMainHeights();
        this.isRoofed = roof != null;
        this.topHeight = (roof == null ? top : roof.ridge()) - ground;
        this.eavesHeight = roof == null || roof.isFlat() || roof.ridge() - roof.eaves() <= MIN_SLOPE_HEIGHT ? Double.NaN : roof.eaves() - ground;
    }

    /**
     * @return what the figures depend on: they are the same while it is
     */
    static List<Object> createKey(IBuilding building)
    {
        List<Object> key = new ArrayList<Object>();
        key.add(building.getRoofs().getRoofModel());
        key.add(building.getSection().getDrawing().getGround());
        for (PlanLevel aLevel : building.getLevels())
        {
            key.add(aLevel);
            key.add(aLevel.getWallLayout());
            key.add(aLevel.getElevation());
            key.add(aLevel.getSettings());
            for (INode aNode : aLevel.getAllNodes())
            {
                if (aNode instanceof RoomNode)
                {
                    RoomNode room = (RoomNode) aNode;
                    key.add(room.getSeed());
                    key.add(room.getPlainName());
                    key.add(room.getGarage());
                    key.add(room.getFloorOffset());
                    key.add(room.getCeilingHeight());
                }
            }
            key.add(aLevel.getPlacedKey());
        }
        return key;
    }

    /**
     * The terraces and outside steps rising notably above the ground, and the balconies, cover it too
     */
    private void addWhatStandsOut(Area covered, PlanLevel level, double ground)
    {
        for (PlatformNode aPlatform : level.getPlatforms())
        {
            if (aPlatform.getTopAltitude() - ground > LOW_TERRACE)
            {
                covered.add(aPlatform.getArea());
            }
        }
        for (CanopyNode aCanopy : level.getCanopies())
        {
            // Carried by posts only: an overhang doesn't count
            if (aCanopy.getKind() == CanopyKind.ROOF && aCanopy.getPosts())
            {
                covered.add(aCanopy.getArea());
            }
        }
        for (StairsNode aStaircase : level.getStairs())
        {
            if (aStaircase.isOutside() && aStaircase.getTopAltitude() - ground > LOW_STEPS)
            {
                covered.add(aStaircase.getArea());
            }
        }
    }

    private List<Room> findRooms(PlanLevel level)
    {
        List<Room> found = new ArrayList<Room>();
        for (Area anArea : level.getWallLayout().getRooms())
        {
            RoomNode label = level.findRoomNode(anArea);
            found.add(new Room(anArea, label, level.measureRoom(anArea, label)));
        }
        return found;
    }

    /**
     * The surface inside the facades, partitions included, without the garages, what is 1.80 m high or less, nor the holes the stairs
     * go through
     */
    private double measureFloor(IBuilding building, int index, Area footprint, List<Room> itsRooms)
    {
        PlanLevel level = building.getLevels().get(index);
        Area floor = new Area(footprint);
        for (INode aNode : level.getAllNodes())
        {
            if (aNode instanceof WallNode && isFacade((WallNode) aNode, footprint))
            {
                floor.subtract(new Area(level.getWallLayout().getOutline((WallNode) aNode)));
            }
        }
        floor.subtract(level.getLowZone());
        for (Room aRoom : itsRooms)
        {
            int ceiling = aRoom.label() == null ? level.getCeilingHeight() : aRoom.label().getCeilingHeight();
            if (aRoom.isGarage() || ceiling <= RoofModel.LIVING_HEIGHT)
            {
                floor.subtract(aRoom.area());
            }
        }
        floor.subtract(level.getStairwell());
        return PlanDrawing.getSurface(floor);
    }

    /**
     * @return true for an exterior wall, and for any other one standing between the inside and the outside
     */
    private boolean isFacade(WallNode wall, Area footprint)
    {
        if (wall.getKind() == WallKind.EXTERIOR)
        {
            return true;
        }
        Point2D a = wall.getEnd(true);
        Point2D b = wall.getEnd(false);
        double length = a.distance(b);
        if (length < 1)
        {
            return false;
        }
        double reach = wall.getThickness() + 5;
        double nx = -(b.getY() - a.getY()) / length * reach;
        double ny = (b.getX() - a.getX()) / length * reach;
        int outside = 0;
        for (int i = 1; i < SAMPLES; i++)
        {
            double x = a.getX() + (b.getX() - a.getX()) * i / SAMPLES;
            double y = a.getY() + (b.getY() - a.getY()) * i / SAMPLES;
            outside += footprint.contains(x + nx, y + ny) && footprint.contains(x - nx, y - ny) ? 0 : 1;
        }
        return outside > SAMPLES / 2;
    }

    /**
     * @return the rooms the walls of a level enclose, largest first
     */
    List<Room> getRooms(PlanLevel level)
    {
        return this.rooms.getOrDefault(level, List.of());
    }

    /**
     * @return the floor surface of a level
     */
    public double getFloorSurface(PlanLevel level)
    {
        return this.floorSurfaces.getOrDefault(level, 0.0);
    }

    /**
     * @return the floor surface of the whole building
     */
    public double getFloorSurface()
    {
        return this.floorSurfaces.values().stream().mapToDouble(Double::doubleValue).sum();
    }

    /**
     * @return the ground the building covers, its walls included: all its levels but the basements, seen from above, with its balconies
     *         and what rises more than 60 cm above the ground (terraces, steps)
     */
    public double getGroundSurface()
    {
        return this.groundSurface;
    }

    /**
     * @return from the natural ground to the lowest edge of the main roof; not a number without slope
     */
    public double getEavesHeight()
    {
        return this.eavesHeight;
    }

    /**
     * @return from the natural ground to the ridge, or to the top of the walls without roof; not a number while there is no wall
     */
    public double getTopHeight()
    {
        return this.topHeight;
    }

    /**
     * @return false while there is no roof
     */
    boolean isRoofed()
    {
        return this.isRoofed;
    }

    private final Map<PlanLevel, List<Room>> rooms = new LinkedHashMap<PlanLevel, List<Room>>();

    private final Map<PlanLevel, Double> floorSurfaces = new LinkedHashMap<PlanLevel, Double>();

    private final double groundSurface;

    private final double eavesHeight;

    private final double topHeight;

    private final boolean isRoofed;

    /** From this floor surface on, an individual can't do without an architect in France (code de l'urbanisme, R431-2) */
    public static final double ARCHITECT_SURFACE = 150 * 10000.0;

    /** Up to this height above the ground, a terrace doesn't rise notably: it covers no ground */
    static final double LOW_TERRACE = 60;

    /** The few steps up to a door don't either */
    private static final double LOW_STEPS = 100;

    private static final int SAMPLES = 8;

    /** Between the eaves and the ridge, below which only one height is told, as on the section */
    private static final double MIN_SLOPE_HEIGHT = 20;
}
