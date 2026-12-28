/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.util;

import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Tells an element whether it is drawn on the screen, in the editor, or elsewhere (image, PDF, printing, export): the editor marks
 * the graphics it draws the diagram with, the others never do. So an element may show on the screen what must not be printed.
 */
public final class ScreenDrawing
{
    private ScreenDrawing()
    {
    }

    /**
     * Marks graphics drawing the diagram on the screen
     */
    public static void mark(Graphics2D g2)
    {
        g2.setRenderingHint(KEY, Boolean.TRUE);
    }

    /**
     * @return true if the graphics draw on the screen, false for an image, a PDF, a printing or an export
     */
    public static boolean isOnScreen(Graphics2D g2)
    {
        return Boolean.TRUE.equals(g2.getRenderingHint(KEY));
    }

    /** One key for every graphics: a hint is found by its key */
    private static final RenderingHints.Key KEY = new RenderingHints.Key(0x5649) // "VI"
    {
        @Override
        public boolean isCompatibleValue(Object value)
        {
            return value instanceof Boolean;
        }
    };
}
