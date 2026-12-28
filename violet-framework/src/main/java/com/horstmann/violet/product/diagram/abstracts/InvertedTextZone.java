/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.abstracts;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.NoninvertibleTransformException;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.common.IStrokeNode;

/**
 * The zone of a drawing of a graph where the texts are drawn white: upon the nodes filled with their border color (the third
 * choice of a palette color), which is dark. Any text, whatever its color, whatever element it belongs to, is drawn white on
 * the part of it lying there, and keeps its own color elsewhere: a text may straddle several zones.
 * <p>
 * Nothing is asked to the nodes: each filled node is drawn off screen with the nodes around it, without any text, and its zone is
 * made of the pixels showing its fill color. A node or a child drawn upon it with a background of its own is thus left out,
 * and the zone follows any shape (triangle, ellipse, rounded corners).
 * <p>
 * Opened by AbstractGraph for each drawing (nested drawings open their own), read by MultiLineString. The off-screen drawings
 * of the graph that make the zones draw no text and make no zone.
 * <p>
 * Computed only where a visible text asks for it, from the filled nodes its box touches: a drawing of many filled nodes and
 * few texts (a pixel art made of rectangles) computes no zone at all.
 */
public final class InvertedTextZone
{

    private InvertedTextZone(IGraph graph, AffineTransform graphToDevice)
    {
        this.graph = graph;
        this.graphToDevice = graphToDevice;
    }

    /**
     * Opens the zone of a drawing of the graph. To close with {@link #end()}.
     *
     * @param graph the graph about to be drawn
     * @param g2 its graphics, in graph coordinates
     */
    static void begin(IGraph graph, Graphics2D g2)
    {
        Deque<InvertedTextZone> stack = STACK.get();
        InvertedTextZone current = stack.peek();
        if (current != null && (current == MASKING || current.isProbe))
        {
            // The drawings made inside an off-screen drawing or a probe are part of it
            stack.push(current);
            return;
        }
        stack.push(new InvertedTextZone(graph, g2.getTransform()));
    }

    /**
     * Draws the elements off screen to know where they draw a visible text (a text that isn't blank). Nothing is computed nor
     * remembered meanwhile.
     *
     * @param graph the graph
     * @param isDrawn the elements to look at
     * @return the boxes of their texts that aren't blank, on the graph, with the gap a white part keeps around them
     */
    static List<Rectangle2D> getVisibleTextAreas(IGraph graph, Predicate<Object> isDrawn)
    {
        InvertedTextZone probe = new InvertedTextZone(graph, new AffineTransform());
        probe.isProbe = true;
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        Deque<InvertedTextZone> stack = STACK.get();
        stack.push(probe);
        try
        {
            graph.draw(g2, isDrawn);
        }
        finally
        {
            stack.pop();
            g2.dispose();
        }
        return probe.textAreas;
    }

    /**
     * @return true while the graph is drawn to know where it draws texts ({@link #getVisibleTextAreas(IGraph, Predicate)}): a
     *         visible text then only tells it with {@link #reportVisibleText(Graphics2D, Rectangle2D)} and draws nothing
     */
    public static boolean isProbing()
    {
        InvertedTextZone current = STACK.get().peek();
        return current != null && current.isProbe;
    }

    /**
     * Tells the probe in progress where a visible text is drawn, see {@link #isProbing()}
     *
     * @param g2 the graphics the text is drawn with
     * @param bounds its box, in the user space of the graphics
     */
    public static void reportVisibleText(Graphics2D g2, Rectangle2D bounds)
    {
        InvertedTextZone current = STACK.get().peek();
        if (current == null || !current.isProbe)
        {
            return;
        }
        try
        {
            AffineTransform userToGraph = current.graphToDevice.createInverse();
            userToGraph.concatenate(g2.getTransform());
            current.textAreas.add(userToGraph.createTransformedShape(bounds).getBounds2D());
        }
        catch (NoninvertibleTransformException e)
        {
            // Not drawn
        }
    }

    /**
     * Closes the zone opened last
     */
    static void end()
    {
        STACK.get().pop();
    }

    /**
     * @return true while the graph is drawn off screen to find the zones: texts are not drawn then, nor remembered where they
     *         are
     */
    public static boolean isMasking()
    {
        return STACK.get().peek() == MASKING;
    }

    /**
     * @param g2 the graphics a text is drawn with, its transform being any one (a child drawn by its parent, a turned text)
     * @param bounds where the text is drawn, in the user space of the graphics
     * @return the zone where it must be drawn white, in the user space of the graphics; null if none touches it
     */
    public static Shape getZone(Graphics2D g2, Rectangle2D bounds)
    {
        InvertedTextZone current = STACK.get().peek();
        if (current == null || current == MASKING || current.isProbe)
        {
            return null;
        }
        try
        {
            AffineTransform userToGraph = current.graphToDevice.createInverse();
            userToGraph.concatenate(g2.getTransform());
            Shape zone = current.getZoneAround(userToGraph.createTransformedShape(bounds).getBounds2D());
            if (zone == null)
            {
                return null;
            }
            return userToGraph.createInverse().createTransformedShape(zone);
        }
        catch (NoninvertibleTransformException e)
        {
            return null;
        }
    }

    /**
     * @param area a part of the graph, in graph coordinates
     * @return the zone of the filled nodes there, in graph coordinates; null if none touches it
     */
    private Shape getZoneAround(Rectangle2D area)
    {
        if (this.filledNodes == null)
        {
            this.filledNodes = new ArrayList<INode>();
            this.filledBounds = new ArrayList<Rectangle2D>();
            for (INode aNode : this.graph.getAllNodes())
            {
                if (getFill(aNode) != null)
                {
                    this.filledNodes.add(aNode);
                    this.filledBounds.add(getBoundsOnGraph(aNode));
                }
            }
        }
        Path2D zone = null;
        for (int i = 0; i < this.filledNodes.size(); i++)
        {
            Rectangle2D bounds = this.filledBounds.get(i);
            if (!area.intersects(bounds))
            {
                continue;
            }
            INode aNode = this.filledNodes.get(i);
            double scale = getMaskScale(bounds);
            List<Object> key = List.of(ZONE_KEY, scale);
            Path2D nodeZone = (Path2D) GeometryCache.get(aNode, key);
            if (nodeZone == null)
            {
                nodeZone = computeNodeZone(this.graph, bounds, getFill(aNode), scale);
                GeometryCache.put(aNode, key, nodeZone);
            }
            if (!nodeZone.intersects(area))
            {
                continue;
            }
            if (zone == null)
            {
                zone = new Path2D.Double(Path2D.WIND_NON_ZERO);
            }
            zone.append(nodeZone, false);
        }
        return zone;
    }

    /**
     * @return true if the node is filled with its border color: the texts lying upon it are drawn white
     */
    static boolean isFilled(INode node)
    {
        return getFill(node) != null;
    }

    /**
     * @return the color of a node filled with its border color, null if it isn't
     */
    private static Color getFill(INode node)
    {
        if (!(node instanceof IColorable) || node instanceof IStrokeNode)
        {
            return null;
        }
        Color background = ((IColorable) node).getBackgroundColor();
        Color border = ((IColorable) node).getBorderColor();
        return background != null && background.getAlpha() == 255 && background.equals(border) ? background : null;
    }

    private Rectangle2D getBoundsOnGraph(INode node)
    {
        Point2D location = node.getLocationOnGraph();
        Rectangle2D bounds = node.getBounds();
        return new Rectangle2D.Double(location.getX() - 1, location.getY() - 1, bounds.getWidth() + 2, bounds.getHeight() + 2);
    }

    /**
     * @return pixels of the mask per graph unit: those of the screen (whole), fewer for a huge node
     */
    private double getMaskScale(Rectangle2D bounds)
    {
        double scale = Math.min(MAX_SCALE, Math.max(1, Math.ceil(Math.sqrt(Math.abs(this.graphToDevice.getDeterminant())))));
        while (scale > MIN_SCALE && bounds.getWidth() * bounds.getHeight() * scale * scale > MAX_PIXELS)
        {
            scale /= 2;
        }
        return scale;
    }

    /**
     * Draws the nodes lying in these bounds, without their texts, and keeps the pixels of the fill color
     *
     * @return the zone in graph coordinates, made of rectangles
     */
    private Path2D computeNodeZone(IGraph graph, Rectangle2D bounds, Color fill, double scale)
    {
        int width = Math.max(1, (int) Math.ceil(bounds.getWidth() * scale));
        int height = Math.max(1, (int) Math.ceil(bounds.getHeight() * scale));
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        Deque<InvertedTextZone> stack = STACK.get();
        stack.push(MASKING);
        try
        {
            g2.scale(scale, scale);
            g2.translate(-bounds.getX(), -bounds.getY());
            g2.clip(bounds);
            graph.draw(g2, anElement -> anElement instanceof INode);
        }
        finally
        {
            stack.pop();
            g2.dispose();
        }
        return toPath(image, fill, bounds.getX(), bounds.getY(), scale);
    }

    /**
     * @return the pixels of the fill color, as rectangles in graph coordinates; the rows having the same runs make one
     *         rectangle
     */
    private Path2D toPath(BufferedImage image, Color fill, double x0, double y0, double scale)
    {
        Path2D path = new Path2D.Double(Path2D.WIND_NON_ZERO);
        int[] row = new int[image.getWidth()];
        int[] previousRuns = new int[0];
        int startY = 0;
        for (int y = 0; y < image.getHeight(); y++)
        {
            image.getRGB(0, y, row.length, 1, row, 0, row.length);
            int[] runs = getRuns(row, fill);
            if (!Arrays.equals(runs, previousRuns))
            {
                appendRuns(path, previousRuns, startY, y, x0, y0, scale);
                previousRuns = runs;
                startY = y;
            }
        }
        appendRuns(path, previousRuns, startY, image.getHeight(), x0, y0, scale);
        return path;
    }

    /**
     * @return the start and end (excluded) of each run of pixels of the fill color
     */
    private int[] getRuns(int[] row, Color fill)
    {
        int[] runs = new int[row.length + 1];
        int count = 0;
        int start = -1;
        for (int x = 0; x <= row.length; x++)
        {
            boolean isFill = x < row.length && isFill(row[x], fill);
            if (isFill && start < 0)
            {
                start = x;
            }
            else if (!isFill && start >= 0)
            {
                runs[count++] = start;
                runs[count++] = x;
                start = -1;
            }
        }
        return Arrays.copyOf(runs, count);
    }

    private boolean isFill(int argb, Color fill)
    {
        return (argb >>> 24) == 255 && Math.abs(((argb >> 16) & 0xFF) - fill.getRed()) <= COLOR_TOLERANCE
                && Math.abs(((argb >> 8) & 0xFF) - fill.getGreen()) <= COLOR_TOLERANCE
                && Math.abs((argb & 0xFF) - fill.getBlue()) <= COLOR_TOLERANCE;
    }

    private void appendRuns(Path2D path, int[] runs, int startY, int endY, double x0, double y0, double scale)
    {
        for (int i = 0; i < runs.length; i += 2)
        {
            path.append(new Rectangle2D.Double(x0 + runs[i] / scale, y0 + startY / scale, (runs[i + 1] - runs[i]) / scale,
                    (endY - startY) / scale), false);
        }
    }

    /** The graph drawn */
    private final IGraph graph;
    /** The transform of the graphics when the graph started to be drawn */
    private final AffineTransform graphToDevice;
    /** The nodes filled with their border color, and their bounds on the graph; found at the first text asking for a zone */
    private List<INode> filledNodes;
    private List<Rectangle2D> filledBounds;
    /** True for a drawing that only looks for visible texts, see {@link #getVisibleTextAreas(IGraph, Predicate)} */
    private boolean isProbe;
    /** Filled by a probe's texts */
    private final List<Rectangle2D> textAreas = new ArrayList<Rectangle2D>();

    /** Marks the off-screen drawings that find the zones */
    private static final InvertedTextZone MASKING = new InvertedTextZone(null, new AffineTransform());
    /** The zones of the drawings in progress on this thread, the innermost first */
    private static final ThreadLocal<Deque<InvertedTextZone>> STACK = ThreadLocal.withInitial(ArrayDeque::new);
    private static final Object ZONE_KEY = new Object();
    private static final double MAX_SCALE = 4;
    private static final double MIN_SCALE = 0.125;
    private static final double MAX_PIXELS = 4_000_000;
    /** The edges of a fill, antialiased, are not part of it */
    private static final int COLOR_TOLERANCE = 8;

}
