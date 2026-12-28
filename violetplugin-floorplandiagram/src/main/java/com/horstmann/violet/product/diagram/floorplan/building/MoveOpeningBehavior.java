package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import javax.swing.JComponent;
import javax.swing.undo.AbstractUndoableEdit;

import com.horstmann.violet.framework.util.KeyModifierUtil;
import com.horstmann.violet.product.diagram.abstracts.ISelectable;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.behavior.AbstractEditorPartBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.BehaviorUtils;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * Drags a door or a window along its wall, onto another wall or out of any wall, where it lies on the plan by itself, with the
 * selection tool; one undoable edit per drag. Shows with which openings it lines up meanwhile, also when it is dragged from the
 * tools. Its press is left to the behaviors of every diagram, which select it.
 */
public class MoveOpeningBehavior extends AbstractEditorPartBehavior
{
    public MoveOpeningBehavior(IEditorPart editorPart, IGraphToolsBar graphToolsBar)
    {
        this.editorPart = editorPart;
        this.graphToolsBar = graphToolsBar;
    }

    @Override
    public void onMousePressed(MouseEvent event)
    {
        this.opening = null;
        this.isDragged = false;
        GraphTool tool = this.graphToolsBar.getSelectedTool();
        if ((tool != null && !GraphTool.SELECTION_TOOL.equals(tool)) || event.getButton() != MouseEvent.BUTTON1
                || event.getClickCount() > 1 || KeyModifierUtil.isCtrl(event))
        {
            return;
        }
        Point2D point = this.editorPart.toGraphPoint(event.getPoint());
        INode node = this.editorPart.getGraph().findNode(point);
        if (!(node instanceof OpeningNode) || !(node.getGraph() instanceof PlanSheet)
                || this.editorPart.getGraph().findEdge(point) != null)
        {
            return;
        }
        List<ISelectable> selection = this.editorPart.getSelectionHandler().getSelectedElements();
        if (selection.size() > 1 && selection.contains(node))
        {
            return; // dragged with the rest of the selection
        }
        this.opening = (OpeningNode) node;
        this.pressPoint = point;
        this.centerBefore = this.opening.getCutPoint(0.5);
        this.placeBefore = new Place(this.opening);
    }

    @Override
    public void onMouseDragged(MouseEvent event)
    {
        if (this.opening == null)
        {
            return;
        }
        event.consume();
        Point2D point = this.editorPart.toGraphPoint(event.getPoint());
        if (!this.isDragged && point.distance(this.pressPoint) * this.editorPart.getZoomFactor() < DRAG_PIXELS)
        {
            return;
        }
        this.isDragged = true;
        this.editorPart.startMoving(Collections.<INode> singletonList(this.opening), Collections.<IEdge> emptyList());
        ((PlanSheet) this.opening.getGraph()).dragOpening(this.opening,
                new Point2D.Double(this.centerBefore.getX() + point.getX() - this.pressPoint.getX(),
                        this.centerBefore.getY() + point.getY() - this.pressPoint.getY()));
        repaint();
    }

    @Override
    public void onMouseReleased(MouseEvent event)
    {
        OpeningNode dropped = this.opening;
        this.opening = null;
        if (dropped == null || !this.isDragged)
        {
            return;
        }
        this.isDragged = false;
        WallNode wall = dropped.getWall();
        if (wall != dropped.getParentWall())
        {
            double offset = dropped.getOffsetAlong();
            dropped.getGraph().changeParent(dropped, getHolder(wall), wall == this.placeBefore.wall ? this.placeBefore.rank : -1);
            dropped.putAt(offset);
        }
        Place placeAfter = new Place(dropped);
        if (!placeAfter.isSame(this.placeBefore))
        {
            BehaviorUtils.recordUndoableEdit(this.editorPart, new MoveEdit(dropped, this.placeBefore, placeAfter));
        }
        repaint();
    }

    /**
     * Where an opening is: in a wall, or on the plan by itself
     */
    private static final class Place
    {
        Place(OpeningNode opening)
        {
            this.wall = opening.getParentWall();
            this.rank = opening.getGraph().getRank(opening);
            this.holder = opening.getParent();
            this.offset = opening.getOffset();
            this.center = opening.getCutPoint(0.5);
        }

        boolean isSame(Place other)
        {
            return this.wall == other.wall && (this.wall != null ? Objects.equals(this.offset, other.offset) : this.center.equals(other.center));
        }

        void putBack(OpeningNode opening)
        {
            opening.getGraph().changeParent(opening, this.holder, this.rank);
            if (this.wall != null)
            {
                opening.putAt(this.offset);
            }
            else
            {
                opening.moveTo(this.center);
            }
        }

        final WallNode wall;

        /** The wall itself, or the dormer it is the front of */
        final INode holder;

        final int rank;

        /** Null while its dormer places it */
        final Double offset;

        final Point2D center;
    }

    private static final class MoveEdit extends AbstractUndoableEdit
    {
        MoveEdit(OpeningNode opening, Place before, Place after)
        {
            this.opening = opening;
            this.before = before;
            this.after = after;
        }

        @Override
        public void undo()
        {
            super.undo();
            this.before.putBack(this.opening);
        }

        @Override
        public void redo()
        {
            super.redo();
            this.after.putBack(this.opening);
        }

        private final OpeningNode opening;

        private final Place before;

        private final Place after;
    }

    private INode getHolder(WallNode wall)
    {
        return wall instanceof DormerFront ? ((DormerFront) wall).getDormer() : wall;
    }

    private OpeningNode findDraggedOpening()
    {
        if (this.opening != null)
        {
            return this.isDragged ? this.opening : null;
        }
        // Dragged from the tools
        for (INode aNode : this.editorPart.getGraph().getAllNodes())
        {
            if (aNode instanceof OpeningNode && ((OpeningNode) aNode).isShownInAnotherWall())
            {
                return (OpeningNode) aNode;
            }
        }
        return null;
    }

    @Override
    public void onPaint(Graphics2D g2)
    {
        OpeningNode shown = findDraggedOpening();
        if (shown == null || !(shown.getGraph() instanceof PlanSheet))
        {
            return;
        }
        PlanGuides guides = new PlanGuides();
        new OpeningAlignment(shown, ((PlanSheet) shown.getGraph()).getFacingOpenings()).addTo(guides);
        guides.draw(g2, this.editorPart.getZoomFactor());
    }

    private void repaint()
    {
        JComponent component = this.editorPart.getSwingComponent();
        component.invalidate();
        component.repaint();
    }

    private final IEditorPart editorPart;

    private final IGraphToolsBar graphToolsBar;

    /** The opening under the press, null between two gestures */
    private OpeningNode opening;

    private Point2D pressPoint;

    private Point2D centerBefore;

    private Place placeBefore;

    private boolean isDragged;

    private static final double DRAG_PIXELS = 3;
}
