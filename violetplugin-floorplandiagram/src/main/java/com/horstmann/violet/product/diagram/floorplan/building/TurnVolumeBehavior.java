package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Cursor;
import java.awt.Point;
import java.awt.event.MouseEvent;

import com.horstmann.violet.framework.util.KeyModifierUtil;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.behavior.AbstractEditorPartBehavior;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * Turns the building seen in volume by a drag of the mouse or the finger, with the selection tool: to the sides around it, up and
 * down to look at it from higher or lower; a double click brings back the first direction, a
 * click on a storey chooses its plan, seen in the small picture, a click beside the building unselects it. The navigation tool, or Ctrl, still moves
 * the view. Looking at it changes nothing in the plan: nothing to undo nor to save.
 */
public class TurnVolumeBehavior extends AbstractEditorPartBehavior
{
    public TurnVolumeBehavior(IEditorPart editorPart, IGraphToolsBar graphToolsBar, IBuilding building)
    {
        this.editorPart = editorPart;
        this.graphToolsBar = graphToolsBar;
        this.building = building;
    }

    private boolean isTurning(MouseEvent event)
    {
        GraphTool tool = this.graphToolsBar.getSelectedTool();
        return this.building.getActiveSheet() == this.building.getVolume() && !KeyModifierUtil.isCtrl(event)
                && (tool == null || GraphTool.SELECTION_TOOL.equals(tool));
    }

    @Override
    public void onMouseMoved(MouseEvent event)
    {
        if (isTurning(event))
        {
            this.editorPart.getSwingComponent().setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
            event.consume();
        }
    }

    @Override
    public void onMousePressed(MouseEvent event)
    {
        this.lastPoint = null;
        if (event.getButton() == MouseEvent.BUTTON1 && isTurning(event))
        {
            this.lastPoint = event.getLocationOnScreen();
            event.consume();
        }
    }

    @Override
    public void onMouseDragged(MouseEvent event)
    {
        if (this.lastPoint == null)
        {
            return;
        }
        event.consume();
        Point point = event.getLocationOnScreen();
        this.building.getVolume().setTurning(true);
        this.building.getVolume().turn(point.x - this.lastPoint.x, point.y - this.lastPoint.y);
        this.lastPoint = point;
        repaint();
    }

    @Override
    public void onMouseReleased(MouseEvent event)
    {
        if (this.lastPoint != null)
        {
            this.lastPoint = null;
            this.building.getVolume().setTurning(false);
            repaint();
            event.consume();
        }
    }

    @Override
    public void onMouseClicked(MouseEvent event)
    {
        if (event.getButton() == MouseEvent.BUTTON1 && isTurning(event))
        {
            event.consume();
            PlanSheet plan = this.building.getVolume().findPlan(this.editorPart.toGraphPoint(event.getPoint()));
            if (event.getClickCount() == 2)
            {
                this.building.getVolume().resetDirection();
                repaint();
            }
            else if (plan != null)
            {
                this.building.setLastPlan(plan);
                repaint();
            }
            else
            {
                this.building.unselectPlan();
                repaint();
            }
        }
    }

    private void repaint()
    {
        this.editorPart.getSwingComponent().invalidate();
        this.editorPart.getSwingComponent().repaint();
    }

    private final IEditorPart editorPart;

    private final IGraphToolsBar graphToolsBar;

    private final IBuilding building;

    private Point lastPoint;
}
