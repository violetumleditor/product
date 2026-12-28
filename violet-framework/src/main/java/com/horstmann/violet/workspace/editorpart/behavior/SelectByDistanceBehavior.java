/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.editorpart.behavior;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.IEditorPartBehaviorManager;
import com.horstmann.violet.workspace.editorpart.IEditorPartSelectionHandler;

/**
 * Walks through the elements of the diagram in reading order, from the selected one: to the next one, the previous one...
 *
 * @author Alexandre de Pellegrin
 */
public class SelectByDistanceBehavior extends AbstractEditorPartBehavior
{
    /** From top to bottom, then from left to right */
    private static final Comparator<Object> READING_ORDER = Comparator.comparing(SelectByDistanceBehavior::getPlace,
            Comparator.comparingDouble(Point2D::getY).thenComparingDouble(Point2D::getX));

    private final IEditorPart editorPart;

    public SelectByDistanceBehavior(IEditorPart editorPart)
    {
        this.editorPart = editorPart;
    }

    /**
     * @param step how many elements further in reading order (1 for the next one, -1 for the previous one), coming back to the first
     *            one after the last; without selection, the first one is selected
     */
    public void selectAnotherGraphElement(int step)
    {
        IGraph graph = this.editorPart.getGraph();
        List<Object> elements = Stream.concat(graph.getAllNodes().stream(), graph.getAllEdges().stream()).sorted(READING_ORDER)
                .collect(Collectors.toList());
        if (elements.isEmpty())
        {
            return;
        }
        IEditorPartSelectionHandler selection = this.editorPart.getSelectionHandler();
        Object current = selection.isElementSelectedAtLeast() ? selection.getLastSelectedElement() : null;
        int rank = current == null ? 0 : Math.floorMod(elements.indexOf(current) + step, elements.size());
        select(elements.get(rank), selection, this.editorPart.getBehaviorManager());
        this.editorPart.getSwingComponent().invalidate();
    }

    private static void select(Object element, IEditorPartSelectionHandler selection, IEditorPartBehaviorManager behaviors)
    {
        if (element instanceof INode)
        {
            INode node = (INode) element;
            selection.setSelectedElement(node);
            behaviors.fireOnNodeSelected(node);
        }
        else
        {
            IEdge edge = (IEdge) element;
            selection.setSelectedElement(edge);
            behaviors.fireOnEdgeSelected(edge);
        }
    }

    /**
     * @return the top left corner of a node, the start of an edge
     */
    private static Point2D getPlace(Object element)
    {
        if (element instanceof IEdge)
        {
            return ((IEdge) element).getConnectionPoints().getP1();
        }
        Rectangle2D bounds = ((INode) element).getBounds();
        return new Point2D.Double(bounds.getX(), bounds.getY());
    }
}
