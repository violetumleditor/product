/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.object;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

import com.horstmann.violet.product.diagram.abstracts.AbstractGraph;
import com.horstmann.violet.product.diagram.abstracts.ConnectionRule;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;
import com.horstmann.violet.product.diagram.common.ContainerNode;
import com.horstmann.violet.product.diagram.common.FreeTextNode;
import com.horstmann.violet.product.diagram.common.AbstractBasicShapeNode;
import com.horstmann.violet.product.diagram.common.LineNode;
import com.horstmann.violet.product.diagram.common.MarkerNode;
import com.horstmann.violet.product.diagram.common.ImageNode;
import com.horstmann.violet.product.diagram.common.GenericEdge;
import com.horstmann.violet.product.diagram.common.NoteNode;

/**
 * Objects at a given time, their fields and what they refer to
 */
public class ObjectDiagramGraph extends AbstractGraph
{
    
    @Override
    public boolean addNode(INode newNode, Point2D p)
    {
        if (!canAddNode(newNode, p)) {
            return false;
        }
        return super.addNode(newNode, p);
    }

    /**
     * A field only goes into an object (or after another field), never on the graph itself
     */
    @Override
    public boolean canAddNode(INode newNode, Point2D p)
    {
        INode foundNode = findNodeUnderMarkers(p);
        if ((foundNode == null || foundNode instanceof ContainerNode || foundNode instanceof FreeTextNode)
                && newNode.getClass().isAssignableFrom(FieldNode.class)) {
            return false;
        }
        return super.canAddNode(newNode, p);
    }
    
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
     * Start node type, end node type, edge types that can go from the first to the second, as in UML: a slot (field) refers to an
     * object; a link joins two objects. Fields cover most of an object, so a link drawn from or to a field stands for its object
     * (the diagram moves its end there).
     */
    private static final List<ConnectionRule> CONNECTION_RULES = List.of(
            new ConnectionRule(FieldNode.class, ObjectNode.class, ObjectReferenceEdge.class, ObjectRelationshipEdge.class),
            new ConnectionRule(FieldNode.class, FieldNode.class, ObjectRelationshipEdge.class),
            new ConnectionRule(ObjectNode.class, ObjectNode.class, ObjectRelationshipEdge.class),
            new ConnectionRule(ObjectNode.class, FieldNode.class, ObjectRelationshipEdge.class));

    static
    {
        ResourceBundle rs = ResourceBundle.getBundle(ObjectDiagramConstant.OBJECT_DIAGRAM_STRINGS, Locale.getDefault());

        ObjectNode node0 = new ObjectNode();
        node0.setToolTip(rs.getString("node0.tooltip"));
        NODE_PROTOTYPES.add(node0);

        FieldNode node1 = new FieldNode();
        node1.setToolTip(rs.getString("node1.tooltip"));
        node1.setName(createText("name"));
        node1.setValue(createText("value"));
        NODE_PROTOTYPES.add(node1);

        NoteNode node2 = new NoteNode();
        node2.setToolTip(rs.getString("node2.tooltip"));
        NODE_PROTOTYPES.add(node2);

        ImageNode imageNode = new ImageNode();
        imageNode.setToolTip(rs.getString("image.tooltip"));
        NODE_PROTOTYPES.add(imageNode);

        ContainerNode node3 = new ContainerNode();
        node3.setToolTip(rs.getString("node3.tooltip"));
        node3.enableToolIcon();
        NODE_PROTOTYPES.add(node3);

        FreeTextNode freeTextNode = new FreeTextNode();
        freeTextNode.setToolTip(rs.getString("freetext.tooltip"));
        freeTextNode.enableToolIcon();
        NODE_PROTOTYPES.add(freeTextNode);

        NODE_PROTOTYPES.add(MarkerNode.createToolPrototype());
        NODE_PROTOTYPES.add(LineNode.createToolPrototype());
        NODE_PROTOTYPES.addAll(AbstractBasicShapeNode.createToolPrototypes());

        ObjectReferenceEdge reference = new ObjectReferenceEdge();
        reference.setToolTip(rs.getString("edge0.tooltip"));
        EDGE_PROTOTYPES.add(reference);

        ObjectRelationshipEdge association = new ObjectRelationshipEdge();
        association.setToolTip(rs.getString("edge1.tooltip"));
        EDGE_PROTOTYPES.add(association);

        EDGE_PROTOTYPES.addAll(GenericEdge.createToolPrototypes());
    }

    private static MultiLineString createText(String text)
    {
        MultiLineString centeredText = new MultiLineString();
        centeredText.setText(text);
        return centeredText;
    }
}
