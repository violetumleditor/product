package com.horstmann.violet.product.diagram.floorplan.building;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Container;
import java.awt.geom.Area;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import java.util.List;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.horstmann.violet.framework.file.persistence.XHTMLPersistenceService;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanFactory;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.userpreferences.LaunchingPreferences;
import com.horstmann.violet.product.diagram.floorplan.FloorPlanDiagramGraph;

/**
 * What carries and closes a house: insulated partitions, posts, beams, stairs around a partition, a storey above a lower roof
 */
class HouseStructureTest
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
     * A garage beside a room, an insulated partition between them, a storey over a part of the house, stairs around a partition
     */
    private FloorPlanDiagramGraph createHouseWithGarage()
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        double[][] ground = { { 0, 0, 1000, 0 }, { 1000, 0, 1000, 1200 }, { 1000, 1200, 0, 1200 }, { 0, 1200, 0, 0 } };
        for (double[] w : ground)
        {
            addWall(graph, WallKind.EXTERIOR, w[0], w[1], w[2], w[3]);
        }
        graph.addLevel(true);
        PlanLevel first = graph.getLevels().get(1);
        for (WallNode aWall : WallLinks.findWalls(first))
        {
            first.removeNode(aWall);
        }
        graph.activate(first);
        double[][] storey = { { 400, 250, 1000, 250 }, { 1000, 250, 1000, 950 }, { 1000, 950, 400, 950 }, { 400, 950, 400, 250 } };
        for (double[] w : storey)
        {
            addWall(graph, WallKind.EXTERIOR, w[0], w[1], w[2], w[3]);
        }
        graph.activate(graph.getLevels().get(0));
        return graph;
    }

    @Test
    void shouldInsulateThePartitionOfAGarage() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouseWithGarage();
        PlanLevel ground = graph.getLevels().get(0);
        WallNode partition = addWall(graph, WallKind.PARTITION, 32, 600, 968, 600);
        assertEquals(7, partition.getBlockThickness());
        partition.setPartition(PartitionKind.INSULATED);
        assertEquals(14, partition.getBlockThickness());
        // A bearing wall insulated on one side meets it: neither notch nor hole at the corner
        WallNode bearing = addWall(graph, WallKind.INTERIOR, 500, 607, 500, 900);
        bearing.setInsulationThickness(10);
        Area walls = ground.getWallLayout().getSolidUnion();
        assertTrue(walls.contains(491, 607, 18, 5));
        assertEquals(1, PlanGeometry.getLoops(ground.getWallLayout().findEnclosure(new Point2D.Double(500, 300))).size());
        FloorPlanDiagramGraph read = saveAndRead(graph);
        WallNode again = WallLinks.findWalls(read.getLevels().get(0)).stream().filter(aWall -> aWall.getKind() == WallKind.PARTITION).findFirst().get();
        assertEquals(PartitionKind.INSULATED, again.getPartition());
        partition.setPartition(PartitionKind.SIMPLE);
        assertEquals(7, partition.getBlockThickness());
    }

    @Test
    void shouldCarryABeamByPosts() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouseWithGarage();
        PlanLevel ground = graph.getLevels().get(0);
        BeamNode beam = new BeamNode();
        beam.setEndsOnGraph(new Point2D.Double(700, 32), new Point2D.Double(700, 1168));
        assertTrue(graph.addNode(beam, beam.getLocation()));
        assertEquals(ground.getStructureHeight(), beam.getTopAltitude(), 0.01);
        assertEquals(ground.getStructureHeight() - 20, beam.getUnderside(), 0.01);
        // Dropped near the beam, it lines up with it
        PostNode post = lay(graph, new PostNode(), 703, 640);
        assertEquals(new Rectangle2D.Double(690, post.getArea().getBounds2D().getY(), 20, 20), post.getArea().getBounds2D());
        assertEquals(beam.getUnderside(), post.getTopAltitude(), 0.01);
        assertEquals(0, post.getBottomAltitude(), 0.01);
        assertFalse(post.isInOpenAir());
        RoomNode room = new RoomNode();
        graph.addNode(room, new Point2D.Double(200, 200));
        Area floor = ground.getWallLayout().findEnclosure(new Point2D.Double(200, 200));
        assertEquals(PlanDrawing.getSurface(floor) - 400, ground.measureRoom(floor, room).habitable(), 0.001);
        FloorPlanDiagramGraph read = saveAndRead(graph);
        assertEquals(1, read.getLevels().get(0).getPosts().size());
        assertEquals(1136, read.getLevels().get(0).getBeams().get(0).getLength(), 0.01);
        beam.setHeight(40);
        assertEquals(ground.getStructureHeight() - 40, post.getTopAltitude(), 0.01);
    }

    @Test
    void shouldKeepAWindowAboveTheRoofOfALowerStorey()
    {
        FloorPlanDiagramGraph graph = createHouseWithGarage();
        PlanLevel first = graph.getLevels().get(1);
        RoofNode lower = new RoofNode();
        lower.setOutlineOnGraph(List.of(new Point2D.Double(0, 0), new Point2D.Double(1000, 0), new Point2D.Double(1000, 1200), new Point2D.Double(0, 1200)));
        lower.setPitch(33);
        assertTrue(graph.getRoofs().addNode(lower, lower.getLocation()));
        graph.activate(first);
        WallNode west = WallLinks.findWalls(first).stream().filter(aWall -> aWall.getEndOnGraph().equals(new Point2D.Double(400, 250))).findFirst().get();
        OpeningNode window = new OpeningNode(OpeningKind.WINDOW, 40, 65, 1);
        assertTrue(west.addChild(window, new Point2D.Double(0, 0)));
        window.setPosition(330.0);
        double roof = graph.getRoofs().getRoofModel().getRoofBodies().get(0).getTop(398, 600);
        assertTrue(first.getElevation() + window.getSill() >= roof, window.getSill() + " / " + (roof - first.getElevation()));
        window.setSill(20);
        assertEquals(20, window.getSill(), "the user decides");
    }

    @Test
    void shouldCarryThePartitionBetweenTwoFlightsUpToAGuardRail()
    {
        FloorPlanDiagramGraph graph = createHouseWithGarage();
        PlanLevel first = graph.getLevels().get(1);
        StairsNode stairs = lay(graph, new StairsNode(), 700, 600);
        stairs.setKind(StairsKind.HALF_TURN);
        assertTrue(first.getRailWalls().isEmpty());
        Area between = stairs.getStairwell();
        between.subtract(stairs.getStepsArea());
        Rectangle2D gap = between.getBounds2D();
        boolean isUpright = gap.getHeight() > gap.getWidth();
        addWall(graph, WallKind.PARTITION, isUpright ? gap.getCenterX() : gap.getMinX(), isUpright ? gap.getMinY() : gap.getCenterY(),
                isUpright ? gap.getCenterX() : gap.getMaxX(), isUpright ? gap.getMaxY() : gap.getCenterY());
        assertFalse(first.getRailWalls().isEmpty());
        assertTrue(gap.contains(first.getRailWalls().getBounds2D()));
    }

    @Test
    void shouldDimensionADoorOnceInTheLargerRoom()
    {
        FloorPlanDiagramGraph graph = createHouseWithGarage();
        PlanLevel ground = graph.getLevels().get(0);
        WallNode partition = addWall(graph, WallKind.PARTITION, 300, 32, 300, 1168);
        OpeningNode door = new OpeningNode(OpeningKind.INTERIOR_DOOR, 73, 204, 1);
        assertTrue(partition.addChild(door, new Point2D.Double(0, 0)));
        door.setPosition(500.0);
        List<RoomDimension> chains = ground.getRoomDimensions().stream().filter(RoomDimension::isChain).toList();
        assertEquals(1, chains.size());
        assertTrue(chains.get(0).getLines().get(0).getX1() > 300);
    }

    @Test
    void shouldTellTheAltitudesFromTheNaturalGround()
    {
        FloorPlanDiagramGraph graph = createHouseWithGarage();
        SectionNode drawing = graph.getSection().getDrawing();
        PlanLevel ground = graph.getLevels().get(0);
        PlanLevel first = graph.getLevels().get(1);
        assertEquals(70, drawing.getFloorAboveGround());
        drawing.setFloorAboveGround(45);
        assertEquals(-45, drawing.getGround());
        assertEquals(45, ground.getAltitude());
        assertEquals(first.getElevation() + 45, first.getAltitude());
    }

    @Test
    void shouldRaiseTheGroundFloorWithItsCrawlSpace()
    {
        FloorPlanDiagramGraph graph = createHouseWithGarage();
        SectionNode drawing = graph.getSection().getDrawing();
        PlanLevel ground = graph.getLevels().get(0);
        assertEquals(60, ground.getCrawlSpace());
        ground.setCrawlSpace(40);
        assertEquals(50, drawing.getFloorAboveGround());
        assertEquals(50, ground.getAltitude());
        ground.setCrawlSpace(80);
        assertEquals(90, drawing.getFloorAboveGround());
        ground.setCrawlSpace(0);
        assertEquals(10, drawing.getFloorAboveGround());
        // A basement doesn't move the ground floor, nor does its own crawl space
        ground.setCrawlSpace(40);
        PlanLevel basement = graph.addLevel(false);
        basement.setCrawlSpace(0);
        assertEquals(50, drawing.getFloorAboveGround());
        // An altitude typed wins, until the automatic one is typed again
        drawing.setFloorAboveGround(70);
        ground.setCrawlSpace(80);
        assertEquals(70, drawing.getFloorAboveGround());
        drawing.setFloorAboveGround(90);
        ground.setCrawlSpace(60);
        assertEquals(70, drawing.getFloorAboveGround());
    }

    @Test
    void shouldChooseTheCrawlSpaceInBlocksOrCentimeters()
    {
        PlanEditors.CrawlSpaceEditor editor = new PlanEditors.CrawlSpaceEditor();
        editor.setValue(60);
        Container panel = (Container) editor.getCustomEditor();
        JCheckBox checkBox = find(panel, JCheckBox.class);
        JComboBox<?> comboBox = find(panel, JComboBox.class);
        assertTrue(checkBox.isSelected());
        assertEquals(2, comboBox.getSelectedIndex());
        comboBox.setSelectedIndex(3);
        assertEquals(80, editor.getValue());
        comboBox.setSelectedItem("55");
        assertEquals(55, editor.getValue());
        assertEquals("55 cm", comboBox.getSelectedItem());
        comboBox.setSelectedItem("2");
        assertEquals(40, editor.getValue());
        assertEquals(1, comboBox.getSelectedIndex());
        comboBox.setSelectedItem("?");
        assertEquals(40, editor.getValue());
        checkBox.doClick();
        assertEquals(0, editor.getValue());
        assertFalse(comboBox.isEnabled());
        checkBox.doClick();
        assertEquals(40, editor.getValue());
    }

    private static <T> T find(Container container, Class<T> type)
    {
        return Arrays.stream(container.getComponents()).filter(type::isInstance).map(type::cast).findFirst().orElseThrow();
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
