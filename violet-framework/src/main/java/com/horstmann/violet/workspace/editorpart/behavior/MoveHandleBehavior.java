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
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import javax.swing.JComponent;
import javax.swing.undo.AbstractUndoableEdit;
import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;

import com.horstmann.violet.product.diagram.abstracts.ISelectable;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.IHandleNode;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.node.IResizableNode;
import com.horstmann.violet.product.diagram.abstracts.node.IRotatableNode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * Moves the salient points of a node ({@link IHandleNode}: the head of an arrow, a top corner of a basic rectangle moved
 * sideways). While the node alone is selected with the selection tool, an amber handle is drawn on each point, larger under the
 * mouse: a disc, or a pill with two arrow heads for a point that slides along a direction
 * ({@link IHandleNode#getHandleSlideDirection(int)}), with a two-way cursor. Dragging it moves the point, and may move or size
 * the node (a side of a basic rectangle pushed out). One drag is one undoable edit. Sizes on screen don't depend on the zoom.
 * <p>
 * It consumes the events of its gesture, so it comes before the selection and the drag.
 */
public class MoveHandleBehavior extends AbstractEditorPartBehavior
{

    public MoveHandleBehavior(IEditorPart editorPart, IGraphToolsBar graphToolsBar)
    {
        this.editorPart = editorPart;
        this.graphToolsBar = graphToolsBar;
    }

    @Override
    public void onMousePressed(MouseEvent event)
    {
        this.node = null;
        this.isGestureOnHandle = false;
        if (event.getButton() != MouseEvent.BUTTON1 || event.isControlDown())
        {
            return;
        }
        IHandleNode aNode = getSelectedHandleNode();
        int index = aNode == null ? -1 : findHandleIndex(aNode, event);
        if (index < 0)
        {
            return;
        }
        this.node = aNode;
        this.isGestureOnHandle = true;
        this.handleIndex = index;
        this.positionsBefore = aNode.getHandlePositions();
        this.locationBefore = (Point2D) aNode.getLocation().clone();
        this.sizeBefore = getPreferredSize(aNode);
        event.consume();
    }

    @Override
    public void onMouseDragged(MouseEvent event)
    {
        if (this.node == null)
        {
            return;
        }
        Point2D mousePoint = this.editorPart.toGraphPoint(event.getPoint());
        // The editor draws the rest of the diagram once, not at each step
        this.editorPart.startMoving(Collections.<INode> singletonList(this.node), Collections.<IEdge> emptyList());
        this.node.moveHandle(this.handleIndex, mousePoint);
        this.editorPart.getSwingComponent().setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
        this.editorPart.getSwingComponent().repaint();
        event.consume();
    }

    @Override
    public void onMouseReleased(MouseEvent event)
    {
        if (this.node == null)
        {
            return;
        }
        event.consume();
        IHandleNode movedNode = this.node;
        String before = this.positionsBefore;
        String after = movedNode.getHandlePositions();
        Point2D locationBefore = this.locationBefore;
        Point2D locationAfter = (Point2D) movedNode.getLocation().clone();
        Rectangle2D sizeBefore = this.sizeBefore;
        Rectangle2D sizeAfter = getPreferredSize(movedNode);
        this.node = null;
        this.editorPart.getSwingComponent().repaint();
        if (Objects.equals(before, after) && Objects.equals(locationBefore, locationAfter) && Objects.equals(sizeBefore, sizeAfter))
        {
            return;
        }
        BehaviorUtils.recordUndoableEdit(this.editorPart, new AbstractUndoableEdit()
        {
            @Override
            public void undo() throws CannotUndoException
            {
                super.undo();
                movedNode.setHandlePositions(before);
                restoreBounds(movedNode, locationBefore, sizeBefore);
            }

            @Override
            public void redo() throws CannotRedoException
            {
                super.redo();
                movedNode.setHandlePositions(after);
                restoreBounds(movedNode, locationAfter, sizeAfter);
            }
        });
    }

    @Override
    public void onMouseClicked(MouseEvent event)
    {
        // The click comes after the release, which ends the gesture: a (double) click on a handle lying upon the text of its node
        // must not open the editing of that text
        if (this.isGestureOnHandle)
        {
            event.consume();
        }
    }

    @Override
    public void onMouseMoved(MouseEvent event)
    {
        IHandleNode aNode = getSelectedHandleNode();
        int index = aNode == null ? -1 : findHandleIndex(aNode, event);
        JComponent component = this.editorPart.getSwingComponent();
        if (index >= 0)
        {
            component.setCursor(Cursor.getPredefinedCursor(getCursorType(aNode.getHandleSlideDirection(index))));
            event.consume(); // the behaviors after this one leave the cursor as it is
        }
        else if (this.hoveredIndex >= 0)
        {
            component.setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
        }
        if (index != this.hoveredIndex)
        {
            this.hoveredIndex = index;
            component.repaint();
        }
    }

    @Override
    public void onPaint(Graphics2D g2)
    {
        IHandleNode aNode = this.node != null ? this.node : getSelectedHandleNode();
        if (aNode == null)
        {
            return;
        }
        double zoom = this.editorPart.getZoomFactor();
        List<Point2D> handles = aNode.getHandles();
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        for (int i = 0; i < handles.size(); i++)
        {
            boolean isHot = this.node != null ? i == this.handleIndex : i == this.hoveredIndex;
            double radius = (isHot ? HOT_RADIUS : RADIUS) / zoom;
            Point2D p = handles.get(i);
            Double slideDirection = aNode.getHandleSlideDirection(i);
            if (slideDirection != null)
            {
                drawSlidingHandle(g2, p, slideDirection, zoom, isHot);
                continue;
            }
            Ellipse2D disc = new Ellipse2D.Double(p.getX() - radius, p.getY() - radius, 2 * radius, 2 * radius);
            g2.setColor(HANDLE_COLOR);
            g2.fill(disc);
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke((float) (2 / zoom)));
            g2.draw(disc);
        }
        g2.setStroke(oldStroke);
        g2.setColor(oldColor);
    }

    /**
     * Draws a handle that slides along a direction: an amber pill with a white arrow head at each end, pointing both ways
     */
    private void drawSlidingHandle(Graphics2D g2, Point2D p, double degrees, double zoom, boolean isHot)
    {
        double u = (isHot ? HOT_RADIUS / RADIUS : 1) / zoom;
        AffineTransform oldTransform = g2.getTransform();
        Stroke oldStroke = g2.getStroke();
        g2.translate(p.getX(), p.getY());
        g2.rotate(Math.toRadians(degrees));
        RoundRectangle2D pill = new RoundRectangle2D.Double(-PILL_LENGTH / 2 * u, -PILL_WIDTH / 2 * u, PILL_LENGTH * u,
                PILL_WIDTH * u, PILL_WIDTH * u, PILL_WIDTH * u);
        g2.setColor(HANDLE_COLOR);
        g2.fill(pill);
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke((float) (1.5 / zoom)));
        g2.draw(pill);
        Path2D arrows = new Path2D.Double();
        double tip = PILL_LENGTH / 2 - 3;
        arrows.moveTo(-tip * u, 0);
        arrows.lineTo((-tip + 3.5) * u, -3 * u);
        arrows.lineTo((-tip + 3.5) * u, 3 * u);
        arrows.closePath();
        arrows.moveTo(tip * u, 0);
        arrows.lineTo((tip - 3.5) * u, -3 * u);
        arrows.lineTo((tip - 3.5) * u, 3 * u);
        arrows.closePath();
        g2.fill(arrows);
        g2.setStroke(oldStroke);
        g2.setTransform(oldTransform);
    }

    /**
     * @return the cursor of a handle: a two-way arrow along the direction it slides in, the move cursor for a free one
     */
    private int getCursorType(Double slideDirection)
    {
        if (slideDirection == null)
        {
            return Cursor.MOVE_CURSOR;
        }
        double radians = Math.toRadians(slideDirection);
        return Math.abs(Math.cos(radians)) >= Math.abs(Math.sin(radians)) ? Cursor.E_RESIZE_CURSOR : Cursor.N_RESIZE_CURSOR;
    }

    /**
     * @return a copy of the size wished for a resizable node, or null
     */
    private Rectangle2D getPreferredSize(IHandleNode aNode)
    {
        if (!(aNode instanceof IResizableNode))
        {
            return null;
        }
        Rectangle2D size = ((IResizableNode) aNode).getPreferredSize();
        return size == null ? null : (Rectangle2D) size.clone();
    }

    /**
     * Puts the node back where it was, at the size it had
     */
    private void restoreBounds(IHandleNode aNode, Point2D location, Rectangle2D size)
    {
        aNode.setLocation((Point2D) location.clone());
        if (aNode instanceof IResizableNode)
        {
            Rectangle2D newSize = size == null ? null : (Rectangle2D) size.clone();
            if (newSize != null && aNode instanceof IRotatableNode && ((IRotatableNode) aNode).isTurnedAcross())
            {
                // The size read is the one of the node before it turns, the size given is the one seen on the screen
                newSize = new Rectangle2D.Double(0, 0, newSize.getHeight(), newSize.getWidth());
            }
            ((IResizableNode) aNode).setPreferredSize(newSize);
        }
        this.editorPart.getSwingComponent().repaint();
    }

    /**
     * @return the node selected alone with the selection tool, if it has handles; null otherwise
     */
    private IHandleNode getSelectedHandleNode()
    {
        if (!GraphTool.SELECTION_TOOL.equals(this.graphToolsBar.getSelectedTool()))
        {
            return null;
        }
        if (isEditingText())
        {
            // Hidden while a text is edited in place, as the rotation handle: the box of the text would lie over them
            return null;
        }
        List<ISelectable> selected = this.editorPart.getSelectionHandler().getSelectedElements();
        if (selected.size() != 1 || !(selected.get(0) instanceof IHandleNode))
        {
            return null;
        }
        IHandleNode aNode = (IHandleNode) selected.get(0);
        return aNode.getHandles().isEmpty() ? null : aNode;
    }

    private boolean isEditingText()
    {
        for (EditTextInPlaceBehavior behavior : this.editorPart.getBehaviorManager().getBehaviors(EditTextInPlaceBehavior.class))
        {
            if (behavior.isEditing())
            {
                return true;
            }
        }
        return false;
    }

    /**
     * @return the index of the handle under the mouse, the closest one first, or -1
     */
    private int findHandleIndex(IHandleNode aNode, MouseEvent event)
    {
        double best = HIT_RADIUS;
        int result = -1;
        List<Point2D> handles = aNode.getHandles();
        for (int i = 0; i < handles.size(); i++)
        {
            double distance = event.getPoint().distance(this.editorPart.toComponentPoint(handles.get(i)));
            if (distance <= best)
            {
                best = distance;
                result = i;
            }
        }
        return result;
    }

    private final IEditorPart editorPart;

    private final IGraphToolsBar graphToolsBar;

    /** The node whose handle is being dragged, null between two gestures */
    private IHandleNode node;

    private int handleIndex;

    private int hoveredIndex = -1;

    /** True from a press on a handle until the next press, so that the click following its release is consumed too */
    private boolean isGestureOnHandle;

    private String positionsBefore;

    private Point2D locationBefore;

    private Rectangle2D sizeBefore;

    /** Radius of a handle on screen, in pixels */
    private static final double RADIUS = 5;

    /** Radius of the handle under the mouse or dragged, on screen */
    private static final double HOT_RADIUS = 7;

    /** Distance on screen from the center of a handle at which it is grabbed */
    private static final double HIT_RADIUS = 10;

    /** Size on screen of a handle that slides, along its direction and across */
    private static final double PILL_LENGTH = 20;

    private static final double PILL_WIDTH = 10;

    private static final Color HANDLE_COLOR = new Color(224, 146, 26);

}
