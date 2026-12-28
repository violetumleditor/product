package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Cursor;
import java.awt.Graphics2D;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.event.HierarchyEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.swing.JComponent;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;
import javax.swing.undo.UndoableEdit;

import com.horstmann.violet.framework.util.KeyModifierUtil;
import com.horstmann.violet.product.diagram.abstracts.ISelectable;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.behavior.AbstractEditorPartBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.BehaviorUtils;
import com.horstmann.violet.framework.util.GrabberUtils;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBarListener;

/**
 * Moves, sizes and turns the stairs, terraces and balconies of a plan with the selection tool: dragged, they go along the facade or
 * against the walls (Alt: anywhere); selected alone, their round handles change their sizes and another one turns them, by 15 degree
 * steps, any angle with Shift. The steps leaving a terrace follow it. One undoable edit per gesture.
 */
public class EditPlacedBehavior extends AbstractEditorPartBehavior implements KeyEventDispatcher
{
    public EditPlacedBehavior(IEditorPart editorPart, IGraphToolsBar graphToolsBar)
    {
        this.editorPart = editorPart;
        this.graphToolsBar = graphToolsBar;
        graphToolsBar.addListener(new IGraphToolsBarListener()
        {
            @Override
            public void toolSelectionChanged(GraphTool selectedTool)
            {
                settle();
            }
        });
        JComponent component = editorPart.getSwingComponent();
        component.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0)
            {
                KeyboardFocusManager keyboard = KeyboardFocusManager.getCurrentKeyboardFocusManager();
                keyboard.removeKeyEventDispatcher(this);
                if (component.isShowing())
                {
                    keyboard.addKeyEventDispatcher(this);
                }
            }
        });
    }

    /**
     * The height of a level of the ground is typed as soon as it is laid or selected, whatever the tool
     */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event)
    {
        PlacedNode node = getSelectedNode();
        if (node == null || !node.isTypedIn() || this.pressed != null || !isInEditorWindow(event))
        {
            return false;
        }
        int code = event.getKeyCode();
        char c = event.getKeyChar();
        boolean isTyped = this.typedNode != null;
        if (event.getID() == KeyEvent.KEY_TYPED && !event.isControlDown() && !event.isMetaDown()
                && (Character.isDigit(c) || (c == '-' || c == '+') && this.typed.length() == 0 || (c == ',' || c == '.') && this.typed.indexOf(",") < 0))
        {
            if (!isTyped)
            {
                this.typedNode = node;
                this.stateBeforeTyping = node.getUndoState();
            }
            type(this.typed.append(c == '.' ? ',' : c).toString());
        }
        else if (isTyped && event.getID() == KeyEvent.KEY_PRESSED && code == KeyEvent.VK_BACK_SPACE)
        {
            this.typed.setLength(Math.max(0, this.typed.length() - 1));
            type(this.typed.toString());
        }
        else if (isTyped && event.getID() == KeyEvent.KEY_PRESSED && code == KeyEvent.VK_ESCAPE)
        {
            this.typedNode.setUndoState(this.stateBeforeTyping);
            endTyping();
        }
        else if (isTyped && event.getID() == KeyEvent.KEY_PRESSED && code == KeyEvent.VK_ENTER)
        {
            endTyping();
        }
        else if (isTyped && event.getID() == KeyEvent.KEY_PRESSED && !Character.isDigit(c) && "-+,.".indexOf(c) < 0 && code != KeyEvent.VK_SHIFT)
        {
            endTyping(); // the key does what it always does
            return false;
        }
        else
        {
            return false;
        }
        event.consume();
        return true;
    }

    private boolean isInEditorWindow(KeyEvent event)
    {
        java.awt.Component component = event.getComponent();
        java.awt.Window window = component == null || component instanceof java.awt.Window ? (java.awt.Window) component
                : SwingUtilities.getWindowAncestor(component);
        return window != null && window == SwingUtilities.getWindowAncestor(this.editorPart.getSwingComponent());
    }

    private void type(String text)
    {
        this.typedNode.setUndoState(this.stateBeforeTyping);
        this.typedNode.typeIn(text);
        repaint();
    }

    /**
     * What was typed is one undoable edit
     */
    private void endTyping()
    {
        if (this.typedNode == null)
        {
            return;
        }
        PlanStateEdit edit = new PlanStateEdit(List.of(this.typedNode), List.of(this.stateBeforeTyping));
        this.typedNode = null;
        this.typed.setLength(0);
        if (edit.isChanging())
        {
            BehaviorUtils.recordUndoableEdit(this.editorPart, edit);
        }
        repaint();
    }

    /**
     * What was following the mouse from the tools is dropped
     */
    private void settle()
    {
        for (INode aNode : this.editorPart.getGraph().getAllNodes())
        {
            if (aNode instanceof PlacedNode)
            {
                ((PlacedNode) aNode).setFollowingMouse(false);
            }
        }
    }

    private boolean isSelectionTool()
    {
        GraphTool tool = this.graphToolsBar.getSelectedTool();
        return tool == null || GraphTool.SELECTION_TOOL.equals(tool);
    }

    private PlacedNode getSelectedNode()
    {
        List<ISelectable> selection = this.editorPart.getSelectionHandler().getSelectedElements();
        boolean isAlone = selection.size() == 1 && selection.get(0) instanceof PlacedNode;
        return isAlone && ((PlacedNode) selection.get(0)).getGraph() instanceof PlanSheet ? (PlacedNode) selection.get(0) : null;
    }

    /**
     * @return the rank of the handle under the mouse, that of the last one plus one for the one turning it; -1 for none
     */
    private int findHandle(PlacedNode node, MouseEvent event)
    {
        List<PlacedNode.Handle> handles = node.getHandles();
        int found = -1;
        double nearest = HANDLE_PIXELS;
        for (int i = 0; i < handles.size(); i++)
        {
            double distance = this.editorPart.toComponentPoint(handles.get(i).point()).distance(event.getPoint());
            if (distance <= nearest && !node.isHiddenHandle(i))
            {
                nearest = distance;
                found = i;
            }
        }
        if (found < 0 && node.isTurnable() && this.editorPart.toComponentPoint(getRotationHandle(node)).distance(event.getPoint()) <= ROTATION_PIXELS)
        {
            return handles.size();
        }
        return found >= 0 ? found
                : node.findHiddenHandle(this.editorPart.toGraphPoint(event.getPoint()), LINE_PIXELS / this.editorPart.getZoomFactor());
    }

    /**
     * Off one of its corners, away from its other handles
     */
    private Point2D getRotationHandle(PlacedNode node)
    {
        return getCornerPoint(node, getRotationCorner(node), STEM_PIXELS / this.editorPart.getZoomFactor());
    }

    private Point2D getRotationAnchor(PlacedNode node)
    {
        return getCornerPoint(node, getRotationCorner(node), 0);
    }

    /**
     * @return the corner the rotation handle is tied to: whatever the way it is turned, the farthest from the top right of its bounds,
     *         where the pencil and the buttons below it stand; the same one as long as it is being turned
     */
    private int getRotationCorner(PlacedNode node)
    {
        if (isTurning())
        {
            return this.turnedCorner;
        }
        Rectangle2D bounds = node.getArea().getBounds2D();
        Point2D pencil = new Point2D.Double(bounds.getMaxX(), bounds.getMinY());
        int farthest = 0;
        for (int i = 1; i < 4; i++)
        {
            if (getCornerPoint(node, i, 0).distance(pencil) > getCornerPoint(node, farthest, 0).distance(pencil) + 0.5)
            {
                farthest = i;
            }
        }
        return farthest;
    }

    private Point2D getCornerPoint(PlacedNode node, int corner, double away)
    {
        Rectangle2D box = node.getOwnShape().getBounds2D();
        return node.toPlan(corner % 2 == 0 ? box.getMinX() - away : box.getMaxX() + away,
                corner < 2 ? box.getMaxY() + away : box.getMinY() - away);
    }

    @Override
    public void onMouseMoved(MouseEvent event)
    {
        PlacedNode node = isSelectionTool() ? getSelectedNode() : null;
        int handle = node == null ? -1 : findHandle(node, event);
        if (handle != this.hoveredHandle)
        {
            this.hoveredHandle = handle;
            repaint();
        }
        if (handle >= 0)
        {
            this.editorPart.getSwingComponent().setCursor(getCursor(node, handle));
            event.consume();
        }
    }

    private Cursor getCursor(PlacedNode node, int handle)
    {
        if (handle >= node.getHandles().size() || node.isAddingHandle(handle))
        {
            return Cursor.getPredefinedCursor(Cursor.HAND_CURSOR);
        }
        double degrees = (node.getHandles().get(handle).direction() % 180 + 180) % 180;
        int type = degrees < 22.5 || degrees > 157.5 ? Cursor.E_RESIZE_CURSOR
                : degrees < 67.5 ? Cursor.SE_RESIZE_CURSOR : degrees < 112.5 ? Cursor.N_RESIZE_CURSOR : Cursor.NE_RESIZE_CURSOR;
        return Cursor.getPredefinedCursor(type);
    }

    @Override
    public void onMousePressed(MouseEvent event)
    {
        this.pressed = null;
        this.isDragged = false;
        endTyping();
        if (isSelectionTool() && SwingUtilities.isRightMouseButton(event) && showMenu(event))
        {
            event.consume();
            return;
        }
        if (!isSelectionTool() || event.getButton() != MouseEvent.BUTTON1 || KeyModifierUtil.isCtrl(event))
        {
            return;
        }
        settle();
        PlacedNode selected = getSelectedNode();
        this.draggedHandle = selected == null ? -1 : findHandle(selected, event);
        this.pressPoint = this.editorPart.toGraphPoint(event.getPoint());
        if (this.draggedHandle >= 0)
        {
            event.consume();
            this.isHandleClick = true;
            start(selected);
            return;
        }
        this.isHandleClick = false;
        INode node = this.editorPart.getGraph().findNode(this.pressPoint);
        List<ISelectable> selection = this.editorPart.getSelectionHandler().getSelectedElements();
        if (!(node instanceof PlacedNode) || !(node.getGraph() instanceof PlanSheet) || event.getClickCount() > 1
                || selection.size() > 1 && selection.contains(node) || this.editorPart.getGraph().findEdge(this.pressPoint) != null)
        {
            return;
        }
        start((PlacedNode) node); // the press selects it, as any element
    }

    /**
     * @return false when nothing can be chosen there
     */
    private boolean showMenu(MouseEvent event)
    {
        Point2D point = this.editorPart.toGraphPoint(event.getPoint());
        INode node = this.editorPart.getGraph().findNode(point);
        List<PlacedNode.MenuChoice> choices = node instanceof PlacedNode
                ? ((PlacedNode) node).getMenuChoices(point, 2 * HANDLE_PIXELS / this.editorPart.getZoomFactor()) : List.of();
        if (choices.isEmpty())
        {
            return false;
        }
        this.editorPart.getSelectionHandler().setSelectedElement(node);
        JPopupMenu menu = new JPopupMenu();
        for (PlacedNode.MenuChoice aChoice : choices)
        {
            JMenuItem item = new JMenuItem(PlanDrawing.getString(aChoice.key()));
            item.addActionListener(e -> change((PlacedNode) node, aChoice.action()));
            menu.add(item);
        }
        menu.show(this.editorPart.getSwingComponent(), event.getX(), event.getY());
        repaint();
        return true;
    }

    private void change(PlacedNode node, Runnable change)
    {
        List<PlacedNode> changed = List.of(node);
        List<Object> before = PlanStateEdit.getStates(changed);
        change.run();
        PlanStateEdit edit = new PlanStateEdit(changed, before);
        if (edit.isChanging())
        {
            BehaviorUtils.recordUndoableEdit(this.editorPart, edit);
        }
        repaint();
    }

    private void start(PlacedNode node)
    {
        this.turnedCorner = getRotationCorner(node);
        this.pressed = node;
        this.centerBefore = node.getCenter();
        this.angleBefore = node.getAngle();
        this.wasOutside = node.isOutside();
        this.wasStanding = node.findBackFace() != null;
        this.followers.clear();
        this.changedNodes = new ArrayList<PlacedNode>();
        this.changedNodes.add(node);
        if (node instanceof PlatformNode)
        {
            for (StairsNode aStaircase : node.getLevel().getStairs())
            {
                if (((PlatformNode) node).getArea().contains(aStaircase.toPlan(0, -3)) && aStaircase.isOutside())
                {
                    this.followers.add(new Follower((PlatformNode) node, aStaircase)::follow);
                    this.changedNodes.add(aStaircase);
                }
            }
        }
        if (node instanceof PlotNode)
        {
            PlotFollowers followers = new PlotFollowers((PlotNode) node);
            this.followers.add(followers::follow);
            this.changedNodes.addAll(followers.getNodes());
        }
        this.statesBefore = PlanStateEdit.getStates(this.changedNodes);
    }

    /**
     * Steps standing against a side of a terrace: they stay there while it changes
     */
    private static final class Follower
    {
        Follower(PlatformNode platform, StairsNode staircase)
        {
            this.platform = platform;
            this.staircase = staircase;
            this.place = platform.toOwn(staircase.getAnchor());
            this.angle = staircase.getAngle() - platform.getAngle();
            this.isInFront = Math.abs(this.place.getY() - platform.getDepth()) < NEAR;
        }

        void follow()
        {
            double half = this.platform.getWidth() / 2.0;
            double room = Math.max(0, half - this.staircase.getWidth() / 2.0);
            double x = this.isInFront ? Math.max(-room, Math.min(room, this.place.getX())) : Math.signum(this.place.getX()) * half;
            double y = this.isInFront ? this.platform.getDepth() : Math.min(this.platform.getDepth(), this.place.getY());
            this.staircase.setAngle(this.platform.getAngle() + this.angle);
            this.staircase.layAt(this.platform.toPlan(x, y));
        }

        private final PlatformNode platform;

        private final StairsNode staircase;

        private final Point2D place;

        private final double angle;

        private final boolean isInFront;

        private static final double NEAR = 2;
    }

    @Override
    public void onMouseDragged(MouseEvent event)
    {
        if (this.pressed == null)
        {
            return;
        }
        event.consume();
        Point2D point = this.editorPart.toGraphPoint(event.getPoint());
        double zoom = this.editorPart.getZoomFactor();
        if (!this.isDragged && point.distance(this.pressPoint) * zoom < DRAG_PIXELS)
        {
            return;
        }
        if (!this.isDragged && this.draggedHandle >= 0 && !isTurning())
        {
            boolean isAdding = this.pressed.isAddingHandle(this.draggedHandle);
            this.snapshot = isAdding ? new BuildingSnapshot(((PlanSheet) this.pressed.getGraph()).getBuilding()) : null;
            this.draggedHandle = this.pressed.takeHandle(this.draggedHandle, this.pressPoint);
            if (isAdding)
            {
                start(this.pressed);
            }
        }
        this.isDragged = true;
        this.editorPart.startMoving(new ArrayList<INode>(this.changedNodes), Collections.<IEdge> emptyList());
        double reach = event.isAltDown() ? 0 : SNAP_PIXELS / zoom;
        if (this.draggedHandle < 0)
        {
            // From where it was at the press, whatever it became on the way
            this.pressed.setUndoState(this.statesBefore.get(0));
            this.pressed.dragTo(new Point2D.Double(this.centerBefore.getX() + point.getX() - this.pressPoint.getX(),
                    this.centerBefore.getY() + point.getY() - this.pressPoint.getY()), this.wasOutside, this.wasStanding, reach);
        }
        else if (isTurning())
        {
            double turned = getDirection(point) - getDirection(this.pressPoint);
            double degrees = this.angleBefore + turned;
            this.pressed.setUndoState(this.statesBefore.get(0));
            this.pressed.turnTo(event.isShiftDown() ? degrees : Math.round(degrees / ROTATION_STEP) * ROTATION_STEP);
        }
        else
        {
            this.pressed.moveHandle(this.draggedHandle, point, reach);
        }
        this.followers.forEach(Runnable::run);
        repaint();
    }

    private boolean isTurning()
    {
        return this.pressed != null && this.draggedHandle >= this.pressed.getHandles().size();
    }

    private double getDirection(Point2D point)
    {
        return Math.toDegrees(Math.atan2(point.getY() - this.centerBefore.getY(), point.getX() - this.centerBefore.getX()));
    }

    @Override
    public void onMouseReleased(MouseEvent event)
    {
        if (this.pressed == null)
        {
            return;
        }
        if (this.isDragged && this.draggedHandle >= 0 && !isTurning())
        {
            this.pressed.leaveHandle(this.draggedHandle);
        }
        if (this.isDragged && this.snapshot != null)
        {
            UndoableEdit edit = this.snapshot.createEdit();
            if (edit != null)
            {
                BehaviorUtils.recordUndoableEdit(this.editorPart, edit);
            }
        }
        else if (this.isDragged)
        {
            PlanStateEdit edit = new PlanStateEdit(this.changedNodes, this.statesBefore);
            if (edit.isChanging())
            {
                BehaviorUtils.recordUndoableEdit(this.editorPart, edit);
            }
        }
        this.snapshot = null;
        if (this.draggedHandle >= 0)
        {
            event.consume();
        }
        this.pressed = null;
        this.isDragged = false;
        this.draggedHandle = -1;
        repaint();
    }

    @Override
    public void onMouseClicked(MouseEvent event)
    {
        if (this.isHandleClick)
        {
            event.consume();
        }
    }

    @Override
    public void onPaint(Graphics2D g2)
    {
        PlacedNode node = isSelectionTool() ? getSelectedNode() : null;
        if (node == null || node.getGraph() == null)
        {
            return;
        }
        double zoom = this.editorPart.getZoomFactor();
        List<PlacedNode.Handle> handles = node.getHandles();
        boolean isMoved = this.isDragged && this.draggedHandle < 0;
        for (int i = 0; i < handles.size() && !isMoved; i++)
        {
            boolean isUnderMouse = this.pressed != null ? this.draggedHandle == i : this.hoveredHandle == i;
            if (node.isHiddenHandle(i) && !isUnderMouse)
            {
                continue;
            }
            if (node.isAddingHandle(i))
            {
                GrabberUtils.drawAddPointHandle(g2, handles.get(i).point(), zoom, isUnderMouse);
                continue;
            }
            GrabberUtils.drawTransitionPointHandle(g2, handles.get(i).point(), zoom, false, isUnderMouse);
        }
        if (isMoved)
        {
            return;
        }
        drawTyping(g2, node, zoom);
        Point2D rotation = getRotationHandle(node);
        if (node.isTurnable())
        {
            GrabberUtils.drawRotationHandle(g2, getRotationAnchor(node), rotation, zoom,
                    this.pressed != null ? isTurning() : this.hoveredHandle == handles.size());
        }
        if (this.isDragged)
        {
            String text = isTurning() ? PlanDrawing.formatDegrees(node.getAngle()) : node.getSizeText();
            PlanDrawing.drawPill(g2, text, isTurning() ? rotation : handles.get(this.draggedHandle).point(), zoom, false);
        }
    }

    /**
     * What is being typed, or that it may be
     */
    private void drawTyping(Graphics2D g2, PlacedNode node, double zoom)
    {
        boolean isTyped = this.typedNode == node && this.typed.length() > 0;
        String text = isTyped ? this.typed.toString() : this.isDragged ? null : node.getTypingHint();
        if (text != null)
        {
            Rectangle2D bounds = node.getArea().getBounds2D();
            PlanDrawing.drawPill(g2, text, new Point2D.Double(bounds.getCenterX(), bounds.getMaxY() + TYPING_PIXELS / zoom), zoom, isTyped);
        }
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

    /** The element under the press, null between two gestures */
    private PlacedNode pressed;

    /** The handle being dragged, -1 for the element itself */
    private int draggedHandle = -1;

    private int turnedCorner;

    private boolean isHandleClick;

    private boolean isDragged;

    private Point2D pressPoint;

    private Point2D centerBefore;

    private double angleBefore;

    private boolean wasOutside;

    private boolean wasStanding;

    private final List<Runnable> followers = new ArrayList<Runnable>();

    private List<PlacedNode> changedNodes;

    private List<Object> statesBefore;

    /** All the plans before a gesture that adds something, null otherwise */
    private BuildingSnapshot snapshot;

    /** What the user types the height of, null between two typings */
    private PlacedNode typedNode;

    private final StringBuilder typed = new StringBuilder();

    private Object stateBeforeTyping;

    private static final double TYPING_PIXELS = 24;

    /** A line is wider for the mouse than on the plan */
    private static final double LINE_PIXELS = 6;

    private static final double HANDLE_PIXELS = 10;

    private static final double ROTATION_PIXELS = 14;

    private static final double STEM_PIXELS = 22;

    private static final double SNAP_PIXELS = 14;

    private static final double DRAG_PIXELS = 3;

    private static final double ROTATION_STEP = 15;
}
