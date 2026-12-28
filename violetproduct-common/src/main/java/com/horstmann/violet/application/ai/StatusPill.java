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
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JComponent;

/**
 * A state told by a colored dot and a few words in a pill, drawn on the left of the room it is given: the server on (green)
 * or off (grey), the skill ready or missing.
 */
class StatusPill extends JComponent
{
    /** Meaning of the dot */
    enum State
    {
        ON, OFF, MISSING
    }

    private static final int HEIGHT = 28;

    /** Measured as painted: antialiased, fractional metrics */
    private static final FontRenderContext FRC = new FontRenderContext(null, true, true);

    private String text = "";

    private State state = State.OFF;

    void setState(State state, String text)
    {
        this.state = state;
        this.text = text;
        revalidate();
        repaint();
    }

    private Font getPillFont()
    {
        return AiPalette.font(Font.BOLD, 12f);
    }

    @Override
    public Dimension getPreferredSize()
    {
        return new Dimension((int) Math.ceil(getPillFont().getStringBounds(this.text, FRC).getWidth()) + 40, HEIGHT);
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
            Color color = this.state == State.ON ? p.success : this.state == State.MISSING ? p.error : p.neutral;
            g2.setFont(getPillFont());
            FontMetrics metrics = g2.getFontMetrics();
            String shown = fit(this.text, metrics, getWidth() - 40);
            double width = Math.min(getWidth(), metrics.stringWidth(shown) + 40);
            g2.setColor(AiPalette.alpha(color, p.isDark ? 0.2 : 0.12));
            g2.fill(new RoundRectangle2D.Double(0, 0, width, HEIGHT, HEIGHT, HEIGHT));
            if (this.state == State.ON)
            {
                g2.setColor(AiPalette.alpha(color, 0.3));
                g2.fill(new Ellipse2D.Double(9, HEIGHT / 2.0 - 7, 14, 14));
            }
            g2.setColor(color);
            g2.fill(new Ellipse2D.Double(12, HEIGHT / 2.0 - 4, 8, 8));
            g2.setColor(this.state == State.OFF ? p.textMuted : color);
            g2.drawString(shown, 28, (HEIGHT + metrics.getAscent() - metrics.getDescent()) / 2f);
        }
        finally
        {
            g2.dispose();
        }
    }

    /**
     * @return this text, cut with "…" so that it holds in this width
     */
    private String fit(String text, FontMetrics metrics, int width)
    {
        if (metrics.stringWidth(text) <= width)
        {
            return text;
        }
        String cut = text;
        while (cut.length() > 1 && metrics.stringWidth(cut + "…") > width)
        {
            cut = cut.substring(0, cut.length() - 1);
        }
        return cut + "…";
    }
}
