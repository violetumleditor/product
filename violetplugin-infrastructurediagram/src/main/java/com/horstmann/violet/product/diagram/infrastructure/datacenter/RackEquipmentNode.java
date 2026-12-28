/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.infrastructure.datacenter;

import java.awt.geom.Rectangle2D;
import java.util.Locale;
import java.util.Map;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

import com.horstmann.violet.product.diagram.abstracts.node.ResizeDirection;
import com.horstmann.violet.product.diagram.common.ShapeNode;

/**
 * A piece of rack-mount equipment (server, switch, patch panel, PDU...), seen from the front at the proportions of a real rack:
 * 320 px wide, 1U = 30 px. Its height in units, its number of ports (or outlets), its uplinks (switch), its kind of links (patch
 * panel: copper or fiber) and its orientation (PDU: horizontal or vertical) are chosen in its dialog; its drawing is made from them
 * (see {@link RackDrawings}), so it is never resized by the mouse. Each port is a pin: a cable attached to it keeps its port, by its
 * number, when the drawing changes. Its height grows by itself when its ports need more room.
 */
public class RackEquipmentNode extends ShapeNode
{

    public RackEquipmentNode()
    {
        this(EquipmentKind.SERVER);
    }

    /**
     * @param kind the kind of equipment, which never changes
     */
    public RackEquipmentNode(EquipmentKind kind)
    {
        this.kind = kind;
        refresh();
    }

    /**
     * @return the kind of equipment
     */
    public EquipmentKind getKind()
    {
        if (this.kind == null)
        {
            this.kind = EquipmentKind.SERVER;
        }
        return this.kind;
    }

    /**
     * @return the height in units
     */
    public Integer getUnits()
    {
        if (this.units == null)
        {
            this.units = getKind().getDefaultUnits();
        }
        return this.units;
    }

    public void setUnits(Integer newValue)
    {
        this.units = newValue == null ? getKind().getDefaultUnits() : Math.max(1, Math.min(MAX_UNITS, newValue));
        refresh();
    }

    /**
     * @return the number of ports, or of outlets for a PDU or a UPS
     */
    public Integer getPorts()
    {
        if (this.ports == null)
        {
            this.ports = getKind().getDefaultPorts();
        }
        return this.ports;
    }

    public void setPorts(Integer newValue)
    {
        this.ports = newValue == null ? getKind().getDefaultPorts() : Math.max(0, Math.min(MAX_PORTS, newValue));
        refresh();
    }

    /**
     * @return the number of uplink ports (SFP) of a switch, 4 by default
     */
    public Integer getUplinks()
    {
        if (this.uplinks == null)
        {
            this.uplinks = getKind() == EquipmentKind.SWITCH ? DEFAULT_UPLINKS : 0;
        }
        return this.uplinks;
    }

    public void setUplinks(Integer newValue)
    {
        this.uplinks = newValue == null ? 0 : Math.max(0, Math.min(MAX_UPLINKS, newValue));
        refresh();
    }

    /**
     * @return the kind of links of a patch panel, copper by default
     */
    public PortType getPortType()
    {
        if (this.portType == null)
        {
            this.portType = PortType.COPPER;
        }
        return this.portType;
    }

    public void setPortType(PortType newValue)
    {
        this.portType = newValue;
        refresh();
    }

    /**
     * @return the orientation of a PDU, horizontal by default
     */
    public PduOrientation getOrientation()
    {
        if (this.orientation == null)
        {
            this.orientation = PduOrientation.HORIZONTAL;
        }
        return this.orientation;
    }

    public void setOrientation(PduOrientation newValue)
    {
        this.orientation = newValue;
        refresh();
    }

    /**
     * Draws the equipment again from its properties, its height grown if its ports need more room
     */
    private void refresh()
    {
        RackDrawings drawings = new RackDrawings();
        String shapeName = getString("kind." + getKind().name().toLowerCase(Locale.ROOT));
        if (isVertical())
        {
            String definition = drawings.verticalPdu(getPorts(), shapeName);
            int outlets = Math.max(1, getPorts());
            replaceDrawing(definition, new Rectangle2D.Double(0, 0, 30, (outlets * 3 + 3) * 10));
            return;
        }
        int required = drawings.getRequiredUnits(getKind(), getPorts(), getUplinks(), getPortType());
        this.units = Math.max(getUnits(), required);
        String definition = drawings.equipment(getKind(), getUnits(), getPorts(), getUplinks(), getPortType(), shapeName);
        replaceDrawing(definition, new Rectangle2D.Double(0, 0, RackDrawings.EQUIPMENT_WIDTH, getUnits() * RackDrawings.UNIT_HEIGHT));
    }

    private boolean isVertical()
    {
        return getKind() == EquipmentKind.PDU && getOrientation() == PduOrientation.VERTICAL;
    }

    /**
     * In its dialog, only what this kind of equipment has
     */
    @Override
    public boolean isPropertyShown(String propertyName)
    {
        switch (propertyName)
        {
        case "units":
            return !isVertical();
        case "ports":
            return getKind().hasPorts();
        case "uplinks":
            return getKind() == EquipmentKind.SWITCH;
        case "portType":
            return getKind() == EquipmentKind.PATCH_PANEL;
        case "orientation":
            return getKind() == EquipmentKind.PDU;
        default:
            return super.isPropertyShown(propertyName);
        }
    }

    @Override
    public String getPropertyTitle(String propertyName)
    {
        switch (propertyName)
        {
        case "units":
        case "uplinks":
        case "portType":
        case "orientation":
            return getString(propertyName.toLowerCase(Locale.ROOT));
        case "ports":
            boolean isPower = getKind() == EquipmentKind.PDU || getKind() == EquipmentKind.UPS;
            return getString(isPower ? "outlets" : "ports");
        default:
            return super.getPropertyTitle(propertyName);
        }
    }

    /**
     * Its proportions come from its properties: no resize handle
     */
    @Override
    public Map<ResizeDirection, Rectangle2D> getResizableDragPoints()
    {
        return Map.of();
    }

    @Override
    public RackEquipmentNode clone()
    {
        return (RackEquipmentNode) super.clone();
    }

    private String getString(String key)
    {
        try
        {
            return ResourceBundle.getBundle(DATACENTER_STRINGS, Locale.getDefault()).getString("datacenter." + key);
        }
        catch (MissingResourceException e)
        {
            return key;
        }
    }

    private EquipmentKind kind;

    private Integer units;

    private Integer ports;

    private Integer uplinks;

    private PortType portType;

    private PduOrientation orientation;

    private static final int MAX_UNITS = 20;

    private static final int MAX_PORTS = 192;

    private static final int MAX_UPLINKS = 16;

    private static final int DEFAULT_UPLINKS = 4;

    private static final String DATACENTER_STRINGS = "properties.InfrastructureDiagramGraphStrings";

}
