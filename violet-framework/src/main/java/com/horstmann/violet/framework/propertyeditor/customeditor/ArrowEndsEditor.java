/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.propertyeditor.customeditor;

import com.horstmann.violet.product.diagram.common.BasicArrowNode;

/**
 * Edits the number of ends of a big arrow
 */
public class ArrowEndsEditor extends CountEditor
{
    public ArrowEndsEditor()
    {
        super(BasicArrowNode.MIN_ENDS, BasicArrowNode.MAX_ENDS, "");
    }
}
