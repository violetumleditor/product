package com.horstmann.violet.application.ai;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ResourceBundle;

import javax.swing.JComponent;

import com.horstmann.violet.framework.swingextension.ToolShapes;

/**
 * The little picture of the skill, drawn on a stage of {@value #STAGE_WIDTH} x {@value #STAGE_HEIGHT} scaled to its place: the
 * assistant's conversation shows the diagram the skill wrote (its .violet.html file, drawn by Violet), the user asks for
 * corrections there (loop), then the file is opened in Violet. Colors of the current theme, read when painting.
 */
class SkillPicture extends JComponent implements HeightForWidth
{
    private static final int STAGE_WIDTH = 316;

    private static final int STAGE_HEIGHT = 124;

    private final ResourceBundle bundle;

    SkillPicture(ResourceBundle bundle)
    {
        this.bundle = bundle;
    }

    private double getScale(int width)
    {
        return Math.min(1.15, width / (double) STAGE_WIDTH);
    }

    @Override
    public int getHeightForWidth(int width)
    {
        return (int) Math.ceil(STAGE_HEIGHT * getScale(width));
    }

    @Override
    public Dimension getPreferredSize()
    {
        return new Dimension(STAGE_WIDTH, STAGE_HEIGHT);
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
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            double scale = getScale(getWidth());
            g2.translate((getWidth() - STAGE_WIDTH * scale) / 2, 0);
            g2.scale(scale, scale);
            paintSkill(g2, p);
        }
        finally
        {
            g2.dispose();
        }
    }

    private void paintSkill(Graphics2D g2, AiPalette p)
    {
        // The conversation of the assistant...
        RoundRectangle2D window = new RoundRectangle2D.Double(4, 4, 192, 96, 12, 12);
        g2.setColor(p.isDark ? p.elementFill : new Color(0xF4F1FB));
        g2.fill(window);
        g2.setColor(p.line);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(window);
        paintSparkles(g2, p, 15, 15, 7);
        paintBars(g2, AiPalette.alpha(p.textMuted, 0.45), 27, 12, new double[] { 48 });
        g2.setColor(p.line);
        g2.draw(new Line2D.Double(4, 26, 196, 26));

        // ...shows the diagram the skill wrote, as Violet draws it...
        RoundRectangle2D preview = new RoundRectangle2D.Double(10, 32, 122, 62, 10, 10);
        g2.setColor(p.canvas);
        g2.fill(preview);
        g2.setColor(AiPalette.alpha(p.common, 0.65));
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(preview);
        paintMiniDiagram(g2, p, new Rectangle2D.Double(16, 35, 110, 42));
        String extension = ".violet.html";
        Font extensionFont = AiPalette.font(Font.BOLD, 7.5f);
        FontMetrics metrics = g2.getFontMetrics(extensionFont);
        double pillWidth = metrics.stringWidth(extension) + 12;
        RoundRectangle2D pill = new RoundRectangle2D.Double(preview.getCenterX() - pillWidth / 2, 80, pillWidth, 13, 13, 13);
        g2.setColor(p.isDark ? new Color(0x1F9E91) : p.common);
        g2.fill(pill);
        drawCentered(g2, extension, pill.getCenterX(), pill.getCenterY() + 2.7, extensionFont, Color.WHITE, pillWidth);

        // ...and the user asks for corrections there, as many times as needed
        RoundRectangle2D request = new RoundRectangle2D.Double(140, 36, 50, 26, 10, 10);
        g2.setColor(AiPalette.alpha(p.accent, p.isDark ? 0.35 : 0.18));
        g2.fill(request);
        paintBars(g2, AiPalette.alpha(p.accent, 0.7), 147, 43, new double[] { 34, 24 });
        paintLoop(g2, p.common, 165, 79, 7);

        paintArrow(g2, p.common, 202, 50, 215, 50);

        // Then opened in Violet
        paintVioletWindow(g2, p, new Rectangle2D.Double(221, 14, 90, 72));

        Font label = AiPalette.font(Font.PLAIN, 10.5f);
        drawCentered(g2, this.bundle.getString("picture.skill.assistant"), 100, 116, label, p.textMuted, 194);
        drawCentered(g2, this.bundle.getString("picture.skill.violet"), 266, 116, label, p.textMuted, 100);
    }

    /**
     * A circular arrow: corrections asked again and again
     */
    private void paintLoop(Graphics2D g2, Color color, double cx, double cy, double radius)
    {
        double start = 40;
        double extent = 280;
        g2.setColor(color);
        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Arc2D.Double(cx - radius, cy - radius, 2 * radius, 2 * radius, start, extent, Arc2D.OPEN));
        double end = Math.toRadians(start + extent);
        double x = cx + radius * Math.cos(end);
        double y = cy - radius * Math.sin(end);
        // Direction of the arc at its end (counterclockwise on the screen)
        double dx = -Math.sin(end);
        double dy = -Math.cos(end);
        Path2D head = new Path2D.Double();
        head.moveTo(x + dx * 3.5, y + dy * 3.5);
        head.lineTo(x - dy * 3, y + dx * 3);
        head.lineTo(x + dy * 3, y - dx * 3);
        head.closePath();
        g2.fill(head);
    }

    /**
     * A small window of Violet showing a diagram
     */
    private void paintVioletWindow(Graphics2D g2, AiPalette p, Rectangle2D r)
    {
        RoundRectangle2D window = new RoundRectangle2D.Double(r.getX(), r.getY(), r.getWidth(), r.getHeight(), 10, 10);
        g2.setColor(p.canvas);
        g2.fill(window);
        Graphics2D bar = (Graphics2D) g2.create();
        bar.clip(window);
        bar.setColor(p.brand);
        bar.fill(new Rectangle2D.Double(r.getX(), r.getY(), r.getWidth(), 15));
        bar.dispose();
        g2.setColor(p.line);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(window);
        drawCentered(g2, "Violet", r.getX() + 22, r.getY() + 11, AiPalette.font(Font.BOLD, 8f), Color.WHITE, 40);
        for (int i = 0; i < 3; i++)
        {
            g2.setColor(new Color(255, 255, 255, 150));
            g2.fill(new Ellipse2D.Double(r.getMaxX() - 26 + i * 7, r.getY() + 5.5, 4, 4));
        }
        paintMiniDiagram(g2, p, new Rectangle2D.Double(r.getX() + 6, r.getY() + 21, r.getWidth() - 12, r.getHeight() - 27));
    }

    /**
     * Three classes linked
     */
    private void paintMiniDiagram(Graphics2D g2, AiPalette p, Rectangle2D r)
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

    /**
     * The sparkles of an assistant, white on a violet disc
     */
    private void paintSparkles(Graphics2D g2, AiPalette p, double cx, double cy, double radius)
    {
        g2.setColor(p.brand);
        g2.fill(new Ellipse2D.Double(cx - radius, cy - radius, 2 * radius, 2 * radius));
        double scale = radius * 1.35 / 24;
        AffineTransform transform = new AffineTransform();
        transform.translate(cx - 12 * scale, cy - 12 * scale);
        transform.scale(scale, scale);
        g2.setColor(Color.WHITE);
        g2.fill(transform.createTransformedShape(ToolShapes.SPARKLES));
    }

    /**
     * Rounded bars standing for lines of text
     */
    private void paintBars(Graphics2D g2, Color color, double x, double y, double[] widths)
    {
        g2.setColor(color);
        for (int i = 0; i < widths.length; i++)
        {
            g2.fill(new RoundRectangle2D.Double(x, y + i * 9, widths[i], 4.5, 4.5, 4.5));
        }
    }

    private void paintArrow(Graphics2D g2, Color color, double x1, double y1, double x2, double y2)
    {
        double direction = Math.signum(x2 - x1);
        g2.setColor(color);
        g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Line2D.Double(x1, y1, x2 - direction * 1.5, y2));
        Path2D head = new Path2D.Double();
        head.moveTo(x2 - direction * 6, y2 - 4.5);
        head.lineTo(x2, y2);
        head.lineTo(x2 - direction * 6, y2 + 4.5);
        g2.draw(head);
    }

    /**
     * Draws this text centered on this point, its font made smaller as long as it is wider than this width
     */
    private void drawCentered(Graphics2D g2, String text, double cx, double baseline, Font font, Color color, double maxWidth)
    {
        Font fitted = font;
        while (g2.getFontMetrics(fitted).stringWidth(text) > maxWidth && fitted.getSize2D() > 7)
        {
            fitted = fitted.deriveFont(fitted.getSize2D() - 0.5f);
        }
        g2.setFont(fitted);
        g2.setColor(color);
        g2.drawString(text, (float) (cx - g2.getFontMetrics().stringWidth(text) / 2.0), (float) baseline);
    }
}
