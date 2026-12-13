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
final class AiPalette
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
    static AiPalette current()
    {
        ITheme theme = ThemeManager.getInstance().getTheme();
        return new AiPalette(theme != null && theme.isDark());
    }

    /**
     * @return the font of the dialog's texts, of this style and size
     */
    static Font font(int style, float size)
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
    static Color alpha(Color color, double alpha)
    {
        int a = (int) Math.round(color.getAlpha() * Math.max(0, Math.min(1, alpha)));
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), a);
    }

    final boolean isDark;

    /** Violet of the logo, the same in both themes: filled buttons, icon */
    final Color brand = new Color(0x6C4EBE);
    final Color brandLight = new Color(0x8C70E2);
    final Color brandDark = new Color(0x52379E);

    /** Violet for texts and lines upon the theme's background: the Close button, the diagram of the picture */
    final Color accent;
    final Color bandTop;
    final Color bandBottom;
    final Color background;
    final Color card;
    final Color cardBorder;
    final Color shadow;
    final Color text;
    final Color textMuted;
    final Color separator;
    final Color tileHover;
    /** Teal: the skill */
    final Color common;
    final Color success;
    final Color error;
    final Color neutral;
    final Color elementFill;
    final Color elementBorder;
    final Color canvas;
    final Color line;
}
