/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.abstracts.property;

import java.awt.BasicStroke;
import java.awt.Stroke;

import com.horstmann.violet.framework.util.SerializableEnumeration;

/**
 * Whether a line is continuous or cut into dashes
 */
public class LineStyle extends SerializableEnumeration
{
    public static final LineStyle SOLID = new LineStyle(0);

    /** Short dashes */
    public static final LineStyle DOTTED = new LineStyle(1);

    /**
     * Dashes twice as long, as a BPMN message flow. Not offered by the line style editor: it is given by the edges that need it.
     */
    public static final LineStyle DASHED = new LineStyle(2);

    /** Compared with short dashes, 0 for a continuous line */
    private final transient float dashLength;

    private LineStyle(float dashLength)
    {
        this.dashLength = dashLength;
    }

    /**
     * @return what draws a line one pixel wide in this style
     */
    public Stroke getStroke()
    {
        return getStroke(1);
    }

    /**
     * The dashes grow with the width, but much slower than it, so that a thick line keeps short dashes (as in office tools); their ends
     * are flat, so a dash is exactly as long as told.
     *
     * @param width in pixels, at least 1
     * @return what draws a line this wide in this style
     */
    public Stroke getStroke(float width)
    {
        float drawnWidth = Math.max(1, width);
        if (this.dashLength == 0)
        {
            return new BasicStroke(drawnWidth);
        }
        float[] pattern = { this.dashLength * (2.5f + 1.5f * drawnWidth), this.dashLength * (1.5f + drawnWidth) };
        return new BasicStroke(drawnWidth, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, pattern, 0);
    }
}
