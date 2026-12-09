package com.horstmann.violet.workspace.editorpart.behavior;

import java.util.stream.Collectors;
import java.util.Collections;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import java.awt.Cursor;
import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

import com.horstmann.violet.framework.util.GrabberUtils;
import com.horstmann.violet.framework.util.KeyModifierUtil;
import com.horstmann.violet.product.diagram.abstracts.node.CropInsets;
import com.horstmann.violet.product.diagram.abstracts.node.ICroppableNode;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.node.IRotatableNode;
import com.horstmann.violet.product.diagram.abstracts.node.IResizableNode;
import com.horstmann.violet.product.diagram.abstracts.node.ResizeDirection;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.IEditorPartSelectionHandler;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

public class ResizeNodeBehavior extends AbstractEditorPartBehavior
{
    private static final double MIN_SIZE = 10.0;

    public ResizeNodeBehavior(IEditorPart editorPart, IGraphToolsBar graphToolsBar)
    {
        this.editorPart = editorPart;
        this.selectionHandler = editorPart.getSelectionHandler();
    }

    @Override
    public void onMouseClicked(MouseEvent event)
    {
        this.isReadyForResizing = false;
    }

    @Override
    public void onMousePressed(MouseEvent event)
    {
        this.isReadyForResizing = false;
        this.lastMouseOnGrid = null;
        this.activeDirection = BehaviorUtils.findResizeDirection(editorPart, event);
        if (this.activeDirection != null)
        {
            this.isReadyForResizing = true;
            List<IResizableNode> selectedNodes = selectedResizableNodes();
            if (!selectedNodes.isEmpty())
            {
                IResizableNode node0 = selectedNodes.get(0);
                this.initialBounds = effectiveBoundsForResize(node0);
                this.initialFullBounds = null;
                this.initialCropInsets = null;
                if (node0 instanceof ICroppableNode)
                {
                    this.initialFullBounds = ((ICroppableNode) node0).getUncroppedBounds();
                    CropInsets ci = ((ICroppableNode) node0).getCropInsets();
                    this.initialCropInsets = (ci != null) ? ci.clone() : new CropInsets();
                }
                if (node0 instanceof INode)
                {
                    this.initialLocation = ((INode) node0).getLocation();
                }
                prepareMagnets(node0);
            }
        }
    }

    @Override
    public void onMouseMoved(MouseEvent event)
    {
        if (event.isConsumed() && !isResizing)
        {
            // The mouse is on a separator of a split node (MoveSeparatorBehavior) or holds the navigation tool (DragGraphBehavior),
            // which shows its own cursor
            return;
        }
        List<IResizableNode> sNodes = selectedResizableNodes();
        setHoveredDirection(BehaviorUtils.findResizeDirection(editorPart, event));
        if (sNodes.size() == 1)
        {
            ResizeDirection direction = this.hoveredDirection;
            if (direction != null || isResizing)
            {
                int cursorType = direction != null
                        ? getCursorType(direction)
                        : (activeDirection != null ? getCursorType(activeDirection) : Cursor.SE_RESIZE_CURSOR);
                editorPart.getSwingComponent().setCursor(Cursor.getPredefinedCursor(cursorType));
                DragSelectedBehavior.lock();
            }
            else if (!BehaviorUtils.isCursorOnCropPoint(editorPart, event))
            {
                editorPart.getSwingComponent().setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
                DragSelectedBehavior.unlock();
            }
        }
    }

    @Override
    public void onMouseDragged(MouseEvent event)
    {
        if (!isReadyForResizing || activeDirection == null || initialBounds == null)
        {
            isResizing = false;
            return;
        }

        List<IResizableNode> selectedNodes = selectedResizableNodes();
        if (selectedNodes.isEmpty())
        {
            return;
        }

        IResizableNode node0 = selectedNodes.get(0);
        if (this.magnetNode != null && this.magnets == null)
        {
            // From the nodes as they are at the press: nothing has been resized yet
            this.magnets = new NodeMagnets(editorPart.getGraph(), List.of(this.magnetNode));
        }

        // The mouse on the graph: on the grid, or where a magnet attracts the dragged edges, or anywhere with Alt (when magnets
        // apply). The node is resized step by step, and nothing is computed nor painted between two of them.
        Point2D rawMouse = editorPart.toGraphPoint(event.getPoint());
        Point2D onGrid = editorPart.getGraph().getGridSticker().snap(new Point2D.Double(rawMouse.getX(), rawMouse.getY()));
        boolean isFree = this.magnets != null && event.isAltDown();
        boolean isFromCenter = KeyModifierUtil.isCtrl(event) && !(node0 instanceof ICroppableNode);
        NodeMagnets.Result result = null;
        if (this.magnets != null && !isFree)
        {
            result = this.magnets.findResize(rawMouse, isXMoving(), isYMoving(), getReference(isFromCenter), isFromCenter,
                    NodeMagnets.ATTRACTION_PIXELS / editorPart.getZoomFactor());
        }
        Double correctionX = result != null ? result.getCorrectionX() : null;
        Double correctionY = result != null ? result.getCorrectionY() : null;
        boolean isXExact = isFree || correctionX != null;
        boolean isYExact = isFree || correctionY != null;
        Point2D mouse = new Point2D.Double(isFree ? rawMouse.getX() : (correctionX != null ? rawMouse.getX() + correctionX : onGrid.getX()),
                isFree ? rawMouse.getY() : (correctionY != null ? rawMouse.getY() + correctionY : onGrid.getY()));
        if (mouse.equals(this.lastMouseOnGrid) && isFromCenter == this.wasFromCenter)
        {
            return;
        }
        this.lastMouseOnGrid = mouse;
        this.wasFromCenter = isFromCenter;
        // The editor draws the rest of the diagram once, not at each step
        editorPart.startMoving(selectedNodes.stream().filter(INode.class::isInstance).map(INode.class::cast).collect(Collectors.toList()), Collections.<IEdge> emptyList());
        double mouseX = mouse.getX();
        double mouseY = mouse.getY();

        double initMinX = initialBounds.getMinX();
        double initMinY = initialBounds.getMinY();
        double initMaxX = initialBounds.getMaxX();
        double initMaxY = initialBounds.getMaxY();
        double initW    = initialBounds.getWidth();
        double initH    = initialBounds.getHeight();

        if (node0 instanceof ICroppableNode && initialFullBounds != null && initialCropInsets != null)
        {
            double newW;
            double newH;
            switch (activeDirection)
            {
                case SE: newW = mouseX - initMinX; newH = mouseY - initMinY; break;
                case NW: newW = initMaxX - mouseX; newH = initMaxY - mouseY; break;
                case NE: newW = mouseX - initMinX; newH = initMaxY - mouseY; break;
                case SW: newW = initMaxX - mouseX; newH = mouseY  - initMinY; break;
                case N:  newW = initW;             newH = initMaxY - mouseY; break;
                case S:  newW = initW;             newH = mouseY  - initMinY; break;
                case E:  newW = mouseX - initMinX; newH = initH;             break;
                case W:  newW = initMaxX - mouseX; newH = initH;             break;
                default: return;
            }
            newW = Math.max(newW, MIN_SIZE);
            newH = Math.max(newH, MIN_SIZE);
            // newW/newH are the desired *visible* dimensions. The whole image and its crop
            // insets are scaled by one factor, so the visible part keeps its ratio: the
            // dragged corner reaches the farthest of the mouse coordinates.
            double scale = getUniformScale(newW / initW, newH / initH);
            scale = Math.max(scale, MIN_SIZE / Math.min(initW, initH));

            double newFullW = initialFullBounds.getWidth()  * scale;
            double newFullH = initialFullBounds.getHeight() * scale;

            // The node may still adjust its size (ratio kept), so read back the actual one
            node0.setPreferredSize(new Rectangle2D.Double(0, 0, newFullW, newFullH));
            Rectangle2D actualFullBounds = ((ICroppableNode) node0).getUncroppedBounds();
            double actualFullW = actualFullBounds.getWidth();
            double actualFullH = actualFullBounds.getHeight();

            double actualScaleX = actualFullW / initialFullBounds.getWidth();
            double actualScaleY = actualFullH / initialFullBounds.getHeight();

            double newCropL = initialCropInsets.getLeft()   * actualScaleX;
            double newCropR = initialCropInsets.getRight()  * actualScaleX;
            double newCropT = initialCropInsets.getTop()    * actualScaleY;
            double newCropB = initialCropInsets.getBottom() * actualScaleY;
            ((ICroppableNode) node0).setCropInsets(new CropInsets(newCropT, newCropL, newCropB, newCropR));

            // The corner opposite to the dragged one keeps its position
            double newVisW = actualFullW - newCropL - newCropR;
            double newVisH = actualFullH - newCropT - newCropB;
            double newVisMinX = isWestSide(activeDirection) ? initMaxX - newVisW : initMinX;
            double newVisMinY = isNorthSide(activeDirection) ? initMaxY - newVisH : initMinY;
            if (node0 instanceof INode)
            {
                ((INode) node0).setLocation(new Point2D.Double(newVisMinX - newCropL, newVisMinY - newCropT));
            }
        }
        else
        {
            applyResize(node0, mouseX, mouseY, isXExact, isYExact, isFromCenter);
            if ((correctionX != null || correctionY != null) && !isReached(node0, mouseX, mouseY, correctionX != null, correctionY != null, isFromCenter))
            {
                // The node rounds its size itself (on the grid): the magnets can't place its edges, the grid does
                result = null;
                applyResize(node0, onGrid.getX(), onGrid.getY(), false, false, isFromCenter);
            }
            if (result != null && node0 instanceof INode)
            {
                this.magnets.showMargins(result, (INode) node0);
            }
        }
        boolean isShownChanged = (result != null && !result.isEmpty()) || (this.magnetResult != null && !this.magnetResult.isEmpty());
        this.magnetResult = result;
        if (isShownChanged)
        {
            editorPart.getSwingComponent().invalidate();
        }
        isResizing = true;
        editorPart.getSwingComponent().setCursor(
                Cursor.getPredefinedCursor(getCursorType(activeDirection)));
        editorPart.getSwingComponent().repaint();
    }

    @Override
    public void onMouseReleased(MouseEvent event)
    {
        isResizing = false;
        isReadyForResizing = false;
        activeDirection = null;
        initialBounds = null;
        initialFullBounds = null;
        initialCropInsets = null;
        initialLocation = null;
        lastMouseOnGrid = null;
        wasFromCenter = false;
        if (this.magnetResult != null && !this.magnetResult.isEmpty())
        {
            editorPart.getSwingComponent().repaint();
        }
        magnets = null;
        magnetNode = null;
        magnetResult = null;
        DragSelectedBehavior.unlock();
    }

    /**
     * Draws the handle under the mouse, or the one being dragged, larger, over the handles drawn by SelectByClickBehavior
     */
    @Override
    public void onPaint(Graphics2D g2)
    {
        if (this.magnetResult != null)
        {
            this.magnetResult.draw(g2, editorPart.getZoomFactor());
        }
        ResizeDirection direction = this.isReadyForResizing ? this.activeDirection : this.hoveredDirection;
        List<IResizableNode> nodes = selectedResizableNodes();
        if (direction == null || nodes.size() != 1)
        {
            return;
        }
        Rectangle2D zone = nodes.get(0).getResizableDragPoints().get(direction);
        if (zone != null)
        {
            GrabberUtils.drawResizeHandle(g2, new Point2D.Double(zone.getCenterX(), zone.getCenterY()), editorPart.getZoomFactor(), true);
        }
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private void setHoveredDirection(ResizeDirection direction)
    {
        if (direction == this.hoveredDirection)
        {
            return;
        }
        this.hoveredDirection = direction;
        editorPart.getSwingComponent().invalidate();
        editorPart.getSwingComponent().repaint();
    }

    private List<IResizableNode> selectedResizableNodes()
    {
        return this.selectionHandler.getSelectedElements().stream()
                .filter(e -> e instanceof IResizableNode)
                .map(n -> (IResizableNode) n)
                .toList();
    }

    /**
     * Returns the bounds to use as the resize baseline.
     * For croppable nodes the visible (cropped) bounds are used so that the
     * resize drag anchors match where the corner handles are actually drawn.
     */
    private static Rectangle2D effectiveBoundsForResize(IResizableNode node)
    {
        return node.getBounds();
    }

    /**
     * @return the single scale of a node that keeps its ratio: from a corner, the larger of both, so the dragged corner reaches
     *         the farthest mouse coordinate; from a side, the one across that side
     */
    private double getUniformScale(double scaleX, double scaleY)
    {
        switch (activeDirection)
        {
            case E: case W: return scaleX;
            case N: case S: return scaleY;
            default: return Math.max(scaleX, scaleY);
        }
    }

    private boolean isWestSide(ResizeDirection direction)
    {
        return direction == ResizeDirection.NW || direction == ResizeDirection.W || direction == ResizeDirection.SW;
    }

    private int getCursorType(ResizeDirection direction)
    {
        return switch (direction)
        {
            case NW -> Cursor.NW_RESIZE_CURSOR;
            case N -> Cursor.N_RESIZE_CURSOR;
            case NE -> Cursor.NE_RESIZE_CURSOR;
            case W -> Cursor.W_RESIZE_CURSOR;
            case E -> Cursor.E_RESIZE_CURSOR;
            case SW -> Cursor.SW_RESIZE_CURSOR;
            case S -> Cursor.S_RESIZE_CURSOR;
            case SE -> Cursor.SE_RESIZE_CURSOR;
        };
    }

    private boolean isNorthSide(ResizeDirection direction)
    {
        return direction == ResizeDirection.NW || direction == ResizeDirection.N || direction == ResizeDirection.NE;
    }

    /**
     * A node on the graph, neither turned nor cropped nor with pins, may leave the grid to be aligned on the other nodes, if the
     * graph allows it (magnets of NodeMagnets, found at the press)
     */
    private void prepareMagnets(IResizableNode node)
    {
        this.magnets = null;
        this.magnetNode = null;
        this.magnetResult = null;
        if (!(node instanceof INode) || node instanceof ICroppableNode)
        {
            return;
        }
        INode aNode = (INode) node;
        boolean isTurned = aNode instanceof IRotatableNode && ((IRotatableNode) aNode).getRotationDegrees() != 0;
        if (aNode.getParent() != null || isTurned || !aNode.getConnectionPins().isEmpty())
        {
            return;
        }
        // Found at the first step of the drag (see onMouseDragged): a press on a handle that doesn't drag costs nothing
        this.magnetNode = aNode;
    }

    /**
     * Gives the node the frame the mouse asks: the dragged edges where the mouse is, the opposite ones staying, or moving the
     * other way from the center. Along an axis placed by the grid, a node keeping its ratio gets a size on the grid, as before.
     */
    private void applyResize(IResizableNode node, double mouseX, double mouseY, boolean isXExact, boolean isYExact, boolean isFromCenter)
    {
        double initW = initialBounds.getWidth();
        double initH = initialBounds.getHeight();
        double centerX = initialBounds.getCenterX();
        double centerY = initialBounds.getCenterY();
        double newW = initW;
        double newH = initH;
        if (isXMoving())
        {
            newW = isFromCenter ? 2 * Math.abs(mouseX - centerX)
                    : (isWestSide(activeDirection) ? initialBounds.getMaxX() - mouseX : mouseX - initialBounds.getMinX());
        }
        if (isYMoving())
        {
            newH = isFromCenter ? 2 * Math.abs(mouseY - centerY)
                    : (isNorthSide(activeDirection) ? initialBounds.getMaxY() - mouseY : mouseY - initialBounds.getMinY());
        }
        newW = Math.max(newW, MIN_SIZE);
        newH = Math.max(newH, MIN_SIZE);
        if (node.isRatioKept(activeDirection))
        {
            // From the opposite corner, as far as the farthest mouse coordinate
            double scale = Math.max(getUniformScale(newW / initW, newH / initH), MIN_SIZE / Math.min(initW, initH));
            newW = initW * scale;
            newH = initH * scale;
            if (!isXExact && !isYExact && !isFromCenter)
            {
                newW = floorToGrid(newW, editorPart.getGrid().getSnappingWidth());
                newH = floorToGrid(newH, editorPart.getGrid().getSnappingHeight());
            }
        }
        double minX = isFromCenter ? centerX - newW / 2 : (isWestSide(activeDirection) ? initialBounds.getMaxX() - newW : initialBounds.getMinX());
        double minY = isFromCenter ? centerY - newH / 2 : (isNorthSide(activeDirection) ? initialBounds.getMaxY() - newH : initialBounds.getMinY());
        if (node instanceof INode && initialLocation != null)
        {
            ((INode) node).setLocation(new Point2D.Double(initialLocation.getX() + minX - initialBounds.getMinX(),
                    initialLocation.getY() + minY - initialBounds.getMinY()));
        }
        node.setPreferredSize(new Rectangle2D.Double(0, 0, newW, newH));
    }

    /**
     * @return true if the dragged edges held by a magnet are where the mouse put them: false for a node that rounds its size itself
     */
    private boolean isReached(IResizableNode node, double mouseX, double mouseY, boolean isXHeld, boolean isYHeld, boolean isFromCenter)
    {
        Rectangle2D bounds = node.getBounds();
        if (isXHeld)
        {
            double wanted = isFromCenter ? 2 * Math.abs(mouseX - initialBounds.getCenterX()) : mouseX;
            double actual = isFromCenter ? bounds.getWidth() : (isWestSide(activeDirection) ? bounds.getMinX() : bounds.getMaxX());
            if (Math.abs(wanted - actual) > 0.5)
            {
                return false;
            }
        }
        if (isYHeld)
        {
            double wanted = isFromCenter ? 2 * Math.abs(mouseY - initialBounds.getCenterY()) : mouseY;
            double actual = isFromCenter ? bounds.getHeight() : (isNorthSide(activeDirection) ? bounds.getMinY() : bounds.getMaxY());
            if (Math.abs(wanted - actual) > 0.5)
            {
                return false;
            }
        }
        return true;
    }

    /**
     * @return what stays while resizing: the edges opposite to the dragged ones, or the center
     */
    private Point2D getReference(boolean isFromCenter)
    {
        if (isFromCenter)
        {
            return new Point2D.Double(initialBounds.getCenterX(), initialBounds.getCenterY());
        }
        return new Point2D.Double(isWestSide(activeDirection) ? initialBounds.getMaxX() : initialBounds.getMinX(),
                isNorthSide(activeDirection) ? initialBounds.getMaxY() : initialBounds.getMinY());
    }

    private boolean isXMoving()
    {
        return activeDirection != ResizeDirection.N && activeDirection != ResizeDirection.S;
    }

    private boolean isYMoving()
    {
        return activeDirection != ResizeDirection.E && activeDirection != ResizeDirection.W;
    }

    private double floorToGrid(double size, double step)
    {
        return step > 0 ? Math.max(Math.floor(size / step + 1e-9) * step, MIN_SIZE) : size;
    }

    // -------------------------------------------------------------------------
    // Fields
    // -------------------------------------------------------------------------

    private final IEditorPartSelectionHandler selectionHandler;
    private final IEditorPart                 editorPart;

    private boolean         isReadyForResizing = false;
    private boolean         isResizing         = false;

    /** Which of the eight handles is currently being dragged. */
    private ResizeDirection activeDirection    = null;

    /** Node bounds captured at the start of the drag gesture. */
    private Rectangle2D     initialBounds      = null;

    /** Full (uncropped) node bounds captured at drag start, for ICroppableNode. */
    private Rectangle2D     initialFullBounds  = null;

    /** Crop insets captured at drag start, for ICroppableNode. */
    private CropInsets      initialCropInsets  = null;

    /** Node location captured at the start of the drag gesture. */
    private Point2D         initialLocation    = null;

    /** The handle under the mouse, drawn larger, or null */
    private ResizeDirection hoveredDirection   = null;

    /** Mouse location on the grid at the last resize of the gesture, so the next one waits for another grid point. */
    private Point2D         lastMouseOnGrid    = null;

    /** True if the last step resized from the center (Ctrl) */
    private boolean         wasFromCenter      = false;

    /** Magnets of the current resize, null when the grid alone places the dragged edges (see {@link #prepareMagnets}) */
    private NodeMagnets     magnets            = null;

    /** The node resized with magnets, which are found at the first step of the drag; null without magnets */
    private INode magnetNode = null;

    /** What the magnets found at the last step, drawn until the release */
    private NodeMagnets.Result magnetResult    = null;
}