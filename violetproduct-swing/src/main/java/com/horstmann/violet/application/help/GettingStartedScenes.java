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

import com.horstmann.violet.application.gui.MainFrame;

/**
 * The illustrations of the getting started guide, drawn on a virtual 640 x 290 stage scaled to the component (so the same on
 * a phone and a desktop). The course is made on a BPMN process diagram. Only the steps move: a cursor mimes the gestures, in
 * a loop; the first and last pages are still pictures. What belongs to the diagram is shown in violet, what is common to every
 * diagram in teal. A horizontal swipe asks for the next or the previous page.
 */
class GettingStartedScenes extends JComponent
{

    GettingStartedScenes(ResourceBundle bundle, IntConsumer onSwipe)
    {
        this.bundle = bundle;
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
                    onSwipe.accept(dx < 0 ? 1 : -1);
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
    static boolean isAnimated(int page)
    {
        return page > 0 && page < GettingStartedDialog.PAGE_COUNT - 1;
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
        this.p = GettingStartedPalette.current();
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        int width = getWidth();
        int height = getHeight();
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
        drawScene(stage, this.page, (System.nanoTime() - this.pageStart) / 1e9);
        stage.dispose();
        drawBadge(g2, Math.max(1, Math.min(1.15, scale)));
        g2.dispose();
    }

    /**
     * Pill at the top left telling it is the getting started guide, and where we are
     */
    private void drawBadge(Graphics2D g2, double scale)
    {
        String text;
        if (this.page == 0)
        {
            text = getString("badge.welcome");
        }
        else if (this.page == GettingStartedDialog.PAGE_COUNT - 1)
        {
            text = getString("badge.done");
        }
        else
        {
            text = getString("badge.step").replace("{0}", Integer.toString(this.page)).replace("{1}",
                    Integer.toString(GettingStartedDialog.PAGE_COUNT - 2));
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

    private void drawScene(Graphics2D g, int scene, double t)
    {
        switch (scene)
        {
        case 0:
            drawIntroScene(g);
            break;
        case 1:
            drawCreateScene(g, t);
            break;
        case 2:
            drawToolsScene(g, t);
            break;
        case 3:
            drawElementsScene(g, t);
            break;
        case 4:
            drawLinksScene(g, t);
            break;
        case 5:
            drawTextScene(g, t);
            break;
        case 6:
            drawPathScene(g, t);
            break;
        case 7:
            drawCommonToolsScene(g, t);
            break;
        case 8:
            drawCommonLinksScene(g, t);
            break;
        case 9:
            drawSaveScene(g, t);
            break;
        case 10:
            drawFinishScene(g);
            break;
        default:
            break;
        }
    }

    /**
     * Introduction, still: three kinds of diagrams fanned out, the application icon on them, and what makes Violet worth it
     */
    private void drawIntroScene(Graphics2D g)
    {
        drawMiniDiagramCard(g, 190, 128, -9, 0);
        drawMiniDiagramCard(g, 242, 146, 7, 1);
        drawMiniDiagramCard(g, 214, 178, 0, 2);
        drawLogo(g, 136, 128, 42);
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

    private void drawValueIcon(Graphics2D g, int kind)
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

    /**
     * A small card holding a class diagram (0), a sequence diagram (1) or a BPMN process (2), centered and turned
     */
    private void drawMiniDiagramCard(Graphics2D g, double cx, double cy, double angle, int kind)
    {
        Graphics2D c = (Graphics2D) g.create();
        c.translate(cx, cy);
        c.rotate(Math.toRadians(angle));
        double w = 184;
        double h = 112;
        drawShadow(c, -w / 2, -h / 2, w, h, 12);
        c.setColor(this.p.card);
        c.fill(new RoundRectangle2D.Double(-w / 2, -h / 2, w, h, 12, 12));
        c.setColor(this.p.cardBorder);
        c.setStroke(new BasicStroke(1f));
        c.draw(new RoundRectangle2D.Double(-w / 2, -h / 2, w, h, 12, 12));
        c.setColor(this.p.gridDot);
        for (double gx = -w / 2 + 10; gx < w / 2; gx += 12)
        {
            for (double gy = -h / 2 + 10; gy < h / 2; gy += 12)
            {
                c.fill(new Rectangle2D.Double(gx - 0.6, gy - 0.6, 1.2, 1.2));
            }
        }
        c.setStroke(new BasicStroke(1.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (kind == 0)
        {
            drawMiniClass(c, -70, -40, 52, 34);
            drawMiniClass(c, 18, -40, 52, 34);
            drawMiniClass(c, -26, 12, 52, 34);
            c.setColor(this.p.elementBorder);
            c.setColor(this.p.elementBorder);
            c.draw(new Line2D.Double(-18, -23, 18, -23));
            c.draw(new Line2D.Double(-26, 29, -44, 29));
            c.draw(new Line2D.Double(-44, 29, -44, 1));
            drawHollowTriangle(c, -44, -6, -Math.PI / 2, 7);
        }
        else if (kind == 1)
        {
            double[] lifelines =
            {
                    -54, 0, 54
            };
            for (double x : lifelines)
            {
                c.setColor(this.p.elementFill);
                c.fill(new Rectangle2D.Double(x - 18, -44, 36, 14));
                c.setColor(this.p.elementBorder);
                c.draw(new Rectangle2D.Double(x - 18, -44, 36, 14));
                c.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1, new float[]
                {
                        2f, 2f
                }, 0));
                c.draw(new Line2D.Double(x, -30, x, 46));
                c.setStroke(new BasicStroke(1.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            }
            c.setColor(this.p.elementFill);
            c.fill(new Rectangle2D.Double(-3, -14, 6, 40));
            c.fill(new Rectangle2D.Double(51, 0, 6, 18));
            c.setColor(this.p.elementBorder);
            c.draw(new Rectangle2D.Double(-3, -14, 6, 40));
            c.draw(new Rectangle2D.Double(51, 0, 6, 18));
            c.draw(new Line2D.Double(-54, -12, -4, -12));
            drawArrowHead(c, -3, -12, 0, 6, true);
            c.draw(new Line2D.Double(3, 2, 50, 2));
            drawArrowHead(c, 51, 2, 0, 6, true);
            c.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1, new float[]
            {
                    3f, 2f
            }, 0));
            c.draw(new Line2D.Double(51, 16, 4, 16));
            c.setStroke(new BasicStroke(1.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            arrowV(c, 4, 16, Math.PI, 5);
        }
        else
        {
            drawEventShape(c, -68, 0, 8, 1.1f);
            c.setColor(this.p.elementFill);
            c.fill(new RoundRectangle2D.Double(-46, -15, 44, 30, 10, 10));
            c.setColor(this.p.elementBorder);
            c.setStroke(new BasicStroke(1.1f));
            c.draw(new RoundRectangle2D.Double(-46, -15, 44, 30, 10, 10));
            c.setColor(this.p.placeholder);
            c.fill(new RoundRectangle2D.Double(-38, -2, 28, 3.5, 3, 3));
            drawGatewayShape(c, 22, 0, 11);
            drawEventShape(c, 62, 0, 8, 2.6f);
            drawFlow(c, new double[][]
            {
                    { -60, 0 }, { -46, 0 }
            }, true);
            drawFlow(c, new double[][]
            {
                    { -2, 0 }, { 11, 0 }
            }, true);
            drawFlow(c, new double[][]
            {
                    { 33, 0 }, { 54, 0 }
            }, true);
        }
        c.dispose();
    }

    private void drawMiniClass(Graphics2D g, double x, double y, double w, double h)
    {
        g.setColor(this.p.elementFill);
        g.fill(new Rectangle2D.Double(x, y, w, h));
        g.setColor(this.p.elementBorder);
        g.setStroke(new BasicStroke(1.1f));
        g.draw(new Rectangle2D.Double(x, y, w, h));
        g.draw(new Line2D.Double(x, y + 12, x + w, y + 12));
        g.draw(new Line2D.Double(x, y + 23, x + w, y + 23));
        g.setColor(this.p.placeholder);
        g.fill(new RoundRectangle2D.Double(x + 10, y + 4.5, w - 20, 3.5, 3, 3));
        g.fill(new RoundRectangle2D.Double(x + 5, y + 16, w * 0.5, 3, 3, 3));
    }

    private void drawHollowTriangle(Graphics2D g, double tipX, double tipY, double angle, double size)
    {
        Path2D head = new Path2D.Double();
        head.moveTo(0, 0);
        head.lineTo(-size, -size / 2);
        head.lineTo(-size, size / 2);
        head.closePath();
        AffineTransform transform = AffineTransform.getTranslateInstance(tipX, tipY);
        transform.rotate(angle);
        Shape shape = transform.createTransformedShape(head);
        g.setColor(this.p.elementFill);
        g.fill(shape);
        g.setColor(this.p.elementBorder);
        g.draw(shape);
    }

    // ------------------------------------------------------------------ Steps

    /**
     * Step 1: File > New > Process &amp; Organization > Business process (BPMN), then the new diagram with its tools
     */
    private void drawCreateScene(Graphics2D g, double time)
    {
        double loop = 6.8;
        double t = time % loop;
        Graphics2D scene = alpha(g, loopAlpha(t, loop, time));
        double chosen = 3.05;
        boolean isCreated = t > chosen + 0.1;
        drawWindow(scene, isCreated ? getString("scene.menu.processdiagram") : "Violet");
        Font menuFont = getBaseFont().deriveFont(Font.PLAIN, 10.5f);
        FontMetrics metrics = scene.getFontMetrics(menuFont);
        String[] menus =
        {
                getString("scene.menu.file"), getString("scene.menu.edit"), getString("scene.menu.view"),
                getString("scene.menu.document"), getString("scene.menu.help")
        };
        double barY = WINDOW_Y + 23;
        double barHeight = 20;
        Rectangle2D below = new Rectangle2D.Double(WINDOW_X + 1, barY + barHeight + 1, WINDOW_WIDTH - 2,
                WINDOW_Y + WINDOW_HEIGHT - barY - barHeight - 2);
        if (isCreated)
        {
            Graphics2D created = alpha(scene, seg(t, chosen + 0.1, chosen + 0.4));
            drawSideBar(created, below.getY(), REGION_NONE, 0, -1);
            drawGrid(created, new Rectangle2D.Double(CANVAS_X, below.getY(), WINDOW_X + WINDOW_WIDTH - 1 - CANVAS_X,
                    below.getHeight()));
            created.dispose();
        }
        else
        {
            scene.setColor(this.p.canvas);
            scene.fill(below);
        }
        scene.setColor(GettingStartedPalette.alpha(this.p.tileHover, 0.5));
        scene.fill(new Rectangle2D.Double(WINDOW_X + 1, barY, WINDOW_WIDTH - 2, barHeight));
        scene.setColor(this.p.separator);
        scene.fill(new Rectangle2D.Double(WINDOW_X + 1, barY + barHeight, WINDOW_WIDTH - 2, 1));
        double clickFile = 1.1;
        boolean isMenuOpen = t > clickFile && t < chosen + 0.1;
        double menuX = WINDOW_X + 10;
        double fileX = menuX;
        double fileWidth = 0;
        for (int i = 0; i < menus.length; i++)
        {
            double itemWidth = metrics.stringWidth(menus[i]) + 16;
            if (i == 0)
            {
                fileWidth = itemWidth;
                if (isMenuOpen)
                {
                    scene.setColor(this.p.tileHover);
                    scene.fill(new RoundRectangle2D.Double(menuX, barY + 2, itemWidth, barHeight - 4, 6, 6));
                }
            }
            scene.setFont(menuFont);
            scene.setColor(i == 0 && isMenuOpen ? this.p.accent : this.p.text);
            scene.drawString(menus[i], (float) (menuX + 8), (float) (barY + barHeight / 2 + metrics.getAscent() / 2.0 - 1));
            menuX += itemWidth;
        }
        String[][] items =
        {
                { getString("scene.menu.new"), getString("scene.menu.open"), getString("scene.menu.close"),
                        getString("scene.menu.save") },
                { getString("scene.menu.blank"), getString("scene.menu.software"), getString("scene.menu.process"),
                        getString("scene.menu.plans") },
                { getString("scene.menu.flowchart"), getString("scene.menu.processdiagram"), getString("scene.menu.orgchart") }
        };
        boolean[][] isSubmenu =
        {
                { true, false, false, false }, { false, true, true, true }, { false, false, false }
        };
        int[] chosenItem =
        {
                0, 2, 1
        };
        double[] opening =
        {
                clickFile + 0.05, 1.75, 2.35
        };
        double itemHeight = 22;
        double menuLeft = fileX;
        double menuTop = barY + barHeight;
        double[][] targets = new double[items.length][2];
        for (int level = 0; level < items.length; level++)
        {
            double menuWidth = level == 0 ? fileWidth + 50 : 80;
            for (String anItem : items[level])
            {
                menuWidth = Math.max(menuWidth, metrics.stringWidth(anItem) + 36);
            }
            double chosenTop = menuTop + 4 + chosenItem[level] * itemHeight;
            targets[level][0] = menuLeft + Math.min(menuWidth - 30, 46);
            targets[level][1] = chosenTop + itemHeight / 2 + 2;
            if (isMenuOpen && t > opening[level])
            {
                double menuHeight = items[level].length * itemHeight + 8;
                drawShadow(scene, menuLeft, menuTop, menuWidth, menuHeight, 8);
                scene.setColor(this.p.card);
                scene.fill(new RoundRectangle2D.Double(menuLeft, menuTop, menuWidth, menuHeight, 8, 8));
                scene.setColor(this.p.cardBorder);
                scene.setStroke(new BasicStroke(1f));
                scene.draw(new RoundRectangle2D.Double(menuLeft, menuTop, menuWidth, menuHeight, 8, 8));
                boolean isHovered = level < items.length - 1 ? t > opening[level + 1] - 0.15 : t > chosen - 0.3;
                for (int i = 0; i < items[level].length; i++)
                {
                    double top = menuTop + 4 + i * itemHeight;
                    boolean isChosen = i == chosenItem[level] && isHovered;
                    if (isChosen)
                    {
                        scene.setColor(this.p.tileHover);
                        scene.fill(new RoundRectangle2D.Double(menuLeft + 4, top, menuWidth - 8, itemHeight, 6, 6));
                    }
                    scene.setFont(menuFont);
                    scene.setColor(isChosen ? this.p.accent : this.p.text);
                    scene.drawString(items[level][i], (float) (menuLeft + 12),
                            (float) (top + itemHeight / 2 + metrics.getAscent() / 2.0 - 1));
                    if (isSubmenu[level][i])
                    {
                        Graphics2D chevron = (Graphics2D) scene.create();
                        chevron.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        arrowV(chevron, menuLeft + menuWidth - 10, top + itemHeight / 2, 0, 4);
                        chevron.dispose();
                    }
                }
            }
            menuLeft += menuWidth - 2;
            menuTop = chosenTop - 4;
        }
        double[][] path =
        {
                { 0, 420, 250 }, { 0.4, 420, 250 }, { 1.0, fileX + fileWidth / 2, barY + barHeight / 2 + 2 },
                { 1.2, fileX + fileWidth / 2, barY + barHeight / 2 + 2 }, { 1.6, targets[0][0], targets[0][1] },
                { 2.2, targets[1][0], targets[1][1] }, { 2.8, targets[2][0], targets[2][1] },
                { 4.2, targets[2][0], targets[2][1] }, { 5.2, 430, 240 }
        };
        drawCursor(scene, path(t, path), isPressed(t, clickFile) || isPressed(t, chosen), t - lastClick(t, clickFile, chosen));
        scene.dispose();
    }

    /**
     * Step 2: a tour of the side bar: search, common tools, the diagram's own tools, style
     */
    private void drawToolsScene(Graphics2D g, double time)
    {
        double loop = 9.2;
        double t = time % loop;
        Graphics2D scene = alpha(g, loopAlpha(t, loop, time));
        drawWindow(scene, getString("scene.window.diagram"));
        double x0 = SIDE_BAR_X;
        double width = 168;
        double top = CANVAS_Y;
        double bottom = WINDOW_Y + WINDOW_HEIGHT - 1;
        Rectangle2D canvas = new Rectangle2D.Double(x0 + width + 1, top, WINDOW_X + WINDOW_WIDTH - 2 - x0 - width, bottom - top);
        drawGrid(scene, canvas);
        scene.setColor(GettingStartedPalette.alpha(this.p.tileHover, 0.55));
        scene.fill(new Rectangle2D.Double(x0, top, width, bottom - top));
        scene.setColor(this.p.separator);
        scene.fill(new Rectangle2D.Double(x0 + width, top, 1, bottom - top));
        Rectangle2D[] regions =
        {
                new Rectangle2D.Double(x0 + 4, top + 3, width - 8, 27), new Rectangle2D.Double(x0 + 4, top + 33, width - 8, 85),
                new Rectangle2D.Double(x0 + 4, top + 121, width - 8, 42), new Rectangle2D.Double(x0 + 4, top + 166, width - 8, 44)
        };
        Color[] colors =
        {
                this.p.textMuted, this.p.common, this.p.accent, new Color(0xD27A2C)
        };
        String[] chips =
        {
                "scene.tools.search", "scene.tools.common", "scene.tools.diagram", "scene.tools.style"
        };
        double[] starts =
        {
                0.9, 2.3, 3.7, 5.5
        };
        double clickSwatch = 5.3;
        // The region looked at now is highlighted
        for (int i = 0; i < regions.length; i++)
        {
            double next = i + 1 < starts.length ? starts[i + 1] : loop;
            double highlight = seg(t, starts[i] - 0.1, starts[i] + 0.2) * (1 - seg(t, next - 0.2, next));
            if (highlight > 0)
            {
                Graphics2D h = alpha(scene, highlight);
                h.setColor(GettingStartedPalette.alpha(colors[i], 0.12));
                h.fill(new RoundRectangle2D.Double(regions[i].getX(), regions[i].getY(), regions[i].getWidth(),
                        regions[i].getHeight(), 10, 10));
                h.setColor(colors[i]);
                h.setStroke(new BasicStroke(1.6f));
                h.draw(new RoundRectangle2D.Double(regions[i].getX(), regions[i].getY(), regions[i].getWidth(),
                        regions[i].getHeight(), 10, 10));
                h.dispose();
            }
        }
        // Search field
        RoundRectangle2D field = new RoundRectangle2D.Double(x0 + 9, top + 7, width - 18, 19, 10, 10);
        scene.setColor(this.p.card);
        scene.fill(field);
        scene.setColor(this.p.cardBorder);
        scene.setStroke(new BasicStroke(1f));
        scene.draw(field);
        scene.setColor(this.p.textMuted);
        scene.setStroke(new BasicStroke(1.2f));
        scene.draw(new Ellipse2D.Double(x0 + 16, top + 12, 7, 7));
        scene.draw(new Line2D.Double(x0 + 22, top + 18.5, x0 + 25, top + 21.5));
        drawFittedString(scene, getString("scene.search.placeholder"), x0 + 30, top + 20, getBaseFont().deriveFont(Font.PLAIN,
                9.5f), width - 46);
        // Common tools
        Font header = getBaseFont().deriveFont(Font.BOLD, 8.5f);
        scene.setColor(this.p.textMuted);
        drawFittedString(scene, getString("scene.sidebar.common").toUpperCase(), x0 + 10, top + 45, header, width - 16);
        for (int aTool = 0; aTool <= TOOL_BENT; aTool++)
        {
            double cellX = aTool <= TOOL_LINE_NODE ? x0 + 10 + (aTool % 5) * 30 : x0 + 10 + (aTool - TOOL_LINE) * 30;
            double cellY = aTool <= TOOL_LINE_NODE ? top + 50 + (aTool / 5) * 22 : top + 96;
            Graphics2D icon = (Graphics2D) scene.create();
            icon.translate(cellX + 13, cellY + 10);
            drawToolIcon(icon, aTool);
            icon.dispose();
        }
        // The diagram's own tools
        scene.setColor(this.p.textMuted);
        drawFittedString(scene, getString("scene.menu.processdiagram").toUpperCase(), x0 + 10, top + 133, header, width - 16);
        int[] own =
        {
                TOOL_START, TOOL_TASK, TOOL_GATEWAY, TOOL_END, TOOL_POOL, TOOL_SEQUENCE, TOOL_SEQUENCE + 1
        };
        for (int i = 0; i < own.length; i++)
        {
            Graphics2D icon = (Graphics2D) scene.create();
            icon.translate(x0 + 18 + i * 22, top + 149);
            icon.scale(0.72, 0.72);
            drawToolIcon(icon, own[i]);
            icon.dispose();
        }
        // Style: palette and thickness
        scene.setColor(this.p.textMuted);
        drawFittedString(scene, getString("scene.sidebar.style").toUpperCase(), x0 + 10, top + 178, header, width - 16);
        Color[] swatches =
        {
                Color.WHITE, new Color(0xFFF2B3), new Color(0xD3F2DD), new Color(0xD4E6FB), new Color(0xFADAE8),
                new Color(0xE6DEFA), new Color(0xFDE3CC), new Color(0xCDF0EC)
        };
        for (int i = 0; i < swatches.length; i++)
        {
            double sx = x0 + 12 + i * 19;
            double sy = top + 183;
            scene.setColor(swatches[i]);
            scene.fill(new Ellipse2D.Double(sx, sy, 13, 13));
            scene.setColor(GettingStartedPalette.alpha(this.p.elementBorder, 0.6));
            scene.setStroke(new BasicStroke(1f));
            scene.draw(new Ellipse2D.Double(sx, sy, 13, 13));
            boolean isChosen = t > clickSwatch ? i == 2 : i == 0;
            if (isChosen)
            {
                scene.setColor(this.p.accent);
                scene.setStroke(new BasicStroke(1.6f));
                scene.draw(new Ellipse2D.Double(sx - 2.5, sy - 2.5, 18, 18));
            }
        }
        scene.setColor(this.p.track);
        scene.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        scene.draw(new Line2D.Double(x0 + 14, top + 204, x0 + width - 16, top + 204));
        scene.setColor(this.p.accent);
        scene.draw(new Line2D.Double(x0 + 14, top + 204, x0 + 52, top + 204));
        scene.setColor(this.p.card);
        scene.fill(new Ellipse2D.Double(x0 + 46, top + 198, 12, 12));
        scene.setColor(this.p.accent);
        scene.setStroke(new BasicStroke(1.6f));
        scene.draw(new Ellipse2D.Double(x0 + 46, top + 198, 12, 12));
        // Chips telling each part, tied to it, kept as a legend
        for (int i = 0; i < regions.length; i++)
        {
            double appear = easeOut(seg(t, starts[i] + 0.1, starts[i] + 0.4));
            if (appear <= 0)
            {
                continue;
            }
            double chipY = regions[i].getCenterY() - 11;
            String text = getString(chips[i]);
            double chipWidth = scene.getFontMetrics(getBaseFont().deriveFont(Font.BOLD, 10.5f)).stringWidth(text) + 24;
            double chipX = canvas.getX() + 26;
            Graphics2D tie = alpha(scene, appear);
            tie.setColor(GettingStartedPalette.alpha(colors[i], 0.8));
            tie.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[]
            {
                    2f, 3f
            }, 0));
            tie.draw(new Line2D.Double(regions[i].getMaxX() + 2, regions[i].getCenterY(), chipX, regions[i].getCenterY()));
            tie.dispose();
            drawChip(scene, chipX + chipWidth / 2, chipY, text, appear, colors[i]);
        }
        double[][] path =
        {
                { 0, 540, 270 }, { 0.3, 540, 270 }, { 0.85, x0 + 92, top + 18 }, { 1.9, x0 + 92, top + 18 },
                { 2.25, x0 + 76, top + 76 }, { 3.3, x0 + 76, top + 76 }, { 3.65, x0 + 84, top + 152 },
                { 4.9, x0 + 84, top + 152 }, { 5.25, x0 + 12 + 2 * 19 + 7, top + 190 }, { 6.6, x0 + 12 + 2 * 19 + 7, top + 190 },
                { 7.6, 540, 270 }
        };
        drawCursor(scene, path(t, path), isPressed(t, clickSwatch), t - lastClick(t, clickSwatch));
        scene.dispose();
    }
    /**
     * Step 2: the diagram's own elements, in its section of the side bar: one dragged, one added by a tap and its "+"
     */
    private void drawElementsScene(Graphics2D g, double time)
    {
        double loop = 8.4;
        double t = time % loop;
        Graphics2D scene = alpha(g, loopAlpha(t, loop, time));
        double press = 1.3;
        double drop = 2.5;
        drawWindow(scene, getString("scene.window.diagram"));
        drawSideBar(scene, CANVAS_Y, REGION_DIAGRAM, seg(t, 0.2, 0.5), t > press - 0.15 && t < drop + 0.2 ? TOOL_TASK : -1);
        Rectangle2D canvas = getCanvas();
        drawGrid(scene, canvas);
        Graphics2D on = (Graphics2D) scene.create();
        on.clip(canvas);
        double taskAppear = easeBack(seg(t, drop, drop + 0.35));
        if (taskAppear > 0)
        {
            Graphics2D e = scaled(on, 430, 150, taskAppear);
            drawTask(e, 382, 125, 96, 50, getString("scene.tool.task"), false);
            e.dispose();
        }
        double tapPlus = 3.4;
        double tapChoice = 4.0;
        double choose = 4.8;
        double plusX = 290;
        double plusY = 214;
        double plus = easeBack(seg(t, tapPlus, tapPlus + 0.3)) * (1 - seg(t, choose, choose + 0.15));
        if (plus > 0)
        {
            drawDashedPlus(on, plusX, plusY, 13 * plus);
        }
        double popupLeft = plusX - 60;
        double popupTop = plusY - 70;
        double popup = easeBack(seg(t, tapChoice, tapChoice + 0.3)) * (1 - seg(t, choose + 0.05, choose + 0.25));
        if (popup > 0)
        {
            int[] tools =
            {
                    TOOL_START, TOOL_TASK, TOOL_GATEWAY, TOOL_END
            };
            drawToolPopup(on, popupLeft, popupTop, tools, 0, popup, false);
        }
        double startAppear = easeBack(seg(t, choose + 0.1, choose + 0.45));
        if (startAppear > 0)
        {
            Graphics2D e = scaled(on, plusX, plusY, startAppear);
            drawStartEvent(e, plusX, plusY);
            e.dispose();
        }
        on.dispose();
        drawChip(scene, canvas.getCenterX(), canvas.getY() + 10, getString("scene.chip.diagramelements"),
                easeOut(seg(t, 0.4, 0.7)), this.p.brand);
        Point2D tool = getToolCenter(TOOL_TASK);
        double[][] path =
        {
                { 0, 540, 270 }, { 0.4, 540, 270 }, { 1.15, tool.getX(), tool.getY() }, { 1.4, tool.getX(), tool.getY() },
                { 2.45, 432, 152 }, { 2.75, 432, 152 }, { 3.25, plusX + 3, plusY + 3 }, { 4.15, plusX + 3, plusY + 3 },
                { 4.65, popupLeft + 18, popupTop + 19 }, { 5.2, popupLeft + 18, popupTop + 19 }, { 6.0, 540, 270 }
        };
        Point2D cursor = path(t, path);
        if (t > press && t < drop)
        {
            Graphics2D ghost = alpha(scene, 0.55);
            drawTask(ghost, cursor.getX() - 48, cursor.getY() - 25, 96, 50, getString("scene.tool.task"), false);
            ghost.dispose();
        }
        boolean isPressed = (t > press && t < drop) || isPressed(t, tapPlus) || isPressed(t, tapChoice) || isPressed(t, choose);
        drawCursor(scene, cursor, isPressed, t - lastClick(t, press, drop, tapPlus, tapChoice, choose));
        scene.dispose();
    }
    /**
     * Step 4: the diagram's own links. With its link tool, a link toward an element that may not take it is refused (red, nothing
     * created); then a drag between compatible elements makes it. Then straight from the link handle of an element.
     */
    private void drawLinksScene(Graphics2D g, double time)
    {
        double loop = 12;
        double t = time % loop;
        Graphics2D scene = alpha(g, loopAlpha(t, loop, time));
        double clickTool = 1.0;
        double refusedPress = 1.75;
        double refusedRelease = 2.8;
        double press1 = 4.3;
        double release1 = 5.3;
        double press2 = 7.5;
        double release2 = 8.5;
        drawWindow(scene, getString("scene.window.diagram"));
        drawSideBar(scene, CANVAS_Y, REGION_DIAGRAM_LINKS, seg(t, 0.2, 0.5), t > clickTool && t < release1 + 0.1 ? TOOL_SEQUENCE
                : -1);
        Rectangle2D canvas = getCanvas();
        drawGrid(scene, canvas);
        double startX = 262;
        double y = 168;
        Rectangle2D task = new Rectangle2D.Double(332, 143, 96, 50);
        double endX = 528;
        drawStartEvent(scene, startX, y);
        drawTask(scene, task.getX(), task.getY(), task.getWidth(), task.getHeight(), getString("scene.name.receive"), false);
        drawEndEvent(scene, endX, y);
        double first = easeOut(seg(t, release1, release1 + 0.3));
        if (first > 0)
        {
            drawFlow(scene, new double[][]
            {
                    { startX + EVENT_RADIUS, y }, { startX + EVENT_RADIUS + (task.getX() - startX - EVENT_RADIUS) * first, y }
            }, first > 0.95);
        }
        double second = easeOut(seg(t, release2, release2 + 0.3));
        if (second > 0)
        {
            drawFlow(scene, new double[][]
            {
                    { task.getMaxX(), y }, { task.getMaxX() + (endX - EVENT_RADIUS - task.getMaxX()) * second, y }
            }, second > 0.95);
        }
        Rectangle2D startBounds = new Rectangle2D.Double(startX - EVENT_RADIUS, y - EVENT_RADIUS, 2 * EVENT_RADIUS,
                2 * EVENT_RADIUS);
        Rectangle2D endBounds = new Rectangle2D.Double(endX - EVENT_RADIUS, y - EVENT_RADIUS, 2 * EVENT_RADIUS, 2 * EVENT_RADIUS);
        // With the tool, the element under the mouse is outlined: violet if the link may go there, red if it may not
        if (t > 1.45 && t < refusedRelease)
        {
            drawTargetOutline(scene, task, this.p.accent);
        }
        boolean isOverRefused = t > 2.4 && t < refusedRelease;
        if (isOverRefused)
        {
            drawTargetOutline(scene, startBounds, REFUSED_COLOR);
        }
        if (t > 4.0 && t < release1)
        {
            drawTargetOutline(scene, startBounds, this.p.accent);
        }
        if (t > 4.9 && t < release1)
        {
            drawTargetOutline(scene, task, this.p.accent);
        }
        if (t > 8.15 && t < release2)
        {
            drawTargetOutline(scene, endBounds, this.p.accent);
        }
        double taskSelected = easeBack(seg(t, 6.6, 6.9)) * (1 - seg(t, release2, release2 + 0.15));
        Point2D handle = drawSelectedButtons(scene, task, taskSelected, isPressed(t, press2));
        Point2D tool = getToolCenter(TOOL_SEQUENCE);
        double[][] path =
        {
                { 0, 540, 270 }, { 0.4, 540, 270 }, { 0.9, tool.getX(), tool.getY() }, { 1.1, tool.getX(), tool.getY() },
                { 1.65, task.getCenterX() + 2, y + 2 }, { 1.8, task.getCenterX() + 2, y + 2 }, { 2.7, startX + 2, y + 2 },
                { 3.6, startX + 2, y + 2 }, { 4.2, startX + 2, y + 2 }, { 4.35, startX + 2, y + 2 },
                { 5.2, task.getCenterX() + 4, y + 4 }, { 6.0, task.getCenterX() + 4, y + 4 },
                { 7.35, handle.getX() + 2, handle.getY() + 2 }, { 7.55, handle.getX() + 2, handle.getY() + 2 },
                { 8.4, endX + 2, y + 3 }, { 9.0, endX + 2, y + 3 }, { 10.0, 540, 270 }
        };
        Point2D cursor = path(t, path);
        if (t > refusedPress && t < refusedRelease)
        {
            drawLinkBeingDrawn(scene, new Point2D.Double(task.getCenterX(), y), cursor, isOverRefused ? REFUSED_COLOR
                    : this.p.accent, t);
        }
        // Refused: nothing is created, a red cross shows it a moment
        double cross = 1 - seg(t, refusedRelease + 0.5, refusedRelease + 0.9);
        if (t > refusedRelease && cross > 0)
        {
            Graphics2D c = alpha(scene, cross);
            c.setColor(REFUSED_COLOR);
            c.fill(new Ellipse2D.Double(startX - 9, y - 32 - 9, 18, 18));
            c.setColor(Color.WHITE);
            c.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            c.draw(new Line2D.Double(startX - 4, y - 36, startX + 4, y - 28));
            c.draw(new Line2D.Double(startX - 4, y - 28, startX + 4, y - 36));
            c.dispose();
        }
        if (t > press1 && t < release1)
        {
            drawLinkBeingDrawn(scene, new Point2D.Double(startX, y), cursor, this.p.accent, t);
        }
        if (t > press2 && t < release2)
        {
            drawLinkBeingDrawn(scene, handle, cursor, this.p.accent, t);
        }
        drawChip(scene, canvas.getCenterX(), canvas.getY() + 10, getString("scene.chip.refused"),
                easeOut(seg(t, refusedRelease, refusedRelease + 0.3)) * (1 - seg(t, 3.9, 4.2)), REFUSED_COLOR);
        drawChip(scene, canvas.getCenterX(), canvas.getY() + 10, getString("scene.chip.linktool"),
                easeOut(seg(t, release1 + 0.1, release1 + 0.4)) * (1 - seg(t, 6.4, 6.7)), this.p.brand);
        drawChip(scene, canvas.getCenterX(), canvas.getY() + 10, getString("scene.chip.linkhandle"),
                easeOut(seg(t, release2 + 0.1, release2 + 0.4)), this.p.brand);
        boolean isPressed = isPressed(t, clickTool) || (t > refusedPress && t < refusedRelease) || (t > press1 && t < release1)
                || (t > press2 && t < release2);
        drawCursor(scene, cursor, isPressed, t - lastClick(t, clickTool, refusedPress, refusedRelease, press1, release1, press2,
                release2));
        scene.dispose();
    }

    /**
     * Step 4: a name typed on the selected task, then a double click edits it in place, and bold is set; the pencil then opens
     * all its properties
     */
    private void drawTextScene(Graphics2D g, double time)
    {
        double loop = 10.6;
        double t = time % loop;
        Graphics2D scene = alpha(g, loopAlpha(t, loop, time));
        drawWindow(scene, getString("scene.window.diagram"));
        drawSideBar(scene, CANVAS_Y, REGION_NONE, 0, -1);
        Rectangle2D canvas = getCanvas();
        drawGrid(scene, canvas);
        double y = 166;
        double startX = 258;
        double endX = 532;
        Rectangle2D task = new Rectangle2D.Double(326, 134, 120, 64);
        drawStartEvent(scene, startX, y);
        drawEndEvent(scene, endX, y);
        drawFlow(scene, new double[][]
        {
                { startX + EVENT_RADIUS, y }, { task.getX(), y }
        }, true);
        drawFlow(scene, new double[][]
        {
                { task.getMaxX(), y }, { endX - EVENT_RADIUS, y }
        }, true);
        String name = getString("scene.name.validate");
        int typed = (int) Math.max(0, Math.min(name.length(), Math.floor((t - 0.6) / 0.075) + 1));
        double doubleClick = 3.2;
        double secondClick = doubleClick + 0.18;
        double clickBold = 4.25;
        double validate = 5.4;
        boolean isBold = t > clickBold + 0.05;
        drawTask(scene, task.getX(), task.getY(), task.getWidth(), task.getHeight(), name.substring(0, typed), isBold);
        boolean isEditing = t > secondClick + 0.05 && t < validate;
        double selected = easeBack(seg(t, 0.2, 0.5));
        if (selected > 0 && !isEditing)
        {
            drawSelectedButtons(scene, task, selected, false);
        }
        if (t > 0.5 && t < doubleClick && (int) (t * 2.6) % 2 == 0)
        {
            drawTaskCaret(scene, task, name.substring(0, typed), false);
        }
        if (isEditing)
        {
            // In place: a frame on the text and its tool bar floating above the element
            scene.setColor(this.p.accent);
            scene.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1, new float[]
            {
                    3f, 3f
            }, 0));
            scene.draw(new RoundRectangle2D.Double(task.getX() + 6, task.getY() + 10, task.getWidth() - 12,
                    task.getHeight() - 20, 6, 6));
            drawTextToolBar(scene, task.getCenterX() - 62, task.getY() - 36, t > clickBold);
            if ((int) (t * 2.6) % 2 == 0)
            {
                drawTaskCaret(scene, task, name, isBold);
            }
        }
        drawChip(scene, task.getCenterX(), canvas.getMaxY() - 34, getString("scene.chip.type"),
                easeOut(seg(t, 0.6, 0.9)) * (1 - seg(t, doubleClick, doubleClick + 0.3)), this.p.brand);
        double pencilClick = 6.3;
        drawChip(scene, task.getCenterX(), canvas.getMaxY() - 34, getString("scene.chip.edit"),
                easeOut(seg(t, doubleClick + 0.3, doubleClick + 0.6)) * (1 - seg(t, pencilClick - 0.3, pencilClick)),
                this.p.brand);
        // The pencil opens the dialog of all the properties
        double okClick = 9.0;
        double card = easeBack(seg(t, pencilClick + 0.1, pencilClick + 0.4)) * (1 - seg(t, okClick + 0.05, okClick + 0.25));
        Rectangle2D cardBounds = new Rectangle2D.Double(canvas.getCenterX() - 118, task.getY() - 46, 236, 140);
        if (card > 0)
        {
            Graphics2D c = scaled(scene, cardBounds.getCenterX(), cardBounds.getCenterY(), card);
            drawPropertiesCard(c, cardBounds, name, isBold);
            c.dispose();
        }
        drawChip(scene, task.getCenterX(), canvas.getMaxY() - 34, getString("scene.chip.pencil"),
                easeOut(seg(t, pencilClick + 0.2, pencilClick + 0.5)), this.p.brand);
        double boldX = task.getCenterX() - 62 + 4 + 11;
        double boldY = task.getY() - 36 + 13;
        double pencilX = task.getMaxX() + 15;
        double pencilY = task.getY() + 3;
        double okX = cardBounds.getMaxX() - 36;
        double okY = cardBounds.getMaxY() - 19;
        double[][] path =
        {
                { 0, 540, 270 }, { 2.4, 540, 270 }, { 3.0, task.getCenterX() + 6, task.getCenterY() + 2 },
                { 3.7, task.getCenterX() + 6, task.getCenterY() + 2 }, { 4.1, boldX + 2, boldY + 2 }, { 4.8, boldX + 2, boldY + 2 },
                { 5.3, 300, 244 }, { 5.6, 300, 244 }, { 6.15, pencilX + 2, pencilY + 2 }, { 6.6, pencilX + 2, pencilY + 2 },
                { 8.7, okX + 2, okY + 2 }, { 9.2, okX + 2, okY + 2 }, { 9.9, 540, 270 }
        };
        boolean isPressed = isPressed(t, doubleClick) || isPressed(t, secondClick) || isPressed(t, clickBold)
                || isPressed(t, validate) || isPressed(t, pencilClick) || isPressed(t, okClick);
        drawCursor(scene, path(t, path), isPressed, t - lastClick(t, doubleClick, secondClick, clickBold, validate, pencilClick,
                okClick));
        scene.dispose();
    }
    /**
     * The properties dialog of a task, as opened by the pencil: its name, its type as chips, OK
     */
    private void drawPropertiesCard(Graphics2D g, Rectangle2D r, String name, boolean isBold)
    {
        drawShadow(g, r.getX(), r.getY(), r.getWidth(), r.getHeight(), 12);
        g.setColor(this.p.card);
        g.fill(new RoundRectangle2D.Double(r.getX(), r.getY(), r.getWidth(), r.getHeight(), 12, 12));
        g.setColor(this.p.cardBorder);
        g.setStroke(new BasicStroke(1f));
        g.draw(new RoundRectangle2D.Double(r.getX(), r.getY(), r.getWidth(), r.getHeight(), 12, 12));
        double x = r.getX() + 14;
        g.setColor(this.p.text);
        drawFittedString(g, getString("scene.tool.task"), x, r.getY() + 20, getBaseFont().deriveFont(Font.BOLD, 11.5f), 150);
        g.setColor(this.p.separator);
        g.fill(new Rectangle2D.Double(r.getX(), r.getY() + 28, r.getWidth(), 1));
        Font label = getBaseFont().deriveFont(Font.PLAIN, 9.5f);
        g.setColor(this.p.textMuted);
        drawFittedString(g, getString("scene.props.name"), x, r.getY() + 46, label, 200);
        RoundRectangle2D field = new RoundRectangle2D.Double(x, r.getY() + 51, r.getWidth() - 28, 20, 6, 6);
        g.setColor(this.p.canvas);
        g.fill(field);
        g.setColor(this.p.cardBorder);
        g.draw(field);
        g.setColor(this.p.text);
        drawFittedString(g, name, x + 7, r.getY() + 65, getBaseFont().deriveFont(isBold ? Font.BOLD : Font.PLAIN, 10f),
                r.getWidth() - 42);
        g.setColor(this.p.textMuted);
        drawFittedString(g, getString("scene.props.tasktype"), x, r.getY() + 87, label, 200);
        String[] types =
        {
                getString("scene.tasktype.standard"), getString("scene.tasktype.user"), getString("scene.tasktype.service")
        };
        Font chipFont = getBaseFont().deriveFont(Font.PLAIN, 9f);
        FontMetrics metrics = g.getFontMetrics(chipFont);
        double chipX = x;
        for (int i = 0; i < types.length; i++)
        {
            double width = metrics.stringWidth(types[i]) + 16;
            RoundRectangle2D chip = new RoundRectangle2D.Double(chipX, r.getY() + 93, width, 18, 18, 18);
            g.setColor(i == 0 ? GettingStartedPalette.alpha(this.p.brand, 0.14) : this.p.card);
            g.fill(chip);
            g.setColor(i == 0 ? this.p.accent : this.p.cardBorder);
            g.draw(chip);
            g.setFont(chipFont);
            g.setColor(i == 0 ? this.p.accent : this.p.text);
            g.drawString(types[i], (float) (chipX + 8), (float) (r.getY() + 105.5));
            chipX += width + 6;
        }
        RoundRectangle2D ok = new RoundRectangle2D.Double(r.getMaxX() - 62, r.getMaxY() - 30, 50, 22, 22, 22);
        g.setColor(this.p.brand);
        g.fill(ok);
        drawCenteredText(g, "OK", ok.getCenterX(), ok.getCenterY() + 3.5, getBaseFont().deriveFont(Font.BOLD, 10f), Color.WHITE,
                40);
    }
    /**
     * Step 6: the path of a selected flow reshaped by dragging its segments: the middle one past the second task, so that the
     * flow reaches it by its opposite side, then the first one below the first task, so that the flow leaves it by its bottom
     * side; then the automatic path back with the button beside the pencil
     */
    private void drawPathScene(Graphics2D g, double time)
    {
        double loop = 10.4;
        double t = time % loop;
        Graphics2D scene = alpha(g, loopAlpha(t, loop, time));
        drawWindow(scene, getString("scene.window.diagram"));
        drawSideBar(scene, CANVAS_Y, REGION_NONE, 0, -1);
        Rectangle2D canvas = getCanvas();
        drawGrid(scene, canvas);
        Rectangle2D first = new Rectangle2D.Double(226, 74, 92, 58);
        Rectangle2D second = new Rectangle2D.Double(402, 182, 92, 58);
        drawTask(scene, first.getX(), first.getY(), first.getWidth(), first.getHeight(), getString("scene.name.receive"), false);
        drawTask(scene, second.getX(), second.getY(), second.getWidth(), second.getHeight(), getString("scene.name.ship"), false);
        double automaticX = (first.getMaxX() + second.getX()) / 2;
        double automaticY1 = first.getCenterY();
        double y2 = second.getCenterY();
        double press1 = 1.4;
        double release1 = 3.0;
        double press2 = 3.8;
        double release2 = 4.9;
        double back = 6.6;
        double movedX = second.getMaxX() + 36;
        double movedY1 = first.getMaxY() + 24;
        double restore = easeInOut(seg(t, back + 0.05, back + 0.5));
        double segmentX = mixValue(automaticX, movedX, easeInOut(seg(t, press1 + 0.05, release1 - 0.1)) * (1 - restore));
        double y1 = mixValue(automaticY1, movedY1, easeInOut(seg(t, press2 + 0.05, release2 - 0.1)) * (1 - restore));
        // Past the corner of a task, the flow leaves or reaches it by another side
        List<double[]> points = new ArrayList<>();
        boolean isLeavingBelow = y1 > first.getMaxY() - 4;
        if (isLeavingBelow)
        {
            points.add(new double[] { first.getCenterX(), first.getMaxY() });
            points.add(new double[] { first.getCenterX(), y1 });
        }
        else
        {
            points.add(new double[] { first.getMaxX(), y1 });
        }
        points.add(new double[] { segmentX, y1 });
        points.add(new double[] { segmentX, y2 });
        boolean isReachingRight = segmentX > second.getCenterX();
        points.add(new double[] { isReachingRight ? second.getMaxX() : second.getX(), y2 });
        drawFlow(scene, points.toArray(new double[0][]), true);
        double selected = easeBack(seg(t, 0.3, 0.6));
        double middleY = (y1 + y2) / 2;
        double[] firstSegment = isLeavingBelow ? new double[] { (first.getCenterX() + segmentX) / 2, y1 }
                : new double[] { (first.getMaxX() + segmentX) / 2, y1 };
        if (selected > 0)
        {
            if (isLeavingBelow)
            {
                drawSegmentHandle(scene, first.getCenterX(), (first.getMaxY() + y1) / 2, true, selected * seg(y1 - first.getMaxY(),
                        14, 22));
            }
            drawSegmentHandle(scene, firstSegment[0], firstSegment[1], false, selected);
            drawSegmentHandle(scene, segmentX, middleY, true, selected);
            double lastStart = isReachingRight ? second.getMaxX() : second.getX();
            if (Math.abs(segmentX - lastStart) > 22)
            {
                drawSegmentHandle(scene, (segmentX + lastStart) / 2, y2, false, selected);
            }
            double buttonX = segmentX + (isReachingRight ? 24 : -24);
            drawRoundButton(scene, buttonX, middleY - 14, 10 * selected, BUTTON_PENCIL);
            double backAppear = easeBack(seg(t, release1 + 0.1, release1 + 0.4)) * (1 - seg(t, back + 0.1, back + 0.3));
            drawRoundButton(scene, buttonX, middleY + 12, 10 * backAppear, BUTTON_BACK);
        }
        drawChip(scene, canvas.getCenterX() - 30, canvas.getMaxY() - 30, getString("scene.chip.segment"),
                easeOut(seg(t, 0.5, 0.8)) * (1 - seg(t, back, back + 0.3)), this.p.brand);
        drawChip(scene, canvas.getCenterX() - 30, canvas.getMaxY() - 30, getString("scene.chip.automatic"),
                easeOut(seg(t, back + 0.3, back + 0.6)), this.p.brand);
        double startMiddleY = (automaticY1 + y2) / 2;
        double secondGrabX = (first.getMaxX() + movedX) / 2;
        double finalMiddleY = (movedY1 + y2) / 2;
        double[][] path =
        {
                { 0, 540, 270 }, { 0.6, 540, 270 }, { 1.3, automaticX + 2, startMiddleY + 4 },
                { 1.45, automaticX + 2, startMiddleY + 4 }, { 2.95, movedX + 2, startMiddleY + 4 },
                { 3.2, movedX + 2, startMiddleY + 4 }, { 3.7, secondGrabX + 2, automaticY1 + 3 },
                { 3.85, secondGrabX + 2, automaticY1 + 3 }, { 4.85, secondGrabX + 2, movedY1 + 3 },
                { 5.6, secondGrabX + 2, movedY1 + 3 }, { 6.4, movedX + 26, finalMiddleY + 15 },
                { 6.8, movedX + 26, finalMiddleY + 15 }, { 7.8, 540, 270 }
        };
        boolean isPressed = (t > press1 && t < release1) || (t > press2 && t < release2) || isPressed(t, back);
        drawCursor(scene, path(t, path), isPressed, t - lastClick(t, press1, release1, press2, release2, back));
        scene.dispose();
    }

    private static double mixValue(double from, double to, double ratio)
    {
        return from + (to - from) * ratio;
    }

    /**
     * Step 6: the common elements, the same in every diagram: a grouping area drawn by a drag, a free text turned by its round
     * handle, a marker stroke
     */
    private void drawCommonToolsScene(Graphics2D g, double time)
    {
        double loop = 10.6;
        double t = time % loop;
        Graphics2D scene = alpha(g, loopAlpha(t, loop, time));
        double zoneTool = 1.2;
        double zonePress = 1.55;
        double zoneRelease = 2.6;
        double textTool = 3.6;
        double textClick = 4.15;
        double turnPress = 5.0;
        double turnRelease = 5.9;
        double markerTool = 6.9;
        double markerStart = 7.3;
        double markerEnd = 8.2;
        int activeTool = t > zoneTool && t < zoneRelease ? TOOL_ZONE
                : t > textTool && t < textClick + 0.1 ? TOOL_TEXT : t > markerTool && t < markerEnd ? TOOL_MARKER : -1;
        drawWindow(scene, getString("scene.window.diagram"));
        drawSideBar(scene, CANVAS_Y, REGION_COMMON, seg(t, 0.2, 0.5), activeTool);
        Rectangle2D canvas = getCanvas();
        drawGrid(scene, canvas);
        Rectangle2D zone = new Rectangle2D.Double(236, 78, 318, 112);
        Rectangle2D first = new Rectangle2D.Double(258, 118, 96, 50);
        Rectangle2D second = new Rectangle2D.Double(436, 118, 96, 50);
        double zoneAppear = seg(t, zoneRelease, zoneRelease + 0.25);
        if (zoneAppear > 0)
        {
            Graphics2D z = alpha(scene, zoneAppear);
            drawZone(z, zone, getString("scene.name.team"));
            z.dispose();
        }
        drawTask(scene, first.getX(), first.getY(), first.getWidth(), first.getHeight(), getString("scene.name.receive"), false);
        drawTask(scene, second.getX(), second.getY(), second.getWidth(), second.getHeight(), getString("scene.name.validate"),
                false);
        drawFlow(scene, new double[][]
        {
                { first.getMaxX(), first.getCenterY() }, { second.getX(), first.getCenterY() }
        }, true);
        // Marker stroke under the name of the second task, drawn with the cursor
        double markerProgress = seg(t, markerStart, markerEnd);
        double markerY = second.getCenterY() + 9;
        Path2D stroke = new Path2D.Double();
        double lastX = second.getX() + 10;
        double lastY = markerY;
        int steps = 24;
        for (int i = 0; i <= steps * markerProgress; i++)
        {
            double f = i / (double) steps;
            lastX = second.getX() + 10 + f * (second.getWidth() - 20);
            lastY = markerY + Math.sin(f * Math.PI * 2) * 1.5;
            if (i == 0)
            {
                stroke.moveTo(lastX, lastY);
            }
            else
            {
                stroke.lineTo(lastX, lastY);
            }
        }
        if (markerProgress > 0)
        {
            drawMarkerStroke(scene, stroke);
        }
        // Free text, turned by its handle
        Point2D textCenter = new Point2D.Double(330, 232);
        double textAppear = seg(t, textClick, textClick + 0.15);
        double angle = -15 * easeInOut(seg(t, turnPress + 0.1, turnRelease - 0.1));
        Point2D turnHandle = new Point2D.Double(textCenter.getX(), textCenter.getY() - 26);
        if (textAppear > 0)
        {
            Graphics2D text = alpha(scene, textAppear);
            text.rotate(Math.toRadians(angle), textCenter.getX(), textCenter.getY());
            drawFreeText(text, textCenter);
            if (t < turnRelease + 1.0)
            {
                // Turn handle: a round arrow on a white disc, tied by a thin dashed line
                text.setColor(this.p.accent);
                text.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1, new float[]
                {
                        2f, 2f
                }, 0));
                text.draw(new Line2D.Double(textCenter.getX(), textCenter.getY() - 10, turnHandle.getX(), turnHandle.getY() + 7));
                drawTurnHandle(text, turnHandle.getX(), turnHandle.getY());
            }
            text.dispose();
        }
        if (t > turnPress && t < turnRelease + 0.4)
        {
            drawAnglePill(scene, textCenter.getX() + 42, textCenter.getY() - 40, (int) Math.round(angle / 15) * 15);
        }
        Point2D turnedHandle = rotate(turnHandle, textCenter, angle);
        drawChip(scene, 455, canvas.getMaxY() - 30, getString("scene.chip.zone"),
                easeOut(seg(t, zoneRelease, zoneRelease + 0.3)) * (1 - seg(t, textTool - 0.2, textTool)), this.p.common);
        drawChip(scene, 470, canvas.getMaxY() - 30, getString("scene.chip.freetext"),
                easeOut(seg(t, textClick + 0.2, textClick + 0.5)) * (1 - seg(t, markerTool - 0.2, markerTool)), this.p.common);
        drawChip(scene, 455, canvas.getMaxY() - 30, getString("scene.chip.marker"),
                easeOut(seg(t, markerStart, markerStart + 0.3)), this.p.common);
        Point2D zoneIcon = getToolCenter(TOOL_ZONE);
        Point2D textIcon = getToolCenter(TOOL_TEXT);
        Point2D markerIcon = getToolCenter(TOOL_MARKER);
        double[][] path =
        {
                { 0, 540, 270 }, { 0.5, 540, 270 }, { 1.1, zoneIcon.getX(), zoneIcon.getY() },
                { 1.25, zoneIcon.getX(), zoneIcon.getY() }, { 1.5, zone.getX(), zone.getY() }, { 1.6, zone.getX(), zone.getY() },
                { 2.55, zone.getMaxX(), zone.getMaxY() }, { 2.9, zone.getMaxX(), zone.getMaxY() },
                { 3.5, textIcon.getX(), textIcon.getY() }, { 3.7, textIcon.getX(), textIcon.getY() },
                { 4.1, textCenter.getX(), textCenter.getY() }, { 4.4, textCenter.getX(), textCenter.getY() },
                { 4.95, turnHandle.getX() + 1, turnHandle.getY() + 1 }, { 5.05, turnHandle.getX() + 1, turnHandle.getY() + 1 },
                { 5.9, turnedHandle.getX() + 1, turnedHandle.getY() + 1 },
                { 6.3, turnedHandle.getX() + 1, turnedHandle.getY() + 1 }, { 6.8, markerIcon.getX(), markerIcon.getY() },
                { 6.95, markerIcon.getX(), markerIcon.getY() }, { 7.25, second.getX() + 10, markerY },
                { 7.3, second.getX() + 10, markerY }
        };
        Point2D cursor;
        if (t >= markerStart && t <= markerEnd + 0.3)
        {
            cursor = new Point2D.Double(lastX, lastY);
        }
        else if (t > markerEnd + 0.3)
        {
            cursor = path(t - markerEnd - 0.3, new double[][]
            {
                    { 0, lastX, lastY }, { 1.0, 540, 270 }
            });
        }
        else
        {
            cursor = path(t, path);
        }
        if (t > zonePress && t < zoneRelease)
        {
            scene.setColor(this.p.common);
            scene.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1, new float[]
            {
                    5f, 4f
            }, 0));
            scene.draw(new Rectangle2D.Double(zone.getX(), zone.getY(), Math.max(1, cursor.getX() - zone.getX()),
                    Math.max(1, cursor.getY() - zone.getY())));
        }
        boolean isPressed = isPressed(t, zoneTool) || (t > zonePress && t < zoneRelease) || isPressed(t, textTool)
                || isPressed(t, textClick) || (t > turnPress && t < turnRelease) || isPressed(t, markerTool)
                || (t > markerStart && t < markerEnd);
        drawCursor(scene, cursor, isPressed, t - lastClick(t, zoneTool, zonePress, textTool, textClick, turnPress, markerTool,
                markerStart));
        scene.dispose();
    }

    /**
     * Step 7: the common links, the same in every diagram: from a note, only they are offered, and they tie anything
     */
    private void drawCommonLinksScene(Graphics2D g, double time)
    {
        double loop = 8.4;
        double t = time % loop;
        Graphics2D scene = alpha(g, loopAlpha(t, loop, time));
        drawWindow(scene, getString("scene.window.diagram"));
        double press = 1.35;
        double release = 2.5;
        double choose = 3.4;
        drawSideBar(scene, CANVAS_Y, REGION_COMMON_LINKS, seg(t, 0.2, 0.5), -1);
        Rectangle2D canvas = getCanvas();
        drawGrid(scene, canvas);
        Rectangle2D zone = new Rectangle2D.Double(236, 78, 318, 112);
        Rectangle2D first = new Rectangle2D.Double(258, 118, 96, 50);
        Rectangle2D second = new Rectangle2D.Double(436, 118, 96, 50);
        Rectangle2D note = new Rectangle2D.Double(438, 216, 92, 42);
        drawZone(scene, zone, getString("scene.name.team"));
        drawTask(scene, first.getX(), first.getY(), first.getWidth(), first.getHeight(), getString("scene.name.receive"), false);
        drawTask(scene, second.getX(), second.getY(), second.getWidth(), second.getHeight(), getString("scene.name.validate"),
                false);
        drawFlow(scene, new double[][]
        {
                { first.getMaxX(), first.getCenterY() }, { second.getX(), first.getCenterY() }
        }, true);
        double linked = easeOut(seg(t, choose + 0.05, choose + 0.35));
        if (linked > 0)
        {
            double fromY = note.getY();
            double toY = second.getMaxY();
            drawDottedLine(scene, second.getCenterX(), fromY, second.getCenterX(), fromY + (toY - fromY) * linked);
        }
        drawNote(scene, note.getX(), note.getY(), note.getWidth(), note.getHeight(), getString("scene.name.delay"));
        double selected = easeBack(seg(t, 0.3, 0.6)) * (1 - seg(t, release, release + 0.15));
        Point2D handle = drawSelectedButtons(scene, note, selected, isPressed(t, press));
        if (t > 2.1 && t < release)
        {
            drawTargetOutline(scene, second, this.p.common);
        }
        // Released on the task: from a note, only the common links are offered
        double popupWidth = 8 + 5 * 28;
        double popupLeft = second.getCenterX() - popupWidth / 2 - 40;
        double popupTop = second.getMaxY() + 8;
        double popup = easeBack(seg(t, release, release + 0.3)) * (1 - seg(t, choose + 0.05, choose + 0.25));
        if (popup > 0)
        {
            int[] tools =
            {
                    TOOL_LINE, TOOL_ARROW, TOOL_DOUBLE, TOOL_DOTTED, TOOL_BENT
            };
            drawToolPopup(scene, popupLeft, popupTop, tools, t > choose - 0.5 ? 3 : -1, popup, true);
        }
        drawChip(scene, 322, canvas.getMaxY() - 30, getString("scene.chip.commonlinks"),
                easeOut(seg(t, choose + 0.3, choose + 0.6)), this.p.common);
        double chooseX = popupLeft + 4 + 3 * 28 + 14;
        double chooseY = popupTop + 17;
        double[][] path =
        {
                { 0, 560, 270 }, { 0.5, 560, 270 }, { 1.2, handle.getX() + 2, handle.getY() + 2 },
                { 1.4, handle.getX() + 2, handle.getY() + 2 }, { 2.4, second.getCenterX() + 4, second.getCenterY() + 4 },
                { 2.9, second.getCenterX() + 4, second.getCenterY() + 4 }, { 3.3, chooseX, chooseY }, { 3.7, chooseX, chooseY },
                { 4.6, 560, 270 }
        };
        Point2D cursor = path(t, path);
        if (t > press && t < release)
        {
            drawLinkBeingDrawn(scene, handle, cursor, this.p.common, t);
        }
        drawCursor(scene, cursor, (t > press && t < release) || isPressed(t, choose), t - lastClick(t, press, release, choose));
        scene.dispose();
    }

    /**
     * Step 9: saved by itself, then the diagram file, an HTML page, opened in a browser with its viewer, without Violet
     */
    private void drawSaveScene(Graphics2D g, double time)
    {
        double loop = 10.4;
        double t = time % loop;
        Graphics2D scene = alpha(g, loopAlpha(t, loop, time));
        double editorEnd = 3.9;
        Rectangle2D canvas = new Rectangle2D.Double(WINDOW_X + 1, CANVAS_Y, WINDOW_WIDTH - 2, WINDOW_Y + WINDOW_HEIGHT - 1
                - CANVAS_Y);
        double y = 170;
        if (t < editorEnd + 0.4)
        {
            // In the editor: a task is moved, the diagram is saved by itself
            Graphics2D e = alpha(scene, 1 - seg(t, editorEnd, editorEnd + 0.4));
            drawWindow(e, getString("scene.window.diagram"));
            drawGrid(e, canvas);
            double press = 0.7;
            double release = 1.5;
            double taskX = 260 + 40 * easeInOut(seg(t, press + 0.05, release));
            Rectangle2D task = new Rectangle2D.Double(taskX, y - 25, 96, 50);
            drawFlow(e, new double[][]
            {
                    { 150 + EVENT_RADIUS, y }, { task.getX(), y }
            }, true);
            drawFlow(e, new double[][]
            {
                    { task.getMaxX(), y }, { 500 - EVENT_RADIUS, y }
            }, true);
            drawStartEvent(e, 150, y);
            drawTask(e, task.getX(), task.getY(), task.getWidth(), task.getHeight(), getString("scene.name.receive"), false);
            drawEndEvent(e, 500, y);
            drawChip(e, canvas.getCenterX(), canvas.getY() + 14, getString("scene.chip.saved"), easeOut(seg(t, 2.0, 2.3)),
                    this.p.common);
            double[][] path =
            {
                    { 0, 540, 270 }, { 0.6, 308, y + 4 }, { 0.7, 308, y + 4 }, { 1.5, 348, y + 4 }, { 2.5, 348, y + 4 },
                    { 3.6, 540, 270 }
            };
            drawCursor(e, path(t, path), t > press && t < release, t - lastClick(t, press));
            e.dispose();
            scene.dispose();
            return;
        }
        // The file, then the browser showing it with its viewer
        double appear = seg(t, editorEnd + 0.4, editorEnd + 0.8);
        Graphics2D b = alpha(scene, appear);
        double press = 5.1;
        double drop = 6.1;
        Rectangle2D browser = new Rectangle2D.Double(204, 40, 380, 236);
        drawShadow(b, browser.getX(), browser.getY(), browser.getWidth(), browser.getHeight(), 14);
        b.setColor(this.p.card);
        b.fill(new RoundRectangle2D.Double(browser.getX(), browser.getY(), browser.getWidth(), browser.getHeight(), 14, 14));
        b.setColor(this.p.cardBorder);
        b.setStroke(new BasicStroke(1f));
        b.draw(new RoundRectangle2D.Double(browser.getX(), browser.getY(), browser.getWidth(), browser.getHeight(), 14, 14));
        b.setColor(this.p.separator);
        for (int i = 0; i < 3; i++)
        {
            b.fill(new Ellipse2D.Double(browser.getX() + 10 + i * 11, browser.getY() + 9, 6, 6));
        }
        RoundRectangle2D address = new RoundRectangle2D.Double(browser.getX() + 48, browser.getY() + 5, browser.getWidth() - 60,
                15, 15, 15);
        b.setColor(this.p.canvas);
        b.fill(address);
        b.setColor(this.p.cardBorder);
        b.draw(address);
        b.setColor(this.p.textMuted);
        if (t > drop)
        {
            drawFittedString(b, getString("scene.file.name"), address.getX() + 10, address.getY() + 11,
                    getBaseFont().deriveFont(Font.PLAIN, 8.5f), address.getWidth() - 20);
        }
        b.setColor(this.p.separator);
        b.fill(new Rectangle2D.Double(browser.getX(), browser.getY() + 25, browser.getWidth(), 1));
        Rectangle2D page = new Rectangle2D.Double(browser.getX() + 1, browser.getY() + 26, browser.getWidth() - 2,
                browser.getHeight() - 27);
        drawGrid(b, page);
        double viewer = seg(t, drop, drop + 0.3);
        if (viewer > 0)
        {
            Graphics2D v = alpha(b, viewer);
            drawViewer(v, page);
            v.dispose();
        }
        else if (t > press)
        {
            drawTargetOutline(b, new Rectangle2D.Double(page.getX() + 8, page.getY() + 8, page.getWidth() - 16,
                    page.getHeight() - 16), this.p.common);
        }
        // The file, picked up and dropped into the browser
        double[][] path =
        {
                { 0, 560, 270 }, { editorEnd + 0.6, 560, 270 }, { 4.95, 112, 158 }, { press + 0.05, 112, 158 },
                { drop - 0.05, 396, 168 }, { drop + 0.6, 396, 168 }, { 7.6, 560, 270 }
        };
        Point2D cursor = path(t, path);
        if (t < press)
        {
            drawFileIcon(b, 112, 150);
        }
        else if (t < drop)
        {
            Graphics2D ghost = alpha(b, 0.7);
            drawFileIcon(ghost, cursor.getX(), cursor.getY() - 8);
            ghost.dispose();
        }
        drawChip(b, browser.getCenterX(), browser.getMaxY() - 26, getString("scene.chip.viewer"),
                easeOut(seg(t, drop + 0.3, drop + 0.6)), this.p.brand);
        drawCursor(b, cursor, t > press && t < drop, t - lastClick(t, press, drop));
        b.dispose();
        scene.dispose();
    }

    /**
     * The icon of a diagram file, with its name below
     */
    private void drawFileIcon(Graphics2D g, double cx, double cy)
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
        icon.fill(MainFrame.createFlower());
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

    /**
     * The viewer of a saved diagram, as it shows in a browser: its floating bar, the diagram, the credit at the bottom
     */
    private void drawViewer(Graphics2D g, Rectangle2D page)
    {
        double y = page.getCenterY() + 8;
        double startX = page.getX() + 70;
        Rectangle2D task = new Rectangle2D.Double(page.getX() + 104, y - 22, 86, 44);
        double gatewayX = page.getX() + 240;
        double endX = page.getX() + 300;
        drawFlow(g, new double[][]
        {
                { startX + 11, y }, { task.getX(), y }
        }, true);
        drawFlow(g, new double[][]
        {
                { task.getMaxX(), y }, { gatewayX - 15, y }
        }, true);
        drawFlow(g, new double[][]
        {
                { gatewayX + 15, y }, { endX - 11, y }
        }, true);
        drawEventShape(g, startX, y, 11, 1.2f);
        drawTask(g, task.getX(), task.getY(), task.getWidth(), task.getHeight(), getString("scene.name.receive"), false);
        drawGatewayShape(g, gatewayX, y, 15);
        drawEventShape(g, endX, y, 11, 2.8f);
        // Floating bar
        Font name = getBaseFont().deriveFont(Font.BOLD, 9f);
        Font small = getBaseFont().deriveFont(Font.BOLD, 8f);
        FontMetrics nameMetrics = g.getFontMetrics(name);
        FontMetrics smallMetrics = g.getFontMetrics(small);
        String title = getString("scene.window.diagram");
        String get = "Get Violet. It's free!";
        String edit = "Edit online";
        double getWidth = smallMetrics.stringWidth(get) + 14;
        double editWidth = smallMetrics.stringWidth(edit) + 14;
        double chipWidth = smallMetrics.stringWidth("BPMN") + 10;
        double barWidth = 10 + 16 + 6 + nameMetrics.stringWidth(title) + 6 + chipWidth + 10 + getWidth + 5 + editWidth + 6;
        double barX = page.getCenterX() - barWidth / 2;
        double barY = page.getY() + 10;
        RoundRectangle2D bar = new RoundRectangle2D.Double(barX, barY, barWidth, 26, 26, 26);
        drawShadow(g, barX, barY, barWidth, 26, 26);
        g.setColor(this.p.card);
        g.fill(bar);
        g.setColor(this.p.cardBorder);
        g.draw(bar);
        double x = barX + 10;
        g.setColor(this.p.brand);
        g.fill(new RoundRectangle2D.Double(x, barY + 5, 16, 16, 7, 7));
        Graphics2D icon = (Graphics2D) g.create();
        icon.translate(x + 2, barY + 7);
        icon.scale(12 / 24.0, 12 / 24.0);
        icon.setColor(Color.WHITE);
        icon.fill(MainFrame.createFlower());
        icon.dispose();
        x += 22;
        g.setFont(name);
        g.setColor(this.p.text);
        g.drawString(title, (float) x, (float) (barY + 16.5));
        x += nameMetrics.stringWidth(title) + 6;
        g.setColor(this.p.textMuted);
        g.draw(new RoundRectangle2D.Double(x, barY + 6, chipWidth, 14, 14, 14));
        g.setFont(small);
        g.drawString("BPMN", (float) (x + 5), (float) (barY + 16));
        x += chipWidth + 10;
        g.setColor(this.p.isDark ? new Color(0xEEEBFA) : new Color(0x1F1B2E));
        g.fill(new RoundRectangle2D.Double(x, barY + 4, getWidth, 18, 18, 18));
        g.setColor(this.p.isDark ? new Color(0x1F1B2E) : Color.WHITE);
        g.drawString(get, (float) (x + 7), (float) (barY + 16));
        x += getWidth + 5;
        g.setColor(this.p.brand);
        g.fill(new RoundRectangle2D.Double(x, barY + 4, editWidth, 18, 18, 18));
        g.setColor(Color.WHITE);
        g.drawString(edit, (float) (x + 7), (float) (barY + 16));
        // Credit
        String credit = "This diagram was made with ";
        String product = "Violet UML Editor";
        Font creditFont = getBaseFont().deriveFont(Font.PLAIN, 7.5f);
        FontMetrics creditMetrics = g.getFontMetrics(creditFont);
        double creditWidth = creditMetrics.stringWidth(credit + product);
        double creditX = page.getCenterX() - creditWidth / 2;
        double creditY = page.getMaxY() - 50;
        g.setFont(creditFont);
        g.setColor(this.p.textMuted);
        g.drawString(credit, (float) creditX, (float) creditY);
        g.setColor(this.p.accent);
        g.drawString(product, (float) (creditX + creditMetrics.stringWidth(credit)), (float) creditY);
    }

    /**
     * End: a finished process, with the diagram's own elements and links and the common tools, still
     */
    private void drawFinishScene(Graphics2D g)
    {
        double x = 104;
        double y = 40;
        double w = 432;
        double h = 236;
        drawShadow(g, x, y, w, h, 14);
        drawWindowFrame(g, x, y, w, h, getString("scene.window.diagram"));
        drawGrid(g, new Rectangle2D.Double(x + 1, y + 23, w - 2, h - 24));
        drawZone(g, new Rectangle2D.Double(122, 76, 396, 112), getString("scene.name.team"));
        double rowY = 142;
        Rectangle2D task = new Rectangle2D.Double(186, 117, 96, 50);
        Rectangle2D shipTask = new Rectangle2D.Double(396, 117, 96, 50);
        double gatewayX = 340;
        drawFlow(g, new double[][]
        {
                { 148 + EVENT_RADIUS, rowY }, { task.getX(), rowY }
        }, true);
        drawFlow(g, new double[][]
        {
                { task.getMaxX(), rowY }, { gatewayX - GATEWAY_RADIUS, rowY }
        }, true);
        drawFlow(g, new double[][]
        {
                { gatewayX + GATEWAY_RADIUS, rowY }, { shipTask.getX(), rowY }
        }, true);
        drawStartEvent(g, 148, rowY);
        drawTask(g, task.getX(), task.getY(), task.getWidth(), task.getHeight(), getString("scene.name.receive"), false);
        Path2D stroke = new Path2D.Double();
        stroke.moveTo(task.getX() + 12, rowY + 9);
        stroke.lineTo(task.getMaxX() - 12, rowY + 9);
        drawMarkerStroke(g, stroke);
        drawGateway(g, gatewayX, rowY);
        drawTask(g, shipTask.getX(), shipTask.getY(), shipTask.getWidth(), shipTask.getHeight(), getString("scene.name.ship"),
                false);
        Rectangle2D note = new Rectangle2D.Double(398, 214, 92, 42);
        drawDottedLine(g, shipTask.getCenterX(), note.getY(), shipTask.getCenterX(), shipTask.getMaxY());
        drawNote(g, note.getX(), note.getY(), note.getWidth(), note.getHeight(), getString("scene.name.delay"));
        Graphics2D text = (Graphics2D) g.create();
        Point2D center = new Point2D.Double(230, 228);
        text.rotate(Math.toRadians(-15), center.getX(), center.getY());
        drawFreeText(text, center);
        text.dispose();
    }

    private void drawLogo(Graphics2D g, double cx, double cy, double size)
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
        l.fill(MainFrame.createFlower());
        l.dispose();
    }

    // ------------------------------------------------------------------ Window and side bar

    private void drawWindow(Graphics2D g, String title)
    {
        drawShadow(g, WINDOW_X, WINDOW_Y, WINDOW_WIDTH, WINDOW_HEIGHT, 14);
        drawWindowFrame(g, WINDOW_X, WINDOW_Y, WINDOW_WIDTH, WINDOW_HEIGHT, title);
    }

    private void drawWindowFrame(Graphics2D g, double x, double y, double w, double h, String title)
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
        icon.fill(MainFrame.createFlower());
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

    private Rectangle2D getCanvas()
    {
        return new Rectangle2D.Double(CANVAS_X, CANVAS_Y, WINDOW_X + WINDOW_WIDTH - 1 - CANVAS_X,
                WINDOW_Y + WINDOW_HEIGHT - 1 - CANVAS_Y);
    }

    /**
     * The side bar as in the application: the common tools on top (elements, then links), then the section of the diagram
     * (its elements, then its links). One of these parts may be highlighted, and one tool shown as chosen.
     */
    private void drawSideBar(Graphics2D g, double top, int region, double highlight, int activeTool)
    {
        double bottom = WINDOW_Y + WINDOW_HEIGHT - 1;
        g.setColor(GettingStartedPalette.alpha(this.p.tileHover, 0.55));
        g.fill(new Rectangle2D.Double(SIDE_BAR_X, top, SIDE_BAR_WIDTH, bottom - top));
        g.setColor(this.p.separator);
        g.fill(new Rectangle2D.Double(SIDE_BAR_X + SIDE_BAR_WIDTH, top, 1, bottom - top));
        boolean isCommon = region == REGION_COMMON || region == REGION_COMMON_LINKS;
        boolean isDiagram = region == REGION_DIAGRAM || region == REGION_DIAGRAM_LINKS;
        if (region != REGION_NONE && highlight > 0)
        {
            Rectangle2D area = getRegion(region, top);
            Color color = isCommon ? this.p.common : this.p.accent;
            Graphics2D h = alpha(g, highlight);
            h.setColor(GettingStartedPalette.alpha(color, 0.12));
            h.fill(new RoundRectangle2D.Double(area.getX(), area.getY(), area.getWidth(), area.getHeight(), 10, 10));
            h.setColor(color);
            h.setStroke(new BasicStroke(1.6f));
            h.draw(new RoundRectangle2D.Double(area.getX(), area.getY(), area.getWidth(), area.getHeight(), 10, 10));
            h.dispose();
        }
        Font header = getBaseFont().deriveFont(Font.BOLD, 8.5f);
        g.setColor(isCommon ? GettingStartedPalette.mix(this.p.textMuted, this.p.common, highlight) : this.p.textMuted);
        drawFittedString(g, getString("scene.sidebar.common").toUpperCase(), SIDE_BAR_X + 10, top + 13, header,
                SIDE_BAR_WIDTH - 16);
        g.setColor(isDiagram ? GettingStartedPalette.mix(this.p.textMuted, this.p.accent, highlight) : this.p.textMuted);
        drawFittedString(g, getString("scene.menu.processdiagram").toUpperCase(), SIDE_BAR_X + 10, top + 106, header,
                SIDE_BAR_WIDTH - 16);
        for (int aTool = 0; aTool < TOOL_COUNT; aTool++)
        {
            Rectangle2D cell = getToolCell(aTool, top);
            boolean isActive = aTool == activeTool;
            boolean isTile = aTool >= TOOL_START && aTool <= TOOL_POOL;
            RoundRectangle2D shape = new RoundRectangle2D.Double(cell.getX(), cell.getY(), cell.getWidth(), cell.getHeight(), 8,
                    8);
            if (isActive || isTile)
            {
                g.setColor(isActive ? this.p.tileHover : this.p.card);
                g.fill(shape);
                g.setColor(isActive ? this.p.accent : this.p.cardBorder);
                g.setStroke(new BasicStroke(isActive ? 1.4f : 1f));
                g.draw(shape);
            }
            double iconY = isTile ? cell.getY() + 13 : cell.getCenterY();
            Graphics2D icon = (Graphics2D) g.create();
            icon.translate(cell.getCenterX(), iconY);
            drawToolIcon(icon, aTool);
            icon.dispose();
            if (isTile)
            {
                drawCenteredText(g, getString(TOOL_KEYS[aTool]), cell.getCenterX(), cell.getMaxY() - 5,
                        getBaseFont().deriveFont(Font.PLAIN, 7.5f), isActive ? this.p.accent : this.p.textMuted,
                        cell.getWidth() - 4);
            }
        }
    }

    private Rectangle2D getRegion(int region, double top)
    {
        switch (region)
        {
        case REGION_COMMON:
            return new Rectangle2D.Double(SIDE_BAR_X + 4, top + 2, SIDE_BAR_WIDTH - 8, 91);
        case REGION_COMMON_LINKS:
            return new Rectangle2D.Double(SIDE_BAR_X + 5, top + 66, SIDE_BAR_WIDTH - 10, 27);
        case REGION_DIAGRAM:
            return new Rectangle2D.Double(SIDE_BAR_X + 4, top + 95, SIDE_BAR_WIDTH - 8, 116);
        default:
            return new Rectangle2D.Double(SIDE_BAR_X + 4, top + 184, SIDE_BAR_WIDTH - 8, 27);
        }
    }

    private Rectangle2D getToolCell(int tool, double top)
    {
        if (tool <= TOOL_LINE_NODE)
        {
            return new Rectangle2D.Double(SIDE_BAR_X + 9 + (tool % 5) * 27, top + 19 + (tool / 5) * 23, 24, 21);
        }
        if (tool <= TOOL_BENT)
        {
            return new Rectangle2D.Double(SIDE_BAR_X + 9 + (tool - TOOL_LINE) * 27, top + 69, 24, 21);
        }
        if (tool <= TOOL_POOL)
        {
            int index = tool - TOOL_START;
            return new Rectangle2D.Double(SIDE_BAR_X + 7 + (index % 3) * 46, top + 111 + (index / 3) * 37, 44, 34);
        }
        return new Rectangle2D.Double(SIDE_BAR_X + 7 + (tool - TOOL_SEQUENCE) * 46, top + 187, 44, 22);
    }

    private Point2D getToolCenter(int tool)
    {
        Rectangle2D cell = getToolCell(tool, CANVAS_Y);
        return new Point2D.Double(cell.getCenterX(), cell.getCenterY());
    }

    /**
     * Small icon of a tool, centered on (0, 0), about 20 x 16
     */
    private void drawToolIcon(Graphics2D g, int tool)
    {
        Color line = this.p.elementBorder;
        g.setColor(line);
        g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (tool)
        {
        case TOOL_SELECT:
        {
            Path2D pointer = new Path2D.Double();
            pointer.moveTo(-3, -6);
            pointer.lineTo(-3, 5);
            pointer.lineTo(0, 2.5);
            pointer.lineTo(2, 6.5);
            pointer.lineTo(3.5, 5.8);
            pointer.lineTo(1.6, 1.8);
            pointer.lineTo(5, 1.8);
            pointer.closePath();
            g.draw(pointer);
            break;
        }
        case TOOL_LASSO:
            dashedRectangle(g, -7, -5, 14, 10);
            break;
        case TOOL_NAVIGATE:
            g.draw(new Line2D.Double(-6, 0, 6, 0));
            g.draw(new Line2D.Double(0, -6, 0, 6));
            arrowV(g, 6, 0, 0, 2.5);
            arrowV(g, -6, 0, Math.PI, 2.5);
            arrowV(g, 0, 6, Math.PI / 2, 2.5);
            arrowV(g, 0, -6, -Math.PI / 2, 2.5);
            break;
        case TOOL_NOTE:
            drawNote(g, -6, -7, 12, 14, null);
            break;
        case TOOL_TEXT:
            g.setFont(getBaseFont().deriveFont(Font.BOLD, 12f));
            g.drawString("T", -3.5f, 4.5f);
            break;
        case TOOL_IMAGE:
        {
            g.draw(new RoundRectangle2D.Double(-7, -5, 14, 10, 3, 3));
            Path2D mountain = new Path2D.Double();
            mountain.moveTo(-5, 3);
            mountain.lineTo(-1, -1);
            mountain.lineTo(2, 2);
            mountain.lineTo(4, 0);
            mountain.lineTo(6, 3);
            g.draw(mountain);
            break;
        }
        case TOOL_ZONE:
            g.setColor(GettingStartedPalette.alpha(this.p.common, 0.2));
            g.fill(new RoundRectangle2D.Double(-8, -6, 16, 12, 4, 4));
            g.setColor(line);
            g.draw(new RoundRectangle2D.Double(-8, -6, 16, 12, 4, 4));
            g.draw(new Line2D.Double(-4, -3, 4, -3));
            break;
        case TOOL_MARKER:
            g.setColor(new Color(255, 200, 0, 190));
            g.setStroke(new BasicStroke(4.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(-6, 4, 6, -4));
            break;
        case TOOL_LINE_NODE:
            g.draw(new Line2D.Double(-6, 5, 6, -5));
            g.fill(new Ellipse2D.Double(-7.5, 3.5, 3, 3));
            g.fill(new Ellipse2D.Double(4.5, -6.5, 3, 3));
            break;
        case TOOL_LINE:
            g.draw(new Line2D.Double(-8, 0, 8, 0));
            break;
        case TOOL_ARROW:
            g.draw(new Line2D.Double(-8, 0, 8, 0));
            arrowV(g, 8, 0, 0, 4);
            break;
        case TOOL_DOUBLE:
            g.draw(new Line2D.Double(-8, 0, 8, 0));
            arrowV(g, 8, 0, 0, 4);
            arrowV(g, -8, 0, Math.PI, 4);
            break;
        case TOOL_DOTTED:
            g.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[]
            {
                    1f, 3f
            }, 0));
            g.draw(new Line2D.Double(-8, 0, 8, 0));
            break;
        case TOOL_BENT:
        {
            Path2D bent = new Path2D.Double();
            bent.moveTo(-8, -4);
            bent.lineTo(-1, -4);
            bent.quadTo(2, -4, 2, -1);
            bent.lineTo(2, 4);
            bent.lineTo(8, 4);
            g.draw(bent);
            arrowV(g, 8, 4, 0, 3.5);
            break;
        }
        case TOOL_START:
            drawEventShape(g, 0, 0, 8, 1.2f);
            break;
        case TOOL_TASK:
            g.setColor(this.p.elementFill);
            g.fill(new RoundRectangle2D.Double(-11, -7, 22, 14, 6, 6));
            g.setColor(line);
            g.draw(new RoundRectangle2D.Double(-11, -7, 22, 14, 6, 6));
            break;
        case TOOL_GATEWAY:
            drawGatewayShape(g, 0, 0, 9);
            break;
        case TOOL_END:
            drawEventShape(g, 0, 0, 8, 2.6f);
            break;
        case TOOL_POOL:
            g.setColor(this.p.elementFill);
            g.fill(new Rectangle2D.Double(-12, -7, 24, 14));
            g.setColor(line);
            g.draw(new Rectangle2D.Double(-12, -7, 24, 14));
            g.draw(new Line2D.Double(-8, -7, -8, 7));
            break;
        case TOOL_SEQUENCE:
            drawFlow(g, new double[][]
            {
                    { -12, 0 }, { 12, 0 }
            }, true);
            break;
        default:
        {
            Graphics2D d = (Graphics2D) g.create();
            d.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1, new float[]
            {
                    3f, 2f
            }, 0));
            d.draw(new Line2D.Double(-9, 0, 8, 0));
            d.dispose();
            g.setColor(this.p.elementFill);
            g.fill(new Ellipse2D.Double(-13, -2.5, 5, 5));
            g.setColor(line);
            g.draw(new Ellipse2D.Double(-13, -2.5, 5, 5));
            drawArrowHead(g, 13, 0, 0, 6, false);
            break;
        }
        }
    }

    private void drawToolPopup(Graphics2D g, double x, double y, int[] tools, int hovered, double scale, boolean isCommon)
    {
        double width = 8 + tools.length * 28;
        double height = 34;
        Graphics2D c = scaled(g, x + width / 2, y + height / 2, scale);
        drawShadow(c, x, y, width, height, 10);
        c.setColor(this.p.card);
        c.fill(new RoundRectangle2D.Double(x, y, width, height, 10, 10));
        c.setColor(isCommon ? GettingStartedPalette.alpha(this.p.common, 0.8) : this.p.cardBorder);
        c.setStroke(new BasicStroke(1f));
        c.draw(new RoundRectangle2D.Double(x, y, width, height, 10, 10));
        for (int i = 0; i < tools.length; i++)
        {
            double cellX = x + 4 + i * 28;
            if (i == hovered)
            {
                c.setColor(this.p.tileHover);
                c.fill(new RoundRectangle2D.Double(cellX, y + 4, 28, height - 8, 7, 7));
            }
            Graphics2D icon = (Graphics2D) c.create();
            icon.translate(cellX + 14, y + height / 2);
            drawToolIcon(icon, tools[i]);
            icon.dispose();
        }
        c.dispose();
    }

    // ------------------------------------------------------------------ Diagram elements

    private void drawTask(Graphics2D g, double x, double y, double w, double h, String name, boolean isBold)
    {
        RoundRectangle2D box = new RoundRectangle2D.Double(x, y, w, h, 16, 16);
        g.setColor(GettingStartedPalette.alpha(this.p.shadow, 0.6));
        g.fill(new RoundRectangle2D.Double(x + 1, y + 3, w, h, 16, 16));
        g.setColor(this.p.elementFill);
        g.fill(box);
        g.setColor(this.p.elementBorder);
        g.setStroke(new BasicStroke(1.3f));
        g.draw(box);
        if (name == null || name.isEmpty())
        {
            return;
        }
        Font font = getBaseFont().deriveFont(isBold ? Font.BOLD : Font.PLAIN, 10.5f);
        FontMetrics metrics = g.getFontMetrics(font);
        List<String> lines = wrap(name, metrics, w - TASK_TEXT_MARGIN);
        double lineHeight = metrics.getHeight();
        double top = y + (h - lines.size() * lineHeight) / 2 + metrics.getAscent();
        g.setFont(font);
        g.setColor(this.p.text);
        for (int i = 0; i < lines.size(); i++)
        {
            String aLine = lines.get(i);
            g.drawString(aLine, (float) (x + (w - metrics.stringWidth(aLine)) / 2), (float) (top + i * lineHeight));
        }
    }

    private void drawTaskCaret(Graphics2D g, Rectangle2D task, String name, boolean isBold)
    {
        Font font = getBaseFont().deriveFont(isBold ? Font.BOLD : Font.PLAIN, 10.5f);
        FontMetrics metrics = g.getFontMetrics(font);
        List<String> lines = wrap(name, metrics, task.getWidth() - TASK_TEXT_MARGIN);
        double lineHeight = metrics.getHeight();
        double top = task.getY() + (task.getHeight() - lines.size() * lineHeight) / 2;
        String last = lines.get(lines.size() - 1);
        double caretX = task.getCenterX() + metrics.stringWidth(last) / 2.0 + 1.5;
        double caretTop = top + (lines.size() - 1) * lineHeight + 1;
        g.setColor(this.p.accent);
        g.setStroke(new BasicStroke(1.3f));
        g.draw(new Line2D.Double(caretX, caretTop, caretX, caretTop + lineHeight - 2));
    }

    /**
     * The tool bar floating above a text edited in place: bold, italic, underline, color, font
     */
    private void drawTextToolBar(Graphics2D g, double x, double y, boolean isBoldPressed)
    {
        double width = 124;
        double height = 26;
        drawShadow(g, x, y, width, height, 8);
        g.setColor(this.p.card);
        g.fill(new RoundRectangle2D.Double(x, y, width, height, 8, 8));
        g.setColor(this.p.cardBorder);
        g.setStroke(new BasicStroke(1f));
        g.draw(new RoundRectangle2D.Double(x, y, width, height, 8, 8));
        String[] labels =
        {
                "B", "I", "U", "A", "Aa"
        };
        for (int i = 0; i < labels.length; i++)
        {
            double cellX = x + 4 + i * 23;
            boolean isPressed = i == 0 && isBoldPressed;
            if (isPressed)
            {
                g.setColor(this.p.tileHover);
                g.fill(new RoundRectangle2D.Double(cellX, y + 3, 22, height - 6, 6, 6));
            }
            int style = i == 0 ? Font.BOLD : i == 1 ? Font.ITALIC : Font.PLAIN;
            drawCenteredText(g, labels[i], cellX + 11, y + 17.5, getBaseFont().deriveFont(style, 11f),
                    isPressed ? this.p.accent : this.p.text, 20);
            if (i == 2)
            {
                g.setColor(this.p.text);
                g.fill(new Rectangle2D.Double(cellX + 7, y + 19.5, 8, 0.9));
            }
            if (i == 3)
            {
                g.setColor(this.p.brand);
                g.fill(new Rectangle2D.Double(cellX + 6, y + 20, 10, 2));
            }
        }
    }

    private void drawFreeText(Graphics2D g, Point2D center)
    {
        g.setFont(getBaseFont().deriveFont(Font.BOLD, 13f));
        String label = getString("scene.name.check");
        FontMetrics metrics = g.getFontMetrics();
        g.setColor(this.p.text);
        g.drawString(label, (float) (center.getX() - metrics.stringWidth(label) / 2.0),
                (float) (center.getY() + metrics.getAscent() / 2.0 - 2));
    }

    private void drawMarkerStroke(Graphics2D g, Shape stroke)
    {
        g.setColor(new Color(255, 214, 0, this.p.isDark ? 90 : 120));
        g.setStroke(new BasicStroke(9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(stroke);
    }

    private void drawStartEvent(Graphics2D g, double cx, double cy)
    {
        drawEventShape(g, cx, cy, EVENT_RADIUS, 1.3f);
    }

    private void drawEndEvent(Graphics2D g, double cx, double cy)
    {
        drawEventShape(g, cx, cy, EVENT_RADIUS, 3.2f);
    }

    private void drawEventShape(Graphics2D g, double cx, double cy, double r, float width)
    {
        Ellipse2D circle = new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r);
        g.setColor(this.p.elementFill);
        g.fill(circle);
        g.setColor(this.p.elementBorder);
        g.setStroke(new BasicStroke(width));
        g.draw(circle);
    }

    private void drawGateway(Graphics2D g, double cx, double cy)
    {
        drawGatewayShape(g, cx, cy, GATEWAY_RADIUS);
    }

    private void drawGatewayShape(Graphics2D g, double cx, double cy, double r)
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
        g.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(diamond);
        double d = r * 0.3;
        g.setStroke(new BasicStroke((float) (r / 7), BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        g.draw(new Line2D.Double(cx - d, cy - d, cx + d, cy + d));
        g.draw(new Line2D.Double(cx - d, cy + d, cx + d, cy - d));
    }

    /**
     * A sequence flow: a solid line ending with a filled arrow
     */
    private void drawFlow(Graphics2D g, double[][] points, boolean hasHead)
    {
        Path2D line = new Path2D.Double();
        int last = points.length - 1;
        double angle = Math.atan2(points[last][1] - points[last - 1][1], points[last][0] - points[last - 1][0]);
        double cut = hasHead ? 8 : 0;
        for (int i = 0; i <= last; i++)
        {
            double x = points[i][0];
            double y = points[i][1];
            if (i == last)
            {
                x -= Math.cos(angle) * cut;
                y -= Math.sin(angle) * cut;
            }
            if (i == 0)
            {
                line.moveTo(x, y);
            }
            else
            {
                line.lineTo(x, y);
            }
        }
        g.setColor(this.p.elementBorder);
        g.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        g.draw(line);
        if (hasHead)
        {
            drawArrowHead(g, points[last][0], points[last][1], angle, 9, true);
        }
    }

    private void drawDottedLine(Graphics2D g, double x1, double y1, double x2, double y2)
    {
        g.setColor(this.p.elementBorder);
        g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[]
        {
                2f, 4f
        }, 0));
        g.draw(new Line2D.Double(x1, y1, x2, y2));
    }

    private void drawArrowHead(Graphics2D g, double tipX, double tipY, double angle, double size, boolean isFilled)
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
     * A grouping area: a light frame with its title on top
     */
    private void drawZone(Graphics2D g, Rectangle2D zone, String title)
    {
        RoundRectangle2D shape = new RoundRectangle2D.Double(zone.getX(), zone.getY(), zone.getWidth(), zone.getHeight(), 14,
                14);
        g.setColor(GettingStartedPalette.alpha(this.p.common, this.p.isDark ? 0.14 : 0.08));
        g.fill(shape);
        g.setColor(GettingStartedPalette.alpha(this.p.elementBorder, 0.7));
        g.setStroke(new BasicStroke(1.2f));
        g.draw(shape);
        drawCenteredText(g, title, zone.getCenterX(), zone.getY() + 17, getBaseFont().deriveFont(Font.BOLD, 11.5f),
                GettingStartedPalette.alpha(this.p.elementBorder, 0.9), zone.getWidth() - 20);
    }

    private void drawNote(Graphics2D g, double x, double y, double w, double h, String text)
    {
        double fold = Math.min(10, w * 0.25);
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
            drawCenteredText(g, text, x + w / 2, y + h / 2 + 4, getBaseFont().deriveFont(Font.PLAIN, 10.5f),
                    this.p.isDark ? this.p.text : new Color(0x6A5A1A), w - 10);
        }
    }

    // ------------------------------------------------------------------ Handles and gestures

    /**
     * Selection corners, pencil and link handle of a selected element
     *
     * @return the center of the link handle
     */
    private Point2D drawSelectedButtons(Graphics2D g, Rectangle2D r, double scale, boolean isHandlePressed)
    {
        double buttonX = r.getMaxX() + 15;
        double pencilY = r.getY() + 3;
        Point2D handle = new Point2D.Double(buttonX, pencilY + 26);
        if (scale <= 0)
        {
            return handle;
        }
        double size = 7 * scale;
        g.setStroke(new BasicStroke(1.2f));
        double[][] corners =
        {
                { r.getX(), r.getY() }, { r.getMaxX(), r.getY() }, { r.getX(), r.getMaxY() }, { r.getMaxX(), r.getMaxY() }
        };
        for (double[] aCorner : corners)
        {
            Rectangle2D square = new Rectangle2D.Double(aCorner[0] - size / 2, aCorner[1] - size / 2, size, size);
            g.setColor(Color.WHITE);
            g.fill(square);
            g.setColor(this.p.accent);
            g.draw(square);
        }
        drawRoundButton(g, buttonX, pencilY, 10 * scale, BUTTON_PENCIL);
        drawRoundButton(g, handle.getX(), handle.getY(), (isHandlePressed ? 11 : 10) * scale, BUTTON_LINK);
        return handle;
    }

    private void drawRoundButton(Graphics2D g, double cx, double cy, double r, int kind)
    {
        if (r <= 0)
        {
            return;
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
        else if (kind == BUTTON_LINK)
        {
            glyph.draw(new Line2D.Double(-4.5, 4.5, 4, -4));
            Path2D head = new Path2D.Double();
            head.moveTo(-0.5, -4.5);
            head.lineTo(4.5, -4.5);
            head.lineTo(4.5, 0.5);
            glyph.draw(head);
        }
        else
        {
            glyph.draw(new Arc2D.Double(-5, -5, 10, 10, 120, 270, Arc2D.OPEN));
            Path2D head = new Path2D.Double();
            head.moveTo(-5.2, -6.2);
            head.lineTo(-2.6, -3.6);
            head.lineTo(-6.4, -2.2);
            glyph.draw(head);
        }
        glyph.dispose();
    }

    private void drawSegmentHandle(Graphics2D g, double cx, double cy, boolean isVertical, double scale)
    {
        if (scale <= 0)
        {
            return;
        }
        double length = 16 * scale;
        double thickness = 5 * scale;
        RoundRectangle2D bar = isVertical
                ? new RoundRectangle2D.Double(cx - thickness / 2, cy - length / 2, thickness, length, thickness, thickness)
                : new RoundRectangle2D.Double(cx - length / 2, cy - thickness / 2, length, thickness, thickness, thickness);
        g.setColor(Color.WHITE);
        g.fill(bar);
        g.setColor(this.p.accent);
        g.setStroke(new BasicStroke(1.2f));
        g.draw(bar);
    }

    private void drawTurnHandle(Graphics2D g, double cx, double cy)
    {
        double r = 7;
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
        g.setColor(this.p.accent);
        g.setStroke(new BasicStroke(1.1f));
        g.draw(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
        g.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(cx - 3.6, cy - 3.6, 7.2, 7.2, 90, 270, Arc2D.OPEN));
        arrowV(g, cx + 0.5, cy - 3.6, 0, 2.4);
    }

    private void drawAnglePill(Graphics2D g, double cx, double cy, int angle)
    {
        String text = angle + "°";
        Font font = getBaseFont().deriveFont(Font.BOLD, 10f);
        FontMetrics metrics = g.getFontMetrics(font);
        double width = metrics.stringWidth(text) + 14;
        g.setColor(this.p.brand);
        g.fill(new RoundRectangle2D.Double(cx - width / 2, cy - 9, width, 18, 18, 18));
        g.setFont(font);
        g.setColor(Color.WHITE);
        g.drawString(text, (float) (cx - metrics.stringWidth(text) / 2.0), (float) (cy + metrics.getAscent() / 2.0 - 1.5));
    }

    private void drawTargetOutline(Graphics2D g, Rectangle2D r, Color color)
    {
        RoundRectangle2D outline = new RoundRectangle2D.Double(r.getX() - 5, r.getY() - 5, r.getWidth() + 10,
                r.getHeight() + 10, 14, 14);
        g.setColor(GettingStartedPalette.alpha(color, 0.14));
        g.fill(outline);
        g.setColor(color);
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[]
        {
                5f, 4f
        }, 0));
        g.draw(outline);
    }

    private void drawLinkBeingDrawn(Graphics2D g, Point2D from, Point2D to, Color color, double t)
    {
        g.setColor(color);
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[]
        {
                5f, 4f
        }, phase(-t * 20, 9)));
        g.draw(new Line2D.Double(from, to));
    }

    private void drawDashedPlus(Graphics2D g, double cx, double cy, double r)
    {
        g.setColor(GettingStartedPalette.alpha(this.p.brand, 0.12));
        g.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
        g.setColor(this.p.accent);
        g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[]
        {
                3f, 3f
        }, 0));
        g.draw(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(cx - r * 0.45, cy, cx + r * 0.45, cy));
        g.draw(new Line2D.Double(cx, cy - r * 0.45, cx, cy + r * 0.45));
    }

    /**
     * A pill telling the gesture shown, in violet for what belongs to the diagram, in teal for the common tools
     */
    private void drawChip(Graphics2D g, double cx, double y, String text, double appear, Color color)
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
    private void drawCursor(Graphics2D g, Point2D position, boolean isPressed, double clickAge)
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

    // ------------------------------------------------------------------ Shared drawings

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

    private void dashedRectangle(Graphics2D g, double x, double y, double w, double h)
    {
        Graphics2D d = (Graphics2D) g.create();
        d.setStroke(new BasicStroke(1.1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1, new float[]
        {
                2.5f, 2f
        }, 0));
        d.draw(new Rectangle2D.Double(x, y, w, h));
        d.dispose();
    }

    private void drawCenteredText(Graphics2D g, String text, double cx, double baseline, Font font, Color color,
            double maxWidth)
    {
        Font fitted = fit(g, text, font, maxWidth);
        FontMetrics metrics = g.getFontMetrics(fitted);
        g.setFont(fitted);
        g.setColor(color);
        g.drawString(text, (float) (cx - metrics.stringWidth(text) / 2.0), (float) baseline);
    }

    private void drawFittedString(Graphics2D g, String text, double x, double baseline, Font font, double maxWidth)
    {
        g.setFont(fit(g, text, font, maxWidth));
        g.drawString(text, (float) x, (float) baseline);
    }

    private static Font fit(Graphics2D g, String text, Font font, double maxWidth)
    {
        Font fitted = font;
        while (g.getFontMetrics(fitted).stringWidth(text) > maxWidth && fitted.getSize2D() > 6)
        {
            fitted = fitted.deriveFont(fitted.getSize2D() - 0.5f);
        }
        return fitted;
    }

    private static List<String> wrap(String text, FontMetrics metrics, double width)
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

    private static Point2D rotate(Point2D point, Point2D center, double degrees)
    {
        double a = Math.toRadians(degrees);
        double dx = point.getX() - center.getX();
        double dy = point.getY() - center.getY();
        return new Point2D.Double(center.getX() + dx * Math.cos(a) - dy * Math.sin(a),
                center.getY() + dx * Math.sin(a) + dy * Math.cos(a));
    }

    private static Graphics2D scaled(Graphics2D g, double cx, double cy, double scale)
    {
        Graphics2D copy = (Graphics2D) g.create();
        copy.translate(cx, cy);
        copy.scale(scale, scale);
        copy.translate(-cx, -cy);
        return copy;
    }

    // ------------------------------------------------------------------ Timing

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
    private static final int SWIPE_DISTANCE = 40;

    private static final double WINDOW_X = 56;
    private static final double WINDOW_Y = 40;
    private static final double WINDOW_WIDTH = 528;
    private static final double WINDOW_HEIGHT = 236;
    private static final double SIDE_BAR_X = WINDOW_X + 1;
    private static final double SIDE_BAR_WIDTH = 150;
    private static final double CANVAS_X = SIDE_BAR_X + SIDE_BAR_WIDTH + 1;
    private static final double CANVAS_Y = WINDOW_Y + 23;
    private static final double EVENT_RADIUS = 13;
    private static final double GATEWAY_RADIUS = 18;
    private static final double TASK_TEXT_MARGIN = 22;
    private static final Color REFUSED_COLOR = new Color(0xD9534F);

    private static final int REGION_NONE = 0;
    private static final int REGION_COMMON = 1;
    private static final int REGION_COMMON_LINKS = 2;
    private static final int REGION_DIAGRAM = 3;
    private static final int REGION_DIAGRAM_LINKS = 4;

    private static final int TOOL_SELECT = 0;
    private static final int TOOL_LASSO = 1;
    private static final int TOOL_NAVIGATE = 2;
    private static final int TOOL_NOTE = 3;
    private static final int TOOL_TEXT = 4;
    private static final int TOOL_IMAGE = 5;
    private static final int TOOL_ZONE = 6;
    private static final int TOOL_MARKER = 7;
    private static final int TOOL_LINE_NODE = 8;
    private static final int TOOL_LINE = 9;
    private static final int TOOL_ARROW = 10;
    private static final int TOOL_DOUBLE = 11;
    private static final int TOOL_DOTTED = 12;
    private static final int TOOL_BENT = 13;
    private static final int TOOL_START = 14;
    private static final int TOOL_TASK = 15;
    private static final int TOOL_GATEWAY = 16;
    private static final int TOOL_END = 17;
    private static final int TOOL_POOL = 18;
    private static final int TOOL_SEQUENCE = 19;
    private static final int TOOL_COUNT = 21;
    /** Labels of the diagram's tiles, the only tools shown with a name */
    private static final String[] TOOL_KEYS =
    {
            null, null, null, null, null, null, null, null, null, null, null, null, null, null, "scene.tool.start",
            "scene.tool.task", "scene.tool.gateway", "scene.tool.end", "scene.tool.pool", null, null
    };

    private static final int BUTTON_PENCIL = 0;
    private static final int BUTTON_LINK = 1;
    private static final int BUTTON_BACK = 2;

    private final ResourceBundle bundle;
    private GettingStartedPalette p = GettingStartedPalette.current();
    private int page;
    private long pageStart = System.nanoTime();
    private int pressX;
    private int pressY;
}
