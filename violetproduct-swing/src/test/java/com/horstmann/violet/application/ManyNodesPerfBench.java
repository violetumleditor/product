/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Locale;

import javax.swing.JComponent;
import javax.swing.JScrollPane;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.horstmann.violet.framework.file.GraphFile;
import com.horstmann.violet.framework.file.LocalFile;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.workspace.Workspace;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;

/**
 * Not a check: prints how long the usual gestures take on a diagram of many nodes given by -Dviolet.bench.file (a
 * .violet.html; a pixel art of 1200 rectangles, for example). Run alone:
 * mvn test -pl violetproduct-swing -Dtest=ManyNodesPerfBench -Dviolet.bench.file=... [-Dviolet.bench.sample=phase]
 */
@ExtendWith(OnEventDispatchThread.class)
class ManyNodesPerfBench
{
    private Workspace workspace;
    private IEditorPart editorPart;
    private JComponent diagram;
    private JScrollPane scrollPane;
    private BufferedImage image;
    private Rectangle dirty;
    private String sampled;

    @BeforeAll
    static void registerBeans()
    {
        NavigationToolTest.registerBeans();
    }

    @Test
    void printTimes() throws Exception
    {
        String path = System.getProperty("violet.bench.file", System.getenv("VIOLET_BENCH_FILE"));
        if (path == null)
        {
            return;
        }
        this.sampled = System.getProperty("violet.bench.sample", "");
        File copy = File.createTempFile("bench", ".violet.html");
        copy.deleteOnExit();
        java.nio.file.Files.copy(new File(path).toPath(), copy.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);

        long a = System.nanoTime();
        Sampler sampler = start("open");
        GraphFile file = new GraphFile(new LocalFile(copy));
        IGraph graph = file.getGraph();
        print("open (read the file)", a, 1);
        a = System.nanoTime();
        this.workspace = new Workspace(file);
        this.editorPart = this.workspace.getEditorPart();
        this.diagram = this.editorPart.getSwingComponent();
        this.scrollPane = this.workspace.getAWTComponent().getScrollableEditorPart();
        this.scrollPane.setSize(1400, 900);
        for (int i = 0; i < 3; i++)
        {
            this.scrollPane.doLayout();
            this.scrollPane.getViewport().doLayout();
        }
        paint();
        stop(sampler);
        print("workspace + first paint", a, 1);
        System.out.println("[perf] " + graph.getAllNodes().size() + " nodes");

        int rounds = Integer.getInteger("violet.bench.rounds", 3);
        for (int round = 0; round < rounds; round++)
        {
            System.out.println("[perf] ---- round " + round);
            // A paint after a change: everything drawn again
            sampler = start("paint");
            a = System.nanoTime();
            for (int i = 0; i < 10; i++)
            {
                this.diagram.repaint();
                paint();
            }
            stop(sampler);
            print("full paint after a change", a, 10);

            // Raw graph drawing
            a = System.nanoTime();
            for (int i = 0; i < 10; i++)
            {
                Graphics2D g = this.image.createGraphics();
                graph.draw(g);
                g.dispose();
            }
            print("graph.draw alone", a, 10);

            // Hover
            this.workspace.getSideBar().getGraphToolsBar().setSelectedTool(GraphTool.SELECTION_TOOL);
            sampler = start("hover");
            a = System.nanoTime();
            int moves = 60;
            for (int i = 0; i < moves; i++)
            {
                this.dirty = null;
                fireMove(graphPoint(80 + i * 6, 100 + i * 9));
                paintDirty();
            }
            stop(sampler);
            print("mouse move + paint", a, moves);

            // Click on a node
            Point2D nodePoint = graphPoint(250, 125);
            sampler = start("click");
            a = System.nanoTime();
            fire(MouseEvent.MOUSE_PRESSED, nodePoint);
            fire(MouseEvent.MOUSE_RELEASED, nodePoint);
            fire(MouseEvent.MOUSE_CLICKED, nodePoint);
            paint();
            stop(sampler);
            print("click on a node + paint (" + this.editorPart.getSelectionHandler().getSelectedElements().size() + " selected)", a, 1);

            // Drag of that node
            dragTimes("drag one node", nodePoint, 30);

            // Lasso around everything
            this.workspace.getSideBar().getGraphToolsBar().setSelectedTool(GraphTool.LASSO_TOOL);
            Point2D from = graphPoint(40, 10);
            Point2D to = graphPoint(480, 720);
            sampler = start("lasso");
            a = System.nanoTime();
            fire(MouseEvent.MOUSE_PRESSED, from);
            paint();
            int steps = 30;
            for (int i = 1; i <= steps; i++)
            {
                this.dirty = null;
                fire(MouseEvent.MOUSE_DRAGGED, new Point2D.Double(from.getX() + (to.getX() - from.getX()) * i / steps,
                        from.getY() + (to.getY() - from.getY()) * i / steps));
                paintDirty();
            }
            fire(MouseEvent.MOUSE_RELEASED, to);
            paint();
            stop(sampler);
            print("lasso step + paint (" + this.editorPart.getSelectionHandler().getSelectedElements().size() + " selected)", a, steps);

            this.workspace.getSideBar().getGraphToolsBar().setSelectedTool(GraphTool.SELECTION_TOOL);
            paint();
            dragTimes("drag all", nodePoint, 30);

            // Undo of the two drags
            sampler = start("undo");
            a = System.nanoTime();
            undo();
            undo();
            paint();
            stop(sampler);
            print("2 undos + paint", a, 1);
            this.editorPart.getSelectionHandler().clearSelection();
            paint();
        }
    }

    private void dragTimes(String name, Point2D start, int steps)
    {
        Sampler sampler = start(name.startsWith("drag all") ? "dragall" : "drag");
        long a = System.nanoTime();
        fire(MouseEvent.MOUSE_PRESSED, start);
        paint();
        long b = System.nanoTime();
        long slowest = 0;
        for (int i = 1; i <= steps; i++)
        {
            long s = System.nanoTime();
            this.dirty = null;
            fire(MouseEvent.MOUSE_DRAGGED, new Point2D.Double(start.getX() + i * 3, start.getY() + i * 2));
            paintDirty();
            slowest = Math.max(slowest, System.nanoTime() - s);
        }
        long c = System.nanoTime();
        fire(MouseEvent.MOUSE_RELEASED, new Point2D.Double(start.getX() + steps * 3, start.getY() + steps * 2));
        paint();
        long d = System.nanoTime();
        stop(sampler);
        System.out.println(String.format(Locale.ROOT, "[perf] %s: press + paint %.1f ms, step + paint %.1f ms (slowest %.1f), release + paint %.1f ms",
                name, (b - a) / 1e6, (c - b) / 1e6 / steps, slowest / 1e6, (d - c) / 1e6));
    }

    private void undo()
    {
        this.editorPart.getBehaviorManager().getBehaviors(com.horstmann.violet.workspace.editorpart.behavior.UndoRedoCompoundBehavior.class)
                .get(0).undo();
    }

    private Sampler start(String phase)
    {
        return phase.equals(this.sampled) ? new Sampler(Thread.currentThread()) : null;
    }

    private void stop(Sampler sampler)
    {
        if (sampler != null)
        {
            sampler.stopAndPrint();
        }
    }

    private static void print(String what, long since, int count)
    {
        System.out.println(String.format(Locale.ROOT, "[perf] %s: %.2f ms", what, (System.nanoTime() - since) / 1e6 / count));
    }

    private Point2D graphPoint(double x, double y)
    {
        return this.editorPart.toComponentPoint(new Point2D.Double(x, y));
    }

    private void paintDirty()
    {
        if (this.dirty == null)
        {
            paint();
            return;
        }
        Rectangle visible = this.scrollPane.getViewport().getViewRect();
        Rectangle region = this.dirty.intersection(visible);
        if (region.isEmpty())
        {
            return;
        }
        Graphics2D g2 = this.image.createGraphics();
        g2.translate(-visible.x, -visible.y);
        g2.setClip(region);
        this.diagram.paint(g2);
        g2.dispose();
    }

    private void paint()
    {
        Rectangle visible = this.scrollPane.getViewport().getViewRect();
        if (this.image == null || this.image.getWidth() != visible.width || this.image.getHeight() != visible.height)
        {
            this.image = new BufferedImage(visible.width, visible.height, BufferedImage.TYPE_INT_RGB);
        }
        Graphics2D g2 = this.image.createGraphics();
        g2.setColor(Color.MAGENTA);
        g2.fillRect(0, 0, this.image.getWidth(), this.image.getHeight());
        g2.translate(-visible.x, -visible.y);
        g2.setClip(visible);
        this.diagram.invalidate();
        this.diagram.paint(g2);
        g2.dispose();
        installDirtyTracker();
    }

    private boolean trackerInstalled;

    private void installDirtyTracker()
    {
        if (this.trackerInstalled)
        {
            return;
        }
        this.trackerInstalled = true;
        javax.swing.RepaintManager.setCurrentManager(new javax.swing.RepaintManager()
        {
            @Override
            public void addDirtyRegion(JComponent c, int x, int y, int w, int h)
            {
                if (c == diagram)
                {
                    Rectangle r = new Rectangle(x, y, w, h);
                    dirty = dirty == null ? r : dirty.union(r);
                }
            }
        });
    }

    private void fire(int id, Point2D point)
    {
        this.diagram.dispatchEvent(new MouseEvent(this.diagram, id, System.currentTimeMillis(), InputEvent.BUTTON1_DOWN_MASK,
                (int) point.getX(), (int) point.getY(), 1, false, MouseEvent.BUTTON1));
    }

    private void fireMove(Point2D point)
    {
        this.diagram.dispatchEvent(new MouseEvent(this.diagram, MouseEvent.MOUSE_MOVED, System.currentTimeMillis(), 0, (int) point.getX(),
                (int) point.getY(), 0, false, MouseEvent.NOBUTTON));
    }

    /** Samples a thread's stack every millisecond, prints where the time goes */
    private static final class Sampler extends Thread
    {
        private final Thread target;
        private final java.util.Map<String, Integer> self = new java.util.HashMap<>();
        private final java.util.Map<String, Integer> total = new java.util.HashMap<>();
        private volatile boolean running = true;
        private int samples;

        Sampler(Thread target)
        {
            this.target = target;
            setDaemon(true);
            start();
        }

        @Override
        public void run()
        {
            while (this.running)
            {
                StackTraceElement[] stack = this.target.getStackTrace();
                if (stack.length > 0)
                {
                    this.samples++;
                    this.self.merge(stack[0].getClassName() + "." + stack[0].getMethodName(), 1, Integer::sum);
                    java.util.Set<String> seen = new java.util.HashSet<>();
                    for (StackTraceElement e : stack)
                    {
                        String name = e.getClassName().replace("com.horstmann.violet.", "") + "." + e.getMethodName();
                        if (e.getClassName().startsWith("com.horstmann.violet") && seen.add(name))
                        {
                            this.total.merge(name, 1, Integer::sum);
                        }
                    }
                }
                try
                {
                    Thread.sleep(1);
                }
                catch (InterruptedException e)
                {
                    return;
                }
            }
        }

        void stopAndPrint()
        {
            this.running = false;
            System.out.println("[sample] " + this.samples + " samples; total:");
            this.total.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).limit(45)
                    .forEach(e -> System.out.println(String.format("[sample] %5.1f %% %s", 100.0 * e.getValue() / this.samples, e.getKey())));
            System.out.println("[sample] self:");
            this.self.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).limit(15)
                    .forEach(e -> System.out.println(String.format("[sample] %5.1f %% %s", 100.0 * e.getValue() / this.samples, e.getKey())));
        }
    }
}
