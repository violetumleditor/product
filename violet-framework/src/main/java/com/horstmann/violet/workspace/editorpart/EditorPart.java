/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.editorpart;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.HierarchyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.beans.PropertyChangeEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import com.horstmann.violet.framework.theme.ITheme;
import com.horstmann.violet.framework.util.ErrorRecovery;
import com.horstmann.violet.framework.util.KeyModifierUtil;
import com.horstmann.violet.framework.util.ScreenDrawing;
import com.horstmann.violet.framework.theme.ThemeManager;
import com.horstmann.violet.product.diagram.abstracts.ChangingElements;
import com.horstmann.violet.product.diagram.abstracts.GeometryCache;
import com.horstmann.violet.product.diagram.abstracts.IColorable;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.ISelectable;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.edge.ITransitionPoint;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.workspace.editorpart.behavior.EditPointsBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.IOwnSelectionBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.IEditorPartBehavior;

/**
 * Graph editor
 */
public class EditorPart extends JPanel implements IEditorPart, ErrorRecovery.Recoverable
{

    /**
     * Default constructor
     * 
     * @param aGraph graph which will be drawn in this editor part
     */
    public EditorPart(IGraph aGraph)
    {
        this.graph = aGraph;
        this.zoom = 1;
        this.grid = new PlainGrid(this);
        this.graph.setGridSticker(grid.getGridSticker());
        MouseAdapter gestures = new MouseAdapter()
        {
            @Override
            public void mousePressed(MouseEvent event)
            {
                isMousePressed = true;
                pressPoint = event.getPoint();
                lastPressedPoint = event.getPoint();
                isGraphChangedAside = false;
                isGraphChangeNotified = false;
                getViewAnimation().stop();
                // The behaviors look in turn for what lies under the press (edge, node, text, handle): they share the geometry
                // of the graph as it is before the press, computed for the hover, until one of them changes something (a
                // repaint or a change told to the behaviors forgets it, see repaint and behaviorManager); each of them used to
                // route every edge again (activity diagram of 40 steps: 13 ms per press on the desktop JVM)
                GeometryCache.Snapshot snapshot = getGeometrySnapshot();
                revision++;
                isDispatchingPress = true;
                GeometryCache.begin(snapshot);
                try
                {
                    behaviorManager.fireOnMousePressed(event);
                }
                finally
                {
                    GeometryCache.end();
                    isDispatchingPress = false;
                    revision++;
                }
            }

            @Override
            public void mouseReleased(MouseEvent event)
            {
                dispatchRelease(event);
            }

            @Override
            public void mouseClicked(MouseEvent event)
            {
                revision++;
                try
                {
                    behaviorManager.fireOnMouseClicked(event);
                }
                finally
                {
                    revision++;
                }
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e)
            {
                behaviorManager.fireOnMouseWheelMoved(e);
                // Ctrl + wheel zooms; otherwise the wheel scrolls the diagram, which a listener here would prevent
                if (!KeyModifierUtil.isCtrl(e))
                {
                    JScrollPane scrollPane = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, EditorPart.this);
                    if (scrollPane != null)
                    {
                        scrollPane.dispatchEvent(SwingUtilities.convertMouseEvent(EditorPart.this, e, scrollPane));
                    }
                }
            }

            @Override
            public void mouseDragged(MouseEvent event)
            {
                lastPressedPoint = event.getPoint();
                // The graph as it is before this step: what a gesture that changes nothing keeps drawn, see startMoving
                revisionBeforeDrag = revision;
                if (!isMoving)
                {
                    rememberElementsBeforeGesture();
                }
                isDispatchingDrag = true;
                try
                {
                    revision++;
                    behaviorManager.fireOnMouseDragged(event);
                    revision++;
                    keepGeometryMeasuredByTheMovingElements();
                }
                finally
                {
                    isDispatchingDrag = false;
                }
                updateDrawingArea();
            }

            @Override
            public void mouseMoved(MouseEvent event)
            {
                if (isMousePressed && !isAnyButtonDown(event) && !event.getPoint().equals(lastPressedPoint))
                {
                    // The release was lost (pressed on the diagram, released where the page or the system never told Java,
                    // or a dialog took it): the gesture is ended as a release here would, else the diagram stays in the
                    // middle of it, drawn from its layers, and looks frozen
                    dispatchRelease(new MouseEvent(EditorPart.this, MouseEvent.MOUSE_RELEASED, event.getWhen(),
                            event.getModifiersEx(), event.getX(), event.getY(), 0, false, MouseEvent.BUTTON1));
                }
                // No behavior changes the graph when the mouse only moves (they look for what lies under it, show a cursor,
                // a halo, a handle): their repaints don't change the drawing of the graph, and they all share the geometry
                // computed for the current state of the graph instead of each computing it again
                overlayRepaintDepth++;
                GeometryCache.begin(getGeometrySnapshot());
                try
                {
                    behaviorManager.fireOnMouseMoved(event);
                }
                finally
                {
                    GeometryCache.end();
                    overlayRepaintDepth--;
                }
                if (boundsBeingDrawn != null)
                {
                    // Once every behavior has read the point of the event, which is relative to the former area
                    updateDrawingArea();
                }
            }
        };
        addMouseListener(gestures);
        addMouseWheelListener(gestures);
        addMouseMotionListener(gestures);
        addComponentListener(new ComponentAdapter() {
        	@Override
        	public void componentResized(ComponentEvent e) {
        		updateDrawingArea();
        	}
		});
        setBounds(0, 0, 0, 0);
        setDoubleBuffered(false);
        // Its only children, those of the in-place text editor (EditTextInPlaceBehavior), are placed on the text it edits; the
        // preferred size of the diagram is set by setDrawingArea, never computed by a layout
        setLayout(null);
        // A diagram not shown (another tab, a closed one) keeps no image: in a web browser, the memory of the page is scarce
        addHierarchyListener(event -> {
            if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !isShowing())
            {
                forgetKeptDrawings();
            }
        });
        ErrorRecovery.register(this);
    }

    /*
     * (non-Javadoc)
     * 
     * @see com.horstmann.violet.framework.display.clipboard.IEditorPart#getGraph()
     */
    public IGraph getGraph()
    {
        return this.graph;
    }

    /*
     * (non-Javadoc)
     * 
     * @see com.horstmann.violet.framework.display.clipboard.IEditorPart#removeSelected()
     */
    public void removeSelected()
    {
        // A point selected on a line or a direct link goes, instead of the whole element
        for (EditPointsBehavior aBehavior : this.behaviorManager.getBehaviors(EditPointsBehavior.class))
        {
            if (aBehavior.removeSelectedPoint())
            {
                return;
            }
        }
        for (IEditorPartBehavior aBehavior : this.behaviorManager.getBehaviors(IEditorPartBehavior.class))
        {
            if (aBehavior instanceof IOwnSelectionBehavior && ((IOwnSelectionBehavior) aBehavior).removeOwnSelection())
            {
                return;
            }
        }
        this.behaviorManager.fireBeforeRemovingSelectedElements();
        try
        {
            List<ISelectable> selectedElements = selectionHandler.getSelectedElements();
            List<IEdge> edges = new ArrayList<IEdge>(selectedElements.stream().filter(e -> IEdge.class.isInstance(e)).map(e -> (IEdge) e).toList());
            List<INode> nodes = selectedElements.stream().filter(e -> INode.class.isInstance(e)).map(e -> (INode) e).toList();
            List<ITransitionPoint> transitionPoints = selectedElements.stream().filter(e -> ITransitionPoint.class.isInstance(e)).map(e -> (ITransitionPoint) e).toList();
            
            // Remove only transition points and bypass concerned edges
            for (ITransitionPoint aTransitionPoint : transitionPoints) {
            	List<IEdge> edgesWithTransitionPointToRemove = new ArrayList<IEdge>(edges.stream().filter(e -> Arrays.asList(e.getTransitionPoints()).contains(aTransitionPoint)).toList());
            	for (IEdge edgeContainingTransitionPointToRemove : edgesWithTransitionPointToRemove) {
            		this.behaviorManager.fireBeforeChangingTransitionPointsOnEdge(edgeContainingTransitionPointToRemove);
            		edgeContainingTransitionPointToRemove.removeTransitionPoint(aTransitionPoint);
            		this.behaviorManager.fireAfterChangingTransitionPointsOnEdge(edgeContainingTransitionPointToRemove);
            		edges.remove(edgeContainingTransitionPointToRemove);
            	}
            }
            
            // Remove other nodes and edges
            graph.removeNode(nodes.stream().toArray(INode[]::new));
            graph.removeEdge(edges.stream().toArray(IEdge[]::new));
        }
        finally
        {
            this.selectionHandler.clearSelection();
            this.behaviorManager.fireAfterRemovingSelectedElements();
        }
    }


    /**
     * Fits the drawing area to the elements, with a margin around them on all sides, and to what is visible, so that nothing moves
     * on screen. While the mouse is pressed, it only grows.
     */
    private void updateDrawingArea()
    {
        updateDrawingArea(false);
    }

    /**
     * @param isVisiblePartFitted true to also move the visible part if it shows more than the elements and the margin around them
     *        ({@link #fitVisiblePart}), unless the mouse is pressed
     */
    private void updateDrawingArea(boolean isVisiblePartFitted)
    {
        GeometryCache.begin(getGeometrySnapshot());
        try
        {
            updateDrawingAreaInPass(isVisiblePartFitted);
        }
        finally
        {
            GeometryCache.end();
        }
    }

    private void updateDrawingAreaInPass(boolean isVisiblePartFitted)
    {
        JViewport viewport = getViewport();
        if (viewport == null || this.isDrawingAreaFrozen)
        {
            return;
        }
        Rectangle visible = viewport.getViewRect();
        if (visible.isEmpty())
        {
            return; // not laid out yet
        }
        visible.translate(this.origin.x, this.origin.y);
        Rectangle area = this.isMousePressed && this.isDrawingAreaInitialized ? getContentAreaWhileDragging() : getContentArea();
        if (!this.isDrawingAreaInitialized)
        {
            this.isDrawingAreaInitialized = true;
            initializeDrawingArea(area, visible.getSize());
            return;
        }
        boolean isGrowingOnly = this.isMousePressed || this.boundsBeingDrawn != null;
        if (isVisiblePartFitted && !isGrowingOnly && !getViewAnimation().isRunning())
        {
            // Not during a drag: the diagram would move under the mouse
            Rectangle fitted = new Rectangle(visible);
            fitVisiblePart(fitted, area);
            if (!fitted.equals(visible))
            {
                moveView(fitted.getLocation());
                return;
            }
        }
        area = addVisiblePart(area, visible);
        if (isGrowingOnly)
        {
            area.add(new Rectangle(this.origin, getSize()));
        }
        setDrawingArea(area, visible.getLocation());
    }

    /**
     * A diagram just opened is shown from its top left corner
     */
    private void initializeDrawingArea(Rectangle contentArea, Dimension visibleSize)
    {
        Rectangle area = addTopLeft(contentArea);
        area.add(new Rectangle(area.getLocation(), visibleSize));
        setDrawingArea(area, area.getLocation());
    }

    /**
     * Moves the visible part so that it shows no more room around the elements than the margin, as far as they fill it: the place of
     * a removed element, or what a zoom out shows beyond the borders. On the left and at the top, it may show up to the coordinate 0:
     * an element moved in the positive coordinates of a diagram shown from there moves nothing else.
     *
     * @param visible the visible part, moved by this method
     */
    private void fitVisiblePart(Rectangle visible, Rectangle contentArea)
    {
        if (this.centeredPart != null)
        {
            fitVisiblePartAroundTheCenter(visible, contentArea);
            return;
        }
        Rectangle area = addTopLeft(contentArea);
        visible.x = Math.max(area.x, Math.min(visible.x, area.x + area.width - visible.width));
        visible.y = Math.max(area.y, Math.min(visible.y, area.y + area.height - visible.height));
    }

    /**
     * The same for a drawing shown in the middle of the view: the room around it then stays, and it is still in the middle once the
     * zoom makes it smaller than the view
     */
    private void fitVisiblePartAroundTheCenter(Rectangle visible, Rectangle contentArea)
    {
        Rectangle centered = toZoomedBounds(this.centeredPart);
        Rectangle area = contentArea.union(centered);
        visible.x = visible.width > area.width ? (int) Math.round(centered.getCenterX() - visible.width / 2.0)
                : Math.max(area.x, Math.min(visible.x, area.x + area.width - visible.width));
        visible.y = visible.height > area.height ? (int) Math.round(centered.getCenterY() - visible.height / 2.0)
                : Math.max(area.y, Math.min(visible.y, area.y + area.height - visible.height));
    }

    /**
     * @return this area, extended to the coordinate 0 with its margin
     */
    private Rectangle addTopLeft(Rectangle contentArea)
    {
        Rectangle area = new Rectangle(contentArea);
        area.add(new Point(-DRAWING_AREA_MARGIN, -this.graph.getTopMargin()));
        return area;
    }

    /**
     * @return the elements with the margin around them, in pixels (zoomed graph coordinates)
     */
    private Rectangle getContentArea()
    {
        Rectangle area = addMargins(getElementsArea());
        return this.boundsBeingDrawn == null ? area : area.union(addMargins(toZoomedBounds(this.boundsBeingDrawn)));
    }

    /**
     * @param area in pixels (zoomed graph coordinates)
     * @return this area with the margin around it
     */
    private Rectangle addMargins(Rectangle area)
    {
        int left = area.x - DRAWING_AREA_MARGIN;
        int top = area.y - this.graph.getTopMargin();
        int right = area.x + area.width + DRAWING_AREA_MARGIN;
        int bottom = area.y + area.height + DRAWING_AREA_MARGIN;
        return new Rectangle(left, top, right - left, bottom - top);
    }

    private Rectangle toZoomedBounds(Rectangle2D boundsOnGraph)
    {
        return new Rectangle2D.Double(boundsOnGraph.getX() * this.zoom, boundsOnGraph.getY() * this.zoom,
                boundsOnGraph.getWidth() * this.zoom, boundsOnGraph.getHeight() * this.zoom).getBounds();
    }

    /**
     * While the mouse is pressed the drawing area only grows (it already holds what was there at the press): when nodes are
     * dragged in a diagram drawn in layers, only the moving elements may make it grow, and they alone are measured at each step
     * instead of the whole diagram
     *
     * @return the moving elements with the margin around them, or all of them as {@link #getContentArea()}, in pixels (zoomed
     *         graph coordinates)
     */
    private Rectangle getContentAreaWhileDragging()
    {
        Predicate<Object> isMoving = getMovingElementsFilter();
        if (isMoving == null)
        {
            return getContentArea();
        }
        Rectangle2D bounds = null;
        GeometryCache.begin(getGeometrySnapshot()); // shared with the paint of this step: the same state of the graph
        try
        {
            for (INode aNode : this.graph.getAllNodes())
            {
                if (aNode.getParent() == null && isMoving.test(aNode))
                {
                    bounds = add(bounds, aNode.getBounds());
                    bounds = add(bounds, aNode.getOutsideLabelBounds());
                }
            }
            for (IEdge anEdge : this.graph.getAllEdges())
            {
                if (isMoving.test(anEdge))
                {
                    bounds = add(bounds, anEdge.getBounds());
                }
            }
        }
        finally
        {
            GeometryCache.end();
        }
        bounds = add(bounds, this.boundsBeingDrawn);
        if (bounds == null)
        {
            // Nothing moves (a link or a lasso followed by the mouse): the area stays as it is
            return new Rectangle(this.origin.x, this.origin.y, getWidth(), getHeight());
        }
        return addMargins(toZoomedBounds(bounds));
    }

    private static Rectangle2D add(Rectangle2D bounds, Rectangle2D other)
    {
        if (other == null)
        {
            return bounds;
        }
        if (bounds == null)
        {
            return new Rectangle2D.Double(other.getX(), other.getY(), other.getWidth(), other.getHeight());
        }
        bounds.add(other);
        return bounds;
    }

    /**
     * @return the elements, in pixels (zoomed graph coordinates)
     */
    private Rectangle getElementsArea()
    {
        if (this.graph.getAllNodes().isEmpty())
        {
            return new Rectangle();
        }
        return toZoomedBounds(this.graph.getClipBounds());
    }

    /**
     * @param area in pixels (zoomed graph coordinates)
     * @param viewLocation the top left corner of the visible part, in the same coordinates
     */
    private void setDrawingArea(Rectangle area, Point viewLocation)
    {
        JViewport viewport = getViewport();
        Point viewPosition = new Point(viewLocation.x - area.x, viewLocation.y - area.y);
        boolean isOriginChanged = !area.getLocation().equals(this.origin);
        if (!isOriginChanged && area.getSize().equals(getSize()) && area.getSize().equals(getPreferredSize())
                && viewPosition.equals(viewport.getViewPosition()))
        {
            return;
        }
        // All at once, so that a point of the screen stays on the same point of the graph for the next mouse event
        this.origin = area.getLocation();
        setPreferredSize(area.getSize());
        viewport.setViewSize(area.getSize());
        viewport.setViewPosition(viewPosition);
        repaintView();
        if (isOriginChanged)
        {
            firePropertyChange(DRAWING_AREA_PROPERTY, null, getDrawingArea());
        }
    }

    /**
     * @return both areas, with the room of each scroll bar no longer needed: the diagram would move on screen when the bar
     *         disappears, if nothing lay under it
     */
    private Rectangle addVisiblePart(Rectangle contentArea, Rectangle visible)
    {
        Rectangle area = contentArea.union(visible);
        JScrollPane scrollPane = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, this);
        if (scrollPane == null)
        {
            return area;
        }
        Insets insets = scrollPane.getInsets();
        Rectangle visibleWithoutBars = new Rectangle(visible);
        if (area.height <= visible.height)
        {
            visibleWithoutBars.width = scrollPane.getWidth() - insets.left - insets.right;
        }
        if (area.width <= visible.width)
        {
            visibleWithoutBars.height = scrollPane.getHeight() - insets.top - insets.bottom;
        }
        return area.union(visibleWithoutBars);
    }

    private JViewport getViewport()
    {
        return getParent() instanceof JViewport ? (JViewport) getParent() : null;
    }

    /**
     * @return the timer which fits the drawing area once the diagram stays still: whatever changes an element (undo, paste,
     *         keyboard...) paints the diagram, and so does a scroll
     */
    private Timer getDrawingAreaTimer()
    {
        if (this.drawingAreaTimer == null)
        {
            this.drawingAreaTimer = new Timer(DRAWING_AREA_DELAY, e -> {
                if (isScrollBarHeld())
                {
                    getDrawingAreaTimer().restart(); // its thumb would jump
                    return;
                }
                updateDrawingArea(true);
            });
            this.drawingAreaTimer.setRepeats(false);
        }
        return this.drawingAreaTimer;
    }

    /**
     * @return true if a mouse or key event waits in the queue
     */
    private static boolean isInputWaiting()
    {
        java.awt.EventQueue queue = java.awt.Toolkit.getDefaultToolkit().getSystemEventQueue();
        return queue.peekEvent(MouseEvent.MOUSE_DRAGGED) != null || queue.peekEvent(MouseEvent.MOUSE_RELEASED) != null
                || queue.peekEvent(MouseEvent.MOUSE_PRESSED) != null || queue.peekEvent(java.awt.event.MouseEvent.MOUSE_WHEEL) != null
                || queue.peekEvent(java.awt.event.KeyEvent.KEY_PRESSED) != null;
    }

    private boolean isScrollBarHeld()
    {
        JScrollPane scrollPane = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, this);
        return scrollPane != null && (scrollPane.getHorizontalScrollBar().getValueIsAdjusting()
                || scrollPane.getVerticalScrollBar().getValueIsAdjusting());
    }

    @Override
    public Point2D toGraphPoint(Point2D point)
    {
        return new Point2D.Double((point.getX() + this.origin.x) / this.zoom, (point.getY() + this.origin.y) / this.zoom);
    }

    @Override
    public Point2D toComponentPoint(Point2D point)
    {
        return new Point2D.Double(point.getX() * this.zoom - this.origin.x, point.getY() * this.zoom - this.origin.y);
    }

    @Override
    public Rectangle2D getDrawingArea()
    {
        return new Rectangle2D.Double(this.origin.x / this.zoom, this.origin.y / this.zoom, getWidth() / this.zoom,
                getHeight() / this.zoom);
    }

    @Override
    public void setDrawingAreaFrozen(boolean isFrozen)
    {
        this.isDrawingAreaFrozen = isFrozen;
        getViewAnimation().stop();
        updateDrawingArea();
    }

    @Override
    public boolean isDrawingAreaFrozen()
    {
        return this.isDrawingAreaFrozen;
    }

    @Override
    public void setBoundsBeingDrawn(Rectangle2D boundsOnGraph)
    {
        // The area itself follows at the end of the mouse event, or after the next paint
        this.boundsBeingDrawn = boundsOnGraph;
    }

    @Override
    public Rectangle2D getBoundsBeingDrawn()
    {
        return this.boundsBeingDrawn;
    }

    @Override
    public void ensureVisible(Rectangle2D boundsOnGraph)
    {
        JViewport viewport = getViewport();
        if (viewport == null)
        {
            return;
        }
        updateDrawingArea();
        Rectangle visible = viewport.getViewRect();
        visible.translate(this.origin.x, this.origin.y);
        if (getViewAnimation().isRunning())
        {
            visible.setLocation(this.animationEnd);
        }
        Rectangle bounds = new Rectangle2D.Double(boundsOnGraph.getX() * this.zoom, boundsOnGraph.getY() * this.zoom,
                boundsOnGraph.getWidth() * this.zoom, boundsOnGraph.getHeight() * this.zoom).getBounds();
        bounds.grow(DRAWING_AREA_MARGIN, DRAWING_AREA_MARGIN);
        bounds = addNearBorders(bounds).intersection(getContentArea().union(visible));
        moveView(new Point(getScrolledPosition(visible.x, visible.width, bounds.x, bounds.width),
                getScrolledPosition(visible.y, visible.height, bounds.y, bounds.height)));
    }

    @Override
    public void showCentered(Rectangle2D boundsOnGraph)
    {
        JViewport viewport = getViewport();
        if (viewport == null || viewport.getExtentSize().width <= 0 || viewport.getExtentSize().height <= 0)
        {
            return;
        }
        getViewAnimation().stop();
        Dimension size = viewport.getExtentSize();
        Point location = new Point((int) Math.round(boundsOnGraph.getCenterX() * this.zoom - size.width / 2.0),
                (int) Math.round(boundsOnGraph.getCenterY() * this.zoom - size.height / 2.0));
        this.centeredPart = new Rectangle2D.Double(location.x / this.zoom, location.y / this.zoom, size.width / this.zoom,
                size.height / this.zoom);
        this.isDrawingAreaInitialized = true;
        showViewAt(location);
    }

    /**
     * @return the position of the visible part, on one axis, moved just enough to show something; not moved if this is larger
     */
    private int getScrolledPosition(int visiblePosition, int visibleSize, int position, int size)
    {
        if (size > visibleSize)
        {
            return visiblePosition;
        }
        return Math.max(position + size - visibleSize, Math.min(visiblePosition, position));
    }

    /**
     * Moves the visible part, with a short animation so that the eye follows the elements. Whatever else moves it meanwhile, or a
     * press, stops the animation.
     *
     * @param location its new top left corner, in pixels (zoomed graph coordinates)
     */
    private void moveView(Point location)
    {
        getViewAnimation().stop();
        Point current = getViewLocation();
        if (!isShowing() || location.equals(current))
        {
            showViewAt(location);
            return;
        }
        this.animationStart = current;
        this.animationEnd = location;
        this.animationLocation = current;
        this.animationStartTime = System.nanoTime();
        getViewAnimation().start();
    }

    private void onViewAnimationTick()
    {
        if (getViewport() == null || !getViewLocation().equals(this.animationLocation))
        {
            getViewAnimation().stop();
            return;
        }
        double progress = Math.min(1, (System.nanoTime() - this.animationStartTime) / (ANIMATION_DURATION * 1e6));
        double eased = 1 - Math.pow(1 - progress, 3);
        if (progress == 1)
        {
            getViewAnimation().stop();
        }
        showViewAt(new Point((int) Math.round(this.animationStart.x + (this.animationEnd.x - this.animationStart.x) * eased),
                (int) Math.round(this.animationStart.y + (this.animationEnd.y - this.animationStart.y) * eased)));
        this.animationLocation = getViewLocation();
    }

    private void showViewAt(Point location)
    {
        Rectangle visible = new Rectangle(location, getViewport().getExtentSize());
        setDrawingArea(addVisiblePart(getContentArea(), visible), location);
    }

    /**
     * @return the top left corner of the visible part, in pixels (zoomed graph coordinates)
     */
    private Point getViewLocation()
    {
        Point location = getViewport().getViewPosition();
        location.translate(this.origin.x, this.origin.y);
        return location;
    }

    private Timer getViewAnimation()
    {
        if (this.viewAnimation == null)
        {
            this.viewAnimation = new Timer(ANIMATION_TICK, e -> onViewAnimationTick());
            this.viewAnimation.setInitialDelay(0);
        }
        return this.viewAnimation;
    }

    /**
     * Scrolls up to the border of the drawing area rather than leaving a narrow strip of it hidden (what an edge or a text takes
     * around the element): the next scroll would move the whole diagram by these few pixels.
     *
     * @param bounds in pixels (zoomed graph coordinates)
     */
    private Rectangle addNearBorders(Rectangle bounds)
    {
        Rectangle content = getContentArea();
        int left = getNearBorder(bounds.x, content.x, -1);
        int top = getNearBorder(bounds.y, content.y, -1);
        int right = getNearBorder(bounds.x + bounds.width, content.x + content.width, 1);
        int bottom = getNearBorder(bounds.y + bounds.height, content.y + content.height, 1);
        return new Rectangle(left, top, right - left, bottom - top);
    }

    private int getNearBorder(int position, int border, int direction)
    {
        int distance = (border - position) * direction;
        return distance > 0 && distance <= DRAWING_AREA_MARGIN ? border : position;
    }


    /*
     * (non-Javadoc)
     * 
     * @see com.horstmann.violet.framework.display.clipboard.IEditorPart#changeZoom(int)
     */
    public void changeZoom(int steps)
    {
        Rectangle visible = getViewport() == null ? new Rectangle() : getViewport().getViewRect();
        changeZoom(steps, new Point2D.Double(visible.getCenterX(), visible.getCenterY()));
    }

    @Override
    public void changeZoom(int steps, Point2D center)
    {
        double ratio = Math.pow(ZOOM_STEP, Math.abs(steps));
        // The center of the zoom stays at the same place in the view
        setZoomFactor(steps < 0 ? this.zoom / ratio : this.zoom * ratio, toGraphPoint(center), center);
    }

    /** Twice as large every four steps */
    private static final double ZOOM_STEP = Math.sqrt(Math.sqrt(2));

    @Override
    public void resetZoom()
    {
        if (this.zoom == 1)
        {
            return;
        }
        Rectangle visible = getViewport() == null ? new Rectangle() : getViewport().getViewRect();
        Point2D center = new Point2D.Double(visible.getCenterX(), visible.getCenterY());
        setZoomFactor(1, toGraphPoint(center), center);
    }

    /**
     * Sets the zoom and moves the view, so that a given point of the graph is shown at a given place. The Swing component then
     * fires a {@link #ZOOM_PROPERTY} property change.
     *
     * @param newZoom the new zoom factor
     * @param pointOnGraph the point of the graph to show at this place
     * @param target this place, on the Swing component as it is before the change
     */
    public void setZoomFactor(double newZoom, Point2D pointOnGraph, Point2D target)
    {
        double oldZoom = zoom;
        JViewport viewport = getViewport();
        getViewAnimation().stop();
        zoom = newZoom;
        if (viewport != null)
        {
            Point viewPosition = viewport.getViewPosition();
            double xInView = target.getX() - viewPosition.x;
            double yInView = target.getY() - viewPosition.y;
            Point newViewLocation = new Point((int) Math.round(pointOnGraph.getX() * zoom - xInView),
                    (int) Math.round(pointOnGraph.getY() * zoom - yInView));
            Rectangle area = new Rectangle(newViewLocation, viewport.getExtentSize());
            Rectangle contentArea = getContentArea();
            fitVisiblePart(area, contentArea);
            setDrawingArea(addVisiblePart(contentArea, area), area.getLocation());
        }
        invalidate();
        repaint();
        firePropertyChange(ZOOM_PROPERTY, oldZoom, zoom);
    }

    @Override
    public double getZoomFactor()
    {
        return this.zoom;
    }

    /*
     * (non-Javadoc)
     * 
     * @see com.horstmann.violet.product.workspace.editorpart.IEditorPart#getGrid()
     */
    public IGrid getGrid()
    {
        return this.grid;
    }

    public JComponent getSwingComponent()
    {
        return this;
    }
    
    
    @Override
    public void paintImmediately(int x, int y, int w, int h)
    {
        getSwingComponent().invalidate();
        super.paintImmediately(x, y, w, h);
    }
    
    
   
    @Override
    public boolean isOptimizedDrawingEnabled()
    {
        return getComponentCount() < 2; // the toolbar of the in-place text editor may lie on its text
    }

    /**
     * Repaints after a move of the visible part or a change of the drawing area, which change nothing in the graph: its drawing
     * is kept (see {@link #repaint(long, int, int, int, int)}), only what comes into view is drawn
     */
    public void repaintView()
    {
        invalidate();
        this.overlayRepaintDepth++;
        try
        {
            repaint();
        }
        finally
        {
            this.overlayRepaintDepth--;
        }
    }

    @Override
    protected void paintComponent(Graphics g)
    {
        boolean valid = getSwingComponent().isValid();
        // With the in-place text editor on it, a repaint may come from this transparent child (each blink of its caret): the
        // diagram under it must then be painted again, else the former image stays and both mix
        if (valid && getComponentCount() == 0)
        {
            return;
        }
        getSwingComponent().revalidate(); // to inform parent scrollpane container
        ITheme theme = ThemeManager.getInstance().getTheme();
        // A copy: the children are painted with the same graphics, the zoom must not be left on it
        Graphics2D g2 = (Graphics2D) g.create();
        try
        {
            paintDiagram(g2, theme);
        }
        catch (RuntimeException e)
        {
            paintFailed(e);
        }
        finally
        {
            g2.dispose();
        }
        getDrawingAreaTimer().restart();
    }

    /**
     * Paints the diagram, then what the behaviors paint upon it
     *
     * @param g2 a copy of the graphics of this component
     */
    private void paintDiagram(Graphics2D g2, ITheme theme)
    {
        {
            Predicate<Object> isMoving = getMovingElementsFilter();
            Graphics2D diagramGraphics;
            // The behaviors paint their handles, halos and buttons with the geometry the graph was drawn with (same state of
            // the graph): the handles of selected edges routed again at each paint were a fifth of a drag step (user's report,
            // 2026-12-04: a lassoed selection in a BPMN pool dragged slowly)
            GeometryCache.begin(getGeometrySnapshot());
            try
            {
                if (isMoving != null && isMoving != NOTHING_CHANGES)
                {
                    // During a drag: what doesn't move comes from an image drawn once, only the moving elements are drawn again,
                    // with the geometry the drawing area has just measured after this step (same state of the graph)
                    paintStaticLayer(g2, theme, isMoving);
                    diagramGraphics = getDiagramGraphics(g2, theme, false);
                    this.graph.draw(diagramGraphics, isMoving);
                }
                else
                {
                    // A gesture that changes nothing (drag of the view, lasso, link followed by the mouse) shows the graph as it
                    // was at its start
                    long drawnRevision = getDrawnRevision();
                    if (paintCachedDiagram(g2, theme, drawnRevision))
                    {
                        diagramGraphics = getDiagramGraphics(g2, theme, false);
                    }
                    else
                    {
                        diagramGraphics = getDiagramGraphics(g2, theme, true);
                        this.graph.draw(diagramGraphics);
                    }
                }
                for (IEditorPartBehavior behavior : this.behaviorManager.getBehaviors())
                {
                    behavior.onPaint(diagramGraphics);
                }
            }
            finally
            {
                GeometryCache.end();
            }
        }
    }

    /**
     * A paint failed (a bug in the drawing of an element): what is kept between paints may be half drawn, so it is forgotten, and
     * the editor recovers. The next paint is asked once only, a little later, so that a paint failing each time can't loop.
     */
    private void paintFailed(RuntimeException e)
    {
        this.tiles.clear();
        this.geometrySnapshot = null;
        ErrorRecovery.handle("EditorPart.paintComponent", e);
        long now = System.currentTimeMillis();
        if (now - this.lastPaintFailure > PAINT_RETRY_DELAY)
        {
            Timer retry = new Timer(PAINT_RETRY_DELAY, event -> {
                invalidate();
                repaint();
            });
            retry.setRepeats(false);
            retry.start();
        }
        this.lastPaintFailure = now;
    }

    /**
     * Dispatches a release to the behaviors, then ends the gesture whatever they do: a behavior failing on it used to leave the
     * mouse believed pressed and the drawing in layers, so that nothing changed on screen any more (the diagram looked frozen)
     */
    private void dispatchRelease(MouseEvent event)
    {
        this.revision++;
        this.isDispatchingRelease = true;
        try
        {
            this.behaviorManager.fireOnMouseReleased(event);
        }
        finally
        {
            this.isDispatchingRelease = false;
            this.revision++;
            this.isMousePressed = false;
            try
            {
                stopMoving();
                updateDrawingArea(true);
            }
            catch (RuntimeException e)
            {
                ErrorRecovery.handle("EditorPart.mouseReleased", e);
            }
            if (this.isRecoveryPending)
            {
                recover();
            }
        }
    }

    private static boolean isAnyButtonDown(MouseEvent event)
    {
        int buttons = MouseEvent.BUTTON1_DOWN_MASK | MouseEvent.BUTTON2_DOWN_MASK | MouseEvent.BUTTON3_DOWN_MASK;
        return (event.getModifiersEx() & buttons) != 0;
    }

    /**
     * After an unexpected exception (see {@link ErrorRecovery}): puts the transient states of a gesture back to rest, now or, if
     * the mouse is still pressed, at its release
     */
    @Override
    public void recoverAfterError()
    {
        if (this.isMousePressed)
        {
            this.isRecoveryPending = true;
            return;
        }
        recover();
    }

    private void recover()
    {
        this.isRecoveryPending = false;
        try
        {
            stopMoving();
        }
        catch (RuntimeException e)
        {
            ErrorRecovery.report("EditorPart.recover", e);
            this.isMoving = false;
            this.movingNodes = Collections.emptyList();
            this.movingEdges = Collections.emptyList();
            this.changingElements = null;
        }
        this.isRevisionFrozen = false;
        this.staticLayerRenewal = null;
        this.elementsBeforeGesture = null;
        forgetKeptDrawings();
        for (IEditorPartBehavior behavior : this.behaviorManager.getBehaviors())
        {
            if (behavior instanceof ErrorRecovery.Recoverable)
            {
                try
                {
                    ((ErrorRecovery.Recoverable) behavior).recoverAfterError();
                }
                catch (RuntimeException e)
                {
                    ErrorRecovery.report("recovery of " + behavior.getClass().getSimpleName(), e);
                }
            }
        }
        invalidate();
        repaint();
    }

    /**
     * Forgets what is kept between paints (tiles of the diagram, images of the characters, geometry): drawn again when needed
     */
    private void forgetKeptDrawings()
    {
        this.tiles.clear();
        this.textSprites.clear();
        this.geometrySnapshot = null;
        this.revision++;
    }

    /**
     * A move or a resize of this component (the viewport moving its view: scroll bars, wheel, inertia; a change of the drawing
     * area) changes nothing in the graph: the repaint Swing asks then (Component.reshape repaints a moved lightweight component)
     * keeps its drawing, like {@link #repaintView()}. Else each step of a drag of a scroll bar's thumb drew the whole view again,
     * when the same move made with the navigation tool only drew what came into view (user's report, 2026-12-08).
     */
    @Override
    public void setBounds(int x, int y, int width, int height)
    {
        this.overlayRepaintDepth++;
        try
        {
            super.setBounds(x, y, width, height);
        }
        finally
        {
            this.overlayRepaintDepth--;
        }
    }

    /**
     * Counts the repaints that may come from a change of the graph (every repaint, except those asked while the mouse only
     * moves): the drawing and the geometry of the graph are kept as long as it stays the same
     */
    @Override
    public void repaint(long tm, int x, int y, int width, int height)
    {
        if (this.overlayRepaintDepth == 0)
        {
            forgetGeometryOfPress();
            this.revision++;
            if (!this.isDispatchingDrag)
            {
                // Changed from elsewhere (keyboard, timer) during a gesture that changes nothing: shown as it is now
                this.isRevisionFrozen = false;
                // A change beyond what the gesture told, see stopMoving (the behaviors repaint at the release to show their
                // handles again)
                this.isGraphChangedAside |= this.isMoving && !this.isDispatchingRelease;
            }
        }
        super.repaint(tm, x, y, width, height);
    }

    /**
     * @return the state of the graph to draw: the current one, or the one at the start of the current gesture if it changes nothing
     *         in the graph (see {@link #startMoving(Collection, Collection)}), whatever the repaints asked meanwhile
     */
    private long getDrawnRevision()
    {
        return this.isRevisionFrozen ? this.frozenRevision : this.revision;
    }

    /**
     * @return the geometry computed since the last possible change of the graph (see {@link #repaint(long, int, int, int, int)}),
     *         shared by the paints, the lookups under a moving mouse and the measures of the drawing area
     */
    private GeometryCache.Snapshot getGeometrySnapshot()
    {
        long drawnRevision = getDrawnRevision();
        if (this.geometrySnapshot == null || this.geometrySnapshotRevision != drawnRevision)
        {
            this.geometrySnapshot = GeometryCache.newSnapshot();
            this.geometrySnapshotRevision = drawnRevision;
        }
        return this.geometrySnapshot;
    }

    /**
     * Paints the background, the grid and the graph from tiles kept while the graph stays the same (and the zoom, the theme):
     * a halo or a handle following the mouse is painted upon them, and a move of the view only draws what comes into view
     *
     * @param g2 the graphics of this component, left unchanged
     * @param drawnRevision the state of the graph shown
     * @return false if nothing was painted: the graph is then drawn directly (an in-place text box on it, or the optimizations
     *         turned off)
     */
    private boolean paintCachedDiagram(Graphics2D g2, ITheme theme, long drawnRevision)
    {
        JViewport viewport = getViewport();
        if (viewport == null || !GeometryCache.isEnabled() || getComponentCount() > 0)
        {
            this.tiles.clear();
            return false;
        }
        List<Object> key = getDiagramKey(theme, drawnRevision);
        // While the thumb of a scroll bar is dragged, the view follows it at once: what comes into view is drawn a moment later,
        // the background and the grid standing for it meanwhile (see DiagramTiles.paint)
        // Only the background, filled at once: the background and the grid painted through the diagram's graphics for each
        // missing tile cost a third of a paint in the web version
        DiagramTiles.Painter placeholder = isScrollBarHeld() ? placeholderGraphics -> {
            placeholderGraphics.setColor(theme.getDiagramBackgroundColor());
            placeholderGraphics.fill(placeholderGraphics.getClipBounds());
        } : null;
        boolean isPainted = this.tiles.paint(g2, viewport.getViewRect(), new Rectangle(0, 0, getWidth(), getHeight()), this.origin,
                key, imageGraphics -> this.graph.draw(getDiagramGraphics(imageGraphics, theme, true)), placeholder);
        if (isPainted && !getDrawAheadTimer().isRunning())
        {
            // Also while the view keeps moving: the steps come between the events
            getDrawAheadTimer().start();
        }
        return isPainted;
    }

    /**
     * @return the timer which draws, while nothing else happens, the tiles just outside the view (see
     *         {@link DiagramTiles#drawAhead}): a few ms at a time, the events coming in between; it stops once they are drawn, and
     *         starts again at the next paint of the diagram from its tiles
     */
    private Timer getDrawAheadTimer()
    {
        if (this.drawAheadTimer == null)
        {
            this.drawAheadTimer = new Timer(DRAW_AHEAD_DELAY, event -> {
                if (!drawAhead())
                {
                    this.drawAheadTimer.stop();
                }
            });
            this.drawAheadTimer.setInitialDelay(DRAW_AHEAD_DELAY);
            this.drawAheadTimer.setDelay(DRAW_AHEAD_PAUSE);
        }
        return this.drawAheadTimer;
    }

    /**
     * Draws a few tiles ahead of the view, with the content shown now, unless the diagram is changing under the mouse (drawn in
     * layers) or hidden
     *
     * @return true while tiles remain to be drawn ahead
     */
    private boolean drawAhead()
    {
        if (!isShowing() || !GeometryCache.isEnabled() || getComponentCount() > 0
                || (this.isMoving && this.changingElements != NOTHING_CHANGES))
        {
            return false;
        }
        if (isInputWaiting())
        {
            // The user's events first: the view follows them, the tiles are drawn at the next pause
            return true;
        }
        ITheme theme = ThemeManager.getInstance().getTheme();
        List<Object> key = getDiagramKey(theme, getDrawnRevision());
        GeometryCache.begin(getGeometrySnapshot());
        try
        {
            boolean isMore = this.tiles.drawAhead(key, imageGraphics -> this.graph.draw(getDiagramGraphics(imageGraphics, theme, true)),
                    DRAW_AHEAD_STEP_NANOS);
            java.awt.geom.Rectangle2D drawnInView = this.tiles.takeViewDrawnAheadOnEditor(this.origin);
            if (drawnInView != null)
            {
                // Tiles of the view left out while the thumb of a scroll bar was dragged: shown now, only where they are (the
                // whole view copied again for each tile drawn ahead doubled the work in the web version)
                Rectangle place = drawnInView.getBounds();
                invalidate();
                this.overlayRepaintDepth++;
                try
                {
                    repaint(place.x, place.y, place.width, place.height);
                }
                finally
                {
                    this.overlayRepaintDepth--;
                }
            }
            return isMore;
        }
        catch (RuntimeException e)
        {
            // Never a loop of failures: the tiles are drawn at the next paint instead
            ErrorRecovery.report("EditorPart.drawAhead", e);
            return false;
        }
        finally
        {
            GeometryCache.end();
        }
    }

    /**
     * Prepares the graphics to draw the graph: background and grid (if asked), origin of the drawing area, zoom, theme
     *
     * @param g2 the graphics of this component, changed by this method
     * @return the graphics to draw the graph with
     */
    private Graphics2D getDiagramGraphics(Graphics2D g2, ITheme theme, boolean isBackgroundPainted)
    {
        if (isBackgroundPainted)
        {
            g2.setColor(theme.getDiagramBackgroundColor());
            g2.fillRect(0, 0, getWidth(), getHeight());
        }
        g2.translate(-this.origin.x, -this.origin.y);
        g2.scale(this.zoom, this.zoom);
        if (isBackgroundPainted)
        {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
            this.grid.paint(g2);
        }
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // So that the elements know they are drawn on the screen, not printed nor exported
        ScreenDrawing.mark(g2);
        // The texts come from images of their characters, under the theme so that they have the colors shown (the same pixels
        // as a direct filling, see TextSprites)
        Graphics2D screenGraphics = GeometryCache.isEnabled() ? new TextSpriteGraphics2D(g2, this.textSprites) : g2;
        Graphics2D diagramGraphics = theme.getDiagramGraphics(screenGraphics);
        diagramGraphics.setColor(Color.BLACK);
        return diagramGraphics;
    }

    /**
     * Repaints, after a step of a drag, only where the moving elements were drawn at the former step and are now, with the given
     * places, when the graph told what may change within a reach ({@link ChangingElements}); else, at the first step, or when what
     * may change has just been asked again, the whole view (user's report, 2026-12-04: a drag in a BPMN diagram painted the whole
     * view at each step)
     *
     * @param otherPlaces what the behavior paints over the graph, at the former step and now, on the graph (null ones ignored)
     */
    public void repaintMovingElements(Rectangle2D... otherPlaces)
    {
        invalidate();
        // The graph changed in this step (the behavior calls this once it has moved what it moves): a new state, whose geometry
        // is measured here then kept for the drawing area and the paint of this step (see keepGeometryMeasuredByTheMovingElements)
        this.revision++;
        this.overlayRepaintDepth++;
        try
        {
            repaintMovingElementsInState(otherPlaces);
        }
        finally
        {
            this.overlayRepaintDepth--;
        }
        this.revisionMeasuredByTheMovingElements = this.revision;
    }

    /**
     * The end of a drag step counts as a possible change of the graph, as a behavior may change it without telling: if the last
     * thing the step did was {@link #repaintMovingElements(Rectangle2D...)}, nothing changed since it measured the graph, and
     * its geometry serves the drawing area and the paint of the step instead of being computed again (the routes of the edges)
     */
    private void keepGeometryMeasuredByTheMovingElements()
    {
        if (!this.isRevisionFrozen && this.revisionMeasuredByTheMovingElements == this.revision - 1
                && this.geometrySnapshotRevision == this.revision - 1)
        {
            this.geometrySnapshotRevision = this.revision;
        }
        else if (!this.isRevisionFrozen && this.revisionOfUnchangedStep == this.revision - 1
                && this.geometrySnapshotRevision >= this.revisionBeforeDrag)
        {
            // Nothing changed in this step: the geometry measured before it, or during it, is still that of the graph
            this.geometrySnapshotRevision = this.revision;
        }
        this.revisionMeasuredByTheMovingElements = -1;
        this.revisionOfUnchangedStep = -1;
    }

    /**
     * Tells that the drag step being dispatched changed nothing in the graph (a dragged node staying on the same grid point), so
     * that the geometry measured before it serves its paint (see {@link #keepGeometryMeasuredByTheMovingElements()}); only valid
     * when called last in the step, after its repaints
     */
    public void markDragStepUnchanged()
    {
        if (this.isDispatchingDrag)
        {
            this.revisionOfUnchangedStep = this.revision;
        }
    }

    private void repaintMovingElementsInState(Rectangle2D... otherPlaces)
    {
        Predicate<Object> changing = getMovingElementsFilter();
        List<Rectangle2D> region = changing instanceof ChangingElements ? getDrawnRegion(changing) : null;
        Rectangle2D area = null;
        if (region != null)
        {
            for (Rectangle2D aPlace : region)
            {
                area = area == null ? aPlace : area.createUnion(aPlace);
            }
        }
        Rectangle2D former = changing == this.formerMovingChanging ? this.formerMovingArea : null;
        this.formerMovingChanging = changing;
        this.formerMovingArea = area;
        if (area == null || former == null)
        {
            repaint();
            return;
        }
        area = area.createUnion(former);
        for (Rectangle2D aPlace : otherPlaces)
        {
            if (aPlace != null)
            {
                area = area.createUnion(new Rectangle2D.Double(aPlace.getX() * this.zoom, aPlace.getY() * this.zoom,
                        aPlace.getWidth() * this.zoom, aPlace.getHeight() * this.zoom));
            }
        }
        // Handles and buttons keep their size on the screen, whatever the zoom
        int margin = SCREEN_MARGIN_OF_MOVING_ELEMENTS;
        int x = (int) Math.floor(area.getX()) - this.origin.x - margin;
        int y = (int) Math.floor(area.getY()) - this.origin.y - margin;
        repaint(x, y, (int) Math.ceil(area.getWidth()) + 2 * margin + 1, (int) Math.ceil(area.getHeight()) + 2 * margin + 1);
    }

    /**
     * A node dragged from the tool bar follows the mouse, which is pressed on the tool bar, not here: the gesture is told by the
     * behavior that moves it, so that it is drawn in layers like a node dragged on the diagram (user's report, 2026-12-04: the
     * whole view was drawn again at each mouse move). To end with {@link #stopMovingFromTools()}.
     *
     * @param node the node added for the drag
     */
    public void startMovingFromTools(INode node)
    {
        this.isMovingFromTools = true;
        startMoving(Collections.singletonList(node), Collections.<IEdge> emptyList());
    }

    /**
     * Ends the drag from the tool bar started by {@link #startMovingFromTools(INode)}: everything is drawn again
     */
    public void stopMovingFromTools()
    {
        if (!this.isMovingFromTools)
        {
            return;
        }
        this.isMovingFromTools = false;
        stopMoving();
    }

    /**
     * Repaints after a step of a drag from the tool bar: where the node was and is, with the places given, when nothing else may
     * change (no edge among what the graph tells may change: a node not linked yet, placed only by the user); else the whole view
     *
     * @param places on the graph, the former and new bounds of the node and of the node that would take it (null ones ignored)
     */
    public void repaintNodeMovedFromTools(Rectangle2D... places)
    {
        invalidate();
        Predicate<Object> changing = getMovingElementsFilter();
        if (changing == null || this.graph.getAllEdges().stream().anyMatch(changing))
        {
            repaint();
            return;
        }
        Rectangle2D area = null;
        for (Rectangle2D aPlace : places)
        {
            if (aPlace != null)
            {
                Rectangle2D zoomed = new Rectangle2D.Double((aPlace.getX() - DRAWN_MARGIN) * this.zoom,
                        (aPlace.getY() - DRAWN_MARGIN) * this.zoom, (aPlace.getWidth() + 2 * DRAWN_MARGIN) * this.zoom,
                        (aPlace.getHeight() + 2 * DRAWN_MARGIN) * this.zoom);
                area = area == null ? zoomed : area.createUnion(zoomed);
            }
        }
        if (area == null)
        {
            return;
        }
        int x = (int) Math.floor(area.getX()) - this.origin.x;
        int y = (int) Math.floor(area.getY()) - this.origin.y;
        repaint(x, y, (int) Math.ceil(area.getWidth()) + 1, (int) Math.ceil(area.getHeight()) + 1);
    }

    @Override
    public void startMoving(Collection<? extends INode> nodes, Collection<? extends IEdge> edges)
    {
        if (this.isMoving || (!this.isMousePressed && !this.isMovingFromTools))
        {
            return;
        }
        this.isMoving = true;
        this.movingGesture++;
        this.movingNodes = new ArrayList<INode>(nodes);
        this.movingEdges = new ArrayList<IEdge>(edges);
        this.changingElements = null;
        this.staticLayerRenewal = null;
        if (this.elementsBeforeGesture != null && (!this.isDispatchingDrag
                || this.elementsBeforeGesture.revision() != this.revisionBeforeDrag
                || !this.elementsBeforeGesture.isMovedBy(this.movingNodes, this.movingEdges)))
        {
            this.elementsBeforeGesture = null;
        }
        if (nodes.isEmpty() && edges.isEmpty())
        {
            // Nothing changes in the graph until the release: it stays drawn as it was before this step, with what is already
            // drawn of it, whatever the repaints of the gesture (a drag of the view moves it at each step)
            this.isRevisionFrozen = true;
            this.frozenRevision = this.isDispatchingDrag ? this.revisionBeforeDrag : this.revision;
        }
    }

    /**
     * Forgets the gesture told by {@link #startMoving(Collection, Collection)}: everything is drawn again
     */
    private void stopMoving()
    {
        if (!this.isMoving)
        {
            return;
        }
        Predicate<Object> changing = this.changingElements;
        boolean isUnchangedAside = !this.isGraphChangedAside && !this.isGraphChangeNotified && GeometryCache.isEnabled()
                && getComponentCount() == 0;
        // As they are now: a node dropped into another one has a new ancestor
        Predicate<Object> changingNow = changing != null && changing != NOT_LAYERED && changing != NOTHING_CHANGES
                ? getChangingElements() : null;
        ITheme theme = ThemeManager.getInstance().getTheme();
        List<Object> gestureKey = changing == NOTHING_CHANGES ? getDiagramKey(theme, this.frozenRevision) : getStaticLayerKey(theme);
        this.isMoving = false;
        this.isRevisionFrozen = false;
        this.movingNodes = Collections.emptyList();
        this.movingEdges = Collections.emptyList();
        this.changingElements = null;
        this.staticLayerRenewal = null;
        this.elementsBeforeGesture = null;
        repaint();
        // Nothing changed but what the gesture told (no change told to the behaviors, as an addition or an edit, nor repaint
        // asked from elsewhere): the tiles of the gesture show the diagram as it is now, but where its changing elements are
        if (isUnchangedAside && changing != null && changing != NOT_LAYERED)
        {
            List<Rectangle2D> region = Collections.<Rectangle2D> emptyList();
            if (changing != NOTHING_CHANGES)
            {
                region = getDrawnRegion(changing);
                List<Rectangle2D> regionNow = changingNow != null ? getDrawnRegion(changingNow) : null;
                if (region != null && regionNow != null)
                {
                    region.addAll(regionNow);
                }
                else
                {
                    region = null;
                }
            }
            if (region != null)
            {
                this.tiles.reuse(gestureKey, getDiagramKey(theme, this.revision), region);
            }
        }
    }

    /**
     * @return what the drawing of the diagram depends on, besides its place, in this state
     */
    private List<Object> getDiagramKey(ITheme theme, long aRevision)
    {
        return Arrays.asList(this.zoom, theme, this.graph, Long.valueOf(aRevision));
    }

    /**
     * @return what the drawing of the elements that don't move during the current gesture depends on, besides its place
     */
    private List<Object> getStaticLayerKey(ITheme theme)
    {
        return Arrays.asList(this.zoom, theme, this.graph, "gesture", Long.valueOf(this.movingGesture));
    }

    /**
     * Remembers, before a drag step, where the elements a move of the selection would change are drawn, so that the drawing of what
     * doesn't move during the gesture may start from the drawing of the diagram (see {@link #paintStaticLayer}). Only when the
     * press was on the selection, where a drag moves, resizes or reshapes it.
     */
    private void rememberElementsBeforeGesture()
    {
        this.elementsBeforeGesture = null;
        if (!GeometryCache.isEnabled() || !this.isMousePressed || this.pressPoint == null)
        {
            return;
        }
        List<ISelectable> selected = this.selectionHandler.getSelectedElements();
        List<INode> nodes = getAll(INode.class, selected);
        List<IEdge> edges = getAll(IEdge.class, selected);
        if (nodes.isEmpty() && edges.isEmpty() || !isOnElements(toGraphPoint(this.pressPoint), nodes, edges))
        {
            return;
        }
        Predicate<Object> changing = this.graph.getChangingElements(nodes, edges);
        List<Rectangle2D> region = changing != null ? getDrawnRegion(changing) : null;
        if (region != null)
        {
            this.elementsBeforeGesture = new ElementsBeforeGesture(this.revision, nodes, edges, region);
        }
    }

    private static <T> List<T> getAll(Class<T> type, List<?> elements)
    {
        return elements.stream().filter(type::isInstance).map(type::cast).collect(Collectors.toList());
    }

    /**
     * @return true if the point is on one of these elements or near them (their handles lie around them)
     */
    private boolean isOnElements(Point2D point, List<INode> nodes, List<IEdge> edges)
    {
        double margin = NEAR_SELECTION / this.zoom;
        GeometryCache.begin(getGeometrySnapshot());
        try
        {
            for (INode aNode : nodes)
            {
                Point2D location = aNode.getLocationOnGraph();
                Rectangle2D bounds = aNode.getBounds();
                if (new Rectangle2D.Double(location.getX() - margin, location.getY() - margin, bounds.getWidth() + 2 * margin,
                        bounds.getHeight() + 2 * margin).contains(point))
                {
                    return true;
                }
            }
            for (IEdge anEdge : edges)
            {
                Rectangle2D bounds = anEdge.getBounds();
                if (bounds != null && new Rectangle2D.Double(bounds.getX() - margin, bounds.getY() - margin,
                        bounds.getWidth() + 2 * margin, bounds.getHeight() + 2 * margin).contains(point))
                {
                    return true;
                }
            }
            return false;
        }
        finally
        {
            GeometryCache.end();
        }
    }

    /**
     * @return where these elements may draw, as the graph decides which elements to draw in a part (their bounds, the text a node
     *         draws outside, and the margin of the graph), in pixels of the diagram (zoomed graph coordinates); null if one of them
     *         may draw anywhere
     */
    private List<Rectangle2D> getDrawnRegion(Predicate<Object> isIncluded)
    {
        List<Rectangle2D> region = new ArrayList<Rectangle2D>();
        GeometryCache.begin(getGeometrySnapshot());
        try
        {
            for (INode aNode : this.graph.getAllNodes())
            {
                if (isIncluded.test(aNode))
                {
                    Point2D location = aNode.getLocationOnGraph();
                    Rectangle2D bounds = aNode.getBounds();
                    addToRegion(region, new Rectangle2D.Double(location.getX(), location.getY(), Math.max(1, bounds.getWidth()),
                            Math.max(1, bounds.getHeight())));
                    Rectangle2D labelBounds = aNode.getOutsideLabelBounds();
                    if (labelBounds != null)
                    {
                        addToRegion(region, labelBounds);
                    }
                }
            }
            for (IEdge anEdge : this.graph.getAllEdges())
            {
                if (isIncluded.test(anEdge))
                {
                    Rectangle2D bounds = anEdge.getBounds();
                    if (bounds == null)
                    {
                        return null;
                    }
                    addToRegion(region, bounds);
                }
            }
        }
        finally
        {
            GeometryCache.end();
        }
        return region;
    }

    private void addToRegion(List<Rectangle2D> region, Rectangle2D boundsOnGraph)
    {
        region.add(new Rectangle2D.Double((boundsOnGraph.getX() - DRAWN_MARGIN) * this.zoom, (boundsOnGraph.getY() - DRAWN_MARGIN) * this.zoom,
                (Math.max(1, boundsOnGraph.getWidth()) + 2 * DRAWN_MARGIN) * this.zoom,
                (Math.max(1, boundsOnGraph.getHeight()) + 2 * DRAWN_MARGIN) * this.zoom));
    }

    /**
     * The selection and where the elements its move would change were drawn, before a drag step
     *
     * @param revision the state of the graph then
     * @param nodes the selected nodes
     * @param edges the selected edges
     * @param region where these elements were drawn, see {@link EditorPart#getDrawnRegion(Predicate)}
     */
    private record ElementsBeforeGesture(long revision, List<INode> nodes, List<IEdge> edges, List<Rectangle2D> region)
    {
        /**
         * @return true if a gesture moving these elements changes the elements remembered: the graph computes them the same way
         *         (the editor adds the selected edges to the moved nodes, see getMovingElementsFilter)
         */
        boolean isMovedBy(List<INode> movedNodes, List<IEdge> movedEdges)
        {
            if (!movedNodes.isEmpty())
            {
                return movedEdges.isEmpty() && isSame(movedNodes, this.nodes);
            }
            return this.nodes.isEmpty() && isSame(movedEdges, this.edges);
        }

        private static boolean isSame(List<?> some, List<?> others)
        {
            return new java.util.HashSet<Object>(some).equals(new java.util.HashSet<Object>(others));
        }
    }

    /**
     * @return what is drawn again at each step of the current gesture (see IGraph.getChangingElements; the selected edges count
     *         as moved, as their transition points move with the nodes), computed at its first step and kept until its end, so
     *         that the image of the others stays right; null when everything is drawn as usual
     */
    private Predicate<Object> getMovingElementsFilter()
    {
        if (!this.isMoving || !GeometryCache.isEnabled() || getComponentCount() > 0)
        {
            return null;
        }
        if (this.changingElements instanceof ChangingElements && !isStillValid((ChangingElements) this.changingElements))
        {
            // The moved nodes went beyond the reach of what the graph told: it is asked again, and what doesn't change any more
            // is drawn once again, as at the start of a gesture
            this.changingElements = null;
            this.movingGesture++;
            this.elementsBeforeGesture = null;
            this.staticLayerRenewal = null;
        }
        else if (this.changingElements instanceof ChangingElements && ((ChangingElements) this.changingElements).isRenewalDue())
        {
            renewChangingElements((ChangingElements) this.changingElements);
        }
        if (this.changingElements == null)
        {
            if (this.movingNodes.isEmpty() && this.movingEdges.isEmpty())
            {
                // A gesture that changes nothing in the graph, in any diagram: only what the behaviors paint over it
                this.changingElements = NOTHING_CHANGES;
            }
            else
            {
                Predicate<Object> changing = getChangingElements();
                this.changingElements = changing != null ? changing : NOT_LAYERED;
            }
        }
        return this.changingElements == NOT_LAYERED ? null : this.changingElements;
    }

    /**
     * @return true if what the graph told still holds for the graph as it is now (measured with the geometry of this state)
     */
    private boolean isStillValid(ChangingElements changing)
    {
        GeometryCache.begin(getGeometrySnapshot());
        try
        {
            return changing.isValid();
        }
        finally
        {
            GeometryCache.end();
        }
    }

    /**
     * @return what the graph says the current gesture may change, see IGraph.getChangingElements, or null for anything
     */
    /**
     * The moved nodes come near the end of the reach of what the graph told, which still holds: the graph is asked again before
     * it stops holding, and the drawing of what doesn't move is drawn again only where the elements of both answers lie (see
     * {@link #paintStaticLayer}), instead of everything once beyond the reach (user's report, 2026-12-04: a selection dragged far
     * in a large BPMN diagram stopped for a whole drawing every 150 px)
     */
    private void renewChangingElements(ChangingElements former)
    {
        Predicate<Object> renewed = getChangingElements();
        if (!(renewed instanceof ChangingElements))
        {
            return; // kept while it holds
        }
        List<Rectangle2D> region = getDrawnRegion(anElement -> former.test(anElement) || renewed.test(anElement));
        if (region == null)
        {
            return;
        }
        this.staticLayerRenewal = new StaticLayerRenewal(this.movingGesture, region);
        this.movingGesture++;
        if (this.formerMovingChanging == former)
        {
            // Both draw the same picture of the graph: only the moving elements change it on the screen
            this.formerMovingChanging = renewed;
        }
        this.changingElements = renewed;
    }

    /**
     * @param gesture the number of the gesture whose drawing of what doesn't move serves the renewed one
     * @param region where both drawings may differ, in pixels of the diagram
     */
    private record StaticLayerRenewal(long gesture, List<Rectangle2D> region)
    {
    }

    private Predicate<Object> getChangingElements()
    {
        // With the geometry of this state of the graph (the routes of the edges, already measured)
        GeometryCache.begin(getGeometrySnapshot());
        try
        {
            return getChangingElementsInPass();
        }
        finally
        {
            GeometryCache.end();
        }
    }

    private Predicate<Object> getChangingElementsInPass()
    {
        List<IEdge> edges = new ArrayList<IEdge>(this.movingEdges);
        if (!this.movingNodes.isEmpty())
        {
            // Their transition points move with the nodes
            for (ISelectable anElement : this.selectionHandler.getSelectedElements())
            {
                if (anElement instanceof IEdge)
                {
                    edges.add((IEdge) anElement);
                }
            }
        }
        return this.graph.getChangingElements(this.movingNodes, edges);
    }


    /**
     * Paints the background, the grid and the elements that don't move from tiles drawn once for the gesture, again only when the
     * zoom or the theme change; a scroll during the gesture only draws what comes into view
     *
     * @param g2 the graphics of this component, left unchanged
     */
    private void paintStaticLayer(Graphics2D g2, ITheme theme, Predicate<Object> isMoving)
    {
        JViewport viewport = getViewport();
        Rectangle visible = viewport != null ? viewport.getViewRect() : g2.getClipBounds();
        if (visible == null)
        {
            visible = new Rectangle(0, 0, getWidth(), getHeight());
        }
        Predicate<Object> isStatic = isMoving.negate();
        List<Object> key = getStaticLayerKey(theme);
        if (this.elementsBeforeGesture != null)
        {
            // The diagram as drawn before the gesture shows what doesn't move, but where the moving elements were
            this.tiles.reuse(getDiagramKey(theme, this.elementsBeforeGesture.revision()), key, this.elementsBeforeGesture.region());
            this.elementsBeforeGesture = null;
        }
        if (this.staticLayerRenewal != null)
        {
            // What doesn't move, as drawn for the former answer of the graph, but where the elements of both answers lie
            List<Object> formerKey = Arrays.asList(this.zoom, theme, this.graph, "gesture", Long.valueOf(this.staticLayerRenewal.gesture()));
            this.tiles.reuse(formerKey, key, this.staticLayerRenewal.region());
            this.staticLayerRenewal = null;
        }
        if (this.tiles.paint(g2, visible, new Rectangle(0, 0, getWidth(), getHeight()), this.origin, key,
                imageGraphics -> this.graph.draw(getDiagramGraphics(imageGraphics, theme, true), isStatic)))
        {
            return;
        }
        Graphics2D directGraphics = (Graphics2D) g2.create();
        try
        {
            this.graph.draw(getDiagramGraphics(directGraphics, theme, true), isStatic);
        }
        finally
        {
            directGraphics.dispose();
        }
    }

    @Override
    public IEditorPartSelectionHandler getSelectionHandler()
    {
        return this.selectionHandler;
    }

    @Override
    public IEditorPartBehaviorManager getBehaviorManager()
    {
        return this.behaviorManager;
    }

    
    

    
    private IGraph graph;

    /** Grows at each possible change of the graph, see {@link #repaint(long, int, int, int, int)} */
    private long revision = 0;

    /** Above 0 while the repaints asked can't come from a change of the graph */
    private int overlayRepaintDepth = 0;

    /** The state of the graph {@link #repaintMovingElements(Rectangle2D...)} measured in the drag step being dispatched, -1 for none */
    private long revisionMeasuredByTheMovingElements = -1;

    /** The state of the graph when the drag step being dispatched told it changed nothing, -1 for none */
    private long revisionOfUnchangedStep = -1;

    /** See {@link #getGeometrySnapshot()} */
    private GeometryCache.Snapshot geometrySnapshot;

    private long geometrySnapshotRevision = -1;

    /**
     * The drawing of the diagram (see {@link #paintCachedDiagram(Graphics2D, ITheme, long)}) or, during a gesture, of what doesn't
     * move (see {@link #paintStaticLayer(Graphics2D, ITheme, Predicate)})
     */
    private final DiagramTiles tiles = new DiagramTiles();

    /** The images of the characters of the texts, see TextSprites */
    private final TextSprites textSprites = new TextSprites();

    /** True when a recovery after an error waits for the release of the mouse, see {@link #recoverAfterError()} */
    private boolean isRecoveryPending;

    /**
     * Where the mouse was last pressed or dragged: a move without button elsewhere while the mouse is believed pressed means its
     * release was lost (a move told at the same place may come from a touch screen just before the release)
     */
    private Point lastPressedPoint;

    /** When the last paint failed, see {@link #paintFailed(RuntimeException)} */
    private long lastPaintFailure;

    private static final int PAINT_RETRY_DELAY = 500;

    /** True while a mouse drag is dispatched to the behaviors */
    private boolean isDispatchingDrag;

    /** True while a mouse release is dispatched to the behaviors */
    private boolean isDispatchingRelease;

    /** True if a repaint was asked during a gesture told by {@link #startMoving(Collection, Collection)}, out of its drags */
    private boolean isGraphChangedAside;

    /** True if a change of the graph was told to the behaviors since the press */
    private boolean isGraphChangeNotified;

    /** Where the mouse was last pressed, in the coordinates of this component */
    private Point pressPoint;

    /** See {@link #rememberElementsBeforeGesture()}, or null */
    private ElementsBeforeGesture elementsBeforeGesture;

    /** The revision before the drag being dispatched */
    private long revisionBeforeDrag;

    /** True during a gesture that changes nothing in the graph, see {@link #startMoving(Collection, Collection)} */
    private boolean isRevisionFrozen;

    /** The state of the graph shown while the revision is frozen */
    private long frozenRevision;

    /** Counts the gestures told by {@link #startMoving(Collection, Collection)} */
    private long movingGesture;

    /** True from the first step of a gesture told by {@link #startMoving(Collection, Collection)} until the release */
    private boolean isMoving = false;

    /** What the current gesture moves, see {@link #startMoving(Collection, Collection)} */
    private List<INode> movingNodes = Collections.emptyList();

    private List<IEdge> movingEdges = Collections.emptyList();

    /** The elements drawn at each step of the current gesture, or NOT_LAYERED, or null until computed */
    private Predicate<Object> changingElements;

    /** Told by the graph: anything may change */
    private static final Predicate<Object> NOT_LAYERED = anElement -> true;

    /** For a gesture that changes nothing in the graph */
    private static final Predicate<Object> NOTHING_CHANGES = anElement -> false;

    private IGrid grid;

    private double zoom;

    private IEditorPartSelectionHandler selectionHandler = new EditorPartSelectionHandler();
    
    /** Where the top left corner of this component is on the diagram, in pixels (zoomed graph coordinates) */
    private Point origin = new Point();

    /** What the graph told may change at the former step of a drag repainted by repaintMovingElements, and where it was drawn */
    private Predicate<Object> formerMovingChanging;

    /** See {@link #renewChangingElements(ChangingElements)}, null for none */
    private StaticLayerRenewal staticLayerRenewal;

    private Rectangle2D formerMovingArea;

    /** Room on the screen around the moving elements for their handles and buttons */
    private static final int SCREEN_MARGIN_OF_MOVING_ELEMENTS = 48;

    private boolean isDrawingAreaInitialized;

    private boolean isDrawingAreaFrozen;

    private boolean isMousePressed;

    /** Where something is being drawn that is not an element of the graph yet, null most of the time */
    private Rectangle2D boundsBeingDrawn;

    /** What the view showed, on the graph, when a drawing was put in its middle; null if none was */
    private Rectangle2D centeredPart;

    /** True while a node dragged from the tool bar follows the mouse, see startMovingFromTools */
    private boolean isMovingFromTools;

    private Timer drawingAreaTimer;

    /** Runs while the visible part moves, see {@link #moveView(Point)} */
    private Timer viewAnimation;

    private Point animationStart;

    private Point animationEnd;

    /** Where the last tick left the visible part */
    private Point animationLocation;

    private long animationStartTime;

    /**
     * Room kept around the elements, in pixels, also around an element scrolled into view: the same, so that nothing of the drawing
     * area stays hidden beyond an element just dropped at its border
     */
    private static final int DRAWING_AREA_MARGIN = IGraph.DEFAULT_MARGIN;

    /** Margin of the graph when it decides which elements to draw in a part (AbstractGraph), in graph units */
    private static final double DRAWN_MARGIN = 40;

    /** Distance from the selection where a press may still move or reshape it (its handles), in pixels */
    private static final double NEAR_SELECTION = 30;

    /** In ms */
    private static final int DRAWING_AREA_DELAY = 150;

    /** Pause after a paint before tiles are drawn ahead of the view, in ms: none while the view keeps moving fast */
    private static final int DRAW_AHEAD_DELAY = 40;

    /** Pause between two steps drawing tiles ahead of the view, in ms: the events waiting go first */
    private static final int DRAW_AHEAD_PAUSE = 1;

    /** Time of a step drawing tiles ahead of the view: well under a frame */
    private static final long DRAW_AHEAD_STEP_NANOS = 4_000_000;

    private Timer drawAheadTimer;

    /** In ms */
    private static final int ANIMATION_DURATION = 220;

    /** In ms */
    private static final int ANIMATION_TICK = 15;

    /**
     * While the behaviors are told a press, they share one pass over the geometry of the graph: a change of the graph forgets it
     */
    private void forgetGeometryOfPress()
    {
        if (this.isDispatchingPress)
        {
            GeometryCache.forget();
        }
    }

    /** True while the behaviors are told a press, see mousePressed */
    private boolean isDispatchingPress;

    /**
     * Notes the changes of the graph told to the behaviors (additions, removals, edits), see stopMoving, and forgets the geometry
     * shared by the behaviors told a press, before and after each of them
     */
    private IEditorPartBehaviorManager behaviorManager = new EditorPartBehaviorManager()
    {
        @Override
        public void fireBeforeEditingNode(INode node)
        {
            forgetGeometryOfPress();
            super.fireBeforeEditingNode(node);
        }

        @Override
        public void fireBeforeEditingEdge(IEdge edge)
        {
            forgetGeometryOfPress();
            super.fireBeforeEditingEdge(edge);
        }

        @Override
        public void fireBeforeRemovingSelectedElements()
        {
            forgetGeometryOfPress();
            super.fireBeforeRemovingSelectedElements();
        }

        @Override
        public void fireBeforeAddingNodeAtPoint(INode node, Point2D location)
        {
            forgetGeometryOfPress();
            super.fireBeforeAddingNodeAtPoint(node, location);
        }

        @Override
        public void fireBeforeAddingEdgeAtPoints(IEdge edge, Point2D startPoint, Point2D endPoint)
        {
            forgetGeometryOfPress();
            super.fireBeforeAddingEdgeAtPoints(edge, startPoint, endPoint);
        }

        @Override
        public void fireBeforeChangingTransitionPointsOnEdge(IEdge edge)
        {
            forgetGeometryOfPress();
            super.fireBeforeChangingTransitionPointsOnEdge(edge);
        }

        @Override
        public void fireBeforeChangingColorOnElement(IColorable element)
        {
            forgetGeometryOfPress();
            super.fireBeforeChangingColorOnElement(element);
        }

        @Override
        public void fireAfterEditingNode(INode node)
        {
            isGraphChangeNotified = true;
            forgetGeometryOfPress();
            super.fireAfterEditingNode(node);
        }

        @Override
        public void fireAfterEditingEdge(IEdge edge)
        {
            isGraphChangeNotified = true;
            forgetGeometryOfPress();
            super.fireAfterEditingEdge(edge);
        }

        @Override
        public void fireWhileEditingNode(INode node, PropertyChangeEvent event)
        {
            isGraphChangeNotified = true;
            forgetGeometryOfPress();
            super.fireWhileEditingNode(node, event);
        }

        @Override
        public void fireWhileEditingEdge(IEdge edge, PropertyChangeEvent event)
        {
            isGraphChangeNotified = true;
            forgetGeometryOfPress();
            super.fireWhileEditingEdge(edge, event);
        }

        @Override
        public void fireAfterRemovingSelectedElements()
        {
            isGraphChangeNotified = true;
            forgetGeometryOfPress();
            super.fireAfterRemovingSelectedElements();
        }

        @Override
        public void fireAfterAddingNodeAtPoint(INode node, Point2D location)
        {
            isGraphChangeNotified = true;
            forgetGeometryOfPress();
            super.fireAfterAddingNodeAtPoint(node, location);
        }

        @Override
        public void fireAfterAddingEdgeAtPoints(IEdge edge, Point2D startPoint, Point2D endPoint)
        {
            isGraphChangeNotified = true;
            forgetGeometryOfPress();
            super.fireAfterAddingEdgeAtPoints(edge, startPoint, endPoint);
        }

        @Override
        public void fireAfterChangingTransitionPointsOnEdge(IEdge edge)
        {
            isGraphChangeNotified = true;
            forgetGeometryOfPress();
            super.fireAfterChangingTransitionPointsOnEdge(edge);
        }

        @Override
        public void fireAfterChangingColorOnElement(IColorable element)
        {
            isGraphChangeNotified = true;
            forgetGeometryOfPress();
            super.fireAfterChangingColorOnElement(element);
        }
    };
    


}
