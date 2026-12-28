/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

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
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.Id;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.IEditorPartBehaviorManager;
import com.horstmann.violet.workspace.editorpart.IEditorPartSelectionHandler;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * With the selection tool, the pins of the component under the mouse ({@link INode#getConnectionPins}) show, and a drag from a
 * pin draws a wire, as in draw.io: the pin under the mouse is highlighted with a crosshair cursor and a tool tip; dragged, a
 * dashed line goes from the pin to the
 * mouse, snapping onto the pins of the node under it, outlined in violet if it accepts the wire, in red if not. Released on such a
 * node, the first edge the diagram offers between both nodes ({@link IGraph#getEdgePrototypes(INode, INode)}) links them, from
 * that pin to the pin under the mouse (else the one facing it), as one step to undo, and is selected. Released elsewhere, nothing
 * changes. A press on a pin without a drag selects the component, as a click.
 * <p>
 * It consumes the events of its gesture, and the mouse moves over a pin (so the next behaviors keep the crosshair): it comes
 * after {@link ReconnectEdgeBehavior} (the end of a selected wire lies on a pin) and before the behaviors that move nodes and
 * segments.
 */
public class DragLinkFromPinBehavior extends AbstractEditorPartBehavior
{

    public DragLinkFromPinBehavior(IEditorPart editorPart, IGraphToolsBar graphToolsBar)
    {
        ResourceBundleInjector.getInjector().inject(this);
        this.editorPart = editorPart;
        this.graph = editorPart.getGraph();
        this.selectionHandler = editorPart.getSelectionHandler();
        this.behaviorManager = editorPart.getBehaviorManager();
        this.graphToolsBar = graphToolsBar;
    }

    /**
     * @return the component under the mouse whose pins are shown, or null
     */
    public INode getHoveredNode()
    {
        return this.hoveredNode;
    }

    @Override
    public void onMouseMoved(MouseEvent event)
    {
        Point2D point = this.editorPart.toGraphPoint(event.getPoint());
        INode node = isSelectionTool() ? this.graph.findNode(point) : null;
        if (node != null && node.getConnectionPins().isEmpty())
        {
            node = null;
        }
        Point2D pin = BehaviorUtils.findPin(node, point);
        setHovered(node, pin);
        if (pin != null)
        {
            event.consume();
        }
    }

    @Override
    public void onMousePressed(MouseEvent event)
    {
        this.startNode = null;
        setHovered(null, null);
        if (event.getButton() != MouseEvent.BUTTON1 || event.getClickCount() > 1 || !isSelectionTool())
        {
            return;
        }
        Point2D point = this.editorPart.toGraphPoint(event.getPoint());
        INode node = this.graph.findNode(point);
        Point2D pin = BehaviorUtils.findPin(node, point);
        if (pin == null)
        {
            return;
        }
        event.consume();
        this.startNode = node;
        this.startPin = pin;
        this.currentPoint = pin;
        this.targetNode = null;
        this.isDragged = false;
    }

    @Override
    public void onMouseDragged(MouseEvent event)
    {
        if (this.startNode == null)
        {
            setHovered(null, null);
            return;
        }
        event.consume();
        this.isDragged = true;
        // Only the line is drawn again at each step, over an image of the diagram
        this.editorPart.startMoving(Collections.<INode> emptyList(), Collections.<IEdge> emptyList());
        Point2D mouse = this.editorPart.toGraphPoint(event.getPoint());
        INode node = this.graph.findNodeUnderMarkers(mouse);
        this.targetNode = node == this.startNode ? null : node;
        this.isTargetAccepted = getPrototype(this.startNode, this.targetNode) != null;
        this.currentPoint = BehaviorUtils.snapToPin(this.targetNode, mouse);
        repaint();
    }

    @Override
    public void onMouseReleased(MouseEvent event)
    {
        if (this.startNode == null)
        {
            return;
        }
        event.consume();
        INode start = this.startNode;
        Point2D startPin = this.startPin;
        boolean isDragged = this.isDragged;
        Point2D point = this.editorPart.toGraphPoint(event.getPoint());
        this.startNode = null;
        this.targetNode = null;
        if (!isDragged)
        {
            // A click on the pin: the component is selected, as anywhere else on it
            this.selectionHandler.setSelectedElement(start);
            repaint();
            return;
        }
        INode end = this.graph.findNodeUnderMarkers(point);
        IEdge prototype = getPrototype(start, end);
        if (prototype != null)
        {
            addWire(prototype, start, startPin, end, BehaviorUtils.snapToPin(end, point));
        }
        repaint();
    }

    @Override
    public void onMouseClicked(MouseEvent event)
    {
        // The click that ends a press on a pin: nothing else to do
    }

    @Override
    public void onToolSelected(GraphTool selectedTool)
    {
        this.startNode = null;
        this.targetNode = null;
        setHovered(null, null);
    }

    @Override
    public void onPaint(Graphics2D g2)
    {
        if (this.startNode != null && this.isDragged && this.graph.getAllNodes().contains(this.startNode))
        {
            BehaviorUtils.drawDropTarget(g2, this.startNode, this.startPin, this.editorPart.getZoomFactor());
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
            paintLine(g2, this.startPin, this.currentPoint, this.targetNode != null && !this.isTargetAccepted);
            return;
        }
        if (this.hoveredNode != null && this.graph.getAllNodes().contains(this.hoveredNode))
        {
            BehaviorUtils.drawPins(g2, this.hoveredNode, this.hoveredPin, this.editorPart.getZoomFactor());
        }
    }

    /**
     * @return the edge that would link the start node to this node, the first one the diagram offers; null if none
     */
    private IEdge getPrototype(INode start, INode end)
    {
        if (end == null || start == null || end == start)
        {
            return null;
        }
        List<IEdge> prototypes = this.graph.getEdgePrototypes(start, end);
        for (IEdge aPrototype : prototypes)
        {
            if (this.graph.isEdgeAllowed(aPrototype, start, end))
            {
                return aPrototype;
            }
        }
        return null;
    }

    /**
     * Adds the wire as the link tool does, so that it can be undone, and selects it
     */
    private void addWire(IEdge prototype, INode start, Point2D startPin, INode end, Point2D endPoint)
    {
        IEdge newEdge = prototype.clone();
        newEdge.setId(new Id());
        Point2D startOnGraph = start.getLocationOnGraph();
        Point2D endOnGraph = end.getLocationOnGraph();
        Point2D startLocation = new Point2D.Double(startPin.getX() - startOnGraph.getX(), startPin.getY() - startOnGraph.getY());
        Point2D endLocation = new Point2D.Double(endPoint.getX() - endOnGraph.getX(), endPoint.getY() - endOnGraph.getY());
        boolean isAdded = false;
        this.behaviorManager.fireBeforeAddingEdgeAtPoints(newEdge, startPin, endPoint);
        try
        {
            isAdded = this.graph.connect(newEdge, start, startLocation, end, endLocation);
            if (isAdded)
            {
                newEdge.incrementRevision();
                // The diagram completes what the new edge means (database: foreign key, junction table), in the same undo step
                this.graph.completeNewEdge(newEdge);
            }
        }
        finally
        {
            this.behaviorManager.fireAfterAddingEdgeAtPoints(newEdge, startPin, endPoint);
        }
        if (isAdded)
        {
            this.selectionHandler.setSelectedElement(newEdge);
        }
    }

    private void setHovered(INode node, Point2D pin)
    {
        JComponent component = this.editorPart.getSwingComponent();
        if (pin != null)
        {
            component.setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
            component.setToolTipText(this.toolTip);
        }
        else if (this.hoveredPin != null)
        {
            component.setCursor(Cursor.getDefaultCursor());
            if (this.toolTip != null && this.toolTip.equals(component.getToolTipText()))
            {
                component.setToolTipText(null);
            }
        }
        boolean isChanged = node != this.hoveredNode || (pin == null ? this.hoveredPin != null : !pin.equals(this.hoveredPin));
        this.hoveredNode = node;
        this.hoveredPin = pin;
        if (isChanged)
        {
            component.repaint();
        }
    }

    private boolean isSelectionTool()
    {
        return GraphTool.SELECTION_TOOL.equals(this.graphToolsBar.getSelectedTool());
    }

    private void paintLine(Graphics2D g2, Point2D from, Point2D to, boolean isRefused)
    {
        double zoom = this.editorPart.getZoomFactor();
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.setColor(isRefused ? REFUSED_COLOR : LINE_COLOR);
        g2.setStroke(new BasicStroke((float) (2 / zoom), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10,
                new float[] { (float) (6 / zoom), (float) (5 / zoom) }, 0));
        g2.draw(new Line2D.Double(from, to));
        g2.setStroke(oldStroke);
        g2.setColor(oldColor);
    }

    private void repaint()
    {
        JComponent component = this.editorPart.getSwingComponent();
        component.invalidate();
        component.repaint();
    }

    private static final Color LINE_COLOR = new Color(0.7f, 0.4f, 0.7f);

    private static final Color REFUSED_COLOR = new Color(210, 59, 74);

    private final IEditorPart editorPart;

    private final IGraph graph;

    private final IEditorPartSelectionHandler selectionHandler;

    private final IEditorPartBehaviorManager behaviorManager;

    private final IGraphToolsBar graphToolsBar;

    /** The component under the mouse whose pins are shown, and its pin under the mouse, highlighted (or null) */
    private INode hoveredNode;

    private Point2D hoveredPin;

    /** The component the wire leaves, null when no wire is drawn */
    private INode startNode;

    private Point2D startPin;

    private Point2D currentPoint;

    private INode targetNode;

    private boolean isTargetAccepted;

    private boolean isDragged;

    @ResourceBundleBean(key = "pin.tooltip")
    private String toolTip;
}
