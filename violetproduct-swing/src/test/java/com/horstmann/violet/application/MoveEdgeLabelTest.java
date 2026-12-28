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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Proxy;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.horstmann.violet.framework.file.GraphFile;
import com.horstmann.violet.framework.file.chooser.IFileChooserService;
import com.horstmann.violet.framework.file.chooser.JFileChooserService;
import com.horstmann.violet.framework.file.persistence.IFilePersistenceService;
import com.horstmann.violet.framework.file.persistence.XHTMLPersistenceService;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanFactory;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.userpreferences.DefaultUserPreferencesDao;
import com.horstmann.violet.framework.userpreferences.IUserPreferencesDao;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.edge.SegmentedLineEdge;
import com.horstmann.violet.product.diagram.abstracts.property.BentStyle;
import com.horstmann.violet.product.diagram.classes.ClassDiagramGraph;
import com.horstmann.violet.product.diagram.classes.nodes.ClassNode;
import com.horstmann.violet.product.diagram.common.GenericEdge;
import com.horstmann.violet.product.diagram.state.StateDiagramGraph;
import com.horstmann.violet.product.diagram.state.StateNode;
import com.horstmann.violet.product.diagram.state.StateTransitionEdge;
import com.horstmann.violet.workspace.editorpart.EditorPart;
import com.horstmann.violet.workspace.editorpart.behavior.MoveLabelBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.UndoRedoCompoundBehavior;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * A text of an edge is dragged anywhere, to the pixel, attracted by the grid and aligned on the nodes, or moved by the arrow keys; it keeps its offset from its automatic place when the
 * nodes move, goes back there when released near it, and the drag is undone in one step and saved
 */
@ExtendWith(OnEventDispatchThread.class)
class MoveEdgeLabelTest
{

    private IGraph graph;

    private EditorPart editorPart;

    private UndoRedoCompoundBehavior undoRedo;

    private ClassNode end;

    private GenericEdge edge;

    private MoveLabelBehavior moveLabelBehavior;

    @BeforeAll
    static void registerBeans()
    {
        if (BeanFactory.getFactory().contains(IFileChooserService.class))
        {
            return;
        }
        BeanFactory.getFactory().register(IUserPreferencesDao.class, new DefaultUserPreferencesDao());
        BeanFactory.getFactory().register(IFileChooserService.class, new JFileChooserService());
        BeanFactory.getFactory().register(IFilePersistenceService.class, new XHTMLPersistenceService());
    }

    @BeforeEach
    void createDiagram()
    {
        this.graph = new GraphFile(ClassDiagramGraph.class).getGraph();
        ClassNode start = new ClassNode();
        assertTrue(this.graph.addNode(start, new Point2D.Double(100, 100)));
        this.end = new ClassNode();
        assertTrue(this.graph.addNode(this.end, new Point2D.Double(500, 100)));
        this.edge = new GenericEdge();
        this.edge.setBentStyle(BentStyle.STRAIGHT);
        assertTrue(this.graph.connect(this.edge, start, new Point2D.Double(), this.end, new Point2D.Double()));
        this.edge.getMiddleLabel().setText("calls");
        this.editorPart = new EditorPart(this.graph);
        this.editorPart.setSize(900, 600);
        this.undoRedo = new UndoRedoCompoundBehavior(this.editorPart);
        this.editorPart.getBehaviorManager().addBehavior(this.undoRedo);
        IGraphToolsBar toolsBar = (IGraphToolsBar) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] { IGraphToolsBar.class },
                (proxy, method, args) -> "getSelectedTool".equals(method.getName()) ? GraphTool.SELECTION_TOOL : null);
        this.moveLabelBehavior = new MoveLabelBehavior(this.editorPart, toolsBar);
        this.editorPart.getBehaviorManager().addBehavior(this.moveLabelBehavior);
        paint();
    }

    @Test
    void shouldPlaceTheTextToThePixelAwayFromTheGrid()
    {
        Rectangle2D before = this.edge.getMiddleLabelBounds();
        int dx = moveToGridRemainder(before.getX(), 37, 5);
        int dy = moveToGridRemainder(before.getY(), 123, 5);

        drag(center(before), dx, dy);

        Rectangle2D after = this.edge.getMiddleLabelBounds();
        assertNotNull(this.edge.getMiddleLabelOffset());
        assertEquals(Math.round(before.getX() + dx), after.getX(), 1e-9);
        assertEquals(Math.round(before.getY() + dy), after.getY(), 1e-9);
        assertEquals(5, Math.floorMod(Math.round(after.getX()), 10));
    }

    @Test
    void shouldPutTheCornerOnTheGridWhenNear()
    {
        Rectangle2D before = this.edge.getMiddleLabelBounds();
        int dx = moveToGridRemainder(before.getX(), 37, 2);
        int dy = moveToGridRemainder(before.getY(), 123, 8);

        drag(center(before), dx, dy);

        Rectangle2D after = this.edge.getMiddleLabelBounds();
        assertEquals(Math.round(before.getX() + dx) - 2, after.getX(), 1e-9);
        assertEquals(Math.round(before.getY() + dy) + 2, after.getY(), 1e-9);
    }

    @Test
    void shouldAlignTheTextOnTheEdgeOfANode()
    {
        Rectangle2D before = this.edge.getMiddleLabelBounds();
        Rectangle2D node = this.end.getBounds();
        int dx = (int) Math.round(node.getX() + 5 - before.getX());
        int dy = moveToGridRemainder(before.getY(), 123, 5);

        drag(center(before), dx, dy);

        assertEquals(node.getX(), this.edge.getMiddleLabelBounds().getX(), 1e-9);
    }

    @Test
    void shouldAlignTheTextOnAnotherText()
    {
        ClassNode left = new ClassNode();
        ClassNode right = new ClassNode();
        assertTrue(this.graph.addNode(left, new Point2D.Double(100, 400)));
        assertTrue(this.graph.addNode(right, new Point2D.Double(730, 400)));
        GenericEdge other = new GenericEdge();
        other.setBentStyle(BentStyle.STRAIGHT);
        assertTrue(this.graph.connect(other, left, new Point2D.Double(), right, new Point2D.Double()));
        other.getMiddleLabel().setText("another text");
        paint();
        Rectangle2D target = other.getMiddleLabelBounds();
        Rectangle2D before = this.edge.getMiddleLabelBounds();
        // 3 px from its left edge, nearer than any other alignment (its center on the other's center, its right edge on it...)
        int dx = (int) Math.round(target.getX() + 3 - before.getX());
        int dy = moveToGridRemainder(before.getY(), 123, 5);

        drag(center(before), dx, dy);

        assertEquals(target.getX(), this.edge.getMiddleLabelBounds().getX(), 1e-9);
    }

    @Test
    void shouldMoveTheTextPressedLastByTheArrowKeysInOneUndoableStep()
    {
        Rectangle2D before = this.edge.getMiddleLabelBounds();
        drag(center(before), 0, 0); // a click on the text
        this.editorPart.getSelectionHandler().setSelectedElement(this.edge);

        assertTrue(this.moveLabelBehavior.moveActiveText(KeyEvent.VK_RIGHT, false));
        assertTrue(this.moveLabelBehavior.moveActiveText(KeyEvent.VK_RIGHT, false));
        assertTrue(this.moveLabelBehavior.moveActiveText(KeyEvent.VK_DOWN, true));
        this.moveLabelBehavior.commitKeyboardMove();

        assertEquals(new Point2D.Double(2, 10), this.edge.getMiddleLabelOffset());
        assertEquals(before.getX() + 2, this.edge.getMiddleLabelBounds().getX(), 1e-9);
        this.undoRedo.undo();
        assertNull(this.edge.getMiddleLabelOffset());

        this.editorPart.getSelectionHandler().clearSelection();
        assertFalse(this.moveLabelBehavior.moveActiveText(KeyEvent.VK_RIGHT, false));
    }

    /**
     * @return a whole move from a coordinate bringing it, rounded, to the given remainder of the grid (10), about the wanted move
     */
    private int moveToGridRemainder(double from, int wanted, int remainder)
    {
        long target = Math.floorDiv(Math.round(from) + wanted, 10) * 10 + remainder;
        return (int) (target - Math.round(from));
    }

    @Test
    void shouldFollowWhenANodeMoves()
    {
        drag(center(this.edge.getMiddleLabelBounds()), 40, 60);
        Point2D.Double offset = this.edge.getMiddleLabelOffset();
        Rectangle2D defaultBefore = this.edge.getDefaultLabelBounds(SegmentedLineEdge.MIDDLE_LABEL);

        this.end.translate(100, 200);
        paint();

        Rectangle2D defaultAfter = this.edge.getDefaultLabelBounds(SegmentedLineEdge.MIDDLE_LABEL);
        Rectangle2D after = this.edge.getMiddleLabelBounds();
        assertTrue(defaultAfter.getX() != defaultBefore.getX() || defaultAfter.getY() != defaultBefore.getY());
        assertEquals(defaultAfter.getX() + offset.getX(), after.getX(), 0.01);
        assertEquals(defaultAfter.getY() + offset.getY(), after.getY(), 0.01);
    }

    @Test
    void shouldGoBackHomeWhenReleasedNearIt()
    {
        Rectangle2D before = this.edge.getMiddleLabelBounds();
        drag(center(before), 50, 50);
        Rectangle2D moved = this.edge.getMiddleLabelBounds();

        drag(center(moved), (int) (before.getX() - moved.getX()) + 4, (int) (before.getY() - moved.getY()) + 3);

        assertNull(this.edge.getMiddleLabelOffset());
        assertEquals(before, this.edge.getMiddleLabelBounds());
    }

    @Test
    void shouldUndoTheMoveInOneStep()
    {
        Rectangle2D before = this.edge.getMiddleLabelBounds();
        drag(center(before), 40, 60);

        this.undoRedo.undo();

        assertNull(this.edge.getMiddleLabelOffset());
        assertEquals(before, this.edge.getMiddleLabelBounds());
    }

    @Test
    void shouldKeepTheMoveWhenSavedAndReloaded() throws Exception
    {
        drag(center(this.edge.getMiddleLabelBounds()), 40, 60);
        Point2D.Double offset = this.edge.getMiddleLabelOffset();

        IFilePersistenceService persistenceService = new XHTMLPersistenceService(false);
        BeanInjector.getInjector().inject(persistenceService);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        persistenceService.write(this.graph, out);
        IGraph reloaded = persistenceService.read(new ByteArrayInputStream(out.toByteArray()));

        GenericEdge reloadedEdge = (GenericEdge) reloaded.getAllEdges().iterator().next();
        assertEquals(offset, reloadedEdge.getMiddleLabelOffset());
        assertNull(reloadedEdge.getStartLabelOffset());
    }

    @Test
    void shouldMoveTheTextOfAStateTransition() throws Exception
    {
        this.graph = new GraphFile(StateDiagramGraph.class).getGraph();
        StateNode startState = new StateNode();
        StateNode endState = new StateNode();
        assertTrue(this.graph.addNode(startState, new Point2D.Double(100, 100)));
        assertTrue(this.graph.addNode(endState, new Point2D.Double(500, 200)));
        StateTransitionEdge transition = new StateTransitionEdge();
        assertTrue(this.graph.connect(transition, startState, new Point2D.Double(), endState, new Point2D.Double()));
        transition.getLabel().setText("fire");
        this.editorPart = new EditorPart(this.graph);
        this.editorPart.setSize(900, 600);
        this.undoRedo = new UndoRedoCompoundBehavior(this.editorPart);
        this.editorPart.getBehaviorManager().addBehavior(this.undoRedo);
        this.editorPart.getBehaviorManager().addBehavior(new MoveLabelBehavior(this.editorPart, null));
        paint();
        Rectangle2D before = transition.getMiddleLabelBounds();

        drag(center(before), 40, 60);

        Rectangle2D after = transition.getMiddleLabelBounds();
        Point2D corner = new Point2D.Double(after.getX(), after.getY());
        assertEquals(before.getY() + 60, after.getY(), 10);
        assertEquals(corner, this.graph.getGridSticker().snap(corner));
        assertTrue(transition.contains(center(after)));
        assertTrue(transition.getBounds().contains(after));

        IFilePersistenceService persistenceService = new XHTMLPersistenceService(false);
        BeanInjector.getInjector().inject(persistenceService);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        persistenceService.write(this.graph, out);
        IGraph reloaded = persistenceService.read(new ByteArrayInputStream(out.toByteArray()));
        assertEquals(transition.getLabelOffset(), ((StateTransitionEdge) reloaded.getAllEdges().iterator().next()).getLabelOffset());

        this.undoRedo.undo();
        assertNull(transition.getLabelOffset());
        assertEquals(before, transition.getMiddleLabelBounds());
        this.undoRedo.redo();
        assertEquals(after, transition.getMiddleLabelBounds());
    }

    private void drag(Point2D from, int dx, int dy)
    {
        Point2D to = new Point2D.Double(from.getX() + dx, from.getY() + dy);
        this.editorPart.getBehaviorManager().fireOnMousePressed(mouse(MouseEvent.MOUSE_PRESSED, from));
        this.editorPart.getBehaviorManager().fireOnMouseDragged(mouse(MouseEvent.MOUSE_DRAGGED,
                new Point2D.Double((from.getX() + to.getX()) / 2, (from.getY() + to.getY()) / 2)));
        this.editorPart.getBehaviorManager().fireOnMouseDragged(mouse(MouseEvent.MOUSE_DRAGGED, to));
        this.editorPart.getBehaviorManager().fireOnMouseReleased(mouse(MouseEvent.MOUSE_RELEASED, to));
        paint();
    }

    private MouseEvent mouse(int id, Point2D p)
    {
        return new MouseEvent(this.editorPart, id, 0, MouseEvent.BUTTON1_DOWN_MASK, (int) Math.round(p.getX()), (int) Math.round(p.getY()),
                1, false, MouseEvent.BUTTON1);
    }

    private Point2D center(Rectangle2D bounds)
    {
        assertNotNull(bounds);
        return new Point2D.Double(bounds.getCenterX(), bounds.getCenterY());
    }

    private void paint()
    {
        BufferedImage image = new BufferedImage(900, 600, BufferedImage.TYPE_INT_ARGB);
        this.graph.draw(image.createGraphics());
    }
}
