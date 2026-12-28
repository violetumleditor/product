package com.horstmann.violet.application;

import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import javax.swing.JViewport;
import com.horstmann.violet.product.diagram.floorplan.building.PlanFacades;
import com.horstmann.violet.product.diagram.floorplan.building.RoofCovering;
import com.horstmann.violet.product.diagram.floorplan.building.PlanFacade;
import com.horstmann.violet.product.diagram.floorplan.building.FacadeSide;
import com.horstmann.violet.product.diagram.floorplan.building.MoveOpeningBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.AutoScrollOnDragBehavior;
import com.horstmann.violet.product.diagram.floorplan.building.OpeningAlignment;
import com.horstmann.violet.product.diagram.floorplan.building.PlanSnapper;
import com.horstmann.violet.product.diagram.floorplan.building.PlanGuides;
import javax.swing.Timer;
import java.util.function.BooleanSupplier;
import java.awt.Component;
import java.awt.Container;
import java.io.File;
import javax.imageio.ImageIO;
import com.horstmann.violet.framework.file.export.FileExportService;
import com.horstmann.violet.framework.file.export.IExportChoice;
import java.awt.Toolkit;
import java.awt.SecondaryLoop;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.geom.Area;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.horstmann.violet.framework.file.GraphFile;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanFactory;
import com.horstmann.violet.framework.dialog.DialogFactoryMode;
import com.horstmann.violet.framework.dialog.DialogFactory;
import com.horstmann.violet.workspace.editorpart.behavior.AddNodeBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.BehaviorUtils;
import com.horstmann.violet.framework.file.persistence.XHTMLPersistenceService;
import com.horstmann.violet.framework.util.ScreenDrawing;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.common.FreeTextNode;
import com.horstmann.violet.product.diagram.floorplan.FloorPlanDiagramGraph;
import com.horstmann.violet.product.diagram.floorplan.building.DimensionStyle;
import com.horstmann.violet.product.diagram.floorplan.building.DormerKind;
import com.horstmann.violet.product.diagram.floorplan.building.EditPlanPointsBehavior;
import com.horstmann.violet.product.diagram.floorplan.building.ClosetNode;
import com.horstmann.violet.product.diagram.floorplan.building.DrawPlanBehavior;
import com.horstmann.violet.product.diagram.floorplan.building.EditRoofBehavior;
import com.horstmann.violet.product.diagram.floorplan.building.EditSectionBehavior;
import com.horstmann.violet.product.diagram.floorplan.building.MoveRoomDimensionBehavior;
import com.horstmann.violet.product.diagram.floorplan.building.OpeningKind;
import com.horstmann.violet.product.diagram.floorplan.building.MoveWallsBehavior;
import com.horstmann.violet.product.diagram.floorplan.building.WallEditor;
import com.horstmann.violet.product.diagram.floorplan.building.WallLinks;
import com.horstmann.violet.product.diagram.floorplan.building.PlanSheet;
import com.horstmann.violet.product.diagram.floorplan.building.OpeningNode;
import com.horstmann.violet.product.diagram.floorplan.building.PlanDrawing;
import com.horstmann.violet.product.diagram.floorplan.building.PlanLevel;
import com.horstmann.violet.product.diagram.floorplan.building.PlanSection;
import com.horstmann.violet.product.diagram.floorplan.building.PlanSite;
import com.horstmann.violet.product.diagram.floorplan.building.FenceNode;
import com.horstmann.violet.product.diagram.floorplan.building.PlanVolume;
import com.horstmann.violet.product.diagram.floorplan.building.RoofKind;
import com.horstmann.violet.product.diagram.floorplan.building.RoofElementKind;
import com.horstmann.violet.product.diagram.floorplan.building.RoofElementNode;
import com.horstmann.violet.product.diagram.floorplan.building.RoofNode;
import com.horstmann.violet.product.diagram.floorplan.building.RoofSide;
import com.horstmann.violet.product.diagram.floorplan.building.RoomDimension;
import com.horstmann.violet.product.diagram.floorplan.building.RoomNode;
import com.horstmann.violet.product.diagram.floorplan.building.SectionNode;
import com.horstmann.violet.product.diagram.common.ShapeNode;
import com.horstmann.violet.product.diagram.floorplan.building.BuildingPanelBehavior;
import com.horstmann.violet.product.diagram.floorplan.building.ArchKind;
import com.horstmann.violet.product.diagram.floorplan.building.BuildingSurfaces;
import com.horstmann.violet.product.diagram.floorplan.building.SurfaceTableNode;
import com.horstmann.violet.product.diagram.floorplan.building.ShutterKind;
import com.horstmann.violet.product.diagram.floorplan.building.StairsKind;
import com.horstmann.violet.product.diagram.floorplan.building.StairsNode;
import com.horstmann.violet.product.diagram.floorplan.building.PlanRoofs;
import com.horstmann.violet.product.diagram.floorplan.building.PlatformNode;
import com.horstmann.violet.product.diagram.floorplan.building.PlacedNode;
import com.horstmann.violet.product.diagram.floorplan.building.Hand;
import com.horstmann.violet.product.diagram.floorplan.building.EditPlacedBehavior;
import com.horstmann.violet.product.diagram.floorplan.building.VoidNode;
import com.horstmann.violet.product.diagram.floorplan.building.WallCladding;
import com.horstmann.violet.product.diagram.floorplan.building.WallKind;
import com.horstmann.violet.product.diagram.floorplan.building.WallNode;
import com.horstmann.violet.workspace.Workspace;
import com.horstmann.violet.workspace.sidebar.SideBarHandle;
import com.horstmann.violet.workspace.editorpart.EditorPart;
import com.horstmann.violet.workspace.editorpart.behavior.DragSelectedBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.UndoRedoCompoundBehavior;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * The plan of a building for a building permit: walls merged at their corners, their length chosen exactly, joinery laid in the
 * walls, rooms measuring their surface, the section drawn from the plans with the roofs laid on it, saved and read again
 */
@ExtendWith(OnEventDispatchThread.class)
class FloorPlanBuildingTest
{
    @BeforeAll
    static void registerBeans()
    {
        NavigationToolTest.registerBeans();
    }

    @Test
    void shouldMergeTwoExteriorWallsAtTheirCorner()
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        WallNode top = addWall(graph, WallKind.EXTERIOR, 0, 0, 500, 0);
        WallNode right = addWall(graph, WallKind.EXTERIOR, 500, 0, 500, 400);
        // 20 cm of blocks and 12 cm of insulation, inside (to the right of a building drawn clockwise)
        assertEquals(32, top.getThickness(), 1e-9);
        // The corner is cut along its diagonal: each wall takes its half, nothing is left out nor drawn twice
        assertTrue(top.getOutline().contains(480, 10));
        assertFalse(top.getOutline().contains(495, 20));
        assertTrue(right.getOutline().contains(495, 20));
        assertFalse(right.getOutline().contains(480, 10));
        Area union = graph.getActiveSheet().getWallLayout().getSolidUnion();
        assertTrue(union.contains(499, 1));
        assertTrue(union.contains(470, 30));
        assertFalse(union.contains(505, 10));
        assertFalse(union.contains(460, 40));
    }

    @Test
    void shouldGiveAWallItsExactLengthAndMoveTheWallJoinedToIt()
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        WallNode top = addWall(graph, WallKind.EXTERIOR, 0, 0, 500, 0);
        WallNode right = addWall(graph, WallKind.EXTERIOR, 500, 0, 500, 400);
        top.setLength(637.5);
        assertEquals(637.5, top.getLength(), 1e-9);
        assertEquals(new Point2D.Double(637.5, 0), right.getStartOnGraph());
        assertEquals(new Point2D.Double(500, 400), right.getEndOnGraph());
    }

    @Test
    void shouldLayAnOpeningInTheNearestWallAndSlideItAlongTheWall()
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        WallNode top = addWall(graph, WallKind.EXTERIOR, 0, 0, 500, 0);
        OpeningNode window = new OpeningNode(OpeningKind.WINDOW, 60, 95, 1);
        assertFalse(graph.canAddNode(window, new Point2D.Double(250, 300)));
        assertTrue(graph.addNode(window, new Point2D.Double(250, 20)));
        assertSame(top, window.getParent());
        assertEquals(220, window.getOffsetAlong(), 1e-9);
        // Lintel at 2,15 m by default
        assertEquals(120, window.getSill());
        // Dragged, it slides along its wall, never out of it
        Point2D location = window.getLocation();
        window.setLocation(new Point2D.Double(location.getX() + 100, location.getY() + 40));
        assertEquals(320, window.getOffsetAlong(), 1e-9);
        window.setLocation(new Point2D.Double(location.getX() + 1000, location.getY()));
        assertEquals(440, window.getOffsetAlong(), 1e-9);
        // It follows its wall
        top.setEndsOnGraph(new Point2D.Double(0, 100), new Point2D.Double(500, 100));
        assertTrue(window.contains(new Point2D.Double(470, 115)));
        // Its opening is cut out of the wall, which the dimension chain then measures
        assertFalse(graph.getActiveSheet().getWallLayout().getOpeningCuts().isEmpty());
        assertEquals(1, graph.getActiveSheet().getWallLayout().getOpenings(top).size());
    }

    @Test
    void shouldSelectEveryOpeningByItsDrawingWhereverTheHouseLies()
    {
        // User's report: a garage door, which has no leaf, couldn't be selected (its bounds went up to 0, 0)
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        WallNode front = addWall(graph, WallKind.EXTERIOR, 2000, 1500, 3000, 1500);
        for (OpeningKind aKind : OpeningKind.values())
        {
            OpeningNode opening = new OpeningNode(aKind, aKind.getStandardWidths()[0], aKind.getStandardHeights()[0], 1);
            assertTrue(graph.addNode(opening, new Point2D.Double(2500, 1510)));
            assertSame(front, opening.getParent());
            java.awt.geom.Rectangle2D bounds = opening.getBoundsOnGraph();
            assertTrue(bounds.getX() > 2000 && bounds.getY() > 1400, aKind + " " + bounds);
            assertTrue(bounds.getWidth() < opening.getWidth() + 20, aKind + " " + bounds);
            assertEquals(bounds.getX(), opening.getLocationOnGraph().getX(), 1e-6);
            assertSame(opening, graph.findNode(new Point2D.Double(2500, 1516)), aKind.name());
            graph.removeNode(opening);
        }
    }

    @Test
    void shouldShowAnOpeningInTheWallItIsDraggedOntoThenMoveItThereWhenReleased()
    {
        FloorPlanDiagramGraph graph = createHouse();
        WallNode top = findWall(graph, 0, 0);
        WallNode right = findWall(graph, 1000, 0);
        OpeningNode window = new OpeningNode(OpeningKind.WINDOW, 120, 115, 2);
        assertTrue(graph.addNode(window, new Point2D.Double(500, 10)));
        assertSame(top, window.getParent());
        // Dragged along its own wall, near the corner: it stays in it
        Point2D location = window.getLocation();
        window.setLocation(new Point2D.Double(location.getX() + 380, location.getY() + 5));
        assertSame(top, graph.findNewParentOnDrop(window, null));
        assertSame(top, window.getWall());
        // Dragged down onto the right wall: drawn there at once, its cut and dimension chain too
        window.setLocation(new Point2D.Double(location.getX() + 470, location.getY() + 300));
        assertSame(right, graph.findNewParentOnDrop(window, null));
        assertSame(top, window.getParent());
        assertSame(right, window.getWall());
        assertEquals(1, graph.getActiveSheet().getWallLayout().getOpenings(right).size());
        assertTrue(graph.getActiveSheet().getWallLayout().getOpenings(top).isEmpty());
        double shownOffset = window.getOffsetAlong();
        Point2D shownLocation = window.getLocationOnGraph();
        assertTrue(window.contains(new Point2D.Double(984, shownOffset + 60)));
        // Released: it goes into that wall, exactly where it was shown
        BehaviorUtils.moveIntoNewParent(graph, window, right);
        assertSame(right, window.getParent());
        assertSame(right, window.getWall());
        assertEquals(shownOffset, window.getOffsetAlong(), 1e-9);
        assertEquals(shownLocation.getX(), window.getLocationOnGraph().getX(), 1e-6);
        assertEquals(shownLocation.getY(), window.getLocationOnGraph().getY(), 1e-6);
        // Brought back by an undo (parent, then location): where it was
        graph.changeParent(window, top, -1);
        window.setLocation(location);
        assertSame(top, window.getWall());
        assertEquals(440, window.getOffsetAlong(), 1e-9);
    }

    @Test
    void shouldShowAnOpeningDraggedFromTheToolsOnTheGraphThenInTheWallItComesNear()
    {
        FloorPlanDiagramGraph graph = createHouse();
        WallNode top = findWall(graph, 0, 0);
        OpeningNode door = new OpeningNode(OpeningKind.GARAGE_DOOR, 240, 200, 1);
        // Added off screen while dragged from the tools: on the graph by itself, drawn there
        assertTrue(graph.addNode(door, new Point2D.Double(-3000, -3000)));
        assertNull(door.getParent());
        assertNull(door.getWall());
        assertTrue(door.getBoundsOnGraph().getX() < -2000);
        assertNull(graph.findNewParentOnDrop(door, null));
        // Its location follows the mouse; near a wall it is drawn in it
        door.setLocation(new Point2D.Double(300, -20));
        assertSame(top, graph.findNewParentOnDrop(door, null));
        assertSame(top, door.getWall());
        assertNull(door.getParent());
        BehaviorUtils.moveIntoNewParent(graph, door, top);
        assertSame(top, door.getParent());
        assertSame(door, graph.findNode(new Point2D.Double(top.getStartOnGraph().getX() + door.getOffsetAlong() + 120, 16)));
    }

    @Test
    void shouldCutTheBuildingAcrossItsRidgeUnlessTheUserChoosesOtherwise() throws Exception
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        PlanSection section = graph.getSection();
        assertNull(section.getLine(), "nothing to cut");
        assertNull(section.getOwnBounds());
        draw(section);
        drawHouse(graph);
        // Across the length of the house, seen towards the right
        assertNear(new Point2D.Double(500, -100), section.getLine().start());
        assertNear(new Point2D.Double(500, 900), section.getLine().end());
        assertNear(new Point2D.Double(1, 0), section.getLine().getViewDirection());
        // Across the ridge of its roof, then
        RoofNode roof = layRoof(graph, RoofKind.TWO_SLOPES, 500, 400);
        assertNear(new Point2D.Double(500, -100), section.getLine().start());
        section.setLengthwise(true);
        // From left to right: seen from the front
        assertNear(new Point2D.Double(-100, 400), section.getLine().start());
        assertNear(new Point2D.Double(0, -1), section.getLine().getViewDirection());
        section.setFromOtherSide(true);
        assertNear(new Point2D.Double(1100, 400), section.getLine().start());
        assertNear(new Point2D.Double(0, 1), section.getLine().getViewDirection());
        PlanSection read = saveAndRead(graph).getSection();
        assertTrue(read.isLengthwise());
        assertTrue(read.isFromOtherSide());
        section.setFromOtherSide(false);
        section.setLengthwise(false);
        roof.turnSlopes();
        assertNear(new Point2D.Double(-100, 400), section.getLine().start());
        read = saveAndRead(graph).getSection();
        assertFalse(read.isLengthwise());
        assertFalse(read.isFromOtherSide());
        // Not along a wall
        graph.activate(graph.getLevels().get(0));
        addWall(graph, WallKind.INTERIOR, 32, 400, 968, 400);
        assertTrue(Math.abs(section.getLine().start().getY() - 400) > 10);
        // Its drawing can't be removed
        graph.removeNode(section.getDrawing());
        assertTrue(section.getAllNodes().contains(section.getDrawing()));
    }

    /**
     * As a building permit asks for: all the volumes and all the openings, but those of the back
     */
    @Test
    void shouldLayTheWholeBuildingFlatOnItsSection() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        addWindow(graph, 250, 790); // front
        addWindow(graph, 700, 10); // back
        addWindow(graph, 990, 150); // right side, far from the line
        PlanSection section = graph.getSection();
        section.setLengthwise(true);
        SectionNode drawing = section.getDrawing();
        // Only the joinery of the walls cut: the one facing the reader goes on the facades
        assertFalse(isBlue(graph, drawing, 100 + 220, 150), "window of the front");
        assertFalse(isInked(graph, drawing, 100 + 670, 150), "window of the back");
        assertFalse(isInked(graph, drawing, 100 + 990, 130), "window cut in the right wall: glass only");
        assertTrue(isInked(graph, drawing, 100 + 990, 50), "the wall below it");
        assertFalse(isInked(graph, drawing, 100 + 990, 150) && isBlue(graph, drawing, 100 + 990, 150));
        // The panes are blue. A facade starts 60 cm before the house.
        SectionNode front = graph.getFacades().get(FacadeSide.FRONT.ordinal()).getDrawing();
        SectionNode back = graph.getFacades().get(FacadeSide.BACK.ordinal()).getDrawing();
        assertTrue(isBlue(graph, front, 60 + 220, 150), "window of the front");
        assertFalse(isBlue(graph, front, 60 + 670, 150), "window of the back, on the front");
        assertTrue(isBlue(graph, back, 1060 - 670, 150), "window of the back");
        assertFalse(isBlue(graph, back, 1060 - 220, 150), "window of the front, on the back");
        // A garage beside the house, out of the main line, is cut too
        for (double[] aWall : new double[][] { { 1000, 600, 1400, 600 }, { 1400, 600, 1400, 1300 }, { 1400, 1300, 1000, 1300 },
                { 1000, 1300, 1000, 600 } })
        {
            addWall(graph, WallKind.EXTERIOR, aWall[0], aWall[1], aWall[2], aWall[3]);
        }
        assertTrue(isInked(graph, drawing, 100 + 1200, -10), "floor of the garage");
        assertFalse(isInked(graph, drawing, 100 + 1200, 60), "its inside");
        assertTrue(isInked(graph, drawing, 100 + 500, -10), "floor of the house");
        // A shed standing in front of the house leaves the window behind it visible
        for (double[] aWall : new double[][] { { 100, 900, 400, 900 }, { 400, 900, 400, 1100 }, { 400, 1100, 100, 1100 },
                { 100, 1100, 100, 900 } })
        {
            addWall(graph, WallKind.EXTERIOR, aWall[0], aWall[1], aWall[2], aWall[3]);
        }
        assertFalse(isBlue(graph, front, 60 + 220, 150), "window behind the shed");
        String folder = System.getProperty("violet.bench.images");
        if (folder != null)
        {
            layRoof(graph, RoofKind.TWO_SLOPES, 500, 400);
            graph.addLevel(false);
            writeSection(graph, folder, "flat-lengthwise");
            section.setLengthwise(false);
            writeSection(graph, folder, "flat-across");
        }
    }

    @Test
    void shouldTellTheHeightOfEachRoomAndUnderTheRidgeOnTheSection() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        PlanLevel ground = graph.getLevels().get(0);
        addWall(graph, WallKind.PARTITION, 0, 250, 1000, 250);
        RoomNode raised = new RoomNode();
        assertTrue(graph.addNode(raised, new Point2D.Double(500, 500)));
        raised.setFloorOffset(20);
        PlanLevel first = graph.addLevel(true);
        RoofNode roof = layRoof(graph, RoofKind.TWO_SLOPES, 500, 400);
        graph.activate(graph.addLevel(false));
        drawHouse(graph);
        SectionNode section = graph.getSection().getDrawing();
        String folder = System.getProperty("violet.bench.images");
        if (folder != null)
        {
            writeSection(graph, folder, "heights-ceiling");
        }
        // The line starts 1 m before the house: each height stands 14 cm from the right wall, the one of the attic under the ridge
        double x = 100 + 768 - 14;
        assertTrue(isInked(graph, section, x, first.getElevation() + 60), "first floor");
        assertTrue(isInked(graph, section, x, 60), "raised room");
        assertTrue(isInked(graph, section, x, graph.getLevels().get(0).getElevation() + 60), "basement");
        assertTrue(isInked(graph, section, 100 + 400, first.getElevation() + first.getCeilingHeight() + 35), "under the ridge");
        // The chain at the right goes on along the level whose rooms differ
        assertTrue(isInked(graph, section, 1000 + 60, 60));
        // Without ceiling, the height goes up to the ridge
        roof.setOpenCeiling(true);
        roof.setStart(100);
        if (folder != null)
        {
            writeSection(graph, folder, "heights-open");
        }
        assertTrue(isInked(graph, section, 100 + 400, first.getElevation() + 60), "up to the ridge");
        assertFalse(isInked(graph, section, x, first.getElevation() + 60), "not beside the wall any more");
        assertSame(ground, graph.getLevels().get(1));
    }

    private void addWindow(FloorPlanDiagramGraph graph, double x, double y)
    {
        assertTrue(graph.addNode(new OpeningNode(OpeningKind.WINDOW, 120, 115, 2), new Point2D.Double(x, y)));
    }

    private boolean isBlue(FloorPlanDiagramGraph graph, SectionNode section, double t, double altitude)
    {
        Color color = new Color(getPixel(graph, section, t, altitude), true);
        return color.getAlpha() == 255 && color.getBlue() > color.getRed() + 25;
    }

    @Test
    void shouldTurnTheSectionByTheButtonsOfThePanel() throws Exception
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        layOut(workspace, 1200, 800);
        PlanSection section = graph.getSection();
        press(workspace, findPanelButton(workspace, "plan.panel.lengthwise"));
        assertTrue(section.isLengthwise());
        press(workspace, findPanelButton(workspace, "plan.panel.lengthwise")); // nothing changes
        press(workspace, findPanelButton(workspace, "plan.panel.otherside"));
        assertTrue(section.isFromOtherSide());
        UndoRedoCompoundBehavior undoRedo = editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);
        undoRedo.undo();
        assertFalse(section.isFromOtherSide());
        assertTrue(section.isLengthwise());
        undoRedo.undo();
        assertFalse(section.isLengthwise());
        undoRedo.redo();
        assertTrue(section.isLengthwise());
    }

    @Test
    void shouldAddThePlotByTheButtonOfThePanelAndUndoIt() throws Exception
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        layOut(workspace, 1200, 800);
        press(workspace, findPanelButton(workspace, "plan.sheet.add.site"));
        assertNotNull(graph.getSite());
        assertSame(graph.getSite(), graph.getActiveSheet());
        layOut(workspace, 1200, 800);
        findPanelButton(workspace, "plan.sheet.site"); // its row, in place of the button
        UndoRedoCompoundBehavior undoRedo = editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);
        undoRedo.undo();
        assertNull(graph.getSite());
        undoRedo.redo();
        assertNotNull(graph.getSite());
    }

    private void press(Workspace workspace, Component button)
    {
        layOut(workspace, 1200, 800);
        button.dispatchEvent(new MouseEvent(button, MouseEvent.MOUSE_RELEASED, 0, MouseEvent.BUTTON1_DOWN_MASK, 5, 5, 1, false,
                MouseEvent.BUTTON1));
    }

    private Component findPanelButton(Workspace workspace, String key)
    {
        String tooltip = java.util.ResourceBundle.getBundle("properties.FloorPlanDiagramGraphStrings").getString(key + ".tooltip");
        List<Component> found = new ArrayList<Component>(List.of(workspace.getAWTComponent()));
        for (int i = 0; i < found.size(); i++)
        {
            if (found.get(i) instanceof javax.swing.JComponent && tooltip.equals(((javax.swing.JComponent) found.get(i)).getToolTipText()))
            {
                return found.get(i);
            }
            if (found.get(i) instanceof Container)
            {
                found.addAll(List.of(((Container) found.get(i)).getComponents()));
            }
        }
        throw new AssertionError(key);
    }

    @Test
    void shouldLayTheLevelsUponEachOther()
    {
        FloorPlanDiagramGraph graph = createHouse();
        PlanLevel ground = graph.getLevels().get(0);
        OpeningNode window = new OpeningNode(OpeningKind.WINDOW, 120, 115, 2);
        assertTrue(graph.addNode(window, new Point2D.Double(500, 10)));
        addWall(graph, WallKind.PARTITION, 500, 32, 500, 768);

        PlanLevel first = graph.addLevel(true);
        assertSame(first, graph.getActiveSheet());
        assertEquals(1, graph.getLevelNumber(first));
        assertEquals(270, first.getElevation());
        // Its outside walls only
        assertEquals(4, graph.getAllNodes().size());
        assertFalse(graph.getAllNodes().contains(window));
        PlanLevel basement = graph.addLevel(false);
        assertEquals(List.of(basement, ground, first), graph.getLevels());
        assertEquals(-1, graph.getLevelNumber(basement));
        assertEquals(-270, basement.getElevation());
        assertTrue(basement.getAllNodes().isEmpty(), "a basement seldom lies under the whole house");
        // A higher ground floor raises the level above, not the basement
        ground.setCeilingHeight(300);
        assertEquals(320, first.getElevation());
        assertEquals(-270, basement.getElevation());

        // In shadow: the level below above ground, the one above for a basement
        assertEquals(List.of(ground), graph.getSilhouettes(first));
        assertEquals(List.of(ground), graph.getSilhouettes(basement));
        assertTrue(graph.getSilhouettes(ground).isEmpty());
        graph.setSilhouette(first, true);
        assertEquals(List.of(first), graph.getSilhouettes(ground));
        assertEquals(List.of(ground, first), graph.getSilhouettes(basement));
        graph.setSilhouette(ground, false);
        assertTrue(graph.getSilhouettes(first).isEmpty());

        graph.removeLevel(ground);
        assertEquals(3, graph.getLevels().size(), "the ground floor stays");
        graph.removeLevel(basement);
        assertEquals(List.of(ground, first), graph.getLevels());
    }

    @Test
    void shouldShowTheShadowOfTheLevelBelowOnTheScreenOnly()
    {
        FloorPlanDiagramGraph graph = createHouse();
        PlanLevel first = graph.addLevel(true);
        for (INode aNode : new ArrayList<INode>(first.getAllNodes()))
        {
            graph.removeNode(aNode);
        }
        assertTrue(first.getAllNodes().isEmpty());
        assertTrue(isInkDrawn(graph, true));
        assertFalse(isInkDrawn(graph, false));
        graph.setSilhouette(graph.getLevels().get(0), false);
        assertFalse(isInkDrawn(graph, true));
        graph.setSilhouette(graph.getLevels().get(0), true);
        // Its corners attract what is drawn
        assertTrue(first.getSilhouetteCorners().contains(new Point2D.Double(1000, 800)));
        // The shadow is no element
        assertNull(graph.findNode(new Point2D.Double(500, 10)));
        // The view stays where the building is
        assertTrue(graph.getClipBounds().contains(new Rectangle2D.Double(1, 1, 998, 798)));
    }

    private boolean isInkDrawn(IGraph graph, boolean isOnScreen)
    {
        BufferedImage image = new BufferedImage(120, 100, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        g2.scale(0.1, 0.1);
        if (isOnScreen)
        {
            ScreenDrawing.mark(g2);
        }
        graph.draw(g2);
        g2.dispose();
        for (int x = 0; x < image.getWidth(); x++)
        {
            for (int y = 0; y < image.getHeight(); y++)
            {
                if (image.getRGB(x, y) >>> 24 != 0)
                {
                    return true;
                }
            }
        }
        return false;
    }

    @Test
    void shouldPutBackAnElementOnItsOwnLevel()
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        UndoRedoCompoundBehavior undoRedo = editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);
        PlanLevel ground = graph.getLevels().get(0);
        RoomNode room = new RoomNode();
        assertTrue(graph.addNode(room, new Point2D.Double(400, 300)));
        editorPart.getSelectionHandler().setSelectedElement(room);
        editorPart.removeSelected();
        PlanLevel first = graph.addLevel(true);
        undoRedo.undo();
        assertSame(ground, graph.getActiveSheet());
        assertTrue(ground.getAllNodes().contains(room));
        assertFalse(first.getAllNodes().contains(room));
    }

    @Test
    void shouldShowTheBuildingBesideItsPlan() throws Exception
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        layOut(workspace, 1200, 800);
        JScrollPane scrollPane = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, editorPart);
        BuildingPanelBehavior behavior = editorPart.getBehaviorManager().getBehaviors(BuildingPanelBehavior.class).get(0);
        // Beside the plan, never upon it
        Component panel = findPanel(scrollPane);
        assertTrue(panel.getWidth() > 200);
        assertEquals(scrollPane.getWidth(), panel.getX() + panel.getWidth());
        assertTrue(scrollPane.getViewport().getX() + scrollPane.getViewport().getWidth() <= panel.getX());
        PlanLevel ground = graph.getLevels().get(0);
        assertEquals(List.of(graph.getRoofs().getTitle(), ground.getTitle()), behavior.getStackTitles());
        assertEquals(3, behavior.getPictureTitles().size());
        assertEquals(List.of(graph.getVolume().getTitle(), graph.getSection().getTitle()), behavior.getPictureTitles().subList(0, 2));
        PlanFacade front = graph.getFacades().get(0);
        assertEquals(List.of(graph.getVolume(), graph.getSection(), front), behavior.getPicturedSheets());
        PlanLevel first = graph.addLevel(true);
        PlanLevel basement = graph.addLevel(false);
        behavior.refresh();
        assertEquals(List.of(graph.getRoofs().getTitle(), first.getTitle(), ground.getTitle(), basement.getTitle()),
                behavior.getStackTitles());
        // Enlarged, the volume takes the place of the plan, which goes into its small picture; the section stays
        graph.activate(graph.getVolume());
        behavior.refresh();
        assertEquals(List.of(basement, graph.getSection(), front), behavior.getPicturedSheets());
        graph.setLastPlan(first);
        behavior.refresh();
        assertSame(graph.getVolume(), graph.getActiveSheet());
        assertEquals(List.of(first, graph.getSection(), front), behavior.getPicturedSheets());
        graph.activate(graph.getSection());
        behavior.refresh();
        // The section is only enlarged: every place of the panel stays as it is
        assertEquals(List.of(first, graph.getSection(), front), behavior.getPicturedSheets());
        graph.activate(first);
        behavior.refresh();
        assertEquals(List.of(graph.getVolume(), graph.getSection(), front), behavior.getPicturedSheets());
        // Folded in a narrow window, unfolded in a wide one
        layOut(workspace, 700, 600);
        assertTrue(panel.getWidth() < 20);
        layOut(workspace, 1300, 800);
        assertTrue(panel.getWidth() > 200);
    }

    @Test
    void shouldFoldThePanelByItsTabAndWidenItByItsEdge() throws Exception
    {
        Workspace workspace = createWorkspace();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        layOut(workspace, 1200, 800);
        JScrollPane scrollPane = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, editorPart);
        Container panel = (Container) findPanel(scrollPane);
        Component edge = List.of(panel.getComponents()).stream().filter(c -> c.getClass().getSimpleName().equals("Edge")).findFirst()
                .orElseThrow();
        int width = panel.getWidth();
        int planWidth = scrollPane.getViewport().getWidth();
        dragEdge(workspace, edge, -120);
        assertEquals(width + 120, panel.getWidth());
        assertEquals(planWidth - 120, scrollPane.getViewport().getWidth());
        // The same tab as the side bar, over the plan beside the panel, dragged as the edge
        Component tab = scrollPane.getComponent(0);
        assertTrue(tab instanceof SideBarHandle);
        assertEquals(scrollPane.getViewport().getX() + scrollPane.getViewport().getWidth(), tab.getX() + tab.getWidth());
        dragEdge(workspace, tab, 60);
        assertEquals(width + 60, panel.getWidth());
        dragEdge(workspace, tab, -60);
        dragEdge(workspace, tab, 0);
        assertEquals(0, panel.getWidth());
        assertEquals(planWidth + width, scrollPane.getViewport().getWidth());
        assertEquals(scrollPane.getViewport().getX() + scrollPane.getViewport().getWidth(), tab.getX() + tab.getWidth());
        // Unfolded, it has the width chosen before
        dragEdge(workspace, tab, 0);
        assertEquals(width + 120, panel.getWidth());
        // The plan always keeps some room
        dragEdge(workspace, edge, -3000);
        assertTrue(scrollPane.getViewport().getWidth() >= 100);
    }

    /**
     * @param dx 0 for a click
     */
    private void dragEdge(Workspace workspace, Component edge, int dx)
    {
        for (int anId : dx == 0 ? new int[] { MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED, MouseEvent.MOUSE_CLICKED }
                : new int[] { MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_DRAGGED, MouseEvent.MOUSE_RELEASED })
        {
            int moved = anId == MouseEvent.MOUSE_PRESSED ? 0 : dx;
            edge.dispatchEvent(new MouseEvent(edge, anId, 0, MouseEvent.BUTTON1_DOWN_MASK, 5, 400, 1000 + moved, 400, 1, false,
                    MouseEvent.BUTTON1));
        }
        layOut(workspace, 1200, 800);
    }

    private void layOut(Workspace workspace, int width, int height)
    {
        Component component = workspace.getAWTComponent();
        component.setSize(width, height);
        layOut(component);
        runEvents(50);
        layOut(component);
    }

    private void layOut(Component component)
    {
        component.doLayout();
        if (component instanceof Container)
        {
            for (Component aChild : ((Container) component).getComponents())
            {
                layOut(aChild);
            }
        }
    }

    private Component findPanel(JScrollPane scrollPane)
    {
        return List.of(scrollPane.getComponents()).stream().filter(c -> c.getClass().getSimpleName().equals("BuildingPanel")).findFirst()
                .orElseThrow();
    }

    @Test
    void shouldChooseAPlanByAClickInTheVolumeEnlarged() throws Exception
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        PlanLevel ground = graph.getLevels().get(0);
        PlanLevel first = graph.addLevel(true);
        layRoof(graph, RoofKind.TWO_SLOPES, 500, 400);
        graph.activate(first);
        layOut(workspace, 1300, 900);
        graph.activate(graph.getVolume());
        graph.getVolume().lookFrom(0, 20);
        Rectangle2D bounds = graph.getVolume().getClipBounds();
        List<Object> met = new ArrayList<Object>();
        for (double y = bounds.getMinY(); y < bounds.getMaxY(); y += 4)
        {
            Point2D p = editorPart.toComponentPoint(new Point2D.Double(bounds.getCenterX(), y));
            Object before = graph.getLastPlan();
            for (int id : new int[] { MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED, MouseEvent.MOUSE_CLICKED })
            {
                MouseEvent event = mouse(editorPart, id, p);
                switch (id)
                {
                    case MouseEvent.MOUSE_PRESSED -> editorPart.getBehaviorManager().fireOnMousePressed(event);
                    case MouseEvent.MOUSE_RELEASED -> editorPart.getBehaviorManager().fireOnMouseReleased(event);
                    default -> editorPart.getBehaviorManager().fireOnMouseClicked(event);
                }
            }
            assertSame(graph.getVolume(), graph.getActiveSheet());
            if (graph.getLastPlan() != before)
            {
                met.add(graph.getLastPlan());
            }
        }
        // From the ridge down to the ground
        assertEquals(List.of(graph.getRoofs(), first, ground), met);
        // The volume tells the plan chosen on the screen only
        int[] printed = getVolumePixels(graph);
        graph.setLastPlan(first);
        assertArrayEquals(printed, getVolumePixels(graph));
    }

    @Test
    void shouldAskWhatToExportWithAllThePlansFirstAfterTheOneShown()
    {
        FloorPlanDiagramGraph empty = new FloorPlanDiagramGraph();
        assertEquals(1, empty.getExportedViews().size(), "nothing to choose");
        FloorPlanDiagramGraph graph = createHouse();
        PlanLevel first = graph.addLevel(true);
        List<IGraph> exported = graph.getExportedViews().stream().map(IExportChoice.ExportedView::graph).toList();
        assertEquals(List.of(first, graph.getOverview(), graph.getLevels().get(0), graph.getSection()), exported.subList(0, 4));
        assertTrue(exported.get(4) instanceof PlanFacades, "the four facades on one page");
        assertEquals(List.of(graph.getVolume()), exported.subList(5, exported.size()));
        for (IGraph aGraph : exported)
        {
            assertTrue(FileExportService.getImage(aGraph).getWidth() > 200);
        }
        // Never shown on the screen
        graph.activate(graph.getOverview());
        assertSame(first, graph.getActiveSheet());
    }

    /**
     * Writes pictures of the whole workspace, to look at them
     */
    @Test
    void shouldPaintThePanelOfTheBuilding() throws Exception
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        PlanLevel ground = graph.getLevels().get(0);
        assertTrue(graph.addNode(new OpeningNode(OpeningKind.WINDOW, 120, 115, 2), new Point2D.Double(300, 790)));
        assertTrue(graph.addNode(new OpeningNode(OpeningKind.SLIDING_BAY, 240, 215, 2), new Point2D.Double(700, 790)));
        addWall(graph, WallKind.PARTITION, 500, 32, 500, 768);
        PlanLevel first = graph.addLevel(true);
        assertTrue(graph.addNode(new OpeningNode(OpeningKind.WINDOW, 120, 115, 2), new Point2D.Double(300, 790)));
        layRoof(graph, RoofKind.TWO_SLOPES, 500, 400);
        graph.addLevel(false);
        graph.activate(ground);
        editorPart.setZoomFactor(0.6, new Point2D.Double(), new Point2D.Double(120, 90));
        BuildingPanelBehavior behavior = editorPart.getBehaviorManager().getBehaviors(BuildingPanelBehavior.class).get(0);
        BufferedImage onGround = paint(workspace, behavior, 1300, 800, "panel-ground");
        graph.getSection().setLengthwise(true);
        paint(workspace, behavior, 1300, 800, "panel-lengthwise");
        graph.activate(graph.getSection());
        paint(workspace, behavior, 1300, 800, "panel-section-enlarged");
        graph.activate(ground);
        graph.activate(first);
        BufferedImage onFirst = paint(workspace, behavior, 1300, 800, "panel-first");
        // The storey shown is told from the others in the volume
        Component picture = findPicture((Container) workspace.getAWTComponent());
        Point corner = SwingUtilities.convertPoint(picture, 0, 0, workspace.getAWTComponent());
        int changed = 0;
        for (int x = 0; x < picture.getWidth(); x++)
        {
            for (int y = 0; y < picture.getHeight(); y++)
            {
                changed += onGround.getRGB(corner.x + x, corner.y + y) != onFirst.getRGB(corner.x + x, corner.y + y) ? 1 : 0;
            }
        }
        assertTrue(changed > 500, changed + " pixels");
        graph.activate(graph.getVolume());
        paint(workspace, behavior, 1300, 800, "panel-volume-enlarged");
        graph.activate(graph.getRoofs());
        paint(workspace, behavior, 700, 600, "panel-narrow");
    }

    @Test
    void shouldEnlargeAViewOfThePanelByADoubleClickAndUnselectTheStoreyByAClickInTheVoid() throws Exception
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        PlanLevel ground = graph.getLevels().get(0);
        PlanLevel first = graph.addLevel(true);
        BuildingPanelBehavior behavior = editorPart.getBehaviorManager().getBehaviors(BuildingPanelBehavior.class).get(0);
        for (int i = 0; i < 3; i++)
        {
            graph.activate(ground);
            behavior.refresh();
            paint(workspace, behavior, 1300, 800, "double-click");
            PlanSheet enlarged = behavior.getPicturedSheets().get(i);
            // In its middle, so upon a storey: the plan to go back to stays the same
            doubleClickPicture(workspace, i);
            assertSame(enlarged, graph.getActiveSheet());
            assertSame(ground, graph.getLastPlan());
            // The volume and the plan exchange their places, the others keep theirs
            assertSame(i == 0 ? ground : enlarged, behavior.getPicturedSheets().get(i));
            assertSame(i == 0 ? ground : graph.getVolume(), behavior.getPicturedSheets().get(0));
            paint(workspace, behavior, 1300, 800, "double-click");
            clickPicture(workspace, i, 1);
            assertSame(enlarged, graph.getActiveSheet());
            doubleClickPicture(workspace, i);
            assertSame(ground, graph.getActiveSheet());
        }
        // From the volume to the section and back: the plan stays in the place of the volume
        doubleClickPicture(workspace, 0);
        paint(workspace, behavior, 1300, 800, "double-click");
        doubleClickPicture(workspace, 1);
        assertSame(graph.getSection(), graph.getActiveSheet());
        assertSame(ground, behavior.getPicturedSheets().get(0));
        paint(workspace, behavior, 1300, 800, "section-from-volume");
        doubleClickPicture(workspace, 1);
        assertSame(graph.getVolume(), graph.getActiveSheet());
        paint(workspace, behavior, 1300, 800, "double-click");
        doubleClickPicture(workspace, 0);
        assertSame(ground, graph.getActiveSheet());
        assertSame(graph.getVolume(), behavior.getPicturedSheets().get(0));
        // The volume in the large view
        graph.setLastPlan(first);
        graph.activate(graph.getVolume());
        behavior.refresh();
        paint(workspace, behavior, 1300, 800, "volume-selected");
        assertSame(first, graph.getSelectedPlan());
        Rectangle2D bounds = graph.getVolume().getClipBounds();
        clickGraph(editorPart, new Point2D.Double(bounds.getX() + 1, bounds.getY() + 1));
        assertNull(graph.getSelectedPlan());
        assertSame(first, graph.getLastPlan());
        assertSame(graph.getVolume(), graph.getActiveSheet());
        behavior.refresh();
        paint(workspace, behavior, 1300, 800, "volume-unselected");
        clickGraph(editorPart, new Point2D.Double(bounds.getCenterX(), bounds.getCenterY()));
        assertNotNull(graph.getSelectedPlan());
        graph.unselectPlan();
        graph.activate(ground);
        assertSame(ground, graph.getSelectedPlan());
    }

    @Test
    void shouldMoveTheViewByADragOnEveryViewButTheVolume() throws Exception
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        BuildingPanelBehavior behavior = editorPart.getBehaviorManager().getBehaviors(BuildingPanelBehavior.class).get(0);
        JScrollPane scrollPane = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, editorPart);
        PlanLevel ground = graph.getLevels().get(0);
        WallNode wall = findWall(graph, 0, 0);
        // An empty room of the plan, the void and the ground of a section, those of a facade
        for (Object[] aCase : new Object[][] { { ground, new Point2D.Double(500, 300) }, { graph.getSection(), null },
                { graph.getFacades().get(0), null } })
        {
            PlanSheet sheet = (PlanSheet) aCase[0];
            graph.activate(sheet);
            behavior.refresh();
            paint(workspace, behavior, 1300, 800, "drag");
            editorPart.setZoomFactor(3, new Point2D.Double(400, 300), new Point2D.Double(400, 300));
            paint(workspace, behavior, 1300, 800, "drag");
            editorPart.getSelectionHandler().setSelectedElement(wall);
            Rectangle2D bounds = sheet.getClipBounds();
            Point2D point = aCase[1] != null ? (Point2D) aCase[1] : new Point2D.Double(bounds.getCenterX(), bounds.getMaxY() - 5);
            editorPart.ensureVisible(new Rectangle2D.Double(point.getX() - 5, point.getY() - 5, 10, 10));
            java.awt.Point before = scrollPane.getViewport().getViewPosition();
            Point2D p = editorPart.toComponentPoint(point);
            for (int[] aStep : new int[][] { { MouseEvent.MOUSE_PRESSED, 0 }, { MouseEvent.MOUSE_DRAGGED, 10 }, { MouseEvent.MOUSE_DRAGGED, 30 },
                    { MouseEvent.MOUSE_RELEASED, 30 } })
            {
                // Up and to the left with the mouse: the view goes down and to the right, or the other way at its end
                editorPart.dispatchEvent(mouse(editorPart, aStep[0], new Point2D.Double(p.getX() + aStep[1], p.getY() + aStep[1])));
            }
            assertNotEquals(before, scrollPane.getViewport().getViewPosition(), sheet.getTitle());
            assertTrue(editorPart.getSelectionHandler().getSelectedElements().isEmpty(), "nothing chosen by a lasso: " + sheet.getTitle());
        }
        graph.activate(graph.getVolume());
        assertFalse(graph.isViewMovedByDrag());
    }

    private void doubleClickPicture(Workspace workspace, int index)
    {
        clickPicture(workspace, index, 1);
        clickPicture(workspace, index, 2);
    }

    private void clickPicture(Workspace workspace, int index, int clickCount)
    {
        List<Component> found = new ArrayList<Component>(List.of(workspace.getAWTComponent()));
        for (int i = 0; i < found.size(); i++)
        {
            if (found.get(i) instanceof Container)
            {
                found.addAll(List.of(((Container) found.get(i)).getComponents()));
            }
        }
        List<Component> pictures = found.stream().filter(aComponent -> aComponent.getClass().getSimpleName().equals("BuildingPicture"))
                .toList();
        assertEquals(3, pictures.size());
        Component picture = pictures.get(index);
        for (int anId : new int[] { MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED })
        {
            picture.dispatchEvent(new MouseEvent(picture, anId, 0, MouseEvent.BUTTON1_DOWN_MASK, picture.getWidth() / 2,
                    picture.getHeight() / 2, clickCount, false, MouseEvent.BUTTON1));
        }
    }

    private void clickGraph(EditorPart editorPart, Point2D point)
    {
        Point2D place = editorPart.toComponentPoint(point);
        for (int anId : new int[] { MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED, MouseEvent.MOUSE_CLICKED })
        {
            editorPart.dispatchEvent(new MouseEvent(editorPart, anId, 0, MouseEvent.BUTTON1_DOWN_MASK, (int) place.getX(), (int) place.getY(), 1, false,
                    MouseEvent.BUTTON1));
        }
    }

    private Component findPicture(Container container)
    {
        for (Component aChild : container.getComponents())
        {
            Component found = aChild.getClass().getSimpleName().equals("BuildingPicture") ? aChild
                    : aChild instanceof Container ? findPicture((Container) aChild) : null;
            if (found != null)
            {
                return found;
            }
        }
        return null;
    }

    private BufferedImage paint(Workspace workspace, BuildingPanelBehavior behavior, int width, int height, String name) throws Exception
    {
        workspace.getEditorPart().getSwingComponent().repaint();
        layOut(workspace, width, height);
        behavior.refresh();
        layOut(workspace, width, height);
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        workspace.getAWTComponent().paint(g2);
        g2.dispose();
        String folder = System.getProperty("violet.bench.images");
        if (folder != null)
        {
            ImageIO.write(image, "png", new File(folder, name + ".png"));
        }
        return image;
    }

    @Test
    void shouldGiveEachRoomItsFloorAndItsCeilingBelowATechnicalSpace() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        addWall(graph, WallKind.INTERIOR, 0, 400, 1000, 400);
        OpeningNode door = new OpeningNode(OpeningKind.INTERIOR_DOOR, 83, 204, 1);
        assertTrue(graph.addNode(door, new Point2D.Double(700, 400)));
        RoomNode garage = new RoomNode();
        assertTrue(graph.addNode(garage, new Point2D.Double(200, 150)));
        RoomNode bedroom = new RoomNode();
        assertTrue(graph.addNode(bedroom, new Point2D.Double(200, 550)));
        PlanLevel ground = graph.getLevels().get(0);
        ground.setCeilingHeight(270);
        PlanLevel first = graph.addLevel(true);
        assertEquals(290, first.getElevation());
        // The space for the ducts raises the floor above, not the ceiling
        ground.setTechnicalSpace(40);
        assertEquals(330, first.getElevation());
        assertEquals(270, garage.getCeilingHeight());
        // The ceiling stays in line, unless the room has its own
        bedroom.setFloorOffset(20);
        assertEquals(250, bedroom.getCeilingHeight());
        garage.setCrawlSpace(0);

        // The line starts at y = -100
        SectionNode section = graph.getSection().getDrawing();
        assertTrue(isInked(graph, section, 100 + 150, -10), "floor of the garage");
        assertFalse(isInked(graph, section, 100 + 150, 10));
        assertTrue(isInked(graph, section, 100 + 450, 10), "higher floor of the bedroom");
        assertFalse(isInked(graph, section, 100 + 450, -10), "crawl space");
        assertTrue(isInked(graph, section, 100 + 150, 271), "ceiling");
        assertFalse(isInked(graph, section, 100 + 150, 285), "technical space");
        assertTrue(isInked(graph, section, 100 + 150, 320), "floor above");
        bedroom.setCeilingHeight(230);
        assertTrue(isInked(graph, section, 100 + 450, 251), "lower ceiling of the bedroom");
        assertFalse(isInked(graph, section, 100 + 450, 271));
        // The door stands on the higher floor: the wall goes down to the lower one below it
        assertTrue(isInked(graph, section, 100 + 405, 10), "step below the door");

        FloorPlanDiagramGraph read = saveAndRead(graph);
        PlanLevel readGround = read.getLevels().get(0);
        assertEquals(40, readGround.getTechnicalSpace());
        List<List<Integer>> heights = new ArrayList<List<Integer>>();
        for (INode aNode : readGround.getAllNodes())
        {
            if (aNode instanceof RoomNode)
            {
                heights.add(List.of(((RoomNode) aNode).getFloorOffset(), ((RoomNode) aNode).getCeilingHeight(),
                        ((RoomNode) aNode).getCrawlSpace()));
            }
        }
        heights.sort((h1, h2) -> h1.get(0) - h2.get(0));
        assertEquals(List.of(List.of(0, 270, 0), List.of(20, 230, 60)), heights);
        // Undone with the other settings of the level
        List<Object> settings = ground.getSettings();
        ground.setTechnicalSpace(0);
        ground.setSettings(settings);
        assertEquals(40, ground.getTechnicalSpace());
    }

    @Test
    void shouldStandAPartitionOnTheHigherFloorAndStopItAtTheCeiling()
    {
        for (boolean isUpperRoomHigher : new boolean[] { true, false })
        {
            FloorPlanDiagramGraph graph = createHouse();
            addWall(graph, WallKind.PARTITION, 32, 400, 968, 400);
            RoomNode higher = new RoomNode();
            assertTrue(graph.addNode(higher, new Point2D.Double(200, isUpperRoomHigher ? 150 : 550)));
            higher.setFloorOffset(20);
            graph.getLevels().get(0).setTechnicalSpace(40);
            SectionNode section = graph.getSection().getDrawing();
            assertTrue(isInked(graph, section, 500, 150), "the partition");
            assertTrue(isInked(graph, section, 500, 240), "up to the ceiling");
            assertFalse(isInked(graph, section, 500, 270), "not in the technical space");
            // Dark partition, light slab: the higher floor goes on below it
            assertTrue(getBrightness(graph, section, 500, 30) < 120);
            assertTrue(getBrightness(graph, section, 500, 10) > 150);
        }
    }

    private FloorPlanDiagramGraph saveAndRead(FloorPlanDiagramGraph graph) throws Exception
    {
        XHTMLPersistenceService persistenceService = new XHTMLPersistenceService(false);
        BeanInjector.getInjector().inject(persistenceService);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        persistenceService.write(graph, out);
        return (FloorPlanDiagramGraph) persistenceService.read(new ByteArrayInputStream(out.toByteArray()));
    }

    @Test
    void shouldNotFillTheBasementWithEarthWithoutCrawlSpace()
    {
        FloorPlanDiagramGraph graph = createHouse();
        PlanLevel basement = graph.addLevel(false);
        basement.copyOutsideWalls(graph.getLevels().get(1));
        int[] inks = new int[2];
        for (int i = 0; i < 2; i++)
        {
            basement.setCrawlSpace(i == 0 ? 60 : 0);
            PlanSection section = graph.getSection();
            // The middle of the basement, between the ground (-70) and its floor (-270), measured from the top of its walls (-20)
            double top = section.getDrawing().toGraphPoint(500, -20).getY();
            double middle = section.getDrawing().toGraphPoint(500, -20).getX();
            BufferedImage image = new BufferedImage(200, 100, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = image.createGraphics();
            g2.translate(-middle + 100, -(top + 100));
            section.draw(g2);
            g2.dispose();
            for (int x = 0; x < 200; x++)
            {
                for (int y = 0; y < 100; y++)
                {
                    inks[i] += image.getRGB(x, y) >>> 24 != 0 ? 1 : 0;
                }
            }
        }
        assertEquals(0, inks[0]);
        assertEquals(0, inks[1], "empty, not full of earth");
    }

    /**
     * @return a workspace showing the plan of a house
     */
    private Workspace createWorkspace()
    {
        GraphFile graphFile = new GraphFile(FloorPlanDiagramGraph.class);
        drawHouse((FloorPlanDiagramGraph) graphFile.getGraph());
        Workspace workspace = new Workspace(graphFile);
        workspace.getAWTComponent();
        return workspace;
    }

    private WallNode findWall(FloorPlanDiagramGraph graph, double x, double y)
    {
        for (INode aNode : graph.getAllNodes())
        {
            if (aNode instanceof WallNode && ((WallNode) aNode).getStartOnGraph().distance(x, y) < 1e-6)
            {
                return (WallNode) aNode;
            }
        }
        throw new IllegalArgumentException("No wall starting at " + x + ", " + y);
    }

    @Test
    void shouldMeasureTheSurfaceOfARoomClosedByTheWalls()
    {
        FloorPlanDiagramGraph graph = createHouse();
        RoomNode room = new RoomNode();
        assertTrue(graph.addNode(room, new Point2D.Double(400, 300)));
        // 10 m x 8 m outside, 32 cm thick walls
        assertEquals(936 * 736, room.getSurface(), 1);
        // A door doesn't open the room
        OpeningNode door = new OpeningNode(OpeningKind.ENTRY_DOOR, 90, 215, 1);
        assertTrue(graph.addNode(door, new Point2D.Double(500, 10)));
        assertEquals(936 * 736, room.getSurface(), 1);
        // A partition cuts it in two
        addWall(graph, WallKind.PARTITION, 600, 32, 600, 768);
        double left = room.getSurface();
        assertEquals((600 - 32 - 3.5) * 736, left, 1);
    }

    @Test
    void shouldMeltAPartitionIntoTheWallsItTouchesOrNearlyTouches()
    {
        FloorPlanDiagramGraph graph = createHouse();
        // Drawn from the outside face of the house to 6 cm short of the inside face of the wall in front
        WallNode partition = addWall(graph, WallKind.PARTITION, 600, 0, 600, 762);
        WallNode exterior = findWall(graph, 0, 0);
        Area outline = new Area(partition.getOutline());
        Area overlap = new Area(outline);
        overlap.intersect(new Area(exterior.getOutline()));
        assertTrue(overlap.isEmpty(), "the partition doesn't lie upon the exterior wall");
        assertTrue(outline.contains(600, 33), "it reaches the inside face");
        assertFalse(outline.contains(600, 20));
        assertTrue(outline.contains(600, 767), "it goes on to the face of the wall in front");
        // So the walls close two rooms, and the partition measures the length it shows
        RoomNode left = new RoomNode();
        assertTrue(graph.addNode(left, new Point2D.Double(300, 300)));
        assertEquals((600 - 32 - 3.5) * 736, left.getSurface(), 1);
        draw(graph);
    }

    @Test
    void shouldFindEveryRoomTheWallsEncloseWhereverPartitionsCross()
    {
        FloorPlanDiagramGraph graph = createHouse();
        addWall(graph, WallKind.PARTITION, 500, 0, 500, 800);
        addWall(graph, WallKind.PARTITION, 0, 500, 1000, 500);
        // Four rooms, with or without a label, whose inside dimensions are drawn with the walls
        List<Area> rooms = graph.getActiveSheet().getWallLayout().getRooms();
        assertEquals(4, rooms.size());
        double total = 0;
        for (Area aRoom : rooms)
        {
            total += PlanDrawing.getSurface(aRoom);
        }
        assertEquals(936 * 736 - 7 * 736 - 7 * 929, total, 2);
        WallNode exterior = findWall(graph, 0, 0);
        Rectangle2D drawn = exterior.getOutsideLabelBounds();
        assertTrue(drawn.contains(500, 400), "the walls are drawn wherever the dimensions of the rooms are");
        // A house without partition is a room too
        assertEquals(1, createHouse().getActiveSheet().getWallLayout().getRooms().size());
        draw(graph);
    }

    @Test
    void shouldMeasureEachWidthOfARoomShapedLikeAnLAndOfTheCupboardInIt()
    {
        FloorPlanDiagramGraph graph = createHouse();
        // A cupboard of 1 m x 1.5 m in the bottom right corner of the house
        addWall(graph, WallKind.PARTITION, 860, 768, 860, 620);
        addWall(graph, WallKind.PARTITION, 860, 620, 968, 620);
        List<Double> lengths = new ArrayList<Double>();
        for (RoomDimension aDimension : graph.getActiveSheet().getRoomDimensions())
        {
            if (!aDimension.isChain())
            {
                Line2D line = aDimension.getLines().get(0);
                lengths.add(Math.rint(line.getP1().distance(line.getP2()) * 10) / 10);
            }
        }
        lengths.sort(null);
        // The cupboard: 104.5 x 144.5; the room: 936 x 736, 824.5 left of the cupboard, 584.5 above it
        assertEquals(List.of(104.5, 144.5, 584.5, 736.0, 824.5, 936.0), lengths);
    }

    @Test
    void shouldDragADimensionOfARoomAndUndoItAndSaveIt() throws Exception
    {
        GraphFile graphFile = new GraphFile(FloorPlanDiagramGraph.class);
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) graphFile.getGraph();
        addWall(graph, WallKind.EXTERIOR, 0, 0, 1000, 0);
        addWall(graph, WallKind.EXTERIOR, 1000, 0, 1000, 800);
        addWall(graph, WallKind.EXTERIOR, 1000, 800, 0, 800);
        addWall(graph, WallKind.EXTERIOR, 0, 800, 0, 0);
        EditorPart editorPart = createPlanEditor(graphFile, null);
        editorPart.getBehaviorManager().addBehavior(new MoveRoomDimensionBehavior(editorPart, getSelectionToolsBar()));
        UndoRedoCompoundBehavior undoRedo = editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);
        Line2D depth = findAcross(graph, 736).getLines().get(0);
        double xBefore = depth.getX1();
        // Slid along its side by the mouse, to the middle of the house
        dragOnScreen(editorPart, new Point2D.Double(xBefore, 400), new Point2D.Double(500, 380));
        assertEquals(500, findAcross(graph, 736).getLines().get(0).getX1(), 1);
        // Kept with the plan
        XHTMLPersistenceService persistenceService = new XHTMLPersistenceService(false);
        BeanInjector.getInjector().inject(persistenceService);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        persistenceService.write(graph, out);
        FloorPlanDiagramGraph building = (FloorPlanDiagramGraph) persistenceService.read(new ByteArrayInputStream(out.toByteArray()));
        assertEquals(500, findAcross(building, 736).getLines().get(0).getX1(), 1);
        // Undone, redone
        undoRedo.undo();
        assertEquals(xBefore, findAcross(graph, 736).getLines().get(0).getX1(), 0.01);
        undoRedo.redo();
        assertEquals(500, findAcross(graph, 736).getLines().get(0).getX1(), 1);
        // Dropped near its default place, it goes back there and follows the plan again
        dragOnScreen(editorPart, new Point2D.Double(500, 400), new Point2D.Double(xBefore + 1, 400));
        assertEquals(xBefore, findAcross(graph, 736).getLines().get(0).getX1(), 0.01);
        for (INode aNode : graph.getAllNodes())
        {
            assertFalse(((WallNode) aNode).getUndoState().toString().contains("@"), "nothing kept");
        }
    }

    @Test
    void shouldLightenADimensionOrKeepItOffThePrintings() throws Exception
    {
        GraphFile graphFile = new GraphFile(FloorPlanDiagramGraph.class);
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) graphFile.getGraph();
        addWall(graph, WallKind.EXTERIOR, 0, 0, 1000, 0);
        addWall(graph, WallKind.EXTERIOR, 1000, 0, 1000, 800);
        addWall(graph, WallKind.EXTERIOR, 1000, 800, 0, 800);
        addWall(graph, WallKind.EXTERIOR, 0, 800, 0, 0);
        EditorPart editorPart = createPlanEditor(graphFile, null);
        MoveRoomDimensionBehavior behavior = new MoveRoomDimensionBehavior(editorPart, getSelectionToolsBar());
        editorPart.getBehaviorManager().addBehavior(behavior);
        UndoRedoCompoundBehavior undoRedo = editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);
        RoomDimension depth = findAcross(graph, 736);
        behavior.change(depth, () -> depth.setStyle(DimensionStyle.SCREEN_ONLY));
        assertEquals(DimensionStyle.SCREEN_ONLY, findAcross(graph, 736).getStyle());
        assertEquals(DimensionStyle.NORMAL, findAcross(graph, 936).getStyle(), "the other one keeps its style");
        // Shown by the editor, through its theme and its tiles, never elsewhere
        BufferedImage screen = new BufferedImage(editorPart.getWidth(), editorPart.getHeight(),
                BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = screen.createGraphics();
        editorPart.invalidate();
        editorPart.paint(g2);
        g2.dispose();
        assertTrue(countBluePixels(screen) > 50, "drawn on the screen");
        BufferedImage export = com.horstmann.violet.framework.file.export.FileExportService.getImage(graph);
        assertEquals(0, countBluePixels(export), "not exported");
        // Its style and its place are kept apart, with the plan
        RoomDimension hidden = findAcross(graph, 736);
        behavior.change(hidden, () -> hidden.moveTo(new Point2D.Double(500, 400)));
        assertEquals(DimensionStyle.SCREEN_ONLY, findAcross(graph, 736).getStyle());
        XHTMLPersistenceService persistenceService = new XHTMLPersistenceService(false);
        BeanInjector.getInjector().inject(persistenceService);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        persistenceService.write(graph, out);
        FloorPlanDiagramGraph reloaded = (FloorPlanDiagramGraph) persistenceService
                .read(new ByteArrayInputStream(out.toByteArray()));
        assertEquals(DimensionStyle.SCREEN_ONLY, findAcross(reloaded, 736).getStyle());
        assertEquals(500, findAcross(reloaded, 736).getLines().get(0).getX1(), 1);
        // A partition drawn elsewhere changes the sides of the rooms: the choice stays with the side holding it
        addWall(reloaded, WallKind.PARTITION, 250, 0, 250, 800);
        boolean isKept = false;
        for (RoomDimension aDimension : reloaded.getActiveSheet().getRoomDimensions())
        {
            boolean isThere = Math.abs(aDimension.getLines().get(0).getX1() - 500) < 1
                    && Math.abs(aDimension.getLines().get(0).getX2() - 500) < 1;
            assertEquals(isThere ? DimensionStyle.SCREEN_ONLY : DimensionStyle.NORMAL, aDimension.getStyle());
            isKept = isKept || isThere;
        }
        assertTrue(isKept);
        undoRedo.undo();
        undoRedo.undo();
        assertEquals(DimensionStyle.NORMAL, findAcross(graph, 736).getStyle());
    }

    /** The blue of the dimensions not printed, whatever the antialiasing makes of it */
    private int countBluePixels(BufferedImage image)
    {
        int count = 0;
        for (int y = 0; y < image.getHeight(); y++)
        {
            for (int x = 0; x < image.getWidth(); x++)
            {
                int rgb = image.getRGB(x, y);
                count += (rgb & 0xFF) - (rgb >> 16 & 0xFF) > 60 ? 1 : 0;
            }
        }
        return count;
    }

    private void dragOnScreen(EditorPart editorPart, Point2D from, Point2D to)
    {
        Point2D fromOnScreen = editorPart.toComponentPoint(from);
        Point2D toOnScreen = editorPart.toComponentPoint(to);
        editorPart.getBehaviorManager().fireOnMousePressed(mouse(editorPart, MouseEvent.MOUSE_PRESSED, fromOnScreen));
        editorPart.getBehaviorManager().fireOnMouseDragged(mouse(editorPart, MouseEvent.MOUSE_DRAGGED, toOnScreen));
        editorPart.getBehaviorManager().fireOnMouseReleased(mouse(editorPart, MouseEvent.MOUSE_RELEASED, toOnScreen));
    }

    private RoomDimension findAcross(FloorPlanDiagramGraph graph, double length)
    {
        for (RoomDimension aDimension : graph.getActiveSheet().getRoomDimensions())
        {
            Line2D line = aDimension.getLines().get(0);
            if (!aDimension.isChain() && Math.abs(line.getP1().distance(line.getP2()) - length) < 0.5)
            {
                return aDimension;
            }
        }
        throw new IllegalArgumentException("No dimension of " + length);
    }

    @Test
    void shouldTurnTheThicknessOfABuildingDrawnCounterclockwiseInside()
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        List<WallNode> walls = new ArrayList<WallNode>();
        walls.add(addWall(graph, WallKind.EXTERIOR, 0, 0, 0, 800));
        walls.add(addWall(graph, WallKind.EXTERIOR, 0, 800, 1000, 800));
        walls.add(addWall(graph, WallKind.EXTERIOR, 1000, 800, 1000, 0));
        walls.add(addWall(graph, WallKind.EXTERIOR, 1000, 0, 0, 0));
        for (WallNode aWall : walls)
        {
            aWall.setReversed(true);
        }
        RoomNode room = new RoomNode();
        assertTrue(graph.addNode(room, new Point2D.Double(400, 300)));
        assertEquals(936 * 736, room.getSurface(), 1);
    }

    @Test
    void shouldCutTheBuildingWithItsRoofOnASectionDrawnFromThePlans()
    {
        FloorPlanDiagramGraph graph = createHouse();
        OpeningNode window = new OpeningNode(OpeningKind.WINDOW, 120, 115, 2);
        assertTrue(graph.addNode(window, new Point2D.Double(500, 10)));
        SectionNode section = graph.getSection().getDrawing();
        graph.activate(graph.getSection());
        draw(graph);
        RoofNode roof = withPitch(layRoof(graph, RoofKind.TWO_SLOPES, 500, 400), 30);
        // No overhang until one is chosen
        assertFalse(isInked(graph, section, 60, 250 - 40 * 0.3 + 10), "an overhang");
        roof.setOverhang(50);
        // The line starts 1 m before the wall: the ridge lies 5 m farther, 3.70 m high under the roof
        assertTrue(isInked(graph, section, 500, 385), "the ridge");
        assertFalse(isInked(graph, section, 470, 340), "open under the slopes");
        assertFalse(isInked(graph, section, 300, 385), "the slope is lower there");
        assertTrue(isInked(graph, section, 300, 250 + 200 * 0.3 + 15), "the slope");
        // The overhang goes 50 cm beyond the wall, below its top
        assertTrue(isInked(graph, section, 60, 250 - 40 * 0.3 + 10), "the overhang");
        assertFalse(isInked(graph, section, 40, 250 - 60 * 0.3 + 10), "beyond the overhang");
    }

    @Test
    void shouldLayARoofOnTheWallsAndChangeItsForm()
    {
        FloorPlanDiagramGraph graph = createHouse();
        RoofNode roof = layRoof(graph, RoofKind.TWO_SLOPES, 200, 300);
        assertSame(graph.getRoofs(), roof.getGraph());
        assertEquals(new Rectangle2D.Double(0, 0, 1000, 800), roof.getBounds());
        // The slopes rise from the long walls, the gables lie at both ends
        assertEquals(List.of(true, false, true, false), roof.getSides().stream().map(aSide -> aSide.isSloping()).toList());
        assertEquals(RoofKind.TWO_SLOPES, roof.getKind());
        assertEquals(roof.getBounds(), roof.getShape().getBounds2D());
        roof.setOverhang(50);
        assertEquals(new java.awt.Rectangle(-50, -50, 1100, 900), roof.getShape().getBounds2D().createIntersection(
                new java.awt.Rectangle(-50, -50, 1100, 900)).getBounds());
        roof.setPitch(60);
        roof.setSides(List.of(roof.getSides().get(0), roof.getSides().get(1).withOverhang(20), roof.getSides().get(2), roof.getSides().get(3)));
        roof.setKind(RoofKind.FOUR_SLOPES);
        assertEquals(RoofKind.FOUR_SLOPES, roof.getKind());
        // The overhangs chosen stay with another form
        assertEquals(List.of(50, 20, 50, 50), roof.getSides().stream().map(aSide -> aSide.overhang()).toList());
        roof.setKind(RoofKind.MANSARD);
        assertEquals(RoofKind.MANSARD, roof.getKind());
        roof.setKind(RoofKind.FLAT);
        assertEquals(RoofKind.FLAT, roof.getKind());
        assertEquals(900, roof.getShape().getBounds2D().getHeight(), 1e-6);
        roof.setKind(RoofKind.ONE_SLOPE);
        assertEquals(RoofKind.ONE_SLOPE, roof.getKind());
        // Back to its former form: what was chosen for it too
        roof.setKind(RoofKind.TWO_SLOPES);
        assertEquals(60, roof.getPitch());
        // A side on its own
        roof.setSides(List.of(roof.getSides().get(0), roof.getSides().get(1).withSloping(true), roof.getSides().get(2), roof.getSides().get(3)));
        assertEquals(RoofKind.THREE_SLOPES, roof.getKind());
        roof.setSides(List.of(roof.getSides().get(0), roof.getSides().get(1), roof.getSides().get(2).withSloping(false), roof.getSides().get(3)));
        assertEquals(RoofKind.CUSTOM, roof.getKind());
        draw(graph);
    }

    @Test
    void shouldCoverAnLShapedHouseWithTwoRoofsMeetingAtTheRidge()
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        double[][] corners = { { 0, 0 }, { 1200, 0 }, { 1200, 700 }, { 600, 700 }, { 600, 1300 }, { 0, 1300 } };
        for (int i = 0; i < corners.length; i++)
        {
            double[] next = corners[(i + 1) % corners.length];
            addWall(graph, WallKind.EXTERIOR, corners[i][0], corners[i][1], next[0], next[1]);
        }
        RoofNode main = withPitch(layRoof(graph, RoofKind.TWO_SLOPES, 900, 300), 30);
        assertEquals(new Rectangle2D.Double(0, 0, 1200, 700), main.getBounds());
        RoofNode wing = withPitch(layRoof(graph, RoofKind.TWO_SLOPES, 300, 1000), 30);
        // No tile, whose lines would be taken for the ones looked for
        main.setCovering(RoofCovering.TERRACE);
        wing.setCovering(RoofCovering.TERRACE);
        // Up to the ridge of the main roof, whose other slope stays whole
        assertEquals(new Rectangle2D.Double(0, 350, 600, 950), wing.getBounds());
        assertEquals(List.of(false, true, false, true), wing.getSides().stream().map(aSide -> aSide.isSloping()).toList());
        draw(graph);
        // Nor does its overhang come out of it, nor its end moved a little farther
        for (double end : new double[] { 350, 330, 250, -350, -330, -250 })
        {
            // Without overhang, then with one
            main.setOverhang(end > 0 ? 0 : 50);
            wing.setOverhang(end > 0 ? 0 : 50);
            end = Math.abs(end);
            wing.setOutlineOnGraph(List.of(new Point2D.Double(0, end), new Point2D.Double(600, end), new Point2D.Double(600, 1300),
                    new Point2D.Double(0, 1300)));
            PlanVolume volume = graph.getVolume();
            volume.lookFrom(0, 90);
            Rectangle2D bounds = volume.getClipBounds();
            BufferedImage image = new BufferedImage((int) bounds.getWidth() + 1, (int) bounds.getHeight() + 1, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = image.createGraphics();
            g2.translate(-bounds.getX(), -bounds.getY());
            volume.draw(g2);
            g2.dispose();
            // Half the size of the plan, whose center (600, 650) is the one of the image
            for (int x = 50; x < 1150; x += 2)
            {
                for (int y = 50; y < 340; y += 2)
                {
                    Color color = new Color(image.getRGB((int) (bounds.getWidth() / 2 + (x - 600) / 2.0), (int) (bounds.getHeight() / 2 + (y - 650) / 2.0)));
                    assertTrue(color.getGreen() > 150, "line at " + x + ", " + y + " with an end at " + end);
                }
            }
        }
    }

    @Test
    void shouldCountOnlyTheSurfaceHigherThanOneMeterEightyUnderARoof()
    {
        FloorPlanDiagramGraph graph = createHouse();
        PlanLevel attic = graph.addLevel(true);
        graph.activate(attic);
        RoomNode room = new RoomNode();
        assertTrue(graph.addNode(room, new Point2D.Double(400, 300)));
        assertEquals(936 * 736, room.getSurface(), 1);
        RoofNode roof = layRoof(graph, RoofKind.TWO_SLOPES, 500, 400);
        assertSame(attic, roof.findLevel());
        // On the top of the walls, everything counts
        assertEquals(936 * 736, room.getSurface(), 1);
        // From 1 m above the floor at 50 %, 1.80 m is reached 1.60 m from the outside faces
        roof.setStart(100);
        roof.setPitch(50);
        assertEquals(936 * (800 - 2 * 160), room.getSurface(), 1);
        // The rooms of the ground floor stay whole
        graph.activate(graph.getLevels().get(0));
        RoomNode living = new RoomNode();
        assertTrue(graph.addNode(living, new Point2D.Double(400, 300)));
        assertEquals(936 * 736, living.getSurface(), 1);
        graph.activate(attic);
        draw(graph);
    }

    @Test
    void shouldMeasureTheSurfacesAndHeightsOfTheBuildingPermit() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        PlanLevel ground = graph.getLevels().get(0);
        double inside = 936 * 736;
        // The partitions count, the facades don't
        addWall(graph, WallKind.PARTITION, 600, 32, 600, 768);
        BuildingSurfaces surfaces = new BuildingSurfaces(graph);
        assertEquals(inside, surfaces.getFloorSurface(), 1);
        assertEquals(1000 * 800, surfaces.getGroundSurface(), 1);
        assertTrue(Double.isNaN(surfaces.getEavesHeight()));
        assertEquals(ground.getStructureHeight() + 70, surfaces.getTopHeight(), 1e-6);
        // A garage is left out, whatever the box "habitable" said
        RoomNode garage = new RoomNode();
        assertTrue(graph.addNode(garage, new Point2D.Double(700, 300)));
        assertTrue(garage.getHabitable());
        garage.setGarage(true);
        assertFalse(garage.getHabitable());
        double withoutGarage = inside - garage.getSurface();
        assertEquals(withoutGarage, new BuildingSurfaces(graph).getFloorSurface(), 1);
        // The stairs open a hole in the floor above, not in the one they stand on
        StairsNode stairs = new StairsNode();
        assertTrue(graph.addNode(stairs, new Point2D.Double(200, 300)));
        PlanLevel first = graph.addLevel(true);
        double hole = getStairwellSurface(stairs);
        assertTrue(hole > 90 * 150 && hole < 90 * 400, hole + "");
        surfaces = new BuildingSurfaces(graph);
        assertEquals(withoutGarage, surfaces.getFloorSurface(ground), 1);
        assertEquals(inside - hole, surfaces.getFloorSurface(first), 1);
        assertEquals(1000 * 800, surfaces.getGroundSurface(), 1);
        // Under a roof starting 1 m above the floor at 50 %, 1.80 m is reached 1.60 m from the outside faces
        RoofNode roof = layRoof(graph, RoofKind.TWO_SLOPES, 500, 400);
        roof.setStart(100);
        roof.setPitch(50);
        surfaces = new BuildingSurfaces(graph);
        assertTrue(surfaces.getFloorSurface(first) < 936 * 480, surfaces.getFloorSurface(first) + "");
        double thickness = surfaces.getEavesHeight() - (first.getElevation() + 100 + 70);
        assertTrue(thickness > 0 && thickness < 40, "the top of the roof: " + thickness);
        assertEquals(first.getElevation() + 100 + 200 + 70 + thickness, surfaces.getTopHeight(), 1);
        // A basement counts in the floor surface, not in the ground covered
        PlanLevel basement = graph.addLevel(false);
        graph.activate(basement);
        addWall(graph, WallKind.EXTERIOR, -500, 0, 500, 0);
        addWall(graph, WallKind.EXTERIOR, 500, 0, 500, 800);
        addWall(graph, WallKind.EXTERIOR, 500, 800, -500, 800);
        addWall(graph, WallKind.EXTERIOR, -500, 800, -500, 0);
        surfaces = new BuildingSurfaces(graph);
        assertEquals(inside, surfaces.getFloorSurface(basement), 1);
        assertEquals(1000 * 800, surfaces.getGroundSurface(), 1);
        // The box is saved, only once ticked
        com.horstmann.violet.framework.file.persistence.XMLPersistenceService persistenceService = new com.horstmann.violet.framework.file.persistence.XMLPersistenceService();
        BeanInjector.getInjector().inject(persistenceService);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        persistenceService.write(graph, out);
        FloorPlanDiagramGraph reloaded = (FloorPlanDiagramGraph) persistenceService.read(new ByteArrayInputStream(out.toByteArray()));
        assertEquals(new BuildingSurfaces(graph).getFloorSurface(), new BuildingSurfaces(reloaded).getFloorSurface(), 1);
        assertTrue(reloaded.getLevels().get(1).getAllNodes().stream().anyMatch(n -> n instanceof RoomNode && ((RoomNode) n).getGarage()));
        garage.setGarage(false);
        out.reset();
        persistenceService.write(graph, out);
        assertFalse(out.toString("UTF-8").contains("garage"));
    }

    @Test
    void shouldFillThePanelWithTheSurfacesAndFoldThemInALowWindow() throws Exception
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        addWall(graph, WallKind.PARTITION, 600, 32, 600, 768);
        addWall(graph, WallKind.PARTITION, 600, 400, 968, 400);
        RoomNode living = new RoomNode();
        living.getName().setText("S\u00e9jour");
        assertTrue(graph.addNode(living, new Point2D.Double(300, 300)));
        RoomNode garage = new RoomNode();
        garage.getName().setText("Garage");
        garage.setGarage(true);
        assertTrue(graph.addNode(garage, new Point2D.Double(800, 200)));
        BuildingPanelBehavior behavior = editorPart.getBehaviorManager().getBehaviors(BuildingPanelBehavior.class).get(0);
        paint(workspace, behavior, 1300, 900, "surfaces");
        Component card = findSurfacesCard(workspace);
        assertTrue(card.getHeight() > 100, card.getBounds() + "");
        // Nothing left empty below it
        int bottom = card.getParent().getHeight() - card.getY() - card.getHeight();
        assertTrue(bottom >= 0 && bottom <= 14, bottom + " px");
        assertEquals(936 * 736 - garage.getSurface(), behavior.getSurfaces().getFloorSurface(), 1);
        // A line of the list lights up its room, a click selects it
        BufferedImage before = paint(workspace, behavior, 1300, 900, "surfaces");
        Point line = findLine(card, "plan.surfaces.room.tooltip");
        card.dispatchEvent(new MouseEvent(card, MouseEvent.MOUSE_MOVED, 0, 0, line.x, line.y, 0, false));
        BufferedImage lit = paint(workspace, behavior, 1300, 900, "surfaces-hovered");
        int changed = 0;
        for (int x = 0; x < 900; x++)
        {
            for (int y = 0; y < 900; y++)
            {
                changed += before.getRGB(x, y) != lit.getRGB(x, y) ? 1 : 0;
            }
        }
        assertTrue(changed > 5000, changed + " pixels");
        card.dispatchEvent(new MouseEvent(card, MouseEvent.MOUSE_RELEASED, 0, MouseEvent.BUTTON1_DOWN_MASK, line.x, line.y, 1, false,
                MouseEvent.BUTTON1));
        assertEquals(List.of(living), editorPart.getSelectionHandler().getSelectedElements());
        card.dispatchEvent(new MouseEvent(card, MouseEvent.MOUSE_EXITED, 0, 0, -1, -1, 0, false));
        // One line in a low window, until the user unfolds it
        paint(workspace, behavior, 1300, 480, "surfaces-low");
        assertEquals(32, card.getHeight());
        paint(workspace, behavior, 1300, 900, "surfaces");
        press(workspace, findPanelButton(workspace, "plan.surfaces.fold"));
        paint(workspace, behavior, 1300, 900, "surfaces-folded");
        assertEquals(32, card.getHeight());
        press(workspace, findPanelButton(workspace, "plan.surfaces.unfold"));
        paint(workspace, behavior, 1300, 480, "surfaces-low-open");
        assertTrue(card.getHeight() > 100);
        // Over 150 m²
        graph.addLevel(true);
        graph.addLevel(true);
        paint(workspace, behavior, 1300, 1000, "surfaces-architect");
        assertTrue(behavior.getSurfaces().getFloorSurface() > BuildingSurfaces.ARCHITECT_SURFACE);
        graph.activate(graph.getRoofs());
        paint(workspace, behavior, 1300, 1000, "surfaces-roofs");
    }

    /**
     * A few tools with short names, what they are for being told apart; the variants of a thing are in its properties
     */
    @Test
    void shouldOfferOneToolPerThingWithAShortNameAndItsUse() throws Exception
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        List<com.horstmann.violet.product.diagram.abstracts.ToolCategory> categories = graph.getToolCategories();
        assertEquals(8, categories.size());
        for (com.horstmann.violet.product.diagram.abstracts.ToolCategory aCategory : categories)
        {
            assertTrue(aCategory.isLarge());
            List<String> names = new ArrayList<String>();
            for (Object aPrototype : aCategory.prototypes())
            {
                names.add(((INode) aPrototype).getToolTip());
            }
            assertEquals(names.size(), Set.copyOf(names).size(), names + "");
            assertTrue(names.size() <= 9, names + ""); // three rows of tiles
            assertTrue(names.stream().allMatch(aName -> aName.length() <= 22), names + "");
            assertTrue(aCategory.prototypes().stream().allMatch(aPrototype -> aCategory.getDescription(aPrototype).length() > 20));
        }
        Workspace workspace = createWorkspace();
        BuildingPanelBehavior behavior = ((EditorPart) workspace.getEditorPart()).getBehaviorManager()
                .getBehaviors(BuildingPanelBehavior.class).get(0);
        paint(workspace, behavior, 1300, 1750, "tools");
        paint(workspace, behavior, 900, 700, "tools-rail");
    }

    private double getStairwellSurface(StairsNode stairs) throws Exception
    {
        java.lang.reflect.Method method = StairsNode.class.getDeclaredMethod("getStairwell");
        method.setAccessible(true);
        return measure((Area) method.invoke(stairs));
    }

    private double measure(Area area)
    {
        double sum = 0;
        double[] c = new double[6];
        double x = 0, y = 0, startX = 0, startY = 0;
        for (java.awt.geom.PathIterator it = area.getPathIterator(null, 0.1); !it.isDone(); it.next())
        {
            int type = it.currentSegment(c);
            double nextX = type == java.awt.geom.PathIterator.SEG_CLOSE ? startX : c[0];
            double nextY = type == java.awt.geom.PathIterator.SEG_CLOSE ? startY : c[1];
            if (type == java.awt.geom.PathIterator.SEG_MOVETO)
            {
                startX = nextX;
                startY = nextY;
            }
            else
            {
                sum += x * nextY - nextX * y;
            }
            x = nextX;
            y = nextY;
        }
        return Math.abs(sum) / 2;
    }

    /**
     * Drops it as its tool does
     */
    @SuppressWarnings("unchecked")
    private <T extends PlacedNode> T lay(FloorPlanDiagramGraph graph, T prototype, double x, double y)
    {
        prototype.enableToolIcon();
        T node = (T) prototype.clone();
        assertTrue(graph.addNode(node, new Point2D.Double(x, y)));
        return node;
    }

    private void writePlan(IGraph graph, String name) throws Exception
    {
        String folder = System.getProperty("violet.bench.images");
        Rectangle2D bounds = graph.getClipBounds();
        BufferedImage image = new BufferedImage((int) bounds.getWidth() + 41, (int) bounds.getHeight() + 41, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, image.getWidth(), image.getHeight());
        g2.translate(20 - bounds.getX(), 20 - bounds.getY());
        graph.draw(g2);
        g2.dispose();
        if (folder != null)
        {
            ImageIO.write(image, "png", new File(folder, name + ".png"));
        }
    }

    private void writeAll(FloorPlanDiagramGraph graph, String name) throws Exception
    {
        String folder = System.getProperty("violet.bench.images");
        if (folder != null)
        {
            writeSection(graph, folder, name + "-section");
            writeVolume(graph, folder, name + "-volume");
        }
    }

    @Test
    void shouldGoUpToTheLevelAboveByStairsOfEveryForm() throws Exception
    {
        for (StairsKind aKind : StairsKind.values())
        {
            FloorPlanDiagramGraph graph = createHouse();
            PlanLevel ground = graph.getLevels().get(0);
            StairsNode prototype = new StairsNode();
            prototype.setKind(aKind);
            StairsNode stairs = lay(graph, prototype, 500, 400);
            assertEquals(0, getStairwellSurface(stairs), 1e-6, "nothing to open without a level above");
            PlanLevel first = graph.addLevel(true);
            assertEquals(first.getElevation() - ground.getElevation(), stairs.getRise(), 1);
            double riser = 1.0 * stairs.getRise() / stairs.getStepCount();
            assertTrue(riser > 16 && riser < 20, aKind + " " + riser);
            // The last step lies at the height of the floor above
            java.lang.reflect.Method getLayout = StairsNode.class.getDeclaredMethod("getLayout");
            getLayout.setAccessible(true);
            Object itsLayout = getLayout.invoke(stairs);
            java.lang.reflect.Method getSteps = itsLayout.getClass().getDeclaredMethod("getSteps");
            getSteps.setAccessible(true);
            List<?> steps = (List<?>) getSteps.invoke(itsLayout);
            java.lang.reflect.Method getTop = steps.get(0).getClass().getDeclaredMethod("top");
            getTop.setAccessible(true);
            assertEquals(stairs.getStepCount(), steps.size(), aKind + "");
            assertEquals(stairs.getRise(), (Double) getTop.invoke(steps.get(steps.size() - 1)), 0.5, aKind + "");
            assertTrue(stairs.getTreadDepth() >= 24 && stairs.getTreadDepth() <= 30, aKind + "");
            assertTrue(getStairwellSurface(stairs) > 10000, aKind + "");
            assertFalse(stairs.getGuardRail());
            graph.activate(ground);
            writePlan(ground, "stairs-" + aKind + "-low");
            writePlan(first, "stairs-" + aKind + "-up");
            writeAll(graph, "stairs-" + aKind);
            stairs.setLanding(true);
            stairs.setTurn(Hand.LEFT);
            writePlan(ground, "stairs-" + aKind + "-landing");
            // Here the plan cuts a half turn on its landing
            stairs.setRise(250);
            stairs.setStepCount(14);
            writePlan(ground, "stairs-" + aKind + "-landing-cut");
            stairs.setRise(null);
            stairs.setStepCount(null);
            stairs.setLanding(false);
            Rectangle2D left = stairs.getShape().getBounds2D();
            stairs.setTurn(Hand.RIGHT);
            if (aKind == StairsKind.STRAIGHT)
            {
                assertEquals(left, stairs.getShape().getBounds2D());
            }
            else
            {
                assertFalse(left.equals(stairs.getShape().getBounds2D()), aKind + "");
            }
            // Fewer steps, so higher ones
            stairs.setStepCount(12);
            assertEquals(12, stairs.getStepCount());
            FloorPlanDiagramGraph reloaded = saveAndRead(graph);
            StairsNode read = (StairsNode) reloaded.getLevels().get(0).getAllNodes().stream().filter(n -> n instanceof StairsNode).findFirst().get();
            assertEquals(aKind, read.getKind());
            assertEquals(12, read.getStepCount());
            assertEquals(stairs.getShape().getBounds2D(), read.getShape().getBounds2D());
        }
    }

    @Test
    void shouldCutTheFloorOpenWhereTheStairsGoThrough() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        PlanLevel first = graph.addLevel(true);
        graph.activate(graph.getLevels().get(0));
        double slab = first.getElevation() - 10;
        SectionNode section = graph.getSection().getDrawing();
        for (int i = 5; i < 75; i++)
        {
            assertTrue(isInked(graph, section, 100 + 10 * i + 5, slab), "the floor is whole at " + i);
        }
        StairsNode stairs = lay(graph, new StairsNode(), 500, 400);
        stairs.setStandardWidth(new com.horstmann.violet.product.diagram.floorplan.building.StandardSize(120, new int[] { 90, 120 }));
        int open = 0;
        for (int i = 5; i < 75; i++)
        {
            // The last step, paler than the slab, shows in the opening
            double t = 100 + 10 * i + 5;
            open += isInked(graph, section, t, slab) && getBrightness(graph, section, t, slab) < 220 ? 0 : 1;
        }
        assertEquals(12, open, 2, "as wide as the stairs");
        writeAll(graph, "stairwell");
    }

    private OpeningNode layOpening(FloorPlanDiagramGraph graph, OpeningKind kind, int width, int height, int leaves, double x, double y)
    {
        OpeningNode opening = new OpeningNode(kind, width, height, leaves);
        assertTrue(graph.addNode(opening, new Point2D.Double(x, y)));
        return opening;
    }

    @Test
    void shouldCloseAnOpeningWithUpToFourLeavesAndFoldItsShutters() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        OpeningNode window = layOpening(graph, OpeningKind.WINDOW, 80, 115, 1, 200, 800);
        double closed = window.getShape().getBounds2D().getWidth();
        window.setShutters(ShutterKind.SWINGING);
        // One leaf: one panel, on the side of its hinges
        assertEquals(closed + 80, window.getShape().getBounds2D().getWidth(), 1);
        for (int leaves : new int[] { 2, 4 })
        {
            // Two panels, else four folded in two on each side
            window.setWidth(leaves * 60);
            window.setLeaves(leaves);
            assertEquals(leaves, window.getLeaves());
            assertEquals(leaves * 60 + 2 * 60, window.getShape().getBounds2D().getWidth(), 1);
        }
        window.setWidth(180);
        window.setLeaves(3);
        assertEquals(180 + 2 * 60, window.getShape().getBounds2D().getWidth(), 1);
        // Two wide leaves: panels of 60 folded as well
        OpeningNode bay = layOpening(graph, OpeningKind.SLIDING_BAY, 240, 215, 2, 700, 800);
        bay.setShutters(ShutterKind.SWINGING);
        assertEquals(240 + 2 * 60, bay.getShape().getBounds2D().getWidth(), 1);
        // Folded back outside, never in the way inside
        assertTrue(bay.getShape().getBounds2D().getMaxY() > 803);
        FloorPlanDiagramGraph read = saveAndRead(graph);
        int found = 0;
        for (INode aNode : read.getLevels().get(0).getAllNodes())
        {
            if (aNode instanceof OpeningNode)
            {
                assertEquals(ShutterKind.SWINGING, ((OpeningNode) aNode).getShutters());
                found++;
            }
        }
        assertEquals(2, found);
        // Not between two rooms
        addWall(graph, WallKind.PARTITION, 500, 32, 500, 768);
        OpeningNode door = layOpening(graph, OpeningKind.FRENCH_WINDOW, 140, 215, 2, 500, 400);
        assertFalse(door.isPropertyShown("shutters"));
        assertTrue(bay.isPropertyShown("shutters"));
        assertTrue(bay.isPropertyShown("bayLeaves"));
        assertFalse(bay.isPropertyShown("leaves"));
    }

    @Test
    void shouldDrawArchesPortholesAndShutters() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        addWall(graph, WallKind.PARTITION, 500, 32, 500, 768);
        OpeningNode low = layOpening(graph, OpeningKind.WINDOW, 120, 125, 2, 150, 800);
        low.setArch(ArchKind.LOW);
        low.setShutters(ShutterKind.SWINGING);
        OpeningNode round = layOpening(graph, OpeningKind.FRENCH_WINDOW, 140, 225, 2, 420, 800);
        round.setArch(ArchKind.ROUND);
        round.setShutters(ShutterKind.SWINGING);
        OpeningNode porthole = layOpening(graph, OpeningKind.PORTHOLE, 60, 60, 1, 580, 800);
        assertEquals(155, porthole.getSill());
        porthole.setWidth(80);
        assertEquals(80, porthole.getHeight());
        OpeningNode four = layOpening(graph, OpeningKind.WINDOW, 240, 115, 4, 810, 800);
        four.setShutters(ShutterKind.SWINGING);
        OpeningNode rolling = layOpening(graph, OpeningKind.SLIDING_BAY, 300, 215, 3, 1000, 250);
        rolling.setShutters(ShutterKind.ROLLING);
        OpeningNode wide = layOpening(graph, OpeningKind.SLIDING_BAY, 240, 215, 4, 1000, 600);
        wide.setShutters(ShutterKind.SWINGING);
        OpeningNode three = layOpening(graph, OpeningKind.WINDOW, 180, 115, 3, 0, 400);
        three.setShutters(ShutterKind.SWINGING);
        OpeningNode door = layOpening(graph, OpeningKind.INTERIOR_DOOR, 83, 204, 1, 500, 300);
        door.setArch(ArchKind.ROUND);
        SectionNode section = graph.getSection().getDrawing();
        writePlan(graph.getLevels().get(0), "openings-plan");
        writeAll(graph, "openings");
        graph.getSection().setFromOtherSide(true);
        writePlan(graph.getSection(), "openings-other-section");
        assertNotNull(section);
    }

    @Test
    void shouldFollowTheRoofWithTheHeadsOfTheOpenings() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        RoofNode roof = withPitch(layRoof(graph, RoofKind.TWO_SLOPES, 500, 400), 30);
        PlanLevel ground = graph.getLevels().get(0);
        graph.activate(ground);
        // In the gable at the right: below the left slope, the ridge, then the right slope
        OpeningNode slanted = layOpening(graph, OpeningKind.WINDOW, 160, 115, 2, 1000, 200);
        int usual = slanted.getSill();
        assertEquals("115", slanted.getHeightText(), "nothing changes below the lintel");
        slanted.setArch(ArchKind.SLOPED);
        assertTrue(slanted.getHeightText().matches("\\d+\u2013\\d+ .+"), slanted.getHeightText());
        assertFalse(slanted.isPropertyShown("heightSize"));
        OpeningNode triangle = layOpening(graph, OpeningKind.WINDOW, 200, 115, 1, 1000, 400);
        triangle.setArch(ArchKind.TRIANGLE);
        assertTrue(triangle.getSill() > 300, "below the ridge: " + triangle.getSill());
        OpeningNode half = layOpening(graph, OpeningKind.WINDOW, 160, 115, 1, 1000, 640);
        half.setArch(ArchKind.TRIANGLE);
        // Too high for the roof there: its head is cut along it
        OpeningNode cut = layOpening(graph, OpeningKind.WINDOW, 120, 115, 2, 0, 300);
        cut.setSill(300);
        assertTrue(cut.getHeightText().contains("\u2013"), cut.getHeightText());
        // Without roof above it, a triangle of its own
        OpeningNode front = layOpening(graph, OpeningKind.WINDOW, 120, 115, 1, 500, 800);
        front.setArch(ArchKind.TRIANGLE);
        writePlan(ground, "heads-plan");
        writePlan(graph.getSection(), "heads-across-section");
        graph.getSection().setFromOtherSide(true);
        writePlan(graph.getSection(), "heads-across-other-section");
        graph.getSection().setLengthwise(true);
        writePlan(graph.getSection(), "heads-section");
        writeVolume(graph, System.getProperty("violet.bench.images"), "heads-volume");
        // The heads follow a change of the roof
        String before = slanted.getHeightText();
        List<RoofSide> sides = new ArrayList<RoofSide>(roof.getSides());
        sides.replaceAll(aSide -> aSide.withPitch(80));
        roof.setSides(sides);
        assertNotEquals(before, slanted.getHeightText());
        slanted.setArch(ArchKind.STRAIGHT);
        assertEquals(usual, slanted.getSill());
        graph = saveAndRead(graph);
        assertEquals(ArchKind.TRIANGLE, findWall(graph, 1000, 0).getChildren().stream().map(aChild -> ((OpeningNode) aChild).getArch())
                .filter(anArch -> anArch != ArchKind.STRAIGHT).findFirst().orElse(null));
    }

    @Test
    void shouldLayWindowsInDormersOfEveryForm() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        RoofNode roof = layRoof(graph, RoofKind.TWO_SLOPES, 500, 400);
        List<RoofSide> sides = new ArrayList<RoofSide>(roof.getSides());
        sides.replaceAll(aSide -> aSide.withPitch(100));
        roof.setSides(sides);
        PlanRoofs roofs = graph.getRoofs();
        // A dormer has its window by itself, a wide one several
        RoofElementNode dormer = new RoofElementNode(DormerKind.GABLED);
        assertTrue(graph.addNode(dormer, new Point2D.Double(150, 700)));
        roofs.settle();
        assertEquals(1, dormer.getWindowCount());
        dormer.setWidth(400);
        assertEquals(2, dormer.getWindowCount());
        dormer.setWidth(140);
        assertEquals(1, dormer.getWindowCount());
        // A window on a bare slope makes its dormer, a triangle one below two slopes
        OpeningNode window = new OpeningNode(OpeningKind.WINDOW, 100, 115, 2);
        assertFalse(graph.addNode(window, new Point2D.Double(-3000, -3000)));
        assertTrue(graph.canAddNode(window, new Point2D.Double(400, 700)));
        assertTrue(graph.addNode(window, new Point2D.Double(400, 700)));
        RoofElementNode around = (RoofElementNode) window.getParent();
        assertTrue(roofs.getAllNodes().contains(around));
        assertEquals(140, around.getWidth());
        assertSame(window, graph.findNodeUnderMarkers(new Point2D.Double(400, 696)));
        OpeningNode triangle = new OpeningNode(OpeningKind.WINDOW, 160, 115, 1);
        triangle.setArch(ArchKind.TRIANGLE);
        assertTrue(graph.addNode(triangle, new Point2D.Double(700, 700)));
        RoofElementNode small = (RoofElementNode) triangle.getParent();
        assertEquals(DormerKind.GABLED, small.getForm());
        assertEquals(0, small.getHeight());
        // One in a dormer that has its own takes the place of the one there
        OpeningNode other = new OpeningNode(OpeningKind.WINDOW, 60, 75, 1);
        assertTrue(graph.addNode(other, new Point2D.Double(150, 695)));
        assertSame(dormer, other.getParent());
        assertEquals(1, dormer.getWindowCount());
        // Walls are drawn there, not dropped; a door has no place there
        assertFalse(graph.canAddNode(new WallNode(WallKind.EXTERIOR), new Point2D.Double(400, 700)));
        assertFalse(graph.canAddNode(new OpeningNode(OpeningKind.GARAGE_DOOR, 240, 200, 1), new Point2D.Double(400, 700)));
        // On the other slope, wide ones
        RoofElementNode raise = new RoofElementNode(DormerKind.SHED_WITH_SIDES);
        raise.setWidth(560);
        assertTrue(graph.addNode(raise, new Point2D.Double(350, 60)));
        RoofElementNode shed = new RoofElementNode(DormerKind.SHED);
        shed.setWidth(200);
        assertTrue(graph.addNode(shed, new Point2D.Double(850, 60)));
        roofs.settle();
        assertEquals(3, raise.getWindowCount());
        raise.getWindows().get(1).setArch(ArchKind.ROUND);
        writePlan(roofs, "dormers-roofs");
        graph.getSection().setLengthwise(true);
        writeAll(graph, "dormers");
        graph.getSection().setFromOtherSide(true);
        writePlan(graph.getSection(), "dormers-other-section");
        graph.getSection().setLengthwise(false);
        writePlan(graph.getSection(), "dormers-across-section");
        // Without window, it stays blank
        shed.setWindowCount(0);
        graph = saveAndRead(graph);
        List<Integer> counts = new ArrayList<Integer>();
        graph.getRoofs().getElements().forEach(anElement -> counts.add(anElement.getWindowCount()));
        counts.sort(null);
        assertEquals(List.of(0, 1, 1, 1, 3), counts);
    }

    @Test
    void shouldMakeADormerFromAWallDrawnOnTheRoof() throws Exception
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        RoofNode roof = layRoof(graph, RoofKind.TWO_SLOPES, 500, 400);
        List<RoofSide> sides = new ArrayList<RoofSide>(roof.getSides());
        sides.replaceAll(aSide -> aSide.withPitch(80));
        roof.setSides(sides);
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        workspace.getSideBar().getGraphToolsBar().setSelectedTool(workspace.getSideBar().getGraphToolsBar().getNodeTools().stream()
                .filter(aTool -> aTool.getNodeOrEdge() instanceof WallNode).findFirst().orElseThrow());
        assertSame(graph.getRoofs(), graph.getActiveSheet(), "a wall may be drawn on the roofs");
        // The side first, then the front
        dragOnGraph(editorPart, new Point2D.Double(200, 500), new Point2D.Double(200, 500));
        dragOnGraph(editorPart, new Point2D.Double(200, 700), new Point2D.Double(200, 700));
        assertTrue(graph.getRoofs().getElements().isEmpty());
        dragOnGraph(editorPart, new Point2D.Double(700, 700), new Point2D.Double(700, 700));
        assertEquals(1, graph.getRoofs().getElements().size());
        RoofElementNode dormer = graph.getRoofs().getElements().get(0);
        assertEquals(500, dormer.getWidth());
        assertEquals(DormerKind.SHED, dormer.getForm());
        assertEquals(3, dormer.getWindowCount());
        assertEquals(List.of(dormer), editorPart.getSelectionHandler().getSelectedElements());
        // One step to undo
        UndoRedoCompoundBehavior undo = editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);
        undo.undo();
        assertTrue(graph.getRoofs().getElements().isEmpty());
        undo.redo();
        assertEquals(3, graph.getRoofs().getElements().get(0).getWindowCount());
        // Its middle window is dragged along the front, and stays in it far from it
        OpeningNode window = dormer.getWindows().get(1);
        double offset = window.getOffsetAlong();
        editorPart.getSelectionHandler().setSelectedTool(GraphTool.SELECTION_TOOL);
        dragOnGraph(editorPart, window.getCutPoint(0.5), new Point2D.Double(window.getCutPoint(0.5).getX() + 20, 640));
        assertEquals(20, Math.abs(window.getOffsetAlong() - offset), 3);
        assertSame(dormer, window.getParent());
        undo.undo();
        assertEquals(offset, window.getOffsetAlong(), 0.01);
        writePlan(graph.getRoofs(), "raise-roofs");
        writeAll(graph, "raise");
    }

    @Test
    void shouldOpenAFloorForALivingRoomTwoLevelsHigh() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        PlanLevel ground = graph.getLevels().get(0);
        PlanLevel first = graph.addLevel(true);
        RoomNode living = new RoomNode();
        living.getName().setText("S\u00e9jour");
        graph.activate(ground);
        assertTrue(graph.addNode(living, new Point2D.Double(300, 600)));
        double before = new BuildingSurfaces(graph).getFloorSurface();
        double slab = first.getElevation() - 10;
        SectionNode section = graph.getSection().getDrawing();
        // Upstairs, it opens the floor of its level, in the corner it is dropped near
        graph.activate(first);
        VoidNode hole = lay(graph, new VoidNode(), 260, 200);
        Rectangle2D r = hole.getShape().getBounds2D();
        assertEquals(32, r.getMinX(), 0.5);
        assertEquals(32, r.getMinY(), 0.5);
        assertEquals(before - 400 * 300, new BuildingSurfaces(graph).getFloorSurface(), 1);
        hole.setDepth(736);
        hole.setWidth(400);
        writePlan(first, "void-plan");
        writePlan(ground, "void-plan-below");
        writeAll(graph, "void");
        int open = 0;
        for (int i = 5; i < 95; i++)
        {
            double x = 100 + 10 * i + 5;
            open += isInked(graph, section, x, slab) && getBrightness(graph, section, x, slab) < 220 ? 0 : 1;
        }
        assertTrue(open > 20, "the floor is open: " + open);
        assertEquals(hole.getWidth(), findVoid(saveAndRead(graph).getLevels().get(1)).getWidth());
        // On the ground floor, it opens what lies above
        first.removeNode(hole);
        assertEquals(before, new BuildingSurfaces(graph).getFloorSurface(), 1);
        graph.activate(ground);
        lay(graph, new VoidNode(), 260, 200);
        assertEquals(before - 400 * 300, new BuildingSurfaces(graph).getFloorSurface(), 1);
        writePlan(first, "void-from-below-plan");
        writePlan(ground, "void-from-below-plan-ground");
    }

    private VoidNode findVoid(PlanLevel level)
    {
        for (INode aNode : level.getAllNodes())
        {
            if (aNode instanceof VoidNode)
            {
                return (VoidNode) aNode;
            }
        }
        return null;
    }

    @Test
    void shouldOpenTheCeilingUpToTheRoof() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        addWall(graph, WallKind.PARTITION, 500, 32, 500, 768);
        layRoof(graph, RoofKind.TWO_SLOPES, 500, 400);
        graph.activate(graph.getLevels().get(0));
        writePlan(graph.getSection(), "ceiling-closed-section");
        VoidNode hole = lay(graph, new VoidNode(), 260, 200);
        hole.setDepth(464);
        hole.setWidth(736);
        assertTrue(hole.getOpenCeiling());
        assertFalse(hole.isPropertyShown("openCeiling"));
        writePlan(graph.getLevels().get(0), "ceiling-plan");
        writeAll(graph, "ceiling");
        graph.getSection().setLengthwise(true);
        writePlan(graph.getSection(), "ceiling-lengthwise-section");
    }

    @Test
    void shouldTellTheSidesOfTheStairsAndTheirPlace() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        graph.addLevel(true);
        graph.activate(graph.getLevels().get(0));
        StairsNode stairs = lay(graph, new StairsNode(), 90, 400);
        Rectangle2D r = stairs.getShape().getBounds2D();
        List<Double> lengths = getStairsDimensions(stairs);
        // Against the wall on the left: its width, its length on the other side, and how far it is from three walls
        assertEquals(5, lengths.size(), lengths.toString());
        assertTrue(lengths.stream().anyMatch(aLength -> Math.abs(aLength - r.getHeight()) < 0.1), lengths.toString());
        assertTrue(lengths.stream().anyMatch(aLength -> Math.abs(aLength - r.getWidth()) < 0.1), lengths.toString());
        assertTrue(lengths.stream().anyMatch(aLength -> Math.abs(aLength - (968 - r.getMaxX())) < 0.1), lengths.toString());
        assertTrue(lengths.stream().anyMatch(aLength -> Math.abs(aLength - (r.getMinY() - 32)) < 0.1), lengths.toString());
        writePlan(graph.getLevels().get(0), "dimensions-straight");
        for (StairsKind aKind : StairsKind.values())
        {
            stairs.setKind(aKind);
            writePlan(graph.getLevels().get(0), "dimensions-" + aKind);
        }
        stairs.setDimensions(false);
        assertFalse(saveAndRead(graph).getLevels().get(0).getAllNodes().stream().filter(aNode -> aNode instanceof StairsNode)
                .allMatch(aNode -> ((StairsNode) aNode).getDimensions()));
        StairsNode steps = lay(graph, new StairsNode(), 700, 880);
        assertEquals(3, getStairsDimensions(steps).size());
        writePlan(graph.getLevels().get(0), "dimensions-outside");
    }

    @Test
    void shouldTellNoDistanceWhereTheSideOfTheStairsLiesExactlyBesideAWall() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        graph.addLevel(true);
        graph.activate(graph.getLevels().get(0));
        addWall(graph, WallKind.PARTITION, 400, 0, 400, 800);
        StairsNode stairs = new StairsNode();
        assertTrue(graph.addNode(stairs, new Point2D.Double(500, 200)));
        // 1.5 cm from the face of the partition (403.5), what still counts as against it: this place is on the side of the room itself
        double toMove = 405 - stairs.getShape().getBounds2D().getMinX();
        stairs.setLocation(new Point2D.Double(stairs.getLocation().getX() + toMove, stairs.getLocation().getY()));
        assertEquals(405, stairs.getShape().getBounds2D().getMinX(), 1e-9);
        List<Double> lengths = getStairsDimensions(stairs);
        assertTrue(lengths.stream().allMatch(aLength -> aLength > 2), lengths.toString());
        assertTrue(lengths.stream().anyMatch(aLength -> Math.abs(aLength - (968 - stairs.getShape().getBounds2D().getMaxX())) < 0.1),
                lengths.toString());
    }

    private List<Double> getStairsDimensions(StairsNode stairs) throws Exception
    {
        Class<?> type = Class.forName("com.horstmann.violet.product.diagram.floorplan.building.StairsDimensions");
        java.lang.reflect.Constructor<?> constructor = type.getDeclaredConstructor(StairsNode.class);
        constructor.setAccessible(true);
        java.lang.reflect.Method method = type.getDeclaredMethod("getLengths");
        method.setAccessible(true);
        List<Double> lengths = new ArrayList<Double>();
        ((List<?>) method.invoke(constructor.newInstance(stairs))).forEach(aLength -> lengths.add((Double) aLength));
        return lengths;
    }

    @Test
    void shouldGoFromTheGroundToTheDoorByOutsideSteps() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        graph.getSection().getDrawing().setGround(-70);
        OpeningNode door = new OpeningNode(OpeningKind.ENTRY_DOOR, 90, 215, 1);
        assertTrue(graph.addNode(door, new Point2D.Double(500, 800)));
        StairsNode steps = lay(graph, new StairsNode(), 480, 880);
        // Straight in front of the door, its back to the facade, a landing first
        Rectangle2D r = steps.getShape().getBounds2D();
        assertEquals(500, r.getCenterX(), 1);
        assertEquals(800, r.getMinY(), 0.5);
        assertEquals(120, r.getWidth(), 0.5);
        assertEquals(70, steps.getRise());
        assertEquals(4, steps.getStepCount());
        assertEquals(100 + 3 * 30, r.getHeight(), 0.5);
        assertFalse(steps.getGuardRail());
        // Higher above the ground, one could fall
        graph.getSection().getDrawing().setGround(-130);
        assertEquals(130, steps.getRise());
        assertTrue(steps.getGuardRail());
        writePlan(graph.getLevels().get(0), "outside-steps-plan");
        writeAll(graph, "outside-steps");
    }

    @Test
    void shouldLayATerraceOrABalconyAccordingToTheLevel() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        PlanLevel ground = graph.getLevels().get(0);
        graph.getSection().getDrawing().setGround(-120);
        double covered = new BuildingSurfaces(graph).getGroundSurface();
        PlatformNode terrace = lay(graph, new PlatformNode(), 500, 900);
        assertEquals(800, terrace.getShape().getBounds2D().getMinY(), 0.5);
        assertEquals(400, terrace.getWidth());
        assertEquals(300, terrace.getDepth());
        assertTrue(terrace.getGuardRail());
        assertEquals(covered + 400 * 300, new BuildingSurfaces(graph).getGroundSurface(), 1);
        // Steps dropped before it go up to it
        StairsNode steps = lay(graph, new StairsNode(), 500, 1160);
        assertEquals(1100, steps.getShape().getBounds2D().getMinY(), 0.5);
        assertEquals(120, steps.getRise());
        // Level with the ground: neither a guard rail nor a ground surface
        graph.getSection().getDrawing().setGround(-20);
        assertFalse(terrace.getGuardRail());
        assertEquals(covered, new BuildingSurfaces(graph).getGroundSurface(), 1);
        graph.getSection().getDrawing().setGround(-120);
        PlanLevel first = graph.addLevel(true);
        graph.activate(first);
        PlatformNode balcony = lay(graph, new PlatformNode(), 500, -80);
        assertEquals(0, balcony.getShape().getBounds2D().getMaxY(), 0.5);
        assertEquals(300, balcony.getWidth());
        assertEquals(120, balcony.getDepth());
        assertTrue(balcony.getGuardRail());
        layRoof(graph, RoofKind.TWO_SLOPES, 500, 400);
        writePlan(ground, "terrace-plan");
        writePlan(first, "balcony-plan");
        writeAll(graph, "terrace-balcony");
        graph.getSection().setLengthwise(true);
        writeSection(graph, System.getProperty("violet.bench.images", System.getProperty("java.io.tmpdir")), "terrace-balcony-lengthwise");
        // Refused where they make no sense
        graph.activate(graph.getRoofs());
        assertFalse(graph.getRoofs().addNode(new PlatformNode(), new Point2D.Double(500, 900)));
        FloorPlanDiagramGraph reloaded = saveAndRead(graph);
        assertEquals(new BuildingSurfaces(graph).getGroundSurface(), new BuildingSurfaces(reloaded).getGroundSurface(), 1);
    }

    @Test
    void shouldBringAlongWhatStandsAgainstAMovedWall() throws Exception
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        editorPart.getSelectionHandler().setSelectedTool(GraphTool.SELECTION_TOOL);
        PlatformNode terrace = lay(graph, new PlatformNode(), 300, 900);
        StairsNode terraceSteps = lay(graph, new StairsNode(), 300, 1160);
        StairsNode steps = lay(graph, new StairsNode(), 800, 880);
        StairsNode sideSteps = lay(graph, new StairsNode(), 1080, 300);
        StairsNode inside = lay(graph, new StairsNode(), 700, 400);
        List<PlacedNode> nodes = List.of(terrace, terraceSteps, steps, sideSteps, inside);
        List<Rectangle2D> before = new ArrayList<Rectangle2D>();
        nodes.forEach(aNode -> before.add(aNode.getShape().getBounds2D()));
        assertEquals(1000, before.get(3).getMinX(), 0.5);
        UndoRedoCompoundBehavior undoRedo = editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);
        // The bottom facade 1 m down: what stands against it follows, neither the steps of the other side nor the stairs inside
        WallNode bottom = findWall(graph, 1000, 800);
        double former = bottom.getStartOnGraph().getY();
        dragOnGraph(editorPart, new Point2D.Double(600, 790), new Point2D.Double(600, 890));
        double moved = bottom.getStartOnGraph().getY() - former;
        assertEquals(100, moved, 12);
        for (int i = 0; i < nodes.size(); i++)
        {
            Rectangle2D r = nodes.get(i).getShape().getBounds2D();
            assertEquals(before.get(i).getX(), r.getX(), 0.01, i + "");
            assertEquals(before.get(i).getY() + (i < 3 ? moved : 0), r.getY(), 0.01, i + "");
        }
        undoRedo.undo();
        for (int i = 0; i < nodes.size(); i++)
        {
            assertEquals(before.get(i), nodes.get(i).getShape().getBounds2D());
        }
        undoRedo.redo();
        assertEquals(before.get(0).getY() + moved, terrace.getShape().getBounds2D().getY(), 0.01);
        undoRedo.undo();
        // The right side farther: the bottom facade gets longer by its start, its terrace stays before the same place
        dragOnGraph(editorPart, new Point2D.Double(990, 600), new Point2D.Double(1090, 600));
        assertEquals(before.get(0), terrace.getShape().getBounds2D());
        assertEquals(before.get(1), terraceSteps.getShape().getBounds2D());
        assertEquals(before.get(2), steps.getShape().getBounds2D());
        assertTrue(sideSteps.getShape().getBounds2D().getMinX() > 1080);
        undoRedo.undo();
        // By the length written in the dialog
        findWall(graph, 1000, 0).setLength(900.0);
        assertEquals(before.get(3), sideSteps.getShape().getBounds2D());
    }

    @Test
    void shouldTurnATerraceWithItsWallAndMoveItOnceWhenSelectedWithIt() throws Exception
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        editorPart.getSelectionHandler().setSelectedTool(GraphTool.SELECTION_TOOL);
        PlatformNode terrace = lay(graph, new PlatformNode(), 300, 900);
        StairsNode steps = lay(graph, new StairsNode(), 300, 1160);
        Rectangle2D before = terrace.getShape().getBounds2D();
        Rectangle2D stepsBefore = steps.getShape().getBounds2D();
        WallNode bottom = findWall(graph, 1000, 800);
        editorPart.getSelectionHandler().clearSelection();
        editorPart.getSelectionHandler().addSelectedElement(terrace);
        editorPart.getSelectionHandler().addSelectedElement(bottom);
        dragOnGraph(editorPart, new Point2D.Double(700, 790), new Point2D.Double(700, 890));
        double moved = bottom.getStartOnGraph().getY() - 800;
        assertEquals(100, moved, 12);
        assertEquals(before.getY() + moved, terrace.getShape().getBounds2D().getY(), 0.01);
        assertEquals(stepsBefore.getY() + moved, steps.getShape().getBounds2D().getY(), 0.01);
        UndoRedoCompoundBehavior undoRedo = editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);
        undoRedo.undo();
        assertEquals(before, terrace.getShape().getBounds2D());
        assertEquals(stepsBefore, steps.getShape().getBounds2D());
        // The left end 3 m lower: the terrace turns with the wall and still touches it, its steps still touch it
        WallLinks links = new WallLinks(graph.getActiveSheet(), List.of(bottom));
        links.moveEnds(bottom, bottom.getStartOnGraph(), new Point2D.Double(0, 1100));
        links.follow();
        links.settle();
        double slope = Math.atan2(-300, 1000);
        java.awt.geom.AffineTransform straighten = java.awt.geom.AffineTransform.getRotateInstance(-slope, 1000, 800);
        Rectangle2D turned = straighten.createTransformedShape(terrace.getShape()).getBounds2D();
        assertEquals(800, turned.getMinY(), 0.1);
        assertEquals(before.getWidth(), turned.getWidth(), 0.1);
        assertEquals(before.getHeight(), turned.getHeight(), 0.1);
        assertEquals(turned.getMaxY(), straighten.createTransformedShape(steps.getShape()).getBounds2D().getMinY(), 0.1);
        writePlan(graph, "terrace-turned");
        links.createEdit().undo();
        assertEquals(before, terrace.getShape().getBounds2D());
        assertEquals(stepsBefore, steps.getShape().getBounds2D());
    }

    @Test
    void shouldChooseHowFarTheFlightsOfTwoQuarterTurnsLie() throws Exception
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        editorPart.getSelectionHandler().setSelectedTool(GraphTool.SELECTION_TOOL);
        StairsNode prototype = new StairsNode();
        prototype.setKind(StairsKind.TWO_QUARTER_TURNS);
        for (Hand aTurn : Hand.values())
        {
            prototype.setTurn(aTurn);
            StairsNode stairs = lay(graph, prototype, 500, 400);
            editorPart.getSelectionHandler().setSelectedElement(stairs);
            java.lang.reflect.Method getHandles = StairsNode.class.getDeclaredMethod("getHandles");
            getHandles.setAccessible(true);
            Object handle = ((List<?>) getHandles.invoke(stairs)).get(3);
            java.lang.reflect.Method getPoint = handle.getClass().getDeclaredMethod("point");
            getPoint.setAccessible(true);
            Point2D from = (Point2D) getPoint.invoke(handle);
            Rectangle2D r = stairs.getShape().getBounds2D();
            double x = Math.signum(Math.round(from.getX() - r.getCenterX())) * (Math.abs(from.getX() - r.getCenterX()) > r.getWidth() / 2 - 1 ? 1 : 0);
            double y = x != 0 ? 0 : Math.signum(from.getY() - r.getCenterY());
            double size = x != 0 ? r.getWidth() : r.getHeight();
            int tread = stairs.getTreadDepth();
            dragOnGraph(editorPart, from, new Point2D.Double(from.getX() + x * 2 * tread, from.getY() + y * 2 * tread));
            r = stairs.getShape().getBounds2D();
            assertEquals(size + 2 * tread, x != 0 ? r.getWidth() : r.getHeight(), 0.5, aTurn + "");
            StairsNode read = (StairsNode) saveAndRead(graph).getAllNodes().stream().filter(n -> n instanceof StairsNode).findFirst().get();
            assertEquals(r, read.getShape().getBounds2D());
            graph.removeNode(stairs);
        }
    }

    @Test
    void shouldShowNoLinkHandleAsNothingIsLinkedOnAPlan() throws Exception
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        editorPart.getSelectionHandler().setSelectedTool(GraphTool.SELECTION_TOOL);
        OpeningNode door = new OpeningNode(OpeningKind.ENTRY_DOOR, 90, 215, 1);
        assertTrue(graph.addNode(door, new Point2D.Double(500, 800)));
        RoomNode room = new RoomNode();
        assertTrue(graph.addNode(room, new Point2D.Double(700, 300)));
        FreeTextNode text = new FreeTextNode();
        text.getText().setText("North");
        assertTrue(graph.addNode(text, new Point2D.Double(300, 300)));
        com.horstmann.violet.workspace.editorpart.behavior.AddEdgeByDragBehavior behavior = editorPart.getBehaviorManager()
                .getBehaviors(com.horstmann.violet.workspace.editorpart.behavior.AddEdgeByDragBehavior.class).get(0);
        java.lang.reflect.Method getHandle = behavior.getClass().getDeclaredMethod("getHandleCenter");
        getHandle.setAccessible(true);
        for (INode aNode : List.of(door, door.getParent(), room, lay(graph, new StairsNode(), 300, 500), lay(graph, new PlatformNode(), 500, 900)))
        {
            editorPart.getSelectionHandler().setSelectedElement(aNode);
            assertNull(getHandle.invoke(behavior), aNode.getClass().getSimpleName());
        }
        editorPart.getSelectionHandler().setSelectedElement(text);
        assertNull(getHandle.invoke(behavior));
        editorPart.getSelectionHandler().setSelectedElement(door.getParent());
        paint(workspace, editorPart.getBehaviorManager().getBehaviors(BuildingPanelBehavior.class).get(0), 1500, 1000, "no-link-handle");
    }

    @Test
    void shouldKeepTheRotationHandleOfStairsAwayFromThePencil() throws Exception
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        editorPart.getSelectionHandler().setSelectedTool(GraphTool.SELECTION_TOOL);
        StairsNode prototype = new StairsNode();
        prototype.setKind(StairsKind.HALF_TURN);
        StairsNode stairs = lay(graph, prototype, 500, 400);
        editorPart.getSelectionHandler().setSelectedElement(stairs);
        EditPlacedBehavior behavior = editorPart.getBehaviorManager().getBehaviors(EditPlacedBehavior.class).get(0);
        java.lang.reflect.Method getHandle = EditPlacedBehavior.class.getDeclaredMethod("getRotationHandle", PlacedNode.class);
        getHandle.setAccessible(true);
        for (int i = 0; i < 24; i++)
        {
            Rectangle2D bounds = stairs.getShape().getBounds2D();
            Point2D handle = (Point2D) getHandle.invoke(behavior, stairs);
            // The pencil, the link handle and the "+" below it
            Rectangle2D buttons = new Rectangle2D.Double(bounds.getMaxX() - 5, bounds.getMinY() - 45, 50, 130);
            assertFalse(buttons.contains(handle), stairs.getAngle() + " " + handle);
            double before = stairs.getAngle();
            Point2D center = new Point2D.Double(bounds.getCenterX(), bounds.getCenterY());
            Point2D to = java.awt.geom.AffineTransform.getRotateInstance(Math.toRadians(15), center.getX(), center.getY()).transform(handle, null);
            dragOnGraph(editorPart, handle, to);
            assertEquals(15, (stairs.getAngle() - before + 360) % 360, 0.1, "turned by its handle");
        }
        paint(workspace, editorPart.getBehaviorManager().getBehaviors(BuildingPanelBehavior.class).get(0), 1500, 1000, "stairs-handle");
    }

    @Test
    void shouldDragAndSizeATerraceWithItsStepsAndUndo() throws Exception
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        graph.getSection().getDrawing().setGround(-120);
        assertEquals(1, editorPart.getBehaviorManager().getBehaviors(EditPlacedBehavior.class).size());
        PlatformNode terrace = lay(graph, new PlatformNode(), 500, 900);
        StairsNode steps = lay(graph, new StairsNode(), 500, 1160);
        editorPart.getSelectionHandler().setSelectedTool(GraphTool.SELECTION_TOOL);
        Rectangle2D terraceBefore = terrace.getShape().getBounds2D();
        Rectangle2D stepsBefore = steps.getShape().getBounds2D();
        // Along the facade, the steps with it
        dragOnGraph(editorPart, new Point2D.Double(400, 950), new Point2D.Double(530, 960));
        Rectangle2D r = terrace.getShape().getBounds2D();
        assertEquals(800, r.getMinY(), 0.5);
        double moved = r.getMinX() - terraceBefore.getMinX();
        assertTrue(moved > 100 && moved < 160, moved + "");
        assertEquals(moved, steps.getShape().getBounds2D().getMinX() - stepsBefore.getMinX(), 0.5);
        UndoRedoCompoundBehavior undoRedo = editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);
        undoRedo.undo();
        assertEquals(terraceBefore, terrace.getShape().getBounds2D());
        assertEquals(stepsBefore, steps.getShape().getBounds2D());
        // Deeper by the handle of its front, at its middle
        editorPart.getSelectionHandler().setSelectedElement(terrace);
        dragOnGraph(editorPart, new Point2D.Double(500, 1100), new Point2D.Double(500, 1200));
        assertEquals(400, terrace.getDepth());
        assertEquals(1200, steps.getShape().getBounds2D().getMinY(), 0.5);
        undoRedo.undo();
        assertEquals(300, terrace.getDepth());
        assertEquals(1100, steps.getShape().getBounds2D().getMinY(), 0.5);
        BuildingPanelBehavior behavior = editorPart.getBehaviorManager().getBehaviors(BuildingPanelBehavior.class).get(0);
        editorPart.getSelectionHandler().setSelectedElement(terrace);
        paint(workspace, behavior, 1500, 1300, "terrace-editor");
    }

    private Component findSurfacesCard(Workspace workspace)
    {
        List<Component> found = new ArrayList<Component>(List.of(workspace.getAWTComponent()));
        for (int i = 0; i < found.size(); i++)
        {
            if (found.get(i).getClass().getSimpleName().equals("SurfacesCard"))
            {
                return found.get(i);
            }
            if (found.get(i) instanceof Container)
            {
                found.addAll(List.of(((Container) found.get(i)).getComponents()));
            }
        }
        throw new AssertionError("No card of the surfaces");
    }

    private Point findLine(Component card, String tooltipKey)
    {
        String tooltip = java.util.ResourceBundle.getBundle("properties.FloorPlanDiagramGraphStrings").getString(tooltipKey);
        for (int y = 0; y < card.getHeight(); y++)
        {
            MouseEvent event = new MouseEvent(card, MouseEvent.MOUSE_MOVED, 0, 0, 40, y + 5, 0, false);
            if (tooltip.equals(((javax.swing.JComponent) card).getToolTipText(event)))
            {
                return event.getPoint();
            }
        }
        throw new AssertionError(tooltipKey);
    }

    @Test
    void shouldTurnWhatLiesOnARoofAfterItsSlope()
    {
        FloorPlanDiagramGraph graph = createHouse();
        RoofNode roof = layRoof(graph, RoofKind.FOUR_SLOPES, 500, 400);
        roof.setPitch(100);
        RoofElementNode skylight = new RoofElementNode(RoofElementKind.SKYLIGHT);
        skylight.setWidth(78);
        skylight.setHeight(118);
        assertTrue(graph.addNode(skylight, new Point2D.Double(500, 150)));
        graph.getRoofs().settle();
        // Seen from above, shorter along the slope
        assertEquals(78, skylight.getBounds().getWidth(), 1e-6);
        assertEquals(118 / Math.sqrt(2), skylight.getBounds().getHeight(), 1e-6);
        skylight.translate(-400, 250);
        assertEquals(118 / Math.sqrt(2), skylight.getBounds().getWidth(), 1e-6);
        assertEquals(78, skylight.getBounds().getHeight(), 1e-6);
        assertTrue(roof.getContainedNodes().contains(skylight));
        // Found before the roof it lies on
        assertSame(skylight, graph.findNode(new Point2D.Double(skylight.getBounds().getCenterX(), skylight.getBounds().getCenterY())));
        assertSame(roof, graph.findNode(new Point2D.Double(500, 300)));
        for (DormerKind aForm : DormerKind.values())
        {
            RoofElementNode dormer = new RoofElementNode(aForm);
            assertTrue(graph.addNode(dormer, new Point2D.Double(500, 80)));
            assertTrue(dormer.getBounds().getHeight() > 20, aForm + " " + dormer.getBounds());
            assertTrue(dormer.getBounds().getMaxY() < 401, "not beyond the ridge: " + aForm + " " + dormer.getBounds());
            draw(graph);
            graph.removeNode(dormer);
        }
    }

    @Test
    void shouldShapeARoofByItsCornersAndSidesAndUndoIt()
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        workspace.getAWTComponent().setSize(1200, 800);
        RoofNode roof = layRoof(graph, RoofKind.TWO_SLOPES, 500, 400);
        editorPart.getSelectionHandler().setSelectedElement(roof);
        Object before = roof.getUndoState();
        // The right side goes 2 m farther, the sides beside it follow
        dragOnGraph(editorPart, new Point2D.Double(1000, 300), new Point2D.Double(1200, 303));
        assertEquals(new Rectangle2D.Double(0, 0, 1200, 800), roof.getBounds());
        dragOnGraph(editorPart, new Point2D.Double(1200, 800), new Point2D.Double(1150, 900));
        assertEquals(900, roof.getBounds().getMaxY(), 1e-6);
        UndoRedoCompoundBehavior undoRedo = editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);
        undoRedo.undo();
        assertEquals(new Rectangle2D.Double(0, 0, 1200, 800), roof.getBounds());
        undoRedo.undo();
        assertEquals(before, roof.getUndoState());
    }

    @Test
    void shouldTakeTheWallsUnderTheMouseWhenARoofIsDroppedFromItsTool()
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        workspace.getAWTComponent().setSize(1200, 800);
        GraphTool roofTool = workspace.getSideBar().getGraphToolsBar().getNodeTools().stream()
                .filter(aTool -> aTool.getNodeOrEdge() instanceof RoofNode).findFirst().get();
        workspace.getSideBar().getGraphToolsBar().setSelectedTool(roofTool);
        assertSame(graph.getRoofs(), graph.getActiveSheet());
        AddNodeBehavior addNode = editorPart.getBehaviorManager().getBehaviors(AddNodeBehavior.class).get(0);
        addNode.onMouseToolClicked(roofTool);
        Point2D drop = editorPart.toComponentPoint(new Point2D.Double(300, 300));
        addNode.onMouseToolDragged(mouse(editorPart, MouseEvent.MOUSE_DRAGGED, drop));
        addNode.onMouseToolReleased(mouse(editorPart, MouseEvent.MOUSE_RELEASED, drop));
        RoofNode roof = graph.getRoofs().getRoofNodes().get(0);
        assertEquals(new Rectangle2D.Double(0, 0, 1000, 800), roof.getBounds());
        // Dropped: moved like any element from now on
        roof.setLocation(new Point2D.Double(3000, 0));
        assertEquals(new Rectangle2D.Double(3000, 0, 1000, 800), roof.getBounds());
        UndoRedoCompoundBehavior undoRedo = editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);
        undoRedo.undo();
        assertTrue(graph.getRoofs().getRoofNodes().isEmpty());
        undoRedo.redo();
        assertEquals(1, graph.getRoofs().getRoofNodes().size());
    }

    @Test
    void shouldTurnTheBuildingSeenInVolumeWithoutChangingThePlan()
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        workspace.getAWTComponent().setSize(1200, 800);
        assertFalse(graph.getVolume().isEmpty());
        assertTrue(new FloorPlanDiagramGraph().getVolume().isEmpty());
        for (RoofKind aKind : List.of(RoofKind.FLAT, RoofKind.ONE_SLOPE, RoofKind.TWO_SLOPES, RoofKind.FOUR_SLOPES, RoofKind.MANSARD))
        {
            RoofNode roof = layRoof(graph, aKind, 500, 400);
            assertTrue(graph.addNode(new RoofElementNode(DormerKind.GABLED), new Point2D.Double(500, 60)));
            assertTrue(graph.addNode(new RoofElementNode(RoofElementKind.CHIMNEY), new Point2D.Double(300, 300)));
            draw(graph.getVolume());
            for (RoofElementNode anElement : graph.getRoofs().getElements())
            {
                graph.removeNode(anElement);
            }
            graph.removeNode(roof);
        }
        graph.activate(graph.getVolume());
        // Nothing is added to it
        assertFalse(graph.canAddNode(new FreeTextNode(), new Point2D.Double(10, 10)));
        Rectangle2D bounds = graph.getClipBounds();
        double azimuth = graph.getVolume().getAzimuth();
        double heightAngle = graph.getVolume().getHeightAngle();
        GraphFile graphFile = (GraphFile) workspace.getGraphFile();
        boolean isSaveRequired = graphFile.isSaveRequired();
        dragOnGraph(editorPart, new Point2D.Double(200, 200), new Point2D.Double(300, 250));
        assertEquals((azimuth - 40 + 360) % 360, graph.getVolume().getAzimuth(), 1e-6);
        assertEquals(heightAngle + 20, graph.getVolume().getHeightAngle(), 1e-6);
        assertEquals(bounds, graph.getClipBounds());
        assertEquals(isSaveRequired, graphFile.isSaveRequired());
        dragOnGraph(editorPart, new Point2D.Double(200, 200), new Point2D.Double(200, 900));
        assertEquals(90, graph.getVolume().getHeightAngle(), 1e-6);
    }

    @Test
    void shouldChangeTheOverhangOfOneSideOfARoofByItsLabel() throws Exception
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        JScrollPane scrollPane = workspace.getAWTComponent().getScrollableEditorPart();
        scrollPane.setSize(1500, 1200);
        // So that the editor knows the part of it which is visible
        for (java.awt.Container parent = scrollPane.getParent(); parent != null; parent = parent.getParent())
        {
            parent.setSize(3000, 3000);
        }
        RoofNode roof = layRoof(graph, RoofKind.TWO_SLOPES, 500, 400);
        editorPart.getSelectionHandler().setSelectedElement(roof);
        for (int i = 0; i < 3; i++)
        {
            scrollPane.doLayout();
            scrollPane.getViewport().doLayout();
            runEvents(20);
        }
        assertTrue(editorPart.getVisibleRect().width > 1000);
        String folder = System.getProperty("violet.bench.images");
        for (int side = 0; side < 4; side++)
        {
            List<RoofSide> before = roof.getSides();
            Point2D p = roof.getOutlineOnGraph().get(side);
            Point2D q = roof.getOutlineOnGraph().get((side + 1) % 4);
            double nx = (q.getY() - p.getY()) / p.distance(q);
            double ny = -(q.getX() - p.getX()) / p.distance(q);
            // On the label, just beyond the edge of the roof
            double distance = before.get(side).overhang() + 14;
            Point2D label = new Point2D.Double((p.getX() + q.getX()) / 2 + nx * distance, (p.getY() + q.getY()) / 2 + ny * distance);
            // Never under the hint at the top of the view
            double top = editorPart.toGraphPoint(new Point2D.Double(0, editorPart.getVisibleRect().y)).getY();
            label.setLocation(label.getX(), Math.max(label.getY(), top + 48));
            dragOnScreen(editorPart, label, new Point2D.Double(label.getX() + nx * 31, label.getY() + ny * 31));
            for (int i = 0; i < 4; i++)
            {
                assertEquals(before.get(i).overhang() + (i == side ? 30 : 0), roof.getSides().get(i).overhang(), "side " + i);
                assertEquals(before.get(i).isSloping(), roof.getSides().get(i).isSloping());
            }
            if (side == 1)
            {
                UndoRedoCompoundBehavior undoRedo = editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);
                undoRedo.undo();
                assertEquals(before, roof.getSides());
                undoRedo.redo();
                assertEquals(before.get(1).overhang() + 30, roof.getSides().get(1).overhang());
            }
        }
        assertEquals(1, editorPart.getSelectionHandler().getSelectedElements().size());
        if (folder != null)
        {
            BufferedImage image = new BufferedImage(1500, 1200, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = image.createGraphics();
            editorPart.invalidate();
            scrollPane.getViewport().paint(g2);
            g2.dispose();
            javax.imageio.ImageIO.write(image, "png", new File(folder, "overhang.png"));
        }
    }

    @Test
    void shouldTurnTheSlopesOfARoofAboveTheSameWalls() throws Exception
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        RoofNode roof = layRoof(graph, RoofKind.TWO_SLOPES, 500, 400);
        roof.setSides(List.of(roof.getSides().get(0).withOverhang(40), roof.getSides().get(1), roof.getSides().get(2), roof.getSides().get(3)));
        RoofElementNode skylight = new RoofElementNode(RoofElementKind.SKYLIGHT);
        assertTrue(graph.addNode(skylight, new Point2D.Double(300, 200)));
        graph.getRoofs().settle();
        Rectangle2D place = skylight.getBounds();
        List<Point2D> outline = roof.getOutlineOnGraph();
        List<RoofSide> sides = roof.getSides();
        Rectangle2D covered = roof.getShape().getBounds2D();
        editorPart.getSelectionHandler().setSelectedElement(roof);
        // The handle lies on the right of the center: a turn of about 30 degrees
        dragOnScreen(editorPart, new Point2D.Double(546, 400), around(500, 400, 100, 31));
        assertEquals(30, roof.getTurn());
        assertEquals(outline, roof.getOutlineOnGraph());
        assertEquals(sides, roof.getSides());
        assertEquals(covered, roof.getShape().getBounds2D());
        // Where it was, turned after its slope
        assertEquals(place.getCenterX(), skylight.getBounds().getCenterX(), 0.1);
        assertEquals(place.getCenterY(), skylight.getBounds().getCenterY(), 0.1);
        assertTrue(roof.getContainedNodes().contains(skylight));
        writeRoofs(graph, "turned");
        String folder = System.getProperty("violet.bench.images");
        if (folder != null)
        {
            writeVolume(graph, folder, "turned-volume");
            writeSection(graph, folder, "turned-section");
        }
        draw(graph.getVolume());
        assertEquals(30, saveAndRead(graph).getRoofs().getRoofNodes().get(0).getTurn());
        UndoRedoCompoundBehavior undoRedo = editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);
        undoRedo.undo();
        assertEquals(0, roof.getTurn());
        undoRedo.redo();
        assertEquals(30, roof.getTurn());
        // Farther, the slopes rise from the walls beside, whose overhangs stay
        dragOnScreen(editorPart, around(500, 400, 46, 30), around(500, 400, 90, 88));
        assertEquals(0, roof.getTurn());
        assertEquals(outline, roof.getOutlineOnGraph());
        assertEquals(RoofKind.TWO_SLOPES, roof.getKind());
        assertEquals(List.of(false, true, false, true), roof.getSides().stream().map(aSide -> aSide.isSloping()).toList());
        assertEquals(40, roof.getSides().get(0).overhang());
        assertEquals(0, roof.getSides().get(1).overhang());
        writeRoofs(graph, "ridge");
        List<RoofSide> across = roof.getSides();
        // The menu turns it the same way
        roof.setSides(sides);
        roof.turnSlopes();
        assertEquals(across, roof.getSides());
        // An outline askew above the walls takes theirs
        roof.setSides(sides);
        List<Point2D> askew = new ArrayList<Point2D>();
        outline.forEach(p -> askew.add(around(500, 400, p.distance(500, 400), Math.toDegrees(Math.atan2(p.getY() - 400, p.getX() - 500)) + 20)));
        assertTrue(roof.setOutlineOnGraph(askew));
        dragOnScreen(editorPart, around(500, 400, 46, 20), around(500, 400, 90, 44));
        assertEquals(outline, roof.getOutlineOnGraph());
        assertEquals(45, Math.abs(roof.getTurn()));
        writeRoofs(graph, "askew");
        // Each form draws, turned any way, seen from above, in volume and cut
        for (RoofKind aKind : List.of(RoofKind.ONE_SLOPE, RoofKind.FOUR_SLOPES, RoofKind.MANSARD))
        {
            roof.setKind(aKind);
            roof.turnSlopes(20 - roof.getTurn());
            draw(graph.getVolume());
            draw(graph.getSection());
            writeRoofs(graph, "turned-" + aKind);
            if (folder != null)
            {
                writeVolume(graph, folder, "turned-volume-" + aKind);
            }
        }
    }

    private void writeSection(FloorPlanDiagramGraph graph, String folder, String name) throws Exception
    {
        Rectangle2D bounds = graph.getSection().getClipBounds();
        BufferedImage image = new BufferedImage((int) bounds.getWidth() + 1, (int) bounds.getHeight() + 1, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, image.getWidth(), image.getHeight());
        g2.translate(-bounds.getX(), -bounds.getY());
        graph.getSection().draw(g2);
        g2.dispose();
        javax.imageio.ImageIO.write(image, "png", new File(folder, name + ".png"));
    }

    private Point2D around(double x, double y, double distance, double degrees)
    {
        return new Point2D.Double(x + distance * Math.cos(Math.toRadians(degrees)), y + distance * Math.sin(Math.toRadians(degrees)));
    }

    /**
     * Writes the roofs being changed as they are seen, only to look at them (-Dviolet.bench.images=folder)
     */
    private void writeRoofs(FloorPlanDiagramGraph graph, String name)
    {
        String folder = System.getProperty("violet.bench.images");
        if (folder == null)
        {
            return;
        }
        BufferedImage image = new BufferedImage(1300, 1100, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, 1300, 1100);
        g2.translate(150, 150);
        graph.getRoofs().draw(g2);
        EditorPart editorPart = new EditorPart(graph);
        editorPart.getSelectionHandler().setSelectedElement(graph.getRoofs().getRoofNodes().get(0));
        new EditRoofBehavior(editorPart, getSelectionToolsBar(), graph).onPaint(g2);
        g2.dispose();
        try
        {
            javax.imageio.ImageIO.write(image, "png", new File(folder, name + ".png"));
        }
        catch (java.io.IOException e)
        {
            throw new java.io.UncheckedIOException(e);
        }
        writeVolume(graph, folder, name + "-volume");
    }

    private void dragOnGraph(EditorPart editorPart, Point2D from, Point2D to)
    {
        Point2D p = editorPart.toComponentPoint(from);
        editorPart.getBehaviorManager().fireOnMousePressed(mouse(editorPart, MouseEvent.MOUSE_PRESSED, p));
        Point2D q = editorPart.toComponentPoint(to);
        editorPart.getBehaviorManager().fireOnMouseDragged(mouse(editorPart, MouseEvent.MOUSE_DRAGGED, q));
        editorPart.getBehaviorManager().fireOnMouseReleased(mouse(editorPart, MouseEvent.MOUSE_RELEASED, q));
    }

    /**
     * Lays a roof on the walls around a point, its tool released there
     */
    private RoofNode layRoof(FloorPlanDiagramGraph graph, RoofKind kind, double x, double y)
    {
        graph.activate(graph.getRoofs());
        RoofNode roof = new RoofNode(kind);
        assertTrue(graph.addNode(roof, new Point2D.Double(x, y)));
        graph.getRoofs().settle();
        return roof;
    }

    private RoofNode withPitch(RoofNode roof, int pitch)
    {
        List<RoofSide> sides = new ArrayList<RoofSide>(roof.getSides());
        sides.replaceAll(aSide -> aSide.isSloping() ? aSide.withPitch(pitch) : aSide);
        roof.setSides(sides);
        return roof;
    }

    @Test
    void shouldOpenTheRoofOfTheWholeHouseOnlyInsideTheWallsOfAPartialStorey()
    {
        FloorPlanDiagramGraph graph = createHouse();
        PlanLevel storey = graph.addLevel(true);
        for (INode aNode : new ArrayList<INode>(storey.getAllNodes()))
        {
            if (aNode instanceof WallNode)
            {
                graph.removeNode(aNode);
            }
        }
        graph.activate(storey);
        addWall(graph, WallKind.EXTERIOR, 300, 0, 1000, 0);
        addWall(graph, WallKind.EXTERIOR, 1000, 0, 1000, 500);
        addWall(graph, WallKind.EXTERIOR, 1000, 500, 300, 500);
        addWall(graph, WallKind.EXTERIOR, 300, 500, 300, 0);
        RoofNode lower = withPitch(layRoof(graph, RoofKind.TWO_SLOPES, 150, 650), 30);
        lower.setOutlineOnGraph(List.of(new Point2D.Double(0, 0), new Point2D.Double(1000, 0), new Point2D.Double(1000, 800),
                new Point2D.Double(0, 800)));
        // The storey lies under its middle, but doesn't carry it
        assertSame(graph.getLevels().get(0), lower.findLevel());
        SectionNode section = graph.getSection().getDrawing();
        // Without a roof of its own yet, the storey already opens the one below. The line starts at y = -100.
        assertFalse(isInked(graph, section, 100 + 300, 250 + 90 + 12));
        assertTrue(isInked(graph, section, 100 + 600, 250 + 60 + 12));
        RoofNode upper = withPitch(layRoof(graph, RoofKind.TWO_SLOPES, 650, 250), 30);
        upper.setOutlineOnGraph(List.of(new Point2D.Double(300, 0), new Point2D.Double(1000, 0), new Point2D.Double(1000, 500),
                new Point2D.Double(300, 500)));
        assertSame(storey, upper.findLevel());
        assertFalse(isInked(graph, section, 100 + 300, 250 + 90 + 12));
        assertTrue(isInked(graph, section, 100 + 600, 250 + 60 + 12));
        // In volume, it goes on below the wide overhang of the upper roof
        upper.setOverhang(300);
        graph.getVolume().lookFrom(0, 15);
        int whole = countRoofPixels(graph);
        lower.setOutlineOnGraph(List.of(new Point2D.Double(0, 0), new Point2D.Double(300, 0), new Point2D.Double(300, 800),
                new Point2D.Double(0, 800)));
        int part = countRoofPixels(graph);
        assertTrue(whole > part + 3000, whole + " pixels, against " + part);
    }

    @Test
    void shouldDrawNoLineInVolumeBetweenTheWallsOfASameFacade()
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        // A wall of two pieces where a crossing one meets them, and a storey flush with it
        addWall(graph, WallKind.EXTERIOR, 0, 0, 1000, 0);
        addWall(graph, WallKind.EXTERIOR, 1000, 0, 1000, 800);
        addWall(graph, WallKind.EXTERIOR, 1000, 800, 400, 800);
        addWall(graph, WallKind.EXTERIOR, 400, 800, 0, 800);
        addWall(graph, WallKind.EXTERIOR, 0, 800, 0, 0);
        graph.addLevel(true);
        PlanVolume volume = graph.getVolume();
        volume.lookFrom(0, 5);
        Rectangle2D bounds = volume.getClipBounds();
        BufferedImage image = new BufferedImage((int) bounds.getWidth() + 1, (int) bounds.getHeight() + 1, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, image.getWidth(), image.getHeight());
        g2.translate(-bounds.getX(), -bounds.getY());
        volume.draw(g2);
        g2.dispose();
        // From the ground to the top, only the lines around the facade
        int x = image.getWidth() / 2 + 60;
        int lines = 0;
        boolean wasInk = false;
        for (int y = 0; y < image.getHeight(); y++)
        {
            boolean isInk = new Color(image.getRGB(x, y)).getGreen() < 130;
            lines += isInk && !wasInk ? 1 : 0;
            wasInk = isInk;
        }
        assertTrue(lines >= 1 && lines <= 3, lines + " lines");
        int middle = image.getHeight() / 2;
        int uprights = 0;
        wasInk = false;
        for (x = 0; x < image.getWidth(); x++)
        {
            boolean isInk = new Color(image.getRGB(x, middle)).getGreen() < 130;
            uprights += isInk && !wasInk ? 1 : 0;
            wasInk = isInk;
        }
        assertEquals(2, uprights);
    }

    @Test
    void shouldShowInVolumeWhatChangedInThePlans()
    {
        FloorPlanDiagramGraph graph = createHouse();
        OpeningNode window = new OpeningNode(OpeningKind.WINDOW, 120, 115, 2);
        assertTrue(graph.addNode(window, new Point2D.Double(500, 790)));
        RoomNode room = new RoomNode();
        assertTrue(graph.addNode(room, new Point2D.Double(500, 400)));
        graph.getVolume().lookFrom(0, 15);
        int[] before = getVolumePixels(graph);
        assertArrayEquals(before, getVolumePixels(graph));
        // The window stands on the floor of its room
        room.setFloorOffset(40);
        int[] raised = getVolumePixels(graph);
        assertFalse(Arrays.equals(before, raised));
        room.setFloorOffset(0);
        assertArrayEquals(before, getVolumePixels(graph));
        // Out of the walls, the label raises no room any more
        room.setFloorOffset(40);
        room.setLocation(new Point2D.Double(3000, 400));
        assertArrayEquals(before, getVolumePixels(graph));
        graph.removeNode(window);
        assertFalse(Arrays.equals(before, getVolumePixels(graph)));
    }

    @Test
    void shouldShowTheBasementInVolumeThroughTheGround()
    {
        FloorPlanDiagramGraph graph = createHouse();
        graph.getVolume().lookFrom(20, 25);
        int[] without = getVolumePixels(graph);
        double height = graph.getVolume().getClipBounds().getHeight();
        PlanLevel basement = graph.addLevel(false);
        basement.copyOutsideWalls(graph.getLevels().get(1));
        assertTrue(graph.getVolume().getClipBounds().getHeight() > height);
        int[] whole = getVolumePixels(graph);
        // A basement under a part of the house only is seen as such, with its windows
        for (INode aNode : new ArrayList<INode>(basement.getAllNodes()))
        {
            graph.removeNode(aNode);
        }
        assertArrayEquals(without, getVolumePixels(graph));
        addWall(graph, WallKind.EXTERIOR, 0, 0, 500, 0);
        addWall(graph, WallKind.EXTERIOR, 500, 0, 500, 800);
        addWall(graph, WallKind.EXTERIOR, 500, 800, 0, 800);
        addWall(graph, WallKind.EXTERIOR, 0, 800, 0, 0);
        int[] part = getVolumePixels(graph);
        assertFalse(Arrays.equals(whole, part));
        assertTrue(graph.addNode(new OpeningNode(OpeningKind.WINDOW, 120, 60, 1), new Point2D.Double(250, 790)));
        assertFalse(Arrays.equals(part, getVolumePixels(graph)));
        String folder = System.getProperty("violet.bench.images");
        if (folder != null)
        {
            writeVolume(graph, folder, "part");
            graph.addLevel(true);
            layRoof(graph, RoofKind.TWO_SLOPES, 500, 400);
            graph.getVolume().resetDirection();
            writeVolume(graph, folder, "roof");
        }
    }

    @Test
    void shouldShowTheOpeningsOfABasementCoveredOtherwiseThanTheGroundFloor()
    {
        for (boolean isBasementCovered : new boolean[] { true, false })
        {
            FloorPlanDiagramGraph graph = createHouse();
            PlanLevel groundFloor = graph.getLevels().get(0);
            PlanLevel basement = graph.addLevel(false);
            basement.copyOutsideWalls(groundFloor);
            // The whole basement above the ground, so that nothing of it is seen through the earth
            graph.getSection().getDrawing().setGround(-270);
            for (INode aNode : (isBasementCovered ? basement : groundFloor).getAllNodes())
            {
                if (aNode instanceof WallNode)
                {
                    ((WallNode) aNode).setCladding(WallCladding.STONE);
                }
            }
            graph.activate(basement);
            graph.getVolume().lookFrom(0, 15);
            int[] before = getVolumePixels(graph);
            assertTrue(graph.addNode(new OpeningNode(OpeningKind.GARAGE_DOOR, 240, 200, 1), new Point2D.Double(500, 790)));
            int[] after = getVolumePixels(graph);
            int changed = 0;
            for (int i = 0; i < before.length; i++)
            {
                changed += before[i] == after[i] ? 0 : 1;
            }
            writeVolume(graph, System.getProperty("violet.bench.images"), "basement-" + isBasementCovered);
            assertTrue(changed > 2000, changed + " pixels, basement covered: " + isBasementCovered);
        }
    }

    private void writeVolume(FloorPlanDiagramGraph graph, String folder, String name)
    {
        if (folder == null)
        {
            return;
        }
        Rectangle2D bounds = graph.getVolume().getClipBounds();
        BufferedImage image = new BufferedImage((int) bounds.getWidth() + 1, (int) bounds.getHeight() + 1, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, image.getWidth(), image.getHeight());
        graph.getVolume().draw(g2);
        g2.dispose();
        try
        {
            javax.imageio.ImageIO.write(image, "png", new File(folder, name + ".png"));
        }
        catch (java.io.IOException e)
        {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private int[] getVolumePixels(FloorPlanDiagramGraph graph)
    {
        BufferedImage image = new BufferedImage(900, 900, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        graph.getVolume().draw(g2);
        g2.dispose();
        return image.getRGB(0, 0, 900, 900, null, 0, 900);
    }

    private int countRoofPixels(FloorPlanDiagramGraph graph)
    {
        BufferedImage image = new BufferedImage(1400, 1400, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        Rectangle2D bounds = graph.getVolume().getClipBounds();
        g2.translate(-bounds.getX(), -bounds.getY());
        graph.getVolume().draw(g2);
        g2.dispose();
        int count = 0;
        for (int x = 0; x < image.getWidth(); x++)
        {
            for (int y = 0; y < image.getHeight(); y++)
            {
                Color color = new Color(image.getRGB(x, y));
                count += color.getRed() - color.getBlue() > 18 ? 1 : 0;
            }
        }
        return count;
    }

    /**
     * @return true if something is drawn on a section at a distance along its line and an altitude
     */
    private boolean isInked(FloorPlanDiagramGraph graph, SectionNode section, double t, double altitude)
    {
        return getPixel(graph, section, t, altitude) >>> 24 != 0;
    }

    /**
     * @return how light a section is drawn there, from 0 to 255
     */
    private int getBrightness(FloorPlanDiagramGraph graph, SectionNode section, double t, double altitude)
    {
        return getPixel(graph, section, t, altitude) & 0xFF;
    }

    private int getPixel(FloorPlanDiagramGraph graph, SectionNode section, double t, double altitude)
    {
        BufferedImage image = new BufferedImage(5, 5, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        Point2D p = section.toGraphPoint(t, altitude);
        g2.translate(2.5 - p.getX(), 2.5 - p.getY());
        section.getGraph().draw(g2);
        g2.dispose();
        return image.getRGB(2, 2);
    }

    @Test
    void shouldSaveAndReadAgainAPlan() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        OpeningNode door = new OpeningNode(OpeningKind.INTERIOR_DOOR, 73, 204, 1);
        assertTrue(graph.addNode(door, new Point2D.Double(300, 790)));
        door.setHand(com.horstmann.violet.product.diagram.floorplan.building.Hand.LEFT);
        RoomNode room = new RoomNode();
        assertTrue(graph.addNode(room, new Point2D.Double(400, 300)));
        assertTrue(graph.addNode(new SurfaceTableNode(), new Point2D.Double(1300, 0)));
        PlanLevel attic = graph.addLevel(true);
        attic.setName("Attic");
        attic.setCeilingHeight(220);
        PlanLevel cellar = graph.addLevel(false);
        cellar.copyOutsideWalls(graph.getLevels().get(1));
        assertEquals(4, cellar.getAllNodes().size());
        graph.activate(graph.getSection());
        assertTrue(graph.addNode(new FreeTextNode(), new Point2D.Double(50, 50)));
        RoofNode roof = layRoof(graph, RoofKind.FOUR_SLOPES, 500, 400);
        roof.setStart(100);
        roof.setSides(List.of(roof.getSides().get(0).withPitch(45), roof.getSides().get(1), roof.getSides().get(2).withOverhang(20),
                roof.getSides().get(3).withStart(120)));
        RoofElementNode dormer = new RoofElementNode(DormerKind.HIPPED);
        assertTrue(graph.addNode(dormer, new Point2D.Double(500, 100)));
        RoofElementNode chimney = new RoofElementNode(RoofElementKind.CHIMNEY);
        assertTrue(graph.addNode(chimney, new Point2D.Double(300, 500)));
        draw(graph);

        XHTMLPersistenceService persistenceService = new XHTMLPersistenceService(false);
        BeanInjector.getInjector().inject(persistenceService);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        persistenceService.write(graph, out);
        FloorPlanDiagramGraph building = (FloorPlanDiagramGraph) persistenceService.read(new ByteArrayInputStream(out.toByteArray()));
        List<WallNode> walls = new ArrayList<WallNode>();
        OpeningNode reloadedDoor = null;
        RoomNode reloadedRoom = null;
        // The ground floor is shown first, the other sheets are there too
        assertEquals(3, building.getLevels().size());
        PlanLevel reloaded = building.getLevels().get(1);
        assertSame(reloaded, building.getActiveSheet());
        assertEquals("Attic", building.getLevels().get(2).getName());
        assertEquals(270, building.getLevels().get(2).getElevation());
        assertEquals(220, building.getLevels().get(2).getCeilingHeight());
        assertEquals(4, building.getLevels().get(0).getAllNodes().size());
        assertEquals(graph.getSection().getLine(), building.getSection().getLine());
        assertEquals(2, building.getSection().getAllNodes().size());
        assertEquals(1, building.getRoofs().getRoofNodes().size());
        RoofNode reloadedRoof = building.getRoofs().getRoofNodes().get(0);
        assertEquals(roof.getUndoState(), reloadedRoof.getUndoState());
        assertEquals(roof.getOutlineOnGraph(), reloadedRoof.getOutlineOnGraph());
        for (RoofElementNode anElement : building.getRoofs().getElements())
        {
            RoofElementNode original = anElement.getKind() == RoofElementKind.DORMER ? dormer : chimney;
            assertEquals(original.getKind(), anElement.getKind());
            assertEquals(original.getForm(), anElement.getForm());
            // Its windows are other objects
            assertEquals(((List<?>) original.getUndoState()).subList(0, 6), ((List<?>) anElement.getUndoState()).subList(0, 6));
            assertEquals(original.getWindows().stream().map(OpeningNode::getOffsetAlong).toList(),
                    anElement.getWindows().stream().map(OpeningNode::getOffsetAlong).toList());
            assertEquals(original.getBounds(), anElement.getBounds());
        }
        assertEquals(graph.getRoofs().getElements().stream().map(RoofElementNode::getKind).toList(),
                building.getRoofs().getElements().stream().map(RoofElementNode::getKind).toList());
        for (INode aNode : reloaded.getAllNodes())
        {
            if (aNode instanceof WallNode)
            {
                walls.add((WallNode) aNode);
            }
            else if (aNode instanceof OpeningNode)
            {
                reloadedDoor = (OpeningNode) aNode;
            }
            else if (aNode instanceof RoomNode)
            {
                reloadedRoom = (RoomNode) aNode;
            }
        }
        assertEquals(4, walls.size());
        assertNotNull(reloadedDoor);
        assertTrue(reloadedDoor.getParent() instanceof WallNode);
        assertEquals(door.getOffsetAlong(), reloadedDoor.getOffsetAlong(), 1e-9);
        assertEquals(73, reloadedDoor.getWidth());
        assertEquals(com.horstmann.violet.product.diagram.floorplan.building.Hand.LEFT, reloadedDoor.getHand());
        assertNotNull(reloadedRoom);
        assertEquals(room.getSurface(), reloadedRoom.getSurface(), 1e-6);
        // Defaults are not written
        String text = out.toString("UTF-8");
        assertFalse(text.contains("insulationSide"));
        assertNull(walls.get(0).getHeight());
        draw(building);
        // Written again, the same
        ByteArrayOutputStream again = new ByteArrayOutputStream();
        persistenceService.write(building, again);
        assertEquals(text.length(), again.toString("UTF-8").length());
    }

    @Test
    void shouldReadOnTheGroundFloorTheElementsOfAFileWithoutLevels() throws Exception
    {
        String file = "<floorPlanDiagramGraph><nodes><roomNode><location x=\"400.0\" y=\"300.0\"/></roomNode></nodes>"
                + "<edges/></floorPlanDiagramGraph>";
        com.horstmann.violet.framework.file.persistence.XMLPersistenceService persistenceService = new com.horstmann.violet.framework.file.persistence.XMLPersistenceService();
        BeanInjector.getInjector().inject(persistenceService);
        FloorPlanDiagramGraph building = (FloorPlanDiagramGraph) persistenceService.read(new ByteArrayInputStream(file.getBytes("UTF-8")));
        assertEquals(1, building.getLevels().size());
        assertEquals(1, building.getLevels().get(0).getAllNodes().size());
        assertEquals(1, building.getAllNodes().size());
        assertSame(building.getLevels().get(0), building.getAllNodes().iterator().next().getGraph());
    }

    @Test
    void shouldDrawEveryToolOfThePlan()
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        BufferedImage image = new BufferedImage(60, 60, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        for (INode aPrototype : graph.getNodePrototypes())
        {
            assertNotNull(aPrototype.getBounds());
            aPrototype.draw(g2);
        }
        g2.dispose();
    }

    @Test
    void shouldTurnAWallByItsHandleAroundItsMiddleWithTheWallJoinedToItFollowingAndUndoIt()
    {
        GraphFile graphFile = new GraphFile(FloorPlanDiagramGraph.class);
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) graphFile.getGraph();
        WallNode wall = addWall(graph, WallKind.INTERIOR, 100, 200, 500, 200);
        WallNode joined = addWall(graph, WallKind.INTERIOR, 500, 200, 500, 500);
        EditorPart editorPart = createPlanEditor(graphFile, wall);
        UndoRedoCompoundBehavior undoRedo = editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);

        // The handle lies off the middle of the wall, on its right (below a wall drawn to the right), beyond its half thickness
        Point2D handle = new Point2D.Double(300, 200 + 10 + 26);
        // Turned by about 32 degrees clockwise: 30 degrees, by steps of 15
        double radians = Math.toRadians(90 + 32);
        Point2D to = new Point2D.Double(300 + Math.cos(radians) * 36, 200 + Math.sin(radians) * 36);
        Point2D fromOnScreen = editorPart.toComponentPoint(handle);
        Point2D toOnScreen = editorPart.toComponentPoint(to);
        editorPart.getBehaviorManager().fireOnMousePressed(mouse(editorPart, MouseEvent.MOUSE_PRESSED, fromOnScreen));
        editorPart.getBehaviorManager().fireOnMouseDragged(mouse(editorPart, MouseEvent.MOUSE_DRAGGED, toOnScreen));
        editorPart.getBehaviorManager().fireOnMouseReleased(mouse(editorPart, MouseEvent.MOUSE_RELEASED, toOnScreen));

        double cos = Math.cos(Math.toRadians(30)) * 200;
        double sin = Math.sin(Math.toRadians(30)) * 200;
        assertNear(new Point2D.Double(300 - cos, 200 - sin), wall.getStartOnGraph());
        assertNear(new Point2D.Double(300 + cos, 200 + sin), wall.getEndOnGraph());
        assertEquals(400, wall.getLength(), 1e-6);
        // The joined wall keeps its other end and follows by the end it shares
        assertNear(wall.getEndOnGraph(), joined.getStartOnGraph());
        assertNear(new Point2D.Double(500, 500), joined.getEndOnGraph());

        undoRedo.undo();
        assertNear(new Point2D.Double(100, 200), wall.getStartOnGraph());
        assertNear(new Point2D.Double(500, 200), wall.getEndOnGraph());
        assertNear(new Point2D.Double(500, 200), joined.getStartOnGraph());
        undoRedo.redo();
        assertNear(new Point2D.Double(300 + cos, 200 + sin), joined.getStartOnGraph());
    }

    @Test
    void shouldTurnAWallByHalfATurnWithoutLosingItsLength()
    {
        // User's report: turned by 180 degrees, a wall vanished (its start went where its end was, then both ends together)
        GraphFile graphFile = new GraphFile(FloorPlanDiagramGraph.class);
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) graphFile.getGraph();
        WallNode before = addWall(graph, WallKind.INTERIOR, 100, 500, 100, 200);
        WallNode wall = addWall(graph, WallKind.INTERIOR, 100, 200, 500, 200);
        WallNode after = addWall(graph, WallKind.INTERIOR, 500, 200, 500, 500);
        EditorPart editorPart = createPlanEditor(graphFile, wall);
        Point2D handle = editorPart.toComponentPoint(new Point2D.Double(300, 200 + 10 + 26));
        editorPart.getBehaviorManager().fireOnMousePressed(mouse(editorPart, MouseEvent.MOUSE_PRESSED, handle));
        // Round the middle, step by step, up to the other side
        for (int degrees = 100; degrees <= 270; degrees += 10)
        {
            double radians = Math.toRadians(degrees);
            Point2D to = editorPart.toComponentPoint(new Point2D.Double(300 + Math.cos(radians) * 36, 200 + Math.sin(radians) * 36));
            editorPart.getBehaviorManager().fireOnMouseDragged(mouse(editorPart, MouseEvent.MOUSE_DRAGGED, to));
            assertEquals(400, wall.getLength(), 1e-6, "at " + degrees);
        }
        assertNear(new Point2D.Double(500, 200), wall.getStartOnGraph());
        assertNear(new Point2D.Double(100, 200), wall.getEndOnGraph());
        // Each joined wall follows the end it shared, now on the other side
        assertNear(new Point2D.Double(500, 200), before.getEndOnGraph());
        assertNear(new Point2D.Double(100, 500), before.getStartOnGraph());
        assertNear(new Point2D.Double(100, 200), after.getStartOnGraph());
        assertNear(new Point2D.Double(500, 500), after.getEndOnGraph());
    }

    @Test
    void shouldBringTheLinkedWallsAlongWhenAWallIsDraggedAndUndoIt()
    {
        GraphFile graphFile = new GraphFile(FloorPlanDiagramGraph.class);
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) graphFile.getGraph();
        drawHouse(graph);
        WallNode top = wallAt(graph, 500, 5);
        WallNode right = wallAt(graph, 995, 400);
        WallNode bottom = wallAt(graph, 500, 795);
        // Between the top wall and a partition stopping on the left and right walls
        WallNode across = addWall(graph, WallKind.PARTITION, 32, 400, 968, 400);
        WallNode partition = addWall(graph, WallKind.PARTITION, 600, 396, 600, 32);
        OpeningNode window = new OpeningNode(OpeningKind.WINDOW, 120, 115, 2);
        bottom.addChild(window, new Point2D.Double());
        window.setPosition(200.0); // from x = 800 to 680
        EditorPart editorPart = createPlanEditor(graphFile, null);
        UndoRedoCompoundBehavior undoRedo = editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);

        // Dragged 100 to the right and a little down: exactly across itself
        dragWall(editorPart, new Point2D.Double(990, 600), 100, 6);
        assertEnds(right, 1100, 0, 1100, 800);
        assertEnds(top, 0, 0, 1100, 0);
        assertEnds(bottom, 1100, 800, 0, 800);
        assertEnds(across, 32, 400, 1068, 400);
        assertEnds(partition, 600, 396, 600, 32);
        // The start of its wall moved, not the window
        assertEquals(300, window.getPosition(), 1e-6);
        undoRedo.undo();
        assertEnds(right, 1000, 0, 1000, 800);
        assertEnds(bottom, 1000, 800, 0, 800);
        assertEnds(across, 32, 400, 968, 400);
        assertEquals(200, window.getPosition(), 1e-6);
        undoRedo.redo();
        assertEnds(across, 32, 400, 1068, 400);
        undoRedo.undo();

        // The top wall dragged down: the side walls and the partition get shorter
        dragWall(editorPart, new Point2D.Double(300, 5), 0, 50);
        assertEnds(top, 0, 50, 1000, 50);
        assertEnds(right, 1000, 50, 1000, 800);
        assertEnds(partition, 600, 396, 600, 82);
        // Longer from its dialog, its linked wall follows too
        top.setLength(1200.0);
        assertEnds(right, 1200, 50, 1000, 800);
    }

    @Test
    void shouldUnlinkWallsMoveThemAloneAndLinkThemAgain() throws Exception
    {
        GraphFile graphFile = new GraphFile(FloorPlanDiagramGraph.class);
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) graphFile.getGraph();
        drawHouse(graph);
        WallNode top = wallAt(graph, 500, 5);
        WallNode right = wallAt(graph, 995, 400);
        WallNode bottom = wallAt(graph, 500, 795);
        WallNode partition = addWall(graph, WallKind.PARTITION, 500, 400, 968, 400);
        EditorPart editorPart = createPlanEditor(graphFile, null);
        MoveWallsBehavior behavior = editorPart.getBehaviorManager().getBehaviors(MoveWallsBehavior.class).get(0);
        UndoRedoCompoundBehavior undoRedo = editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);

        // The corner of two walls only
        WallEditor corner = edit(top, right);
        assertFalse(corner.canLink());
        assertTrue(corner.canUnlink());
        assertFalse(corner.canSplit());
        behavior.change(corner::unlink);
        assertTrue(corner.canLink());
        assertFalse(top.isLinked(false));
        assertTrue(right.isLinked(false), "still linked to the bottom wall");
        FloorPlanDiagramGraph read = saveAndRead(graph);
        assertEquals(1, read.getAllNodes().stream().filter(n -> n instanceof WallNode
                && (((WallNode) n).isUnlinked(true) || ((WallNode) n).isUnlinked(false))).count());
        undoRedo.undo();
        assertTrue(top.isLinked(false));

        // From every wall: it moves alone
        behavior.change(() -> edit(right).unlink());
        assertFalse(partition.isLinked(false));
        dragWall(editorPart, new Point2D.Double(990, 600), 100, 0);
        assertEnds(right, 1100, 0, 1100, 800);
        assertEnds(top, 0, 0, 1000, 0);
        assertEnds(bottom, 1000, 800, 0, 800);
        assertEnds(partition, 500, 400, 968, 400);
        // Taken away, the ends are unlinked from nothing any more
        assertFalse(right.isUnlinked(true) || right.isUnlinked(false) || partition.isUnlinked(false));
        dragWall(editorPart, new Point2D.Double(1090, 600), -100, 0);
        assertEnds(right, 1000, 0, 1000, 800);
        assertTrue(top.isLinked(false));
        undoRedo.undo();
        undoRedo.undo();
        assertEnds(right, 1000, 0, 1000, 800);
        assertFalse(top.isLinked(false));
        // Linked again with all that it touches
        behavior.change(() -> edit(right).link());
        assertTrue(top.isLinked(false) && bottom.isLinked(true) && partition.isLinked(false));
    }

    @Test
    void shouldBringTheEndsOfTwoWallsTogetherToLinkThem()
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        // Apart, at right angles: both up to the corner of their lines
        WallNode a = addWall(graph, WallKind.EXTERIOR, 0, 0, 450, 0);
        WallNode b = addWall(graph, WallKind.EXTERIOR, 500, 60, 500, 400);
        assertNotNull(edit(a, b).link());
        assertEnds(a, 0, 0, 500, 0);
        assertEnds(b, 500, 0, 500, 400);
        assertFalse(edit(a, b).canLink());
        assertNull(edit(a, b).link());
        // A partition up to the inside face of the wall it comes to, a bearing wall up to its blocks
        WallNode partition = addWall(graph, WallKind.PARTITION, 100, 200, 400, 200);
        assertNotNull(edit(partition, b).link());
        assertEnds(partition, 100, 200, 468, 200);
        WallNode bearing = addWall(graph, WallKind.INTERIOR, 100, 300, 520, 300);
        assertNotNull(edit(bearing, b).link());
        assertEnds(bearing, 100, 300, 480, 300);
        // In line: halfway
        WallNode left = addWall(graph, WallKind.PARTITION, 0, 900, 200, 900);
        WallNode right = addWall(graph, WallKind.PARTITION, 600, 900, 300, 900);
        assertNotNull(edit(left, right).link());
        assertEnds(left, 0, 900, 250, 900);
        assertEnds(right, 600, 900, 250, 900);
    }

    @Test
    void shouldSplitAWallInTwoWithItsOpeningsAndUndoIt() throws Exception
    {
        GraphFile graphFile = new GraphFile(FloorPlanDiagramGraph.class);
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) graphFile.getGraph();
        drawHouse(graph);
        WallNode top = wallAt(graph, 500, 5);
        List<OpeningNode> windows = new ArrayList<OpeningNode>();
        for (double aPosition : new double[] { 700, 100, 460 })
        {
            OpeningNode window = new OpeningNode(OpeningKind.WINDOW, 120, 115, 2);
            top.addChild(window, new Point2D.Double());
            window.setPosition(aPosition);
            windows.add(window);
        }
        EditorPart editorPart = createPlanEditor(graphFile, null);
        MoveWallsBehavior behavior = editorPart.getBehaviorManager().getBehaviors(MoveWallsBehavior.class).get(0);
        UndoRedoCompoundBehavior undoRedo = editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);
        int inked = countInkedPixels(graph);
        List<Rectangle2D> places = windows.stream().map(OpeningNode::getBoundsOnGraph).toList();

        behavior.change(() -> edit(top).split());
        // A window lies in the middle: cut beside it, on its nearest side
        WallNode second = wallAt(graph, 900, 5);
        assertNotSame(top, second);
        assertEnds(top, 0, 0, 460, 0);
        assertEnds(second, 460, 0, 1000, 0);
        assertEquals(List.of(windows.get(1)), top.getChildren());
        assertEquals(List.of(windows.get(0), windows.get(2)), second.getChildren());
        assertEquals(places, windows.stream().map(OpeningNode::getBoundsOnGraph).toList());
        assertEquals(inked, countInkedPixels(graph), "no line between both pieces");
        assertTrue(top.isLinked(false) && second.isLinked(true) && second.isLinked(false));
        assertEquals(5, WallLinks.findWalls(saveAndRead(graph).getActiveSheet()).size());

        undoRedo.undo();
        assertEquals(4, WallLinks.findWalls(graph.getActiveSheet()).size());
        assertEnds(top, 0, 0, 1000, 0);
        assertEquals(new ArrayList<Object>(windows), top.getChildren());
        assertEquals(places, windows.stream().map(OpeningNode::getBoundsOnGraph).toList());
        undoRedo.redo();
        assertSame(second, wallAt(graph, 900, 5));
        assertEnds(second, 460, 0, 1000, 0);
        assertEquals(places, windows.stream().map(OpeningNode::getBoundsOnGraph).toList());
        undoRedo.undo();
        // Too short to be split
        assertFalse(edit(addWall(graph, WallKind.PARTITION, 100, 100, 115, 100)).canSplit());
    }

    @Test
    void shouldMergeWallsInLineWithTheirOpeningsAndUndoIt()
    {
        GraphFile graphFile = new GraphFile(FloorPlanDiagramGraph.class);
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) graphFile.getGraph();
        WallNode first = addWall(graph, WallKind.PARTITION, 0, 300, 400, 300);
        // Drawn the other way
        WallNode second = addWall(graph, WallKind.PARTITION, 700, 300, 400, 300);
        WallNode crossing = addWall(graph, WallKind.PARTITION, 400, 300, 400, 600);
        List<OpeningNode> doors = new ArrayList<OpeningNode>();
        for (WallNode aWall : List.of(first, second))
        {
            OpeningNode door = new OpeningNode(OpeningKind.INTERIOR_DOOR, 83, 204, 1);
            aWall.addChild(door, new Point2D.Double());
            door.setPosition(50.0);
            doors.add(door);
        }
        List<Rectangle2D> places = doors.stream().map(OpeningNode::getBoundsOnGraph).toList();
        EditorPart editorPart = createPlanEditor(graphFile, null);
        MoveWallsBehavior behavior = editorPart.getBehaviorManager().getBehaviors(MoveWallsBehavior.class).get(0);
        UndoRedoCompoundBehavior undoRedo = editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);
        editorPart.getSelectionHandler().addSelectedElement(first);
        editorPart.getSelectionHandler().addSelectedElement(second);

        assertFalse(edit(first, crossing).canMerge());
        behavior.change(() -> edit(first, second).merge());
        assertEnds(first, 0, 300, 700, 300);
        assertEquals(List.of(first), editorPart.getSelectionHandler().getSelectedElements());
        assertEquals(2, WallLinks.findWalls(graph.getActiveSheet()).size());
        // The doors stay where they are, opening on the same side
        assertEquals(places, doors.stream().map(OpeningNode::getBoundsOnGraph).toList());
        assertTrue(crossing.isLinkedAlong(true, first));
        undoRedo.undo();
        assertEnds(first, 0, 300, 400, 300);
        assertEnds(second, 700, 300, 400, 300);
        assertSame(second, doors.get(1).getParent());
        assertEquals(places, doors.stream().map(OpeningNode::getBoundsOnGraph).toList());
        undoRedo.redo();
        assertEnds(first, 0, 300, 700, 300);
        assertEquals(places, doors.stream().map(OpeningNode::getBoundsOnGraph).toList());

        // Exterior walls: only with their thickness on the same side; what was split is merged back
        WallNode facade = addWall(graph, WallKind.EXTERIOR, 0, 0, 600, 0);
        assertFalse(edit(facade, addWall(graph, WallKind.EXTERIOR, 900, 0, 600, 0)).canMerge());
        assertFalse(edit(facade, addWall(graph, WallKind.EXTERIOR, 620, 0, 800, 0)).canMerge());
        edit(facade).split();
        WallNode half = wallAt(graph, 450, 5);
        assertNotNull(edit(facade, half).merge());
        assertEnds(facade, 0, 0, 600, 0);
    }

    /**
     * @return the wall under a point
     */
    private WallNode wallAt(FloorPlanDiagramGraph graph, double x, double y)
    {
        return (WallNode) graph.findNode(new Point2D.Double(x, y));
    }

    /**
     * @return the number of inked pixels of a plan: the same when a wall split in two is drawn as before
     */
    private int countInkedPixels(FloorPlanDiagramGraph graph)
    {
        BufferedImage image = new BufferedImage(1200, 1000, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, 1200, 1000);
        g2.translate(100, 100);
        graph.draw(g2);
        g2.dispose();
        int count = 0;
        for (int x = 100; x < 1101; x++)
        {
            for (int y = 100; y < 130; y++)
            {
                count += (image.getRGB(x, y) & 0xFF) < 128 ? 1 : 0;
            }
        }
        return count;
    }

    private WallEditor edit(WallNode... walls)
    {
        return new WallEditor((PlanSheet) walls[0].getGraph(), List.of(walls));
    }

    private void assertEnds(WallNode wall, double x1, double y1, double x2, double y2)
    {
        assertNear(new Point2D.Double(x1, y1), wall.getStartOnGraph());
        assertNear(new Point2D.Double(x2, y2), wall.getEndOnGraph());
    }

    /**
     * Drags the wall under a point, not selected before
     */
    private void dragWall(EditorPart editorPart, Point2D from, double dx, double dy)
    {
        Point2D press = editorPart.toComponentPoint(from);
        Point2D middle = editorPart.toComponentPoint(new Point2D.Double(from.getX() + dx / 2, from.getY() + dy / 2));
        Point2D release = editorPart.toComponentPoint(new Point2D.Double(from.getX() + dx, from.getY() + dy));
        editorPart.getSelectionHandler().clearSelection();
        editorPart.getBehaviorManager().fireOnMousePressed(mouse(editorPart, MouseEvent.MOUSE_PRESSED, press));
        editorPart.getBehaviorManager().fireOnMouseDragged(mouse(editorPart, MouseEvent.MOUSE_DRAGGED, middle));
        editorPart.getBehaviorManager().fireOnMouseDragged(mouse(editorPart, MouseEvent.MOUSE_DRAGGED, release));
        editorPart.getBehaviorManager().fireOnMouseReleased(mouse(editorPart, MouseEvent.MOUSE_RELEASED, release));
    }

    @Test
    void shouldExtendTheDrawingAreaWhileAWallIsDrawnClickAfterClick()
    {
        GraphTool tool = new GraphTool(new WallNode(WallKind.EXTERIOR), "wall");
        EditorPart editorPart = createScrolledEditor(new FloorPlanDiagramGraph(), tool);
        IGraph graph = editorPart.getGraph();
        editorPart.dispatchEvent(mouse(editorPart, MouseEvent.MOUSE_PRESSED, new Point2D.Double(200, 200)));
        editorPart.dispatchEvent(mouse(editorPart, MouseEvent.MOUSE_RELEASED, new Point2D.Double(200, 200)));
        editorPart.dispatchEvent(move(editorPart, inView(editorPart, 300, 300)));
        editorPart.dispatchEvent(move(editorPart, inView(editorPart, 300, 395)));
        double before = editorPart.getDrawingArea().getMaxY();
        waitUntil(() -> editorPart.getDrawingArea().getMaxY() > before + 300);
        // Out of the diagram: nothing scrolls any more
        editorPart.dispatchEvent(new MouseEvent(editorPart, MouseEvent.MOUSE_EXITED, 0, 0, 0, 0, 0, false));
        double after = editorPart.getDrawingArea().getMaxY();
        runEvents(200);
        assertEquals(after, editorPart.getDrawingArea().getMaxY(), 1e-6);
        Point2D end = inView(editorPart, 300, 395);
        editorPart.dispatchEvent(mouse(editorPart, MouseEvent.MOUSE_PRESSED, end));
        editorPart.dispatchEvent(mouse(editorPart, MouseEvent.MOUSE_RELEASED, end));
        WallNode wall = (WallNode) graph.getAllNodes().iterator().next();
        assertTrue(wall.getEndOnGraph().getY() > before + 250, "end at " + wall.getEndOnGraph());
    }

    @Test
    void shouldShowWhatThePointOfAWallLinesUpWith()
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        drawHouse(graph); // from 0, 0 to 1000, 800
        PlanSnapper snapper = new PlanSnapper(graph, 1, java.util.Collections.emptyList());
        Point2D from = new Point2D.Double(-500, 100);
        // A wall beside the house, drawn down to about its bottom: it stops in front of the facade
        Point2D end = snapper.snap(new Point2D.Double(-499, 794), from, false);
        assertNear(new Point2D.Double(-500, 800), end);
        PlanGuides guides = new PlanGuides();
        snapper.addGuides(guides, end, from);
        assertEquals(1, guides.getLines().size());
        assertNear(end, guides.getLines().get(0).getP1());
        assertNear(new Point2D.Double(0, 800), guides.getLines().get(0).getP2());
        // Nothing when nothing lines up
        PlanGuides none = new PlanGuides();
        snapper.addGuides(none, new Point2D.Double(-500, 650), from);
        assertTrue(none.getLines().isEmpty());
        // Free with Alt
        assertNear(new Point2D.Double(-499, 794), snapper.snap(new Point2D.Double(-499, 794), from, true));
    }

    /**
     * User's case: a partition beside an insulated wall, its face in line with the one of the insulation, not its axis
     */
    @Test
    void shouldLineUpTheFaceOfAPartitionWithTheOneOfAnInsulatedWall()
    {
        GraphFile graphFile = new GraphFile(FloorPlanDiagramGraph.class);
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) graphFile.getGraph();
        drawHouse(graph); // its bottom facade at 800, the inside face of its insulation at 768
        WallNode partition = addWall(graph, WallKind.PARTITION, 1100, 600, 1400, 600);
        addWall(graph, WallKind.PARTITION, 1100, 600, 1100, 700);
        EditorPart editorPart = createPlanEditor(graphFile, null);
        for (double[] aCase : new double[][] { { 797, 796.5 }, { 803, 803.5 }, { 765, 764.5 }, { 771, 771.5 } })
        {
            double before = partition.getStartOnGraph().getY();
            Point2D from = new Point2D.Double(1250, before);
            editorPart.dispatchEvent(mouse(editorPart, MouseEvent.MOUSE_PRESSED, editorPart.toComponentPoint(from)));
            for (double y : new double[] { before + 20, aCase[0] })
            {
                editorPart.dispatchEvent(mouse(editorPart, MouseEvent.MOUSE_DRAGGED,
                        editorPart.toComponentPoint(new Point2D.Double(1250, y))));
            }
            assertEquals(aCase[1], partition.getStartOnGraph().getY(), 1e-6);
            PlanSnapper snapper = new PlanSnapper(graph, 1, List.of(partition));
            snapper.setPlacedWall(partition, false);
            PlanGuides guides = new PlanGuides();
            snapper.addGuides(guides, partition.getEndOnGraph(), partition.getStartOnGraph());
            double face = guides.getLines().stream().filter(l -> l.getY1() == l.getY2()).findFirst().get().getY1();
            assertEquals(aCase[0] > 780 ? 800 : 768, face, 1e-6);
            editorPart.dispatchEvent(mouse(editorPart, MouseEvent.MOUSE_RELEASED,
                    editorPart.toComponentPoint(new Point2D.Double(1250, aCase[0]))));
        }
        // The same when it is drawn: its first corner already
        PlanSnapper snapper = new PlanSnapper(graph, 1, List.of(partition));
        snapper.setPlacedWall(new WallNode(WallKind.PARTITION), false);
        assertEquals(796.5, snapper.snap(new Point2D.Double(1500, 797), null, false).getY(), 1e-6);
    }

    /**
     * User's report: the dimension crossing the leaves of a window took the press, and a window never left its wall
     */
    @Test
    void shouldDragAnOpeningOntoAnotherWallOrOutOfAnyWall()
    {
        GraphFile graphFile = new GraphFile(FloorPlanDiagramGraph.class);
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) graphFile.getGraph();
        drawHouse(graph); // from 0, 0 to 1000, 800
        OpeningNode window = new OpeningNode(OpeningKind.WINDOW, 140, 115, 2);
        assertTrue(graph.addNode(window, new Point2D.Double(300, 0)));
        WallNode top = window.getWall();
        double offset = window.getStoredOffset();
        EditorPart editorPart = createPlanEditor(graphFile, null);
        // On the chain of dimensions, 25 cm inside, where it crosses a leaf
        Point2D press = new Point2D.Double(window.getCutPoint(0.1).getX(), 57);
        assertSame(window, graph.findNode(press));
        dragOpening(editorPart, press, new Point2D.Double(press.getX() + 100, 60));
        assertSame(top, window.getParent());
        assertEquals(offset + 100, window.getStoredOffset(), 5);
        double slid = window.getStoredOffset();
        // Onto the wall on the left, then onto the bottom one
        press = new Point2D.Double(window.getCutPoint(0.1).getX(), 57);
        dragOpening(editorPart, press, new Point2D.Double(press.getX() - window.getCutPoint(0.5).getX() + 10, 357));
        WallNode left = (WallNode) window.getParent();
        assertNotSame(top, left);
        assertEquals(0, left.getStartOnGraph().getX(), 1e-6);
        assertEquals(0, left.getEndOnGraph().getX(), 1e-6);
        press = window.getCutPoint(0.5);
        dragOpening(editorPart, press, new Point2D.Double(600, 790));
        WallNode bottom = (WallNode) window.getParent();
        assertEquals(800, bottom.getStartOnGraph().getY(), 1e-6);
        assertEquals(600, window.getCutPoint(0.5).getX(), 1);
        // In the void, then into a wall again
        press = window.getCutPoint(0.5);
        dragOpening(editorPart, press, new Point2D.Double(500, 400));
        assertNull(window.getParent());
        assertNull(window.getWall());
        assertTrue(graph.getAllNodes().contains(window));
        assertNear(new Point2D.Double(500, 400), window.getCutPoint(0.5));
        dragOpening(editorPart, window.getCutPoint(0.5), new Point2D.Double(300, 10));
        assertSame(top, window.getParent());
        assertFalse(window.isShownInAnotherWall());
        // Each drag undone, then done again
        UndoRedoCompoundBehavior undo = editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);
        undo.undo();
        assertNull(window.getParent());
        assertNear(new Point2D.Double(500, 400), window.getCutPoint(0.5));
        undo.undo();
        assertSame(bottom, window.getParent());
        undo.undo();
        assertSame(left, window.getParent());
        undo.undo();
        assertSame(top, window.getParent());
        assertEquals(slid, window.getStoredOffset(), 1e-6);
        undo.undo();
        assertEquals(offset, window.getStoredOffset(), 1e-6);
        for (int i = 0; i < 4; i++)
        {
            undo.redo();
        }
        assertNull(window.getParent());
        assertNear(new Point2D.Double(500, 400), window.getCutPoint(0.5));
    }

    private void dragOpening(EditorPart editorPart, Point2D from, Point2D to)
    {
        editorPart.dispatchEvent(mouse(editorPart, MouseEvent.MOUSE_PRESSED, editorPart.toComponentPoint(from)));
        for (int i = 1; i <= 10; i++)
        {
            editorPart.dispatchEvent(mouse(editorPart, MouseEvent.MOUSE_DRAGGED,
                    editorPart.toComponentPoint(new Point2D.Double(from.getX() + (to.getX() - from.getX()) * i / 10,
                            from.getY() + (to.getY() - from.getY()) * i / 10))));
        }
        editorPart.dispatchEvent(mouse(editorPart, MouseEvent.MOUSE_RELEASED, editorPart.toComponentPoint(to)));
    }

    @Test
    void shouldLineUpAWindowWithTheOneInFrontOfIt()
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        drawHouse(graph);
        OpeningNode back = new OpeningNode(OpeningKind.WINDOW, 120, 115, 1);
        OpeningNode front = new OpeningNode(OpeningKind.WINDOW, 80, 115, 1);
        assertTrue(graph.addNode(back, new Point2D.Double(250, 0)));
        assertTrue(graph.addNode(front, new Point2D.Double(700, 800)));
        Point2D location = front.getLocation();
        front.setLocation(new Point2D.Double(location.getX() - 446, location.getY()));
        assertEquals(254, front.getCutPoint(0.5).getX(), 1);
        graph.findNewParentOnDrop(front, new Point2D.Double(254, 800));
        assertEquals(250, front.getCutPoint(0.5).getX(), 0.51);
        PlanGuides guides = new PlanGuides();
        new OpeningAlignment(front, List.of(back, front)).addTo(guides);
        assertEquals(1, guides.getLines().size());
        // Set again as an undo or a redo does: at the same place
        front.setLocation(front.getLocation());
        assertEquals(250, front.getCutPoint(0.5).getX(), 0.51);
    }

    @Test
    void shouldKeepTheLengthOfALongWallInTheView()
    {
        java.awt.geom.Rectangle2D view = new java.awt.geom.Rectangle2D.Double(0, 0, 600, 400);
        assertNear(new Point2D.Double(200, 100),
                PlanDrawing.getVisibleMiddle(new Point2D.Double(-3000, 100), new Point2D.Double(400, 100), view));
        assertNear(new Point2D.Double(300, 200),
                PlanDrawing.getVisibleMiddle(new Point2D.Double(300, -900), new Point2D.Double(300, 5000), view));
        assertNull(PlanDrawing.getVisibleMiddle(new Point2D.Double(-300, 100), new Point2D.Double(-300, 200), view));
    }

    @Test
    void shouldExtendTheDrawingAreaWhileAWallIsDrawnByADrag()
    {
        EditorPart editorPart = createScrolledEditor(new FloorPlanDiagramGraph(),
                new GraphTool(new WallNode(WallKind.PARTITION), "wall"));
        dragToTheBottom(editorPart, new Point2D.Double(200, 200));
    }

    @Test
    void shouldExtendTheDrawingAreaWhileAWallIsDragged()
    {
        for (boolean isEndDragged : new boolean[] { true, false })
        {
            FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
            WallNode wall = addWall(graph, WallKind.EXTERIOR, 100, 100, 100, 250);
            addWall(graph, WallKind.EXTERIOR, 100, 100, 300, 100);
            EditorPart editorPart = createScrolledEditor(graph, GraphTool.SELECTION_TOOL);
            editorPart.getSelectionHandler().setSelectedElement(wall);
            dragToTheBottom(editorPart, editorPart.toComponentPoint(new Point2D.Double(isEndDragged ? 100 : 98, isEndDragged ? 250 : 200)));
            assertTrue(wall.getEndOnGraph().getY() > 500, "end at " + wall.getEndOnGraph());
        }
    }

    /**
     * Drags from a point to the bottom of the view and holds the mouse there: the area grows
     */
    private void dragToTheBottom(EditorPart editorPart, Point2D from)
    {
        editorPart.dispatchEvent(mouse(editorPart, MouseEvent.MOUSE_PRESSED, from));
        editorPart.dispatchEvent(mouse(editorPart, MouseEvent.MOUSE_DRAGGED, inView(editorPart, 200, 300)));
        editorPart.dispatchEvent(mouse(editorPart, MouseEvent.MOUSE_DRAGGED, inView(editorPart, 200, 395)));
        double before = editorPart.getDrawingArea().getMaxY();
        waitUntil(() -> editorPart.getDrawingArea().getMaxY() > before + 300);
        editorPart.dispatchEvent(mouse(editorPart, MouseEvent.MOUSE_RELEASED, inView(editorPart, 200, 395)));
    }

    /**
     * @return an editor in a scroll pane of 600 x 400, with this tool, scrolling as in a workspace
     */
    private EditorPart createScrolledEditor(FloorPlanDiagramGraph graph, GraphTool tool)
    {
        EditorPart editorPart = new EditorPart(graph);
        IGraphToolsBar toolsBar = (IGraphToolsBar) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] { IGraphToolsBar.class },
                (proxy, method, args) -> "getSelectedTool".equals(method.getName()) ? tool : null);
        editorPart.getSelectionHandler().setSelectedTool(tool);
        editorPart.getBehaviorManager().addBehavior(new AutoScrollOnDragBehavior(editorPart, toolsBar));
        editorPart.getBehaviorManager().addBehavior(new EditPlanPointsBehavior(editorPart, toolsBar));
        editorPart.getBehaviorManager().addBehavior(new MoveWallsBehavior(editorPart, toolsBar));
        editorPart.getBehaviorManager().addBehavior(new DrawPlanBehavior(editorPart, toolsBar));
        JScrollPane scrollPane = new JScrollPane(editorPart);
        scrollPane.setBorder(null);
        scrollPane.setSize(600, 400);
        for (int i = 0; i < 3; i++)
        {
            scrollPane.doLayout();
            scrollPane.getViewport().doLayout();
            runEvents(20);
        }
        return editorPart;
    }

    private Point2D inView(EditorPart editorPart, int x, int y)
    {
        Point position = ((JViewport) editorPart.getParent()).getViewPosition();
        return new Point2D.Double(position.x + x, position.y + y);
    }

    private MouseEvent move(EditorPart editorPart, Point2D p)
    {
        return new MouseEvent(editorPart, MouseEvent.MOUSE_MOVED, 0, 0, (int) p.getX(), (int) p.getY(), 0, false);
    }

    /**
     * Lets the timers and the events run for a while: these tests run on the event thread
     */
    private void runEvents(int milliseconds)
    {
        SecondaryLoop loop = Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
        Timer end = new Timer(milliseconds, e -> loop.exit());
        end.setRepeats(false);
        end.start();
        loop.enter();
    }

    private void waitUntil(BooleanSupplier condition)
    {
        for (int i = 0; i < 100 && !condition.getAsBoolean(); i++)
        {
            runEvents(50);
        }
        assertTrue(condition.getAsBoolean(), "never happened");
    }

    /**
     * @return an editor of the plan with the editing of its points and the undo, the selection tool chosen, a wall selected
     */
    private EditorPart createPlanEditor(GraphFile graphFile, WallNode selected)
    {
        EditorPart editorPart = new EditorPart(graphFile.getGraph());
        editorPart.setSize(900, 700);
        editorPart.getSelectionHandler().setSelectedTool(GraphTool.SELECTION_TOOL);
        IGraphToolsBar toolsBar = getSelectionToolsBar();
        editorPart.getBehaviorManager().addBehavior(new EditPlanPointsBehavior(editorPart, toolsBar));
        editorPart.getBehaviorManager().addBehavior(new MoveRoomDimensionBehavior(editorPart, toolsBar));
        editorPart.getBehaviorManager().addBehavior(new MoveWallsBehavior(editorPart, toolsBar));
        editorPart.getBehaviorManager().addBehavior(new MoveOpeningBehavior(editorPart, toolsBar));
        // As in a workspace, for the walls linked to nothing
        editorPart.getBehaviorManager().addBehavior(new DragSelectedBehavior(editorPart, toolsBar));
        editorPart.getBehaviorManager().addBehavior(new UndoRedoCompoundBehavior(editorPart, graphFile));
        if (selected != null)
        {
            editorPart.getSelectionHandler().setSelectedElement(selected);
        }
        return editorPart;
    }

    private IGraphToolsBar getSelectionToolsBar()
    {
        return (IGraphToolsBar) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] { IGraphToolsBar.class },
                (proxy, method, args) -> "getSelectedTool".equals(method.getName()) ? GraphTool.SELECTION_TOOL : null);
    }

    @Test
    void shouldLayMoveAndRemoveElementsOnTheSection() throws Exception
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        UndoRedoCompoundBehavior undoRedo = editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);
        EditSectionBehavior editSection = editorPart.getBehaviorManager().getBehaviors(EditSectionBehavior.class).get(0);
        AddNodeBehavior addNode = editorPart.getBehaviorManager().getBehaviors(AddNodeBehavior.class).get(0);
        layRoof(graph, RoofKind.TWO_SLOPES, 500, 400);
        PlanLevel ground = graph.getLevels().get(0);
        PlanSection section = graph.getFacades().get(FacadeSide.FRONT.ordinal());
        graph.activate(section);
        SectionNode drawing = section.getDrawing();

        // A window goes into the facade seen there, lined up with the doors
        assertFalse(section.canAddNode(new OpeningNode(OpeningKind.WINDOW, 120, 115, 2), drawing.toGraphPoint(-300, 120)));
        assertNotNull(section.getDropShape(new OpeningNode(OpeningKind.WINDOW, 120, 115, 2), drawing.toGraphPoint(300, 140)));
        assertTrue(addNode.addNodeAtPoint(new OpeningNode(OpeningKind.WINDOW, 120, 115, 2), drawing.toGraphPoint(300, 140)));
        assertEquals(1, getAll(ground, OpeningNode.class).size());
        OpeningNode window = getAll(ground, OpeningNode.class).get(0);
        flushEvents();
        assertSame(window, editSection.getSelected());
        assertSame(section, graph.getActiveSheet());
        undoRedo.undo();
        assertEquals(0, getAll(ground, OpeningNode.class).size());
        undoRedo.redo();
        assertSame(window, getAll(ground, OpeningNode.class).get(0));
        writeEditedSection(editorPart, "section-window");

        // Dragged along its wall and up
        int sill = window.getSill();
        double place = window.getOffsetAlong();
        dragOnGraph(editorPart, drawing.toGraphPoint(300, 140), drawing.toGraphPoint(450, 100));
        assertEquals(150, Math.abs(window.getOffsetAlong() - place), 8);
        assertEquals(sill - 40, window.getSill(), 1);
        undoRedo.undo();
        assertEquals(sill, window.getSill());
        assertEquals(place, window.getOffsetAlong(), 1e-6);
        assertSame(section, graph.getActiveSheet());

        // A dormer on the slope, moved up the slope
        double slopeAltitude = ground.getStructureHeight() + 60;
        assertTrue(addNode.addNodeAtPoint(new RoofElementNode(DormerKind.GABLED), drawing.toGraphPoint(700, slopeAltitude)));
        flushEvents();
        RoofElementNode dormer = (RoofElementNode) editSection.getSelected();
        writeEditedSection(editorPart, "section-dormer");
        Point2D anchor = (Point2D) dormer.getLocation().clone();
        dragOnGraph(editorPart, drawing.toGraphPoint(700, slopeAltitude + 40), drawing.toGraphPoint(600, slopeAltitude + 60));
        assertTrue(anchor.distance(dormer.getLocation()) > 90, anchor + " " + dormer.getLocation());
        assertTrue(graph.getRoofs().getAllNodes().contains(dormer));
        editorPart.removeSelected();
        assertFalse(graph.getRoofs().getAllNodes().contains(dormer));
        assertNull(editSection.getSelected());
        undoRedo.undo();
        assertTrue(graph.getRoofs().getAllNodes().contains(dormer));

        // A partition across the house, cut by the section, then moved; the room beside it. No window facing the reader there.
        section = graph.getSection();
        section.setLengthwise(true);
        graph.activate(section);
        drawing = section.getDrawing();
        assertFalse(section.canAddNode(new OpeningNode(OpeningKind.WINDOW, 120, 115, 2), drawing.toGraphPoint(300, 140)));
        int walls = getAll(ground, WallNode.class).size();
        assertTrue(addNode.addNodeAtPoint(new WallNode(WallKind.PARTITION), drawing.toGraphPoint(560, 100)));
        assertEquals(walls + 1, getAll(ground, WallNode.class).size());
        flushEvents();
        WallNode partition = (WallNode) editSection.getSelected();
        writeEditedSection(editorPart, "section-partition");
        double x = partition.getStartOnGraph().getX();
        dragOnGraph(editorPart, drawing.toGraphPoint(560, 20), drawing.toGraphPoint(620, 20));
        assertEquals(60, Math.abs(partition.getStartOnGraph().getX() - x), 8);
        assertTrue(addNode.addNodeAtPoint(new RoomNode(), drawing.toGraphPoint(800, 30)));
        assertEquals(1, ground.getAllNodes().stream().filter(RoomNode.class::isInstance).count());
    }

    @Test
    void shouldChangeThePitchOfASlopeOnTheSection() throws Exception
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        UndoRedoCompoundBehavior undoRedo = editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);
        EditSectionBehavior editSection = editorPart.getBehaviorManager().getBehaviors(EditSectionBehavior.class).get(0);
        RoofNode roof = layRoof(graph, RoofKind.TWO_SLOPES, 500, 400);
        graph.activate(graph.getSection());
        SectionNode drawing = graph.getSection().getDrawing();
        double walls = graph.getLevels().get(0).getStructureHeight();
        List<Integer> before = getPitches(roof);
        // On the slope, at a quarter of the house
        Point2D onSlope = drawing.toGraphPoint(300, walls + 2 * before.get(0));
        dragOnGraph(editorPart, onSlope, onSlope);
        assertSame(roof, editSection.getSelected());
        writeEditedSection(editorPart, "section-roof");
        double top = drawing.toGraphPoint(0, walls + 26).getY() - 2 * before.get(0);
        Point2D pill = new Point2D.Double(onSlope.getX(), top - 40 / editorPart.getZoomFactor());
        dragOnGraph(editorPart, pill, new Point2D.Double(pill.getX(), pill.getY() - 40));
        List<Integer> after = getPitches(roof);
        writeEditedSection(editorPart, "section-pitch");
        assertEquals(1, java.util.stream.IntStream.range(0, 4).filter(i -> !before.get(i).equals(after.get(i))).count(), before + " " + after);
        assertEquals(before.stream().mapToInt(i -> i).sum() + 20, after.stream().mapToInt(i -> i).sum(), 2);
        undoRedo.undo();
        assertEquals(before, getPitches(roof));
        assertSame(graph.getSection(), graph.getActiveSheet());
        // Its properties by a double click; the plan keeps no selection of it
        DialogFactory dialogFactory = BeanFactory.getFactory().getBean(DialogFactory.class);
        List<String> titles = new ArrayList<String>();
        dialogFactory.setFactoryMode(DialogFactoryMode.DELEGATED);
        dialogFactory.setListener((optionPane, title, isModal) -> titles.add(title));
        try
        {
            dragOnGraph(editorPart, onSlope, onSlope);
            Point2D p = editorPart.toComponentPoint(onSlope);
            editorPart.getBehaviorManager().fireOnMouseClicked(new MouseEvent(editorPart, MouseEvent.MOUSE_CLICKED, 0, 0, (int) p.getX(),
                    (int) p.getY(), 2, false, MouseEvent.BUTTON1));
            flushEvents();
            flushEvents();
        }
        finally
        {
            dialogFactory.setListener(null);
            dialogFactory.setFactoryMode(DialogFactoryMode.INTERNAL);
        }
        assertEquals(1, titles.size());
        assertTrue(editorPart.getSelectionHandler().getSelectedElements().isEmpty());
        assertSame(roof, editSection.getSelected());
        // The roof itself goes up
        int start = roof.getStart();
        dragOnGraph(editorPart, onSlope, new Point2D.Double(onSlope.getX(), onSlope.getY() - 60));
        assertEquals(start + 60, roof.getStart(), 1);
    }

    @Test
    void shouldReachTheWindowOfADormerAndTheFacadeOnTheSection() throws Exception
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        UndoRedoCompoundBehavior undoRedo = editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);
        EditSectionBehavior editSection = editorPart.getBehaviorManager().getBehaviors(EditSectionBehavior.class).get(0);
        AddNodeBehavior addNode = editorPart.getBehaviorManager().getBehaviors(AddNodeBehavior.class).get(0);
        layRoof(graph, RoofKind.TWO_SLOPES, 500, 400);
        PlanSection section = graph.getFacades().get(FacadeSide.FRONT.ordinal());
        graph.activate(section);
        SectionNode drawing = section.getDrawing();
        double slope = graph.getLevels().get(0).getStructureHeight() + 60;
        // A wall laid on the slope is the front of a dormer
        assertTrue(addNode.addNodeAtPoint(new WallNode(WallKind.EXTERIOR), drawing.toGraphPoint(500, slope)));
        flushEvents();
        RoofElementNode dormer = (RoofElementNode) editSection.getSelected();
        assertEquals(RoofElementKind.DORMER, dormer.getKind());
        // Its window by a second click
        Point2D onDormer = drawing.toGraphPoint(500, slope + 50);
        dragOnGraph(editorPart, drawing.toGraphPoint(500, 30), drawing.toGraphPoint(500, 30));
        assertFalse(editSection.getSelected() == dormer);
        dragOnGraph(editorPart, onDormer, onDormer);
        assertSame(dormer, editSection.getSelected());
        INode window = dormer.getChildren().stream().filter(OpeningNode.class::isInstance).findFirst().orElse(null);
        Point2D onWindow = null;
        for (int t = 420; t < 580 && onWindow == null; t += 5)
        {
            Point2D p = drawing.toGraphPoint(t, slope + 50);
            dragOnGraph(editorPart, p, p);
            onWindow = editSection.getSelected() instanceof OpeningNode ? p : null;
        }
        assertNotNull(onWindow);
        assertTrue(editSection.getSelected().getParent() == dormer || editSection.getSelected() == window);
        // A roof window on the same slope
        assertTrue(addNode.addNodeAtPoint(new RoofElementNode(RoofElementKind.SKYLIGHT), drawing.toGraphPoint(850, slope)));
        flushEvents();
        writeEditedSection(editorPart, "section-skylight");
        // On the section, the outside wall on the left goes with the mouse, the one on the right doesn't move, on the plan nor on the
        // screen
        PlanSection facade = section;
        section = graph.getSection();
        section.setLengthwise(true);
        graph.activate(section);
        drawing = section.getDrawing();
        double left = drawing.toGraphPoint(100, 0).getX();
        dragOnGraph(editorPart, new Point2D.Double(left + 10, drawing.toGraphPoint(0, 60).getY()),
                new Point2D.Double(left - 90, drawing.toGraphPoint(0, 60).getY()));
        assertTrue(editSection.getSelected() instanceof WallNode, "" + editSection.getSelected());
        Rectangle2D footprint = getAll(graph.getLevels().get(0), WallNode.class).stream().map(aWall -> new Rectangle2D.Double(
                Math.min(aWall.getStartOnGraph().getX(), aWall.getEndOnGraph().getX()), 0,
                Math.abs(aWall.getStartOnGraph().getX() - aWall.getEndOnGraph().getX()) + 0.001, 1)).map(Rectangle2D.class::cast)
                .reduce((a, b) -> a.createUnion(b)).get();
        assertEquals(1100, footprint.getWidth(), 1);
        writeEditedSection(editorPart, "section-longer");
        undoRedo.undo();
        assertEquals(4, getAll(graph.getLevels().get(0), WallNode.class).size());
        // One step of a drag
        section = facade;
        graph.activate(section);
        long start = System.nanoTime();
        for (int i = 0; i < 20; i++)
        {
            dragOnGraph(editorPart, onDormer, new Point2D.Double(onDormer.getX() + 20 + i, onDormer.getY()));
            draw(section);
            undoRedo.undo();
        }
        System.out.println("Section, a drag and its undo: " + (System.nanoTime() - start) / 20000000 + " ms");
    }

    private List<Integer> getPitches(RoofNode roof)
    {
        return roof.getSides().stream().map(aSide -> aSide.isSloping() ? aSide.pitch() : 0).toList();
    }

    private <T extends INode> List<T> getAll(PlanSheet sheet, Class<T> type)
    {
        return sheet.getAllNodes().stream().filter(type::isInstance).map(type::cast).toList();
    }

    private void doubleClickOnGraph(EditorPart editorPart, Point2D point)
    {
        dragOnGraph(editorPart, point, point);
        Point2D p = editorPart.toComponentPoint(point);
        editorPart.getBehaviorManager().fireOnMouseClicked(new MouseEvent(editorPart, MouseEvent.MOUSE_CLICKED, 0, 0, (int) p.getX(),
                (int) p.getY(), 2, false, MouseEvent.BUTTON1));
        flushEvents();
        flushEvents();
    }

    @Test
    void shouldSetEveryElementSeenOnTheSectionAndTheFacades() throws Exception
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        EditSectionBehavior editSection = editorPart.getBehaviorManager().getBehaviors(EditSectionBehavior.class).get(0);
        layRoof(graph, RoofKind.TWO_SLOPES, 500, 400);
        PlanSite site = graph.addSite();
        FenceNode prototype = new FenceNode();
        prototype.enableToolIcon();
        FenceNode fence = (FenceNode) prototype.clone();
        Rectangle2D plot = site.getPlot().getBounds();
        assertTrue(site.addNode(fence, new Point2D.Double(plot.getMinX() + 10, plot.getCenterY())));
        PlanLevel ground = graph.getLevels().get(0);
        DialogFactory dialogFactory = BeanFactory.getFactory().getBean(DialogFactory.class);
        List<String> titles = new ArrayList<String>();
        dialogFactory.setFactoryMode(DialogFactoryMode.DELEGATED);
        dialogFactory.setListener((optionPane, title, isModal) -> titles.add(title));
        try
        {
            PlanSection front = graph.getFacades().get(FacadeSide.FRONT.ordinal());
            graph.activate(front);
            SectionNode facade = front.getDrawing();
            double limit = plot.getMinX() - front.getLine().start().getX();
            double fenceAlong = fence.getBounds().getCenterX() - front.getLine().start().getX();
            double earth = -70 - 20;
            // Deleted from the facade, and put back
            dragOnGraph(editorPart, facade.toGraphPoint(fenceAlong, 30), facade.toGraphPoint(fenceAlong, 30));
            editorPart.removeSelected();
            assertFalse(site.getAllNodes().contains(fence));
            editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0).undo();
            assertTrue(site.getAllNodes().contains(fence));
            assertSame(front, graph.getActiveSheet());
            doubleClickOnGraph(editorPart, facade.toGraphPoint(fenceAlong, -70 + 100));
            assertSame(fence, editSection.getSelected());
            assertEquals(1, titles.size());
            doubleClickOnGraph(editorPart, facade.toGraphPoint(limit, -70 + 250));
            assertSame(site.getPlot(), editSection.getSelected());
            assertEquals(2, titles.size());
            editorPart.removeSelected();
            assertNotNull(site.getPlot(), "never removed there");
            doubleClickOnGraph(editorPart, facade.toGraphPoint(300, earth));
            assertSame(graph.getSection().getDrawing(), editSection.getSelected(), "the altitudes of the ground");
            assertEquals(3, titles.size());
            // What stands on the plot isn't dragged there
            Object place = fence.getLocation();
            dragOnGraph(editorPart, facade.toGraphPoint(fenceAlong, 30), facade.toGraphPoint(fenceAlong + 80, 30));
            assertEquals(place, fence.getLocation());

            graph.activate(graph.getSection());
            SectionNode drawing = graph.getSection().getDrawing();
            doubleClickOnGraph(editorPart, drawing.toGraphPoint(400, -8));
            assertEquals("LevelPart", editSection.getSelected().getClass().getSimpleName(), "its floor");
            assertEquals(4, titles.size());
            assertEquals(ground.getName(), titles.get(3));
            editorPart.removeSelected();
            assertEquals(1, graph.getLevels().size());
        }
        finally
        {
            dialogFactory.setListener(null);
            dialogFactory.setFactoryMode(DialogFactoryMode.INTERNAL);
        }
    }

    @Test
    void shouldBreakTheSideOfThePlotWithTheMouse() throws Exception
    {
        Workspace workspace = createWorkspace();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) workspace.getGraphFile().getGraph();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        UndoRedoCompoundBehavior undoRedo = editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);
        PlanSite site = graph.addSite();
        graph.activate(site);
        Rectangle2D plot = site.getPlot().getBounds();
        editorPart.getSelectionHandler().setSelectedElement(site.getPlot());
        Point2D middle = new Point2D.Double(plot.getCenterX(), plot.getMinY());
        dragOnGraph(editorPart, middle, new Point2D.Double(middle.getX(), middle.getY() - 300));
        assertEquals(plot.getMinY() - 300, site.getPlot().getBounds().getMinY(), 6);
        // Its other side by the line itself, away from the "+"
        Point2D onLine = new Point2D.Double(plot.getMaxX(), plot.getCenterY() + 400);
        dragOnGraph(editorPart, onLine, new Point2D.Double(onLine.getX() + 200, onLine.getY()));
        assertEquals(plot.getMaxX() + 200, site.getPlot().getBounds().getMaxX(), 6);
        undoRedo.undo();
        assertEquals(plot.getMaxX(), site.getPlot().getBounds().getMaxX(), 1);
        undoRedo.undo();
        assertEquals(plot, site.getPlot().getBounds());
        undoRedo.redo();
        assertEquals(plot.getMinY() - 300, site.getPlot().getBounds().getMinY(), 6);
    }

    /**
     * Lets what was asked for later on the event thread run
     */
    private void flushEvents()
    {
        SecondaryLoop loop = Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
        SwingUtilities.invokeLater(loop::exit);
        loop.enter();
    }

    /**
     * Writes the section with what is drawn upon it while it is edited
     */
    private void writeEditedSection(EditorPart editorPart, String name) throws Exception
    {
        String folder = System.getProperty("violet.bench.images");
        Rectangle2D bounds = editorPart.getGraph().getClipBounds();
        BufferedImage image = new BufferedImage((int) bounds.getWidth() + 80, (int) bounds.getHeight() + 80, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(java.awt.Color.WHITE);
        g2.fillRect(0, 0, image.getWidth(), image.getHeight());
        g2.translate(40 - bounds.getX(), 40 - bounds.getY());
        editorPart.getGraph().draw(g2);
        editorPart.getBehaviorManager().getBehaviors(EditSectionBehavior.class).get(0).onPaint(g2);
        g2.dispose();
        if (folder != null)
        {
            ImageIO.write(image, "png", new File(folder, name + ".png"));
        }
    }

    private MouseEvent mouse(EditorPart editorPart, int id, Point2D p)
    {
        return new MouseEvent(editorPart, id, 0, MouseEvent.BUTTON1_DOWN_MASK, (int) Math.round(p.getX()), (int) Math.round(p.getY()),
                (int) Math.round(p.getX()), (int) Math.round(p.getY()), 1, false, MouseEvent.BUTTON1);
    }

    private void assertNear(Point2D expected, Point2D actual)
    {
        assertEquals(expected.getX(), actual.getX(), 1e-6, "x of " + actual);
        assertEquals(expected.getY(), actual.getY(), 1e-6, "y of " + actual);
    }

    /**
     * @return a house of 10 m x 8 m, drawn clockwise by the outside faces of its walls
     */
    private FloorPlanDiagramGraph createHouse()
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        drawHouse(graph);
        return graph;
    }

    private void drawHouse(FloorPlanDiagramGraph graph)
    {
        addWall(graph, WallKind.EXTERIOR, 0, 0, 1000, 0);
        addWall(graph, WallKind.EXTERIOR, 1000, 0, 1000, 800);
        addWall(graph, WallKind.EXTERIOR, 1000, 800, 0, 800);
        addWall(graph, WallKind.EXTERIOR, 0, 800, 0, 0);
    }

    /**
     * @return a house of two levels, 12 m x 8 m, with a bay 4 m wide coming 1 m out of the middle of its front
     */
    private FloorPlanDiagramGraph createHouseWithBay()
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        double[][] corners = { { 0, 0 }, { 1200, 0 }, { 1200, 800 }, { 800, 800 }, { 800, 900 }, { 400, 900 }, { 400, 800 }, { 0, 800 } };
        for (int i = 0; i < corners.length; i++)
        {
            double[] next = corners[(i + 1) % corners.length];
            addWall(graph, WallKind.EXTERIOR, corners[i][0], corners[i][1], next[0], next[1]);
        }
        graph.addLevel(true);
        return graph;
    }

    @Test
    void shouldGiveABayItsGableAndItsRoofGoingIntoTheMainOne() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouseWithBay();
        RoofNode main = layRoof(graph, RoofKind.TWO_SLOPES, 200, 400);
        main.setPitch(100);
        main.setOverhang(40);
        RoofNode bay = layRoof(graph, RoofKind.TWO_SLOPES, 600, 850);
        assertEquals(new Rectangle2D.Double(400, 400, 400, 500), bay.getBounds(), "from its front to the ridge of the house");
        assertEquals("[RoofSide[isSloping=false, pitch=100, overhang=0, start=null], RoofSide[isSloping=true, pitch=100, overhang=40, start=null], "
                + "RoofSide[isSloping=false, pitch=100, overhang=40, start=null], RoofSide[isSloping=true, pitch=100, overhang=40, start=null]]",
                bay.getSides().toString());
        writeRoofs(graph, "bay");
        writeAll(graph, "bay");
    }

    @Test
    void shouldTurnTheGableOfABayToItsFrontHoweverWideItIs()
    {
        FloorPlanDiagramGraph graph = new FloorPlanDiagramGraph();
        double[][] corners = { { 0, 0 }, { 1200, 0 }, { 1200, 700 }, { 900, 700 }, { 900, 750 }, { 300, 750 }, { 300, 700 }, { 0, 700 } };
        for (int i = 0; i < corners.length; i++)
        {
            double[] next = corners[(i + 1) % corners.length];
            addWall(graph, WallKind.EXTERIOR, corners[i][0], corners[i][1], next[0], next[1]);
        }
        layRoof(graph, RoofKind.TWO_SLOPES, 200, 300).setPitch(60);
        RoofNode bay = layRoof(graph, RoofKind.TWO_SLOPES, 600, 720);
        assertEquals(new Rectangle2D.Double(300, 350, 600, 400), bay.getBounds());
        assertEquals(List.of(false, true, false, true), bay.getSides().stream().map(aSide -> aSide.isSloping()).toList());
        assertEquals(60, bay.getPitch());
    }

    @Test
    void shouldMakeAGableOnTheFacadeOfAHouseThatHasItsRoof() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        addWindow(graph, 700, 800);
        RoofNode main = layRoof(graph, RoofKind.TWO_SLOPES, 500, 400);
        main.setPitch(90);
        main.setOverhang(30);
        RoofNode gable = layRoof(graph, RoofKind.TWO_SLOPES, 520, 700);
        assertEquals(new Rectangle2D.Double(335, 400, 330, 400), gable.getBounds(), "in the middle of the facade");
        assertEquals(90, gable.getPitch());
        writeRoofs(graph, "gable");
        writeAll(graph, "gable");
        assertEquals(new Rectangle2D.Double(535, 400, 330, 400), layRoof(graph, RoofKind.TWO_SLOPES, 690, 830).getBounds(),
                "above the window, dropped just before the facade");
        assertEquals(new Rectangle2D.Double(0, 0, 330, 400), layRoof(graph, RoofKind.TWO_SLOPES, 50, 100).getBounds(), "at the back");
    }

    /**
     * User's report, 2026-12-27: the slope of a gable laid above the entrance door cut a corner of it
     */
    @Test
    void shouldKeepTheShapeOfTheDoorBelowAGableOfTheFacade() throws Exception
    {
        for (boolean isAttic : new boolean[] { false, true })
        {
            FloorPlanDiagramGraph graph = createHouse();
            OpeningNode door = new OpeningNode(OpeningKind.ENTRY_DOOR, 90, 215, 1);
            assertTrue(graph.addNode(door, new Point2D.Double(350, 800)));
            layRoof(graph, RoofKind.TWO_SLOPES, 500, 400).setPitch(100);
            if (isAttic)
            {
                graph.addAttic();
            }
            List<Double> before = getHead(door);
            assertEquals(215, before.get(0), 1);
            RoofNode gable = layRoof(graph, RoofKind.TWO_SLOPES, 520, 700);
            assertEquals(new Rectangle2D.Double(335, 400, 330, 400), gable.getBounds());
            for (int x = 280; x <= 720; x += 20)
            {
                door.moveTo(new Point2D.Double(x, 800));
                assertEquals(before, getHead(door), "door at " + x);
            }
            door.moveTo(new Point2D.Double(350, 800));
            writeRoofs(graph, "gable-door" + isAttic);
        }
    }

    @Test
    void shouldGiveTheDimensionsOfWhatIsLaidOnTheRoofs() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        RoofNode main = layRoof(graph, RoofKind.TWO_SLOPES, 500, 400);
        main.setPitch(100);
        assertEquals(List.of(), getRoofLengths(graph), "its walls tell the size of the roof of the house");
        RoofNode gable = layRoof(graph, RoofKind.TWO_SLOPES, 520, 700);
        assertEquals(List.of(330.0, 165.0, 335.0, 335.0), getRoofLengths(graph), "width over height, up to each end of the facade");
        assertTrue(gable.isPropertyShown("dimensions"));
        assertFalse(main.isPropertyShown("dimensions"));
        RoofElementNode skylight = new RoofElementNode(RoofElementKind.SKYLIGHT);
        RoofElementNode chimney = new RoofElementNode(RoofElementKind.CHIMNEY);
        RoofElementNode dormer = new RoofElementNode(DormerKind.GABLED);
        assertTrue(graph.addNode(skylight, new Point2D.Double(200, 200)));
        assertTrue(graph.addNode(chimney, new Point2D.Double(700, 200)));
        assertTrue(graph.addNode(dormer, new Point2D.Double(850, 700)));
        graph.getRoofs().settle();
        List<Double> lengths = getRoofLengths(graph);
        assertTrue(lengths.containsAll(List.of(78.0, 70.0, 50.0, 140.0, 130.0)), "their sizes: " + lengths);
        assertTrue(lengths.contains(115.0), "from the dormer to the gable: " + lengths);
        writeRoofs(graph, "roof-dimensions");
        FloorPlanDiagramGraph read = saveAndRead(graph);
        assertEquals(lengths, getRoofLengths(read));
        skylight.setDimensions(false);
        assertFalse(getRoofLengths(graph).contains(78.0));
        assertEquals(1, getAll(saveAndRead(graph).getRoofs(), RoofElementNode.class).stream().filter(anElement -> !anElement.getDimensions()).count());
        // A second gable: the distance between both, told once
        gable.setOutlineOnGraph(List.of(new Point2D.Double(100, 400), new Point2D.Double(400, 400), new Point2D.Double(400, 800), new Point2D.Double(100, 800)));
        main.setOverhang(40);
        graph.removeNode(dormer);
        RoofNode second = layRoof(graph, RoofKind.TWO_SLOPES, 760, 750);
        double between = second.getBounds().getMinX() - 400;
        assertEquals(1, getRoofLengths(graph).stream().filter(aLength -> Math.abs(aLength - between) < 0.5).count(), between + " in " + getRoofLengths(graph));
        writeRoofs(graph, "roof-dimensions-two");
    }

    /**
     * User's request, 2026-12-27: a gable of the facade with three slopes, as the dormers
     */
    @Test
    void shouldGiveThreeSlopesToAGableOfTheFacade() throws Exception
    {
        for (int overhang : new int[] { 0, 30 })
        {
            FloorPlanDiagramGraph graph = createHouse();
            RoofNode main = layRoof(graph, RoofKind.TWO_SLOPES, 500, 400);
            main.setPitch(100);
            main.setOverhang(overhang);
            PlanLevel attic = graph.addAttic();
            RoofNode gable = layRoof(graph, RoofKind.TWO_SLOPES, 520, 700);
            int start = gable.getStart();
            List<RoofSide> before = gable.getSides();
            gable.setKind(RoofKind.THREE_SLOPES);
            assertEquals(RoofKind.THREE_SLOPES, gable.getKind());
            assertEquals(start + 100, gable.getStart(), "its wall goes up straight");
            assertTrue(gable.getSides().get(2).isSloping());
            assertFalse(gable.getSides().get(0).isSloping(), "its end in the other roof");
            assertTrue(gable.getSides().stream().allMatch(aSide -> aSide.pitch() == 100));
            assertTrue(getRoofLengths(graph).contains(265.0), "from the eaves of the house: " + getRoofLengths(graph));
            OpeningNode doorway = new OpeningNode(OpeningKind.DOORWAY, 120, 205, 1);
            assertTrue(attic.addNode(doorway, new Point2D.Double(500, 800)));
            writeRoofs(graph, "gable-three-" + overhang);
            writeAll(graph, "gable-three-" + overhang);
            RoofNode read = getAll(saveAndRead(graph).getRoofs(), RoofNode.class).stream().filter(aRoof -> aRoof.getBounds().getWidth() < 500)
                    .findFirst().orElseThrow();
            assertEquals(RoofKind.THREE_SLOPES, read.getKind());
            read.setKind(RoofKind.TWO_SLOPES);
            assertEquals(before, read.getSides(), "two slopes again after reading the file");
            assertEquals(start, read.getStart());
            gable.setKind(RoofKind.TWO_SLOPES);
            assertEquals(before, gable.getSides());
            assertEquals(start, gable.getStart());
        }
        // The roof of the house itself
        FloorPlanDiagramGraph graph = createHouse();
        RoofNode main = layRoof(graph, RoofKind.TWO_SLOPES, 500, 400);
        main.setKind(RoofKind.THREE_SLOPES);
        assertEquals(RoofKind.THREE_SLOPES, main.getKind());
        assertEquals(3, main.getSides().stream().filter(RoofSide::isSloping).count());
        writeRoofs(graph, "three-slopes");
    }

    @Test
    void shouldOpenAWallWithNothingToCloseIt() throws Exception
    {
        FloorPlanDiagramGraph graph = createHouse();
        addWall(graph, WallKind.PARTITION, 600, 32, 600, 768);
        addWall(graph, WallKind.INTERIOR, 32, 400, 600, 400);
        for (double[] aPlace : new double[][] { { 300, 800 }, { 600, 200 }, { 300, 400 } })
        {
            OpeningNode doorway = new OpeningNode(OpeningKind.DOORWAY, 90, 215, 1);
            assertTrue(graph.addNode(doorway, new Point2D.Double(aPlace[0], aPlace[1])));
            assertFalse(doorway.isPropertyShown("hand"));
            assertFalse(doorway.isPropertyShown("shutters"));
            assertFalse(doorway.isPropertyShown("sill"));
            assertTrue(doorway.isPropertyShown("arch"));
            assertTrue(doorway.getBounds().getWidth() < 160 && doorway.getBounds().getHeight() < 160, "no leaf");
        }
        OpeningNode arched = new OpeningNode(OpeningKind.DOORWAY, 140, 225, 1);
        arched.setArch(ArchKind.ROUND);
        assertTrue(graph.addNode(arched, new Point2D.Double(800, 800)));
        assertEquals(4, getAll(saveAndRead(graph).getLevels().get(0), WallNode.class).stream().flatMap(aWall -> aWall.getChildren().stream())
                .filter(aChild -> ((OpeningNode) aChild).getKind() == OpeningKind.DOORWAY).count());
        writePlan(graph.getLevels().get(0), "doorway");
        writeAll(graph, "doorway");
    }

    private List<Double> getRoofLengths(FloorPlanDiagramGraph graph) throws Exception
    {
        java.lang.reflect.Method getDimensions = PlanRoofs.class.getDeclaredMethod("getDimensions");
        getDimensions.setAccessible(true);
        Object dimensions = getDimensions.invoke(graph.getRoofs());
        java.lang.reflect.Method getLengths = dimensions.getClass().getDeclaredMethod("getLengths");
        getLengths.setAccessible(true);
        List<Double> lengths = new ArrayList<Double>();
        ((List<?>) getLengths.invoke(dimensions)).forEach(aLength -> lengths.add((double) Math.round((Double) aLength)));
        return lengths;
    }

    /**
     * @return the height of the head of an opening at its first side, in its middle and at its other side
     */
    private List<Double> getHead(OpeningNode opening) throws Exception
    {
        Class<?> type = Class.forName(OpeningNode.class.getPackageName() + ".OpeningFace");
        java.lang.reflect.Constructor<?> constructor = type.getDeclaredConstructor(OpeningNode.class);
        constructor.setAccessible(true);
        Object face = constructor.newInstance(opening);
        java.lang.reflect.Method getTopAt = type.getDeclaredMethod("getTopAt", double.class);
        getTopAt.setAccessible(true);
        List<Double> tops = new ArrayList<Double>();
        for (double aShare : new double[] { 0.01, 0.5, 0.99 })
        {
            tops.add((double) Math.round((Double) getTopAt.invoke(face, opening.getWidth() * aShare)));
        }
        return tops;
    }

    private void selectTool(Workspace workspace, java.util.function.Predicate<Object> isWanted)
    {
        workspace.getSideBar().getGraphToolsBar().setSelectedTool(workspace.getSideBar().getGraphToolsBar().getNodeTools().stream()
                .filter(aTool -> isWanted.test(aTool.getNodeOrEdge())).findFirst().orElseThrow());
    }

    @Test
    void shouldDrawTheRoomsUnderTheRoofFromTheSheetOfTheRoofs() throws Exception
    {
        Workspace workspace = createWorkspace();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) editorPart.getGraph();
        BuildingPanelBehavior panel = editorPart.getBehaviorManager().getBehaviors(BuildingPanelBehavior.class).get(0);
        PlanLevel ground = graph.getLevels().get(0);
        RoofNode roof = layRoof(graph, RoofKind.TWO_SLOPES, 500, 400);
        roof.setPitch(100);
        roof.setStart(300);
        graph.activate(graph.getRoofs());
        paint(workspace, panel, 1400, 900, "attic-before");
        selectTool(workspace, aNode -> aNode instanceof WallNode && ((WallNode) aNode).getKind() == WallKind.PARTITION);
        PlanLevel attic = graph.getAttic();
        assertSame(attic, graph.getActiveSheet());
        assertEquals(List.of(ground, attic), graph.getLevels());
        assertSame(ground, roof.findLevel(), "the roof stays where it is");
        UndoRedoCompoundBehavior undo = editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);
        undo.undo();
        assertEquals(List.of(ground), graph.getLevels());
        assertSame(graph.getRoofs(), graph.getActiveSheet());
        undo.redo();
        assertSame(attic, graph.getActiveSheet());
        dragOnGraph(editorPart, new Point2D.Double(600, 36), new Point2D.Double(600, 36));
        dragOnGraph(editorPart, new Point2D.Double(600, 775), new Point2D.Double(600, 775));
        workspace.getSideBar().getGraphToolsBar().setSelectedTool(GraphTool.SELECTION_TOOL);
        assertEquals(5, getAll(attic, WallNode.class).size());
        RoomNode bedroom = new RoomNode();
        bedroom.getName().setText("Chambre");
        assertTrue(graph.addNode(bedroom, new Point2D.Double(250, 350)));
        RoomNode office = new RoomNode();
        office.getName().setText("Bureau");
        assertTrue(graph.addNode(office, new Point2D.Double(750, 350)));
        // All the floor, and what is 1.80 m high: 370 cm less on each side
        double depth = bedroom.getTotalSurface() / bedroom.getEnclosure().getBounds2D().getWidth();
        assertEquals(bedroom.getEnclosure().getBounds2D().getHeight(), depth, 0.01);
        double high = bedroom.getSurface() / bedroom.getEnclosure().getBounds2D().getWidth();
        assertTrue(high > 400 && high < 600, "between the lines of the 1.80 m: " + high);
        // A cupboard, its back against the gable
        double before = bedroom.getSurface();
        double total = bedroom.getTotalSurface();
        ClosetNode closet = lay(graph, new ClosetNode(), 60, 580);
        assertEquals(before - 120 * 60, bedroom.getSurface(), 1);
        assertEquals(total, bedroom.getTotalSurface(), 1);
        assertEquals(closet.getBounds().getX(), bedroom.getEnclosure().getBounds2D().getX(), 0.01);
        // The height under the ceiling
        office.setCeilingHeight(170);
        assertEquals(0, office.getSurface());
        assertTrue(office.getTotalSurface() > 0);
        office.setCeilingHeight(220);
        assertTrue(graph.addNode(new OpeningNode(OpeningKind.WINDOW, 120, 115, 2), new Point2D.Double(0, 400)));
        assertTrue(graph.addNode(new SurfaceTableNode(), new Point2D.Double(1150, 100)));
        workspace.getSideBar().getGraphToolsBar().setSelectedTool(GraphTool.SELECTION_TOOL);
        editorPart.getSelectionHandler().clearSelection();
        paint(workspace, panel, 1400, 900, "attic-plan");
        writePlan(attic, "attic-printed");
        graph.activate(graph.getRoofs());
        paint(workspace, panel, 1400, 900, "attic-roofs");
        writeAll(graph, "attic");
        graph.getSection().setLengthwise(true);
        writeAll(graph, "attic-long");
        graph.getSection().setLengthwise(false);
        graph.activate(attic);
        WallNode across = addWall(graph, WallKind.PARTITION, 36, 200, 600, 200);
        writeAll(graph, "attic-slope");
        attic.removeNode(across);
        // Read again the same
        FloorPlanDiagramGraph read = saveAndRead(graph);
        assertTrue(read.getAttic() != null);
        assertEquals(bedroom.getSurface(), getAll(read.getAttic(), RoomNode.class).stream()
                .filter(aRoom -> aRoom.getPlainName().equals("Chambre")).findFirst().orElseThrow().getSurface(), 1);
        // A storey added goes below the attic, and raises the roof
        PlanLevel first = graph.addLevel(true);
        assertEquals(List.of(ground, first, attic), graph.getLevels());
        assertSame(first, roof.findLevel());
    }

    @Test
    void shouldBringTheRoomsUnderTheRoofAlongWithTheWallsBelow()
    {
        Workspace workspace = createWorkspace();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) editorPart.getGraph();
        RoofNode roof = layRoof(graph, RoofKind.TWO_SLOPES, 500, 400);
        roof.setPitch(100);
        PlanLevel attic = graph.addAttic();
        addWall(graph, WallKind.PARTITION, 600, 32, 600, 768);
        ClosetNode closet = lay(graph, new ClosetNode(), 300, 740);
        double closetY = closet.getBounds().getY();
        graph.activate(graph.getLevels().get(0));
        dragWall(editorPart, new Point2D.Double(250, 790), 0, 100);
        double front = findWall(graph, 1000, 0).getEndOnGraph().getY();
        assertTrue(front > 880);
        assertEquals(front, attic.getWallLayout().getSolidUnion().getBounds2D().getMaxY(), 0.01);
        assertEquals(new Rectangle2D.Double(0, 0, 1000, front), roof.getBounds());
        assertEquals(1, getAll(attic, WallNode.class).stream().filter(aWall -> aWall.getKind() == WallKind.PARTITION
                && Math.abs(aWall.getEndOnGraph().getY() - (front - 32)) < 1).count(), "the partition goes on to the facade");
        assertEquals(closetY + front - 800, closet.getBounds().getY(), 0.01);
        editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0).undo();
        assertEquals(800, attic.getWallLayout().getSolidUnion().getBounds2D().getMaxY(), 0.01);
        assertEquals(closetY, closet.getBounds().getY(), 0.01);
    }

    @Test
    void shouldAddAGableOnASideFromItsMenuAsOneUndoableEdit()
    {
        Workspace workspace = createWorkspace();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) editorPart.getGraph();
        RoofNode main = layRoof(graph, RoofKind.TWO_SLOPES, 500, 400);
        main.setStart(100);
        editorPart.getBehaviorManager().getBehaviors(EditRoofBehavior.class).get(0).addGable(main, 0, new Point2D.Double(300, 0));
        assertEquals(2, graph.getRoofs().getRoofNodes().size());
        RoofNode gable = graph.getRoofs().getRoofNodes().stream().filter(aRoof -> aRoof != main).findFirst().orElseThrow();
        assertEquals(new Rectangle2D.Double(135, 0, 330, 400), gable.getBounds());
        assertEquals(100, gable.getStart());
        assertEquals(List.of(gable), editorPart.getSelectionHandler().getSelectedElements());
        UndoRedoCompoundBehavior undo = editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);
        undo.undo();
        assertEquals(List.of(main), graph.getRoofs().getRoofNodes());
        undo.redo();
        assertTrue(graph.getRoofs().getRoofNodes().containsAll(List.of(main, gable)));
        assertEquals(new Rectangle2D.Double(135, 0, 330, 400), gable.getBounds());
    }

    @Test
    void shouldBringTheRoofsAlongWithTheWallsMoved()
    {
        Workspace workspace = createWorkspace();
        EditorPart editorPart = (EditorPart) workspace.getEditorPart();
        FloorPlanDiagramGraph graph = (FloorPlanDiagramGraph) editorPart.getGraph();
        RoofNode main = layRoof(graph, RoofKind.TWO_SLOPES, 500, 400);
        main.setPitch(90);
        RoofNode gable = layRoof(graph, RoofKind.TWO_SLOPES, 500, 700);
        RoofElementNode skylight = new RoofElementNode(RoofElementKind.SKYLIGHT);
        assertTrue(graph.addNode(skylight, new Point2D.Double(850, 600)));
        RoofElementNode chimney = new RoofElementNode(RoofElementKind.CHIMNEY);
        assertTrue(graph.addNode(chimney, new Point2D.Double(200, 500)));
        graph.getRoofs().settle();
        Point2D skylightCenter = new Point2D.Double(skylight.getBounds().getCenterX(), skylight.getBounds().getCenterY());
        Rectangle2D chimneyBounds = chimney.getBounds();
        graph.activate(graph.getLevels().get(0));

        dragWall(editorPart, new Point2D.Double(250, 790), 0, 100);
        double front = findWall(graph, 1000, 0).getEndOnGraph().getY();
        assertTrue(front > 880, "the wall moved: " + front);
        assertEquals(new Rectangle2D.Double(0, 0, 1000, front), main.getBounds());
        assertEquals(90, main.getPitch());
        assertEquals(new Rectangle2D.Double(335, front / 2, 330, front / 2), gable.getBounds(), "still to the ridge");
        assertEquals(skylightCenter.getY() + front - 800, skylight.getBounds().getCenterY(), 0.01);
        assertEquals(chimneyBounds, chimney.getBounds());
        assertSame(graph.getLevels().get(0), graph.getActiveSheet());

        UndoRedoCompoundBehavior undo = editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);
        undo.undo();
        assertEquals(new Rectangle2D.Double(0, 0, 1000, 800), main.getBounds());
        assertEquals(new Rectangle2D.Double(335, 400, 330, 400), gable.getBounds());
        assertEquals(skylightCenter.getY(), skylight.getBounds().getCenterY(), 0.01);
        undo.redo();
        assertEquals(new Rectangle2D.Double(0, 0, 1000, front), main.getBounds());
        undo.undo();

        // The whole house
        WallLinks links = new WallLinks(graph.getActiveSheet(), WallLinks.findWalls(graph.getActiveSheet()));
        for (WallNode aWall : WallLinks.findWalls(graph.getActiveSheet()))
        {
            Point2D start = aWall.getStartOnGraph();
            Point2D end = aWall.getEndOnGraph();
            links.moveEnds(aWall, new Point2D.Double(start.getX() + 50, start.getY() - 20), new Point2D.Double(end.getX() + 50, end.getY() - 20));
        }
        links.follow();
        assertEquals(new Rectangle2D.Double(50, -20, 1000, 800), main.getBounds());
        assertEquals(new Rectangle2D.Double(385, 380, 330, 400), gable.getBounds());
        assertEquals(chimneyBounds.getX() + 50, chimney.getBounds().getX(), 0.01);
    }

    @Test
    void shouldBringTheRoofOfABayAlongAndLeaveTheOthers()
    {
        FloorPlanDiagramGraph graph = createHouseWithBay();
        PlanLevel storey = graph.getLevels().get(1);
        RoofNode main = layRoof(graph, RoofKind.TWO_SLOPES, 200, 400);
        RoofNode bay = layRoof(graph, RoofKind.TWO_SLOPES, 600, 850);
        graph.activate(storey);
        moveWall(graph, 800, 900, 0, 60);
        assertEquals(new Rectangle2D.Double(0, 0, 1200, 800), main.getBounds());
        assertEquals(new Rectangle2D.Double(400, 400, 400, 560), bay.getBounds());
        moveWall(graph, 1200, 0, 100, 0);
        assertEquals(new Rectangle2D.Double(0, 0, 1300, 800), main.getBounds());
        assertEquals(new Rectangle2D.Double(400, 400, 400, 560), bay.getBounds());
        moveWall(graph, 0, 0, 0, -100);
        assertEquals(new Rectangle2D.Double(0, -100, 1300, 900), main.getBounds());
        assertEquals(new Rectangle2D.Double(400, 350, 400, 610), bay.getBounds());
        // A wall turned: the side of the roof turns with it
        WallNode wall = findWall(graph, 1300, 0 - 100);
        WallLinks links = new WallLinks(storey, List.of(wall));
        links.moveEnds(wall, wall.getStartOnGraph(), new Point2D.Double(1400, 800));
        links.follow();
        assertEquals(1400, main.getOutlineOnGraph().get(2).getX(), 0.01);
        assertEquals(1300, main.getOutlineOnGraph().get(1).getX(), 0.01);
        // The ground floor doesn't carry the roof
        graph.activate(graph.getLevels().get(0));
        List<Point2D> outline = main.getOutlineOnGraph();
        moveWall(graph, 1200, 0, 300, 0);
        assertEquals(outline, main.getOutlineOnGraph());
    }

    private void moveWall(FloorPlanDiagramGraph graph, double x, double y, double dx, double dy)
    {
        WallNode wall = findWall(graph, x, y);
        Point2D start = wall.getStartOnGraph();
        Point2D end = wall.getEndOnGraph();
        WallLinks links = new WallLinks(wall.getGraph(), List.of(wall));
        links.moveEnds(wall, new Point2D.Double(start.getX() + dx, start.getY() + dy), new Point2D.Double(end.getX() + dx, end.getY() + dy));
        links.follow();
        links.settle();
    }

    private WallNode addWall(FloorPlanDiagramGraph graph, WallKind kind, double x1, double y1, double x2, double y2)
    {
        WallNode wall = new WallNode(kind);
        wall.setEndsOnGraph(new Point2D.Double(x1, y1), new Point2D.Double(x2, y2));
        assertTrue(graph.addNode(wall, wall.getLocation()));
        return wall;
    }

    private void draw(IGraph graph)
    {
        BufferedImage image = new BufferedImage(400, 400, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        g2.scale(0.1, 0.1);
        g2.translate(300, 300);
        graph.draw(g2);
        g2.dispose();
    }
}
