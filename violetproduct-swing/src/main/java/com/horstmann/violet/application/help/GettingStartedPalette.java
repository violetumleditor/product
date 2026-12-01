package com.horstmann.violet.application.help;

import java.awt.Color;

import com.horstmann.violet.framework.theme.ITheme;
import com.horstmann.violet.framework.theme.ThemeManager;

/**
 * Colors of the getting started guide, for the light or the dark theme. Read each time it is painted, as the theme switches
 * live.
 */
final class GettingStartedPalette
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
    static GettingStartedPalette current()
    {
        ITheme theme = ThemeManager.getInstance().getTheme();
        return new GettingStartedPalette(theme != null && theme.isDark());
    }

    /**
     * @return this color with this alpha (0 to 1, multiplied by its own)
     */
    static Color alpha(Color color, double alpha)
    {
        int a = (int) Math.round(color.getAlpha() * Math.max(0, Math.min(1, alpha)));
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), a);
    }

    /**
     * @return the color between a (at 0) and b (at 1)
     */
    static Color mix(Color a, Color b, double ratio)
    {
        double r = Math.max(0, Math.min(1, ratio));
        return new Color((int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * r),
                (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * r),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * r),
                (int) Math.round(a.getAlpha() + (b.getAlpha() - a.getAlpha()) * r));
    }

    final boolean isDark;

    /** Violet of the logo, the same in both themes: filled buttons, medal, cursor ripples */
    final Color brand = new Color(0x6C4EBE);
    final Color brandLight = new Color(0x8C70E2);
    final Color brandDark = new Color(0x52379E);

    /** Violet for texts and lines upon the theme's background */
    final Color accent;
    final Color bandTop;
    final Color bandBottom;
    final Color glow;
    final Color card;
    final Color cardBorder;
    final Color canvas;
    final Color gridDot;
    final Color text;
    final Color textMuted;
    final Color elementFill;
    final Color elementBorder;
    final Color placeholder;
    final Color noteFill;
    final Color noteBorder;
    final Color shadow;
    final Color tileHover;
    final Color background;
    final Color separator;
    final Color track;
    final Color gold;
    /** Teal of the common tools, the same in every diagram, while the diagram's own tools are violet */
    final Color common;
}
