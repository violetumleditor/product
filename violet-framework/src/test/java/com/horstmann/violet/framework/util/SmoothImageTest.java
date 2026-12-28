/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;

import org.junit.jupiter.api.Test;

class SmoothImageTest
{
    /** Black and white columns of one pixel: shrunk by 8, every pixel must be the mean grey, none black nor white */
    @Test
    void shouldAverageEveryPixelWhenShrinkingALot()
    {
        BufferedImage stripes = createStripes(512, 512);
        BufferedImage scaled = new SmoothImage(stripes).getScaled(64, 64);
        assertEquals(64, scaled.getWidth());
        assertEquals(64, scaled.getHeight());
        for (int y = 0; y < 64; y++)
        {
            for (int x = 0; x < 64; x++)
            {
                int red = new Color(scaled.getRGB(x, y)).getRed();
                assertTrue(Math.abs(red - 128) <= 8, "pixel " + x + "," + y + " is " + red);
            }
        }
    }

    @Test
    void shouldKeepTheSourceAtItsOwnSizeAndTheLastSizeAsked()
    {
        BufferedImage stripes = createStripes(100, 50);
        SmoothImage image = new SmoothImage(stripes);
        assertSame(stripes, image.getScaled(100, 50));
        assertSame(image.getScaled(30, 15), image.getScaled(30, 15));
    }

    @Test
    void shouldCopyInPlainArgb()
    {
        BufferedImage copy = new SmoothImage(createStripes(300, 200)).createScaledCopy(150, 100);
        assertEquals(BufferedImage.TYPE_INT_ARGB, copy.getType());
        assertEquals(150, copy.getWidth());
        assertEquals(100, copy.getHeight());
    }

    /** Drawn smaller on the device than its own size, the picture is grey there too, not stripes */
    @Test
    void shouldDrawAtTheSizeCoveredOnTheDevice()
    {
        BufferedImage target = new BufferedImage(40, 40, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = target.createGraphics();
        g2.scale(0.5, 0.5);
        new SmoothImage(createStripes(400, 400)).draw(g2, new Rectangle2D.Double(0, 0, 80, 80));
        g2.dispose();
        for (int x = 2; x < 38; x++)
        {
            int red = new Color(target.getRGB(x, 20)).getRed();
            assertTrue(Math.abs(red - 128) <= 10, "pixel " + x + " is " + red);
        }
    }

    private BufferedImage createStripes(int width, int height)
    {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++)
        {
            for (int x = 0; x < width; x++)
            {
                image.setRGB(x, y, x % 2 == 0 ? 0xFF000000 : 0xFFFFFFFF);
            }
        }
        return image;
    }
}
