/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.menu;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.Icon;
import javax.swing.UIManager;

/**
 * The small "Preview" pill shown after the name of a diagram in File &gt; New while that kind of diagram is still a preview.
 * Its colors are read when painting, so it follows the theme.
 */
class PreviewBadgeIcon implements Icon
{
    /**
     * @param text the word shown in the pill
     */
    PreviewBadgeIcon(String text)
    {
        this.text = text;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y)
    {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Color accent = getAccentColor();
        RoundRectangle2D pill = new RoundRectangle2D.Double(x + GAP, y + 0.5, getIconWidth() - GAP - 1, getIconHeight() - 1,
                getIconHeight() - 1, getIconHeight() - 1);
        g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 40));
        g2.fill(pill);
        g2.setColor(accent);
        g2.draw(pill);
        g2.setFont(getBadgeFont());
        Rectangle2D textBounds = getTextBounds();
        float textX = (float) (x + GAP + PADDING);
        float textY = (float) (y + (getIconHeight() - textBounds.getHeight()) / 2 - textBounds.getY());
        g2.drawString(this.text, textX, textY);
        g2.dispose();
    }

    @Override
    public int getIconWidth()
    {
        return (int) Math.ceil(getTextBounds().getWidth()) + 2 * PADDING + GAP;
    }

    @Override
    public int getIconHeight()
    {
        return (int) Math.ceil(getTextBounds().getHeight()) + 4;
    }

    private Rectangle2D getTextBounds()
    {
        return getBadgeFont().getStringBounds(this.text, new FontRenderContext(null, true, true));
    }

    private Font getBadgeFont()
    {
        Font menuFont = UIManager.getFont("MenuItem.font");
        if (menuFont == null)
        {
            menuFont = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
        }
        return menuFont.deriveFont(Font.BOLD, Math.max(9f, menuFont.getSize2D() - 3f));
    }

    private Color getAccentColor()
    {
        Color accent = UIManager.getColor("Component.accentColor");
        return accent != null ? accent : DEFAULT_ACCENT;
    }

    private final String text;

    /** Space between the name of the diagram and the pill */
    private static final int GAP = 8;

    /** Space between the border of the pill and its text */
    private static final int PADDING = 6;

    private static final Color DEFAULT_ACCENT = new Color(0x6C4EBE);

}
