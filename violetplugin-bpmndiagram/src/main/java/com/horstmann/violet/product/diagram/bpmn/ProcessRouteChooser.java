/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.bpmn;

import com.horstmann.violet.product.diagram.abstracts.edge.AutoRouteChooser;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.edge.SegmentedLineEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;

/**
 * Routes the automatic sequence and message flows together, a gateway being a decision (see {@link AutoRouteChooser}).
 */
class ProcessRouteChooser extends AutoRouteChooser
{

    /**
     * @param edge the flow to route
     */
    ProcessRouteChooser(SegmentedLineEdge edge)
    {
        super(edge);
    }

    @Override
    protected boolean isRoutedKind(IEdge anEdge)
    {
        return anEdge instanceof ProcessSequenceFlowEdge || anEdge instanceof ProcessMessageFlowEdge;
    }

    @Override
    protected boolean isDecision(INode node)
    {
        return node instanceof ProcessGatewayNode;
    }

}
