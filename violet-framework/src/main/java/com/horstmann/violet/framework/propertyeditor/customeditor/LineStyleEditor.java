/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.propertyeditor.customeditor;

import javax.swing.Icon;

import com.horstmann.violet.framework.propertyeditor.CustomPropertyEditorSupport;
import com.horstmann.violet.product.diagram.abstracts.property.LineStyle;

/**
 * A property editor for the LineStyle type.
 */
public class LineStyleEditor extends CustomPropertyEditorSupport
{
    /**
     * Default constructor
     */
    public LineStyleEditor()
    {
        super(NAMES, VALUES);
    }

    @Override
    public Icon getIcon(int index)
    {
        return ChoiceIcons.lineStyle((LineStyle) VALUES[index]);
    }

    @Override
    protected String getResourceKeyPrefix()
    {
        return "linestyle";
    }

    /**
     * Type names
     */
    public static final String[] NAMES =
    {
            "Solid",
            "Dotted"
    };

    /**
     * Corresponding objects
     */
    public static final Object[] VALUES =
    {
            LineStyle.SOLID,
            LineStyle.DOTTED
    };
}
