package com.horstmann.violet.framework.util;

import java.awt.AWTEvent;
import java.awt.Color;
import java.awt.EventQueue;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.InputEvent;
import java.awt.event.InvocationEvent;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * For the maintainers, to measure where the time goes in the web version, which has no profiler at hand: started by the launch
 * argument {@code -perfOverlay} (the web page passes it when its address holds {@code perfOverlay}), it times every event of
 * the event thread since the last press of a mouse button and the editor shows the figures in a box at the top left of the
 * diagram. Nothing is measured nor shown otherwise.
 */
public final class PerfOverlay
{
    private PerfOverlay()
    {
    }

    /**
     * Starts the measures if the launch arguments ask for them
     */
    public static void installIfAsked(String[] args)
    {
        for (String anArg : args)
        {
            if ("-perfOverlay".equals(anArg))
            {
                enabled = true;
                Toolkit.getDefaultToolkit().getSystemEventQueue().push(new TimingQueue());
                javax.swing.SwingUtilities.invokeLater(() -> javax.swing.RepaintManager.setCurrentManager(new CountingRepaintManager()));
                return;
            }
        }
    }

    /**
     * @return true when measuring
     */
    public static boolean isEnabled()
    {
        return enabled;
    }

    /**
     * Counts tiles of the diagram drawn
     */
    public static void countTiles(int count)
    {
        if (enabled)
        {
            tiles += count;
        }
    }

    /**
     * Counts a repaint of the editor taken as a possible change of the graph
     */
    public static void countRevision()
    {
        if (enabled)
        {
            revisions++;
        }
    }

    /**
     * Counts a paint of the editor and its time
     */
    public static void countEditorPaint(long nanos)
    {
        if (enabled)
        {
            editorPaints++;
            editorPaintNanos += nanos;
            editorPaintMax = Math.max(editorPaintMax, nanos);
        }
    }

    /**
     * Draws the figures in a box at the top left of the visible part
     *
     * @param g2 the graphics of the editor, in its coordinates (no zoom)
     * @param visible the visible part of the editor
     */
    public static void paint(Graphics2D g2, Rectangle visible)
    {
        if (!enabled)
        {
            return;
        }
        long now = System.nanoTime();
        if (overlayImage == null || now - overlayTime > 400000000L)
        {
            overlayTime = now;
            overlayImage = renderOverlay();
        }
        g2.drawImage(overlayImage, visible.x + 6, visible.y + 6, null);
    }

    private static java.awt.image.BufferedImage renderOverlay()
    {
        List<String> lines = getLines();
        java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(760, lines.size() * 13 + 9,
                java.awt.image.BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try
        {
            g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
            int lineHeight = 13;
            int width = 0;
            for (String aLine : lines)
            {
                width = Math.max(width, g.getFontMetrics().stringWidth(aLine));
            }
            int x = 0;
            int y = 0;
            g.setColor(new Color(255, 255, 220));
            g.fillRect(0, 0, 760, lines.size() * lineHeight + 9);
            g.setColor(Color.DARK_GRAY);
            g.drawRect(x, y, width + 11, lines.size() * lineHeight + 7);
            g.setColor(Color.BLACK);
            for (int i = 0; i < lines.size(); i++)
            {
                g.drawString(lines.get(i), x + 6, y + 4 + (i + 1) * lineHeight - 3);
            }
        }
        finally
        {
            g.dispose();
        }
        return image;
    }

    private static java.awt.image.BufferedImage overlayImage;

    private static long overlayTime;

    private static synchronized List<String> getLines()
    {
        List<String> lines = new ArrayList<String>();
        double seconds = (System.nanoTime() - since) / 1e9;
        lines.add(String.format(Locale.ROOT, "since press %.1f s  editor paints %d avg %.1f max %.1f ms", seconds, editorPaints,
                editorPaints == 0 ? 0 : editorPaintNanos / 1e6 / editorPaints, editorPaintMax / 1e6));
        lines.add(String.format(Locale.ROOT, "tiles drawn %d  revisions %d  drag lag avg %.0f max %.0f ms", tiles, revisions,
                dragLags == 0 ? 0 : dragLagMillis / (double) dragLags, (double) dragLagMax));
        for (Map.Entry<String, long[]> anEntry : TIMES.entrySet())
        {
            long[] t = anEntry.getValue();
            lines.add(String.format(Locale.ROOT, "%-16s %5d  avg %6.2f  max %6.1f  total %6.0f ms", anEntry.getKey(), t[1],
                    t[0] / 1e6 / Math.max(1, t[1]), t[2] / 1e6, t[0] / 1e6));
        }
        DIRTY.entrySet().stream().sorted((a, b) -> Long.compare(b.getValue()[1], a.getValue()[1])).limit(6)
                .forEach(e -> lines.add(String.format(Locale.ROOT, "dirty %-28s %5d  %7.0f kpx", e.getKey(), e.getValue()[0],
                        e.getValue()[1] / 1000.0)));
        return lines;
    }

    private static synchronized void recordDirty(javax.swing.JComponent c, int w, int h)
    {
        String name = c.getClass().getName();
        name = name.substring(name.lastIndexOf('.') + 1);
        long[] d = DIRTY.computeIfAbsent(name, k -> new long[2]);
        d[0]++;
        d[1] += (long) w * h;
    }

    /**
     * Counts the regions asked to be painted again, by component
     */
    private static final class CountingRepaintManager extends javax.swing.RepaintManager
    {
        private final java.util.Set<String> cycleComponents = new java.util.TreeSet<String>();

        @Override
        public void addDirtyRegion(javax.swing.JComponent c, int x, int y, int w, int h)
        {
            recordDirty(c, w, h);
            String name = c.getClass().getName();
            cycleComponents.add(name.substring(name.lastIndexOf('.') + 1));
            super.addDirtyRegion(c, x, y, w, h);
        }

        @Override
        public void validateInvalidComponents()
        {
            long start = System.nanoTime();
            super.validateInvalidComponents();
            record(" validate", System.nanoTime() - start);
        }

        @Override
        public void paintDirtyRegions()
        {
            long start = System.nanoTime();
            String cycle = "cycle " + String.join("+", cycleComponents);
            cycleComponents.clear();
            super.paintDirtyRegions();
            long time = System.nanoTime() - start;
            record(" paint dirty", time);
            record(cycle.length() > 40 ? cycle.substring(0, 40) : cycle, time);
        }
    }

    private static synchronized void reset()
    {
        TIMES.clear();
        DIRTY.clear();
        since = System.nanoTime();
        tiles = 0;
        revisions = 0;
        editorPaints = 0;
        editorPaintNanos = 0;
        editorPaintMax = 0;
        dragLags = 0;
        dragLagMillis = 0;
        dragLagMax = 0;
    }

    /**
     * Records the time of a part of the work
     */
    public static void time(String kind, long nanos)
    {
        if (enabled)
        {
            record(kind, nanos);
        }
    }

    private static synchronized void record(String kind, long nanos)
    {
        long[] t = TIMES.computeIfAbsent(kind, k -> new long[3]);
        t[0] += nanos;
        t[1]++;
        t[2] = Math.max(t[2], nanos);
    }

    private static String getKind(AWTEvent event)
    {
        switch (event.getID())
        {
        case MouseEvent.MOUSE_MOVED:
            return "move";
        case MouseEvent.MOUSE_DRAGGED:
            return "drag " + event.getSource().getClass().getSimpleName();
        case MouseEvent.MOUSE_PRESSED:
            return "press";
        case MouseEvent.MOUSE_RELEASED:
            return "release";
        case MouseEvent.MOUSE_CLICKED:
            return "click";
        case MouseEvent.MOUSE_WHEEL:
            return "wheel";
        default:
            if (event instanceof InvocationEvent)
            {
                String text = event.toString();
                if (text.contains("ProcessingRunnable"))
                {
                    return "paint (all)";
                }
                if (text.contains("Timer"))
                {
                    return "timers";
                }
                return "invocation";
            }
            return event.getClass().getSimpleName();
        }
    }

    /**
     * Times each event
     */
    private static final class TimingQueue extends EventQueue
    {
        @Override
        protected void dispatchEvent(AWTEvent event)
        {
            if (event.getID() == MouseEvent.MOUSE_PRESSED)
            {
                reset();
            }
            if (event.getID() == MouseEvent.MOUSE_DRAGGED)
            {
                long lag = System.currentTimeMillis() - ((InputEvent) event).getWhen();
                synchronized (PerfOverlay.class)
                {
                    dragLags++;
                    dragLagMillis += lag;
                    dragLagMax = Math.max(dragLagMax, lag);
                }
            }
            long start = System.nanoTime();
            try
            {
                super.dispatchEvent(event);
            }
            finally
            {
                record(getKind(event), System.nanoTime() - start);
            }
        }
    }

    private static volatile boolean enabled;

    private static final Map<String, long[]> TIMES = new TreeMap<String, long[]>();

    private static final Map<String, long[]> DIRTY = new TreeMap<String, long[]>();

    private static long since = System.nanoTime();

    private static int tiles;

    private static int revisions;

    private static int editorPaints;

    private static long editorPaintNanos;

    private static long editorPaintMax;

    private static int dragLags;

    private static long dragLagMillis;

    private static long dragLagMax;
}
