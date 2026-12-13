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
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ResourceBundle;

import javax.swing.JComponent;

import com.horstmann.violet.framework.swingextension.ToolShapes;

/**
 * The little picture of a way, drawn on a stage of {@value #STAGE_WIDTH} x {@value #STAGE_HEIGHT} scaled to the card. The
 * skill: the assistant writes, alone, a file that is then opened in Violet. The MCP server: the assistant and Violet talk to
 * each other, and the assistant's conversation shows the diagram Violet drew and checked. Colors of the current theme, read
 * when painting.
 */
class WaysPicture extends JComponent implements HeightForWidth
{
    /** Which way */
    enum Way
    {
        SKILL, MCP
    }

    private static final int STAGE_WIDTH = 316;

    private static final int STAGE_HEIGHT = 124;

    private final Way way;

    private final ResourceBundle bundle;

    WaysPicture(Way way, ResourceBundle bundle)
    {
        this.way = way;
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
            if (this.way == Way.SKILL)
            {
                paintSkill(g2, p);
            }
            else
            {
                paintMcp(g2, p);
            }
        }
        finally
        {
            g2.dispose();
        }
    }

    private void paintSkill(Graphics2D g2, AiPalette p)
    {
        // The assistant writes...
        RoundRectangle2D bubble = new RoundRectangle2D.Double(6, 14, 92, 72, 16, 16);
        Path2D tail = new Path2D.Double();
        tail.moveTo(18, 84);
        tail.lineTo(12, 96);
        tail.lineTo(32, 85);
        tail.closePath();
        g2.setColor(p.isDark ? p.elementFill : new Color(0xF4F1FB));
        g2.fill(bubble);
        g2.fill(tail);
        g2.setColor(p.line);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(bubble);
        paintSparkles(g2, p, 22, 31, 10);
        paintBars(g2, AiPalette.alpha(p.common, 0.75), 38, 27, new double[] { 48, 34 });
        paintBars(g2, AiPalette.alpha(p.textMuted, 0.45), 16, 50, new double[] { 70, 56, 64 });

        paintArrow(g2, p.common, 104, 50, 124, 50);

        // ...a file...
        double fx = 131;
        double fy = 8;
        double fw = 56;
        double fh = 78;
        double fold = 14;
        Path2D page = new Path2D.Double();
        page.moveTo(fx, fy + 4);
        page.quadTo(fx, fy, fx + 4, fy);
        page.lineTo(fx + fw - fold, fy);
        page.lineTo(fx + fw, fy + fold);
        page.lineTo(fx + fw, fy + fh - 4);
        page.quadTo(fx + fw, fy + fh, fx + fw - 4, fy + fh);
        page.lineTo(fx + 4, fy + fh);
        page.quadTo(fx, fy + fh, fx, fy + fh - 4);
        page.closePath();
        g2.setColor(p.elementFill);
        g2.fill(page);
        g2.setColor(p.line);
        g2.draw(page);
        Path2D corner = new Path2D.Double();
        corner.moveTo(fx + fw - fold, fy);
        corner.lineTo(fx + fw - fold, fy + fold);
        corner.lineTo(fx + fw, fy + fold);
        g2.draw(corner);
        g2.setFont(AiPalette.font(Font.BOLD, 9f));
        g2.setColor(p.common);
        g2.drawString("</>", (float) fx + 8, (float) fy + 21);
        paintBars(g2, AiPalette.alpha(p.textMuted, 0.4), fx + 8, fy + 32, new double[] { 38, 30, 40, 24 });
        String extension = ".violet.html";
        Font extensionFont = AiPalette.font(Font.BOLD, 8.5f);
        FontMetrics metrics = g2.getFontMetrics(extensionFont);
        double pillWidth = metrics.stringWidth(extension) + 14;
        RoundRectangle2D pill = new RoundRectangle2D.Double(fx + fw / 2 - pillWidth / 2, fy + fh - 10, pillWidth, 17, 17, 17);
        g2.setColor(p.isDark ? new Color(0x1F9E91) : p.common);
        g2.fill(pill);
        drawCentered(g2, extension, pill.getCenterX(), pill.getCenterY() + 3.2, extensionFont, Color.WHITE, pillWidth);

        paintArrow(g2, p.common, 194, 50, 214, 50);

        // ...opened in Violet
        paintVioletWindow(g2, p, new Rectangle2D.Double(221, 14, 90, 72), false);

        Font label = AiPalette.font(Font.PLAIN, 10.5f);
        drawCentered(g2, this.bundle.getString("picture.skill.assistant"), 52, 116, label, p.textMuted, 100);
        drawCentered(g2, this.bundle.getString("picture.skill.file"), 159, 116, label, p.textMuted, 90);
        drawCentered(g2, this.bundle.getString("picture.skill.violet"), 266, 116, label, p.textMuted, 100);
    }

    private void paintMcp(Graphics2D g2, AiPalette p)
    {
        // The assistant's conversation, showing the diagram
        RoundRectangle2D window = new RoundRectangle2D.Double(4, 4, 150, 96, 12, 12);
        g2.setColor(p.isDark ? p.elementFill : new Color(0xF4F1FB));
        g2.fill(window);
        g2.setColor(p.line);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(window);
        paintSparkles(g2, p, 15, 15, 7);
        paintBars(g2, AiPalette.alpha(p.textMuted, 0.45), 27, 12, new double[] { 40 });
        g2.setColor(p.line);
        g2.draw(new Line2D.Double(4, 26, 154, 26));
        RoundRectangle2D question = new RoundRectangle2D.Double(84, 32, 64, 13, 13, 13);
        g2.setColor(AiPalette.alpha(p.accent, p.isDark ? 0.35 : 0.18));
        g2.fill(question);
        RoundRectangle2D answer = new RoundRectangle2D.Double(10, 50, 112, 44, 10, 10);
        g2.setColor(p.canvas);
        g2.fill(answer);
        g2.setColor(AiPalette.alpha(p.accent, 0.6));
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(answer);
        paintMiniDiagram(g2, p, new Rectangle2D.Double(16, 54, 100, 36));

        // Both ways through MCP
        paintArrow(g2, p.accent, 160, 40, 201, 40);
        paintArrow(g2, p.accent, 201, 66, 160, 66);
        Font pillFont = AiPalette.font(Font.BOLD, 9f);
        String link = this.bundle.getString("picture.mcp.link");
        double pillWidth = g2.getFontMetrics(pillFont).stringWidth(link) + 14;
        RoundRectangle2D pill = new RoundRectangle2D.Double(180.5 - pillWidth / 2, 45, pillWidth, 16, 16, 16);
        g2.setColor(p.brand);
        g2.fill(pill);
        drawCentered(g2, link, pill.getCenterX(), pill.getCenterY() + 3.2, pillFont, Color.WHITE, pillWidth);

        // Violet, which draws and checks
        paintVioletWindow(g2, p, new Rectangle2D.Double(207, 12, 98, 80), true);

        Font label = AiPalette.font(Font.PLAIN, 10.5f);
        drawCentered(g2, this.bundle.getString("picture.mcp.assistant"), 79, 116, label, p.textMuted, 150);
        drawCentered(g2, this.bundle.getString("picture.mcp.violet"), 256, 116, label, p.textMuted, 118);
    }

    /**
     * A small window of Violet showing a diagram, with a check mark when it was checked
     */
    private void paintVioletWindow(Graphics2D g2, AiPalette p, Rectangle2D r, boolean isChecked)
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
        if (isChecked)
        {
            double cx = r.getMaxX() - 2;
            double cy = r.getMaxY() - 2;
            double radius = 10;
            g2.setColor(p.background);
            g2.fill(new Ellipse2D.Double(cx - radius - 2, cy - radius - 2, 2 * radius + 4, 2 * radius + 4));
            g2.setColor(p.success);
            g2.fill(new Ellipse2D.Double(cx - radius, cy - radius, 2 * radius, 2 * radius));
            Path2D check = new Path2D.Double();
            check.moveTo(cx - 4.5, cy + 0.3);
            check.lineTo(cx - 1.3, cy + 3.5);
            check.lineTo(cx + 4.8, cy - 3.2);
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(check);
        }
    }

    /**
     * Three classes linked, the same in Violet and in the assistant's preview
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
