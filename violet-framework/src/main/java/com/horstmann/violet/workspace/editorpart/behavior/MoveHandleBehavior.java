package com.horstmann.violet.workspace.editorpart.behavior;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import javax.swing.JComponent;
import javax.swing.undo.AbstractUndoableEdit;
import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;
import javax.swing.undo.CompoundEdit;

import com.horstmann.violet.framework.file.IGraphFile;
import com.horstmann.violet.product.diagram.abstracts.ISelectable;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.IHandleNode;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * Moves the salient points of a node ({@link IHandleNode}: the tip of an arrow, the slant of a parallelogram). While the node
 * alone is selected with the selection tool, a round amber handle is drawn on each point, larger under the mouse; dragging it
 * moves the point. One drag is one undoable edit. Sizes on screen don't depend on the zoom.
 * <p>
 * It consumes the events of its gesture, so it comes before the selection and the drag.
 */
public class MoveHandleBehavior extends AbstractEditorPartBehavior
{

    public MoveHandleBehavior(IEditorPart editorPart, IGraphToolsBar graphToolsBar, IGraphFile graphFile)
    {
        this.editorPart = editorPart;
        this.graphToolsBar = graphToolsBar;
        this.graphFile = graphFile;
    }

    @Override
    public void onMousePressed(MouseEvent event)
    {
        this.node = null;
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
        this.handleIndex = index;
        this.positionsBefore = aNode.getHandlePositions();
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
        this.node = null;
        this.editorPart.getSwingComponent().repaint();
        if (Objects.equals(before, after))
        {
            return;
        }
        this.graphFile.setSaveRequired();
        List<UndoRedoCompoundBehavior> undoRedoBehaviors = this.editorPart.getBehaviorManager()
                .getBehaviors(UndoRedoCompoundBehavior.class);
        if (undoRedoBehaviors.size() != 1)
        {
            return;
        }
        UndoRedoCompoundBehavior undoRedoBehavior = undoRedoBehaviors.get(0);
        undoRedoBehavior.startHistoryCapture();
        CompoundEdit capturedEdit = undoRedoBehavior.getCurrentCapturedEdit();
        capturedEdit.addEdit(new AbstractUndoableEdit()
        {
            @Override
            public void undo() throws CannotUndoException
            {
                super.undo();
                movedNode.setHandlePositions(before);
            }

            @Override
            public void redo() throws CannotRedoException
            {
                super.redo();
                movedNode.setHandlePositions(after);
            }
        });
        undoRedoBehavior.stopHistoryCapture();
    }

    @Override
    public void onMouseClicked(MouseEvent event)
    {
        if (this.node != null)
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
            component.setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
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
     * @return the node selected alone with the selection tool, if it has handles; null otherwise
     */
    private IHandleNode getSelectedHandleNode()
    {
        if (!GraphTool.SELECTION_TOOL.equals(this.graphToolsBar.getSelectedTool()))
        {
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

    private final IGraphFile graphFile;

    /** The node whose handle is being dragged, null between two gestures */
    private IHandleNode node;

    private int handleIndex;

    private int hoveredIndex = -1;

    private String positionsBefore;

    /** Radius of a handle on screen, in pixels */
    private static final double RADIUS = 5;

    /** Radius of the handle under the mouse or dragged, on screen */
    private static final double HOT_RADIUS = 7;

    /** Distance on screen from the center of a handle at which it is grabbed */
    private static final double HIT_RADIUS = 10;

    private static final Color HANDLE_COLOR = new Color(224, 146, 26);

}
