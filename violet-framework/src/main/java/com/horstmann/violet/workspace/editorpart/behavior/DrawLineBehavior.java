/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.editorpart.behavior;

import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.util.Arrays;
import java.util.Collections;

import javax.swing.JComponent;

import com.horstmann.violet.framework.util.KeyModifierUtil;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.Id;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.common.LineNode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.IEditorPartBehaviorManager;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBarListener;

/**
 * With the line tool, a press and drag anywhere, even upon the other elements, draws a straight line on the grid, at 45° steps
 * with Shift; a click lays a line of 8 grid steps, as a drop of the tool on the diagram does (AddNodeBehavior). Nothing outlines
 * the elements under it: a line is linked to nothing. The new line is selected and the tool goes back to the selection tool, as
 * after a new link; the line is then changed like any element (style tools and properties dialog), and bent by its handles
 * ({@link EditPointsBehavior}).
 * <p>
 * Comes right after EditPointsBehavior, as it consumes its gestures, and after the pencil button. Ctrl + drag still moves the
 * view (see DragGraphBehavior).
 * </p>
 */
public class DrawLineBehavior extends AbstractEditorPartBehavior
{
    public DrawLineBehavior(IEditorPart editorPart, IGraphToolsBar graphToolsBar)
    {
        this.editorPart = editorPart;
        this.graphToolsBar = graphToolsBar;
        graphToolsBar.addListener(new IGraphToolsBarListener()
        {
            @Override
            public void toolSelectionChanged(GraphTool selectedTool)
            {
                cancelLine();
            }
        });
    }

    /**
     * @return true if the tool draws lines
     */
    public static boolean isLineTool(GraphTool tool)
    {
        return tool != null && tool.getNodeOrEdge() instanceof LineNode;
    }

    private boolean isLineToolSelected()
    {
        return isLineTool(this.graphToolsBar.getSelectedTool());
    }

    @Override
    public void onMousePressed(MouseEvent event)
    {
        this.isGestureConsumed = false;
        if (event.getButton() != MouseEvent.BUTTON1 || KeyModifierUtil.isCtrl(event) || !isLineToolSelected())
        {
            cancelLine();
            return;
        }
        this.isGestureConsumed = true;
        event.consume();
        this.startPoint = snap(getPointOnGraph(event));
        this.endPoint = this.startPoint;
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
        if (this.startPoint == null)
        {
            return;
        }
        // Only the line is drawn again at each step, over an image of the diagram
        this.editorPart.startMoving(Collections.<INode> emptyList(), Collections.<IEdge> emptyList());
        this.endPoint = getEndPoint(event);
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
        if (event.getButton() != MouseEvent.BUTTON1 || this.startPoint == null)
        {
            return;
        }
        Point2D end = getEndPoint(event);
        double gridStep = getGridStep();
        if (end.distance(this.startPoint) < gridStep)
        {
            // A click: a line of a standard length
            end = new Point2D.Double(this.startPoint.getX() + CLICK_LENGTH_IN_GRID_STEPS * gridStep, this.startPoint.getY());
        }
        LineNode newNode = createLine(this.startPoint, end);
        this.startPoint = null;
        this.endPoint = null;
        if (addToGraph(newNode))
        {
            // As any new element, then back to the selection tool, as after a new link
            this.editorPart.getSelectionHandler().setSelectedElement(newNode);
            this.graphToolsBar.reset();
        }
        repaint();
    }

    @Override
    public void onMouseClicked(MouseEvent event)
    {
        if (this.isGestureConsumed)
        {
            event.consume(); // two lines laid close to each other aren't a double click
        }
    }

    /**
     * Paints the line being drawn
     */
    @Override
    public void onPaint(Graphics2D g2)
    {
        if (this.startPoint == null || this.endPoint == null || this.startPoint.equals(this.endPoint))
        {
            return;
        }
        createLine(this.startPoint, this.endPoint).draw(g2);
    }

    /**
     * @return the point under the mouse on the grid, on a direction at 45° steps from the start with Shift
     */
    private Point2D getEndPoint(MouseEvent event)
    {
        Point2D point = getPointOnGraph(event);
        if (!event.isShiftDown())
        {
            return snap(point);
        }
        double dx = point.getX() - this.startPoint.getX();
        double dy = point.getY() - this.startPoint.getY();
        double angle = Math.round(Math.atan2(dy, dx) / (Math.PI / 4)) * (Math.PI / 4);
        double length = Math.hypot(dx, dy);
        double gridStep = getGridStep();
        // Along the diagonal, the grid points are steps of the grid on both axes
        double x = Math.round(Math.cos(angle) * length / gridStep) * gridStep;
        double y = Math.round(Math.sin(angle) * length / gridStep) * gridStep;
        if (Math.abs(Math.cos(angle)) > 0.1 && Math.abs(Math.sin(angle)) > 0.1)
        {
            double side = Math.max(Math.abs(x), Math.abs(y));
            x = Math.signum(Math.cos(angle)) * side;
            y = Math.signum(Math.sin(angle)) * side;
        }
        return new Point2D.Double(this.startPoint.getX() + x, this.startPoint.getY() + y);
    }

    private void cancelLine()
    {
        if (this.startPoint != null)
        {
            this.startPoint = null;
            this.endPoint = null;
            repaint();
        }
    }

    private LineNode createLine(Point2D start, Point2D end)
    {
        LineNode newNode = getPrototype().clone();
        newNode.setId(new Id());
        newNode.setGraph(getGraph());
        newNode.setPointsOnGraph(Arrays.asList(start, end));
        return newNode;
    }

    private LineNode getPrototype()
    {
        return (LineNode) this.graphToolsBar.getSelectedTool().getNodeOrEdge();
    }

    /**
     * Adds the line as the node tools do, so that it can be undone (and takes the color chosen last, as a new link does)
     *
     * @return true if it is added
     */
    private boolean addToGraph(LineNode newNode)
    {
        IEditorPartBehaviorManager behaviorManager = this.editorPart.getBehaviorManager();
        Point2D location = newNode.getLocation();
        behaviorManager.fireBeforeAddingNodeAtPoint(newNode, location);
        try
        {
            if (getGraph().addNode(newNode, location))
            {
                newNode.incrementRevision();
                return true;
            }
            return false;
        }
        finally
        {
            behaviorManager.fireAfterAddingNodeAtPoint(newNode, location);
        }
    }

    private Point2D snap(Point2D p)
    {
        return getGraph().getGridSticker().snap(p);
    }

    private double getGridStep()
    {
        double step = this.editorPart.getGrid().getSnappingWidth();
        return step > 0 ? step : DEFAULT_GRID_STEP;
    }

    private Point2D getPointOnGraph(MouseEvent event)
    {
        return this.editorPart.toGraphPoint(event.getPoint());
    }

    private IGraph getGraph()
    {
        return this.editorPart.getGraph();
    }

    private void repaint()
    {
        JComponent component = this.editorPart.getSwingComponent();
        component.invalidate();
        component.repaint();
    }

    private final IEditorPart editorPart;

    private final IGraphToolsBar graphToolsBar;

    /** Start of the line being drawn (graph coordinates, on the grid), null if none */
    private Point2D startPoint;

    /** End of the line being drawn, null if none */
    private Point2D endPoint;

    private boolean isGestureConsumed;

    /** Length of a line laid by a click, or dropped from the tools (AddNodeBehavior) */
    static final int CLICK_LENGTH_IN_GRID_STEPS = 8;

    static final double DEFAULT_GRID_STEP = 10;
}
