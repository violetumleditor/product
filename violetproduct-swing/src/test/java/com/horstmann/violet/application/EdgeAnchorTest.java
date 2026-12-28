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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Proxy;
import java.util.List;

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
import com.horstmann.violet.product.diagram.abstracts.Direction;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.edge.EdgeAnchor;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.edge.SegmentedLineEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.property.BentStyle;
import com.horstmann.violet.product.diagram.classes.ClassDiagramGraph;
import com.horstmann.violet.product.diagram.classes.nodes.ClassNode;
import com.horstmann.violet.product.diagram.common.GenericEdge;
import com.horstmann.violet.workspace.editorpart.EditorPart;
import com.horstmann.violet.workspace.editorpart.behavior.ReconnectEdgeBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.UndoRedoCompoundBehavior;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * The end of an edge dragged along the border of its own node is attached there, the rest of the path staying automatic; the
 * automatic end comes back by itself while the other node doesn't reach beyond that side
 */
@ExtendWith(OnEventDispatchThread.class)
class EdgeAnchorTest
{

    private IGraph graph;

    private EditorPart editorPart;

    private UndoRedoCompoundBehavior undoRedo;

    private ClassNode start;

    private ClassNode end;

    private GenericEdge edge;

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
        GraphFile graphFile = new GraphFile(ClassDiagramGraph.class);
        this.graph = graphFile.getGraph();
        this.start = new ClassNode();
        assertTrue(this.graph.addNode(this.start, new Point2D.Double(100, 300)));
        this.end = new ClassNode();
        assertTrue(this.graph.addNode(this.end, new Point2D.Double(500, 100)));
        this.edge = new GenericEdge();
        this.edge.setBentStyle(BentStyle.AUTO);
        assertTrue(this.graph.connect(this.edge, this.start, new Point2D.Double(), this.end, new Point2D.Double()));
        this.editorPart = new EditorPart(this.graph);
        this.editorPart.setSize(900, 600);
        this.editorPart.getSelectionHandler().setSelectedTool(GraphTool.SELECTION_TOOL);
        this.undoRedo = new UndoRedoCompoundBehavior(this.editorPart);
        IGraphToolsBar toolsBar = (IGraphToolsBar) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] { IGraphToolsBar.class },
                (proxy, method, args) -> "getSelectedTool".equals(method.getName()) ? GraphTool.SELECTION_TOOL : null);
        this.editorPart.getBehaviorManager().addBehavior(new ReconnectEdgeBehavior(this.editorPart, toolsBar));
        this.editorPart.getBehaviorManager().addBehavior(this.undoRedo);
        this.editorPart.getSelectionHandler().setSelectedElement(this.edge);
        paint();
    }

    @Test
    void shouldAttachTheEndWhereItIsDroppedAlongTheBorderOfItsNode()
    {
        Rectangle2D bounds = getBoundsOnGraph(this.start);
        Point2D drop = new Point2D.Double(bounds.getMinX() + 20, bounds.getMinY() + 2);

        dragStartTo(drop);

        EdgeAnchor anchor = this.edge.getStartAnchor();
        assertNotNull(anchor);
        assertEquals(Direction.NORTH, anchor.side());
        List<Point2D> points = this.edge.getPoints();
        assertEquals(bounds.getMinX() + 20, points.get(0).getX(), 0.01, "at the drop point: " + points);
        assertEquals(bounds.getMinY(), points.get(0).getY(), 2, "on the top side: " + points);
        assertEquals(points.get(0).getX(), points.get(1).getX(), 0.01, "leaves the top side upwards: " + points);
        assertTrue(points.get(1).getY() < points.get(0).getY(), "leaves the top side upwards: " + points);
        assertStraightSegments(points);
        assertTrue(this.graph.getAllEdges().contains(this.edge), "the same edge, not a copy");
    }

    @Test
    void shouldGiveTheAutomaticEndBackWhileTheOtherNodeDoesNotReachBeyondTheSide()
    {
        List<Point2D> automaticBelow = pointsWithEndAt(new Point2D.Double(500, 500));
        dragStartTo(new Point2D.Double(getBoundsOnGraph(this.start).getMinX() + 20, getBoundsOnGraph(this.start).getMinY()));
        List<Point2D> anchored = this.edge.getPoints();

        moveEnd(new Point2D.Double(500, 500));
        assertNull(this.edge.getActiveAnchor(this.start), "the top side doesn't face a node below");
        assertNotNull(this.edge.getStartAnchor(), "still kept for later");
        assertEquals(automaticBelow, this.edge.getPoints());

        moveEnd(new Point2D.Double(500, 100));
        assertNotNull(this.edge.getActiveAnchor(this.start), "back as soon as the side faces the other node again");
        assertEquals(anchored, this.edge.getPoints());
    }

    @Test
    void shouldRefuseASideThatDoesNotFaceTheOtherNode()
    {
        Rectangle2D bounds = getBoundsOnGraph(this.start);

        dragStartTo(new Point2D.Double(bounds.getMinX() + 20, bounds.getMaxY()));

        assertNull(this.edge.getStartAnchor(), "the other node is above: nothing to attach at the bottom");
    }

    @Test
    void shouldUndoTheAttachmentInOneStep()
    {
        List<Point2D> before = this.edge.getPoints();
        dragStartTo(new Point2D.Double(getBoundsOnGraph(this.start).getMinX() + 20, getBoundsOnGraph(this.start).getMinY()));
        assertNotNull(this.edge.getStartAnchor());

        this.undoRedo.undo();
        paint();
        assertNull(this.edge.getStartAnchor());
        assertEquals(before, this.edge.getPoints());

        this.undoRedo.redo();
        paint();
        assertNotNull(this.edge.getStartAnchor());
    }

    @Test
    void shouldSaveTheAttachmentPoint() throws Exception
    {
        dragStartTo(new Point2D.Double(getBoundsOnGraph(this.start).getMinX() + 20, getBoundsOnGraph(this.start).getMinY()));
        List<Point2D> anchored = this.edge.getPoints();

        IGraph reloaded = reload();

        SegmentedLineEdge reloadedEdge = (SegmentedLineEdge) reloaded.getAllEdges().iterator().next();
        assertEquals(this.edge.getStartAnchor(), reloadedEdge.getStartAnchor());
        assertNull(reloadedEdge.getEndAnchor());
        assertEquals(anchored, reloadedEdge.getPoints());
    }

    @Test
    void shouldForgetTheAttachmentPointWhenTheEndGoesToAnotherNode()
    {
        dragStartTo(new Point2D.Double(getBoundsOnGraph(this.start).getMinX() + 20, getBoundsOnGraph(this.start).getMinY()));
        ClassNode other = new ClassNode();
        assertTrue(this.graph.addNode(other, new Point2D.Double(100, 500)));
        paint();

        dragStartTo(new Point2D.Double(getBoundsOnGraph(other).getCenterX(), getBoundsOnGraph(other).getCenterY()));

        IEdge newEdge = this.graph.getAllEdges().iterator().next();
        assertEquals(other, newEdge.getStartNode());
        assertNull(((SegmentedLineEdge) newEdge).getStartAnchor());
    }

    private List<Point2D> pointsWithEndAt(Point2D location)
    {
        Point2D former = this.end.getLocation();
        moveEnd(location);
        List<Point2D> points = this.edge.getPoints();
        moveEnd(former);
        return points;
    }

    private void moveEnd(Point2D location)
    {
        this.end.setLocation(location);
        paint();
    }

    private void dragStartTo(Point2D to)
    {
        Point2D from = this.edge.getConnectionPoints().getP1();
        this.editorPart.getBehaviorManager().fireOnMousePressed(mouse(MouseEvent.MOUSE_PRESSED, from));
        this.editorPart.getBehaviorManager().fireOnMouseDragged(mouse(MouseEvent.MOUSE_DRAGGED,
                new Point2D.Double((from.getX() + to.getX()) / 2, (from.getY() + to.getY()) / 2)));
        this.editorPart.getBehaviorManager().fireOnMouseDragged(mouse(MouseEvent.MOUSE_DRAGGED, to));
        this.editorPart.getBehaviorManager().fireOnMouseReleased(mouse(MouseEvent.MOUSE_RELEASED, to));
        paint();
    }

    private Rectangle2D getBoundsOnGraph(INode node)
    {
        Point2D location = node.getLocationOnGraph();
        Rectangle2D bounds = node.getBounds();
        return new Rectangle2D.Double(location.getX(), location.getY(), bounds.getWidth(), bounds.getHeight());
    }

    private IGraph reload() throws Exception
    {
        IFilePersistenceService persistenceService = new XHTMLPersistenceService(false);
        BeanInjector.getInjector().inject(persistenceService);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        persistenceService.write(this.graph, out);
        return persistenceService.read(new ByteArrayInputStream(out.toByteArray()));
    }

    private void assertStraightSegments(List<Point2D> points)
    {
        for (int i = 1; i < points.size(); i++)
        {
            double dx = Math.abs(points.get(i).getX() - points.get(i - 1).getX());
            double dy = Math.abs(points.get(i).getY() - points.get(i - 1).getY());
            assertTrue(dx < 0.01 || dy < 0.01, "horizontal or vertical: " + points);
        }
    }

    private MouseEvent mouse(int id, Point2D pointOnGraph)
    {
        Point2D p = this.editorPart.toComponentPoint(pointOnGraph);
        return new MouseEvent(this.editorPart, id, 0, MouseEvent.BUTTON1_DOWN_MASK, (int) Math.round(p.getX()), (int) Math.round(p.getY()),
                1, false, MouseEvent.BUTTON1);
    }

    private void paint()
    {
        BufferedImage image = new BufferedImage(900, 600, BufferedImage.TYPE_INT_ARGB);
        this.graph.draw(image.createGraphics());
    }
}
