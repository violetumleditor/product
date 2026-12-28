package com.horstmann.violet.product.diagram.floorplan.building;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.horstmann.violet.application.OnEventDispatchThread;
import com.horstmann.violet.framework.file.GraphFile;
import com.horstmann.violet.framework.file.chooser.IFileChooserService;
import com.horstmann.violet.framework.file.chooser.JFileChooserService;
import com.horstmann.violet.framework.file.persistence.IFilePersistenceService;
import com.horstmann.violet.framework.file.persistence.XHTMLPersistenceService;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanFactory;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.userpreferences.DefaultUserPreferencesDao;
import com.horstmann.violet.framework.userpreferences.IUserPreferencesDao;
import com.horstmann.violet.framework.userpreferences.LaunchingPreferences;
import com.horstmann.violet.framework.util.ScreenDrawing;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.floorplan.FloorPlanDiagramGraph;
import com.horstmann.violet.workspace.Workspace;
import com.horstmann.violet.workspace.editorpart.EditorPart;
import com.horstmann.violet.workspace.editorpart.behavior.UndoRedoCompoundBehavior;

/**
 * The style of each dimension, chosen by a right click; where the windows and doors lie in the thickness of the walls
 */
@ExtendWith(OnEventDispatchThread.class)
class DimensionAndJoineryTest
{
    @BeforeAll
    static void registerBeans()
    {
        if (!BeanFactory.getFactory().contains(LaunchingPreferences.class))
        {
            BeanFactory.getFactory().register(LaunchingPreferences.class, new LaunchingPreferences(new String[] { "-english" }));
        }
        if (!BeanFactory.getFactory().contains(IFileChooserService.class))
        {
            BeanFactory.getFactory().register(IUserPreferencesDao.class, new DefaultUserPreferencesDao());
            BeanFactory.getFactory().register(IFileChooserService.class, new JFileChooserService());
            BeanFactory.getFactory().register(IFilePersistenceService.class, new XHTMLPersistenceService());
        }
    }

    /**
     * A house of 10 m x 8 m with a window and a door in front, a roof, its plot, stairs
     */
    private Workspace createWorkspace()
    {
        GraphFile graphFile = new GraphFile(FloorPlanDiagramGraph.class);
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) graphFile.getGraph();
        addWall(graph, WallKind.EXTERIOR, 0, 0, 1000, 0);
        addWall(graph, WallKind.EXTERIOR, 1000, 0, 1000, 800);
        addWall(graph, WallKind.EXTERIOR, 1000, 800, 0, 800);
        addWall(graph, WallKind.EXTERIOR, 0, 800, 0, 0);
        assertTrue(graph.addNode(new OpeningNode(OpeningKind.WINDOW, 120, 115, 2), new Point2D.Double(300, 800)));
        assertTrue(graph.addNode(new OpeningNode(OpeningKind.ENTRY_DOOR, 90, 215, 1), new Point2D.Double(700, 800)));
        RoofNode roof = new RoofNode();
        roof.setOutlineOnGraph(List.of(new Point2D.Double(0, 0), new Point2D.Double(1000, 0), new Point2D.Double(1000, 800),
                new Point2D.Double(0, 800)));
        assertTrue(graph.getRoofs().addNode(roof, roof.getLocation()));
        RoofElementNode skylight = new RoofElementNode(RoofElementKind.SKYLIGHT);
        assertTrue(graph.getRoofs().addNode(skylight, new Point2D.Double(400, 650)));
        graph.addSite();
        graph.activate(graph.getLevels().get(0));
        Workspace workspace = new Workspace(graphFile);
        workspace.getAWTComponent();
        return workspace;
    }

    private WallNode addWall(FloorPlanDiagramGraph graph, WallKind kind, double x1, double y1, double x2, double y2)
    {
        WallNode wall = new WallNode(kind);
        wall.setEndsOnGraph(new Point2D.Double(x1, y1), new Point2D.Double(x2, y2));
        assertTrue(graph.addNode(wall, wall.getLocation()));
        return wall;
    }

    private OpeningNode getOpening(FloorPlanDiagramGraph graph, OpeningKind kind)
    {
        for (INode aNode : graph.getLevels().get(0).getAllNodes())
        {
            if (aNode instanceof OpeningNode && ((OpeningNode) aNode).getKind() == kind)
            {
                return (OpeningNode) aNode;
            }
        }
        throw new AssertionError("no " + kind);
    }

    @Test
    void shouldGiveEveryDimensionOfEverySheetItsOwnStyleAndUndoIt() throws Exception
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        MoveRoomDimensionBehavior behavior = editorPart.getBehaviorManager().getBehaviors(MoveRoomDimensionBehavior.class).get(0);
        UndoRedoCompoundBehavior undoRedo = editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);
        List<PlanSheet> sheets = new ArrayList<PlanSheet>(List.of(graph.getLevels().get(0), graph.getRoofs(), graph.getSite(), graph.getSection()));
        sheets.addAll(graph.getFacades());
        for (PlanSheet aSheet : sheets)
        {
            graph.activate(aSheet);
            List<DrawnDimension> dimensions = aSheet.getDrawnDimensions();
            assertFalse(dimensions.isEmpty(), "no dimension on " + aSheet.getTitle());
            for (DrawnDimension aDimension : dimensions)
            {
                String name = aSheet.getTitle() + " " + aDimension.row() + " " + aDimension.key();
                assertEquals(DimensionStyle.NORMAL, aDimension.style(), name);
                assertEquals(1, dimensions.stream().filter(aDimension::isSame).count(), "two with the same name: " + name);
            }
            int[] before = getPixels(aSheet, false);
            for (DrawnDimension aDimension : List.of(dimensions.get(0), dimensions.get(dimensions.size() / 2), dimensions.get(dimensions.size() - 1)))
            {
                String name = aSheet.getTitle() + " " + aDimension.row() + " " + aDimension.key();
                behavior.setStyle(List.of(aDimension), DimensionStyle.SCREEN_ONLY);
                List<DrawnDimension> after = aSheet.getDrawnDimensions();
                assertEquals(dimensions.size(), after.size(), "still found: " + name);
                for (DrawnDimension anOther : after)
                {
                    assertEquals(anOther.isSame(aDimension) ? DimensionStyle.SCREEN_ONLY : DimensionStyle.NORMAL, anOther.style(), name);
                }
                assertFalse(Arrays.equals(before, getPixels(aSheet, false)), "not printed: " + name);
                assertFalse(Arrays.equals(getPixels(aSheet, true), getPixels(aSheet, false)), "seen on the screen: " + name);
                undoRedo.undo();
                assertArrayEquals(before, getPixels(aSheet, false), "undone: " + name);
                undoRedo.redo();
                assertEquals(1, aSheet.getDrawnDimensions().stream().filter(d -> d.style() == DimensionStyle.SCREEN_ONLY).count(), name);
                behavior.setStyle(List.of(aSheet.getDrawnDimensions().stream().filter(aDimension::isSame).findFirst().orElseThrow()),
                        DimensionStyle.NORMAL);
                assertArrayEquals(before, getPixels(aSheet, false), "normal again: " + name);
            }
            assertNull(aSheet.getDimensionStylesText(), aSheet.getTitle());
        }
    }

    @Test
    void shouldKeepTheStyleOfADimensionWithTheWindowItMeasuresAndInTheFile() throws Exception
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        MoveRoomDimensionBehavior behavior = editorPart.getBehaviorManager().getBehaviors(MoveRoomDimensionBehavior.class).get(0);
        PlanLevel ground = graph.getLevels().get(0);
        OpeningNode window = getOpening(graph, OpeningKind.WINDOW);
        String key = window.getId() + ":out";
        DrawnDimension width = find(ground, key);
        assertEquals(120, width.line().getP1().distance(width.line().getP2()), 0.01);
        // The whole line at once
        List<DrawnDimension> row = behavior.getRow(width);
        assertEquals(5, row.size());
        behavior.setStyle(row, DimensionStyle.LIGHT);
        assertEquals(5, ground.getDrawnDimensions().stream().filter(d -> d.style() == DimensionStyle.LIGHT).count());
        window.setPosition(window.getPosition() + 40);
        assertEquals(DimensionStyle.LIGHT, find(ground, key).style());
        assertNotEquals(width.line().getX1(), find(ground, key).line().getX1());
        FloorPlanDiagramGraph read = saveAndRead(graph);
        assertEquals(5, read.getLevels().get(0).getDrawnDimensions().stream().filter(d -> d.style() == DimensionStyle.LIGHT).count());
        // One laid by the user
        DimensionNode laid = new DimensionNode();
        laid.setEndsOnGraph(new Point2D.Double(200, 300), new Point2D.Double(500, 300));
        assertTrue(graph.addNode(laid, laid.getLocation()));
        behavior.setStyle(ground.getDrawnDimensions().stream().filter(d -> d.node() == laid).toList(), DimensionStyle.SCREEN_ONLY);
        assertEquals(DimensionStyle.SCREEN_ONLY, laid.getStyle());
    }

    @Test
    void shouldChooseADimensionByAClickWithoutTouchingTheElements() throws Exception
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        PlanLevel ground = graph.getLevels().get(0);
        OpeningNode window = getOpening(graph, OpeningKind.WINDOW);
        editorPart.getSelectionHandler().setSelectedElement(window);
        DrawnDimension width = find(ground, window.getId() + ":out");
        Point2D middle = new Point2D.Double((width.line().getX1() + width.line().getX2()) / 2, (width.line().getY1() + width.line().getY2()) / 2);
        for (int anId : new int[] { MouseEvent.MOUSE_MOVED, MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED, MouseEvent.MOUSE_CLICKED })
        {
            Point2D p = editorPart.toComponentPoint(middle);
            editorPart.dispatchEvent(new MouseEvent(editorPart, anId, 0, anId == MouseEvent.MOUSE_MOVED ? 0 : MouseEvent.BUTTON1_DOWN_MASK,
                    (int) p.getX(), (int) p.getY(), anId == MouseEvent.MOUSE_MOVED ? 0 : 1, false,
                    anId == MouseEvent.MOUSE_MOVED ? MouseEvent.NOBUTTON : MouseEvent.BUTTON1));
        }
        assertTrue(editorPart.getSelectionHandler().getSelectedElements().isEmpty());
        int count = ground.getAllNodes().size();
        editorPart.removeSelected();
        assertEquals(count, ground.getAllNodes().size());
    }

    private DrawnDimension find(PlanSheet sheet, String key)
    {
        return sheet.getDrawnDimensions().stream().filter(d -> key.equals(d.key())).findFirst().orElseThrow();
    }

    @Test
    void shouldLayTheJoineryLevelWithTheInsideFaceUnlessToldOtherwise() throws Exception
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        PlanLevel ground = graph.getLevels().get(0);
        for (OpeningKind aKind : List.of(OpeningKind.WINDOW, OpeningKind.ENTRY_DOOR))
        {
            OpeningNode opening = getOpening(graph, aKind);
            double thickness = ((WallNode) opening.getParent()).getThickness();
            assertTrue(opening.isPropertyShown("joinery"));
            assertEquals(JoineryPosition.INSIDE, opening.getJoinery());
            // The wall is the lowest one: its outside face looks down on the plan
            assertEquals(thickness - 6, opening.getRevealDepth(0, 1), 1e-6);
            assertEquals(0, opening.getRevealDepth(0, -1), 1e-6);
            opening.setJoinery(JoineryPosition.MIDDLE);
            assertEquals(thickness / 2 - 3, opening.getRevealDepth(0, 1), 1e-6);
            opening.setJoinery(JoineryPosition.OUTSIDE);
            assertEquals(0, opening.getRevealDepth(0, 1), 1e-6);
            opening.setJoinery(JoineryPosition.INSIDE);
        }
        OpeningNode window = getOpening(graph, OpeningKind.WINDOW);
        // Where it lies shows on the plan, in the section and in the volume
        window.setPosition(440.0);
        graph.getSection().setLengthwise(false);
        List<PlanSheet> sheets = List.of(ground, graph.getSection(), graph.getVolume());
        List<int[]> inside = sheets.stream().map(aSheet -> getPixels(aSheet, false)).toList();
        window.setJoinery(JoineryPosition.OUTSIDE);
        for (int i = 0; i < sheets.size(); i++)
        {
            assertFalse(Arrays.equals(inside.get(i), getPixels(sheets.get(i), false)), sheets.get(i).getTitle());
        }
        OpeningNode read = getOpening(saveAndRead(graph), OpeningKind.WINDOW);
        assertEquals(JoineryPosition.OUTSIDE, read.getJoinery());
        window.setJoinery(JoineryPosition.INSIDE);
        for (int i = 0; i < sheets.size(); i++)
        {
            assertArrayEquals(inside.get(i), getPixels(sheets.get(i), false), sheets.get(i).getTitle());
        }
        // Nothing to choose in a partition, nor without joinery
        addWall(graph, WallKind.PARTITION, 500, 32, 500, 768);
        OpeningNode door = new OpeningNode(OpeningKind.INTERIOR_DOOR, 73, 204, 1);
        assertTrue(graph.addNode(door, new Point2D.Double(500, 400)));
        assertFalse(door.isPropertyShown("joinery"));
        assertNull(door.getJoineryPlace());
        OpeningNode doorway = new OpeningNode(OpeningKind.DOORWAY, 90, 215, 1);
        assertTrue(graph.addNode(doorway, new Point2D.Double(500, 0)));
        assertFalse(doorway.isPropertyShown("joinery"));
        assertEquals(0, doorway.getRevealDepth(0, -1), 1e-6);
    }

    @Test
    void shouldSeeTheWindowsThroughTheirHolesInTheVolume() throws Exception
    {
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) createWorkspace().getGraphFile().getGraph();
        List<VolumeFace> faces = new ArrayList<VolumeFace>();
        graph.getVolume().getModel().getTree().visit(new double[] { 0.3, 0.9, 0.3 }, faces::addAll);
        int holes = 0;
        for (VolumeFace aFace : faces)
        {
            for (VolumeFace aHole : aFace.getDecals())
            {
                if (aHole.getNode() instanceof OpeningNode)
                {
                    assertFalse(aHole.getInside().isEmpty());
                    // Its panels lie 26 cm behind the facade, its sides go from one to the other
                    double deepest = aHole.getInside().stream().flatMap(f -> f.getPoints().stream()).mapToDouble(aFace::getDistance).min().orElse(0);
                    assertEquals(-26, deepest, 0.01);
                    holes++;
                }
                else
                {
                    assertTrue(aHole.getInside().isEmpty(), "a roof window lies in its slope");
                }
            }
        }
        assertEquals(2, holes);
    }

    private int[] getPixels(PlanSheet sheet, boolean isOnScreen)
    {
        BufferedImage image = new BufferedImage(1200, 900, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, 1200, 900);
        if (isOnScreen)
        {
            ScreenDrawing.mark(g2);
        }
        Rectangle2D bounds = sheet.getClipBounds();
        double scale = Math.min(1200 / bounds.getWidth(), 900 / bounds.getHeight());
        g2.scale(scale, scale);
        g2.translate(-bounds.getX(), -bounds.getY());
        sheet.draw(g2);
        g2.dispose();
        return image.getRGB(0, 0, 1200, 900, null, 0, 1200);
    }

    private FloorPlanDiagramGraph saveAndRead(FloorPlanDiagramGraph graph) throws Exception
    {
        XHTMLPersistenceService persistenceService = new XHTMLPersistenceService(false);
        BeanInjector.getInjector().inject(persistenceService);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        persistenceService.write(graph, out);
        FloorPlanDiagramGraph read = (FloorPlanDiagramGraph) persistenceService.read(new ByteArrayInputStream(out.toByteArray()));
        assertNotNull(read);
        return read;
    }
}
