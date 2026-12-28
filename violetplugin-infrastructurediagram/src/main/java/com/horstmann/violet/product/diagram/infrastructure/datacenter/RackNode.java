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
import java.util.ResourceBundle;

import com.horstmann.violet.product.diagram.abstracts.node.ResizeDirection;
import com.horstmann.violet.product.diagram.common.ShapeNode;

/**
 * A rack: a background frame that carries the equipment placed in it, its height in units chosen in its dialog (42U by
 * default). Its drawing is made from its height, at the proportions of a real rack, so it is never resized by the mouse.
 */
public class RackNode extends ShapeNode
{

    public RackNode()
    {
        refresh();
    }

    /**
     * @return the height of the rack in units, 42 by default
     */
    public Integer getUnits()
    {
        if (this.units == null)
        {
            this.units = DEFAULT_UNITS;
        }
        return this.units;
    }

    public void setUnits(Integer newValue)
    {
        this.units = newValue == null ? DEFAULT_UNITS : Math.max(1, Math.min(MAX_UNITS, newValue));
        refresh();
    }

    private void refresh()
    {
        int height = getUnits();
        replaceDrawing(new RackDrawings().rack(height), new Rectangle2D.Double(0, 0, 360, (height + 3) * RackDrawings.UNIT_HEIGHT));
    }

    /**
     * Its proportions come from its height in units: no resize handle
     */
    @Override
    public Map<ResizeDirection, Rectangle2D> getResizableDragPoints()
    {
        return Map.of();
    }

    @Override
    public String getPropertyTitle(String propertyName)
    {
        if ("units".equals(propertyName))
        {
            return ResourceBundle.getBundle(DATACENTER_STRINGS, Locale.getDefault()).getString("datacenter.units");
        }
        return super.getPropertyTitle(propertyName);
    }

    @Override
    public RackNode clone()
    {
        return (RackNode) super.clone();
    }

    private Integer units;

    private static final int DEFAULT_UNITS = 42;

    private static final int MAX_UNITS = 60;

    private static final String DATACENTER_STRINGS = "properties.InfrastructureDiagramGraphStrings";

}
