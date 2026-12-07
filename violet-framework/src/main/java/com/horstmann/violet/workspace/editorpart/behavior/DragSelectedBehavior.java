package com.horstmann.violet.workspace.editorpart.behavior;

import com.horstmann.violet.product.diagram.abstracts.edge.SegmentedLineEdge;
import com.horstmann.violet.product.diagram.abstracts.edge.MovedSegments;
import java.util.Map;
import java.awt.Cursor;
import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.IGridSticker;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.edge.ITransitionPoint;
import com.horstmann.violet.product.diagram.abstracts.node.IContainingNode;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.workspace.editorpart.EditorPart;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.IEditorPartSelectionHandler;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

public class DragSelectedBehavior extends AbstractEditorPartBehavior {

    public DragSelectedBehavior(IEditorPart editorPart, IGraphToolsBar graphToolsBar) {
        this.editorPart = editorPart;
        this.graph = editorPart.getGraph();
        this.selectionHandler = editorPart.getSelectionHandler();
    }

    @Override
    public void onMousePressed(MouseEvent event) {
        if (event.getClickCount() > 1) {
            return;
        }
        if (event.getButton() != MouseEvent.BUTTON1) {
            return;
        }
        if (BehaviorUtils.isCursorOnResizePoint(editorPart, event)) {
        	return;
        }
        if (BehaviorUtils.isCursorOnCropPoint(editorPart, event)) {
        	return;
        }
        
        GraphTool selectedTool = this.selectionHandler.getSelectedTool();
        if (IEdge.class.isInstance(selectedTool.getNodeOrEdge())) {
            return;
        }
        boolean isContainerTool = AddContainerByFrameBehavior.isContainerTool(selectedTool);
        if (isContainerTool && !BehaviorUtils.isCursorOnSelectedNode(editorPart, event)) {
            return; // the container tool draws a frame instead (see AddContainerByFrameBehavior)
        }
        final Point2D mousePoint = editorPart.toGraphPoint(event.getPoint());
        if (isMouseOnNode(mousePoint)) {
            if (!isContainerTool) {
                // With the container tool, the press is on the selection (maybe upon a node inside a selected container),
                // which is dragged as it is
                changeSelectedElementIfNeeded(mousePoint);
            }
            this.draggedNodes = getNodesToDrag();
            this.draggedTransitionPoints = BehaviorUtils.getTransitionPointsToMove(this.graph, this.draggedNodes,
                    this.selectionHandler.getSelectedElements());
            this.wantedLocations.clear();
            rememberPlacesAtPress();
            prepareMagnets(mousePoint);
            this.isReadyForDragging = true;
            this.newParentOnDrop = null;
            this.lastMousePoint = mousePoint;
            this.initialCursor = this.editorPart.getSwingComponent().getCursor();
            this.editorPart.getSwingComponent().setCursor(this.dragCursor);
        }
    }

    private boolean isMouseOnNode(Point2D mouseLocation) {
        if (isLocked) {
            return false;
        }
        INode node = this.graph.findNode(mouseLocation);
        if (node == null) {
            return false;
        }
        return true;
    }

    @Override
    public void onMouseDragged(MouseEvent event) {
        if (!isReadyForDragging) {
            return;
        }
        Point2D mousePoint = editorPart.toGraphPoint(event.getPoint());
        // TODO :
        // behaviorManager.fireOnElementsDragged(selectionHandler.getSelectedNodes(),
        // selectionHandler.getSelectedEdges());
        List<INode> selectedNodes = this.draggedNodes;
        if (selectedNodes.isEmpty()) {
        	return;
        }
        if (this.pressPoint != null) {
            dragWithMagnets(mousePoint, event.isAltDown());
            return;
        }

        double dx = mousePoint.getX() - lastMousePoint.getX();
        double dy = mousePoint.getY() - lastMousePoint.getY();

        // Nodes stay in the positive coordinates of their parent; the diagram itself extends in all directions
        dx = Math.max(dx, BehaviorUtils.getMinMoveX(selectedNodes));
        dy = Math.max(dy, BehaviorUtils.getMinMoveY(selectedNodes));

        Map<SegmentedLineEdge, Point2D> adaptedEdges = BehaviorUtils.getAdaptedEdgesToMove(this.graph, selectedNodes);
        boolean isAtLeastOneNodeMoved = false;
        IGridSticker gridSticker = graph.getGridSticker();
        for (INode n : selectedNodes) {
            if (selectedNodes.contains(n.getParent())) continue; // parents are responsible for translating their
            // children
            // A child may be kept elsewhere than asked by its parent (e.g. off its siblings): it follows the mouse again later
            Point2D currentNodeLocation = this.wantedLocations.getOrDefault(n, n.getLocation());
            Point2D futureNodeLocation = new Point2D.Double(currentNodeLocation.getX() + dx, currentNodeLocation.getY() + dy);
            Point2D fixedFutureNodeLocation = gridSticker.snap(futureNodeLocation);
            if (!currentNodeLocation.equals(fixedFutureNodeLocation)) {
                n.setLocation(fixedFutureNodeLocation);
                if (n.getParent() != null) {
                    this.wantedLocations.put(n, fixedFutureNodeLocation);
                }
                isAtLeastOneNodeMoved = true;
            }
        }

        BehaviorUtils.followNodes(adaptedEdges);

        // Transition points of the edges between dragged nodes, and the selected ones (lasso), move with them
        for (ITransitionPoint aTransitionPoint : this.draggedTransitionPoints) {
            Point2D p = gridSticker.snap(new Point2D.Double(aTransitionPoint.getX() + dx, aTransitionPoint.getY() + dy));
            if (p.getX() != aTransitionPoint.getX() || p.getY() != aTransitionPoint.getY()) {
                aTransitionPoint.setX(p.getX());
                aTransitionPoint.setY(p.getY());
                isAtLeastOneNodeMoved = true;
            }
        }

        updateNewParentOnDrop(mousePoint);

        // Save mouse location for next dragging sequence
        if (isAtLeastOneNodeMoved) {
            // The editor may then draw the rest of the diagram once, not at each step
            this.editorPart.startMoving(selectedNodes, Collections.<IEdge> emptyList());
            Point2D snappedMousePoint = gridSticker.snap(mousePoint);
            if (!snappedMousePoint.equals(lastMousePoint)) {
                editorPart.getSwingComponent().invalidate();
                editorPart.getSwingComponent().repaint();
            }
            lastMousePoint = snappedMousePoint;
        }
    }

    @Override
    public void onMouseReleased(MouseEvent event) {
        if (this.newParentOnDrop != null) {
            // Undone by UndoRedoOnDragBehavior, which runs after this behavior
            BehaviorUtils.moveIntoNewParent(this.graph, this.draggedNodes.get(0), this.newParentOnDrop);
            this.newParentOnDrop = null;
            editorPart.getSwingComponent().invalidate();
            editorPart.getSwingComponent().repaint();
        }
    	if (this.editorPart.getSwingComponent().getCursor().equals(this.dragCursor)) {
    		this.editorPart.getSwingComponent().setCursor(this.initialCursor);
    	}
        if (this.magnetResult != null && !this.magnetResult.isEmpty()) {
            editorPart.getSwingComponent().repaint();
        }
        this.magnets = null;
        this.magnetResult = null;
        this.pressPoint = null;
        this.initialLocations.clear();
        this.initialTransitionPoints.clear();
        this.gridReferenceNode = null;
        this.lastMousePoint = null;
        this.isReadyForDragging = false;
        this.initialCursor = null;
        this.draggedNodes = new ArrayList<>();
        this.wantedLocations.clear();
        this.draggedTransitionPoints = new ArrayList<>();
        this.locationsAtPress.clear();
        this.transitionPointsAtPress.clear();
        this.movedSegmentsAtPress.clear();
    }

    /**
     * @return true while nodes follow the mouse (between the press on a node and the release)
     */
    public boolean isDraggingNodes() {
        return this.isReadyForDragging && !this.draggedNodes.isEmpty();
    }

    /**
     * @return the nodes dragged now (the selection and the content of the selected grouping areas), empty if none
     */
    public List<INode> getDraggedNodes() {
        return Collections.unmodifiableList(this.draggedNodes);
    }

    /**
     * Puts the dragged nodes, the transition points and the dragged segments moved with them back where they were at the
     * press, and leaves the nodes where they were: the release that follows changes nothing (elements dropped onto a library,
     * see DragToLibraryBehavior). Nothing is recorded, as nothing changed.
     */
    public void cancelDrag() {
        if (!this.isReadyForDragging) {
            return;
        }
        this.locationsAtPress.forEach((node, location) -> node.setLocation(location));
        this.transitionPointsAtPress.forEach((point, place) -> {
            point.setX(place.getX());
            point.setY(place.getY());
        });
        this.movedSegmentsAtPress.forEach((edge, segments) -> edge.setMovedSegments(segments));
        this.newParentOnDrop = null;
        this.magnetResult = null;
        this.wantedLocations.clear();
        this.editorPart.getSwingComponent().invalidate();
        this.editorPart.getSwingComponent().repaint();
    }

    /**
     * Remembers where the dragged elements are at the press, for {@link #cancelDrag()}
     */
    private void rememberPlacesAtPress() {
        this.locationsAtPress.clear();
        for (INode aNode : this.draggedNodes) {
            this.locationsAtPress.put(aNode, aNode.getLocation());
        }
        this.transitionPointsAtPress.clear();
        for (ITransitionPoint aPoint : this.draggedTransitionPoints) {
            this.transitionPointsAtPress.put(aPoint, new Point2D.Double(aPoint.getX(), aPoint.getY()));
        }
        this.movedSegmentsAtPress.clear();
        for (SegmentedLineEdge anEdge : BehaviorUtils.getAdaptedEdgesToMove(this.graph, this.draggedNodes).keySet()) {
            this.movedSegmentsAtPress.put(anEdge, anEdge.getMovedSegments());
        }
    }

    /**
     * A node dragged alone may move into another node, if the graph says so ({@link IGraph#findNewParentOnDrop}): that node is
     * outlined until the release.
     */
    private void updateNewParentOnDrop(Point2D mousePoint) {
        INode newParent = null;
        if (this.draggedNodes.size() == 1) {
            INode draggedNode = this.draggedNodes.get(0);
            newParent = this.graph.findNewParentOnDrop(draggedNode, mousePoint);
            newParent = (newParent == draggedNode.getParent()) ? null : newParent;
        }
        if (newParent != this.newParentOnDrop) {
            this.newParentOnDrop = newParent;
            editorPart.getSwingComponent().repaint();
        }
    }

    /**
     * Nodes dragged on the graph (none inside a node that stays) may leave the grid to be aligned on the other nodes, if the
     * graph allows it: their locations are then computed from those of the press, with the magnets (NodeMagnets) found then
     */
    private void prepareMagnets(Point2D mousePoint) {
        this.magnets = null;
        this.magnetResult = null;
        this.initialLocations.clear();
        this.initialBounds.clear();
        this.initialTransitionPoints.clear();
        if (this.draggedNodes.isEmpty()) {
            return;
        }
        for (INode aNode : this.draggedNodes) {
            if (aNode.getParent() != null && !this.draggedNodes.contains(aNode.getParent())) {
                return; // a node moving inside its parent: the grid as before
            }
            if (!aNode.getConnectionPins().isEmpty()) {
                return; // pins stay on the grid, so that the wires between components stay straight
            }
        }
        for (INode aNode : this.draggedNodes) {
            Point2D location = aNode.getLocation();
            this.initialLocations.put(aNode, new Point2D.Double(location.getX(), location.getY()));
            this.initialBounds.put(aNode, BehaviorUtils.getBoundsOnGraph(aNode));
        }
        for (ITransitionPoint aTransitionPoint : this.draggedTransitionPoints) {
            this.initialTransitionPoints.put(aTransitionPoint, new Point2D.Double(aTransitionPoint.getX(), aTransitionPoint.getY()));
        }
        this.gridReferenceNode = findGridReferenceNode();
        // The magnets themselves are found at the first step of a drag (see dragWithMagnets): a click selects without them
        this.pressPoint = mousePoint;
    }

    /**
     * @return the dragged node the grid places, the others following it by the same move: the largest container carrying
     *         the others, else the largest node (the frame of what is dragged)
     */
    private INode findGridReferenceNode() {
        INode reference = null;
        double referenceArea = -1;
        boolean isReferenceContaining = false;
        for (INode aNode : this.draggedNodes) {
            if (this.draggedNodes.contains(aNode.getParent())) {
                continue; // carried by its parent
            }
            Rectangle2D bounds = this.initialBounds.get(aNode);
            double area = bounds.getWidth() * bounds.getHeight();
            boolean isContaining = IContainingNode.isContaining(aNode);
            if (reference == null || (isContaining && !isReferenceContaining)
                    || (isContaining == isReferenceContaining && area > referenceArea)) {
                reference = aNode;
                referenceArea = area;
                isReferenceContaining = isContaining;
            }
        }
        return reference;
    }

    /**
     * Moves the dragged nodes by the move of the mouse since the press: along an axis where a magnet attracts them, exactly
     * there (off the grid if need be), else each node on the grid. With Alt, neither magnet nor grid (as in draw.io and
     * PowerPoint).
     */
    private void dragWithMagnets(Point2D mousePoint, boolean isFree) {
        if (this.magnets == null) {
            // From the nodes as they are at the press: nothing has moved yet
            this.magnets = new NodeMagnets(this.graph, this.draggedNodes);
        }
        double dx = mousePoint.getX() - this.pressPoint.getX();
        double dy = mousePoint.getY() - this.pressPoint.getY();
        NodeMagnets.Result result = isFree ? null
                : this.magnets.find(dx, dy, NodeMagnets.ATTRACTION_PIXELS / this.editorPart.getZoomFactor());
        Double correctionX = result != null ? result.getCorrectionX() : null;
        Double correctionY = result != null ? result.getCorrectionY() : null;
        boolean isAtLeastOneNodeMoved = placeDraggedElements(dx, dy, correctionX, correctionY, isFree);
        boolean isXReached = correctionX == null || isReached(true, dx + correctionX);
        boolean isYReached = correctionY == null || isReached(false, dy + correctionY);
        if (!isXReached || !isYReached) {
            // a node placing itself (a lifeline keeps its bounds on the grid): the grid on that axis, no magnet shown
            isAtLeastOneNodeMoved |= placeDraggedElements(dx, dy, isXReached ? correctionX : null,
                    isYReached ? correctionY : null, isFree);
            result = null;
        }
        INode formerParentOnDrop = this.newParentOnDrop;
        updateNewParentOnDrop(mousePoint);
        List<INode> topNodes = this.draggedNodes.stream().filter(n -> !this.draggedNodes.contains(n.getParent())).toList();
        if (result != null && topNodes.size() == 1) {
            this.magnets.showMargins(result, topNodes.get(0));
        }
        NodeMagnets.Result formerResult = this.magnetResult;
        boolean isShownChanged = !NodeMagnets.Result.isSameDrawing(result, formerResult);
        this.magnetResult = result;
        if (isAtLeastOneNodeMoved || isShownChanged) {
            // The rest of the diagram is drawn once (layers), also when only the magnets shown change
            this.editorPart.startMoving(this.draggedNodes, Collections.<IEdge> emptyList());
        }
        if (isAtLeastOneNodeMoved && this.editorPart instanceof EditorPart) {
            // Only where the moving elements were and are, with the magnets and the target of a drop
            double zoom = this.editorPart.getZoomFactor();
            ((EditorPart) this.editorPart).repaintMovingElements(formerResult != null ? formerResult.getDrawnBounds(zoom) : null,
                    result != null ? result.getDrawnBounds(zoom) : null, getBoundsOnGraph(formerParentOnDrop),
                    getBoundsOnGraph(this.newParentOnDrop));
        }
        else if (isAtLeastOneNodeMoved) {
            editorPart.getSwingComponent().invalidate();
            editorPart.getSwingComponent().repaint();
        }
        else if (isShownChanged) {
            // Nothing moved: only where the magnets were and are shown (each mouse move used to paint the whole view again)
            repaintMagnets(formerResult, result);
        }
        if (!isAtLeastOneNodeMoved && formerParentOnDrop == this.newParentOnDrop && this.editorPart instanceof EditorPart) {
            // Nothing changed in the graph: its geometry measured before this step still serves (routes of the edges)
            ((EditorPart) this.editorPart).markDragStepUnchanged();
        }
    }

    /**
     * @return the bounds of a node on the graph, null for none
     */
    private static Rectangle2D getBoundsOnGraph(INode node) {
        return node != null ? BehaviorUtils.getBoundsOnGraph(node) : null;
    }

    /**
     * Repaints the part of the view where these magnets are drawn
     */
    private void repaintMagnets(NodeMagnets.Result former, NodeMagnets.Result current) {
        double zoom = this.editorPart.getZoomFactor();
        Rectangle2D area = null;
        for (NodeMagnets.Result aResult : new NodeMagnets.Result[] { former, current }) {
            Rectangle2D bounds = aResult != null ? aResult.getDrawnBounds(zoom) : null;
            if (bounds != null) {
                if (area == null) {
                    area = bounds;
                } else {
                    area.add(bounds);
                }
            }
        }
        if (area == null) {
            return;
        }
        // paintComponent paints nothing while the component is valid
        editorPart.getSwingComponent().invalidate();
        Point2D topLeft = this.editorPart.toComponentPoint(new Point2D.Double(area.getMinX(), area.getMinY()));
        Point2D bottomRight = this.editorPart.toComponentPoint(new Point2D.Double(area.getMaxX(), area.getMaxY()));
        int x = (int) Math.floor(topLeft.getX()) - 2;
        int y = (int) Math.floor(topLeft.getY()) - 2;
        editorPart.getSwingComponent().repaint(x, y, (int) Math.ceil(bottomRight.getX()) - x + 4,
                (int) Math.ceil(bottomRight.getY()) - y + 4);
    }

    /**
     * Places the dragged nodes and transition points from where they were at the press
     *
     * @return true if one of them moved
     */
    private boolean placeDraggedElements(double dx, double dy, Double correctionX, Double correctionY, boolean isFree) {
        Map<SegmentedLineEdge, Point2D> adaptedEdges = BehaviorUtils.getAdaptedEdgesToMove(this.graph, this.draggedNodes);
        boolean isAtLeastOneNodeMoved = false;
        // One move for all: the grid places the reference node only, so the dragged elements keep their alignment (a text
        // centered in a grouping area by a magnet, off the grid, stays centered when the area is dragged)
        Point2D referenceInitial = this.initialLocations.get(this.gridReferenceNode);
        Point2D referenceMoved = getMovedPoint(referenceInitial, dx, dy, correctionX, correctionY, isFree);
        double shiftX = referenceMoved.getX() - referenceInitial.getX();
        double shiftY = referenceMoved.getY() - referenceInitial.getY();
        for (INode aNode : this.draggedNodes) {
            if (this.draggedNodes.contains(aNode.getParent())) {
                continue; // carried by its parent
            }
            Point2D initial = this.initialLocations.get(aNode);
            Point2D wanted = new Point2D.Double(initial.getX() + shiftX, initial.getY() + shiftY);
            if (!aNode.getLocation().equals(wanted)) {
                aNode.setLocation(wanted);
                isAtLeastOneNodeMoved = true;
            }
        }
        BehaviorUtils.followNodes(adaptedEdges);
        for (ITransitionPoint aTransitionPoint : this.draggedTransitionPoints) {
            Point2D initial = this.initialTransitionPoints.get(aTransitionPoint);
            Point2D p = new Point2D.Double(initial.getX() + shiftX, initial.getY() + shiftY);
            if (p.getX() != aTransitionPoint.getX() || p.getY() != aTransitionPoint.getY()) {
                aTransitionPoint.setX(p.getX());
                aTransitionPoint.setY(p.getY());
                isAtLeastOneNodeMoved = true;
            }
        }
        return isAtLeastOneNodeMoved;
    }

    /**
     * A magnet places the bounds of the dragged nodes, which must then have moved exactly by its shift. A node that places
     * itself (bounds put back on the grid, a coordinate forced: lifelines) doesn't: the grid then, as before the magnets.
     *
     * @param isX the axis to check
     * @param shift the move the magnet gave on that axis
     */
    private boolean isReached(boolean isX, double shift) {
        for (INode aNode : this.draggedNodes) {
            if (this.draggedNodes.contains(aNode.getParent())) {
                continue;
            }
            Rectangle2D initialBounds = this.initialBounds.get(aNode);
            Rectangle2D bounds = BehaviorUtils.getBoundsOnGraph(aNode);
            double moved = isX ? bounds.getMinX() - initialBounds.getMinX() : bounds.getMinY() - initialBounds.getMinY();
            if (Math.abs(moved - shift) > 0.5) {
                return false;
            }
        }
        return true;
    }

    private Point2D getMovedPoint(Point2D initial, double dx, double dy, Double correctionX, Double correctionY, boolean isFree) {
        double x = initial.getX() + dx;
        double y = initial.getY() + dy;
        if (isFree) {
            return new Point2D.Double(x, y);
        }
        Point2D onGrid = this.graph.getGridSticker().snap(new Point2D.Double(x, y));
        return new Point2D.Double(correctionX != null ? x + correctionX : onGrid.getX(),
                correctionY != null ? y + correctionY : onGrid.getY());
    }

    @Override
    public void onPaint(Graphics2D g2) {
        if (this.magnetResult != null) {
            this.magnetResult.draw(g2, this.editorPart.getZoomFactor());
        }
        if (this.newParentOnDrop == null) {
            return;
        }
        BehaviorUtils.drawDropTarget(g2, this.newParentOnDrop);
    }

    /**
     * Selected nodes plus the nodes located inside selected containers. Computed when
     * the drag starts so that a moving container doesn't catch nodes on its way.
     */
    private List<INode> getNodesToDrag() {
        Set<INode> nodesToDrag = new LinkedHashSet<>();
        List<INode> selectedNodes = this.selectionHandler.getSelectedElements().stream().filter(e -> INode.class.isInstance(e)).map(n -> (INode) n).toList();
        for (INode aNode : selectedNodes) {
            if (IContainingNode.isContaining(aNode)) {
                nodesToDrag.addAll(((IContainingNode) aNode).getContainedNodes());
            }
            nodesToDrag.add(aNode);
        }
        return new ArrayList<>(nodesToDrag);
    }

    private void changeSelectedElementIfNeeded(Point2D mouseLocation) {
        IEdge edge = this.graph.findEdge(mouseLocation);
        if (edge != null) {
            // We don't want to drag edges
            return;
        }
        INode node = this.graph.findNode(mouseLocation);
        if (node == null) {
            return;
        }
        List<INode> selectedNodes = this.selectionHandler.getSelectedElements().stream().filter(e -> INode.class.isInstance(e)).map(n -> (INode) n).toList();
        if (!selectedNodes.contains(node)) {
            this.selectionHandler.clearSelection();
            this.selectionHandler.addSelectedElement(node);
        }
    }


    public static void lock() {
        isLocked = true;
    }

    public static void unlock() {
        isLocked = false;
    }


    private IGraph graph;

    private Point2D lastMousePoint = null;

    private IEditorPartSelectionHandler selectionHandler;

    private IEditorPart editorPart;

    private boolean isReadyForDragging = false;

    private List<INode> draggedNodes = new ArrayList<>();

    /** Locations asked by the mouse for the dragged children, which may differ from where they are shown */
    private final Map<INode, Point2D> wantedLocations = new HashMap<>();

    /** Transition points moved with the dragged nodes, see {@link BehaviorUtils#getTransitionPointsToMove} */
    private List<ITransitionPoint> draggedTransitionPoints = new ArrayList<>();

    private Cursor initialCursor = null;

    /** Locations of the dragged nodes at the press, by identity, see {@link #cancelDrag()} */
    private final Map<INode, Point2D> locationsAtPress = new java.util.IdentityHashMap<>();

    /** Places of the dragged transition points at the press, by identity (their hash code follows their place) */
    private final Map<ITransitionPoint, Point2D> transitionPointsAtPress = new java.util.IdentityHashMap<>();

    /** Dragged segments, at the press, of the edges following the dragged nodes */
    private final Map<SegmentedLineEdge, MovedSegments> movedSegmentsAtPress = new java.util.IdentityHashMap<>();

    /** Magnets of the current drag, null when the grid alone places the nodes (see {@link #prepareMagnets}) */
    private NodeMagnets magnets = null;

    /** What the magnets found at the last step, drawn until the release */
    private NodeMagnets.Result magnetResult = null;

    /** Mouse point of the press, on the graph, when magnets are used */
    private Point2D pressPoint = null;

    /** Locations of the dragged nodes at the press, when magnets are used */
    private final Map<INode, Point2D> initialLocations = new HashMap<>();

    /** Initial places of the dragged transition points, by identity: their hash code follows their place */
    private final Map<ITransitionPoint, Point2D> initialTransitionPoints = new java.util.IdentityHashMap<>();

    /** Bounds on the graph of the dragged nodes at the press, to check that a magnet placed them */
    private final Map<INode, Rectangle2D> initialBounds = new HashMap<>();

    /** Dragged node placed by the grid (or a magnet), the others moving by the same shift, see {@link #findGridReferenceNode} */
    private INode gridReferenceNode = null;

    /** Node the dragged node moves into if released now, null if it stays where it is */
    private INode newParentOnDrop = null;

    private Cursor dragCursor = new Cursor(Cursor.HAND_CURSOR);


    private static volatile boolean isLocked = false;
}
