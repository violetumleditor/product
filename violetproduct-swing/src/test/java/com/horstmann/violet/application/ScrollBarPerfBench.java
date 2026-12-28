/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application;

import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.event.InputEvent;
import java.io.File;
import java.util.Locale;

import javax.swing.JFrame;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.RepaintManager;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.horstmann.violet.framework.file.GraphFile;
import com.horstmann.violet.framework.file.LocalFile;
import com.horstmann.violet.workspace.Workspace;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;

/**
 * Not a check: drags the thumb of the scroll bars with a real mouse (java.awt.Robot, needs a display), then the view with the
 * navigation tool, and prints the paints and their times, on -Dviolet.bench.file (a .violet.html). Run alone:
 * xvfb-run mvn test -pl violetproduct-swing -Dtest=ScrollBarPerfBench -Dviolet.bench.file=...
 */
class ScrollBarPerfBench
{
    private static long paintNanos;
    private static int paints;
    private static long maxPaint;

    static
    {
        // The build runs the tests headless: this one needs the display given by xvfb-run
        if (System.getenv("DISPLAY") != null)
        {
            System.setProperty("java.awt.headless", "false");
        }
    }

    @BeforeAll
    static void registerBeans()
    {
        NavigationToolTest.registerBeans();
    }

    @Test
    void printScrollTimes() throws Exception
    {
        String path = System.getProperty("violet.bench.file", System.getenv("VIOLET_BENCH_FILE"));
        if (path == null || java.awt.GraphicsEnvironment.isHeadless())
        {
            return;
        }
        File copy = File.createTempFile("bench", ".violet.html");
        copy.deleteOnExit();
        java.nio.file.Files.copy(new File(path).toPath(), copy.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        Workspace[] workspace = new Workspace[1];
        JFrame[] frame = new JFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            try
            {
                workspace[0] = new Workspace(new GraphFile(new LocalFile(copy)));
            }
            catch (java.io.IOException e)
            {
                throw new java.io.UncheckedIOException(e);
            }
            frame[0] = new JFrame();
            frame[0].setContentPane(workspace[0].getAWTComponent());
            frame[0].setBounds(0, 0, 1200, 800);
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
                }
            });
        });
        Robot robot = new Robot();
        robot.setAutoDelay(0);
        Thread.sleep(1500);
        JScrollPane scrollPane = workspace[0].getAWTComponent().getScrollableEditorPart();
        for (int round = 0; round < 3; round++)
        {
            // Thumb of the vertical scroll bar
            JScrollBar bar = scrollPane.getVerticalScrollBar();
            Point thumb = thumbCenter(bar);
            measure(robot, "scroll bar thumb", thumb, 0, Math.min(300, bar.getHeight() / 2), bar, scrollPane);
            Thread.sleep(800);
            measure(robot, "scroll bar thumb back", thumbCenter(bar), 0, -Math.min(300, bar.getHeight() / 2), bar, scrollPane);
            Thread.sleep(800);
            // The same move of the view with the navigation tool
            SwingUtilities.invokeAndWait(() -> workspace[0].getSideBar().getGraphToolsBar().setSelectedTool(GraphTool.NAVIGATION_TOOL));
            Rectangle view = scrollPane.getViewport().getBounds();
            Point origin = scrollPane.getViewport().getLocationOnScreen();
            Point center = new Point(origin.x + view.width / 2, origin.y + view.height / 2);
            int distance = (int) Math.round(Math.min(300, bar.getHeight() / 2) * (double) bar.getMaximum() / bar.getHeight());
            measure(robot, "navigation tool", center, 0, -Math.min(distance, view.height / 2 - 20), bar, scrollPane);
            Thread.sleep(800);
            measure(robot, "navigation tool back", center, 0, Math.min(distance, view.height / 2 - 20), bar, scrollPane);
            Thread.sleep(800);
            SwingUtilities.invokeAndWait(() -> workspace[0].getSideBar().getGraphToolsBar().setSelectedTool(GraphTool.SELECTION_TOOL));
        }
        SwingUtilities.invokeAndWait(() -> frame[0].dispose());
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

    private static void measure(Robot robot, String name, Point start, int dx, int dy, JScrollBar bar, JScrollPane scrollPane)
            throws Exception
    {
        int steps = 60;
        robot.mouseMove(start.x, start.y);
        robot.waitForIdle();
        int before = bar.getValue();
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        robot.waitForIdle();
        paintNanos = 0;
        paints = 0;
        maxPaint = 0;
        long a = System.nanoTime();
        int lags = 0;
        for (int i = 1; i <= steps; i++)
        {
            robot.mouseMove(start.x + dx * i / steps, start.y + dy * i / steps);
            long s = System.nanoTime();
            robot.waitForIdle();
            if (System.nanoTime() - s > 16_000_000)
            {
                lags++;
            }
        }
        long total = System.nanoTime() - a;
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        robot.waitForIdle();
        System.out.println(String.format(Locale.ROOT,
                "[perf] %-22s moved %5d px: %6.1f ms for %d steps, %3d paints (%.2f ms each, max %.1f), %d steps over 16 ms",
                name, bar.getValue() - before, total / 1e6, steps, paints, paints == 0 ? 0 : paintNanos / 1e6 / paints, maxPaint / 1e6,
                lags));
    }
}
