package com.horstmann.violet.workspace.editorpart.behavior;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.Graphics2D;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.Window;
import java.awt.event.HierarchyEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.swing.JComponent;
import javax.swing.MenuSelectionManager;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;
import javax.swing.undo.AbstractUndoableEdit;
import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;
import javax.swing.undo.CompoundEdit;

import com.horstmann.violet.framework.file.IGraphFile;
import com.horstmann.violet.framework.injection.resources.ResourceBundleInjector;
import com.horstmann.violet.framework.injection.resources.annotation.ResourceBundleBean;
import com.horstmann.violet.framework.util.GrabberUtils;
import com.horstmann.violet.framework.util.KeyModifierUtil;
import com.horstmann.violet.product.diagram.abstracts.ISelectable;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.common.LineNode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * Edits the points of the line selected alone ({@link LineNode}), with the selection tool or the line tool: each point has a
 * round handle, as the transition points of the links, dragged on the grid; the middle of each segment long enough has a "+"
 * handle, whose drag adds a point there. A click on a point, or its drag, selects it: larger filled handle in a halo, and a small
 * trash button beside it. A selected point is removed, as long as two are left, by a tap or a click on the trash, by Delete or
 * Backspace (a window key dispatcher, so before the Delete menu, which would remove the whole line; the menu and the button go
 * through {@link #removeSelectedPoint()} too), and any point by a drag bringing it back in line with its neighbors (no double
 * click: not intuitive, user's choice). One gesture is one undoable edit. Tool tips tell these gestures.
 * <p>
 * It consumes the events of its gestures, so it comes before the line tool, the double click editing, the selection, the lasso and
 * the drag.
 * </p>
 */
public class EditLinePointsBehavior extends AbstractEditorPartBehavior implements KeyEventDispatcher
{
    public EditLinePointsBehavior(IEditorPart editorPart, IGraphToolsBar graphToolsBar, IGraphFile graphFile)
    {
        ResourceBundleInjector.getInjector().inject(this);
        this.editorPart = editorPart;
        this.graphToolsBar = graphToolsBar;
        this.graphFile = graphFile;
        // No mouse exit event for the behaviors: listen to the component itself
        editorPart.getSwingComponent().addMouseListener(new MouseAdapter()
        {
            @Override
            public void mouseExited(MouseEvent event)
            {
                setHoveredHandle(null);
                setTrashHovered(false);
            }
        });
        // The keys only while this diagram is showing
        editorPart.getSwingComponent().addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0)
            {
                updateKeyListening();
            }
        });
        updateKeyListening();
    }

    /**
     * Delete or Backspace removes the selected point, while it isn't the last but two (then the Delete menu removes the line)
     */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event)
    {
        int keyCode = event.getKeyCode();
        if (event.getID() != KeyEvent.KEY_PRESSED || (keyCode != KeyEvent.VK_DELETE && keyCode != KeyEvent.VK_BACK_SPACE))
        {
            return false;
        }
        return isForDiagram(event) && removeSelectedPoint();
    }

    @Override
    public void onMousePressed(MouseEvent event)
    {
        this.isGestureConsumed = false;
        this.line = null;
        if (event.getButton() != MouseEvent.BUTTON1 || KeyModifierUtil.isCtrl(event))
        {
            return;
        }
        LineNode selectedLine = getSelectedLine();
        this.isTrashGesture = false;
        if (isOnTrash(event))
        {
            this.isTrashGesture = true;
            this.isGestureConsumed = true;
            event.consume();
            return;
        }
        Handle handle = findHandle(selectedLine, event);
        if (handle == null)
        {
            setSelectedPoint(null, -1); // a press elsewhere
            return;
        }
        this.isGestureConsumed = true;
        event.consume();
        List<Point2D> points = selectedLine.getPointsOnGraph();
        setSelectedPoint(null, -1);
        this.line = selectedLine;
        this.pointsBefore = points;
        this.draggedIndex = handle.isAddingPoint ? handle.index + 1 : handle.index;
        this.isAddingPoint = handle.isAddingPoint;
    }

    @Override
    public void onMouseDragged(MouseEvent event)
    {
        if (!this.isGestureConsumed)
        {
            return;
        }
        event.consume();
        if (this.line == null)
        {
            return;
        }
        List<Point2D> points = new ArrayList<Point2D>(this.pointsBefore);
        Point2D newPoint = this.editorPart.getGraph().getGridSticker().snap(this.editorPart.toGraphPoint(event.getPoint()));
        if (this.isAddingPoint)
        {
            points.add(this.draggedIndex, newPoint);
        }
        else
        {
            points.set(this.draggedIndex, newPoint);
        }
        // The editor draws the rest of the diagram once, not at each step
        this.editorPart.startMoving(Collections.<INode> singletonList(this.line), Collections.<IEdge> emptyList());
        this.line.setPointsOnGraph(points);
        this.lastDraggedPoint = newPoint;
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
        if (this.isTrashGesture)
        {
            this.isTrashGesture = false;
            if (isOnTrash(event))
            {
                removeSelectedPoint();
            }
            return;
        }
        LineNode movedLine = this.line;
        this.line = null;
        if (movedLine == null)
        {
            return;
        }
        List<Point2D> cleaned = removeUselessPoints(movedLine.getPointsOnGraph());
        movedLine.setPointsOnGraph(cleaned.size() >= 2 ? cleaned : this.pointsBefore);
        recordChange(movedLine, this.pointsBefore, movedLine.getPointsOnGraph());
        List<Point2D> pointsAfter = movedLine.getPointsOnGraph();
        if (this.pointsBefore.equals(pointsAfter))
        {
            if (!this.isAddingPoint)
            {
                setSelectedPoint(movedLine, this.draggedIndex); // a click on a point selects it
            }
        }
        else
        {
            // The moved point stays selected, unless it went (back in line with its neighbors)
            setSelectedPoint(movedLine, this.lastDraggedPoint == null ? -1 : pointsAfter.indexOf(this.lastDraggedPoint));
        }
        this.lastDraggedPoint = null;
        setHoveredHandle(findHandle(movedLine, event));
        repaint();
    }

    @Override
    public void onMouseClicked(MouseEvent event)
    {
        if (this.isGestureConsumed)
        {
            event.consume(); // neither a selection nor the properties dialog (a double click on a handle does nothing)
        }
    }

    @Override
    public void onMouseMoved(MouseEvent event)
    {
        LineNode selectedLine = getSelectedLine();
        boolean isOnTrash = isOnTrash(event);
        setTrashHovered(isOnTrash);
        Handle handle = isOnTrash ? null : findHandle(selectedLine, event);
        setHoveredHandle(handle);
        JComponent component = this.editorPart.getSwingComponent();
        if (isOnTrash)
        {
            component.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            component.setToolTipText(this.trashToolTip);
            event.consume();
            this.isCursorShown = true;
        }
        else if (handle != null)
        {
            component.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            boolean isRemovable = selectedLine.getPointsOnGraph().size() > 2;
            component.setToolTipText(handle.isAddingPoint ? this.addPointToolTip
                    : isRemovable ? this.removablePointToolTip : this.pointToolTip);
            event.consume(); // the behaviors after this one leave the cursor as it is
            this.isCursorShown = true;
        }
        else if (this.isCursorShown)
        {
            component.setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
            component.setToolTipText(null);
            this.isCursorShown = false;
        }
    }

    @Override
    public void onPaint(Graphics2D g2)
    {
        LineNode selectedLine = this.line != null ? this.line : getSelectedLine();
        if (selectedLine == null)
        {
            return;
        }
        double zoom = this.editorPart.getZoomFactor();
        List<Point2D> points = selectedLine.getPointsOnGraph();
        if (this.line == null)
        {
            for (int i = 0; i < points.size() - 1; i++)
            {
                if (isLongEnoughToAddPoint(points.get(i), points.get(i + 1)))
                {
                    boolean isHovered = this.hoveredHandle != null && this.hoveredHandle.isAddingPoint
                            && this.hoveredHandle.index == i;
                    GrabberUtils.drawAddPointHandle(g2, getMiddle(points.get(i), points.get(i + 1)), zoom, isHovered);
                }
            }
        }
        for (int i = 0; i < points.size(); i++)
        {
            boolean isDragged = this.line != null && i == this.draggedIndex;
            boolean isHovered = this.line == null && this.hoveredHandle != null && !this.hoveredHandle.isAddingPoint
                    && this.hoveredHandle.index == i;
            boolean isSelected = this.line == null && i == getSelectedPointIndex();
            GrabberUtils.drawTransitionPointHandle(g2, points.get(i), zoom, isSelected, isDragged || isHovered || isSelected);
        }
        Point2D trashCenter = getTrashCenter();
        if (trashCenter != null)
        {
            GrabberUtils.drawTrashButton(g2, trashCenter, zoom, this.isTrashHovered);
        }
    }

    /**
     * @return where the trash button of the selected point is, on the graph; null if none (no point selected, or only two left)
     */
    private Point2D getTrashCenter()
    {
        int index = getSelectedPointIndex();
        if (index < 0 || this.line != null)
        {
            return null;
        }
        List<Point2D> points = getSelectedLine().getPointsOnGraph();
        if (points.size() <= 2)
        {
            return null;
        }
        // Of eight places around the point, the one farthest from the line
        Point2D point = points.get(index);
        double distance = TRASH_DISTANCE / this.editorPart.getZoomFactor();
        Point2D best = null;
        double bestClearance = -1;
        for (int i = 0; i < 8; i++)
        {
            double angle = -Math.PI / 4 + i * Math.PI / 4; // up right first
            Point2D candidate = new Point2D.Double(point.getX() + distance * Math.cos(angle),
                    point.getY() + distance * Math.sin(angle));
            double clearance = Double.MAX_VALUE;
            for (int j = 0; j < points.size() - 1; j++)
            {
                Point2D start = points.get(j);
                Point2D end = points.get(j + 1);
                clearance = Math.min(clearance,
                        Line2D.ptSegDist(start.getX(), start.getY(), end.getX(), end.getY(), candidate.getX(), candidate.getY()));
            }
            if (clearance > bestClearance + 0.5)
            {
                best = candidate;
                bestClearance = clearance;
            }
        }
        return best;
    }

    private boolean isOnTrash(MouseEvent event)
    {
        Point2D center = getTrashCenter();
        if (center == null)
        {
            return false;
        }
        double radius = (GrabberUtils.TRASH_BUTTON_RADIUS + TRASH_HIT_MARGIN) / this.editorPart.getZoomFactor();
        return center.distance(this.editorPart.toGraphPoint(event.getPoint())) <= radius;
    }

    private void setTrashHovered(boolean isHovered)
    {
        if (isHovered != this.isTrashHovered)
        {
            this.isTrashHovered = isHovered;
            repaint();
        }
    }

    /**
     * Keys pressed in this diagram's window, outside of text fields and open menus, without Ctrl, Alt nor Meta
     */
    private boolean isForDiagram(KeyEvent event)
    {
        if (event.isControlDown() || event.isAltDown() || event.isMetaDown() || event.isAltGraphDown())
        {
            return false;
        }
        Component component = event.getComponent();
        if (component == null || component instanceof JTextComponent)
        {
            return false;
        }
        if (MenuSelectionManager.defaultManager().getSelectedPath().length > 0)
        {
            return false;
        }
        Window window = component instanceof Window ? (Window) component : SwingUtilities.getWindowAncestor(component);
        return window != null && window == SwingUtilities.getWindowAncestor(this.editorPart.getSwingComponent());
    }

    private void updateKeyListening()
    {
        boolean isShowing = this.editorPart.getSwingComponent().isShowing();
        if (isShowing == this.isListeningToKeys)
        {
            return;
        }
        KeyboardFocusManager focusManager = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        if (isShowing)
        {
            focusManager.addKeyEventDispatcher(this);
        }
        else
        {
            focusManager.removeKeyEventDispatcher(this);
        }
        this.isListeningToKeys = isShowing;
    }

    /**
     * Removes the point selected by a click, as one undoable edit. Called by the editor when the selection is removed (Delete key,
     * menu, button): the point goes instead of the whole line.
     *
     * @return true if a point was removed; false if no point is selected, or if the line has only two points (the line itself is
     *         then removed)
     */
    public boolean removeSelectedPoint()
    {
        int index = getSelectedPointIndex();
        LineNode selectedLine = getSelectedLine();
        if (index < 0 || selectedLine == null || selectedLine.getPointsOnGraph().size() <= 2)
        {
            return false;
        }
        removePoint(selectedLine, selectedLine.getPointsOnGraph(), index);
        return true;
    }

    /**
     * @return the index of the point selected by a click, -1 if none (or if its line isn't selected alone any more)
     */
    private int getSelectedPointIndex()
    {
        LineNode selectedLine = getSelectedLine();
        if (selectedLine == null || selectedLine != this.selectedPointLine
                || this.selectedPointIndex >= selectedLine.getPointsOnGraph().size())
        {
            return -1;
        }
        return this.selectedPointIndex;
    }

    private void setSelectedPoint(LineNode aLine, int index)
    {
        if (aLine == this.selectedPointLine && index == this.selectedPointIndex)
        {
            return;
        }
        this.selectedPointLine = aLine;
        this.selectedPointIndex = index;
        repaint();
    }

    /**
     * @return the line selected alone with the selection tool or the line tool (a new line is selected), null if none
     */
    private LineNode getSelectedLine()
    {
        GraphTool tool = this.graphToolsBar.getSelectedTool();
        if (!GraphTool.SELECTION_TOOL.equals(tool) && !DrawLineBehavior.isLineTool(tool))
        {
            return null;
        }
        List<ISelectable> selectedElements = this.editorPart.getSelectionHandler().getSelectedElements();
        if (selectedElements.size() != 1 || !(selectedElements.get(0) instanceof LineNode))
        {
            return null;
        }
        LineNode selectedLine = (LineNode) selectedElements.get(0);
        return this.editorPart.getGraph().getAllNodes().contains(selectedLine) ? selectedLine : null;
    }

    /**
     * @return the handle under the mouse, its points before its "+" handles, the closest one first; null if none
     */
    private Handle findHandle(LineNode selectedLine, MouseEvent event)
    {
        if (selectedLine == null)
        {
            return null;
        }
        Point2D mousePoint = this.editorPart.toGraphPoint(event.getPoint());
        double maxDistance = HANDLE_HIT_DISTANCE / this.editorPart.getZoomFactor();
        List<Point2D> points = selectedLine.getPointsOnGraph();
        Handle found = null;
        double foundDistance = maxDistance;
        for (int i = 0; i < points.size(); i++)
        {
            double distance = points.get(i).distance(mousePoint);
            if (distance <= foundDistance)
            {
                found = new Handle(i, false);
                foundDistance = distance;
            }
        }
        if (found != null)
        {
            return found;
        }
        for (int i = 0; i < points.size() - 1; i++)
        {
            if (!isLongEnoughToAddPoint(points.get(i), points.get(i + 1)))
            {
                continue;
            }
            double distance = getMiddle(points.get(i), points.get(i + 1)).distance(mousePoint);
            if (distance <= foundDistance)
            {
                found = new Handle(i, true);
                foundDistance = distance;
            }
        }
        return found;
    }

    /**
     * @return true if the segment leaves room on screen for a "+" handle between the handles of its ends
     */
    private boolean isLongEnoughToAddPoint(Point2D start, Point2D end)
    {
        return start.distance(end) * this.editorPart.getZoomFactor() >= MIN_SEGMENT_LENGTH_FOR_ADDING;
    }

    private Point2D getMiddle(Point2D start, Point2D end)
    {
        return new Point2D.Double((start.getX() + end.getX()) / 2, (start.getY() + end.getY()) / 2);
    }

    /**
     * Removes a point, as one undoable edit, as long as two points are left
     */
    private void removePoint(LineNode selectedLine, List<Point2D> points, int index)
    {
        setSelectedPoint(null, -1);
        if (points.size() <= 2 || index < 0 || index >= points.size())
        {
            return;
        }
        List<Point2D> newPoints = new ArrayList<Point2D>(points);
        newPoints.remove(index);
        selectedLine.setPointsOnGraph(newPoints);
        recordChange(selectedLine, points, selectedLine.getPointsOnGraph());
        setHoveredHandle(null);
        repaint();
    }

    /**
     * @return the points without those at the same place as the previous one, nor those in line with their neighbors
     */
    private List<Point2D> removeUselessPoints(List<Point2D> points)
    {
        List<Point2D> result = new ArrayList<Point2D>();
        for (Point2D aPoint : points)
        {
            if (result.isEmpty() || result.get(result.size() - 1).distance(aPoint) > SAME_PLACE_DISTANCE)
            {
                result.add(aPoint);
            }
        }
        int i = 1;
        while (i < result.size() - 1)
        {
            Point2D a = result.get(i - 1);
            Point2D b = result.get(i);
            Point2D c = result.get(i + 1);
            double cross = (b.getX() - a.getX()) * (c.getY() - a.getY()) - (b.getY() - a.getY()) * (c.getX() - a.getX());
            double dot = (b.getX() - a.getX()) * (c.getX() - b.getX()) + (b.getY() - a.getY()) * (c.getY() - b.getY());
            if (Math.abs(cross) < SAME_PLACE_DISTANCE && dot >= 0)
            {
                result.remove(i); // in line, between its neighbors
            }
            else
            {
                i++;
            }
        }
        return result;
    }

    /**
     * Records the change as one undoable edit, if there is a change
     */
    private void recordChange(LineNode changedLine, List<Point2D> before, List<Point2D> after)
    {
        if (before.equals(after))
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
                changedLine.setPointsOnGraph(before);
            }

            @Override
            public void redo() throws CannotRedoException
            {
                super.redo();
                changedLine.setPointsOnGraph(after);
            }
        });
        undoRedoBehavior.stopHistoryCapture();
    }

    private void setHoveredHandle(Handle handle)
    {
        if (handle == null ? this.hoveredHandle == null : handle.equals(this.hoveredHandle))
        {
            return;
        }
        this.hoveredHandle = handle;
        repaint();
    }

    private void repaint()
    {
        JComponent component = this.editorPart.getSwingComponent();
        component.invalidate();
        component.repaint();
    }

    /**
     * A handle of the selected line: a point, or the "+" in the middle of the segment starting at this index
     */
    private static final class Handle
    {
        Handle(int index, boolean isAddingPoint)
        {
            this.index = index;
            this.isAddingPoint = isAddingPoint;
        }

        @Override
        public boolean equals(Object other)
        {
            return other instanceof Handle && ((Handle) other).index == this.index
                    && ((Handle) other).isAddingPoint == this.isAddingPoint;
        }

        @Override
        public int hashCode()
        {
            return 2 * this.index + (this.isAddingPoint ? 1 : 0);
        }

        final int index;

        final boolean isAddingPoint;
    }

    private final IEditorPart editorPart;

    private final IGraphToolsBar graphToolsBar;

    private final IGraphFile graphFile;

    /** The line whose point is being dragged, null between two gestures */
    private LineNode line;

    /** Its points at the press */
    private List<Point2D> pointsBefore;

    /** Index of the dragged point, in the points once it is added */
    private int draggedIndex;

    /** True if the dragged point is added by the gesture ("+" handle) */
    private boolean isAddingPoint;

    private Handle hoveredHandle;

    private boolean isGestureConsumed;

    private boolean isCursorShown;

    /** The line whose point is selected by a click, null if none */
    private LineNode selectedPointLine;

    private int selectedPointIndex = -1;

    /** Where the dragged point was last put, null if none */
    private Point2D lastDraggedPoint;

    private boolean isTrashGesture;

    private boolean isTrashHovered;

    private boolean isListeningToKeys;

    @ResourceBundleBean(key = "line.trash.tooltip")
    private String trashToolTip;

    @ResourceBundleBean(key = "line.point.tooltip")
    private String pointToolTip;

    @ResourceBundleBean(key = "line.removable_point.tooltip")
    private String removablePointToolTip;

    @ResourceBundleBean(key = "line.add_point.tooltip")
    private String addPointToolTip;

    /** Distance on screen from the selected point to the center of its trash button */
    private static final double TRASH_DISTANCE = 26;

    /** Room around the trash button, on screen, where a press still hits it (fingers) */
    private static final double TRASH_HIT_MARGIN = 3;

    /** Distance to a handle, in pixels on screen, from which it is grabbed */
    private static final double HANDLE_HIT_DISTANCE = 9;

    /** Under this length on screen, a segment has no "+" handle: it would touch the handles of its ends */
    private static final double MIN_SEGMENT_LENGTH_FOR_ADDING = 36;

    /** Two points closer than this, on the graph, are at the same place; a point closer to the line of its neighbors is in line */
    private static final double SAME_PLACE_DISTANCE = 0.5;
}
