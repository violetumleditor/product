/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.bpmn.editor;

import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

import com.horstmann.violet.product.diagram.bpmn.type.GatewayType;

/**
 * Edits the kind of a gateway
 */
public class GatewayTypeEditor extends ProcessChoiceEditor
{

    public GatewayTypeEditor()
    {
        super(GatewayType.values(), "gatewaytype");
    }

    @Override
    protected void paintChoice(Graphics2D g2, Enum<?> choice)
    {
        Path2D.Double diamond = new Path2D.Double();
        diamond.moveTo(5, 7);
        diamond.lineTo(12, 0);
        diamond.lineTo(19, 7);
        diamond.lineTo(12, 14);
        diamond.closePath();
        g2.draw(diamond);
        ((GatewayType) choice).drawMarker(g2, new Rectangle2D.Double(5, 0, 14, 14), 0.6f);
    }

}
