package com.horstmann.violet.application.home;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

import javax.swing.Icon;
import javax.swing.UIManager;

import com.horstmann.violet.application.product.VioletFlower;

/**
 * The picture of the splash screen and of the about box of Violet Home Editor: a house at dusk whose plan is drawn on the sheet
 * below, and the name of the application. Low, the banner above the authors: the name and a small house. Drawn, not an image, so
 * sharp on every screen; the same in both themes.
 */
class HomePicture implements Icon
{
    private static final Color BRAND = new Color(0x5B2C91);
    private static final Color GREY = new Color(0x5A5966);
    private static final Color BLUEPRINT = new Color(0x8FA3D9);
    private static final Color ROOF = new Color(0x7A5BC7);
    private static final Color ROOF_DARK = new Color(0x5F43A8);
    private static final Color WALL = new Color(0xFFFDFA);
    private static final Color WALL_SHADE = new Color(0xE9E4F4);
    private static final Color LINE = new Color(0x4A3E70);
    private static final Color LIGHT = new Color(0xFFD98A);
    private static final Color ORANGE = new Color(0xF5993D);
    private static final Color GRASS = new Color(0xCFE6CF);
    private static final Color TREE = new Color(0x8CC09A);

    private final int width;

    private final int height;

    HomePicture(int width, int height)
    {
        this.width = width;
        this.height = height;
    }

    @Override
    public int getIconWidth()
    {
        return this.width;
    }

    @Override
    public int getIconHeight()
    {
        return this.height;
    }

    @Override
    public void paintIcon(Component c, Graphics graphics, int x, int y)
    {
        Graphics2D g = (Graphics2D) graphics.create(x, y, this.width, this.height);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setPaint(new GradientPaint(0, 0, Color.WHITE, 0, this.height, new Color(0xF1ECFB)));
        g.fillRect(0, 0, this.width, this.height);
        if (this.height < this.width / 3)
        {
            drawBanner(g);
        }
        else
        {
            drawPicture(g);
        }
        g.dispose();
    }

    private void drawBanner(Graphics2D g)
    {
        drawName(g, 24, 50, 34);
        AffineTransform saved = g.getTransform();
        g.translate(302, 8);
        g.scale(0.4, 0.4);
        drawHouse(g);
        g.setTransform(saved);
    }

    private void drawPicture(Graphics2D g)
    {
        drawSheet(g);
        AffineTransform saved = g.getTransform();
        g.translate(178, 14);
        g.scale(0.86, 0.86);
        drawHouse(g);
        g.setTransform(saved);
        // The name on a veil, so that the plan stays behind it
        g.setPaint(new GradientPaint(0, 150, new Color(255, 255, 255, 0), 0, 176, new Color(255, 255, 255, 215)));
        g.fillRect(0, 150, this.width, 26);
        g.setColor(new Color(255, 255, 255, 215));
        g.fillRect(0, 176, this.width, this.height - 176);
        drawName(g, 22, 214, 43);
        g.setFont(getFont(Font.ITALIC, 14));
        g.setColor(new Color(0x2F2B45));
        String license = "GPL License";
        double textWidth = g.getFontMetrics().stringWidth(license);
        g.drawString(license, (float) (this.width - 42 - textWidth), 246f);
        g.setColor(ORANGE);
        g.fill(new Rectangle2D.Double(this.width - 34, 237, 9, 9));
    }

    /** "Violet" in violet, "Home Editor" in grey, as the name of the other application of the family */
    private void drawName(Graphics2D g, double x, double baseline, double size)
    {
        Font bold = getFont(Font.BOLD, size);
        Font name = getFont(Font.BOLD, size * 0.76);
        g.setFont(bold);
        g.setColor(BRAND);
        g.drawString("Violet", (float) x, (float) baseline);
        double start = x + g.getFontMetrics().stringWidth("Violet") + size * 0.24;
        g.setFont(name);
        g.setColor(GREY);
        g.drawString("Home Editor", (float) start, (float) baseline);
    }

    private Font getFont(int style, double size)
    {
        Font base = UIManager.getFont("Label.font");
        return (base != null ? base : new Font(Font.SANS_SERIF, Font.PLAIN, 12)).deriveFont(style, (float) size);
    }

    /**
     * The plan, as on tracing paper: walls, openings, stairs and dimensions
     */
    private void drawSheet(Graphics2D g)
    {
        g.setColor(new Color(0x8FA3D9 & 0xFFFFFF | 0x22000000, true));
        g.setStroke(new BasicStroke(0.6f));
        for (int gx = 0; gx <= this.width; gx += 16)
        {
            g.draw(new Line2D.Double(gx, 0, gx, this.height));
        }
        for (int gy = 0; gy <= this.height; gy += 16)
        {
            g.draw(new Line2D.Double(0, gy, this.width, gy));
        }
        g.setColor(BLUEPRINT);
        g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        Path2D walls = new Path2D.Double();
        walls.moveTo(56, 132);
        walls.lineTo(30, 132);
        walls.lineTo(30, 40);
        walls.lineTo(64, 40);
        walls.moveTo(92, 40);
        walls.lineTo(164, 40);
        walls.lineTo(164, 132);
        walls.lineTo(100, 132);
        g.draw(walls);
        g.setStroke(new BasicStroke(1.2f));
        g.draw(new Line2D.Double(112, 40, 112, 62));
        g.draw(new Line2D.Double(112, 82, 112, 132));
        g.draw(new Line2D.Double(112, 92, 164, 92));
        g.setStroke(new BasicStroke(0.8f));
        g.draw(new Rectangle2D.Double(64, 38.6, 28, 2.8));
        g.draw(new Rectangle2D.Double(56, 130.6, 44, 2.8));
        g.draw(new Line2D.Double(112, 62, 132, 62));
        g.draw(new Arc2D.Double(92, 42, 40, 40, 0, -90, Arc2D.OPEN));
        for (int i = 0; i < 7; i++)
        {
            g.draw(new Line2D.Double(36 + i * 6, 46, 36 + i * 6, 62));
        }
        // Dimensions
        g.draw(new Line2D.Double(30, 24, 164, 24));
        g.draw(new Line2D.Double(16, 40, 16, 132));
        for (double[] aTick : new double[][] { { 30, 24 }, { 112, 24 }, { 164, 24 }, { 16, 40 }, { 16, 132 } })
        {
            g.draw(new Line2D.Double(aTick[0] - 3, aTick[1] + 3, aTick[0] + 3, aTick[1] - 3));
        }
        g.setFont(getFont(Font.PLAIN, 8));
        g.drawString("8,20", 62f, 21f);
        g.drawString("5,20", 128f, 21f);
    }

    /**
     * The house, on a 240 x 165 board: a gabled front with the flower as its rose window, a wing behind
     */
    private void drawHouse(Graphics2D g)
    {
        // Ground and trees
        g.setColor(GRASS);
        g.fill(new Ellipse2D.Double(4, 142, 232, 22));
        g.setColor(TREE);
        g.fill(new Ellipse2D.Double(206, 82, 30, 52));
        g.fill(new Ellipse2D.Double(4, 104, 24, 38));
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(0x6E9A7B));
        g.draw(new Line2D.Double(221, 112, 221, 150));
        g.draw(new Line2D.Double(16, 122, 16, 150));

        // The wing, its roof and its bay
        fill(g, WALL_SHADE, new Rectangle2D.Double(98, 86, 106, 64));
        Path2D roof = polygon(92, 88, 112, 44, 192, 44, 212, 88);
        fill(g, ROOF, roof);
        Shape clip = g.getClip();
        g.clip(roof);
        g.setColor(new Color(255, 255, 255, 60));
        g.setStroke(new BasicStroke(1f));
        for (int i = 1; i < 6; i++)
        {
            g.draw(new Line2D.Double(88, 44 + i * 7.4, 214, 44 + i * 7.4));
        }
        g.setClip(clip);
        fill(g, WALL, new Rectangle2D.Double(174, 30, 11, 22));
        fill(g, LIGHT, new Rectangle2D.Double(142, 104, 48, 46));
        g.draw(new Line2D.Double(166, 104, 166, 150));

        // The gabled front
        fill(g, WALL, polygon(34, 150, 34, 76, 80, 30, 126, 76, 126, 150));
        Path2D edge = polygon(80, 16, 134, 70, 127, 77, 80, 31, 33, 77, 26, 70);
        fill(g, ROOF_DARK, edge);
        fill(g, LIGHT, new Rectangle2D.Double(46, 98, 28, 26));
        g.draw(new Line2D.Double(60, 98, 60, 124));
        fill(g, ORANGE, new Rectangle2D.Double(88, 104, 24, 46));
        g.fill(new Ellipse2D.Double(105, 127, 3, 3));
        AffineTransform flower = AffineTransform.getTranslateInstance(80, 66);
        flower.scale(1.05, 1.05);
        flower.translate(-12, -12.5);
        g.setColor(BRAND);
        g.fill(flower.createTransformedShape(VioletFlower.create()));
        g.setColor(LINE);
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(14, 150, 226, 150));
    }

    private void fill(Graphics2D g, Color color, Shape shape)
    {
        g.setColor(color);
        g.fill(shape);
        g.setColor(LINE);
        g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(shape);
    }

    private Path2D polygon(double... points)
    {
        Path2D path = new Path2D.Double();
        path.moveTo(points[0], points[1]);
        for (int i = 2; i < points.length; i += 2)
        {
            path.lineTo(points[i], points[i + 1]);
        }
        path.closePath();
        return path;
    }
}
