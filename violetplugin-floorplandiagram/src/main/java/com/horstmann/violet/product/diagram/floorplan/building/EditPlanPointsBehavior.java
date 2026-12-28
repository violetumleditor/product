package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.swing.JComponent;

import com.horstmann.violet.framework.util.GrabberUtils;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.ISelectable;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.AbstractNode;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.behavior.AbstractEditorPartBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.BehaviorUtils;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * Moves the ends of the element of a plan selected alone (wall, dimension) by their round handles, with the
 * selection tool: the walls joined at a corner follow it, so the building stays closed; the length is shown while dragging. A
 * rotation handle beside its middle (inside the building for a wall) turns it around its middle, by 15 degree steps of its
 * direction, any angle with Shift; the walls joined to its ends follow them. Also shows what is selected by its own drawing (the
 * outline of a slanting wall, the cut and leaves of a door), as the framework only frames boxes, and outlines the surface a
 * selected room measures.
 */
public class EditPlanPointsBehavior extends AbstractEditorPartBehavior
{
    public EditPlanPointsBehavior(IEditorPart editorPart, IGraphToolsBar graphToolsBar)
    {
        this.editorPart = editorPart;
        this.graphToolsBar = graphToolsBar;
    }

    private boolean isSelectionTool()
    {
        GraphTool tool = this.graphToolsBar.getSelectedTool();
        return tool == null || GraphTool.SELECTION_TOOL.equals(tool);
    }

    private TwoPointNode getSelectedNode()
    {
        List<ISelectable> selection = this.editorPart.getSelectionHandler().getSelectedElements();
        if (selection.size() != 1 || !(selection.get(0) instanceof TwoPointNode))
        {
            return null;
        }
        return (TwoPointNode) selection.get(0);
    }

    /**
     * @return 0 for the start handle, 1 for the end handle under the mouse, -1 for none
     */
    private int findHandle(TwoPointNode node, Point2D point)
    {
        double reach = HANDLE_PIXELS / this.editorPart.getZoomFactor();
        double toStart = node.getStartOnGraph().distance(point);
        double toEnd = node.getEndOnGraph().distance(point);
        if (Math.min(toStart, toEnd) > reach)
        {
            return -1;
        }
        return toStart <= toEnd ? 0 : 1;
    }

    /**
     * @return the center of the rotation handle of a node, on the graph: off the middle of its line, on the right of its way
     *         (inside the building for a wall), beyond its thickness
     */
    private Point2D getRotationHandle(TwoPointNode node)
    {
        Point2D start = node.getStartOnGraph();
        Point2D end = node.getEndOnGraph();
        double length = start.distance(end);
        double ux = length < 1e-9 ? 1 : (end.getX() - start.getX()) / length;
        double uy = length < 1e-9 ? 0 : (end.getY() - start.getY()) / length;
        double sign = 1;
        double away = 0;
        if (node instanceof WallNode)
        {
            WallNode wall = (WallNode) node;
            sign = wall.getInsideSign();
            double[] faces = wall.getFaceOffsets();
            away = sign > 0 ? faces[1] : -faces[0];
        }
        double distance = away + ROTATION_STEM_PIXELS / this.editorPart.getZoomFactor();
        Point2D middle = getMiddle(node);
        // Normal at the right of its way, y down
        return new Point2D.Double(middle.getX() - uy * sign * distance, middle.getY() + ux * sign * distance);
    }

    private Point2D getMiddle(TwoPointNode node)
    {
        Point2D start = node.getStartOnGraph();
        Point2D end = node.getEndOnGraph();
        return new Point2D.Double((start.getX() + end.getX()) / 2, (start.getY() + end.getY()) / 2);
    }

    private boolean isOnRotationHandle(TwoPointNode node, MouseEvent event)
    {
        Point2D handle = this.editorPart.toComponentPoint(getRotationHandle(node));
        return event.getPoint().distance(handle) <= ROTATION_HIT_PIXELS;
    }

    @Override
    public void onMouseMoved(MouseEvent event)
    {
        TwoPointNode node = isSelectionTool() ? getSelectedNode() : null;
        int handle = node == null ? -1 : findHandle(node, this.editorPart.toGraphPoint(event.getPoint()));
        boolean isOnRotation = handle < 0 && node != null && isOnRotationHandle(node, event);
        if (handle != this.hoveredHandle || isOnRotation != this.isRotationHovered)
        {
            this.hoveredHandle = handle;
            this.isRotationHovered = isOnRotation;
            repaint();
        }
        if (handle >= 0)
        {
            this.editorPart.getSwingComponent().setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
            event.consume();
        }
        else if (isOnRotation)
        {
            this.editorPart.getSwingComponent().setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            event.consume();
        }
    }

    @Override
    public void onMousePressed(MouseEvent event)
    {
        this.draggedNode = null;
        if (event.getButton() != MouseEvent.BUTTON1 || !isSelectionTool())
        {
            return;
        }
        TwoPointNode node = getSelectedNode();
        if (node == null)
        {
            return;
        }
        int handle = findHandle(node, this.editorPart.toGraphPoint(event.getPoint()));
        if (handle < 0)
        {
            if (isOnRotationHandle(node, event))
            {
                event.consume();
                startRotation(node, event);
            }
            return;
        }
        event.consume();
        this.draggedNode = node;
        this.draggedHandle = handle;
        rememberBefore(node);
    }

    /**
     * Remembers an element as it is at the press, and the walls linked to it, which follow it
     */
    private void rememberBefore(TwoPointNode node)
    {
        this.links = node instanceof WallNode ? new WallLinks(node.getGraph(), List.of((WallNode) node)) : null;
        this.changedNodes = this.links == null ? List.of(node) : new ArrayList<TwoPointNode>(this.links.getChangedWalls());
        this.statesBefore = PlanStateEdit.getStates(this.changedNodes);
    }

    /**
     * Places both ends of the element; the walls linked to it follow
     */
    private void moveEnds(TwoPointNode node, Point2D start, Point2D end)
    {
        if (this.links == null)
        {
            node.setEndsOnGraph(start, end);
            return;
        }
        this.links.moveEnds((WallNode) node, start, end);
        this.links.follow();
    }

    /**
     * Records the gesture as one undoable edit
     */
    private void recordGesture()
    {
        if (this.links != null)
        {
            this.links.settle();
        }
        PlanStateEdit edit = this.links == null ? new PlanStateEdit(this.changedNodes, this.statesBefore) : this.links.createEdit();
        if (edit.isChanging())
        {
            BehaviorUtils.recordUndoableEdit(this.editorPart, edit);
        }
    }

    /**
     * Remembers the node as it is at the press, and the walls joined to its ends, which follow them
     */
    private void startRotation(TwoPointNode node, MouseEvent event)
    {
        this.turnedNode = node;
        this.turnStart = node.getStartOnGraph();
        this.turnEnd = node.getEndOnGraph();
        this.turnCenter = getMiddle(node);
        this.pressAngle = getMouseAngle(event);
        this.directionBefore = Math.toDegrees(Math.atan2(this.turnEnd.getY() - this.turnStart.getY(),
                this.turnEnd.getX() - this.turnStart.getX()));
        rememberBefore(node);
        this.turnedDegrees = normalizeDirection(this.directionBefore);
    }

    /**
     * @return the direction from the center of the turned node to the mouse, in degrees, clockwise on screen
     */
    private double getMouseAngle(MouseEvent event)
    {
        Point2D mouse = this.editorPart.toGraphPoint(event.getPoint());
        return Math.toDegrees(Math.atan2(mouse.getY() - this.turnCenter.getY(), mouse.getX() - this.turnCenter.getX()));
    }

    /**
     * Turns the node from where it was at the press, so that no step adds its rounding to the next one
     */
    private void turn(MouseEvent event)
    {
        double direction = this.directionBefore + getMouseAngle(event) - this.pressAngle;
        if (!event.isShiftDown())
        {
            direction = Math.round(direction / ROTATION_STEP) * ROTATION_STEP;
        }
        double radians = Math.toRadians(direction);
        double half = this.turnStart.distance(this.turnEnd) / 2;
        Point2D newStart = new Point2D.Double(this.turnCenter.getX() - Math.cos(radians) * half,
                this.turnCenter.getY() - Math.sin(radians) * half);
        Point2D newEnd = new Point2D.Double(this.turnCenter.getX() + Math.cos(radians) * half,
                this.turnCenter.getY() + Math.sin(radians) * half);
        // Both ends at once, from where they were at the press: moved one after the other, a wall turned by 180 degrees had its
        // start put where its end was, then both ends moved together (user's report: the wall vanished)
        moveEnds(this.turnedNode, newStart, newEnd);
        this.turnedDegrees = normalizeDirection(direction);
    }

    /**
     * @return the direction of a line, from 0 included to 180 excluded: both ways are the same line
     */
    private double normalizeDirection(double degrees)
    {
        double value = degrees % 180;
        if (value < 0)
        {
            value += 180;
        }
        return Math.abs(value - 180) < 1e-6 ? 0 : value;
    }

    @Override
    public void onMouseDragged(MouseEvent event)
    {
        if (this.turnedNode != null)
        {
            event.consume();
            this.editorPart.startMoving(this.links == null ? new ArrayList<INode>(this.changedNodes) : this.links.getChangedNodes(), Collections.<IEdge> emptyList());
            turn(event);
            repaint();
            return;
        }
        if (this.draggedNode == null)
        {
            return;
        }
        event.consume();
        this.editorPart.startMoving(this.links == null ? new ArrayList<INode>(this.changedNodes) : this.links.getChangedNodes(), Collections.<IEdge> emptyList());
        Point2D other = this.draggedHandle == 0 ? this.draggedNode.getEndOnGraph() : this.draggedNode.getStartOnGraph();
        Point2D point = createSnapper().snap(this.editorPart.toGraphPoint(event.getPoint()), other, event.isAltDown());
        if (point.distance(other) < 1)
        {
            return;
        }
        moveEnds(this.draggedNode, this.draggedHandle == 0 ? point : other, this.draggedHandle == 0 ? other : point);
        repaint();
    }

    /**
     * @return what attracts the dragged end
     */
    private PlanSnapper createSnapper()
    {
        PlanSnapper snapper = new PlanSnapper(getGraph(), this.editorPart.getZoomFactor(), this.changedNodes);
        if (this.draggedNode instanceof WallNode)
        {
            snapper.setPlacedWall((WallNode) this.draggedNode, this.draggedHandle == 0);
        }
        return snapper;
    }

    @Override
    public void onMouseReleased(MouseEvent event)
    {
        if (this.turnedNode != null)
        {
            event.consume();
            recordGesture();
            this.turnedNode = null;
            repaint();
            return;
        }
        if (this.draggedNode == null)
        {
            return;
        }
        event.consume();
        recordGesture();
        this.draggedNode = null;
        repaint();
    }

    @Override
    public void onMouseClicked(MouseEvent event)
    {
        if ((this.hoveredHandle >= 0 || this.isRotationHovered) && getSelectedNode() != null)
        {
            event.consume();
        }
    }

    @Override
    public void onPaint(Graphics2D g2)
    {
        List<ISelectable> selection = this.editorPart.getSelectionHandler().getSelectedElements();
        for (ISelectable anElement : selection)
        {
            if (anElement instanceof RoomNode)
            {
                ((RoomNode) anElement).drawEnclosure(g2);
            }
            else if (anElement instanceof TwoPointNode || anElement instanceof OpeningNode || anElement instanceof RoofElementNode
                    || anElement instanceof PlacedNode)
            {
                drawSelectedShape(g2, ((AbstractNode) anElement).getShape());
            }
        }
        if (!isSelectionTool())
        {
            return;
        }
        TwoPointNode node = getSelectedNode();
        if (node == null)
        {
            return;
        }
        double zoom = this.editorPart.getZoomFactor();
        Point2D start = node.getStartOnGraph();
        Point2D end = node.getEndOnGraph();
        if (this.draggedNode != null)
        {
            PlanGuides guides = new PlanGuides();
            createSnapper().addGuides(guides, this.draggedHandle == 0 ? start : end,
                    this.draggedHandle == 0 ? end : start);
            guides.draw(g2, zoom);
        }
        GrabberUtils.drawTransitionPointHandle(g2, start, zoom, false, this.hoveredHandle == 0 || isDragging(0));
        GrabberUtils.drawTransitionPointHandle(g2, end, zoom, false, this.hoveredHandle == 1 || isDragging(1));
        if (node instanceof WallNode)
        {
            drawUnlinkedEnd(g2, (WallNode) node, true);
            drawUnlinkedEnd(g2, (WallNode) node, false);
        }
        PlanDrawing.drawLengthPill(g2, PlanDrawing.formatCentimeters(start.distance(end)), start, end,
                PlanDrawing.getVisiblePart(this.editorPart), zoom, false);
        Point2D handle = getRotationHandle(node);
        Point2D anchor = getMiddle(node);
        GrabberUtils.drawRotationHandle(g2, anchor, handle, zoom, this.isRotationHovered || this.turnedNode != null);
        if (this.turnedNode != null)
        {
            double gap = ROTATION_LABEL_GAP_PIXELS / zoom;
            double dx = handle.getX() - anchor.getX();
            double dy = handle.getY() - anchor.getY();
            double distance = Math.max(1e-9, Math.hypot(dx, dy));
            PlanDrawing.drawPill(g2, PlanDrawing.formatDegrees(this.turnedDegrees),
                    new Point2D.Double(handle.getX() + dx / distance * gap, handle.getY() + dy / distance * gap), zoom, false);
        }
    }

    /**
     * Rings the handle of an end the user unlinked from the walls it touches
     */
    private void drawUnlinkedEnd(Graphics2D g2, WallNode wall, boolean isStart)
    {
        if (!wall.isUnlinked(isStart))
        {
            return;
        }
        double zoom = this.editorPart.getZoomFactor();
        double radius = UNLINKED_RING_PIXELS / zoom;
        Point2D end = wall.getEnd(isStart);
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.setColor(UNLINKED_COLOR);
        g2.setStroke(new BasicStroke((float) (2 / zoom), BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10,
                new float[] { (float) (4 / zoom), (float) (3 / zoom) }, 0));
        g2.draw(new Ellipse2D.Double(end.getX() - radius, end.getY() - radius, 2 * radius, 2 * radius));
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    /**
     * Shows an element as selected by its own shape: lightly tinted, outlined in violet inside a halo, both of a constant width on
     * the screen
     */
    private void drawSelectedShape(Graphics2D g2, Shape shape)
    {
        if (shape == null)
        {
            return;
        }
        double zoom = this.editorPart.getZoomFactor();
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.setColor(SELECTION_FILL);
        g2.fill(shape);
        g2.setColor(SELECTION_HALO);
        g2.setStroke(new BasicStroke((float) (SELECTION_HALO_PIXELS / zoom), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(shape);
        g2.setColor(PlanDrawing.VIOLET);
        g2.setStroke(new BasicStroke((float) (SELECTION_LINE_PIXELS / zoom), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(shape);
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    private boolean isDragging(int handle)
    {
        return this.draggedNode != null && this.draggedHandle == handle;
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

    private int hoveredHandle = -1;

    private TwoPointNode draggedNode;

    private int draggedHandle;

    /** The walls linked to the element being changed, null when it isn't a wall */
    private WallLinks links;

    private List<TwoPointNode> changedNodes;

    private List<Object> statesBefore;

    /** True while the mouse is on the rotation handle */
    private boolean isRotationHovered;

    /** The node being turned by its rotation handle, null between two gestures */
    private TwoPointNode turnedNode;

    /** Its ends and middle at the press */
    private Point2D turnStart;

    private Point2D turnEnd;

    private Point2D turnCenter;

    /** Direction of the mouse at the press, and of the node, in degrees */
    private double pressAngle;

    private double directionBefore;

    /** Direction of the line being turned, from 0 to 180, shown in a pill */
    private double turnedDegrees;

    private static final double HANDLE_PIXELS = 10;

    /** Ring around the handle of an unlinked end */
    private static final double UNLINKED_RING_PIXELS = 11;

    private static final Color UNLINKED_COLOR = new Color(0xE0801A);

    /** Tint, halo and outline of a selected element */
    private static final Color SELECTION_FILL = new Color(PlanDrawing.VIOLET.getRed(), PlanDrawing.VIOLET.getGreen(),
            PlanDrawing.VIOLET.getBlue(), 45);

    private static final Color SELECTION_HALO = new Color(PlanDrawing.VIOLET.getRed(), PlanDrawing.VIOLET.getGreen(),
            PlanDrawing.VIOLET.getBlue(), 70);

    private static final double SELECTION_HALO_PIXELS = 7;

    private static final double SELECTION_LINE_PIXELS = 1.8;

    /** Distance on screen between the side of the node and the center of its rotation handle, in pixels */
    private static final double ROTATION_STEM_PIXELS = 26;

    /** Distance on screen from the center of the rotation handle at which it is grabbed, in pixels */
    private static final double ROTATION_HIT_PIXELS = 14;

    /** Distance on screen from the rotation handle to the angle shown while turning, in pixels */
    private static final double ROTATION_LABEL_GAP_PIXELS = 28;

    /** Step of the direction without Shift, in degrees */
    private static final double ROTATION_STEP = 15;
}
