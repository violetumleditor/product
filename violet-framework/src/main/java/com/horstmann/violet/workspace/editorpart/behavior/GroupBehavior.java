package com.horstmann.violet.workspace.editorpart.behavior;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.swing.undo.AbstractUndoableEdit;
import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;

import com.horstmann.violet.framework.file.IGraphFile;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * The group action of the side bar: groups the selected nodes, or ungroups a selected group, as one undoable edit.
 * <p>
 * The nodes of a group (see {@link INode#getGroup()}) are selected together (see the selection handler), hence moved together.
 * A group is flat: grouping nodes of several groups merges them into one. While a group is selected, a dashed violet frame
 * surrounds it.
 * <p>
 * Nothing tells when the selection changes: like the style tools, the action reads it each time the diagram is painted and is
 * told whether it applies only when that changes.
 */
public class GroupBehavior extends AbstractEditorPartBehavior
{

    public GroupBehavior(IEditorPart editorPart, IGraphFile graphFile, IGraphToolsBar graphToolsBar)
    {
        this.editorPart = editorPart;
        this.graphFile = graphFile;
        this.graphToolsBar = graphToolsBar;
    }

    /**
     * @return true if the selected nodes are one group, which the action would ungroup
     */
    public boolean isGroupSelected()
    {
        List<INode> nodes = BehaviorUtils.getSelectedNodes(this.editorPart);
        if (nodes.isEmpty())
        {
            return false;
        }
        String group = nodes.get(0).getGroup();
        if (group == null)
        {
            return false;
        }
        for (INode aNode : nodes)
        {
            if (!group.equals(aNode.getGroup()))
            {
                return false;
            }
        }
        return true;
    }

    /**
     * @return true if the selected nodes can be grouped, or ungrouped
     */
    public boolean canGroupOrUngroup()
    {
        return isGroupSelected() || BehaviorUtils.getSelectedNodes(this.editorPart).size() >= 2;
    }

    /**
     * Ungroups the selected group, or else groups the selected nodes (two at least), as one undoable edit. They stay selected.
     */
    public void groupOrUngroup()
    {
        if (!canGroupOrUngroup())
        {
            return;
        }
        // Null to ungroup
        String newGroup = isGroupSelected() ? null : this.editorPart.getGraph().createGroupName();
        final Map<INode, String> groupsBefore = new HashMap<INode, String>();
        for (INode aNode : BehaviorUtils.getSelectedNodes(this.editorPart))
        {
            groupsBefore.put(aNode, aNode.getGroup());
        }
        setGroup(groupsBefore.keySet(), newGroup);
        this.graphFile.setSaveRequired();
        this.editorPart.getSwingComponent().repaint();
        BehaviorUtils.recordUndoableEdit(this.editorPart, new AbstractUndoableEdit()
        {
            @Override
            public void undo() throws CannotUndoException
            {
                super.undo();
                for (Map.Entry<INode, String> anEntry : groupsBefore.entrySet())
                {
                    anEntry.getKey().joinGroup(anEntry.getValue());
                }
            }

            @Override
            public void redo() throws CannotRedoException
            {
                super.redo();
                setGroup(groupsBefore.keySet(), newGroup);
            }
        });
    }

    /**
     * @param group the group the nodes join, null for them to leave their groups
     */
    private void setGroup(Collection<INode> nodes, String group)
    {
        for (INode aNode : nodes)
        {
            if (group == null)
            {
                aNode.leaveGroup();
            }
            else
            {
                aNode.joinGroup(group);
            }
        }
    }

    @Override
    public void onPaint(Graphics2D g2)
    {
        drawSelectedGroups(g2);
        boolean canGroup = canGroupOrUngroup();
        boolean isGroupSelected = isGroupSelected();
        List<Boolean> state = List.of(canGroup, isGroupSelected);
        if (state.equals(this.lastState))
        {
            return;
        }
        this.lastState = state;
        this.graphToolsBar.setGroupActionState(canGroup, isGroupSelected);
    }

    /**
     * Surrounds each group that has a selected node with a dashed violet frame, the same size on screen at any zoom
     */
    private void drawSelectedGroups(Graphics2D g2)
    {
        IGraph graph = this.editorPart.getGraph();
        Set<String> groups = new HashSet<String>();
        List<INode> firstMembers = new ArrayList<INode>();
        for (INode aNode : BehaviorUtils.getSelectedNodes(this.editorPart))
        {
            if (aNode.getGroup() != null && groups.add(aNode.getGroup()))
            {
                firstMembers.add(aNode);
            }
        }
        if (firstMembers.isEmpty())
        {
            return;
        }
        double zoom = this.editorPart.getZoomFactor();
        Graphics2D frameGraphics = (Graphics2D) g2.create();
        frameGraphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        frameGraphics.setColor(GROUP_FRAME_COLOR);
        Stroke dashes = new BasicStroke((float) (1 / zoom), BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10f,
                new float[] { (float) (5 / zoom), (float) (3 / zoom) }, 0f);
        frameGraphics.setStroke(dashes);
        double gap = GROUP_FRAME_GAP / zoom;
        double arc = GROUP_FRAME_ARC / zoom;
        for (INode aMember : firstMembers)
        {
            Rectangle2D bounds = null;
            for (INode aNode : graph.getGroupMembers(aMember))
            {
                Rectangle2D nodeBounds = getBoundsOnGraph(aNode);
                if (bounds == null)
                {
                    bounds = nodeBounds;
                }
                else
                {
                    bounds.add(nodeBounds);
                }
            }
            frameGraphics.draw(new RoundRectangle2D.Double(bounds.getX() - gap, bounds.getY() - gap, bounds.getWidth() + 2 * gap,
                    bounds.getHeight() + 2 * gap, arc, arc));
        }
        frameGraphics.dispose();
    }

    private Rectangle2D getBoundsOnGraph(INode node)
    {
        Point2D location = node.getLocationOnGraph();
        Rectangle2D bounds = node.getBounds();
        return new Rectangle2D.Double(location.getX(), location.getY(), bounds.getWidth(), bounds.getHeight());
    }

    private static final Color GROUP_FRAME_COLOR = new Color(0.7f, 0.4f, 0.7f);
    /** Room between the nodes of a group and its frame, in pixels on screen */
    private static final double GROUP_FRAME_GAP = 6;
    private static final double GROUP_FRAME_ARC = 10;

    private final IEditorPart editorPart;
    private final IGraphFile graphFile;
    private final IGraphToolsBar graphToolsBar;
    /** Whether the action applied and ungrouped, as told to the side bar last */
    private List<Boolean> lastState;

}
