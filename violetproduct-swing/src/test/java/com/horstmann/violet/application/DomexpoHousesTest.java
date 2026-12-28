package com.horstmann.violet.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.horstmann.violet.framework.file.persistence.XMLPersistenceService;
import com.horstmann.violet.preferences.TempDirectoryExtension;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.floorplan.FloorPlanDiagramGraph;
import com.horstmann.violet.product.diagram.floorplan.building.CanopyKind;
import com.horstmann.violet.product.diagram.floorplan.building.CanopyNode;
import com.horstmann.violet.product.diagram.floorplan.building.DormerKind;
import com.horstmann.violet.product.diagram.floorplan.building.OpeningKind;
import com.horstmann.violet.product.diagram.floorplan.building.OpeningNode;
import com.horstmann.violet.product.diagram.floorplan.building.PlanFacade;
import com.horstmann.violet.product.diagram.floorplan.building.RoofCovering;
import com.horstmann.violet.product.diagram.floorplan.building.FacadeSide;
import com.horstmann.violet.product.diagram.floorplan.building.PlanLevel;
import com.horstmann.violet.product.diagram.floorplan.building.RoofElementKind;
import com.horstmann.violet.product.diagram.floorplan.building.RoofElementNode;
import com.horstmann.violet.product.diagram.floorplan.building.RoofKind;
import com.horstmann.violet.product.diagram.floorplan.building.RoofNode;
import com.horstmann.violet.product.diagram.floorplan.building.WallCladding;
import com.horstmann.violet.product.diagram.floorplan.building.WallKind;
import com.horstmann.violet.product.diagram.floorplan.building.WallNode;

/**
 * Houses as they are seen in the show villages around Paris, drawn with the tools of the building plan: porches hollowed under the
 * roof, storeys coming out over the entrance, flat roofs one walks on, towers, gables, dormers in the facade
 */
@ExtendWith(TempDirectoryExtension.class)
public class DomexpoHousesTest
{
    @Test
    void shouldHollowAPorchUnderTheRoof() throws Exception
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        walls(graph, 0, 0, 1100, 0, 1100, 750, 700, 750, 700, 600, 450, 600, 450, 750, 0, 750);
        opening(graph, OpeningKind.FRENCH_WINDOW, 180, 215, 2, 220, 750);
        opening(graph, OpeningKind.ENTRY_DOOR, 90, 215, 1, 580, 600);
        opening(graph, OpeningKind.GARAGE_DOOR, 240, 200, 1, 900, 750);
        RoofNode roof = roof(graph, RoofKind.TWO_SLOPES, 300, 300);
        roof.setOutlineOnGraph(rectangle(0, 0, 1100, 750));
        roof.setPitch(100);
        dormer(graph, DormerKind.HIPPED, 250, 650);
        dormer(graph, DormerKind.HIPPED, 850, 650);
        write(graph, "porch-middle", 25);
    }

    @Test
    void shouldHollowAPorchAtACorner() throws Exception
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        walls(graph, 0, 0, 1000, 0, 1000, 550, 500, 550, 500, 750, 0, 750);
        opening(graph, OpeningKind.ENTRY_DOOR, 90, 215, 1, 580, 550);
        RoofNode roof = roof(graph, RoofKind.TWO_SLOPES, 300, 300);
        roof.setOutlineOnGraph(rectangle(0, 0, 1000, 750));
        roof.setPitch(80);
        assertTrue(roof.isPropertyShown("posts")); // its free corner stands on a post
        write(graph, "porch-corner", 25);
    }

    @Test
    void shouldBringAStoreyOutOverTheEntrance() throws Exception
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        walls(graph, 0, 0, 1200, 0, 1200, 700, 0, 700);
        opening(graph, OpeningKind.SLIDING_BAY, 240, 215, 2, 300, 700);
        opening(graph, OpeningKind.ENTRY_DOOR, 90, 215, 1, 850, 700);
        PlanLevel storey = emptyLevel(graph);
        walls(graph, 700, 0, 1100, 0, 1100, 850, 700, 850);
        opening(graph, OpeningKind.WINDOW, 160, 115, 2, 900, 850);
        roof(graph, RoofKind.FLAT, 900, 300);
        RoofNode lower = roof(graph, RoofKind.FLAT, 300, 300);
        assertEquals(1200, lower.getBounds().getWidth(), 1); // around the storey
        assertFalse(lower.getGuardRail());
        assertTrue(storey.getElevation() > 0);
        write(graph, "overhang", 25);
    }

    @Test
    void shouldWalkOnTheFlatRoofOfTheAnnex() throws Exception
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        walls(graph, 0, 0, 800, 0, 800, 200, 1200, 200, 1200, 700, 800, 700, 800, 800, 0, 800);
        emptyLevel(graph);
        walls(graph, 0, 0, 800, 0, 800, 800, 0, 800);
        opening(graph, OpeningKind.FRENCH_WINDOW, 120, 215, 2, 800, 450);
        opening(graph, OpeningKind.WINDOW, 120, 115, 2, 250, 800);
        roof(graph, RoofKind.FOUR_SLOPES, 300, 300).setOverhang(30);
        RoofNode terrace = roof(graph, RoofKind.FLAT, 1000, 400);
        assertTrue(terrace.getGuardRail()); // a door opens onto it
        write(graph, "roof-terrace", 35);
    }

    @Test
    void shouldRaiseATowerBesideTheRoof() throws Exception
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        walls(graph, 0, 0, 1300, 0, 1300, 700, 850, 700, 850, 850, 500, 850, 500, 700, 0, 700);
        opening(graph, OpeningKind.ENTRY_DOOR, 90, 215, 1, 700, 850);
        emptyLevel(graph);
        walls(graph, 500, 450, 850, 450, 850, 850, 500, 850);
        opening(graph, OpeningKind.WINDOW, 100, 115, 2, 675, 850);
        RoofNode tower = roof(graph, RoofKind.FOUR_SLOPES, 600, 700);
        tower.setPitch(100);
        tower.setOverhang(20);
        RoofNode main = roof(graph, RoofKind.TWO_SLOPES, 200, 300);
        main.setPitch(100);
        write(graph, "tower", 25);
        assertTrue(main.getBounds().getWidth() > 1200, main.getBounds().toString());
    }

    @Test
    void shouldInterruptTheEavesByDormersInTheFacade() throws Exception
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        walls(graph, 0, 0, 1000, 0, 1000, 800, 0, 800);
        RoofNode main = roof(graph, RoofKind.TWO_SLOPES, 300, 300);
        main.setPitch(100);
        main.setStart(150);
        main.setOverhang(20);
        roof(graph, RoofKind.TWO_SLOPES, 500, 790);
        RoofElementNode gabled = dormer(graph, DormerKind.GABLED, 170, 780);
        assertEquals(800, gabled.getBounds().getMaxY(), 0.5); // laid near the facade, it goes on it
        dormer(graph, DormerKind.HIPPED, 830, 795);
        write(graph, "facade-dormers", 25);
    }

    @Test
    void shouldEndAGableInAPoint() throws Exception
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        walls(graph, 0, 0, 900, 0, 1050, 350, 900, 700, 0, 700);
        roof(graph, RoofKind.TWO_SLOPES, 300, 300).setPitch(100);
        write(graph, "prow", 60);
    }

    @Test
    void shouldLayARoofOverNoWall() throws Exception
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        walls(graph, 0, 0, 1000, 0, 1000, 800, 0, 800);
        roof(graph, RoofKind.TWO_SLOPES, 300, 300).setPitch(100);
        graph.activate(graph.getRoofs());
        RoofNode porch = new RoofNode(RoofKind.TWO_SLOPES);
        assertTrue(graph.addNode(porch, new Point2D.Double(-300, 400)));
        graph.getRoofs().settle();
        porch.setOutlineOnGraph(rectangle(-350, 200, 350, 400));
        assertTrue(porch.isPropertyShown("posts"));
        write(graph, "gable-porch", 300);
    }

    @Test
    void shouldHideAHippedRoofBehindParapets() throws Exception
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        double[] outline = { 0, 0, 1100, 0, 1100, 900, 750, 900, 750, 800, 400, 800, 400, 900, 0, 900 };
        walls(graph, outline);
        graph.addLevel(true);
        RoofNode main = roof(graph, RoofKind.FOUR_SLOPES, 500, 300);
        main.setOverhang(20);
        for (int x : new int[] { 0, 750 })
        {
            RoofNode front = roof(graph, RoofKind.FLAT, x + 200, 850);
            front.setOutlineOnGraph(rectangle(x, 800, x == 0 ? 400 : 350, 100));
        }
        write(graph, "parapets", 25);
    }

    @Test
    void shouldLeanTheGarageRoofOnTheFacade() throws Exception
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        walls(graph, 0, 0, 1000, 0, 1000, 700, 600, 700, 600, 850, 0, 850, 0, 700);
        opening(graph, OpeningKind.GARAGE_DOOR, 240, 200, 1, 200, 850);
        emptyLevel(graph);
        walls(graph, 0, 0, 1000, 0, 1000, 700, 0, 700);
        roof(graph, RoofKind.TWO_SLOPES, 300, 300).setPitch(70);
        roof(graph, RoofKind.ONE_SLOPE, 300, 780);
        write(graph, "lean-to", 25);
    }

    @Test
    void shouldCoverAModernHouseWithSeveralMaterials() throws Exception
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        // The front in three parts: wood around the entrance, brick, render
        walls(graph, 0, 0, 1200, 0, 1200, 800, 800, 800, 500, 800, 0, 800);
        List<WallNode> walls = new ArrayList<WallNode>();
        graph.getLevels().get(0).getAllNodes().forEach(aNode -> walls.add((WallNode) aNode));
        walls.get(2).setCladding(WallCladding.BRICK);
        walls.get(3).setCladding(WallCladding.WOOD);
        opening(graph, OpeningKind.ENTRY_DOOR, 90, 215, 1, 650, 800);
        opening(graph, OpeningKind.SLIDING_BAY, 300, 215, 2, 250, 800);
        CanopyNode canopy = canopy(graph, CanopyKind.ROOF, 650, 880);
        assertEquals(CanopyKind.ROOF, canopy.getKind());
        canopy.setDepth(120);
        assertFalse(canopy.getPosts()); // the facade carries it
        canopy.setDepth(300);
        assertTrue(canopy.getPosts());
        canopy(graph, CanopyKind.PERGOLA, 1300, 400);
        PlanLevel storey = graph.addLevel(true);
        storey.getAllNodes().forEach(aNode -> ((WallNode) aNode).setCladding(WallCladding.DARK_RENDER));
        opening(graph, OpeningKind.WINDOW, 160, 115, 2, 300, 800);
        RoofNode roof = roof(graph, RoofKind.TWO_SLOPES, 300, 300);
        roof.setPitch(60);
        graph.activate(graph.getRoofs());
        RoofElementNode panels = new RoofElementNode(RoofElementKind.SOLAR_PANELS);
        assertTrue(graph.addNode(panels, new Point2D.Double(400, 600)));
        dormer(graph, DormerKind.ARCHED, 900, 700);
        write(graph, "materials", 25);
        FloorPlanDiagramGraph copy = saveAndLoad(graph);
        List<INode> copies = copy.getLevels().get(0).getAllNodes().stream().filter(aNode -> aNode instanceof CanopyNode).toList();
        assertEquals(2, copies.size());
        assertEquals(1, copies.stream().filter(aNode -> ((CanopyNode) aNode).getKind() == CanopyKind.PERGOLA).count());
        assertEquals(2, copy.getLevels().get(0).getAllNodes().stream()
                .filter(aNode -> aNode instanceof WallNode && ((WallNode) aNode).getCladding() != WallCladding.RENDER).count());
        assertEquals(copy.getVolume().getClipBounds(), graph.getVolume().getClipBounds());
    }

    @Test
    void shouldCoverARoofAfterItsPitchAndKeepTheChoiceOfTheUserAndTheFacadesInTheFile() throws Exception
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        walls(graph, 0, 0, 1000, 0, 1000, 800, 0, 800);
        RoofNode roof = roof(graph, RoofKind.TWO_SLOPES, 500, 300);
        assertEquals(100, roof.getPitch()); // the usual one, not the one of the south
        assertEquals(RoofCovering.INTERLOCKING, roof.getCovering());
        roof.setPitch(30);
        assertEquals(RoofCovering.CANAL, roof.getCovering());
        roof.setPitch(8);
        assertEquals(RoofCovering.METAL, roof.getCovering());
        roof.setPitch(100);
        roof.setCovering(RoofCovering.SLATE);

        FloorPlanDiagramGraph read = saveAndLoad(graph);
        RoofNode readRoof = read.getRoofs().getAllNodes().stream().filter(aNode -> aNode instanceof RoofNode).map(aNode -> (RoofNode) aNode)
                .findFirst().orElseThrow();
        assertEquals(RoofCovering.SLATE, readRoof.getCovering());
        assertEquals(100, readRoof.getPitch());
        List<FacadeSide> sides = read.getFacades().stream().map(PlanFacade::getFacadeSide).toList();
        assertEquals(List.of(FacadeSide.values()), sides);
    }

    private CanopyNode canopy(FloorPlanDiagramGraph graph, CanopyKind kind, double x, double y)
    {
        CanopyNode prototype = new CanopyNode();
        prototype.enableToolIcon();
        CanopyNode canopy = (CanopyNode) prototype.clone();
        canopy.setKind(kind);
        assertTrue(graph.addNode(canopy, new Point2D.Double(x, y)));
        return canopy;
    }

    private FloorPlanDiagramGraph saveAndLoad(FloorPlanDiagramGraph graph) throws Exception
    {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        XMLPersistenceService service = new XMLPersistenceService();
        service.write(graph, out);
        return (FloorPlanDiagramGraph) service.read(new ByteArrayInputStream(out.toByteArray()));
    }

    private void walls(FloorPlanDiagramGraph graph, double... outline)
    {
        for (int i = 0; i < outline.length; i += 2)
        {
            WallNode wall = new WallNode(WallKind.EXTERIOR);
            wall.setEndsOnGraph(new Point2D.Double(outline[i], outline[i + 1]),
                    new Point2D.Double(outline[(i + 2) % outline.length], outline[(i + 3) % outline.length]));
            assertTrue(graph.addNode(wall, wall.getLocation()));
        }
    }

    /**
     * @return a new highest level, without the walls copied from the one below
     */
    private PlanLevel emptyLevel(FloorPlanDiagramGraph graph)
    {
        PlanLevel level = graph.addLevel(true);
        new ArrayList<INode>(level.getAllNodes()).stream().filter(aNode -> aNode instanceof WallNode).forEach(level::removeNode);
        return level;
    }

    private OpeningNode opening(FloorPlanDiagramGraph graph, OpeningKind kind, int width, int height, int leaves, double x, double y)
    {
        OpeningNode opening = new OpeningNode(kind, width, height, leaves);
        assertTrue(graph.addNode(opening, new Point2D.Double(x, y)));
        return opening;
    }

    private RoofNode roof(FloorPlanDiagramGraph graph, RoofKind kind, double x, double y)
    {
        graph.activate(graph.getRoofs());
        RoofNode roof = new RoofNode(kind);
        assertTrue(graph.addNode(roof, new Point2D.Double(x, y)));
        graph.getRoofs().settle();
        return roof;
    }

    private RoofElementNode dormer(FloorPlanDiagramGraph graph, DormerKind form, double x, double y)
    {
        graph.activate(graph.getRoofs());
        RoofElementNode dormer = new RoofElementNode(form);
        assertTrue(graph.addNode(dormer, new Point2D.Double(x, y)));
        return dormer;
    }

    private List<Point2D> rectangle(double x, double y, double width, double height)
    {
        return List.of(new Point2D.Double(x, y), new Point2D.Double(x + width, y), new Point2D.Double(x + width, y + height),
                new Point2D.Double(x, y + height));
    }

    /**
     * Writes the volume, the section and the plans of a house, only to look at them (-Dviolet.bench.images=folder)
     */
    private void write(FloorPlanDiagramGraph graph, String name, double azimuth) throws Exception
    {
        graph.getVolume().lookFrom(azimuth, 20);
        write(graph.getVolume(), name + "-volume");
        write(graph.getSection(), name + "-section");
        write(graph.getRoofs(), name + "-roofs");
        for (PlanFacade aFacade : graph.getFacades())
        {
            write(aFacade, name + "-" + aFacade.getFacadeSide().name().toLowerCase());
        }
        for (int i = 0; i < graph.getLevels().size(); i++)
        {
            write(graph.getLevels().get(i), name + "-plan" + i);
        }
    }

    private void write(IGraph graph, String name) throws Exception
    {
        Rectangle2D bounds = graph.getClipBounds();
        BufferedImage image = new BufferedImage((int) bounds.getWidth() + 41, (int) bounds.getHeight() + 41, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, image.getWidth(), image.getHeight());
        g2.translate(20 - bounds.getX(), 20 - bounds.getY());
        graph.draw(g2);
        g2.dispose();
        String folder = System.getProperty("violet.bench.images");
        if (folder != null)
        {
            ImageIO.write(image, "png", new File(folder, "dom-" + name + ".png"));
        }
    }

    @BeforeAll
    static void registerBeans()
    {
        NavigationToolTest.registerBeans();
    }
}
