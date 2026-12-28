/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.shape.library.vector;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.Paint;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.horstmann.violet.framework.shape.AbstractShape;
import com.horstmann.violet.framework.shape.IShape;
import com.horstmann.violet.framework.shape.ShapeColors;
import com.horstmann.violet.framework.shape.ShapeTextZone;
import com.horstmann.violet.framework.util.SmoothImage;

/**
 * A shape drawn by vector paths ({@link VectorFigure}s): what the user libraries hold, made by the import of a Visio stencil or
 * by adding elements of a diagram. Its figures are given in fractions of its size, so it stretches with the node; it has no
 * contour (links stop on what is drawn), at most one text zone (below it, or inside it), no pin nor handle. It splits into the
 * shapes it was made of (see {@link #getParts()}), as a group in Visio.
 */
public class VectorShape extends AbstractShape
{
    /**
     * @param figures in drawing order
     */
    public VectorShape(Identity identity, Role role, List<ShapeTextZone> textZones, List<VectorFigure> figures)
    {
        super(identity, role, textZones, List.of());
        this.figures = List.copyOf(figures);
    }

    /**
     * An imported shape may be made a container, its lines given a style
     */
    @Override
    public boolean isRestylable()
    {
        return true;
    }

    /**
     * @return the figures, in drawing order
     */
    public List<VectorFigure> getFigures()
    {
        return this.figures;
    }

    @Override
    protected void forgetPlacement()
    {
        super.forgetPlacement();
        this.placedFigures = null;
        this.innerLines = null;
        this.fills = null;
        this.drawnArea = null;
        this.parts = null;
    }

    /**
     * @return the paths of the figures at the current size, in drawing order
     */
    private List<Path2D> getPlacedFigures()
    {
        if (this.placedFigures == null)
        {
            AffineTransform toSize = AffineTransform.getScaleInstance(getWidth(), getHeight());
            List<Path2D> placed = new ArrayList<Path2D>();
            for (VectorFigure aFigure : this.figures)
            {
                Path2D path = new Path2D.Double(aFigure.path(), toSize);
                path.setWindingRule(Path2D.WIND_EVEN_ODD);
                placed.add(path);
            }
            this.placedFigures = placed;
        }
        return this.placedFigures;
    }

    /**
     * @return the figures having lines, as one path
     */
    private Path2D getInnerLines()
    {
        if (this.innerLines == null)
        {
            Path2D.Double lines = new Path2D.Double();
            List<Path2D> placed = getPlacedFigures();
            for (int i = 0; i < this.figures.size(); i++)
            {
                if (this.figures.get(i).line() != null)
                {
                    lines.append(placed.get(i), false);
                }
            }
            this.innerLines = lines;
        }
        return this.innerLines;
    }

    /**
     * @return the areas filled: the filled figures, the boxes of the pictures
     */
    private List<Area> getFills()
    {
        if (this.fills == null)
        {
            List<Area> areas = new ArrayList<Area>();
            List<Path2D> placed = getPlacedFigures();
            for (int i = 0; i < this.figures.size(); i++)
            {
                VectorFigure aFigure = this.figures.get(i);
                if (aFigure.image() != null)
                {
                    areas.add(new Area(placed.get(i).getBounds2D()));
                }
                else if (aFigure.fill() != null)
                {
                    areas.add(new Area(placed.get(i)));
                }
            }
            this.fills = areas;
        }
        return this.fills;
    }

    /**
     * No contour: links stop on what is drawn, the node's frame catches the mouse
     */
    @Override
    public Path2D getOutline()
    {
        return new Path2D.Double();
    }

    @Override
    public Area getDrawnArea()
    {
        if (this.drawnArea == null)
        {
            Area area = new Area();
            Stroke line = new BasicStroke(DRAWN_LINE_WIDTH, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
            area.add(new Area(line.createStrokedShape(getInnerLines())));
            for (Area aFill : getFills())
            {
                area.add(aFill);
            }
            this.drawnArea = area;
        }
        return this.drawnArea;
    }

    /**
     * Inside: the whole shape, 6 px off its left and right sides, as every text in an element; outside: the whole shape, the text
     * being placed beside it at its own size
     */
    @Override
    public List<Rectangle2D> getTextZoneAreas()
    {
        double w = getWidth();
        double h = getHeight();
        double margin = Math.min(TEXT_MARGIN, w / 4);
        List<Rectangle2D> areas = new ArrayList<Rectangle2D>();
        for (ShapeTextZone aZone : getTextZones())
        {
            areas.add(aZone.isOutside() ? new Rectangle2D.Double(0, 0, w, h)
                    : new Rectangle2D.Double(margin, 0, Math.max(4, w - 2 * margin), h));
        }
        return areas;
    }

    /**
     * Draws the figures in their order: in their own colors while the node keeps the default colors, else in the colors chosen
     * for it (lines in the line color, fills as tints of it, darker where the figure was darker), so that the shape follows the
     * style of the diagram like the others
     */
    @Override
    public void draw(Graphics2D g2, AffineTransform toGraph, ShapeColors colors)
    {
        Color oldColor = g2.getColor();
        Stroke base = g2.getStroke();
        float baseWidth = base instanceof BasicStroke ? ((BasicStroke) base).getLineWidth() : 1f;
        boolean isOwnColors = colors.defaultColors();
        List<Path2D> placed = getPlacedFigures();
        for (int i = 0; i < this.figures.size(); i++)
        {
            VectorFigure aFigure = this.figures.get(i);
            Path2D local = placed.get(i);
            if (aFigure.image() != null)
            {
                drawPicture(g2, aFigure.image().getSmoothImage(), local.getBounds2D(), toGraph);
                continue;
            }
            Shape path = toGraph.createTransformedShape(local);
            if (aFigure.fill() != null)
            {
                if (isOwnColors && aFigure.gradient() != null)
                {
                    Paint oldPaint = g2.getPaint();
                    g2.setPaint(createGradientPaint(aFigure.gradient(), local, toGraph));
                    g2.fill(path);
                    g2.setPaint(oldPaint);
                }
                else
                {
                    g2.setColor(isOwnColors ? aFigure.fill() : getTint(aFigure.fill(), colors.background(), colors.line()));
                    g2.fill(path);
                }
            }
            if (aFigure.line() != null)
            {
                g2.setColor(isOwnColors ? aFigure.line() : colors.line());
                float width = (float) Math.max(0.25, baseWidth * aFigure.weight());
                if (colors.lineStyle() != null)
                {
                    // Chosen by the user for every line, as for the basic shapes
                    g2.setStroke(colors.lineStyle().getStroke(width));
                }
                else
                {
                    g2.setStroke(aFigure.dashed()
                            ? new BasicStroke(width, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10f,
                                    new float[] { 3 * width, 2 * width }, 0f)
                            : new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                }
                g2.draw(path);
                g2.setStroke(base);
            }
        }
        g2.setColor(oldColor);
    }

    /**
     * Draws a picture stretched to its box
     */
    private void drawPicture(Graphics2D g2, SmoothImage image, Rectangle2D box, AffineTransform toGraph)
    {
        if (image == null || box.getWidth() <= 0 || box.getHeight() <= 0)
        {
            return;
        }
        // Shrunk smoothly to the pixels it covers on the device (a one step shrink skips pixels and looks jagged)
        AffineTransform saved = g2.getTransform();
        g2.transform(toGraph);
        image.draw(g2, box);
        g2.setTransform(saved);
    }

    /**
     * @return the paint of a gradient across a figure: along its angle, from one side of the figure's box to the other
     */
    private Paint createGradientPaint(VectorFigure.Gradient gradient, Path2D figure, AffineTransform toGraph)
    {
        Rectangle2D box = figure.getBounds2D();
        double dx = Math.cos(gradient.angle());
        double dy = Math.sin(gradient.angle());
        double half = (Math.abs(dx) * box.getWidth() + Math.abs(dy) * box.getHeight()) / 2;
        Point2D start = toGraph.transform(new Point2D.Double(box.getCenterX() - dx * half, box.getCenterY() - dy * half), null);
        Point2D end = toGraph.transform(new Point2D.Double(box.getCenterX() + dx * half, box.getCenterY() + dy * half), null);
        if (start.distance(end) < 1e-6)
        {
            return gradient.colors().get(0);
        }
        return new LinearGradientPaint(start, end, gradient.positions(), gradient.colors().toArray(new Color[0]));
    }

    /**
     * @return the color a fill takes in the colors chosen for the node: between the background (white figure) and the line color
     *         (black figure), after its lightness; its transparency kept
     */
    private Color getTint(Color original, Color background, Color line)
    {
        double lightness = (0.299 * original.getRed() + 0.587 * original.getGreen() + 0.114 * original.getBlue()) / 255;
        double ratio = 1 - lightness;
        return new Color((int) Math.round(background.getRed() + (line.getRed() - background.getRed()) * ratio),
                (int) Math.round(background.getGreen() + (line.getGreen() - background.getGreen()) * ratio),
                (int) Math.round(background.getBlue() + (line.getBlue() - background.getBlue()) * ratio),
                // A transparent background lets the lightest parts of the figure show what lies behind
                (int) Math.round(original.getAlpha() * (ratio + (1 - ratio) * background.getAlpha() / 255.0)));
    }

    /**
     * The shapes this one splits into, as a group in Visio: the figures are grouped by the shape they come from one level below
     * the group holding them all (their parts "0.1", "0.2.0", "0.2.1" give "0.1" and "0.2", the latter splitting again into its
     * two shapes; the figures of the group itself, "0", make one more). Figures of an unknown part each make a part of their own.
     * Each part draws its figures exactly where this shape draws them at its current size: its bounds lie in this shape, its
     * size rounded to the thousandth of a pixel, its center exact.
     *
     * @return the parts, in drawing order; empty when the shape can't be split
     */
    @Override
    public List<IShape> getParts()
    {
        if (this.parts == null)
        {
            this.parts = createParts();
        }
        return this.parts;
    }

    private List<IShape> createParts()
    {
        List<List<Integer>> groups = getPartIndexes();
        List<IShape> result = new ArrayList<IShape>();
        if (groups.size() <= 1)
        {
            return result;
        }
        double w = getWidth();
        double h = getHeight();
        VectorShapeWriter writer = new VectorShapeWriter();
        for (List<Integer> aGroup : groups)
        {
            Rectangle2D box = null;
            for (int index : aGroup)
            {
                Rectangle2D figureBox = this.figures.get(index).path().getBounds2D();
                box = box == null ? figureBox : box.createUnion(figureBox);
            }
            // A line alone still gets a little room across it
            double minWidth = Math.min(1, MIN_PART_SIZE / w);
            double minHeight = Math.min(1, MIN_PART_SIZE / h);
            if (box.getWidth() < minWidth)
            {
                box = new Rectangle2D.Double(box.getCenterX() - minWidth / 2, box.getY(), minWidth, box.getHeight());
            }
            if (box.getHeight() < minHeight)
            {
                box = new Rectangle2D.Double(box.getX(), box.getCenterY() - minHeight / 2, box.getWidth(), minHeight);
            }
            AffineTransform toPart = new AffineTransform(1 / box.getWidth(), 0, 0, 1 / box.getHeight(),
                    -box.getX() / box.getWidth(), -box.getY() / box.getHeight());
            List<String> figureLines = new ArrayList<String>();
            for (int index : aGroup)
            {
                VectorFigure aFigure = this.figures.get(index);
                figureLines.add(writer.formatFigure(new Path2D.Double(aFigure.path(), toPart), aFigure.fill(), aFigure.line(),
                        aFigure.weight(), aFigure.dashed(), aFigure.gradient(),
                        aFigure.image() == null ? null : aFigure.image().getPng(), aFigure.part(), PART_DECIMALS));
            }
            double partWidth = roundToThousandth(box.getWidth() * w);
            double partHeight = roundToThousandth(box.getHeight() * h);
            IShape part = VectorShapeReader.readShape(writer.withFigures(getSource(), figureLines, partWidth, partHeight));
            if (part == null)
            {
                continue;
            }
            part.setSize(partWidth, partHeight);
            if (part instanceof VectorShape)
            {
                ((VectorShape) part).setLocationInParent(box.getCenterX() * w - partWidth / 2, box.getCenterY() * h - partHeight / 2);
            }
            result.add(part);
        }
        return List.copyOf(result);
    }

    /**
     * @return the indexes of the figures of each part, in drawing order; a single part when the drawing can't be split
     */
    private List<List<Integer>> getPartIndexes()
    {
        List<String[]> paths = new ArrayList<String[]>();
        int prefix = Integer.MAX_VALUE;
        String[] first = null;
        for (VectorFigure aFigure : this.figures)
        {
            String[] path = aFigure.part() == null ? null : aFigure.part().split("\\.");
            paths.add(path);
            if (path == null)
            {
                continue;
            }
            if (first == null)
            {
                first = path;
                prefix = path.length;
                continue;
            }
            int common = 0;
            while (common < prefix && common < path.length && path[common].equals(first[common]))
            {
                common++;
            }
            prefix = common;
        }
        Map<String, List<Integer>> groups = new LinkedHashMap<String, List<Integer>>();
        for (int i = 0; i < paths.size(); i++)
        {
            String[] path = paths.get(i);
            String key = path == null ? "#" + i : path.length > prefix ? path[prefix] : "";
            groups.computeIfAbsent(key, k -> new ArrayList<Integer>()).add(i);
        }
        return new ArrayList<List<Integer>>(groups.values());
    }

    /**
     * @return the value to the thousandth, so that the parts of a shape fall exactly where computing errors would leave them a hair
     *         away
     */
    private double roundToThousandth(double value)
    {
        return Math.round(value * 1000) / 1000.0;
    }

    /** Width of the lines in the drawn area: a link stops on a thin line, not across it */
    private static final float DRAWN_LINE_WIDTH = 1.5f;

    /** Space between a text inside the shape and its left and right sides */
    private static final double TEXT_MARGIN = 6;

    /** Least width or height of a part, in pixels: a line gets a little room across it */
    private static final double MIN_PART_SIZE = 4;

    /** Decimals of the coordinates of a part, which would otherwise lose a little at each split */
    private static final int PART_DECIMALS = 7;

    private final List<VectorFigure> figures;
    private List<Path2D> placedFigures;
    private Path2D innerLines;
    private List<Area> fills;
    private Area drawnArea;
    private List<IShape> parts;
}
