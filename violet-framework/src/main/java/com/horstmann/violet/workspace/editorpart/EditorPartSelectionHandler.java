/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.editorpart;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.ISelectable;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;

/**
 * The selected elements and tool. A node of a group (see {@link INode#getGroup()}) is selected and unselected with the other
 * nodes of its group, the node itself last, so that it stays the last selected element.
 */
public class EditorPartSelectionHandler implements IEditorPartSelectionHandler
{

    public void setSelectedElement(ISelectable selectableGraphElement)
    {
        this.selectedElements.clear();
        addSelectedElement(selectableGraphElement);
    }


    public void updateSelectedElements(ISelectable[] selectableGraphElement)
    {
        for (int i = 0; i < selectableGraphElement.length; i++)
        {
            if (isElementAlreadySelected(selectableGraphElement[i]))
            {
                addSelectedElement(selectableGraphElement[i]);
            }
        }
    }


    public void addSelectedElement(ISelectable selectableGraphElement)
    {
        for (ISelectable anElement : getGroupOf(selectableGraphElement))
        {
            this.selectedElements.remove(anElement);
            this.selectedElements.add(anElement);
        }
    }


    public void removeElementFromSelection(ISelectable selectableGraphElement)
    {
        for (ISelectable anElement : getGroupOf(selectableGraphElement))
        {
            this.selectedElements.remove(anElement);
        }
    }

    /**
     * @return the nodes of the group of an element, the element itself last; the element alone if it isn't in a group
     */
    private List<ISelectable> getGroupOf(ISelectable element)
    {
        List<ISelectable> result = new ArrayList<ISelectable>();
        if (element instanceof INode && ((INode) element).getGroup() != null)
        {
            INode node = (INode) element;
            IGraph graph = node.getGraph();
            if (graph != null)
            {
                result.addAll(graph.getGroupMembers(node));
                result.remove(node);
            }
        }
        result.add(element);
        return result;
    }

    public boolean isElementAlreadySelected(ISelectable selectableGraphElement)
    {
        if (this.selectedElements.contains(selectableGraphElement)) return true;
        return false;
    }

    public void clearSelection()
    {
        this.selectedElements.clear();
    }

    public ISelectable getLastSelectedElement()
    {
        return getLastElement(this.selectedElements);
    }


    public boolean isElementSelectedAtLeast()
    {
        return this.selectedElements.size() > 0;
    }


    public List<ISelectable> getSelectedElements()
    {
        return Collections.unmodifiableList(this.selectedElements);
    }

    @Override
    public GraphTool getSelectedTool()
    {
        return this.selectedTool;
    }

    @Override
    public void setSelectedTool(GraphTool graphTool)
    {
        this.selectedTool = graphTool;
    }
    
    private <T> T getLastElement(List<T> list)
    {
        int size = list.size();
        if (size <= 0)
        {
            return null;
        }
        return list.get(size - 1);
    }

    private List<ISelectable> selectedElements = new ArrayList<ISelectable>();
    
    private GraphTool selectedTool;

}
