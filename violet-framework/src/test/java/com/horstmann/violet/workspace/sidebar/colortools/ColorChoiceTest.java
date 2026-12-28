/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.sidebar.colortools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class ColorChoiceTest
{
    @Test
    void textPaletteOffersTheDefaultTextColorAndBlack()
    {
        assertTrue(ColorChoice.TEXT_COLOR_LIST.contains(ColorChoice.DEFAULT_TEXT_COLOR));
        assertTrue(ColorChoice.TEXT_COLOR_LIST.contains(Color.BLACK));
    }

    @Test
    void defaultTextColorIsThePastelGreyBorder()
    {
        assertEquals(ColorChoice.PASTEL_GREY.getBorderColor(), ColorChoice.DEFAULT_TEXT_COLOR);
    }

    @Test
    void textPaletteMatchesTheColorChoiceBordersButTheDefaultOne()
    {
        List<Color> borders = new ArrayList<Color>();
        for (ColorChoice aChoice : ColorChoice.PALETTE)
        {
            if (!ColorChoice.DEFAULT.equals(aChoice))
            {
                borders.add(aChoice.getBorderColor());
            }
        }
        assertEquals(borders, ColorChoice.TEXT_COLOR_LIST);
    }

    @Test
    void defaultChoiceIsOfferedLast()
    {
        assertEquals(ColorChoice.DEFAULT, ColorChoice.PALETTE.get(ColorChoice.PALETTE.size() - 1));
        assertEquals(18, ColorChoice.PALETTE.size());
    }

    @Test
    void defaultColorsNeverChangeAsFilesKeepThem()
    {
        assertEquals(Color.WHITE, ColorChoice.DEFAULT.getBackgroundColor());
        assertEquals(new Color(191, 191, 191), ColorChoice.DEFAULT.getBorderColor());
        assertEquals(new Color(91, 91, 91), ColorChoice.DEFAULT_TEXT_COLOR);
    }

    @Test
    void everyBorderIsReadableAsATextOnWhite()
    {
        for (Color aColor : ColorChoice.TEXT_COLOR_LIST)
        {
            assertTrue(contrastOnWhite(aColor) >= 2.5, aColor + " is too pale on white: " + contrastOnWhite(aColor));
        }
    }

    @Test
    void everyBackgroundIsLight()
    {
        for (ColorChoice aChoice : ColorChoice.PALETTE)
        {
            assertTrue(luminance(aChoice.getBackgroundColor()) >= 0.75, aChoice.getBackgroundColor() + " is too dark as a background");
        }
    }

    private double contrastOnWhite(Color color)
    {
        return 1.05 / (luminance(color) + 0.05);
    }

    private double luminance(Color color)
    {
        return 0.2126 * linear(color.getRed()) + 0.7152 * linear(color.getGreen()) + 0.0722 * linear(color.getBlue());
    }

    private double linear(int component)
    {
        double c = component / 255.0;
        return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }
}
