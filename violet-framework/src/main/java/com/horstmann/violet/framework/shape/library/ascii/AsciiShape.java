/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.shape.library.ascii;

import java.awt.Color;
import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.horstmann.violet.framework.shape.AbstractShape;
import com.horstmann.violet.framework.shape.ShapeColors;
import com.horstmann.violet.framework.shape.ShapeConnectionPin;
import com.horstmann.violet.framework.shape.ShapeHandle;
import com.horstmann.violet.framework.shape.ShapeLabel;
import com.horstmann.violet.framework.shape.ShapeTextZone;

/**
 * A shape drawn in ASCII in a library file (read by {@link AsciiShapeReader}): its contour, inner lines, fills, text zones,
 * fixed labels, pins and handles, in character cells; {@link AsciiShapeGeometry} places them at the size of the node. Each column
 * (and row) of the drawing stretches with the size, except between two "=" of its ruler (fixed size) and where a handle puts it.
 */
public class AsciiShape extends AbstractShape
{
    /** Share of the line color in the tints of the fills ( % and : ) */
    private static final double MEDIUM_TINT = 0.45;
    private static final double LIGHT_TINT = 0.16;

    /** Kind of a vertex of the contour or of an inner line */
    enum VertexKind
    {
        SHARP, ROUND, SMOOTH
    }

    /** A turning point of a line, in cells */
    record Vertex(int column, int row, VertexKind kind)
    {
    }

    /** An inner line, from one vertex to the next */
    record Chain(List<Vertex> vertices, boolean closed)
    {
    }

    /** A text zone, from its opening to its closing bracket, inside the drawing or outside one of its sides */
    record Zone(String name, int justification, int firstColumn, int lastColumn, int firstRow, int lastRow, ShapeTextZone.Side side)
    {
    }

    /** How an area is filled */
    enum FillKind
    {
        /** with the line color ( @ ) */
        SOLID,
        /** with a medium tint of the line color ( % ) */
        MEDIUM,
        /** with a light tint of the line color ( : ) */
        LIGHT
    }

    /** An area filled: the line around a fill character, without the closed lines lying inside it */
    record Fill(List<Vertex> polygon, List<List<Vertex>> holes, FillKind kind)
    {
    }

    /** An arrow head at the end of a line, pointing toward (dx, dy) */
    record Arrow(int column, int row, int dx, int dy)
    {
    }

    /** A cell of the drawing: a filled cell ( # ) or a dot ( o ) */
    record Spot(int column, int row)
    {
    }

    /** A fixed label, in cells */
    record Label(String text, int firstColumn, int lastColumn, int row)
    {
    }

    /**
     * A pin, in cells
     *
     * @param dx direction outwards, -1, 0 or 1
     * @param dy direction outwards, -1, 0 or 1
     * @param name the label touching it, or null
     * @param role the label touching the other end of its leg, or null
     */
    record Pin(int column, int row, int dx, int dy, String name, String role)
    {
    }

    /**
     * A handle: a column (axis x) or row (axis y) of the drawing that follows it
     *
     * @param indexes one, or two that move as mirrors
     * @param defaultValue position at creation, as a fraction of the size
     * @param min lowest fraction allowed
     * @param max highest fraction allowed
     * @param at row (axis x) or column (axis y) where the handle is drawn
     */
    record Guide(char letter, boolean horizontal, List<Integer> indexes, double defaultValue, double min, double max, int at)
    {
        boolean isMirrored()
        {
            return this.indexes.size() > 1;
        }
    }

    /**
     * What the drawing says besides its cells
     *
     * @param smooth true if the soft corners become curves through the middle of their sides ("smoothing: yes")
     * @param cornerRadius radius of the rounded corners in pixels ("radius"), negative to take it from the size of a cell
     * @param unitX width of a column of the fixed parts ("step"), 0 to take it from the size at creation
     * @param unitY height of a row of the fixed parts, 0 to take it from the size at creation
     * @param contourLinked true if links attach anywhere on the contour even though it has pins ("links: contour")
     */
    record Settings(boolean smooth, double cornerRadius, double unitX, double unitY, boolean contourLinked)
    {
    }

    /**
     * @param drawing the drawing read, in cells
     */
    AsciiShape(Identity identity, Role role, List<ShapeTextZone> textZones, List<ShapeLabel> labels, Settings settings,
            AsciiShapeReader drawing)
    {
        super(identity, role, textZones, labels);
        this.settings = settings;
        this.point = drawing.isPoint();
        this.columnRuler = drawing.getColumnRuler();
        this.rowRuler = drawing.getRowRuler();
        this.contour = List.copyOf(drawing.getContour());
        this.innerLines = List.copyOf(drawing.getInnerLines());
        this.zones = List.copyOf(drawing.getZones());
        this.cellLabels = List.copyOf(drawing.getLabels());
        this.pins = List.copyOf(drawing.getPins());
        this.guides = List.copyOf(drawing.getGuides());
        this.fills = List.copyOf(drawing.getFills());
        this.blocks = List.copyOf(drawing.getBlocks());
        this.dots = List.copyOf(drawing.getDots());
        this.arrows = List.copyOf(drawing.getArrows());
        this.ellipses = List.copyOf(drawing.getEllipses());
        this.clouds = List.copyOf(drawing.getClouds());
        this.firstColumn = drawing.getFirstColumn();
        this.lastColumn = drawing.getLastColumn();
        this.firstRow = drawing.getFirstRow();
        this.lastRow = drawing.getLastRow();
        for (Guide aGuide : this.guides)
        {
            this.handles.add(new ShapeHandle(aGuide.letter(), aGuide.horizontal(), aGuide.min(), aGuide.max(), aGuide.defaultValue(),
                    aGuide.defaultValue()));
        }
    }

    // ---------- IShape ----------

    @Override
    public boolean isContourLinked()
    {
        return this.pins.isEmpty() || this.settings.contourLinked();
    }

    @Override
    public List<ShapeHandle> getHandles()
    {
        return List.copyOf(this.handles);
    }

    @Override
    public void setHandle(ShapeHandle handle)
    {
        for (int i = 0; i < this.handles.size(); i++)
        {
            if (this.handles.get(i).letter() == handle.letter())
            {
                if (!this.handles.get(i).equals(handle))
                {
                    this.handles.set(i, handle);
                    forgetPlacement();
                }
                return;
            }
        }
    }

    @Override
    protected void forgetPlacement()
    {
        super.forgetPlacement();
        this.geometry = null;
    }

    /**
     * @return the shape placed at its size and handles
     */
    AsciiShapeGeometry getGeometry()
    {
        if (this.geometry == null)
        {
            this.geometry = new AsciiShapeGeometry(this, getWidth(), getHeight());
        }
        return this.geometry;
    }

    @Override
    public Path2D getOutline()
    {
        return getGeometry().getOutline();
    }

    @Override
    public Area getDrawnArea()
    {
        return getGeometry().getDrawnArea();
    }

    @Override
    public List<Rectangle2D> getTextZoneAreas()
    {
        return getGeometry().getZones();
    }

    @Override
    public List<Rectangle2D> getLabelAreas()
    {
        return getGeometry().getLabels();
    }

    @Override
    public List<ShapeConnectionPin> getConnectionPins()
    {
        return getGeometry().getPins();
    }

    @Override
    public List<Point2D> getHandlePoints()
    {
        return getGeometry().getHandles();
    }

    /**
     * A junction point is filled with the line color; any other shape is filled with the background, its fills with the line
     * color or tints of it, then its lines drawn
     */
    @Override
    public void draw(Graphics2D g2, AffineTransform toGraph, ShapeColors colors)
    {
        AsciiShapeGeometry aGeometry = getGeometry();
        Shape outline = toGraph.createTransformedShape(aGeometry.getOutline());
        Color oldColor = g2.getColor();
        if (this.point)
        {
            g2.setColor(colors.line());
            g2.fill(outline);
            g2.setColor(oldColor);
            return;
        }
        Stroke oldStroke = g2.getStroke();
        if (colors.lineStyle() != null)
        {
            float width = oldStroke instanceof BasicStroke ? ((BasicStroke) oldStroke).getLineWidth() : 1f;
            g2.setStroke(colors.lineStyle().getStroke(width));
        }
        g2.setColor(colors.background());
        g2.fill(outline);
        List<Area> areas = aGeometry.getFills();
        for (int i = 0; i < areas.size(); i++)
        {
            g2.setColor(getFillColor(aGeometry.getFillKinds().get(i), colors.background(), colors.line()));
            g2.fill(toGraph.createTransformedShape(areas.get(i)));
        }
        g2.setColor(colors.line());
        g2.fill(toGraph.createTransformedShape(aGeometry.getBlocks()));
        g2.fill(toGraph.createTransformedShape(aGeometry.getDots()));
        g2.draw(outline);
        g2.draw(toGraph.createTransformedShape(aGeometry.getInnerLines()));
        g2.setStroke(oldStroke);
        g2.setColor(oldColor);
    }

    /**
     * @return the color of an area filled with the line color, or a tint of it
     */
    private Color getFillColor(FillKind kind, Color background, Color line)
    {
        double ratio = kind == FillKind.SOLID ? 1 : (kind == FillKind.MEDIUM ? MEDIUM_TINT : LIGHT_TINT);
        return new Color((int) Math.round(background.getRed() + (line.getRed() - background.getRed()) * ratio),
                (int) Math.round(background.getGreen() + (line.getGreen() - background.getGreen()) * ratio),
                (int) Math.round(background.getBlue() + (line.getBlue() - background.getBlue()) * ratio));
    }

    // ---------- The drawing in cells, for its geometry ----------

    /**
     * @return true if this closed line is drawn as the ellipse within its bounds (an O lies inside it)
     */
    boolean isEllipse(List<Vertex> loop)
    {
        return !this.ellipses.isEmpty() && this.ellipses.contains(new HashSet<Vertex>(loop));
    }

    /**
     * @return true if this closed line is drawn as a cloud of circle arcs within its bounds (an N lies inside it)
     */
    boolean isCloud(List<Vertex> loop)
    {
        return !this.clouds.isEmpty() && this.clouds.contains(new HashSet<Vertex>(loop));
    }

    Settings getSettings()
    {
        return this.settings;
    }

    public boolean isPoint()
    {
        return this.point;
    }

    List<Vertex> getContour()
    {
        return this.contour;
    }

    List<Chain> getInnerLines()
    {
        return this.innerLines;
    }

    List<Zone> getZones()
    {
        return this.zones;
    }

    List<Label> getCellLabels()
    {
        return this.cellLabels;
    }

    List<Pin> getPins()
    {
        return this.pins;
    }

    List<Guide> getGuides()
    {
        return this.guides;
    }

    List<Fill> getFills()
    {
        return this.fills;
    }

    List<Spot> getBlocks()
    {
        return this.blocks;
    }

    List<Spot> getDots()
    {
        return this.dots;
    }

    List<Arrow> getArrows()
    {
        return this.arrows;
    }

    String getColumnRuler()
    {
        return this.columnRuler;
    }

    String getRowRuler()
    {
        return this.rowRuler;
    }

    int getFirstColumn()
    {
        return this.firstColumn;
    }

    int getLastColumn()
    {
        return this.lastColumn;
    }

    int getFirstRow()
    {
        return this.firstRow;
    }

    int getLastRow()
    {
        return this.lastRow;
    }

    /**
     * @return the position of each handle, by letter
     */
    Map<Character, Double> getHandleFractions()
    {
        Map<Character, Double> fractions = new HashMap<Character, Double>();
        for (ShapeHandle aHandle : this.handles)
        {
            fractions.put(aHandle.letter(), aHandle.fraction());
        }
        return fractions;
    }

    private final Settings settings;
    private final boolean point;
    private final String columnRuler;
    private final String rowRuler;
    private final List<Vertex> contour;
    private final List<Chain> innerLines;
    private final List<Zone> zones;
    private final List<Label> cellLabels;
    private final List<Pin> pins;
    private final List<Guide> guides;
    private final List<Fill> fills;
    private final List<Spot> blocks;
    private final List<Spot> dots;
    private final List<Arrow> arrows;
    private final List<Set<Vertex>> ellipses;
    private final List<Set<Vertex>> clouds;
    private final int firstColumn;
    private final int lastColumn;
    private final int firstRow;
    private final int lastRow;
    private final List<ShapeHandle> handles = new ArrayList<ShapeHandle>();
    private AsciiShapeGeometry geometry;
}
