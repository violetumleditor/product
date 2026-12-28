/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application.help;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import java.util.function.IntConsumer;
import javax.swing.JComponent;
import javax.swing.UIManager;
import com.horstmann.violet.application.product.VioletFlower;

/**
 * The illustrations of a getting started guide, drawn on a virtual 640 x 290 stage scaled to the component (so the same on a
 * phone and a desktop): what the courses of the products have in common, i.e. the stage, the badge, the swipe, the window of the
 * application, the cursor which mimes the gestures and the tools to draw and animate. A course (texts and scenes) extends it. Only
 * the steps move, in a loop; the first and last pages are still pictures.
 */
public abstract class GettingStartedScenes extends JComponent
{

    /**
     * @return the number of pages: an introduction, the steps, then the end
     */
    protected abstract int getPageCount();

    /**
     * Draws the illustration of a page on the stage
     *
     * @param page from 0
     * @param t seconds since the page is shown
     */
    protected abstract void drawScene(Graphics2D g, int page, double t);

    /**
     * @return the drawing of the application's icon, on a 24 x 24 grid
     */
    protected Shape getLogo()
    {
        return VioletFlower.create();
    }

    /**
     * @param onSwipe told +1 (next page) or -1 (previous one)
     */
    void setSwipeListener(IntConsumer onSwipe)
    {
        this.onSwipe = onSwipe;
    }

    boolean hasString(String key)
    {
        return this.course.containsKey(key) || this.common.containsKey(key);
    }

    /**
     * @param course the texts of the pages and of their illustrations: {@code page0.title}, {@code page0.text}...
     */
    protected GettingStartedScenes(ResourceBundle course)
    {
        this.course = course;
        setOpaque(true);
        addMouseListener(new MouseAdapter()
        {
            @Override
            public void mousePressed(MouseEvent e)
            {
                pressX = e.getX();
                pressY = e.getY();
            }

            @Override
            public void mouseReleased(MouseEvent e)
            {
                int dx = e.getX() - pressX;
                int dy = e.getY() - pressY;
                if (Math.abs(dx) > SWIPE_DISTANCE && Math.abs(dx) > 2 * Math.abs(dy))
                {
                    GettingStartedScenes.this.onSwipe.accept(dx < 0 ? 1 : -1);
                }
            }
        });
    }

    /**
     * Shows a page, its demonstration from the start
     */
    void showPage(int page)
    {
        this.page = page;
        this.pageStart = System.nanoTime();
        repaint();
    }

    /**
     * @return true for the pages whose demonstration moves (the steps)
     */
    boolean isAnimated(int page)
    {
        return page > 0 && page < getPageCount() - 1;
    }

    @Override
    public java.awt.Dimension getPreferredSize()
    {
        return new java.awt.Dimension(STAGE_WIDTH, STAGE_HEIGHT);
    }

    @Override
    public java.awt.Dimension getMinimumSize()
    {
        return new java.awt.Dimension(0, 0);
    }

    @Override
    protected void paintComponent(Graphics g)
    {
        drawPage((Graphics2D) g, getWidth(), getHeight(), (System.nanoTime() - this.pageStart) / 1e9);
    }

    /**
     * Draws the page shown at a moment of its demonstration
     *
     * @param t seconds since the start of the demonstration
     */
    void drawPage(Graphics2D g, int width, int height, double t)
    {
        this.p = GettingStartedPalette.current();
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g2.setPaint(new GradientPaint(0, 0, this.p.bandTop, 0, height, this.p.bandBottom));
        g2.fillRect(0, 0, width, height);
        g2.setColor(this.p.separator);
        g2.fillRect(0, height - 1, width, 1);
        // Every scene keeps its content within the middle of the stage: on a narrow screen (a phone held upright), its empty
        // sides are cut rather than the whole scene made smaller
        double scale = Math.min(width / (double) CONTENT_WIDTH, height / (double) STAGE_HEIGHT);
        Graphics2D stage = (Graphics2D) g2.create();
        stage.translate((width - STAGE_WIDTH * scale) / 2, (height - STAGE_HEIGHT * scale) / 2);
        stage.scale(scale, scale);
        drawScene(stage, this.page, t);
        stage.dispose();
        drawBadge(g2, Math.max(1, Math.min(1.15, scale)));
        g2.dispose();
    }

    /**
     * Pill at the top left telling it is the getting started guide, and where we are
     */
    protected void drawBadge(Graphics2D g2, double scale)
    {
        String text;
        if (this.page == 0)
        {
            text = getString("badge.welcome");
        }
        else if (this.page == getPageCount() - 1)
        {
            text = getString("badge.done");
        }
        else
        {
            text = getString("badge.step").replace("{0}", Integer.toString(this.page)).replace("{1}",
                    Integer.toString(getPageCount() - 2));
        }
        Graphics2D g = (Graphics2D) g2.create();
        g.translate(14, 12);
        g.scale(scale, scale);
        g.setFont(getBaseFont().deriveFont(Font.BOLD, 10.5f));
        FontMetrics metrics = g.getFontMetrics();
        double width = metrics.stringWidth(text) + 22;
        double height = 22;
        g.setColor(GettingStartedPalette.alpha(this.p.card, this.p.isDark ? 0.75 : 0.85));
        g.fill(new RoundRectangle2D.Double(0, 0, width, height, height, height));
        g.setColor(GettingStartedPalette.alpha(this.p.accent, 0.3));
        g.draw(new RoundRectangle2D.Double(0.5, 0.5, width - 1, height - 1, height - 1, height - 1));
        g.setColor(this.p.accent);
        g.drawString(text, 11f, (float) (height / 2 + metrics.getAscent() / 2.0 - 1.5));
        g.dispose();
    }

    protected void drawValueIcon(Graphics2D g, int kind)
    {
        if (kind == 0)
        {
            // Lock
            g.draw(new Arc2D.Double(-4.5, -9, 9, 10, 0, 180, Arc2D.OPEN));
            g.draw(new Line2D.Double(-4.5, -4, -4.5, -2));
            g.draw(new Line2D.Double(4.5, -4, 4.5, -2));
            g.fill(new RoundRectangle2D.Double(-7, -2, 14, 10, 3, 3));
        }
        else if (kind == 1)
        {
            // Computer and phone
            g.draw(new RoundRectangle2D.Double(-9, -7, 13, 10, 2, 2));
            g.draw(new Line2D.Double(-5, 6, 0, 6));
            g.draw(new RoundRectangle2D.Double(4, -3, 6, 11, 2, 2));
        }
        else
        {
            // Heart
            Path2D heart = new Path2D.Double();
            heart.moveTo(0, 7);
            heart.curveTo(-10, 0, -7, -9, 0, -4);
            heart.curveTo(7, -9, 10, 0, 0, 7);
            g.fill(heart);
        }
    }

    protected static double mixValue(double from, double to, double ratio)
    {
        return from + (to - from) * ratio;
    }

    /**
     * The icon of a diagram file, with its name below
     */
    protected void drawFileIcon(Graphics2D g, double cx, double cy)
    {
        double w = 46;
        double h = 58;
        double x = cx - w / 2;
        double y = cy - h / 2;
        Path2D sheet = new Path2D.Double();
        sheet.moveTo(x, y);
        sheet.lineTo(x + w - 12, y);
        sheet.lineTo(x + w, y + 12);
        sheet.lineTo(x + w, y + h);
        sheet.lineTo(x, y + h);
        sheet.closePath();
        drawShadow(g, x, y, w, h, 4);
        g.setColor(this.p.card);
        g.fill(sheet);
        g.setColor(this.p.elementBorder);
        g.setStroke(new BasicStroke(1.2f));
        g.draw(sheet);
        g.draw(new Line2D.Double(x + w - 12, y, x + w - 12, y + 12));
        g.draw(new Line2D.Double(x + w - 12, y + 12, x + w, y + 12));
        g.setColor(this.p.brand);
        g.fill(new RoundRectangle2D.Double(x + 6, y + h - 22, w - 12, 14, 4, 4));
        drawCenteredText(g, "HTML", cx, y + h - 11.5, getBaseFont().deriveFont(Font.BOLD, 8.5f), Color.WHITE, w - 14);
        Graphics2D icon = (Graphics2D) g.create();
        icon.translate(cx - 9, y + 12);
        icon.scale(18 / 24.0, 18 / 24.0);
        icon.setColor(this.p.accent);
        icon.fill(getLogo());
        icon.dispose();
        Font font = getBaseFont().deriveFont(Font.PLAIN, 8.5f);
        // The name, then its extension below
        String file = getString("scene.file.name");
        int dot = file.indexOf('.');
        String[] lines = dot > 0 ? new String[]
        {
                file.substring(0, dot), file.substring(dot)
        } : new String[]
        {
                file
        };
        for (int i = 0; i < lines.length; i++)
        {
            drawCenteredText(g, lines[i], cx, y + h + 14 + i * 11, font, i == 0 ? this.p.text : this.p.textMuted, 120);
        }
    }

    protected void drawLogo(Graphics2D g, double cx, double cy, double size)
    {
        Graphics2D l = (Graphics2D) g.create();
        l.translate(cx, cy);
        double half = size / 2;
        double arc = size * 0.45;
        l.setColor(GettingStartedPalette.alpha(this.p.shadow, 0.9));
        l.fill(new RoundRectangle2D.Double(-half + 2, -half + 5, size - 4, size, arc, arc));
        l.setColor(this.p.brand);
        l.fill(new RoundRectangle2D.Double(-half, -half, size, size, arc, arc));
        double scale = size * 0.72 / 24;
        l.scale(scale, scale);
        l.translate(-12, -12.5);
        l.setColor(Color.WHITE);
        l.fill(getLogo());
        l.dispose();
    }

    protected void drawWindow(Graphics2D g, String title)
    {
        drawShadow(g, WINDOW_X, WINDOW_Y, WINDOW_WIDTH, WINDOW_HEIGHT, 14);
        drawWindowFrame(g, WINDOW_X, WINDOW_Y, WINDOW_WIDTH, WINDOW_HEIGHT, title);
    }

    protected void drawWindowFrame(Graphics2D g, double x, double y, double w, double h, String title)
    {
        RoundRectangle2D window = new RoundRectangle2D.Double(x, y, w, h, 14, 14);
        g.setColor(this.p.card);
        g.fill(window);
        g.setColor(this.p.cardBorder);
        g.setStroke(new BasicStroke(1f));
        g.draw(window);
        Graphics2D icon = (Graphics2D) g.create();
        icon.translate(x + 10, y + 5);
        icon.scale(13 / 24.0, 13 / 24.0);
        icon.setColor(this.p.accent);
        icon.fill(getLogo());
        icon.dispose();
        g.setFont(getBaseFont().deriveFont(Font.BOLD, 10f));
        g.setColor(this.p.textMuted);
        g.drawString(title, (float) (x + 28), (float) (y + 15.5));
        g.setColor(this.p.separator);
        for (int i = 0; i < 3; i++)
        {
            g.fill(new Ellipse2D.Double(x + w - 16 - i * 12, y + 8, 6, 6));
        }
        g.fill(new Rectangle2D.Double(x, y + 22, w, 1));
    }

    protected Rectangle2D getCanvas()
    {
        return new Rectangle2D.Double(CANVAS_X, CANVAS_Y, WINDOW_X + WINDOW_WIDTH - 1 - CANVAS_X,
                WINDOW_Y + WINDOW_HEIGHT - 1 - CANVAS_Y);
    }

    protected void drawArrowHead(Graphics2D g, double tipX, double tipY, double angle, double size, boolean isFilled)
    {
        Path2D head = new Path2D.Double();
        head.moveTo(0, 0);
        head.lineTo(-size, -size / 2);
        head.lineTo(-size, size / 2);
        head.closePath();
        AffineTransform transform = AffineTransform.getTranslateInstance(tipX, tipY);
        transform.rotate(angle);
        Shape shape = transform.createTransformedShape(head);
        g.setColor(isFilled ? this.p.elementBorder : this.p.elementFill);
        g.fill(shape);
        g.setColor(this.p.elementBorder);
        g.setStroke(new BasicStroke(1.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(shape);
    }

    /**
     * A pill telling the gesture shown, in violet for what belongs to the diagram, in teal for the common tools
     */
    protected void drawChip(Graphics2D g, double cx, double y, String text, double appear, Color color)
    {
        if (appear <= 0)
        {
            return;
        }
        Graphics2D c = alpha(g, appear);
        Font font = getBaseFont().deriveFont(Font.BOLD, 10.5f);
        c.setFont(font);
        FontMetrics metrics = c.getFontMetrics();
        double width = metrics.stringWidth(text) + 24;
        double height = 22;
        double x = cx - width / 2;
        c.setColor(GettingStartedPalette.alpha(this.p.shadow, 0.8));
        c.fill(new RoundRectangle2D.Double(x, y + 2, width, height, height, height));
        c.setColor(color);
        c.fill(new RoundRectangle2D.Double(x, y, width, height, height, height));
        double luminance = (0.299 * color.getRed() + 0.587 * color.getGreen() + 0.114 * color.getBlue()) / 255;
        c.setColor(luminance > 0.62 ? new Color(0x14121F) : Color.WHITE);
        c.drawString(text, (float) (x + 12), (float) (y + height / 2 + metrics.getAscent() / 2.0 - 1.5));
        c.dispose();
    }

    /**
     * The mouse pointer of the demonstrations, with a ripple when it clicks
     *
     * @param clickAge seconds since the last click
     */
    protected void drawCursor(Graphics2D g, Point2D position, boolean isPressed, double clickAge)
    {
        double x = position.getX();
        double y = position.getY();
        if (clickAge >= 0 && clickAge < 0.5)
        {
            double e = easeOut(clickAge / 0.5);
            g.setColor(GettingStartedPalette.alpha(this.p.brand, 0.45 * (1 - e)));
            double r = 5 + 18 * e;
            g.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
        }
        Graphics2D c = (Graphics2D) g.create();
        c.translate(x, y);
        double scale = isPressed ? 1.0 : 1.12;
        c.scale(scale, scale);
        Path2D pointer = new Path2D.Double();
        pointer.moveTo(0, 0);
        pointer.lineTo(0, 17);
        pointer.lineTo(4.2, 13.2);
        pointer.lineTo(7.2, 19.6);
        pointer.lineTo(10, 18.4);
        pointer.lineTo(7.1, 12.2);
        pointer.lineTo(12.4, 12.2);
        pointer.closePath();
        c.setColor(new Color(0, 0, 0, 50));
        c.translate(1, 2);
        c.fill(pointer);
        c.translate(-1, -2);
        c.setColor(Color.WHITE);
        c.fill(pointer);
        c.setColor(new Color(0x1F1B2E));
        c.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        c.draw(pointer);
        c.dispose();
    }

    protected void drawShadow(Graphics2D g, double x, double y, double w, double h, double arc)
    {
        for (int i = 1; i <= 4; i++)
        {
            g.setColor(GettingStartedPalette.alpha(this.p.shadow, 0.5 / i));
            g.fill(new RoundRectangle2D.Double(x - i, y + i * 1.5, w + 2 * i, h + i, arc + i * 2, arc + i * 2));
        }
    }

    protected void drawGrid(Graphics2D g, Rectangle2D area)
    {
        g.setColor(this.p.canvas);
        g.fill(area);
        g.setColor(this.p.gridDot);
        double step = 16;
        for (double gx = Math.ceil(area.getX() / step) * step; gx < area.getMaxX(); gx += step)
        {
            for (double gy = Math.ceil(area.getY() / step) * step; gy < area.getMaxY(); gy += step)
            {
                g.fill(new Rectangle2D.Double(gx - 0.8, gy - 0.8, 1.6, 1.6));
            }
        }
    }

    protected void arrowV(Graphics2D g, double tipX, double tipY, double angle, double size)
    {
        Path2D head = new Path2D.Double();
        head.moveTo(-size, -size / 2);
        head.lineTo(0, 0);
        head.lineTo(-size, size / 2);
        AffineTransform transform = AffineTransform.getTranslateInstance(tipX, tipY);
        transform.rotate(angle);
        g.draw(transform.createTransformedShape(head));
    }

    protected void dashedRectangle(Graphics2D g, double x, double y, double w, double h)
    {
        Graphics2D d = (Graphics2D) g.create();
        d.setStroke(new BasicStroke(1.1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1, new float[]
        {
                2.5f, 2f
        }, 0));
        d.draw(new Rectangle2D.Double(x, y, w, h));
        d.dispose();
    }

    protected void drawCenteredText(Graphics2D g, String text, double cx, double baseline, Font font, Color color,
            double maxWidth)
    {
        Font fitted = fit(g, text, font, maxWidth);
        FontMetrics metrics = g.getFontMetrics(fitted);
        g.setFont(fitted);
        g.setColor(color);
        g.drawString(text, (float) (cx - metrics.stringWidth(text) / 2.0), (float) baseline);
    }

    protected void drawFittedString(Graphics2D g, String text, double x, double baseline, Font font, double maxWidth)
    {
        g.setFont(fit(g, text, font, maxWidth));
        g.drawString(text, (float) x, (float) baseline);
    }

    protected static Font fit(Graphics2D g, String text, Font font, double maxWidth)
    {
        Font fitted = font;
        while (g.getFontMetrics(fitted).stringWidth(text) > maxWidth && fitted.getSize2D() > 6)
        {
            fitted = fitted.deriveFont(fitted.getSize2D() - 0.5f);
        }
        return fitted;
    }

    protected static List<String> wrap(String text, FontMetrics metrics, double width)
    {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String aWord : text.split(" "))
        {
            String candidate = line.length() == 0 ? aWord : line + " " + aWord;
            if (line.length() > 0 && metrics.stringWidth(candidate) > width)
            {
                lines.add(line.toString());
                line = new StringBuilder(aWord);
            }
            else
            {
                line = new StringBuilder(candidate);
            }
        }
        lines.add(line.toString());
        return lines;
    }

    protected static Point2D rotate(Point2D point, Point2D center, double degrees)
    {
        double a = Math.toRadians(degrees);
        double dx = point.getX() - center.getX();
        double dy = point.getY() - center.getY();
        return new Point2D.Double(center.getX() + dx * Math.cos(a) - dy * Math.sin(a),
                center.getY() + dx * Math.sin(a) + dy * Math.cos(a));
    }

    protected static Graphics2D scaled(Graphics2D g, double cx, double cy, double scale)
    {
        Graphics2D copy = (Graphics2D) g.create();
        copy.translate(cx, cy);
        copy.scale(scale, scale);
        copy.translate(-cx, -cy);
        return copy;
    }

    /**
     * @return the opacity of a looping scene: it fades out at the end of a loop and in at the start of the next ones
     */
    protected static double loopAlpha(double t, double loop, double time)
    {
        double fadeIn = time < loop ? 1 : seg(t, 0, 0.35);
        return fadeIn * (1 - seg(t, loop - 0.6, loop));
    }

    protected static boolean isPressed(double t, double clickTime)
    {
        return t >= clickTime && t < clickTime + 0.16;
    }

    protected static double lastClick(double t, double... clicks)
    {
        double last = -10;
        for (double aClick : clicks)
        {
            if (aClick <= t)
            {
                last = Math.max(last, aClick);
            }
        }
        return last;
    }

    /**
     * @param keyframes rows of { time, x, y }, in time order
     * @return the position at this time, eased between two keyframes
     */
    protected static Point2D path(double t, double[][] keyframes)
    {
        if (t <= keyframes[0][0])
        {
            return new Point2D.Double(keyframes[0][1], keyframes[0][2]);
        }
        for (int i = 1; i < keyframes.length; i++)
        {
            if (t <= keyframes[i][0])
            {
                double[] from = keyframes[i - 1];
                double[] to = keyframes[i];
                double e = easeInOut((t - from[0]) / Math.max(1e-6, to[0] - from[0]));
                return new Point2D.Double(from[1] + (to[1] - from[1]) * e, from[2] + (to[2] - from[2]) * e);
            }
        }
        double[] last = keyframes[keyframes.length - 1];
        return new Point2D.Double(last[1], last[2]);
    }

    /**
     * @return a dash phase, never negative (the stroke refuses it), going on with the pattern of this length
     */
    protected static float phase(double value, double patternLength)
    {
        return (float) (((value % patternLength) + patternLength) % patternLength);
    }

    protected static double clamp01(double value)
    {
        return Math.max(0, Math.min(1, value));
    }

    protected static double seg(double t, double start, double end)
    {
        return clamp01((t - start) / (end - start));
    }

    protected static double easeOut(double x)
    {
        return 1 - Math.pow(1 - clamp01(x), 3);
    }

    protected static double easeInOut(double x)
    {
        double v = clamp01(x);
        return v < 0.5 ? 4 * v * v * v : 1 - Math.pow(-2 * v + 2, 3) / 2;
    }

    protected static double easeBack(double x)
    {
        if (x <= 0)
        {
            return 0;
        }
        if (x >= 1)
        {
            return 1;
        }
        double c1 = 1.70158;
        double c3 = c1 + 1;
        return 1 + c3 * Math.pow(x - 1, 3) + c1 * Math.pow(x - 1, 2);
    }

    /**
     * @return a copy of this graphics drawing with this opacity, multiplied by its own
     */
    protected static Graphics2D alpha(Graphics2D g, double alpha)
    {
        Graphics2D copy = (Graphics2D) g.create();
        Composite composite = g.getComposite();
        float current = composite instanceof AlphaComposite ? ((AlphaComposite) composite).getAlpha() : 1f;
        copy.setComposite(AlphaComposite.SrcOver.derive((float) (current * clamp01(alpha))));
        return copy;
    }

    protected static Font getBaseFont()
    {
        Font font = UIManager.getFont("Label.font");
        return font != null ? font : new Font(Font.SANS_SERIF, Font.PLAIN, 12);
    }

    /**
     * @return a text of the course, else of the guide
     */
    protected String getString(String key)
    {
        return (this.course.containsKey(key) ? this.course : this.common).getString(key);
    }

    /**
     * What makes Violet worth it, whatever the product: privacy, everywhere, free
     */
    protected void drawValues(Graphics2D g)
    {
        String[][] values =
        {
                { "scene.value.privacy.title", "scene.value.privacy.text" },
                { "scene.value.devices.title", "scene.value.devices.text" },
                { "scene.value.free.title", "scene.value.free.text" }
        };
        for (int i = 0; i < values.length; i++)
        {
            double y = 94 + i * 60;
            Color color = i == 0 ? this.p.common : this.p.accent;
            g.setColor(GettingStartedPalette.alpha(color, 0.16));
            g.fill(new Ellipse2D.Double(372 - 17, y - 17, 34, 34));
            Graphics2D icon = (Graphics2D) g.create();
            icon.translate(372, y);
            icon.setColor(color);
            icon.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            drawValueIcon(icon, i);
            icon.dispose();
            g.setColor(this.p.text);
            drawFittedString(g, getString(values[i][0]), 400, y - 2, getBaseFont().deriveFont(Font.BOLD, 13f), 190);
            g.setColor(this.p.textMuted);
            drawFittedString(g, getString(values[i][1]), 400, y + 14, getBaseFont().deriveFont(Font.PLAIN, 11f), 190);
        }
    }

    protected static final int STAGE_WIDTH = 640;
    protected static final int STAGE_HEIGHT = 290;
    /** Width of the middle of the stage, where every scene draws what matters */
    protected static final int CONTENT_WIDTH = 536;
    private static final int SWIPE_DISTANCE = 40;
    protected static final double WINDOW_X = 56;
    protected static final double WINDOW_Y = 40;
    protected static final double WINDOW_WIDTH = 528;
    protected static final double WINDOW_HEIGHT = 236;
    protected static final double SIDE_BAR_X = WINDOW_X + 1;
    protected static final double SIDE_BAR_WIDTH = 150;
    protected static final double CANVAS_X = SIDE_BAR_X + SIDE_BAR_WIDTH + 1;
    protected static final double CANVAS_Y = WINDOW_Y + 23;
    private final ResourceBundle course;
    private final ResourceBundle common = ResourceBundle.getBundle(GettingStartedDialog.class.getName());
    private IntConsumer onSwipe = delta -> {
        // Nobody listens yet
    };
    protected GettingStartedPalette p = GettingStartedPalette.current();
    private int page;
    private long pageStart = System.nanoTime();
    private int pressX;
    private int pressY;
}
