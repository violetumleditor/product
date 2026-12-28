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
import com.horstmann.violet.product.diagram.abstracts.property.BentStyle;

/**
 * A property editor for the BentStyle type.
 */
public class BentStyleEditor extends CustomPropertyEditorSupport
{

    /**
     * Default constructor
     * 
     */
    public BentStyleEditor()
    {
        super(NAMES, VALUES);
    }

    @Override
    public Icon getIcon(int index)
    {
        return ChoiceIcons.bentStyle((BentStyle) VALUES[index]);
    }

    @Override
    protected String getResourceKeyPrefix()
    {
        return "bentstyle";
    }

    /** bent styme labels */
    public static final String[] NAMES =
    {
            "Auto",
            "Straight",
            "Free",
            "HV",
            "VH",
            "HVH",
            "VHV"
    };

    /** bent style technical values */
    public static final Object[] VALUES =
    {
            BentStyle.AUTO,
            BentStyle.STRAIGHT,
            BentStyle.FREE,
            BentStyle.HV,
            BentStyle.VH,
            BentStyle.HVH,
            BentStyle.VHV
    };
}
