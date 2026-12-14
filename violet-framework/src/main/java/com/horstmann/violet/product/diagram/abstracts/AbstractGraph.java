/*
 Violet - A program for editing UML diagrams.

 Copyright (C) 2007 Cay S. Horstmann (http://horstmann.com)
 Alexandre de Pellegrin (http://alexdp.free.fr);

 This program is free software; you can redistribute it and/or modify
 it under the terms of the GNU General Public License as published by
 the Free Software Foundation; either version 2 of the License, or
 (at your option) any later version.

 This program is distributed in the hope that it will be useful,
 but WITHOUT ANY WARRANTY; without even the implied warranty of
 MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 GNU General Public License for more details.

 You should have received a copy of the GNU General Public License
 along with this program; if not, write to the Free Software
 Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA  02111-1307  USA
 */

package com.horstmann.violet.product.diagram.abstracts;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.beans.Transient;
import java.io.Serializable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.IdentityHashMap;
import java.util.function.Predicate;

import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.edge.SegmentedLineEdge;
import com.horstmann.violet.product.diagram.abstracts.edge.SharedLineParts;
import com.horstmann.violet.product.diagram.abstracts.node.AbstractNode;
import com.horstmann.violet.product.diagram.abstracts.node.IContainingNode;
import com.horstmann.violet.product.diagram.abstracts.node.IMovableLabelNode;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.node.IRotatableNode;
import com.horstmann.violet.product.diagram.common.AbstractBasicShapeNode;
import com.horstmann.violet.product.diagram.common.BasicArrowNode;
import com.horstmann.violet.product.diagram.common.BasicEllipseNode;
import com.horstmann.violet.product.diagram.common.BasicPolygonNode;
import com.horstmann.violet.product.diagram.common.BasicRectangleNode;
import com.horstmann.violet.product.diagram.common.ContainerNode;
import com.horstmann.violet.product.diagram.common.FreeTextNode;
import com.horstmann.violet.product.diagram.common.GenericEdge;
import com.horstmann.violet.product.diagram.common.ImageNode;
import com.horstmann.violet.product.diagram.common.NoteNode;
import com.horstmann.violet.product.diagram.common.ShapeNode;
import com.horstmann.violet.product.diagram.common.IStrokeNode;
import com.horstmann.violet.product.diagram.common.LineNode;
import com.horstmann.violet.product.diagram.common.MarkerNode;
import com.horstmann.violet.framework.util.LineThickness;

/**
 * A graph consisting of selectable nodes and edges.
 */
public abstract class AbstractGraph implements Serializable, Cloneable, IGraph
{
    /**
     * Constructs a graph with no nodes or edges.
     */
    public AbstractGraph()
    {
        nodes = new ArrayList<INode>();
        edges = new ArrayList<IEdge>();
    }

    @Override
    public INode findNode(Point2D p)
    {
        GeometryCache.begin();
        try
        {
            INode marker = findMarker(p);
            return marker != null ? marker : findNodeUnderMarkers(p);
        }
        finally
        {
            GeometryCache.end();
        }
    }

    /**
     * @return the most recent marker stroke or line passing at this point, or null
     */
    private INode findMarker(Point2D p)
    {
        for (INode n : getAllNodes())
        {
            if (n instanceof IStrokeNode && ((IStrokeNode) n).isOnStroke(p))
            {
                return n;
            }
        }
        return null;
    }

    @Override
    public INode findNodeUnderMarkers(Point2D p)
    {
        GeometryCache.begin();
        try
        {
            return findNodeUnderMarkersInPass(p);
        }
        finally
        {
            GeometryCache.end();
        }
    }

    private INode findNodeUnderMarkersInPass(Point2D p)
    {
        // Free texts are on top : they are found first
        // Containers are in background : they are only found if no other node is at this point
        // The text a node draws outside its bounds comes between both
        INode foundNode = null;
        INode foundByLabel = null;
        IContainingNode smallestContainer = null;
        for (INode n : getAllNodes())
        {
            if (n instanceof IStrokeNode)
            {
                continue;
            }
            Point2D locationOnGraph = n.getLocationOnGraph();
            Rectangle2D bounds = n.getBounds();
            Rectangle2D boundsToCheck = new Rectangle2D.Double(locationOnGraph.getX(), locationOnGraph.getY(), bounds.getWidth(),
                    bounds.getHeight());
            if (!boundsToCheck.contains(p))
            {
                Rectangle2D labelBounds = n.getOutsideLabelBounds();
                if (foundByLabel == null && labelBounds != null && labelBounds.contains(p))
                {
                    foundByLabel = n;
                }
                // A pin lies on the border, at the end of a leg: it catches the mouse all around it
                if (foundByLabel == null && n.findPin(p) != null)
                {
                    foundByLabel = n;
                }
                continue;
            }
            if (n instanceof FreeTextNode)
            {
                // A turned text only catches the mouse on itself, not in the corners of its bounds (it is always on the graph)
                if (n.contains(p))
                {
                    return n;
                }
                continue;
            }
            if (n instanceof IRotatableNode && ((IRotatableNode) n).getRotationDegrees() != 0 && !n.contains(p))
            {
                continue; // a turned node only catches the mouse on itself, not in the corners of its bounds
            }
            if (!IContainingNode.isContaining(n))
            {
                foundNode = foundNode == null ? n : foundNode;
                continue;
            }
            IContainingNode aContainer = (IContainingNode) n;
            if (smallestContainer == null || aContainer.getArea() < smallestContainer.getArea())
            {
                smallestContainer = aContainer;
            }
        }
        if (foundNode == null)
        {
            foundNode = foundByLabel;
        }
        return foundNode != null ? foundNode : smallestContainer;
    }

    @Override
    public INode findNode(Id id)
    {
        for (INode n : getAllNodes())
        {
            if (n.getId().equals(id)) return n;
        }
        return null;
    }

    @Override
    public IEdge findEdge(Point2D p)
    {
        GeometryCache.begin();
        try
        {
            for (IEdge e : edges)
            {
                if (isNear(e, p) && e.contains(p) && !isLineOnNodeLabel(e, p) && !isLineUnderMarker(e, p)) return e;
            }
            return null;
        }
        finally
        {
            GeometryCache.end();
        }
    }

    /**
     * @return false when the point is far from the edge, which then needs no exact (and costly) hit test; always true without
     *         the geometry cache, so that its bounds aren't computed each time
     */
    private boolean isNear(IEdge e, Point2D p)
    {
        if (!GeometryCache.isActive())
        {
            return true;
        }
        Rectangle2D bounds = e.getBounds();
        return bounds == null || new Rectangle2D.Double(bounds.getX() - HIT_MARGIN, bounds.getY() - HIT_MARGIN,
                bounds.getWidth() + 2 * HIT_MARGIN, bounds.getHeight() + 2 * HIT_MARGIN).contains(p);
    }

    /**
     * A marker stroke is upon the edges, so it is taken rather than them; their transition points can still be dragged
     */
    private boolean isLineUnderMarker(IEdge e, Point2D p)
    {
        return e.findTransitionPoint(p) == null && findMarker(p) != null;
    }

    /**
     * The text of a node crossed by a line (a flow leaving the bottom of an event) is taken rather than this line, so that it can
     * be dragged away; the texts of the edge and its transition points stay first
     */
    private boolean isLineOnNodeLabel(IEdge e, Point2D p)
    {
        if (e instanceof IMovableLabelElement && ((IMovableLabelElement) e).findLabel(p) != null)
        {
            return false;
        }
        if (e.findTransitionPoint(p) != null)
        {
            return false;
        }
        INode node = findNode(p);
        return node instanceof IMovableLabelNode && ((IMovableLabelNode) node).findLabel(p) != null;
    }

    @Override
    public IEdge findEdge(Id id)
    {
        for (IEdge e : edges)
        {
            if (e.getId().equals(id)) return e;
        }
        return null;
    }
    
    


    /**
     * Lists the nodes in the order they are painted : the most recent ones upon the oldest ones, as {@link #findNode(Point2D)}
     * finds them first. Children come before their parent, which paints them again upon its background.
     *
     * @return all the nodes, from the bottom to the top
     */
    private List<INode> getNodesFromBottomToTop()
    {
        List<INode> orderedNodes = new ArrayList<INode>();
        for (INode aNode : this.nodes)
        {
            addChildrenThenNode(aNode, orderedNodes);
        }
        return orderedNodes;
    }

    private void addChildrenThenNode(INode node, List<INode> orderedNodes)
    {
        for (INode aChild : node.getChildren())
        {
            addChildrenThenNode(aChild, orderedNodes);
        }
        orderedNodes.add(node);
    }

    @Override
    public void draw(Graphics2D g2)
    {
        draw(g2, null);
    }

    @Override
    public void draw(Graphics2D g2, Predicate<Object> isDrawn)
    {
        GeometryCache.begin();
        try
        {
            InvertedTextZone.begin(this, g2);
            try
            {
                drawInPass(g2, isDrawn);
            }
            finally
            {
                InvertedTextZone.end();
            }
        }
        finally
        {
            GeometryCache.end();
        }
    }

    /**
     * How a diagram may be drawn in layers while something is dragged, see
     * {@link #getChangingElements(Collection, Collection)}
     */
    protected enum LayeredDrawing
    {
        /** Anything may change: everything is drawn at each step */
        NONE,
        /**
         * Elements placed only by the user: what changes are the dragged elements, their ancestors and descendants, the edges
         * linked to them, and the edges sharing a node with those (their ends are spread along the same sides)
         */
        NEIGHBORS,
        /**
         * Edges routed according to all the nodes: every edge may change, and the nodes linked to the dragged ones (see
         * {@link AbstractGraph#isPlacedByNeighbors(INode)})
         */
        ALL_EDGES
    }

    /**
     * @return how this diagram may be drawn in layers while something is dragged; none by default
     */
    protected LayeredDrawing getLayeredDrawing()
    {
        return LayeredDrawing.NONE;
    }

    /**
     * @return true if the node places itself according to the nodes it is linked to (a synchronization bar spans them): it then
     *         changes with them, and so do the nodes linked to it
     */
    protected boolean isPlacedByNeighbors(INode node)
    {
        return false;
    }

    @Override
    public Predicate<Object> getChangingElements(Collection<INode> movingNodes, Collection<IEdge> movingEdges)
    {
        LayeredDrawing layeredDrawing = getLayeredDrawing();
        if (layeredDrawing == LayeredDrawing.NONE)
        {
            return null;
        }
        // The texts upon a filled node are drawn white (InvertedTextZone): moving it, or what lies upon it, changes the drawing
        // of the texts of the elements that don't move, where it comes upon them. Their places are watched (a pixel art made
        // of rectangles has none), and everything is drawn when a moved node lies upon one of them.
        List<Rectangle2D> stillTexts = List.of();
        if (isTouchingAFilledNode(movingNodes))
        {
            stillTexts = getTextsOfStillElements(movingNodes, movingEdges);
            if (isAnyUpon(movingNodes, stillTexts))
            {
                return null;
            }
        }
        Set<Object> changing = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
        for (INode aNode : movingNodes)
        {
            addWithDescendants(aNode, changing);
            for (INode aParent = aNode.getParent(); aParent != null; aParent = aParent.getParent())
            {
                changing.add(aParent);
            }
        }
        // In one pass: the bounds of the edges are asked, and their routes then computed once
        GeometryCache.begin();
        try
        {
            if (layeredDrawing == LayeredDrawing.ALL_EDGES)
            {
                return getChangingElementsAmongRoutedEdges(movingNodes, movingEdges, changing, stillTexts);
            }
            return getChangingElementsAmongNeighbors(movingEdges, changing, stillTexts);
        }
        finally
        {
            GeometryCache.end();
        }
    }

    /**
     * What a gesture may change in a diagram whose elements are placed only by the user ({@link LayeredDrawing#NEIGHBORS})
     *
     * @param changing the moved nodes with their descendants and ancestors; completed here
     */
    private Predicate<Object> getChangingElementsAmongNeighbors(Collection<IEdge> movingEdges, Set<Object> changing,
            List<Rectangle2D> stillTexts)
    {
        List<INode> moved = new ArrayList<INode>();
        for (Object anElement : changing)
        {
            moved.add((INode) anElement);
        }
        List<Rectangle2D> nodesDrawnUpon = addElementsDrawnUponChangingNodes(changing);
        nodesDrawnUpon.addAll(stillTexts);
        // Drawn upon the edges: they must stay upon the changing ones
        for (INode aNode : getAllNodes())
        {
            if (isDrawnUponEdges(aNode))
            {
                changing.add(aNode);
            }
        }
        Set<INode> neighbors = Collections.newSetFromMap(new IdentityHashMap<INode, Boolean>());
        List<IEdge> changingEdges = new ArrayList<IEdge>();
        Set<IEdge> movingEdgeSet = Collections.newSetFromMap(new IdentityHashMap<IEdge, Boolean>());
        movingEdgeSet.addAll(movingEdges);
        for (IEdge anEdge : this.edges)
        {
            if (changing.contains(anEdge.getStartNode()) || changing.contains(anEdge.getEndNode()) || movingEdgeSet.contains(anEdge))
            {
                changingEdges.add(anEdge);
                neighbors.add(anEdge.getStartNode());
                neighbors.add(anEdge.getEndNode());
            }
        }
        changing.addAll(changingEdges);
        for (IEdge anEdge : this.edges)
        {
            if (neighbors.contains(anEdge.getStartNode()) || neighbors.contains(anEdge.getEndNode()))
            {
                changing.add(anEdge);
            }
        }
        addEdgesLyingUponChangingOnes(changing);
        if (nodesDrawnUpon.isEmpty())
        {
            return changing::contains;
        }
        return new ChangingElements(changing, moved, null, List.of(), List.of(), nodesDrawnUpon);
    }

    /**
     * The changing elements are drawn upon the image of the others during a gesture: the nodes drawn upon a changing node (a node
     * sent to the background, a shape used as a container, with other nodes lying upon it) must change with it, else they
     * disappeared under it while it was moved, resized or its text dragged (user's report, 2026-12-08); so must the nodes drawn
     * upon those, and the edges crossing them (drawn after every node).
     *
     * @param changing the changing elements; completed here
     * @return the bounds of the nodes drawn after a changing node but lying elsewhere: the answer is valid only while no moved node
     *         comes upon them
     */
    private List<Rectangle2D> addElementsDrawnUponChangingNodes(Set<Object> changing)
    {
        List<Rectangle2D> drawnUpon = new ArrayList<Rectangle2D>();
        List<Rectangle2D> changingAreas = new ArrayList<Rectangle2D>();
        boolean isAdded = false;
        for (INode aNode : getNodesInDrawingOrder())
        {
            Rectangle2D bounds = getDrawnBoundsOnGraph(aNode);
            if (changing.contains(aNode))
            {
                changingAreas.add(bounds);
            }
            else if (!changingAreas.isEmpty())
            {
                if (changingAreas.stream().anyMatch(bounds::intersects))
                {
                    addWithDescendants(aNode, changing);
                    changingAreas.add(bounds);
                    isAdded = true;
                }
                else
                {
                    drawnUpon.add(bounds);
                }
            }
        }
        if (!isAdded)
        {
            // Nothing drawn upon a changing node
            return drawnUpon;
        }
        for (IEdge anEdge : this.edges)
        {
            if (!changing.contains(anEdge))
            {
                Rectangle2D bounds = anEdge.getBounds();
                if (bounds != null && changingAreas.stream().anyMatch(bounds::intersects))
                {
                    changing.add(anEdge);
                }
            }
        }
        return drawnUpon;
    }

    /**
     * @return the nodes in the order {@link #draw(Graphics2D, Predicate)} draws them (containers, largest first, then by Z), but
     *         for the nodes drawn upon the edges
     */
    private List<INode> getNodesInDrawingOrder()
    {
        List<INode> nodes = getNodesFromBottomToTop();
        List<INode> ordered = new ArrayList<INode>();
        List<IContainingNode> containerNodes = new ArrayList<IContainingNode>();
        for (INode aNode : nodes)
        {
            if (IContainingNode.isContaining(aNode))
            {
                containerNodes.add((IContainingNode) aNode);
            }
        }
        containerNodes.sort(Comparator.comparingDouble(IContainingNode::getArea).reversed());
        ordered.addAll(containerNodes);
        List<INode> nodesByZ = new ArrayList<INode>(nodes);
        nodesByZ.sort(Comparator.comparingInt(INode::getZ));
        for (INode aNode : nodesByZ)
        {
            if (!IContainingNode.isContaining(aNode) && !isDrawnUponEdges(aNode))
            {
                ordered.add(aNode);
            }
        }
        return ordered;
    }

    /**
     * @return the bounds of the node on the graph, with the text it draws outside
     */
    private static Rectangle2D getDrawnBoundsOnGraph(INode node)
    {
        Rectangle2D bounds = getBoundsOnGraph(node);
        Rectangle2D outside = node.getOutsideLabelBounds();
        if (outside != null && !outside.isEmpty())
        {
            bounds.add(outside);
        }
        return bounds;
    }

    /**
     * An edge leaves to the edge before it the parts of its line lying upon it (SharedLineParts): what it draws changes with that
     * edge
     *
     * @return the edges added
     */
    private List<IEdge> addEdgesLyingUponChangingOnes(Set<Object> changing)
    {
        Set<INode> nodes = Collections.newSetFromMap(new IdentityHashMap<INode, Boolean>());
        for (IEdge anEdge : this.edges)
        {
            if (changing.contains(anEdge))
            {
                nodes.add(anEdge.getStartNode());
                nodes.add(anEdge.getEndNode());
            }
        }
        List<IEdge> added = new ArrayList<IEdge>();
        for (IEdge anEdge : this.edges)
        {
            if (!changing.contains(anEdge) && anEdge instanceof SegmentedLineEdge
                    && (nodes.contains(anEdge.getStartNode()) || nodes.contains(anEdge.getEndNode()))
                    && new SharedLineParts((SegmentedLineEdge) anEdge).isLyingUpon(changing::contains))
            {
                added.add(anEdge);
            }
        }
        changing.addAll(added);
        return added;
    }

    /**
     * What a gesture may change in a diagram whose edges are routed according to all the nodes ({@link LayeredDrawing#ALL_EDGES}),
     * as long as the moved nodes stay near where they were (user's report, 2026-12-04: a drag in a BPMN diagram drew every edge
     * again at each step). An automatic route only weighs the nodes lying in the box of its two nodes (its paths, one or two
     * bends, never leave it); it is chosen together with the routes of the other edges of its nodes, and its ends are spread
     * along their sides with theirs. So an edge may change only if an edge at most three edges away from it (two edges are
     * neighbors when they share a node), itself included, touches a moved node, is moved, or has the box of its nodes in reach of
     * the moved nodes. The answer is a {@link ChangingElements}, valid while the moved nodes stay in that reach: the editor asks it
     * again once they leave it.
     *
     * @param changing the moved nodes with their descendants and ancestors, and the nodes drawn upon the edges; completed here
     */
    private Predicate<Object> getChangingElementsAmongRoutedEdges(Collection<INode> movingNodes, Collection<IEdge> movingEdges,
            Set<Object> changing, List<Rectangle2D> stillTexts)
    {
        Set<INode> moved = Collections.newSetFromMap(new IdentityHashMap<INode, Boolean>());
        for (INode aNode : movingNodes)
        {
            Set<Object> withDescendants = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
            addWithDescendants(aNode, withDescendants);
            for (Object aDescendant : withDescendants)
            {
                moved.add((INode) aDescendant);
            }
            for (INode aParent = aNode.getParent(); aParent != null; aParent = aParent.getParent())
            {
                moved.add(aParent);
            }
        }
        // The nodes placed by their neighbors, and so on (they change with them)
        boolean isGrowing = true;
        while (isGrowing)
        {
            isGrowing = false;
            for (IEdge anEdge : this.edges)
            {
                INode start = anEdge.getStartNode();
                INode end = anEdge.getEndNode();
                if (start == null || end == null)
                {
                    continue;
                }
                boolean isStartChanging = moved.contains(start) || changing.contains(start);
                boolean isEndChanging = moved.contains(end) || changing.contains(end);
                if (isStartChanging && (isPlacedByNeighbors(end) || isPlacedByNeighbors(start)) && moved.add(end))
                {
                    isGrowing = true;
                }
                if (isEndChanging && (isPlacedByNeighbors(start) || isPlacedByNeighbors(end)) && moved.add(start))
                {
                    isGrowing = true;
                }
            }
        }
        changing.addAll(moved);
        List<Rectangle2D> nodesDrawnUpon = addElementsDrawnUponChangingNodes(changing);
        nodesDrawnUpon.addAll(stillTexts);
        // Where the moved nodes may go before the answer has to be asked again
        Rectangle2D reach = null;
        for (INode aNode : moved)
        {
            Rectangle2D bounds = getBoundsOnGraph(aNode);
            reach = reach == null ? bounds : reach.createUnion(bounds);
        }
        if (reach != null)
        {
            reach = new Rectangle2D.Double(reach.getX() - ChangingElements.REACH_MARGIN, reach.getY() - ChangingElements.REACH_MARGIN,
                    reach.getWidth() + 2 * ChangingElements.REACH_MARGIN, reach.getHeight() + 2 * ChangingElements.REACH_MARGIN);
        }
        // The edges touching what changes, or whose route weighs what may lie in reach
        Set<IEdge> movingEdgeSet = Collections.newSetFromMap(new IdentityHashMap<IEdge, Boolean>());
        movingEdgeSet.addAll(movingEdges);
        Set<IEdge> changingEdges = Collections.newSetFromMap(new IdentityHashMap<IEdge, Boolean>());
        Map<INode, List<IEdge>> edgesOfNode = new IdentityHashMap<INode, List<IEdge>>();
        for (IEdge anEdge : this.edges)
        {
            INode start = anEdge.getStartNode();
            INode end = anEdge.getEndNode();
            for (INode anEnd : new INode[] { start, end })
            {
                if (anEnd != null)
                {
                    edgesOfNode.computeIfAbsent(anEnd, n -> new ArrayList<IEdge>()).add(anEdge);
                }
            }
            if (movingEdgeSet.contains(anEdge) || moved.contains(start) || moved.contains(end)
                    || (reach != null && getRouteBox(anEdge).intersects(reach)))
            {
                changingEdges.add(anEdge);
            }
        }
        // And those up to three edges away from them
        Set<IEdge> frontier = new java.util.LinkedHashSet<IEdge>(changingEdges);
        for (int hop = 0; hop < ROUTE_DEPENDENCY_HOPS && !frontier.isEmpty(); hop++)
        {
            Set<IEdge> next = new java.util.LinkedHashSet<IEdge>();
            for (IEdge anEdge : frontier)
            {
                for (INode anEnd : new INode[] { anEdge.getStartNode(), anEdge.getEndNode() })
                {
                    for (IEdge aNeighbor : edgesOfNode.getOrDefault(anEnd, Collections.<IEdge> emptyList()))
                    {
                        if (changingEdges.add(aNeighbor))
                        {
                            next.add(aNeighbor);
                        }
                    }
                }
            }
            frontier = next;
        }
        changing.addAll(changingEdges);
        changingEdges.addAll(addEdgesLyingUponChangingOnes(changing));
        // The notes, free texts and markers are drawn upon the edges: those that the changing elements touch, or nearly, change
        // too; the others stay drawn once as long as nothing that changes comes upon them (ChangingElements checks it)
        List<Rectangle2D> changingAreas = new ArrayList<Rectangle2D>();
        for (INode aNode : moved)
        {
            changingAreas.add(getBoundsOnGraph(aNode));
        }
        for (IEdge anEdge : changingEdges)
        {
            changingAreas.add(anEdge.getBounds());
        }
        List<Rectangle2D> staticOverlays = new ArrayList<Rectangle2D>();
        for (INode aNode : getAllNodes())
        {
            if (!isDrawnUponEdges(aNode) || moved.contains(aNode))
            {
                continue;
            }
            Rectangle2D bounds = getBoundsOnGraph(aNode);
            Rectangle2D near = new Rectangle2D.Double(bounds.getX() - OVERLAY_MARGIN, bounds.getY() - OVERLAY_MARGIN,
                    bounds.getWidth() + 2 * OVERLAY_MARGIN, bounds.getHeight() + 2 * OVERLAY_MARGIN);
            if (changingAreas.stream().anyMatch(near::intersects))
            {
                changing.add(aNode);
            }
            else
            {
                staticOverlays.add(bounds);
            }
        }
        List<IEdge> watchedEdges = new ArrayList<IEdge>(changingEdges);
        return new ChangingElements(changing, new ArrayList<INode>(moved), reach, watchedEdges, staticOverlays, nodesDrawnUpon);
    }

    /**
     * @return true for the nodes drawn upon the edges: notes, free texts, markers and lines
     */
    private static boolean isDrawnUponEdges(INode node)
    {
        return node instanceof NoteNode || node instanceof FreeTextNode || node instanceof IStrokeNode;
    }

    /** How near the changing elements a note, a free text or a marker must lie to be drawn again at each step, on the graph */
    private static final double OVERLAY_MARGIN = 100;

    /**
     * @return the box of the nodes of an edge, their names drawn outside included: where its automatic paths lie
     */
    private static Rectangle2D getRouteBox(IEdge edge)
    {
        Rectangle2D box = null;
        for (INode anEnd : new INode[] { edge.getStartNode(), edge.getEndNode() })
        {
            if (anEnd == null)
            {
                continue;
            }
            Rectangle2D bounds = getBoundsOnGraph(anEnd);
            Rectangle2D outside = anEnd.getOutsideLabelBounds();
            if (outside != null && !outside.isEmpty())
            {
                bounds.add(outside);
            }
            box = box == null ? bounds : box.createUnion(bounds);
        }
        if (box == null)
        {
            return new Rectangle2D.Double();
        }
        // A path may run along the border of the box: a node touching it counts
        return new Rectangle2D.Double(box.getX() - 1, box.getY() - 1, box.getWidth() + 2, box.getHeight() + 2);
    }

    /** How far, in edges, the change of an edge's route may spread (routed together, then ends spread along the same side) */
    private static final int ROUTE_DEPENDENCY_HOPS = 2;

    /**
     * @return true if one of the nodes, or of their descendants, is filled with its border color, or lies upon such a node
     */
    private boolean isTouchingAFilledNode(Collection<INode> movingNodes)
    {
        List<Rectangle2D> filledBounds = null;
        for (INode aNode : getAllNodes())
        {
            if (InvertedTextZone.isFilled(aNode))
            {
                if (filledBounds == null)
                {
                    filledBounds = new ArrayList<Rectangle2D>();
                }
                filledBounds.add(getBoundsOnGraph(aNode));
            }
        }
        if (filledBounds == null)
        {
            return false;
        }
        Set<Object> moving = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
        for (INode aNode : movingNodes)
        {
            addWithDescendants(aNode, moving);
        }
        for (Object anElement : moving)
        {
            INode aNode = (INode) anElement;
            if (InvertedTextZone.isFilled(aNode))
            {
                return true;
            }
            Rectangle2D bounds = getBoundsOnGraph(aNode);
            for (Rectangle2D aFilled : filledBounds)
            {
                if (aFilled.intersects(bounds))
                {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * @return where the elements that don't change while these move (neither one of them, a descendant nor an ancestor) draw
     *         a visible text, on the graph
     */
    private List<Rectangle2D> getTextsOfStillElements(Collection<INode> movingNodes, Collection<IEdge> movingEdges)
    {
        Set<Object> changing = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
        for (INode aNode : movingNodes)
        {
            addWithDescendants(aNode, changing);
            for (INode aParent = aNode.getParent(); aParent != null; aParent = aParent.getParent())
            {
                changing.add(aParent);
            }
        }
        changing.addAll(movingEdges);
        return InvertedTextZone.getVisibleTextAreas(this, anElement -> !changing.contains(anElement));
    }

    /**
     * @return true if one of the nodes, or of their descendants, lies upon one of the areas
     */
    private boolean isAnyUpon(Collection<INode> movingNodes, List<Rectangle2D> areas)
    {
        if (areas.isEmpty())
        {
            return false;
        }
        Set<Object> moving = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
        for (INode aNode : movingNodes)
        {
            addWithDescendants(aNode, moving);
        }
        for (Object anElement : moving)
        {
            INode aNode = (INode) anElement;
            Rectangle2D drawn = getBoundsOnGraph(aNode);
            Rectangle2D outside = aNode.getOutsideLabelBounds();
            if (outside != null && !outside.isEmpty())
            {
                drawn = drawn.createUnion(outside);
            }
            for (Rectangle2D anArea : areas)
            {
                if (anArea.intersects(drawn))
                {
                    return true;
                }
            }
        }
        return false;
    }

    private static Rectangle2D getBoundsOnGraph(INode node)
    {
        Point2D location = node.getLocationOnGraph();
        Rectangle2D bounds = node.getBounds();
        return new Rectangle2D.Double(location.getX(), location.getY(), bounds.getWidth(), bounds.getHeight());
    }

    private static void addWithDescendants(INode node, Set<Object> nodes)
    {
        nodes.add(node);
        for (INode aChild : node.getChildren())
        {
            addWithDescendants(aChild, nodes);
        }
    }

    /**
     * @return the part of the graph to paint, enlarged by a margin, or null to paint everything (an export, an image without
     *         clip, or the optimizations turned off)
     */
    private Rectangle2D getCullingArea(Graphics2D g2)
    {
        if (!GeometryCache.isActive())
        {
            return null;
        }
        Rectangle clip = g2.getClipBounds();
        if (clip == null)
        {
            return null;
        }
        return new Rectangle2D.Double(clip.getX() - CULLING_MARGIN, clip.getY() - CULLING_MARGIN,
                clip.getWidth() + 2 * CULLING_MARGIN, clip.getHeight() + 2 * CULLING_MARGIN);
    }

    /**
     * @return true if the node may paint something in the area (or there is no area): the node itself, or its text outside
     */
    private boolean isInArea(INode n, Rectangle2D area)
    {
        if (area == null)
        {
            return true;
        }
        Point2D locationOnGraph = n.getLocationOnGraph();
        Rectangle2D bounds = n.getBounds();
        if (area.intersects(locationOnGraph.getX(), locationOnGraph.getY(), Math.max(1, bounds.getWidth()),
                Math.max(1, bounds.getHeight())))
        {
            return true;
        }
        Rectangle2D labelBounds = n.getOutsideLabelBounds();
        return labelBounds != null && area.intersects(labelBounds);
    }

    /**
     * @return true if the edge may paint something in the area (or there is no area)
     */
    private boolean isInArea(IEdge e, Rectangle2D area)
    {
        if (area == null)
        {
            return true;
        }
        Rectangle2D bounds = e.getBounds();
        return bounds == null || area.intersects(bounds.getX(), bounds.getY(), Math.max(1, bounds.getWidth()),
                Math.max(1, bounds.getHeight()));
    }

    private void drawInPass(Graphics2D g2, Predicate<Object> isDrawn)
    {
        Rectangle2D area = getCullingArea(g2);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        List<INode> specialNodes = new ArrayList<INode>();
        Collection<INode> nodes = getNodesFromBottomToTop();

        // Containers are always drawn in background, the smallest ones upon the largest ones
        List<IContainingNode> containerNodes = new ArrayList<IContainingNode>();
        for (INode n : nodes)
        {
            if (IContainingNode.isContaining(n))
            {
                containerNodes.add((IContainingNode) n);
            }
        }
        containerNodes.sort(Comparator.comparingDouble(IContainingNode::getArea).reversed());
        for (IContainingNode aContainer : containerNodes)
        {
            if ((isDrawn == null || isDrawn.test(aContainer)) && isInArea(aContainer, area))
            {
                aContainer.draw(g2);
            }
        }

        // By increasing Z, in the bottom to top order at the same Z (a stable sort): one pass instead of one per Z
        List<INode> nodesByZ = new ArrayList<INode>(nodes);
        nodesByZ.sort(Comparator.comparingInt(INode::getZ));
        for (INode n : nodesByZ)
        {
            if (IContainingNode.isContaining(n))
            {
                // Already drawn
            }
            else if (n instanceof NoteNode || n instanceof FreeTextNode || n instanceof IStrokeNode)
            {
                specialNodes.add(n);
            }
            else if ((isDrawn == null || isDrawn.test(n)) && isInArea(n, area))
            {
                Stroke savedStroke = g2.getStroke();
                if (n instanceof AbstractNode && LineThickness.getDrawnWidth(((AbstractNode) n).getBorderWidth()) > 1)
                {
                    g2.setStroke(new BasicStroke(LineThickness.getDrawnWidth(((AbstractNode) n).getBorderWidth())));
                }
                n.draw(g2);
                g2.setStroke(savedStroke);
            }
        }

        for (int i = 0; i < edges.size(); i++)
        {
            IEdge e = (IEdge) edges.get(i);
            if ((isDrawn == null || isDrawn.test(e)) && isInArea(e, area))
            {
                e.draw(g2);
            }
        }
        // Special nodes are always drawn upon other elements
        for (INode n : specialNodes)
        {
            if ((isDrawn != null && !isDrawn.test(n)) || !isInArea(n, area))
            {
                continue;
            }
            // Translate g2 if node has parent
            Point2D nodeLocationOnGraph = n.getLocationOnGraph();
            Point2D nodeLocation = n.getLocation();
            Point2D g2Location = new Point2D.Double(nodeLocationOnGraph.getX() - nodeLocation.getX(), nodeLocationOnGraph.getY()
                    - nodeLocation.getY());
            AffineTransform savedTransform = g2.getTransform();
            g2.translate(g2Location.getX(), g2Location.getY());
            Stroke savedSpecialStroke = g2.getStroke();
            if (n instanceof AbstractNode && LineThickness.getDrawnWidth(((AbstractNode) n).getBorderWidth()) > 1)
            {
                g2.setStroke(new BasicStroke(LineThickness.getDrawnWidth(((AbstractNode) n).getBorderWidth())));
            }
            n.draw(g2);
            g2.setStroke(savedSpecialStroke);
            // Restore g2 original location, exactly (an opposite translation leaves a remainder, see StyledTextLayout.draw)
            g2.setTransform(savedTransform);
        }

    }

    /*
     * (non-Javadoc)
     * 
     * @see com.horstmann.violet.product.diagram.abstracts.IGraph#getBounds()
     */
    public Rectangle2D getClipBounds()
    {
        GeometryCache.begin();
        try
        {
            return getClipBoundsInPass();
        }
        finally
        {
            GeometryCache.end();
        }
    }

    private Rectangle2D getClipBoundsInPass()
    {
        Rectangle2D r = null;
        for (INode n : nodes)
        {
            Rectangle2D b = n.getBounds();
            if (r == null) r = b;
            else r.add(b);
            Rectangle2D labelBounds = n.getOutsideLabelBounds();
            if (labelBounds != null) r.add(labelBounds);
        }
        for (IEdge e : edges)
        {
            r.add(e.getBounds());
        }
        return r == null ? new Rectangle2D.Double() : new Rectangle2D.Double(r.getX(), r.getY(), r.getWidth(), r.getHeight());
    }

    @Override
    public void setBounds(Rectangle2D newValue)
    {
        minBounds = newValue;
    }

    @Override
    public abstract List<INode> getNodePrototypes();

    @Override
    public abstract List<IEdge> getEdgePrototypes();

    @Override
    public List<IEdge> getEdgePrototypes(INode start, INode end)
    {
        List<IEdge> possibleEdges = new ArrayList<IEdge>();
        if (!isCommonNode(start) && !isCommonNode(end))
        {
            for (IEdge aPrototype : getEdgePrototypes())
            {
                if (!(aPrototype instanceof GenericEdge) && isAllowedByRules(aPrototype, start, end))
                {
                    possibleEdges.add(aPrototype);
                }
            }
        }
        if (possibleEdges.isEmpty())
        {
            for (IEdge aPrototype : getEdgePrototypes())
            {
                if (aPrototype instanceof GenericEdge)
                {
                    possibleEdges.add(aPrototype);
                }
            }
        }
        return possibleEdges;
    }

    @Override
    public Collection<INode> getAllNodes()
    {
        // Asked by each lookup of a node, and by some nodes while they are drawn: listed once per pass over the graph
        @SuppressWarnings("unchecked")
        Collection<INode> cachedNodes = (Collection<INode>) GeometryCache.get(this, ALL_NODES_CACHE_KEY);
        if (cachedNodes != null)
        {
            return cachedNodes;
        }
        ArrayDeque<INode> fifo = new ArrayDeque<INode>(nodes);
        List<INode> allNodes = new ArrayList<INode>(nodes);
        while (!fifo.isEmpty())
        {
            INode nodeToInspect = fifo.poll();
            List<INode> children = nodeToInspect.getChildren();
            fifo.addAll(children);
            allNodes.addAll(children);
        }
        // Let's have children first
        Collections.reverse(allNodes);
        Collection<INode> result = Collections.unmodifiableCollection(allNodes);
        GeometryCache.put(this, ALL_NODES_CACHE_KEY, result);
        return result;
    }

    @Override
    public Collection<IEdge> getAllEdges()
    {
        return Collections.unmodifiableCollection(edges);
    }

    @Override
    public boolean addNode(INode newNode, Point2D p)
    {
        newNode.setId(new Id());
        newNode.setGraph(this);

        // Calculate location offset for cropped nodes (e.g. ImageNode)
        // so that the visible top-left corner matches the paste point 'p'.
        Point2D locationOnGraph = newNode.getLocationOnGraph();
        Point2D rawLocation = newNode.getLocation();
        double offsetX = locationOnGraph.getX() - rawLocation.getX();
        double offsetY = locationOnGraph.getY() - rawLocation.getY();
        Point2D adjustedPoint = new Point2D.Double(p.getX() - offsetX, p.getY() - offsetY);

        // Case 1 : Note, container, free text, image, marker nodes and shapes always attached to the graph
        if (isAlwaysOnGraph(newNode))
        {
            newNode.setLocation(adjustedPoint);
            nodes.add(newNode);
            return true;
        }
        // Case 2 : attached to an existing node (containers and free texts never have children)
        INode potentialParentNode = findNodeUnderMarkers(p);
        if (potentialParentNode != null && !IContainingNode.isContaining(potentialParentNode)
                && !(potentialParentNode instanceof FreeTextNode))
        {
            Point2D parentLocationOnGraph = potentialParentNode.getLocationOnGraph();
            Point2D relativeLocation = new Point2D.Double(adjustedPoint.getX() - parentLocationOnGraph.getX(), adjustedPoint.getY()
                    - parentLocationOnGraph.getY());
            return potentialParentNode.addChild(newNode, relativeLocation);
        }
        // Case 3 : attached directly to the graph
        newNode.setLocation(adjustedPoint);
        newNode.setParent(null);
        nodes.add(newNode);
        return true;
    }

    /**
     * @return true for a common element, which always goes on the graph itself, never into the node under it: note, grouping area,
     *         free text, image, marker or line, shape (shapes may overlap)
     */
    private boolean isAlwaysOnGraph(INode node)
    {
        return node instanceof NoteNode || node instanceof ContainerNode || node instanceof FreeTextNode || node instanceof ImageNode
                || node instanceof IStrokeNode || node instanceof ShapeNode || node instanceof AbstractBasicShapeNode;
    }

    /**
     * Same cases as {@link #addNode(INode, Point2D)}: a common element always goes on the graph, another node into the node found
     * there if it accepts it as a child ({@link INode#canAddChild(INode)}), else on the graph when nothing (or a grouping area, or a
     * free text) is there. A diagram refusing some nodes on the graph itself overrides both methods.
     */
    @Override
    public boolean canAddNode(INode newNode, Point2D p)
    {
        if (isAlwaysOnGraph(newNode))
        {
            return true;
        }
        INode potentialParentNode = findNodeUnderMarkers(p);
        if (potentialParentNode != null && !IContainingNode.isContaining(potentialParentNode)
                && !(potentialParentNode instanceof FreeTextNode))
        {
            return potentialParentNode.canAddChild(newNode);
        }
        return true;
    }

    /**
     * For the nodes this diagram lets change their parent ({@link #isMovedByDrop(INode)}): the node under the point, in the order
     * of {@link #findNode(Point2D)} (children first), that accepts the dragged node as a child; null if there is none.
     */
    @Override
    public INode findNewParentOnDrop(INode draggedNode, Point2D p)
    {
        if (!isMovedByDrop(draggedNode))
        {
            return null;
        }
        return findNodeTakingChild(draggedNode, p);
    }

    /**
     * @param node a node of this graph
     * @return true if the node, dragged and dropped on a node that accepts it as a child, moves into it (see
     *         {@link #findNewParentOnDrop(INode, Point2D)}); false by default
     */
    protected boolean isMovedByDrop(INode node)
    {
        return false;
    }

    private INode findNodeTakingChild(INode child, Point2D p)
    {
        for (INode aNode : getAllNodes())
        {
            if (aNode instanceof ContainerNode || aNode instanceof FreeTextNode || isSameOrDescendant(aNode, child))
            {
                continue;
            }
            Point2D locationOnGraph = aNode.getLocationOnGraph();
            Rectangle2D bounds = aNode.getBounds();
            Rectangle2D boundsOnGraph = new Rectangle2D.Double(locationOnGraph.getX(), locationOnGraph.getY(), bounds.getWidth(),
                    bounds.getHeight());
            if (boundsOnGraph.contains(p) && aNode.canAddChild(child))
            {
                return aNode;
            }
        }
        return null;
    }

    private boolean isSameOrDescendant(INode node, INode ancestor)
    {
        for (INode aNode = node; aNode != null; aNode = aNode.getParent())
        {
            if (aNode == ancestor)
            {
                return true;
            }
        }
        return false;
    }

    @Override
    public void changeParent(INode node, INode newParent, int rank)
    {
        INode oldParent = node.getParent();
        if (oldParent != null)
        {
            oldParent.removeChild(node);
        }
        else
        {
            this.nodes.remove(node);
        }
        if (newParent != null)
        {
            newParent.addChild(node, rank < 0 ? newParent.getChildren().size() : Math.min(rank, newParent.getChildren().size()));
            return;
        }
        node.setParent(null);
        node.setGraph(this);
        this.nodes.add(rank < 0 ? this.nodes.size() : Math.min(rank, this.nodes.size()), node);
    }

    @Override
    public int getRank(INode node)
    {
        INode parent = node.getParent();
        return parent == null ? this.nodes.indexOf(node) : parent.getChildren().indexOf(node);
    }

    @Override
    public void removeNode(INode... nodesToRemove)
    {
        // Step 1a : Remove nodes directly attach to the graph
        for (INode aNodeToRemove : nodesToRemove)
        {
            if (this.nodes.contains(aNodeToRemove))
            {
                this.nodes.remove(aNodeToRemove);
            }
        }
        // Step 1b : Remove nodes attach to other nodes as children
        for (INode aNode : getAllNodes())
        {
            for (INode aNodeToRemove : nodesToRemove)
            {
                List<INode> children = aNode.getChildren();
                if (children.contains(aNodeToRemove))
                {
                    aNode.removeChild(aNodeToRemove);
                }
            }
        }
        // Step 2 : Disconnect edges
        List<IEdge> edgesToRemove = new ArrayList<IEdge>();
        Collection<INode> allNodes = getAllNodes();
        for (IEdge anEdge : this.edges)
        {
            INode startingNode = anEdge.getStartNode();
            INode endingNode = anEdge.getEndNode();
            boolean isEdgeStillConnected = (allNodes.contains(startingNode) && allNodes.contains(endingNode));
            if (!isEdgeStillConnected)
            {
                edgesToRemove.add(anEdge);
            }
        }
        IEdge[] edgesToRemoveAsArray = edgesToRemove.toArray(new IEdge[edgesToRemove.size()]);
        removeEdge(edgesToRemoveAsArray);
    }

    @Override
    public boolean connect(IEdge e, INode start, Point2D startLocation, INode end, Point2D endLocation)
    {
        // Step 0 : markers and lines are never linked, containers and free texts only accept generic edges
        if (start instanceof IStrokeNode || end instanceof IStrokeNode)
        {
            return false;
        }
        boolean isGenericEdge = (e instanceof GenericEdge);
        if (!isGenericEdge && (start instanceof ContainerNode || end instanceof ContainerNode
                || start instanceof FreeTextNode || end instanceof FreeTextNode))
        {
            return false;
        }
        // Step 1 : find if nodes exist
        Collection<INode> allNodes = getAllNodes();
        if (start != null && !allNodes.contains(start))
        {
            addNode(start, start.getLocation());
        }
        if (end != null && !allNodes.contains(end))
        {
            addNode(end, end.getLocation());
        }
        e.setStartNode(start);
        e.setStartLocation(startLocation);
        e.setEndNode(end);
        e.setEndLocation(endLocation);
        // Step 2 : a generic edge links any nodes, the other ones follow the rules of their starting node
        boolean isAccepted = isGenericEdge ? (start != null && end != null) : start.addConnection(e);
        if (isAccepted)
        {
            e.setId(new Id());
            edges.add(e);
            // Step 3 : on a component, the ends go on their pins (a sequence call creates its end node later)
            if (start != null && end != null && start != end)
            {
                start.attachToPin(e);
                end.attachToPin(e);
            }
            return true;
        }
        return false;
    }

    /**
     * The rules of each type of diagram: which kinds of edges can go from which kind of node to which other one. The generic edge
     * and the elements common to all diagrams are left out.
     *
     * @return empty by default: only the generic edge is then possible
     */
    protected List<ConnectionRule> getConnectionRules()
    {
        return Collections.emptyList();
    }

    @Override
    public boolean isEdgeAllowed(IEdge edge, INode start, INode end)
    {
        if (start == null || end == null || start instanceof IStrokeNode || end instanceof IStrokeNode)
        {
            return false;
        }
        if (edge instanceof GenericEdge)
        {
            return isGenericEdgeAllowed(start, end);
        }
        IEdge prototype = getPrototypeOf(edge);
        return prototype != null && getEdgePrototypes(start, end).contains(prototype);
    }

    @Override
    public boolean canStartEdge(IEdge edge, INode start)
    {
        if (start == null || start instanceof IStrokeNode)
        {
            return false;
        }
        if (edge instanceof GenericEdge)
        {
            return true;
        }
        IEdge prototype = getPrototypeOf(edge);
        if (prototype == null || isCommonNode(start))
        {
            return false;
        }
        for (ConnectionRule aRule : getConnectionRules())
        {
            if (aRule.startNodeType().isInstance(start) && aRule.allowsEdge(prototype))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * @param start the start node, not a marker
     * @param end the end node, not a marker
     * @return true if a generic edge may link both nodes: always by default (see {@link GenericEdge})
     */
    protected boolean isGenericEdgeAllowed(INode start, INode end)
    {
        return true;
    }

    /**
     * Tells which prototype of this diagram an edge is made from, to apply the rules of that prototype
     *
     * @param edge an edge of this diagram, or a copy of one of its prototypes
     * @return the first prototype of the same class; null if there is none. A diagram whose prototypes share a class tells
     *         them apart by their properties.
     */
    protected IEdge getPrototypeOf(IEdge edge)
    {
        for (IEdge aPrototype : getEdgePrototypes())
        {
            if (aPrototype.getClass().equals(edge.getClass()))
            {
                return aPrototype;
            }
        }
        return null;
    }

    private boolean isAllowedByRules(IEdge prototype, INode start, INode end)
    {
        for (ConnectionRule aRule : getConnectionRules())
        {
            if (aRule.allows(prototype, start, end))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * @return true for an element common to all diagrams, which only a generic edge links
     */
    private boolean isCommonNode(INode node)
    {
        for (Class<?> aClass : COMMON_NODE_CLASSES)
        {
            if (aClass.isInstance(node))
            {
                return true;
            }
        }
        return false;
    }

    @Override
    public void removeEdge(IEdge... edgesToRemove)
    {
        for (IEdge anEdgeToRemove : edgesToRemove)
        {
            INode startingNode = anEdgeToRemove.getStartNode();
            INode endingNode = anEdgeToRemove.getEndNode();
            startingNode.removeConnection(anEdgeToRemove);
            endingNode.removeConnection(anEdgeToRemove);
            this.edges.remove(anEdgeToRemove);
        }
    }

    @Override
    @Transient
    public IGridSticker getGridSticker()
    {
        if (this.gridSticker == null)
        {
            return new IGridSticker()
            {
                @Override
                public Rectangle2D snap(Rectangle2D r)
                {
                    return r;
                }

                @Override
                public Point2D snap(Point2D p)
                {
                    return p;
                }
            };
        }
        return this.gridSticker;
    }

    @Override
    public void setGridSticker(IGridSticker positionCorrector)
    {
        this.gridSticker = positionCorrector;
    }

    /** The elements common to all diagrams, in the order of the tool bar: only a generic edge links them */
    /** What {@link #getAllNodes()} remembers in a {@link GeometryCache} pass */
    private static final Object ALL_NODES_CACHE_KEY = new Object();

    /**
     * Room kept around the painted part when choosing what to paint, in graph units: what an element paints beyond its bounds
     * (thick borders, arrow heads, halos) stays well inside it
     */
    private static final double CULLING_MARGIN = 40;

    /** Room around an edge where its exact hit test is still made (it finds the edge up to a few pixels from its line) */
    private static final double HIT_MARGIN = 20;

    public static final List<Class<? extends INode>> COMMON_NODE_CLASSES = Collections.unmodifiableList(
            Arrays.<Class<? extends INode>> asList(FreeTextNode.class, NoteNode.class, ImageNode.class, ContainerNode.class,
                    MarkerNode.class, LineNode.class, BasicRectangleNode.class, BasicPolygonNode.class, BasicEllipseNode.class,
                    BasicArrowNode.class));

    private ArrayList<INode> nodes;
    private ArrayList<IEdge> edges;
    private transient IGridSticker gridSticker;
    @SuppressWarnings("unused")
    private transient Rectangle2D minBounds;
}
