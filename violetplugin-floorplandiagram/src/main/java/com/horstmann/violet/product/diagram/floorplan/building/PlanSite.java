package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.Area;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;

import com.horstmann.violet.product.diagram.abstracts.node.INode;

/**
 * The plot of land with the building seen from above, as asked for a building permit: its boundaries, how far the building stands from
 * them, the way to the garage, the parking spaces, what grows there, and where the north lies. The building is the one drawn on the
 * other plans, nothing is drawn again. The plot and the compass come with the sheet, whatever else is laid by the tools.
 */
public class PlanSite extends PlanSheet
{
    /**
     * Lays a plot around the building, the street at the bottom of the plan as before the front facade, and the compass beside it
     */
    public void layPlot()
    {
        Rectangle2D house = getHouse().getBounds2D();
        Rectangle2D bounds = house.isEmpty()
                ? new Rectangle2D.Double(0, 0, PlotNode.DEFAULT_WIDTH, PlotNode.DEFAULT_DEPTH)
                : new Rectangle2D.Double(house.getX() - BESIDE, house.getY() - BEHIND, house.getWidth() + 2 * BESIDE,
                        house.getHeight() + BEHIND + BEFORE);
        PlotNode plot = new PlotNode(bounds);
        addNode(plot, plot.getLocation());
        CompassNode compass = new CompassNode();
        compass.layAt(new Point2D.Double(bounds.getMaxX() + 1.9 * CompassNode.RADIUS, bounds.getY() + CompassNode.RADIUS));
        addNode(compass, compass.getLocation());
        DrivewayNode driveway = new DrivewayNode();
        driveway.setGraph(this);
        if (driveway.isAtDoor())
        {
            addNode(driveway, driveway.getLocation());
        }
    }

    /**
     * @return true for what lies on this sheet only
     */
    static boolean isForSite(INode node)
    {
        return node instanceof PlotNode || node instanceof CompassNode || node instanceof ParkingNode || node instanceof DrivewayNode
                || node instanceof FenceNode || node instanceof SoakawayNode || node instanceof GroundLevelNode;
    }

    @Override
    public String getTitle()
    {
        return PlanDrawing.getString("plan.sheet.site");
    }

    /**
     * @return the plot, null if the file has none
     */
    public PlotNode getPlot()
    {
        List<PlotNode> plots = PlacedNode.findAll(this, PlotNode.class);
        return plots.isEmpty() ? null : plots.get(0);
    }

    /**
     * @return the compass, null if the file has none
     */
    public CompassNode getCompass()
    {
        List<CompassNode> compasses = PlacedNode.findAll(this, CompassNode.class);
        return compasses.isEmpty() ? null : compasses.get(0);
    }

    /**
     * @param degrees a direction of the plans, clockwise from their top
     * @return where it goes, "Nord-Ouest"; null without compass
     */
    String getOrientation(double degrees)
    {
        CompassNode compass = getCompass();
        return compass == null ? null : CompassNode.getName(degrees - compass.getAngle());
    }

    @Override
    protected boolean isAccepting(INode node)
    {
        if (node instanceof FurnitureNode)
        {
            return ((FurnitureNode) node).getKind().isInGarden();
        }
        if (node instanceof PlacedNode)
        {
            return isForSite(node);
        }
        return !(node instanceof SectionNode) && !isRoofElement(node) && !(node instanceof WallNode) && !(node instanceof OpeningNode) && !(node instanceof RoomNode)
                && !(node instanceof BeamNode) && !(node instanceof SurfaceTableNode);
    }

    /**
     * One plot and one compass, laid with the sheet
     */
    @Override
    public boolean canAddNode(INode newNode, Point2D p)
    {
        return !isAlreadyThere(newNode) && super.canAddNode(newNode, p);
    }

    @Override
    public boolean addNode(INode newNode, Point2D p)
    {
        return !isAlreadyThere(newNode) && super.addNode(newNode, p);
    }

    private boolean isAlreadyThere(INode node)
    {
        return node instanceof PlotNode && getPlot() != null && getPlot() != node
                || node instanceof CompassNode && getCompass() != null && getCompass() != node;
    }

    /**
     * The plot and the compass go with the sheet only
     */
    @Override
    public void removeNode(INode... nodesToRemove)
    {
        List<INode> removed = new ArrayList<INode>(List.of(nodesToRemove));
        removed.removeIf(aNode -> aNode == getPlot() || aNode == getCompass());
        if (!removed.isEmpty())
        {
            super.removeNode(removed.toArray(new INode[0]));
        }
    }

    /**
     * @return the outside walls of all the storeys above the ground, seen from above
     */
    Area getHouse()
    {
        List<Object> key = new ArrayList<Object>();
        getBuilding().getLevels().forEach(aLevel -> key.add(aLevel.getWallLayout()));
        if (!key.equals(this.houseKey))
        {
            this.house = computeHouse();
            this.houseKey = key;
        }
        return (Area) this.house.clone();
    }

    /**
     * @return the ground sloping between the levels told by the user, null while it is flat
     */
    GroundRelief getRelief()
    {
        List<GroundLevelNode> levels = PlacedNode.findAll(this, GroundLevelNode.class);
        levels.removeIf(aLevel -> !aLevel.isKnown());
        if (getPlot() == null || levels.stream().allMatch(aLevel -> aLevel.getHeight() == 0))
        {
            return null;
        }
        List<Object> key = new ArrayList<Object>();
        key.add(getPlot().getUndoState());
        getBuilding().getLevels().forEach(aLevel -> key.add(aLevel.getWallLayout()));
        levels.forEach(aLevel -> key.add(aLevel.getUndoState()));
        if (!key.equals(this.reliefKey))
        {
            this.relief = new GroundRelief(PlanGeometry.getLoops(getPlot().getArea()).get(0), getHouse(), levels);
            this.reliefKey = key;
        }
        return this.relief;
    }

    /**
     * @return the height of the ground at a point, from the natural ground
     */
    double getGroundHeight(Point2D point)
    {
        GroundRelief current = getRelief();
        return current == null ? 0 : current.getHeight(point);
    }

    private Area computeHouse()
    {
        Area house = new Area();
        for (PlanLevel aLevel : getBuilding().getLevels())
        {
            if (getBuilding().getLevelNumber(aLevel) >= 0)
            {
                house.add(aLevel.getFootprint());
            }
        }
        return house;
    }

    /**
     * @return the trees, hedges, cars and pools outside the building, those laid on the plan of the ground floor included
     */
    List<FurnitureNode> getGarden()
    {
        List<FurnitureNode> garden = PlacedNode.findAll(this, FurnitureNode.class);
        garden.addAll(getGardenOfGroundFloor());
        return garden;
    }

    private List<FurnitureNode> getGardenOfGroundFloor()
    {
        PlanLevel ground = getGroundFloor();
        List<FurnitureNode> garden = PlacedNode.findAll(ground, FurnitureNode.class);
        garden.removeIf(aNode -> !aNode.getKind().isInGarden() || ground.getFootprint().contains(aNode.getCenter()));
        return garden;
    }

    private PlanLevel getGroundFloor()
    {
        return getBuilding().getLevels().stream().filter(aLevel -> getBuilding().getLevelNumber(aLevel) == 0).findFirst().get();
    }

    /**
     * How far the building stands from a boundary
     *
     * @param side the rank of this boundary on the plot
     */
    record Distance(Point2D corner, Point2D foot, int side)
    {
    }

    /**
     * @return the shortest way from the building to each boundary before it
     */
    List<Distance> getDistances()
    {
        List<Distance> distances = new ArrayList<Distance>();
        PlotNode plot = getPlot();
        if (plot == null)
        {
            return distances;
        }
        List<Point2D> corners = new ArrayList<Point2D>();
        PlanGeometry.getLoops(getHouse()).forEach(corners::addAll);
        Point2D center = corners.isEmpty() ? null : new Point2D.Double(getHouse().getBounds2D().getCenterX(), getHouse().getBounds2D().getCenterY());
        int rank = -1;
        for (PlanFace aSide : plot.getSides())
        {
            rank++;
            if (corners.stream().anyMatch(aCorner -> Math.abs(aSide.getAhead(aCorner)) < MIN_DISTANCE && aSide.getDistance(aCorner) < MIN_DISTANCE))
            {
                continue; // the building stands on this boundary
            }
            Point2D nearest = null;
            for (Point2D aCorner : corners)
            {
                double along = aSide.getAlong(aCorner);
                double ahead = aSide.getAhead(aCorner);
                if (along < -MIN_DISTANCE || along > aSide.getLength() + MIN_DISTANCE || ahead < MIN_DISTANCE)
                {
                    continue;
                }
                double difference = nearest == null ? 1 : aSide.getAhead(nearest) - ahead;
                // Of two corners as near, the one farther from the middle leaves room for the texts
                if (difference > 0.5 || difference > -0.5 && nearest.distance(center) < aCorner.distance(center) - 0.5)
                {
                    nearest = aCorner;
                }
            }
            if (nearest != null)
            {
                distances.add(new Distance(nearest, getFoot(aSide, nearest), rank));
            }
        }
        return distances;
    }

    /**
     * @return the foot of the way, at a whole number of centimeters
     */
    private Point2D getFoot(PlanFace side, Point2D corner)
    {
        double distance = Math.round(side.getAhead(corner));
        return new Point2D.Double(corner.getX() - side.nx() * distance, corner.getY() - side.ny() * distance);
    }

    /**
     * What the rules of town planning ask for
     *
     * @param plot surface of the plot, in cm²
     * @param covered ground covered by the building, in cm²
     * @param green what is left to the ground and the plants, in cm²
     */
    record Surfaces(double plot, double covered, double green)
    {
    }

    /**
     * @return null without plot
     */
    Surfaces getSurfaces()
    {
        PlotNode plot = getPlot();
        if (plot == null)
        {
            return null;
        }
        Area green = plot.getArea();
        double surface = PlanDrawing.getSurface(green);
        green.subtract(getHouse());
        for (PlacedNode aNode : PlacedNode.findAll(getGroundFloor(), PlacedNode.class))
        {
            if (aNode.isOutside())
            {
                green.subtract(aNode.getArea());
            }
        }
        PlacedNode.findAll(this, ParkingNode.class).forEach(aNode -> green.subtract(aNode.getArea()));
        PlacedNode.findAll(this, DrivewayNode.class).forEach(aNode -> green.subtract(aNode.getArea()));
        getGarden().stream().filter(aNode -> aNode.getKind() == FurnitureKind.POOL).forEach(aNode -> green.subtract(aNode.getArea()));
        return new Surfaces(surface, new BuildingSurfaces(getBuilding()).getGroundSurface(), PlanDrawing.getSurface(green));
    }

    /**
     * The smallest one first: the plot lies under everything
     */
    @Override
    public INode findNodeUnderMarkers(Point2D p)
    {
        INode found = super.findNodeUnderMarkers(p);
        if (found != null && !(found instanceof PlacedNode))
        {
            return found;
        }
        PlacedNode smallest = null;
        for (PlacedNode aNode : PlacedNode.findAll(this, PlacedNode.class))
        {
            if (aNode.contains(p) && (smallest == null || getBoxSize(aNode) < getBoxSize(smallest)))
            {
                smallest = aNode;
            }
        }
        // A way under parking spaces is taken by its end at the house
        for (DrivewayNode aDriveway : smallest instanceof ParkingNode ? PlacedNode.findAll(this, DrivewayNode.class) : List.<DrivewayNode> of())
        {
            smallest = aDriveway.isAtHouseEnd(p) ? aDriveway : smallest;
        }
        return smallest;
    }

    private double getBoxSize(PlacedNode node)
    {
        return node.getBounds().getWidth() * node.getBounds().getHeight();
    }

    @Override
    List<Object> getDrawingKey()
    {
        List<Object> key = super.getDrawingKey();
        key.addAll(BuildingSurfaces.createKey(getBuilding()));
        getGardenOfGroundFloor().forEach(aNode -> key.add(aNode.getUndoState()));
        return key;
    }

    /**
     * @return what the site adds to the building seen in volume, compared to know whether it changed
     */
    List<Object> getVolumeKey()
    {
        List<Object> key = new ArrayList<Object>();
        for (PlacedNode aNode : PlacedNode.findAll(this, PlacedNode.class))
        {
            if (!(aNode instanceof CompassNode))
            {
                key.add(aNode);
                key.add(aNode.getUndoState());
            }
        }
        getGardenOfGroundFloor().forEach(aNode -> {
            key.add(aNode);
            key.add(aNode.getUndoState());
        });
        return key;
    }

    @Override
    public Rectangle2D getClipBounds()
    {
        Rectangle2D own = super.getClipBounds();
        Rectangle2D house = getHouse().getBounds2D();
        for (RoofPiece aPiece : getBuilding().getRoofs().getRoofModel().getVisiblePieces())
        {
            aPiece.getPoints().forEach(house::add);
        }
        if (getPlot() != null)
        {
            // The name of the street lies outside the plot
            Rectangle2D plot = getPlot().getArea().getBounds2D();
            double room = 4 * TEXT_SIZE;
            own.add(new Rectangle2D.Double(plot.getX() - room, plot.getY() - room, plot.getWidth() + 2 * room, plot.getHeight() + 2 * room));
        }
        return own.isEmpty() ? house : house.isEmpty() ? own : own.createUnion(house);
    }

    @Override
    protected void drawAutomaticDimensions(Graphics2D g2)
    {
        if (getPlot() != null)
        {
            drawDistances(g2, getPlot());
        }
    }

    @Override
    public void draw(Graphics2D g2, Predicate<Object> isDrawn)
    {
        boolean isWithBuilding = getBuilding() != null && (isDrawn == null || isDrawn.test(this));
        if (isWithBuilding)
        {
            drawGround(g2);
            drawBuilding(g2);
        }
        super.draw(g2, isDrawn);
        if (isWithBuilding)
        {
            drawTexts(g2);
        }
    }

    private void drawGround(Graphics2D g2)
    {
        PlotNode plot = getPlot();
        if (plot != null)
        {
            Color oldColor = g2.getColor();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(GRASS);
            g2.fill(plot.getArea());
            drawContours(g2, plot);
            g2.setColor(oldColor);
        }
    }

    /**
     * The lines of the ground at the same height, the closer the steeper
     */
    private void drawContours(Graphics2D g2, PlotNode plot)
    {
        GroundRelief current = getRelief();
        double[] range = current == null ? null : current.getRange(plot.getArea());
        if (range == null)
        {
            return;
        }
        double step = 25;
        while ((range[1] - range[0]) / step > MAX_CONTOURS)
        {
            step *= 2;
        }
        Stroke oldStroke = g2.getStroke();
        g2.setColor(CONTOUR);
        g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (double height = Math.ceil(range[0] / step) * step; height <= range[1]; height += step)
        {
            // Just above, as the ground is flat at 0 before the house
            for (Line2D aLine : current.getContour(height + 0.01))
            {
                for (double[] anInterval : PlanGeometry.getInsideIntervals(aLine.getP1(), aLine.getP2(), plot.getArea()))
                {
                    double dx = aLine.getX2() - aLine.getX1();
                    double dy = aLine.getY2() - aLine.getY1();
                    g2.draw(new Line2D.Double(aLine.getX1() + anInterval[0] * dx, aLine.getY1() + anInterval[0] * dy,
                            aLine.getX1() + anInterval[1] * dx, aLine.getY1() + anInterval[1] * dy));
                }
            }
        }
        g2.setStroke(oldStroke);
    }

    private void drawBuilding(Graphics2D g2)
    {
        PlanLevel ground = getGroundFloor();
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        for (PlacedNode aNode : PlacedNode.findAll(ground, PlacedNode.class))
        {
            if (aNode instanceof StairsNode)
            {
                if (aNode.isOutside())
                {
                    ((StairsNode) aNode).drawFromFar(g2);
                }
            }
            else if (aNode instanceof FurnitureNode ? getGardenOfGroundFloor().contains(aNode) : aNode.isOutside())
            {
                aNode.draw(g2);
            }
        }
        Area house = getHouse();
        List<RoofPiece> pieces = getBuilding().getRoofs().getRoofModel().getVisiblePieces();
        g2.setColor(HOUSE);
        g2.fill(house);
        for (RoofPiece aPiece : pieces)
        {
            g2.setColor(ROOF);
            g2.fill(aPiece.toCleanPath());
        }
        RoofNode.drawPalePieces(g2, pieces);
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(new BasicStroke(4, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        g2.draw(house);
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    /**
     * The distances to the boundaries, the surfaces, the heights and the street
     */
    private void drawTexts(Graphics2D g2)
    {
        PlotNode plot = getPlot();
        if (plot == null)
        {
            return;
        }
        drawDistances(g2, plot);
        for (DrivewayNode aDriveway : PlacedNode.findAll(this, DrivewayNode.class))
        {
            Point2D middle = aDriveway.getCenter();
            if (PlacedNode.findAll(this, ParkingNode.class).stream().anyMatch(aParking -> aParking.getArea().contains(middle)))
            {
                aDriveway.drawHouseEnd(g2);
            }
        }
        Surfaces surfaces = getSurfaces();
        Rectangle2D box = plot.getArea().getBounds2D();
        double top = box.getY() - getLegendRoom() - 90;
        String title = PlanDrawing.getString("plan.site.plot") + "  " + PlanDrawing.formatArea(surfaces.plot());
        PlanDrawing.drawText(g2, title, 1.3 * TEXT_SIZE, true, new Point2D.Double(box.getCenterX(), top), 0, PlanDrawing.INK);
        String covered = PlanDrawing.getString("plan.site.covered") + " " + formatShare(surfaces.covered(), surfaces.plot());
        String green = PlanDrawing.getString("plan.site.green") + " " + formatShare(surfaces.green(), surfaces.plot());
        PlanDrawing.drawText(g2, covered + "   \u00b7   " + green, TEXT_SIZE, false, new Point2D.Double(box.getCenterX(), top + 1.6 * TEXT_SIZE),
                0, PlanDrawing.INK);
        String heights = getHeightsText();
        if (!heights.isEmpty())
        {
            PlanDrawing.drawText(g2, heights, TEXT_SIZE, false, new Point2D.Double(box.getCenterX(), top + 2.9 * TEXT_SIZE), 0, PlanDrawing.INK);
        }
        double line = top + 2.9 * TEXT_SIZE;
        for (String aText : getWorks())
        {
            line += LINE_ROOM;
            PlanDrawing.drawText(g2, aText, TEXT_SIZE, false, new Point2D.Double(box.getCenterX(), line), 0, PlanDrawing.INK);
        }
        drawStreet(g2, plot);
    }

    private void drawDistances(Graphics2D g2, PlotNode plot)
    {
        for (Distance aDistance : getDistances())
        {
            Point2D aside = getClearShift(plot, aDistance);
            Point2D p = new Point2D.Double(aDistance.corner().getX() + aside.getX(), aDistance.corner().getY() + aside.getY());
            Point2D q = new Point2D.Double(aDistance.foot().getX() + aside.getX(), aDistance.foot().getY() + aside.getY());
            Color ink = getDimensionStyles().getInk(g2, null, "side" + aDistance.side(), p, q);
            if (ink != null)
            {
                PlanDrawing.drawInsideDimension(g2, p, q, TEXT_SIZE, ink);
            }
        }
    }

    /**
     * @return how far aside a distance is written, toward the middle of the plot, so that it lies upon no fence nor plant
     */
    private Point2D getClearShift(PlotNode plot, Distance distance)
    {
        Point2D p = distance.corner();
        Point2D q = distance.foot();
        double length = p.distance(q);
        if (length < 1)
        {
            return new Point2D.Double();
        }
        Area taken = new Area();
        PlacedNode.findAll(this, FenceNode.class).forEach(aFence -> taken.add(aFence.getArea()));
        getGarden().forEach(aPlant -> taken.add(aPlant.getArea()));
        double nx = (q.getY() - p.getY()) / length;
        double ny = -(q.getX() - p.getX()) / length;
        Rectangle2D box = plot.getArea().getBounds2D();
        double sign = (box.getCenterX() - p.getX()) * nx + (box.getCenterY() - p.getY()) * ny < 0 ? -1 : 1;
        for (double aShift = 0; aShift <= MAX_SHIFT; aShift += 10)
        {
            double x = (p.getX() + q.getX()) / 2 + sign * aShift * nx;
            double y = (p.getY() + q.getY()) / 2 + sign * aShift * ny;
            if (!taken.intersects(x - TEXT_SIZE, y - TEXT_SIZE, 2 * TEXT_SIZE, 2 * TEXT_SIZE))
            {
                return new Point2D.Double(sign * aShift * nx, sign * aShift * ny);
            }
        }
        return new Point2D.Double();
    }

    /**
     * @return what the fences are made of and where the rain goes, told once each
     */
    private List<String> getWorks()
    {
        Set<String> texts = new LinkedHashSet<String>();
        PlacedNode.findAll(this, FenceNode.class).forEach(aFence -> texts.add(aFence.getDescription()));
        Map<Double, Integer> counts = new TreeMap<Double, Integer>();
        PlacedNode.findAll(this, SoakawayNode.class).forEach(aNode -> counts.merge(aNode.getVolume(), aNode.getCount(), Integer::sum));
        counts.forEach((aVolume, aCount) -> texts.add(SoakawayNode.getDescription(aCount, aVolume)));
        return new ArrayList<String>(texts);
    }

    /**
     * @return the room its texts take above the plot
     */
    double getLegendRoom()
    {
        return LEGEND_ROOM + getWorks().size() * LINE_ROOM;
    }

    /**
     * @return the width of these texts
     */
    double getTitleRoom()
    {
        double width = TITLE_ROOM;
        for (String aText : getWorks())
        {
            width = Math.max(width, PlanDrawing.getTextWidth(aText, TEXT_SIZE, false) + 100);
        }
        return width;
    }

    private String formatShare(double surface, double whole)
    {
        return PlanDrawing.formatArea(surface) + " (" + Math.round(100 * surface / whole) + " %)";
    }

    private String getHeightsText()
    {
        List<String> texts = new ArrayList<String>();
        double ground = getBuilding().getSection().getDrawing().getGround();
        Double ngf = getBuilding().getSection().getDrawing().getNgf();
        String natural = PlanDrawing.getString("plan.site.ground") + " " + PlanDrawing.formatAltitude(0);
        texts.add(ngf == null ? natural : natural + " (NGF " + PlanDrawing.formatMeters(ngf) + ")");
        if (!getHouse().isEmpty())
        {
            texts.add(PlanDrawing.getString("plan.level.ground") + " " + PlanDrawing.formatAltitude(getGroundFloor().getAltitude()));
        }
        RoofModel.Heights roof = getBuilding().getRoofs().getRoofModel().getMainHeights();
        if (roof != null)
        {
            texts.add(PlanDrawing.getString("plan.site.eaves") + " " + PlanDrawing.formatAltitude(roof.eaves() - ground));
            texts.add(PlanDrawing.getString("plan.site.ridge") + " " + PlanDrawing.formatAltitude(roof.ridge() - ground));
        }
        return String.join("   \u00b7   ", texts);
    }

    /**
     * @return the boundary the driveway reaches, else the lowest one on the plan
     */
    private PlanFace findStreet(PlotNode plot)
    {
        List<DrivewayNode> driveways = PlacedNode.findAll(this, DrivewayNode.class);
        PlanFace street = null;
        if (!driveways.isEmpty())
        {
            Point2D end = driveways.get(0).toPlan(0, driveways.get(0).getLength());
            for (PlanFace aSide : plot.getSides())
            {
                street = aSide.getDistance(end) < STREET_REACH && (street == null || aSide.getDistance(end) < street.getDistance(end)) ? aSide
                        : street;
            }
        }
        for (PlanFace aSide : street == null ? plot.getSides() : List.<PlanFace> of())
        {
            street = street == null || getMiddle(aSide).getY() > getMiddle(street).getY() ? aSide : street;
        }
        return street;
    }

    /**
     * @return true for what stands on the boundary along the street
     */
    boolean isAlongStreet(PlacedNode node)
    {
        PlanFace street = getPlot() == null ? null : findStreet(getPlot());
        Point2D back = node.getBackMiddle();
        return street != null && Math.abs(street.getAhead(back)) < MIN_DISTANCE && street.getDistance(back) < MIN_DISTANCE
                && node.isSameAngle(street.getAngle(), node.getAngle());
    }

    private void drawStreet(Graphics2D g2, PlotNode plot)
    {
        PlanFace street = findStreet(plot);
        if (street == null || plot.getStreet().isEmpty())
        {
            return;
        }
        Point2D middle = getMiddle(street);
        double angle = PlanDrawing.getReadableAngle(Math.atan2(street.q().getY() - street.p().getY(), street.q().getX() - street.p().getX()));
        PlanDrawing.drawText(g2, plot.getStreet(), 1.3 * TEXT_SIZE, true, new Point2D.Double(middle.getX() - street.nx() * 2.7 * TEXT_SIZE,
                middle.getY() - street.ny() * 2.7 * TEXT_SIZE), angle, PlanDrawing.THIN);
    }

    private Point2D getMiddle(PlanFace side)
    {
        return side.getPoint(side.getLength() / 2);
    }

    /** Read once printed at 1/200 */
    static final double TEXT_SIZE = 40;

    private static final int MAX_CONTOURS = 14;

    private static final Color CONTOUR = new Color(0xCDB891);

    private transient GroundRelief relief;

    private transient List<Object> reliefKey;

    private transient Area house;

    private transient List<Object> houseKey;

    private static final double MAX_SHIFT = 200;

    private static final double LINE_ROOM = 1.3 * TEXT_SIZE;

    /** Above the plot, for its surfaces */
    static final double LEGEND_ROOM = 170;

    /** Closer, the building stands on the boundary */
    static final double MIN_DISTANCE = 10;

    static final double TITLE_ROOM = 1700;

    private static final double STREET_REACH = 60;

    private static final double BESIDE = 400;

    private static final double BEFORE = 600;

    private static final double BEHIND = 1000;

    private static final Color GRASS = new Color(0xF1F6EA);

    private static final Color HOUSE = new Color(0xE4E2DC);

    private static final Color ROOF = new Color(0xFBF3EE);
}
