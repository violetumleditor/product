/*
 Violet UML Editor
 Copyright (C) 2002-2008 Cay S. Horstmann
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
import javax.swing.SwingUtilities;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.HashSet;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.userpreferences.LaunchingPreferences;
import com.horstmann.violet.framework.util.KeyModifierUtil;
import com.horstmann.violet.product.diagram.abstracts.GeometryCache;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.IGridSticker;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.edge.ITransitionPoint;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.IEditorPartSelectionHandler;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * Selects the elements inside a rectangle drawn by the mouse. With the selection tool, from an empty spot only (and not on a
 * touch screen, where the finger moves the view). With the lasso tool ({@link GraphTool#LASSO_TOOL}), wherever the drag starts,
 * upon an element or inside a grouping area too, touch screens included: it then consumes its gestures, so that the behaviors
 * after it (selection by click, drag of the selection...) don't get them, and the behaviors before it all ignore this tool; once
 * a lasso is drawn, it goes back to the selection tool, so that the next drag moves what it selected.
 */
public class SelectByLassoBehavior extends AbstractEditorPartBehavior
{

    public SelectByLassoBehavior(IEditorPart editorPart, IGraphToolsBar graphToolsBar)
    {
        BeanInjector.getInjector().inject(this);
        this.editorPart = editorPart;
        this.graph = editorPart.getGraph();
        this.selectionHandler = editorPart.getSelectionHandler();
        this.graphToolsBar = graphToolsBar;
    }

    @Override
    public void onMousePressed(MouseEvent event)
    {
        this.isGestureConsumed = false;
        this.isLassoDrawn = false;
        this.elementBounds = null;
        this.lastInside = null;
        if (GraphTool.LASSO_TOOL.equals(this.graphToolsBar.getSelectedTool())) {
            startLassoOfTool(event);
            return;
        }
        if (this.launchingPreferences.isTouchScreen() || this.graph.isViewMovedByDrag()) {
            return; // no lasso: the drag moves the view (DragGraphBehavior), as the finger on a touch screen
        }
        if (event.getClickCount() > 1) {
            return;
        }
        if (event.getButton() != MouseEvent.BUTTON1) {
            return;
        }
        if (BehaviorUtils.isCursorOnResizePoint(editorPart, event)) {
        	return;
        }
        if (!GraphTool.SELECTION_TOOL.equals(this.graphToolsBar.getSelectedTool())) {
            return;
        }
        final Point2D mousePoint = editorPart.toGraphPoint(event.getPoint());
        if (!isMouseOnNodeOrEdge(mousePoint))
        {
            resetSelectedElements();
            mouseDownPoint = mousePoint;
            lastMousePoint = mousePoint;
        }
    }

    /**
     * With the lasso tool, a press anywhere starts a lasso; Ctrl + drag is left to the move of the view (DragGraphBehavior)
     */
    private void startLassoOfTool(MouseEvent event)
    {
        if (event.getButton() != MouseEvent.BUTTON1 || KeyModifierUtil.isCtrl(event)) {
            return;
        }
        this.isGestureConsumed = true;
        event.consume();
        final Point2D mousePoint = editorPart.toGraphPoint(event.getPoint());
        resetSelectedElements();
        mouseDownPoint = mousePoint;
        lastMousePoint = mousePoint;
        this.editorPart.getSwingComponent().repaint();
    }

    @Override
    public void onMouseDragged(MouseEvent event)
    {
        if (this.isGestureConsumed)
        {
            event.consume();
        }
        if (mouseDownPoint == null)
        {
            return;
        }
        if (KeyModifierUtil.isCtrl(event)) {
            return;
        }
        // Only the lasso is drawn again at each step, over an image of the diagram
        this.editorPart.startMoving(Collections.<INode> emptyList(), Collections.<IEdge> emptyList());
        
        Point2D mousePoint = editorPart.toGraphPoint(event.getPoint());
        IGridSticker gridSticker = graph.getGridSticker();
        Point2D snappedMousePoint = gridSticker.snap(mousePoint);
        if (snappedMousePoint.equals(lastMousePoint)) {
            return;
        }
        this.isLassoDrawn = true;
        double x1 = mouseDownPoint.getX();
        double y1 = mouseDownPoint.getY();
        double x2 = mousePoint.getX();
        double y2 = mousePoint.getY();
        Rectangle2D.Double lasso = new Rectangle2D.Double(Math.min(x1, x2), Math.min(y1, y2), Math.abs(x1 - x2), Math.abs(y1 - y2));
        Set<Object> formerInside = this.lastInside;
        Rectangle2D formerLasso = getDrawnLasso(this.lastMousePoint);
        selectInside(lasso);
        this.lastMousePoint = snappedMousePoint;
        repaintLasso(formerLasso, formerInside);
    }

    /**
     * @return the lasso as drawn with this point (see {@link #onPaint})
     */
    private Rectangle2D getDrawnLasso(Point2D point)
    {
        if (this.mouseDownPoint == null || point == null)
        {
            return null;
        }
        return new Rectangle2D.Double(Math.min(this.mouseDownPoint.getX(), point.getX()), Math.min(this.mouseDownPoint.getY(),
                point.getY()), Math.abs(this.mouseDownPoint.getX() - point.getX()), Math.abs(this.mouseDownPoint.getY() - point.getY()));
    }

    /**
     * Repaints only where the lasso and the selection changed: both lassos, and the elements selected before or now with their
     * handles, buttons and group frames around them (the rest of the view stays as it was)
     */
    private void repaintLasso(Rectangle2D formerLasso, Set<Object> formerInside)
    {
        Rectangle2D area = getDrawnLasso(this.lastMousePoint);
        if (area == null || this.elementBounds == null)
        {
            this.editorPart.getSwingComponent().invalidate();
            this.editorPart.getSwingComponent().repaint();
            return;
        }
        if (formerLasso != null)
        {
            area.add(formerLasso);
        }
        for (Set<Object> aSet : List.of(formerInside != null ? formerInside : Collections.emptySet(),
                this.lastInside != null ? this.lastInside : Collections.emptySet()))
        {
            for (Object anElement : aSet)
            {
                Rectangle2D bounds = this.elementBounds.get(anElement);
                if (bounds != null)
                {
                    area.add(bounds);
                }
                else if (anElement instanceof ITransitionPoint)
                {
                    area.add(((ITransitionPoint) anElement).toPoint2D());
                }
                else
                {
                    // A node of a group known only through its group: everything
                    this.editorPart.getSwingComponent().invalidate();
                    this.editorPart.getSwingComponent().repaint();
                    return;
                }
            }
        }
        // paintComponent paints nothing while the component is valid
        this.editorPart.getSwingComponent().invalidate();
        double margin = SELECTION_MARGIN / this.editorPart.getZoomFactor();
        Point2D topLeft = this.editorPart.toComponentPoint(new Point2D.Double(area.getMinX() - margin, area.getMinY() - margin));
        Point2D bottomRight = this.editorPart.toComponentPoint(new Point2D.Double(area.getMaxX() + margin, area.getMaxY() + margin));
        int x = (int) Math.floor(topLeft.getX());
        int y = (int) Math.floor(topLeft.getY());
        this.editorPart.getSwingComponent().repaint(x, y, (int) Math.ceil(bottomRight.getX()) - x + 1,
                (int) Math.ceil(bottomRight.getY()) - y + 1);
    }

    /**
     * Selects what lies inside the lasso, and only that. The graph doesn't change during a lasso: the bounds of its elements are
     * measured once, at the first step (an edge routed among all the nodes, as in a BPMN diagram, was routed again for each
     * element at each mouse move), and the selection is changed only when what lies inside changes.
     */
    private void selectInside(Rectangle2D lasso)
    {
        if (this.elementBounds == null)
        {
            measureElements();
        }
        // A node inside the lasso takes the nodes of its group, which are selected and unselected together
        Set<Object> inside = new HashSet<Object>();
        for (Map.Entry<Object, Rectangle2D> anElement : this.elementBounds.entrySet())
        {
            if (anElement.getKey() instanceof INode && lasso.contains(anElement.getValue()))
            {
                inside.addAll(graph.getGroupMembers((INode) anElement.getKey()));
            }
            else if (anElement.getKey() instanceof IEdge && lasso.contains(anElement.getValue()))
            {
                inside.add(anElement.getKey());
            }
        }
        for (ITransitionPoint aTransitionPoint : this.transitionPoints)
        {
            if (lasso.contains(aTransitionPoint.toPoint2D()))
            {
                inside.add(aTransitionPoint);
            }
        }
        if (inside.equals(this.lastInside))
        {
            return;
        }
        this.lastInside = inside;
        for (Object anElement : this.elementBounds.keySet())
        {
            if (anElement instanceof INode)
            {
                if (inside.contains(anElement))
                {
                    selectionHandler.addSelectedElement((INode) anElement);
                }
                else
                {
                    selectionHandler.removeElementFromSelection((INode) anElement);
                }
            }
        }
        for (Object anElement : this.elementBounds.keySet())
        {
            if (anElement instanceof IEdge)
            {
                if (inside.contains(anElement))
                {
                    selectionHandler.addSelectedElement((IEdge) anElement);
                }
                else
                {
                    selectionHandler.removeElementFromSelection((IEdge) anElement);
                }
            }
        }
        for (ITransitionPoint aTransitionPoint : this.transitionPoints)
        {
            if (inside.contains(aTransitionPoint))
            {
                if (!selectionHandler.isElementAlreadySelected(aTransitionPoint))
                {
                    selectionHandler.addSelectedElement(aTransitionPoint);
                }
            }
            else
            {
                selectionHandler.removeElementFromSelection(aTransitionPoint);
            }
        }
    }

    /**
     * Measures the elements of the graph in one pass, which computes the routes of the edges once
     */
    private void measureElements()
    {
        this.elementBounds = new LinkedHashMap<Object, Rectangle2D>();
        this.transitionPoints = new ArrayList<ITransitionPoint>();
        this.lastInside = null;
        GeometryCache.begin(GeometryCache.newSnapshot());
        try
        {
            for (INode aNode : graph.getAllNodes())
            {
                this.elementBounds.put(aNode, aNode.getBounds());
            }
            for (IEdge anEdge : graph.getAllEdges())
            {
                this.elementBounds.put(anEdge, anEdge.getBounds());
                if (anEdge.isTransitionPointsSupported())
                {
                    Collections.addAll(this.transitionPoints, anEdge.getTransitionPoints());
                }
            }
        }
        finally
        {
            GeometryCache.end();
        }
    }

    @Override
    public void onMouseReleased(MouseEvent event)
    {
        this.elementBounds = null;
        this.transitionPoints = null;
        this.lastInside = null;
        if (this.isGestureConsumed)
        {
            event.consume();
            if (this.isLassoDrawn)
            {
                // After the current event, as for a new link: the next drag moves what the lasso selected
                SwingUtilities.invokeLater(() -> this.graphToolsBar.reset());
            }
        }
        mouseDownPoint = null;
        lastMousePoint = null;
        this.editorPart.getSwingComponent().invalidate();
        this.editorPart.getSwingComponent().repaint();
    }

    @Override
    public void onMouseClicked(MouseEvent event)
    {
        if (this.isGestureConsumed)
        {
            event.consume(); // nothing else opens or selects under a lasso
        }
    }

    private boolean isMouseOnNodeOrEdge(Point2D mouseLocation)
    {
        INode node = this.graph.findNode(mouseLocation);
        IEdge edge = this.graph.findEdge(mouseLocation);
        if (node == null && edge == null)
        {
            return false;
        }
        return true;
    }
    

    private void resetSelectedElements()
    {
        this.selectionHandler.clearSelection();
    }


    @Override
    public void onPaint(Graphics2D g2)
    {
        if (mouseDownPoint == null || lastMousePoint == null)
        {
            return;
        }
        Color oldColor = g2.getColor();
        g2.setColor(PURPLE);
        double x1 = mouseDownPoint.getX();
        double y1 = mouseDownPoint.getY();
        double x2 = lastMousePoint.getX();
        double y2 = lastMousePoint.getY();
        Rectangle2D.Double lasso = new Rectangle2D.Double(Math.min(x1, x2), Math.min(y1, y2), Math.abs(x1 - x2), Math.abs(y1 - y2));
        g2.draw(lasso);
        g2.setColor(oldColor);
    }

    private static final Color PURPLE = new Color(0.7f, 0.4f, 0.7f);

    /**
     * Room around the selected elements where what shows their selection is drawn, in pixels on the screen: handles, the pencil
     * and the link handle of a node selected alone, the frame of a group
     */
    private static final double SELECTION_MARGIN = 80;

    private Point2D mouseDownPoint = null;

    private Point2D lastMousePoint = null;

    private IGraph graph;

    private IEditorPartSelectionHandler selectionHandler;

    private IEditorPart editorPart;
    
    private IGraphToolsBar graphToolsBar;

    /** True while the gesture belongs to the lasso tool: nothing else gets it */
    private boolean isGestureConsumed = false;

    /** Bounds of the nodes and edges, measured at the first step of the lasso, in the order of the graph; null outside a lasso */
    private Map<Object, Rectangle2D> elementBounds = null;

    /** The transition points of the edges, listed with the bounds */
    private List<ITransitionPoint> transitionPoints = null;

    /** What lay inside the lasso at the previous step */
    private Set<Object> lastInside = null;

    /** True once the lasso of the current gesture has been drawn beyond its press point */
    private boolean isLassoDrawn = false;

    @InjectedBean
    private LaunchingPreferences launchingPreferences;

}
