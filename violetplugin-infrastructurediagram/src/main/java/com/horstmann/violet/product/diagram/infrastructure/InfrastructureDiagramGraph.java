/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.infrastructure;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

import com.horstmann.violet.framework.shape.ShapeToolFactory;
import com.horstmann.violet.framework.shape.library.ascii.AsciiLibraryImporter;
import com.horstmann.violet.product.diagram.abstracts.AbstractGraph;
import com.horstmann.violet.product.diagram.abstracts.ToolCategory;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.common.GenericEdge;
import com.horstmann.violet.product.diagram.common.ShapeNode;
import com.horstmann.violet.product.diagram.infrastructure.datacenter.EquipmentKind;
import com.horstmann.violet.product.diagram.infrastructure.datacenter.PduOrientation;
import com.horstmann.violet.product.diagram.infrastructure.datacenter.PortType;
import com.horstmann.violet.product.diagram.infrastructure.datacenter.RackEquipmentNode;
import com.horstmann.violet.product.diagram.infrastructure.datacenter.RackNode;

/**
 * An IT &amp; network architecture diagram: servers, workstations, network equipment, cloud services and application components,
 * drawn in ASCII in the library files below (see {@link ShapeNode}), and a datacenter section whose rack and rack-mount equipment
 * draw themselves from their height in units and their number of ports (see {@link RackEquipmentNode}), all linked by the
 * generic edges
 */
public class InfrastructureDiagramGraph extends AbstractGraph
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

    /** The sections of the side bar: the libraries of shapes, loaded in this order, with the datacenter after the network, before the audiovisual and telephony */
    private static final List<ToolCategory> TOOL_CATEGORIES = new ArrayList<ToolCategory>(new ShapeToolFactory().createToolCategories(AsciiLibraryImporter.load(
            InfrastructureDiagramGraph.class.getResource("/shapes/infrastructure/servers.ascii-shapes.txt"),
            InfrastructureDiagramGraph.class.getResource("/shapes/infrastructure/network.ascii-shapes.txt"),
            InfrastructureDiagramGraph.class.getResource("/shapes/infrastructure/audiovisual.ascii-shapes.txt"),
            InfrastructureDiagramGraph.class.getResource("/shapes/infrastructure/cloud.ascii-shapes.txt"),
            InfrastructureDiagramGraph.class.getResource("/shapes/infrastructure/applications.ascii-shapes.txt"))));

    static
    {
        ResourceBundle rs = ResourceBundle.getBundle("properties.InfrastructureDiagramGraphStrings", Locale.getDefault());
        RackNode rack = new RackNode();
        rack.setToolTip(rs.getString("datacenter.tool.rack"));
        List<Object> datacenter = new ArrayList<Object>();
        datacenter.add(rack);
        datacenter.add(equipment(rs, "server1", EquipmentKind.SERVER));
        RackEquipmentNode server2 = equipment(rs, "server2", EquipmentKind.SERVER);
        server2.setUnits(2);
        datacenter.add(server2);
        RackEquipmentNode server4 = equipment(rs, "server4", EquipmentKind.SERVER);
        server4.setUnits(4);
        server4.setPorts(8);
        datacenter.add(server4);
        datacenter.add(equipment(rs, "switch", EquipmentKind.SWITCH));
        datacenter.add(equipment(rs, "router", EquipmentKind.ROUTER));
        datacenter.add(equipment(rs, "firewall", EquipmentKind.FIREWALL));
        datacenter.add(equipment(rs, "storage", EquipmentKind.STORAGE));
        datacenter.add(equipment(rs, "patchcopper", EquipmentKind.PATCH_PANEL));
        RackEquipmentNode fiber = equipment(rs, "patchfiber", EquipmentKind.PATCH_PANEL);
        fiber.setPortType(PortType.FIBER);
        fiber.setPorts(12);
        datacenter.add(fiber);
        datacenter.add(equipment(rs, "pdu", EquipmentKind.PDU));
        RackEquipmentNode verticalPdu = equipment(rs, "pduvertical", EquipmentKind.PDU);
        verticalPdu.setOrientation(PduOrientation.VERTICAL);
        verticalPdu.setPorts(12);
        datacenter.add(verticalPdu);
        datacenter.add(equipment(rs, "ups", EquipmentKind.UPS));
        datacenter.add(equipment(rs, "kvmconsole", EquipmentKind.KVM_CONSOLE));
        datacenter.add(equipment(rs, "kvmswitch", EquipmentKind.KVM_SWITCH));
        datacenter.add(equipment(rs, "cablemanager", EquipmentKind.CABLE_MANAGER));
        datacenter.add(equipment(rs, "shelf", EquipmentKind.SHELF));
        datacenter.add(equipment(rs, "blank", EquipmentKind.BLANK));
        TOOL_CATEGORIES.add(2, new ToolCategory(rs.getString("datacenter.category"), datacenter.toArray()));
    }

    private static final List<INode> NODE_PROTOTYPES = new ShapeToolFactory().createNodePrototypes(TOOL_CATEGORIES);

    private static final List<IEdge> EDGE_PROTOTYPES = new ArrayList<IEdge>(GenericEdge.createToolPrototypes());

    /**
     * @return the prototype of a tool of the datacenter section
     */
    private static RackEquipmentNode equipment(ResourceBundle rs, String tool, EquipmentKind kind)
    {
        RackEquipmentNode node = new RackEquipmentNode(kind);
        node.setToolTip(rs.getString("datacenter.tool." + tool));
        return node;
    }

}
