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
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/**
 * The skill in the artificial intelligence dialog, as a card: a rounded white panel with a soft shadow, without title (user's
 * choice: the header says it all).
 */
class SkillCard extends ColumnPanel
{
    static final int NOMINAL_WIDTH = 760;

    private static final int ARC = 18;

    SkillCard()
    {
        super(12, new Insets(20, 20, 20, 20), NOMINAL_WIDTH);
    }

    @Override
    protected void paintComponent(Graphics graphics)
    {
        AiPalette p = AiPalette.current();
        Graphics2D g2 = (Graphics2D) graphics.create();
        try
        {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double w = getWidth();
            double h = getHeight();
            for (int i = 3; i >= 1; i--)
            {
                g2.setColor(AiPalette.alpha(p.shadow, 0.45 / i));
                g2.fill(new RoundRectangle2D.Double(1, 1 + i, w - 2, h - 2 - i, ARC + i, ARC + i));
            }
            RoundRectangle2D card = new RoundRectangle2D.Double(1, 1, w - 2, h - 4, ARC, ARC);
            g2.setColor(p.card);
            g2.fill(card);
            g2.setStroke(new BasicStroke(1f));
            g2.setColor(p.cardBorder);
            g2.draw(card);
        }
        finally
        {
            g2.dispose();
        }
    }
}
