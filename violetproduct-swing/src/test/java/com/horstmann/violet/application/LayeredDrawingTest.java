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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.edge.MovedSegments;
import com.horstmann.violet.product.diagram.abstracts.edge.SegmentRoute;
import com.horstmann.violet.product.diagram.abstracts.edge.SegmentedLineEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.activity.ActivityDiagramGraph;
import com.horstmann.violet.product.diagram.activity.ActivityNode;
import com.horstmann.violet.product.diagram.activity.ActivityTransitionEdge;
import com.horstmann.violet.product.diagram.activity.SynchronizationBarNode;
import com.horstmann.violet.product.diagram.bpmn.ProcessDiagramGraph;
import com.horstmann.violet.product.diagram.bpmn.ProcessGatewayNode;
import com.horstmann.violet.product.diagram.bpmn.ProcessSequenceFlowEdge;
import com.horstmann.violet.product.diagram.bpmn.ProcessTaskNode;
import com.horstmann.violet.product.diagram.data.DataDiagramGraph;
import com.horstmann.violet.product.diagram.data.EntityColumn;
import com.horstmann.violet.product.diagram.data.EntityColumns;
import com.horstmann.violet.product.diagram.data.EntityNode;
import com.horstmann.violet.product.diagram.data.RelationshipEdge;
import com.horstmann.violet.product.diagram.abstracts.IColorable;
import com.horstmann.violet.product.diagram.common.GenericEdge;
import com.horstmann.violet.product.diagram.common.IStrokeNode;
import com.horstmann.violet.product.diagram.electrical.ElectricalDiagramGraph;
import com.horstmann.violet.product.diagram.electronic.ElectronicDiagramGraph;
import com.horstmann.violet.product.diagram.flowchart.FlowchartDiagramGraph;
import com.horstmann.violet.product.diagram.free.FreeDiagramGraph;
import com.horstmann.violet.product.diagram.infrastructure.InfrastructureDiagramGraph;
import com.horstmann.violet.product.diagram.mockup.MockupDiagramGraph;
import com.horstmann.violet.product.diagram.orgchart.OrgChartDiagramGraph;

/**
 * While something is dragged, the editor draws once the elements that {@link IGraph#getChangingElements} leaves out, and keeps
 * that image until the release: those elements must stay exactly the same whatever the user does to the dragged ones. Each
 * node of each diagram is moved, each edge gets a moved segment and a moved text, and the elements left out are drawn before
 * and after, pixel for pixel.
 */
class LayeredDrawingTest
{
    static Stream<Arguments> diagrams() throws IOException
    {
        List<Arguments> diagrams = new ArrayList<Arguments>();
        for (String aSample : new String[] { "sample.class.violet.html", "sample.activity.violet.html", "sample.state.violet.html",
                "sample.object.violet.html", "sample.ucase.violet.html" })
        {
            diagrams.add(Arguments.of(aSample, RenderingOptimizationTest.readSampleGraph(aSample)));
        }
        diagrams.add(Arguments.of("generated class diagram", RenderingOptimizationTest.createClassDiagram(4, 3, true)));
        diagrams.add(Arguments.of("generated activity diagram", RenderingOptimizationTest.createActivityDiagram(4)));
        diagrams.add(Arguments.of("activity diagram with synchronization bars", createActivityDiagramWithBars()));
        diagrams.add(Arguments.of("BPMN diagram", createProcessDiagram()));
        diagrams.add(Arguments.of("database diagram", createDataDiagram()));
        diagrams.add(Arguments.of("large activity diagram", RenderingOptimizationTest.createActivityDiagram(12)));
        diagrams.add(Arguments.of("large BPMN diagram", createLargeProcessDiagram(6)));
        for (IGraph aGraph : new IGraph[] { new FreeDiagramGraph(), new InfrastructureDiagramGraph(), new MockupDiagramGraph(),
                new FlowchartDiagramGraph(), new OrgChartDiagramGraph(), new ElectricalDiagramGraph(),
                new ElectronicDiagramGraph() })
        {
            diagrams.add(Arguments.of(aGraph.getClass().getSimpleName(), fillShapeDiagram(aGraph)));
        }
        return diagrams.stream();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("diagrams")
    void shouldLeaveTheOtherNodesUnchangedWhenANodeMoves(String name, IGraph graph)
    {
        List<INode> nodes = new ArrayList<INode>(graph.getAllNodes());
        for (INode aNode : nodes.subList(0, Math.min(nodes.size(), 30)))
        {
            Predicate<Object> changing = graph.getChangingElements(Collections.singletonList(aNode), Collections.<IEdge> emptyList());
            assertNotNull(changing, name);
            Point2D location = aNode.getLocation();
            assertUnchangedWhile(name + ", " + aNode.getClass().getSimpleName() + " moved", graph, changing,
                    () -> aNode.setLocation(new Point2D.Double(location.getX() + 37, location.getY() + 23)),
                    () -> aNode.setLocation(location));
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("diagrams")
    void shouldLeaveTheOtherElementsUnchangedWhenAnEdgeChanges(String name, IGraph graph)
    {
        for (IEdge anEdge : new ArrayList<IEdge>(graph.getAllEdges()))
        {
            if (!(anEdge instanceof SegmentedLineEdge))
            {
                continue;
            }
            SegmentedLineEdge edge = (SegmentedLineEdge) anEdge;
            Predicate<Object> changing = graph.getChangingElements(Collections.<INode> emptyList(), Collections.singletonList(anEdge));
            assertNotNull(changing, name);
            Point2D.Double offset = edge.getLabelOffset(SegmentedLineEdge.MIDDLE_LABEL);
            assertUnchangedWhile(name + ", text of " + edge.getClass().getSimpleName() + " moved", graph, changing,
                    () -> edge.setLabelOffset(SegmentedLineEdge.MIDDLE_LABEL, new Point2D.Double(15, 25)),
                    () -> edge.setLabelOffset(SegmentedLineEdge.MIDDLE_LABEL, offset));
            SegmentRoute route = edge.isSegmentsMovable() ? edge.getRoute() : null;
            if (route != null && route.getCoordinates().size() > 0)
            {
                MovedSegments movedSegments = edge.getMovedSegments();
                assertUnchangedWhile(name + ", segment of " + edge.getClass().getSimpleName() + " moved", graph, changing,
                        () -> edge.setRoute(route.move(0, route.getCoordinate(0) + 20)),
                        () -> edge.setMovedSegments(movedSegments));
            }
        }
    }

    /**
     * The changing elements are drawn upon the image of the others: what lies upon a changing grouping area or a shape below other
     * shapes must change with it, else it disappears under it (user's report, 2026-12-08)
     */
    @org.junit.jupiter.api.Test
    void shouldKeepTheNodesLyingUponAChangingNodeAboveIt()
    {
        FreeDiagramGraph graph = new FreeDiagramGraph();
        com.horstmann.violet.product.diagram.common.ContainerNode area = new com.horstmann.violet.product.diagram.common.ContainerNode();
        area.setPreferredSize(new Rectangle2D.Double(0, 0, 400, 300));
        assertTrue(graph.addNode(area, new Point2D.Double(0, 0)));
        com.horstmann.violet.product.diagram.common.BasicRectangleNode background = new com.horstmann.violet.product.diagram.common.BasicRectangleNode();
        background.setPreferredSize(new Rectangle2D.Double(0, 0, 300, 200));
        assertTrue(graph.addNode(background, new Point2D.Double(40, 40)));
        com.horstmann.violet.product.diagram.common.BasicRectangleNode first = new com.horstmann.violet.product.diagram.common.BasicRectangleNode();
        assertTrue(graph.addNode(first, new Point2D.Double(60, 60)));
        com.horstmann.violet.product.diagram.common.BasicRectangleNode second = new com.horstmann.violet.product.diagram.common.BasicRectangleNode();
        assertTrue(graph.addNode(second, new Point2D.Double(220, 140)));
        assertTrue(graph.connect(new GenericEdge(), first, first.getLocationOnGraph(), second, second.getLocationOnGraph()));
        com.horstmann.violet.product.diagram.common.BasicRectangleNode elsewhere = new com.horstmann.violet.product.diagram.common.BasicRectangleNode();
        assertTrue(graph.addNode(elsewhere, new Point2D.Double(600, 60)));
        for (INode aChanging : new INode[] { area, background })
        {
            Predicate<Object> changing = graph.getChangingElements(Collections.singletonList(aChanging), Collections.<IEdge> emptyList());
            assertNotNull(changing);
            assertTrue(changing.test(first) && changing.test(second), "nodes upon it change with it");
            assertTrue(graph.getAllEdges().stream().allMatch(changing::test), "edge upon it changes with it");
            assertTrue(!changing.test(elsewhere), "a node elsewhere is drawn once");
            assertTrue(changing instanceof com.horstmann.violet.product.diagram.abstracts.ChangingElements);
            Point2D location = aChanging.getLocation();
            aChanging.setLocation(new Point2D.Double(location.getX() + 500, location.getY()));
            try
            {
                assertTrue(!((com.horstmann.violet.product.diagram.abstracts.ChangingElements) changing).isValid(),
                        "asked again once upon a node drawn above it");
            }
            finally
            {
                aChanging.setLocation(location);
            }
        }
    }

    private static boolean isUponAnotherNode(IGraph graph, INode node)
    {
        Rectangle2D bounds = new Rectangle2D.Double(node.getLocationOnGraph().getX(), node.getLocationOnGraph().getY(),
                node.getBounds().getWidth(), node.getBounds().getHeight());
        Rectangle2D outside = node.getOutsideLabelBounds();
        if (outside != null && !outside.isEmpty())
        {
            bounds.add(outside);
        }
        for (INode anOther : graph.getAllNodes())
        {
            if (anOther != node && !com.horstmann.violet.product.diagram.abstracts.node.IContainingNode.isContaining(anOther)
                    && new Rectangle2D.Double(anOther.getLocationOnGraph().getX(), anOther.getLocationOnGraph().getY(),
                    anOther.getBounds().getWidth(), anOther.getBounds().getHeight()).intersects(bounds))
            {
                return true;
            }
        }
        return false;
    }

    private static void assertUnchangedWhile(String name, IGraph graph, Predicate<Object> changing, Runnable change, Runnable undo)
    {
        Rectangle2D bounds = graph.getClipBounds();
        BufferedImage before = drawUnchanged(graph, changing, bounds);
        change.run();
        try
        {
            BufferedImage after = drawUnchanged(graph, changing, bounds);
            int differences = 0;
            for (int x = 0; x < before.getWidth(); x++)
            {
                for (int y = 0; y < before.getHeight(); y++)
                {
                    if (before.getRGB(x, y) != after.getRGB(x, y))
                    {
                        differences++;
                    }
                }
            }
            assertEquals(0, differences, name + ": pixels differing among the elements drawn once");
        }
        finally
        {
            undo.run();
        }
    }

    /**
     * Draws the whole graph once (as the screen does before), then only the elements that don't change
     */
    private static BufferedImage drawUnchanged(IGraph graph, Predicate<Object> changing, Rectangle2D bounds)
    {
        int width = (int) Math.ceil(bounds.getWidth()) + 200;
        int height = (int) Math.ceil(bounds.getHeight()) + 200;
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        g2.translate(100 - bounds.getX(), 100 - bounds.getY());
        graph.draw(g2);
        g2.dispose();
        g2 = image.createGraphics();
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, width, height);
        g2.translate(100 - bounds.getX(), 100 - bounds.getY());
        g2.setColor(Color.BLACK);
        graph.draw(g2, changing.negate());
        g2.dispose();
        return image;
    }

    /**
     * A fork bar after a first activity, three branches, a join bar linked to the fork bar too, then a last activity
     */
    static IGraph createActivityDiagramWithBars()
    {
        ActivityDiagramGraph graph = new ActivityDiagramGraph();
        ActivityNode first = addActivity(graph, "First", 240, 20);
        SynchronizationBarNode fork = new SynchronizationBarNode();
        assertTrue(graph.addNode(fork, new Point2D.Double(200, 120)));
        SynchronizationBarNode join = new SynchronizationBarNode();
        assertTrue(graph.addNode(join, new Point2D.Double(200, 360)));
        connect(graph, first, fork);
        for (int i = 0; i < 3; i++)
        {
            ActivityNode branch = addActivity(graph, "Branch " + i, 60 + i * 200, 220);
            connect(graph, fork, branch);
            connect(graph, branch, join);
        }
        connect(graph, fork, join);
        connect(graph, join, addActivity(graph, "Last", 240, 460));
        return graph;
    }

    private static ActivityNode addActivity(IGraph graph, String name, double x, double y)
    {
        ActivityNode activity = new ActivityNode();
        activity.getName().setText(name);
        assertTrue(graph.addNode(activity, new Point2D.Double(x, y)));
        return activity;
    }

    private static void connect(IGraph graph, INode start, INode end)
    {
        graph.connect(new ActivityTransitionEdge(), start, start.getLocationOnGraph(), end, end.getLocationOnGraph());
    }

    /**
     * Tasks, a gateway with two branches joining a last task
     */
    static IGraph createProcessDiagram()
    {
        ProcessDiagramGraph graph = new ProcessDiagramGraph();
        ProcessTaskNode first = addTask(graph, "Receive", 40, 100);
        ProcessGatewayNode gateway = new ProcessGatewayNode();
        assertTrue(graph.addNode(gateway, new Point2D.Double(240, 110)));
        ProcessTaskNode yes = addTask(graph, "Accept", 380, 20);
        ProcessTaskNode no = addTask(graph, "Refuse", 380, 200);
        ProcessTaskNode last = addTask(graph, "Notify", 600, 100);
        for (INode[] aLink : new INode[][] { { first, gateway }, { gateway, yes }, { gateway, no }, { yes, last }, { no, last } })
        {
            assertTrue(graph.connect(new ProcessSequenceFlowEdge(), aLink[0], aLink[0].getLocationOnGraph(), aLink[1],
                    aLink[1].getLocationOnGraph()));
        }
        return graph;
    }

    /**
     * Blocks side by side, each a task, a gateway splitting into two tasks above and below, joined by a task; the first blocks in
     * a pool, a message to a task of a second pool below
     */
    static IGraph createLargeProcessDiagram(int blockCount)
    {
        return fillLargeProcessDiagram(new ProcessDiagramGraph(), blockCount);
    }

    static IGraph fillLargeProcessDiagram(IGraph graph, int blockCount)
    {
        com.horstmann.violet.product.diagram.bpmn.ProcessPoolNode pool = new com.horstmann.violet.product.diagram.bpmn.ProcessPoolNode();
        pool.setPreferredSize(new Rectangle2D.Double(0, 0, 1400, 420));
        assertTrue(graph.addNode(pool, new Point2D.Double(0, 0)));
        com.horstmann.violet.product.diagram.bpmn.ProcessPoolNode other = new com.horstmann.violet.product.diagram.bpmn.ProcessPoolNode();
        other.setPreferredSize(new Rectangle2D.Double(0, 0, 1400, 200));
        assertTrue(graph.addNode(other, new Point2D.Double(0, 500)));
        ProcessTaskNode receiver = addTask(graph, "Receive", 600, 560);
        INode previous = null;
        for (int k = 0; k < blockCount; k++)
        {
            double x = 60 + k * 560;
            ProcessTaskNode first = addTask(graph, "Task " + k, x, 170);
            ProcessGatewayNode gateway = new ProcessGatewayNode();
            assertTrue(graph.addNode(gateway, new Point2D.Double(x + 160, 180)));
            ProcessTaskNode up = addTask(graph, "Up " + k, x + 260, 60);
            ProcessTaskNode down = addTask(graph, "Down " + k, x + 260, 290);
            ProcessTaskNode join = addTask(graph, "Join " + k, x + 420, 170);
            INode[][] links = previous == null
                    ? new INode[][] { { first, gateway }, { gateway, up }, { gateway, down }, { up, join }, { down, join } }
                    : new INode[][] { { previous, first }, { first, gateway }, { gateway, up }, { gateway, down }, { up, join }, { down, join } };
            for (INode[] aLink : links)
            {
                assertTrue(graph.connect(new ProcessSequenceFlowEdge(), aLink[0], aLink[0].getLocationOnGraph(), aLink[1],
                        aLink[1].getLocationOnGraph()));
            }
            if (k == 1)
            {
                assertTrue(graph.connect(new com.horstmann.violet.product.diagram.bpmn.ProcessMessageFlowEdge(), down,
                        down.getLocationOnGraph(), receiver, receiver.getLocationOnGraph()));
            }
            previous = join;
        }
        return graph;
    }

    /**
     * In a diagram whose edges are routed among all the nodes, what may change is told for the reach of the moved nodes: anywhere
     * in it, the elements left out stay the same; and in a large diagram, the edges far away are left out
     */
    @ParameterizedTest(name = "{0}")
    @org.junit.jupiter.params.provider.ValueSource(strings = { "large activity diagram", "large BPMN diagram",
            "activity diagram with synchronization bars" })
    void shouldLeaveTheOtherElementsUnchangedAnywhereInReach(String name)
    {
        IGraph graph = name.startsWith("large BPMN") ? createLargeProcessDiagram(6)
                : name.startsWith("large activity") ? RenderingOptimizationTest.createActivityDiagram(12) : createActivityDiagramWithBars();
        double far = com.horstmann.violet.product.diagram.abstracts.ChangingElements.REACH_MARGIN - 20;
        List<INode> nodes = new ArrayList<INode>(graph.getAllNodes());
        boolean isAnEdgeLeftOut = false;
        for (int i = 0; i < nodes.size(); i += 3)
        {
            INode aNode = nodes.get(i);
            Predicate<Object> changing = graph.getChangingElements(Collections.singletonList(aNode), Collections.<IEdge> emptyList());
            assertTrue(changing instanceof com.horstmann.violet.product.diagram.abstracts.ChangingElements, name);
            for (IEdge anEdge : graph.getAllEdges())
            {
                isAnEdgeLeftOut |= !changing.test(anEdge);
            }
            Point2D location = aNode.getLocation();
            for (double[] aMove : new double[][] { { far, far / 3 }, { -far, -far / 2 }, { far / 2, -far }, { -far / 4, far } })
            {
                assertUnchangedWhile(name + ", " + aNode.getClass().getSimpleName() + " moved by " + aMove[0] + ", " + aMove[1], graph,
                        changing, () ->
                        {
                            aNode.setLocation(new Point2D.Double(location.getX() + aMove[0], location.getY() + aMove[1]));
                            // Coming upon a node drawn above it, the moved node would be drawn upon it: asked again
                            assertTrue(((com.horstmann.violet.product.diagram.abstracts.ChangingElements) changing).isValid()
                                    || !(aNode.getParent() == null) || isUponAnotherNode(graph, aNode), "still in reach");
                        }, () -> aNode.setLocation(location));
            }
        }
        if (!name.contains("bars"))
        {
            assertTrue(isAnEdgeLeftOut, name + ": every edge is drawn again at each step");
        }
    }

    /**
     * A node linked to nothing, moved onto the path of an edge, makes it take another route: that edge changes, though no edge
     * links them
     */
    @org.junit.jupiter.api.Test
    void shouldDrawAgainAnEdgeWhoseRouteAMovedNodeMayCross()
    {
        ProcessDiagramGraph graph = new ProcessDiagramGraph();
        ProcessTaskNode a = addTask(graph, "A", 0, 0);
        ProcessTaskNode b = addTask(graph, "B", 500, 300);
        assertTrue(graph.connect(new ProcessSequenceFlowEdge(), a, a.getLocationOnGraph(), b, b.getLocationOnGraph()));
        ProcessTaskNode alone = addTask(graph, "Alone", 300, 420);
        Predicate<Object> changing = graph.getChangingElements(Collections.singletonList(alone), Collections.<IEdge> emptyList());
        IEdge edge = graph.getAllEdges().iterator().next();
        assertTrue(changing.test(edge), "the edge whose box is in reach");
        for (double[] aPlace : new double[][] { { 150, 0 }, { 500, 120 }, { 250, 150 } })
        {
            assertUnchangedWhile("moved to " + aPlace[0] + ", " + aPlace[1], graph, changing,
                    () -> alone.setLocation(new Point2D.Double(aPlace[0], aPlace[1])),
                    () -> alone.setLocation(new Point2D.Double(300, 420)));
        }
    }

    private static ProcessTaskNode addTask(IGraph graph, String name, double x, double y)
    {
        ProcessTaskNode task = new ProcessTaskNode();
        task.getName().setText(name);
        assertTrue(graph.addNode(task, new Point2D.Double(x, y)));
        return task;
    }

    /**
     * Shapes of the diagram's libraries (pins included) and common elements, each linked to the next ones by generic edges
     */
    static IGraph fillShapeDiagram(IGraph graph)
    {
        List<INode> prototypes = new ArrayList<INode>(graph.getNodePrototypes());
        List<INode> nodes = new ArrayList<INode>();
        int count = Math.min(prototypes.size(), 24);
        for (int i = 0; i < count; i++)
        {
            INode aNode = (INode) prototypes.get(i * prototypes.size() / count).clone();
            if (aNode instanceof IStrokeNode)
            {
                continue;
            }
            if (graph.addNode(aNode, new Point2D.Double(40 + (i % 6) * 220, 40 + (i / 6) * 200)))
            {
                nodes.add(aNode);
            }
        }
        for (int i = 0; i + 1 < nodes.size(); i++)
        {
            INode start = nodes.get(i);
            for (INode end : new INode[] { nodes.get(i + 1), i + 6 < nodes.size() ? nodes.get(i + 6) : null })
            {
                if (end == null)
                {
                    continue;
                }
                GenericEdge edge = new GenericEdge();
                edge.getMiddleLabel().setText("link " + i);
                graph.connect(edge, start, center(start), end, center(end));
            }
        }
        return graph;
    }

    private static Point2D center(INode node)
    {
        Rectangle2D bounds = node.getBounds();
        Point2D location = node.getLocationOnGraph();
        return new Point2D.Double(location.getX() + bounds.getWidth() / 2, location.getY() + bounds.getHeight() / 2);
    }

    @org.junit.jupiter.api.Test
    void shouldDrawEverythingAgainWhenAFilledNodeMovesOrWhatLiesUponIt()
    {
        IGraph graph = fillShapeDiagram(new FreeDiagramGraph());
        List<INode> nodes = new ArrayList<INode>(graph.getAllNodes());
        INode filled = nodes.get(0);
        ((IColorable) filled).setBackgroundColor(((IColorable) filled).getBorderColor());
        // A text that doesn't move, upon the filled node: drawn white there
        com.horstmann.violet.product.diagram.common.FreeTextNode label = new com.horstmann.violet.product.diagram.common.FreeTextNode();
        label.getText().setText("Label");
        assertTrue(graph.addNode(label, filled.getLocationOnGraph()));
        assertEquals(null, graph.getChangingElements(Collections.singletonList(filled), Collections.<IEdge> emptyList()));
        INode upon = nodes.get(1);
        upon.setLocation(filled.getLocation());
        assertEquals(null, graph.getChangingElements(Collections.singletonList(upon), Collections.<IEdge> emptyList()));
        INode far = nodes.get(nodes.size() - 1);
        assertNotNull(graph.getChangingElements(Collections.singletonList(far), Collections.<IEdge> emptyList()));
        // Far from any text that doesn't move (a pixel art of rectangles without text): drawn in layers, asked again once it
        // comes upon one
        label.setLocation(new Point2D.Double(40, 1200));
        upon.setLocation(new Point2D.Double(40, 1600));
        Object changing = graph.getChangingElements(Collections.singletonList(filled), Collections.<IEdge> emptyList());
        com.horstmann.violet.product.diagram.abstracts.ChangingElements watched = org.junit.jupiter.api.Assertions
                .assertInstanceOf(com.horstmann.violet.product.diagram.abstracts.ChangingElements.class, changing);
        assertTrue(watched.isValid());
        filled.setLocation(label.getLocation());
        assertFalse(watched.isValid());
    }

    /**
     * Tables linked by relationships, a table linked to itself included, and to several others on the same side
     */
    static IGraph createDataDiagram()
    {
        DataDiagramGraph graph = new DataDiagramGraph();
        EntityNode customer = addEntity(graph, "customer", 40, 40);
        EntityNode order = addEntity(graph, "order", 320, 40);
        EntityNode line = addEntity(graph, "order_line", 320, 260);
        EntityNode product = addEntity(graph, "product", 600, 260);
        for (INode[] aLink : new INode[][] { { customer, order }, { order, line }, { product, line }, { customer, customer }, { customer, line } })
        {
            assertTrue(graph.connect(new RelationshipEdge(), aLink[0], aLink[0].getLocationOnGraph(), aLink[1],
                    aLink[1].getLocationOnGraph()));
        }
        return graph;
    }

    private static EntityNode addEntity(IGraph graph, String name, double x, double y)
    {
        EntityNode entity = new EntityNode();
        entity.getName().setText(name);
        entity.setColumns(new EntityColumns(List.of(new EntityColumn("c1", "id", "INTEGER", true, false, true, false),
                new EntityColumn("c2", "label", "VARCHAR(80)", false, false, false, false))));
        assertTrue(graph.addNode(entity, new Point2D.Double(x, y)));
        return entity;
    }
}
