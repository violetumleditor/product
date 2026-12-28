/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.electrical;

import java.util.ArrayList;
import java.util.List;

import com.horstmann.violet.framework.shape.ShapeToolFactory;
import com.horstmann.violet.framework.shape.library.ascii.AsciiLibraryImporter;
import com.horstmann.violet.product.diagram.abstracts.AbstractGraph;
import com.horstmann.violet.product.diagram.abstracts.ToolCategory;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.common.GenericEdge;
import com.horstmann.violet.product.diagram.common.ShapeNode;

/**
 * An electrical schematic: the equipment of an electrical installation linked by their terminals, drawn in ASCII in the library file below (see {@link ShapeNode}) in the color of the links while no color is chosen, linked by the generic edges
 */
public class ElectricalDiagramGraph extends AbstractGraph
{

    /**
     * Its shapes are placed only by the user, and a link only depends on its nodes and the links sharing them (pins included):
     * what doesn't move during a drag can be drawn once
     */
    @Override
    protected LayeredDrawing getLayeredDrawing()
    {
        return LayeredDrawing.NEIGHBORS;
    }

    @Override
    public List<INode> getNodePrototypes()
    {
        return NODE_PROTOTYPES;
    }

    @Override
    public List<IEdge> getEdgePrototypes()
    {
        return EDGE_PROTOTYPES;
    }

    @Override
    public List<ToolCategory> getToolCategories()
    {
        return TOOL_CATEGORIES;
    }

    /** The libraries of shapes, loaded in this order: one section of the side bar each */
    private static final List<ToolCategory> TOOL_CATEGORIES = new ShapeToolFactory().createToolCategories(AsciiLibraryImporter.load(
            ElectricalDiagramGraph.class.getResource("/shapes/electrical/electrical.ascii-shapes.txt")));

    private static final List<INode> NODE_PROTOTYPES = new ShapeToolFactory().createNodePrototypes(TOOL_CATEGORIES);

    private static final List<IEdge> EDGE_PROTOTYPES = new ArrayList<IEdge>(GenericEdge.createToolPrototypes());

}
