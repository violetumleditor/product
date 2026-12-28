/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.editorpart.behavior;

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.swing.undo.AbstractUndoableEdit;
import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;

import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * The "send to the back" action of the side bar, as one undoable edit. It changes the order of the top-level nodes, from which
 * the graph draws them at the same Z (the oldest at the bottom): the selected ones come first, in their order. It doesn't change
 * the Z of their kind (a grouping area always stays below, a note above).
 * <p>
 * Nothing tells when the selection changes: like the style tools, the action reads it each time the diagram is painted and is
 * told whether it applies only when that changes.
 */
public class SendToBackBehavior extends AbstractEditorPartBehavior
{

    public SendToBackBehavior(IEditorPart editorPart, IGraphToolsBar graphToolsBar)
    {
        this.editorPart = editorPart;
        this.graphToolsBar = graphToolsBar;
    }

    /**
     * @return true if a top-level node is selected, which the action would send to the back
     */
    public boolean canSendToBack()
    {
        // From the selection, not from every node: asked at each paint, the order of all the nodes cost a third of a paint on a
        // large diagram in the web version (indexOf for each node, then a sort comparing ranks)
        IGraph graph = this.editorPart.getGraph();
        for (INode aNode : BehaviorUtils.getSelectedNodes(this.editorPart))
        {
            if (aNode.getParent() == null && graph.getRank(aNode) >= 0)
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Puts the selected top-level nodes below the other ones, keeping their order, as one undoable edit
     */
    public void sendToBack()
    {
        List<INode> selectedNodes = getSelectedTopLevelNodes();
        if (selectedNodes.isEmpty())
        {
            return;
        }
        final List<INode> orderBefore = getTopLevelNodes();
        final List<INode> orderAfter = new ArrayList<INode>(selectedNodes);
        for (INode aNode : orderBefore)
        {
            if (!orderAfter.contains(aNode))
            {
                orderAfter.add(aNode);
            }
        }
        if (orderAfter.equals(orderBefore))
        {
            return;
        }
        setTopLevelOrder(orderAfter);
        this.editorPart.getSwingComponent().repaint();
        BehaviorUtils.recordUndoableEdit(this.editorPart, new AbstractUndoableEdit()
        {
            @Override
            public void undo() throws CannotUndoException
            {
                super.undo();
                setTopLevelOrder(orderBefore);
            }

            @Override
            public void redo() throws CannotRedoException
            {
                super.redo();
                setTopLevelOrder(orderAfter);
            }
        });
    }

    @Override
    public void onPaint(Graphics2D g2)
    {
        boolean canSendToBack = canSendToBack();
        if (Boolean.valueOf(canSendToBack).equals(this.lastState))
        {
            return;
        }
        this.lastState = canSendToBack;
        this.graphToolsBar.setSendToBackActionState(canSendToBack);
    }

    /**
     * @return the selected nodes that lie on the graph itself, from the bottom to the top
     */
    private List<INode> getSelectedTopLevelNodes()
    {
        List<INode> result = new ArrayList<INode>();
        for (INode aNode : getTopLevelNodes())
        {
            if (this.editorPart.getSelectionHandler().isElementAlreadySelected(aNode))
            {
                result.add(aNode);
            }
        }
        return result;
    }

    /**
     * @return the nodes that lie on the graph itself, from the bottom to the top
     */
    private List<INode> getTopLevelNodes()
    {
        IGraph graph = this.editorPart.getGraph();
        List<INode> result = new ArrayList<INode>();
        for (INode aNode : graph.getAllNodes())
        {
            if (aNode.getParent() == null && graph.getRank(aNode) >= 0)
            {
                result.add(aNode);
            }
        }
        result.sort(Comparator.comparingInt(graph::getRank));
        return result;
    }

    /**
     * Puts the top-level nodes of the graph in this order
     */
    private void setTopLevelOrder(List<INode> order)
    {
        IGraph graph = this.editorPart.getGraph();
        for (int i = 0; i < order.size(); i++)
        {
            graph.changeParent(order.get(i), null, i);
        }
    }

    private final IEditorPart editorPart;
    private final IGraphToolsBar graphToolsBar;
    /** Whether the action applied, as told to the side bar last; null before the first paint */
    private Boolean lastState;

}
