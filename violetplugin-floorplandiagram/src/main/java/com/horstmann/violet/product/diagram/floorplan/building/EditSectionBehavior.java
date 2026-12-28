package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Graphics2D;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.Point;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.Window;
import java.awt.event.HierarchyEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.geom.Area;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import javax.swing.JComponent;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.MenuSelectionManager;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;
import javax.swing.undo.UndoableEdit;

import com.horstmann.violet.framework.util.KeyModifierUtil;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.IEditorPartSelectionHandler;
import com.horstmann.violet.workspace.editorpart.behavior.AbstractEditorPartBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.BehaviorUtils;
import com.horstmann.violet.workspace.editorpart.behavior.EditButtonBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.DragGraphBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.EditSelectedBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.IOwnSelectionBehavior;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBarListener;

/**
 * The elements of the plans seen on the section or on a facade are chosen, moved, set and removed there with the selection tool, as on their own
 * plan: a click chooses one, a drag moves it ({@link SectionMover}), its pencil or a double click opens its properties, the arrow
 * keys move it by one centimeter, Delete removes it. The pitch of each slope of the chosen roof is written on it, dragged up or down
 * to change it ({@link SectionSlope}). An element of the tools laid on the section goes on its plan ({@link SectionDrop}): shown
 * where it would go, then chosen. Each gesture is one undoable edit, and the section stays shown.
 */
public class EditSectionBehavior extends AbstractEditorPartBehavior implements KeyEventDispatcher, IOwnSelectionBehavior
{
    public EditSectionBehavior(IEditorPart editorPart, IGraphToolsBar graphToolsBar, IBuilding building, EditRoofBehavior editRoofBehavior,
            BuildingPanelBehavior panelBehavior)
    {
        this.panelBehavior = panelBehavior;
        this.editorPart = editorPart;
        this.graphToolsBar = graphToolsBar;
        this.building = building;
        this.editRoofBehavior = editRoofBehavior;
        graphToolsBar.addListener(new IGraphToolsBarListener()
        {
            @Override
            public void toolSelectionChanged(GraphTool selectedTool)
            {
                EditSectionBehavior.this.preview = null;
                if (!isSelecting())
                {
                    EditSectionBehavior.this.selected = null;
                }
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

    private boolean isSectionShown()
    {
        if (this.building.getActiveSheet() != this.shownSheet)
        {
            // What was chosen on another drawing may not be seen on this one
            this.shownSheet = this.building.getActiveSheet();
            this.selected = null;
            this.hovered = null;
            this.preview = null;
        }
        return this.shownSheet instanceof PlanSection && getSection().getLine() != null;
    }

    /**
     * @return the section or the facade shown
     */
    private PlanSection getSection()
    {
        PlanSheet sheet = this.building.getActiveSheet();
        return sheet instanceof PlanSection ? (PlanSection) sheet : this.building.getSection();
    }

    private boolean isSelecting()
    {
        GraphTool tool = this.graphToolsBar.getSelectedTool();
        return tool == null || GraphTool.SELECTION_TOOL.equals(tool);
    }

    private SectionNode getDrawing()
    {
        return getSection().getDrawing();
    }

    /**
     * @return the element chosen on the section, null if none
     */
    public INode getSelected()
    {
        return this.selected;
    }

    private void select(INode node)
    {
        this.selected = node;
        this.editorPart.getSelectionHandler().clearSelection();
    }

    /**
     * @return the element of the plans under the mouse: the lines of a wall or a roof are caught from a few pixels away
     */
    private INode findNode(MouseEvent event)
    {
        double[] p = getDrawing().toSection(this.editorPart.toGraphPoint(event.getPoint()));
        double reach = REACH_PIXELS / this.editorPart.getZoomFactor();
        Rectangle2D around = new Rectangle2D.Double(p[0] - reach, p[1] - reach, 2 * reach, 2 * reach);
        INode near = null;
        for (SectionTarget aTarget : getDrawing().getTargets())
        {
            if (aTarget.shape().contains(p[0], p[1]))
            {
                // What is thin and near is wanted rather than the room or the facade around
                return near != null && isBackground(aTarget) ? near : aTarget.node();
            }
            if (near == null && !isBackground(aTarget) && aTarget.shape().intersects(around))
            {
                near = aTarget.node();
            }
        }
        return near;
    }

    private boolean isBackground(SectionTarget target)
    {
        return target.node() instanceof RoomNode || !isElement(target.node()) || target.face() != null;
    }

    /**
     * @return false for a level itself and the ground, which are set but never removed
     */
    private boolean isElement(INode node)
    {
        return !(node instanceof LevelPart || node instanceof SectionNode);
    }

    private Area getShape(INode node)
    {
        Area shape = new Area();
        for (SectionTarget aTarget : getDrawing().getTargets())
        {
            if (aTarget.node().equals(node))
            {
                shape.add(aTarget.shape());
            }
        }
        return shape;
    }

    private List<SectionSlope> getSlopes()
    {
        return this.selected == null ? List.of() : SectionSlope.findAll(getSection(), this.selected);
    }

    private SectionSlope findSlope(MouseEvent event)
    {
        Point2D mouse = this.editorPart.toGraphPoint(event.getPoint());
        double zoom = this.editorPart.getZoomFactor();
        for (SectionSlope aSlope : getSlopes())
        {
            Point2D center = getDrawing().toGraphPoint(aSlope.place().getX(), aSlope.place().getY());
            if (Math.abs(mouse.getX() - center.getX()) * zoom < PILL_WIDTH / 2
                    && Math.abs(mouse.getY() - center.getY() + PITCH_SHIFT / zoom) * zoom < PILL_HEIGHT / 2)
            {
                return aSlope;
            }
        }
        return null;
    }

    /**
     * @return the center of the pencil of the chosen element, always in the view; null without one
     */
    private Point2D getPencil()
    {
        Area shape = this.selected == null || this.isMoving ? new Area() : getShape(this.selected);
        if (shape.isEmpty())
        {
            return null;
        }
        double zoom = this.editorPart.getZoomFactor();
        Rectangle2D bounds = getDrawing().toGraph(shape).getBounds2D();
        Rectangle2D visible = PlanDrawing.getVisiblePart(this.editorPart);
        double margin = PENCIL_GAP / zoom;
        double x = bounds.getMaxX() + margin;
        double y = bounds.getMinY() - margin;
        if (visible.getWidth() > 4 * margin && visible.getHeight() > 4 * margin && visible.intersects(bounds))
        {
            x = Math.max(visible.getMinX() + margin, Math.min(visible.getMaxX() - margin, x));
            y = Math.max(visible.getMinY() + margin, Math.min(visible.getMaxY() - margin, y));
        }
        return new Point2D.Double(x, y);
    }

    private boolean isOnPencil(MouseEvent event)
    {
        Point2D pencil = getPencil();
        return pencil != null
                && pencil.distance(this.editorPart.toGraphPoint(event.getPoint())) * this.editorPart.getZoomFactor() < PENCIL_RADIUS;
    }

    @Override
    public void onMouseMoved(MouseEvent event)
    {
        INode formerHovered = this.hovered;
        SectionSlope formerSlope = this.hoveredSlope;
        Shape formerPreview = this.preview;
        this.hovered = null;
        this.hoveredSlope = null;
        this.preview = null;
        if (isSectionShown() && isSelecting() && !KeyModifierUtil.isCtrl(event))
        {
            this.hoveredSlope = findSlope(event);
            boolean isOnPencil = this.hoveredSlope == null && isOnPencil(event);
            boolean isOnOther = this.building.findNode(this.editorPart.toGraphPoint(event.getPoint())) != null;
            this.hovered = this.hoveredSlope != null || isOnPencil || isOnOther ? null : findNode(event);
            if (this.hoveredSlope != null || this.hovered != null || isOnPencil)
            {
                int cursor = this.hoveredSlope != null ? Cursor.N_RESIZE_CURSOR : Cursor.HAND_CURSOR;
                this.editorPart.getSwingComponent().setCursor(Cursor.getPredefinedCursor(cursor));
                event.consume();
            }
            else if (formerHovered != null || formerSlope != null)
            {
                this.editorPart.getSwingComponent().setCursor(Cursor.getDefaultCursor());
            }
        }
        else if (isSectionShown() && getPrototype() != null)
        {
            this.preview = getSection().getDropShape(getPrototype(), this.editorPart.toGraphPoint(event.getPoint()));
        }
        if (!Objects.equals(formerHovered, this.hovered) || formerPreview != this.preview || (formerSlope == null) != (this.hoveredSlope == null))
        {
            repaint();
        }
    }

    /**
     * @return the element of the building the chosen tool lays, null for another tool
     */
    private INode getPrototype()
    {
        GraphTool tool = this.graphToolsBar.getSelectedTool();
        return tool != null && tool.getNodeOrEdge() instanceof INode && SectionDrop.isForPlans((INode) tool.getNodeOrEdge())
                ? (INode) tool.getNodeOrEdge() : null;
    }

    @Override
    public void onMousePressed(MouseEvent event)
    {
        this.isGestureConsumed = false;
        this.pressPoint = null;
        this.pressedSlope = null;
        this.isMoving = false;
        if (!isSectionShown() || !isSelecting() || KeyModifierUtil.isCtrl(event))
        {
            return;
        }
        boolean isMenuAsked = event.getButton() == MouseEvent.BUTTON3;
        if (event.getButton() != MouseEvent.BUTTON1 && !isMenuAsked)
        {
            return;
        }
        SectionSlope slope = isMenuAsked ? null : findSlope(event);
        this.isPencilPressed = !isMenuAsked && slope == null && isOnPencil(event);
        // A note or a text laid on the section stays an element as any other
        boolean isOnOther = this.building.findNode(this.editorPart.toGraphPoint(event.getPoint())) != null;
        INode node = slope != null || this.isPencilPressed ? this.selected : isOnOther ? null : findNode(event);
        if (node == null)
        {
            if (this.selected != null)
            {
                this.selected = null;
                repaint();
            }
            return;
        }
        this.isGestureConsumed = true;
        event.consume();
        this.windowToChoose = null;
        if (node instanceof OpeningNode && node != this.selected && node.getParent() instanceof RoofElementNode)
        {
            // A dormer is moved by its window too, which fills it: a second click chooses the window
            this.windowToChoose = this.selected == node.getParent() ? node : null;
            node = node.getParent();
        }
        select(node);
        if (isMenuAsked)
        {
            showMenu(node, event.getPoint());
        }
        else
        {
            this.pressedSlope = slope;
            this.pressPoint = event.getLocationOnScreen();
        }
        repaint();
    }

    @Override
    public void onMouseDragged(MouseEvent event)
    {
        if (!this.isGestureConsumed)
        {
            return;
        }
        event.consume();
        if (this.pressPoint == null || this.isPencilPressed)
        {
            return;
        }
        Point point = event.getLocationOnScreen();
        if (!this.isMoving)
        {
            if (point.distance(this.pressPoint) < DRAG_PIXELS)
            {
                return;
            }
            this.hovered = null;
            SectionMover newMover = new SectionMover(getSection(), this.selected, this.editorPart.getZoomFactor());
            if (this.pressedSlope == null && !newMover.isMovedAlong() && !newMover.isMovedUp())
            {
                // Nothing to move there (a floor, the ground): the view follows the mouse
                this.pressPoint = null;
                this.isGestureConsumed = false;
                this.editorPart.getBehaviorManager().getBehaviors(DragGraphBehavior.class).forEach(aBehavior -> aBehavior.takeOver(event));
                return;
            }
            this.isMoving = true;
            this.before = new BuildingSnapshot(this.building);
            this.mover = newMover;
            getDrawing().setHeld(true);
        }
        double zoom = this.editorPart.getZoomFactor();
        double distance = (point.x - this.pressPoint.x) / zoom;
        double up = (this.pressPoint.y - point.y) / zoom;
        if (this.pressedSlope != null)
        {
            this.pressedSlope.raise(up, event.isAltDown());
        }
        else
        {
            this.mover.move(distance, up, event.isAltDown());
            this.guides = this.mover.findGuides();
        }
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
        SectionSlope slope = this.pressedSlope;
        boolean isClick = !this.isMoving && this.pressPoint != null;
        if (isClick && this.windowToChoose != null)
        {
            select(this.windowToChoose);
        }
        this.windowToChoose = null;
        INode node = this.selected;
        if (this.isMoving)
        {
            endMoving();
        }
        this.pressPoint = null;
        this.pressedSlope = null;
        if (isClick && slope != null && node instanceof RoofNode && !slope.isUpper())
        {
            SwingUtilities.invokeLater(() -> this.editRoofBehavior.editSide((RoofNode) node, slope.side()));
        }
        else if (isClick && (this.isPencilPressed || slope != null))
        {
            SwingUtilities.invokeLater(() -> edit(node));
        }
        this.isPencilPressed = false;
        repaint();
    }

    private void endMoving()
    {
        this.mover.settle();
        getDrawing().setHeld(false);
        this.isMoving = false;
        this.mover = null;
        this.guides = null;
        record();
    }

    @Override
    public void onMouseClicked(MouseEvent event)
    {
        if (!this.isGestureConsumed)
        {
            return;
        }
        event.consume();
        INode node = this.selected;
        if (event.getButton() == MouseEvent.BUTTON1 && event.getClickCount() == 2 && node != null)
        {
            SwingUtilities.invokeLater(() -> edit(node));
        }
    }

    /**
     * Records what changed since the snapshot as one undoable edit
     */
    private void record()
    {
        UndoableEdit edit = this.before == null ? null : this.before.createEdit();
        this.before = null;
        if (edit != null)
        {
            BehaviorUtils.recordUndoableEdit(this.editorPart, edit);
        }
    }

    /**
     * Opens the usual dialog of an element. The selection of the editor only holds it meanwhile: it is drawn where it lies on its plan.
     */
    void edit(INode node)
    {
        if (node instanceof LevelPart)
        {
            this.panelBehavior.editLevel(((LevelPart) node).getLevel());
            return;
        }
        IEditorPartSelectionHandler selectionHandler = this.editorPart.getSelectionHandler();
        selectionHandler.clearSelection();
        selectionHandler.addSelectedElement(node);
        SwingUtilities.invokeLater(() -> {
            selectionHandler.clearSelection();
            repaint();
        });
        for (EditSelectedBehavior aBehavior : this.editorPart.getBehaviorManager().getBehaviors(EditSelectedBehavior.class))
        {
            aBehavior.editSelected();
        }
        selectionHandler.clearSelection();
        repaint();
    }

    private void showMenu(INode node, Point point)
    {
        JPopupMenu menu = new JPopupMenu();
        JMenuItem properties = new JMenuItem(PlanDrawing.getString("plan.sheet.properties"));
        properties.addActionListener(e -> edit(node));
        menu.add(properties);
        // The plot is removed as a whole, from the panel
        if (isElement(node) && !(node instanceof PlotNode))
        {
            JMenuItem removal = new JMenuItem(PlanDrawing.getString("plan.section.remove"));
            removal.addActionListener(e -> removeOwnSelection());
            menu.add(removal);
        }
        if (this.editorPart.getSwingComponent().isShowing())
        {
            menu.show(this.editorPart.getSwingComponent(), point.x, point.y);
        }
    }

    /**
     * Something else is chosen on the section, a dimension
     */
    void forgetSelection()
    {
        this.selected = null;
        this.hovered = null;
    }

    @Override
    public boolean removeOwnSelection()
    {
        if (this.selected == null || !isSectionShown() || this.isMoving)
        {
            return false;
        }
        INode node = this.selected;
        if (!isElement(node) || node instanceof PlotNode)
        {
            return true;
        }
        this.before = new BuildingSnapshot(this.building);
        node.getGraph().removeNode(node);
        this.selected = null;
        this.hovered = null;
        record();
        repaint();
        return true;
    }

    /**
     * Delete, Backspace, Escape and the arrow keys act on the chosen element
     */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event)
    {
        if (event.getID() != KeyEvent.KEY_PRESSED || this.selected == null || !isSectionShown() || !isForDiagram(event))
        {
            return false;
        }
        int step = event.isShiftDown() ? LARGE_STEP : 1;
        switch (event.getKeyCode())
        {
            case KeyEvent.VK_DELETE:
            case KeyEvent.VK_BACK_SPACE:
                return removeOwnSelection();
            case KeyEvent.VK_ESCAPE:
                escape();
                return true;
            case KeyEvent.VK_LEFT:
                return moveByKey(-step, 0);
            case KeyEvent.VK_RIGHT:
                return moveByKey(step, 0);
            case KeyEvent.VK_UP:
                return moveByKey(0, step);
            case KeyEvent.VK_DOWN:
                return moveByKey(0, -step);
            default:
                return false;
        }
    }

    /**
     * Gives up the move going on, else the choice
     */
    private void escape()
    {
        if (this.isMoving)
        {
            this.before.restore();
            this.before = null;
            this.isMoving = false;
            this.pressPoint = null;
            this.pressedSlope = null;
            this.guides = null;
            getDrawing().setHeld(false);
        }
        else
        {
            this.selected = null;
        }
        repaint();
    }

    private boolean moveByKey(double distance, double up)
    {
        if (!this.isMoving)
        {
            this.before = new BuildingSnapshot(this.building);
            SectionMover keyMover = new SectionMover(getSection(), this.selected, this.editorPart.getZoomFactor());
            keyMover.move(distance, up, true);
            keyMover.settle();
            record();
            repaint();
        }
        return true;
    }

    private boolean isForDiagram(KeyEvent event)
    {
        Component component = event.getComponent();
        if (component == null || component instanceof JTextComponent || event.isControlDown() || event.isAltDown() || event.isMetaDown()
                || MenuSelectionManager.defaultManager().getSelectedPath().length > 0)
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
     * An element laid on the section goes on another sheet: this addition is recorded here
     */
    @Override
    public void beforeAddingNodeAtPoint(INode node, Point2D location)
    {
        this.before = isSectionShown() && SectionDrop.isForPlans(node) ? new BuildingSnapshot(this.building) : null;
    }

    @Override
    public void afterAddingNodeAtPoint(INode node, Point2D location)
    {
        if (this.before == null)
        {
            return;
        }
        INode laid = getSection().takeLaidNode();
        record();
        this.preview = null;
        if (laid != null)
        {
            // Once the editor has selected it
            SwingUtilities.invokeLater(() -> {
                select(laid);
                repaint();
            });
        }
    }

    @Override
    public void onPaint(Graphics2D g2)
    {
        if (!isSectionShown())
        {
            return;
        }
        if (this.preview != null)
        {
            BehaviorUtils.drawDropOutline(g2, this.preview);
        }
        if (this.hovered != null && !this.hovered.equals(this.selected))
        {
            paintShape(g2, this.hovered, HOVERED_FILL, 1.5);
        }
        if (this.selected == null)
        {
            return;
        }
        double zoom = this.editorPart.getZoomFactor();
        paintShape(g2, this.selected, SELECTED_FILL, 2);
        if (this.guides != null)
        {
            this.guides.draw(g2, zoom);
        }
        for (SectionSlope aSlope : getSlopes())
        {
            boolean isActive = this.hoveredSlope != null && this.hoveredSlope.side() == aSlope.side() && this.hoveredSlope.isUpper() == aSlope.isUpper();
            // Above what covers the slope, written along it
            Point2D place = getDrawing().toGraphPoint(aSlope.place().getX(), aSlope.place().getY() + (PITCH_SHIFT - PILL_SHIFT) / zoom);
            PlanDrawing.drawPill(g2, "\u2195 " + aSlope.pitch() + " %", place, zoom, !isActive);
        }
        Area shape = getShape(this.selected);
        String text = getText(this.selected);
        if (!shape.isEmpty() && text != null)
        {
            Rectangle2D bounds = getDrawing().toGraph(shape).getBounds2D();
            PlanDrawing.drawPill(g2, text, new Point2D.Double(bounds.getCenterX(), bounds.getMaxY() + (PILL_SHIFT + 16) / zoom), zoom, true);
        }
        Point2D pencil = getPencil();
        if (pencil != null)
        {
            EditButtonBehavior.drawButton(g2, pencil, zoom);
        }
    }

    private void paintShape(Graphics2D g2, INode node, Color fill, double width)
    {
        Area area = getShape(node);
        if (area.isEmpty())
        {
            return;
        }
        Shape shape = getDrawing().toGraph(area);
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.setColor(fill);
        g2.fill(shape);
        g2.setColor(PlanDrawing.VIOLET);
        g2.setStroke(new BasicStroke((float) (width / this.editorPart.getZoomFactor())));
        g2.draw(shape);
        g2.setStroke(oldStroke);
        g2.setColor(oldColor);
    }

    /**
     * @return what the element is, with what a move changes
     */
    private String getText(INode node)
    {
        if (node instanceof OpeningNode)
        {
            OpeningNode opening = (OpeningNode) node;
            String size = getName("opening", opening.getKind()) + "  " + opening.getWidth() + " \u00d7 " + opening.getHeight();
            return opening.getKind().hasSill() ? size + "  \u00b7  " + PlanDrawing.getString("plan.property.sill") + " " + opening.getSill() : size;
        }
        if (node instanceof WallNode)
        {
            return getName("wall", ((WallNode) node).getKind());
        }
        if (node instanceof RoofElementNode)
        {
            return getName("roof", ((RoofElementNode) node).getKind());
        }
        if (node instanceof RoofNode)
        {
            return PlanDrawing.getString("plan.category.roofs");
        }
        return node instanceof StairsNode ? PlanDrawing.getString("plan.tool.stairs")
                : node instanceof PlatformNode ? PlanDrawing.getString("plan.tool.platform")
                : node instanceof CanopyNode ? PlanDrawing.getString("plan.tool.canopy")
                : node instanceof VoidNode ? PlanDrawing.getString("plan.tool.void")
                : node instanceof PostNode ? PlanDrawing.getString("plan.tool.post")
                : node instanceof BeamNode ? PlanDrawing.getString("plan.tool.beam")
                : node instanceof ClosetNode ? PlanDrawing.getString("plan.tool.closet")
                : node instanceof FenceNode ? PlanDrawing.getString("plan.tool.fence")
                : node instanceof DrivewayNode ? PlanDrawing.getString("plan.tool.driveway")
                : node instanceof PlotNode ? PlanDrawing.getString("plan.section.limit")
                : node instanceof SectionNode ? PlanDrawing.getString("plan.section.naturalground")
                : node instanceof LevelPart ? ((LevelPart) node).getLevel().getName() : null;
    }

    private String getName(String category, Enum<?> kind)
    {
        return PlanDrawing.getString("plan.tool." + category + "." + kind.name().toLowerCase(Locale.ROOT).replace("_", ""));
    }

    private void repaint()
    {
        JComponent component = this.editorPart.getSwingComponent();
        component.invalidate();
        component.repaint();
    }

    private final BuildingPanelBehavior panelBehavior;

    private final IEditorPart editorPart;

    private final IGraphToolsBar graphToolsBar;

    private final IBuilding building;

    private final EditRoofBehavior editRoofBehavior;

    private INode hovered;

    private PlanSheet shownSheet;

    private INode selected;

    private SectionSlope hoveredSlope;

    private SectionSlope pressedSlope;

    /** Where the element of the chosen tool would go, null if nowhere */
    private Shape preview;

    private boolean isGestureConsumed;

    /** The window of the chosen dormer under the press, chosen by a click */
    private INode windowToChoose;

    private boolean isPencilPressed;

    private boolean isMoving;

    /** On the screen, null once the gesture is over */
    private Point pressPoint;

    private BuildingSnapshot before;

    private SectionMover mover;

    private PlanGuides guides;

    private boolean isListeningToKeys;

    private static final double REACH_PIXELS = 4;

    private static final double DRAG_PIXELS = 4;

    private static final double PILL_WIDTH = 64;

    private static final double PILL_HEIGHT = 24;

    /** How far above the point given to it a pill is drawn */
    private static final double PILL_SHIFT = 22;

    /** How far above the slope its pitch is written */
    private static final double PITCH_SHIFT = 40;

    private static final double PENCIL_GAP = 16;

    private static final double PENCIL_RADIUS = 14;

    private static final int LARGE_STEP = 10;

    private static final Color HOVERED_FILL = new Color(0x6C, 0x4E, 0xBE, 40);

    private static final Color SELECTED_FILL = new Color(0x6C, 0x4E, 0xBE, 70);
}
