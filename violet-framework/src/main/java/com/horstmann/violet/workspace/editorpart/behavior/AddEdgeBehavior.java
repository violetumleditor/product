/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.editorpart.behavior;

import java.util.Collections;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.geom.GeneralPath;
import java.awt.geom.Point2D;

import javax.swing.SwingUtilities;

import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.IGridSticker;
import com.horstmann.violet.product.diagram.abstracts.Id;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.common.ContainerNode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.IEditorPartBehaviorManager;
import com.horstmann.violet.workspace.editorpart.IEditorPartSelectionHandler;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * Draws a link with a link tool, from a node to another one. While the tool is selected, the node under the mouse is outlined in
 * violet if the link may leave it ({@link IGraph#canStartEdge}), in red if not; once the link is started, the node it would reach
 * is outlined the same way ({@link IGraph#isEdgeAllowed}). A link tool dragged onto a node is handled by
 * {@link DropLinkToolBehavior}.
 */
public class AddEdgeBehavior extends AbstractEditorPartBehavior
{

    public AddEdgeBehavior(IEditorPart editorPart, IGraphToolsBar graphToolsBar)
    {
    	this.editorPart = editorPart;
        this.graph = editorPart.getGraph();
        this.grid = editorPart.getGraph().getGridSticker();
        this.selectionHandler = editorPart.getSelectionHandler();
        this.behaviorManager = editorPart.getBehaviorManager();
        this.graphToolsBar = graphToolsBar;
    }

    @Override
    public void onMousePressed(MouseEvent event)
    {
        if (!isConditionOK(event))
        {
            cancel();
            return;
        }
        if (!this.isLinkingInProgress)
        {
            startAction(event);
            return;
        }
        if (this.isLinkingInProgress && this.isLinkBySeparatedClicks)
        {
            endAction(event);
            return;
        }
    }

    @Override
    public void onMouseDragged(MouseEvent event)
    {
        if (!this.isLinkingInProgress)
        {
            return;
        }
        // Only the link is drawn again at each step, over an image of the diagram
        this.editorPart.startMoving(Collections.<INode> emptyList(), Collections.<IEdge> emptyList());
        repaintOnMouseMoved(event);
    }

    @Override
    public void onMouseMoved(MouseEvent event)
    {
        if (!this.isLinkingInProgress)
        {
            updateHoveredNode(this.editorPart.toGraphPoint(event.getPoint()));
            return;
        }
        this.isLinkBySeparatedClicks = true;
        repaintOnMouseMoved(event);
    }

    /**
     * Before the link starts: remembers the node under the mouse, whether the link of the selected tool may leave it, and
     * repaints when either changes
     */
    private void updateHoveredNode(Point2D mousePoint)
    {
        IEdge prototype = getSelectedEdgeTool();
        INode node = prototype == null ? null : this.graph.findNodeUnderMarkers(mousePoint);
        boolean isAccepted = node != null && this.graph.canStartEdge(prototype, node);
        if (node instanceof ContainerNode && !isAccepted)
        {
            node = null; // the background of the elements in it, not a target
        }
        Point2D formerPin = BehaviorUtils.findPin(this.hoveredNode, this.hoveredPoint);
        this.hoveredPoint = mousePoint;
        if (node != this.hoveredNode || isAccepted != this.isHoveredNodeAccepted
                || !java.util.Objects.equals(formerPin, BehaviorUtils.findPin(node, mousePoint)))
        {
            this.hoveredNode = node;
            this.isHoveredNodeAccepted = isAccepted;
            this.editorPart.getSwingComponent().repaint();
        }
    }

    /**
     * @return the edge of the selected tool, null if a link tool isn't selected
     */
    private IEdge getSelectedEdgeTool()
    {
        GraphTool selectedTool = this.graphToolsBar.getSelectedTool();
        if (selectedTool == null || !(selectedTool.getNodeOrEdge() instanceof IEdge))
        {
            return null;
        }
        return (IEdge) selectedTool.getNodeOrEdge();
    }

    @Override
    public void onMouseReleased(MouseEvent event)
    {
        this.editorPart.getSwingComponent().invalidate();
        if (this.isLinkBySeparatedClicks)
        {
            return;
        }
        if (this.isLinkingInProgress)
        {
            endAction(event);
            return;
        }
    }

    private void repaintOnMouseMoved(MouseEvent event)
    {
        Point2D mousePoint = this.editorPart.toGraphPoint(event.getPoint());
        Point2D snappedMousePoint = grid.snap(mousePoint);
        if (!snappedMousePoint.equals(lastMousePoint)) {
            this.editorPart.getSwingComponent().invalidate();
            this.editorPart.getSwingComponent().repaint();
        }
        this.lastMousePoint = snappedMousePoint;
    }

    private boolean isConditionOK(MouseEvent event)
    {
        if (event.getClickCount() > 1)
        {
            return false;
        }
        if (event.getButton() != MouseEvent.BUTTON1)
        {
            return false;
        }
        if (GraphTool.SELECTION_TOOL.equals(this.graphToolsBar.getSelectedTool()))
        {
            return false;
        }
        GraphTool selectedTool = this.selectionHandler.getSelectedTool();
        if (!IEdge.class.isInstance(selectedTool.getNodeOrEdge()))
        {
            return false;
        }
        if (isRecognizedAsTransitionAction()) {
        	return false;
        }
        return true;
    }

    private boolean isRecognizedAsTransitionAction()
    {
        if (this.newEdge == null)
        {
            return false;
        }
        if (!this.newEdge.isTransitionPointsSupported())
        {
            return false;
        }
        INode aNode = graph.findNodeUnderMarkers(this.lastMousePoint);
        if (aNode == null)
        {
            return true;
        }
        return false;
    }

    private void startAction(MouseEvent event)
    {
        final Point2D mousePoint = this.editorPart.toGraphPoint(event.getPoint());
        INode targetNode = graph.findNodeUnderMarkers(mousePoint);
        GraphTool selectedTool = this.selectionHandler.getSelectedTool();
        IEdge prototype = (IEdge) selectedTool.getNodeOrEdge();
        // No link starts from a node it can't leave (outlined in red)
        this.isLinkingInProgress = targetNode != null && graph.canStartEdge(prototype, targetNode);
        this.startNode = this.isLinkingInProgress ? targetNode : null;
        this.hoveredNode = null;
        this.firstMousePoint = grid.snap(mousePoint);
        this.lastMousePoint = grid.snap(mousePoint);
        this.newEdge = (IEdge) prototype.clone();
        this.newEdge.setId(new Id());
    }



    private void endAction(MouseEvent event)
    {
        boolean added = addEdgeAtPoints(this.newEdge, firstMousePoint, lastMousePoint);
        if (added)
        {
            this.selectionHandler.setSelectedElement(this.newEdge);
            // Back to the selection tool, so that the next drag moves a node instead of starting another link. Once the
            // current mouse event is over: the next behaviors must still see it with the link tool.
            SwingUtilities.invokeLater(new Runnable()
            {
                @Override
                public void run()
                {
                    graphToolsBar.reset();
                }
            });
        }
        this.isLinkingInProgress = false;
        this.isLinkBySeparatedClicks = false;
        this.newEdge = null;
        this.startNode = null;
        
    }

    private void cancel()
    {
        this.isLinkingInProgress = false;
        this.isLinkBySeparatedClicks = false;
        this.newEdge = null;
        this.startNode = null;
    }

    /**
     * Adds an edge at a specific location, only if the diagram allows it between the nodes found there (the node under the mouse
     * outlined in red refuses it)
     *
     * @param newEdge
     * @param startPoint
     * @param endPoint
     * @return true id the edge has been added
     */
    public boolean addEdgeAtPoints(IEdge newEdge, Point2D startPoint, Point2D endPoint)
    {
        boolean isAdded = false;
        if (startPoint.distance(endPoint) > CONNECT_THRESHOLD
                && graph.isEdgeAllowed(newEdge, graph.findNodeUnderMarkers(startPoint), graph.findNodeUnderMarkers(endPoint)))
        {
            this.behaviorManager.fireBeforeAddingEdgeAtPoints(newEdge, startPoint, endPoint);
            try
            {
                INode startNode = graph.findNodeUnderMarkers(startPoint);
                INode endNode = graph.findNodeUnderMarkers(endPoint);
                Point2D relativeStartPoint = null;
                Point2D relativeEndPoint = null;
                if (startNode != null)
                {
                    Point2D startNodeLocationOnGraph = startNode.getLocationOnGraph();
                    double relativeStartX = startPoint.getX() - startNodeLocationOnGraph.getX();
                    double relativeStartY = startPoint.getY() - startNodeLocationOnGraph.getY();
                    relativeStartPoint = new Point2D.Double(relativeStartX, relativeStartY);
                }
                if (endNode != null)
                {
                    Point2D endNodeLocationOnGraph = endNode.getLocationOnGraph();
                    double relativeEndX = endPoint.getX() - endNodeLocationOnGraph.getX();
                    double relativeEndY = endPoint.getY() - endNodeLocationOnGraph.getY();
                    relativeEndPoint = new Point2D.Double(relativeEndX, relativeEndY);
                }
                if (graph.connect(newEdge, startNode, relativeStartPoint, endNode, relativeEndPoint))
                {
                    newEdge.incrementRevision();
                    isAdded = true;
                    // The diagram completes what the new edge means (database: foreign key, junction table), in the same undo step
                    graph.completeNewEdge(newEdge);
                }
            }
            finally
            {
                this.behaviorManager.fireAfterAddingEdgeAtPoints(newEdge, startPoint, endPoint);
            }
        }
        return isAdded;
    }

    @Override
    public void onPaint(Graphics2D g2)
    {
        if (!isLinkingInProgress)
        {
            paintHoveredNode(g2);
            return;
        }
        paintEndNode(g2);
        Color oldColor = g2.getColor();
        g2.setColor(PURPLE);
        GeneralPath path = new GeneralPath();
        // From pin to pin when the mouse is on them
        Point2D from = BehaviorUtils.snapToPin(this.graph.findNodeUnderMarkers(this.firstMousePoint), this.firstMousePoint);
        Point2D to = BehaviorUtils.snapToPin(this.graph.findNodeUnderMarkers(this.lastMousePoint), this.lastMousePoint);
        path.moveTo(from.getX(), from.getY());
        path.lineTo(to.getX(), to.getY());
        g2.draw(path);
        g2.setColor(oldColor);
    }
    
    /**
     * Before the link starts, the node under the mouse in violet if the link may leave it, in red if not; nothing once another
     * tool is chosen, nor while a link tool dropped on a node waits for its other node (it outlines the nodes itself)
     */
    private void paintHoveredNode(Graphics2D g2)
    {
        if (this.hoveredNode == null || getSelectedEdgeTool() == null || !this.graph.getAllNodes().contains(this.hoveredNode))
        {
            return;
        }
        for (DropLinkToolBehavior aBehavior : this.behaviorManager.getBehaviors(DropLinkToolBehavior.class))
        {
            if (aBehavior.isLinking())
            {
                return;
            }
        }
        paintTarget(g2, this.hoveredNode, this.isHoveredNodeAccepted, this.hoveredPoint);
    }

    /**
     * Once the link is started, its start node in violet, and the node under the mouse in violet if the link may reach it, in red
     * if not
     */
    private void paintEndNode(Graphics2D g2)
    {
        if (this.startNode == null)
        {
            return;
        }
        BehaviorUtils.drawDropTarget(g2, this.startNode, this.firstMousePoint, this.editorPart.getZoomFactor());
        INode endNode = this.graph.findNodeUnderMarkers(this.lastMousePoint);
        if (endNode == null || endNode == this.startNode)
        {
            return;
        }
        boolean isAccepted = this.graph.isEdgeAllowed(this.newEdge, this.startNode, endNode);
        if (endNode instanceof ContainerNode && !isAccepted)
        {
            return;
        }
        paintTarget(g2, endNode, isAccepted, this.lastMousePoint);
    }

    private void paintTarget(Graphics2D g2, INode node, boolean isAccepted, Point2D mouse)
    {
        if (isAccepted)
        {
            BehaviorUtils.drawDropTarget(g2, node, mouse, this.editorPart.getZoomFactor());
        }
        else
        {
            BehaviorUtils.drawRefusedTarget(g2, node);
        }
    }

    private static final Color PURPLE = new Color(0.7f, 0.4f, 0.7f);

    private static final int CONNECT_THRESHOLD = 8;

    private Point2D firstMousePoint = null;

    private Point2D lastMousePoint = null;
    
    private IEditorPart editorPart;

    private IGraph graph;
    
    private IGridSticker grid;

    private IEditorPartSelectionHandler selectionHandler;

    private IEditorPartBehaviorManager behaviorManager;

    private IGraphToolsBar graphToolsBar;

    private boolean isLinkingInProgress = false;

    private boolean isLinkBySeparatedClicks = false;

    private IEdge newEdge = null;

    /** The node the link being drawn leaves */
    private INode startNode = null;

    /** Before the link starts, the node under the mouse */
    private INode hoveredNode = null;

    /** Where the mouse is over the hovered node, for its pin under the mouse */
    private Point2D hoveredPoint = null;

    /** True if the link of the selected tool may leave the node under the mouse */
    private boolean isHoveredNodeAccepted = false;


}
