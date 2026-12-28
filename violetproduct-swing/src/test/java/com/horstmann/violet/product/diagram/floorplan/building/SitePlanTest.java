package com.horstmann.violet.product.diagram.floorplan.building;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.horstmann.violet.application.OnEventDispatchThread;
import com.horstmann.violet.framework.file.export.FileExportService;
import com.horstmann.violet.framework.file.export.IFileViews.FileView;
import com.horstmann.violet.framework.file.export.IPagedGraph.Page;
import com.horstmann.violet.framework.file.persistence.XHTMLPersistenceService;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanFactory;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.userpreferences.LaunchingPreferences;
import com.horstmann.violet.product.diagram.abstracts.GeometryCache;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.floorplan.FloorPlanDiagramGraph;

/**
 * The plot around a house, the pages of a building permit and the page of the file
 */
@ExtendWith(OnEventDispatchThread.class)
class SitePlanTest
{
    @BeforeAll
    static void registerBeans()
    {
        if (!BeanFactory.getFactory().contains(LaunchingPreferences.class))
        {
            BeanFactory.getFactory().register(LaunchingPreferences.class, new LaunchingPreferences(new String[] { "-english" }));
        }
    }

    /**
     * A house with a garage door in its lowest wall on the plan, two rooms, a roof
     */
    private void drawHouse(FloorPlanDiagramGraph graph)
    {
        addWall(graph, WallKind.EXTERIOR, 0, 0, 1000, 0);
        addWall(graph, WallKind.EXTERIOR, 1000, 0, 1000, 1200);
        WallNode front = addWall(graph, WallKind.EXTERIOR, 1000, 1200, 0, 1200);
        addWall(graph, WallKind.EXTERIOR, 0, 1200, 0, 0);
        addWall(graph, WallKind.PARTITION, 600, 32, 600, 1168);
        OpeningNode door = new OpeningNode(OpeningKind.GARAGE_DOOR, 240, 200, 1);
        assertTrue(front.addChild(door, new Point2D.Double(0, 0)));
        door.setPosition(80.0);
        for (int x : new int[] { 200, 760 })
        {
            RoomNode room = new RoomNode();
            assertTrue(graph.addNode(room, new Point2D.Double(x, 500)));
        }
        RoofNode roof = new RoofNode();
        roof.setOutlineOnGraph(List.of(new Point2D.Double(0, 0), new Point2D.Double(1000, 0), new Point2D.Double(1000, 1200), new Point2D.Double(0, 1200)));
        assertTrue(graph.getRoofs().addNode(roof, roof.getLocation()));
    }

    private FloorPlanDiagramGraph createHouse()
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        drawHouse(graph);
        return graph;
    }

    @Test
    void shouldLayThePlotTheDrivewayAndTheCompassAroundTheHouse() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        assertNull(graph.getSite());
        PlanSite site = graph.addSite();
        assertEquals(new Rectangle2D.Double(-400, -1000, 1800, 2800), site.getPlot().getArea().getBounds2D());
        DrivewayNode driveway = PlacedNode.findAll(site, DrivewayNode.class).get(0);
        assertTrue(driveway.isAtDoor());
        assertEquals(600, driveway.getLength(), "up to the street");
        assertEquals(70 * 100 / 600.0, driveway.getSlope(), 0.01);
        assertEquals(List.of(1000L, 400L, 600L, 400L).stream().sorted().toList(),
                site.getDistances().stream().map(d -> Math.round(d.corner().distance(d.foot()))).sorted().toList());
        // Nothing more is asked, but may be changed
        site.getCompass().setNorth(45);
        assertTrue(graph.getFacades().get(0).getTitle().contains(CompassNode.getName(180 - 45)), graph.getFacades().get(0).getTitle());
        ParkingNode parking = new ParkingNode();
        parking.setSpaces(2);
        assertTrue(site.addNode(parking, new Point2D.Double(100, 1260)));
        FurnitureNode hedge = new FurnitureNode(FurnitureKind.TREE);
        hedge.setStyle(FurnitureStyle.HEDGE);
        assertTrue(site.addNode(hedge, new Point2D.Double(-300, 200)));
        double green = site.getSurfaces().green();
        assertEquals(1800.0 * 2800, site.getSurfaces().plot(), 1);
        assertEquals(1000.0 * 1200, site.getSurfaces().covered(), 1);
        assertEquals(1800.0 * 2800 - 1200000 - 2 * 250 * 500 - driveway.getWidth() * 600.0, green, 1);
        FloorPlanDiagramGraph read = saveAndRead(graph);
        assertEquals(45, read.getSite().getCompass().getNorth());
        assertEquals(green, read.getSite().getSurfaces().green(), 1);
        assertEquals(FurnitureStyle.HEDGE, PlacedNode.findAll(read.getSite(), FurnitureNode.class).get(0).getStyle());
        // They go with the sheet only
        site.removeNode(site.getPlot(), site.getCompass(), parking);
        assertNotNull(site.getPlot());
        assertNotNull(site.getCompass());
        assertTrue(PlacedNode.findAll(site, ParkingNode.class).isEmpty());
        assertFalse(site.addNode(new PlotNode(), new Point2D.Double(0, 0)));
    }

    @Test
    void shouldFenceAWholeSideWithAGateAtTheDriveway() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        PlanSite site = graph.addSite();
        DrivewayNode driveway = PlacedNode.findAll(site, DrivewayNode.class).get(0);
        int faces = graph.getVolume().getModel().getFaces().size();
        FenceNode street = lay(graph, new FenceNode(), 500, 1780);
        assertEquals(1800, street.getWidth());
        assertEquals(1780, street.getArea().getBounds2D().getY(), 0.1, "inside the plot");
        List<FenceNode.Part> parts = street.getParts();
        assertEquals(3, parts.size());
        FenceNode.Part gate = parts.stream().filter(FenceNode.Part::isGate).findFirst().get();
        assertEquals(driveway.getWidth(), gate.to() - gate.from(), 0.1);
        assertTrue(graph.getVolume().getModel().getFaces().size() > faces, "seen in volume");
        // The next one starts where the first one ends
        FenceNode side = lay(graph, new FenceNode(), -390, 200);
        assertEquals(2780, side.getWidth());
        assertEquals(1, side.getParts().size());
        // Cars come in from the street
        street.setGate(false);
        assertEquals(2, street.getParts().size());
        ParkingNode parking = new ParkingNode();
        assertTrue(site.addNode(parking, new Point2D.Double(0, 1800)));
        parking.setAngle(180);
        assertEquals(3, street.getParts().size());
        street.setKind(FenceKind.WALL);
        street.setHeight(180);
        assertFalse(street.isPropertyShown("lowWallHeight"));
        FenceNode read = PlacedNode.findAll(saveAndRead(graph).getSite(), FenceNode.class).stream().filter(f -> f.getKind() == FenceKind.WALL)
                .findFirst().get();
        assertEquals(180, read.getHeight());
        assertFalse(read.getGate());
        assertEquals(1800, read.getWidth());
    }

    @Test
    void shouldKeepFencesAndHedgesAlongTheSidesOfThePlot()
    {
        FloorPlanDiagramGraph graph = createHouse();
        PlanSite site = graph.addSite();
        FenceNode fence = lay(graph, new FenceNode(), 500, -990);
        FurnitureNode prototype = new FurnitureNode(FurnitureKind.TREE);
        prototype.setStyle(FurnitureStyle.HEDGE);
        FurnitureNode hedge = lay(graph, prototype, 500, -960);
        assertEquals(-980, hedge.getBackMiddle().getY(), 0.1, "behind the fence");
        PlotFollowers followers = new PlotFollowers(site.getPlot());
        assertTrue(followers.getNodes().containsAll(List.of(fence, hedge)));
        site.getPlot().setWidth(2200);
        followers.follow();
        assertEquals(2200, fence.getWidth());
        assertEquals(site.getPlot().getArea().getBounds2D().getX(), fence.getArea().getBounds2D().getX(), 1);
    }

    @Test
    void shouldCountTheSoakawaysOfARow() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        PlanSite site = graph.addSite();
        double room = site.getLegendRoom();
        SoakawayNode pits = lay(graph, new SoakawayNode(), 500, -500);
        assertTrue(site.getLegendRoom() > room, "told above the plot");
        double left = pits.getArea().getBounds2D().getX();
        pits.moveHandle(1, new Point2D.Double(left + 610, -500), 0);
        assertEquals(5, pits.getCount());
        assertEquals(left, pits.getArea().getBounds2D().getX(), 1);
        pits.setVolume(1.5);
        SoakawayNode read = PlacedNode.findAll(saveAndRead(graph).getSite(), SoakawayNode.class).get(0);
        assertEquals(5, read.getCount());
        assertEquals(1.5, read.getVolume());
    }

    @Test
    void shouldShowTheRampAndTheFencesOnTheFacades()
    {
        FloorPlanDiagramGraph graph = createHouse();
        PlanSite site = graph.addSite();
        for (int i = 0; i < 4; i++)
        {
            assertEquals(i == 2 ? 0 : 1, graph.getFacades().get(i).getDrawing().getModel().ramps.size(), "hidden from the back only: " + i);
        }
        PlanFacade front = graph.getFacades().get(0);
        double width = front.getDrawing().getModel().ramps.get(0).getBounds2D().getWidth();
        assertEquals(PlacedNode.findAll(site, DrivewayNode.class).get(0).getWidth(), width, 1);
        ParkingNode parking = new ParkingNode();
        parking.setSpaces(3);
        assertTrue(site.addNode(parking, new Point2D.Double(500, 1250)));
        assertEquals(750, front.getDrawing().getModel().ramps.get(0).getBounds2D().getWidth(), 1, "as wide as the parking spaces");
        assertTrue(front.getDrawing().getModel().fenceWalls.isEmpty());
        lay(graph, new FenceNode(), -390, 200);
        assertEquals(1, front.getDrawing().getModel().fenceWalls.size());
        assertEquals(160 - 60, front.getDrawing().getModel().fencePanels.get(0).getHeight(), 0.1);
    }

    @Test
    void shouldWidenTheRampFreelyKeepingItsSlope() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        PlanSite site = graph.addSite();
        DrivewayNode ramp = PlacedNode.findAll(site, DrivewayNode.class).get(0);
        Rectangle2D before = ramp.getArea().getBounds2D();
        // One side alone, far beyond the door
        int left = ramp.getHandles().get(0).point().getX() < ramp.getHandles().get(1).point().getX() ? 0 : 1;
        ramp.moveHandle(left, new Point2D.Double(before.getX() - 400, 1500), 0);
        assertEquals(before.getX() - 400, ramp.getArea().getBounds2D().getX(), 1);
        assertEquals(before.getMaxX(), ramp.getArea().getBounds2D().getMaxX(), 1, "the other side stays");
        assertEquals(70, ramp.getDoorAltitude(), 0.01);
        assertTrue(ramp.isAtDoor());
        // Up to the parking spaces
        ParkingNode parking = new ParkingNode();
        parking.setSpaces(4);
        assertTrue(site.addNode(parking, new Point2D.Double(0, 1200)));
        ramp.moveHandle(left, new Point2D.Double(4, 1500), 8);
        assertEquals(0, ramp.getArea().getBounds2D().getX(), 1);
        assertTrue(site.findNode(new Point2D.Double(400, 1210)) == ramp, "taken by its end at the house");
        assertTrue(site.findNode(new Point2D.Double(400, 1500)) == parking);
        // Slid along the facade, then turned
        Point2D center = ramp.getCenter();
        ramp.dragTo(new Point2D.Double(center.getX() + 200, center.getY() + 10), true, true, 8);
        assertTrue(ramp.isAtDoor());
        assertEquals(200, ramp.getCenter().getX() - center.getX(), 5);
        assertEquals(70, ramp.getDoorAltitude(), 0.01);
        ramp.turnTo(ramp.getAngle() + 5);
        assertFalse(ramp.isAtDoor());
        assertEquals(70, ramp.getDoorAltitude(), 0.01, "still before the garage");
        // Far away it is flat, unless told
        ramp.dragTo(new Point2D.Double(-200, 0), true, true, 8);
        assertEquals(0, ramp.getDoorAltitude(), 0.01);
        ramp.setStartHeight(50);
        DrivewayNode read = PlacedNode.findAll(saveAndRead(graph).getSite(), DrivewayNode.class).get(0);
        assertEquals(50, read.getStartHeight());
        ramp.getMenuChoices(ramp.getCenter(), 20).get(0).action().run();
        assertTrue(ramp.isAtDoor());
        assertEquals(70, ramp.getDoorAltitude(), 0.01);
        assertTrue(ramp.getMenuChoices(ramp.getCenter(), 20).isEmpty());
    }

    @Test
    void shouldGoDownToTheGarageOfABasement()
    {
        FloorPlanDiagramGraph graph = createHouse();
        PlanLevel basement = graph.addLevel(false);
        graph.activate(basement);
        addWall(graph, WallKind.EXTERIOR, 0, 0, 1000, 0);
        addWall(graph, WallKind.EXTERIOR, 1000, 0, 1000, 1200);
        WallNode front = addWall(graph, WallKind.EXTERIOR, 1000, 1200, 0, 1200);
        addWall(graph, WallKind.EXTERIOR, 0, 1200, 0, 0);
        OpeningNode door = new OpeningNode(OpeningKind.GARAGE_DOOR, 240, 200, 1);
        assertTrue(front.addChild(door, new Point2D.Double(0, 0)));
        door.setPosition(600.0);
        PlanSite site = graph.addSite();
        DrivewayNode ramp = PlacedNode.findAll(site, DrivewayNode.class).get(0);
        // The nearest of both doors: brought before the other one, it goes there
        ramp.setLocation(new Point2D.Double(door.getCutPoint(0.5).getX(), 1200));
        assertEquals(door.getCutPoint(0.5).getX(), ramp.getAnchor().getX(), 0.5);
        assertEquals(basement.getAltitude(), ramp.getDoorAltitude(), 0.01);
        assertTrue(ramp.getSlope() < 0);
        boolean isBuried = graph.getVolume().getModel().getFaces().stream()
                .anyMatch(aFace -> aFace.getPlan() == site && aFace.getPoints().stream().anyMatch(p -> p[2] < graph.getSection().getDrawing().getGround() - 100));
        assertTrue(isBuried, "seen in volume");
    }

    @Test
    void shouldGiveThePlotAnyShape()
    {
        FloorPlanDiagramGraph graph = createHouse();
        PlotNode plot = graph.addSite().getPlot();
        assertEquals(4, plot.getSides().size());
        assertTrue(plot.isPropertyShown("width"));
        PlacedNode.MenuChoice add = plot.getMenuChoices(new Point2D.Double(500, -1000), 20).get(0);
        assertEquals("plan.roof.corner.add", add.key());
        add.action().run();
        int moved = 0;
        for (int i = 0; i < plot.getHandles().size(); i++)
        {
            if (plot.getHandles().get(i).point().distance(500, -1000) < 1)
            {
                plot.moveHandle(i, new Point2D.Double(500, -1500), 0);
                moved++;
                break;
            }
        }
        assertEquals(1, moved);
        assertEquals(5, plot.getSides().size());
        assertFalse(plot.isPropertyShown("width"));
        assertEquals(1800.0 * 2800 + 1800 * 500 / 2, PlanDrawing.getSurface(plot.getArea()), 1);
        plot.getMenuChoices(new Point2D.Double(500, -1500), 20).get(0).action().run();
        assertEquals(1800.0 * 2800, PlanDrawing.getSurface(plot.getArea()), 1);
    }

    @Test
    void shouldMakeOnePageOfA4PerPlanSectionAndFacade()
    {
        FloorPlanDiagramGraph graph = createHouse();
        assertTrue(new FloorPlanDiagramGraph().getPages().isEmpty());
        int withoutSite = graph.getPages().size();
        assertEquals(1 + 2 + 2 + 4, withoutSite, "volume, plan, roofs, both sections, four facades");
        graph.addSite();
        List<Page> pages = graph.getPages();
        assertEquals(withoutSite + 1, pages.size());
        for (Page aPage : pages)
        {
            assertEquals(595.28, Math.min(aPage.getWidth(), aPage.getHeight()), 0.01);
            assertEquals(841.89, Math.max(aPage.getWidth(), aPage.getHeight()), 0.01);
            BufferedImage image = new BufferedImage(842, 842, BufferedImage.TYPE_INT_RGB);
            aPage.draw(image.createGraphics());
        }
        assertTrue(((PlanPage) pages.get(1)).getScale() >= 100);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        FileExportService.exportToPdf(graph, out);
        String pdf = new String(out.toByteArray(), StandardCharsets.ISO_8859_1);
        assertEquals(pages.size(), pdf.split("/Type */Page[^s]").length - 1);
    }

    @Test
    void shouldShowEveryPlanInTheFile() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        graph.addSite();
        List<FileView> views = graph.getFileViews();
        assertEquals("volume", views.get(0).group());
        assertTrue(views.get(0).model().startsWith("{"));
        assertEquals("site", views.get(1).group());
        assertEquals(1 + 1 + 2 + 2 + 4, views.size());
        XHTMLPersistenceService persistenceService = new XHTMLPersistenceService(true);
        BeanInjector.getInjector().inject(persistenceService);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        persistenceService.write(graph, out);
        String page = out.toString(StandardCharsets.UTF_8);
        assertEquals(views.size(), page.split("\"group\":", -1).length - 1);
    }

    @Test
    void shouldCutThroughTheRoomChosenAndTellTheEndsOfThePlot() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        PlanSection section = graph.getSection();
        section.setLengthwise(false);
        RoomNode room = null;
        for (INode aNode : graph.getLevels().get(0).getAllNodes())
        {
            room = aNode instanceof RoomNode && aNode.getLocationOnGraph().getX() > 600 ? (RoomNode) aNode : room;
        }
        section.setThroughRoom(room);
        assertTrue(isThroughRoom(section, room));
        assertEquals(1, section.getCuts().size());
        FloorPlanDiagramGraph read = saveAndRead(graph);
        assertNotNull(read.getSection().getThroughRoom());
        double width = section.getDrawing().getBounds().getWidth();
        graph.addSite();
        assertTrue(section.getDrawing().getBounds().getWidth() > width + 300, "up to the ends of the plot");
        section.setThroughRoom(null);
        assertNull(section.getThroughRoom());
    }

    private boolean isThroughRoom(PlanSection section, RoomNode room)
    {
        SectionLine line = section.getLine();
        return !PlanGeometry.getInsideIntervals(line.start(), line.end(),
                room.getBounds().createUnion(new Rectangle2D.Double(620, 100, 340, 900))).isEmpty();
    }

    @Test
    void shouldLetTheUserCorrectTheTableOfSurfaces() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        SurfaceTableNode table = new SurfaceTableNode();
        assertTrue(graph.addNode(table, new Point2D.Double(1500, 0)));
        List<SurfaceLines.Line> lines = table.getLines().getLines();
        int row = 0;
        while (lines.get(row).style() != SurfaceLines.Style.ROOM)
        {
            row++;
        }
        String key = lines.get(row).correction().key();
        table.setLines(new SurfaceLines(table.getLines().automatic(), List.of(new SurfaceLines.Correction(key, "Kitchen", "12,50", "", false))));
        assertEquals("Kitchen", table.getLines().getLines().stream().filter(aLine -> aLine.correction().key().equals(key)).findFirst().get().name());
        FloorPlanDiagramGraph read = saveAndRead(graph);
        SurfaceTableNode again = (SurfaceTableNode) read.getLevels().get(0).getAllNodes().stream().filter(n -> n instanceof SurfaceTableNode)
                .findFirst().get();
        assertArrayEquals(new String[] { "Kitchen", "12,50" }, again.getLines().getLines().stream()
                .filter(aLine -> aLine.name().equals("Kitchen")).map(aLine -> new String[] { aLine.name(), aLine.surface() }).findFirst().get());
        again.setLines(null);
        assertTrue(again.getLines().getLines().stream().noneMatch(aLine -> aLine.name().equals("Kitchen")));
    }

    private int findHandle(PlotNode plot, double x, double y, boolean isAdding)
    {
        for (int i = 0; i < plot.getHandles().size(); i++)
        {
            if (plot.isAddingHandle(i) == isAdding && !plot.isHiddenHandle(i) && plot.getHandles().get(i).point().distance(x, y) < 1)
            {
                return i;
            }
        }
        throw new IllegalArgumentException("No handle at " + x + ", " + y);
    }

    @Test
    void shouldBreakTheSidesOfThePlotAndStraightenThem() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        PlanSite site = graph.addSite();
        PlotNode plot = site.getPlot();
        FenceNode fence = lay(graph, new FenceNode(), -390, 200);
        assertEquals(1, PlacedNode.findAll(site, FenceNode.class).size());
        double surface = PlanDrawing.getSurface(plot.getArea());
        // The "+" of the left side breaks it, with its fence
        Point2D middle = new Point2D.Double(-400, 400);
        int corner = plot.takeHandle(findHandle(plot, -400, 400, true), middle);
        PlotFollowers followers = new PlotFollowers(plot);
        plot.moveHandle(corner, new Point2D.Double(-700, 400), 0);
        followers.follow();
        assertEquals(surface + 2800 * 300 / 2.0, PlanDrawing.getSurface(plot.getArea()), 1);
        List<FenceNode> fences = PlacedNode.findAll(site, FenceNode.class);
        assertEquals(2, fences.size());
        for (FenceNode aFence : fences)
        {
            assertEquals(Math.hypot(1400, 300), aFence.getWidth(), 40, "along its half of the side");
            assertFalse(aFence.isSameAngle(aFence.getAngle(), 90), "turned with it");
        }
        // The line itself moves the whole side
        int side = plot.findHiddenHandle(new Point2D.Double(700, -1000), 10);
        assertTrue(side >= 0 && plot.isHiddenHandle(side));
        plot.moveHandle(side, new Point2D.Double(700, -1200), 0);
        assertEquals(-1200, plot.getArea().getBounds2D().getMinY(), 1);
        plot.moveHandle(plot.findHiddenHandle(new Point2D.Double(700, -1200), 10), new Point2D.Double(700, -1000), 0);
        // Brought back in line, the corner goes
        corner = findHandle(plot, -700, 400, false);
        plot.moveHandle(corner, new Point2D.Double(-403, 400), 8);
        plot.leaveHandle(corner);
        assertEquals(4, plot.getSides().size());
        assertEquals(surface, PlanDrawing.getSurface(plot.getArea()), 1);
        assertNotNull(fence.getGraph());
        assertEquals(5, addCorner(saveAndRead(graph)), "read again");
    }

    private int addCorner(FloorPlanDiagramGraph graph) throws Exception
    {
        PlotNode plot = graph.getSite().getPlot();
        plot.moveHandle(plot.takeHandle(findHandle(plot, -400, 400, true), new Point2D.Double(-400, 400)), new Point2D.Double(-600, 300), 0);
        return saveAndRead(graph).getSite().getPlot().getSides().size();
    }

    @Test
    void shouldSlopeTheGroundBetweenTheLevelsGiven() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        PlanSite site = graph.addSite();
        DrivewayNode ramp = PlacedNode.findAll(site, DrivewayNode.class).get(0);
        double slope = ramp.getSlope();
        assertNull(site.getRelief(), "flat");
        GroundLevelNode back = lay(graph, new GroundLevelNode(), -390, -990);
        assertEquals(new Point2D.Double(-400, -1000), back.getAnchor(), "on the corner of the plot");
        assertFalse(back.isKnown());
        assertNull(site.getRelief(), "still flat");
        back.typeIn("1,5");
        assertEquals(150, back.getHeight());
        back.typeIn("-20");
        assertEquals(-20, back.getHeight());
        back.typeIn("150");
        GroundLevelNode otherBack = lay(graph, new GroundLevelNode(), 1395, -995);
        otherBack.setHeight(150);
        for (int x : new int[] { -400, 1400 })
        {
            lay(graph, new GroundLevelNode(), x, 1800).setHeight(-60);
        }
        assertEquals(150, site.getGroundHeight(new Point2D.Double(500, -999)), 2);
        assertEquals(-60, site.getGroundHeight(new Point2D.Double(500, 1799)), 2);
        assertEquals(0, site.getGroundHeight(new Point2D.Double(500, 1201)), 3, "level before the house");
        double between = site.getGroundHeight(new Point2D.Double(500, -500));
        assertTrue(between > 40 && between < 110, "" + between);
        // The handle goes by steps of 5 cm
        Point2D handle = back.getHandles().get(0).point();
        back.takeHandle(0, handle);
        back.moveHandle(0, new Point2D.Double(handle.getX(), handle.getY() - 23), 8);
        assertEquals(175, back.getHeight());
        back.setHeight(150);
        // The ramp starts lower: it is steeper
        assertTrue(ramp.getSlope() > slope + 5, slope + " " + ramp.getSlope());
        assertEquals(-60, ramp.getEndHeight(), 3);
        // Everywhere it is seen
        assertTrue(graph.getVolume().getModel().isOnRelief());
        PlanSection section = graph.getSection();
        section.setLengthwise(false);
        for (PlanSection aSection : List.of(section, graph.getFacades().get(FacadeSide.LEFT.ordinal())))
        {
            SectionNode.Model model = aSection.getDrawing().getModel();
            double ends = model.groundLine.get(0)[1] - model.groundLine.get(model.groundLine.size() - 1)[1];
            assertEquals(210, Math.abs(ends), 25, aSection.getTitle());
        }
        checkTargets(graph);
        FloorPlanDiagramGraph read = saveAndRead(graph);
        assertEquals(between, read.getSite().getGroundHeight(new Point2D.Double(500, -500)), 0.01);
        // A side moved takes its levels along
        PlotFollowers followers = new PlotFollowers(site.getPlot());
        site.getPlot().moveHandle(site.getPlot().findHiddenHandle(new Point2D.Double(700, -1000), 10), new Point2D.Double(700, -1300), 0);
        followers.follow();
        assertEquals(-1300, back.getAnchor().getY(), 1);
        site.removeNode(PlacedNode.findAll(site, GroundLevelNode.class).toArray(new INode[0]));
        assertNull(site.getRelief());
        assertEquals(slope, ramp.getSlope(), 0.01);
    }

    /**
     * Wherever something of the building is seen on a section or a facade, there is an element to set
     */
    private void checkTargets(FloorPlanDiagramGraph graph)
    {
        List<PlanSection> drawings = new java.util.ArrayList<PlanSection>(graph.getFacades());
        drawings.add(graph.getSection());
        for (PlanSection aDrawing : drawings)
        {
            SectionNode drawing = aDrawing.getDrawing();
            List<SectionTarget> targets = drawing.getTargets();
            java.awt.geom.Area seen = new java.awt.geom.Area(drawing.getModel().elevation.getOutline());
            seen.add(drawing.getModel().inside);
            Rectangle2D frame = seen.getBounds2D();
            for (double x = frame.getMinX() + 3; x < frame.getMaxX(); x += 23)
            {
                for (double y = Math.max(drawing.getModel().bottomAltitude, frame.getMinY()) + 3; y < Math.min(2000, frame.getMaxY()); y += 13)
                {
                    Rectangle2D place = new Rectangle2D.Double(x - 1, y - 1, 2, 2);
                    if (seen.contains(x, y))
                    {
                        assertTrue(targets.stream().anyMatch(aTarget -> aTarget.shape().intersects(place)),
                                aDrawing.getTitle() + ": nothing to set at " + x + ", " + y);
                    }
                }
            }
        }
    }

    private List<Class<?>> getTargetClasses(PlanSection section)
    {
        return section.getDrawing().getTargets().stream().<Class<?>> map(aTarget -> aTarget.node().getClass()).distinct().toList();
    }

    @Test
    void shouldGiveAnElementToSetWhereverSomethingIsSeen()
    {
        FloorPlanDiagramGraph graph = createHouse();
        checkTargets(graph);
        PlanLevel ground = graph.getLevels().get(0);
        PlanLevel storey = graph.addLevel(true);
        PlanLevel basement = graph.addLevel(false);
        graph.activate(basement);
        addWall(graph, WallKind.EXTERIOR, 0, 0, 1000, 0);
        addWall(graph, WallKind.EXTERIOR, 1000, 0, 1000, 1200);
        addWall(graph, WallKind.EXTERIOR, 1000, 1200, 0, 1200);
        addWall(graph, WallKind.EXTERIOR, 0, 1200, 0, 0);
        graph.activate(ground);
        StairsNode stairs = lay(graph, new StairsNode(), 300, 600);
        graph.activate(storey);
        lay(graph, new PlatformNode(), 500, -60);
        graph.activate(ground);
        lay(graph, new PlatformNode(), -100, 600);
        lay(graph, new CanopyNode(), 700, -60);
        BeamNode beam = new BeamNode();
        beam.setEndsOnGraph(new Point2D.Double(1100, 100), new Point2D.Double(1100, 700));
        assertTrue(ground.addNode(beam, beam.getLocation()));
        PlanSite site = graph.addSite();
        lay(graph, new FenceNode(), -390, 200);
        checkTargets(graph);
        PlanSection front = graph.getFacades().get(0);
        for (Class<?> aClass : List.of(WallNode.class, RoofNode.class, FenceNode.class, DrivewayNode.class, PlotNode.class, SectionNode.class))
        {
            assertTrue(getTargetClasses(front).contains(aClass), aClass + " of " + getTargetClasses(front));
        }
        assertTrue(getTargetClasses(graph.getFacades().get(FacadeSide.RIGHT.ordinal())).contains(BeamNode.class));
        for (boolean isLengthwise : new boolean[] { true, false })
        {
            PlanSection section = graph.getSection();
            section.setLengthwise(isLengthwise);
            checkTargets(graph);
            for (Class<?> aClass : List.of(WallNode.class, RoofNode.class, StairsNode.class, LevelPart.class, SectionNode.class, PlotNode.class))
            {
                assertTrue(getTargetClasses(section).contains(aClass), aClass + " of " + getTargetClasses(section));
            }
            assertEquals(3, section.getDrawing().getTargets().stream().filter(aTarget -> aTarget.node() instanceof LevelPart).count());
        }
        assertNotNull(stairs.getGraph());
        assertNotNull(site);
    }

    /**
     * What is measured once per pass ({@link PlanCache}) draws the same plans as when everything is measured each time it is asked,
     * whatever moved before
     */
    @Test
    void shouldDrawTheSamePlansWithWhatIsRememberedDuringAPass()
    {
        FloorPlanDiagramGraph graph = createHouse();
        PlanLevel ground = graph.getLevels().get(0);
        lay(graph, new StairsNode(), 500, 350);
        assertTrue(graph.addNode(new SurfaceTableNode(), new Point2D.Double(1500, 200)));
        PlanSite site = graph.addSite();
        GroundLevelNode level = new GroundLevelNode();
        assertTrue(site.addNode(level, new Point2D.Double(-400, -1000)));
        level.setHeight(150);
        List<PlanSheet> sheets = List.of(ground, graph.getRoofs(), graph.getSection(), graph.getFacades().get(0), graph.getVolume(), site);
        List<Runnable> changes = List.of(() -> {
        }, () -> PlacedNode.findAll(ground, StairsNode.class).get(0).turnTo(90),
                () -> PlacedNode.findAll(ground, StairsNode.class).get(0).putCenter(new Point2D.Double(450, 300)), () -> {
                    WallNode wall = PlacedNode.findAll(ground, WallNode.class).get(0);
                    wall.setLocation(new Point2D.Double(wall.getLocation().getX() + 7, wall.getLocation().getY() - 20));
                }, () -> PlacedNode.findAll(site, DrivewayNode.class).forEach(aNode -> aNode.setWidth(420)),
                () -> level.setHeight(-80),
                () -> ground.setCeilingHeight(270));
        for (int i = 0; i < changes.size(); i++)
        {
            changes.get(i).run();
            for (PlanSheet aSheet : sheets)
            {
                int[] remembered = getPixels(aSheet);
                GeometryCache.setEnabled(false);
                try
                {
                    assertArrayEquals(getPixels(aSheet), remembered, aSheet.getTitle() + " after the change " + i);
                }
                finally
                {
                    GeometryCache.setEnabled(true);
                }
            }
        }
    }

    private int[] getPixels(PlanSheet sheet)
    {
        BufferedImage image = new BufferedImage(1000, 800, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        Rectangle2D bounds = sheet.getClipBounds();
        double scale = Math.min(1000 / bounds.getWidth(), 800 / bounds.getHeight());
        g2.scale(scale, scale);
        g2.translate(-bounds.getX(), -bounds.getY());
        g2.setBackground(Color.WHITE);
        g2.clearRect((int) bounds.getX() - 1, (int) bounds.getY() - 1, (int) bounds.getWidth() + 3, (int) bounds.getHeight() + 3);
        g2.setClip(null);
        sheet.draw(g2);
        g2.dispose();
        return image.getRGB(0, 0, 1000, 800, null, 0, 1000);
    }

    private WallNode addWall(FloorPlanDiagramGraph graph, WallKind kind, double x1, double y1, double x2, double y2)
    {
        WallNode wall = new WallNode(kind);
        wall.setEndsOnGraph(new Point2D.Double(x1, y1), new Point2D.Double(x2, y2));
        assertTrue(graph.addNode(wall, wall.getLocation()));
        return wall;
    }

    @SuppressWarnings("unchecked")
    private <T extends PlacedNode> T lay(FloorPlanDiagramGraph graph, T prototype, double x, double y)
    {
        prototype.enableToolIcon();
        T node = (T) prototype.clone();
        assertTrue(graph.addNode(node, new Point2D.Double(x, y)));
        return node;
    }

    private FloorPlanDiagramGraph saveAndRead(FloorPlanDiagramGraph graph) throws Exception
    {
        XHTMLPersistenceService persistenceService = new XHTMLPersistenceService(false);
        BeanInjector.getInjector().inject(persistenceService);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        persistenceService.write(graph, out);
        return (FloorPlanDiagramGraph) persistenceService.read(new ByteArrayInputStream(out.toByteArray()));
    }
}
