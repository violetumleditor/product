/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.propertyeditor.customeditor;

import com.horstmann.violet.product.diagram.common.BasicPolygonNode;

/**
 * Edits the number of sides of a polygon
 */
public class PolygonSidesEditor extends CountEditor
{
    public PolygonSidesEditor()
    {
        super(BasicPolygonNode.MIN_SIDES, BasicPolygonNode.MAX_SIDES, "");
    }
}
