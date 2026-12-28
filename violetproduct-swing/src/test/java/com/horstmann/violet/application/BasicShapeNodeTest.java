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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Point;
import java.awt.Shape;
import java.awt.event.MouseEvent;
import java.awt.geom.PathIterator;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.beans.PropertyDescriptor;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.horstmann.violet.framework.file.GraphFile;
import com.horstmann.violet.framework.file.chooser.IFileChooserService;
import com.horstmann.violet.framework.file.chooser.JFileChooserService;
import com.horstmann.violet.framework.file.persistence.IFilePersistenceService;
import com.horstmann.violet.framework.file.persistence.XHTMLPersistenceService;
import com.horstmann.violet.framework.file.persistence.XMLPersistenceService;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanFactory;
import com.horstmann.violet.framework.theme.FlatLightTheme;
import com.horstmann.violet.framework.theme.ITheme;
import com.horstmann.violet.framework.theme.ThemeManager;
import com.horstmann.violet.framework.userpreferences.DefaultUserPreferencesDao;
import com.horstmann.violet.framework.userpreferences.IUserPreferencesDao;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.property.AngleStyle;
import com.horstmann.violet.product.diagram.abstracts.property.LineStyle;
import com.horstmann.violet.product.diagram.activity.ActivityDiagramGraph;
import com.horstmann.violet.product.diagram.bpmn.ProcessDiagramGraph;
import com.horstmann.violet.product.diagram.classes.ClassDiagramGraph;
import com.horstmann.violet.product.diagram.classes.nodes.ClassNode;
import com.horstmann.violet.product.diagram.common.AbstractBasicShapeNode;
import com.horstmann.violet.product.diagram.common.BasicArrowNode;
import com.horstmann.violet.product.diagram.common.BasicArrowNodeBeanInfo;
import com.horstmann.violet.product.diagram.common.BasicEllipseNode;
import com.horstmann.violet.product.diagram.common.BasicPolygonNode;
import com.horstmann.violet.product.diagram.common.BasicRectangleNode;
import com.horstmann.violet.product.diagram.common.GenericEdge;
import com.horstmann.violet.product.diagram.free.FreeDiagramGraph;
import com.horstmann.violet.product.diagram.object.ObjectDiagramGraph;
import com.horstmann.violet.product.diagram.sequence.SequenceDiagramGraph;
import com.horstmann.violet.product.diagram.state.StateDiagramGraph;
import com.horstmann.violet.product.diagram.usecase.UseCaseDiagramGraph;
import com.horstmann.violet.workspace.Workspace;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.behavior.EditTextInPlaceBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.UndoRedoCompoundBehavior;

/**
 * The basic shapes of the common tools (rectangle, polygon, circle, big arrow), in a real workspace
 */
@ExtendWith(OnEventDispatchThread.class)
class BasicShapeNodeTest
{
    private Workspace workspace;
    private IEditorPart editorPart;
    private IGraph graph;

    @BeforeAll
    static void registerBeans()
    {
        // Without depending on another test run before
        final ITheme theme = new FlatLightTheme();
        new ThemeManager()
        {
            @Override
            public ITheme getTheme()
            {
                return theme;
            }
        };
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
        this.workspace = new Workspace(new GraphFile(ClassDiagramGraph.class));
        this.editorPart = this.workspace.getEditorPart();
        this.editorPart.getSwingComponent().setSize(900, 600);
        this.graph = this.editorPart.getGraph();
    }

    @Test
    void shouldBeCommonToolsOfEveryDiagram()
    {
        for (IGraph aGraph : Arrays.asList(new ClassDiagramGraph(), new SequenceDiagramGraph(), new ActivityDiagramGraph(),
                new StateDiagramGraph(), new ObjectDiagramGraph(), new UseCaseDiagramGraph(), new ProcessDiagramGraph(),
                new FreeDiagramGraph()))
        {
            List<Class<?>> classes = aGraph.getNodePrototypes().stream().map(Object::getClass).collect(Collectors.toList());
            for (Class<?> aClass : List.of(BasicRectangleNode.class, BasicPolygonNode.class, BasicEllipseNode.class,
                    BasicArrowNode.class))
            {
                assertTrue(classes.contains(aClass), aGraph.getClass().getSimpleName() + " " + aClass.getSimpleName());
            }
        }
        assertEquals(4, this.workspace.getSideBar().getGraphToolsBar().getNodeTools().stream()
                .filter(t -> t.getNodeOrEdge() instanceof AbstractBasicShapeNode).count());
    }

    @Test
    void shouldAlwaysGoOnTheGraphAndOnlyTakeGenericEdges()
    {
        ClassNode aClass = new ClassNode();
        assertTrue(this.graph.addNode(aClass, new Point2D.Double(100, 100)));
        BasicRectangleNode rectangle = new BasicRectangleNode();
        assertTrue(this.graph.addNode(rectangle, new Point2D.Double(110, 110)));
        assertNull(rectangle.getParent());
        assertTrue(this.graph.getEdgePrototypes(rectangle, aClass).stream().allMatch(GenericEdge.class::isInstance));
    }

    @Test
    void shouldCenterABoldTitleAndGrowToHoldIt()
    {
        BasicRectangleNode rectangle = new BasicRectangleNode();
        assertTrue(this.graph.addNode(rectangle, new Point2D.Double(100, 100)));
        assertTrue(rectangle.getText().isBold());
        assertEquals(14, rectangle.getText().getSize());

        rectangle.getText().setText("Préparer la commande du client");
        Rectangle2D bounds = rectangle.getBounds();
        Rectangle2D text = rectangle.getLabelBounds(AbstractBasicShapeNode.TEXT);
        assertEquals(bounds.getCenterX(), text.getCenterX(), 1);
        assertEquals(bounds.getCenterY(), text.getCenterY(), 1);
        assertTrue(bounds.getWidth() >= text.getWidth() + 12, bounds + " " + text);
    }

    @Test
    void shouldDragTheTextOnlyOnceTheShapeIsSelected()
    {
        BasicRectangleNode rectangle = new BasicRectangleNode();
        assertTrue(this.graph.addNode(rectangle, new Point2D.Double(200, 200)));
        rectangle.getText().setText("Etape");
        Rectangle2D text = rectangle.getLabelBounds(AbstractBasicShapeNode.TEXT);
        Point2D onText = new Point2D.Double(text.getCenterX(), text.getCenterY());

        // Not selected: the shape moves
        drag(onText, new Point2D.Double(onText.getX() + 100, onText.getY()));
        assertEquals(new Point2D.Double(300, 200), rectangle.getLocation());
        assertNull(rectangle.getTextOffset());

        // Selected: the text moves, then comes back home when released near it
        text = rectangle.getLabelBounds(AbstractBasicShapeNode.TEXT);
        onText = new Point2D.Double(text.getCenterX(), text.getCenterY());
        drag(onText, new Point2D.Double(onText.getX(), onText.getY() + 80));
        assertEquals(new Point2D.Double(300, 200), rectangle.getLocation());
        assertNotNull(rectangle.getTextOffset());
        assertEquals(80, rectangle.getTextOffset().getY(), 10);
        assertSame(rectangle, this.graph.findNode(new Point2D.Double(onText.getX(), onText.getY() + 80)));

        getUndoRedo().undo();
        assertNull(rectangle.getTextOffset());
    }

    @Test
    void shouldPushAndPullTheSidesOfTheRectangleAndLeanThem()
    {
        BasicRectangleNode rectangle = new BasicRectangleNode();
        assertTrue(this.graph.addNode(rectangle, new Point2D.Double(200, 200)));
        assertEquals(new Rectangle2D.Double(200, 200, 120, 60), rectangle.getBounds());
        assertEquals(4, countCorners(rectangle.getShape()));

        // The right side pushed out into a point (its handle lies 20 px inside): wider by that side, its point on the bounds
        rectangle.moveHandle(1, new Point2D.Double(330, 230));
        assertEquals(new Rectangle2D.Double(200, 200, 150, 60), rectangle.getBounds());
        assertEquals(5, countCorners(rectangle.getShape()));
        assertTrue(rectangle.getShape().contains(new Point2D.Double(348, 230)));
        assertTrue(!rectangle.getShape().contains(new Point2D.Double(348, 202)));

        // The top side pushed out: the shape grows upward, its bottom stays
        rectangle.moveHandle(0, new Point2D.Double(270, 200));
        assertEquals(new Rectangle2D.Double(200, 180, 150, 80), rectangle.getBounds());

        // The left side pulled in: a hollow, the bounds stay
        rectangle.moveHandle(3, new Point2D.Double(250, 230));
        assertEquals(new Rectangle2D.Double(200, 180, 150, 80), rectangle.getBounds());
        assertTrue(!rectangle.getShape().contains(new Point2D.Double(215, 230)));

        // Its top corners slide sideways, by sliding handles on the top side near them: both to the right, a parallelogram
        BasicRectangleNode parallelogram = new BasicRectangleNode();
        assertTrue(this.graph.addNode(parallelogram, new Point2D.Double(500, 200)));
        assertEquals(new Point2D.Double(520, 200), parallelogram.getHandles().get(4));
        assertEquals(new Point2D.Double(600, 200), parallelogram.getHandles().get(5));
        assertEquals(0.0, parallelogram.getHandleSlideDirection(4));
        // The handles of the sides slide across them: up and down for the top and bottom ones, sideways for the others
        assertEquals(90.0, parallelogram.getHandleSlideDirection(0));
        assertEquals(0.0, parallelogram.getHandleSlideDirection(1));
        assertEquals(90.0, parallelogram.getHandleSlideDirection(2));
        assertEquals(0.0, parallelogram.getHandleSlideDirection(3));
        parallelogram.moveHandle(4, new Point2D.Double(540, 200));
        parallelogram.moveHandle(5, new Point2D.Double(620, 200));
        assertEquals(new Rectangle2D.Double(500, 200, 140, 60), parallelogram.getBounds());
        assertTrue(!parallelogram.getShape().contains(new Point2D.Double(503, 202)));
        assertTrue(parallelogram.getShape().contains(new Point2D.Double(503, 258)));
        assertTrue(parallelogram.getShape().contains(new Point2D.Double(637, 202)));
        assertTrue(!parallelogram.getShape().contains(new Point2D.Double(637, 258)));
        assertEquals(new Point2D.Double(620, 200), parallelogram.getHandles().get(5));

        // Each its own way: a trapezoid, narrower at the top, its frame unchanged
        BasicRectangleNode trapezoid = new BasicRectangleNode();
        assertTrue(this.graph.addNode(trapezoid, new Point2D.Double(500, 400)));
        trapezoid.moveHandle(4, new Point2D.Double(540, 400));
        trapezoid.moveHandle(5, new Point2D.Double(580, 400));
        assertEquals(new Rectangle2D.Double(500, 400, 120, 60), trapezoid.getBounds());
        assertTrue(!trapezoid.getShape().contains(new Point2D.Double(503, 402)));
        assertTrue(!trapezoid.getShape().contains(new Point2D.Double(617, 402)));
        assertTrue(trapezoid.getShape().contains(new Point2D.Double(503, 458)));
        assertTrue(trapezoid.getShape().contains(new Point2D.Double(617, 458)));

        // Leaning outward at the top: the frame grows by that side, the bottom corner stays
        trapezoid.moveHandle(4, new Point2D.Double(500, 400));
        assertEquals(new Rectangle2D.Double(480, 400, 140, 60), trapezoid.getBounds());
        assertTrue(trapezoid.getShape().contains(new Point2D.Double(483, 402)));
        assertTrue(!trapezoid.getShape().contains(new Point2D.Double(483, 458)));
    }

    @Test
    void shouldDragASideHandleLyingUponTheText()
    {
        BasicRectangleNode rectangle = new BasicRectangleNode();
        assertTrue(this.graph.addNode(rectangle, new Point2D.Double(200, 200)));
        rectangle.setPreferredSize(new Rectangle2D.Double(0, 0, 200, 120));
        rectangle.getText().setText("Etape");
        // The top side pulled in: its handle, 20 px below the middle of the side, lies in the middle of the text
        rectangle.moveHandle(0, new Point2D.Double(300, 260));
        this.editorPart.getSelectionHandler().setSelectedElement(rectangle);
        Rectangle2D text = rectangle.getLabelBounds(AbstractBasicShapeNode.TEXT);
        Point2D topHandle = rectangle.getHandles().get(0);
        assertTrue(text.contains(topHandle), text + " " + topHandle);
        String before = rectangle.getHandlePositions();

        drag(topHandle, new Point2D.Double(topHandle.getX(), topHandle.getY() - 40));

        assertNotEquals(before, rectangle.getHandlePositions());
        assertNull(rectangle.getTextOffset());

        // A double click on a handle lying upon the text doesn't open the editing of the text, which would cover the handles
        EditTextInPlaceBehavior textEditing = this.editorPart.getBehaviorManager().getBehaviors(EditTextInPlaceBehavior.class).get(0);
        rectangle.moveHandle(0, new Point2D.Double(300, 260));
        Point2D handle = rectangle.getHandles().get(0);
        assertTrue(rectangle.getLabelBounds(AbstractBasicShapeNode.TEXT).contains(handle), handle.toString());
        Point onHandle = toComponent(handle);
        for (int clickCount = 1; clickCount <= 2; clickCount++)
        {
            send(MouseEvent.MOUSE_PRESSED, onHandle.x, onHandle.y, clickCount);
            send(MouseEvent.MOUSE_RELEASED, onHandle.x, onHandle.y, clickCount);
            send(MouseEvent.MOUSE_CLICKED, onHandle.x, onHandle.y, clickCount);
        }
        assertFalse(textEditing.isEditing());
        assertSame(rectangle, this.editorPart.getSelectionHandler().getSelectedElements().get(0));

        // While its text is edited in place, the handles hide, as the rotation handle: a press there reaches the text
        assertTrue(textEditing.startEditing(new Point2D.Double(text.getCenterX(), text.getCenterY())));
        String positions = rectangle.getHandlePositions();
        drag(handle, new Point2D.Double(handle.getX(), handle.getY() - 40));
        assertEquals(positions, rectangle.getHandlePositions());
    }

    @Test
    void shouldUndoASidePushedOutWithItsBounds()
    {
        BasicRectangleNode rectangle = new BasicRectangleNode();
        assertTrue(this.graph.addNode(rectangle, new Point2D.Double(200, 200)));
        this.editorPart.getSelectionHandler().setSelectedElement(rectangle);
        Point2D topHandle = rectangle.getHandles().get(0);
        drag(topHandle, new Point2D.Double(topHandle.getX(), topHandle.getY() - 40));
        assertEquals(new Rectangle2D.Double(200, 160, 120, 100), rectangle.getBounds());

        getUndoRedo().undo();
        assertEquals(new Rectangle2D.Double(200, 200, 120, 60), rectangle.getBounds());
        assertNull(rectangle.getHandlePositions());
        getUndoRedo().redo();
        assertEquals(new Rectangle2D.Double(200, 160, 120, 100), rectangle.getBounds());
    }

    @Test
    void shouldChooseTheNumberOfSidesOfThePolygon()
    {
        BasicPolygonNode polygon = new BasicPolygonNode();
        assertTrue(this.graph.addNode(polygon, new Point2D.Double(100, 100)));
        assertEquals(3, countCorners(polygon.getShape()));
        assertEquals(polygon.getBounds(), polygon.getShape().getBounds2D());
        // A triangle holds its text below its middle
        assertTrue(polygon.getLabelAnchor(AbstractBasicShapeNode.TEXT).getY() > polygon.getBounds().getCenterY());

        polygon.setSides(6);
        assertEquals(6, countCorners(polygon.getShape()));
        assertEquals(polygon.getBounds().getWidth(), polygon.getShape().getBounds2D().getWidth(), 0.01);
        assertEquals(polygon.getBounds().getHeight(), polygon.getShape().getBounds2D().getHeight(), 0.01);
    }

    @Test
    void shouldKeepTheCircleRoundByItsCornersAndStretchItByItsSides()
    {
        BasicEllipseNode circle = new BasicEllipseNode();
        assertTrue(this.graph.addNode(circle, new Point2D.Double(200, 200)));
        this.editorPart.getSelectionHandler().setSelectedElement(circle);

        drag(new Point2D.Double(280, 280), new Point2D.Double(330, 300));
        assertEquals(new Rectangle2D.Double(200, 200, 130, 130), circle.getBounds());

        drag(new Point2D.Double(330, 265), new Point2D.Double(400, 265));
        assertEquals(new Rectangle2D.Double(200, 200, 200, 130), circle.getBounds());
    }

    @Test
    void shouldGiveTheBigArrowAsManyEndsAsWanted()
    {
        BasicArrowNode arrow = new BasicArrowNode();
        assertTrue(this.graph.addNode(arrow, new Point2D.Double(100, 100)));
        assertEquals(7, countCorners(arrow.getShape()));
        assertTrue(arrow.getShape().contains(new Point2D.Double(238, 135)));

        arrow.setEnds(2);
        assertEquals(12, countCorners(arrow.getShape()));
        assertTrue(arrow.getShape().contains(new Point2D.Double(102, 135)));

        arrow.setEnds(3);
        assertEquals(18, countCorners(arrow.getShape()));
        arrow.setEnds(4);
        assertEquals(24, countCorners(arrow.getShape()));
        Rectangle2D bounds = arrow.getBounds();
        Rectangle2D shape = arrow.getShape().getBounds2D();
        assertTrue(bounds.contains(shape) || bounds.equals(shape), bounds + " " + shape);

        // Pointing elsewhere by its rotation, no direction of its own; its corners stay sharp, no angle style in its dialog
        arrow.setEnds(1);
        arrow.setRotation(180.0);
        assertTrue(arrow.getShape().contains(new Point2D.Double(102, 135)));
        assertTrue(!arrow.getShape().contains(new Point2D.Double(238, 102)));
        arrow.setRotation(null);
        arrow.setAngleStyle(AngleStyle.ROUNDED3);
        assertEquals(7, countCorners(arrow.getShape()));
        List<String> properties = Arrays.stream(new BasicArrowNodeBeanInfo().getPropertyDescriptors())
                .map(PropertyDescriptor::getName).collect(Collectors.toList());
        assertEquals(List.of("text", "ends", "lineStyle"), properties);

        // The handle makes the shaft thinner
        Point2D handle = arrow.getHandles().get(0);
        arrow.moveHandle(0, new Point2D.Double(handle.getX(), 130));
        assertTrue(!arrow.getShape().contains(new Point2D.Double(120, 126)));
        assertTrue(arrow.getShape().contains(new Point2D.Double(120, 134)));
    }

    @Test
    void shouldTurnAroundItsCenterWithItsHandlesAndText()
    {
        BasicRectangleNode rectangle = new BasicRectangleNode();
        assertTrue(this.graph.addNode(rectangle, new Point2D.Double(200, 200)));
        rectangle.getText().setText("Etape");
        rectangle.setRotation(90.0);
        // Turned around its center (260, 230): its bounds are those of the turned shape
        assertEquals(new Rectangle2D.Double(230, 170, 60, 120), rectangle.getBounds());
        assertTrue(rectangle.contains(new Point2D.Double(260, 175)));
        assertTrue(!rectangle.contains(new Point2D.Double(205, 230)));
        Point2D anchor = rectangle.getLabelAnchor(AbstractBasicShapeNode.TEXT);
        assertEquals(260, anchor.getX(), 0.01);
        assertEquals(230, anchor.getY(), 0.01);
        Rectangle2D text = rectangle.getLabelBounds(AbstractBasicShapeNode.TEXT);
        assertTrue(text.getHeight() > text.getWidth(), "turned text " + text);

        // Its right side now faces down: its handle there, inside the shape 20 px above the middle of the side, pushes it down
        Point2D rightHandle = rectangle.getHandles().get(1);
        assertEquals(260, rightHandle.getX(), 0.01);
        assertEquals(270, rightHandle.getY(), 0.01);
        rectangle.moveHandle(1, new Point2D.Double(260, 300));
        Rectangle2D bounds = rectangle.getBounds();
        assertEquals(60, bounds.getWidth(), 0.01);
        assertEquals(150, bounds.getHeight(), 0.01);
        assertEquals(170, bounds.getY(), 0.01);
        assertEquals(150, rectangle.getUnrotatedWidth(), 0.01);

        // A resize gives the size seen on screen
        rectangle.setPreferredSize(new Rectangle2D.Double(0, 0, 80, 200));
        assertEquals(200, rectangle.getUnrotatedWidth(), 0.01);
        assertEquals(80, rectangle.getUnrotatedHeight(), 0.01);

        // Any angle, saved
        rectangle.setRotation(-30.0);
        assertEquals(330.0, rectangle.getRotation());
        rectangle.setRotation(360.0);
        assertNull(rectangle.getRotation());
    }

    @Test
    void shouldSaveAndReadEveryProperty() throws Exception
    {
        BasicRectangleNode rectangle = new BasicRectangleNode();
        assertTrue(this.graph.addNode(rectangle, new Point2D.Double(100, 100)));
        rectangle.getText().setText("Commande");
        rectangle.setTextOffset(new Point2D.Double(0, 60));
        rectangle.setLineStyle(LineStyle.DOTTED);
        rectangle.setAngleStyle(AngleStyle.ROUNDED2);
        rectangle.moveHandle(1, new Point2D.Double(250, 130));
        rectangle.moveHandle(4, new Point2D.Double(160, 100));
        BasicPolygonNode polygon = new BasicPolygonNode();
        assertTrue(this.graph.addNode(polygon, new Point2D.Double(300, 100)));
        polygon.setSides(6);
        BasicEllipseNode ellipse = new BasicEllipseNode();
        assertTrue(this.graph.addNode(ellipse, new Point2D.Double(500, 100)));
        ellipse.setPreferredSize(new Rectangle2D.Double(0, 0, 160, 80));
        BasicArrowNode arrow = new BasicArrowNode();
        assertTrue(this.graph.addNode(arrow, new Point2D.Double(100, 300)));
        arrow.setEnds(3);
        arrow.moveHandle(0, arrow.getHandles().get(0));
        arrow.setRotation(45.0);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        new XMLPersistenceService().write(this.graph, out);
        IGraph reloaded = new XMLPersistenceService().read(new ByteArrayInputStream(out.toByteArray()));

        BasicRectangleNode rectangleAfter = find(reloaded, BasicRectangleNode.class);
        assertEquals("Commande", rectangleAfter.getText().getText().replaceAll("<[^>]*>", "").trim());
        assertTrue(rectangleAfter.getText().isBold());
        assertEquals(new Point2D.Double(0, 60), rectangleAfter.getTextOffset());
        assertSame(LineStyle.DOTTED, rectangleAfter.getLineStyle());
        assertSame(AngleStyle.ROUNDED2, rectangleAfter.getAngleStyle());
        assertEquals(rectangle.getHandlePositions(), rectangleAfter.getHandlePositions());
        assertEquals(rectangle.getBounds(), rectangleAfter.getBounds());
        assertEquals(6, find(reloaded, BasicPolygonNode.class).getSides());
        assertEquals(ellipse.getBounds(), find(reloaded, BasicEllipseNode.class).getBounds());
        BasicArrowNode arrowAfter = find(reloaded, BasicArrowNode.class);
        assertEquals(3, arrowAfter.getEnds());
        assertEquals(arrow.getHandlePositions(), arrowAfter.getHandlePositions());
        assertEquals(45.0, arrowAfter.getRotation());
        assertEquals(arrow.getBounds(), arrowAfter.getBounds());

        // Nothing written for what is left as it is
        String xml = out.toString("UTF-8");
        assertTrue(!xml.contains("<sides>3") && !xml.contains("<ends>1<") && !xml.contains("toolIcon"), xml);
    }

    private <T> T find(IGraph aGraph, Class<T> aClass)
    {
        for (INode aNode : aGraph.getAllNodes())
        {
            if (aClass.isInstance(aNode))
            {
                return aClass.cast(aNode);
            }
        }
        throw new AssertionError(aClass.getSimpleName());
    }

    /**
     * @return the number of segments of the outline (its corners when sharp)
     */
    private int countCorners(Shape shape)
    {
        int count = 0;
        PathIterator it = shape.getPathIterator(null);
        double[] coords = new double[6];
        while (!it.isDone())
        {
            int type = it.currentSegment(coords);
            if (type == PathIterator.SEG_LINETO)
            {
                count++;
            }
            if (type == PathIterator.SEG_CLOSE)
            {
                count++;
            }
            it.next();
        }
        return count;
    }

    private UndoRedoCompoundBehavior getUndoRedo()
    {
        return this.editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class).get(0);
    }

    private void drag(Point2D from, Point2D to)
    {
        Point start = toComponent(from);
        Point end = toComponent(to);
        send(MouseEvent.MOUSE_PRESSED, start.x, start.y, 1);
        for (int i = 1; i <= 10; i++)
        {
            send(MouseEvent.MOUSE_DRAGGED, start.x + (end.x - start.x) * i / 10, start.y + (end.y - start.y) * i / 10, 1);
        }
        send(MouseEvent.MOUSE_RELEASED, end.x, end.y, 1);
    }

    private Point toComponent(Point2D graphPoint)
    {
        Point2D p = this.editorPart.toComponentPoint(graphPoint);
        return new Point((int) Math.round(p.getX()), (int) Math.round(p.getY()));
    }

    private void send(int id, int x, int y, int clickCount)
    {
        this.editorPart.getSwingComponent().dispatchEvent(new MouseEvent(this.editorPart.getSwingComponent(), id, 0,
                MouseEvent.BUTTON1_DOWN_MASK, x, y, clickCount, false, MouseEvent.BUTTON1));
    }
}
