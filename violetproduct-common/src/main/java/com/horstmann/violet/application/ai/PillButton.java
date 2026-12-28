/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.ai;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JButton;

/**
 * A button in the look of the getting started guide's: filled with the violet of the logo (primary), outlined (secondary),
 * or a link drawn as a text only, on the left of its room. The colors of a primary button may be another hue (the teal of the
 * skill).
 */
class PillButton extends JButton
{
    /** Look of the button */
    enum Kind
    {
        PRIMARY, PRIMARY_COMMON, SECONDARY, LINK
    }

    private static final int HEIGHT = 40;

    /** Measured as painted: antialiased, fractional metrics */
    private static final FontRenderContext FRC = new FontRenderContext(null, true, true);

    private Kind kind;

    PillButton(String text, Kind kind)
    {
        super(text);
        this.kind = kind;
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setRolloverEnabled(true);
        updateLook();
    }

    void setKind(Kind kind)
    {
        this.kind = kind;
        revalidate();
        repaint();
    }

    @Override
    public void updateUI()
    {
        super.updateUI();
        updateLook();
    }

    private void updateLook()
    {
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
    }

    @Override
    public Dimension getPreferredSize()
    {
        int textWidth = (int) Math.ceil(getButtonFont().getStringBounds(getText(), FRC).getWidth());
        int padding = this.kind == Kind.LINK ? 2 : 22;
        return new Dimension(textWidth + 2 * padding, this.kind == Kind.LINK ? 28 : HEIGHT);
    }

    @Override
    public Dimension getMaximumSize()
    {
        return getPreferredSize();
    }

    private Font getButtonFont()
    {
        return AiPalette.font(this.kind == Kind.LINK ? Font.PLAIN : Font.BOLD, 13f);
    }

    @Override
    protected void paintComponent(Graphics graphics)
    {
        AiPalette p = AiPalette.current();
        Graphics2D g2 = (Graphics2D) graphics.create();
        try
        {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            boolean isOver = getModel().isRollover();
            boolean isPressed = getModel().isPressed();
            int w = getWidth();
            int h = getHeight();
            double inset = 2;
            RoundRectangle2D shape = new RoundRectangle2D.Double(inset, inset, w - 2 * inset, h - 2 * inset, h - 2 * inset,
                    h - 2 * inset);
            Color textColor;
            boolean isUnderlined = false;
            if (this.kind == Kind.PRIMARY || this.kind == Kind.PRIMARY_COMMON)
            {
                Color base = this.kind == Kind.PRIMARY ? p.brand : p.isDark ? new Color(0x1F9E91) : p.common;
                Color light = base.brighter();
                Color dark = base.darker();
                g2.setColor(isPressed ? dark : isOver ? mix(base, light, 0.5) : base);
                g2.fill(shape);
                if (isFocusOwner())
                {
                    g2.setColor(new Color(255, 255, 255, 110));
                    g2.setStroke(new BasicStroke(1.5f));
                    g2.draw(new RoundRectangle2D.Double(inset + 2, inset + 2, w - 2 * inset - 4, h - 2 * inset - 4,
                            h - 2 * inset - 4, h - 2 * inset - 4));
                }
                textColor = Color.WHITE;
            }
            else if (this.kind == Kind.SECONDARY)
            {
                if (isOver || isPressed)
                {
                    g2.setColor(p.tileHover);
                    g2.fill(shape);
                }
                g2.setColor(AiPalette.alpha(p.accent, isOver || isFocusOwner() ? 0.75 : 0.4));
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(shape);
                textColor = p.accent;
            }
            else
            {
                textColor = p.accent;
                isUnderlined = isOver || isFocusOwner();
            }
            g2.setFont(getButtonFont());
            FontMetrics metrics = g2.getFontMetrics();
            String label = getText();
            float textWidth = (float) metrics.getStringBounds(label, g2).getWidth();
            float x = this.kind == Kind.LINK ? 2 : (w - textWidth) / 2f;
            float baseline = (h + metrics.getAscent() - metrics.getDescent()) / 2f;
            g2.setColor(textColor);
            g2.drawString(label, x, baseline);
            if (isUnderlined)
            {
                g2.fill(new Rectangle2D.Float(x, baseline + 2, textWidth, 1));
            }
        }
        finally
        {
            g2.dispose();
        }
    }

    private Color mix(Color a, Color b, double ratio)
    {
        return new Color((int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * ratio),
                (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * ratio),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * ratio));
    }
}
