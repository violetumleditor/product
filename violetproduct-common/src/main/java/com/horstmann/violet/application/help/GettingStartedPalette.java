/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.help;

import java.awt.Color;

import com.horstmann.violet.framework.theme.ITheme;
import com.horstmann.violet.framework.theme.ThemeManager;

/**
 * Colors of the getting started guide, for the light or the dark theme. Read each time it is painted, as the theme switches
 * live.
 */
public final class GettingStartedPalette
{

    private GettingStartedPalette(boolean isDark)
    {
        this.isDark = isDark;
        if (isDark)
        {
            this.accent = new Color(0xB39DF5);
            this.bandTop = new Color(0x2E2948);
            this.bandBottom = new Color(0x1E1B30);
            this.glow = new Color(0x8A6FE0);
            this.card = new Color(0x2A2740);
            this.cardBorder = new Color(255, 255, 255, 34);
            this.canvas = new Color(0x231F37);
            this.gridDot = new Color(179, 157, 245, 46);
            this.text = new Color(0xEEEBFA);
            this.textMuted = new Color(0xA9A3C2);
            this.elementFill = new Color(0x34304C);
            this.elementBorder = new Color(0xCFC9E6);
            this.placeholder = new Color(255, 255, 255, 40);
            this.noteFill = new Color(0x4A4428);
            this.noteBorder = new Color(0xA8964E);
            this.shadow = new Color(0, 0, 0, 90);
            this.tileHover = new Color(179, 157, 245, 46);
            this.background = new Color(0x221F33);
            this.separator = new Color(255, 255, 255, 24);
            this.track = new Color(255, 255, 255, 30);
            this.gold = new Color(0xFFD45C);
            this.common = new Color(0x5ED0C4);
        }
        else
        {
            this.accent = new Color(0x6C4EBE);
            this.bandTop = new Color(0xF7F4FF);
            this.bandBottom = new Color(0xE9E2FB);
            this.glow = new Color(0xB9A6F2);
            this.card = Color.WHITE;
            this.cardBorder = new Color(40, 20, 90, 30);
            this.canvas = new Color(0xFCFBFF);
            this.gridDot = new Color(108, 78, 190, 46);
            this.text = new Color(0x1F1B2E);
            this.textMuted = new Color(0x6B6680);
            this.elementFill = Color.WHITE;
            this.elementBorder = new Color(0x4A4658);
            this.placeholder = new Color(40, 30, 70, 34);
            this.noteFill = new Color(0xFFF4C2);
            this.noteBorder = new Color(0xD5BE62);
            this.shadow = new Color(50, 25, 110, 30);
            this.tileHover = new Color(108, 78, 190, 30);
            this.background = Color.WHITE;
            this.separator = new Color(40, 20, 90, 22);
            this.track = new Color(40, 20, 90, 26);
            this.gold = new Color(0xFFB800);
            this.common = new Color(0x13857B);
        }
    }

    /**
     * @return the colors of the current theme
     */
    public static GettingStartedPalette current()
    {
        ITheme theme = ThemeManager.getInstance().getTheme();
        return new GettingStartedPalette(theme != null && theme.isDark());
    }

    /**
     * @return this color with this alpha (0 to 1, multiplied by its own)
     */
    public static Color alpha(Color color, double alpha)
    {
        int a = (int) Math.round(color.getAlpha() * Math.max(0, Math.min(1, alpha)));
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), a);
    }

    /**
     * @return the color between a (at 0) and b (at 1)
     */
    public static Color mix(Color a, Color b, double ratio)
    {
        double r = Math.max(0, Math.min(1, ratio));
        return new Color((int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * r),
                (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * r),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * r),
                (int) Math.round(a.getAlpha() + (b.getAlpha() - a.getAlpha()) * r));
    }

    public final boolean isDark;

    /** Violet of the logo, the same in both themes: filled buttons, medal, cursor ripples */
    public final Color brand = new Color(0x6C4EBE);
    public final Color brandLight = new Color(0x8C70E2);
    public final Color brandDark = new Color(0x52379E);

    /** Violet for texts and lines upon the theme's background */
    public final Color accent;
    public final Color bandTop;
    public final Color bandBottom;
    public final Color glow;
    public final Color card;
    public final Color cardBorder;
    public final Color canvas;
    public final Color gridDot;
    public final Color text;
    public final Color textMuted;
    public final Color elementFill;
    public final Color elementBorder;
    public final Color placeholder;
    public final Color noteFill;
    public final Color noteBorder;
    public final Color shadow;
    public final Color tileHover;
    public final Color background;
    public final Color separator;
    public final Color track;
    public final Color gold;
    /** Teal of the common tools, the same in every diagram, while the diagram's own tools are violet */
    public final Color common;
}
