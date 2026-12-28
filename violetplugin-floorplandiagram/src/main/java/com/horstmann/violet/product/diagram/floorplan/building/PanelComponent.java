package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JComponent;
import javax.swing.UIManager;

import com.horstmann.violet.framework.theme.ThemeManager;

/**
 * A part of the panel of the building ({@link BuildingPanel}), painted in the colors of the theme: they are read when it is painted,
 * as the theme may change
 */
abstract class PanelComponent extends JComponent
{
    PanelComponent()
    {
        // Keeps the keyboard focus on the plan
        setFocusable(false);
    }

    Graphics2D createGraphics(Graphics g)
    {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g2;
    }

    private Color getThemeColor(String key, Color defaultColor)
    {
        Color color = UIManager.getColor(key);
        return color == null ? defaultColor : color;
    }

    Color getTextColor()
    {
        return getThemeColor("Label.foreground", Color.BLACK);
    }

    Color getAccent()
    {
        return getThemeColor("Component.accentColor", PlanDrawing.VIOLET);
    }

    /**
     * @return the background, the one of the side bar
     */
    Color getPanelColor()
    {
        return ThemeManager.getInstance().getTheme().getSidebarBackgroundStartColor();
    }

    /**
     * @return the color of the borders and of the lines between the parts
     */
    Color getLineColor()
    {
        return mix(getTextColor(), getPanelColor(), 0.2);
    }

    Color getSoftTextColor()
    {
        return mix(getTextColor(), getPanelColor(), 0.66);
    }

    /**
     * @param share from 0 (the second color) to 1 (the first one)
     */
    Color mix(Color first, Color second, double share)
    {
        return new Color((int) Math.round(first.getRed() * share + second.getRed() * (1 - share)),
                (int) Math.round(first.getGreen() * share + second.getGreen() * (1 - share)),
                (int) Math.round(first.getBlue() * share + second.getBlue() * (1 - share)));
    }

    /**
     * Paints the background of a card of the panel, over the whole component
     */
    void paintCard(Graphics2D g2)
    {
        g2.setColor(mix(getTextColor(), getPanelColor(), 0.04));
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, CARD_ARC, CARD_ARC);
        g2.setColor(mix(getTextColor(), getPanelColor(), 0.14));
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, CARD_ARC, CARD_ARC);
    }

    /**
     * @return the text, its end cut if it is wider than some room
     */
    String shorten(String text, FontMetrics metrics, int width)
    {
        String shortened = text;
        while (shortened.length() > 1 && metrics.stringWidth(shortened) > width)
        {
            shortened = shortened.substring(0, shortened.length() - 2) + "\u2026";
        }
        return shortened;
    }

    Font getTextFont(boolean isBold, float size)
    {
        Font font = UIManager.getFont("Label.font");
        font = font == null ? new Font(Font.SANS_SERIF, Font.PLAIN, 12) : font;
        return font.deriveFont(isBold ? Font.BOLD : Font.PLAIN, size);
    }

    /** Height of the line holding the name of a card */
    static final int HEADER_HEIGHT = 32;

    private static final int CARD_ARC = 12;
}
