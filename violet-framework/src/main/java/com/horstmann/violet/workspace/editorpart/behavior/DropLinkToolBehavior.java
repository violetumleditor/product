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
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;

import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.Id;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.common.ContainerNode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.IEditorPartBehaviorManager;
import com.horstmann.violet.workspace.editorpart.IEditorPartSelectionHandler;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBarListener;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBarMouseListener;

/**
 * A link tool dragged from the tool bar onto a node: the node is outlined in violet while it accepts that kind of link
 * ({@link IGraph#canStartEdge}), in red when it refuses it. Released on a node that accepts it, a line follows the mouse from the
 * drop point until a tap on the other node: the link is added if the diagram allows it between both
 * ({@link IGraph#isEdgeAllowed}). A tap elsewhere or on a node that refuses it, Escape, a right click or another tool gives up.
 * Released anywhere else, nothing happens: the tool stays selected, to draw a link from a node to another one.
 * <p>
 * Comes early in the behaviors, as it consumes the presses while it waits for the other node.
 */
public class DropLinkToolBehavior extends AbstractEditorPartBehavior implements IGraphToolsBarMouseListener
{

    public DropLinkToolBehavior(IEditorPart editorPart, IGraphToolsBar graphToolsBar)
    {
        this.editorPart = editorPart;
        this.graph = editorPart.getGraph();
        this.selectionHandler = editorPart.getSelectionHandler();
        this.behaviorManager = editorPart.getBehaviorManager();
        this.graphToolsBar = graphToolsBar;
        graphToolsBar.addMouseListener(this);
        graphToolsBar.addListener(new IGraphToolsBarListener()
        {
            @Override
            public void toolSelectionChanged(GraphTool selectedTool)
            {
                if (isLinking())
                {
                    reset();
                }
            }
        });
    }

    @Override
    public void onMouseToolClicked(GraphTool selectedTool)
    {
        Object prototype = selectedTool.getNodeOrEdge();
        this.draggedTool = prototype instanceof IEdge ? (IEdge) prototype : null;
        this.draggedToolIcon = this.draggedTool == null ? null : selectedTool.getIcon();
        this.dragPoint = null;
        this.targetNode = null;
    }

    @Override
    public void onMouseToolDragged(MouseEvent event)
    {
        if (this.draggedTool == null)
        {
            return;
        }
        INode node = findStartNode(event);
        this.targetNode = node;
        this.isTargetAccepted = node != null && this.graph.canStartEdge(this.draggedTool, node);
        // Repainted at each step: the card of the tool follows the mouse
        this.dragPoint = getGraphPoint(event);
        repaint();
    }

    @Override
    public void onMouseToolReleased(MouseEvent event)
    {
        IEdge prototype = this.draggedTool;
        this.draggedTool = null;
        this.draggedToolIcon = null;
        this.dragPoint = null;
        this.targetNode = null;
        INode node = prototype == null ? null : findStartNode(event);
        if (node == null || !this.graph.canStartEdge(prototype, node))
        {
            repaint();
            return;
        }
        IEdge newEdge = prototype.clone();
        newEdge.setId(new Id());
        startLinking(newEdge, node, getGraphPoint(event));
    }

    /**
     * @return true while a link dropped on a node waits for its other node
     */
    public boolean isLinking()
    {
        return this.edge != null;
    }

    @Override
    public void onMousePressed(MouseEvent event)
    {
        this.isGestureConsumed = isLinking();
        if (!this.isGestureConsumed)
        {
            return;
        }
        event.consume();
        if (event.getButton() == MouseEvent.BUTTON1 && event.getClickCount() == 1)
        {
            link(this.editorPart.toGraphPoint(event.getPoint()));
        }
        else
        {
            reset();
        }
    }

    @Override
    public void onMouseDragged(MouseEvent event)
    {
        if (this.isGestureConsumed)
        {
            event.consume();
        }
    }

    @Override
    public void onMouseReleased(MouseEvent event)
    {
        if (this.isGestureConsumed)
        {
            event.consume();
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

    @Override
    public void onMouseMoved(MouseEvent event)
    {
        if (!isLinking())
        {
            return;
        }
        this.currentPoint = this.editorPart.toGraphPoint(event.getPoint());
        INode node = this.graph.findNodeUnderMarkers(this.currentPoint);
        this.targetNode = node;
        this.isTargetAccepted = node != null && this.graph.isEdgeAllowed(this.edge, this.startNode, node);
        repaint();
    }

    @Override
    public void onPaint(Graphics2D g2)
    {
        if (isLinking())
        {
            BehaviorUtils.drawDropTarget(g2, this.startNode, this.startPoint, this.editorPart.getZoomFactor());
            paintLine(g2, BehaviorUtils.snapToPin(this.startNode, this.startPoint),
                    BehaviorUtils.snapToPin(this.targetNode, this.currentPoint));
        }
        if (this.targetNode != null && this.targetNode != this.startNode)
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
        paintToolCard(g2);
    }

    /**
     * While a link tool is dragged over the diagram, its icon on a small card beside the cursor, so that the user sees what is
     * dragged: bordered in violet over a node that accepts the link, in red over one that refuses it, in grey elsewhere. Drawn at
     * the same size on screen whatever the zoom.
     */
    private void paintToolCard(Graphics2D g2)
    {
        if (this.draggedToolIcon == null || this.dragPoint == null)
        {
            return;
        }
        double zoom = this.editorPart.getZoomFactor();
        Graphics2D card = (Graphics2D) g2.create();
        try
        {
            card.scale(1 / zoom, 1 / zoom);
            card.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int x = (int) Math.round(this.dragPoint.getX() * zoom) + CARD_OFFSET;
            int y = (int) Math.round(this.dragPoint.getY() * zoom) + CARD_OFFSET;
            int width = this.draggedToolIcon.getIconWidth() + 2 * CARD_PADDING;
            int height = this.draggedToolIcon.getIconHeight() + 2 * CARD_PADDING;
            RoundRectangle2D shape = new RoundRectangle2D.Double(x, y, width, height, CARD_ARC, CARD_ARC);
            card.setColor(CARD_SHADOW_COLOR);
            card.fill(new RoundRectangle2D.Double(x + 1, y + 2, width, height, CARD_ARC, CARD_ARC));
            card.setColor(Color.WHITE);
            card.fill(shape);
            card.setColor(this.targetNode == null ? CARD_BORDER_COLOR : this.isTargetAccepted ? LINE_COLOR : REFUSED_COLOR);
            card.setStroke(new BasicStroke(1.5f));
            card.draw(shape);
            this.draggedToolIcon.paintIcon(this.editorPart.getSwingComponent(), card, x + CARD_PADDING, y + CARD_PADDING);
        }
        finally
        {
            card.dispose();
        }
    }

    /**
     * Starts a link from a node: it is added once the other node is tapped, if the diagram allows it
     */
    private void startLinking(IEdge newEdge, INode start, Point2D startPoint)
    {
        this.edge = newEdge;
        this.startNode = start;
        this.startPoint = startPoint;
        this.currentPoint = startPoint;
        this.targetNode = null;
        // No button of the selection while the other node is chosen
        this.selectionHandler.clearSelection();
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(getEscapeKeyDispatcher());
        repaint();
    }

    /**
     * Ends the link on the tapped point: it is added if the diagram allows it to the node found there
     */
    private void link(Point2D point)
    {
        INode end = this.graph.findNodeUnderMarkers(point);
        INode start = this.startNode;
        Point2D startPointOnGraph = this.startPoint;
        IEdge newEdge = this.edge;
        reset();
        if (end == null || !this.graph.isEdgeAllowed(newEdge, start, end))
        {
            return;
        }
        boolean isAdded = false;
        this.behaviorManager.fireBeforeAddingEdgeAtPoints(newEdge, startPointOnGraph, point);
        try
        {
            isAdded = this.graph.connect(newEdge, start, getRelativeLocation(start, startPointOnGraph), end,
                    getRelativeLocation(end, point));
            if (isAdded)
            {
                newEdge.incrementRevision();
                // The diagram completes what the new edge means (database: foreign key, junction table), in the same undo step
                this.graph.completeNewEdge(newEdge);
            }
        }
        finally
        {
            this.behaviorManager.fireAfterAddingEdgeAtPoints(newEdge, startPointOnGraph, point);
        }
        if (isAdded)
        {
            this.selectionHandler.setSelectedElement(newEdge);
            // Back to the selection tool, as after a link drawn with the tool (AddEdgeBehavior), once this event is over
            SwingUtilities.invokeLater(() -> this.graphToolsBar.reset());
        }
        repaint();
    }

    /**
     * @param event on a tool button
     * @return the node under the mouse a dropped link could leave; null over no node, a grouping area that refuses the link (its
     *         background, not a target), or anything in front of the diagram
     */
    private INode findStartNode(MouseEvent event)
    {
        Point2D point = getGraphPoint(event);
        if (point == null)
        {
            return null;
        }
        INode node = this.graph.findNodeUnderMarkers(point);
        if (node instanceof ContainerNode && !this.graph.canStartEdge(this.draggedTool, node))
        {
            return null;
        }
        return node;
    }

    /**
     * @param event on a tool button
     * @return the point of the diagram under the mouse, null if the mouse isn't over the visible diagram itself (beside it, or
     *         over the side bar opened in front of it)
     */
    private Point2D getGraphPoint(MouseEvent event)
    {
        Component diagram = this.editorPart.getSwingComponent();
        Component source = (Component) event.getSource();
        Point diagramPoint = SwingUtilities.convertPoint(source, event.getPoint(), diagram);
        if (!diagram.contains(diagramPoint))
        {
            return null;
        }
        Component window = SwingUtilities.getWindowAncestor(diagram);
        if (window != null)
        {
            Point windowPoint = SwingUtilities.convertPoint(source, event.getPoint(), window);
            Component componentUnderMouse = SwingUtilities.getDeepestComponentAt(window, windowPoint.x, windowPoint.y);
            if (componentUnderMouse == null || !SwingUtilities.isDescendingFrom(componentUnderMouse, diagram))
            {
                return null;
            }
        }
        return this.editorPart.toGraphPoint(diagramPoint);
    }

    private Point2D getRelativeLocation(INode node, Point2D pointOnGraph)
    {
        Point2D nodeLocation = node.getLocationOnGraph();
        return new Point2D.Double(pointOnGraph.getX() - nodeLocation.getX(), pointOnGraph.getY() - nodeLocation.getY());
    }

    private void reset()
    {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(getEscapeKeyDispatcher());
        this.edge = null;
        this.startNode = null;
        this.startPoint = null;
        this.currentPoint = null;
        this.targetNode = null;
        repaint();
    }

    /**
     * The line from where the tool was dropped to the mouse, as the one of the link handle
     */
    private void paintLine(Graphics2D g2, Point2D from, Point2D to)
    {
        double zoom = this.editorPart.getZoomFactor();
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.setColor(LINE_COLOR);
        g2.setStroke(new BasicStroke((float) (2 / zoom), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10,
                new float[] { (float) (6 / zoom), (float) (5 / zoom) }, 0));
        g2.draw(new Line2D.Double(from, to));
        g2.setStroke(oldStroke);
        g2.setColor(oldColor);
    }

    /**
     * Escape gives up the link while waiting for the other node. Registered only meanwhile.
     */
    private KeyEventDispatcher getEscapeKeyDispatcher()
    {
        if (this.escapeKeyDispatcher == null)
        {
            this.escapeKeyDispatcher = new KeyEventDispatcher()
            {
                @Override
                public boolean dispatchKeyEvent(KeyEvent event)
                {
                    if (event.getID() != KeyEvent.KEY_PRESSED || event.getKeyCode() != KeyEvent.VK_ESCAPE || !isLinking())
                    {
                        return false;
                    }
                    reset();
                    return true;
                }
            };
        }
        return this.escapeKeyDispatcher;
    }

    private void repaint()
    {
        JComponent component = this.editorPart.getSwingComponent();
        component.invalidate();
        component.repaint();
    }

    private static final Color LINE_COLOR = new Color(123, 79, 214);

    private static final Color REFUSED_COLOR = new Color(220, 53, 69);

    private static final Color CARD_BORDER_COLOR = new Color(180, 180, 190);

    private static final Color CARD_SHADOW_COLOR = new Color(0, 0, 0, 40);

    /** Distance from the cursor to the card of the dragged tool, right and below, on screen */
    private static final int CARD_OFFSET = 14;

    private static final int CARD_PADDING = 5;

    private static final int CARD_ARC = 10;

    private final IEditorPart editorPart;

    private final IGraph graph;

    private final IEditorPartSelectionHandler selectionHandler;

    private final IEditorPartBehaviorManager behaviorManager;

    private final IGraphToolsBar graphToolsBar;

    private KeyEventDispatcher escapeKeyDispatcher;

    /** True while the mouse events of the current gesture belong to this behavior */
    private boolean isGestureConsumed = false;

    /** The link tool dragged from the tool bar, from its press to its release */
    private IEdge draggedTool;

    /** The icon of the dragged tool, shown beside the cursor */
    private Icon draggedToolIcon;

    /** Where the dragged tool is over the diagram, on the graph; null while it isn't over the diagram */
    private Point2D dragPoint;

    /** The node under the mouse: where the link would start, or end once the tool is dropped */
    private INode targetNode;

    /** True if the node under the mouse accepts the link */
    private boolean isTargetAccepted;

    /** The link to add, while waiting for the other node */
    private IEdge edge;

    private INode startNode;

    private Point2D startPoint;

    private Point2D currentPoint;
}
