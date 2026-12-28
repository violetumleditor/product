package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.Window;
import java.awt.event.HierarchyEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import javax.swing.JComponent;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.MenuSelectionManager;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;
import javax.swing.undo.AbstractUndoableEdit;
import javax.swing.undo.CompoundEdit;
import javax.swing.undo.UndoableEdit;

import com.horstmann.violet.framework.util.KeyModifierUtil;
import com.horstmann.violet.product.diagram.abstracts.ISelectable;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.IContainingNode;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.behavior.AbstractEditorPartBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.BehaviorUtils;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * Moves the selected walls with the mouse or the arrow keys, the walls linked to them following ({@link WallLinks}), with the
 * selection tool; a single wall dragged nearly across itself slides exactly across, so its neighbors keep their angles. What its
 * ends line up with is shown. A right click on a wall offers to link the selected walls, to
 * unlink them, to split one in two and to merge those in line ({@link WallEditor}). One undoable edit per gesture.
 */
public class MoveWallsBehavior extends AbstractEditorPartBehavior implements KeyEventDispatcher
{
    public MoveWallsBehavior(IEditorPart editorPart, IGraphToolsBar graphToolsBar)
    {
        this.editorPart = editorPart;
        this.graphToolsBar = graphToolsBar;
        editorPart.getSwingComponent().addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0)
            {
                updateKeyListening();
            }
        });
        updateKeyListening();
    }

    private boolean isSelectionTool()
    {
        GraphTool tool = this.graphToolsBar.getSelectedTool();
        return tool == null || GraphTool.SELECTION_TOOL.equals(tool);
    }

    @Override
    public void onMousePressed(MouseEvent event)
    {
        commit(); // an arrow key still held: the move ends here
        this.pressPoint = null;
        this.isMenuPress = false;
        if (!isSelectionTool())
        {
            return;
        }
        Point2D point = this.editorPart.toGraphPoint(event.getPoint());
        INode node = this.editorPart.getGraph().findNode(point);
        if (event.getButton() == MouseEvent.BUTTON3)
        {
            if (node instanceof WallNode && node.getGraph() instanceof PlanSheet)
            {
                event.consume();
                this.isMenuPress = true;
                selectIfNeeded(node);
                repaint();
                showMenu(event);
            }
            return;
        }
        if (event.getButton() != MouseEvent.BUTTON1 || event.getClickCount() > 1 || KeyModifierUtil.isCtrl(event) || node == null
                || this.editorPart.getGraph().findEdge(point) != null)
        {
            return;
        }
        boolean isSelected = this.editorPart.getSelectionHandler().getSelectedElements().contains(node);
        List<INode> nodes = isSelected ? getSelectedNodes() : Collections.singletonList(node);
        if (!isSelected && !(node instanceof WallNode) || !start(nodes))
        {
            return;
        }
        event.consume();
        selectIfNeeded(node);
        this.pressPoint = point;
        this.pressedNode = node;
        this.isDragged = false;
        repaint();
    }

    private void selectIfNeeded(INode node)
    {
        if (!this.editorPart.getSelectionHandler().getSelectedElements().contains(node))
        {
            selectAlone(node);
        }
    }

    private void selectAlone(INode node)
    {
        this.editorPart.getSelectionHandler().clearSelection();
        this.editorPart.getSelectionHandler().addSelectedElement(node);
    }

    /**
     * @return the selected nodes, and those lying in the selected containers, as any drag moves them
     */
    private List<INode> getSelectedNodes()
    {
        Set<INode> nodes = new LinkedHashSet<INode>();
        for (ISelectable anElement : this.editorPart.getSelectionHandler().getSelectedElements())
        {
            if (anElement instanceof INode)
            {
                if (IContainingNode.isContaining((INode) anElement))
                {
                    nodes.addAll(((IContainingNode) anElement).getContainedNodes());
                }
                nodes.add((INode) anElement);
            }
        }
        return new ArrayList<INode>(nodes);
    }

    /**
     * Begins to move some nodes
     *
     * @return false if there is no wall among them: nothing begins
     */
    private boolean start(List<INode> nodes)
    {
        List<WallNode> movedWalls = new ArrayList<WallNode>();
        this.otherNodes.clear();
        for (INode aNode : nodes)
        {
            if (aNode instanceof WallNode)
            {
                movedWalls.add((WallNode) aNode);
            }
            else if (aNode.getParent() == null)
            {
                this.otherNodes.put(aNode, aNode.getLocation());
            }
        }
        if (movedWalls.isEmpty())
        {
            return false;
        }
        this.links = new WallLinks(movedWalls.get(0).getGraph(), movedWalls);
        // A terrace selected with its wall follows it, no more
        this.otherNodes.keySet().removeAll(this.links.getChangedNodes());
        this.walls = movedWalls;
        this.wallEnds.clear();
        for (WallNode aWall : movedWalls)
        {
            this.wallEnds.add(new Point2D[] { aWall.getStartOnGraph(), aWall.getEndOnGraph() });
        }
        this.shift = new Point2D.Double();
        return true;
    }

    /**
     * Places the moved nodes at a distance from where they were, the linked walls following
     */
    private void moveTo(Point2D newShift)
    {
        this.shift = newShift;
        for (int i = 0; i < this.walls.size(); i++)
        {
            Point2D[] ends = this.wallEnds.get(i);
            this.links.moveEnds(this.walls.get(i), translate(ends[0], newShift), translate(ends[1], newShift));
        }
        for (Map.Entry<INode, Point2D> anEntry : this.otherNodes.entrySet())
        {
            anEntry.getKey().setLocation(translate(anEntry.getValue(), newShift));
        }
        this.links.follow();
        repaint();
    }

    private Point2D translate(Point2D point, Point2D move)
    {
        return new Point2D.Double(point.getX() + move.getX(), point.getY() + move.getY());
    }

    @Override
    public void onMouseDragged(MouseEvent event)
    {
        if (this.pressPoint == null)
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
        this.isDragged = true;
        List<INode> changedNodes = this.links.getChangedNodes();
        changedNodes.addAll(this.otherNodes.keySet());
        this.editorPart.startMoving(changedNodes, Collections.<IEdge> emptyList());
        moveTo(findShift(new Point2D.Double(point.getX() - this.pressPoint.getX(), point.getY() - this.pressPoint.getY()),
                event.isAltDown(), zoom));
    }

    /**
     * @param move the move of the mouse
     * @return the move of the nodes: the ends of the dragged wall are attracted as those of any wall, and a wall dragged nearly
     *         across itself goes exactly across (Alt: neither)
     */
    private Point2D findShift(Point2D move, boolean isFree, double zoom)
    {
        Point2D[] ends = this.wallEnds.get(Math.max(0, this.walls.indexOf(this.pressedNode)));
        PlanSnapper snapper = new PlanSnapper(this.editorPart.getGraph(), zoom, this.links.getChangedWalls());
        double correctionX = findCorrection(snapper, ends, move, isFree, true);
        double correctionY = findCorrection(snapper, ends, move, isFree, false);
        Point2D corrected = new Point2D.Double(move.getX() + correctionX, move.getY() + correctionY);
        double length = ends[0].distance(ends[1]);
        if (this.walls.size() != 1 || isFree || length < 1)
        {
            return corrected;
        }
        double ux = (ends[1].getX() - ends[0].getX()) / length;
        double uy = (ends[1].getY() - ends[0].getY()) / length;
        if (Math.abs(move.getX() * ux + move.getY() * uy) * zoom >= ACROSS_PIXELS)
        {
            return corrected;
        }
        double across = -corrected.getX() * uy + corrected.getY() * ux;
        return new Point2D.Double(-uy * across, ux * across);
    }

    /**
     * @return what brings the end nearest to an alignment exactly onto it, along one axis; else what brings the first end onto the
     *         grid or the centimeter
     */
    private double findCorrection(PlanSnapper snapper, Point2D[] ends, Point2D move, boolean isFree, boolean isVertical)
    {
        Double best = null;
        WallNode wall = this.walls.get(Math.max(0, this.walls.indexOf(this.pressedNode)));
        for (int i = 0; i < ends.length; i++)
        {
            snapper.setPlacedWall(wall, i == 0);
            Double toAlignment = isFree ? null
                    : snapper.findAlignment(translate(ends[i], move), translate(ends[1 - i], move), isVertical);
            if (toAlignment != null && (best == null || Math.abs(toAlignment) < Math.abs(best)))
            {
                best = toAlignment;
            }
        }
        if (best != null)
        {
            return best;
        }
        Point2D moved = translate(ends[0], move);
        // No alignment near this end either: the grid, else the centimeter
        Point2D snapped = isFree ? snapper.snap(moved, null, true) : snapper.snapToGrid(moved);
        return isVertical ? snapped.getX() - moved.getX() : snapped.getY() - moved.getY();
    }

    /**
     * Shows what the ends of the moved wall line up with
     */
    @Override
    public void onPaint(Graphics2D g2)
    {
        if (this.links == null || this.shift.distance(0, 0) == 0)
        {
            return;
        }
        double zoom = this.editorPart.getZoomFactor();
        WallNode wall = this.walls.get(Math.max(0, this.walls.indexOf(this.pressedNode)));
        PlanSnapper snapper = new PlanSnapper(this.editorPart.getGraph(), zoom, this.links.getChangedWalls());
        PlanGuides guides = new PlanGuides();
        snapper.setPlacedWall(wall, true);
        snapper.addGuides(guides, wall.getStartOnGraph(), wall.getEndOnGraph());
        snapper.setPlacedWall(wall, false);
        snapper.addGuides(guides, wall.getEndOnGraph(), wall.getStartOnGraph());
        guides.draw(g2, zoom);
    }

    @Override
    public void onMouseReleased(MouseEvent event)
    {
        if (this.isMenuPress)
        {
            event.consume();
            return;
        }
        if (this.pressPoint == null)
        {
            return;
        }
        event.consume();
        this.pressPoint = null;
        if (this.isDragged)
        {
            commit();
        }
        else
        {
            // A simple click selects the element alone
            this.links = null;
            selectAlone(this.pressedNode);
        }
        repaint();
    }

    @Override
    public void onMouseClicked(MouseEvent event)
    {
        if (this.isMenuPress)
        {
            event.consume();
            this.isMenuPress = false;
        }
    }

    /**
     * Records the move done since its beginning as one undoable edit
     */
    private void commit()
    {
        WallLinks ended = this.links;
        this.links = null;
        if (ended == null || this.shift.distance(0, 0) == 0)
        {
            return;
        }
        ended.settle();
        CompoundEdit move = new CompoundEdit();
        move.addEdit(ended.createEdit());
        if (!this.otherNodes.isEmpty())
        {
            move.addEdit(new NodesMove(this.otherNodes));
        }
        move.end();
        BehaviorUtils.recordUndoableEdit(this.editorPart, move);
        repaint();
    }

    /**
     * The move of the nodes dragged with the walls
     */
    private static final class NodesMove extends AbstractUndoableEdit
    {
        NodesMove(Map<INode, Point2D> before)
        {
            this.before = new LinkedHashMap<INode, Point2D>(before);
            for (INode aNode : before.keySet())
            {
                this.after.put(aNode, aNode.getLocation());
            }
        }

        @Override
        public void undo()
        {
            super.undo();
            this.before.forEach(INode::setLocation);
        }

        @Override
        public void redo()
        {
            super.redo();
            this.after.forEach(INode::setLocation);
        }

        private final Map<INode, Point2D> before;

        private final Map<INode, Point2D> after = new LinkedHashMap<INode, Point2D>();
    }

    /**
     * The arrow keys, by 1 cm or a grid step with Shift, as for any element: only when walls are selected
     */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event)
    {
        int code = event.getKeyCode();
        int stepX = getStep(code, KeyEvent.VK_LEFT, KeyEvent.VK_KP_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_KP_RIGHT);
        int stepY = getStep(code, KeyEvent.VK_UP, KeyEvent.VK_KP_UP, KeyEvent.VK_DOWN, KeyEvent.VK_KP_DOWN);
        if ((stepX == 0 && stepY == 0) || this.pressPoint != null)
        {
            return false;
        }
        if (event.getID() == KeyEvent.KEY_RELEASED)
        {
            boolean wasMoving = this.links != null;
            commit();
            return wasMoving;
        }
        if (event.getID() != KeyEvent.KEY_PRESSED || !isForDiagram(event) || (this.links == null && !start(getSelectedNodes())))
        {
            return false;
        }
        double step = event.isShiftDown() ? Math.max(1, this.editorPart.getGrid().getSnappingWidth()) : 1;
        moveTo(new Point2D.Double(this.shift.getX() + stepX * step, this.shift.getY() + stepY * step));
        return true;
    }

    private int getStep(int keyCode, int back, int keypadBack, int forward, int keypadForward)
    {
        if (keyCode == back || keyCode == keypadBack)
        {
            return -1;
        }
        return keyCode == forward || keyCode == keypadForward ? 1 : 0;
    }

    /**
     * @return true for a key without Ctrl, Alt nor Meta, pressed in the window of this diagram, out of a text field or a menu
     */
    private boolean isForDiagram(KeyEvent event)
    {
        Component component = event.getComponent();
        if (event.isControlDown() || event.isAltDown() || event.isMetaDown() || event.isAltGraphDown() || component == null
                || component instanceof JTextComponent || MenuSelectionManager.defaultManager().getSelectedPath().length > 0)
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
            commit();
        }
        this.isListeningToKeys = isShowing;
    }

    /**
     * Shows what can be done with the selected walls
     */
    private void showMenu(MouseEvent event)
    {
        WallEditor wallEditor = createWallEditor();
        JPopupMenu menu = new JPopupMenu();
        addItem(menu, "plan.wall.link", wallEditor.canLink(), wallEditor::link);
        addItem(menu, "plan.wall.unlink", wallEditor.canUnlink(), wallEditor::unlink);
        menu.addSeparator();
        addItem(menu, "plan.wall.split", wallEditor.canSplit(), wallEditor::split);
        addItem(menu, "plan.wall.merge", wallEditor.canMerge(), wallEditor::merge);
        menu.show(this.editorPart.getSwingComponent(), event.getX(), event.getY());
    }

    private WallEditor createWallEditor()
    {
        List<WallNode> selectedWalls = new ArrayList<WallNode>();
        for (ISelectable anElement : this.editorPart.getSelectionHandler().getSelectedElements())
        {
            if (anElement instanceof WallNode)
            {
                selectedWalls.add((WallNode) anElement);
            }
        }
        return new WallEditor((PlanSheet) selectedWalls.get(0).getGraph(), selectedWalls);
    }

    private void addItem(JPopupMenu menu, String key, boolean isEnabled, Supplier<UndoableEdit> action)
    {
        JMenuItem item = new JMenuItem(PlanDrawing.getString(key));
        item.setEnabled(isEnabled);
        item.addActionListener(e -> change(action));
        menu.add(item);
    }

    /**
     * Changes walls, as one undoable edit
     */
    public void change(Supplier<UndoableEdit> action)
    {
        UndoableEdit edit = action.get();
        if (edit != null)
        {
            BehaviorUtils.recordUndoableEdit(this.editorPart, new SelectionSafeEdit(edit));
            unselectRemovedWalls();
        }
        repaint();
    }

    /**
     * A split or a merge, undone or redone, may remove a selected wall, which is then selected no more
     */
    private final class SelectionSafeEdit extends AbstractUndoableEdit
    {
        SelectionSafeEdit(UndoableEdit edit)
        {
            this.edit = edit;
        }

        @Override
        public void undo()
        {
            super.undo();
            this.edit.undo();
            unselectRemovedWalls();
        }

        @Override
        public void redo()
        {
            super.redo();
            this.edit.redo();
            unselectRemovedWalls();
        }

        private final UndoableEdit edit;
    }

    private void unselectRemovedWalls()
    {
        for (ISelectable anElement : new ArrayList<ISelectable>(this.editorPart.getSelectionHandler().getSelectedElements()))
        {
            if (anElement instanceof WallNode && !((WallNode) anElement).getGraph().getAllNodes().contains(anElement))
            {
                this.editorPart.getSelectionHandler().removeElementFromSelection(anElement);
            }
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

    /** The walls linked to those being moved, null while nothing is being moved */
    private WallLinks links;

    /** The walls being moved, and their ends at the beginning */
    private List<WallNode> walls = new ArrayList<WallNode>();

    private final List<Point2D[]> wallEnds = new ArrayList<Point2D[]>();

    /** The other nodes moved with them, and where they were */
    private final Map<INode, Point2D> otherNodes = new LinkedHashMap<INode, Point2D>();

    /** The move since the beginning */
    private Point2D shift = new Point2D.Double();

    /** The point of the press starting a drag, null when none */
    private Point2D pressPoint;

    private INode pressedNode;

    private boolean isDragged;

    /** The press opened the menu: its release and click do nothing */
    private boolean isMenuPress;

    private boolean isListeningToKeys;

    private static final double DRAG_PIXELS = 3;

    /** A wall dragged along itself by less than that, on the screen, goes exactly across */
    private static final double ACROSS_PIXELS = 12;
}
