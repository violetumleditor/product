package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Stroke;
import java.awt.Window;
import java.awt.event.MouseEvent;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.swing.JComponent;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;

import com.horstmann.violet.framework.dialog.DialogFactory;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.propertyeditor.CustomPropertyEditor;
import com.horstmann.violet.framework.util.GrabberUtils;
import com.horstmann.violet.product.diagram.abstracts.ISelectable;
import com.horstmann.violet.product.diagram.abstracts.Id;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.node.IUndoableStateNode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.IEditorPartBehaviorManager;
import com.horstmann.violet.workspace.editorpart.behavior.AbstractEditorPartBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.BehaviorUtils;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBarListener;

/**
 * Changes the roof selected alone, with the selection tool: its corners are dragged by their round handles, its sides by
 * themselves, attracted by the walls; a click on a side opens its settings (slope or gable, pitch, overhang, start), a right click
 * also adds or removes a corner. Beside each side, a label tells its overhang: dragged, it changes the one of this side only;
 * clicked, it opens the settings of the side. The rotation handle near its center turns its slopes and its ridge above the same
 * walls, which cut them, by steps of 15 degrees or along the walls, any angle with Shift. Also ends the fitting of a new roof to the walls under the mouse once it is dropped.
 */
public class EditRoofBehavior extends AbstractEditorPartBehavior
{
    public EditRoofBehavior(IEditorPart editorPart, IGraphToolsBar graphToolsBar, IBuilding building)
    {
        BeanInjector.getInjector().inject(this);
        this.editorPart = editorPart;
        this.graphToolsBar = graphToolsBar;
        this.building = building;
        // A roof dropped from the tools takes the walls under the mouse until it is released, the selection tool then coming back
        graphToolsBar.addListener(new IGraphToolsBarListener()
        {
            @Override
            public void toolSelectionChanged(GraphTool selectedTool)
            {
                building.getRoofs().settle();
            }
        });
    }

    private RoofNode getSelectedRoof()
    {
        GraphTool tool = this.graphToolsBar.getSelectedTool();
        List<ISelectable> selection = this.editorPart.getSelectionHandler().getSelectedElements();
        boolean isSelecting = tool == null || GraphTool.SELECTION_TOOL.equals(tool);
        return isSelecting && selection.size() == 1 && selection.get(0) instanceof RoofNode ? (RoofNode) selection.get(0) : null;
    }

    private int findCorner(RoofNode roof, MouseEvent event)
    {
        List<Point2D> corners = roof.getOutlineOnGraph();
        int found = -1;
        double nearest = CORNER_PIXELS;
        for (int i = 0; i < corners.size(); i++)
        {
            double distance = this.editorPart.toComponentPoint(corners.get(i)).distance(event.getPoint());
            if (distance <= nearest)
            {
                nearest = distance;
                found = i;
            }
        }
        return found;
    }

    private int findSide(RoofNode roof, MouseEvent event)
    {
        List<Point2D> corners = roof.getOutlineOnGraph();
        int found = -1;
        double nearest = SIDE_PIXELS;
        for (int i = 0; i < corners.size(); i++)
        {
            Point2D p = this.editorPart.toComponentPoint(corners.get(i));
            Point2D q = this.editorPart.toComponentPoint(corners.get((i + 1) % corners.size()));
            double distance = Line2D.ptSegDist(p.getX(), p.getY(), q.getX(), q.getY(), event.getX(), event.getY());
            if (distance <= nearest)
            {
                nearest = distance;
                found = i;
            }
        }
        return found;
    }

    /**
     * @return the label of the overhang under the mouse, as the number of its side; -1 for none
     */
    private int findOverhang(RoofNode roof, MouseEvent event)
    {
        Point2D mouse = this.editorPart.toGraphPoint(event.getPoint());
        for (int i = 0; i < roof.getSides().size(); i++)
        {
            Rectangle2D label = getOverhangLabel(roof, i);
            if (label != null && label.contains(mouse))
            {
                return i;
            }
        }
        return -1;
    }

    private Point2D getCenter(List<Point2D> corners)
    {
        Rectangle2D box = PlanGeometry.toPath(corners).getBounds2D();
        return corners.size() == 4 ? PlanGeometry.getCenter(corners) : new Point2D.Double(box.getCenterX(), box.getCenterY());
    }

    /**
     * @return the center of the handle turning a roof, on the graph: beside its center, where it is seen however large the roof is
     */
    private Point2D getRotationHandle(RoofNode roof)
    {
        List<Point2D> corners = roof.getOutlineOnGraph();
        Point2D center = this.isTurning() ? this.turnCenter : getCenter(corners);
        double direction = Math.toRadians(this.isTurning() ? this.turnDirection : roof.getSlopeDirection());
        double distance = ROTATION_STEM_PIXELS / this.editorPart.getZoomFactor();
        return new Point2D.Double(center.getX() + Math.cos(direction) * distance, center.getY() + Math.sin(direction) * distance);
    }

    private boolean isOnRotationHandle(RoofNode roof, MouseEvent event)
    {
        return roof.getKind() != RoofKind.FLAT
                && this.editorPart.toComponentPoint(getRotationHandle(roof)).distance(event.getPoint()) <= ROTATION_HIT_PIXELS;
    }

    private boolean isTurning()
    {
        return this.draggedRoof != null && this.turnCenter != null;
    }

    private void startTurning(RoofNode roof)
    {
        this.turnCenter = getCenter(this.outlineBefore);
        this.directionBefore = roof.getSlopeDirection();
        this.turnDirection = this.directionBefore;
        this.fittedOutline = isAlongWalls(this.outlineBefore) ? null : new RoofFitter(this.building, roof).fit(this.turnCenter);
    }

    /**
     * @return true if one of its sides at least follows a wall
     */
    private boolean isAlongWalls(List<Point2D> corners)
    {
        for (int i = 0; i < corners.size(); i++)
        {
            Point2D p = corners.get(i);
            Point2D q = corners.get((i + 1) % corners.size());
            double side = Math.toDegrees(Math.atan2(q.getY() - p.getY(), q.getX() - p.getX()));
            for (double aWall : getWallDirections())
            {
                if (Math.abs(Math.IEEEremainder(side - aWall, 180)) < 0.5)
                {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Turns the slopes of the roof from where they were at the press, above the same walls. An outline askew above the walls takes
     * theirs first.
     */
    private void turn(Point2D mouse, boolean isFree)
    {
        double turned = Math.toDegrees(Math.atan2(mouse.getY() - this.turnCenter.getY(), mouse.getX() - this.turnCenter.getX())
                - Math.atan2(this.pressPoint.getY() - this.turnCenter.getY(), this.pressPoint.getX() - this.turnCenter.getX()));
        double direction = this.directionBefore + turned;
        this.turnDirection = isFree ? direction : attractDirection(direction);
        this.draggedRoof.setUndoState(this.stateBefore.get(0));
        if (this.fittedOutline != null)
        {
            this.draggedRoof.setOutlineOnGraph(this.fittedOutline);
        }
        this.draggedRoof.turnSlopes(this.turnDirection - this.draggedRoof.getSlopeDirection());
    }

    private List<Double> getWallDirections()
    {
        List<Double> directions = new ArrayList<Double>();
        for (PlanLevel aLevel : this.building.getLevels())
        {
            for (INode aNode : aLevel.getAllNodes())
            {
                if (aNode instanceof WallNode)
                {
                    Point2D start = ((WallNode) aNode).getStartOnGraph();
                    Point2D end = ((WallNode) aNode).getEndOnGraph();
                    directions.add(Math.toDegrees(Math.atan2(end.getY() - start.getY(), end.getX() - start.getX())));
                }
            }
        }
        return directions;
    }

    /**
     * @return the direction of a wall, or across one, when near it, else a multiple of 15 degrees
     */
    private double attractDirection(double direction)
    {
        double best = Math.round(direction / ROTATION_STEP) * ROTATION_STEP;
        double reach = WALL_DEGREES;
        for (double aWall : getWallDirections())
        {
            double along = aWall + Math.round((direction - aWall) / 90) * 90;
            if (Math.abs(along - direction) < reach)
            {
                reach = Math.abs(along - direction);
                best = along;
            }
        }
        return best;
    }

    private String getOverhangText(RoofSide side)
    {
        return PlanDrawing.getString("plan.property.roofsideoverhang") + " " + PlanDrawing.formatCentimeters(side.overhang());
    }

    /**
     * @return the unit vector going out of the roof across a side
     */
    private double[] getOutward(List<Point2D> corners, int side)
    {
        Point2D p = corners.get(side);
        Point2D q = corners.get((side + 1) % corners.size());
        double length = Math.max(1e-9, p.distance(q));
        return new double[] { (q.getY() - p.getY()) / length, -(q.getX() - p.getX()) / length };
    }

    /**
     * @return where the overhang of a side is written, just beyond the edge of the roof, in the part of the plan the user sees; null
     *         where the side is too short on the screen
     */
    private Rectangle2D getOverhangLabel(RoofNode roof, int side)
    {
        double zoom = this.editorPart.getZoomFactor();
        List<Point2D> corners = roof.getOutlineOnGraph();
        RoofSide settings = roof.getSides().get(side);
        Point2D p = corners.get(side);
        Point2D q = corners.get((side + 1) % corners.size());
        if (p.distance(q) * zoom < LABELED_PIXELS)
        {
            return null;
        }
        double[] outward = getOutward(corners, side);
        double width = PlanDrawing.getTextWidth(getOverhangText(settings), 12 / zoom, true) + 14 / zoom;
        double height = 20 / zoom;
        Rectangle2D visible = PlanDrawing.getVisiblePart(this.editorPart);
        Point2D middle = PlanDrawing.getVisibleMiddle(p, q, visible);
        middle = middle == null ? new Point2D.Double((p.getX() + q.getX()) / 2, (p.getY() + q.getY()) / 2) : middle;
        double distance = settings.overhang() + (Math.abs(outward[0]) * width + Math.abs(outward[1]) * height) / 2 + LABEL_GAP / zoom;
        double x = middle.getX() + outward[0] * distance;
        double y = middle.getY() + outward[1] * distance;
        if (visible.contains(middle))
        {
            // Upon the edge rather than out of the view, or under the hint at its top
            x = Math.max(visible.getMinX() + width / 2, Math.min(visible.getMaxX() - width / 2, x));
            y = Math.max(visible.getMinY() + HINT_PIXELS / zoom + height / 2, Math.min(visible.getMaxY() - height / 2, y));
        }
        return new Rectangle2D.Double(x - width / 2, y - height / 2, width, height);
    }

    private Cursor getOverhangCursor(RoofNode roof, int side)
    {
        double[] outward = getOutward(roof.getOutlineOnGraph(), side);
        return Cursor.getPredefinedCursor(Math.abs(outward[0]) > Math.abs(outward[1]) ? Cursor.E_RESIZE_CURSOR : Cursor.N_RESIZE_CURSOR);
    }

    @Override
    public void onMouseMoved(MouseEvent event)
    {
        RoofNode roof = getSelectedRoof();
        int corner = roof == null ? -1 : findCorner(roof, event);
        boolean isOnRotation = roof != null && corner < 0 && isOnRotationHandle(roof, event);
        int overhang = roof == null || corner >= 0 || isOnRotation ? -1 : findOverhang(roof, event);
        int side = roof == null || corner >= 0 || overhang >= 0 || isOnRotation ? -1 : findSide(roof, event);
        if (corner != this.hoveredCorner || side != this.hoveredSide || overhang != this.hoveredOverhang
                || isOnRotation != this.isRotationHovered)
        {
            this.isRotationHovered = isOnRotation;
            this.hoveredCorner = corner;
            this.hoveredSide = side;
            this.hoveredOverhang = overhang;
            repaint();
        }
        if (isOnRotation)
        {
            this.editorPart.getSwingComponent().setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            event.consume();
        }
        else if (overhang >= 0)
        {
            this.editorPart.getSwingComponent().setCursor(getOverhangCursor(roof, overhang));
            event.consume();
        }
        else if (corner >= 0 || side >= 0)
        {
            this.editorPart.getSwingComponent().setCursor(Cursor.getPredefinedCursor(corner >= 0 ? Cursor.MOVE_CURSOR : Cursor.HAND_CURSOR));
            event.consume();
        }
    }

    @Override
    public void onMousePressed(MouseEvent event)
    {
        this.building.getRoofs().settle();
        this.draggedRoof = null;
        this.isMoved = false;
        RoofNode roof = getSelectedRoof();
        if (roof == null)
        {
            return;
        }
        int corner = findCorner(roof, event);
        boolean isOnRotation = corner < 0 && isOnRotationHandle(roof, event);
        int overhang = corner >= 0 || isOnRotation ? -1 : findOverhang(roof, event);
        int side = corner >= 0 || overhang >= 0 || isOnRotation ? -1 : findSide(roof, event);
        boolean isMenuAsked = event.getButton() == MouseEvent.BUTTON3
                && this.building.findNode(this.editorPart.toGraphPoint(event.getPoint())) == roof;
        if (corner < 0 && side < 0 && overhang < 0 && !isOnRotation && !isMenuAsked)
        {
            return;
        }
        event.consume();
        if (event.getButton() == MouseEvent.BUTTON3)
        {
            showMenu(roof, corner, Math.max(side, overhang), event.getPoint());
            return;
        }
        if (event.getButton() == MouseEvent.BUTTON1)
        {
            this.draggedRoof = roof;
            this.draggedCorner = corner;
            this.draggedSide = side;
            this.draggedOverhang = overhang;
            this.sidesBefore = roof.getSides();
            this.pressPoint = this.editorPart.toGraphPoint(event.getPoint());
            this.pressPointOnScreen = event.getLocationOnScreen();
            this.outlineBefore = roof.getOutlineOnGraph();
            rememberBefore(roof);
            this.turnCenter = null;
            if (isOnRotation)
            {
                startTurning(roof);
            }
        }
    }

    private void rememberBefore(RoofNode roof)
    {
        this.changedNodes = new ArrayList<IUndoableStateNode>(List.of(roof));
        this.stateBefore = PlanStateEdit.getStates(this.changedNodes);
    }

    @Override
    public void onMouseDragged(MouseEvent event)
    {
        if (this.draggedRoof == null)
        {
            return;
        }
        event.consume();
        if (!this.isMoved && this.pressPointOnScreen.distance(event.getLocationOnScreen()) < DRAG_PIXELS)
        {
            return;
        }
        this.isMoved = true;
        List<INode> moved = new ArrayList<INode>();
        this.changedNodes.forEach(aNode -> moved.add((INode) aNode));
        this.editorPart.startMoving(moved, Collections.<IEdge> emptyList());
        Point2D mouse = this.editorPart.toGraphPoint(event.getPoint());
        if (isTurning())
        {
            turn(mouse, event.isShiftDown());
            repaint();
            return;
        }
        if (this.draggedOverhang >= 0)
        {
            moveOverhang(mouse, event.isAltDown());
            repaint();
            return;
        }
        List<Point2D> outline = this.draggedCorner >= 0 ? moveCorner(mouse, event.isAltDown()) : moveSide(mouse, event.isAltDown());
        if (outline != null)
        {
            this.draggedRoof.setOutlineOnGraph(outline);
        }
        repaint();
    }

    /**
     * Changes the overhang of the side whose label is dragged, by steps of 5 cm unless it is free
     */
    private void moveOverhang(Point2D mouse, boolean isFree)
    {
        double[] outward = getOutward(this.outlineBefore, this.draggedOverhang);
        RoofSide side = this.sidesBefore.get(this.draggedOverhang);
        double overhang = side.overhang() + (mouse.getX() - this.pressPoint.getX()) * outward[0]
                + (mouse.getY() - this.pressPoint.getY()) * outward[1];
        int step = isFree ? 1 : OVERHANG_STEP;
        List<RoofSide> sides = new ArrayList<RoofSide>(this.sidesBefore);
        sides.set(this.draggedOverhang, side.withOverhang((int) Math.round(overhang / step) * step));
        this.draggedRoof.setSides(sides);
    }

    private List<Point2D> moveCorner(Point2D mouse, boolean isFree)
    {
        Point2D from = this.outlineBefore.get(this.draggedCorner);
        Point2D raw = new Point2D.Double(from.getX() + mouse.getX() - this.pressPoint.getX(), from.getY() + mouse.getY() - this.pressPoint.getY());
        PlanSnapper snapper = new PlanSnapper(this.building, this.editorPart.getZoomFactor(), List.of(this.draggedRoof));
        List<Point2D> outline = new ArrayList<Point2D>(this.outlineBefore);
        outline.set(this.draggedCorner, snapper.snap(raw, null, isFree));
        return outline;
    }

    /**
     * Moves a side across itself: the sides beside it get longer or shorter along their own direction
     */
    private List<Point2D> moveSide(Point2D mouse, boolean isFree)
    {
        int size = this.outlineBefore.size();
        Point2D p = this.outlineBefore.get(this.draggedSide);
        Point2D q = this.outlineBefore.get((this.draggedSide + 1) % size);
        double length = Math.max(1e-9, p.distance(q));
        double nx = -(q.getY() - p.getY()) / length;
        double ny = (q.getX() - p.getX()) / length;
        double shift = (mouse.getX() - this.pressPoint.getX()) * nx + (mouse.getY() - this.pressPoint.getY()) * ny;
        double best = Math.round(shift);
        double reach = isFree ? 0 : SNAP_PIXELS / this.editorPart.getZoomFactor();
        for (Point2D aCorner : new PlanSnapper(this.building, this.editorPart.getZoomFactor(), List.of(this.draggedRoof)).getCorners())
        {
            double toCorner = (aCorner.getX() - p.getX()) * nx + (aCorner.getY() - p.getY()) * ny;
            if (Math.abs(toCorner - shift) < reach)
            {
                reach = Math.abs(toCorner - shift);
                best = toCorner;
            }
        }
        Point2D before = this.outlineBefore.get((this.draggedSide + size - 1) % size);
        Point2D after = this.outlineBefore.get((this.draggedSide + 2) % size);
        Point2D origin = new Point2D.Double(p.getX() + nx * best, p.getY() + ny * best);
        Point2D direction = new Point2D.Double(q.getX() - p.getX(), q.getY() - p.getY());
        Point2D newP = PlanGeometry.intersect(origin, direction, before, new Point2D.Double(p.getX() - before.getX(), p.getY() - before.getY()));
        Point2D newQ = PlanGeometry.intersect(origin, direction, after, new Point2D.Double(q.getX() - after.getX(), q.getY() - after.getY()));
        if (newP == null || newQ == null || (newQ.getX() - newP.getX()) * direction.getX() + (newQ.getY() - newP.getY()) * direction.getY() <= 0)
        {
            return null;
        }
        List<Point2D> outline = new ArrayList<Point2D>(this.outlineBefore);
        outline.set(this.draggedSide, PlanGeometry.clean(newP));
        outline.set((this.draggedSide + 1) % size, PlanGeometry.clean(newQ));
        return outline;
    }

    @Override
    public void onMouseReleased(MouseEvent event)
    {
        RoofNode roof = this.draggedRoof;
        if (roof == null)
        {
            return;
        }
        event.consume();
        this.draggedRoof = null;
        this.turnCenter = null;
        if (this.isMoved)
        {
            record();
        }
        else if (this.draggedSide >= 0 || this.draggedOverhang >= 0)
        {
            int side = Math.max(this.draggedSide, this.draggedOverhang);
            SwingUtilities.invokeLater(() -> editSide(roof, side));
        }
        repaint();
    }

    /**
     * Its click is the one of the gesture just ended: nothing else opens
     */
    @Override
    public void onMouseClicked(MouseEvent event)
    {
        RoofNode roof = getSelectedRoof();
        if (roof != null && (isOnRotationHandle(roof, event) || findCorner(roof, event) >= 0 || findOverhang(roof, event) >= 0 || findSide(roof, event) >= 0))
        {
            event.consume();
        }
    }

    private void record()
    {
        PlanStateEdit edit = new PlanStateEdit(this.changedNodes, this.stateBefore);
        if (edit.isChanging())
        {
            BehaviorUtils.recordUndoableEdit(this.editorPart, edit);
        }
        repaint();
    }

    /**
     * Opens the settings of a side, whose changes show at once on the plan
     */
    void editSide(RoofNode roof, int side)
    {
        rememberBefore(roof);
        this.editedSide = side;
        repaint();
        JComponent component = this.editorPart.getSwingComponent();
        Window window = SwingUtilities.getWindowAncestor(component);
        CustomPropertyEditor sheet = new CustomPropertyEditor(new RoofSideSettings(roof, side),
                window == null ? Integer.MAX_VALUE : window.getWidth());
        sheet.addPropertyChangeListener(e -> repaint());
        JOptionPane optionPane = new JOptionPane(sheet.getAWTComponent());
        optionPane.setOpaque(true);
        this.dialogFactory.showDialog(optionPane, PlanDrawing.getString("plan.roof.side.title"), true);
        this.editedSide = -1;
        record();
    }

    private void showMenu(RoofNode roof, int corner, int side, Point point)
    {
        JPopupMenu menu = new JPopupMenu();
        if (side >= 0)
        {
            addItem(menu, "plan.roof.side.edit", () -> editSide(roof, side));
            addItem(menu, "plan.roof.gable.add", () -> addGable(roof, side, this.editorPart.toGraphPoint(point)));
            menu.getComponent(menu.getComponentCount() - 1).setEnabled(RoofFitter.canCarryGable(roof, side));
            addItem(menu, "plan.roof.corner.add", () -> change(roof, () -> roof.addCorner(side)));
        }
        else if (corner >= 0)
        {
            addItem(menu, "plan.roof.corner.remove", () -> change(roof, () -> roof.removeCorner(corner)));
            menu.getComponent(0).setEnabled(roof.getOutlineOnGraph().size() > 3);
        }
        addItem(menu, "plan.roof.turn", () -> change(roof, () -> roof.turnSlopes()));
        // The same slope on every side, or none: no ridge to turn
        menu.getComponent(menu.getComponentCount() - 1)
                .setEnabled(roof.getSides().stream().map(aSide -> aSide.withOverhang(0)).distinct().count() > 1);
        menu.show(this.editorPart.getSwingComponent(), point.x, point.y);
    }

    /**
     * Makes a gable on a facade: a roof of two slopes going into this one
     */
    public void addGable(RoofNode roof, int side, Point2D point)
    {
        RoofNode gable = new RoofNode(RoofKind.TWO_SLOPES);
        new RoofFitter(this.building, gable).layGable(roof, side, point);
        gable.setId(new Id());
        IEditorPartBehaviorManager behaviorManager = this.editorPart.getBehaviorManager();
        behaviorManager.fireBeforeAddingNodeAtPoint(gable, gable.getLocation());
        try
        {
            if (this.building.addNode(gable, gable.getLocation()))
            {
                this.editorPart.getSelectionHandler().setSelectedElement(gable);
            }
        }
        finally
        {
            behaviorManager.fireAfterAddingNodeAtPoint(gable, gable.getLocation());
            repaint();
        }
    }

    private void addItem(JPopupMenu menu, String key, Runnable action)
    {
        JMenuItem item = new JMenuItem(PlanDrawing.getString(key));
        item.addActionListener(e -> action.run());
        menu.add(item);
    }

    private void change(RoofNode roof, Runnable change)
    {
        rememberBefore(roof);
        change.run();
        record();
    }

    @Override
    public void onPaint(Graphics2D g2)
    {
        RoofNode roof = getSelectedRoof();
        if (roof == null)
        {
            return;
        }
        double zoom = this.editorPart.getZoomFactor();
        List<Point2D> corners = roof.getOutlineOnGraph();
        List<RoofSide> sides = roof.getSides();
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        int active = this.editedSide >= 0 ? this.editedSide : this.draggedRoof != null ? this.draggedSide : this.hoveredSide;
        for (int i = 0; i < corners.size(); i++)
        {
            Point2D p = corners.get(i);
            Point2D q = corners.get((i + 1) % corners.size());
            boolean isActive = i == active;
            g2.setColor(isActive ? ACTIVE : PlanDrawing.VIOLET);
            g2.setStroke(new BasicStroke((float) ((isActive ? 5 : 2) / zoom), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10,
                    sides.get(i).isSloping() ? null : new float[] { (float) (8 / zoom), (float) (6 / zoom) }, 0));
            g2.draw(new Line2D.Double(p, q));
            if (isActive)
            {
                RoofSide side = sides.get(i);
                String text = side.isSloping() ? PlanDrawing.getString("plan.choice.sidekind.slope") + " " + side.pitch() + " %"
                        : PlanDrawing.getString("plan.choice.sidekind.gable");
                text += " · " + PlanDrawing.formatCentimeters(p.distance(q));
                // Inside the roof, as its overhang is written outside
                double[] outward = getOutward(corners, i);
                double inside = Math.abs(outward[0]) * (PlanDrawing.getTextWidth(text, 12 / zoom, true) / 2 + 17 / zoom)
                        + Math.abs(outward[1]) * 20 / zoom;
                PlanDrawing.drawPill(g2, text, new Point2D.Double((p.getX() + q.getX()) / 2 - outward[0] * inside,
                        (p.getY() + q.getY()) / 2 - outward[1] * inside + PILL_SHIFT / zoom), zoom, false);
            }
        }
        paintOverhangs(g2, roof, corners, sides, zoom);
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
        if (this.draggedRoof != null && this.isMoved && this.draggedOverhang < 0 && !isTurning())
        {
            PlanGuides guides = new PlanGuides();
            PlanSnapper snapper = new PlanSnapper(this.building, zoom, List.of(this.draggedRoof));
            int moved = this.draggedCorner >= 0 ? this.draggedCorner : this.draggedSide;
            snapper.addGuides(guides, corners.get(moved), null);
            if (this.draggedCorner < 0)
            {
                snapper.addGuides(guides, corners.get((moved + 1) % corners.size()), null);
            }
            guides.draw(g2, zoom);
        }
        for (int i = 0; i < corners.size(); i++)
        {
            GrabberUtils.drawTransitionPointHandle(g2, corners.get(i), zoom, false,
                    i == (this.draggedRoof != null ? this.draggedCorner : this.hoveredCorner));
        }
        if (roof.getKind() == RoofKind.FLAT)
        {
            return;
        }
        Point2D handle = getRotationHandle(roof);
        GrabberUtils.drawRotationHandle(g2, isTurning() ? this.turnCenter : getCenter(corners), handle, zoom,
                this.isRotationHovered || isTurning());
        if (isTurning())
        {
            double degrees = ((this.turnDirection % 180) + 180) % 180;
            PlanDrawing.drawPill(g2, PlanDrawing.formatDegrees(degrees > 179.95 ? 0 : degrees), handle, zoom, false);
        }
    }

    /**
     * Writes the overhang of each side beside it; the one under the mouse is tied to the wall it is measured from
     */
    private void paintOverhangs(Graphics2D g2, RoofNode roof, List<Point2D> corners, List<RoofSide> sides, double zoom)
    {
        int active = this.draggedRoof != null ? this.draggedOverhang : this.hoveredOverhang;
        for (int i = 0; i < sides.size(); i++)
        {
            Rectangle2D label = getOverhangLabel(roof, i);
            if (label == null)
            {
                continue;
            }
            Point2D center = new Point2D.Double(label.getCenterX(), label.getCenterY());
            if (i == active)
            {
                double[] outward = getOutward(corners, i);
                double distance = (center.getX() - corners.get(i).getX()) * outward[0] + (center.getY() - corners.get(i).getY()) * outward[1];
                g2.setColor(PlanDrawing.VIOLET);
                g2.setStroke(new BasicStroke((float) (2 / zoom)));
                g2.draw(new Line2D.Double(center.getX() - outward[0] * distance, center.getY() - outward[1] * distance,
                        center.getX() - outward[0] * (distance - sides.get(i).overhang()),
                        center.getY() - outward[1] * (distance - sides.get(i).overhang())));
            }
            PlanDrawing.drawPill(g2, getOverhangText(sides.get(i)), new Point2D.Double(center.getX(), center.getY() + PILL_SHIFT / zoom),
                    zoom, i != active);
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

    private final IBuilding building;

    private int hoveredCorner = -1;

    private int hoveredSide = -1;

    /** The side whose overhang is under the mouse, by its label */
    private int hoveredOverhang = -1;

    /** The side whose settings are open, -1 for none */
    private int editedSide = -1;

    private RoofNode draggedRoof;

    private int draggedCorner = -1;

    private int draggedSide = -1;

    private int draggedOverhang = -1;

    private List<RoofSide> sidesBefore;

    private boolean isMoved;

    private boolean isRotationHovered;

    /** The center the roof turns around, null if it isn't being turned */
    private Point2D turnCenter;

    /** The direction of the ridge of the turned roof, in degrees, at the press then now */
    private double directionBefore;

    private double turnDirection;

    /** The outline of the walls under the turned roof, null if it follows them already */
    private List<Point2D> fittedOutline;

    private List<IUndoableStateNode> changedNodes;

    private Point2D pressPoint;

    private Point pressPointOnScreen;

    private List<Point2D> outlineBefore;

    private List<Object> stateBefore;

    @InjectedBean
    private DialogFactory dialogFactory;

    private static final double CORNER_PIXELS = 10;

    private static final double SIDE_PIXELS = 7;

    private static final double SNAP_PIXELS = 10;

    /** Length on the screen a side needs for its overhang to be written */
    private static final double LABELED_PIXELS = 50;

    private static final double LABEL_GAP = 8;

    /** Height the hint takes at the top of the view */
    private static final double HINT_PIXELS = 38;

    /** How far above the point given to it a pill is drawn */
    private static final double PILL_SHIFT = 22;

    private static final int OVERHANG_STEP = 5;

    /** Distance on the screen from the center of the roof to its rotation handle */
    private static final double ROTATION_STEM_PIXELS = 46;

    private static final double ROTATION_HIT_PIXELS = 14;

    private static final double ROTATION_STEP = 15;

    /** How near the direction of a wall the roof is laid along it, in degrees */
    private static final double WALL_DEGREES = 4;

    private static final double DRAG_PIXELS = 4;

    private static final Color ACTIVE = new Color(0x0F9D8A);
}
