/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.awt.geom.Point2D;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.horstmann.violet.product.diagram.abstracts.property.ArrowHead;
import com.horstmann.violet.product.diagram.abstracts.property.BentStyle;
import com.horstmann.violet.product.diagram.abstracts.property.LineStyle;

/**
 * The path of each bent style, and how the styles are named and read back
 */
class BentStyleTest
{
    private static String getPath(BentStyle style, double endX, double endY)
    {
        return style.getPath(new Point2D.Double(0, 0), new Point2D.Double(endX, endY)).stream()
                .map(p -> Math.round(p.getX()) + "," + Math.round(p.getY())).collect(Collectors.joining(" "));
    }

    @Test
    void bendsAreInTheOrderOfTheName()
    {
        assertEquals("0,0 100,0 100,60", getPath(BentStyle.HV, 100, 60));
        assertEquals("0,0 0,60 100,60", getPath(BentStyle.VH, 100, 60));
        assertEquals("0,0 50,0 50,60 100,60", getPath(BentStyle.HVH, 100, 60));
        assertEquals("0,0 0,30 100,30 100,60", getPath(BentStyle.VHV, 100, 60));
        assertEquals("0,0 100,60", getPath(BentStyle.STRAIGHT, 100, 60));
        assertEquals("0,0 100,60", getPath(BentStyle.AUTO, 100, 60));
    }

    @Test
    void tooShortSegmentsAreReplaced()
    {
        assertEquals("0,0 0,30 15,30 15,60", getPath(BentStyle.HVH, 15, 60), "no room for two horizontal halves");
        assertEquals("0,5 100,5", getPath(BentStyle.HVH, 100, 5), "nearly aligned: the start slides");
        assertEquals("0,5 100,5", getPath(BentStyle.HV, 100, 5));
        assertEquals("0,0 100,0", getPath(BentStyle.VH, 100, 5));
        assertEquals("0,0 5,5", getPath(BentStyle.HV, 5, 5));
    }

    @Test
    void anEdgeToItselfLoops()
    {
        assertEquals("22,0 22,-25 60,-25 60,6 30,6", getPath(BentStyle.HVH, 0, 0));
    }

    @Test
    void stylesAreNamedByTheirConstantAndReadBackAsIs() throws Exception
    {
        assertEquals(LineStyle.class.getName() + ".DOTTED", LineStyle.DOTTED.toString());
        for (Object style : new Object[] { BentStyle.VHV, LineStyle.DASHED, ArrowHead.BLACK_DIAMOND })
        {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            new ObjectOutputStream(bytes).writeObject(style);
            assertSame(style, new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray())).readObject());
        }
    }
}
