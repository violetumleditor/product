/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.data;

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
import com.horstmann.violet.product.diagram.common.GenericEdge;
import com.horstmann.violet.product.diagram.common.ImageNode;
import com.horstmann.violet.product.diagram.common.AbstractBasicShapeNode;
import com.horstmann.violet.product.diagram.common.LineNode;
import com.horstmann.violet.product.diagram.common.MarkerNode;
import com.horstmann.violet.product.diagram.common.NoteNode;

/**
 * A database diagram (entity-relationship): tables linked by relationships whose cardinalities are drawn in the crow's foot
 * notation. A relationship only links tables, a table to itself included.
 */
public class DataDiagramGraph extends AbstractGraph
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
    protected List<ConnectionRule> getConnectionRules()
    {
        return CONNECTION_RULES;
    }

    /**
     * A relationship drawn by the user adds its foreign key, or its junction table for many to many (see
     * {@link RelationshipCompletion})
     */
    @Override
    public void completeNewEdge(IEdge edge)
    {
        if (edge instanceof RelationshipEdge)
        {
            new RelationshipCompletion(this).complete((RelationshipEdge) edge);
        }
    }

    private static final List<INode> NODE_PROTOTYPES = new ArrayList<INode>();

    private static final List<IEdge> EDGE_PROTOTYPES = new ArrayList<IEdge>();

    /**
     * Start node type, end node type, edge types that can go from the first to the second: relationships between tables only
     */
    private static final List<ConnectionRule> CONNECTION_RULES = List.of(new ConnectionRule(EntityNode.class, EntityNode.class,
            RelationshipEdge.class));

    static
    {
        ResourceBundle rs = ResourceBundle.getBundle(DataDiagramConstant.DATA_DIAGRAM_STRINGS, Locale.getDefault());

        EntityNode entity = new EntityNode();
        entity.setToolTip(rs.getString("node.entity.tooltip"));
        NODE_PROTOTYPES.add(entity);

        NoteNode note = new NoteNode();
        note.setToolTip(rs.getString("node.note.tooltip"));
        NODE_PROTOTYPES.add(note);

        ImageNode image = new ImageNode();
        image.setToolTip(rs.getString("node.image.tooltip"));
        NODE_PROTOTYPES.add(image);

        ContainerNode container = new ContainerNode();
        container.setToolTip(rs.getString("node.container.tooltip"));
        container.enableToolIcon();
        NODE_PROTOTYPES.add(container);

        FreeTextNode freeText = new FreeTextNode();
        freeText.setToolTip(rs.getString("node.freetext.tooltip"));
        freeText.enableToolIcon();
        NODE_PROTOTYPES.add(freeText);

        NODE_PROTOTYPES.add(MarkerNode.createToolPrototype());
        NODE_PROTOTYPES.add(LineNode.createToolPrototype());
        NODE_PROTOTYPES.addAll(AbstractBasicShapeNode.createToolPrototypes());

        // One tool per usual pair of cardinalities: same class, other properties
        RelationshipEdge oneToMany = new RelationshipEdge();
        oneToMany.setStartCardinality(Cardinality.ONE);
        oneToMany.setEndCardinality(Cardinality.ZERO_OR_MANY);
        oneToMany.setToolTip(rs.getString("edge.onetomany.tooltip"));
        EDGE_PROTOTYPES.add(oneToMany);

        RelationshipEdge oneToOne = new RelationshipEdge();
        oneToOne.setStartCardinality(Cardinality.ONE);
        oneToOne.setEndCardinality(Cardinality.ZERO_OR_ONE);
        oneToOne.setToolTip(rs.getString("edge.onetoone.tooltip"));
        EDGE_PROTOTYPES.add(oneToOne);

        RelationshipEdge manyToMany = new RelationshipEdge();
        manyToMany.setStartCardinality(Cardinality.ZERO_OR_MANY);
        manyToMany.setEndCardinality(Cardinality.ZERO_OR_MANY);
        manyToMany.setToolTip(rs.getString("edge.manytomany.tooltip"));
        EDGE_PROTOTYPES.add(manyToMany);

        EDGE_PROTOTYPES.addAll(GenericEdge.createToolPrototypes());
    }

}
