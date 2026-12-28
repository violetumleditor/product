/*
 Violet UML Editor
 Copyright (C) 2002-2008 Cay S. Horstmann
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.propertyeditor.customeditor;

import javax.swing.Icon;

import com.horstmann.violet.framework.propertyeditor.CustomPropertyEditorSupport;
import com.horstmann.violet.product.diagram.abstracts.property.ArrowHead;

/**
 * A property editor for the ArrowHead type.
 */
public class ArrowHeadEditor extends CustomPropertyEditorSupport
{

    /**
     * Default constructor
     */
    public ArrowHeadEditor()
    {
        super(NAMES, VALUES);
    }

    @Override
    public Icon getIcon(int index)
    {
        return ChoiceIcons.arrowHead((ArrowHead) VALUES[index], isStartArrowHead());
    }

    @Override
    protected String getResourceKeyPrefix()
    {
        return "arrowhead";
    }

    /**
     * @return true if the edited property is the head at the start of the edge, whose icons point to the left
     */
    private boolean isStartArrowHead()
    {
        return getPropertyName() != null && getPropertyName().startsWith("start");
    }

    /** Arrows labels */
    public static final String[] NAMES =
    {
            "None",
            "Triangle",
            "V",
            "Black Triangle",
            "Diamond",
            "Black Diamond"
    };

    /** Arrows technical values */
    public static final Object[] VALUES =
    {
            ArrowHead.NONE,
            ArrowHead.TRIANGLE,
            ArrowHead.V,
            ArrowHead.BLACK_TRIANGLE,
            ArrowHead.DIAMOND,
            ArrowHead.BLACK_DIAMOND
    };
}
