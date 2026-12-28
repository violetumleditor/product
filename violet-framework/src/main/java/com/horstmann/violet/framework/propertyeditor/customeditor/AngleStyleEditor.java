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
import com.horstmann.violet.product.diagram.abstracts.property.AngleStyle;

/**
 * A property editor for the AngleStyle type.
 */
public class AngleStyleEditor extends CustomPropertyEditorSupport
{
    public AngleStyleEditor()
    {
        super(NAMES, VALUES);
    }

    @Override
    public Icon getIcon(int index)
    {
        return ChoiceIcons.angleStyle((AngleStyle) VALUES[index]);
    }

    @Override
    protected String getResourceKeyPrefix()
    {
        return "anglestyle";
    }

    /** angle style labels */
    public static final String[] NAMES =
    {
            "Raw",
            "Rounded 1",
            "Rounded 2",
            "Rounded 3"
    };

    /** angle style technical values */
    public static final Object[] VALUES =
    {
            AngleStyle.RAW,
            AngleStyle.ROUNDED1,
            AngleStyle.ROUNDED2,
            AngleStyle.ROUNDED3
    };
}
