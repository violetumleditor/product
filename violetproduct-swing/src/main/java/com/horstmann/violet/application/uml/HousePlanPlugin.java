/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.uml;

import java.util.List;
import java.util.ResourceBundle;

import com.horstmann.violet.framework.plugin.IDiagramPlugin;
import com.horstmann.violet.product.diagram.abstracts.AbstractGraph;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;

/**
 * What Violet UML Editor knows of a plan of a house: its name, so that such a file leads to Violet Home Editor. It never draws one,
 * and depends on nothing of that application.
 */
final class HousePlanPlugin implements IDiagramPlugin
{
    @Override
    public String getDescription()
    {
        return "Plan of a house, opened by another application";
    }

    @Override
    public String getProvider()
    {
        return "Alexandre de Pellegrin";
    }

    @Override
    public String getVersion()
    {
        return "1.0.0";
    }

    @Override
    public String getName()
    {
        return ResourceBundle.getBundle(HousePlanPlugin.class.getName()).getString("name");
    }

    @Override
    public List<String> getPath()
    {
        return List.of();
    }

    @Override
    public Class<? extends IGraph> getGraphClass()
    {
        return FloorPlanDiagramGraph.class;
    }

    /** Only its name counts: it is the root element of the files */
    private static final class FloorPlanDiagramGraph extends AbstractGraph
    {
        private static final long serialVersionUID = 1L;

        @Override
        public List<INode> getNodePrototypes()
        {
            return List.of();
        }

        @Override
        public List<IEdge> getEdgePrototypes()
        {
            return List.of();
        }
    }
}
