/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.sequence;

import com.horstmann.violet.product.diagram.abstracts.property.ArrowHead;
import com.horstmann.violet.product.diagram.abstracts.property.LineStyle;

/**
 * An edge that joins two call nodes.
 */
public class ReturnEdge extends MessageEdge
{
    /**
     * A return goes back to the caller, so its tool bar icon points to the left, unlike the call one.
     */
    @Override
    public boolean isToolIconReversed()
    {
        return true;
    }

    @Override
    public ArrowHead getEndArrowHead()
    {
        return ArrowHead.V;
    }

    @Override
    public LineStyle getLineStyle()
    {
        return LineStyle.DOTTED;
    }
}
