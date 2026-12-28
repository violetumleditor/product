package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

import com.horstmann.violet.framework.propertyeditor.IDynamicPropertyBean;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.IContainingNode;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.node.RectangularNode;

/**
 * The section of the building, drawn from the plans of its levels: the walls it cuts with their layers and the openings in them
 * (window on its sill), the floors, the crawl space and the foundations below the lowest level, the natural ground, the altitudes
 * of the levels (and NGF), the ceiling heights, the names of the rooms. The roofs are cut too, with their dormers, roof windows and
 * chimneys: the walls stop under them, the gables rise up to them. Around it are the volumes seen beyond, pale; only the openings of
 * the walls cut are shown. On the sheet of a facade ({@link PlanFacade}), where nothing is cut, it is the outside of the building with
 * all its openings ({@link SectionElevation}). Both have the dimensions asked for a building permit. Nothing in it is drawn by hand:
 * moving a wall, a window or a roof on a plan changes it.
 */
public class SectionNode extends RectangularNode implements IDynamicPropertyBean, IContainingNode
{
    /**
     * Everything is computed from the finished floor of the ground floor, but told from the natural ground, the level 0 of the
     * drawings ({@link #formatAltitude})
     *
     * @return the altitude of the natural ground, in cm from the finished floor of the ground floor
     */
    public Integer getGround()
    {
        if (getMainDrawing() != this)
        {
            return getMainDrawing().getGround();
        }
        return this.ground == null ? getAutomaticGround() : this.ground;
    }

    /**
     * @return the ground while its altitude isn't typed: it follows the crawl space of the ground floor and its slab, partly buried
     *         (three blocks and a slab of 20 cm: the ground floor lies at +70). With a basement, those the ground floor had stay
     */
    private int getAutomaticGround()
    {
        IBuilding building = getGraph() instanceof PlanSection ? ((PlanSection) getGraph()).getBuilding() : null;
        for (PlanLevel aLevel : building == null ? List.<PlanLevel> of() : building.getLevels())
        {
            if (building.getLevelNumber(aLevel) == 0)
            {
                return BURIED_HEIGHT - aLevel.getCrawlSpace() - aLevel.getFloorThickness();
            }
        }
        return BURIED_HEIGHT - PlanLevel.DEFAULT_CRAWL_SPACE - PlanLevel.DEFAULT_FLOOR_THICKNESS;
    }

    public void setGround(Integer newValue)
    {
        this.ground = newValue == null || newValue == getAutomaticGround() ? null : newValue;
    }

    /**
     * @return how high the finished floor of the ground floor lies above the natural ground, in cm: what its dialog asks
     */
    public Integer getFloorAboveGround()
    {
        return -getGround();
    }

    public void setFloorAboveGround(Integer newValue)
    {
        setGround(newValue == null ? null : Integer.valueOf(-newValue));
    }

    /**
     * @return the NGF altitude of the natural ground (±0,00), in meters, null if not given
     */
    public Double getNgf()
    {
        return getMainDrawing() != this ? getMainDrawing().getNgf() : this.ngf;
    }

    /**
     * @param elevation in cm from the finished floor of the ground floor
     * @return its altitude from the natural ground, the level 0
     */
    private String formatAltitude(double elevation)
    {
        return PlanDrawing.formatAltitude(elevation - getGround());
    }

    /**
     * @param elevation in cm from the finished floor of the ground floor
     * @return its NGF altitude, null when the one of the natural ground isn't given
     */
    private String formatNgf(double elevation)
    {
        return getNgf() == null ? null : "NGF " + PlanDrawing.formatMeters(getNgf() + (elevation - getGround()) / 100.0);
    }

    private boolean isFacade()
    {
        return getGraph() instanceof PlanFacade;
    }

    /**
     * @return the drawing of the section shown in the panel, where the altitudes of the building are given for the others
     */
    private SectionNode getMainDrawing()
    {
        IBuilding building = getGraph() instanceof PlanSection ? ((PlanSection) getGraph()).getBuilding() : null;
        return building == null || building.getSection() == getGraph() ? this : building.getSection().getDrawing();
    }

    public void setNgf(Double newValue)
    {
        this.ngf = newValue;
    }

    /**
     * What the section shows, computed from the plans
     */
    static final class Model
    {
        /** Length of the cut, cm */
        double length;

        /** Where the plot ends at the left and at the right, not a number when it isn't near */
        double[] limits = { Double.NaN, Double.NaN };

        /** The masonry of the fences cut, then what stands upon it: distance along the section, altitude */
        final List<Rectangle2D> fenceWalls = new ArrayList<Rectangle2D>();

        final List<Rectangle2D> fencePanels = new ArrayList<Rectangle2D>();

        /** The ways to the garages seen on a facade, in the same coordinates */
        final List<Area> ramps = new ArrayList<Area>();

        /** From where to where the drawing goes: the building, and the plot around it */
        double left;

        double right;

        double topAltitude;

        double bottomAltitude;

        List<Piece> pieces = new ArrayList<Piece>();

        final List<double[]> levelMarks = new ArrayList<double[]>();

        final List<String> levelNames = new ArrayList<String>();

        final List<Object[]> roomNames = new ArrayList<Object[]>();

        /** Lines and texts of the roofs: {t, altitude} of the points where they are 1.80 m above a floor, with this floor */
        final List<double[]> lowMarks = new ArrayList<double[]>();

        /** The part of the main slopes cut the longest: {t1, altitude1, t2, altitude2} of its top, and its covering */
        final List<Object[]> coverings = new ArrayList<Object[]>();

        /** Altitudes of the highest point of the highest roof, and of its lowest edge; not a number without roof */
        double ridge = Double.NaN;

        double eaves = Double.NaN;

        boolean isFlat;

        /** What the building covers: {left t, right t} of each part of it */
        List<double[]> footprint = new ArrayList<double[]>();

        /** The same for each level */
        final Map<PlanSheet, List<double[]>> levelRanges = new LinkedHashMap<PlanSheet, List<double[]>>();

        /** What lies inside the walls cut and under the roofs */
        final Area inside = new Area();

        /** What is cut, with the rooms in it: it hides the outside of the building */
        final Area cut = new Area();

        SectionElevation elevation;

        /** What the line cuts, and the elements of the plans it is made of */
        final List<SectionTarget> cuts = new ArrayList<SectionTarget>();

        /** The elements of the plot seen around the building */
        final List<SectionTarget> around = new ArrayList<SectionTarget>();

        /** All that may be chosen on the section, found at the first need */
        List<SectionTarget> targets;

        /** What is made from each plan, laid flat */
        final Map<PlanSheet, Area> storeys = new LinkedHashMap<PlanSheet, Area>();

        /** The building, without what is written around it */
        Rectangle2D extent;

        /** The outside walls, from the left to the right */
        double[] width;

        double groundAltitude;

        /** {distance along the section, altitude} where the slope of the ground changes, null while it is flat */
        List<double[]> groundLine;

        double getGroundAt(double along)
        {
            if (this.groundLine == null)
            {
                return this.groundAltitude;
            }
            double[] before = this.groundLine.get(0);
            for (double[] aPoint : this.groundLine)
            {
                if (aPoint[0] >= along)
                {
                    return aPoint[0] - before[0] < 1e-6 ? aPoint[1]
                            : before[1] + (aPoint[1] - before[1]) * (along - before[0]) / (aPoint[0] - before[0]);
                }
                before = aPoint;
            }
            return before[1];
        }

        /** Where the ground is dug out inside the building: {from, to, bottom}, the crawl spaces, else the floors of the lowest level */
        final List<double[]> digs = new ArrayList<double[]>();

        /** The rooms cut, whose heights are written in them */
        final List<Zone> zones = new ArrayList<Zone>();

        /** What lies between the ceilings and the roofs */
        final Area attics = new Area();

        /** The outlines of what may stop a height: floors, ceilings and roofs */
        final List<List<Point2D>> covers = new ArrayList<List<Point2D>>();

        /** The steps of the stairs inside, seen beyond the cut, the farthest first */
        final List<Path2D> steps = new ArrayList<Path2D>();

        /** The guard rails around the holes of the floors, inside */
        final List<Rectangle2D> innerRails = new ArrayList<Rectangle2D>();

        /** What is left open in the floors: {from, to, rank of the level} */
        final List<double[]> voids = new ArrayList<double[]>();

        /** The openings cut in the outside walls: {from, to, bottom, top, rank of the level} */
        final List<double[]> openings = new ArrayList<double[]>();

        /** The heights of all the roofs, the highest first */
        List<RoofModel.Heights> roofs = List.of();

        /** The spaces between a ceiling and the floor above: {from, to, altitude of the middle} */
        final List<double[]> technicalSpaces = new ArrayList<double[]>();
    }

    /**
     * A part of a level along the cut with the same floor and ceiling: a room, or what separates two of them
     */
    private static final class Zone
    {
        Zone(double t1, double t2, double floor, double ceiling, double slabBottom, double crawl, boolean isRoom)
        {
            this.t1 = t1;
            this.t2 = t2;
            this.floor = floor;
            this.ceiling = ceiling;
            this.slabBottom = slabBottom;
            this.crawl = crawl;
            this.isRoom = isRoom;
        }

        final double t1;

        final double t2;

        int level;

        /** Altitudes */
        final double floor;

        final double ceiling;

        final double slabBottom;

        /** Height of the crawl space below it, 0 for none */
        final double crawl;

        final boolean isRoom;

        /** The label of the room, null if none */
        RoomNode label;

        /** True between two rooms separated by a partition only: the ceiling hung above them goes on over it */
        boolean isPartition;

        /** Altitude of the floor above if a technical space separates it from its ceiling, else the one of the ceiling */
        double structure;
    }

    /**
     * A part of the section, t along the cut and altitude upwards, and what it is
     */
    private static final class Piece
    {
        Piece(double t1, double t2, double bottom, double top, int kind)
        {
            this(new Area(new Rectangle2D.Double(Math.min(t1, t2), Math.min(bottom, top), Math.abs(t2 - t1), Math.abs(top - bottom))), kind);
        }

        Piece(Area shape, int kind)
        {
            this.shape = shape;
            this.kind = kind;
        }

        final Area shape;

        final int kind;
    }

    private static final int BLOCK = 0;

    private static final int INSULATION = 1;

    private static final int PARTITION = 2;

    private static final int SLAB = 3;

    private static final int FOOTING = 4;

    private static final int JOINERY = 5;

    private static final int ROOF = 6;

    private static final int CEILING = 7;

    private static final int CHIMNEY = 8;

    private static final int SKYLIGHT = 9;

    private static final double PANEL_THICKNESS = 8;

    private static final int FLAT_ROOF = 10;

    private static final int BOARD = 11;

    private static final int STAIRS = 12;

    /** What the stairs open in a floor: not drawn, the heights of the rooms stop there as beside it */
    private static final int HOLE = 13;

    /** Of a rolling shutter, in the masonry above its window */
    private static final int ROLLER_BOX = 14;

    /** Of a window or a door, where it lies in the thickness of its wall */
    private static final int FRAME = 15;

    /**
     * @return the main line it is drawn from: the one of its sheet; null while no wall is drawn
     */
    public SectionLine findSectionLine()
    {
        return getGraph() instanceof PlanSection ? ((PlanSection) getGraph()).getLine() : null;
    }

    Model getModel()
    {
        return PlanCache.get(this, "section", this::findModel);
    }

    private Model findModel()
    {
        SectionLine sectionLine = findSectionLine();
        if (sectionLine == null || sectionLine.getDistance() < 1)
        {
            return null;
        }
        PlanSection section = (PlanSection) getGraph();
        IBuilding building = section.getBuilding();
        VolumeModel volume = building.getVolume().getModel();
        String key = getModelKey(building, section.getCuts(), volume);
        if (key.equals(this.modelKey) && this.model != null)
        {
            return this.model;
        }
        Model newModel = null;
        for (SectionCuts.Cut aCut : isFacade() ? List.<SectionCuts.Cut> of() : section.getCuts())
        {
            Model part = computeModel(building, aCut.line());
            newModel = newModel == null ? part : newModel;
            if (section.getCuts().size() > 1)
            {
                keepRanges(part, aCut);
                if (part != newModel)
                {
                    addPart(newModel, part);
                }
            }
        }
        if (isFacade())
        {
            newModel = new Model();
            newModel.length = sectionLine.getDistance();
            newModel.groundAltitude = getGround();
            newModel.topAltitude = newModel.groundAltitude;
            newModel.bottomAltitude = newModel.groundAltitude - EARTH_DEPTH;
        }
        else
        {
            addStepsBeyond(newModel, building, sectionLine);
        }
        completeModel(newModel, building, new SectionElevation(volume, sectionLine));
        findLimits(newModel, building.getSite(), sectionLine);
        if (building.getSite() != null)
        {
            findGroundLine(newModel, building.getSite(), sectionLine);
            findFences(newModel, building.getSite(), sectionLine);
            findRamps(newModel, building.getSite(), sectionLine);
        }
        this.model = newModel;
        this.modelKey = key;
        return this.model;
    }

    /**
     * Keeps the parts of the section given by one of the lines
     */
    private void keepRanges(Model m, SectionCuts.Cut cut)
    {
        Area kept = new Area();
        for (double[] aRange : cut.ranges())
        {
            kept.add(new Area(new Rectangle2D.Double(aRange[0], -FAR, aRange[1] - aRange[0], 2 * FAR)));
        }
        m.pieces.forEach(aPiece -> aPiece.shape.intersect(kept));
        m.cuts.forEach(aCut -> aCut.shape().intersect(kept));
        m.pieces.removeIf(aPiece -> aPiece.shape.isEmpty());
        m.inside.intersect(kept);
        m.attics.intersect(kept);
        m.roomNames.removeIf(aName -> !cut.contains((Double) aName[1]));
        m.lowMarks.removeIf(aMark -> !cut.contains(aMark[0]));
        m.technicalSpaces.removeIf(aSpace -> !cut.contains((aSpace[0] + aSpace[1]) / 2));
        m.openings.removeIf(anOpening -> !cut.contains((anOpening[0] + anOpening[1]) / 2));
        m.coverings.removeIf(aCovering -> !cut.contains((((Point2D) aCovering[0]).getX() + ((Point2D) aCovering[1]).getX()) / 2));
        m.innerRails.removeIf(aRail -> !cut.contains(aRail.getCenterX()));
        m.voids.removeIf(aVoid -> !cut.contains((aVoid[0] + aVoid[1]) / 2));
        m.zones.removeIf(aZone -> !cut.contains((aZone.t1 + aZone.t2) / 2));
        m.footprint = SectionCuts.intersect(m.footprint, cut.ranges());
        m.levelRanges.replaceAll((aLevel, ranges) -> SectionCuts.intersect(ranges, cut.ranges()));
        List<double[]> digs = new ArrayList<double[]>();
        for (double[] aDig : m.digs)
        {
            for (double[] aPart : SectionCuts.intersect(List.of(aDig), cut.ranges()))
            {
                digs.add(new double[] { aPart[0], aPart[1], aDig[2] });
            }
        }
        m.digs.clear();
        m.digs.addAll(digs);
    }

    /**
     * Adds the parts of the section given by another line
     */
    private void addPart(Model m, Model part)
    {
        m.pieces.addAll(part.pieces);
        m.cuts.addAll(part.cuts);
        m.inside.add(part.inside);
        m.attics.add(part.attics);
        m.roomNames.addAll(part.roomNames);
        m.lowMarks.addAll(part.lowMarks);
        m.technicalSpaces.addAll(part.technicalSpaces);
        m.openings.addAll(part.openings);
        m.coverings.addAll(part.coverings);
        m.zones.addAll(part.zones);
        m.innerRails.addAll(part.innerRails);
        m.voids.addAll(part.voids);
        m.digs.addAll(part.digs);
        for (double[] aRange : part.footprint)
        {
            m.footprint = SectionCuts.add(m.footprint, aRange);
        }
        part.levelRanges.forEach((aLevel, ranges) -> {
            for (double[] aRange : ranges)
            {
                m.levelRanges.merge(aLevel, List.of(aRange), (known, added) -> SectionCuts.add(known, added.get(0)));
            }
        });
        for (int i = 0; i < m.levelMarks.size(); i++)
        {
            m.levelMarks.get(i)[5] = Math.max(m.levelMarks.get(i)[5], part.levelMarks.get(i)[5]);
        }
        m.topAltitude = Math.max(m.topAltitude, part.topAltitude);
        m.bottomAltitude = Math.min(m.bottomAltitude, part.bottomAltitude);
    }

    /**
     * Lays the outside of the building upon what is cut, and finds what is told about the whole
     */
    private void completeModel(Model m, IBuilding building, SectionElevation elevation)
    {
        m.elevation = elevation;
        for (Piece aPiece : m.pieces)
        {
            if (aPiece.kind == SLAB || aPiece.kind == CEILING || aPiece.kind == BOARD || aPiece.kind == ROOF || aPiece.kind == FLAT_ROOF
                    || aPiece.kind == SKYLIGHT || aPiece.kind == HOLE)
            {
                m.covers.addAll(PlanGeometry.getLoops(aPiece.shape));
            }
        }
        PlanRoofs roofs = building.getRoofs();
        m.roofs = roofs.getRoofModel().getAllHeights();
        RoofModel.Heights heights = m.roofs.isEmpty() ? null : m.roofs.get(0);
        if (heights != null)
        {
            m.ridge = heights.ridge();
            m.eaves = heights.eaves();
            m.isFlat = heights.isFlat();
        }
        m.cut.add(m.inside);
        m.pieces.forEach(aPiece -> m.cut.add(aPiece.shape));
        Area all = elevation.getOutline();
        Area drawn = new Area(all);
        drawn.add(m.inside);
        Area roofShape = new Area();
        Rectangle2D extent = all.isEmpty() ? null : all.getBounds2D();
        for (Piece aPiece : m.pieces)
        {
            Rectangle2D bounds = aPiece.shape.getBounds2D();
            extent = extent == null ? bounds : bounds.isEmpty() ? extent : extent.createUnion(bounds);
            if (aPiece.kind == ROOF || aPiece.kind == FLAT_ROOF)
            {
                roofShape.add(aPiece.shape);
            }
        }
        m.storeys.put(roofs, roofShape);
        double left = FAR;
        double right = -FAR;
        for (PlanLevel aLevel : building.getLevels())
        {
            List<double[]> ranges = m.levelRanges.getOrDefault(aLevel, List.of());
            Area facade = elevation.getShape(aLevel);
            if (!facade.isEmpty())
            {
                Rectangle2D r = facade.getBounds2D();
                ranges = SectionCuts.add(ranges, new double[] { r.getMinX(), r.getMaxX() });
            }
            Area storey = new Area();
            for (double[] aRange : ranges)
            {
                left = Math.min(left, aRange[0]);
                right = Math.max(right, aRange[1]);
                storey.add(new Area(new Rectangle2D.Double(aRange[0], aLevel.getElevation(), aRange[1] - aRange[0], aLevel.getStructureHeight())));
            }
            storey.intersect(drawn);
            m.storeys.put(aLevel, storey);
        }
        m.extent = extent == null ? new Rectangle2D.Double(0, m.groundAltitude, m.length, 1) : extent;
        m.width = left < right ? new double[] { left, right } : new double[] { m.extent.getMinX(), m.extent.getMaxX() };
        m.topAltitude = Math.max(m.topAltitude, m.extent.getMaxY() + 60);
    }

    /**
     * Finds where the plot ends: along the line of a section, on both sides of a facade
     */
    private void findLimits(Model m, PlanSite site, SectionLine line)
    {
        m.right = m.length;
        PlotNode plot = site == null ? null : site.getPlot();
        if (plot == null)
        {
            return;
        }
        Point2D direction = line.getDirection();
        double from = Double.NaN;
        double to = Double.NaN;
        if (isFacade())
        {
            for (PlanFace aSide : plot.getSides())
            {
                double t = (aSide.p().getX() - line.start().getX()) * direction.getX() + (aSide.p().getY() - line.start().getY()) * direction.getY();
                from = Double.isNaN(from) ? t : Math.min(from, t);
                to = Double.isNaN(to) ? t : Math.max(to, t);
            }
        }
        else
        {
            Point2D p = new Point2D.Double(line.start().getX() - FAR * direction.getX(), line.start().getY() - FAR * direction.getY());
            Point2D q = new Point2D.Double(line.start().getX() + FAR * direction.getX(), line.start().getY() + FAR * direction.getY());
            for (double[] anInterval : PlanGeometry.getInsideIntervals(p, q, plot.getArea()))
            {
                double middle = ((anInterval[0] + anInterval[1]) * 2 * FAR) / 2 - FAR;
                if (Double.isNaN(from) || Math.abs(middle - m.length / 2) < Math.abs((from + to) / 2 - m.length / 2))
                {
                    from = anInterval[0] * 2 * FAR - FAR;
                    to = anInterval[1] * 2 * FAR - FAR;
                }
            }
        }
        if (from < m.width[0] + LIMIT_TOLERANCE && from > m.width[0] - VolumeModel.SITE_AROUND)
        {
            m.limits[0] = Math.round(from);
            m.left = Math.min(0, m.limits[0]);
        }
        if (to > m.width[1] - LIMIT_TOLERANCE && to < m.width[1] + VolumeModel.SITE_AROUND)
        {
            m.limits[1] = Math.round(to);
            m.right = Math.max(m.length, m.limits[1]);
        }
    }

    /**
     * Finds how the ground goes: along the line of a section, before the building on a facade
     */
    private void findGroundLine(Model m, PlanSite site, SectionLine line)
    {
        GroundRelief relief = site.getRelief();
        if (relief == null)
        {
            return;
        }
        double from = m.left - GROUND_BESIDE;
        double to = m.right + GROUND_BESIDE;
        // Nothing is known of the neighbors: beyond a boundary the ground goes on level
        double first = Double.isNaN(m.limits[0]) ? from : m.limits[0];
        double last = Double.isNaN(m.limits[1]) ? to : m.limits[1];
        m.groundLine = new ArrayList<double[]>();
        if (isFacade())
        {
            addGroundOfFacade(m, site, line, relief, first, last);
        }
        else
        {
            Point2D p = getPoint(line, first, 0);
            relief.getProfile(p, getPoint(line, last, 0)).forEach(aPoint -> m.groundLine.add(new double[] { first + aPoint[0], getGround() + aPoint[1] }));
        }
        double lowest = m.groundAltitude;
        for (double[] aPoint : m.groundLine)
        {
            if (aPoint[0] > m.left - MARGIN_X && aPoint[0] < m.right + MARGIN_X)
            {
                lowest = Math.min(lowest, aPoint[1]);
                m.topAltitude = Math.max(m.topAltitude, aPoint[1] + 60);
            }
        }
        m.bottomAltitude = Math.min(m.bottomAltitude, lowest - EARTH_DEPTH);
    }

    private Point2D getPoint(SectionLine line, double along, double ahead)
    {
        Point2D direction = line.getDirection();
        Point2D view = line.getViewDirection();
        return new Point2D.Double(line.start().getX() + along * direction.getX() + ahead * view.getX(),
                line.start().getY() + along * direction.getY() + ahead * view.getY());
    }

    /**
     * On a facade the ground is drawn where it meets the building and its terraces; beside them, as far as their nearest end
     */
    private void addGroundOfFacade(Model m, PlanSite site, SectionLine line, GroundRelief relief, double first, double last)
    {
        Area obstacles = GroundRelief.fill(site.getHouse());
        for (PlanLevel aLevel : site.getBuilding().getLevels())
        {
            aLevel.getPlatforms().stream().filter(aPlatform -> !aPlatform.isBalcony()).forEach(aPlatform -> obstacles.add(aPlatform.getArea()));
        }
        List<double[]> places = new ArrayList<double[]>();
        int count = (int) Math.max(1, Math.ceil((last - first) / GROUND_STEP));
        for (int i = 0; i <= count; i++)
        {
            double along = first + (last - first) * i / count;
            List<double[]> hits = PlanGeometry.getInsideIntervals(getPoint(line, along, -FAR), getPoint(line, along, FAR), obstacles);
            places.add(new double[] { along, hits.isEmpty() ? Double.NaN : hits.get(0)[0] * 2 * FAR - FAR - 1 });
        }
        for (int i = 0; i < places.size(); i++)
        {
            double ahead = places.get(i)[1];
            for (int j = 1; Double.isNaN(ahead) && j < places.size(); j++)
            {
                ahead = i - j >= 0 && !Double.isNaN(places.get(i - j)[1]) ? places.get(i - j)[1]
                        : i + j < places.size() ? places.get(i + j)[1] : ahead;
            }
            double along = places.get(i)[0];
            m.groundLine.add(new double[] { along, getGround() + relief.getHeight(getPoint(line, along, Double.isNaN(ahead) ? 0 : ahead)) });
        }
    }

    /**
     * Finds the fences cut: those the line of a section goes through; on a facade, those going away on both sides of what stands before it
     */
    private void findFences(Model m, PlanSite site, SectionLine line)
    {
        Point2D direction = line.getDirection();
        Point2D view = line.getViewDirection();
        double front = getNearest(site.getHouse(), line);
        for (FenceNode aFence : PlacedNode.findAll(site, FenceNode.class))
        {
            for (FenceNode.Part aPart : aFence.getParts())
            {
                Area area = new Area(new Rectangle2D.Double(aPart.from(), 0, aPart.to() - aPart.from(), FenceNode.THICKNESS))
                        .createTransformedArea(aFence.getToPlan());
                double from = Double.NaN;
                double to = Double.NaN;
                if (isFacade())
                {
                    Point2D p = aFence.toPlan(0, 0);
                    Point2D q = aFence.toPlan(1, 0);
                    boolean isGoingAway = Math.abs((q.getX() - p.getX()) * view.getX() + (q.getY() - p.getY()) * view.getY()) > GOING_AWAY;
                    if (isGoingAway && !aPart.isGate() && getNearest(area, line) < front + BESIDE_FRONT)
                    {
                        from = getAlong(aFence.toPlan(aPart.from(), 0), line, direction);
                        to = getAlong(aFence.toPlan(aPart.from(), FenceNode.THICKNESS), line, direction);
                    }
                }
                else
                {
                    Point2D p = new Point2D.Double(line.start().getX() - FAR * direction.getX(), line.start().getY() - FAR * direction.getY());
                    Point2D q = new Point2D.Double(line.start().getX() + FAR * direction.getX(), line.start().getY() + FAR * direction.getY());
                    for (double[] anInterval : PlanGeometry.getInsideIntervals(p, q, area))
                    {
                        from = anInterval[0] * 2 * FAR - FAR;
                        to = anInterval[1] * 2 * FAR - FAR;
                    }
                }
                double left = Math.min(from, to);
                double right = Math.max(from, to);
                // One the line goes along isn't cut across
                if (Double.isNaN(left) || right - left > 3 * FenceNode.THICKNESS || left < m.left - 1 || right > m.right + 1)
                {
                    continue;
                }
                double masonry = aPart.isGate() ? 0 : aFence.getMasonryHeight();
                double base = m.getGroundAt((left + right) / 2);
                m.around.add(new SectionTarget(aFence, new Area(new Rectangle2D.Double(left, base, right - left, aFence.getHeight())), null));
                if (masonry > 0)
                {
                    m.fenceWalls.add(new Rectangle2D.Double(left, base, right - left, masonry));
                }
                if (masonry < aFence.getHeight())
                {
                    m.fencePanels.add(new Rectangle2D.Double((left + right) / 2 - 2, base + masonry, 4, aFence.getHeight() - masonry));
                }
            }
        }
    }

    private double getAlong(Point2D point, SectionLine line, Point2D direction)
    {
        return (point.getX() - line.start().getX()) * direction.getX() + (point.getY() - line.start().getY()) * direction.getY();
    }

    /**
     * @return how far from the line the nearest point of an area lies, on the way one looks
     */
    private double getNearest(Area area, SectionLine line)
    {
        double nearest = Double.MAX_VALUE;
        for (List<Point2D> aLoop : PlanGeometry.getLoops(area))
        {
            for (Point2D aPoint : aLoop)
            {
                nearest = Math.min(nearest, getAlong(aPoint, line, line.getViewDirection()));
            }
        }
        return nearest;
    }

    /**
     * Finds what shows on a facade of the slopes to the garages: what the building hides is left out
     */
    private void findRamps(Model m, PlanSite site, SectionLine line)
    {
        double front = getNearest(site.getHouse(), line);
        for (DrivewayNode aDriveway : isFacade() ? PlacedNode.findAll(site, DrivewayNode.class) : List.<DrivewayNode> of())
        {
            double altitude = aDriveway.getDoorAltitude();
            if (Math.abs(aDriveway.getRise()) < DrivewayNode.FLAT)
            {
                continue;
            }
            double w = aDriveway.getWidth() / 2.0;
            List<Point2D> points = new ArrayList<Point2D>();
            // Leading to the parking spaces it widens until it is as wide as them
            for (ParkingNode aParking : PlacedNode.findAll(site, ParkingNode.class))
            {
                double half = aParking.getWidth() / 2.0;
                if (!PlanGeometry.getInsideIntervals(aDriveway.toPlan(0, 0), aDriveway.toPlan(0, aDriveway.getLength()), aParking.getArea()).isEmpty())
                {
                    for (Point2D aCorner : List.of(aParking.toPlan(-half, 0), aParking.toPlan(half, 0), aParking.toPlan(-half, aParking.getDepth()),
                            aParking.toPlan(half, aParking.getDepth())))
                    {
                        double along = getAlong(aCorner, line, line.getDirection());
                        points.add(new Point2D.Double(Math.max(m.left, Math.min(m.right, along)), m.groundAltitude + site.getGroundHeight(aCorner)));
                    }
                }
            }
            for (double[] aCorner : new double[][] { { -w, 0, altitude }, { w, 0, altitude },
                    { -w, 0, site.getGroundHeight(aDriveway.toPlan(-w, 0)) }, { w, 0, site.getGroundHeight(aDriveway.toPlan(w, 0)) },
                    { -w, aDriveway.getLength(), aDriveway.getEndHeight() }, { w, aDriveway.getLength(), aDriveway.getEndHeight() } })
            {
                double along = getAlong(aDriveway.toPlan(aCorner[0], aCorner[1]), line, line.getDirection());
                points.add(new Point2D.Double(Math.max(m.left, Math.min(m.right, along)), m.groundAltitude + aCorner[2]));
            }
            // Corners at the same place but for a rounding would spoil the outline
            points.replaceAll(p -> new Point2D.Double(Math.round(p.getX() * 100) / 100.0, Math.round(p.getY() * 100) / 100.0));
            Area ramp = PlanGeometry.toArea(PlanGeometry.getConvexHull(new ArrayList<Point2D>(new LinkedHashSet<Point2D>(points))));
            if (getNearest(aDriveway.getArea(), line) > front - BESIDE_FRONT)
            {
                m.elevation.getParts().forEach(aPart -> ramp.subtract(aPart.shape));
                if (m.groundLine != null)
                {
                    // The ground before it hides it too
                    Path2D.Double earth = new Path2D.Double();
                    earth.moveTo(m.left - FAR, -FAR);
                    earth.lineTo(m.left - FAR, m.groundLine.get(0)[1]);
                    m.groundLine.forEach(p -> earth.lineTo(p[0], p[1]));
                    earth.lineTo(m.right + FAR, m.groundLine.get(m.groundLine.size() - 1)[1]);
                    earth.lineTo(m.right + FAR, -FAR);
                    earth.closePath();
                    ramp.subtract(new Area(earth));
                }
            }
            if (PlanDrawing.getSurface(ramp) > SMALLEST_RAMP)
            {
                m.ramps.add(ramp);
                m.around.add(new SectionTarget(aDriveway, ramp, null));
                m.bottomAltitude = Math.min(m.bottomAltitude, m.groundAltitude + altitude - EARTH_DEPTH / 2.0);
            }
        }
    }

    private void drawFencesAndRamps(Graphics2D g2, Model m)
    {
        AffineTransform toGraph = getToGraph(m);
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 12, 7 }, 0));
        for (Area aRamp : m.ramps)
        {
            g2.draw(aRamp.createTransformedArea(toGraph));
        }
        for (Rectangle2D aWall : m.fenceWalls)
        {
            g2.setColor(PlanDrawing.CONCRETE);
            g2.fill(toGraph.createTransformedShape(aWall));
            g2.setColor(PlanDrawing.INK);
            g2.setStroke(createStroke(1.4));
            g2.draw(toGraph.createTransformedShape(aWall));
        }
        m.fencePanels.forEach(aPanel -> g2.fill(toGraph.createTransformedShape(aPanel)));
    }

    /**
     * Draws where the plot ends, as asked for a building permit
     */
    private void drawLimits(Graphics2D g2, Model m)
    {
        drawFencesAndRamps(g2, m);
        for (int i = 0; i < 2; i++)
        {
            if (Double.isNaN(m.limits[i]))
            {
                continue;
            }
            double x = toX(m, m.limits[i]);
            double base = m.getGroundAt(m.limits[i]);
            double top = toY(m, base + LIMIT_HEIGHT);
            g2.setColor(PlotNode.BOUNDARY);
            g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 14, 5, 3, 5 }, 0));
            g2.draw(new Line2D.Double(x, toY(m, base) + 40, x, top));
            String text = PlanDrawing.getString("plan.section.limit");
            drawText(g2, text, 11, false, new Point2D.Double(x + (i == 0 ? -9 : 9), top + getTextWidth(text, 11, false) / 2),
                    -Math.PI / 2, PlotNode.BOUNDARY);
        }
    }

    private String getModelKey(IBuilding building, List<SectionCuts.Cut> cuts, VolumeModel volume)
    {
        StringBuilder key = new StringBuilder();
        key.append(System.identityHashCode(cuts)).append('|').append(System.identityHashCode(volume)).append('|').append(getGround())
                .append('|').append(System.identityHashCode(building.getRoofs().getRoofModel()));
        for (PlanLevel aLevel : building.getLevels())
        {
            key.append('|').append(System.identityHashCode(aLevel.getWallLayout())).append(aLevel.getName())
                    .append(aLevel.getElevation()).append(',').append(aLevel.getCeilingHeight()).append(',')
                    .append(aLevel.getFloorThickness()).append(',').append(aLevel.getCrawlSpace())
                    .append(',').append(aLevel.getTechnicalSpace()).append(',').append(aLevel.isAttic());
            for (INode aNode : aLevel.getAllNodes())
            {
                if (aNode instanceof RoomNode)
                {
                    key.append('|').append(aNode.getLocationOnGraph()).append(((RoomNode) aNode).getPlainName())
                            .append(',').append(((RoomNode) aNode).getFloorOffset()).append(',').append(((RoomNode) aNode).getCeilingHeight())
                            .append(',').append(((RoomNode) aNode).getCrawlSpace());
                }
                else if (aNode instanceof WallNode)
                {
                    key.append('|').append(((WallNode) aNode).getHeight()).append(((WallNode) aNode).getCladding());
                }
                else if (aNode instanceof OpeningNode)
                {
                    key.append('|').append(((OpeningNode) aNode).getFaceKey());
                }
            }
        }
        return key.toString();
    }

    private Model computeModel(IBuilding building, SectionLine sectionLine)
    {
        Model m = new Model();
        m.length = sectionLine.getDistance();
        m.groundAltitude = getGround();
        Point2D a = sectionLine.start();
        Point2D b = sectionLine.end();
        List<PlanLevel> levels = building.getLevels();
        double top = m.groundAltitude;
        // The foundations go down below the lowest ground around
        double lowestGround = m.groundAltitude;
        GroundRelief relief = building.getSite() == null ? null : building.getSite().getRelief();
        for (double[] aPoint : relief == null ? List.<double[]> of() : relief.getProfile(a, b))
        {
            lowestGround = Math.min(lowestGround, m.groundAltitude + aPoint[1]);
        }
        double bottom = lowestGround;
        Point2D direction = sectionLine.getDirection();
        // A basement just added, still empty, carries nothing yet
        int lowest = 0;
        while (lowest < levels.size() - 1 && levels.get(lowest).getFootprint().isEmpty())
        {
            lowest++;
        }
        for (int i = lowest; i < levels.size(); i++)
        {
            PlanLevel level = levels.get(i);
            PlanLevel next = i + 1 < levels.size() ? levels.get(i + 1) : null;
            WallLayout layout = level.getWallLayout();
            double elevation = level.getElevation();
            double ceiling = level.getCeilingHeight();
            double structure = elevation + level.getStructureHeight();
            double slab = level.getFloorThickness();
            double crawl = i == lowest ? level.getCrawlSpace() : 0;
            List<Zone> zones = createZones(level, i == lowest, next != null, a, b, m.length);
            double maxWallTop = next == null ? Double.MAX_VALUE : next.getElevation() - next.getFloorThickness();
            double levelLeft = Double.MAX_VALUE;
            double levelRight = -Double.MAX_VALUE;
            double levelWallTop = elevation;
            List<double[]> blockCuts = new ArrayList<double[]>();
            RoofCut roofCut = new RoofCut(building.getRoofs().getRoofModel(), level, a, b);
            List<Piece> levelPieces = new ArrayList<Piece>();
            Area ceilingVoid = level.getCeilingVoid();
            // The rooms under the roof stand on this level: nothing of it goes up to the roof there
            Area atticAbove = new Area();
            for (double[] anInterval : next == null || !next.isAttic() ? List.<double[]> of() : getIntervals(a, b, next.getFootprint()))
            {
                atticAbove.add(new Area(new Rectangle2D.Double(anInterval[0] - 0.01, -FAR, anInterval[1] - anInterval[0] + 0.02, 2 * FAR)));
            }
            for (INode aNode : level.getAllNodes())
            {
                if (!(aNode instanceof WallNode))
                {
                    continue;
                }
                WallNode aWall = (WallNode) aNode;
                double wallTop = elevation + (aWall.getHeight() != null ? aWall.getHeight() : level.getStructureHeight());
                wallTop = Math.min(wallTop, maxWallTop);
                List<double[]> openingCuts = new ArrayList<double[]>();
                List<OpeningNode> cutOpenings = new ArrayList<OpeningNode>();
                Point2D wallStart = aWall.getStartOnGraph();
                Point2D wallEnd = aWall.getEndOnGraph();
                // A wall cut across shows the openings the line meets, else all the others it has
                boolean isAcross = Math.abs((wallEnd.getX() - wallStart.getX()) * direction.getX()
                        + (wallEnd.getY() - wallStart.getY()) * direction.getY()) < MAX_SLANT * wallStart.distance(wallEnd);
                boolean isAnyMet = isAcross && layout.getOpenings(aWall).stream().map(layout::getOpeningCut)
                        .anyMatch(aCut -> aCut != null && !getIntervals(a, b, aCut).isEmpty());
                for (OpeningNode anOpening : layout.getOpenings(aWall))
                {
                    Shape cut = layout.getOpeningCut(anOpening);
                    if (cut == null || isAnyMet && getIntervals(a, b, cut).isEmpty())
                    {
                        continue;
                    }
                    double openingTop = anOpening.getBottomAltitude() + new OpeningFace(anOpening).getTop();
                    List<double[]> intervals = isAcross ? List.of(getExtent(layout.getOutline(aWall), a, direction)) : getIntervals(a, b, cut);
                    for (double[] anInterval : intervals)
                    {
                        openingCuts.add(new double[] { anInterval[0], anInterval[1], anOpening.getBottomAltitude(), openingTop,
                                anOpening.getRollerBoxHeight() });
                        cutOpenings.add(anOpening);
                        double[] place = anOpening.getJoineryPlace();
                        if (place != null)
                        {
                            // The first face of the wall may be met first or last
                            boolean isFirstMet = direction.getY() * (wallEnd.getX() - wallStart.getX())
                                    - direction.getX() * (wallEnd.getY() - wallStart.getY()) > 0;
                            double thickness = anInterval[1] - anInterval[0];
                            double from = anInterval[0] + thickness * (isFirstMet ? place[0] : 1 - place[1]);
                            Area frame = new Area(new Rectangle2D.Double(from, anOpening.getBottomAltitude(),
                                    thickness * (place[1] - place[0]), Math.max(0, openingTop - anOpening.getBottomAltitude())));
                            roofCut.keepUnder(frame, FAR);
                            m.pieces.add(new Piece(frame, FRAME));
                        }
                    }
                }
                boolean isCut = false;
                for (Object[] aLayer : layout.getLayerShapes(aWall))
                {
                    double material = (Double) aLayer[0];
                    int kind = material == WallNode.MATERIAL_INSULATION ? INSULATION
                            : material == WallNode.MATERIAL_PARTITION ? PARTITION : BLOCK;
                    for (double[] anInterval : PlanGeometry.getInsideIntervals(a, b, (Shape) aLayer[1]))
                    {
                        isCut = true;
                        double t1 = anInterval[0] * m.length;
                        double t2 = anInterval[1] * m.length;
                        Zone zone = findZone(zones, (t1 + t2) / 2);
                        double pieceTop = wallTop;
                        if (kind == PARTITION)
                        {
                            // It stands on the floor and stops at the ceiling, below the technical space
                            pieceTop = aWall.getHeight() == null ? zone.ceiling : Math.min(zone.ceiling, zone.floor + aWall.getHeight());
                        }
                        boolean isRaised = roofCut.isRaising(aWall, (t1 + t2) / 2)
                                || next == null && roofCut.isCovering((t1 + t2) / 2) && isBeside(ceilingVoid, a, b, t1, t2);
                        isRaised &= !atticAbove.contains((t1 + t2) / 2, 0);
                        double raised = aWall.getHeight() == null && isRaised ? FAR : pieceTop;
                        addWallPieces(levelPieces, t1, t2, zone.floor, raised, kind, openingCuts);
                        for (Piece aPiece : levelPieces)
                        {
                            roofCut.keepUnder(aPiece.shape, pieceTop);
                            m.pieces.add(aPiece);
                            m.cuts.add(new SectionTarget(aWall, aPiece.shape, null));
                        }
                        levelPieces.clear();
                        if (kind == BLOCK)
                        {
                            blockCuts.add(new double[] { t1, t2 });
                        }
                        if (aWall.getKind() == WallKind.EXTERIOR)
                        {
                            levelLeft = Math.min(levelLeft, t1);
                            levelRight = Math.max(levelRight, t2);
                        }
                    }
                }
                if (isCut)
                {
                    levelWallTop = Math.max(levelWallTop, wallTop);
                }
                if (isCut)
                {
                    Area joinery = new Area();
                    for (int j = 0; j < openingCuts.size(); j++)
                    {
                        double[] anOpening = openingCuts.get(j);
                        Area cutOpening = new Area(new Rectangle2D.Double(anOpening[0], anOpening[2], anOpening[1] - anOpening[0],
                                Math.max(0, anOpening[3] - anOpening[2])));
                        if (cutOpenings.get(j).getKind() != OpeningKind.DOORWAY)
                        {
                            joinery.add(cutOpening);
                        }
                        roofCut.keepUnder(cutOpening, FAR);
                        m.cuts.add(new SectionTarget(cutOpenings.get(j), cutOpening, null));
                    }
                    if (!openingCuts.isEmpty() && aWall.getKind() == WallKind.EXTERIOR)
                    {
                        double[] anOpening = openingCuts.get(0);
                        m.openings.add(new double[] { anOpening[0], anOpening[1], anOpening[2], anOpening[3], i - lowest });
                    }
                    roofCut.keepUnder(joinery, FAR);
                    for (List<Point2D> aLoop : PlanGeometry.getLoops(joinery))
                    {
                        m.pieces.add(new Piece(PlanGeometry.toArea(aLoop), JOINERY));
                    }
                }
            }
            if (levelLeft < levelRight)
            {
                // The floors, from one outside face to the other, but where the building is interrupted
                List<double[]> covered = List.of(new double[] { levelLeft, levelRight });
                if (!layout.getRooms().isEmpty())
                {
                    covered = SectionCuts.intersect(getIntervals(a, b, level.getFootprint()), covered);
                }
                for (double[] aRange : covered)
                {
                    if (building.getLevelNumber(level) <= 0)
                    {
                        m.footprint = SectionCuts.add(m.footprint, aRange);
                    }
                    Area under = new Area(new Rectangle2D.Double(aRange[0], i == lowest ? -FAR : elevation - slab, aRange[1] - aRange[0], 2 * FAR));
                    roofCut.keepUnder(under, structure);
                    m.inside.add(under);
                }
                m.levelRanges.put(level, covered);
                Area underRoof = roofCut.getCeilingShape();
                underRoof.subtract(atticAbove);
                Area open = roofCut.getOpenShape();
                Area floors = new Area();
                Area insulated = new Area();
                Area boards = new Area();
                for (Zone aZone : zones)
                {
                    aZone.structure = aZone.ceiling;
                    for (double[] aRange : covered)
                    {
                        double t1 = Math.max(aRange[0], aZone.t1);
                        double t2 = Math.min(aRange[1], aZone.t2);
                        if (t2 - t1 < 1e-3)
                        {
                            continue;
                        }
                        floors.add(new Area(new Rectangle2D.Double(t1, aZone.slabBottom, t2 - t1, aZone.floor - aZone.slabBottom)));
                        insulated.add(new Area(new Rectangle2D.Double(t1, aZone.ceiling, t2 - t1, CEILING_THICKNESS)));
                        if (i == lowest)
                        {
                            m.digs.add(new double[] { t1, t2, aZone.slabBottom - aZone.crawl });
                        }
                        for (double t : roofCut.getLowPoints(aZone.floor + RoofModel.LIVING_HEIGHT))
                        {
                            if (t > t1 && t < t2)
                            {
                                m.lowMarks.add(new double[] { t, aZone.floor });
                            }
                        }
                        if ((aZone.isRoom || aZone.isPartition) && structure - aZone.ceiling > BOARD_THICKNESS)
                        {
                            // A ceiling hung below the floor above; under a roof, the insulation lies on it
                            Piece board = new Piece(t1, t2, aZone.ceiling, aZone.ceiling + BOARD_THICKNESS, BOARD);
                            board.shape.subtract(underRoof);
                            board.shape.subtract(open);
                            roofCut.keepUnder(board.shape, FAR);
                            if (!board.shape.isEmpty())
                            {
                                boards.add(board.shape);
                                aZone.structure = structure;
                                Rectangle2D r = board.shape.getBounds2D();
                                if (r.getWidth() > TECHNICAL_WIDTH && structure - aZone.ceiling >= 15)
                                {
                                    m.technicalSpaces.add(new double[] { r.getMinX(), r.getMaxX(), (aZone.ceiling + structure) / 2 });
                                }
                            }
                        }
                    }
                }
                // Under the roof, the ceiling may be open as the floors are
                Area openCeiling = next == null ? level.getCeilingVoid() : next.getVoid();
                Area openAbove = new Area();
                for (double[] anInterval : openCeiling.isEmpty() ? List.<double[]> of() : getIntervals(a, b, openCeiling))
                {
                    openAbove.add(new Area(new Rectangle2D.Double(anInterval[0], -FAR, anInterval[1] - anInterval[0], 2 * FAR)));
                }
                boards.subtract(openAbove);
                if (next != null)
                {
                    openStairwell(m, boards, next.getStairsWell(), a, b);
                }
                if (!boards.isEmpty())
                {
                    m.pieces.add(new Piece(boards, BOARD));
                }
                Piece floor = new Piece(floors, SLAB);
                roofCut.keepUnder(floor.shape, FAR);
                Area openFloor = level.getVoid();
                for (double[] anInterval : openFloor.isEmpty() ? List.<double[]> of() : getIntervals(a, b, openFloor))
                {
                    floor.shape.subtract(new Area(new Rectangle2D.Double(anInterval[0], -FAR, anInterval[1] - anInterval[0], 2 * FAR)));
                    m.voids.add(new double[] { anInterval[0], anInterval[1], i - lowest });
                }
                openStairwell(m, floor.shape, level.getStairsWell(), a, b);
                addWellRails(m, level, sectionLine);
                m.pieces.add(floor);
                insulated.intersect(underRoof);
                insulated.subtract(openAbove);
                Area attic = new Area();
                for (Zone aZone : zones)
                {
                    double above = aZone.ceiling + CEILING_THICKNESS;
                    attic.add(new Area(new Rectangle2D.Double(aZone.t1, above, aZone.t2 - aZone.t1, FAR - above)));
                }
                attic.intersect(underRoof);
                attic.intersect(m.inside);
                attic.subtract(openAbove);
                m.attics.add(attic);
                m.pieces.add(new Piece(insulated, CEILING));
                if (i == lowest)
                {
                    double crawlBottom = lowestGround;
                    for (double[] aDig : m.digs)
                    {
                        crawlBottom = Math.min(crawlBottom, aDig[2]);
                    }
                    double footingTop = crawlBottom - FROST_DEPTH;
                    for (double[] aCut : blockCuts)
                    {
                        double foundationTop = findZone(zones, (aCut[0] + aCut[1]) / 2).slabBottom;
                        m.pieces.add(new Piece(aCut[0], aCut[1], footingTop, foundationTop, BLOCK));
                        m.pieces.add(new Piece(aCut[0] - FOOTING_OVERHANG, aCut[1] + FOOTING_OVERHANG, footingTop - FOOTING_HEIGHT,
                                footingTop, FOOTING));
                    }
                    bottom = Math.min(bottom, Math.min(crawlBottom, footingTop - FOOTING_HEIGHT));
                }
            }
            top = Math.max(top, Math.max(levelWallTop, structure));
            boolean isVaried = false;
            for (Zone aZone : zones)
            {
                bottom = Math.min(bottom, aZone.slabBottom);
                isVaried |= aZone.isRoom && (aZone.floor != elevation || aZone.ceiling != elevation + ceiling || aZone.crawl != crawl);
            }
            for (Zone aZone : zones)
            {
                aZone.level = i - lowest;
                if (aZone.isRoom)
                {
                    m.zones.add(aZone);
                }
            }
            m.levelMarks.add(new double[] { elevation, ceiling, crawl, slab, level.getTechnicalSpace(), isVaried ? 1 : 0 });
            m.levelNames.add(level.getName());
            addRoomNames(m, level, a, b);
            addRoofs(m, building.getRoofs(), level, a, b);
        }
        levels.forEach(aLevel -> addPlacedNodes(m, aLevel, a, b));
        m.topAltitude = top + ROOF_ROOM;
        for (Piece aPiece : m.pieces)
        {
            m.topAltitude = Math.max(m.topAltitude, aPiece.shape.getBounds2D().getMaxY() + 60);
        }
        m.bottomAltitude = bottom - EARTH_DEPTH;
        return m;
    }

    /**
     * @return true if a part of the cut touches an open ceiling: its wall goes up to the roof
     */
    private boolean isBeside(Area opening, Point2D a, Point2D b, double t1, double t2)
    {
        return !opening.isEmpty() && getIntervals(a, b, opening).stream().anyMatch(anInterval -> anInterval[0] < t2 + 2 && anInterval[1] > t1 - 2);
    }

    /**
     * The guard rails around the holes cut in a floor, seen beyond them or cut
     */
    private void addWellRails(Model m, PlanLevel level, SectionLine line)
    {
        for (double[] anInterval : getIntervals(line.start(), line.end(), level.getRailWalls()))
        {
            // The partition between the flights goes on up to the guard rail
            m.pieces.add(new Piece(anInterval[0], anInterval[1], level.getLevelBelow().getElevation() + level.getLevelBelow().getStructureHeight(),
                    level.getElevation() + PlacedNode.RAIL_HEIGHT, PARTITION));
            WallNode wall = findWall(level.getLevelBelow(), getPoint(line, (anInterval[0] + anInterval[1]) / 2, 0));
            if (wall != null)
            {
                m.cuts.add(new SectionTarget(wall, new Area(m.pieces.get(m.pieces.size() - 1).shape), null));
            }
        }
        Area wells = level.getStairwell();
        List<double[]> holes = wells.isEmpty() ? List.of() : getIntervals(line.start(), line.end(), wells);
        if (holes.isEmpty())
        {
            return;
        }
        Point2D direction = line.getDirection();
        Point2D view = line.getViewDirection();
        for (PlanFace aRail : level.getWellRails())
        {
            double[] t = new double[2];
            double[] ahead = new double[2];
            for (int i = 0; i < 2; i++)
            {
                Point2D p = i == 0 ? aRail.p() : aRail.q();
                double x = p.getX() - line.start().getX();
                double y = p.getY() - line.start().getY();
                t[i] = x * direction.getX() + y * direction.getY();
                ahead[i] = x * view.getX() + y * view.getY();
            }
            double from = Math.min(t[0], t[1]);
            double to = Math.max(t[0], t[1]);
            boolean isOfHoleCut = holes.stream().anyMatch(aHole -> aHole[0] < to + 5 && aHole[1] > from - 5);
            if (isOfHoleCut && Math.max(ahead[0], ahead[1]) > -1)
            {
                double width = Math.max(4, to - from);
                Rectangle2D rail = new Rectangle2D.Double((from + to - width) / 2, level.getFloorAt(aRail.p()), width, PlacedNode.RAIL_HEIGHT);
                m.innerRails.add(rail);
                PlacedNode opener = findOpener(level, aRail);
                if (opener != null)
                {
                    m.cuts.add(new SectionTarget(opener, new Area(rail), null));
                }
            }
        }
    }

    private WallNode findWall(PlanLevel level, Point2D point)
    {
        for (INode aNode : level.getAllNodes())
        {
            if (aNode instanceof WallNode && level.getWallLayout().getOutline((WallNode) aNode).contains(point))
            {
                return (WallNode) aNode;
            }
        }
        return null;
    }

    /**
     * @return the staircase or the void whose hole in a floor a guard rail stands around, null if it isn't found
     */
    private PlacedNode findOpener(PlanLevel level, PlanFace rail)
    {
        Rectangle2D around = new Rectangle2D.Double((rail.p().getX() + rail.q().getX()) / 2 - 2, (rail.p().getY() + rail.q().getY()) / 2 - 2, 4, 4);
        for (StairsNode aStaircase : level.getLevelBelow() == null ? List.<StairsNode> of() : level.getLevelBelow().getStairs())
        {
            if (aStaircase.getStairwell().intersects(around))
            {
                return aStaircase;
            }
        }
        for (VoidNode aVoid : PlacedNode.findAll(level, VoidNode.class))
        {
            if (aVoid.getArea().intersects(around))
            {
                return aVoid;
            }
        }
        return null;
    }

    /**
     * Cuts a floor or a ceiling open where the stairs go through it
     */
    private void openStairwell(Model m, Area floor, Area well, Point2D a, Point2D b)
    {
        for (double[] anInterval : well.isEmpty() ? List.<double[]> of() : getIntervals(a, b, well))
        {
            Area hole = new Area(new Rectangle2D.Double(anInterval[0], -FAR, anInterval[1] - anInterval[0], 2 * FAR));
            hole.intersect(floor);
            if (!hole.isEmpty())
            {
                floor.subtract(hole);
                m.pieces.add(new Piece(hole, HOLE));
            }
        }
    }

    /**
     * Adds the stairs, terraces and balconies the line cuts
     */
    private void addPlacedNodes(Model m, PlanLevel level, Point2D a, Point2D b)
    {
        for (PlatformNode aPlatform : level.getPlatforms())
        {
            for (double[] anInterval : getIntervals(a, b, aPlatform.getArea()))
            {
                double slabBottom = aPlatform.getSlabBottom();
                m.pieces.add(new Piece(anInterval[0], anInterval[1], slabBottom, aPlatform.getTopAltitude(), SLAB));
                m.cuts.add(new SectionTarget(aPlatform, m.pieces.get(m.pieces.size() - 1).shape, null));
                if (!aPlatform.isBalcony() && slabBottom > aPlatform.getBottomAltitude())
                {
                    m.digs.add(new double[] { anInterval[0], anInterval[1], slabBottom }); // its backfill
                }
            }
        }
        for (CanopyNode aCanopy : level.getCanopies())
        {
            for (Area aBeam : aCanopy.getBeams())
            {
                for (double[] anInterval : getIntervals(a, b, aBeam))
                {
                    m.pieces.add(new Piece(anInterval[0], anInterval[1], aCanopy.getUnderside(), aCanopy.getTop(), SLAB));
                    m.cuts.add(new SectionTarget(aCanopy, m.pieces.get(m.pieces.size() - 1).shape, null));
                }
            }
        }
        for (BeamNode aBeam : level.getBeams())
        {
            for (double[] anInterval : getIntervals(a, b, aBeam.getArea()))
            {
                m.pieces.add(new Piece(anInterval[0], anInterval[1], aBeam.getUnderside(), aBeam.getTopAltitude(), SLAB));
                m.cuts.add(new SectionTarget(aBeam, m.pieces.get(m.pieces.size() - 1).shape, null));
            }
        }
        for (PostNode aPost : level.getPosts())
        {
            for (double[] anInterval : getIntervals(a, b, aPost.getArea()))
            {
                m.pieces.add(new Piece(anInterval[0], anInterval[1], aPost.getBottomAltitude(), aPost.getTopAltitude(), SLAB));
                m.cuts.add(new SectionTarget(aPost, m.pieces.get(m.pieces.size() - 1).shape, null));
            }
        }
        for (StairsNode aStaircase : level.getStairs())
        {
            StairsLayout layout = aStaircase.getLayout();
            double base = aStaircase.getBottomAltitude();
            for (StairsLayout.Step aStep : layout.getSteps())
            {
                Area shape = PlanGeometry.toArea(aStep.getCorners()).createTransformedArea(aStaircase.getToPlan());
                for (double[] anInterval : getIntervals(a, b, shape))
                {
                    double from = base + getUnderside(aStaircase, layout, aStep, a, b, anInterval[0] / m.length);
                    double to = base + getUnderside(aStaircase, layout, aStep, a, b, anInterval[1] / m.length);
                    double top = base + aStep.top();
                    m.pieces.add(new Piece(PlanGeometry.toArea(List.of(new Point2D.Double(anInterval[0], from), new Point2D.Double(anInterval[1], to),
                            new Point2D.Double(anInterval[1], top), new Point2D.Double(anInterval[0], top))), STAIRS));
                    m.cuts.add(new SectionTarget(aStaircase, m.pieces.get(m.pieces.size() - 1).shape, null));
                }
            }
        }
    }

    /**
     * @return the height of the underside of a step where the line crosses it, between its front and its back
     */
    private double getUnderside(StairsNode staircase, StairsLayout layout, StairsLayout.Step step, Point2D a, Point2D b, double share)
    {
        Point2D p = staircase.toOwn(new Point2D.Double(a.getX() + (b.getX() - a.getX()) * share, a.getY() + (b.getY() - a.getY()) * share));
        Point2D front = step.getFrontMiddle();
        Point2D back = step.getBackMiddle();
        double length = Math.max(1e-9, front.distanceSq(back));
        double along = ((p.getX() - front.getX()) * (back.getX() - front.getX()) + (p.getY() - front.getY()) * (back.getY() - front.getY())) / length;
        along = Math.max(0, Math.min(1, along));
        return layout.getUnderside(step, true) * (1 - along) + layout.getUnderside(step, false) * along;
    }

    /**
     * Every staircase inside shows, even where nothing cuts it: its steps seen from the side the section is looked at
     */
    private void addStepsBeyond(Model m, IBuilding building, SectionLine line)
    {
        Point2D direction = line.getDirection();
        Point2D view = line.getViewDirection();
        List<Object[]> found = new ArrayList<Object[]>();
        for (PlanLevel aLevel : building.getLevels())
        {
            for (StairsNode aStaircase : aLevel.getStairs())
            {
                if (aStaircase.isOutside())
                {
                    continue; // seen with the volumes
                }
                if (((PlanSection) getGraph()).getThroughRoom() != null && getIntervals(line.start(), line.end(), aStaircase.getArea()).isEmpty())
                {
                    continue; // behind the walls of the room chosen
                }
                StairsLayout layout = aStaircase.getLayout();
                double base = aStaircase.getBottomAltitude();
                for (StairsLayout.Step aStep : layout.getSteps())
                {
                    List<Point2D> points = new ArrayList<Point2D>();
                    double distance = 0;
                    List<Point2D> corners = aStep.getCorners();
                    for (int i = 0; i < corners.size(); i++)
                    {
                        Point2D p = aStaircase.toPlan(corners.get(i).getX(), corners.get(i).getY());
                        double x = p.getX() - line.start().getX();
                        double y = p.getY() - line.start().getY();
                        double t = x * direction.getX() + y * direction.getY();
                        distance += (x * view.getX() + y * view.getY()) / corners.size();
                        boolean isFront = i == 0 || i == corners.size() - 1;
                        points.add(new Point2D.Double(t, base + aStep.top()));
                        points.add(new Point2D.Double(t, base + layout.getUnderside(aStep, isFront)));
                    }
                    Path2D outline = PlanGeometry.toPath(PlanGeometry.getConvexHull(points));
                    found.add(new Object[] { distance, outline });
                    m.cuts.add(new SectionTarget(aStaircase, new Area(outline), null));
                }
            }
        }
        found.sort((p, q) -> Double.compare((Double) q[0], (Double) p[0]));
        found.forEach(aStep -> m.steps.add((Path2D) aStep[1]));
    }

    /**
     * @return the rooms of a level along the cut, and what lies between them and around them, from left to right, without gap. A wall
     *         stands on the lower floor of its two rooms, the higher one stopping against it; a partition on the higher one, which
     *         goes on below it.
     */
    private List<Zone> createZones(PlanLevel level, boolean isLowest, boolean isCovered, Point2D a, Point2D b, double length)
    {
        double elevation = level.getElevation();
        double slab = level.getFloorThickness();
        double levelCrawl = isLowest ? level.getCrawlSpace() : 0;
        Zone usual = new Zone(-FAR, FAR, elevation, elevation + level.getCeilingHeight(), elevation - slab, levelCrawl, false);
        List<Zone> rooms = new ArrayList<Zone>();
        for (Area aRoom : level.getWallLayout().getRooms())
        {
            List<double[]> intervals = PlanGeometry.getInsideIntervals(a, b, aRoom);
            RoomNode label = intervals.isEmpty() ? null : level.findRoomNode(aRoom);
            double floor = usual.floor;
            double ceiling = usual.ceiling;
            double crawl = usual.crawl;
            if (label != null)
            {
                floor = elevation + label.getFloorOffset();
                ceiling = floor + label.getCeilingHeight();
                ceiling = isCovered ? Math.min(ceiling, elevation + level.getStructureHeight()) : ceiling;
                crawl = isLowest ? label.getCrawlSpace() : 0;
            }
            // Raised above another level, a floor is made thicker: what carries it stays where it is
            double slabBottom = (isLowest ? floor : Math.min(floor, elevation)) - slab;
            for (double[] anInterval : intervals)
            {
                rooms.add(new Zone(anInterval[0] * length, anInterval[1] * length, floor, ceiling, slabBottom, crawl, true));
                rooms.get(rooms.size() - 1).label = label;
            }
        }
        if (rooms.isEmpty())
        {
            return List.of(usual);
        }
        rooms.sort((z1, z2) -> Double.compare(z1.t1, z2.t1));
        List<Zone> zones = new ArrayList<Zone>();
        Zone left = rooms.get(0);
        zones.add(new Zone(-FAR, left.t1, left.floor, left.ceiling, left.slabBottom, left.crawl, false));
        for (Zone aRoom : rooms)
        {
            if (aRoom.t1 - left.t2 > MAX_WALL)
            {
                zones.add(new Zone(left.t2, aRoom.t1, usual.floor, usual.ceiling, usual.slabBottom, usual.crawl, false));
            }
            else if (aRoom.t1 > left.t2)
            {
                boolean isPartition = isOnlyPartition(level, a, b, left.t2 / length, aRoom.t1 / length);
                Zone carrying = (aRoom.floor < left.floor) == isPartition ? left : aRoom;
                Zone between = new Zone(left.t2, aRoom.t1, carrying.floor, Math.max(left.ceiling, aRoom.ceiling), carrying.slabBottom,
                        carrying.crawl, false);
                between.isPartition = isPartition;
                zones.add(between);
            }
            zones.add(aRoom);
            left = aRoom;
        }
        zones.add(new Zone(left.t2, FAR, left.floor, left.ceiling, left.slabBottom, left.crawl, false));
        return zones;
    }

    /**
     * @return true if only partitions lie between two points of the cut, given from 0 to 1 along it
     */
    private boolean isOnlyPartition(PlanLevel level, Point2D a, Point2D b, double from, double to)
    {
        for (INode aNode : level.getAllNodes())
        {
            if (!(aNode instanceof WallNode) || ((WallNode) aNode).getKind() == WallKind.PARTITION)
            {
                continue;
            }
            for (double[] anInterval : PlanGeometry.getInsideIntervals(a, b, level.getWallLayout().getOutline((WallNode) aNode)))
            {
                if (Math.min(to, anInterval[1]) - Math.max(from, anInterval[0]) > 1e-4)
                {
                    return false;
                }
            }
        }
        return true;
    }

    private Zone findZone(List<Zone> zones, double t)
    {
        for (Zone aZone : zones)
        {
            if (t <= aZone.t2)
            {
                return aZone;
            }
        }
        return zones.get(zones.size() - 1);
    }

    /**
     * Adds a cut layer of a wall, open where the openings cut it (under the sill and above the lintel only)
     */
    private void addWallPieces(List<Piece> pieces, double t1, double t2, double bottom, double top, int kind, List<double[]> openingCuts)
    {
        Piece piece = new Piece(t1, t2, bottom, top, kind);
        for (double[] anOpening : openingCuts)
        {
            piece.shape.subtract(new Area(new Rectangle2D.Double(anOpening[0], anOpening[2], anOpening[1] - anOpening[0],
                    Math.max(0, anOpening[3] - anOpening[2]))));
            Area box = new Area(new Rectangle2D.Double(anOpening[0], anOpening[3], anOpening[1] - anOpening[0], anOpening[4]));
            box.intersect(piece.shape);
            if (kind == BLOCK && !box.isEmpty())
            {
                piece.shape.subtract(box);
                pieces.add(new Piece(box, ROLLER_BOX));
            }
        }
        if (!piece.shape.isEmpty())
        {
            pieces.add(piece);
        }
    }

    /**
     * @return where a shape of the plan lies along the cut: {from, to}
     */
    private double[] getExtent(Shape shape, Point2D start, Point2D direction)
    {
        double[] extent = { Double.MAX_VALUE, -Double.MAX_VALUE };
        for (List<Point2D> aLoop : PlanGeometry.getLoops(shape))
        {
            for (Point2D aPoint : aLoop)
            {
                double t = (aPoint.getX() - start.getX()) * direction.getX() + (aPoint.getY() - start.getY()) * direction.getY();
                extent[0] = Math.min(extent[0], t);
                extent[1] = Math.max(extent[1], t);
            }
        }
        return extent;
    }

    /**
     * @return where a line crosses a shape of the plan: distances {from, to} from its start
     */
    private List<double[]> getIntervals(Point2D a, Point2D b, Shape shape)
    {
        List<double[]> intervals = new ArrayList<double[]>();
        double length = a.distance(b);
        for (double[] anInterval : PlanGeometry.getInsideIntervals(a, b, shape))
        {
            intervals.add(new double[] { anInterval[0] * length, anInterval[1] * length });
        }
        return intervals;
    }

    private void addRoomNames(Model m, PlanLevel level, Point2D la, Point2D lb)
    {
        for (INode aNode : level.getAllNodes())
        {
            if (!(aNode instanceof RoomNode))
            {
                continue;
            }
            RoomNode aRoom = (RoomNode) aNode;
            Area enclosure = aRoom.getEnclosure();
            if (enclosure == null)
            {
                continue;
            }
            List<double[]> intervals = PlanGeometry.getInsideIntervals(la, lb, enclosure);
            if (!intervals.isEmpty())
            {
                double[] widest = intervals.get(0);
                for (double[] anInterval : intervals)
                {
                    if (anInterval[1] - anInterval[0] > widest[1] - widest[0])
                    {
                        widest = anInterval;
                    }
                }
                m.roomNames.add(new Object[] { aRoom.getPlainName(), (widest[0] + widest[1]) / 2 * m.length,
                        (double) level.getElevation() + aRoom.getFloorOffset(), aRoom.getCeilingHeight(), widest[0] * m.length,
                        widest[1] * m.length });
            }
        }
    }

    /**
     * The roofs above a level along the cut: what its walls stop under
     */
    private final class RoofCut
    {
        RoofCut(RoofModel model, PlanLevel level, Point2D a, Point2D b)
        {
            this.spans = model.getSpans(model.getCeiling(level), a, b);
            // A dormer opens the slope, but neither the walls below it nor the ceiling go up into it
            List<RoofBody> roofs = new ArrayList<RoofBody>(model.getCeiling(level));
            roofs.removeIf(aBody -> aBody.getDormer() != null);
            this.slopes = model.getSpans(roofs, a, b);
            this.level = level;
            this.model = model;
            this.start = a;
            this.end = b;
            this.length = a.distance(b);
            this.covered = new Area();
            this.free = new Area(new Rectangle2D.Double(-FAR, -FAR, 2 * FAR, 2 * FAR));
            for (RoofModel.Span aSpan : this.slopes)
            {
                this.covered.add(createSlice(overlap(aSpan), -FAR, 0));
                this.free.subtract(new Area(new Rectangle2D.Double(aSpan.from(), -FAR, aSpan.to() - aSpan.from(), 2 * FAR)));
            }
        }

        /**
         * @return true if a wall goes up to the roof: a gable, or any wall under a roof without ceiling
         */
        boolean isRaising(WallNode wall, double t)
        {
            RoofModel.Span span = findSpan(t);
            if (span == null)
            {
                return false;
            }
            double x = this.start.getX() + (this.end.getX() - this.start.getX()) * t / this.length;
            double y = this.start.getY() + (this.end.getY() - this.start.getY()) * t / this.length;
            RoofNode roof = span.body().getRoof();
            return roof.getOpenCeiling() || (wall.getKind() == WallKind.EXTERIOR && this.model.getBody(roof).isNearGable(x, y));
        }

        boolean isCovering(double t)
        {
            return findSpan(t) != null;
        }

        private RoofModel.Span findSpan(double t)
        {
            for (RoofModel.Span aSpan : this.slopes)
            {
                if (t >= aSpan.from() && t <= aSpan.to())
                {
                    return aSpan;
                }
            }
            return null;
        }

        /**
         * Cuts a part of the section by the underside of the roof; where there is none, by a highest altitude
         */
        void keepUnder(Area shape, double top)
        {
            Area open = new Area(shape);
            open.intersect(this.free);
            open.intersect(new Area(new Rectangle2D.Double(-FAR, -FAR, 2 * FAR, FAR + top)));
            shape.intersect(this.covered);
            shape.add(open);
        }

        /**
         * @return what lies under the roofs of this level that have a ceiling
         */
        Area getCeilingShape()
        {
            Area shape = new Area();
            for (RoofModel.Span aSpan : this.slopes)
            {
                RoofNode roof = aSpan.body().getRoof();
                if (!roof.getOpenCeiling() && roof.getKind() != RoofKind.FLAT && (this.model.getLevel(roof) == this.level || this.level.isAttic()))
                {
                    shape.add(createSlice(overlap(aSpan), -FAR, 0));
                }
            }
            return shape;
        }

        /**
         * @return what lies under the roofs without ceiling
         */
        Area getOpenShape()
        {
            Area shape = new Area();
            for (RoofModel.Span aSpan : this.slopes)
            {
                if (aSpan.body().getRoof().getOpenCeiling())
                {
                    shape.add(createSlice(overlap(aSpan), -FAR, 0));
                }
            }
            return shape;
        }

        /**
         * @return the same slope a hair wider, so that no line shows between two of them
         */
        private RoofModel.Span overlap(RoofModel.Span span)
        {
            return new RoofModel.Span(span.from() - 0.01, span.to() + 0.01, span.body(), span.plane(), span.undersideFrom(), span.undersideTo());
        }

        /**
         * @return where the underside of the roof crosses an altitude
         */
        List<Double> getLowPoints(double altitude)
        {
            List<Double> points = new ArrayList<Double>();
            for (RoofModel.Span aSpan : this.spans)
            {
                double gap1 = aSpan.undersideFrom() - altitude;
                double gap2 = aSpan.undersideTo() - altitude;
                if (gap1 * gap2 < 0)
                {
                    points.add(aSpan.from() + (aSpan.to() - aSpan.from()) * gap1 / (gap1 - gap2));
                }
            }
            return points;
        }

        /** What lies above the rooms, dormers included */
        private final List<RoofModel.Span> spans;

        /** The same without the dormers */
        private final List<RoofModel.Span> slopes;

        private final PlanLevel level;

        private final RoofModel model;

        private final Point2D start;

        private final Point2D end;

        private final double length;

        private final Area covered;

        private final Area free;
    }

    /**
     * @param bottom an altitude, or not a number for the underside of the slope
     * @param above how far above the underside it goes up
     * @return the part of the section below a slope
     */
    private Area createSlice(RoofModel.Span span, double bottom, double above)
    {
        double bottomFrom = Double.isNaN(bottom) ? span.undersideFrom() : bottom;
        double bottomTo = Double.isNaN(bottom) ? span.undersideTo() : bottom;
        return PlanGeometry.toArea(List.of(new Point2D.Double(span.from(), bottomFrom), new Point2D.Double(span.to(), bottomTo),
                new Point2D.Double(span.to(), span.undersideTo() + above), new Point2D.Double(span.from(), span.undersideFrom() + above)));
    }

    /**
     * Adds the roofs of a level cut by the section line, and what lies on them
     */
    private void addRoofs(Model m, PlanRoofs roofs, PlanLevel level, Point2D a, Point2D b)
    {
        RoofModel model = roofs.getRoofModel();
        List<RoofBody> outers = model.getRoofsOf(level);
        List<RoofBody> inners = new ArrayList<RoofBody>();
        outers.stream().filter(aBody -> aBody.getDormer() == null).forEach(inners::add);
        for (RoofModel.Dormer aDormer : model.getDormers())
        {
            if (inners.contains(aDormer.host().body()))
            {
                inners.add(aDormer.inner());
            }
        }
        Area roof = new Area();
        Area flatRoof = new Area();
        RoofModel.Span longest = null;
        for (RoofModel.Span aSpan : model.getSpans(inners, a, b))
        {
            if (aSpan.body().getDormer() != null)
            {
                continue; // open under the dormer
            }
            double lift = aSpan.plane().lift();
            Area cut = aSpan.plane().getSlope() < 1e-6 ? flatRoof : roof;
            cut.add(createSlice(aSpan, Double.NaN, lift));
            m.cuts.add(new SectionTarget(aSpan.body().getRoof(), createSlice(aSpan, Double.NaN, lift), null));
            if (aSpan.body().getParapet() > 0)
            {
                for (double t : new double[] { aSpan.from(), Math.max(aSpan.from(), aSpan.to() - RoofBody.PARAPET_WIDTH) })
                {
                    cut.add(new Area(new Rectangle2D.Double(t, aSpan.getUnderside(t), Math.min(RoofBody.PARAPET_WIDTH, aSpan.to() - aSpan.from()),
                            lift + aSpan.body().getParapet())));
                }
            }
            longest = longest == null || aSpan.to() - aSpan.from() > longest.to() - longest.from() + 1 ? aSpan : longest;
        }
        if (longest == null)
        {
            return;
        }
        double lift = longest.plane().lift() + longest.body().getParapet();
        String text = longest.body().getRoof().getCoveringText() + (longest.plane().getSlope() < 1e-6 ? ""
                : ", " + PlanDrawing.getString("plan.roof.pitch") + " " + PlanDrawing.formatPitch(longest.plane().getSlope()));
        m.coverings.add(new Object[] { new Point2D.Double(longest.from(), longest.undersideFrom() + lift),
                new Point2D.Double(longest.to(), longest.undersideTo() + lift), text });
        for (RoofModel.Span aSpan : model.getSpans(outers, a, b))
        {
            if (aSpan.body().getDormer() != null)
            {
                roof.add(createSlice(aSpan, Double.NaN, aSpan.plane().lift()));
                m.cuts.add(new SectionTarget(aSpan.body().getDormer(), createSlice(aSpan, Double.NaN, aSpan.plane().lift()), null));
            }
        }
        for (RoofModel.Dormer aDormer : model.getDormers())
        {
            if (inners.contains(aDormer.inner()))
            {
                addDormerWalls(m, model, aDormer, a, b);
            }
        }
        for (RoofElementNode anElement : roofs.getElements())
        {
            RoofModel.Host host = anElement.getKind() == RoofElementKind.DORMER ? null : model.findHost(anElement.getAnchor());
            if (host == null || !inners.contains(host.body()))
            {
                continue;
            }
            for (double[] anInterval : PlanGeometry.getInsideIntervals(a, b, PlanGeometry.toPath(anElement.getOutline(host))))
            {
                double t1 = anInterval[0] * m.length;
                double t2 = anInterval[1] * m.length;
                double u1 = host.plane().getUnderside(a.getX() + (b.getX() - a.getX()) * anInterval[0], a.getY() + (b.getY() - a.getY()) * anInterval[0]);
                double u2 = host.plane().getUnderside(a.getX() + (b.getX() - a.getX()) * anInterval[1], a.getY() + (b.getY() - a.getY()) * anInterval[1]);
                if (anElement.getKind() == RoofElementKind.CHIMNEY)
                {
                    Piece chimney = new Piece(t1, t2, Math.min(u1, u2), anElement.getChimneyTop(host), CHIMNEY);
                    roof.subtract(chimney.shape);
                    flatRoof.subtract(chimney.shape);
                    m.pieces.add(chimney);
                    m.cuts.add(new SectionTarget(anElement, chimney.shape, null));
                }
                else if (anElement.getKind() == RoofElementKind.SOLAR_PANELS)
                {
                    RoofModel.Span panels = new RoofModel.Span(t1, t2, host.body(), host.plane(), u1 + host.plane().lift(), u2 + host.plane().lift());
                    m.pieces.add(new Piece(createSlice(panels, Double.NaN, PANEL_THICKNESS), SKYLIGHT));
                    m.cuts.add(new SectionTarget(anElement, m.pieces.get(m.pieces.size() - 1).shape, null));
                }
                else
                {
                    RoofModel.Span opening = new RoofModel.Span(t1, t2, host.body(), host.plane(), u1, u2);
                    roof.subtract(createSlice(opening, -FAR, FAR));
                    flatRoof.subtract(createSlice(opening, -FAR, FAR));
                    m.pieces.add(new Piece(createSlice(opening, Double.NaN, host.plane().lift() + 4), SKYLIGHT));
                    m.cuts.add(new SectionTarget(anElement, m.pieces.get(m.pieces.size() - 1).shape, null));
                }
            }
        }
        m.pieces.add(new Piece(roof, ROOF));
        m.pieces.add(new Piece(flatRoof, FLAT_ROOF));
    }

    /**
     * Adds the walls of a dormer, from the slope up to its own roof, with the window in its front
     */
    private void addDormerWalls(Model m, RoofModel model, RoofModel.Dormer dormer, Point2D a, Point2D b)
    {
        Area between = new Area();
        for (RoofModel.Span aSpan : model.getSpans(List.of(dormer.inner()), a, b))
        {
            between.add(createSlice(aSpan, -FAR, 0));
        }
        for (RoofModel.Span aSpan : model.getSpans(List.of(dormer.host().body()), a, b))
        {
            between.subtract(createSlice(aSpan, -FAR, aSpan.plane().lift()));
        }
        List<Point2D> outline = dormer.element().getOutline(dormer.host());
        // The back is the slope, but where the dormer is higher than the ridge
        int[][] walls = { { 0, 1 }, { 1, 2 }, { 2, 3 }, { 3, 0 } };
        for (int[] aWall : walls)
        {
            Point2D p = outline.get(aWall[0]);
            Point2D q = outline.get(aWall[1]);
            double length = Math.max(1e-9, p.distance(q));
            double ux = (q.getX() - p.getX()) / length;
            double uy = (q.getY() - p.getY()) / length;
            Point2D inside = PlanGeometry.getCenter(outline);
            double sign = Math.signum((inside.getX() - p.getX()) * -uy + (inside.getY() - p.getY()) * ux);
            double nx = -uy * sign * DORMER_WALL;
            double ny = ux * sign * DORMER_WALL;
            Shape band = PlanGeometry.toPath(List.of(p, q, new Point2D.Double(q.getX() + nx, q.getY() + ny),
                    new Point2D.Double(p.getX() + nx, p.getY() + ny)));
            for (double[] anInterval : PlanGeometry.getInsideIntervals(a, b, band))
            {
                Piece wall = new Piece(anInterval[0] * m.length, anInterval[1] * m.length, -FAR, FAR, BLOCK);
                wall.shape.intersect(between);
                if (aWall[0] == 0)
                {
                    double x = a.getX() + (b.getX() - a.getX()) * (anInterval[0] + anInterval[1]) / 2;
                    double y = a.getY() + (b.getY() - a.getY()) * (anInterval[0] + anInterval[1]) / 2;
                    double along = dormer.element().getFront().getPlaceOf(new Point2D.Double(x, y)).getX();
                    for (OpeningNode aWindow : dormer.element().getWindows())
                    {
                        double place = along - aWindow.getOffsetAlong();
                        if (place < 0 || place > aWindow.getWidth())
                        {
                            continue;
                        }
                        double bottom = aWindow.getBottomAltitude();
                        Piece window = new Piece(anInterval[0] * m.length, anInterval[1] * m.length, bottom,
                                bottom + new OpeningFace(aWindow).getTopAt(place), JOINERY);
                        window.shape.intersect(between);
                        wall.shape.subtract(window.shape);
                        m.pieces.add(window);
                        m.cuts.add(new SectionTarget(aWindow, window.shape, null));
                    }
                }
                m.pieces.add(wall);
                m.cuts.add(new SectionTarget(dormer.element(), wall.shape, null));
            }
        }
    }

    /**
     * @param t distance along the section line, in cm
     * @param altitude in cm from the finished floor of the ground floor
     * @return where this point is drawn, null while there is no section
     */
    public Point2D toGraphPoint(double t, double altitude)
    {
        Model m = getModel();
        return m == null ? null : new Point2D.Double(toX(m, t), toY(m, altitude));
    }

    /**
     * @return a point of the drawing as {distance along the section, altitude}, null while there is no section
     */
    double[] toSection(Point2D point)
    {
        Model m = getModel();
        return m == null ? null : new double[] { point.getX() - toX(m, 0), toY(m, 0) - point.getY() };
    }

    /**
     * @return a shape of the section as it is drawn
     */
    Shape toGraph(Shape shape)
    {
        return getToGraph(getModel()).createTransformedShape(shape);
    }

    /**
     * @return where the outside of the building begins and ends along the section
     */
    double[] getExtent()
    {
        return getModel().width;
    }

    /**
     * @return the elements of the plans seen on the section, those to be chosen first at the beginning: openings, what lies on the
     *         roofs, stairs and terraces, what stands on the plot, walls cut, roofs, rooms, then the facades, the levels themselves
     *         and the ground
     */
    List<SectionTarget> getTargets()
    {
        Model m = getModel();
        if (m == null)
        {
            return List.of();
        }
        if (m.targets != null)
        {
            return m.targets;
        }
        List<SectionTarget> found = new ArrayList<SectionTarget>();
        if (isFacade())
        {
            m.elevation.getOpenings().forEach(anOpening -> found.add(new SectionTarget(anOpening.node(), anOpening.shape(), null)));
        }
        List<SectionTarget> seen = new ArrayList<SectionTarget>();
        for (SectionElevation.Seen aFace : m.elevation.getSeenFaces())
        {
            if (aFace.face().getNode() != null)
            {
                Area shape = new Area(aFace.shape());
                shape.subtract(m.cut);
                seen.add(new SectionTarget(aFace.face().getNode(), shape, aFace.face()));
            }
        }
        for (Class<?> aKind : List.of(OpeningNode.class, RoofElementNode.class, PlacedNode.class, BeamNode.class))
        {
            m.cuts.stream().filter(aCut -> aKind.isInstance(aCut.node())).forEach(found::add);
            seen.stream().filter(aFace -> aKind.isInstance(aFace.node())).forEach(found::add);
        }
        found.addAll(m.around);
        addLimitTargets(m, found);
        m.cuts.stream().filter(aCut -> aCut.node() instanceof WallNode).forEach(found::add);
        m.cuts.stream().filter(aCut -> aCut.node() instanceof RoofNode).forEach(found::add);
        seen.stream().filter(aFace -> aFace.node() instanceof RoofNode).forEach(found::add);
        for (Zone aZone : m.zones)
        {
            if (aZone.label != null)
            {
                Area shape = new Area(new Rectangle2D.Double(aZone.t1, aZone.floor, aZone.t2 - aZone.t1, aZone.ceiling - aZone.floor));
                shape.intersect(m.inside);
                found.add(new SectionTarget(aZone.label, shape, null));
            }
        }
        seen.stream().filter(aFace -> aFace.node() instanceof WallNode).forEach(found::add);
        addLevelTargets(m, found);
        // The altitudes of the ground are the ones of the section
        Area earth = getEarth(m);
        earth.subtract(m.elevation.getOutline());
        found.add(new SectionTarget(getMainDrawing(), earth, null));
        found.removeIf(aTarget -> aTarget.shape().isEmpty());
        m.targets = found;
        return found;
    }

    private void addLimitTargets(Model m, List<SectionTarget> targets)
    {
        for (double aLimit : m.limits)
        {
            if (!Double.isNaN(aLimit))
            {
                double base = m.getGroundAt(aLimit);
                targets.add(new SectionTarget(((PlanSection) getGraph()).getBuilding().getSite().getPlot(),
                        new Area(new Rectangle2D.Double(aLimit - 1, base - 40, 2, LIMIT_HEIGHT + 40)), null));
            }
        }
    }

    /**
     * Each level takes what is cut above its floor, but what the levels above take; the lowest one the foundations too
     */
    private void addLevelTargets(Model m, List<SectionTarget> targets)
    {
        if (m.levelRanges.isEmpty())
        {
            return; // a facade cuts nothing
        }
        List<PlanLevel> levels = new ArrayList<PlanLevel>(((PlanSection) getGraph()).getBuilding().getLevels());
        levels.removeIf(aLevel -> !m.levelRanges.containsKey(aLevel));
        Area free = new Area(m.cut);
        for (double[] aDig : m.digs)
        {
            free.subtract(new Area(new Rectangle2D.Double(aDig[0], -2 * FAR, aDig[1] - aDig[0], aDig[2] + 2 * FAR)));
        }
        m.pieces.stream().filter(aPiece -> aPiece.kind == FOOTING || aPiece.kind == BLOCK).forEach(aPiece -> free.add(aPiece.shape));
        for (int i = levels.size() - 1; i >= 0; i--)
        {
            PlanLevel level = levels.get(i);
            Area shape = new Area(free);
            if (i > 0)
            {
                Area above = new Area();
                double bottom = level.getElevation() - level.getFloorThickness();
                m.levelRanges.get(level).forEach(aRange -> above.add(new Area(new Rectangle2D.Double(aRange[0], bottom, aRange[1] - aRange[0], 2 * FAR))));
                shape.intersect(above);
            }
            free.subtract(shape);
            targets.add(new SectionTarget(new LevelPart(level), shape, null));
        }
    }

    /**
     * @return the ground as it is drawn: distance along the section, altitude
     */
    private Area getEarth(Model m)
    {
        double left = m.left - MARGIN_X + 40;
        double right = m.right + MARGIN_X - 40;
        Path2D.Double outline = new Path2D.Double();
        outline.moveTo(left, m.bottomAltitude);
        outline.lineTo(left, m.getGroundAt(left));
        if (m.groundLine != null)
        {
            m.groundLine.stream().filter(p -> p[0] > left && p[0] < right).forEach(p -> outline.lineTo(p[0], p[1]));
        }
        outline.lineTo(right, m.getGroundAt(right));
        outline.lineTo(right, m.bottomAltitude);
        outline.closePath();
        Area earth = new Area(outline);
        for (double[] aDig : m.digs)
        {
            earth.subtract(new Area(new Rectangle2D.Double(aDig[0], aDig[2], aDig[1] - aDig[0], 2 * FAR)));
        }
        return earth;
    }

    /**
     * @return what its drawing depends on
     */
    Object getDrawingKey()
    {
        getModel();
        return this.modelKey + getLocationOnGraph();
    }

    /**
     * @param point a point of the drawing
     * @return the level cut there, or the roofs if the point lies in a roof or above; null beside the building
     */
    PlanSheet findPlan(Point2D point)
    {
        Model m = getModel();
        if (m == null)
        {
            return null;
        }
        double t = point.getX() - toX(m, 0);
        double altitude = toY(m, 0) - point.getY();
        // The roofs cut hide nothing, their slopes seen from outside lie upon the attic
        for (Map.Entry<PlanSheet, Area> aStorey : m.storeys.entrySet())
        {
            if (aStorey.getValue().contains(t, altitude))
            {
                return aStorey.getKey();
            }
        }
        return m.elevation.getOutline().contains(t, altitude) || m.inside.contains(t, altitude)
                ? altitude < m.groundAltitude ? null : ((PlanSection) getGraph()).getBuilding().getRoofs() : null;
    }

    /**
     * @return what the building takes in the drawing, without what is written around it
     */
    Rectangle2D getFrameBounds()
    {
        Model m = getModel();
        if (m == null)
        {
            return getBounds();
        }
        double room = FRAME_ROOM * m.extent.getWidth();
        return new Rectangle2D.Double(toX(m, m.extent.getMinX()) - room, toY(m, m.extent.getMaxY()) - 10, m.extent.getWidth() + 2 * room,
                m.extent.getHeight() + 20);
    }

    /**
     * @return how high the middle of what is made from a plan is drawn, not a number if it isn't
     */
    double getStoreyMiddle(PlanSheet plan)
    {
        Model m = getModel();
        if (m == null)
        {
            return Double.NaN;
        }
        if (plan instanceof PlanSite)
        {
            return Double.NaN; // around the building
        }
        if (plan instanceof PlanLevel)
        {
            return toY(m, ((PlanLevel) plan).getElevation() + ((PlanLevel) plan).getStructureHeight() / 2.0);
        }
        return toY(m, Double.isNaN(m.ridge) ? m.extent.getMaxY() : (m.ridge + m.eaves) / 2);
    }

    /**
     * Draws the building alone in a small frame, with lines thick enough to be seen there
     *
     * @param plan told from the others by its color, null for none
     */
    void drawInFrame(Graphics2D g2, double scale, PlanSheet plan)
    {
        Model m = getModel();
        if (m == null)
        {
            return;
        }
        this.isInFrame = true;
        this.lineScale = Math.max(1, FRAME_LINES / scale);
        try
        {
            draw(g2);
            if (plan != null && m.levelMarks.size() > 1 && m.storeys.containsKey(plan))
            {
                Area storey = new Area(m.storeys.get(plan));
                if (plan instanceof PlanRoofs)
                {
                    m.elevation.getParts().stream().filter(aPart -> aPart.isSlope).forEach(aPart -> storey.add(aPart.shape));
                }
                g2.setColor(new Color(PlanDrawing.VIOLET.getRed(), PlanDrawing.VIOLET.getGreen(), PlanDrawing.VIOLET.getBlue(), HIGHLIGHT_ALPHA));
                g2.fill(storey.createTransformedArea(getToGraph(m)));
            }
        }
        finally
        {
            this.isInFrame = false;
            this.lineScale = 1;
        }
    }

    private AffineTransform getToGraph(Model m)
    {
        return new AffineTransform(1, 0, 0, -1, toX(m, 0), toY(m, 0));
    }

    private BasicStroke createStroke(double width)
    {
        return new BasicStroke((float) (width * this.lineScale), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    }

    private static final int HIGHLIGHT_ALPHA = 80;

    /** Beside the building in a small frame, compared with its width */
    private static final double FRAME_ROOM = 0.05;

    /** Thickness of the lines in a small frame, compared with those of the full size */
    private static final double FRAME_LINES = 0.55;

    private double toX(Model m, double t)
    {
        if (this.heldStart != null)
        {
            SectionLine line = ((PlanSection) getGraph()).getLine();
            double shift = line == null ? 0 : (line.start().getX() - this.heldStart.getX()) * line.getDirection().getX()
                    + (line.start().getY() - this.heldStart.getY()) * line.getDirection().getY();
            return this.heldOrigin.getX() + shift + t;
        }
        return getLocationOnGraph().getX() + MARGIN_X - m.left + t;
    }

    private double toY(Model m, double altitude)
    {
        if (this.heldStart != null)
        {
            return this.heldOrigin.getY() - altitude;
        }
        return getLocationOnGraph().getY() + MARGIN_TOP + (m.topAltitude - altitude);
    }

    /**
     * @param isHeld true while an element is dragged on the section: what doesn't move then stays where it is, even if the building
     *            gets larger or higher
     */
    void setHeld(boolean isHeld)
    {
        this.heldStart = null;
        SectionLine line = ((PlanSection) getGraph()).getLine();
        if (isHeld && line != null)
        {
            this.heldOrigin = toGraphPoint(0, 0);
            this.heldStart = line.start();
        }
    }

    @Override
    public Rectangle2D getBounds()
    {
        Point2D location = getLocation();
        Model m = getModel();
        if (m == null)
        {
            return new Rectangle2D.Double(location.getX(), location.getY(), EMPTY_WIDTH, EMPTY_HEIGHT);
        }
        double width = Math.ceil((MARGIN_X - m.left + m.right + MARGIN_RIGHT) / 10) * 10;
        double height = Math.ceil((MARGIN_TOP + m.topAltitude - m.bottomAltitude + MARGIN_BOTTOM) / 10) * 10;
        // Wherever it is drawn while something is dragged on it
        double room = this.heldStart == null ? 0 : HELD_ROOM;
        return new Rectangle2D.Double(location.getX() - room, location.getY() - room, width + 2 * room, height + 2 * room);
    }

    @Override
    public boolean addConnection(IEdge e)
    {
        return false;
    }

    @Override
    public List<INode> getContainedNodes()
    {
        List<INode> contained = new ArrayList<INode>();
        IGraph graph = getGraph();
        if (graph == null)
        {
            return contained;
        }
        Rectangle2D bounds = getBoundsOnGraph();
        for (INode aNode : graph.getAllNodes())
        {
            if (aNode != this && aNode.getParent() == null
                    && bounds.contains(boundsOnGraph(aNode)))
            {
                contained.add(aNode);
            }
        }
        return contained;
    }

    private Rectangle2D getBoundsOnGraph()
    {
        return boundsOnGraph(this);
    }

    private Rectangle2D boundsOnGraph(INode node)
    {
        Rectangle2D bounds = node.getBounds();
        Point2D location = node.getLocationOnGraph();
        return new Rectangle2D.Double(location.getX(), location.getY(), bounds.getWidth(), bounds.getHeight());
    }

    @Override
    public double getArea()
    {
        Rectangle2D bounds = getBounds();
        return bounds.getWidth() * bounds.getHeight();
    }

    @Override
    public void draw(Graphics2D g2)
    {
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        Rectangle2D bounds = getBoundsOnGraph();
        Model m = getModel();
        if (m == null)
        {
            g2.setColor(PlanDrawing.THIN);
            g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 6, 4 }, 0));
            g2.draw(bounds);
            drawText(g2, getGraph() instanceof PlanSection ? ((PlanSection) getGraph()).getEmptyText() : "", 14, false,
                    new Point2D.Double(bounds.getCenterX(), bounds.getCenterY()), 0, PlanDrawing.THIN);
        }
        else if (isFacade())
        {
            drawFacade(g2, m);
        }
        else
        {
            drawSection(g2, m);
        }
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    private void drawSection(Graphics2D g2, Model m)
    {
        drawGround(g2, m);
        drawSilhouette(g2, m);
        drawStepsBeyond(g2, m);
        Area[] areas = new Area[FRAME + 1];
        for (int i = 0; i < areas.length; i++)
        {
            areas[i] = new Area();
        }
        AffineTransform toGraph = getToGraph(m);
        List<Area> joinery = new ArrayList<Area>();
        for (Piece aPiece : m.pieces)
        {
            Area shape = aPiece.shape.createTransformedArea(toGraph);
            if (aPiece.kind == JOINERY)
            {
                joinery.add(shape);
            }
            areas[aPiece.kind].add(shape);
        }
        Area blocks = areas[BLOCK];
        Area insulation = areas[INSULATION];
        Area partitions = areas[PARTITION];
        Area roof = areas[ROOF];
        Area concrete = areas[SLAB];
        concrete.add(areas[FOOTING]);
        concrete.add(areas[STAIRS]);
        concrete.subtract(blocks);
        concrete.subtract(insulation);
        Area ceiling = areas[CEILING];
        for (Area anOther : new Area[] { blocks, insulation, concrete, roof, areas[FLAT_ROOF] })
        {
            ceiling.subtract(anOther);
        }
        Area all = new Area(blocks);
        all.add(insulation);
        all.add(partitions);
        all.add(concrete);
        g2.setColor(Color.WHITE);
        g2.fill(all);
        g2.setColor(PlanDrawing.CONCRETE);
        g2.fill(concrete);
        g2.setColor(PlanDrawing.INSULATION);
        g2.fill(insulation);
        g2.fill(ceiling);
        g2.setColor(PlanDrawing.PARTITION);
        g2.fill(partitions);
        PlanDrawing.hatch(g2, blocks, 6 * this.lineScale, PlanDrawing.INK, (float) (0.6 * this.lineScale));
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(createStroke(0.6));
        g2.draw(insulation);
        g2.draw(ceiling);
        Area boards = areas[BOARD];
        boards.subtract(all);
        g2.setColor(Color.WHITE);
        g2.fill(boards);
        g2.setColor(PlanDrawing.INK);
        g2.draw(boards);
        g2.draw(concrete);
        g2.setStroke(createStroke(1.4));
        g2.draw(all);
        g2.setStroke(createStroke(0.8));
        for (List<Point2D> aBox : PlanGeometry.getLoops(areas[ROLLER_BOX]))
        {
            Rectangle2D r = PlanGeometry.toPath(aBox).getBounds2D();
            double size = Math.min(r.getWidth(), r.getHeight()) * 0.7;
            g2.setColor(Color.WHITE);
            g2.fill(r);
            g2.setColor(PlanDrawing.INK);
            g2.draw(r);
            g2.draw(new Ellipse2D.Double(r.getCenterX() - size / 2, r.getCenterY() - size / 2, size, size));
        }
        // The joinery cut: its frame and its glass
        for (Area aJoinery : joinery)
        {
            Rectangle2D r = aJoinery.getBounds2D();
            g2.draw(aJoinery);
            Area frame = new Area(areas[FRAME]);
            frame.intersect(aJoinery);
            if (!frame.isEmpty())
            {
                r = frame.getBounds2D();
                g2.draw(frame);
                g2.draw(new Line2D.Double(r.getCenterX(), r.getY(), r.getCenterX(), r.getMaxY()));
                continue;
            }
            g2.draw(new Line2D.Double(r.getCenterX() - 1.5, r.getY(), r.getCenterX() - 1.5, r.getMaxY()));
            g2.draw(new Line2D.Double(r.getCenterX() + 1.5, r.getY(), r.getCenterX() + 1.5, r.getMaxY()));
        }
        drawRoofs(g2, m, roof, areas[FLAT_ROOF], areas[SKYLIGHT], areas[CHIMNEY]);
        if (this.isInFrame)
        {
            return;
        }
        drawLimits(g2, m);
        drawCoverings(g2, m);
        drawLevelMarks(g2, m);
        List<Rectangle2D> taken = getTakenPlaces(m);
        drawRoomHeights(g2, m, taken);
        drawAtticHeights(g2, m);
        drawRoomNames(g2, m, taken);
        double y = drawWidths(g2, m);
        drawHeights(g2, m);
        PlanSection section = (PlanSection) getGraph();
        String title = PlanDrawing.getString(section.isLengthwise() ? "plan.section.lengthwise.title" : "plan.section.across.title")
                + " \u2013 " + section.getSideText();
        drawText(g2, title, 20, true, new Point2D.Double((toX(m, m.width[0]) + toX(m, m.width[1])) / 2, y + 34), 0, PlanDrawing.INK);
    }

    /**
     * Draws the outside of the building seen from a side, with its tiles and its openings, then its heights, its widths and what it is
     * made of
     */
    private void drawFacade(Graphics2D g2, Model m)
    {
        drawGround(g2, m);
        AffineTransform toGraph = getToGraph(m);
        Shape clip = g2.getClip();
        clipAboveGround(g2, m);
        for (SectionElevation.Seen aFace : m.elevation.getSeenFaces())
        {
            drawSeenFace(g2, m, aFace);
        }
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(createStroke(1));
        for (SectionElevation.Part aPart : m.elevation.getParts())
        {
            g2.draw(getOutlineAboveGround(aPart.shape.createTransformedArea(toGraph), toY(m, m.groundAltitude)));
        }
        drawRails(g2, m);
        g2.setClip(clip);
        if (this.isInFrame)
        {
            return;
        }
        drawLimits(g2, m);
        drawRidgeMarks(g2, m);
        IBuilding building = ((PlanSection) getGraph()).getBuilding();
        for (PlanLevel aLevel : building.getLevels())
        {
            if (aLevel.getElevation() > m.groundAltitude - 1)
            {
                String name = aLevel.getName().isEmpty() ? "" : aLevel.getName() + " ";
                drawMark(g2, getLevelMarkX(m, aLevel.getElevation()), toY(m, aLevel.getElevation()), name + formatAltitude(aLevel.getElevation()),
                        formatNgf(aLevel.getElevation()));
            }
        }
        double y = drawWidths(g2, m);
        drawHeights(g2, m);
        double middle = (toX(m, m.width[0]) + toX(m, m.width[1])) / 2;
        drawText(g2, ((PlanSection) getGraph()).getTitle(), 20, true, new Point2D.Double(middle, y + 34), 0, PlanDrawing.INK);
        drawText(g2, getMaterials(m), 12, false, new Point2D.Double(middle, y + 34 + 24 * this.textScale), 0, PlanDrawing.INK);
    }

    /**
     * @return what the roofs seen are covered with, with their pitches, and the walls
     */
    private String getMaterials(Model m)
    {
        Map<String, TreeSet<String>> roofs = new LinkedHashMap<String, TreeSet<String>>();
        TreeSet<String> walls = new TreeSet<String>();
        for (SectionElevation.Seen aFace : m.elevation.getSeenFaces())
        {
            if (aFace.face().isWall())
            {
                walls.add(aFace.face().getCovering().getName());
            }
            else if (aFace.face().getCovering() != null && aFace.face().getNormal()[2] < 0.999)
            {
                double[] normal = aFace.face().getNormal();
                roofs.computeIfAbsent(aFace.face().getCovering().getName(), aName -> new TreeSet<String>())
                        .add(PlanDrawing.formatPitch(Math.hypot(normal[0], normal[1]) / normal[2]));
            }
        }
        List<String> texts = new ArrayList<String>();
        roofs.forEach((aName, pitches) -> texts.add(aName + " " + String.join(", ", pitches)));
        List<String> materials = new ArrayList<String>();
        if (!texts.isEmpty())
        {
            materials.add(PlanDrawing.getString("plan.facade.roofs") + " : " + String.join(" ; ", texts));
        }
        if (!walls.isEmpty())
        {
            materials.add(PlanDrawing.getString("plan.facade.walls") + " : " + String.join(", ", walls));
        }
        return String.join("   -   ", materials);
    }

    /**
     * Draws what is seen of a face, with its tiles, or its windows and doors
     */
    private void drawSeenFace(Graphics2D g2, Model m, SectionElevation.Seen seen)
    {
        AffineTransform toGraph = getToGraph(m);
        VolumeFace face = seen.face();
        Area shape = seen.shape().createTransformedArea(toGraph);
        g2.setColor(face.getColor());
        g2.fill(shape);
        // The seam between two parts of a wall or a slope leaves no hairline
        g2.setStroke(createStroke(0.8));
        g2.draw(shape);
        if (face.getDecals().isEmpty() && face.getCovering() == null)
        {
            return;
        }
        Shape oldClip = g2.getClip();
        g2.clip(shape);
        if (face.getCovering() != null)
        {
            // The rows of a low slope are near each other, seen from the side
            double steepness = Math.max(MIN_STEEPNESS, Math.hypot(face.getNormal()[0], face.getNormal()[1]));
            Path2D.Double tiles = new Path2D.Double();
            for (double[][] aLine : face.getTiles(face.getCovering().getDetail(PlanDrawing.getScale(g2) * steepness)))
            {
                tiles.append(new Line2D.Double(m.elevation.toPoint(aLine[0]), m.elevation.toPoint(aLine[1])), false);
            }
            g2.setColor(face.getCovering().getLineColor());
            g2.setStroke(createStroke(0.6));
            g2.draw(toGraph.createTransformedShape(tiles));
        }
        for (VolumeFace aDecal : face.getDecals())
        {
            drawPanel(g2, m, aDecal, toGraph);
        }
        g2.setClip(oldClip);
    }

    /**
     * Draws a part of a window or of a door, or a hole of the wall with what is seen through it
     */
    private void drawPanel(Graphics2D g2, Model m, VolumeFace face, AffineTransform toGraph)
    {
        Shape panel = toGraph.createTransformedShape(m.elevation.toPath(face));
        g2.setColor(face.getColor());
        g2.fill(panel);
        if (!face.getInside().isEmpty())
        {
            Shape oldClip = g2.getClip();
            g2.clip(panel);
            for (VolumeFace aFace : face.getInside())
            {
                if (m.elevation.isFacing(aFace))
                {
                    drawPanel(g2, m, aFace, toGraph);
                }
            }
            g2.setClip(oldClip);
        }
        Path2D.Double inner = new Path2D.Double();
        Path2D.Double outline = new Path2D.Double();
        int size = face.getPoints().size();
        for (int i = 0; i < size; i++)
        {
            (face.isOutlined(i) ? outline : inner).append(new Line2D.Double(m.elevation.toPoint(face.getPoints().get(i)),
                    m.elevation.toPoint(face.getPoints().get((i + 1) % size))), false);
        }
        g2.setStroke(createStroke(0.8));
        g2.draw(toGraph.createTransformedShape(inner));
        g2.setColor(PlanDrawing.INK);
        g2.draw(toGraph.createTransformedShape(outline));
    }

    /**
     * What comes out of the part cut: the volumes seen around it, pale
     */
    private void drawSilhouette(Graphics2D g2, Model m)
    {
        AffineTransform toGraph = getToGraph(m);
        Shape clip = g2.getClip();
        clipAboveGround(g2, m);
        for (SectionElevation.Part aPart : m.elevation.getParts())
        {
            Area shape = new Area(aPart.shape);
            shape.subtract(m.cut);
            g2.setColor(mixWithWhite(aPart.color, aPart.isSlope ? 0.5 : 0.75));
            g2.fill(shape.createTransformedArea(toGraph));
            g2.setColor(BEYOND_LINE);
            g2.setStroke(createStroke(0.8));
            g2.draw(getOutlineAboveGround(shape.createTransformedArea(toGraph), toY(m, m.groundAltitude)));
        }
        drawRails(g2, m);
        g2.setClip(clip);
    }

    /**
     * What stands behind a sloping ground is hidden by it
     */
    private void clipAboveGround(Graphics2D g2, Model m)
    {
        if (m.groundLine != null)
        {
            g2.clip(getGroundPath(m, toY(m, m.topAltitude) - FAR));
        }
    }

    /**
     * @return what lies between a sloping ground and a line of the drawing, above or below it
     */
    private Path2D getGroundPath(Model m, double y)
    {
        Path2D.Double path = new Path2D.Double();
        List<double[]> line = m.groundLine;
        path.moveTo(toX(m, line.get(0)[0]) - FAR, y);
        path.lineTo(toX(m, line.get(0)[0]) - FAR, toY(m, line.get(0)[1]));
        line.forEach(p -> path.lineTo(toX(m, p[0]), toY(m, p[1])));
        double[] last = line.get(line.size() - 1);
        path.lineTo(toX(m, last[0]) + FAR, toY(m, last[1]));
        path.lineTo(toX(m, last[0]) + FAR, y);
        path.closePath();
        return path;
    }

    /**
     * The earth below a sloping ground, dug out inside the building, with the levels of its ends
     */
    private void drawSlopingGround(Graphics2D g2, Model m, double left, double right)
    {
        double bottom = toY(m, m.bottomAltitude);
        Area earth = new Area(getGroundPath(m, bottom));
        earth.intersect(new Area(new Rectangle2D.Double(left, toY(m, m.topAltitude) - FAR, right - left, bottom - toY(m, m.topAltitude) + FAR)));
        for (double[] aDig : m.footprint.isEmpty() ? List.<double[]> of() : m.digs)
        {
            double x = toX(m, aDig[0]);
            double floor = toY(m, aDig[2]);
            earth.subtract(new Area(new Rectangle2D.Double(x, floor - FAR, aDig[1] - aDig[0], FAR)));
            earth.add(new Area(new Rectangle2D.Double(x, floor, aDig[1] - aDig[0], Math.max(0, bottom - floor))));
        }
        PlanDrawing.hatch(g2, earth, 10 * this.lineScale, PlanDrawing.THIN, (float) (0.5 * this.lineScale));
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(createStroke(1.6));
        Path2D.Double line = new Path2D.Double();
        double from = left;
        for (double[] aRange : m.footprint)
        {
            addGroundLine(line, m, from, toX(m, aRange[0]));
            from = toX(m, aRange[1]);
        }
        addGroundLine(line, m, from, right);
        g2.draw(line);
        if (this.isInFrame)
        {
            return;
        }
        // At the boundaries when they are seen, else at the ends of the drawing
        boolean isRoomLeft = !Double.isNaN(m.limits[0]) && m.width[0] - m.limits[0] > MARK_ROOM;
        boolean isRoomRight = !Double.isNaN(m.limits[1]) && m.limits[1] - m.width[1] > MARK_ROOM;
        double[] ends = { isRoomLeft ? toX(m, m.limits[0]) + 14 : left + 10, isRoomRight ? toX(m, m.limits[1]) - 110 : right - 110 };
        for (int i = 0; i < 2; i++)
        {
            double altitude = m.getGroundAt(ends[i] - toX(m, 0));
            if (i == 1 && !isRoomRight && Math.abs(altitude - m.getGroundAt(ends[0] - toX(m, 0))) < 1)
            {
                continue; // told on the left
            }
            drawMark(g2, ends[i], toY(m, altitude), PlanDrawing.getString("plan.section.ground") + " " + formatAltitude(altitude), formatNgf(altitude));
        }
    }

    private void addGroundLine(Path2D line, Model m, double from, double to)
    {
        if (to <= from)
        {
            return;
        }
        double origin = toX(m, 0);
        line.moveTo(from, toY(m, m.getGroundAt(from - origin)));
        for (double[] aPoint : m.groundLine)
        {
            double x = origin + aPoint[0];
            if (x > from && x < to)
            {
                line.lineTo(x, toY(m, aPoint[1]));
            }
        }
        line.lineTo(to, toY(m, m.getGroundAt(to - origin)));
    }

    private void drawStepsBeyond(Graphics2D g2, Model m)
    {
        AffineTransform toGraph = getToGraph(m);
        g2.setStroke(createStroke(0.8));
        for (Path2D aStep : m.steps)
        {
            Shape shape = toGraph.createTransformedShape(aStep);
            g2.setColor(STEP_FILL);
            g2.fill(shape);
            g2.setColor(STEP_LINE);
            g2.draw(shape);
        }
        for (Rectangle2D aRail : m.innerRails)
        {
            drawInnerRail(g2, m, aRail);
        }
    }

    private void drawInnerRail(Graphics2D g2, Model m, Rectangle2D rail)
    {
        AffineTransform toGraph = getToGraph(m);
        g2.setColor(RAIL_FILL);
        g2.fill(toGraph.createTransformedShape(rail));
        g2.setColor(STEP_LINE);
        g2.draw(toGraph.createTransformedShape(rail));
        int bars = (int) Math.round(rail.getWidth() / RAIL_BARS);
        for (int i = 1; i < bars && !this.isInFrame; i++)
        {
            double t = rail.getMinX() + rail.getWidth() * i / bars;
            g2.draw(toGraph.createTransformedShape(new Line2D.Double(t, rail.getMinY(), t, rail.getMaxY())));
        }
    }

    /**
     * The guard rails of the terraces, balconies and steps, before all the rest
     */
    private void drawRails(Graphics2D g2, Model m)
    {
        AffineTransform toGraph = getToGraph(m);
        for (SectionElevation.Rail aRail : m.elevation.getRails())
        {
            Area seen = new Area(aRail.shape());
            seen.subtract(m.cut);
            if (seen.isEmpty())
            {
                continue;
            }
            Shape shape = toGraph.createTransformedShape(seen);
            g2.setColor(RAIL_FILL);
            g2.fill(shape);
            if (!this.isInFrame)
            {
                Shape oldClip = g2.getClip();
                g2.clip(shape);
                g2.setColor(PlanDrawing.THIN);
                aRail.bars().forEach(aBar -> g2.fill(toGraph.createTransformedShape(aBar)));
                g2.setClip(oldClip);
            }
            g2.setColor(isFacade() ? PlanDrawing.INK : BEYOND_LINE);
            g2.setStroke(createStroke(1));
            g2.draw(shape);
        }
    }

    private Color mixWithWhite(Color color, double share)
    {
        return new Color((int) (255 - (255 - color.getRed()) * share), (int) (255 - (255 - color.getGreen()) * share),
                (int) (255 - (255 - color.getBlue()) * share));
    }

    /**
     * @return the outline of what is seen from outside, but the line where it meets the ground: it would go through the basement
     */
    private Path2D getOutlineAboveGround(Area shape, double groundY)
    {
        Path2D.Double outline = new Path2D.Double();
        for (List<Point2D> aLoop : PlanGeometry.getLoops(shape))
        {
            for (int i = 0; i < aLoop.size(); i++)
            {
                Point2D p = aLoop.get(i);
                Point2D q = aLoop.get((i + 1) % aLoop.size());
                if (Math.abs(p.getY() - groundY) > 1 || Math.abs(q.getY() - groundY) > 1)
                {
                    outline.moveTo(p.getX(), p.getY());
                    outline.lineTo(q.getX(), q.getY());
                }
            }
        }
        return outline;
    }

    /**
     * @return where nothing should be written: the openings, the stairs and the partitions, in the section
     */
    private List<Rectangle2D> getTakenPlaces(Model m)
    {
        List<Rectangle2D> taken = new ArrayList<Rectangle2D>();
        m.steps.forEach(aStep -> taken.add(aStep.getBounds2D()));
        for (Piece aPiece : m.pieces)
        {
            if (aPiece.kind == PARTITION || aPiece.kind == JOINERY)
            {
                taken.add(aPiece.shape.getBounds2D());
            }
        }
        return taken;
    }

    /**
     * @return the middle, nearest to the one wanted, of a free place between two distances; not a number if there is none
     */
    private double findFreeMiddle(List<Rectangle2D> taken, double from, double to, double wanted, double width, double bottom, double height)
    {
        for (double distance = 0; distance < to - from; distance += 10)
        {
            for (double aMiddle : new double[] { wanted + distance, wanted - distance })
            {
                Rectangle2D place = new Rectangle2D.Double(aMiddle - width / 2, bottom, width, height);
                if (place.getMinX() >= from + 3 && place.getMaxX() <= to - 3 && taken.stream().noneMatch(another -> another.intersects(place)))
                {
                    return aMiddle;
                }
            }
        }
        return Double.NaN;
    }

    private void drawRoomNames(Graphics2D g2, Model m, List<Rectangle2D> taken)
    {
        for (Object[] aRoom : m.roomNames)
        {
            String name = (String) aRoom[0];
            double floor = (Double) aRoom[2];
            int ceiling = (Integer) aRoom[3];
            double width = getTextWidth(name, 13, false) + 8;
            // At half the height, else below the windows, else above them
            for (double anAltitude : new double[] { Math.min(ceiling / 2.0, 110), 55, ceiling - 18 })
            {
                double middle = findFreeMiddle(taken, (Double) aRoom[4], (Double) aRoom[5], (Double) aRoom[1], width, floor + anAltitude - 9, 18);
                if (!Double.isNaN(middle) && !name.isEmpty())
                {
                    drawText(g2, name, 13, false, new Point2D.Double(toX(m, middle), toY(m, floor + anAltitude)), 0, PlanDrawing.THIN);
                    break;
                }
            }
        }
    }

    /**
     * Draws the horizontal dimensions below the drawing: the volumes, the whole width
     *
     * @return where the last one is drawn
     */
    private double drawWidths(Graphics2D g2, Model m)
    {
        double y = toY(m, m.bottomAltitude) + 34;
        IBuilding building = ((PlanSection) getGraph()).getBuilding();
        PlanLevel ground = building.getLevels().stream().filter(aLevel -> building.getLevelNumber(aLevel) == 0).findFirst().orElse(null);
        TreeSet<Double> volumes = new TreeSet<Double>();
        for (SectionElevation.Part aPart : m.elevation.getParts())
        {
            if (!aPart.isSlope && aPart.plans.containsKey(ground))
            {
                Rectangle2D r = aPart.plans.get(ground).getBounds2D();
                volumes.add(r.getMinX());
                volumes.add(r.getMaxX());
            }
        }
        if (!volumes.isEmpty())
        {
            for (SectionElevation.Part aPart : m.elevation.getParts())
            {
                // How far the terraces and balconies go beyond the walls
                Rectangle2D r = aPart.isOutsideWalls ? aPart.whole.getBounds2D() : null;
                if (r != null && r.getMinX() < m.width[0] - 1)
                {
                    volumes.add(r.getMinX());
                    volumes.add(m.width[0]);
                }
                if (r != null && r.getMaxX() > m.width[1] + 1)
                {
                    volumes.add(r.getMaxX());
                    volumes.add(m.width[1]);
                }
            }
            if (removeClose(volumes).size() > 2)
            {
                drawChain(g2, m, volumes, y, "volumes");
                y += CHAIN_GAP;
            }
        }
        TreeSet<Double> whole = new TreeSet<Double>(List.of(m.width[0], m.width[1]));
        for (int i = 0; i < 2; i++)
        {
            // How far the building stands from the ends of the plot
            if (Math.abs(m.limits[i] - m.width[i]) >= PlanSite.MIN_DISTANCE)
            {
                whole.add(m.limits[i]);
            }
        }
        drawChain(g2, m, whole, y, "whole");
        return y;
    }

    private List<Double> removeClose(TreeSet<Double> values)
    {
        List<Double> kept = new ArrayList<Double>();
        for (double aValue : values)
        {
            if (kept.isEmpty() || aValue - kept.get(kept.size() - 1) > 1)
            {
                kept.add(aValue);
            }
        }
        return kept;
    }

    private void drawChain(Graphics2D g2, Model m, TreeSet<Double> values, double y, String row)
    {
        List<Double> places = removeClose(values);
        boolean isBelow = false;
        for (int i = 0; i + 1 < places.size(); i++)
        {
            double from = toX(m, places.get(i));
            double to = toX(m, places.get(i + 1));
            String text = PlanDrawing.formatCentimeters(to - from);
            // Numbers wider than what they measure, side by side, go above and below in turn
            isBelow = getTextWidth(text, 12, false) > to - from - 6 && !isBelow;
            // The width of the building keeps its name, whether the ends of the plot are told beside it or not
            boolean isBuilding = "whole".equals(row) && Math.abs(places.get(i) - m.width[0]) <= 1 && Math.abs(places.get(i + 1) - m.width[1]) <= 1;
            String name = isBuilding ? "building" : row + i;
            Color ink = getInk(g2, row, name, new Point2D.Double(from, y), new Point2D.Double(to, y));
            if (ink != null)
            {
                PlanDrawing.drawDimensionLine(g2, new Point2D.Double(from, y), new Point2D.Double(to, y), 0, ink);
                drawText(g2, text, 12, false, new Point2D.Double((from + to) / 2, isBelow ? y + 12 : y - 10), 0, ink);
            }
        }
    }

    /**
     * @param row the line the dimension is written on with others, null if it is alone
     * @param key tells it from the others of this drawing
     * @return the color it is drawn with, null if it isn't drawn
     */
    private Color getInk(Graphics2D g2, String row, String key, Point2D from, Point2D to)
    {
        PlanSection section = (PlanSection) getGraph();
        // Cut the other way, the section has other dimensions
        String way = section instanceof PlanFacade ? "" : section.isLengthwise() ? "lengthwise:" : "across:";
        return section.getDimensionStyles().getInk(g2, row == null ? null : way + row, way + key, from, to);
    }

    /**
     * Draws the heights of the building at the right: from the natural ground to the eaves, to the ridge
     */
    private void drawHeights(Graphics2D g2, Model m)
    {
        double x = toX(m, m.right) + 105;
        double top = Double.isNaN(m.ridge) ? m.extent.getMaxY() : m.ridge;
        if (!Double.isNaN(m.ridge) && !m.isFlat && m.eaves - m.groundAltitude > 20 && m.ridge - m.eaves > 20)
        {
            drawHeight(g2, m, x, m.groundAltitude, m.eaves, "", 12, "heights", "eaves");
            drawHeight(g2, m, x, m.eaves, m.ridge, "", 12, "heights", "ridge");
            x += 45;
        }
        if (top - m.groundAltitude > 20)
        {
            drawHeight(g2, m, x, m.groundAltitude, top, "", 12, null, "height");
        }
    }

    private void drawRoofs(Graphics2D g2, Model m, Area roof, Area flatRoof, Area skylights, Area chimneys)
    {
        g2.setColor(RoofNode.ROOF_FILL);
        g2.fill(roof);
        g2.setColor(RoofCovering.TERRACE.getColor());
        g2.fill(flatRoof);
        g2.setColor(RoofElementNode.MASONRY);
        g2.fill(chimneys);
        PlanDrawing.hatch(g2, chimneys, 6 * this.lineScale, PlanDrawing.INK, (float) (0.5 * this.lineScale));
        g2.setColor(RoofElementNode.GLASS);
        g2.fill(skylights);
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(createStroke(1.4));
        g2.draw(roof);
        g2.draw(flatRoof);
        g2.draw(chimneys);
        g2.draw(skylights);
        if (this.isInFrame)
        {
            return;
        }
        for (double[] aMark : m.lowMarks)
        {
            // Where the roof is 1.80 m high
            g2.setColor(PlanDrawing.THIN);
            g2.setStroke(new BasicStroke(0.9f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 5, 4 }, 0));
            double x = toX(m, aMark[0]);
            double middle = toY(m, aMark[1] + RoofModel.LIVING_HEIGHT / 2);
            g2.draw(new Line2D.Double(x, toY(m, aMark[1]), x, toY(m, aMark[1] + RoofModel.LIVING_HEIGHT)));
            drawText(g2, "1,80", 11, false, new Point2D.Double(x - 8, middle), -Math.PI / 2, PlanDrawing.THIN);
        }
        drawRidgeMarks(g2, m);
    }

    /**
     * The altitudes of the ridge and of the eaves, at the right
     */
    private void drawRidgeMarks(Graphics2D g2, Model m)
    {
        List<Double> drawn = new ArrayList<Double>();
        for (RoofModel.Heights aRoof : m.roofs)
        {
            drawRoofMark(g2, m, aRoof.ridge(), aRoof.isFlat() ? "plan.property.roofparapet" : "plan.section.ridge", drawn);
            drawRoofMark(g2, m, aRoof.eaves(), aRoof.isFlat() ? "plan.sheet.roofs" : "plan.section.eaves", drawn);
        }
    }

    /**
     * Draws the altitude of a roof, unless it would lie upon one already drawn: the highest roofs come first
     */
    private void drawRoofMark(Graphics2D g2, Model m, double altitude, String nameKey, List<Double> drawn)
    {
        if (drawn.stream().noneMatch(another -> Math.abs(another - altitude) < MARK_HEIGHT))
        {
            drawn.add(altitude);
            drawMark(g2, toX(m, m.right) + 195, toY(m, altitude), PlanDrawing.getString(nameKey) + " " + formatAltitude(altitude),
                    formatNgf(altitude));
        }
    }

    /**
     * What covers each slope, written along it, off the chimneys and dormers standing there
     */
    private void drawCoverings(Graphics2D g2, Model m)
    {
        AffineTransform toGraph = getToGraph(m);
        List<Area> obstacles = new ArrayList<Area>();
        for (SectionElevation.Part aPart : m.elevation.getParts())
        {
            obstacles.add(aPart.shape.createTransformedArea(toGraph));
        }
        for (Object[] aCovering : m.coverings)
        {
            Point2D p = new Point2D.Double(toX(m, ((Point2D) aCovering[0]).getX()), toY(m, ((Point2D) aCovering[0]).getY()));
            Point2D q = new Point2D.Double(toX(m, ((Point2D) aCovering[1]).getX()), toY(m, ((Point2D) aCovering[1]).getY()));
            String text = (String) aCovering[2];
            double length = p.distance(q);
            double width = getTextWidth(text, 12, false);
            if (width >= length - 20)
            {
                continue;
            }
            double angle = PlanDrawing.getReadableAngle(Math.atan2(q.getY() - p.getY(), q.getX() - p.getX()));
            Point2D place = null;
            double reach = (length - width - 20) / 2;
            for (double shift = 0; shift <= reach && place == null; shift += 10)
            {
                for (double aShift : new double[] { shift, -shift })
                {
                    double share = 0.5 + aShift / length;
                    Point2D center = new Point2D.Double(p.getX() + (q.getX() - p.getX()) * share + Math.sin(angle) * 11,
                            p.getY() + (q.getY() - p.getY()) * share - Math.cos(angle) * 11);
                    Shape box = PlanDrawing.getCenteredTextBox(text, 12, false, center, angle);
                    if (place == null && obstacles.stream().noneMatch(anObstacle -> isCrossed(box, anObstacle)))
                    {
                        place = center;
                    }
                }
            }
            if (place != null)
            {
                drawText(g2, text, 12, false, place, angle, PlanDrawing.INK);
            }
        }
    }

    /**
     * @return true if the outline of the area goes through the box
     */
    private boolean isCrossed(Shape box, Area area)
    {
        if (!area.getBounds2D().intersects(box.getBounds2D()))
        {
            return false;
        }
        Area common = new Area(box);
        common.intersect(area);
        if (common.isEmpty())
        {
            return false;
        }
        Area rest = new Area(box);
        rest.subtract(area);
        return !rest.isEmpty();
    }

    private void drawGround(Graphics2D g2, Model m)
    {
        double groundY = toY(m, m.groundAltitude);
        double left = toX(m, m.left - MARGIN_X + 40);
        double right = toX(m, m.right + MARGIN_X - 40);
        if (this.isInFrame)
        {
            Rectangle2D frame = getFrameBounds();
            left = frame.getMinX() - frame.getWidth();
            right = frame.getMaxX() + frame.getWidth();
        }
        if (m.groundLine != null)
        {
            drawSlopingGround(g2, m, left, right);
            return;
        }
        Area earth = new Area(new Rectangle2D.Double(left, groundY, right - left, toY(m, m.bottomAltitude) - groundY));
        if (!m.footprint.isEmpty())
        {
            // Inside the building the ground is dug out down to the crawl space or the lowest floor
            for (double[] aDig : m.digs)
            {
                Area part = new Area(new Rectangle2D.Double(toX(m, aDig[0]), Math.min(groundY, toY(m, aDig[2])), aDig[1] - aDig[0],
                        Math.abs(toY(m, aDig[2]) - groundY)));
                if (aDig[2] > m.groundAltitude)
                {
                    earth.add(part); // a floor higher than the ground around lies on its backfill
                }
                else
                {
                    earth.subtract(part);
                }
            }
        }
        PlanDrawing.hatch(g2, earth, 10 * this.lineScale, PlanDrawing.THIN, (float) (0.5 * this.lineScale));
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(createStroke(1.6));
        Path2D.Double groundLine = new Path2D.Double();
        double from = left;
        for (double[] aRange : m.footprint)
        {
            groundLine.moveTo(from, groundY);
            groundLine.lineTo(Math.max(from, toX(m, aRange[0])), groundY);
            from = toX(m, aRange[1]);
        }
        groundLine.moveTo(from, groundY);
        groundLine.lineTo(right, groundY);
        g2.draw(groundLine);
        if (this.isInFrame)
        {
            return;
        }
        drawMark(g2, left + 10, groundY, PlanDrawing.getString("plan.section.ground") + " " + formatAltitude(m.groundAltitude),
                formatNgf(m.groundAltitude));
    }

    /**
     * @return where the altitude of a level is told, at the left: beside the one of the ground when it would lie upon it
     */
    private double getLevelMarkX(Model m, double elevation)
    {
        double x = toX(m, m.left) - MARGIN_X + 50;
        return Math.abs(elevation - m.getGroundAt(x - toX(m, 0))) < MARK_HEIGHT * this.textScale ? x + BESIDE_MARK : x;
    }

    private void drawLevelMarks(Graphics2D g2, Model m)
    {
        double right = toX(m, m.right) + 60;
        for (int i = 0; i < m.levelMarks.size(); i++)
        {
            double[] aMark = m.levelMarks.get(i);
            double elevation = aMark[0];
            double ceiling = aMark[1];
            double crawl = aMark[2];
            double slab = aMark[3];
            String name = m.levelNames.get(i);
            IBuilding building = ((PlanSection) getGraph()).getBuilding();
            List<PlanLevel> levels = building.getLevels();
            String level = "level" + building.getLevelNumber(levels.get(levels.size() - m.levelMarks.size() + i)) + ":";
            String altitude = (name.isEmpty() ? "" : name + " ") + formatAltitude(elevation);
            drawMark(g2, getLevelMarkX(m, elevation), toY(m, elevation), altitude,
                    formatNgf(elevation));
            if (i + 1 < m.levelMarks.size() && m.levelMarks.get(i + 1)[0] - elevation - ceiling - aMark[4] > 1)
            {
                drawHeight(g2, m, right, elevation + ceiling + aMark[4], m.levelMarks.get(i + 1)[0], "", 12, "levels", level + "above"); // the floor above
            }
            if (i + 1 == m.levelMarks.size() && aMark[5] == 0 && !m.isFlat && m.eaves - elevation - ceiling - aMark[4] > 10)
            {
                drawHeight(g2, m, right, elevation + ceiling + aMark[4], m.eaves, "", 12, "levels", level + "eaves"); // up to the eaves
            }
            if (i == 0)
            {
                drawHeight(g2, m, right, elevation - slab, elevation, "", 12, "levels", level + "floor"); // the lowest floor
            }
            if (aMark[5] > 0)
            {
                // The heights of its rooms differ, they are told in them: here, from its floor to what carries the next one
                drawHeight(g2, m, right, elevation, elevation + ceiling + aMark[4], "", 12, "levels", level + "structure");
                continue;
            }
            // Ceiling height, technical space and crawl space, on the right
            drawHeight(g2, m, right, elevation, elevation + getReachedHeight(m, i, ceiling), PlanDrawing.getString("plan.level.hsp") + " ", 12,
                    "levels", level + "ceiling");
            if (aMark[4] > 0)
            {
                drawHeight(g2, m, right, elevation + ceiling, elevation + ceiling + aMark[4], "", 12, "levels", level + "technical");
            }
            if (crawl > 0)
            {
                double crawlTop = elevation - slab;
                Point2D from = new Point2D.Double(right, toY(m, crawlTop - crawl));
                Point2D to = new Point2D.Double(right, toY(m, crawlTop));
                Color ink = getInk(g2, "levels", level + "crawl", from, to);
                if (ink == null)
                {
                    continue;
                }
                PlanDrawing.drawDimensionLine(g2, from, to, 0, ink);
                drawText(g2, PlanDrawing.getString("plan.section.crawl") + " " + PlanDrawing.formatCentimeters(crawl),
                        11, false, new Point2D.Double(right + 12, toY(m, crawlTop - crawl / 2)), -Math.PI / 2, ink);
            }
        }
    }

    /**
     * @return the ceiling height of a level, or how high its highest room goes when the roof keeps all of them lower, or they have no
     *         ceiling below it
     */
    private double getReachedHeight(Model m, int level, double ceiling)
    {
        double highest = Double.NaN;
        for (Zone aZone : m.zones)
        {
            if (aZone.level == level)
            {
                double height = findHighest(m, aZone)[2] - aZone.floor;
                highest = Double.isNaN(highest) ? height : Math.max(highest, height);
            }
        }
        // Through a hole of the floor above, a room goes higher than its level
        return Double.isNaN(highest) || level + 1 < m.levelMarks.size() && highest > ceiling ? ceiling : highest;
    }

    /**
     * @return the altitude of what stops a height above the floor of a room, a ceiling, a floor or a roof; its ceiling if nothing does
     */
    private double getTop(Model m, Zone zone, double t)
    {
        double top = Double.MAX_VALUE;
        for (List<Point2D> aLoop : m.covers)
        {
            Point2D previous = aLoop.get(aLoop.size() - 1);
            for (Point2D aPoint : aLoop)
            {
                if (previous.getX() <= t != aPoint.getX() <= t)
                {
                    double altitude = previous.getY()
                            + (aPoint.getY() - previous.getY()) * (t - previous.getX()) / (aPoint.getX() - previous.getX());
                    top = altitude > zone.floor + 1 ? Math.min(top, altitude) : top;
                }
                previous = aPoint;
            }
        }
        return top == Double.MAX_VALUE ? getOpenTop(m, zone, t) : top;
    }

    /**
     * @return the ceiling of a room, or the one seen through the holes of the floors above it
     */
    private double getOpenTop(Model m, Zone zone, double t)
    {
        double top = zone.ceiling;
        for (int i = zone.level + 1; i < m.levelMarks.size(); i++)
        {
            int level = i;
            if (m.voids.stream().noneMatch(aVoid -> aVoid[2] == level && aVoid[0] <= t && t <= aVoid[1]))
            {
                break;
            }
            top = m.levelMarks.get(i)[0] + m.levelMarks.get(i)[1];
        }
        return top;
    }

    /**
     * @return where a room is the highest: from, to, and the altitude reached there
     */
    private double[] findHighest(Model m, Zone zone)
    {
        double[] highest = { zone.t1, zone.t2, -Double.MAX_VALUE };
        double from = zone.t1 + 5;
        int steps = (int) Math.max(1, Math.ceil((zone.t2 - zone.t1 - 10) / 5));
        for (int i = 0; i <= steps; i++)
        {
            double t = from + (zone.t2 - zone.t1 - 10) * i / steps;
            double top = getTop(m, zone, t);
            if (top > highest[2] + 0.5)
            {
                highest = new double[] { t, t, top };
            }
            else if (top > highest[2] - 0.5)
            {
                highest[1] = t;
            }
        }
        return highest;
    }

    /**
     * Draws the height between the ceiling and the ridge, under each roof cut
     */
    private void drawAtticHeights(Graphics2D g2, Model m)
    {
        int number = 0;
        for (List<Point2D> aLoop : PlanGeometry.getLoops(m.attics))
        {
            number++;
            double top = aLoop.stream().mapToDouble(Point2D::getY).max().getAsDouble();
            double bottom = aLoop.stream().mapToDouble(Point2D::getY).min().getAsDouble();
            double left = aLoop.stream().mapToDouble(Point2D::getX).min().getAsDouble();
            double right = aLoop.stream().mapToDouble(Point2D::getX).max().getAsDouble();
            double[] ridge = aLoop.stream().filter(aPoint -> aPoint.getY() > top - 0.5).mapToDouble(Point2D::getX).toArray();
            double t = (Arrays.stream(ridge).min().getAsDouble() + Arrays.stream(ridge).max().getAsDouble()) / 2;
            if (top - bottom >= MIN_ATTIC_HEIGHT && right - left >= MEASURED_WIDTH)
            {
                // Against a wall at the left, the number goes on the other side, never upon the wall
                drawHeight(g2, m, toX(m, t), bottom, top, "", t - left < 1 ? 12 : -12, null, "attic" + number);
                drawSpaceName(g2, m, "plan.section.attic", left, right, bottom + 14,
                        List.of(new Rectangle2D.Double(t - 22, bottom, 44, top - bottom)));
            }
        }
    }

    /**
     * Writes the height of each room in it, with the altitude of its floor where the rooms of a level differ, and the names of the
     * technical spaces
     */
    private void drawRoomHeights(Graphics2D g2, Model m, List<Rectangle2D> taken)
    {
        List<Rectangle2D> holes = new ArrayList<Rectangle2D>();
        m.pieces.stream().filter(aPiece -> aPiece.kind == HOLE).forEach(aPiece -> holes.add(aPiece.shape.getBounds2D()));
        List<Rectangle2D> hidden = new ArrayList<Rectangle2D>();
        for (Rectangle2D aHole : holes)
        {
            // Nothing is written in a hole of a ceiling, nor upon one of a floor
            hidden.add(new Rectangle2D.Double(aHole.getX(), aHole.getY() - 1, aHole.getWidth(), HOLE_REACH));
        }
        for (double[] anOpening : m.openings)
        {
            taken.addAll(drawOpeningHeights(g2, m, anOpening));
        }
        for (Zone aZone : m.zones)
        {
            boolean isVaried = m.levelMarks.get(aZone.level)[5] > 0;
            List<double[]> floor = List.of(new double[] { aZone.t1, aZone.t2 });
            List<Rectangle2D> open = new ArrayList<Rectangle2D>();
            for (double[] aVoid : m.voids)
            {
                if (aVoid[2] == aZone.level)
                {
                    floor = SectionCuts.subtract(floor, List.of(aVoid));
                    open.add(new Rectangle2D.Double(aVoid[0], aZone.floor, aVoid[1] - aVoid[0], aZone.ceiling - aZone.floor));
                }
            }
            // Nothing is measured from a floor that isn't there
            if (floor.stream().mapToDouble(aPart -> aPart[1] - aPart[0]).max().orElse(0) < MEASURED_WIDTH)
            {
                continue;
            }
            for (Rectangle2D aHole : holes)
            {
                if (Math.abs(aHole.getMaxY() - aZone.floor) < 1)
                {
                    open.add(new Rectangle2D.Double(aHole.getX(), aZone.floor, aHole.getWidth(), aZone.ceiling - aZone.floor));
                }
            }
            List<Rectangle2D> all = taken;
            if (!open.isEmpty())
            {
                all = new ArrayList<Rectangle2D>(taken);
                all.addAll(open);
            }
            if (aZone.t2 - aZone.t1 >= MARKED_WIDTH)
            {
                Rectangle2D mark = drawFloorMark(g2, m, aZone, all);
                taken.add(mark);
                all.add(mark);
            }
            // Where the room is the highest, beside its right wall if it can
            double[] highest = findHighest(m, aZone);
            double height = highest[2] - aZone.floor;
            double wanted = Math.max(highest[0], Math.min(highest[1], aZone.t2 - 14));
            double free = findFreeMiddle(all, Math.max(aZone.t1, highest[0] - 23), Math.min(aZone.t2, highest[1] + 17), wanted - 6, 26,
                    aZone.floor + 1, height - 2);
            double place = Double.isNaN(free) ? wanted - 6 : free;
            taken.add(new Rectangle2D.Double(place - 13, aZone.floor + 1, 26, height - 2));
            double right = toX(m, place) + 6;
            String room = getName(m, aZone);
            drawHeight(g2, m, right, aZone.floor, highest[2], PlanDrawing.getString("plan.level.hsp") + " ", -12, room, room + ":ceiling");
            if (aZone.structure > aZone.ceiling && m.technicalSpaces.stream().anyMatch(aSpace -> aSpace[0] < place && place < aSpace[1])
                    && holes.stream().noneMatch(aHole -> aHole.getMinX() < place && place < aHole.getMaxX() && aHole.getMaxY() > aZone.ceiling - 1))
            {
                hidden.add(new Rectangle2D.Double(place - 20, aZone.ceiling, 30, aZone.structure - aZone.ceiling));
                drawHeight(g2, m, right, aZone.ceiling, aZone.structure, "", -12, room, room + ":technical");
            }
            if (isVaried && aZone.crawl > 0)
            {
                drawHeight(g2, m, right, aZone.slabBottom - aZone.crawl, aZone.slabBottom, PlanDrawing.getString("plan.section.crawl") + " ", -12, room, room + ":crawl");
            }
        }
        for (double[] aSpace : m.technicalSpaces)
        {
            drawSpaceName(g2, m, "plan.section.technical", aSpace[0], aSpace[1], aSpace[2], hidden);
        }
        Zone widest = null;
        for (Zone aZone : m.zones)
        {
            widest = aZone.crawl >= NAMED_CRAWL_SPACE && (widest == null || aZone.t2 - aZone.t1 > widest.t2 - widest.t1) ? aZone : widest;
        }
        if (widest != null)
        {
            drawSpaceName(g2, m, "plan.section.crawlspace", widest.t1, widest.t2, widest.slabBottom - widest.crawl / 2, List.of());
        }
    }

    /**
     * Writes what a space no one lives in is, in the middle of it or beside what is drawn there; nothing if it is too narrow
     */
    private void drawSpaceName(Graphics2D g2, Model m, String key, double from, double to, double altitude, List<Rectangle2D> taken)
    {
        String name = PlanDrawing.getString(key);
        double middle = findFreeMiddle(taken, from, to, (from + to) / 2, getTextWidth(name, 11, false) + 6, altitude - 7, 14);
        if (!Double.isNaN(middle))
        {
            drawText(g2, name, 11, false, new Point2D.Double(toX(m, middle), toY(m, altitude)), 0, PlanDrawing.THIN);
        }
    }

    /**
     * Draws, inside the room, the heights along an opening cut in an outside wall: its sill, itself, and what is left up to the ceiling
     *
     * @return the place it takes, none if it opens on no room cut
     */
    private List<Rectangle2D> drawOpeningHeights(Graphics2D g2, Model m, double[] opening)
    {
        for (Zone aZone : m.zones)
        {
            boolean isAtItsLeft = Math.abs(opening[1] - aZone.t1) < WALL_REACH;
            if (aZone.level != (int) opening[4] || !isAtItsLeft && Math.abs(opening[0] - aZone.t2) >= WALL_REACH
                    || aZone.t2 - aZone.t1 < MEASURED_WIDTH)
            {
                continue;
            }
            double t = isAtItsLeft ? aZone.t1 + OPENING_CHAIN : aZone.t2 - OPENING_CHAIN;
            double top = getTop(m, aZone, t);
            double[] altitudes = { aZone.floor, opening[2], opening[3], top };
            String room = getName(m, aZone) + (isAtItsLeft ? ":left" : ":right");
            for (int i = 0; i < 3; i++)
            {
                if (altitudes[i + 1] - altitudes[i] > 1)
                {
                    drawHeight(g2, m, toX(m, t), altitudes[i], altitudes[i + 1], "", isAtItsLeft ? 10 : -10, room, room + i);
                }
            }
            double left = isAtItsLeft ? aZone.t1 : t - 18;
            return List.of(new Rectangle2D.Double(left, aZone.floor + 1, OPENING_CHAIN + 18, Math.max(1, top - aZone.floor - 2)));
        }
        return List.of();
    }

    /**
     * Writes the altitude of the floor of a room upon it
     *
     * @return the place it takes
     */
    private Rectangle2D drawFloorMark(Graphics2D g2, Model m, Zone aZone, List<Rectangle2D> taken)
    {
        // Beside the doors and the windows if there is room
        double middle = findFreeMiddle(taken, aZone.t1, aZone.t2, (aZone.t1 + aZone.t2) / 2, 56, aZone.floor + 1, 45);
        middle = Double.isNaN(middle) ? (aZone.t1 + aZone.t2) / 2 : middle;
        double x = toX(m, middle);
        double y = toY(m, aZone.floor);
        AffineTransform saved = g2.getTransform();
        enlargeAround(g2, x, y);
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(PlanGeometry.toPath(List.of(new Point2D.Double(x, y), new Point2D.Double(x - 6, y - 10), new Point2D.Double(x + 6, y - 10))));
        PlanDrawing.drawText(g2, formatAltitude(aZone.floor), 12, true, new Point2D.Double(x, y - 19), 0, PlanDrawing.INK);
        if (getNgf() != null)
        {
            PlanDrawing.drawText(g2, formatNgf(aZone.floor), 11, false,
                    new Point2D.Double(x, y - 33), 0, PlanDrawing.RED);
        }
        g2.setTransform(saved);
        return new Rectangle2D.Double(middle - 28 * this.textScale, aZone.floor + 1, 56 * this.textScale, 45 * this.textScale);
    }

    /**
     * @return what tells a room cut from the others: its label, or its rank on its level, and how many times it was cut before
     */
    private String getName(Model m, Zone zone)
    {
        int rank = 0;
        for (Zone aZone : m.zones)
        {
            if (aZone == zone)
            {
                break;
            }
            rank += aZone.level == zone.level && aZone.label == zone.label ? 1 : 0;
        }
        return (zone.label == null ? "level" + zone.level : zone.label.getId().getValue()) + ":room" + rank;
    }

    /**
     * Draws an upright dimension between two altitudes, its text beside it
     *
     * @param row the line it is written on with others, null if it is alone
     * @param key tells it from the others of this drawing
     */
    private void drawHeight(Graphics2D g2, Model m, double x, double bottom, double top, String name, double textOffset, String row, String key)
    {
        Point2D from = new Point2D.Double(x, toY(m, bottom));
        Point2D to = new Point2D.Double(x, toY(m, top));
        Color ink = getInk(g2, row, key, from, to);
        if (ink == null)
        {
            return;
        }
        PlanDrawing.drawDimensionLine(g2, from, to, 0, ink);
        String number = PlanDrawing.formatCentimeters(Math.rint(top - bottom));
        String text = getTextWidth(name + number, 12, false) < top - bottom ? name + number : number;
        drawText(g2, text, 12, false, new Point2D.Double(x + textOffset, toY(m, (bottom + top) / 2)), -Math.PI / 2, ink);
    }

    /**
     * Draws an altitude mark: a triangle on the line, its altitude beside it and its NGF altitude in red above, as on a building permit
     */
    private void drawMark(Graphics2D g2, double x, double y, String text, String ngfText)
    {
        AffineTransform saved = g2.getTransform();
        enlargeAround(g2, x, y);
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(new BasicStroke(1.2f));
        Path2D.Double triangle = new Path2D.Double();
        triangle.moveTo(x, y);
        triangle.lineTo(x - 6, y - 10);
        triangle.lineTo(x + 6, y - 10);
        triangle.closePath();
        g2.draw(triangle);
        g2.draw(new Line2D.Double(x - 14, y, x + 60, y));
        PlanDrawing.drawTextAt(g2, text, 12, true, x + 10, y - 4, PlanDrawing.INK);
        if (ngfText != null)
        {
            PlanDrawing.drawTextAt(g2, ngfText, 11, false, x + 10, y - 18, PlanDrawing.RED);
        }
        g2.setTransform(saved);
    }

    private void enlargeAround(Graphics2D g2, double x, double y)
    {
        g2.translate(x, y);
        g2.scale(this.textScale, this.textScale);
        g2.translate(-x, -y);
    }

    private void drawText(Graphics2D g2, String text, double size, boolean isBold, Point2D center, double angle, Color color)
    {
        PlanDrawing.drawText(g2, text, size * this.textScale, isBold, center, angle, color);
    }

    private double getTextWidth(String text, double size, boolean isBold)
    {
        return PlanDrawing.getTextWidth(text, size * this.textScale, isBold);
    }

    /**
     * @param newTextScale more than 1 for texts still read on a page at a small scale
     */
    void setTextScale(double newTextScale)
    {
        this.textScale = newTextScale;
    }

    @Override
    public boolean isPropertyShown(String propertyName)
    {
        return true;
    }

    @Override
    public String getPropertyTitle(String propertyName)
    {
        return PlanDrawing.getString("plan.property.section" + propertyName.toLowerCase(Locale.ROOT));
    }

    @Override
    public SectionNode clone()
    {
        SectionNode cloned = (SectionNode) super.clone();
        cloned.model = null;
        cloned.modelKey = null;
        return cloned;
    }

    private Integer ground;

    private Double ngf;

    private transient Model model;

    /** Where the section begins on the plans and where it is drawn, kept while an element is dragged on it; null otherwise */
    private transient Point2D heldStart;

    private transient Point2D heldOrigin;

    private static final double HELD_ROOM = 500;

    private transient String modelKey;

    /** True while it is drawn in a small frame, without any text */
    private transient boolean isInFrame;

    /** How much thicker the lines are drawn, for a small frame */
    private transient double lineScale = 1;

    private transient double textScale = 1;

    /** How deep the crawl space starts below the natural ground, cm */
    private static final int BURIED_HEIGHT = 10;

    /** From the altitude of the ground to the one of a level told beside it */
    private static final double BESIDE_MARK = 88;

    private static final double MARGIN_X = 220;

    /** Cosine of the angle from the way one looks under which a fence is seen by its end */
    private static final double GOING_AWAY = 0.95;

    /** What starts this far behind the front of the building still shows beside it */
    private static final double BESIDE_FRONT = 50;

    private static final double SMALLEST_RAMP = 500;

    /** The limit of a plot may be drawn a little within the walls standing on it */
    private static final double LIMIT_TOLERANCE = 20;

    /** Above the ground */
    private static final double LIMIT_HEIGHT = 330;

    private static final double NAMED_CRAWL_SPACE = 30;

    private static final double MARGIN_TOP = 20;

    /** For the heights and the altitudes */
    private static final double MARGIN_RIGHT = 350;

    /** For the dimensions and the title */
    private static final double MARGIN_BOTTOM = 190;

    private static final double CHAIN_GAP = 40;

    /** Room left above the walls */
    private static final double ROOF_ROOM = 60;

    /** A wall is cut across when it is nearly square with the line: the cosine of their angle */
    private static final double MAX_SLANT = 0.1;

    /** Around the volumes seen beyond the section */
    private static final Color BEYOND_LINE = new Color(0x8C, 0x8C, 0x8C);

    /** Seen from the side, the rows of a slope are drawn at least as far from each other as those of this one */
    private static final double MIN_STEEPNESS = 0.25;

    private static final Color STEP_FILL = new Color(0xF6F1E8);

    private static final Color STEP_LINE = new Color(0x77736B);

    private static final double RAIL_BARS = 11;

    private static final Color RAIL_FILL = new Color(0xC9, 0xD3, 0xDC, 50);

    /** Beyond any altitude */
    private static final double FAR = 1e5;

    /** Insulation above the ceiling under a roof */
    private static final double CEILING_THICKNESS = 20;

    /** A ceiling hung below the floor above */
    private static final double BOARD_THICKNESS = 2;

    /** Narrower than this, a technical space isn't named */
    private static final double TECHNICAL_WIDTH = 110;

    /** Narrower than this, a room doesn't show its heights */
    private static final double MARKED_WIDTH = 90;

    /** The narrowest room whose height is written in it */
    private static final double MEASURED_WIDTH = 60;

    /** From an opening to the room it opens on, cm */
    private static final double WALL_REACH = 30;

    /** From the wall to the heights of its opening */
    private static final double OPENING_CHAIN = 16;

    private static final double HOLE_REACH = 60;

    /** What an altitude and its NGF altitude take above their line */
    private static final double MARK_HEIGHT = 32;

    /** The lowest space under a roof whose height is told */
    private static final double MIN_ATTIC_HEIGHT = 40;

    /** Wider than this along the cut, two rooms are separated by more than a wall */
    private static final double MAX_WALL = 120;

    static final double DORMER_WALL = 12;

    private static final double EARTH_DEPTH = 40;

    /** How far beside the drawing the ground is followed */
    private static final double GROUND_BESIDE = 1500;

    private static final double GROUND_STEP = 20;

    /** What the mark of a level takes between a boundary and the building */
    private static final double MARK_ROOM = 150;

    /** Depth of the foundations below the ground, out of frost */
    private static final double FROST_DEPTH = 50;

    private static final double FOOTING_HEIGHT = 30;

    private static final double FOOTING_OVERHANG = 15;

    private static final double EMPTY_WIDTH = 600;

    private static final double EMPTY_HEIGHT = 200;
}
