/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.editorpart.behavior;

import java.util.ArrayList;

import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.IEditorPartBehaviorManager;
import com.horstmann.violet.workspace.editorpart.IEditorPartSelectionHandler;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * Selects everything on the diagram
 */
public class SelectAllBehavior extends AbstractEditorPartBehavior
{
    private final IEditorPart editorPart;

    private final IGraphToolsBar graphToolsBar;

    public SelectAllBehavior(IEditorPart editorPart, IGraphToolsBar graphToolsBar)
    {
        this.editorPart = editorPart;
        this.graphToolsBar = graphToolsBar;
    }

    public void selectAllGraphElements()
    {
        IGraph graph = this.editorPart.getGraph();
        if (graph.getAllNodes().isEmpty() && graph.getAllEdges().isEmpty())
        {
            return;
        }
        IEditorPartSelectionHandler selection = this.editorPart.getSelectionHandler();
        IEditorPartBehaviorManager behaviors = this.editorPart.getBehaviorManager();
        selection.clearSelection();
        // Copies: a behavior may change the graph
        for (INode node : new ArrayList<INode>(graph.getAllNodes()))
        {
            selection.addSelectedElement(node);
            behaviors.fireOnNodeSelected(node);
        }
        for (IEdge edge : new ArrayList<IEdge>(graph.getAllEdges()))
        {
            selection.addSelectedElement(edge);
            behaviors.fireOnEdgeSelected(edge);
        }
        this.editorPart.getSwingComponent().invalidate();
        this.graphToolsBar.reset();
    }
}
