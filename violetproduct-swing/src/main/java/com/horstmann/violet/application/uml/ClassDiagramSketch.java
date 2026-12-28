/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.uml;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

import com.horstmann.violet.application.ai.AiPalette;
import com.horstmann.violet.application.ai.AiSkill;

/**
 * Three classes linked: the small diagram of File &gt; Artificial intelligence
 */
class ClassDiagramSketch implements AiSkill.Sketch
{
    @Override
    public void paint(Graphics2D g2, AiPalette p, Rectangle2D r)
    {
        double x = r.getX();
        double y = r.getY();
        double w = r.getWidth();
        double h = r.getHeight();
        Rectangle2D a = new Rectangle2D.Double(x + w * 0.03, y + h * 0.04, w * 0.32, h * 0.44);
        Rectangle2D b = new Rectangle2D.Double(x + w * 0.65, y + h * 0.04, w * 0.32, h * 0.44);
        Rectangle2D c = new Rectangle2D.Double(x + w * 0.34, y + h * 0.58, w * 0.32, h * 0.4);
        g2.setColor(p.elementBorder);
        g2.setStroke(new BasicStroke(0.8f));
        g2.draw(new Line2D.Double(a.getMaxX(), a.getCenterY(), b.getX(), b.getCenterY()));
        Path2D elbow = new Path2D.Double();
        elbow.moveTo(a.getCenterX(), a.getMaxY());
        elbow.lineTo(a.getCenterX(), c.getCenterY());
        elbow.lineTo(c.getX(), c.getCenterY());
        g2.draw(elbow);
        Path2D head = new Path2D.Double();
        head.moveTo(b.getX(), b.getCenterY());
        head.lineTo(b.getX() - 4, b.getCenterY() - 2.4);
        head.lineTo(b.getX() - 4, b.getCenterY() + 2.4);
        head.closePath();
        g2.fill(head);
        paintClass(g2, p, a, p.accent);
        paintClass(g2, p, b, p.accent);
        paintClass(g2, p, c, p.common);
    }

    private void paintClass(Graphics2D g2, AiPalette p, Rectangle2D r, Color tint)
    {
        g2.setColor(p.elementFill);
        g2.fill(r);
        g2.setColor(AiPalette.alpha(tint, p.isDark ? 0.4 : 0.22));
        g2.fill(new Rectangle2D.Double(r.getX(), r.getY(), r.getWidth(), r.getHeight() * 0.38));
        g2.setColor(p.elementBorder);
        g2.setStroke(new BasicStroke(0.8f));
        g2.draw(r);
        g2.setColor(AiPalette.alpha(p.elementBorder, 0.45));
        double lineY = r.getY() + r.getHeight() * 0.62;
        g2.draw(new Line2D.Double(r.getX() + 3, lineY, r.getX() + r.getWidth() * 0.7, lineY));
    }
}
