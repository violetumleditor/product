/*
 Violet - A program for editing UML diagrams.

 Copyright (C) 2007 Cay S. Horstmann (http://horstmann.com)
 Alexandre de Pellegrin (http://alexdp.free.fr);

 This program is free software; you can redistribute it and/or modify
 it under the terms of the GNU General Public License as published by
 the Free Software Foundation; either version 2 of the License, or
 (at your option) any later version.

 This program is distributed in the hope that it will be useful,
 but WITHOUT ANY WARRANTY; without even the implied warranty of
 MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 GNU General Public License for more details.

 You should have received a copy of the GNU General Public License
 along with this program; if not, write to the Free Software
 Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA  02111-1307  USA
 */

package com.horstmann.violet.product.diagram.usecase;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

import com.horstmann.violet.product.diagram.abstracts.AbstractGraph;
import com.horstmann.violet.product.diagram.abstracts.ConnectionRule;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.property.ArrowHead;
import com.horstmann.violet.product.diagram.abstracts.property.BentStyle;
import com.horstmann.violet.product.diagram.abstracts.property.LineStyle;
import com.horstmann.violet.product.diagram.common.ContainerNode;
import com.horstmann.violet.product.diagram.common.FreeTextNode;
import com.horstmann.violet.product.diagram.common.AbstractBasicShapeNode;
import com.horstmann.violet.product.diagram.common.LineNode;
import com.horstmann.violet.product.diagram.common.MarkerNode;
import com.horstmann.violet.product.diagram.common.ImageNode;
import com.horstmann.violet.product.diagram.common.GenericEdge;
import com.horstmann.violet.product.diagram.common.NoteNode;

/**
 * A UML use case diagram.
 */
public class UseCaseDiagramGraph extends AbstractGraph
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

    /**
     * The four edges share one class: told apart by their look, as the user sees them. Dotted: include or extend, which follow
     * the same rules; a white triangle: generalization; else communication.
     */
    @Override
    protected IEdge getPrototypeOf(IEdge edge)
    {
        if (!(edge instanceof UseCaseRelationshipEdge))
        {
            return super.getPrototypeOf(edge);
        }
        UseCaseRelationshipEdge relationship = (UseCaseRelationshipEdge) edge;
        if (LineStyle.DOTTED.equals(relationship.getLineStyle()))
        {
            return EXTEND;
        }
        if (ArrowHead.TRIANGLE.equals(relationship.getEndArrowHead()))
        {
            return GENERALIZATION;
        }
        return COMMUNICATION;
    }

    private static final List<INode> NODE_PROTOTYPES = new ArrayList<INode>();

    private static final List<IEdge> EDGE_PROTOTYPES = new ArrayList<IEdge>();

    /*
     * The four edges of the diagram share the same class and differ by their properties (set in the static block): the rules
     * name them by their prototype.
     */
    private static final UseCaseRelationshipEdge COMMUNICATION = new UseCaseRelationshipEdge();

    private static final UseCaseRelationshipEdge EXTEND = new UseCaseRelationshipEdge();

    private static final UseCaseRelationshipEdge INCLUDE = new UseCaseRelationshipEdge();

    private static final UseCaseRelationshipEdge GENERALIZATION = new UseCaseRelationshipEdge();

    /**
     * Start node type, end node type, edge prototypes that can go from the first to the second, as in UML: an actor communicates
     * with a use case (association); a use case includes or extends another one; generalization only between two actors or two
     * use cases.
     */
    private static final List<ConnectionRule> CONNECTION_RULES = List.of(
            new ConnectionRule(ActorNode.class, UseCaseNode.class, COMMUNICATION),
            new ConnectionRule(UseCaseNode.class, ActorNode.class, COMMUNICATION),
            new ConnectionRule(UseCaseNode.class, UseCaseNode.class, EXTEND, INCLUDE, GENERALIZATION),
            new ConnectionRule(ActorNode.class, ActorNode.class, GENERALIZATION));

    static
    {
        ResourceBundle rs = ResourceBundle.getBundle(UseCaseDiagramConstant.USECASE_DIAGRAM_STRINGS, Locale.getDefault());

        ActorNode actorNode = new ActorNode();
        actorNode.setToolTip(rs.getString("node0.tooltip"));
        NODE_PROTOTYPES.add(actorNode);

        UseCaseNode useCaseNode = new UseCaseNode();
        useCaseNode.setToolTip(rs.getString("node1.tooltip"));
        NODE_PROTOTYPES.add(useCaseNode);

        NoteNode noteNode = new NoteNode();
        noteNode.setToolTip(rs.getString("node2.tooltip"));
        NODE_PROTOTYPES.add(noteNode);

        ImageNode imageNode = new ImageNode();
        imageNode.setToolTip(rs.getString("image.tooltip"));
        NODE_PROTOTYPES.add(imageNode);

        ContainerNode containerNode = new ContainerNode();
        containerNode.setToolTip(rs.getString("node3.tooltip"));
        containerNode.enableToolIcon();
        NODE_PROTOTYPES.add(containerNode);

        FreeTextNode freeTextNode = new FreeTextNode();
        freeTextNode.setToolTip(rs.getString("freetext.tooltip"));
        freeTextNode.enableToolIcon();
        NODE_PROTOTYPES.add(freeTextNode);

        NODE_PROTOTYPES.add(MarkerNode.createToolPrototype());
        NODE_PROTOTYPES.add(LineNode.createToolPrototype());
        NODE_PROTOTYPES.addAll(AbstractBasicShapeNode.createToolPrototypes());

        UseCaseRelationshipEdge communication = COMMUNICATION;
        communication.setBentStyle(BentStyle.STRAIGHT);
        communication.setLineStyle(LineStyle.SOLID);
        communication.setEndArrowHead(ArrowHead.NONE);
        communication.setToolTip(rs.getString("edge0.tooltip"));
        EDGE_PROTOTYPES.add(communication);

        UseCaseRelationshipEdge extendRel = EXTEND;
        extendRel.setBentStyle(BentStyle.STRAIGHT);
        extendRel.setLineStyle(LineStyle.DOTTED);
        extendRel.setEndArrowHead(ArrowHead.V);
        extendRel.getMiddleLabel().setText("\u00ABextend\u00BB");
        extendRel.setToolTip(rs.getString("edge1.tooltip"));
        EDGE_PROTOTYPES.add(extendRel);

        UseCaseRelationshipEdge includeRel = INCLUDE;
        includeRel.setBentStyle(BentStyle.STRAIGHT);
        includeRel.setLineStyle(LineStyle.DOTTED);
        includeRel.setEndArrowHead(ArrowHead.V);
        includeRel.getMiddleLabel().setText("\u00ABinclude\u00BB");
        includeRel.setToolTip(rs.getString("edge2.tooltip"));
        EDGE_PROTOTYPES.add(includeRel);

        UseCaseRelationshipEdge generalization = GENERALIZATION;
        generalization.setBentStyle(BentStyle.STRAIGHT);
        generalization.setLineStyle(LineStyle.SOLID);
        generalization.setEndArrowHead(ArrowHead.TRIANGLE);
        generalization.setToolTip(rs.getString("edge3.tooltip"));
        EDGE_PROTOTYPES.add(generalization);

        EDGE_PROTOTYPES.addAll(GenericEdge.createToolPrototypes());
    }

}
