/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.product;

import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;

/**
 * The violet flower of the applications of the family, on a 24 x 24 grid
 */
public final class VioletFlower
{
    private VioletFlower()
    {
        // Shapes only
    }

    /**
     * @return the whole flower
     */
    public static Shape create()
    {
        Path2D flower = new Path2D.Double();
        for (Shape aPetal : createPetals())
        {
            flower.append(aPetal, false);
        }
        return flower;
    }

    /**
     * @return its five petals, its center at (12, 12.5)
     */
    public static Shape[] createPetals()
    {
        return new Shape[]
        {
                createPetal(-84, 11.4, 3.1), createPetal(-8, 11.2, 2.8), createPetal(58, 9.0, 2.7), createPetal(124, 9.0, 2.7),
                createPetal(188, 11.2, 2.8)
        };
    }

    /**
     * @param angle in degrees, around the center of the grid
     * @return a petal, separated from the center of the flower
     */
    private static Shape createPetal(double angle, double length, double width)
    {
        double start = 2.2;
        Path2D petal = new Path2D.Double();
        petal.moveTo(start, 0);
        petal.curveTo(start + length * 0.25, -width * 1.1, length * 0.85, -width * 1.35, length, 0);
        petal.curveTo(length * 0.85, width * 1.35, start + length * 0.25, width * 1.1, start, 0);
        petal.closePath();
        AffineTransform transform = AffineTransform.getTranslateInstance(12, 12.5);
        transform.rotate(Math.toRadians(angle));
        return transform.createTransformedShape(petal);
    }
}
