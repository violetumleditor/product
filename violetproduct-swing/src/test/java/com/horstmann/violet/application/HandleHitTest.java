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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;

import javax.swing.JPanel;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.horstmann.violet.framework.file.GraphFile;
import com.horstmann.violet.framework.file.chooser.IFileChooserService;
import com.horstmann.violet.framework.file.chooser.JFileChooserService;
import com.horstmann.violet.framework.file.persistence.IFilePersistenceService;
import com.horstmann.violet.framework.file.persistence.XHTMLPersistenceService;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanFactory;
import com.horstmann.violet.framework.userpreferences.DefaultUserPreferencesDao;
import com.horstmann.violet.framework.userpreferences.IUserPreferencesDao;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.edge.EdgeTransitionPoint;
import com.horstmann.violet.product.diagram.abstracts.edge.ITransitionPoint;
import com.horstmann.violet.product.diagram.abstracts.node.ResizeDirection;
import com.horstmann.violet.product.diagram.abstracts.property.BentStyle;
import com.horstmann.violet.product.diagram.classes.ClassDiagramGraph;
import com.horstmann.violet.product.diagram.classes.nodes.ClassNode;
import com.horstmann.violet.product.diagram.common.BasicRectangleNode;
import com.horstmann.violet.product.diagram.common.ContainerNode;
import com.horstmann.violet.product.diagram.common.GenericEdge;
import com.horstmann.violet.workspace.editorpart.EditorPart;
import com.horstmann.violet.workspace.editorpart.behavior.BehaviorUtils;
import com.horstmann.violet.workspace.editorpart.behavior.ResizeNodeBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.SelectByClickBehavior;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * The resize handles of the selected node are grabbed all around its corners, outside the node too or under another node, and
 * the transition points a few pixels away, the closest first
 */
class HandleHitTest
{

    private IGraph graph;

    private EditorPart editorPart;

    private ContainerNode container;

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
        this.container = new ContainerNode();
        assertTrue(this.graph.addNode(this.container, new Point2D.Double(100, 100)));
        this.editorPart = new EditorPart(this.graph);
        paint();
    }

    @Test
    void shouldGrabACornerFromOutsideTheNode()
    {
        this.editorPart.getSelectionHandler().setSelectedElement(this.container);
        Point2D corner = getBottomRightCorner();

        assertEquals(ResizeDirection.SE, BehaviorUtils.findResizeDirection(this.editorPart,
                mouse(MouseEvent.MOUSE_MOVED, corner.getX() + 7, corner.getY() + 7)));
    }

    @Test
    void shouldGrabACornerUnderAnotherNode()
    {
        Point2D corner = getBottomRightCorner();
        ClassNode aClass = new ClassNode();
        assertTrue(this.graph.addNode(aClass, new Point2D.Double(corner.getX() - 30, corner.getY() - 30)));
        paint();
        this.editorPart.getSelectionHandler().setSelectedElement(this.container);

        assertEquals(ResizeDirection.SE, BehaviorUtils.findResizeDirection(this.editorPart,
                mouse(MouseEvent.MOUSE_MOVED, corner.getX() - 2, corner.getY() - 2)));
    }

    @Test
    void shouldGrabTheMiddleOfEachSide()
    {
        this.editorPart.getSelectionHandler().setSelectedElement(this.container);
        Rectangle2D b = this.container.getBounds();

        assertEquals(ResizeDirection.E, BehaviorUtils.findResizeDirection(this.editorPart,
                mouse(MouseEvent.MOUSE_MOVED, b.getMaxX() + 5, b.getCenterY())));
        assertEquals(ResizeDirection.S, BehaviorUtils.findResizeDirection(this.editorPart,
                mouse(MouseEvent.MOUSE_MOVED, b.getCenterX(), b.getMaxY() - 5)));
        assertEquals(ResizeDirection.N, BehaviorUtils.findResizeDirection(this.editorPart,
                mouse(MouseEvent.MOUSE_MOVED, b.getCenterX(), b.getMinY())));
        assertEquals(ResizeDirection.W, BehaviorUtils.findResizeDirection(this.editorPart,
                mouse(MouseEvent.MOUSE_MOVED, b.getMinX(), b.getCenterY())));
    }

    @Test
    void shouldResizeAlongOneAxisByTheMiddleOfASide()
    {
        this.editorPart.getSelectionHandler().setSelectedElement(this.container);
        Rectangle2D before = this.container.getBounds();
        ResizeNodeBehavior resize = new ResizeNodeBehavior(this.editorPart, null);

        resize.onMousePressed(mouse(MouseEvent.MOUSE_PRESSED, before.getMaxX(), before.getCenterY()));
        resize.onMouseDragged(mouse(MouseEvent.MOUSE_DRAGGED, before.getMaxX() + 60, before.getCenterY() + 30));
        resize.onMouseReleased(mouse(MouseEvent.MOUSE_RELEASED, before.getMaxX() + 60, before.getCenterY() + 30));

        Rectangle2D after = this.container.getBounds();
        assertEquals(before.getWidth() + 60, after.getWidth(), 0.01);
        assertEquals(before.getHeight(), after.getHeight(), 0.01);
        assertEquals(before.getMinX(), after.getMinX(), 0.01);
        assertEquals(before.getMinY(), after.getMinY(), 0.01);
    }

    @Test
    void shouldShowNoHandleInTheMiddleOfAShortSide()
    {
        this.container.setPreferredSize(new Rectangle2D.Double(0, 0, 200, 30));
        paint();

        Map<ResizeDirection, Rectangle2D> handles = BehaviorUtils.getResizeHandles(this.container, 1);
        assertTrue(handles.containsKey(ResizeDirection.N));
        assertTrue(handles.containsKey(ResizeDirection.S));
        assertFalse(handles.containsKey(ResizeDirection.E));
        assertFalse(handles.containsKey(ResizeDirection.W));
        // Larger on the screen, the side is long enough
        assertTrue(BehaviorUtils.getResizeHandles(this.container, 2).containsKey(ResizeDirection.E));
    }

    @Test
    void shouldResizeTheBasicRectangleByTheMiddlesOfItsSidesAndKeepItsAmberHandlesInside()
    {
        BasicRectangleNode rectangle = new BasicRectangleNode();
        assertTrue(this.graph.addNode(rectangle, new Point2D.Double(400, 300)));
        Rectangle2D b = rectangle.getBounds();

        Map<ResizeDirection, Rectangle2D> handles = BehaviorUtils.getResizeHandles(rectangle, 1);
        for (ResizeDirection side : new ResizeDirection[] { ResizeDirection.N, ResizeDirection.E, ResizeDirection.S, ResizeDirection.W })
        {
            assertTrue(handles.containsKey(side), side.name());
        }
        List<Point2D> amber = rectangle.getHandles();
        assertEquals(new Point2D.Double(b.getCenterX(), b.getMinY() + 15), amber.get(0));
        assertEquals(new Point2D.Double(b.getMaxX() - 20, b.getCenterY()), amber.get(1));
        assertEquals(new Point2D.Double(b.getCenterX(), b.getMaxY() - 15), amber.get(2));
        assertEquals(new Point2D.Double(b.getMinX() + 20, b.getCenterY()), amber.get(3));
        // Dragged from where it lies, the handle still pushes the side out by the move
        rectangle.moveHandle(1, new Point2D.Double(amber.get(1).getX() + 30, amber.get(1).getY()));
        assertEquals(b.getWidth() + 30, rectangle.getBounds().getWidth(), 0.01);
        assertEquals(new Point2D.Double(rectangle.getBounds().getMaxX() - 20, b.getCenterY()), rectangle.getHandles().get(1));
    }

    @Test
    void shouldHaveNoHandleWhenTheNodeIsNotSelected()
    {
        Point2D corner = getBottomRightCorner();

        assertNull(BehaviorUtils.findResizeDirection(this.editorPart, mouse(MouseEvent.MOUSE_MOVED, corner.getX(), corner.getY())));
    }

    @Test
    void shouldKeepTheSelectionOnAPressOnTheOuterPartOfAHandle()
    {
        IGraphToolsBar toolsBar = (IGraphToolsBar) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] { IGraphToolsBar.class },
                (proxy, method, args) -> "getSelectedTool".equals(method.getName()) ? GraphTool.SELECTION_TOOL : null);
        SelectByClickBehavior selectBehavior = new SelectByClickBehavior(this.editorPart, toolsBar);
        this.editorPart.getSelectionHandler().setSelectedElement(this.container);
        Point2D corner = getBottomRightCorner();

        selectBehavior.onMousePressed(mouse(MouseEvent.MOUSE_PRESSED, corner.getX() + 7, corner.getY() + 7));

        assertTrue(this.editorPart.getSelectionHandler().isElementAlreadySelected(this.container));
    }

    @Test
    void shouldFindTheClosestTransitionPointAFewPixelsAway()
    {
        ClassNode start = new ClassNode();
        assertTrue(this.graph.addNode(start, new Point2D.Double(400, 100)));
        ClassNode end = new ClassNode();
        assertTrue(this.graph.addNode(end, new Point2D.Double(700, 100)));
        GenericEdge edge = new GenericEdge();
        edge.setBentStyle(BentStyle.FREE);
        assertTrue(this.graph.connect(edge, start, new Point2D.Double(), end, new Point2D.Double()));
        edge.setTransitionPoints(new ITransitionPoint[] { new EdgeTransitionPoint(500, 300), new EdgeTransitionPoint(506, 300) });
        ITransitionPoint first = edge.getTransitionPoints()[0];
        ITransitionPoint second = edge.getTransitionPoints()[1];

        assertSame(second, edge.findTransitionPoint(new Point2D.Double(505, 300)));
        assertSame(first, edge.findTransitionPoint(new Point2D.Double(500, 308)));
        assertNull(edge.findTransitionPoint(new Point2D.Double(500, 312)));
    }

    private Point2D getBottomRightCorner()
    {
        return new Point2D.Double(this.container.getBounds().getMaxX(), this.container.getBounds().getMaxY());
    }

    private MouseEvent mouse(int id, double x, double y)
    {
        return new MouseEvent(new JPanel(), id, 0, MouseEvent.BUTTON1_DOWN_MASK, (int) x, (int) y, 1, false, MouseEvent.BUTTON1);
    }

    private void paint()
    {
        BufferedImage image = new BufferedImage(900, 600, BufferedImage.TYPE_INT_ARGB);
        this.graph.draw(image.createGraphics());
    }
}
