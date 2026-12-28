/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.propertyeditor.customeditor;

import java.awt.BasicStroke;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.Icon;

import com.horstmann.violet.framework.propertyeditor.CustomPropertyEditorSupport;

/**
 * Whether a shape is a plain shape or a container, which lies in background and carries what it surrounds like a grouping area
 * (property {@code container} of an imported shape)
 */
public class ShapeRoleEditor extends CustomPropertyEditorSupport
{
    public ShapeRoleEditor()
    {
        super(NAMES, VALUES);
    }

    @Override
    public Icon getIcon(int index)
    {
        boolean isContainer = Boolean.TRUE.equals(VALUES[index]);
        return ChoiceIcons.custom(g2 -> {
            if (isContainer)
            {
                // A frame holding two small shapes
                g2.draw(new RoundRectangle2D.Double(2, 1.5, W - 4, H - 3, 4, 4));
                g2.fill(new Rectangle2D.Double(6, 6, 6, 5));
                g2.fill(new Rectangle2D.Double(W - 12, H - 10, 6, 5));
            }
            else
            {
                g2.setStroke(new BasicStroke(1.5f));
                g2.draw(new RoundRectangle2D.Double(W / 2.0 - 7, H / 2.0 - 5, 14, 10, 3, 3));
            }
        });
    }

    @Override
    public boolean isShownAsChips()
    {
        return true;
    }

    @Override
    protected String getResourceKeyPrefix()
    {
        return "shaperole";
    }

    /** Size of the choice icons */
    private static final double W = 24;
    private static final double H = 14;

    public static final String[] NAMES = { "Shape", "Container" };

    public static final Object[] VALUES = { Boolean.FALSE, Boolean.TRUE };
}
