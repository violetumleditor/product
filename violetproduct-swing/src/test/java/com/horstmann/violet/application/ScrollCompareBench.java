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
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.event.InputEvent;
import java.util.Locale;

import javax.swing.JFrame;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.RepaintManager;
import javax.swing.SwingUtilities;

import com.horstmann.violet.framework.file.GraphFile;
import com.horstmann.violet.product.diagram.classes.ClassDiagramGraph;
import com.horstmann.violet.workspace.Workspace;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;

/**
 * Not a check, not run by mvn test: the same move of the hand on the thumb of the vertical scroll bar and with the navigation tool,
 * with a real mouse (java.awt.Robot, needs a display, e.g. xvfb-run), on a large generated class diagram; prints the time of each
 * paint (the longest ones are the jolts) and the distance the view moved. Run with the test class path:
 * java -cp ... com.horstmann.violet.application.ScrollCompareBench
 */
public class ScrollCompareBench
{
    private static long paintNanos;
    private static int paints;
    private static long maxPaint;
    private static int slowPaints;

    public static void main(String[] args) throws Exception
    {
        System.setProperty("java.awt.headless", "false");
        NavigationToolTest.registerBeans();
        Workspace[] workspace = new Workspace[1];
        JFrame[] frame = new JFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            workspace[0] = new Workspace(new GraphFile(ClassDiagramGraph.class));
            RenderingOptimizationTest.fillClassDiagram(workspace[0].getEditorPart().getGraph(), 20, 30, true);
            frame[0] = new JFrame();
            frame[0].setContentPane(workspace[0].getAWTComponent());
            frame[0].setBounds(0, 0, 1400, 900);
            frame[0].setVisible(true);
            RepaintManager.setCurrentManager(new RepaintManager()
            {
                @Override
                public void paintDirtyRegions()
                {
                    long a = System.nanoTime();
                    super.paintDirtyRegions();
                    long d = System.nanoTime() - a;
                    paintNanos += d;
                    paints++;
                    maxPaint = Math.max(maxPaint, d);
                    if (d > 4_000_000)
                    {
                        slowPaints++;
                    }
                }
            });
        });
        Robot robot = new Robot();
        robot.setAutoDelay(0);
        Thread.sleep(2000);
        JScrollPane scrollPane = workspace[0].getAWTComponent().getScrollableEditorPart();
        JScrollBar bar = scrollPane.getVerticalScrollBar();
        System.out.println("view " + bar.getVisibleAmount() + " of " + bar.getMaximum() + " px");
        int hand = Integer.parseInt(System.getProperty("bench.hand", "200"));
        for (int round = 0; round < 3; round++)
        {
            Point thumb = thumbCenter(bar);
            measure(robot, "scroll bar thumb", thumb, hand, bar);
            Thread.sleep(800);
            measure(robot, "scroll bar thumb back", thumbCenter(bar), -hand, bar);
            Thread.sleep(800);
            SwingUtilities.invokeAndWait(() -> workspace[0].getSideBar().getGraphToolsBar().setSelectedTool(GraphTool.NAVIGATION_TOOL));
            Rectangle view = scrollPane.getViewport().getBounds();
            Point origin = scrollPane.getViewport().getLocationOnScreen();
            Point center = new Point(origin.x + view.width / 2, origin.y + view.height / 2 + hand / 2);
            measure(robot, "navigation tool", center, -hand, bar);
            Thread.sleep(800);
            measure(robot, "navigation tool back", new Point(center.x, center.y - hand), hand, bar);
            Thread.sleep(800);
            SwingUtilities.invokeAndWait(() -> workspace[0].getSideBar().getGraphToolsBar().setSelectedTool(GraphTool.SELECTION_TOOL));
        }
        SwingUtilities.invokeAndWait(() -> frame[0].dispose());
        System.exit(0);
    }

    private static Point thumbCenter(JScrollBar bar) throws Exception
    {
        Point[] p = new Point[1];
        SwingUtilities.invokeAndWait(() -> {
            Point s = bar.getLocationOnScreen();
            double ratio = (double) bar.getHeight() / bar.getMaximum();
            int y = (int) ((bar.getValue() + bar.getVisibleAmount() / 2.0) * ratio);
            p[0] = new Point(s.x + bar.getWidth() / 2, s.y + y);
        });
        return p[0];
    }

    private static void measure(Robot robot, String name, Point start, int dy, JScrollBar bar) throws Exception
    {
        int steps = 40;
        robot.mouseMove(start.x, start.y);
        robot.waitForIdle();
        int before = bar.getValue();
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        robot.waitForIdle();
        paintNanos = 0;
        paints = 0;
        maxPaint = 0;
        slowPaints = 0;
        for (int i = 1; i <= steps; i++)
        {
            robot.mouseMove(start.x, start.y + dy * i / steps);
            robot.waitForIdle();
        }
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        robot.waitForIdle();
        System.out.println(String.format(Locale.ROOT, "[perf] %-22s hand %4d px, view moved %5d px: %3d paints, %.2f ms each, max %.1f ms, %d over 4 ms",
                name, dy, bar.getValue() - before, paints, paints == 0 ? 0 : paintNanos / 1e6 / paints, maxPaint / 1e6, slowPaints));
    }
}
