package com.horstmann.violet.workspace.editorpart.behavior;

import java.util.Collections;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import javax.swing.SwingUtilities;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.userpreferences.LaunchingPreferences;
import com.horstmann.violet.framework.util.KeyModifierUtil;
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
        if (GraphTool.LASSO_TOOL.equals(this.graphToolsBar.getSelectedTool())) {
            startLassoOfTool(event);
            return;
        }
        if (this.launchingPreferences.isTouchScreen()) {
            return; // no lasso on a touch screen: the finger moves the view (DragGraphBehavior)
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
        // A node inside the lasso takes the nodes of its group, which are selected and unselected together
        Set<INode> lassoedNodes = new HashSet<INode>();
        for (INode aNode : graph.getAllNodes())
        {
            if (lasso.contains(aNode.getBounds()))
            {
                lassoedNodes.addAll(graph.getGroupMembers(aNode));
            }
        }
        for (INode aNode : graph.getAllNodes())
        {
            if (lassoedNodes.contains(aNode))
            {
                selectionHandler.addSelectedElement(aNode);
            }
            else
            {
                selectionHandler.removeElementFromSelection(aNode);
            }
        }
        Iterator<IEdge> iterOnEdges = graph.getAllEdges().iterator();
        while (iterOnEdges.hasNext())
        {
            IEdge e = (IEdge) iterOnEdges.next();
            Rectangle2D bounds = e.getBounds();
            if (!lasso.contains(bounds))
            {
                selectionHandler.removeElementFromSelection(e);
            }
            else if (lasso.contains(bounds))
            {
                selectionHandler.addSelectedElement(e);
            }
            selectTransitionPoints(e, lasso);
        }
        if (!snappedMousePoint.equals(lastMousePoint)) {
            this.editorPart.getSwingComponent().invalidate();
            this.editorPart.getSwingComponent().repaint();
        }
        this.lastMousePoint = snappedMousePoint;
    }

    @Override
    public void onMouseReleased(MouseEvent event)
    {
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

    /**
     * The transition points inside the lasso are selected, even if their edge is only partly inside, so that they move with the
     * selected nodes (see {@link BehaviorUtils#getTransitionPointsToMove})
     */
    private void selectTransitionPoints(IEdge edge, Rectangle2D lasso)
    {
        if (!edge.isTransitionPointsSupported())
        {
            return;
        }
        for (ITransitionPoint transitionPoint : edge.getTransitionPoints())
        {
            if (lasso.contains(transitionPoint.toPoint2D()))
            {
                if (!selectionHandler.isElementAlreadySelected(transitionPoint))
                {
                    selectionHandler.addSelectedElement(transitionPoint);
                }
            }
            else
            {
                selectionHandler.removeElementFromSelection(transitionPoint);
            }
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

    private Point2D mouseDownPoint = null;

    private Point2D lastMousePoint = null;

    private IGraph graph;

    private IEditorPartSelectionHandler selectionHandler;

    private IEditorPart editorPart;
    
    private IGraphToolsBar graphToolsBar;

    /** True while the gesture belongs to the lasso tool: nothing else gets it */
    private boolean isGestureConsumed = false;

    /** True once the lasso of the current gesture has been drawn beyond its press point */
    private boolean isLassoDrawn = false;

    @InjectedBean
    private LaunchingPreferences launchingPreferences;

}
