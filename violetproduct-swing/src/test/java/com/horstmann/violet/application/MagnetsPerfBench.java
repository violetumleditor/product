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

import javax.swing.JComponent;
import javax.swing.JScrollPane;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.horstmann.violet.framework.file.GraphFile;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.classes.ClassDiagramGraph;
import com.horstmann.violet.product.diagram.common.AbstractBasicShapeNode;
import com.horstmann.violet.product.diagram.common.GenericEdge;
import com.horstmann.violet.product.diagram.free.FreeDiagramGraph;
import com.horstmann.violet.workspace.Workspace;
import com.horstmann.violet.workspace.editorpart.IEditorPart;

/**
 * Not a check: prints how long the steps of a drag and of a resize take with the magnets, in a large class diagram and in a
 * diagram of basic shapes (polygons: vertices, slanting sides). Run alone: mvn test -pl violetproduct-swing -Dtest=MagnetsPerfBench
 */
@ExtendWith(OnEventDispatchThread.class)
class MagnetsPerfBench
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

    private void createWorkspace(Class<? extends IGraph> graphClass)
    {
        this.workspace = new Workspace(new GraphFile(graphClass));
        this.editorPart = this.workspace.getEditorPart();
        this.diagram = this.editorPart.getSwingComponent();
    }

    private void layOut()
    {
        this.scrollPane = this.workspace.getAWTComponent().getScrollableEditorPart();
        this.scrollPane.setSize(1200, 800);
        for (int i = 0; i < 3; i++)
        {
            this.scrollPane.doLayout();
            this.scrollPane.getViewport().doLayout();
            this.editorPart.ensureVisible(new Rectangle2D.Double(0, 0, 10, 10));
        }
    }

    @Test
    void printClassDiagramTimes()
    {
        createWorkspace(ClassDiagramGraph.class);
        RenderingOptimizationTest.fillClassDiagram(this.editorPart.getGraph(), 15, 10, true);
        layOut();
        INode node = this.editorPart.getGraph().findNode(new Point2D.Double(300 + 20, 260 + 10));
        measure("class diagram, 150 classes", node);
    }

    @Test
    void printShapesTimes()
    {
        createWorkspace(FreeDiagramGraph.class);
        IGraph graph = this.editorPart.getGraph();
        INode[][] nodes = new INode[16][12];
        java.util.List<INode> prototypes = AbstractBasicShapeNode.createToolPrototypes();
        for (int i = 0; i < 16; i++)
        {
            for (int j = 0; j < 12; j++)
            {
                INode n = (INode) prototypes.get((i + j) % prototypes.size()).clone();
                graph.addNode(n, new Point2D.Double(40 + i * 130, 40 + j * 110));
                nodes[i][j] = n;
                if (i > 0 && (i + j) % 2 == 0)
                {
                    graph.connect(new GenericEdge(), nodes[i - 1][j], new Point2D.Double(0, 0), n, new Point2D.Double(0, 0));
                }
            }
        }
        layOut();
        INode node = nodes[3][3];
        measure("free diagram, 192 basic shapes", node);
    }

    private void measure(String name, INode node)
    {
        double[] press = new double[2];
        double[] step = new double[2];
        double[] paint = new double[2];
        double[] repaints = new double[2];
        final int[] dirty = new int[1];
        javax.swing.RepaintManager.setCurrentManager(new javax.swing.RepaintManager()
        {
            @Override
            public void addDirtyRegion(JComponent c, int x, int y, int w, int h)
            {
                dirty[0]++;
            }
        });
        int rounds = 8;
        for (int round = 0; round < rounds; round++)
        {
            boolean isFree = round % 2 == 1;
            int modifiers = isFree ? InputEvent.ALT_DOWN_MASK : 0;
            Point2D p = this.editorPart.toComponentPoint(new Point2D.Double(node.getLocationOnGraph().getX() + 15,
                    node.getLocationOnGraph().getY() + 8));
            long t0 = System.nanoTime();
            fire(MouseEvent.MOUSE_PRESSED, p, modifiers);
            long t1 = System.nanoTime();
            paint();
            int sign = round % 4 < 2 ? 1 : -1;
            long events = 0;
            long paints = 0;
            int steps = 120;
            int repaintCount = 0;
            for (int i = 1; i <= steps; i++)
            {
                dirty[0] = 0;
                long a = System.nanoTime();
                fire(MouseEvent.MOUSE_DRAGGED, new Point2D.Double(p.getX() + sign * i, p.getY() + sign * i * 0.5), modifiers);
                long b = System.nanoTime();
                if (dirty[0] == 0) { events += b - a; continue; }
                repaintCount++;
                paint();
                long c = System.nanoTime();
                events += b - a;
                paints += c - b;
            }
            fire(MouseEvent.MOUSE_RELEASED, new Point2D.Double(p.getX() + sign * steps, p.getY() + sign * steps * 0.5), modifiers);
            if (round >= 2)
            {
                int k = isFree ? 1 : 0;
                press[k] += (t1 - t0) / 1e6;
                step[k] += events / 1e6 / steps;
                paint[k] += paints / 1e6 / steps;
                repaints[k] += repaintCount;
            }
        }
        int n = (rounds - 2) / 2;
        System.out.println(String.format(java.util.Locale.ROOT,
                "[perf] %s: magnets press %.1f ms, event %.2f ms, paint %.2f ms (%.0f paints / 120) | Alt press %.1f ms, event %.2f ms, paint %.2f ms (%.0f paints)",
                name, press[0] / n, step[0] / n, paint[0] / n, repaints[0] / n, press[1] / n, step[1] / n, paint[1] / n, repaints[1] / n));
    }

    private BufferedImage paint()
    {
        Rectangle visible = this.scrollPane.getViewport().getViewRect();
        BufferedImage image = new BufferedImage(visible.width, visible.height, BufferedImage.TYPE_INT_RGB);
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

    private void fire(int id, Point2D point, int modifiers)
    {
        this.diagram.dispatchEvent(new MouseEvent(this.diagram, id, System.currentTimeMillis(), modifiers | InputEvent.BUTTON1_DOWN_MASK,
                (int) point.getX(), (int) point.getY(), 500, 400, 1, false, MouseEvent.BUTTON1));
    }
}
