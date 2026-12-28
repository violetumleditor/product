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

import javax.swing.JComponent;
import javax.swing.JScrollPane;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.horstmann.violet.framework.file.GraphFile;
import com.horstmann.violet.framework.file.LocalFile;
import com.horstmann.violet.workspace.Workspace;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;

/**
 * Not a check: prints how long the steps of a lasso inside a BPMN pool take, then those of a drag of what it selected, on the
 * diagram given by -Dviolet.bench.file (a .violet.html). Run alone:
 * mvn test -pl violetproduct-swing -Dtest=LassoPerfBench -Dviolet.bench.file=...
 */
@ExtendWith(OnEventDispatchThread.class)
class LassoPerfBench
{
    private Workspace workspace;
    private IEditorPart editorPart;
    private JComponent diagram;
    private JScrollPane scrollPane;

    @BeforeAll
    static void registerBeans()
    {
        NavigationToolTest.registerBeans();
    }

    @Test
    void printLassoTimes() throws Exception
    {
        String path = System.getProperty("violet.bench.file", System.getenv("VIOLET_BENCH_FILE"));
        // The lasso, on the graph: x1, y1, x2, y2 (VIOLET_BENCH_LASSO)
        double[] lasso = java.util.Arrays.stream(System.getenv().getOrDefault("VIOLET_BENCH_LASSO", "-60,240,840,720").split(","))
                .mapToDouble(Double::parseDouble).toArray();
        if (path == null)
        {
            return;
        }
        // A copy: the auto-save of the workspace would write over the file
        File copy = File.createTempFile("bench", ".violet.html");
        copy.deleteOnExit();
        java.nio.file.Files.copy(new File(path).toPath(), copy.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        this.workspace = new Workspace(new GraphFile(new LocalFile(copy)));
        this.editorPart = this.workspace.getEditorPart();
        this.diagram = this.editorPart.getSwingComponent();
        this.scrollPane = this.workspace.getAWTComponent().getScrollableEditorPart();
        this.scrollPane.setSize(1400, 900);
        for (int i = 0; i < 3; i++)
        {
            this.scrollPane.doLayout();
            this.scrollPane.getViewport().doLayout();
            this.editorPart.ensureVisible(new Rectangle2D.Double(lasso[0], lasso[1], 10, 10));
        }
        paint();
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
        {
            com.horstmann.violet.product.diagram.abstracts.IGraph graph = this.editorPart.getGraph();
            int total = graph.getAllEdges().size();
            StringBuilder counts = new StringBuilder();
            for (com.horstmann.violet.product.diagram.abstracts.node.INode aNode : graph.getAllNodes())
            {
                if (aNode instanceof com.horstmann.violet.product.diagram.bpmn.ProcessTaskNode)
                {
                    java.util.function.Predicate<Object> changing = graph.getChangingElements(java.util.List.of(aNode), java.util.List.of());
                    counts.append(graph.getAllEdges().stream().filter(changing).count()).append(' ');
                }
            }
            System.out.println("[perf] edges drawn again when one task moves, of " + total + ": " + counts);
        }
        for (int round = 0; round < Integer.parseInt(System.getenv().getOrDefault("BENCH_ROUNDS", "4")); round++)
        {
            this.workspace.getSideBar().getGraphToolsBar().setSelectedTool(GraphTool.LASSO_TOOL);
            Point2D press = this.editorPart.toComponentPoint(new Point2D.Double(lasso[0], lasso[1]));
            Point2D lassoEnd = this.editorPart.toComponentPoint(new Point2D.Double(lasso[2], lasso[3]));
            long[] t = new long[2];
            int steps = 60;
            long q0 = System.nanoTime();
            fire(MouseEvent.MOUSE_PRESSED, press);
            paint();
            System.out.println(String.format(java.util.Locale.ROOT, "[perf] lasso press + paint %.2f ms", (System.nanoTime() - q0) / 1e6));
            for (int i = 1; i <= steps; i++)
            {
                long a = System.nanoTime();
                this.dirty = null;
                fire(MouseEvent.MOUSE_DRAGGED, new Point2D.Double(press.getX() + (lassoEnd.getX() - press.getX()) * i / steps,
                        press.getY() + (lassoEnd.getY() - press.getY()) * i / steps));
                long b = System.nanoTime();
                paintDirty();
                t[0] += b - a;
                t[1] += System.nanoTime() - b;
            }
            fire(MouseEvent.MOUSE_RELEASED, lassoEnd);
            int selected = this.editorPart.getSelectionHandler().getSelectedElements().size();

            this.workspace.getSideBar().getGraphToolsBar().setSelectedTool(GraphTool.SELECTION_TOOL);
            paint();
            // Drag of the selection: from a selected node
            com.horstmann.violet.product.diagram.abstracts.node.INode node = (com.horstmann.violet.product.diagram.abstracts.node.INode) this.editorPart.getSelectionHandler().getSelectedElements()
                    .stream().filter(n -> n instanceof com.horstmann.violet.product.diagram.bpmn.ProcessTaskNode).findFirst().get();
            Point2D nodeCenter = this.editorPart.toComponentPoint(new Point2D.Double(node.getLocationOnGraph().getX() + 10,
                    node.getLocationOnGraph().getY() + 10));
            long[] d = new long[2];
            this.dirtyPixels = 0;
            long p0 = System.nanoTime();
            fire(MouseEvent.MOUSE_PRESSED, nodeCenter);
            paint();
            long p1 = System.nanoTime();
            fire(MouseEvent.MOUSE_DRAGGED, new Point2D.Double(nodeCenter.getX() + 1, nodeCenter.getY()));
            paint();
            long p2 = System.nanoTime();
            System.out.println(String.format(java.util.Locale.ROOT, "[perf] drag press + paint %.2f ms, first step + paint %.2f ms", (p1 - p0) / 1e6, (p2 - p1) / 1e6));
            int dragSteps = Integer.parseInt(System.getenv().getOrDefault("BENCH_DRAG_STEPS", String.valueOf(steps)));
            double dragDx = Double.parseDouble(System.getenv().getOrDefault("BENCH_DRAG_DX", "2"));
            long gesture0 = debugLong("movingGesture");
            Sampler sampler = System.getenv("BENCH_SAMPLE") != null ? new Sampler(Thread.currentThread()) : null;
            int maxElements = 0;
            long maxStep = 0;
            for (int i = 1; i <= dragSteps; i++)
            {
                long a = System.nanoTime();
                this.dirty = null;
                fire(MouseEvent.MOUSE_DRAGGED, new Point2D.Double(nodeCenter.getX() + i * dragDx, nodeCenter.getY() + i));
                maxElements = Math.max(maxElements, debugElements());
                maxStep = Math.max(maxStep, System.nanoTime() - a);
                long b = System.nanoTime();
                paintDirty();
                d[0] += b - a;
                d[1] += System.nanoTime() - b;
            }
            if (sampler != null)
            {
                sampler.stopAndPrint();
            }
            System.out.println("[perf] drag: restarts " + (debugLong("movingGesture") - gesture0) + ", changing elements at most " + maxElements
                    + ", slowest step " + maxStep / 1000000 + " ms (" + dragSteps + " steps of " + dragDx + " px)");
            fire(MouseEvent.MOUSE_RELEASED, new Point2D.Double(nodeCenter.getX() + dragSteps * dragDx, nodeCenter.getY() + dragSteps));
            // back where it was, so that the next round lassoes the same elements
            Point2D end = new Point2D.Double(nodeCenter.getX() + dragSteps * dragDx, nodeCenter.getY() + dragSteps);
            fire(MouseEvent.MOUSE_PRESSED, end);
            fire(MouseEvent.MOUSE_DRAGGED, new Point2D.Double(end.getX() - 1, end.getY()));
            fire(MouseEvent.MOUSE_DRAGGED, nodeCenter);
            fire(MouseEvent.MOUSE_RELEASED, nodeCenter);
            paint();
            Rectangle view = this.scrollPane.getViewport().getViewRect();
            System.out.println(String.format(java.util.Locale.ROOT, "[perf] drag repainted %.0f %% of the view per step",
                    100.0 * this.dirtyPixels / dragSteps / ((double) view.width * view.height)));
            System.out.println(String.format(java.util.Locale.ROOT,
                    "[perf] lasso: event %.2f ms, paint %.2f ms per step (%d selected) | drag: event %.2f ms, paint %.2f ms", t[0] / 1e6 / steps,
                    t[1] / 1e6 / steps, selected, d[0] / 1e6 / dragSteps, d[1] / 1e6 / dragSteps));
            {
                com.horstmann.violet.product.diagram.abstracts.IGraph graph = this.editorPart.getGraph();
                BufferedImage img = new BufferedImage(1400, 900, BufferedImage.TYPE_INT_ARGB);
                long a = System.nanoTime();
                for (int i = 0; i < 30; i++)
                {
                    for (Object e : graph.getAllEdges())
                    {
                        // a new pass each time: routes computed again
                    }
                    Graphics2D g = img.createGraphics();
                    g.translate(140, -200);
                    g.setClip(-140, 200, 1400, 900);
                    graph.draw(g, el -> el instanceof com.horstmann.violet.product.diagram.abstracts.edge.IEdge);
                    g.dispose();
                }
                long b = System.nanoTime();
                for (int i = 0; i < 30; i++)
                {
                    com.horstmann.violet.product.diagram.abstracts.GeometryCache.begin();
                    for (Object e : graph.getAllEdges())
                    {
                        ((com.horstmann.violet.product.diagram.abstracts.edge.IEdge) e).getBounds();
                    }
                    com.horstmann.violet.product.diagram.abstracts.GeometryCache.end();
                }
                long c = System.nanoTime();
                System.out.println(String.format(java.util.Locale.ROOT, "[perf] edges drawn (in view): %.2f ms, routes of all edges: %.2f ms", (b - a) / 1e6 / 30, (c - b) / 1e6 / 30));
            }
            this.editorPart.getSelectionHandler().clearSelection();
            // undo the move
            fire(MouseEvent.MOUSE_PRESSED, new Point2D.Double(nodeCenter.getX() + steps * 2, nodeCenter.getY() + steps));
            fire(MouseEvent.MOUSE_RELEASED, new Point2D.Double(nodeCenter.getX() + steps * 2, nodeCenter.getY() + steps));
        }
    }

    private BufferedImage image;

    private Rectangle dirty;

    private long dirtyPixels;

    /**
     * Paints only what the editor asked to repaint, as Swing does
     */
    private void paintDirty()
    {
        if (this.dirty == null)
        {
            return;
        }
        Rectangle visible = this.scrollPane.getViewport().getViewRect();
        Rectangle region = this.dirty.intersection(visible);
        if (region.isEmpty())
        {
            return;
        }
        this.dirtyPixels += (long) region.width * region.height;
        Graphics2D g2 = this.image.createGraphics();
        g2.translate(-visible.x, -visible.y);
        g2.setClip(region);
        this.diagram.paint(g2);
        g2.dispose();
    }

    private BufferedImage paint()
    {
        Rectangle visible = this.scrollPane.getViewport().getViewRect();
        if (this.image == null || this.image.getWidth() != visible.width || this.image.getHeight() != visible.height)
        {
            this.image = new BufferedImage(visible.width, visible.height, BufferedImage.TYPE_INT_RGB);
        }
        BufferedImage image = this.image;
        Graphics2D g2 = image.createGraphics();
        g2.setColor(Color.MAGENTA);
        g2.fillRect(0, 0, image.getWidth(), image.getHeight());
        g2.translate(-visible.x, -visible.y);
        g2.setClip(visible);
        this.diagram.invalidate();
        this.diagram.paint(g2);
        g2.dispose();
        return image;
    }

    private void fire(int id, Point2D point)
    {
        this.diagram.dispatchEvent(new MouseEvent(this.diagram, id, System.currentTimeMillis(), InputEvent.BUTTON1_DOWN_MASK,
                (int) point.getX(), (int) point.getY(), 500, 400, 1, false, MouseEvent.BUTTON1));
    }

    private long debugLong(String field)
    {
        try
        {
            java.lang.reflect.Field f = this.editorPart.getClass().getDeclaredField(field);
            f.setAccessible(true);
            return ((Number) f.get(this.editorPart)).longValue();
        }
        catch (ReflectiveOperationException e)
        {
            throw new IllegalStateException(e);
        }
    }

    private int debugElements()
    {
        try
        {
            java.lang.reflect.Field f = this.editorPart.getClass().getDeclaredField("changingElements");
            f.setAccessible(true);
            Object c = f.get(this.editorPart);
            if (!(c instanceof com.horstmann.violet.product.diagram.abstracts.ChangingElements))
            {
                return -1;
            }
            java.lang.reflect.Field e = c.getClass().getDeclaredField("elements");
            e.setAccessible(true);
            return ((java.util.Set<?>) e.get(c)).size();
        }
        catch (ReflectiveOperationException e)
        {
            throw new IllegalStateException(e);
        }
    }

    /** Samples a thread's stack every millisecond, prints where the time goes (debug only) */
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
            this.total.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(45)
                    .forEach(e -> System.out.println(String.format("[sample] %5.1f %% %s", 100.0 * e.getValue() / this.samples, e.getKey())));
            System.out.println("[sample] self:");
            this.self.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(15)
                    .forEach(e -> System.out.println(String.format("[sample] %5.1f %% %s", 100.0 * e.getValue() / this.samples, e.getKey())));
        }
    }
}
