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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Point;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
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
import com.horstmann.violet.framework.theme.FlatLightTheme;
import com.horstmann.violet.framework.theme.ITheme;
import com.horstmann.violet.framework.theme.ThemeManager;
import com.horstmann.violet.framework.userpreferences.DefaultUserPreferencesDao;
import com.horstmann.violet.framework.userpreferences.IUserPreferencesDao;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.classes.ClassDiagramGraph;
import com.horstmann.violet.product.diagram.classes.edges.InheritanceEdge;
import com.horstmann.violet.product.diagram.classes.edges.InterfaceInheritanceEdge;
import com.horstmann.violet.product.diagram.classes.nodes.ClassNode;
import com.horstmann.violet.product.diagram.classes.nodes.InterfaceNode;
import com.horstmann.violet.product.diagram.common.GenericEdge;
import com.horstmann.violet.product.diagram.common.NoteNode;
import com.horstmann.violet.product.diagram.sequence.CallEdge;
import com.horstmann.violet.product.diagram.sequence.SequenceDiagramGraph;
import com.horstmann.violet.product.diagram.usecase.ActorNode;
import com.horstmann.violet.product.diagram.usecase.UseCaseDiagramGraph;
import com.horstmann.violet.product.diagram.usecase.UseCaseNode;
import com.horstmann.violet.workspace.editorpart.EditorPart;
import com.horstmann.violet.workspace.editorpart.behavior.AddEdgeBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.DragSelectedBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.DropLinkToolBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.ReconnectEdgeBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.UndoRedoCompoundBehavior;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * A link tool dropped on a node that accepts it starts a link from that node to the next node tapped, if the rules of the diagram
 * allow it. The ends of a selected edge only move to nodes the rules allow. Nothing ever breaks the rules of UML.
 */
@ExtendWith(OnEventDispatchThread.class)
class LinkToolDropTest
{

    private IGraph graph;

    private EditorPart editorPart;

    private UndoRedoCompoundBehavior undoRedo;

    private DropLinkToolBehavior dropLinkTool;

    private ClassNode classA;

    private ClassNode classB;

    private InterfaceNode anInterface;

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

    @BeforeAll
    static void installTheme()
    {
        FlatLightTheme theme = new FlatLightTheme();
        new ThemeManager()
        {
            @Override
            public ITheme getTheme()
            {
                return theme;
            }
        };
    }

    @BeforeEach
    void createDiagram()
    {
        this.graph = new GraphFile(ClassDiagramGraph.class).getGraph();
        this.classA = add(new ClassNode(), 100, 100);
        this.classB = add(new ClassNode(), 400, 100);
        this.anInterface = add(new InterfaceNode(), 400, 300);
        this.editorPart = new EditorPart(this.graph);
        this.editorPart.setSize(900, 600);
        this.editorPart.getSelectionHandler().setSelectedTool(GraphTool.SELECTION_TOOL);
        IGraphToolsBar toolsBar = (IGraphToolsBar) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] { IGraphToolsBar.class }, (proxy, method, args) -> {
                    if ("getSelectedTool".equals(method.getName())) return GraphTool.SELECTION_TOOL;
                    return null;
                });
        // In the order of the workspace
        this.dropLinkTool = new DropLinkToolBehavior(this.editorPart, toolsBar);
        this.editorPart.getBehaviorManager().addBehavior(this.dropLinkTool);
        this.editorPart.getBehaviorManager().addBehavior(new ReconnectEdgeBehavior(this.editorPart, toolsBar));
        this.editorPart.getBehaviorManager().addBehavior(new DragSelectedBehavior(this.editorPart, toolsBar));
        this.undoRedo = new UndoRedoCompoundBehavior(this.editorPart);
        this.editorPart.getBehaviorManager().addBehavior(this.undoRedo);
        draw();
    }

    @Test
    void shouldOnlyAllowTheEdgesOfTheRules()
    {
        IEdge inheritance = new InheritanceEdge();
        assertTrue(this.graph.isEdgeAllowed(inheritance, this.classA, this.classB));
        assertFalse(this.graph.isEdgeAllowed(inheritance, this.classA, this.anInterface), "a class realizes an interface");
        assertTrue(this.graph.isEdgeAllowed(new InterfaceInheritanceEdge(), this.classA, this.anInterface));
        NoteNode note = add(new NoteNode(), 100, 400);
        assertFalse(this.graph.canStartEdge(inheritance, note));
        assertTrue(this.graph.canStartEdge(new GenericEdge(), note));
        assertTrue(this.graph.isEdgeAllowed(new GenericEdge(), note, this.classA));
    }

    @Test
    void shouldTellTheUseCaseEdgesApartByTheirLook()
    {
        IGraph useCases = new UseCaseDiagramGraph();
        INode actor = new ActorNode();
        INode useCase = new UseCaseNode();
        useCases.addNode(actor, new Point2D.Double(0, 0));
        useCases.addNode(useCase, new Point2D.Double(200, 0));
        List<IEdge> prototypes = useCases.getEdgePrototypes();
        IEdge communication = prototypes.get(0).clone();
        IEdge generalization = prototypes.get(3).clone();
        assertTrue(useCases.isEdgeAllowed(communication, actor, useCase));
        assertFalse(useCases.isEdgeAllowed(generalization, actor, useCase));
        assertTrue(useCases.isEdgeAllowed(generalization, actor, new ActorNode()));
    }

    @Test
    void shouldNeverMoveTheEndsOfAMessage()
    {
        IGraph sequence = new SequenceDiagramGraph();
        assertFalse(sequence.isReconnectable(new CallEdge()));
        assertTrue(sequence.isReconnectable(new GenericEdge()));
    }

    @Test
    void shouldMakeALinkWhenTheToolIsDroppedOnANodeThenTheOtherNodeTapped()
    {
        InheritanceEdge prototype = new InheritanceEdge();
        dropTool(prototype, center(this.classA));
        assertTrue(this.dropLinkTool.isLinking());
        click(center(this.classB));

        assertFalse(this.dropLinkTool.isLinking());
        assertEquals(1, this.graph.getAllEdges().size());
        IEdge edge = this.graph.getAllEdges().iterator().next();
        assertTrue(edge instanceof InheritanceEdge);
        assertTrue(edge != prototype, "a copy of the tool's edge");
        assertSame(this.classA, edge.getStartNode());
        assertSame(this.classB, edge.getEndNode());
        assertTrue(prototype.getStartNode() == null, "the prototype isn't changed");

        this.undoRedo.undo();
        assertTrue(this.graph.getAllEdges().isEmpty());
    }

    @Test
    void shouldOutlineTheNodeUnderTheDraggedTool()
    {
        Rectangle2D noteBounds = add(new NoteNode(), 100, 400).getBounds();
        this.dropLinkTool.onMouseToolClicked(new GraphTool(new InheritanceEdge(), "Inheritance"));
        this.dropLinkTool.onMouseToolDragged(mouse(MouseEvent.MOUSE_DRAGGED, new Point2D.Double(120, 420)));
        assertTrue(hasPixels(paintBehavior(), noteBounds), "a note refuses an inheritance: outlined in red");
        this.dropLinkTool.onMouseToolDragged(mouse(MouseEvent.MOUSE_DRAGGED, new Point2D.Double(700, 500)));
        BufferedImage overEmptySpot = paintBehavior();
        assertFalse(hasPixels(overEmptySpot, noteBounds));
        Rectangle2D besideCursor = new Rectangle2D.Double(710, 510, 40, 40);
        assertTrue(hasPixels(overEmptySpot, besideCursor), "the card of the tool follows the cursor");
        this.dropLinkTool.onMouseToolReleased(mouse(MouseEvent.MOUSE_RELEASED, new Point2D.Double(700, 500)));
        assertFalse(this.dropLinkTool.isLinking(), "dropped on an empty spot: nothing happens");
        assertFalse(hasPixels(paintBehavior(), besideCursor), "no card once released");
    }

    @Test
    void shouldColorTheHoveredNodeByCompatibilityWhileALinkToolIsSelected()
    {
        NoteNode note = add(new NoteNode(), 100, 400);
        draw();
        GraphTool inheritanceTool = new GraphTool(new InheritanceEdge(), "Inheritance");
        IGraphToolsBar toolsBar = (IGraphToolsBar) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] { IGraphToolsBar.class }, (proxy, method, args) -> {
                    if ("getSelectedTool".equals(method.getName())) return inheritanceTool;
                    return null;
                });
        AddEdgeBehavior addEdge = new AddEdgeBehavior(this.editorPart, toolsBar);

        addEdge.onMouseMoved(mouse(MouseEvent.MOUSE_MOVED, center(this.classA)));
        assertEquals(Outline.ACCEPTED, findOutline(addEdge, this.classA), "a class may inherit");
        addEdge.onMouseMoved(mouse(MouseEvent.MOUSE_MOVED, center(note)));
        assertEquals(Outline.REFUSED, findOutline(addEdge, note), "a note takes no inheritance");
        addEdge.onMouseMoved(mouse(MouseEvent.MOUSE_MOVED, new Point2D.Double(700, 500)));
        assertEquals(Outline.NONE, findOutline(addEdge, note));
    }

    @Test
    void shouldDrawWithTheToolOnlyTheLinksTheRulesAllow()
    {
        NoteNode note = add(new NoteNode(), 100, 400);
        draw();
        GraphTool inheritanceTool = new GraphTool(new InheritanceEdge(), "Inheritance");
        IGraphToolsBar toolsBar = (IGraphToolsBar) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] { IGraphToolsBar.class }, (proxy, method, args) -> {
                    if ("getSelectedTool".equals(method.getName())) return inheritanceTool;
                    return null;
                });
        this.editorPart.getSelectionHandler().setSelectedTool(inheritanceTool);
        AddEdgeBehavior addEdge = new AddEdgeBehavior(this.editorPart, toolsBar);

        drawLink(addEdge, center(this.classA), center(this.anInterface));
        assertTrue(this.graph.getAllEdges().isEmpty(), "a class doesn't inherit from an interface");
        drawLink(addEdge, center(note), center(this.classA));
        assertTrue(this.graph.getAllEdges().isEmpty(), "a note takes no inheritance");
        drawLink(addEdge, center(this.classA), center(this.classB));
        assertEquals(1, this.graph.getAllEdges().size());
    }

    private void drawLink(AddEdgeBehavior behavior, Point2D from, Point2D to)
    {
        behavior.onMousePressed(mouse(MouseEvent.MOUSE_PRESSED, from));
        behavior.onMouseDragged(mouse(MouseEvent.MOUSE_DRAGGED, to));
        behavior.onMouseReleased(mouse(MouseEvent.MOUSE_RELEASED, to));
    }

    private enum Outline
    {
        NONE, ACCEPTED, REFUSED
    }

    /**
     * @return how the behavior outlines the node: in violet (as much blue as red) or in red (much more red)
     */
    private Outline findOutline(AddEdgeBehavior behavior, INode node)
    {
        BufferedImage image = new BufferedImage(900, 600, BufferedImage.TYPE_INT_ARGB);
        behavior.onPaint(image.createGraphics());
        Rectangle2D bounds = node.getBounds();
        Rectangle2D around = new Rectangle2D.Double(bounds.getX() - 6, bounds.getY() - 6, bounds.getWidth() + 12,
                bounds.getHeight() + 12);
        long red = 0;
        long blue = 0;
        for (int x = (int) around.getMinX(); x < around.getMaxX(); x++)
        {
            for (int y = (int) around.getMinY(); y < around.getMaxY(); y++)
            {
                int argb = image.getRGB(x, y);
                if ((argb >>> 24) != 0)
                {
                    red += (argb >> 16) & 0xFF;
                    blue += argb & 0xFF;
                }
            }
        }
        if (red == 0 && blue == 0)
        {
            return Outline.NONE;
        }
        return blue >= red ? Outline.ACCEPTED : Outline.REFUSED;
    }

    @Test
    void shouldDoNothingWhenDroppedOnANodeThatRefusesTheLink()
    {
        NoteNode note = add(new NoteNode(), 100, 400);
        draw();
        dropTool(new InheritanceEdge(), center(note));
        assertFalse(this.dropLinkTool.isLinking(), "a note takes no inheritance");
        assertTrue(this.graph.getAllEdges().isEmpty());
    }

    @Test
    void shouldGiveUpWhenTheOtherNodeRefusesTheLink()
    {
        dropTool(new InheritanceEdge(), center(this.classA));
        click(center(this.anInterface));

        assertFalse(this.dropLinkTool.isLinking());
        assertTrue(this.graph.getAllEdges().isEmpty());
    }

    @Test
    void shouldShowThatTheEndOfTheSelectedEdgeCanBeDragged()
    {
        InheritanceEdge edge = new InheritanceEdge();
        assertTrue(this.graph.connect(edge, this.classA, new Point2D.Double(10, 10), this.classB, new Point2D.Double(10, 10)));
        draw();
        this.editorPart.getSelectionHandler().setSelectedElement(edge);

        MouseEvent overEnd = mouse(MouseEvent.MOUSE_MOVED, edge.getConnectionPoints().getP2());
        this.editorPart.getBehaviorManager().fireOnMouseMoved(overEnd);
        assertEquals(java.awt.Cursor.HAND_CURSOR, this.editorPart.getCursor().getType());
        assertTrue(this.editorPart.getToolTipText() != null && !this.editorPart.getToolTipText().isEmpty());

        this.editorPart.getBehaviorManager().fireOnMouseMoved(mouse(MouseEvent.MOUSE_MOVED, new Point2D.Double(700, 500)));
        assertEquals(java.awt.Cursor.DEFAULT_CURSOR, this.editorPart.getCursor().getType());
        assertTrue(this.editorPart.getToolTipText() == null);
    }

    @Test
    void shouldMoveTheEndOfAnEdgeOnlyToANodeTheRulesAllow()
    {
        InheritanceEdge edge = new InheritanceEdge();
        assertTrue(this.graph.connect(edge, this.classA, new Point2D.Double(10, 10), this.classB, new Point2D.Double(10, 10)));
        ClassNode classC = add(new ClassNode(), 100, 300);
        draw();
        this.editorPart.getSelectionHandler().setSelectedElement(edge);

        drag(edge.getConnectionPoints().getP2(), center(this.anInterface));
        assertSame(edge, this.graph.getAllEdges().iterator().next(), "an interface is refused: nothing changes");
        assertSame(this.classB, edge.getEndNode());

        draw();
        this.editorPart.getSelectionHandler().setSelectedElement(edge);
        drag(edge.getConnectionPoints().getP2(), center(classC));
        assertEquals(1, this.graph.getAllEdges().size());
        IEdge moved = this.graph.getAllEdges().iterator().next();
        assertTrue(moved instanceof InheritanceEdge);
        assertSame(this.classA, moved.getStartNode());
        assertSame(classC, moved.getEndNode());

        this.undoRedo.undo();
        assertEquals(List.of(edge), new ArrayList<>(this.graph.getAllEdges()));
        assertSame(this.classB, edge.getEndNode());
    }

    /**
     * Drags a link tool from the tool bar and releases it on a point of the diagram
     */
    private void dropTool(IEdge prototype, Point2D p)
    {
        this.dropLinkTool.onMouseToolClicked(new GraphTool(prototype, "Tool"));
        this.dropLinkTool.onMouseToolDragged(mouse(MouseEvent.MOUSE_DRAGGED, p));
        this.dropLinkTool.onMouseToolReleased(mouse(MouseEvent.MOUSE_RELEASED, p));
    }

    private BufferedImage paintBehavior()
    {
        BufferedImage image = new BufferedImage(900, 600, BufferedImage.TYPE_INT_ARGB);
        this.dropLinkTool.onPaint(image.createGraphics());
        return image;
    }

    private <T extends INode> T add(T node, double x, double y)
    {
        assertTrue(this.graph.addNode(node, new Point2D.Double(x, y)));
        return node;
    }

    private Point2D center(INode node)
    {
        Point2D location = node.getLocationOnGraph();
        Rectangle2D bounds = node.getBounds();
        return new Point2D.Double(location.getX() + bounds.getWidth() / 2, location.getY() + bounds.getHeight() / 2);
    }

    private void draw()
    {
        this.graph.draw(new BufferedImage(900, 600, BufferedImage.TYPE_INT_ARGB).createGraphics());
    }

    private void drag(Point2D from, Point2D to)
    {
        this.editorPart.getBehaviorManager().fireOnMousePressed(mouse(MouseEvent.MOUSE_PRESSED, from));
        for (int step = 1; step <= 10; step++)
        {
            double t = step / 10.0;
            Point2D p = new Point2D.Double(from.getX() + t * (to.getX() - from.getX()), from.getY() + t * (to.getY() - from.getY()));
            this.editorPart.getBehaviorManager().fireOnMouseDragged(mouse(MouseEvent.MOUSE_DRAGGED, p));
        }
        this.editorPart.getBehaviorManager().fireOnMouseReleased(mouse(MouseEvent.MOUSE_RELEASED, to));
    }

    private void click(Point2D p)
    {
        this.editorPart.getBehaviorManager().fireOnMousePressed(mouse(MouseEvent.MOUSE_PRESSED, p));
        this.editorPart.getBehaviorManager().fireOnMouseReleased(mouse(MouseEvent.MOUSE_RELEASED, p));
        this.editorPart.getBehaviorManager().fireOnMouseClicked(mouse(MouseEvent.MOUSE_CLICKED, p));
    }

    private MouseEvent mouse(int id, Point2D pointOnGraph)
    {
        Point2D p = this.editorPart.toComponentPoint(pointOnGraph);
        Point point = new Point((int) Math.round(p.getX()), (int) Math.round(p.getY()));
        return new MouseEvent(this.editorPart, id, 0, 0, point.x, point.y, 1, false, MouseEvent.BUTTON1);
    }

    private boolean hasPixels(BufferedImage image, Rectangle2D area)
    {
        for (int x = (int) area.getMinX(); x < area.getMaxX(); x++)
        {
            for (int y = (int) area.getMinY(); y < area.getMaxY(); y++)
            {
                if ((image.getRGB(x, y) >>> 24) != 0)
                {
                    return true;
                }
            }
        }
        return false;
    }
}
