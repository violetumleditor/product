/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.state;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

import com.horstmann.violet.product.diagram.abstracts.AbstractGraph;
import com.horstmann.violet.product.diagram.abstracts.ConnectionRule;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.common.ContainerNode;
import com.horstmann.violet.product.diagram.common.FreeTextNode;
import com.horstmann.violet.product.diagram.common.AbstractBasicShapeNode;
import com.horstmann.violet.product.diagram.common.LineNode;
import com.horstmann.violet.product.diagram.common.MarkerNode;
import com.horstmann.violet.product.diagram.common.ImageNode;
import com.horstmann.violet.product.diagram.common.GenericEdge;
import com.horstmann.violet.product.diagram.common.NoteNode;

/**
 * An UML state diagram.
 */
public class StateDiagramGraph extends AbstractGraph
{
    /**
     * Its elements are placed only by the user, and an edge only depends on its nodes and the edges sharing them: what doesn't
     * move during a drag can be drawn once
     */
    @Override
    protected LayeredDrawing getLayeredDrawing()
    {
        return LayeredDrawing.NEIGHBORS;
    }

    public List<INode> getNodePrototypes()
    {
        return NODE_PROTOTYPES;
    }

    public List<IEdge> getEdgePrototypes()
    {
        return EDGE_PROTOTYPES;
    }

    @Override
    protected List<ConnectionRule> getConnectionRules()
    {
        return CONNECTION_RULES;
    }

    private static final List<INode> NODE_PROTOTYPES = new ArrayList<INode>();

    private static final List<IEdge> EDGE_PROTOTYPES = new ArrayList<IEdge>();

    /**
     * Start node type, end node type, edge types that can go from the first to the second, as in UML: the initial pseudostate
     * leads to a state, states change into states or end in the final state; nothing goes into the initial pseudostate nor out of
     * the final state.
     */
    private static final List<ConnectionRule> CONNECTION_RULES = List.of(
            new ConnectionRule(CircularInitialStateNode.class, StateNode.class, StateTransitionEdge.class),
            new ConnectionRule(StateNode.class, StateNode.class, StateTransitionEdge.class),
            new ConnectionRule(StateNode.class, CircularFinalStateNode.class, StateTransitionEdge.class));

    static
    {
        ResourceBundle rs = ResourceBundle.getBundle(StateDiagramConstant.STATE_DIAGRAM_STRINGS, Locale.getDefault());
        
        CircularInitialStateNode circularInitialStateNode = new CircularInitialStateNode();
        circularInitialStateNode.setToolTip(rs.getString("node1.tooltip"));
        NODE_PROTOTYPES.add(circularInitialStateNode);
        
        StateNode stateNode = new StateNode();
        stateNode.setToolTip(rs.getString("node0.tooltip"));
        NODE_PROTOTYPES.add(stateNode);
        
        CircularFinalStateNode circularFinalStateNode = new CircularFinalStateNode();
        circularFinalStateNode.setToolTip(rs.getString("node2.tooltip"));
        NODE_PROTOTYPES.add(circularFinalStateNode);
        
        NoteNode noteNode = new NoteNode();
        noteNode.setToolTip(rs.getString("node3.tooltip"));
        NODE_PROTOTYPES.add(noteNode);

        ImageNode imageNode = new ImageNode();
        imageNode.setToolTip(rs.getString("image.tooltip"));
        NODE_PROTOTYPES.add(imageNode);

        ContainerNode containerNode = new ContainerNode();
        containerNode.setToolTip(rs.getString("node4.tooltip"));
        containerNode.enableToolIcon();
        NODE_PROTOTYPES.add(containerNode);

        FreeTextNode freeTextNode = new FreeTextNode();
        freeTextNode.setToolTip(rs.getString("freetext.tooltip"));
        freeTextNode.enableToolIcon();
        NODE_PROTOTYPES.add(freeTextNode);

        NODE_PROTOTYPES.add(MarkerNode.createToolPrototype());
        NODE_PROTOTYPES.add(LineNode.createToolPrototype());
        NODE_PROTOTYPES.addAll(AbstractBasicShapeNode.createToolPrototypes());

        StateTransitionEdge stateTransitionEdge = new StateTransitionEdge();
        stateTransitionEdge.setToolTip(rs.getString("edge0.tooltip"));
        EDGE_PROTOTYPES.add(stateTransitionEdge);
        
        EDGE_PROTOTYPES.addAll(GenericEdge.createToolPrototypes());
    }

}
