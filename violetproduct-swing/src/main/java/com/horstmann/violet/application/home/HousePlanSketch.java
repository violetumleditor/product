package com.horstmann.violet.application.home;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

import com.horstmann.violet.application.ai.AiPalette;
import com.horstmann.violet.application.ai.AiSkill;

/**
 * A plan beside the front of its house: the small drawing of File &gt; Artificial intelligence
 */
class HousePlanSketch implements AiSkill.Sketch
{
    @Override
    public void paint(Graphics2D g2, AiPalette p, Rectangle2D r)
    {
        // Drawn on a 110 x 42 board
        double scale = Math.min(r.getWidth() / 110, r.getHeight() / 42);
        Graphics2D g = (Graphics2D) g2.create();
        g.translate(r.getCenterX() - 55 * scale, r.getCenterY() - 21 * scale);
        g.scale(scale, scale);
        drawPlan(g, p);
        drawFront(g, p);
        g.dispose();
    }

    private void drawPlan(Graphics2D g, AiPalette p)
    {
        g.setColor(p.elementFill);
        g.fill(new Rectangle2D.Double(4, 4, 50, 34));
        g.setColor(AiPalette.alpha(p.common, p.isDark ? 0.35 : 0.18));
        g.fill(new Rectangle2D.Double(4, 4, 30, 34));
        g.setColor(p.elementBorder);
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        Path2D walls = new Path2D.Double();
        walls.moveTo(12, 38);
        walls.lineTo(4, 38);
        walls.lineTo(4, 4);
        walls.lineTo(54, 4);
        walls.lineTo(54, 38);
        walls.lineTo(26, 38);
        g.draw(walls);
        g.setStroke(new BasicStroke(1f));
        g.draw(new Line2D.Double(34, 4, 34, 12));
        g.draw(new Line2D.Double(34, 20, 34, 38));
        g.draw(new Line2D.Double(34, 22, 54, 22));
        g.setStroke(new BasicStroke(0.6f));
        g.draw(new Line2D.Double(12, 37.4, 26, 37.4));
        g.draw(new Line2D.Double(12, 38.6, 26, 38.6));
        g.draw(new Line2D.Double(34, 12, 42, 12));
        g.draw(new Arc2D.Double(26, 4, 16, 16, 0, -90, Arc2D.OPEN));
    }

    private void drawFront(Graphics2D g, AiPalette p)
    {
        g.setColor(p.elementFill);
        g.fill(new Rectangle2D.Double(66, 19, 38, 19));
        Path2D roof = new Path2D.Double();
        roof.moveTo(62, 20);
        roof.lineTo(85, 4);
        roof.lineTo(108, 20);
        roof.closePath();
        g.setColor(AiPalette.alpha(p.accent, p.isDark ? 0.55 : 0.4));
        g.fill(roof);
        g.setColor(p.elementBorder);
        g.setStroke(new BasicStroke(0.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(roof);
        g.draw(new Rectangle2D.Double(66, 20, 38, 18));
        g.draw(new Rectangle2D.Double(72, 25, 9, 7));
        g.draw(new Line2D.Double(76.5, 25, 76.5, 32));
        g.draw(new Rectangle2D.Double(90, 25, 7, 13));
        g.draw(new Line2D.Double(60, 38, 110, 38));
    }
}
