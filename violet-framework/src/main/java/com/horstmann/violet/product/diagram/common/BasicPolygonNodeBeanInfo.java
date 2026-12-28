/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.common;

import com.horstmann.violet.framework.propertyeditor.customeditor.PolygonSidesEditor;

/**
 * The properties of the polygon shown in its dialog, in this order
 */
public class BasicPolygonNodeBeanInfo extends BasicShapeBeanInfo
{
    public BasicPolygonNodeBeanInfo()
    {
        super(BasicPolygonNode.class, "text", null, "sides", PolygonSidesEditor.class, "lineStyle", null, "angleStyle", null);
    }
}
