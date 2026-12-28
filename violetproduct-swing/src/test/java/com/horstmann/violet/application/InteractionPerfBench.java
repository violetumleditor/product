/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application;

import java.awt.AWTEvent;
import java.awt.EventQueue;
import java.awt.Point;
import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import com.horstmann.violet.framework.file.GraphFile;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.bpmn.ProcessDiagramGraph;
import com.horstmann.violet.product.diagram.classes.ClassDiagramGraph;
import com.horstmann.violet.product.diagram.activity.ActivityDiagramGraph;
import com.horstmann.violet.workspace.Workspace;
import com.horstmann.violet.workspace.editorpart.IEditorPart;

/**
 * Not a check, not run by mvn test: plays the usual gestures with a real mouse (java.awt.Robot, needs a display, e.g. xvfb-run)
 * on large generated diagrams and prints the time the event thread spends on each kind of event. Run with the test class path:
 * java -cp ... com.horstmann.violet.application.InteractionPerfBench [class|bpmn|activity|sequence]...
 */
public class InteractionPerfBench
{
    /** Time per kind of event, in ns */
    private static final Map<String, long[]> TIMES = new TreeMap<>();

    public static void main(String[] args) throws Exception
    {
        System.setProperty("java.awt.headless", "false");
        NavigationToolTest.registerBeans();
        Toolkit.getDefaultToolkit().getSystemEventQueue().push(new EventQueue()
        {
            @Override
            protected void dispatchEvent(AWTEvent event)
            {
                long a = System.nanoTime();
                super.dispatchEvent(event);
                long d = System.nanoTime() - a;
                String kind = kindOf(event);
                synchronized (TIMES)
                {
                    long[] t = TIMES.computeIfAbsent(kind, k -> new long[3]);
                    t[0] += d;
                    t[1]++;
                    t[2] = Math.max(t[2], d);
                }
            }
        });
        String[] diagrams = args.length == 0 ? new String[] { "class", "bpmn", "activity" } : args;
        for (String name : diagrams)
        {
            run(name);
        }
        System.exit(0);
    }

    private static String kindOf(AWTEvent event)
    {
        switch (event.getID())
        {
        case MouseEvent.MOUSE_MOVED:
            return "move";
        case MouseEvent.MOUSE_DRAGGED:
            return "drag";
        case MouseEvent.MOUSE_PRESSED:
            return "press";
        case MouseEvent.MOUSE_RELEASED:
            return "release";
        case MouseEvent.MOUSE_CLICKED:
            return "click";
        case MouseEvent.MOUSE_WHEEL:
            return "wheel";
        case KeyEvent.KEY_PRESSED:
        case KeyEvent.KEY_RELEASED:
        case KeyEvent.KEY_TYPED:
            return "key";
        default:
            String n = event.getClass().getName();
            if (n.equals("java.awt.event.InvocationEvent")) { Object r = event.toString(); String s = String.valueOf(r); int i = s.indexOf("runnable="); return "invocation " + (i < 0 ? "" : s.substring(i + 9).replaceAll("@.*", "").replaceAll("\\$\\$Lambda.*", "λ")); } return n;
        }
    }

    private static void run(String name) throws Exception
    {
        Workspace[] workspace = new Workspace[1];
        JFrame[] frame = new JFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            IGraph graph;
            switch (name)
            {
            case "bpmn":
                workspace[0] = new Workspace(new GraphFile(ProcessDiagramGraph.class));
                LayeredDrawingTest.fillLargeProcessDiagram(workspace[0].getEditorPart().getGraph(), 6);
                break;
            case "sequence":
                workspace[0] = new Workspace(new GraphFile(com.horstmann.violet.product.diagram.sequence.SequenceDiagramGraph.class));
                RenderingOptimizationTest.fillSequenceDiagram(workspace[0].getEditorPart().getGraph(), 6, 10);
                break;
            case "activity":
                workspace[0] = new Workspace(new GraphFile(ActivityDiagramGraph.class));
                RenderingOptimizationTest.fillActivityDiagram(workspace[0].getEditorPart().getGraph(), 40);
                break;
            default:
                workspace[0] = new Workspace(new GraphFile(ClassDiagramGraph.class));
                RenderingOptimizationTest.fillClassDiagram(workspace[0].getEditorPart().getGraph(), 15, 10, true);
            }
            frame[0] = new JFrame();
            frame[0].setContentPane(workspace[0].getAWTComponent());
            frame[0].setBounds(0, 0, 1400, 900);
            frame[0].setVisible(true);
        });
        Robot robot = new Robot();
        robot.setAutoDelay(0);
        Thread.sleep(1500);
        IEditorPart editorPart = workspace[0].getEditorPart();
        JComponent diagram = editorPart.getSwingComponent();
        Point screen = diagram.getParent().getLocationOnScreen();
        int w = diagram.getParent().getWidth();
        int h = diagram.getParent().getHeight();
        System.out.println("=== " + name + " diagram: " + editorPart.getGraph().getAllNodes().size() + " nodes, "
                + editorPart.getGraph().getAllEdges().size() + " edges");
        for (int round = 0; round < 2; round++)
        {
            boolean print = round == 1;
            // Hover across the view
            reset();
            for (int i = 0; i < 300; i++)
            {
                robot.mouseMove(screen.x + 20 + (w - 40) * i / 300, screen.y + 20 + (h - 40) * ((i * 7) % 300) / 300);
                robot.waitForIdle();
            }
            report(print, "hover 300 moves");
            // Click nodes to select them
            List<Point> nodes = visibleNodeCenters(editorPart, screen, w, h);
            reset();
            for (int i = 0; i < Math.min(15, nodes.size()); i++)
            {
                Point p = nodes.get(i);
                robot.mouseMove(p.x, p.y);
                robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
                robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
                robot.waitForIdle();
                Thread.sleep(30);
            }
            report(print, "select 15 nodes by click");
            // Drag a node not clicked just before (a press there would be a double click)
            Thread.sleep(800);
            Point p = nodes.get(nodes.size() - 1);
            robot.mouseMove(p.x, p.y);
            robot.waitForIdle();
            robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
            robot.waitForIdle();
            reset();
            for (int i = 1; i <= 100; i++)
            {
                robot.mouseMove(p.x + i * 3, p.y + i);
                robot.waitForIdle();
            }
            report(print, "drag a node 100 steps");
            robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
            robot.waitForIdle();
            robot.keyPress(KeyEvent.VK_CONTROL);
            robot.keyPress(KeyEvent.VK_Z);
            robot.keyRelease(KeyEvent.VK_Z);
            robot.keyRelease(KeyEvent.VK_CONTROL);
            robot.waitForIdle();
            Thread.sleep(300);
            // Wheel
            robot.mouseMove(screen.x + w / 2, screen.y + h / 2);
            reset();
            for (int i = 0; i < 30; i++)
            {
                robot.mouseWheel(i < 15 ? 1 : -1);
                robot.waitForIdle();
            }
            report(print, "wheel 30 notches");
            // Zoom with Ctrl + wheel
            reset();
            robot.keyPress(KeyEvent.VK_CONTROL);
            for (int i = 0; i < 8; i++)
            {
                robot.mouseWheel(i < 4 ? -1 : 1);
                robot.waitForIdle();
                Thread.sleep(50);
            }
            robot.keyRelease(KeyEvent.VK_CONTROL);
            robot.waitForIdle();
            report(print, "zoom 8 steps");
            Thread.sleep(500);
            // Lasso on an empty start (top left of the view, then across)
            robot.mouseMove(screen.x + 5, screen.y + 5);
            robot.waitForIdle();
            robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
            reset();
            for (int i = 1; i <= 60; i++)
            {
                robot.mouseMove(screen.x + 5 + i * 8, screen.y + 5 + i * 5);
                robot.waitForIdle();
            }
            robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
            robot.waitForIdle();
            report(print, "lasso 60 steps");
            // Keyboard: arrows move the selection
            reset();
            for (int i = 0; i < 20; i++)
            {
                robot.keyPress(KeyEvent.VK_RIGHT);
                robot.keyRelease(KeyEvent.VK_RIGHT);
                robot.waitForIdle();
            }
            report(print, "arrow keys 20");
            Thread.sleep(300);
            robot.mouseMove(screen.x + w - 5, screen.y + h - 5);
            robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
            robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
            robot.waitForIdle();
            Thread.sleep(300);
        }
        SwingUtilities.invokeAndWait(() -> frame[0].dispose());
    }

    private static List<Point> visibleNodeCenters(IEditorPart editorPart, Point screen, int w, int h) throws Exception
    {
        List<Point> points = new ArrayList<>();
        SwingUtilities.invokeAndWait(() -> {
            JComponent diagram = editorPart.getSwingComponent();
            Point origin = diagram.getLocationOnScreen();
            for (INode node : editorPart.getGraph().getAllNodes())
            {
                if (node.getParent() != null)
                {
                    continue;
                }
                Rectangle2D b = node.getBounds();
                Point2D c = editorPart.toComponentPoint(new Point2D.Double(b.getX() + 8, b.getY() + 8));
                int x = origin.x + (int) c.getX();
                int y = origin.y + (int) c.getY();
                if (x > screen.x + 10 && y > screen.y + 10 && x < screen.x + w - 400 && y < screen.y + h - 150)
                {
                    points.add(new Point(x, y));
                }
            }
        });
        return points;
    }

    private static void reset()
    {
        synchronized (TIMES)
        {
            TIMES.clear();
        }
    }

    private static void report(boolean print, String gesture)
    {
        if (!print)
        {
            return;
        }
        StringBuilder line = new StringBuilder(String.format(Locale.ROOT, "  %-26s", gesture));
        long total = 0;
        synchronized (TIMES)
        {
            for (Map.Entry<String, long[]> e : TIMES.entrySet())
            {
                long[] t = e.getValue();
                total += t[0];
                if (t[0] > 1_000_000)
                {
                    line.append(String.format(Locale.ROOT, " | %s %d x %.2f ms (max %.1f)", e.getKey(), t[1], t[0] / 1e6 / t[1],
                            t[2] / 1e6));
                }
            }
        }
        System.out.println(String.format(Locale.ROOT, "%s | total %.0f ms", line, total / 1e6));
    }
}
