/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.editorpart.behavior;

import java.util.LinkedHashMap;
import com.horstmann.violet.product.diagram.abstracts.edge.MovedSegments;
import com.horstmann.violet.product.diagram.abstracts.edge.SegmentedLineEdge;
import javax.swing.undo.AbstractUndoableEdit;
import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;
import javax.swing.undo.UndoableEdit;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.horstmann.violet.framework.util.GrabberUtils;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.IGridSticker;
import com.horstmann.violet.product.diagram.abstracts.ISelectable;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.edge.ITransitionPoint;
import com.horstmann.violet.product.diagram.abstracts.node.ICroppableNode;
import com.horstmann.violet.product.diagram.abstracts.node.IContainingNode;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.node.IResizableNode;
import com.horstmann.violet.product.diagram.abstracts.node.IHandleNode;
import com.horstmann.violet.product.diagram.abstracts.node.ISplittableNode;
import java.awt.geom.Line2D;
import com.horstmann.violet.product.diagram.abstracts.node.ResizeDirection;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.IEditorPartSelectionHandler;

public class BehaviorUtils
{
    /**
     * Distance on screen under which a dragged element (node, text, transition point, segment) goes on the grid; farther, it stays
     * where the mouse puts it, to the pixel (user's request, 2026-12-08: every element placed to the pixel, the grid a magnet)
     */
    public static final double GRID_ATTRACTION_PIXELS = 3;

    /**
     * @param graph the graph whose grid attracts
     * @param p a point on the graph, as the mouse puts it
     * @param zoom the zoom of the editor
     * @return the point, each coordinate on the grid if it lies within {@link #GRID_ATTRACTION_PIXELS} of it on screen
     */
    public static Point2D attractToGrid(IGraph graph, Point2D p, double zoom)
    {
        Point2D onGrid = graph.getGridSticker().snap(new Point2D.Double(p.getX(), p.getY()));
        double reach = GRID_ATTRACTION_PIXELS / zoom;
        return new Point2D.Double(Math.abs(onGrid.getX() - p.getX()) <= reach ? onGrid.getX() : p.getX(),
                Math.abs(onGrid.getY() - p.getY()) <= reach ? onGrid.getY() : p.getY());
    }

    /**
     * Returns the {@link ResizeDirection} of the resize handle the mouse is
     * currently hovering over, or {@code null} if not over any resize handle.
     */
    public static ResizeDirection findResizeDirection(IEditorPart editorPart, MouseEvent event)
    {
        IResizableNode resizableNode = findSingleSelected(editorPart, IResizableNode.class);
        if (resizableNode == null) return null;
        return findHandle(editorPart, event, getResizeHandles(resizableNode, editorPart.getZoomFactor()));
    }

    /**
     * The resize handles shown and grabbed at a zoom: those of the node, but the middle of a side when that side is too short on
     * screen (it would crowd the corners) or when it lies upon another handle of the node (a pin, an amber handle, the end of a
     * separator) or upon its text drawn outside, which keep their gesture
     *
     * @return ordered map of resize direction → drag-handle bounding box
     */
    public static Map<ResizeDirection, Rectangle2D> getResizeHandles(IResizableNode node, double zoom)
    {
        Map<ResizeDirection, Rectangle2D> handles = new LinkedHashMap<ResizeDirection, Rectangle2D>(node.getResizableDragPoints());
        Rectangle2D bounds = node.getBounds();
        double minSide = MIN_SIDE_FOR_MIDDLE_HANDLE_PIXELS / zoom;
        double minGap = HANDLE_HIT_PIXELS / zoom;
        List<Point2D> others = getOtherHandles(node);
        // A text drawn outside the node (a name below an icon) is dragged by MoveLabelBehavior, which gives way to the handles
        Rectangle2D outsideLabel = node instanceof INode ? ((INode) node).getOutsideLabelBounds() : null;
        handles.entrySet().removeIf(entry -> {
            ResizeDirection direction = entry.getKey();
            boolean isHorizontalSide = direction == ResizeDirection.N || direction == ResizeDirection.S;
            boolean isVerticalSide = direction == ResizeDirection.E || direction == ResizeDirection.W;
            if (!isHorizontalSide && !isVerticalSide)
            {
                return false;
            }
            if ((isHorizontalSide ? bounds.getWidth() : bounds.getHeight()) < minSide)
            {
                return true;
            }
            Point2D center = new Point2D.Double(entry.getValue().getCenterX(), entry.getValue().getCenterY());
            if (outsideLabel != null && !outsideLabel.isEmpty())
            {
                Rectangle2D grown = new Rectangle2D.Double(outsideLabel.getX() - minGap / 2, outsideLabel.getY() - minGap / 2,
                        outsideLabel.getWidth() + minGap, outsideLabel.getHeight() + minGap);
                if (grown.contains(center))
                {
                    return true;
                }
            }
            // Another handle within the half of the grab zone: the resize would only keep a sliver of it
            return others.stream().anyMatch(p -> p.distance(center) < minGap / 2);
        });
        return handles;
    }

    /**
     * @return the points of the node grabbed by other behaviors than the resize: pins, amber handles, ends of separators
     */
    private static List<Point2D> getOtherHandles(IResizableNode node)
    {
        List<Point2D> points = new ArrayList<Point2D>();
        if (node instanceof INode)
        {
            points.addAll(((INode) node).getConnectionPins());
        }
        if (node instanceof IHandleNode)
        {
            points.addAll(((IHandleNode) node).getHandles());
        }
        if (node instanceof ISplittableNode)
        {
            for (Line2D separator : ((ISplittableNode) node).getSeparators())
            {
                points.add(separator.getP1());
                points.add(separator.getP2());
            }
        }
        return points;
    }

    /** Length on screen under which a side shows no handle in its middle */
    private static final double MIN_SIDE_FOR_MIDDLE_HANDLE_PIXELS = 40;

    /**
     * Returns the {@link ResizeDirection} of the crop handle the mouse is
     * currently hovering over, or {@code null} if not over any crop handle.
     * Never returns a corner direction (NW/NE/SW/SE); only N/S/W/E.
     */
    public static ResizeDirection findCropDirection(IEditorPart editorPart, MouseEvent event)
    {
        ICroppableNode croppableNode = findSingleSelected(editorPart, ICroppableNode.class);
        if (croppableNode == null) return null;
        return findHandle(editorPart, event, croppableNode.getCropDragPoints());
    }

    /**
     * The handles belong to the node selected alone, not to the node under the mouse: half of a corner handle lies outside its
     * node, and another node may lie over it
     *
     * @return the only selected element if it is of the given type, else null
     */
    private static <T> T findSingleSelected(IEditorPart editorPart, Class<T> type)
    {
        List<ISelectable> selectedElements = editorPart.getSelectionHandler().getSelectedElements();
        if (selectedElements.size() != 1 || !type.isInstance(selectedElements.get(0))) return null;
        return type.cast(selectedElements.get(0));
    }

    /**
     * @return the handle closest to the mouse, if it is close enough: at least HANDLE_HIT_PIXELS / 2 on screen whatever the zoom,
     *         and never less than the handle's own hit zone on the graph
     */
    private static ResizeDirection findHandle(IEditorPart editorPart, MouseEvent event, Map<ResizeDirection, Rectangle2D> handles)
    {
        double zoom = editorPart.getZoomFactor();
        Point2D mousePoint = editorPart.toGraphPoint(event.getPoint());
        ResizeDirection closest = null;
        double closestDistance = Double.MAX_VALUE;
        for (Map.Entry<ResizeDirection, Rectangle2D> entry : handles.entrySet())
        {
            Rectangle2D zone = entry.getValue();
            double halfSize = Math.max(zone.getWidth() / 2, HANDLE_HIT_PIXELS / 2 / zoom);
            double distance = Math.max(Math.abs(mousePoint.getX() - zone.getCenterX()), Math.abs(mousePoint.getY() - zone.getCenterY()));
            if (distance <= halfSize && distance < closestDistance)
            {
                closest = entry.getKey();
                closestDistance = distance;
            }
        }
        return closest;
    }

    /** Size on screen of the square around a resize or crop handle where the mouse grabs it */
    private static final double HANDLE_HIT_PIXELS = 24;

    /** Returns {@code true} if the mouse is over any resize handle. */
    public static boolean isCursorOnResizePoint(IEditorPart editorPart, MouseEvent event)
    {
        return findResizeDirection(editorPart, event) != null;
    }

    /** Returns {@code true} if the mouse is over any crop handle. */
    public static boolean isCursorOnCropPoint(IEditorPart editorPart, MouseEvent event)
    {
        return findCropDirection(editorPart, event) != null;
    }

    /**
     * Returns {@code true} if the node under the mouse (as found by the graph) is selected, or if the mouse is inside a selected
     * container, even upon a node it contains. With the container tool, such a press drags the selection instead of drawing a
     * new frame.
     */
    public static boolean isCursorOnSelectedNode(IEditorPart editorPart, MouseEvent event)
    {
        Point2D mousePoint = editorPart.toGraphPoint(event.getPoint());
        IEditorPartSelectionHandler selectionHandler = editorPart.getSelectionHandler();
        INode node = editorPart.getGraph().findNode(mousePoint);
        if (node != null && selectionHandler.isElementAlreadySelected(node))
        {
            return true;
        }
        for (ISelectable aSelectedElement : selectionHandler.getSelectedElements())
        {
            if (aSelectedElement instanceof INode && IContainingNode.isContaining((INode) aSelectedElement)
                    && ((INode) aSelectedElement).getBounds().contains(mousePoint))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Where to put a node created on an empty spot of the diagram without the tool bar (link handle released in the void, "+"
     * button): centered on that spot, unless its top left corner would then fall on another node, which would become its parent or
     * refuse it ({@code AbstractGraph.addNode}); then its top left corner goes on the spot, as with a node tool.
     *
     * @param graph the diagram
     * @param newNode the node to add, not on the diagram yet
     * @param point the spot, on the graph (unzoomed coordinates)
     * @return the location to give to {@code IGraph.addNode}
     */
    public static Point2D getNewNodeLocation(IGraph graph, INode newNode, Point2D point)
    {
        IGridSticker gridSticker = graph.getGridSticker();
        Rectangle2D bounds = newNode.getBounds();
        Point2D centered = gridSticker.snap(new Point2D.Double(point.getX() - bounds.getWidth() / 2,
                point.getY() - bounds.getHeight() / 2));
        if (graph.findNodeUnderMarkers(centered) == graph.findNodeUnderMarkers(point))
        {
            return centered;
        }
        return point;
    }

    /**
     * Moves a node into the node it is dropped on, last among its new siblings, keeping its location on the graph (as far as its
     * new parent allows it)
     *
     * @param graph the graph of the node
     * @param node the dropped node
     * @param newParent the node that takes it, see {@link IGraph#findNewParentOnDrop}
     */
    public static void moveIntoNewParent(IGraph graph, INode node, INode newParent)
    {
        Point2D locationOnGraph = node.getLocationOnGraph();
        graph.changeParent(node, newParent, -1);
        Point2D newParentLocationOnGraph = newParent.getLocationOnGraph();
        node.setLocation(new Point2D.Double(locationOnGraph.getX() - newParentLocationOnGraph.getX(),
                locationOnGraph.getY() - newParentLocationOnGraph.getY()));
    }

    /**
     * The transition points moved with the given nodes: those of the edges between two moved nodes, plus the selected ones
     * (e.g. caught by the lasso), each one once
     *
     * @param graph the graph of the nodes
     * @param movedNodes the nodes being moved
     * @param selection the selected elements
     * @return the points to move, in place
     */
    public static List<ITransitionPoint> getTransitionPointsToMove(IGraph graph, Collection<INode> movedNodes,
            List<ISelectable> selection)
    {
        Set<ITransitionPoint> points = Collections.newSetFromMap(new IdentityHashMap<>());
        for (IEdge edge : graph.getAllEdges())
        {
            if (movedNodes.contains(edge.getStartNode()) && movedNodes.contains(edge.getEndNode()))
            {
                points.addAll(Arrays.asList(edge.getTransitionPoints()));
            }
        }
        for (ISelectable element : selection)
        {
            if (element instanceof ITransitionPoint)
            {
                points.add((ITransitionPoint) element);
            }
        }
        return new ArrayList<>(points);
    }

    /**
     * The edges between two moved nodes (or children of theirs) whose segments were dragged by the user
     *
     * @param graph the graph of the nodes
     * @param movedNodes the nodes being moved
     * @return these edges, with the current location of their start node: see {@link #followNodes(Map)}
     */
    public static Map<SegmentedLineEdge, Point2D> getAdaptedEdgesToMove(IGraph graph, Collection<INode> movedNodes)
    {
        Map<SegmentedLineEdge, Point2D> edges = new LinkedHashMap<>();
        for (IEdge edge : graph.getAllEdges())
        {
            if (edge instanceof SegmentedLineEdge && ((SegmentedLineEdge) edge).getMovedSegments() != null
                    && isMoved(edge.getStartNode(), movedNodes) && isMoved(edge.getEndNode(), movedNodes))
            {
                edges.put((SegmentedLineEdge) edge, edge.getStartNode().getLocationOnGraph());
            }
        }
        return edges;
    }

    /**
     * Once the nodes have moved, moves the segments of the edges between them likewise
     *
     * @param formerLocations as {@link #getAdaptedEdgesToMove} gave it before the move
     */
    public static void followNodes(Map<SegmentedLineEdge, Point2D> formerLocations)
    {
        formerLocations.forEach((edge, formerLocation) -> {
            Point2D location = edge.getStartNode().getLocationOnGraph();
            edge.translateMovedSegments(location.getX() - formerLocation.getX(), location.getY() - formerLocation.getY());
        });
    }

    /**
     * @return the dragged segments of all the edges that have some, to be given to {@link #createMovedSegmentsEdits}
     */
    public static Map<SegmentedLineEdge, MovedSegments> getMovedSegments(IGraph graph)
    {
        Map<SegmentedLineEdge, MovedSegments> segments = new LinkedHashMap<>();
        for (IEdge edge : graph.getAllEdges())
        {
            if (edge instanceof SegmentedLineEdge && ((SegmentedLineEdge) edge).getMovedSegments() != null)
            {
                segments.put((SegmentedLineEdge) edge, ((SegmentedLineEdge) edge).getMovedSegments());
            }
        }
        return segments;
    }

    /**
     * @param segmentsBefore the dragged segments before the nodes moved
     * @return one edit per edge whose segments followed its nodes
     */
    public static List<UndoableEdit> createMovedSegmentsEdits(Map<SegmentedLineEdge, MovedSegments> segmentsBefore)
    {
        List<UndoableEdit> edits = new ArrayList<>();
        segmentsBefore.forEach((edge, before) -> {
            MovedSegments after = edge.getMovedSegments();
            if (before.equals(after))
            {
                return;
            }
            edits.add(new AbstractUndoableEdit()
            {
                @Override
                public void undo() throws CannotUndoException
                {
                    super.undo();
                    edge.setMovedSegments(before);
                }

                @Override
                public void redo() throws CannotRedoException
                {
                    super.redo();
                    edge.setMovedSegments(after);
                }
            });
        });
        return edits;
    }

    /**
     * Records a change already made to the graph as one undoable edit of the editor
     *
     * @param editorPart
     * @param edit undoes and redoes the change
     */
    public static void recordUndoableEdit(IEditorPart editorPart, UndoableEdit edit)
    {
        List<UndoRedoCompoundBehavior> undoRedoBehaviors = editorPart.getBehaviorManager().getBehaviors(UndoRedoCompoundBehavior.class);
        if (undoRedoBehaviors.size() != 1)
        {
            return;
        }
        UndoRedoCompoundBehavior undoRedoBehavior = undoRedoBehaviors.get(0);
        // During an addition or an edit, it is part of what is being recorded
        boolean isCapturing = undoRedoBehavior.getCurrentCapturedEdit() != null;
        undoRedoBehavior.startHistoryCapture();
        undoRedoBehavior.getCurrentCapturedEdit().addEdit(edit);
        if (!isCapturing)
        {
            undoRedoBehavior.stopHistoryCapture();
        }
    }

    /**
     * @return the selected nodes, in the order of the selection
     */
    public static List<INode> getSelectedNodes(IEditorPart editorPart)
    {
        List<INode> nodes = new ArrayList<INode>();
        for (ISelectable anElement : editorPart.getSelectionHandler().getSelectedElements())
        {
            if (anElement instanceof INode)
            {
                nodes.add((INode) anElement);
            }
        }
        return nodes;
    }

    private static boolean isMoved(INode node, Collection<INode> movedNodes)
    {
        for (INode aNode = node; aNode != null; aNode = aNode.getParent())
        {
            if (movedNodes.contains(aNode))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Outlines, in dashed violet, the node a dragged node is about to go into
     *
     * @param g2 the diagram graphics (graph coordinates)
     * @param node the target node
     */
    public static void drawDropTarget(Graphics2D g2, INode node)
    {
        Point2D locationOnGraph = node.getLocationOnGraph();
        Rectangle2D bounds = node.getBounds();
        drawDropOutline(g2, new Rectangle2D.Double(locationOnGraph.getX() - DROP_OUTLINE_GAP, locationOnGraph.getY() - DROP_OUTLINE_GAP,
                bounds.getWidth() + 2 * DROP_OUTLINE_GAP, bounds.getHeight() + 2 * DROP_OUTLINE_GAP));
    }

    /**
     * Outlines, in dashed violet, the node a link is about to reach, with its pins if it has some (INode.getConnectionPins), the
     * one under the mouse highlighted: released there, the link takes it
     *
     * @param mouse the mouse point on the graph, or null
     * @param zoom the zoom factor of the editor
     */
    public static void drawDropTarget(Graphics2D g2, INode node, Point2D mouse, double zoom)
    {
        drawDropTarget(g2, node);
        drawPins(g2, node, mouse, zoom);
    }

    /**
     * @return the pin of the node under the point (INode.PIN_HIT_DISTANCE), the closest one; null if none
     */
    public static Point2D findPin(INode node, Point2D point)
    {
        return node == null || point == null ? null : node.findPin(point);
    }

    /**
     * @return the pin of the node under the point, or the point itself: a dragged link end snaps onto a pin
     */
    public static Point2D snapToPin(INode node, Point2D point)
    {
        Point2D pin = findPin(node, point);
        return pin != null ? pin : point;
    }

    /**
     * Draws the pins of a node as the round handles of the transition points, the one under the mouse larger, filled, in a halo
     *
     * @param mouse the mouse point on the graph, or null
     * @param zoom the zoom factor of the editor
     */
    public static void drawPins(Graphics2D g2, INode node, Point2D mouse, double zoom)
    {
        Point2D hovered = findPin(node, mouse);
        for (Point2D aPin : node.getConnectionPins())
        {
            GrabberUtils.drawTransitionPointHandle(g2, aPin, zoom, false, aPin.equals(hovered));
        }
    }

    /**
     * Outlines, in red, the node under the mouse that refuses what is dragged over it (a link it can't take): released there,
     * nothing changes
     *
     * @param g2 the diagram graphics (graph coordinates)
     * @param node the node that refuses
     */
    public static void drawRefusedTarget(Graphics2D g2, INode node)
    {
        Point2D locationOnGraph = node.getLocationOnGraph();
        Rectangle2D bounds = node.getBounds();
        Rectangle2D outline = new Rectangle2D.Double(locationOnGraph.getX() - DROP_OUTLINE_GAP,
                locationOnGraph.getY() - DROP_OUTLINE_GAP, bounds.getWidth() + 2 * DROP_OUTLINE_GAP,
                bounds.getHeight() + 2 * DROP_OUTLINE_GAP);
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.setColor(REFUSED_FILL_COLOR);
        g2.fill(outline);
        g2.setColor(REFUSED_OUTLINE_COLOR);
        g2.setStroke(REFUSED_OUTLINE_STROKE);
        g2.draw(outline);
        g2.setStroke(oldStroke);
        g2.setColor(oldColor);
    }

    /**
     * Draws a dashed violet outline, as the drop target
     */
    public static void drawDropOutline(Graphics2D g2, Shape outline)
    {
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.setColor(DROP_OUTLINE_COLOR);
        g2.setStroke(DROP_OUTLINE_STROKE);
        g2.draw(outline);
        g2.setStroke(oldStroke);
        g2.setColor(oldColor);
    }

    private static final double DROP_OUTLINE_GAP = 3;

    private static final Color REFUSED_OUTLINE_COLOR = new Color(210, 59, 74);

    private static final Color REFUSED_FILL_COLOR = new Color(210, 59, 74, 30);

    private static final Stroke REFUSED_OUTLINE_STROKE = new BasicStroke(2);

    private static final Color DROP_OUTLINE_COLOR = new Color(0.7f, 0.4f, 0.7f);

    private static final Stroke DROP_OUTLINE_STROKE = new BasicStroke(2, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10,
            new float[] { 4, 3 }, 0);

    /**
     * @param nodes moved together
     * @return the furthest move to the left (0 or less) that keeps the nodes in the positive coordinates of their parent, when
     *         this one doesn't move with them
     */
    public static double getMinMoveX(Collection<INode> nodes)
    {
        return -nodes.stream().filter(n -> isMovedInParent(n, nodes)).mapToDouble(n -> Math.max(0, n.getBounds().getX())).min()
                .orElse(Double.POSITIVE_INFINITY);
    }

    /**
     * Same as {@link #getMinMoveX}, upwards
     */
    public static double getMinMoveY(Collection<INode> nodes)
    {
        return -nodes.stream().filter(n -> isMovedInParent(n, nodes)).mapToDouble(n -> Math.max(0, n.getBounds().getY())).min()
                .orElse(Double.POSITIVE_INFINITY);
    }

    private static boolean isMovedInParent(INode node, Collection<INode> movedNodes)
    {
        return node.getParent() != null && !movedNodes.contains(node.getParent());
    }

    /**
     * @return the bounds of a node, a child of another one or not, on the graph
     */
    public static Rectangle2D getBoundsOnGraph(INode node)
    {
        Rectangle2D bounds = node.getBounds();
        Point2D location = node.getLocation();
        Point2D locationOnGraph = node.getLocationOnGraph();
        return new Rectangle2D.Double(bounds.getX() + locationOnGraph.getX() - location.getX(),
                bounds.getY() + locationOnGraph.getY() - location.getY(), bounds.getWidth(), bounds.getHeight());
    }

}
