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

import com.horstmann.violet.framework.util.SerializableEnumeration;

/**
 * A style for the corners (angles) of a segmented line edge.
 * <ul>
 *   <li>{@link #RAW} &ndash; sharp corners (default)</li>
 *   <li>{@link #ROUNDED1} &ndash; rounded with a radius of 8 px (16 px arc total)</li>
 *   <li>{@link #ROUNDED2} &ndash; rounded with a radius of 16 px (32 px arc total)</li>
 *   <li>{@link #ROUNDED3} &ndash; rounded with a radius of 32 px (64 px arc total)</li>
 * </ul>
 */
public class AngleStyle extends SerializableEnumeration
{
    private AngleStyle()
    {
    }

    /**
     * Returns the rounding radius in pixels for this style.
     * For {@link #RAW} returns 0 (no rounding).
     */
    public int getRadius()
    {
        if (this == ROUNDED1) return 8;
        if (this == ROUNDED2) return 16;
        if (this == ROUNDED3) return 32;
        return 0;
    }

    /** Sharp corners &ndash; no rounding. */
    public static final AngleStyle RAW = new AngleStyle();
    /** Rounded corners &ndash; 8 px radius (16 px arc). */
    public static final AngleStyle ROUNDED1 = new AngleStyle();
    /** Rounded corners &ndash; 16 px radius (32 px arc). */
    public static final AngleStyle ROUNDED2 = new AngleStyle();
    /** Rounded corners &ndash; 32 px radius (64 px arc). */
    public static final AngleStyle ROUNDED3 = new AngleStyle();
}
