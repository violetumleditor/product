/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.ai;

import java.awt.Color;
import java.awt.Font;

import javax.swing.UIManager;

import com.horstmann.violet.framework.theme.ITheme;
import com.horstmann.violet.framework.theme.ThemeManager;

/**
 * Colors and fonts of the artificial intelligence dialog, for the light or the dark theme, the same family as the getting
 * started guide's. Read each time it is painted, as the theme switches live.
 */
public final class AiPalette
{
    private AiPalette(boolean isDark)
    {
        this.isDark = isDark;
        if (isDark)
        {
            this.accent = new Color(0xB39DF5);
            this.bandTop = new Color(0x2E2948);
            this.bandBottom = new Color(0x24203A);
            this.background = new Color(0x1E1B2E);
            this.card = new Color(0x2A2740);
            this.cardBorder = new Color(255, 255, 255, 30);
            this.shadow = new Color(0, 0, 0, 70);
            this.text = new Color(0xEEEBFA);
            this.textMuted = new Color(0xA9A3C2);
            this.separator = new Color(255, 255, 255, 24);
            this.tileHover = new Color(179, 157, 245, 46);
            this.common = new Color(0x5ED0C4);
            this.success = new Color(0x5CD38A);
            this.error = new Color(0xFF8A80);
            this.neutral = new Color(0x8A85A0);
            this.elementFill = new Color(0x34304C);
            this.elementBorder = new Color(0xCFC9E6);
            this.canvas = new Color(0x231F37);
            this.line = new Color(255, 255, 255, 60);
        }
        else
        {
            this.accent = new Color(0x6C4EBE);
            this.bandTop = new Color(0xF7F4FF);
            this.bandBottom = new Color(0xECE5FC);
            this.background = new Color(0xFAF9FD);
            this.card = Color.WHITE;
            this.cardBorder = new Color(40, 20, 90, 30);
            this.shadow = new Color(50, 25, 110, 22);
            this.text = new Color(0x1F1B2E);
            this.textMuted = new Color(0x6B6680);
            this.separator = new Color(40, 20, 90, 22);
            this.tileHover = new Color(108, 78, 190, 30);
            this.common = new Color(0x13857B);
            this.success = new Color(0x2E9E5B);
            this.error = new Color(0xC0392B);
            this.neutral = new Color(0x9A97A8);
            this.elementFill = Color.WHITE;
            this.elementBorder = new Color(0x4A4658);
            this.canvas = new Color(0xFCFBFF);
            this.line = new Color(40, 20, 90, 40);
        }
    }

    /**
     * @return the colors of the current theme
     */
    public static AiPalette current()
    {
        ITheme theme = ThemeManager.getInstance().getTheme();
        return new AiPalette(theme != null && theme.isDark());
    }

    /**
     * @return the font of the dialog's texts, of this style and size
     */
    public static Font font(int style, float size)
    {
        Font base = UIManager.getFont("Label.font");
        if (base == null)
        {
            base = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
        }
        return base.deriveFont(style, size);
    }

    /**
     * @return this color with this alpha (0 to 1, multiplied by its own)
     */
    public static Color alpha(Color color, double alpha)
    {
        int a = (int) Math.round(color.getAlpha() * Math.max(0, Math.min(1, alpha)));
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), a);
    }

    public final boolean isDark;

    /** Violet of the logo, the same in both themes: filled buttons, icon */
    public final Color brand = new Color(0x6C4EBE);
    public final Color brandLight = new Color(0x8C70E2);
    public final Color brandDark = new Color(0x52379E);

    /** Violet for texts and lines upon the theme's background: the Close button, the diagram of the picture */
    public final Color accent;
    public final Color bandTop;
    public final Color bandBottom;
    public final Color background;
    public final Color card;
    public final Color cardBorder;
    public final Color shadow;
    public final Color text;
    public final Color textMuted;
    public final Color separator;
    public final Color tileHover;
    /** Teal: the skill */
    public final Color common;
    public final Color success;
    public final Color error;
    public final Color neutral;
    public final Color elementFill;
    public final Color elementBorder;
    public final Color canvas;
    public final Color line;
}
