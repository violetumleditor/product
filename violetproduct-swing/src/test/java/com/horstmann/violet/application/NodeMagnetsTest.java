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

import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.List;

import javax.swing.JPanel;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.horstmann.violet.framework.file.chooser.IFileChooserService;
import com.horstmann.violet.framework.file.chooser.JFileChooserService;
import com.horstmann.violet.framework.file.persistence.IFilePersistenceService;
import com.horstmann.violet.framework.file.persistence.XHTMLPersistenceService;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanFactory;
import com.horstmann.violet.framework.userpreferences.DefaultUserPreferencesDao;
import com.horstmann.violet.framework.userpreferences.IUserPreferencesDao;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.classes.ClassDiagramGraph;
import com.horstmann.violet.product.diagram.classes.nodes.ClassNode;
import com.horstmann.violet.product.diagram.common.BasicPolygonNode;
import com.horstmann.violet.product.diagram.common.BasicRectangleNode;
import com.horstmann.violet.product.diagram.common.ContainerNode;
import com.horstmann.violet.product.diagram.common.FreeTextNode;
import com.horstmann.violet.product.diagram.sequence.LifelineNode;
import com.horstmann.violet.product.diagram.sequence.SequenceDiagramGraph;
import com.horstmann.violet.workspace.editorpart.EditorPart;
import com.horstmann.violet.product.diagram.abstracts.property.BentStyle;
import com.horstmann.violet.workspace.editorpart.behavior.DragSelectedBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.ResizeNodeBehavior;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;

/**
 * A dragged node stays on the grid, unless a magnet a few pixels away attracts it: it then leaves the grid exactly there (edges
 * and centers of the other nodes, visual center of a polygon, a vertex on the extension of a slanting side, equal gaps). Alt
 * places it freely. A resize has the same magnets for the dragged edges, plus the proportions of a node of the same shape; Ctrl
 * resizes from the center. A link with a bend whose ends are nearly aligned is a straight horizontal or vertical segment.
 */
class NodeMagnetsTest
{

    private IGraph graph;

    private EditorPart editorPart;

    private DragSelectedBehavior dragBehavior;

    private ResizeNodeBehavior resizeBehavior;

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
        createDiagram(new ClassDiagramGraph());
    }

    private void createDiagram(IGraph aGraph)
    {
        this.graph = aGraph;
        this.editorPart = new EditorPart(this.graph);
        this.editorPart.getSelectionHandler().setSelectedTool(GraphTool.SELECTION_TOOL);
        this.dragBehavior = new DragSelectedBehavior(this.editorPart, null);
        this.resizeBehavior = new ResizeNodeBehavior(this.editorPart, null);
    }

    @Test
    void shouldTakeTheProportionsOfANodeOfTheSameShapeWhenResized()
    {
        BasicPolygonNode big = new BasicPolygonNode();
        assertTrue(this.graph.addNode(big, new Point2D.Double(300, 100)));
        big.setPreferredSize(new Rectangle2D.Double(0, 0, 150, 130));
        BasicPolygonNode small = new BasicPolygonNode();
        assertTrue(this.graph.addNode(small, new Point2D.Double(100, 300)));
        small.setPreferredSize(new Rectangle2D.Double(0, 0, 100, 80));
        paint();

        // The bottom right corner brought near the proportions of the big triangle: its sides become parallel to the big one's
        resize(small, new Point2D.Double(200, 380), new Point2D.Double(222, 401), 0);

        Rectangle2D bounds = small.getBounds();
        assertEquals(new Point2D.Double(100, 300), small.getLocation());
        assertEquals(122, bounds.getWidth(), 1e-9);
        assertEquals(150.0 / 130.0, bounds.getWidth() / bounds.getHeight(), 1e-6);
    }

    @Test
    void shouldCenterTwoSimilarTrianglesOnTheirInscribedCircles()
    {
        BasicPolygonNode big = new BasicPolygonNode();
        assertTrue(this.graph.addNode(big, new Point2D.Double(303, 101)));
        big.setPreferredSize(new Rectangle2D.Double(0, 0, 150, 130));
        BasicPolygonNode small = new BasicPolygonNode();
        assertTrue(this.graph.addNode(small, new Point2D.Double(100, 300)));
        small.setPreferredSize(new Rectangle2D.Double(0, 0, 90, 78));
        paint();

        // Brought a pixel off: the centers of their inscribed circles meet, so the margin is the same on the three sides
        Point2D target = getIncenter(big);
        Point2D current = getIncenter(small);
        drag(small, Math.round(target.getX() - current.getX()) + 1, Math.round(target.getY() - current.getY()) + 1, 0);

        Point2D reached = getIncenter(small);
        assertEquals(target.getX(), reached.getX(), 1e-6);
        assertEquals(target.getY(), reached.getY(), 1e-6);
    }

    /**
     * @return the center of the circle inscribed in the triangle of the node (its corner up, stretched to its bounds)
     */
    private Point2D getIncenter(INode node)
    {
        Rectangle2D b = node.getBounds();
        Point2D top = new Point2D.Double(b.getCenterX(), b.getMinY());
        Point2D right = new Point2D.Double(b.getMaxX(), b.getMaxY());
        Point2D left = new Point2D.Double(b.getMinX(), b.getMaxY());
        double a = right.distance(left), c = top.distance(left), d = top.distance(right), sum = a + c + d;
        return new Point2D.Double((a * top.getX() + c * right.getX() + d * left.getX()) / sum,
                (a * top.getY() + c * right.getY() + d * left.getY()) / sum);
    }

    @Test
    void shouldResizeFromTheCenterWithCtrl()
    {
        BasicRectangleNode rectangle = new BasicRectangleNode();
        assertTrue(this.graph.addNode(rectangle, new Point2D.Double(100, 100)));
        assertEquals(new Rectangle2D.Double(100, 100, 120, 60), rectangle.getBounds());
        paint();

        resize(rectangle, new Point2D.Double(220, 160), new Point2D.Double(240, 170), InputEvent.CTRL_DOWN_MASK);

        assertEquals(new Rectangle2D.Double(80, 90, 160, 80), rectangle.getBounds());
    }

    @Test
    void shouldDrawNearlyAlignedBentLinksStraight()
    {
        List<Point2D> vertical = BentStyle.HV.getPath(new Point2D.Double(100, 100), new Point2D.Double(104, 200));
        assertEquals(List.of(new Point2D.Double(100, 100), new Point2D.Double(100, 200)), vertical);
        List<Point2D> horizontal = BentStyle.VH.getPath(new Point2D.Double(100, 100), new Point2D.Double(200, 103));
        assertEquals(List.of(new Point2D.Double(100, 100), new Point2D.Double(200, 100)), horizontal);
        List<Point2D> horizontalHV = BentStyle.HV.getPath(new Point2D.Double(100, 100), new Point2D.Double(200, 103));
        assertEquals(List.of(new Point2D.Double(100, 103), new Point2D.Double(200, 103)), horizontalHV);
        // Far enough apart: the bend as before
        assertEquals(3, BentStyle.HV.getPath(new Point2D.Double(100, 100), new Point2D.Double(130, 200)).size());
    }

    @Test
    void shouldCenterAFreeTextOnTheVisualCenterOfATriangle()
    {
        BasicPolygonNode triangle = new BasicPolygonNode();
        assertTrue(this.graph.addNode(triangle, new Point2D.Double(303, 100)));
        triangle.setPreferredSize(new Rectangle2D.Double(0, 0, 120, 90));
        assertEquals(new Rectangle2D.Double(303, 100, 120, 90), triangle.getBounds());
        FreeTextNode text = new FreeTextNode();
        assertTrue(this.graph.addNode(text, new Point2D.Double(600, 400)));
        paint();

        // Its center brought near the centroid of the corners (363, 160), off the grid and lower than the middle of the frame
        Rectangle2D bounds = text.getBounds();
        double dx = 364 - bounds.getCenterX();
        double dy = 160.4 - bounds.getCenterY();
        drag(text, Math.round(dx), Math.round(dy), 0);

        assertEquals(363, text.getBounds().getCenterX(), 1e-9);
        assertEquals(160, text.getBounds().getCenterY(), 1e-9);
    }

    @Test
    void shouldPutAVertexOnTheExtensionOfASlantingSide()
    {
        // A trapezoid: top from 120 to 200, bottom from 100 to 220
        BasicRectangleNode base = new BasicRectangleNode();
        assertTrue(this.graph.addNode(base, new Point2D.Double(100, 300)));
        base.moveHandle(4, new Point2D.Double(140, 300));
        base.moveHandle(5, new Point2D.Double(180, 300));
        assertEquals(new Rectangle2D.Double(100, 300, 120, 60), base.getBounds());
        // A triangle 70 wide above it: centered, its bottom left corner (125, y) goes on the left side of the trapezoid extended
        // upwards, at y = 285, so it lies at (125, 245)
        BasicPolygonNode slice = new BasicPolygonNode();
        assertTrue(this.graph.addNode(slice, new Point2D.Double(130, 250)));
        slice.setPreferredSize(new Rectangle2D.Double(0, 0, 70, 40));
        paint();

        drag(slice, -4, -3, 0);

        assertEquals(new Point2D.Double(125, 245), slice.getLocation());
    }

    @Test
    void shouldRepeatTheGapBetweenTwoNodes()
    {
        ClassNode a = new ClassNode();
        assertTrue(this.graph.addNode(a, new Point2D.Double(100, 100)));
        ClassNode b = new ClassNode();
        assertTrue(this.graph.addNode(b, new Point2D.Double(a.getBounds().getMaxX() + 103, 100)));
        ClassNode c = new ClassNode();
        assertTrue(this.graph.addNode(c, new Point2D.Double(b.getBounds().getMaxX() + 100, 100)));
        paint();

        // 4 px beyond the gap of 103 px between a and b: the grid would put it 7 px beyond
        drag(c, 7, 0, 0);

        assertEquals(b.getBounds().getMaxX() + 103, c.getLocation().getX(), 1e-9);
        assertEquals(100, c.getLocation().getY(), 1e-9);
    }

    @Test
    void shouldStayOnTheGridFarFromTheOtherNodes()
    {
        BasicPolygonNode triangle = new BasicPolygonNode();
        assertTrue(this.graph.addNode(triangle, new Point2D.Double(300, 100)));
        triangle.setPreferredSize(new Rectangle2D.Double(0, 0, 77, 53));
        FreeTextNode text = new FreeTextNode();
        assertTrue(this.graph.addNode(text, new Point2D.Double(600, 400)));
        paint();

        drag(text, 33, 27, 0);

        assertEquals(new Point2D.Double(630, 430), text.getLocation());
    }

    @Test
    void shouldPlaceFreelyWithAlt()
    {
        BasicPolygonNode triangle = new BasicPolygonNode();
        assertTrue(this.graph.addNode(triangle, new Point2D.Double(300, 100)));
        FreeTextNode text = new FreeTextNode();
        assertTrue(this.graph.addNode(text, new Point2D.Double(600, 400)));
        paint();

        drag(text, 33, 27, InputEvent.ALT_DOWN_MASK);

        assertEquals(new Point2D.Double(633, 427), text.getLocation());
    }

    @Test
    void shouldDragANodeToThePixelAwayFromTheGrid()
    {
        ClassNode node = new ClassNode();
        assertTrue(this.graph.addNode(node, new Point2D.Double(100, 100)));
        paint();

        drag(node, 35, 26, 0);

        assertEquals(new Point2D.Double(135, 126), node.getLocation());
    }

    @Test
    void shouldPutADraggedNodeOnTheGridWhenNear()
    {
        ClassNode node = new ClassNode();
        assertTrue(this.graph.addNode(node, new Point2D.Double(100, 100)));
        paint();

        drag(node, 32, 48, 0);

        assertEquals(new Point2D.Double(130, 150), node.getLocation());
    }

    @Test
    void shouldKeepALifelineOnTheGridWhenAMagnetAttractsIt()
    {
        createDiagram(new SequenceDiagramGraph());
        FreeTextNode text = new FreeTextNode();
        assertTrue(this.graph.addNode(text, new Point2D.Double(200, 300)));
        text.setLocation(new Point2D.Double(203, 300));
        LifelineNode lifeline = new LifelineNode();
        assertTrue(this.graph.addNode(lifeline, new Point2D.Double(300, 0)));
        paint();

        // 2 px from the left edge of the text, but a lifeline keeps its bounds on the grid: the grid, not the magnet
        drag(lifeline, -95, 0, 0);

        assertEquals(0, lifeline.getLocation().getX() % 10, 1e-9);
        assertEquals(lifeline.getBounds().getMinX(), lifeline.getLocation().getX(), 1e-9);
    }

    @Test
    void shouldKeepATextCenteredInAGroupingAreaWhenTheAreaIsDragged()
    {
        ContainerNode area = new ContainerNode();
        assertTrue(this.graph.addNode(area, new Point2D.Double(100, 100)));
        area.setPreferredSize(new Rectangle2D.Double(0, 0, 200, 150));
        FreeTextNode text = new FreeTextNode();
        assertTrue(this.graph.addNode(text, new Point2D.Double(160, 160)));
        // Centered by a magnet: off the grid
        text.setLocation(new Point2D.Double(163.5, 157.25));
        paint();
        Point2D textFromArea = new Point2D.Double(text.getLocation().getX() - area.getLocation().getX(),
                text.getLocation().getY() - area.getLocation().getY());

        // Pressed near the top left corner of the area, far from the text, and dragged far from every other node
        this.editorPart.getSelectionHandler().setSelectedElement(area);
        Point2D start = new Point2D.Double(110, 140);
        Point2D end = new Point2D.Double(start.getX() + 333, start.getY() + 227);
        send(MouseEvent.MOUSE_PRESSED, start, 0);
        send(MouseEvent.MOUSE_DRAGGED, new Point2D.Double(start.getX() + 100, start.getY() + 100), 0);
        paint();
        send(MouseEvent.MOUSE_DRAGGED, end, 0);
        paint();
        send(MouseEvent.MOUSE_RELEASED, end, 0);
        paint();

        // The area on the grid, the text where it was in it
        assertEquals(new Point2D.Double(430, 330), area.getLocation());
        assertEquals(area.getLocation().getX() + textFromArea.getX(), text.getLocation().getX(), 1e-9);
        assertEquals(area.getLocation().getY() + textFromArea.getY(), text.getLocation().getY(), 1e-9);
    }

    private void resize(INode node, Point2D handle, Point2D target, int modifiers)
    {
        this.editorPart.getSelectionHandler().setSelectedElement(node);
        sendResize(MouseEvent.MOUSE_PRESSED, handle, 0);
        sendResize(MouseEvent.MOUSE_DRAGGED, new Point2D.Double((handle.getX() + target.getX()) / 2, (handle.getY() + target.getY()) / 2),
                modifiers);
        sendResize(MouseEvent.MOUSE_DRAGGED, target, modifiers);
        sendResize(MouseEvent.MOUSE_RELEASED, target, modifiers);
        paint();
    }

    private void sendResize(int id, Point2D graphPoint, int modifiers)
    {
        Point2D p = this.editorPart.toComponentPoint(graphPoint);
        MouseEvent event = new MouseEvent(new JPanel(), id, 0, MouseEvent.BUTTON1_DOWN_MASK | modifiers, (int) Math.round(p.getX()),
                (int) Math.round(p.getY()), 1, false, MouseEvent.BUTTON1);
        switch (id)
        {
        case MouseEvent.MOUSE_PRESSED:
            this.resizeBehavior.onMousePressed(event);
            break;
        case MouseEvent.MOUSE_DRAGGED:
            this.resizeBehavior.onMouseDragged(event);
            break;
        default:
            this.resizeBehavior.onMouseReleased(event);
        }
    }

    private void drag(INode node, long dx, long dy, int modifiers)
    {
        Rectangle2D bounds = node.getBounds();
        Point2D start = new Point2D.Double(Math.round(bounds.getCenterX()), Math.round(bounds.getCenterY()));
        Point2D end = new Point2D.Double(start.getX() + dx, start.getY() + dy);
        send(MouseEvent.MOUSE_PRESSED, start, 0);
        send(MouseEvent.MOUSE_DRAGGED, new Point2D.Double((start.getX() + end.getX()) / 2, (start.getY() + end.getY()) / 2), modifiers);
        paint();
        send(MouseEvent.MOUSE_DRAGGED, end, modifiers);
        paint();
        send(MouseEvent.MOUSE_RELEASED, end, modifiers);
        paint();
    }

    private void send(int id, Point2D graphPoint, int modifiers)
    {
        Point2D p = this.editorPart.toComponentPoint(graphPoint);
        MouseEvent event = new MouseEvent(new JPanel(), id, 0, MouseEvent.BUTTON1_DOWN_MASK | modifiers, (int) Math.round(p.getX()),
                (int) Math.round(p.getY()), 1, false, MouseEvent.BUTTON1);
        switch (id)
        {
        case MouseEvent.MOUSE_PRESSED:
            this.dragBehavior.onMousePressed(event);
            break;
        case MouseEvent.MOUSE_DRAGGED:
            this.dragBehavior.onMouseDragged(event);
            break;
        default:
            this.dragBehavior.onMouseReleased(event);
        }
    }

    private void paint()
    {
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        this.graph.draw(image.createGraphics());
    }
}
