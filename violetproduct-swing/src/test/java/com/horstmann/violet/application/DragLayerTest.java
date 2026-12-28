/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.List;

import javax.swing.JComponent;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.horstmann.violet.framework.file.GraphFile;
import com.horstmann.violet.product.diagram.abstracts.GeometryCache;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.activity.ActivityDiagramGraph;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.classes.ClassDiagramGraph;
import com.horstmann.violet.product.diagram.classes.nodes.ClassNode;
import com.horstmann.violet.product.diagram.classes.nodes.PackageNode;
import com.horstmann.violet.product.diagram.common.NoteNode;
import com.horstmann.violet.workspace.Workspace;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;

/**
 * While nodes are dragged in a class diagram, the editor draws what doesn't move once in an image, then only the moving
 * elements: each step must look exactly as if everything were drawn again, in a real workspace.
 */
@ExtendWith(OnEventDispatchThread.class)
class DragLayerTest
{
    private Workspace workspace;
    private IEditorPart editorPart;
    private JComponent diagram;
    private JScrollPane scrollPane;

    @BeforeAll
    static void registerBeans()
    {
        NavigationToolTest.registerBeans();
    }

    @BeforeEach
    void createDiagram()
    {
        createDiagram(6, 4);
    }

    private void createDiagram(int columns, int rows)
    {
        createWorkspace(ClassDiagramGraph.class);
        RenderingOptimizationTest.fillClassDiagram(this.editorPart.getGraph(), columns, rows, true);
        layOut();
    }

    private void createWorkspace(Class<? extends IGraph> graphClass)
    {
        this.workspace = new Workspace(new GraphFile(graphClass));
        this.editorPart = this.workspace.getEditorPart();
        this.diagram = this.editorPart.getSwingComponent();
    }

    private void layOut()
    {
        this.scrollPane = this.workspace.getAWTComponent().getScrollableEditorPart();
        this.scrollPane.setSize(1200, 800);
        for (int i = 0; i < 3; i++)
        {
            this.scrollPane.doLayout();
            this.scrollPane.getViewport().doLayout();
            this.editorPart.ensureVisible(new Rectangle2D.Double(0, 0, 10, 10));
        }
    }

    @AfterEach
    void enableAgain()
    {
        GeometryCache.setEnabled(true);
    }

    @Test
    void shouldDrawEachStepAsAFullPaint()
    {
        INode node = this.editorPart.getGraph().findNode(new Point2D.Double(300 + 20, 260 + 10));
        dragAndCompare(node, 30, 15, 6);
    }

    @Test
    void shouldDrawEachStepOfAnActivityDiagram()
    {
        createWorkspace(ActivityDiagramGraph.class);
        RenderingOptimizationTest.fillActivityDiagram(this.editorPart.getGraph(), 4);
        layOut();
        // A side activity, its transitions are routed again at each step
        INode node = this.editorPart.getGraph().findNode(new Point2D.Double(450 + 20, 160 + 10));
        dragAndCompare(node, 20, 12, 5);
    }

    /**
     * Shape diagrams (here with pins and wires, and cards) are drawn in layers too. Not a free or flowchart diagram: some of their
     * curved shapes come out a fraction of pixel apart from the tiles of a full paint, even without any drag (the clipping of
     * curves by the renderer), which a pixel comparison can't tell from a fault.
     */
    @ParameterizedTest(name = "{0}")
    @ValueSource(classes = { com.horstmann.violet.product.diagram.electronic.ElectronicDiagramGraph.class,
            com.horstmann.violet.product.diagram.orgchart.OrgChartDiagramGraph.class })
    void shouldDrawEachStepOfAShapeDiagram(Class<? extends IGraph> graphClass) throws Exception
    {
        // On the event thread: this drag goes near the border of the view, where the timer of AutoScrollOnDragBehavior scrolls
        // and drags on that thread, so a tick could come between the paints of a step (and hid the fault below, once in a while)
        SwingUtilities.invokeAndWait(() -> {
            createWorkspace(graphClass);
            LayeredDrawingTest.fillShapeDiagram(this.editorPart.getGraph());
            layOut();
            // A note of the last column, whose links are drawn after one that is culled once off the view: a text drawn by that
            // one used to leave a remainder in the transform (opposite translations), which shifted the following strokes
            INode node = this.editorPart.getGraph().getAllNodes().stream().filter(n -> n.getParent() == null).skip(7).findFirst()
                    .get();
            dragAndCompare(node, 7, 3, 8);
        });
    }

    /**
     * In a BPMN diagram, only the edges near the dragged node are drawn again; dragged far beyond that reach, what may change is
     * asked again and the rest drawn once again: each step must still look like a full paint
     */
    @Test
    void shouldDrawEachStepOfAFarDragInALargeProcessDiagram()
    {
        createWorkspace(com.horstmann.violet.product.diagram.bpmn.ProcessDiagramGraph.class);
        LayeredDrawingTest.fillLargeProcessDiagram(this.editorPart.getGraph(), 3);
        layOut();
        INode node = this.editorPart.getGraph().getAllNodes().stream()
                .filter(n -> n instanceof com.horstmann.violet.product.diagram.bpmn.ProcessTaskNode).skip(2).findFirst().get();
        dragAndCompare(node, 60, 25, 14);
    }

    /**
     * A drag in a large BPMN diagram repaints only where the moving elements were and are, also once dragged beyond the reach of
     * what the graph told (asked again then): each region painted alone over what the screen showed must look like a full paint
     */
    @Test
    void shouldRepaintOnlyWhereTheMovingElementsAreInALargeProcessDiagram()
    {
        createWorkspace(com.horstmann.violet.product.diagram.bpmn.ProcessDiagramGraph.class);
        LayeredDrawingTest.fillLargeProcessDiagram(this.editorPart.getGraph(), 3);
        layOut();
        INode node = this.editorPart.getGraph().getAllNodes().stream()
                .filter(n -> n instanceof com.horstmann.violet.product.diagram.bpmn.ProcessTaskNode).skip(2).findFirst().get();
        Point2D press = this.editorPart.toComponentPoint(new Point2D.Double(node.getLocationOnGraph().getX() + 15,
                node.getLocationOnGraph().getY() + 8));
        fire(MouseEvent.MOUSE_PRESSED, press);
        assertRepaintedLikeAFullPaint("BPMN drag", 30, i -> fire(MouseEvent.MOUSE_DRAGGED, new Point2D.Double(press.getX() + i * 17,
                press.getY() + i * 7)));
        fire(MouseEvent.MOUSE_RELEASED, new Point2D.Double(press.getX() + 30 * 17, press.getY() + 30 * 7));
    }

    /**
     * Several nodes selected together, with the edges between them, dragged far in a large BPMN diagram (user's report: a lassoed
     * selection in a pool): what may change is asked again on the way, and each region painted alone over what the screen showed
     * must look like a full paint
     */
    @Test
    void shouldRepaintOnlyWhereASelectionOfSeveralNodesIsInALargeProcessDiagram()
    {
        createWorkspace(com.horstmann.violet.product.diagram.bpmn.ProcessDiagramGraph.class);
        IGraph graph = this.editorPart.getGraph();
        LayeredDrawingTest.fillLargeProcessDiagram(graph, 3);
        layOut();
        List<INode> nodes = graph.getAllNodes().stream()
                .filter(n -> !(n instanceof com.horstmann.violet.product.diagram.bpmn.ProcessPoolNode)).skip(2).limit(4).toList();
        for (INode aNode : nodes)
        {
            this.editorPart.getSelectionHandler().addSelectedElement(aNode);
        }
        for (com.horstmann.violet.product.diagram.abstracts.edge.IEdge anEdge : graph.getAllEdges())
        {
            if (nodes.contains(anEdge.getStartNode()) && nodes.contains(anEdge.getEndNode()))
            {
                this.editorPart.getSelectionHandler().addSelectedElement(anEdge);
            }
        }
        INode node = nodes.get(0);
        Point2D press = this.editorPart.toComponentPoint(new Point2D.Double(node.getLocationOnGraph().getX() + 15,
                node.getLocationOnGraph().getY() + 8));
        fire(MouseEvent.MOUSE_PRESSED, press);
        assertRepaintedLikeAFullPaint("BPMN selection drag", 40, i -> fire(MouseEvent.MOUSE_DRAGGED,
                new Point2D.Double(press.getX() + i * 13, press.getY() + i * 5)));
        // The whole view, drawn from what was kept for what doesn't move, is still the diagram
        BufferedImage layered = paint();
        GeometryCache.setEnabled(false);
        BufferedImage full = paint();
        GeometryCache.setEnabled(true);
        assertSameImage("whole view after the drag", full, layered);
        fire(MouseEvent.MOUSE_RELEASED, new Point2D.Double(press.getX() + 40 * 13, press.getY() + 40 * 5));
        assertTrue(node.getLocationOnGraph().getX() > 400, "dragged far");
    }

    /**
     * A node dragged from the tool bar is drawn in layers and repaints only where it was and is (here across a note, drawn upon
     * it), unselected until dropped (no handles, pencil nor link handle meanwhile); in an activity diagram, whose edges may change as it
     * passes by, the whole view
     */
    @Test
    void shouldRepaintOnlyWhereANodeDraggedFromTheToolBarWasAndIs()
    {
        NoteNode note = new NoteNode();
        note.getText().setText("A note on the way");
        assertTrue(this.editorPart.getGraph().addNode(note, new Point2D.Double(230, 180)));
        dragFromToolBarAndCompare(com.horstmann.violet.product.diagram.classes.nodes.ClassNode.class, true);
        createWorkspace(ActivityDiagramGraph.class);
        RenderingOptimizationTest.fillActivityDiagram(this.editorPart.getGraph(), 4);
        layOut();
        dragFromToolBarAndCompare(com.horstmann.violet.product.diagram.activity.ActivityNode.class, false);
    }

    /**
     * The name of a shape of an imported library, much wider than the shape, below it or overflowing it, is repainted with it
     * while it is dragged from the tools (user's report: it left trails until released)
     */
    @ParameterizedTest
    @ValueSource(strings = { "size: 40 x 40\n", "size: 40 x 10\ntext: inside\n" })
    void shouldRepaintTheLongNameOfAnImportedShapeDraggedFromTheToolBar(String properties)
    {
        com.horstmann.violet.framework.shape.IShape shape = com.horstmann.violet.framework.shape.library.common.ShapeReader
                .read("library: Imported\nvector: yes\n\n=== A shape with a very very long name ===\n" + properties
                        + "figure fill=#ffcc00 line=#333333 weight=1 dash=no : M 0 0 L 1 0 L 1 1 L 0 1 Z\n");
        com.horstmann.violet.product.diagram.common.ShapeNode prototype = com.horstmann.violet.product.diagram.common.ShapeNode
                .createPrototype(shape);
        dragFromToolBarAndCompare(new GraphTool(prototype, shape.getLocalizedName()),
                com.horstmann.violet.product.diagram.common.ShapeNode.class, true);
    }

    private void dragFromToolBarAndCompare(Class<?> nodeClass, boolean isPartial)
    {
        com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar tools = this.workspace.getSideBar().getGraphToolsBar();
        GraphTool tool = tools.getNodeTools().stream().filter(t -> nodeClass.isInstance(t.getNodeOrEdge())).findFirst().get();
        dragFromToolBarAndCompare(tool, nodeClass, isPartial);
    }

    private void dragFromToolBarAndCompare(GraphTool tool, Class<?> nodeClass, boolean isPartial)
    {
        com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar tools = this.workspace.getSideBar().getGraphToolsBar();
        com.horstmann.violet.workspace.editorpart.behavior.AddNodeBehavior addNode = this.editorPart.getBehaviorManager()
                .getBehaviors(com.horstmann.violet.workspace.editorpart.behavior.AddNodeBehavior.class).get(0);
        int nodeCount = this.editorPart.getGraph().getAllNodes().size();
        tools.setSelectedTool(tool);
        tools.notifyMouseEvent(tool, toolMouse(MouseEvent.MOUSE_PRESSED, 1, 1));
        assertRepaintedLikeAFullPaint("drag from the tool bar", 24, isPartial, i ->
        {
            addNode.onMouseToolDragged(toolMouse(MouseEvent.MOUSE_DRAGGED, 120 + i * 13, 120 + i * 7));
            assertTrue(this.editorPart.getSelectionHandler().getSelectedElements().isEmpty(), "selected while dragged");
        });
        addNode.onMouseToolReleased(toolMouse(MouseEvent.MOUSE_RELEASED, 120 + 24 * 13, 120 + 24 * 7));
        assertEquals(nodeCount + 1, this.editorPart.getGraph().getAllNodes().size());
        assertEquals(1, this.editorPart.getSelectionHandler().getSelectedElements().size());
        assertTrue(nodeClass.isInstance(this.editorPart.getSelectionHandler().getSelectedElements().get(0)));
    }

    private MouseEvent toolMouse(int id, int x, int y)
    {
        return new MouseEvent(this.diagram, id, 0, MouseEvent.BUTTON1_DOWN_MASK, x, y, 1, false, MouseEvent.BUTTON1);
    }

    @Test
    void shouldDrawEachStepOfALasso()
    {
        Point2D press = this.editorPart.toComponentPoint(new Point2D.Double(250, 200));
        fire(MouseEvent.MOUSE_PRESSED, press);
        paint();
        for (int i = 1; i <= 4; i++)
        {
            fire(MouseEvent.MOUSE_DRAGGED, new Point2D.Double(press.getX() + i * 60, press.getY() + i * 50));
            BufferedImage layered = paint();
            GeometryCache.setEnabled(false);
            BufferedImage full = paint();
            GeometryCache.setEnabled(true);
            assertSameImage("lasso step " + i, full, layered);
        }
        fire(MouseEvent.MOUSE_RELEASED, new Point2D.Double(press.getX() + 240, press.getY() + 200));
    }

    /**
     * A lasso repaints only the part of the view where the lasso and the selection changed: the view, repainted there only, must
     * look as if all of it were painted again
     */
    @Test
    void shouldRepaintOnlyWhatALassoChanges()
    {
        Point2D press = this.editorPart.toComponentPoint(new Point2D.Double(250, 200));
        fire(MouseEvent.MOUSE_PRESSED, press);
        assertRepaintedLikeAFullPaint("lasso", 16, i -> fire(MouseEvent.MOUSE_DRAGGED, new Point2D.Double(press.getX() + i * 23,
                press.getY() + i * 17)));
        fire(MouseEvent.MOUSE_RELEASED, new Point2D.Double(press.getX() + 16 * 23, press.getY() + 16 * 17));
        assertTrue(this.editorPart.getSelectionHandler().getSelectedElements().size() > 1);
    }

    /**
     * A drag whose magnets change what they show without moving the node repaints only where they are drawn
     */
    @Test
    void shouldRepaintOnlyWhatTheMagnetsChange()
    {
        INode node = this.editorPart.getGraph().findNode(new Point2D.Double(300 + 20, 260 + 10));
        Point2D press = this.editorPart.toComponentPoint(new Point2D.Double(node.getLocationOnGraph().getX() + 15,
                node.getLocationOnGraph().getY() + 8));
        fire(MouseEvent.MOUSE_PRESSED, press);
        assertRepaintedLikeAFullPaint("magnets", 40, i -> fire(MouseEvent.MOUSE_DRAGGED, new Point2D.Double(press.getX() + i,
                press.getY() + (i % 7))));
        fire(MouseEvent.MOUSE_RELEASED, new Point2D.Double(press.getX() + 40, press.getY() + 5));
    }

    /**
     * Runs the steps, and after each one paints only the region the editor asked to repaint over what the screen showed, as
     * Swing does: it must look like a full paint; and at least one step must have repainted less than the view
     */
    private void assertRepaintedLikeAFullPaint(String name, int steps, java.util.function.IntConsumer step)
    {
        assertRepaintedLikeAFullPaint(name, steps, true, step);
    }

    private void assertRepaintedLikeAFullPaint(String name, int steps, boolean isPartialExpected, java.util.function.IntConsumer step)
    {
        java.util.List<Rectangle> dirty = new java.util.ArrayList<Rectangle>();
        javax.swing.RepaintManager former = javax.swing.RepaintManager.currentManager(this.diagram);
        javax.swing.RepaintManager.setCurrentManager(new javax.swing.RepaintManager()
        {
            @Override
            public void addDirtyRegion(JComponent c, int x, int y, int w, int h)
            {
                if (c == diagram)
                {
                    dirty.add(new Rectangle(x, y, w, h));
                }
            }
        });
        try
        {
            BufferedImage shown = paint();
            boolean isPartial = false;
            for (int i = 1; i <= steps; i++)
            {
                dirty.clear();
                step.accept(i);
                Rectangle visible = this.scrollPane.getViewport().getViewRect();
                Rectangle region = null;
                for (Rectangle aRectangle : dirty)
                {
                    region = region == null ? new Rectangle(aRectangle) : region.union(aRectangle);
                }
                if (region == null)
                {
                    continue;
                }
                isPartial |= !region.contains(visible);
                Graphics2D g2 = shown.createGraphics();
                g2.translate(-visible.x, -visible.y);
                g2.setClip(region.intersection(visible));
                this.diagram.paint(g2);
                g2.dispose();
                BufferedImage full = paint();
                assertSameImage(name + " step " + i, full, shown);
            }
            if (isPartialExpected)
            {
                assertTrue(isPartial, name + ": always repainted the whole view");
            }
        }
        finally
        {
            javax.swing.RepaintManager.setCurrentManager(former);
        }
    }

    @Test
    void shouldPaintTheHoveredElementsUponTheImageOfTheDiagram()
    {
        paint();
        INode node = this.editorPart.getGraph().findNode(new Point2D.Double(300 + 20, 260 + 10));
        for (int i = 0; i < 12; i++)
        {
            // Over nodes, edges and the void: the halo moves, the graph doesn't change
            Point2D point = this.editorPart.toComponentPoint(new Point2D.Double(40 + i * 70, 60 + i * 45));
            this.diagram.dispatchEvent(new MouseEvent(this.diagram, MouseEvent.MOUSE_MOVED, System.currentTimeMillis(), 0,
                    (int) point.getX(), (int) point.getY(), 0, false));
            BufferedImage cached = paint();
            GeometryCache.setEnabled(false);
            BufferedImage full = paint();
            GeometryCache.setEnabled(true);
            assertSameImage("hover " + i, full, cached);
        }
        // A change of the graph followed by its repaint is drawn
        node.setLocation(new Point2D.Double(node.getLocation().getX() + 40, node.getLocation().getY()));
        this.diagram.repaint();
        BufferedImage cached = paint();
        GeometryCache.setEnabled(false);
        BufferedImage full = paint();
        GeometryCache.setEnabled(true);
        assertSameImage("after a change", full, cached);
    }

    @Test
    void shouldDrawEachStepWithAPackage()
    {
        PackageNode packageNode = new PackageNode();
        assertTrue(this.editorPart.getGraph().addNode(packageNode, new Point2D.Double(40, 900)));
        ClassNode child = new ClassNode();
        assertTrue(packageNode.addChild(child, new Point2D.Double(10, 40)));
        dragAndCompare(child, 20, 10, 5);
    }

    @Test
    void shouldPaintEachStepOfADragOfTheViewAsAFullPaint()
    {
        createDiagram(15, 10);
        this.workspace.getSideBar().getGraphToolsBar().setSelectedTool(GraphTool.NAVIGATION_TOOL);
        Point2D press = new Point2D.Double(600, 400);
        fire(MouseEvent.MOUSE_PRESSED, press, 600, 400);
        paint();
        Point before = this.scrollPane.getViewport().getViewPosition();
        for (int i = 1; i <= 6; i++)
        {
            // Diagonally, by steps crossing the tiles
            fire(MouseEvent.MOUSE_DRAGGED, press, 600 - i * 97, 400 - i * 61);
            BufferedImage cached = paint();
            GeometryCache.setEnabled(false);
            BufferedImage full = paint();
            GeometryCache.setEnabled(true);
            assertSameImage("view step " + i, full, cached);
        }
        fire(MouseEvent.MOUSE_RELEASED, press, 600 - 6 * 97, 400 - 6 * 61);
        assertTrue(this.scrollPane.getViewport().getViewPosition().x > before.x, "the view moved");
    }

    @Test
    void shouldDrawOnlyWhatComesIntoViewWhileTheViewMoves()
    {
        createDiagram(15, 10);
        CountingNote note = new CountingNote();
        Point2D center = this.editorPart.toGraphPoint(new Point2D.Double(this.scrollPane.getViewport().getViewRect().getCenterX(),
                this.scrollPane.getViewport().getViewRect().getCenterY()));
        assertTrue(this.editorPart.getGraph().addNode(note, center));
        this.diagram.repaint();
        paint();
        assertTrue(note.draws > 0);

        // Dragged by the navigation tool: what was drawn is copied, the note in the middle is not drawn again
        this.workspace.getSideBar().getGraphToolsBar().setSelectedTool(GraphTool.NAVIGATION_TOOL);
        Point2D press = new Point2D.Double(300, 300);
        fire(MouseEvent.MOUSE_PRESSED, press, 300, 300);
        paint();
        int draws = note.draws;
        Point before = this.scrollPane.getViewport().getViewPosition();
        for (int i = 1; i <= 8; i++)
        {
            fire(MouseEvent.MOUSE_DRAGGED, press, 300 - i * 6, 300 - i * 4);
            paint();
        }
        assertEquals(draws, note.draws, "drawn again while the view was dragged");
        assertEquals(new Point(before.x + 48, before.y + 32), this.scrollPane.getViewport().getViewPosition());
        fire(MouseEvent.MOUSE_RELEASED, press, 300 - 8 * 6, 300 - 8 * 4);
        this.workspace.getSideBar().getGraphToolsBar().setSelectedTool(GraphTool.SELECTION_TOOL);

        // Scrolled (scroll bars, wheel, inertia)
        paint();
        draws = note.draws;
        for (int i = 1; i <= 5; i++)
        {
            this.scrollPane.getHorizontalScrollBar().setValue(this.scrollPane.getHorizontalScrollBar().getValue() + 9);
            this.scrollPane.getVerticalScrollBar().setValue(this.scrollPane.getVerticalScrollBar().getValue() + 5);
            BufferedImage cached = paint();
            assertEquals(draws, note.draws, "drawn again while scrolling, step " + i);
            GeometryCache.setEnabled(false);
            BufferedImage full = paint();
            GeometryCache.setEnabled(true);
            assertSameImage("scroll step " + i, full, cached);
            paint();
            draws = note.draws;
        }
    }

    @Test
    void shouldKeepTheTilesWhenTheScreenScaleMovesTheViewByAFractionOfPixel()
    {
        createDiagram(15, 10);
        CountingNote note = new CountingNote();
        Point2D center = this.editorPart.toGraphPoint(new Point2D.Double(this.scrollPane.getViewport().getViewRect().getCenterX(),
                this.scrollPane.getViewport().getViewRect().getCenterY()));
        assertTrue(this.editorPart.getGraph().addNode(note, center));
        this.diagram.repaint();
        BufferedImage cached = paint(1.25);
        GeometryCache.setEnabled(false);
        assertSameImage("drawn at 125 %", paint(1.25), cached);
        GeometryCache.setEnabled(true);
        paint(1.25);
        int draws = note.draws;
        // Each pixel of the view is 1.25 pixel of the screen: the tiles are copied to the nearest pixel, not drawn again
        for (int i = 1; i <= 6; i++)
        {
            this.scrollPane.getHorizontalScrollBar().setValue(this.scrollPane.getHorizontalScrollBar().getValue() + 1);
            this.scrollPane.getVerticalScrollBar().setValue(this.scrollPane.getVerticalScrollBar().getValue() + 1);
            paint(1.25);
        }
        assertEquals(draws, note.draws, "drawn again while scrolling at 125 %");
        // Exact again once the diagram changes
        this.diagram.repaint();
        cached = paint(1.25);
        GeometryCache.setEnabled(false);
        assertSameImage("changed at 125 %", paint(1.25), cached);
        GeometryCache.setEnabled(true);
    }

    @Test
    void shouldStartAndEndADragFromTheTilesAlreadyDrawn()
    {
        createDiagram(15, 10);
        CountingClass farClass = new CountingClass();
        assertTrue(this.editorPart.getGraph().addNode(farClass, new Point2D.Double(1000, 700)));
        this.diagram.repaint();
        INode node = this.editorPart.getGraph().findNode(new Point2D.Double(40 + 20, 40 + 10));
        Point2D press = this.editorPart.toComponentPoint(new Point2D.Double(node.getLocationOnGraph().getX() + 15,
                node.getLocationOnGraph().getY() + 8));
        fire(MouseEvent.MOUSE_PRESSED, press);
        paint();
        int draws = farClass.draws;

        // First step: what doesn't move comes from the diagram drawn at the press, far from the moved node
        fire(MouseEvent.MOUSE_DRAGGED, new Point2D.Double(press.getX() + 30, press.getY() + 20));
        BufferedImage cached = paint();
        assertEquals(draws, farClass.draws, "drawn again at the first step");
        for (int i = 2; i <= 4; i++)
        {
            fire(MouseEvent.MOUSE_DRAGGED, new Point2D.Double(press.getX() + i * 30, press.getY() + i * 20));
            cached = paint();
        }
        // Released: drawn again only around the elements that changed
        fire(MouseEvent.MOUSE_RELEASED, new Point2D.Double(press.getX() + 120, press.getY() + 80));
        cached = paint();
        assertEquals(draws, farClass.draws, "drawn again at the release");
        GeometryCache.setEnabled(false);
        BufferedImage full = paint();
        GeometryCache.setEnabled(true);
        assertSameImage("after the release", full, cached);
    }

    @Test
    void shouldDrawTheFirstStepLikeAFullPaint()
    {
        createDiagram(15, 10);
        INode node = this.editorPart.getGraph().findNode(new Point2D.Double(300 + 20, 260 + 10));
        Point2D press = this.editorPart.toComponentPoint(new Point2D.Double(node.getLocationOnGraph().getX() + 15,
                node.getLocationOnGraph().getY() + 8));
        fire(MouseEvent.MOUSE_PRESSED, press);
        paint();
        fire(MouseEvent.MOUSE_DRAGGED, new Point2D.Double(press.getX() + 50, press.getY() + 30));
        BufferedImage cached = paint();
        GeometryCache.setEnabled(false);
        BufferedImage full = paint();
        GeometryCache.setEnabled(true);
        assertSameImage("first step", full, cached);
        fire(MouseEvent.MOUSE_RELEASED, new Point2D.Double(press.getX() + 50, press.getY() + 30));
    }

    @Test
    void shouldDrawAClassDroppedIntoAPackageLikeAFullPaint()
    {
        PackageNode packageNode = new PackageNode();
        assertTrue(this.editorPart.getGraph().addNode(packageNode, new Point2D.Double(40, 900)));
        ClassNode aClass = new ClassNode();
        assertTrue(this.editorPart.getGraph().addNode(aClass, new Point2D.Double(400, 1000)));
        layOut();
        this.diagram.repaint();
        Point2D press = this.editorPart.toComponentPoint(new Point2D.Double(410, 1008));
        fire(MouseEvent.MOUSE_PRESSED, press);
        paint();
        Point2D target = this.editorPart.toComponentPoint(new Point2D.Double(packageNode.getLocationOnGraph().getX() + 40,
                packageNode.getLocationOnGraph().getY() + 50));
        for (int i = 1; i <= 5; i++)
        {
            fire(MouseEvent.MOUSE_DRAGGED, new Point2D.Double(press.getX() + (target.getX() - press.getX()) * i / 5,
                    press.getY() + (target.getY() - press.getY()) * i / 5));
            paint();
        }
        fire(MouseEvent.MOUSE_RELEASED, target);
        assertEquals(packageNode, aClass.getParent(), "dropped into the package");
        BufferedImage cached = paint();
        GeometryCache.setEnabled(false);
        BufferedImage full = paint();
        GeometryCache.setEnabled(true);
        assertSameImage("after the drop", full, cached);
    }

    @Test
    void shouldEndADragOfTheViewWithoutDrawingAgain()
    {
        createDiagram(15, 10);
        CountingClass farClass = new CountingClass();
        Point2D center = this.editorPart.toGraphPoint(new Point2D.Double(this.scrollPane.getViewport().getViewRect().getCenterX(),
                this.scrollPane.getViewport().getViewRect().getCenterY()));
        assertTrue(this.editorPart.getGraph().addNode(farClass, center));
        this.diagram.repaint();
        this.workspace.getSideBar().getGraphToolsBar().setSelectedTool(GraphTool.NAVIGATION_TOOL);
        Point2D press = new Point2D.Double(300, 300);
        fire(MouseEvent.MOUSE_PRESSED, press, 300, 300);
        paint();
        int draws = farClass.draws;
        for (int i = 1; i <= 5; i++)
        {
            fire(MouseEvent.MOUSE_DRAGGED, press, 300 - i * 7, 300 - i * 5);
            paint();
        }
        fire(MouseEvent.MOUSE_RELEASED, press, 300 - 35, 300 - 25);
        BufferedImage cached = paint();
        assertEquals(draws, farClass.draws, "drawn again at the release");
        GeometryCache.setEnabled(false);
        BufferedImage full = paint();
        GeometryCache.setEnabled(true);
        assertSameImage("after the drag of the view", full, cached);
    }

    /**
     * Not a check: prints how long a step of a drag takes (mouse event, then paint) on a large class diagram, without and with
     * the optimizations
     */
    @Test
    void printDragTimes()
    {
        createDiagram(15, 10);
        double[] times = new double[2];
        INode node = this.editorPart.getGraph().findNode(new Point2D.Double(300 + 20, 260 + 10));
        for (int round = 0; round < 6; round++)
        {
            boolean isOptimized = round % 2 == 1;
            GeometryCache.setEnabled(isOptimized);
            Point2D press = this.editorPart.toComponentPoint(new Point2D.Double(node.getLocationOnGraph().getX() + 15,
                    node.getLocationOnGraph().getY() + 8));
            fire(MouseEvent.MOUSE_PRESSED, press);
            paint();
            long start = System.nanoTime();
            int sign = round % 4 < 2 ? 1 : -1;
            for (int i = 1; i <= 30; i++)
            {
                fire(MouseEvent.MOUSE_DRAGGED, new Point2D.Double(press.getX() + sign * i * 4, press.getY() + sign * i * 2));
                paint();
            }
            if (round >= 2)
            {
                times[isOptimized ? 1 : 0] += (System.nanoTime() - start) / 1e6 / 30 / 2;
            }
            fire(MouseEvent.MOUSE_RELEASED, new Point2D.Double(press.getX() + sign * 120, press.getY() + sign * 60));
        }
        System.out.println(String.format(java.util.Locale.ROOT,
                "[perf] drag in a class diagram of 150 classes: %.1f ms -> %.1f ms per step (x%.1f)", times[0], times[1],
                times[0] / times[1]));
    }

    /**
     * Not a check: prints how long a step of a drag of the view takes (mouse event, then paint) on a large class diagram, without
     * and with the optimizations (without, the whole view is drawn at each step)
     */
    @Test
    void printViewDragTimes()
    {
        createDiagram(15, 10);
        this.workspace.getSideBar().getGraphToolsBar().setSelectedTool(GraphTool.NAVIGATION_TOOL);
        double[] times = new double[2];
        for (int round = 0; round < 6; round++)
        {
            boolean isOptimized = round % 2 == 1;
            GeometryCache.setEnabled(isOptimized);
            Point2D press = new Point2D.Double(600, 400);
            fire(MouseEvent.MOUSE_PRESSED, press, 600, 400);
            paint();
            long start = System.nanoTime();
            int sign = round % 4 < 2 ? 1 : -1;
            for (int i = 1; i <= 30; i++)
            {
                fire(MouseEvent.MOUSE_DRAGGED, press, 600 - sign * i * 8, 400 - sign * i * 5);
                paint();
            }
            if (round >= 2)
            {
                times[isOptimized ? 1 : 0] += (System.nanoTime() - start) / 1e6 / 30 / 2;
            }
            fire(MouseEvent.MOUSE_RELEASED, press, 600 - sign * 240, 400 - sign * 150);
        }
        System.out.println(String.format(java.util.Locale.ROOT,
                "[perf] drag of the view on a class diagram of 150 classes: %.1f ms -> %.1f ms per step (x%.1f)", times[0], times[1],
                times[0] / times[1]));
    }

    private void dragAndCompare(INode node, int dx, int dy, int steps)
    {
        Point2D press = this.editorPart.toComponentPoint(new Point2D.Double(node.getLocationOnGraph().getX() + 15,
                node.getLocationOnGraph().getY() + 8));
        fire(MouseEvent.MOUSE_PRESSED, press);
        paint();
        for (int i = 1; i <= steps; i++)
        {
            Point2D point = new Point2D.Double(press.getX() + i * dx, press.getY() + i * dy);
            fire(MouseEvent.MOUSE_DRAGGED, point);
            BufferedImage layered = paint();
            GeometryCache.setEnabled(false);
            BufferedImage full = paint();
            GeometryCache.setEnabled(true);
            assertSameImage("step " + i, full, layered);
        }
        Point2D release = new Point2D.Double(press.getX() + steps * dx, press.getY() + steps * dy);
        fire(MouseEvent.MOUSE_RELEASED, release);
        assertTrue(node.getLocationOnGraph().getX() > 0);
    }

    /**
     * @return the visible part of the diagram, painted as Swing does it
     */
    private BufferedImage paint()
    {
        return paint(1);
    }

    /**
     * @param scale of the screen
     */
    private BufferedImage paint(double scale)
    {
        Rectangle visible = this.scrollPane.getViewport().getViewRect();
        BufferedImage image = new BufferedImage((int) Math.ceil(visible.width * scale), (int) Math.ceil(visible.height * scale),
                BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        g2.setColor(Color.MAGENTA);
        g2.fillRect(0, 0, image.getWidth(), image.getHeight());
        g2.scale(scale, scale);
        g2.translate(-visible.x, -visible.y);
        g2.setClip(visible);
        this.diagram.invalidate();
        this.diagram.paint(g2);
        g2.dispose();
        return image;
    }

    private static void assertSameImage(String name, BufferedImage expected, BufferedImage actual)
    {
        int differences = 0;
        String first = null;
        for (int x = 0; x < expected.getWidth(); x++)
        {
            for (int y = 0; y < expected.getHeight(); y++)
            {
                if (expected.getRGB(x, y) != actual.getRGB(x, y))
                {
                    differences++;
                    first = first == null ? x + "," + y : first;
                }
            }
        }
        assertEquals(0, differences, name + ": pixels differing, first at " + first);
    }

    private void fire(int id, Point2D point)
    {
        fire(id, point, 500, 400);
    }

    private void fire(int id, Point2D point, int xOnScreen, int yOnScreen)
    {
        this.diagram.dispatchEvent(new MouseEvent(this.diagram, id, System.currentTimeMillis(), 0, (int) point.getX(),
                (int) point.getY(), xOnScreen, yOnScreen, 1, false, MouseEvent.BUTTON1));
    }

    /**
     * A class that counts how many times it is drawn
     */
    private static class CountingClass extends ClassNode
    {
        int draws;

        @Override
        public void draw(Graphics2D g2)
        {
            this.draws++;
            super.draw(g2);
        }
    }

    /**
     * A note that counts how many times it is drawn
     */
    private static class CountingNote extends NoteNode
    {
        int draws;

        @Override
        public void draw(Graphics2D g2)
        {
            this.draws++;
            super.draw(g2);
        }
    }
}
