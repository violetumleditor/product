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
import com.horstmann.violet.product.diagram.abstracts.edge.EdgeTransitionPoint;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.edge.ITransitionPoint;
import com.horstmann.violet.product.diagram.abstracts.edge.SegmentedLineEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.property.BentStyle;
import com.horstmann.violet.product.diagram.common.LineNode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * Edits the points of the element selected alone: a line ({@link LineNode}), with the selection tool or the line tool, or a direct
 * link (bent style straight or free, see {@link #isDirectEdge(IEdge)}), with the selection tool. Each point has a round handle,
 * dragged on the grid (for a link, its transition points only: its ends keep their own handles, see ReconnectEdgeBehavior); the
 * middle of each segment long enough has a "+" handle, whose drag adds a point there (on a straight link, a transition point,
 * which makes it free, as before). A click on a point, or its drag, selects it: larger filled handle in a halo. A selected point
 * is removed by Delete or Backspace (a window key dispatcher, so before the Delete menu, which would remove the whole element),
 * by the Delete menu and the delete button of the menu bar, which go through {@link #removeSelectedPoint()} (no trash beside the
 * point: it would do the same, user's choice), and any point by a drag bringing it back in line with its neighbors (no double
 * click: not intuitive, user's choice); a line keeps two points at least. One gesture is one undoable edit. Tool tips tell these gestures.
 * <p>
 * The transition points of a link stay what they were (file format unchanged): the behaviors that used to add and drag them, and
 * the small handles drawn by SelectByClickBehavior, give way on the elements shown here ({@link #isShowingPointsOf(ISelectable)}).
 * </p>
 * <p>
 * It consumes the events of its gestures, so it comes before the line tool, the double click editing, the selection, the lasso and
 * the drag.
 * </p>
 */
public class EditPointsBehavior extends AbstractEditorPartBehavior implements KeyEventDispatcher
{
    public EditPointsBehavior(IEditorPart editorPart, IGraphToolsBar graphToolsBar, IGraphFile graphFile)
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
     * @param edge an edge
     * @return true for a link whose path goes straight through its transition points: a segmented line in the straight or free
     *         bent style, between two distinct nodes
     */
    public boolean isDirectEdge(IEdge edge)
    {
        if (!(edge instanceof SegmentedLineEdge) || !edge.isTransitionPointsSupported())
        {
            return false;
        }
        BentStyle bentStyle = ((SegmentedLineEdge) edge).getBentStyle();
        if (!BentStyle.STRAIGHT.equals(bentStyle) && !BentStyle.FREE.equals(bentStyle))
        {
            return false;
        }
        return edge.getStartNode() != null && edge.getEndNode() != null && edge.getStartNode() != edge.getEndNode();
    }

    /**
     * @param element a selected element
     * @return true if this behavior shows and edits its points: the other behaviors leave them alone
     */
    public boolean isShowingPointsOf(ISelectable element)
    {
        EditedPoints edited = getEditedPoints();
        return edited != null && edited.getElement() == element;
    }

    /**
     * Delete or Backspace removes the selected point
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
        this.dragged = null;
        if (event.getButton() != MouseEvent.BUTTON1 || KeyModifierUtil.isCtrl(event))
        {
            return;
        }
        EditedPoints edited = getEditedPoints();
        Handle handle = findHandle(edited, event);
        if (handle == null)
        {
            setSelectedPoint(null, -1); // a press elsewhere
            return;
        }
        this.isGestureConsumed = true;
        event.consume();
        setSelectedPoint(null, -1);
        this.dragged = edited;
        this.pointsBefore = edited.getPoints();
        this.draggedIndex = handle.isAddingPoint ? handle.index + 1 : handle.index;
        this.isAddingPoint = handle.isAddingPoint;
        edited.beginChange();
    }

    @Override
    public void onMouseDragged(MouseEvent event)
    {
        if (!this.isGestureConsumed)
        {
            return;
        }
        event.consume();
        if (this.dragged == null)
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
        this.dragged.startMoving();
        this.dragged.setPoints(points);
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
        EditedPoints edited = this.dragged;
        this.dragged = null;
        if (edited == null)
        {
            return;
        }
        List<Point2D> cleaned = removeUselessPoints(edited.getPoints());
        edited.setPoints(cleaned.size() >= 2 ? cleaned : this.pointsBefore);
        List<Point2D> pointsAfter = edited.getPoints();
        edited.endChange(this.pointsBefore, pointsAfter);
        if (this.pointsBefore.equals(pointsAfter))
        {
            if (!this.isAddingPoint)
            {
                setSelectedPoint(edited.getElement(), this.draggedIndex); // a click on a point selects it
            }
        }
        else
        {
            // The moved point stays selected, unless it went (back in line with its neighbors)
            setSelectedPoint(edited.getElement(), this.lastDraggedPoint == null ? -1 : pointsAfter.indexOf(this.lastDraggedPoint));
        }
        this.lastDraggedPoint = null;
        setHoveredHandle(findHandle(edited, event));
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
        EditedPoints edited = getEditedPoints();
        Handle handle = findHandle(edited, event);
        setHoveredHandle(handle);
        JComponent component = this.editorPart.getSwingComponent();
        if (handle != null)
        {
            component.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            component.setToolTipText(handle.isAddingPoint ? this.addPointToolTip : this.pointToolTip);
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
        EditedPoints edited = this.dragged != null ? this.dragged : getEditedPoints();
        if (edited == null)
        {
            return;
        }
        double zoom = this.editorPart.getZoomFactor();
        List<Point2D> points = edited.getPoints();
        if (this.dragged == null)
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
            if (!edited.isHandle(i, points.size()))
            {
                continue;
            }
            boolean isDragged = this.dragged != null && i == this.draggedIndex;
            boolean isHovered = this.dragged == null && this.hoveredHandle != null && !this.hoveredHandle.isAddingPoint
                    && this.hoveredHandle.index == i;
            boolean isSelected = this.dragged == null && i == getSelectedPointIndex();
            GrabberUtils.drawTransitionPointHandle(g2, points.get(i), zoom, isSelected, isDragged || isHovered || isSelected);
        }
    }

    /**
     * Removes the point selected by a click, as one undoable edit. Called by the editor when the selection is removed (Delete key,
     * menu, button): the point goes instead of the whole element.
     *
     * @return true if a point was removed; false if no point is selected, or if it can't be removed (a line keeps two points: the
     *         line itself is then removed)
     */
    public boolean removeSelectedPoint()
    {
        int index = getSelectedPointIndex();
        EditedPoints edited = getEditedPoints();
        if (index < 0 || edited == null || !edited.isRemovable(index))
        {
            return false;
        }
        removePoint(edited, index);
        return true;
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
     * @return the index of the point selected by a click, -1 if none (or if its element isn't edited here any more)
     */
    private int getSelectedPointIndex()
    {
        EditedPoints edited = getEditedPoints();
        if (edited == null || edited.getElement() != this.selectedPointElement || this.selectedPointIndex < 0
                || this.selectedPointIndex >= edited.getPoints().size()
                || !edited.isHandle(this.selectedPointIndex, edited.getPoints().size()))
        {
            return -1;
        }
        return this.selectedPointIndex;
    }

    private void setSelectedPoint(Object element, int index)
    {
        if (element == this.selectedPointElement && index == this.selectedPointIndex)
        {
            return;
        }
        this.selectedPointElement = element;
        this.selectedPointIndex = index;
        repaint();
    }

    /**
     * @return the points of the element edited here, null if none: a line selected alone with the selection tool or the line tool
     *         (a new line is selected), or a direct link selected alone (with its transition points, as a lasso may select them)
     *         with the selection tool
     */
    private EditedPoints getEditedPoints()
    {
        GraphTool tool = this.graphToolsBar.getSelectedTool();
        boolean isSelectionTool = GraphTool.SELECTION_TOOL.equals(tool);
        if (!isSelectionTool && !DrawLineBehavior.isLineTool(tool))
        {
            return null;
        }
        List<ISelectable> selectedElements = this.editorPart.getSelectionHandler().getSelectedElements();
        if (selectedElements.size() == 1 && selectedElements.get(0) instanceof LineNode)
        {
            LineNode line = (LineNode) selectedElements.get(0);
            return this.editorPart.getGraph().getAllNodes().contains(line) ? new LinePoints(line) : null;
        }
        if (!isSelectionTool)
        {
            return null;
        }
        IEdge edge = null;
        for (ISelectable anElement : selectedElements)
        {
            if (anElement instanceof IEdge && edge == null)
            {
                edge = (IEdge) anElement;
            }
            else if (!(anElement instanceof ITransitionPoint))
            {
                return null;
            }
        }
        if (edge == null || !isDirectEdge(edge) || !this.editorPart.getGraph().getAllEdges().contains(edge))
        {
            return null;
        }
        return new EdgePoints(edge);
    }

    /**
     * @return the handle under the mouse, its points before its "+" handles, the closest one first; null if none
     */
    private Handle findHandle(EditedPoints edited, MouseEvent event)
    {
        if (edited == null)
        {
            return null;
        }
        Point2D mousePoint = this.editorPart.toGraphPoint(event.getPoint());
        double maxDistance = HANDLE_HIT_DISTANCE / this.editorPart.getZoomFactor();
        List<Point2D> points = edited.getPoints();
        Handle found = null;
        double foundDistance = maxDistance;
        for (int i = 0; i < points.size(); i++)
        {
            double distance = points.get(i).distance(mousePoint);
            if (edited.isHandle(i, points.size()) && distance <= foundDistance)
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
     * Removes a point, as one undoable edit
     */
    private void removePoint(EditedPoints edited, int index)
    {
        setSelectedPoint(null, -1);
        List<Point2D> points = edited.getPoints();
        if (!edited.isRemovable(index) || index >= points.size())
        {
            return;
        }
        List<Point2D> newPoints = new ArrayList<Point2D>(points);
        newPoints.remove(index);
        edited.beginChange();
        edited.setPoints(newPoints);
        edited.endChange(points, edited.getPoints());
        setHoveredHandle(null);
        repaint();
    }

    /**
     * @return the points without those at the same place as the previous one, nor those in line with their neighbors; the ends
     *         stay
     */
    private List<Point2D> removeUselessPoints(List<Point2D> points)
    {
        List<Point2D> result = new ArrayList<Point2D>();
        for (int i = 0; i < points.size(); i++)
        {
            Point2D aPoint = points.get(i);
            boolean isEnd = i == 0 || i == points.size() - 1;
            if (isEnd || result.get(result.size() - 1).distance(aPoint) > SAME_PLACE_DISTANCE
                    && points.get(points.size() - 1).distance(aPoint) > SAME_PLACE_DISTANCE)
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
     * The points of the edited element, ends included, as drawn
     */
    private abstract class EditedPoints
    {
        /**
         * @return the line or the link
         */
        abstract Object getElement();

        abstract List<Point2D> getPoints();

        /**
         * @param points new points, ends included
         */
        abstract void setPoints(List<Point2D> points);

        /**
         * @return true if the point has a round handle here
         */
        abstract boolean isHandle(int index, int pointCount);

        /**
         * @return true if the point can be removed
         */
        abstract boolean isRemovable(int index);

        /**
         * Tells the editor what changes during a drag
         */
        abstract void startMoving();

        /**
         * Called before a change
         */
        abstract void beginChange();

        /**
         * Called after a change, to make it undoable if there is one
         */
        abstract void endChange(List<Point2D> before, List<Point2D> after);
    }

    /**
     * All the points of a line are handles; it keeps two of them at least. Its changes are recorded here.
     */
    private class LinePoints extends EditedPoints
    {
        LinePoints(LineNode line)
        {
            this.line = line;
        }

        @Override
        Object getElement()
        {
            return this.line;
        }

        @Override
        List<Point2D> getPoints()
        {
            return this.line.getPointsOnGraph();
        }

        @Override
        void setPoints(List<Point2D> points)
        {
            this.line.setPointsOnGraph(points);
        }

        @Override
        boolean isHandle(int index, int pointCount)
        {
            return true;
        }

        @Override
        boolean isRemovable(int index)
        {
            return getPoints().size() > 2;
        }

        @Override
        void startMoving()
        {
            editorPart.startMoving(Collections.<INode> singletonList(this.line), Collections.<IEdge> emptyList());
        }

        @Override
        void beginChange()
        {
            // The points before are given at the end
        }

        @Override
        void endChange(List<Point2D> before, List<Point2D> after)
        {
            if (before.equals(after))
            {
                return;
            }
            graphFile.setSaveRequired();
            List<UndoRedoCompoundBehavior> undoRedoBehaviors = editorPart.getBehaviorManager()
                    .getBehaviors(UndoRedoCompoundBehavior.class);
            if (undoRedoBehaviors.size() != 1)
            {
                return;
            }
            final LineNode changedLine = this.line;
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

        private final LineNode line;
    }

    /**
     * The points of a direct link: its ends, where it touches its nodes, then its transition points, the only handles here, which
     * can all be removed. Its changes are recorded by UndoRedoOnTransitionPointChangeBehavior, as before.
     */
    private class EdgePoints extends EditedPoints
    {
        EdgePoints(IEdge edge)
        {
            this.edge = edge;
        }

        @Override
        Object getElement()
        {
            return this.edge;
        }

        @Override
        List<Point2D> getPoints()
        {
            List<Point2D> points = new ArrayList<Point2D>();
            Line2D ends = this.edge.getConnectionPoints();
            points.add(ends.getP1());
            for (ITransitionPoint aTransitionPoint : this.edge.getTransitionPoints())
            {
                points.add(aTransitionPoint.toPoint2D());
            }
            points.add(ends.getP2());
            return points;
        }

        @Override
        void setPoints(List<Point2D> points)
        {
            List<ITransitionPoint> transitionPoints = new ArrayList<ITransitionPoint>();
            for (Point2D aPoint : points.subList(1, points.size() - 1))
            {
                transitionPoints.add(EdgeTransitionPoint.fromPoint2D(aPoint));
            }
            this.edge.setTransitionPoints(transitionPoints.toArray(new ITransitionPoint[transitionPoints.size()]));
        }

        @Override
        boolean isHandle(int index, int pointCount)
        {
            return index > 0 && index < pointCount - 1;
        }

        @Override
        boolean isRemovable(int index)
        {
            return isHandle(index, getPoints().size());
        }

        @Override
        void startMoving()
        {
            editorPart.startMoving(Collections.<INode> emptyList(), Collections.singletonList(this.edge));
        }

        @Override
        void beginChange()
        {
            editorPart.getBehaviorManager().fireBeforeChangingTransitionPointsOnEdge(this.edge);
        }

        @Override
        void endChange(List<Point2D> before, List<Point2D> after)
        {
            editorPart.getBehaviorManager().fireAfterChangingTransitionPointsOnEdge(this.edge);
            if (!before.subList(1, before.size() - 1).equals(after.subList(1, after.size() - 1)))
            {
                graphFile.setSaveRequired();
            }
        }

        private final IEdge edge;
    }

    /**
     * A handle of the edited element: a point, or the "+" in the middle of the segment starting at this index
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

    /** The element whose point is being dragged, null between two gestures */
    private EditedPoints dragged;

    /** Its points at the press */
    private List<Point2D> pointsBefore;

    /** Index of the dragged point, in the points once it is added */
    private int draggedIndex;

    /** True if the dragged point is added by the gesture ("+" handle) */
    private boolean isAddingPoint;

    private Handle hoveredHandle;

    private boolean isGestureConsumed;

    private boolean isCursorShown;

    /** The line or link whose point is selected by a click, null if none */
    private Object selectedPointElement;

    private int selectedPointIndex = -1;

    /** Where the dragged point was last put, null if none */
    private Point2D lastDraggedPoint;

    private boolean isListeningToKeys;

    @ResourceBundleBean(key = "point.tooltip")
    private String pointToolTip;

    @ResourceBundleBean(key = "add_point.tooltip")
    private String addPointToolTip;

    /** Distance to a handle, in pixels on screen, from which it is grabbed */
    private static final double HANDLE_HIT_DISTANCE = 9;

    /** Under this length on screen, a segment has no "+" handle: it would touch the handles of its ends */
    private static final double MIN_SEGMENT_LENGTH_FOR_ADDING = 36;

    /** Two points closer than this, on the graph, are at the same place; a point closer to the line of its neighbors is in line */
    private static final double SAME_PLACE_DISTANCE = 0.5;
}
