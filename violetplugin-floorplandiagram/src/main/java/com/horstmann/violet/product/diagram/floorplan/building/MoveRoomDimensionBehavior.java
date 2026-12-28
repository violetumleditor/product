package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.event.MouseEvent;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import javax.swing.ButtonGroup;
import javax.swing.JComponent;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.undo.AbstractUndoableEdit;
import javax.swing.undo.CompoundEdit;

import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.node.IUndoableStateNode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.behavior.AbstractEditorPartBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.BehaviorUtils;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * Chooses the dimensions of every plan, section and facade, with the selection tool: the one under the mouse is highlighted, a click
 * selects it, a right click offers its style (as usual, lighter, not printed), for it alone or for its whole line. Those inside
 * the rooms are also dragged: a distance across a room slides along its side, a chain of openings goes nearer to or farther from its
 * side; dropped near its default place, it goes back there. One undoable edit per gesture.
 */
public class MoveRoomDimensionBehavior extends AbstractEditorPartBehavior
{
    public MoveRoomDimensionBehavior(IEditorPart editorPart, IGraphToolsBar graphToolsBar)
    {
        this.editorPart = editorPart;
        this.graphToolsBar = graphToolsBar;
    }

    private boolean isSelectionTool()
    {
        GraphTool tool = this.graphToolsBar.getSelectedTool();
        return tool == null || GraphTool.SELECTION_TOOL.equals(tool);
    }

    /**
     * @return the dimension under a point of the editor, null if none
     */
    private DrawnDimension findDimension(Point2D componentPoint)
    {
        IGraph graph = this.editorPart.getGraph();
        if (!(graph instanceof IBuilding))
        {
            return null;
        }
        Point2D point = this.editorPart.toGraphPoint(componentPoint);
        if (graph.findNode(point) instanceof OpeningNode)
        {
            // The dimensions cross the leaves of the doors and windows, which couldn't be dragged any more
            return null;
        }
        double reach = HIT_PIXELS / this.editorPart.getZoomFactor();
        DrawnDimension found = null;
        for (DrawnDimension aDimension : ((IBuilding) graph).getActiveSheet().getDrawnDimensions())
        {
            double distance = aDimension.line().ptSegDist(point);
            if (distance < reach)
            {
                reach = distance;
                found = aDimension;
            }
        }
        return found;
    }

    private boolean isMovable(DrawnDimension dimension)
    {
        return dimension.room() != null && dimension.room().getOwner() != null;
    }

    /**
     * @return true if a click there chooses the dimension: nothing else lies under it, or it belongs to a room or a drawing whose
     *         dimensions are written upon it
     */
    private boolean isClickable(DrawnDimension dimension, Point2D componentPoint)
    {
        if (dimension.node() != null)
        {
            return false; // an element like the others
        }
        INode node = this.editorPart.getGraph().findNode(this.editorPart.toGraphPoint(componentPoint));
        return dimension.room() != null || node == null || node instanceof PlotNode
                || ((IBuilding) this.editorPart.getGraph()).getActiveSheet() instanceof PlanSection;
    }

    /**
     * @return a dimension as it is drawn now, null if it isn't there any more
     */
    private DrawnDimension findAgain(DrawnDimension dimension)
    {
        IGraph graph = this.editorPart.getGraph();
        if (dimension == null || !(graph instanceof IBuilding))
        {
            return null;
        }
        return ((IBuilding) graph).getActiveSheet().getDrawnDimensions().stream().filter(dimension::isSame).findFirst().orElse(null);
    }

    /**
     * @return the dimension being dragged, as it is now
     */
    private RoomDimension findDragged()
    {
        IGraph graph = this.editorPart.getGraph();
        if (this.draggedOwner == null || !(graph instanceof IBuilding))
        {
            return null;
        }
        for (RoomDimension aDimension : ((IBuilding) graph).getActiveSheet().getRoomDimensions())
        {
            if (aDimension.getOwner() == this.draggedOwner && aDimension.getKey().equals(this.draggedKey))
            {
                return aDimension;
            }
        }
        return null;
    }

    private void setCursor(RoomDimension dimension)
    {
        Point2D direction = dimension.getMoveDirection();
        int cursor = Math.abs(direction.getX()) >= Math.abs(direction.getY()) ? Cursor.E_RESIZE_CURSOR : Cursor.N_RESIZE_CURSOR;
        this.editorPart.getSwingComponent().setCursor(Cursor.getPredefinedCursor(cursor));
    }

    @Override
    public void onMouseMoved(MouseEvent event)
    {
        DrawnDimension found = isSelectionTool() ? findDimension(event.getPoint()) : null;
        boolean isChanged = found == null ? this.hovered != null : !found.isSame(this.hovered);
        this.hovered = found;
        if (isChanged)
        {
            repaint();
        }
        if (found != null)
        {
            if (isMovable(found))
            {
                setCursor(found.room());
            }
            else if (isClickable(found, event.getPoint()))
            {
                this.editorPart.getSwingComponent().setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            }
            event.consume();
        }
        if (isChanged)
        {
            this.editorPart.getSwingComponent().setToolTipText(found == null ? null
                    : PlanDrawing.getString(isMovable(found) ? "plan.dimension.tooltip" : "plan.dimension.style.tooltip"));
        }
    }

    @Override
    public void onMousePressed(MouseEvent event)
    {
        this.draggedOwner = null;
        this.isPressedOnDimension = false;
        if (this.selected != null)
        {
            this.selected = null;
            repaint();
        }
        if (!isSelectionTool() || (event.getButton() != MouseEvent.BUTTON1 && event.getButton() != MouseEvent.BUTTON3))
        {
            return;
        }
        DrawnDimension found = findDimension(event.getPoint());
        if (found == null || event.getButton() == MouseEvent.BUTTON1 && !isClickable(found, event.getPoint()))
        {
            return;
        }
        event.consume();
        this.isPressedOnDimension = true;
        // Delete then removes nothing chosen before
        this.editorPart.getSelectionHandler().clearSelection();
        this.editorPart.getBehaviorManager().getBehaviors(EditSectionBehavior.class).forEach(EditSectionBehavior::forgetSelection);
        this.selected = found;
        this.hovered = found;
        repaint();
        if (event.getButton() == MouseEvent.BUTTON3)
        {
            showMenu(found, event);
            return;
        }
        if (isMovable(found))
        {
            this.draggedOwner = found.room().getOwner();
            this.draggedKey = found.room().getKey();
            this.stateBefore = this.draggedOwner.getUndoState();
            setCursor(found.room());
        }
    }

    @Override
    public void onMouseDragged(MouseEvent event)
    {
        if (this.draggedOwner == null)
        {
            return;
        }
        event.consume();
        RoomDimension dragged = findDragged();
        if (dragged == null)
        {
            return;
        }
        dragged.moveTo(this.editorPart.toGraphPoint(event.getPoint()));
        this.hovered = null;
        repaint();
    }

    /**
     * Shows the choices of a dimension: its style, the one of its whole line, and back to its default place once moved
     */
    private void showMenu(DrawnDimension dimension, MouseEvent event)
    {
        JPopupMenu menu = new JPopupMenu();
        createStyleItems(List.of(dimension)).forEach(menu::add);
        List<DrawnDimension> row = getRow(dimension);
        if (row.size() > 1)
        {
            menu.addSeparator();
            JMenu wholeRow = new JMenu(PlanDrawing.getString("plan.dimension.row"));
            createStyleItems(row).forEach(wholeRow::add);
            menu.add(wholeRow);
        }
        if (isMovable(dimension))
        {
            menu.addSeparator();
            JMenuItem backHome = new JMenuItem(PlanDrawing.getString("plan.dimension.backhome"));
            backHome.setEnabled(dimension.room().isMoved());
            backHome.addActionListener(e -> change(dimension.room(), dimension.room()::moveBackHome));
            menu.add(backHome);
        }
        menu.show(this.editorPart.getSwingComponent(), event.getX(), event.getY());
    }

    /**
     * @return the dimensions written on the same line, this one included
     */
    List<DrawnDimension> getRow(DrawnDimension dimension)
    {
        return dimension.row() == null ? List.of(dimension)
                : ((IBuilding) this.editorPart.getGraph()).getActiveSheet().getDrawnDimensions().stream()
                        .filter(aDimension -> dimension.row().equals(aDimension.row())).toList();
    }

    /**
     * @return a choice per style, the one they all have being checked
     */
    private List<JMenuItem> createStyleItems(List<DrawnDimension> dimensions)
    {
        List<JMenuItem> items = new ArrayList<JMenuItem>();
        ButtonGroup group = new ButtonGroup();
        for (DimensionStyle aStyle : DimensionStyle.values())
        {
            JRadioButtonMenuItem item = new JRadioButtonMenuItem(
                    PlanDrawing.getString("plan.choice.dimensionstyle." + aStyle.name().toLowerCase(Locale.ROOT)));
            item.setSelected(dimensions.stream().allMatch(aDimension -> aDimension.style() == aStyle));
            item.addActionListener(e -> setStyle(dimensions, aStyle));
            group.add(item);
            items.add(item);
        }
        return items;
    }

    /**
     * Gives dimensions of the sheet shown a style, as one undoable edit
     */
    void setStyle(List<DrawnDimension> dimensions, DimensionStyle style)
    {
        PlanSheet sheet = ((IBuilding) this.editorPart.getGraph()).getActiveSheet();
        CompoundEdit edit = new CompoundEdit();
        String before = sheet.getDimensionStylesText();
        for (DrawnDimension aDimension : dimensions)
        {
            IUndoableStateNode keeper = aDimension.node() != null ? aDimension.node()
                    : aDimension.key() == null ? aDimension.room().getOwner() : null;
            if (keeper == null)
            {
                sheet.getDimensionStyles().put(aDimension.key(), style, aDimension.usual());
                continue;
            }
            Object state = keeper.getUndoState();
            if (aDimension.node() != null)
            {
                aDimension.node().setStyle(style);
            }
            else
            {
                aDimension.room().setStyle(style);
            }
            PlanStateEdit change = new PlanStateEdit(List.of(keeper), List.of(state));
            if (change.isChanging())
            {
                edit.addEdit(change);
            }
        }
        String after = sheet.getDimensionStylesText();
        sheet.setDimensionStylesText(after);
        if (!Objects.equals(before, after))
        {
            edit.addEdit(new StylesEdit(sheet, before, after));
        }
        edit.end();
        if (edit.isSignificant())
        {
            BehaviorUtils.recordUndoableEdit(this.editorPart, edit);
        }
        repaint();
    }

    /**
     * Undoes and redoes the choice of the style of automatic dimensions, their sheet being shown
     */
    private static final class StylesEdit extends AbstractUndoableEdit
    {
        StylesEdit(PlanSheet sheet, String before, String after)
        {
            this.sheet = sheet;
            this.before = before;
            this.after = after;
        }

        @Override
        public void undo()
        {
            super.undo();
            apply(this.before);
        }

        @Override
        public void redo()
        {
            super.redo();
            apply(this.after);
        }

        private void apply(String text)
        {
            this.sheet.setDimensionStylesText(text);
            this.sheet.getBuilding().activate(this.sheet);
        }

        private final PlanSheet sheet;

        private final String before;

        private final String after;
    }

    /**
     * Changes what the wall carrying a dimension keeps about it, as one undoable edit
     */
    public void change(RoomDimension dimension, Runnable change)
    {
        WallNode owner = dimension.getOwner();
        if (owner == null)
        {
            return;
        }
        Object before = owner.getUndoState();
        change.run();
        PlanStateEdit edit = new PlanStateEdit(List.of(owner), List.of(before));
        if (edit.isChanging())
        {
            BehaviorUtils.recordUndoableEdit(this.editorPart, edit);
        }
        repaint();
    }

    @Override
    public void onMouseReleased(MouseEvent event)
    {
        if (this.isPressedOnDimension && this.draggedOwner == null)
        {
            // The release of the right click that opened the menu
            event.consume();
            return;
        }
        if (this.draggedOwner == null)
        {
            return;
        }
        event.consume();
        PlanStateEdit edit = new PlanStateEdit(List.of(this.draggedOwner), List.of(this.stateBefore));
        if (edit.isChanging())
        {
            BehaviorUtils.recordUndoableEdit(this.editorPart, edit);
        }
        this.draggedOwner = null;
        repaint();
    }

    @Override
    public void onMouseClicked(MouseEvent event)
    {
        if (this.isPressedOnDimension)
        {
            // A click on a dimension selects no element
            event.consume();
            this.isPressedOnDimension = false;
        }
    }

    @Override
    public void onPaint(Graphics2D g2)
    {
        RoomDimension dragged = this.draggedOwner == null ? null : findDragged();
        List<Line2D> lines = new ArrayList<Line2D>();
        if (dragged != null)
        {
            lines.addAll(dragged.getLines());
        }
        else if (this.selected != null || this.hovered != null)
        {
            DrawnDimension chosen = findAgain(this.selected);
            DrawnDimension under = findAgain(this.hovered);
            if (chosen != null)
            {
                lines.add(chosen.line());
            }
            if (under != null && !under.isSame(chosen) && under.node() == null)
            {
                lines.add(under.line());
            }
        }
        if (lines.isEmpty())
        {
            return;
        }
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        double zoom = this.editorPart.getZoomFactor();
        g2.setColor(HALO);
        g2.setStroke(new BasicStroke((float) (HALO_PIXELS / zoom), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (Line2D aLine : lines)
        {
            g2.draw(aLine);
        }
        g2.setColor(PlanDrawing.VIOLET);
        g2.setStroke(new BasicStroke((float) (1.4 / zoom)));
        for (Line2D aLine : lines)
        {
            g2.draw(aLine);
        }
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    private void repaint()
    {
        JComponent component = this.editorPart.getSwingComponent();
        component.invalidate();
        component.repaint();
    }

    private final IEditorPart editorPart;

    private final IGraphToolsBar graphToolsBar;

    private DrawnDimension hovered;

    /** The dimension clicked last, null once something else is */
    private DrawnDimension selected;

    private WallNode draggedOwner;

    private String draggedKey;

    private Object stateBefore;

    private boolean isPressedOnDimension;

    /** A dimension is caught this near its line, on the screen */
    private static final double HIT_PIXELS = 6;

    private static final double HALO_PIXELS = 8;

    private static final Color HALO = new Color(PlanDrawing.VIOLET.getRed(), PlanDrawing.VIOLET.getGreen(),
            PlanDrawing.VIOLET.getBlue(), 70);
}
