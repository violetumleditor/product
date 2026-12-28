/*
 Violet UML Editor
 Copyright (C) 2002-2008 Cay S. Horstmann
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
 * This class defines line styles of various shapes.
 */
public class LineStyle extends SerializableEnumeration
{
    /**
     * Private constructor. Note that this class is nearly construct as a singleton.
     */
    private LineStyle()
    {
    }

    /**
     * Gets a stroke with which to draw this line style (default width 1).
     * 
     * @return the stroke object that strokes this line style
     */
    public Stroke getStroke()
    {
        return getStroke(1.0f);
    }

    /**
     * Gets a stroke with the given width. The dashes grow with the width, but much slower than it, so that a thick line keeps short
     * dashes (as in office tools); their ends are flat, so a dash is exactly as long as told.
     *
     * @param width the desired line width in pixels
     * @return the stroke object that strokes this line style at the given width
     */
    public Stroke getStroke(float width)
    {
        if (width < 1.0f) width = 1.0f;
        if (this == DOTTED)
        {
            float[] dash = new float[]
            {
                    2.5f + 1.5f * width,
                    1.5f + 1.0f * width
            };
            return new BasicStroke(width, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10.0f, dash, 0.0f);
        }
        if (this == DASHED)
        {
            float[] dash = new float[]
            {
                    5.0f + 3.0f * width,
                    3.0f + 2.0f * width
            };
            return new BasicStroke(width, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10.0f, dash, 0.0f);
        }
        return new BasicStroke(width);
    }

    /** The unique solid linestyle instance */
    public static final LineStyle SOLID = new LineStyle();

    /** The unique dotted linestyle instance */
    public static final LineStyle DOTTED = new LineStyle();

    /**
     * The unique dashed linestyle instance (long dashes, as a BPMN message flow). Not offered by the line style editor: it is
     * given by the edges that need it.
     */
    public static final LineStyle DASHED = new LineStyle();

}
