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
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ResourceBundle;
import java.util.function.IntConsumer;

import javax.swing.JComponent;
import javax.swing.UIManager;

import com.horstmann.violet.application.gui.MainFrame;

/**
 * The animated illustrations of the getting started guide, one per page, drawn on a virtual 640 x 290 stage scaled to the
 * component (so the same on a phone and a desktop). Each step is mimed by a cursor, as in the tutorial of a video game: the
 * scenes loop, and a page change slides the former scene out while the new one comes in. A horizontal swipe asks for the
 * next or the previous page.
 */
class GettingStartedScenes extends JComponent
{

    GettingStartedScenes(ResourceBundle bundle, IntConsumer onSwipe)
    {
        this.bundle = bundle;
        setOpaque(true);
        MouseAdapter swipe = new MouseAdapter()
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
                    onSwipe.accept(dx < 0 ? 1 : -1);
                }
            }
        };
        addMouseListener(swipe);
    }

    /**
     * Shows a page, sliding from the former one
     *
     * @param page index
     * @param isForward true when going to a next page (the scene comes from the right)
     */
    void showPage(int page, boolean isForward)
    {
        long now = System.nanoTime();
        if (this.page >= 0 && page != this.page)
        {
            this.previousPage = this.page;
            this.previousPageStart = this.pageStart;
            this.transitionStart = now;
            this.isForward = isForward;
        }
        this.page = page;
        this.pageStart = now;
        repaint();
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
        GettingStartedPalette palette = GettingStartedPalette.current();
        this.p = palette;
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        int width = getWidth();
        int height = getHeight();
        g2.drawImage(getBackgroundImage(width, height), 0, 0, null);
        // Every scene keeps its content within the middle of the stage: on a narrow screen (a phone held upright), its empty
        // sides are cut rather than the whole scene made smaller
        double scale = Math.min(width / (double) CONTENT_WIDTH, height / (double) STAGE_HEIGHT);
        double offsetX = (width - STAGE_WIDTH * scale) / 2;
        double offsetY = (height - STAGE_HEIGHT * scale) / 2;
        long now = System.nanoTime();
        double transition = this.previousPage < 0 ? 1 : clamp01((now - this.transitionStart) / 1e9 / TRANSITION_DURATION);
        double eased = easeInOut(transition);
        double direction = this.isForward ? 1 : -1;
        Graphics2D stage = (Graphics2D) g2.create();
        stage.translate(offsetX, offsetY);
        stage.scale(scale, scale);
        if (transition < 1)
        {
            Graphics2D out = alpha(stage, 1 - eased);
            out.translate(-direction * SLIDE_DISTANCE * eased, 0);
            drawScene(out, this.previousPage, (now - this.previousPageStart) / 1e9);
            out.dispose();
        }
        else
        {
            this.previousPage = -1;
        }
        Graphics2D in = alpha(stage, eased);
        in.translate(direction * SLIDE_DISTANCE * (1 - eased), 0);
        drawScene(in, this.page, (now - this.pageStart) / 1e9);
        in.dispose();
        stage.dispose();
        drawBadge(g2, Math.max(1, Math.min(1.15, scale)));
        g2.dispose();
    }

    /**
     * @return true while something moves: the dialog keeps repainting while it is shown, as every scene loops
     */
    boolean isAnimated()
    {
        return isShowing() && getHeight() > 0;
    }

    // ------------------------------------------------------------------ Background and badge

    private BufferedImage getBackgroundImage(int width, int height)
    {
        if (this.backgroundImage == null || this.backgroundImage.getWidth() != Math.max(1, width)
                || this.backgroundImage.getHeight() != Math.max(1, height) || this.isBackgroundDark != this.p.isDark)
        {
            BufferedImage image = new BufferedImage(Math.max(1, width), Math.max(1, height), BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = image.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setPaint(new GradientPaint(0, 0, this.p.bandTop, 0, height, this.p.bandBottom));
            g2.fillRect(0, 0, width, height);
            // Two soft glows, as a light behind the scene
            paintGlow(g2, width * 0.18, height * 0.15, Math.max(width, height) * 0.45, this.p.glow, 0.35);
            paintGlow(g2, width * 0.88, height * 0.95, Math.max(width, height) * 0.5, this.p.glow, 0.28);
            g2.setColor(this.p.separator);
            g2.fillRect(0, height - 1, width, 1);
            g2.dispose();
            this.backgroundImage = image;
            this.isBackgroundDark = this.p.isDark;
        }
        return this.backgroundImage;
    }

    private void paintGlow(Graphics2D g2, double x, double y, double radius, Color color, double alpha)
    {
        if (radius <= 1)
        {
            return;
        }
        g2.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) radius, new float[]
        {
                0f, 1f
        }, new Color[]
        {
                GettingStartedPalette.alpha(color, alpha), GettingStartedPalette.alpha(color, 0)
        }));
        g2.fill(new Ellipse2D.Double(x - radius, y - radius, 2 * radius, 2 * radius));
    }

    /**
     * Pill at the top left telling it is the getting started guide, and where we are
     */
    private void drawBadge(Graphics2D g2, double scale)
    {
        String text;
        boolean isDone = this.page == GettingStartedDialog.PAGE_COUNT - 1;
        if (this.page == 0)
        {
            text = getString("badge.welcome");
        }
        else if (isDone)
        {
            text = getString("badge.done");
        }
        else
        {
            text = getString("badge.step").replace("{0}", Integer.toString(this.page)).replace("{1}",
                    Integer.toString(GettingStartedDialog.PAGE_COUNT - 2));
        }
        Graphics2D g = (Graphics2D) g2.create();
        g.translate(14, 14);
        g.scale(scale, scale);
        Font font = getBaseFont().deriveFont(Font.BOLD, 10.5f);
        g.setFont(font);
        FontMetrics metrics = g.getFontMetrics();
        double iconWidth = 14;
        double width = metrics.stringWidth(text) + 22 + iconWidth;
        double height = 22;
        g.setColor(GettingStartedPalette.alpha(this.p.card, this.p.isDark ? 0.75 : 0.85));
        g.fill(new RoundRectangle2D.Double(0, 0, width, height, height, height));
        g.setColor(GettingStartedPalette.alpha(this.p.accent, 0.35));
        g.draw(new RoundRectangle2D.Double(0.5, 0.5, width - 1, height - 1, height - 1, height - 1));
        double cx = 11 + 5;
        double cy = height / 2;
        if (isDone)
        {
            g.setColor(this.p.brand);
            g.fill(new Ellipse2D.Double(cx - 6, cy - 6, 12, 12));
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D check = new Path2D.Double();
            check.moveTo(cx - 3, cy);
            check.lineTo(cx - 0.8, cy + 2.4);
            check.lineTo(cx + 3.2, cy - 2.4);
            g.draw(check);
        }
        else
        {
            g.setColor(this.p.accent);
            g.fill(createSparkle(cx, cy, 6, 0));
        }
        g.setColor(this.p.accent);
        g.drawString(text, (float) (11 + iconWidth), (float) (cy + metrics.getAscent() / 2.0 - 1.5));
        g.dispose();
    }

    // ------------------------------------------------------------------ Scenes

    private void drawScene(Graphics2D g, int scene, double t)
    {
        switch (scene)
        {
        case 0:
            drawWelcomeScene(g, t);
            break;
        case 1:
            drawCreateScene(g, t);
            break;
        case 2:
            drawAddScene(g, t);
            break;
        case 3:
            drawLinkScene(g, t);
            break;
        case 4:
            drawStyleScene(g, t);
            break;
        case 5:
            drawFinishScene(g, t);
            break;
        default:
            break;
        }
    }

    /**
     * The flower blooms petal after petal in its rounded square, among sparkles and floating diagram elements
     */
    private void drawWelcomeScene(Graphics2D g, double t)
    {
        double cx = STAGE_WIDTH / 2.0;
        double cy = 148;
        // Light rays turning slowly behind the logo
        double raysAlpha = easeOut(seg(t, 0.2, 1.2));
        drawRays(g, cx, cy, 175, t * 6, raysAlpha * (this.p.isDark ? 0.10 : 0.16));
        double pulse = 0.5 + 0.5 * Math.sin(t * 2.2);
        paintGlow(g, cx, cy, 120 + 8 * pulse, this.p.glow, 0.55 * easeOut(seg(t, 0, 0.8)));
        // Floating elements around
        double[][] floating =
        {
                { 128, 78 }, { 512, 84 }, { 150, 218 }, { 492, 214 }
        };
        for (int i = 0; i < floating.length; i++)
        {
            double appear = easeBack(seg(t, 0.9 + 0.14 * i, 1.4 + 0.14 * i));
            if (appear <= 0)
            {
                continue;
            }
            double bob = Math.sin(t * 1.3 + i * 1.7) * 5;
            Graphics2D e = alpha(g, seg(t, 0.9 + 0.14 * i, 1.2 + 0.14 * i));
            e.translate(floating[i][0], floating[i][1] + bob);
            e.scale(appear, appear);
            e.rotate(Math.toRadians(Math.sin(t * 0.9 + i) * 3));
            switch (i)
            {
            case 0:
                drawClass(e, -44, -32, 88, 64, getString("scene.name.customer"), this.p.elementFill, this.p.elementBorder, 1.2f);
                break;
            case 1:
                drawUseCase(e, -56, -22, 112, 44, getString("scene.name.order"));
                break;
            case 2:
                drawDiamond(e, 0, 0, 26);
                break;
            default:
                drawNote(e, -42, -30, 84, 60, null);
                break;
            }
            e.dispose();
        }
        // Dotted ties from the logo to the elements, drawn once they are there
        Graphics2D ties = alpha(g, 0.5 * easeOut(seg(t, 1.6, 2.4)));
        ties.setColor(this.p.accent);
        ties.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[]
        {
                1.5f, 5f
        }, phase(-t * 6, 6.5)));
        for (double[] aPoint : floating)
        {
            double dx = aPoint[0] - cx;
            double dy = aPoint[1] - cy;
            double length = Math.hypot(dx, dy);
            ties.draw(new Line2D.Double(cx + dx / length * 70, cy + dy / length * 70, aPoint[0] - dx / length * 52,
                    aPoint[1] - dy / length * 40));
        }
        ties.dispose();
        // Sparkles twinkling around
        for (int i = 0; i < 12; i++)
        {
            double angle = Math.toRadians(i * 30 + t * 9 + (i % 2) * 14);
            double radius = 92 + (i % 3) * 16;
            double twinkle = 0.5 + 0.5 * Math.sin(t * 3.1 + i * 1.3);
            double appear = seg(t, 1.0 + i * 0.05, 1.5 + i * 0.05);
            if (appear <= 0)
            {
                continue;
            }
            Graphics2D s = alpha(g, appear * (0.35 + 0.65 * twinkle));
            s.setColor(i % 4 == 0 ? this.p.gold : this.p.accent);
            s.fill(createSparkle(cx + Math.cos(angle) * radius, cy + Math.sin(angle) * radius * 0.82, 2.5 + 3 * twinkle,
                    t * 0.8 + i));
            s.dispose();
        }
        // The logo, then its petals one after the other
        drawLogo(g, cx, cy, 104, t);
    }

    private void drawLogo(Graphics2D g, double cx, double cy, double size, double t)
    {
        double appear = easeBack(seg(t, 0, 0.6));
        if (appear <= 0)
        {
            return;
        }
        Graphics2D l = (Graphics2D) g.create();
        l.translate(cx, cy);
        l.scale(appear, appear);
        double half = size / 2;
        // Shadow, then the rounded square
        l.setColor(GettingStartedPalette.alpha(this.p.brandDark, 0.25));
        l.fill(new RoundRectangle2D.Double(-half + 2, -half + 7, size - 4, size, size * 0.45, size * 0.45));
        l.setPaint(new GradientPaint(0, (float) -half, this.p.brandLight, 0, (float) half, this.p.brandDark));
        l.fill(new RoundRectangle2D.Double(-half, -half, size, size, size * 0.45, size * 0.45));
        l.setColor(new Color(255, 255, 255, 40));
        l.setStroke(new BasicStroke(1.5f));
        l.draw(new RoundRectangle2D.Double(-half + 1, -half + 1, size - 2, size - 2, size * 0.43, size * 0.43));
        // Shine crossing the logo from time to time
        double shine = (t - 1.6) % 4.5;
        if (t > 1.6 && shine < 0.9)
        {
            Graphics2D s = (Graphics2D) l.create();
            s.clip(new RoundRectangle2D.Double(-half, -half, size, size, size * 0.45, size * 0.45));
            double x = -size + shine / 0.9 * size * 2.2;
            s.setPaint(new GradientPaint((float) x, 0, new Color(255, 255, 255, 0), (float) (x + 30), 0, new Color(255, 255,
                    255, 70), true));
            s.rotate(Math.toRadians(20));
            s.fill(new Rectangle2D.Double(x, -size, 30, size * 2));
            s.dispose();
        }
        double scale = size * 0.72 / 24;
        l.scale(scale, scale);
        l.translate(-12, -12.5);
        Shape[] petals = MainFrame.createFlowerPetals();
        l.setColor(Color.WHITE);
        for (int i = 0; i < petals.length; i++)
        {
            double bloom = easeBack(seg(t, 0.35 + 0.11 * i, 0.75 + 0.11 * i));
            if (bloom <= 0)
            {
                continue;
            }
            Graphics2D petal = (Graphics2D) l.create();
            petal.translate(12, 12.5);
            petal.scale(bloom, bloom);
            petal.translate(-12, -12.5);
            petal.fill(petals[i]);
            petal.dispose();
        }
        l.dispose();
    }

    /**
     * Step 1: a diagram type is chosen among the cards of the new diagram window
     */
    private void drawCreateScene(Graphics2D g, double time)
    {
        double loop = 5.8;
        double t = time % loop;
        Graphics2D scene = alpha(g, loopAlpha(t, loop, time));
        double x = 150;
        double y = 40;
        double w = 340;
        double h = 222;
        drawWindow(scene, x, y, w, h, getString("scene.newdiagram"));
        String[] labels =
        {
                getString("scene.type.class"), getString("scene.type.sequence"), getString("scene.type.activity"),
                getString("scene.type.state"), getString("scene.type.usecase"), getString("scene.type.bpmn")
        };
        double clickTime = 2.1;
        for (int i = 0; i < 6; i++)
        {
            double cardX = x + 16 + (i % 3) * 106;
            double cardY = y + 36 + (i / 3) * 88;
            double appear = easeBack(seg(t, 0.1 + 0.08 * i, 0.5 + 0.08 * i));
            if (appear <= 0)
            {
                continue;
            }
            boolean isChosen = i == 0;
            double hover = isChosen ? easeOut(seg(t, 1.6, 1.8)) : 0;
            double press = isChosen ? pressScale(t, clickTime) : 1;
            Graphics2D c = (Graphics2D) scene.create();
            c.translate(cardX + 48, cardY + 38);
            c.scale(appear * press, appear * press);
            c.translate(-48, -38);
            drawDiagramCard(c, i, labels[i], hover);
            c.dispose();
        }
        // Chosen: a check pops on the card, with a burst of sparkles
        double chosen = easeBack(seg(t, clickTime + 0.15, clickTime + 0.5));
        if (chosen > 0)
        {
            double cx = x + 16 + 96 - 4;
            double cy = y + 36 + 4;
            drawCheckBadge(scene, cx, cy, 9 * chosen);
        }
        drawBurst(scene, x + 16 + 48, y + 36 + 38, t - clickTime);
        double[][] path =
        {
                { 0, 560, 300 }, { 0.9, 560, 300 }, { 1.8, 222, 118 }, { 4.4, 222, 118 }, { 5.2, 300, 300 }
        };
        Point2D cursor = path(t, path);
        drawCursor(scene, cursor.getX(), cursor.getY(), isPressed(t, clickTime), t - clickTime);
        scene.dispose();
    }

    private void drawDiagramCard(Graphics2D g, int type, String label, double hover)
    {
        RoundRectangle2D card = new RoundRectangle2D.Double(0, 0, 96, 76, 12, 12);
        g.setColor(GettingStartedPalette.mix(this.p.canvas, GettingStartedPalette.alpha(this.p.tileHover, 1), 0));
        g.fill(card);
        if (hover > 0)
        {
            g.setColor(GettingStartedPalette.alpha(this.p.tileHover, hover * 2));
            g.fill(card);
        }
        g.setColor(GettingStartedPalette.mix(this.p.cardBorder, this.p.accent, hover));
        g.setStroke(new BasicStroke(hover > 0 ? 1.6f : 1f));
        g.draw(card);
        Graphics2D icon = (Graphics2D) g.create();
        icon.translate(48, 30);
        drawDiagramIcon(icon, type);
        icon.dispose();
        Font font = getBaseFont().deriveFont(Font.PLAIN, 10.5f);
        drawCenteredText(g, label, 48, 63, font, GettingStartedPalette.mix(this.p.textMuted, this.p.accent, hover), 88);
    }

    /**
     * A small drawing of each diagram type, centered on (0, 0), about 46 x 28
     */
    private void drawDiagramIcon(Graphics2D g, int type)
    {
        g.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Color line = this.p.elementBorder;
        Color fill = this.p.elementFill;
        switch (type)
        {
        case 0:
        {
            boxed(g, -22, -14, 20, 26, fill, line);
            g.draw(new Line2D.Double(-22, -7, -2, -7));
            g.draw(new Line2D.Double(-22, 2, -2, 2));
            boxed(g, 4, -14, 20, 26, fill, line);
            g.draw(new Line2D.Double(4, -7, 24, -7));
            g.draw(new Line2D.Double(4, 2, 24, 2));
            g.setColor(this.p.accent);
            g.draw(new Line2D.Double(-2, 0, 4, 0));
            break;
        }
        case 1:
        {
            boxed(g, -22, -15, 14, 8, fill, line);
            boxed(g, 8, -15, 14, 8, fill, line);
            dashed(g, -15, -7, -15, 15, line);
            dashed(g, 15, -7, 15, 15, line);
            g.setColor(this.p.accent);
            g.draw(new Line2D.Double(-15, 2, 14, 2));
            arrowV(g, 15, 2, 0, 4.5);
            break;
        }
        case 2:
        {
            g.setColor(line);
            g.fill(new Ellipse2D.Double(-24, -3, 6, 6));
            boxedRound(g, -13, -7, 18, 14, fill, line);
            g.setColor(this.p.accent);
            g.draw(new Line2D.Double(-18, 0, -13, 0));
            g.draw(new Line2D.Double(5, 0, 11, 0));
            Path2D diamond = new Path2D.Double();
            diamond.moveTo(17, -6);
            diamond.lineTo(23, 0);
            diamond.lineTo(17, 6);
            diamond.lineTo(11, 0);
            diamond.closePath();
            g.setColor(fill);
            g.fill(diamond);
            g.setColor(line);
            g.draw(diamond);
            break;
        }
        case 3:
        {
            boxedRound(g, -22, -8, 18, 16, fill, line);
            boxedRound(g, 6, -8, 18, 16, fill, line);
            g.setColor(this.p.accent);
            g.draw(new Line2D.Double(-4, 0, 6, 0));
            arrowV(g, 6, 0, 0, 4);
            break;
        }
        case 4:
        {
            g.setColor(line);
            g.draw(new Ellipse2D.Double(-20, -14, 6, 6));
            g.draw(new Line2D.Double(-17, -8, -17, 2));
            g.draw(new Line2D.Double(-22, -4, -12, -4));
            g.draw(new Line2D.Double(-17, 2, -21, 9));
            g.draw(new Line2D.Double(-17, 2, -13, 9));
            g.setColor(fill);
            g.fill(new Ellipse2D.Double(-4, -8, 28, 16));
            g.setColor(line);
            g.draw(new Ellipse2D.Double(-4, -8, 28, 16));
            g.setColor(this.p.accent);
            g.draw(new Line2D.Double(-11, -2, -4, 0));
            break;
        }
        default:
        {
            g.setColor(fill);
            g.fill(new Ellipse2D.Double(-24, -5, 10, 10));
            g.setColor(line);
            g.draw(new Ellipse2D.Double(-24, -5, 10, 10));
            boxedRound(g, -8, -7, 16, 14, fill, line);
            g.setColor(fill);
            g.fill(new Ellipse2D.Double(14, -5, 10, 10));
            g.setColor(line);
            g.setStroke(new BasicStroke(2.4f));
            g.draw(new Ellipse2D.Double(14, -5, 10, 10));
            g.setStroke(new BasicStroke(1.3f));
            g.setColor(this.p.accent);
            g.draw(new Line2D.Double(-14, 0, -8, 0));
            g.draw(new Line2D.Double(8, 0, 14, 0));
            break;
        }
        }
    }

    /**
     * Step 2: an element is dragged from the side bar, then another one is added by a tap on the void and its "+"
     */
    private void drawAddScene(Graphics2D g, double time)
    {
        double loop = 8;
        double t = time % loop;
        Graphics2D scene = alpha(g, loopAlpha(t, loop, time));
        double x = 60;
        double y = 40;
        double w = 520;
        double h = 226;
        drawWindow(scene, x, y, w, h, getString("scene.window.diagram"));
        // Side bar
        double sideWidth = 142;
        scene.setColor(GettingStartedPalette.alpha(this.p.tileHover, 0.6));
        scene.fill(new Rectangle2D.Double(x + 1, y + 23, sideWidth, h - 24));
        scene.setColor(this.p.separator);
        scene.fill(new Rectangle2D.Double(x + sideWidth, y + 23, 1, h - 24));
        Font header = getBaseFont().deriveFont(Font.BOLD, 9.5f);
        scene.setFont(header);
        scene.setColor(this.p.textMuted);
        scene.drawString(getString("scene.sidebar.elements").toUpperCase(), (float) (x + 14), (float) (y + 44));
        String[] tiles =
        {
                getString("scene.tile.class"), getString("scene.tile.interface"), getString("scene.tile.package"),
                getString("scene.tile.note")
        };
        double pressTile = 1.3;
        for (int i = 0; i < 4; i++)
        {
            double tileX = x + 12 + (i % 2) * 62;
            double tileY = y + 54 + (i / 2) * 64;
            double highlight = i == 0 ? seg(t, 1.0, 1.25) * (1 - seg(t, 2.6, 2.9)) : 0;
            drawTile(scene, tileX, tileY, i, tiles[i], highlight);
        }
        // Canvas
        Rectangle2D canvas = new Rectangle2D.Double(x + sideWidth + 1, y + 23, w - sideWidth - 2, h - 24);
        drawGrid(scene, canvas);
        Graphics2D onCanvas = (Graphics2D) scene.create();
        onCanvas.clip(canvas);
        double drop = 2.5;
        double firstAppear = easeBack(seg(t, drop, drop + 0.4));
        if (firstAppear > 0)
        {
            drawPopped(onCanvas, 330, 120, 108, 70, firstAppear, getString("scene.name.customer"));
        }
        drawBurst(onCanvas, 330, 120, t - drop);
        // "+" left by a tap on the void, then the choice it offers
        double tapPlus = 3.55;
        double tapChoice = 4.15;
        double choose = 4.95;
        double plusX = 476;
        double plusY = 206;
        double plus = easeBack(seg(t, tapPlus, tapPlus + 0.3)) * (1 - seg(t, choose, choose + 0.15));
        if (plus > 0)
        {
            drawDashedPlus(onCanvas, plusX, plusY, 13 * plus, t);
        }
        double popup = easeBack(seg(t, tapChoice, tapChoice + 0.3)) * (1 - seg(t, choose + 0.05, choose + 0.25));
        if (popup > 0)
        {
            drawChoicePopup(onCanvas, plusX - 58, plusY - 72, popup);
        }
        double secondAppear = easeBack(seg(t, choose + 0.1, choose + 0.5));
        if (secondAppear > 0)
        {
            drawPopped(onCanvas, plusX, plusY, 108, 64, secondAppear, getString("scene.name.order"));
        }
        drawBurst(onCanvas, plusX, plusY, t - choose - 0.1);
        onCanvas.dispose();
        // Dragged element following the cursor
        double[][] path =
        {
                { 0, 520, 290 }, { 0.4, 520, 290 }, { 1.15, x + 12 + 28, y + 54 + 26 }, { 1.4, x + 12 + 28, y + 54 + 26 },
                { 2.45, 334, 124 }, { 2.75, 334, 124 }, { 3.35, plusX + 4, plusY + 4 }, { 4.3, plusX + 4, plusY + 4 },
                { 4.8, plusX - 36, plusY - 46 }, { 5.3, plusX - 36, plusY - 46 }, { 6.0, 560, 290 }
        };
        Point2D cursor = path(t, path);
        if (t > pressTile && t < drop)
        {
            Graphics2D ghost = alpha(scene, 0.55);
            drawClass(ghost, cursor.getX() - 50, cursor.getY() - 32, 100, 64, getString("scene.tile.class"),
                    this.p.elementFill, this.p.accent, 1.2f);
            ghost.dispose();
        }
        boolean isPressed = (t > pressTile && t < drop) || isPressed(t, tapPlus) || isPressed(t, tapChoice)
                || isPressed(t, choose);
        double lastClick = lastClick(t, pressTile, drop, tapPlus, tapChoice, choose);
        drawCursor(scene, cursor.getX(), cursor.getY(), isPressed, t - lastClick);
        scene.dispose();
    }

    private void drawTile(Graphics2D g, double x, double y, int kind, String label, double highlight)
    {
        RoundRectangle2D tile = new RoundRectangle2D.Double(x, y, 56, 56, 10, 10);
        g.setColor(this.p.card);
        g.fill(tile);
        if (highlight > 0)
        {
            g.setColor(GettingStartedPalette.alpha(this.p.tileHover, highlight * 2));
            g.fill(tile);
        }
        g.setColor(GettingStartedPalette.mix(this.p.cardBorder, this.p.accent, highlight));
        g.setStroke(new BasicStroke(1f));
        g.draw(tile);
        Graphics2D icon = (Graphics2D) g.create();
        icon.translate(x + 28, y + 22);
        icon.setStroke(new BasicStroke(1.2f));
        Color line = this.p.elementBorder;
        Color fill = this.p.elementFill;
        switch (kind)
        {
        case 0:
            boxed(icon, -11, -12, 22, 22, fill, line);
            icon.draw(new Line2D.Double(-11, -5, 11, -5));
            icon.draw(new Line2D.Double(-11, 3, 11, 3));
            break;
        case 1:
            boxed(icon, -11, -12, 22, 22, fill, line);
            icon.draw(new Line2D.Double(-11, -3, 11, -3));
            icon.setFont(getBaseFont().deriveFont(Font.BOLD, 6.5f));
            icon.drawString("I", -1.2f, -5);
            break;
        case 2:
            boxed(icon, -13, -9, 26, 19, fill, line);
            boxed(icon, -13, -13, 11, 4, fill, line);
            break;
        default:
            drawNote(icon, -10, -12, 20, 23, null);
            break;
        }
        icon.dispose();
        drawCenteredText(g, label, x + 28, y + 49, getBaseFont().deriveFont(Font.PLAIN, 9f),
                GettingStartedPalette.mix(this.p.textMuted, this.p.accent, highlight), 54);
    }

    private void drawPopped(Graphics2D g, double cx, double cy, double w, double h, double scale, String name)
    {
        Graphics2D e = (Graphics2D) g.create();
        e.translate(cx, cy);
        e.scale(scale, scale);
        drawClass(e, -w / 2, -h / 2, w, h, name, this.p.elementFill, this.p.elementBorder, 1.2f);
        e.dispose();
    }

    private void drawDashedPlus(Graphics2D g, double cx, double cy, double r, double t)
    {
        g.setColor(GettingStartedPalette.alpha(this.p.brand, 0.12));
        g.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
        g.setColor(this.p.accent);
        g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[]
        {
                3f, 3f
        }, phase(t * 8, 6)));
        g.draw(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(cx - r * 0.45, cy, cx + r * 0.45, cy));
        g.draw(new Line2D.Double(cx, cy - r * 0.45, cx, cy + r * 0.45));
    }

    private void drawChoicePopup(Graphics2D g, double x, double y, double scale)
    {
        Graphics2D c = (Graphics2D) g.create();
        c.translate(x + 58, y + 50);
        c.scale(scale, scale);
        c.translate(-58, -50);
        drawShadow(c, 0, 0, 116, 50, 10);
        c.setColor(this.p.card);
        c.fill(new RoundRectangle2D.Double(0, 0, 116, 50, 10, 10));
        c.setColor(this.p.cardBorder);
        c.draw(new RoundRectangle2D.Double(0, 0, 116, 50, 10, 10));
        for (int i = 0; i < 3; i++)
        {
            double cellX = 6 + i * 36;
            if (i == 0)
            {
                c.setColor(this.p.tileHover);
                c.fill(new RoundRectangle2D.Double(cellX, 6, 32, 38, 8, 8));
            }
            Graphics2D icon = (Graphics2D) c.create();
            icon.translate(cellX + 16, 25);
            icon.setStroke(new BasicStroke(1.1f));
            if (i == 0)
            {
                boxed(icon, -9, -10, 18, 20, this.p.elementFill, this.p.elementBorder);
                icon.draw(new Line2D.Double(-9, -4, 9, -4));
                icon.draw(new Line2D.Double(-9, 3, 9, 3));
            }
            else if (i == 1)
            {
                boxed(icon, -9, -10, 18, 20, this.p.elementFill, this.p.elementBorder);
                icon.draw(new Line2D.Double(-9, -2, 9, -2));
            }
            else
            {
                drawNote(icon, -8, -10, 16, 20, null);
            }
            icon.dispose();
        }
        c.dispose();
    }

    /**
     * Step 3: the link handle of a selected class is dragged onto another class, which gives an inheritance; then a common
     * link ties a note to it
     */
    private void drawLinkScene(Graphics2D g, double time)
    {
        double loop = 8.4;
        double t = time % loop;
        Graphics2D scene = alpha(g, loopAlpha(t, loop, time));
        double x = 60;
        double y = 34;
        double w = 520;
        double h = 236;
        drawWindow(scene, x, y, w, h, getString("scene.window.diagram"));
        Rectangle2D canvas = new Rectangle2D.Double(x + 1, y + 23, w - 2, h - 24);
        drawGrid(scene, canvas);
        Rectangle2D animal = new Rectangle2D.Double(150, 72, 124, 58);
        Rectangle2D dog = new Rectangle2D.Double(150, 186, 124, 58);
        Rectangle2D note = new Rectangle2D.Double(410, 188, 118, 54);
        double press = 1.55;
        double release = 2.8;
        double genericPress = 4.0;
        double genericRelease = 4.7;
        double over = seg(t, 2.35, 2.5) * (1 - seg(t, release, release + 0.3));
        drawClass(scene, animal.getX(), animal.getY(), animal.getWidth(), animal.getHeight(), getString("scene.name.animal"),
                this.p.elementFill, this.p.elementBorder, 1.2f);
        if (over > 0)
        {
            drawTargetOutline(scene, animal, over);
        }
        drawClass(scene, dog.getX(), dog.getY(), dog.getWidth(), dog.getHeight(), getString("scene.name.dog"),
                this.p.elementFill, this.p.elementBorder, 1.2f);
        drawNote(scene, note.getX(), note.getY(), note.getWidth(), note.getHeight(), getString("scene.note"));
        // Selection of the dog, its pencil and its link handle
        double selected = easeBack(seg(t, 0.3, 0.6)) * (1 - seg(t, release, release + 0.2));
        double handleX = dog.getMaxX() + 16;
        double pencilY = dog.getY() + 4;
        double handleY = pencilY + 28;
        if (selected > 0)
        {
            drawSelection(scene, dog, selected);
            drawRoundButton(scene, handleX, pencilY, 11 * selected, BUTTON_PENCIL, 0);
            drawRoundButton(scene, handleX, handleY, 11 * selected, BUTTON_LINK, isPressed(t, press) ? 1 : 0);
        }
        double[][] path =
        {
                { 0, 560, 300 }, { 0.6, 560, 300 }, { 1.45, handleX + 2, handleY + 2 }, { 1.6, handleX + 2, handleY + 2 },
                { 2.7, 214, 104 }, { 3.2, 214, 104 }, { 3.9, note.getX() + 6, note.getCenterY() + 2 },
                { 4.05, note.getX() + 6, note.getCenterY() + 2 }, { 4.65, dog.getMaxX() + 10, note.getCenterY() + 2 },
                { 5.3, dog.getMaxX() + 10, note.getCenterY() + 2 }, { 6.2, 560, 300 }
        };
        Point2D cursor = path(t, path);
        // Link being drawn
        if (t > press && t < release)
        {
            scene.setColor(this.p.accent);
            scene.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[]
            {
                    5f, 4f
            }, phase(-t * 20, 9)));
            scene.draw(new Line2D.Double(handleX, handleY, cursor.getX(), cursor.getY()));
        }
        // The inheritance, offered as it is the relation that makes sense between two classes
        double inheritance = easeOut(seg(t, release, release + 0.35));
        if (inheritance > 0)
        {
            double fromY = dog.getY();
            double toY = animal.getMaxY();
            double tipY = fromY + (toY - fromY) * inheritance;
            scene.setColor(this.p.elementBorder);
            scene.setStroke(new BasicStroke(1.4f));
            scene.draw(new Line2D.Double(dog.getCenterX(), fromY, dog.getCenterX(), Math.min(fromY, tipY + 11)));
            if (inheritance > 0.85)
            {
                drawHollowTriangle(scene, dog.getCenterX(), toY, -Math.PI / 2, 11, easeBack(seg(t, release + 0.25, release + 0.5)));
            }
        }
        drawBurst(scene, animal.getCenterX(), animal.getMaxY(), t - release - 0.3);
        double umlChip = easeOut(seg(t, release + 0.35, release + 0.7));
        if (umlChip > 0)
        {
            String label = getString("scene.chip.uml");
            double chipWidth = scene.getFontMetrics(getBaseFont().deriveFont(Font.BOLD, 10.5f)).stringWidth(label) + 30;
            drawChip(scene, animal.getCenterX() + 14 + chipWidth / 2, 147, label, umlChip, false);
        }
        // A common link, which ties anything
        if (t > genericPress && t < genericRelease)
        {
            scene.setColor(this.p.accent);
            scene.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[]
            {
                    5f, 4f
            }, phase(-t * 20, 9)));
            scene.draw(new Line2D.Double(note.getX(), note.getCenterY(), cursor.getX(), note.getCenterY()));
        }
        double generic = easeOut(seg(t, genericRelease, genericRelease + 0.3));
        if (generic > 0)
        {
            double fromX = note.getX();
            double toX = dog.getMaxX();
            double tipX = fromX + (toX - fromX) * generic;
            double lineY = note.getCenterY();
            scene.setColor(this.p.elementBorder);
            scene.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[]
            {
                    2f, 4f
            }, 0));
            scene.draw(new Line2D.Double(fromX, lineY, tipX, lineY));
            if (generic > 0.9)
            {
                scene.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                arrowV(scene, toX, lineY, Math.PI, 8);
            }
            drawChip(scene, (fromX + toX) / 2 + 8, 252, getString("scene.chip.generic"), easeOut(seg(t, genericRelease + 0.2,
                    genericRelease + 0.5)), true);
        }
        boolean isPressed = (t > press && t < release) || (t > genericPress && t < genericRelease);
        drawCursor(scene, cursor.getX(), cursor.getY(), isPressed, t - lastClick(t, press, release, genericPress, genericRelease));
        scene.dispose();
    }

    /**
     * Step 4: a name typed on the selected class, a color and a thickness chosen in Style, then the pencil for the rest
     */
    private void drawStyleScene(Graphics2D g, double time)
    {
        double loop = 8.2;
        double t = time % loop;
        Graphics2D scene = alpha(g, loopAlpha(t, loop, time));
        double x = 70;
        double y = 34;
        double w = 500;
        double h = 236;
        drawWindow(scene, x, y, w, h, getString("scene.window.diagram"));
        double panelWidth = 168;
        Rectangle2D canvas = new Rectangle2D.Double(x + 1, y + 23, w - panelWidth - 2, h - 24);
        drawGrid(scene, canvas);
        // Style panel
        double panelX = x + w - panelWidth;
        scene.setColor(GettingStartedPalette.alpha(this.p.tileHover, 0.6));
        scene.fill(new Rectangle2D.Double(panelX, y + 23, panelWidth - 1, h - 24));
        scene.setColor(this.p.separator);
        scene.fill(new Rectangle2D.Double(panelX, y + 23, 1, h - 24));
        scene.setFont(getBaseFont().deriveFont(Font.BOLD, 9.5f));
        scene.setColor(this.p.textMuted);
        scene.drawString(getString("scene.style").toUpperCase(), (float) (panelX + 16), (float) (y + 46));
        Color[][] swatches = getSwatches();
        double swatchSize = 20;
        double chooseColor = 2.5;
        for (int i = 0; i < swatches.length; i++)
        {
            double sx = panelX + 16 + (i % 5) * 28;
            double sy = y + 58 + (i / 5) * 28;
            Color fill = swatches[i][0];
            Color border = swatches[i][1];
            scene.setColor(fill);
            scene.fill(new Ellipse2D.Double(sx, sy, swatchSize, swatchSize));
            scene.setColor(border);
            scene.setStroke(new BasicStroke(1.2f));
            scene.draw(new Ellipse2D.Double(sx, sy, swatchSize, swatchSize));
            boolean isChosen = i == 2 ? t > chooseColor : i == 0 && t <= chooseColor;
            if (isChosen)
            {
                scene.setColor(this.p.accent);
                scene.setStroke(new BasicStroke(2f));
                scene.draw(new Ellipse2D.Double(sx - 3, sy - 3, swatchSize + 6, swatchSize + 6));
            }
        }
        double trackY = y + 136;
        double trackStart = panelX + 18;
        double trackEnd = panelX + panelWidth - 22;
        scene.setFont(getBaseFont().deriveFont(Font.PLAIN, 9.5f));
        scene.setColor(this.p.textMuted);
        scene.drawString(getString("scene.thickness"), (float) trackStart - 2, (float) (trackY - 12));
        double dragStart = 3.25;
        double dragEnd = 3.9;
        double knob = trackStart + 6 + (trackEnd - trackStart - 6) * 0.55 * easeInOut(seg(t, dragStart, dragEnd));
        scene.setColor(this.p.track);
        scene.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        scene.draw(new Line2D.Double(trackStart, trackY, trackEnd, trackY));
        scene.setColor(this.p.accent);
        scene.draw(new Line2D.Double(trackStart, trackY, knob, trackY));
        scene.setColor(this.p.card);
        scene.fill(new Ellipse2D.Double(knob - 7, trackY - 7, 14, 14));
        scene.setColor(this.p.accent);
        scene.setStroke(new BasicStroke(2f));
        scene.draw(new Ellipse2D.Double(knob - 7, trackY - 7, 14, 14));
        // The class, named letter after letter, then colored and thickened
        Rectangle2D element = new Rectangle2D.Double(130, 104, 156, 104);
        String name = getString("scene.name.customer");
        int typed = (int) Math.max(0, Math.min(name.length(), Math.floor((t - 0.6) / 0.15) + 1));
        double colorRatio = easeOut(seg(t, chooseColor + 0.05, chooseColor + 0.4));
        Color fill = GettingStartedPalette.mix(this.p.elementFill, swatches[2][0], colorRatio);
        Color border = GettingStartedPalette.mix(this.p.elementBorder, swatches[2][1], colorRatio);
        float stroke = (float) (1.2 + 2.0 * easeInOut(seg(t, dragStart, dragEnd)));
        drawClass(scene, element.getX(), element.getY(), element.getWidth(), element.getHeight(), name.substring(0, typed), fill,
                border, stroke);
        if (t > 0.5 && t < 2.2 && (int) (t * 2.6) % 2 == 0)
        {
            Font font = getBaseFont().deriveFont(Font.BOLD, 11.5f);
            FontMetrics metrics = scene.getFontMetrics(font);
            double caretX = element.getCenterX() + metrics.stringWidth(name.substring(0, typed)) / 2.0 + 1.5;
            scene.setColor(this.p.accent);
            scene.setStroke(new BasicStroke(1.4f));
            scene.draw(new Line2D.Double(caretX, element.getY() + 7, caretX, element.getY() + 21));
        }
        double pencilPress = 4.75;
        double selected = easeBack(seg(t, 0.15, 0.45));
        double pencilX = element.getMaxX() + 16;
        double pencilY = element.getY() + 4;
        if (selected > 0)
        {
            drawSelection(scene, element, selected);
            double pulse = seg(t, pencilPress, pencilPress + 0.6);
            drawRoundButton(scene, pencilX, pencilY, 11 * selected, BUTTON_PENCIL, pulse > 0 && pulse < 1 ? 1 - pulse : 0);
            drawRoundButton(scene, pencilX, pencilY + 28, 11 * selected, BUTTON_LINK, 0);
        }
        // Chips telling the gestures
        double typeChip = easeOut(seg(t, 0.5, 0.8)) * (1 - seg(t, 2.1, 2.4));
        if (typeChip > 0)
        {
            drawChip(scene, element.getCenterX(), 76, getString("scene.chip.type"), typeChip, true);
        }
        double styleChip = easeOut(seg(t, chooseColor + 0.2, chooseColor + 0.5));
        if (styleChip > 0)
        {
            drawChip(scene, panelX + panelWidth / 2, y + 172, getString("scene.chip.style"), styleChip, false);
        }
        double pencilChip = easeOut(seg(t, pencilPress + 0.1, pencilPress + 0.4));
        if (pencilChip > 0)
        {
            drawChip(scene, element.getCenterX() + 10, 76, getString("scene.chip.pencil"), pencilChip, true);
        }
        drawBurst(scene, element.getCenterX(), element.getCenterY(), t - chooseColor - 0.1);
        double swatchX = panelX + 16 + 2 * 28 + swatchSize / 2;
        double swatchY = y + 58 + swatchSize / 2;
        double[][] path =
        {
                { 0, 560, 300 }, { 1.6, 560, 300 }, { 2.35, swatchX + 2, swatchY + 2 }, { 2.75, swatchX + 2, swatchY + 2 },
                { 3.15, trackStart + 8, trackY + 2 }, { 3.25, trackStart + 8, trackY + 2 },
                { 3.9, trackStart + 6 + (trackEnd - trackStart - 6) * 0.55 + 2, trackY + 2 },
                { 4.0, trackStart + 6 + (trackEnd - trackStart - 6) * 0.55 + 2, trackY + 2 }, { 4.6, pencilX + 2, pencilY + 3 },
                { 5.4, pencilX + 2, pencilY + 3 }, { 6.2, 560, 300 }
        };
        Point2D cursor = path(t, path);
        boolean isPressed = isPressed(t, chooseColor) || (t > dragStart && t < dragEnd) || isPressed(t, pencilPress);
        drawCursor(scene, cursor.getX(), cursor.getY(), isPressed, t - lastClick(t, chooseColor, dragStart, dragEnd, pencilPress));
        scene.dispose();
    }

    /**
     * End: a medal with the flower, three stars lighting up one after the other, and confetti
     */
    private void drawFinishScene(Graphics2D g, double t)
    {
        double cx = STAGE_WIDTH / 2.0;
        double cy = 150;
        drawRays(g, cx, cy, 200, t * 8, easeOut(seg(t, 0.1, 0.9)) * (this.p.isDark ? 0.12 : 0.2));
        paintGlow(g, cx, cy, 130 + 6 * Math.sin(t * 2), this.p.glow, 0.6 * easeOut(seg(t, 0, 0.6)));
        drawConfetti(g, t, false);
        // Medal
        double appear = easeBack(seg(t, 0.05, 0.65));
        if (appear > 0)
        {
            Graphics2D m = (Graphics2D) g.create();
            m.translate(cx, cy + 6);
            m.scale(appear, appear);
            m.rotate(Math.toRadians(Math.sin(t * 1.6) * 2.5));
            // Ribbons
            m.setColor(this.p.brandDark);
            m.fill(ribbon(-1));
            m.setColor(this.p.brand);
            m.fill(ribbon(1));
            double radius = 50;
            m.setColor(GettingStartedPalette.alpha(this.p.brandDark, 0.3));
            m.fill(new Ellipse2D.Double(-radius + 2, -radius + 6, 2 * radius - 4, 2 * radius));
            m.setPaint(new GradientPaint(0, (float) -radius, this.p.gold, 0, (float) radius, new Color(0xE08A00)));
            m.fill(new Ellipse2D.Double(-radius, -radius, 2 * radius, 2 * radius));
            double inner = radius - 7;
            m.setPaint(new GradientPaint(0, (float) -inner, this.p.brandLight, 0, (float) inner, this.p.brandDark));
            m.fill(new Ellipse2D.Double(-inner, -inner, 2 * inner, 2 * inner));
            m.setColor(new Color(255, 255, 255, 60));
            m.setStroke(new BasicStroke(1.5f));
            m.draw(new Ellipse2D.Double(-inner + 3, -inner + 3, 2 * inner - 6, 2 * inner - 6));
            double scale = inner * 1.25 / 24;
            Graphics2D flower = (Graphics2D) m.create();
            flower.scale(scale, scale);
            flower.translate(-12, -12.5);
            flower.setColor(Color.WHITE);
            flower.fill(MainFrame.createFlower());
            flower.dispose();
            m.dispose();
        }
        // Three stars, as at the end of a level
        double[][] stars =
        {
                { cx - 92, cy - 52, 15 }, { cx, cy - 92, 19 }, { cx + 92, cy - 52, 15 }
        };
        for (int i = 0; i < stars.length; i++)
        {
            double start = 0.7 + 0.28 * i;
            double pop = easeBack(seg(t, start, start + 0.35));
            double sx = stars[i][0];
            double sy = stars[i][1];
            double size = stars[i][2];
            g.setColor(this.p.track);
            g.fill(createStar(sx, sy, size, size * 0.48));
            if (pop > 0)
            {
                Graphics2D s = (Graphics2D) g.create();
                s.translate(sx, sy);
                s.scale(pop, pop);
                s.rotate(Math.toRadians((1 - pop) * -40));
                s.setPaint(new GradientPaint(0, (float) -size, new Color(0xFFE27A), 0, (float) size, new Color(0xF5A400)));
                s.fill(createStar(0, 0, size, size * 0.48));
                s.setColor(new Color(255, 255, 255, 120));
                s.setStroke(new BasicStroke(1.2f));
                s.draw(createStar(0, 0, size * 0.62, size * 0.3));
                s.dispose();
                drawBurst(g, sx, sy, t - start - 0.15);
            }
        }
        drawConfetti(g, t, true);
    }

    private Shape ribbon(int side)
    {
        Path2D ribbon = new Path2D.Double();
        ribbon.moveTo(side * 10, 20);
        ribbon.lineTo(side * 38, 30);
        ribbon.lineTo(side * 30, 88);
        ribbon.lineTo(side * 20, 76);
        ribbon.lineTo(side * 8, 86);
        ribbon.closePath();
        return ribbon;
    }

    /**
     * Confetti: a burst from the top at the start, then a light rain. The front ones are drawn over the medal.
     */
    private void drawConfetti(Graphics2D g, double t, boolean isFront)
    {
        Color[] colors =
        {
                this.p.brand, this.p.brandLight, this.p.gold, new Color(0xFF7AA8), new Color(0x3CC8B4), new Color(0x7BD36A),
                new Color(0x5AA9FF)
        };
        int count = 90;
        for (int i = 0; i < count; i++)
        {
            if ((i % 3 == 0) != isFront)
            {
                continue;
            }
            double r1 = random(i, 1);
            double r2 = random(i, 2);
            double r3 = random(i, 3);
            double r4 = random(i, 4);
            double x;
            double y;
            double alpha;
            double burstTime = t - 0.35 - r4 * 0.15;
            if (i < 60)
            {
                // Burst: thrown up from two cannons at the bottom corners, then falling
                if (burstTime < 0)
                {
                    continue;
                }
                double side = i % 2 == 0 ? -1 : 1;
                double startX = STAGE_WIDTH / 2.0 + side * (STAGE_WIDTH / 2.0 + 10);
                double vx = -side * (140 + r1 * 260);
                double vy = -(260 + r2 * 200);
                double drag = Math.exp(-burstTime * 1.2);
                x = startX + vx * (1 - drag) / 1.2 + Math.sin(burstTime * 4 + i) * 6;
                y = STAGE_HEIGHT + 10 + vy * (1 - drag) / 1.2 + 120 * burstTime * burstTime;
                alpha = 1 - seg(burstTime, 2.6, 3.4);
            }
            else
            {
                // Rain: falls from the top, again and again
                double period = 4.5 + r1 * 3;
                double phase = ((t - 1.2) + r2 * period) % period;
                if (t < 1.2)
                {
                    continue;
                }
                x = 20 + r3 * (STAGE_WIDTH - 40) + Math.sin(t * 1.5 + i) * 12;
                y = -10 + phase / period * (STAGE_HEIGHT + 20);
                alpha = 0.75 * seg(t, 1.2, 2.0);
            }
            if (alpha <= 0)
            {
                continue;
            }
            Graphics2D c = alpha(g, alpha);
            c.translate(x, y);
            c.rotate(t * (2 + r3 * 4) + i);
            c.setColor(colors[i % colors.length]);
            double flip = Math.abs(Math.cos(t * (3 + r2 * 3) + i));
            if (i % 4 == 0)
            {
                c.fill(new Ellipse2D.Double(-3, -3 * flip, 6, 6 * flip));
            }
            else
            {
                c.fill(new Rectangle2D.Double(-4, -2.2 * flip, 8, 4.4 * flip));
            }
            c.dispose();
        }
    }

    // ------------------------------------------------------------------ Shared drawings

    private void drawWindow(Graphics2D g, double x, double y, double w, double h, String title)
    {
        drawShadow(g, x, y, w, h, 14);
        RoundRectangle2D window = new RoundRectangle2D.Double(x, y, w, h, 14, 14);
        g.setColor(this.p.card);
        g.fill(window);
        g.setColor(this.p.cardBorder);
        g.setStroke(new BasicStroke(1f));
        g.draw(window);
        // Title bar: the flower and a title
        Graphics2D icon = (Graphics2D) g.create();
        icon.translate(x + 10, y + 5);
        icon.scale(13 / 24.0, 13 / 24.0);
        icon.setColor(this.p.accent);
        icon.fill(MainFrame.createFlower());
        icon.dispose();
        Font font = getBaseFont().deriveFont(Font.BOLD, 10f);
        g.setFont(font);
        g.setColor(this.p.textMuted);
        g.drawString(title, (float) (x + 28), (float) (y + 15.5));
        for (int i = 0; i < 3; i++)
        {
            g.setColor(this.p.separator);
            g.fill(new Ellipse2D.Double(x + w - 16 - i * 12, y + 8, 6, 6));
        }
        g.setColor(this.p.separator);
        g.fill(new Rectangle2D.Double(x, y + 22, w, 1));
    }

    private void drawShadow(Graphics2D g, double x, double y, double w, double h, double arc)
    {
        for (int i = 1; i <= 4; i++)
        {
            g.setColor(GettingStartedPalette.alpha(this.p.shadow, 0.5 / i));
            g.fill(new RoundRectangle2D.Double(x - i, y + i * 1.5, w + 2 * i, h + i, arc + i * 2, arc + i * 2));
        }
    }

    private void drawGrid(Graphics2D g, Rectangle2D area)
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

    /**
     * A UML class: name in bold in the top compartment, then placeholders for attributes and methods
     */
    private void drawClass(Graphics2D g, double x, double y, double w, double h, String name, Color fill, Color border,
            float stroke)
    {
        RoundRectangle2D box = new RoundRectangle2D.Double(x, y, w, h, 6, 6);
        g.setColor(GettingStartedPalette.alpha(this.p.shadow, 0.6));
        g.fill(new RoundRectangle2D.Double(x + 1, y + 3, w, h, 6, 6));
        g.setColor(fill);
        g.fill(box);
        double nameHeight = Math.min(28, h * 0.42);
        g.setColor(border);
        g.setStroke(new BasicStroke(stroke));
        g.draw(box);
        g.setStroke(new BasicStroke(Math.min(stroke, 1.4f)));
        g.draw(new Line2D.Double(x, y + nameHeight, x + w, y + nameHeight));
        double secondLine = y + nameHeight + (h - nameHeight) * 0.5;
        g.draw(new Line2D.Double(x, secondLine, x + w, secondLine));
        if (name != null && !name.isEmpty())
        {
            Font font = getBaseFont().deriveFont(Font.BOLD, 11.5f);
            drawCenteredText(g, name, x + w / 2, y + nameHeight / 2 + 4, font, this.p.isDark ? this.p.text
                    : GettingStartedPalette.mix(border, Color.BLACK, 0.35), w - 10);
        }
        g.setColor(this.p.placeholder);
        double barHeight = 4;
        double attributesTop = y + nameHeight + ((secondLine - y - nameHeight) - barHeight) / 2;
        g.fill(new RoundRectangle2D.Double(x + 9, attributesTop, w * 0.5, barHeight, 4, 4));
        double methodsTop = secondLine + ((y + h - secondLine) - barHeight) / 2;
        g.fill(new RoundRectangle2D.Double(x + 9, methodsTop, w * 0.38, barHeight, 4, 4));
    }

    private void drawUseCase(Graphics2D g, double x, double y, double w, double h, String name)
    {
        Ellipse2D ellipse = new Ellipse2D.Double(x, y, w, h);
        g.setColor(GettingStartedPalette.alpha(this.p.shadow, 0.6));
        g.fill(new Ellipse2D.Double(x + 1, y + 3, w, h));
        g.setColor(this.p.elementFill);
        g.fill(ellipse);
        g.setColor(this.p.elementBorder);
        g.setStroke(new BasicStroke(1.2f));
        g.draw(ellipse);
        drawCenteredText(g, name, x + w / 2, y + h / 2 + 4, getBaseFont().deriveFont(Font.PLAIN, 11f), this.p.text, w - 16);
    }

    private void drawDiamond(Graphics2D g, double cx, double cy, double r)
    {
        Path2D diamond = new Path2D.Double();
        diamond.moveTo(cx, cy - r);
        diamond.lineTo(cx + r, cy);
        diamond.lineTo(cx, cy + r);
        diamond.lineTo(cx - r, cy);
        diamond.closePath();
        g.setColor(this.p.elementFill);
        g.fill(diamond);
        g.setColor(this.p.elementBorder);
        g.setStroke(new BasicStroke(1.2f));
        g.draw(diamond);
    }

    private void drawNote(Graphics2D g, double x, double y, double w, double h, String text)
    {
        double fold = Math.min(12, w * 0.25);
        Path2D note = new Path2D.Double();
        note.moveTo(x, y);
        note.lineTo(x + w - fold, y);
        note.lineTo(x + w, y + fold);
        note.lineTo(x + w, y + h);
        note.lineTo(x, y + h);
        note.closePath();
        g.setColor(this.p.noteFill);
        g.fill(note);
        g.setColor(this.p.noteBorder);
        g.setStroke(new BasicStroke(1.1f));
        g.draw(note);
        Path2D corner = new Path2D.Double();
        corner.moveTo(x + w - fold, y);
        corner.lineTo(x + w - fold, y + fold);
        corner.lineTo(x + w, y + fold);
        g.draw(corner);
        if (text != null)
        {
            drawCenteredText(g, text, x + w / 2, y + h / 2 + 4, getBaseFont().deriveFont(Font.PLAIN, 11f),
                    this.p.isDark ? this.p.text : new Color(0x6A5A1A), w - 12);
        }
        else if (w > 40)
        {
            g.setColor(GettingStartedPalette.alpha(this.p.noteBorder, 0.6));
            for (int i = 0; i < 3; i++)
            {
                g.fill(new RoundRectangle2D.Double(x + 9, y + 14 + i * 12, (w - 24) * (i == 2 ? 0.6 : 1), 3.5, 3, 3));
            }
        }
    }

    private void drawSelection(Graphics2D g, Rectangle2D r, double scale)
    {
        double size = 7 * scale;
        g.setStroke(new BasicStroke(1.2f));
        double[][] corners =
        {
                { r.getX(), r.getY() }, { r.getMaxX(), r.getY() }, { r.getX(), r.getMaxY() }, { r.getMaxX(), r.getMaxY() }
        };
        for (double[] aCorner : corners)
        {
            Rectangle2D handle = new Rectangle2D.Double(aCorner[0] - size / 2, aCorner[1] - size / 2, size, size);
            g.setColor(Color.WHITE);
            g.fill(handle);
            g.setColor(this.p.accent);
            g.draw(handle);
        }
    }

    private void drawTargetOutline(Graphics2D g, Rectangle2D r, double alpha)
    {
        Graphics2D o = alpha(g, alpha);
        o.setColor(GettingStartedPalette.alpha(this.p.brand, 0.15));
        o.fill(new RoundRectangle2D.Double(r.getX() - 5, r.getY() - 5, r.getWidth() + 10, r.getHeight() + 10, 12, 12));
        o.setColor(this.p.accent);
        o.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[]
        {
                5f, 4f
        }, 0));
        o.draw(new RoundRectangle2D.Double(r.getX() - 5, r.getY() - 5, r.getWidth() + 10, r.getHeight() + 10, 12, 12));
        o.dispose();
    }

    /**
     * The violet round buttons beside a selected element: pencil (properties) or link handle
     */
    private void drawRoundButton(Graphics2D g, double cx, double cy, double r, int kind, double pulse)
    {
        if (r <= 0)
        {
            return;
        }
        if (pulse > 0)
        {
            g.setColor(GettingStartedPalette.alpha(this.p.brand, 0.35 * pulse));
            double halo = r + 8 * (1 - pulse) + 4;
            g.fill(new Ellipse2D.Double(cx - halo, cy - halo, 2 * halo, 2 * halo));
        }
        g.setColor(GettingStartedPalette.alpha(this.p.brandDark, 0.3));
        g.fill(new Ellipse2D.Double(cx - r, cy - r + 1.5, 2 * r, 2 * r));
        g.setColor(this.p.brand);
        g.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
        Graphics2D glyph = (Graphics2D) g.create();
        glyph.translate(cx, cy);
        glyph.scale(r / 11, r / 11);
        glyph.setColor(Color.WHITE);
        glyph.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (kind == BUTTON_PENCIL)
        {
            glyph.rotate(Math.toRadians(-45));
            glyph.fill(new RoundRectangle2D.Double(-4, -2, 9, 4, 1.5, 1.5));
            Path2D tip = new Path2D.Double();
            tip.moveTo(-5, -2);
            tip.lineTo(-8, 0);
            tip.lineTo(-5, 2);
            tip.closePath();
            glyph.fill(tip);
        }
        else
        {
            glyph.draw(new Line2D.Double(-4.5, 4.5, 4, -4));
            Path2D head = new Path2D.Double();
            head.moveTo(-0.5, -4.5);
            head.lineTo(4.5, -4.5);
            head.lineTo(4.5, 0.5);
            glyph.draw(head);
        }
        glyph.dispose();
    }

    /**
     * A pill tied to an explanation, with a dot (violet for a UML relation or a style, dotted line for a common gesture)
     */
    private void drawChip(Graphics2D g, double cx, double y, String text, double appear, boolean isOutlined)
    {
        if (appear <= 0)
        {
            return;
        }
        Graphics2D c = alpha(g, appear);
        Font font = getBaseFont().deriveFont(Font.BOLD, 10.5f);
        c.setFont(font);
        FontMetrics metrics = c.getFontMetrics();
        double width = metrics.stringWidth(text) + 30;
        double height = 22;
        double x = cx - width / 2;
        double dy = (1 - appear) * 6;
        c.translate(0, dy);
        c.setColor(GettingStartedPalette.alpha(this.p.shadow, 0.8));
        c.fill(new RoundRectangle2D.Double(x, y + 2, width, height, height, height));
        c.setColor(isOutlined ? this.p.card : this.p.brand);
        c.fill(new RoundRectangle2D.Double(x, y, width, height, height, height));
        if (isOutlined)
        {
            c.setColor(GettingStartedPalette.alpha(this.p.accent, 0.6));
            c.setStroke(new BasicStroke(1.2f));
            c.draw(new RoundRectangle2D.Double(x + 0.5, y + 0.5, width - 1, height - 1, height - 1, height - 1));
        }
        c.setColor(isOutlined ? this.p.accent : Color.WHITE);
        c.fill(createSparkle(x + 12, y + height / 2, 4.5, 0));
        c.drawString(text, (float) (x + 21), (float) (y + height / 2 + metrics.getAscent() / 2.0 - 1.5));
        c.dispose();
    }

    private void drawCheckBadge(Graphics2D g, double cx, double cy, double r)
    {
        g.setColor(this.p.brand);
        g.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke((float) (r / 4.5), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D check = new Path2D.Double();
        check.moveTo(cx - r * 0.45, cy);
        check.lineTo(cx - r * 0.1, cy + r * 0.38);
        check.lineTo(cx + r * 0.5, cy - r * 0.35);
        g.draw(check);
    }

    /**
     * Small burst of sparkles, as when a game rewards a move
     *
     * @param age seconds since the burst, nothing drawn outside 0..0.7
     */
    private void drawBurst(Graphics2D g, double cx, double cy, double age)
    {
        if (age < 0 || age > 0.7)
        {
            return;
        }
        double e = easeOut(age / 0.7);
        for (int i = 0; i < 8; i++)
        {
            double angle = Math.toRadians(i * 45 + 22);
            double distance = 16 + 30 * e;
            Graphics2D s = alpha(g, 1 - e);
            s.setColor(i % 2 == 0 ? this.p.gold : this.p.accent);
            s.fill(createSparkle(cx + Math.cos(angle) * distance, cy + Math.sin(angle) * distance, 4 * (1 - e * 0.5), angle));
            s.dispose();
        }
    }

    private void drawRays(Graphics2D g, double cx, double cy, double radius, double angle, double alpha)
    {
        if (alpha <= 0)
        {
            return;
        }
        Graphics2D r = (Graphics2D) g.create();
        r.translate(cx, cy);
        r.rotate(Math.toRadians(angle));
        r.setPaint(new RadialGradientPaint(new Point2D.Double(0, 0), (float) radius, new float[]
        {
                0f, 1f
        }, new Color[]
        {
                GettingStartedPalette.alpha(this.p.glow, alpha * 2.5), GettingStartedPalette.alpha(this.p.glow, 0)
        }));
        for (int i = 0; i < 12; i++)
        {
            Path2D ray = new Path2D.Double();
            double a1 = Math.toRadians(i * 30 - 5);
            double a2 = Math.toRadians(i * 30 + 5);
            ray.moveTo(0, 0);
            ray.lineTo(Math.cos(a1) * radius, Math.sin(a1) * radius);
            ray.lineTo(Math.cos(a2) * radius, Math.sin(a2) * radius);
            ray.closePath();
            r.fill(ray);
        }
        r.dispose();
    }

    /**
     * The mouse pointer of the demonstrations, with a ripple when it clicks
     *
     * @param clickAge seconds since the last click
     */
    private void drawCursor(Graphics2D g, double x, double y, boolean isPressed, double clickAge)
    {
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

    private void drawHollowTriangle(Graphics2D g, double tipX, double tipY, double angle, double size, double scale)
    {
        if (scale <= 0)
        {
            return;
        }
        Graphics2D t = (Graphics2D) g.create();
        t.translate(tipX, tipY);
        t.rotate(angle);
        t.scale(scale, scale);
        Path2D triangle = new Path2D.Double();
        triangle.moveTo(0, 0);
        triangle.lineTo(-size, -size / 2);
        triangle.lineTo(-size, size / 2);
        triangle.closePath();
        t.setColor(this.p.elementFill);
        t.fill(triangle);
        t.setColor(this.p.elementBorder);
        t.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        t.draw(triangle);
        t.dispose();
    }

    private void arrowV(Graphics2D g, double tipX, double tipY, double angle, double size)
    {
        Path2D head = new Path2D.Double();
        head.moveTo(-size, -size / 2);
        head.lineTo(0, 0);
        head.lineTo(-size, size / 2);
        AffineTransform transform = AffineTransform.getTranslateInstance(tipX, tipY);
        transform.rotate(angle);
        g.draw(transform.createTransformedShape(head));
    }

    private void boxed(Graphics2D g, double x, double y, double w, double h, Color fill, Color line)
    {
        g.setColor(fill);
        g.fill(new Rectangle2D.Double(x, y, w, h));
        g.setColor(line);
        g.draw(new Rectangle2D.Double(x, y, w, h));
    }

    private void boxedRound(Graphics2D g, double x, double y, double w, double h, Color fill, Color line)
    {
        g.setColor(fill);
        g.fill(new RoundRectangle2D.Double(x, y, w, h, 7, 7));
        g.setColor(line);
        g.draw(new RoundRectangle2D.Double(x, y, w, h, 7, 7));
    }

    private void dashed(Graphics2D g, double x1, double y1, double x2, double y2, Color color)
    {
        Graphics2D d = (Graphics2D) g.create();
        d.setColor(color);
        d.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1, new float[]
        {
                2f, 2f
        }, 0));
        d.draw(new Line2D.Double(x1, y1, x2, y2));
        d.dispose();
    }

    private void drawCenteredText(Graphics2D g, String text, double cx, double baseline, Font font, Color color,
            double maxWidth)
    {
        Font fitted = font;
        FontMetrics metrics = g.getFontMetrics(fitted);
        while (metrics.stringWidth(text) > maxWidth && fitted.getSize2D() > 7)
        {
            fitted = fitted.deriveFont(fitted.getSize2D() - 0.5f);
            metrics = g.getFontMetrics(fitted);
        }
        g.setFont(fitted);
        g.setColor(color);
        g.drawString(text, (float) (cx - metrics.stringWidth(text) / 2.0), (float) baseline);
    }

    private Color[][] getSwatches()
    {
        if (this.p.isDark)
        {
            return new Color[][]
            {
                    { this.p.elementFill, this.p.elementBorder }, { new Color(0x5A4E1E), new Color(0xE8CF6A) },
                    { new Color(0x1F4A33), new Color(0x6FD39A) }, { new Color(0x1E3A5A), new Color(0x78B4F0) },
                    { new Color(0x5A2340), new Color(0xF08CBA) }, { new Color(0x3A2E66), new Color(0xB39DF5) },
                    { new Color(0x5A3A1E), new Color(0xF0AE6A) }, { new Color(0x1E4A48), new Color(0x6AD6CC) },
                    { new Color(0x3A3A44), new Color(0xB8B8C6) }, { new Color(0x5A2424), new Color(0xF08A8A) }
            };
        }
        return new Color[][]
        {
                { Color.WHITE, new Color(0x4A4658) }, { new Color(0xFFF2B3), new Color(0xC9A21C) },
                { new Color(0xD3F2DD), new Color(0x2E9E5B) }, { new Color(0xD4E6FB), new Color(0x2F76C9) },
                { new Color(0xFADAE8), new Color(0xC9457F) }, { new Color(0xE6DEFA), new Color(0x6C4EBE) },
                { new Color(0xFDE3CC), new Color(0xD27A2C) }, { new Color(0xCDF0EC), new Color(0x1F9C90) },
                { new Color(0xE9E9EE), new Color(0x7A7A8A) }, { new Color(0xFAD4D4), new Color(0xC94444) }
        };
    }

    // ------------------------------------------------------------------ Shapes and timing

    /**
     * Four pointed sparkle
     */
    static Shape createSparkle(double cx, double cy, double r, double angle)
    {
        Path2D sparkle = new Path2D.Double();
        double inner = r * 0.28;
        for (int i = 0; i < 8; i++)
        {
            double a = angle + i * Math.PI / 4;
            double radius = i % 2 == 0 ? r : inner;
            double px = cx + Math.cos(a) * radius;
            double py = cy + Math.sin(a) * radius;
            if (i == 0)
            {
                sparkle.moveTo(px, py);
            }
            else
            {
                sparkle.lineTo(px, py);
            }
        }
        sparkle.closePath();
        return sparkle;
    }

    /**
     * Five pointed star, point up
     */
    static Shape createStar(double cx, double cy, double outer, double inner)
    {
        Path2D star = new Path2D.Double();
        for (int i = 0; i < 10; i++)
        {
            double a = -Math.PI / 2 + i * Math.PI / 5;
            double radius = i % 2 == 0 ? outer : inner;
            double px = cx + Math.cos(a) * radius;
            double py = cy + Math.sin(a) * radius;
            if (i == 0)
            {
                star.moveTo(px, py);
            }
            else
            {
                star.lineTo(px, py);
            }
        }
        star.closePath();
        return star;
    }

    /**
     * @return the opacity of a looping scene: it fades out at the end of a loop and in at the start of the next ones
     */
    private static double loopAlpha(double t, double loop, double time)
    {
        double fadeIn = time < loop ? 1 : seg(t, 0, 0.35);
        return fadeIn * (1 - seg(t, loop - 0.6, loop));
    }

    private static boolean isPressed(double t, double clickTime)
    {
        return t >= clickTime && t < clickTime + 0.16;
    }

    private static double pressScale(double t, double clickTime)
    {
        double age = t - clickTime;
        if (age < 0 || age > 0.35)
        {
            return 1;
        }
        return 1 - 0.06 * Math.sin(age / 0.35 * Math.PI);
    }

    private static double lastClick(double t, double... clicks)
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
    private static Point2D path(double t, double[][] keyframes)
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

    private static double random(int index, int salt)
    {
        long seed = index * 7919L + salt * 104729L;
        seed = (seed ^ (seed >>> 13)) * 0x5DEECE66DL + 11;
        seed ^= seed >>> 17;
        return ((seed & 0xFFFFFF) / (double) 0xFFFFFF);
    }

    /**
     * @return a dash phase, never negative (the stroke refuses it), going on with the pattern of this length
     */
    private static float phase(double value, double patternLength)
    {
        return (float) (((value % patternLength) + patternLength) % patternLength);
    }

    static double clamp01(double value)
    {
        return Math.max(0, Math.min(1, value));
    }

    static double seg(double t, double start, double end)
    {
        return clamp01((t - start) / (end - start));
    }

    static double easeOut(double x)
    {
        return 1 - Math.pow(1 - clamp01(x), 3);
    }

    static double easeInOut(double x)
    {
        double v = clamp01(x);
        return v < 0.5 ? 4 * v * v * v : 1 - Math.pow(-2 * v + 2, 3) / 2;
    }

    static double easeBack(double x)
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
    static Graphics2D alpha(Graphics2D g, double alpha)
    {
        Graphics2D copy = (Graphics2D) g.create();
        Composite composite = g.getComposite();
        float current = composite instanceof AlphaComposite ? ((AlphaComposite) composite).getAlpha() : 1f;
        copy.setComposite(AlphaComposite.SrcOver.derive((float) (current * clamp01(alpha))));
        return copy;
    }

    static Font getBaseFont()
    {
        Font font = UIManager.getFont("Label.font");
        return font != null ? font : new Font(Font.SANS_SERIF, Font.PLAIN, 12);
    }

    private String getString(String key)
    {
        return this.bundle.getString(key);
    }

    static final int STAGE_WIDTH = 640;
    static final int STAGE_HEIGHT = 290;
    /** Width of the middle of the stage, where every scene draws what matters */
    private static final int CONTENT_WIDTH = 536;
    private static final double TRANSITION_DURATION = 0.45;
    private static final double SLIDE_DISTANCE = 90;
    private static final int SWIPE_DISTANCE = 40;
    private static final int BUTTON_PENCIL = 0;
    private static final int BUTTON_LINK = 1;

    private final ResourceBundle bundle;
    private GettingStartedPalette p = GettingStartedPalette.current();
    private int page = -1;
    private long pageStart = System.nanoTime();
    private int previousPage = -1;
    private long previousPageStart;
    private long transitionStart;
    private boolean isForward = true;
    private BufferedImage backgroundImage;
    private boolean isBackgroundDark;
    private int pressX;
    private int pressY;
}
