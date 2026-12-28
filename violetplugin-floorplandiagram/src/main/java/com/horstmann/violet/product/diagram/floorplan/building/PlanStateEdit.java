package com.horstmann.violet.product.diagram.floorplan.building;

import java.util.ArrayList;
import java.util.List;

import javax.swing.undo.AbstractUndoableEdit;

import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.node.IUndoableStateNode;

/**
 * Undoes and redoes a gesture that changed elements of a plan (ends of walls moved, a wall turned), by their states before and
 * after it
 */
public class PlanStateEdit extends AbstractUndoableEdit
{
    /**
     * @param nodes the changed elements
     * @param before their states before the gesture, in the same order
     */
    public PlanStateEdit(List<? extends IUndoableStateNode> nodes, List<Object> before)
    {
        this.nodes = new ArrayList<IUndoableStateNode>(nodes);
        this.before = new ArrayList<Object>(before);
        this.after = getStates(nodes);
    }

    /**
     * @return the states of some elements
     */
    public static List<Object> getStates(List<? extends IUndoableStateNode> nodes)
    {
        List<Object> states = new ArrayList<Object>();
        for (IUndoableStateNode aNode : nodes)
        {
            states.add(aNode.getUndoState());
        }
        return states;
    }

    /**
     * @return true if the gesture changed something
     */
    public boolean isChanging()
    {
        return !this.before.equals(this.after);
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

    private void apply(List<Object> states)
    {
        for (int i = 0; i < this.nodes.size(); i++)
        {
            this.nodes.get(i).setUndoState(states.get(i));
        }
        // The change is seen: the sheet of these elements is shown
        IGraph graph = this.nodes.isEmpty() ? null : ((INode) this.nodes.get(0)).getGraph();
        IBuilding building = graph instanceof PlanSheet ? ((PlanSheet) graph).getBuilding() : null;
        // Every plan is seen on the section, the facades and in the volume
        if (building != null && !(building.getActiveSheet() instanceof PlanSection) && building.getActiveSheet() != building.getVolume())
        {
            building.activate((PlanSheet) graph);
        }
    }

    private final List<IUndoableStateNode> nodes;

    private final List<Object> before;

    private final List<Object> after;
}
