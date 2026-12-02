package com.horstmann.violet.workspace.editorpart.behavior;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.event.MouseEvent;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.util.Collections;
import java.util.List;

import javax.swing.JComponent;

import com.horstmann.violet.framework.injection.resources.ResourceBundleInjector;
import com.horstmann.violet.framework.injection.resources.annotation.ResourceBundleBean;
import com.horstmann.violet.framework.util.GrabberUtils;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.ISelectable;
import com.horstmann.violet.product.diagram.abstracts.Id;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.edge.SegmentedLineEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.IEditorPartBehaviorManager;
import com.horstmann.violet.workspace.editorpart.IEditorPartSelectionHandler;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * Moves the start or the end of the selected edge to another node: with the selection tool, both ends of an edge selected alone
 * get a diamond handle ({@link GrabberUtils#drawEdgeEndHandle}); under the mouse, it grows in a halo, with a hand cursor and a
 * tool tip; dragged, a dashed gray diamond stays where the end was, a dashed line goes from the other end to the mouse, and the node under the mouse is outlined in violet if the diagram allows such an edge between the
 * new pair of nodes ({@link IGraph#isEdgeAllowed}), in red if not. Released on a node that accepts it, the edge links it, as one
 * step to undo; anywhere else, nothing changes. So no edge ever breaks the rules of UML or BPMN.
 * <p>
 * The edge is replaced by a copy of it (texts, style, moved texts kept), whose path is computed again: its transition points and
 * moved segments only made sense between the former nodes. Not for the edges whose ends make other elements
 * ({@link IGraph#isReconnectable}: the messages of a sequence diagram).
 * <p>
 * It consumes the events of its gesture, so it comes before the behaviors that move segments, transition points and nodes.
 */
public class ReconnectEdgeBehavior extends AbstractEditorPartBehavior
{

    public ReconnectEdgeBehavior(IEditorPart editorPart, IGraphToolsBar graphToolsBar)
    {
        ResourceBundleInjector.getInjector().inject(this);
        this.editorPart = editorPart;
        this.graph = editorPart.getGraph();
        this.selectionHandler = editorPart.getSelectionHandler();
        this.behaviorManager = editorPart.getBehaviorManager();
        this.graphToolsBar = graphToolsBar;
    }

    @Override
    public void onMousePressed(MouseEvent event)
    {
        this.isGestureConsumed = false;
        if (event.getButton() != MouseEvent.BUTTON1 || event.getClickCount() > 1)
        {
            return;
        }
        IEdge edge = getReconnectableEdge();
        if (edge == null)
        {
            return;
        }
        Line2D ends = edge.getConnectionPoints();
        double startDistance = getScreenDistance(event, ends.getP1());
        double endDistance = getScreenDistance(event, ends.getP2());
        if (Math.min(startDistance, endDistance) > HANDLE_HIT_DISTANCE)
        {
            return;
        }
        event.consume();
        this.isGestureConsumed = true;
        this.edge = edge;
        this.isStartMoved = startDistance < endDistance;
        this.fixedPoint = this.isStartMoved ? ends.getP2() : ends.getP1();
        this.formerPoint = this.isStartMoved ? ends.getP1() : ends.getP2();
        this.currentPoint = this.formerPoint;
        this.formerPointOfGesture = this.formerPoint;
        this.isDragged = false;
        this.targetNode = null;
        repaint();
    }

    @Override
    public void onMouseDragged(MouseEvent event)
    {
        if (!this.isGestureConsumed)
        {
            return;
        }
        event.consume();
        this.isDragged = true;
        // Only the line is drawn again at each step, over an image of the diagram
        this.editorPart.startMoving(Collections.<INode> emptyList(), Collections.<IEdge> emptyList());
        Point2D mouse = this.editorPart.toGraphPoint(event.getPoint());
        this.targetNode = this.graph.findNodeUnderMarkers(mouse);
        this.isTargetAccepted = isAccepted(this.targetNode);
        this.currentPoint = BehaviorUtils.snapToPin(this.targetNode, mouse);
        repaint();
    }

    @Override
    public void onMouseReleased(MouseEvent event)
    {
        if (!this.isGestureConsumed)
        {
            return;
        }
        event.consume();
        Point2D point = this.editorPart.toGraphPoint(event.getPoint());
        INode node = this.isDragged ? this.graph.findNodeUnderMarkers(point) : null;
        IEdge movedEdge = this.edge;
        boolean isStart = this.isStartMoved;
        INode formerNode = isStart ? movedEdge.getStartNode() : movedEdge.getEndNode();
        boolean isAccepted = isAccepted(node);
        reset();
        setHoveredEnd(null, null);
        // Another node, or another pin of the same node (an electronic component): the pin is where the link attaches
        Point2D pin = BehaviorUtils.findPin(node, point);
        boolean isOtherPin = pin != null && pin.distance(this.formerPointOfGesture) > 1;
        if (node != null && (node != formerNode || isOtherPin) && isAccepted)
        {
            reconnect(movedEdge, isStart, node, pin != null ? pin : point);
        }
    }

    @Override
    public void onMouseClicked(MouseEvent event)
    {
        if (this.isGestureConsumed)
        {
            event.consume();
        }
    }

    /**
     * Over an end of the selected edge: the handle grows, the cursor becomes a hand and a tool tip tells what a drag does. The
     * event is then consumed, so that the next behaviors don't put their own cursor (a segment that can be moved)
     */
    @Override
    public void onMouseMoved(MouseEvent event)
    {
        IEdge selectedEdge = getReconnectableEdge();
        Boolean isStart = null;
        if (selectedEdge != null)
        {
            Line2D ends = selectedEdge.getConnectionPoints();
            double startDistance = getScreenDistance(event, ends.getP1());
            double endDistance = getScreenDistance(event, ends.getP2());
            if (Math.min(startDistance, endDistance) <= HANDLE_HIT_DISTANCE)
            {
                isStart = startDistance < endDistance;
            }
        }
        setHoveredEnd(isStart == null ? null : selectedEdge, isStart);
        if (isStart != null)
        {
            event.consume();
        }
    }

    /**
     * @param hovered the edge whose end is under the mouse, null if none
     * @param isStart true for its start, false for its end, null if none
     */
    private void setHoveredEnd(IEdge hovered, Boolean isStart)
    {
        JComponent component = this.editorPart.getSwingComponent();
        if (hovered != null)
        {
            component.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            component.setToolTipText(this.toolTip);
        }
        else if (this.hoveredEdge != null)
        {
            component.setCursor(Cursor.getDefaultCursor());
            if (this.toolTip != null && this.toolTip.equals(component.getToolTipText()))
            {
                component.setToolTipText(null);
            }
        }
        if (hovered != this.hoveredEdge || isStart != this.isHoveredStart)
        {
            this.hoveredEdge = hovered;
            this.isHoveredStart = isStart;
            component.repaint();
        }
    }

    @Override
    public void onPaint(Graphics2D g2)
    {
        double zoom = this.editorPart.getZoomFactor();
        if (this.edge == null)
        {
            IEdge selectedEdge = getReconnectableEdge();
            if (selectedEdge != null)
            {
                boolean isHovered = selectedEdge == this.hoveredEdge;
                Line2D ends = selectedEdge.getConnectionPoints();
                GrabberUtils.drawEdgeEndHandle(g2, ends.getP1(), zoom, isHovered && Boolean.TRUE.equals(this.isHoveredStart),
                        null);
                GrabberUtils.drawEdgeEndHandle(g2, ends.getP2(), zoom, isHovered && Boolean.FALSE.equals(this.isHoveredStart),
                        null);
            }
            return;
        }
        if (!this.isDragged)
        {
            GrabberUtils.drawEdgeEndHandle(g2, this.fixedPoint, zoom, false, null);
            GrabberUtils.drawEdgeEndHandle(g2, this.currentPoint, zoom, true, null);
            return;
        }
        boolean isRefused = this.targetNode != null && !this.isTargetAccepted;
        if (this.targetNode != null)
        {
            if (this.isTargetAccepted)
            {
                BehaviorUtils.drawDropTarget(g2, this.targetNode, this.currentPoint, this.editorPart.getZoomFactor());
            }
            else
            {
                BehaviorUtils.drawRefusedTarget(g2, this.targetNode);
            }
        }
        GrabberUtils.drawFormerEdgeEnd(g2, this.formerPoint, zoom);
        paintLine(g2, this.fixedPoint, this.currentPoint, isRefused ? REFUSED_COLOR : LINE_COLOR);
        GrabberUtils.drawEdgeEndHandle(g2, this.fixedPoint, zoom, false, null);
        GrabberUtils.drawEdgeEndHandle(g2, this.currentPoint, zoom, true, isRefused ? REFUSED_COLOR : null);
    }

    /**
     * @return true if the moved end of the edge may go to this node, the other end staying where it is
     */
    private boolean isAccepted(INode node)
    {
        if (node == null || this.edge == null)
        {
            return false;
        }
        INode start = this.isStartMoved ? node : this.edge.getStartNode();
        INode end = this.isStartMoved ? this.edge.getEndNode() : node;
        return this.graph.isEdgeAllowed(this.edge, start, end);
    }

    /**
     * Replaces the edge by a copy linking the new node, if the graph accepts it, as one step to undo
     */
    private void reconnect(IEdge formerEdge, boolean isStart, INode node, Point2D point)
    {
        IEdge newEdge = formerEdge.clone();
        newEdge.setId(new Id());
        newEdge.clearTransitionPoints();
        if (newEdge instanceof SegmentedLineEdge)
        {
            ((SegmentedLineEdge) newEdge).setMovedSegments(null);
        }
        Point2D nodeLocation = node.getLocationOnGraph();
        Point2D relativePoint = new Point2D.Double(point.getX() - nodeLocation.getX(), point.getY() - nodeLocation.getY());
        INode start = isStart ? node : formerEdge.getStartNode();
        Point2D startLocation = isStart ? relativePoint : formerEdge.getStartLocation();
        INode end = isStart ? formerEdge.getEndNode() : node;
        Point2D endLocation = isStart ? formerEdge.getEndLocation() : relativePoint;
        Point2D startPoint = isStart ? point : formerEdge.getStartLocationOnGraph();
        Point2D endPoint = isStart ? formerEdge.getEndLocationOnGraph() : point;
        boolean isReplaced = false;
        this.replacingEdge = newEdge;
        // Both inside the events of the edge: the undo history captures the former edge with the new one, as one step
        this.behaviorManager.fireBeforeAddingEdgeAtPoints(newEdge, startPoint, endPoint);
        try
        {
            if (this.graph.connect(newEdge, start, startLocation, end, endLocation))
            {
                newEdge.incrementRevision();
                this.graph.removeEdge(formerEdge);
                // The diagram completes what the new edge means (database: foreign key, junction table), in the same undo step
                this.graph.completeNewEdge(newEdge);
                isReplaced = true;
            }
        }
        finally
        {
            this.behaviorManager.fireAfterAddingEdgeAtPoints(newEdge, startPoint, endPoint);
            this.replacingEdge = null;
        }
        if (isReplaced)
        {
            this.selectionHandler.setSelectedElement(newEdge);
        }
        repaint();
    }

    /**
     * @param edge an edge being added
     * @return true if it is the copy of an existing edge, linking one of its ends elsewhere: it keeps the style of that edge
     */
    public boolean isReplacing(IEdge edge)
    {
        return edge != null && edge == this.replacingEdge;
    }

    /**
     * @param element a selected element
     * @return true if its ends are drawn as handles that move them: the edge selected alone, whose ends may move, or the edge
     *         whose end is dragged
     */
    public boolean isShowingEndsOf(ISelectable element)
    {
        return element != null && (element == this.edge || element == getReconnectableEdge());
    }

    /**
     * @return the edge selected alone, with the selection tool, whose ends may move; null otherwise
     */
    private IEdge getReconnectableEdge()
    {
        if (!GraphTool.SELECTION_TOOL.equals(this.graphToolsBar.getSelectedTool()))
        {
            return null;
        }
        List<ISelectable> selectedElements = this.selectionHandler.getSelectedElements();
        if (selectedElements.size() != 1 || !(selectedElements.get(0) instanceof IEdge))
        {
            return null;
        }
        IEdge selectedEdge = (IEdge) selectedElements.get(0);
        if (!this.graph.getAllEdges().contains(selectedEdge) || selectedEdge.getStartNode() == null
                || selectedEdge.getEndNode() == null || !this.graph.isReconnectable(selectedEdge))
        {
            return null;
        }
        return selectedEdge;
    }

    private double getScreenDistance(MouseEvent event, Point2D pointOnGraph)
    {
        return event.getPoint().distance(this.editorPart.toComponentPoint(pointOnGraph));
    }

    /**
     * The line from the end that stays to the mouse, as the one of the link handle; red over a node that refuses the edge
     */
    private void paintLine(Graphics2D g2, Point2D from, Point2D to, Color color)
    {
        if (from == null || to == null)
        {
            return;
        }
        double zoom = this.editorPart.getZoomFactor();
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.setColor(color);
        g2.setStroke(new BasicStroke((float) (2 / zoom), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10,
                new float[] { (float) (6 / zoom), (float) (5 / zoom) }, 0));
        g2.draw(new Line2D.Double(from, to));
        g2.setStroke(oldStroke);
        g2.setColor(oldColor);
    }

    private void reset()
    {
        this.edge = null;
        this.fixedPoint = null;
        this.formerPoint = null;
        this.currentPoint = null;
        this.targetNode = null;
        this.isDragged = false;
        repaint();
    }

    private void repaint()
    {
        JComponent component = this.editorPart.getSwingComponent();
        component.invalidate();
        component.repaint();
    }

    /** Distance on screen, in pixels, under which a press takes an end of the selected edge */
    private static final double HANDLE_HIT_DISTANCE = 12;

    private static final Color LINE_COLOR = new Color(123, 79, 214);

    /** The color of BehaviorUtils.drawRefusedTarget */
    private static final Color REFUSED_COLOR = new Color(210, 59, 74);

    @ResourceBundleBean(key = "edge.end.tooltip")
    private String toolTip;

    /** The edge whose end is under the mouse, null if none */
    private IEdge hoveredEdge;

    /** True if the start of that edge is under the mouse, false for its end, null if none */
    private Boolean isHoveredStart;

    /** Where the dragged end was, on the graph */
    private Point2D formerPoint;

    private final IEditorPart editorPart;

    private final IGraph graph;

    private final IEditorPartSelectionHandler selectionHandler;

    private final IEditorPartBehaviorManager behaviorManager;

    private final IGraphToolsBar graphToolsBar;

    /** True while the mouse events of the current gesture belong to this behavior */
    private boolean isGestureConsumed = false;

    /** The edge whose end is dragged, null otherwise */
    private IEdge edge;

    /** True if its start is dragged, false for its end */
    private boolean isStartMoved;

    private boolean isDragged;

    /** The end that stays, on the graph */
    private Point2D fixedPoint;

    /** The dragged end, on the graph */
    private Point2D currentPoint;

    /** The node under the dragged end */
    private INode targetNode;

    /** True if the node under the dragged end accepts it */
    private boolean isTargetAccepted;

    /** The copy of the edge added in place of the former one, while it is added */
    private IEdge replacingEdge;

    /** Where the moved end was attached when the gesture started (kept after reset, for the release) */
    private Point2D formerPointOfGesture;
}
