/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.common;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

import com.horstmann.violet.framework.injection.resources.ResourceBundleConstant;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.IGridSticker;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.RectangularNode;
import com.horstmann.violet.product.diagram.abstracts.property.AngleStyle;
import com.horstmann.violet.product.diagram.abstracts.property.ArrowHead;
import com.horstmann.violet.product.diagram.abstracts.property.LineStyle;
import com.horstmann.violet.workspace.sidebar.colortools.ColorChoice;
import com.horstmann.violet.framework.util.LineThickness;

/**
 * A line laid on the diagram, linked to nothing: a series of points, with the style of a link (line style, arrow heads, angle
 * style, color and thickness).
 * <p>
 * Like the marker, it is always attached to the graph, drawn upon all other elements, found only along its line, never a parent
 * and never linked. Its points are saved as one String, relative to its location, which is the top left corner of its bounds and
 * stays on the grid: the points are on the grid too, so they stay there when the line is moved with other nodes.
 * </p>
 */
public class LineNode extends RectangularNode implements IStrokeNode
{
    public LineNode()
    {
        setBackgroundColor(DEFAULT_COLOR_CHOICE.getBackgroundColor());
        setBorderColor(DEFAULT_COLOR_CHOICE.getBorderColor());
        super.setBorderWidth(DEFAULT_THICKNESS);
    }

    /**
     * @return the prototype of the tool bar, drawn as an icon: clones and nodes loaded from files draw their line
     */
    public static LineNode createToolPrototype()
    {
        ResourceBundle rs = ResourceBundle.getBundle(ResourceBundleConstant.NODE_AND_EDGE_STRINGS, Locale.getDefault());
        LineNode prototype = new LineNode();
        prototype.setToolTip(rs.getString("linenode.tooltip"));
        prototype.toolIcon = true;
        return prototype;
    }

    /**
     * Sets the points of the line and places this node around them, its location on the grid.
     *
     * @param pointsOnGraph the points of the line, at least two
     */
    public void setPointsOnGraph(List<Point2D> pointsOnGraph)
    {
        double minX = Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        for (Point2D aPoint : pointsOnGraph)
        {
            minX = Math.min(minX, aPoint.getX());
            minY = Math.min(minY, aPoint.getY());
        }
        double margin = getMargin();
        Point2D newLocation = getGridPointBefore(new Point2D.Double(minX - margin, minY - margin));
        StringBuilder text = new StringBuilder();
        for (Point2D aPoint : pointsOnGraph)
        {
            text.append(text.length() == 0 ? "" : " ");
            text.append(format(aPoint.getX() - newLocation.getX())).append(',').append(format(aPoint.getY() - newLocation.getY()));
        }
        this.points = text.toString();
        this.parsedPoints = null;
        setLocation(newLocation);
    }

    /**
     * @return the points of the line on the graph
     */
    public List<Point2D> getPointsOnGraph()
    {
        Point2D location = getLocation();
        List<Point2D> pointsOnGraph = new ArrayList<Point2D>();
        for (Point2D aPoint : getParsedPoints())
        {
            pointsOnGraph.add(new Point2D.Double(location.getX() + aPoint.getX(), location.getY() + aPoint.getY()));
        }
        return pointsOnGraph;
    }

    /**
     * @return the closest point of the grid at the left and above the given one (the given one itself without graph)
     */
    private Point2D getGridPointBefore(Point2D p)
    {
        IGraph graph = getGraph();
        IGridSticker gridSticker = graph == null ? null : graph.getGridSticker();
        if (gridSticker == null)
        {
            return new Point2D.Double(Math.floor(p.getX()), Math.floor(p.getY()));
        }
        double x = p.getX();
        double y = p.getY();
        Point2D snapped = gridSticker.snap(new Point2D.Double(x, y));
        while (snapped.getX() > p.getX())
        {
            x--;
            snapped = gridSticker.snap(new Point2D.Double(x, y));
        }
        while (snapped.getY() > p.getY())
        {
            y--;
            snapped = gridSticker.snap(new Point2D.Double(x, y));
        }
        return new Point2D.Double(snapped.getX(), snapped.getY());
    }

    private String format(double value)
    {
        double rounded = Math.round(value * 10) / 10.0;
        return rounded == Math.rint(rounded) ? Long.toString((long) rounded) : Double.toString(rounded);
    }

    /**
     * @return the points of the line, from the location of this node
     */
    private List<Point2D> getParsedPoints()
    {
        if (this.parsedPoints == null)
        {
            this.parsedPoints = new ArrayList<Point2D>();
            String text = this.points == null ? "" : this.points.trim();
            if (!text.isEmpty())
            {
                for (String aPoint : text.split("\\s+"))
                {
                    String[] coordinates = aPoint.split(",");
                    this.parsedPoints.add(
                            new Point2D.Double(Double.parseDouble(coordinates[0]), Double.parseDouble(coordinates[1])));
                }
            }
        }
        return this.parsedPoints;
    }

    /**
     * @return the room kept around the points in the bounds: half the line width, or half an arrow head, as wide as long
     */
    private double getMargin()
    {
        float width = LineThickness.getDrawnWidth(getBorderWidth());
        double head = Math.max(getStartArrowHead().getTotalLength(width), getEndArrowHead().getTotalLength(width));
        return Math.max(width / 2.0, head / 2) + 1;
    }

    /**
     * Places the points again around the same places, as the margin may have changed
     */
    private void keepPointsInPlace(Runnable change)
    {
        if (this.points == null || getParsedPoints().size() < 2)
        {
            change.run();
            return; // also while this node is built, before a file gives its points
        }
        List<Point2D> pointsOnGraph = getPointsOnGraph();
        change.run();
        setPointsOnGraph(pointsOnGraph);
    }

    @Override
    public void setBorderWidth(int borderWidth)
    {
        keepPointsInPlace(() -> super.setBorderWidth(borderWidth));
    }

    public LineStyle getLineStyle()
    {
        return this.lineStyle == null ? LineStyle.SOLID : this.lineStyle;
    }

    public void setLineStyle(LineStyle newValue)
    {
        this.lineStyle = newValue;
    }

    public AngleStyle getAngleStyle()
    {
        return this.angleStyle == null ? AngleStyle.RAW : this.angleStyle;
    }

    public void setAngleStyle(AngleStyle newValue)
    {
        this.angleStyle = newValue;
    }

    public ArrowHead getStartArrowHead()
    {
        return this.startArrowHead == null ? ArrowHead.NONE : this.startArrowHead;
    }

    public void setStartArrowHead(ArrowHead newValue)
    {
        keepPointsInPlace(() -> this.startArrowHead = newValue);
    }

    public ArrowHead getEndArrowHead()
    {
        return this.endArrowHead == null ? ArrowHead.NONE : this.endArrowHead;
    }

    public void setEndArrowHead(ArrowHead newValue)
    {
        keepPointsInPlace(() -> this.endArrowHead = newValue);
    }

    /**
     * @return the color of the line: the color chosen in the palette, the dark grey of the links for the default choice, too pale
     *         for a line
     */
    public Color getLineColor()
    {
        Color color = getBorderColor();
        return ColorChoice.DEFAULT.getBorderColor().equals(color) ? ColorChoice.DEFAULT_EDGE_COLOR : color;
    }

    /**
     * @return the line as drawn, without its arrow heads, on the graph
     */
    public Shape getLinePath()
    {
        Point2D location = getLocation();
        return AffineTransform.getTranslateInstance(location.getX(), location.getY()).createTransformedShape(createPath(true));
    }

    /**
     * @param withCuts true to stop the line where the arrow heads begin, as drawn
     * @return the line from the location of this node, its corners rounded as chosen
     */
    private GeneralPath createPath(boolean withCuts)
    {
        GeneralPath path = new GeneralPath();
        List<Point2D> pts = new ArrayList<Point2D>(getParsedPoints());
        if (pts.size() < 2)
        {
            return path;
        }
        if (withCuts)
        {
            float width = LineThickness.getDrawnWidth(getBorderWidth());
            int last = pts.size() - 1;
            pts.set(0, moveTowards(pts.get(0), pts.get(1), getStartArrowHead().getLineCut(pts.get(1), pts.get(0), width)));
            pts.set(last, moveTowards(pts.get(last), pts.get(last - 1),
                    getEndArrowHead().getLineCut(pts.get(last - 1), pts.get(last), width)));
        }
        int radius = getAngleStyle().getRadius();
        Point2D first = pts.get(0);
        path.moveTo((float) first.getX(), (float) first.getY());
        for (int i = 1; i < pts.size() - 1; i++)
        {
            Point2D previous = pts.get(i - 1);
            Point2D current = pts.get(i);
            Point2D next = pts.get(i + 1);
            double r = Math.min(radius, Math.min(previous.distance(current) / 2, current.distance(next) / 2));
            if (r < 1)
            {
                path.lineTo((float) current.getX(), (float) current.getY());
                continue;
            }
            Point2D arcStart = moveTowards(current, previous, r);
            Point2D arcEnd = moveTowards(current, next, r);
            path.lineTo((float) arcStart.getX(), (float) arcStart.getY());
            path.quadTo((float) current.getX(), (float) current.getY(), (float) arcEnd.getX(), (float) arcEnd.getY());
        }
        Point2D last = pts.get(pts.size() - 1);
        path.lineTo((float) last.getX(), (float) last.getY());
        return path;
    }

    /**
     * @return the point at the given distance from p towards q, p itself if the segment is too short for it
     */
    private Point2D moveTowards(Point2D p, Point2D q, double distance)
    {
        double length = p.distance(q);
        if (distance <= 0 || length <= distance)
        {
            return p;
        }
        double ratio = distance / length;
        return new Point2D.Double(p.getX() + (q.getX() - p.getX()) * ratio, p.getY() + (q.getY() - p.getY()) * ratio);
    }

    @Override
    public boolean isOnStroke(Point2D p)
    {
        List<Point2D> all = getPointsOnGraph();
        if (all.size() < 2)
        {
            return false;
        }
        double distance = Math.max(LineThickness.getDrawnWidth(getBorderWidth()) / 2.0 + 2, MIN_HIT_DISTANCE);
        for (int i = 1; i < all.size(); i++)
        {
            Point2D start = all.get(i - 1);
            Point2D end = all.get(i);
            if (Line2D.ptSegDist(start.getX(), start.getY(), end.getX(), end.getY(), p.getX(), p.getY()) <= distance)
            {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean contains(Point2D p)
    {
        return isOnStroke(p);
    }

    /**
     * Never linked to anything
     */
    @Override
    public boolean addConnection(IEdge e)
    {
        return false;
    }

    /**
     * Its points are its handles (see EditPointsBehavior): no selection square at its corners
     */
    @Override
    public List<Point2D> getSelectionPoints()
    {
        return new ArrayList<Point2D>();
    }

    @Override
    public int getZ()
    {
        return ABOVE_FREE_TEXTS_Z_LEVEL;
    }

    @Override
    public Rectangle2D getBounds()
    {
        Point2D location = getLocation();
        if (this.toolIcon)
        {
            return new Rectangle2D.Double(location.getX(), location.getY(), TOOL_ICON_SIZE, TOOL_ICON_SIZE);
        }
        double margin = getMargin();
        double width = 2 * margin;
        double height = 2 * margin;
        for (Point2D aPoint : getParsedPoints())
        {
            width = Math.max(width, aPoint.getX() + margin);
            height = Math.max(height, aPoint.getY() + margin);
        }
        return new Rectangle2D.Double(location.getX(), location.getY(), width, height);
    }

    @Override
    public void draw(Graphics2D g2)
    {
        if (this.toolIcon)
        {
            drawToolIcon(g2);
            return;
        }
        List<Point2D> pts = getParsedPoints();
        if (pts.size() < 2)
        {
            return;
        }
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        AffineTransform oldTransform = g2.getTransform();
        Point2D location = getLocation();
        g2.translate(location.getX(), location.getY());
        g2.setColor(getLineColor());
        float width = LineThickness.getDrawnWidth(getBorderWidth());
        g2.setStroke(getLineStyle().getStroke(width));
        g2.draw(createPath(true));
        g2.setStroke(width > 1 ? new BasicStroke(width) : oldStroke);
        int last = pts.size() - 1;
        getStartArrowHead().draw(g2, pts.get(1), pts.get(0), width);
        getEndArrowHead().draw(g2, pts.get(last - 1), pts.get(last), width);
        g2.setTransform(oldTransform);
        g2.setStroke(oldStroke);
        g2.setColor(oldColor);
    }

    /**
     * Draws a broken line whose corners are round points, unlike the icons of the links, which are straight or have an arrow
     */
    private void drawToolIcon(Graphics2D g2)
    {
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        AffineTransform oldTransform = g2.getTransform();
        Point2D location = getLocation();
        g2.translate(location.getX(), location.getY());
        GeneralPath icon = new GeneralPath();
        icon.moveTo(5, 33);
        icon.lineTo(16, 13);
        icon.lineTo(25, 27);
        icon.lineTo(35, 7);
        g2.setColor(getLineColor());
        g2.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(icon);
        g2.setStroke(new BasicStroke(1.5f));
        for (double[] aCorner : new double[][] { { 16, 13 }, { 25, 27 } })
        {
            Ellipse2D circle = new Ellipse2D.Double(aCorner[0] - 3.5, aCorner[1] - 3.5, 7, 7);
            g2.setColor(Color.WHITE);
            g2.fill(circle);
            g2.setColor(getLineColor());
            g2.draw(circle);
        }
        g2.setTransform(oldTransform);
        g2.setStroke(oldStroke);
        g2.setColor(oldColor);
    }

    @Override
    public LineNode clone()
    {
        LineNode cloned = (LineNode) super.clone();
        cloned.toolIcon = false;
        cloned.parsedPoints = null;
        return cloned;
    }

    /** Points of the line from the location of this node: "x,y x,y..." */
    private String points;

    private LineStyle lineStyle;

    private AngleStyle angleStyle;

    private ArrowHead startArrowHead;

    private ArrowHead endArrowHead;

    /** The points above, once read */
    private transient List<Point2D> parsedPoints;

    /** Only set on the tool bar prototype (never persisted) */
    private transient boolean toolIcon;

    private static final ColorChoice DEFAULT_COLOR_CHOICE = ColorChoice.PASTEL_GREY;
    private static final int DEFAULT_THICKNESS = 2;
    /** A thin line is found up to this distance */
    private static final double MIN_HIT_DISTANCE = 6;
    private static final int TOOL_ICON_SIZE = 40;

    /** As the marker, just above free texts, which are drawn at level 10001 */
    private static final int ABOVE_FREE_TEXTS_Z_LEVEL = 10002;
}
