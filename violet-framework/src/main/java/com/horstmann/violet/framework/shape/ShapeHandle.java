/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.shape;

/**
 * A handle of a shape: a column (horizontal) or row of the drawing that follows it, as the library declares it
 * ("handle a: 0%..45%"), and where it stands, as a fraction of the size, always between its min and max
 */
public record ShapeHandle(char letter, boolean horizontal, double min, double max, double defaultFraction, double fraction)
{
    public ShapeHandle
    {
        fraction = Math.max(min, Math.min(max, fraction));
    }

    /**
     * @return the same handle moved to this fraction, kept between its min and max
     */
    public ShapeHandle moveTo(double newFraction)
    {
        return new ShapeHandle(this.letter, this.horizontal, this.min, this.max, this.defaultFraction, newFraction);
    }
}
