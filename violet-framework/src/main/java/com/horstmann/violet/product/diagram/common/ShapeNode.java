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
import java.awt.geom.Area;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.Set;

import com.horstmann.violet.framework.util.GeometryUtils;
import com.horstmann.violet.framework.propertyeditor.IDynamicPropertyBean;
import com.horstmann.violet.framework.shape.IShape;
import com.horstmann.violet.framework.shape.ShapeColors;
import com.horstmann.violet.framework.shape.ShapeConnectionPin;
import com.horstmann.violet.framework.shape.ShapeHandle;
import com.horstmann.violet.framework.shape.ShapeLabel;
import com.horstmann.violet.framework.shape.ShapeTextZone;
import com.horstmann.violet.framework.shape.library.common.LibraryTextFile;
import com.horstmann.violet.framework.shape.library.common.ShapeReader;
import com.horstmann.violet.product.diagram.abstracts.Direction;
import com.horstmann.violet.product.diagram.abstracts.IMovableLabelElement;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.edge.ITransitionPoint;
import com.horstmann.violet.product.diagram.abstracts.edge.SegmentedLineEdge;
import com.horstmann.violet.product.diagram.abstracts.property.BentStyle;
import com.horstmann.violet.product.diagram.abstracts.node.IContainingNode;
import com.horstmann.violet.product.diagram.abstracts.node.IHandleNode;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.node.IResizableNode;
import com.horstmann.violet.product.diagram.abstracts.node.IRotatableNode;
import com.horstmann.violet.product.diagram.abstracts.node.RectangularNode;
import com.horstmann.violet.product.diagram.abstracts.property.LineStyle;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;
import com.horstmann.violet.workspace.sidebar.colortools.ColorChoice;
import com.horstmann.violet.framework.util.LineThickness;

/**
 * The node of the diagrams of shapes (free diagram, electronic schematic...): it draws whatever shape it is given, read from an
 * ASCII drawing of a library (see {@link com.horstmann.violet.framework.shape.ShapeToolFactory}). It keeps a copy of
 * that drawing ({@code definition}), so the diagram opens as it was without the library.
 * <p>
 * It can be resized, its salient points moved by handles ({@link IHandleNode}), turned around its center like a free text
 * ({@link IRotatableNode}); a shape lying in background ("background: yes", a window) carries the nodes it surrounds
 * ({@link IContainingNode}). Links attach to its pins, else anywhere on its contour; a link keeps the pin it was attached to.
 * Its text zones are the properties {@code text} (the main one, typed on the node) to {@code text4}; each can be dragged
 * ({@link IMovableLabelElement}: offset from its automatic place, {@code textOffset} to {@code text4Offset}), at once when it
 * lies outside the shape, once the shape is selected when it lies upon it.
 * </p>
 */
public class ShapeNode extends RectangularNode implements IRotatableNode, IResizableNode, IHandleNode, IContainingNode,
        IDynamicPropertyBean, IMovableLabelElement
{
    /** Most text zones a shape may have */
    public static final int MAX_ZONES = 4;

    /** The properties of the texts of the zones, which are also their names for {@link IMovableLabelElement} */
    private static final String[] ZONE_PROPERTIES = { "text", "text2", "text3", "text4" };

    public ShapeNode()
    {
        super();
    }

    /**
     * @param shape a shape of a library; the prototype takes it as its own (a node sizes its shape)
     * @return the prototype of the tool of this shape
     */
    public static ShapeNode createPrototype(IShape shape)
    {
        ShapeNode node = new ShapeNode();
        node.definition = shape.getSource();
        node.parsedDefinition = node.definition;
        node.parsedShape = shape;
        node.setPreferredSize(new Rectangle2D.Double(0, 0, shape.getDefaultWidth(), shape.getDefaultHeight()));
        node.setToolTip(shape.getLocalizedName());
        return node;
    }

    /**
     * @return the shape drawn, read from the copy this node keeps, an instance of its own; null if it can't be read
     */
    public IShape getLibraryShape()
    {
        if (this.parsedShape == null || !Objects.equals(this.parsedDefinition, this.definition))
        {
            this.parsedDefinition = this.definition;
            this.parsedShape = this.definition == null ? null : ShapeReader.read(this.definition);
            this.placedHandles = null;
            this.labelTexts = null;
        }
        return this.parsedShape;
    }

    /**
     * @return the shape at the current size and handles, in the coordinates of the node before it turns; null if unreadable
     */
    private IShape getPlacedShape()
    {
        IShape aShape = getLibraryShape();
        if (aShape == null)
        {
            return null;
        }
        aShape.setSize(getUnrotatedWidth(), getUnrotatedHeight());
        String wanted = this.handles == null ? "" : this.handles;
        if (!wanted.equals(this.placedHandles))
        {
            Map<Character, Double> values = getHandleValues();
            for (ShapeHandle aHandle : aShape.getHandles())
            {
                Double value = values.get(aHandle.letter());
                aShape.setHandle(aHandle.moveTo(value == null ? aHandle.defaultFraction() : value.doubleValue()));
            }
            this.placedHandles = wanted;
        }
        return aShape;
    }

    @Override
    public double getUnrotatedWidth()
    {
        Rectangle2D size = getPreferredSize();
        if (size != null && size.getWidth() > 0)
        {
            return size.getWidth();
        }
        IShape aShape = getLibraryShape();
        return aShape == null ? DEFAULT_SIZE : aShape.getDefaultWidth();
    }

    @Override
    public double getUnrotatedHeight()
    {
        Rectangle2D size = getPreferredSize();
        if (size != null && size.getHeight() > 0)
        {
            return size.getHeight();
        }
        IShape aShape = getLibraryShape();
        return aShape == null ? DEFAULT_SIZE : aShape.getDefaultHeight();
    }

    /**
     * Its bounds hold the turned node: they start at its location, and the node is centered in them
     */
    @Override
    public Rectangle2D getBounds()
    {
        Point2D location = getLocation();
        double w = getUnrotatedWidth();
        double h = getUnrotatedHeight();
        double radians = Math.toRadians(getRotationDegrees());
        double cos = Math.abs(Math.cos(radians));
        double sin = Math.abs(Math.sin(radians));
        return new Rectangle2D.Double(location.getX(), location.getY(), w * cos + h * sin, w * sin + h * cos);
    }

    /**
     * @return from the coordinates of the node before it turns to the graph
     */
    private AffineTransform getToGraph()
    {
        Point2D locationOnGraph = getLocationOnGraph();
        Rectangle2D bounds = getBounds();
        AffineTransform transform = AffineTransform.getTranslateInstance(locationOnGraph.getX() + bounds.getWidth() / 2,
                locationOnGraph.getY() + bounds.getHeight() / 2);
        transform.rotate(Math.toRadians(getRotationDegrees()));
        transform.translate(-getUnrotatedWidth() / 2, -getUnrotatedHeight() / 2);
        return transform;
    }

    /**
     * @return the node's frame, turned, on the graph: what catches the mouse
     */
    @Override
    public Shape getShape()
    {
        return getToGraph().createTransformedShape(new Rectangle2D.Double(0, 0, getUnrotatedWidth(), getUnrotatedHeight()));
    }

    @Override
    public boolean contains(Point2D p)
    {
        return getShape().contains(p);
    }

    /**
     * @return the corners of the turned frame, on the graph
     */
    @Override
    public List<Point2D> getSelectionPoints()
    {
        if (getRotationDegrees() == 0)
        {
            return super.getSelectionPoints();
        }
        double w = getUnrotatedWidth();
        double h = getUnrotatedHeight();
        double[] corners = { 0, 0, w, 0, 0, h, w, h };
        getToGraph().transform(corners, 0, corners, 0, 4);
        List<Point2D> points = new ArrayList<Point2D>();
        for (int i = 0; i < corners.length; i += 2)
        {
            points.add(new Point2D.Double(corners[i], corners[i + 1]));
        }
        return points;
    }

    @Override
    public void draw(Graphics2D g2)
    {
        IShape aGeometry = getPlacedShape();
        if (aGeometry == null)
        {
            return;
        }
        IShape aShape = aGeometry;
        AffineTransform toGraph = getToGraph();
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        if (LineThickness.getDrawnWidth(getBorderWidth()) > 1)
        {
            g2.setStroke(new BasicStroke(LineThickness.getDrawnWidth(getBorderWidth()), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        }
        boolean isDefaultColors = ColorChoice.DEFAULT.getBorderColor().equals(getBorderColor())
                && ColorChoice.DEFAULT.getBackgroundColor().equals(getBackgroundColor());
        // A container keeps the lighter background of the grouping areas, so that what it carries stands out
        Color background = isContaining() ? getContainerBackgroundColor() : getBackgroundColor();
        aShape.draw(g2, toGraph, new ShapeColors(background, getLineColor(aShape), isDefaultColors, this.lineStyle));
        g2.setStroke(oldStroke);
        g2.setColor(getTextColor());
        List<Rectangle2D> zones = aGeometry.getTextZoneAreas();
        for (int i = 0; i < zones.size() && i < MAX_ZONES; i++)
        {
            TextPlacement placement = getTextPlacement(i, aGeometry, toGraph);
            AffineTransform oldTransform = g2.getTransform();
            g2.transform(placement.toGraph());
            getZoneText(i).draw(g2, placement.area());
            g2.setTransform(oldTransform);
        }
        List<Rectangle2D> labelAreas = aGeometry.getLabelAreas();
        List<MultiLineString> labels = getLabelTexts(aShape);
        for (int i = 0; i < labelAreas.size(); i++)
        {
            drawText(g2, labels.get(i), labelAreas.get(i), toGraph, aShape.isUprightText());
        }
        g2.setColor(oldColor);
    }

    /**
     * @return the color of the lines: the border color, but the default color of the links while no color was chosen for a shape
     *         of a library saying so ("couleur: liens"), so that the components of a schematic look like its wires
     */
    private Color getLineColor(IShape aShape)
    {
        Color border = getBorderColor();
        if (aShape.isLinkColored() && ColorChoice.DEFAULT.getBorderColor().equals(border))
        {
            return ColorChoice.DEFAULT_EDGE_COLOR;
        }
        return border;
    }

    /**
     * Where the text of a zone is drawn: an area, and how it goes to the graph
     *
     * @param area the area given to the text
     * @param toGraph from the coordinates of the area to the graph
     */
    private record TextPlacement(Rectangle2D area, AffineTransform toGraph)
    {
    }

    /**
     * @return where the text of a zone is drawn, moved by its offset if the user dragged it
     */
    private TextPlacement getTextPlacement(int index, IShape aGeometry, AffineTransform toGraph)
    {
        TextPlacement placement = getUnmovedTextPlacement(index, aGeometry, toGraph);
        Point2D offset = getZoneOffset(index);
        if (offset == null)
        {
            return placement;
        }
        AffineTransform moved = AffineTransform.getTranslateInstance(offset.getX(), offset.getY());
        moved.concatenate(placement.toGraph());
        return new TextPlacement(placement.area(), moved);
    }

    /**
     * @return where the text of a zone is drawn at its automatic place: in its zone, or at the size of the text just outside the
     *         node for a zone lying outside the drawing (a name below an icon); turned with the node but never upside down, or
     *         upright where the turned area lies for the shapes whose texts stay upright
     */
    private TextPlacement getUnmovedTextPlacement(int index, IShape aGeometry, AffineTransform toGraph)
    {
        IShape aShape = aGeometry;
        MultiLineString text = getZoneText(index);
        boolean outside = isZoneOutside(aShape, index);
        if (outside && aShape.isUprightText())
        {
            return new TextPlacement(getUprightOutsideArea(text, aGeometry, index, toGraph), new AffineTransform());
        }
        Rectangle2D area = outside ? getOutsideArea(text, aGeometry, index) : aGeometry.getTextZoneAreas().get(index);
        if (!outside && isMadeContainer(aShape))
        {
            // A container keeps its middle for what it carries: its title at the top, as a grouping area's, 6 px off its sides
            double textHeight = Math.max(text.getBounds().getHeight(), 1);
            double width = getUnrotatedWidth();
            double margin = Math.min(6, width / 4);
            area = new Rectangle2D.Double(margin, Math.min(4, area.getHeight()), Math.max(4, width - 2 * margin),
                    Math.min(textHeight, area.getHeight()));
        }
        if (aShape.isUprightText())
        {
            return new TextPlacement(toGraph.createTransformedShape(area).getBounds2D(), new AffineTransform());
        }
        AffineTransform transform = new AffineTransform(toGraph);
        double degrees = getRotationDegrees();
        if (degrees > 90 && degrees <= 270)
        {
            transform.rotate(Math.PI, area.getCenterX(), area.getCenterY());
        }
        return new TextPlacement(area, transform);
    }

    /**
     * @return true if the text of a zone lies outside the drawing (a name below an icon); a shape the user made a container
     *         keeps its text inside, as a title at the top
     */
    private boolean isZoneOutside(IShape aShape, int index)
    {
        return aShape.getTextZones().get(index).isOutside() && !isMadeContainer(aShape);
    }

    /**
     * @return true for a shape the user made a container, its library not drawing it as one: its text, below it or inside it,
     *         becomes a title at the top inside it, as a grouping area's
     */
    private boolean isMadeContainer(IShape aShape)
    {
        return Boolean.TRUE.equals(this.container) && !aShape.isBackground();
    }

    /**
     * @return where a zone outside the drawing is drawn, in the coordinates of the node before it turns
     */
    private Rectangle2D getOutsideArea(MultiLineString text, IShape aGeometry, int index)
    {
        ShapeTextZone zone = aGeometry.getTextZones().get(index);
        Rectangle2D band = aGeometry.getTextZoneAreas().get(index);
        Rectangle2D textBounds = text.getBounds();
        double textWidth = Math.max(textBounds.getWidth(), 1);
        double textHeight = Math.max(textBounds.getHeight(), 1);
        double w = getUnrotatedWidth();
        double h = getUnrotatedHeight();
        switch (zone.side())
        {
        case ABOVE:
        case BELOW:
            double width = Math.max(band.getWidth(), textWidth);
            double x = zone.justification() == MultiLineString.Justification.LEFT ? band.getX()
                    : (zone.justification() == MultiLineString.Justification.RIGHT ? band.getMaxX() - width : band.getCenterX() - width / 2);
            double y = zone.side() == ShapeTextZone.Side.ABOVE ? -OUTSIDE_GAP - textHeight : h + OUTSIDE_GAP;
            return new Rectangle2D.Double(x, y, width, textHeight);
        case LEFT:
            return new Rectangle2D.Double(-OUTSIDE_GAP - textWidth, band.getCenterY() - textHeight / 2, textWidth, textHeight);
        default:
            return new Rectangle2D.Double(w + OUTSIDE_GAP, band.getCenterY() - textHeight / 2, textWidth, textHeight);
        }
    }

    /**
     * @return where a zone outside the drawing is drawn on the graph when the texts stay upright: beside the side of the turned
     *         node it faces now
     */
    private Rectangle2D getUprightOutsideArea(MultiLineString text, IShape aGeometry, int index, AffineTransform toGraph)
    {
        ShapeTextZone zone = aGeometry.getTextZones().get(index);
        Rectangle2D band = aGeometry.getTextZoneAreas().get(index);
        double w = getUnrotatedWidth();
        double h = getUnrotatedHeight();
        Point2D anchor;
        Point2D outwards;
        switch (zone.side())
        {
        case ABOVE:
            anchor = new Point2D.Double(band.getCenterX(), 0);
            outwards = new Point2D.Double(0, -1);
            break;
        case BELOW:
            anchor = new Point2D.Double(band.getCenterX(), h);
            outwards = new Point2D.Double(0, 1);
            break;
        case LEFT:
            anchor = new Point2D.Double(0, band.getCenterY());
            outwards = new Point2D.Double(-1, 0);
            break;
        default:
            anchor = new Point2D.Double(w, band.getCenterY());
            outwards = new Point2D.Double(1, 0);
            break;
        }
        if (getRotationDegrees() == 0)
        {
            Rectangle2D area = getOutsideArea(text, aGeometry, index);
            return toGraph.createTransformedShape(area).getBounds2D();
        }
        Point2D a = toGraph.transform(anchor, null);
        Point2D d = toGraph.deltaTransform(outwards, null);
        Rectangle2D textBounds = text.getBounds();
        double tw = Math.max(textBounds.getWidth(), 1);
        double th = Math.max(textBounds.getHeight(), 1);
        Point2D location = getLocationOnGraph();
        Rectangle2D bounds = getBounds();
        Rectangle2D node = new Rectangle2D.Double(location.getX(), location.getY(), bounds.getWidth(), bounds.getHeight());
        if (Math.abs(d.getX()) > Math.abs(d.getY()))
        {
            double x = d.getX() > 0 ? node.getMaxX() + OUTSIDE_GAP : node.getMinX() - OUTSIDE_GAP - tw;
            return new Rectangle2D.Double(x, a.getY() - th / 2, tw, th);
        }
        double y = d.getY() > 0 ? node.getMaxY() + OUTSIDE_GAP : node.getMinY() - OUTSIDE_GAP - th;
        return new Rectangle2D.Double(a.getX() - tw / 2, y, tw, th);
    }

    /**
     * The texts of the zones lying outside the drawing (a name below an icon), and those the user moved, belong to the node for
     * the mouse
     */
    @Override
    public Rectangle2D getOutsideLabelBounds()
    {
        IShape aGeometry = getPlacedShape();
        if (aGeometry == null)
        {
            return null;
        }
        List<ShapeTextZone> zones = aGeometry.getTextZones();
        Rectangle2D result = null;
        Rectangle2D frame = null;
        for (int i = 0; i < zones.size() && i < MAX_ZONES; i++)
        {
            Rectangle2D area = getLabelBounds(ZONE_PROPERTIES[i]);
            if (area == null)
            {
                continue;
            }
            if (!isZoneOutside(aGeometry, i) && getZoneOffset(i) == null)
            {
                // A text inside the shape counts only where it overflows it: a long name in a small symbol of an imported
                // library (user's report: it left trails while dragged, as it lay beyond what the node tells it draws)
                if (frame == null)
                {
                    Point2D locationOnGraph = getLocationOnGraph();
                    Rectangle2D bounds = getBounds();
                    frame = new Rectangle2D.Double(locationOnGraph.getX(), locationOnGraph.getY(), bounds.getWidth(),
                            bounds.getHeight());
                }
                if (frame.contains(area))
                {
                    continue;
                }
            }
            if (result == null)
            {
                result = area;
            }
            else
            {
                result.add(area);
            }
        }
        return result;
    }

    // ---------- Movable texts ----------

    /**
     * The text of a zone under the point, the smallest if several are; named after its property ({@code text} to {@code text4})
     */
    @Override
    public List<String> getLabelNames()
    {
        IShape aShape = getLibraryShape();
        int count = aShape == null ? 0 : Math.min(aShape.getTextZones().size(), MAX_ZONES);
        return List.of(ZONE_PROPERTIES).subList(0, count);
    }

    @Override
    public String findLabel(Point2D aPoint)
    {
        IShape aShape = getLibraryShape();
        if (aShape == null)
        {
            return null;
        }
        String found = null;
        double foundArea = Double.MAX_VALUE;
        for (int i = 0; i < aShape.getTextZones().size() && i < MAX_ZONES; i++)
        {
            Rectangle2D bounds = getLabelBounds(ZONE_PROPERTIES[i]);
            if (bounds != null && bounds.contains(aPoint) && bounds.getWidth() * bounds.getHeight() < foundArea)
            {
                found = ZONE_PROPERTIES[i];
                foundArea = bounds.getWidth() * bounds.getHeight();
            }
        }
        return found;
    }

    /**
     * The box of the lines of the text, on the graph
     */
    @Override
    public Rectangle2D getDefaultLabelBounds(String labelName)
    {
        int index = getZoneIndex(labelName);
        IShape aGeometry = getPlacedShape();
        if (index < 0 || aGeometry == null || index >= aGeometry.getTextZoneAreas().size())
        {
            return null;
        }
        MultiLineString text = getZoneText(index);
        if (text.isBlank())
        {
            return null;
        }
        TextPlacement placement = getUnmovedTextPlacement(index, aGeometry, getToGraph());
        return placement.toGraph().createTransformedShape(getLinesArea(text, placement.area())).getBounds2D();
    }

    /**
     * @return where the lines of a text are drawn in its area, aligned as {@link MultiLineString#draw} does
     */
    private Rectangle2D getLinesArea(MultiLineString text, Rectangle2D area)
    {
        Rectangle2D lines = text.getBounds();
        double margin = (text.getBoundsWithMargins().getWidth() - lines.getWidth()) / 2;
        margin = Math.min(margin, Math.max(0, (area.getWidth() - lines.getWidth()) / 2));
        double x;
        switch (text.getJustification())
        {
        case MultiLineString.Justification.LEFT:
            x = area.getX() + margin;
            break;
        case MultiLineString.Justification.RIGHT:
            x = area.getMaxX() - margin - lines.getWidth();
            break;
        default:
            x = area.getCenterX() - lines.getWidth() / 2;
            break;
        }
        double y = area.getY() + Math.round((area.getHeight() - lines.getHeight()) / 2);
        return new Rectangle2D.Double(x, y, lines.getWidth(), lines.getHeight());
    }

    @Override
    public Rectangle2D getLabelBounds(String labelName)
    {
        Rectangle2D bounds = getDefaultLabelBounds(labelName);
        Point2D offset = getLabelOffset(labelName);
        if (bounds == null || offset == null)
        {
            return bounds;
        }
        return new Rectangle2D.Double(bounds.getX() + offset.getX(), bounds.getY() + offset.getY(), bounds.getWidth(),
                bounds.getHeight());
    }

    /**
     * The center of its zone for a text drawn upon the shape, the center of the shape for one drawn outside
     */
    @Override
    public Point2D getLabelAnchor(String labelName)
    {
        int index = getZoneIndex(labelName);
        IShape aGeometry = getPlacedShape();
        AffineTransform toGraph = getToGraph();
        if (index >= 0 && aGeometry != null && index < aGeometry.getTextZoneAreas().size()
                && !isZoneOutside(aGeometry, index))
        {
            Rectangle2D zone = aGeometry.getTextZoneAreas().get(index);
            return toGraph.transform(new Point2D.Double(zone.getCenterX(), zone.getCenterY()), null);
        }
        return toGraph.transform(new Point2D.Double(getUnrotatedWidth() / 2, getUnrotatedHeight() / 2), null);
    }

    @Override
    public Point2D.Double getLabelOffset(String labelName)
    {
        int index = getZoneIndex(labelName);
        return index < 0 ? null : getZoneOffset(index);
    }

    @Override
    public void setLabelOffset(String labelName, Point2D.Double offset)
    {
        switch (getZoneIndex(labelName))
        {
        case 0:
            setTextOffset(offset);
            break;
        case 1:
            setText2Offset(offset);
            break;
        case 2:
            setText3Offset(offset);
            break;
        case 3:
            setText4Offset(offset);
            break;
        default:
            break;
        }
    }

    /**
     * @return the offset on the graph of the text of a zone from its automatic place, or null if it is there
     */
    private Point2D.Double getZoneOffset(int index)
    {
        switch (index)
        {
        case 0:
            return getTextOffset();
        case 1:
            return getText2Offset();
        case 2:
            return getText3Offset();
        default:
            return getText4Offset();
        }
    }

    public Point2D.Double getTextOffset()
    {
        return this.textOffset;
    }

    public void setTextOffset(Point2D.Double newValue)
    {
        this.textOffset = newValue;
    }

    public Point2D.Double getText2Offset()
    {
        return this.text2Offset;
    }

    public void setText2Offset(Point2D.Double newValue)
    {
        this.text2Offset = newValue;
    }

    public Point2D.Double getText3Offset()
    {
        return this.text3Offset;
    }

    public void setText3Offset(Point2D.Double newValue)
    {
        this.text3Offset = newValue;
    }

    public Point2D.Double getText4Offset()
    {
        return this.text4Offset;
    }

    public void setText4Offset(Point2D.Double newValue)
    {
        this.text4Offset = newValue;
    }

    /**
     * Draws a text in its area: turned with the node, but never upside down; or upright where the turned area lies, for the
     * shapes whose texts stay upright
     */
    private void drawText(Graphics2D g2, MultiLineString text, Rectangle2D area, AffineTransform toGraph, boolean isUpright)
    {
        if (text == null)
        {
            return;
        }
        if (isUpright)
        {
            text.draw(g2, toGraph.createTransformedShape(area).getBounds2D());
            return;
        }
        AffineTransform oldTransform = g2.getTransform();
        g2.transform(toGraph);
        double degrees = getRotationDegrees();
        if (degrees > 90 && degrees <= 270)
        {
            g2.rotate(Math.PI, area.getCenterX(), area.getCenterY());
        }
        text.draw(g2, area);
        g2.setTransform(oldTransform);
    }

    /**
     * @return the fixed labels of the shape, as small centered texts
     */
    private List<MultiLineString> getLabelTexts(IShape aShape)
    {
        if (this.labelTexts == null)
        {
            this.labelTexts = new ArrayList<MultiLineString>();
            for (ShapeLabel aLabel : aShape.getLabels())
            {
                MultiLineString text = new MultiLineString();
                text.setSize(MultiLineString.FontSize.SMALL);
                text.setJustification(MultiLineString.Justification.CENTER);
                text.setText(aLabel.localizedText().replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"));
                this.labelTexts.add(text);
            }
        }
        return this.labelTexts;
    }

    /**
     * @param index of a text zone of the shape
     * @return its text, created empty when first needed, with the alignment the drawing gives the zone
     */
    private MultiLineString getZoneText(int index)
    {
        MultiLineString text;
        switch (index)
        {
        case 0:
            text = getText();
            break;
        case 1:
            text = getText2();
            break;
        case 2:
            text = getText3();
            break;
        default:
            text = getText4();
            break;
        }
        return text;
    }

    /**
     * @return a new empty text, aligned as the zone of this index (centered by default)
     */
    private MultiLineString createZoneText(int index)
    {
        MultiLineString text = new MultiLineString();
        IShape aShape = getLibraryShape();
        if (aShape != null && index < aShape.getTextZones().size())
        {
            text.setJustification(aShape.getTextZones().get(index).justification());
        }
        return text;
    }

    public MultiLineString getText()
    {
        if (this.text == null)
        {
            this.text = createZoneText(0);
        }
        return this.text;
    }

    public void setText(MultiLineString newValue)
    {
        this.text = newValue;
    }

    public MultiLineString getText2()
    {
        if (this.text2 == null)
        {
            this.text2 = createZoneText(1);
        }
        return this.text2;
    }

    public void setText2(MultiLineString newValue)
    {
        this.text2 = newValue;
    }

    public MultiLineString getText3()
    {
        if (this.text3 == null)
        {
            this.text3 = createZoneText(2);
        }
        return this.text3;
    }

    public void setText3(MultiLineString newValue)
    {
        this.text3 = newValue;
    }

    public MultiLineString getText4()
    {
        if (this.text4 == null)
        {
            this.text4 = createZoneText(3);
        }
        return this.text4;
    }

    public void setText4(MultiLineString newValue)
    {
        this.text4 = newValue;
    }

    /**
     * Only the text zones the shape has, each titled with its name
     */
    @Override
    public boolean isPropertyShown(String propertyName)
    {
        if ("container".equals(propertyName) || "lineStyle".equals(propertyName))
        {
            IShape aShape = getLibraryShape();
            return aShape != null && aShape.isRestylable();
        }
        int index = getZoneIndex(propertyName);
        if (index < 0)
        {
            return true;
        }
        IShape aShape = getLibraryShape();
        return aShape != null && index < aShape.getTextZones().size();
    }

    @Override
    public String getPropertyTitle(String propertyName)
    {
        int index = getZoneIndex(propertyName);
        IShape aShape = getLibraryShape();
        if (index < 0 || aShape == null || index >= aShape.getTextZones().size())
        {
            return null;
        }
        String zoneName = aShape.getTextZones().get(index).name();
        // The zones are named in French in the libraries; the usual names are translated
        ResourceBundle rs = ResourceBundle.getBundle("properties.ShapeDiagramStrings", Locale.getDefault());
        String key = "zone." + LibraryTextFile.normalizeKey(zoneName).replace(' ', '_');
        if (rs.containsKey(key))
        {
            return rs.getString(key);
        }
        return zoneName.substring(0, 1).toUpperCase(Locale.ROOT) + zoneName.substring(1);
    }

    private int getZoneIndex(String propertyName)
    {
        switch (propertyName)
        {
        case "text":
            return 0;
        case "text2":
            return 1;
        case "text3":
            return 2;
        case "text4":
            return 3;
        default:
            return -1;
        }
    }

    // ---------- Rotation ----------

    @Override
    public Double getRotation()
    {
        return this.rotation;
    }

    /**
     * Turns the node around its center, which stays where it is (its location, the top left corner of its bounds, moves)
     */
    @Override
    public void setRotation(Double degrees)
    {
        Double newValue = normalizeRotation(degrees);
        if (Objects.equals(newValue, this.rotation))
        {
            return;
        }
        keepLinksOnPins(() -> {
            Rectangle2D before = getBounds();
            this.rotation = newValue;
            Rectangle2D after = getBounds();
            setLocation(new Point2D.Double(before.getCenterX() - after.getWidth() / 2, before.getCenterY() - after.getHeight() / 2));
        });
    }

    /**
     * @return the angle from 0 included to 360 excluded, rounded to the hundredth; null for 0 (not written in files)
     */
    private Double normalizeRotation(Double degrees)
    {
        if (degrees == null || degrees.isNaN() || degrees.isInfinite())
        {
            return null;
        }
        double normalized = Math.round((((degrees % 360) + 360) % 360) * 100) / 100.0;
        return normalized == 0 || normalized == 360 ? null : normalized;
    }

    // ---------- Size ----------

    /**
     * The size wished by a resize, which gives the bounds: once turned by about a quarter, width and height are exchanged
     */
    @Override
    public void setPreferredSize(Rectangle2D size)
    {
        Rectangle2D newSize = size != null && isTurnedAcross() ? new Rectangle2D.Double(0, 0, size.getHeight(), size.getWidth())
                : size;
        keepLinksOnPins(() -> super.setPreferredSize(newSize));
    }

    // ---------- Handles ----------

    private Map<Character, Double> getHandleValues()
    {
        Map<Character, Double> values = new HashMap<Character, Double>();
        if (this.handles == null)
        {
            return values;
        }
        for (String anItem : this.handles.split(";"))
        {
            String[] parts = anItem.split("=");
            if (parts.length == 2 && parts[0].length() == 1)
            {
                try
                {
                    values.put(parts[0].charAt(0), Double.parseDouble(parts[1]));
                }
                catch (NumberFormatException e)
                {
                    // ignored: the handle stays at its default place
                }
            }
        }
        return values;
    }

    @Override
    public List<Point2D> getHandles()
    {
        List<Point2D> result = new ArrayList<Point2D>();
        IShape aGeometry = getPlacedShape();
        if (aGeometry == null)
        {
            return result;
        }
        AffineTransform toGraph = getToGraph();
        for (Point2D aHandle : aGeometry.getHandlePoints())
        {
            result.add(toGraph.transform(aHandle, null));
        }
        return result;
    }

    @Override
    public void moveHandle(int index, Point2D location)
    {
        IShape aShape = getLibraryShape();
        if (aShape == null || index < 0 || index >= aShape.getHandles().size())
        {
            return;
        }
        ShapeHandle guide = aShape.getHandles().get(index);
        Point2D local;
        try
        {
            local = getToGraph().inverseTransform(location, null);
        }
        catch (java.awt.geom.NoninvertibleTransformException e)
        {
            return;
        }
        double value = guide.horizontal() ? local.getX() / getUnrotatedWidth() : local.getY() / getUnrotatedHeight();
        value = Math.max(guide.min(), Math.min(guide.max(), value));
        Map<Character, Double> values = new LinkedHashMap<Character, Double>(getHandleValues());
        values.put(guide.letter(), Math.round(value * 1000) / 1000.0);
        StringBuilder positions = new StringBuilder();
        for (Map.Entry<Character, Double> anEntry : values.entrySet())
        {
            positions.append(positions.length() == 0 ? "" : ";").append(anEntry.getKey()).append('=').append(anEntry.getValue());
        }
        setHandlePositions(positions.toString());
    }

    @Override
    public String getHandlePositions()
    {
        return this.handles;
    }

    @Override
    public void setHandlePositions(String handlePositions)
    {
        keepLinksOnPins(() -> this.handles = handlePositions);
    }

    // ---------- Containing ----------

    @Override
    public boolean isContaining()
    {
        IShape aShape = getLibraryShape();
        if (aShape != null && this.container != null)
        {
            // A shape the user made a container, or not
            return this.container.booleanValue();
        }
        return aShape != null && aShape.isBackground();
    }

    /**
     * @return true if this shape is a container: drawn in background, it carries what it surrounds like a grouping area
     *         (its library decides until the user chooses)
     */
    public Boolean getContainer()
    {
        return Boolean.valueOf(isContaining());
    }

    /**
     * @param newValue true to make this shape a container
     */
    public void setContainer(Boolean newValue)
    {
        this.container = newValue;
    }

    /**
     * @return the style of the lines of this shape: solid unless chosen (its own lines then: the dashes of the figures of a vector shape)
     */
    public LineStyle getLineStyle()
    {
        return this.lineStyle == null ? LineStyle.SOLID : this.lineStyle;
    }

    /**
     * @param newValue the style of every line of this shape
     */
    public void setLineStyle(LineStyle newValue)
    {
        this.lineStyle = newValue;
    }

    @Override
    public List<INode> getContainedNodes()
    {
        List<INode> result = new ArrayList<INode>();
        if (!isContaining() || getGraph() == null)
        {
            return result;
        }
        Shape frame = getShape();
        for (INode aNode : getGraph().getAllNodes())
        {
            if (aNode == this || aNode.getParent() != null)
            {
                continue;
            }
            Point2D location = aNode.getLocationOnGraph();
            Rectangle2D bounds = aNode.getBounds();
            if (frame.contains(new Rectangle2D.Double(location.getX(), location.getY(), bounds.getWidth(), bounds.getHeight())))
            {
                result.add(aNode);
            }
        }
        return result;
    }

    @Override
    public double getArea()
    {
        return getUnrotatedWidth() * getUnrotatedHeight();
    }

    /**
     * Drawn in background when it carries what it surrounds, else with the other nodes
     */
    @Override
    public int getZ()
    {
        return isContaining() ? BACKGROUND_Z_LEVEL : super.getZ();
    }

    // ---------- Links ----------

    /**
     * Its pins never slide along its sides to make room for other links
     */
    @Override
    public boolean isConnectionPointFixed()
    {
        IShape aShape = getLibraryShape();
        return aShape != null && !aShape.isContourLinked();
    }

    /**
     * The pin the link is attached to, else the general contour of the drawing (all its parts, never only its largest figure,
     * so that the link never covers a part of it): a link with horizontal and vertical segments leaves the side facing its other
     * end, as on the other nodes, and goes on to the drawing; a straight link stops where the line toward its other end last
     * leaves the drawing
     */
    @Override
    public Point2D getConnectionPoint(IEdge e)
    {
        IShape aGeometry = getPlacedShape();
        if (aGeometry == null)
        {
            return super.getConnectionPoint(e);
        }
        AffineTransform toGraph = getToGraph();
        if (!aGeometry.isContourLinked() && !aGeometry.getConnectionPins().isEmpty())
        {
            int pin = getPinIndex(e, aGeometry, toGraph);
            return toGraph.transform(aGeometry.getConnectionPins().get(pin).location(), null);
        }
        double offset = LineThickness.getLinkEndOffset(this, e);
        if (isRoutedAlongSides(e))
        {
            Point2D onSide = super.getConnectionPoint(e);
            Direction inward = e.getDirection(this).getNearestCardinalDirection();
            Point2D outside = new Point2D.Double(onSide.getX() - inward.getX(), onSide.getY() - inward.getY());
            Point2D onDrawing = getDrawingPointFrom(outside, onSide);
            if (onDrawing == null)
            {
                return onSide;
            }
            return new Point2D.Double(onDrawing.getX() - inward.getX() * offset, onDrawing.getY() - inward.getY() * offset);
        }
        Point2D center = toGraph.transform(new Point2D.Double(getUnrotatedWidth() / 2, getUnrotatedHeight() / 2), null);
        Point2D target = getOtherEnd(e);
        Point2D onContour = GeometryUtils.getContourPointToward(toGraph.createTransformedShape(aGeometry.getDrawnOutline()), center,
                target);
        if (onContour == null)
        {
            onContour = GeometryUtils.getContourPointToward(toGraph.createTransformedShape(aGeometry.getDrawnHull()), center, target);
        }
        return onContour != null ? GeometryUtils.moveAwayFrom(center, onContour, offset) : center;
    }

    /**
     * @return true for a link made of horizontal and vertical segments, which leaves a side of the node
     */
    private boolean isRoutedAlongSides(IEdge e)
    {
        if (!(e instanceof SegmentedLineEdge) || e.getStartNode() == e.getEndNode())
        {
            return false;
        }
        BentStyle style = ((SegmentedLineEdge) e).getBentStyle();
        return !BentStyle.STRAIGHT.equals(style) && !BentStyle.FREE.equals(style);
    }

    /**
     * @param from a point of a link, on the graph, outside this node's drawing
     * @param through the next point of the link toward this node
     * @return where the link, coming from the first point through the second and on, first reaches the drawing, or its general
     *         contour (convex hull) if it would pass between its parts; null if it misses both, or if it comes from inside
     */
    public Point2D getDrawingPointFrom(Point2D from, Point2D through)
    {
        IShape aGeometry = getPlacedShape();
        if (aGeometry == null)
        {
            return null;
        }
        AffineTransform toGraph = getToGraph();
        Shape drawing = toGraph.createTransformedShape(aGeometry.getDrawnOutline());
        if (drawing.contains(from))
        {
            return null;
        }
        Point2D onDrawing = GeometryUtils.getFirstPointToward(drawing, from, through);
        if (onDrawing != null)
        {
            return onDrawing;
        }
        Shape hull = toGraph.createTransformedShape(aGeometry.getDrawnHull());
        return hull.contains(from) ? null : GeometryUtils.getFirstPointToward(hull, from, through);
    }

    /**
     * @return the pin of the link: the one at the end location of the link on this node (put there by {@link #attachToPin},
     *         following its pin whatever this node does); the pin facing its other end while it has no location
     */
    private int getPinIndex(IEdge e, IShape aGeometry, AffineTransform toGraph)
    {
        Point2D end = getEndLocationOnGraph(e);
        if (end == null)
        {
            return getFacingPin(e, aGeometry, toGraph, Set.of());
        }
        int best = 0;
        double bestDistance = Double.MAX_VALUE;
        List<ShapeConnectionPin> pins = aGeometry.getConnectionPins();
        for (int i = 0; i < pins.size(); i++)
        {
            double distance = toGraph.transform(pins.get(i).location(), null).distance(end);
            if (distance < bestDistance)
            {
                bestDistance = distance;
                best = i;
            }
        }
        return best;
    }

    /**
     * Puts the end of a link just connected on a pin: the pin it was dropped on, else the free pin facing its other end
     */
    @Override
    public void attachToPin(IEdge e)
    {
        IShape aGeometry = getPlacedShape();
        if (aGeometry == null || aGeometry.isContourLinked() || aGeometry.getConnectionPins().isEmpty())
        {
            return;
        }
        Point2D dropped = getEndLocationOnGraph(e);
        Point2D pin = dropped == null ? null : findPin(dropped);
        if (pin == null)
        {
            AffineTransform toGraph = getToGraph();
            int index = getFacingPin(e, aGeometry, toGraph, getUsedPins(e, aGeometry, toGraph));
            pin = toGraph.transform(aGeometry.getConnectionPins().get(index).location(), null);
        }
        setEndLocation(e, pin);
    }

    /**
     * Changes what places the pins (turn, size, handles), the links following their pins
     */
    private void keepLinksOnPins(Runnable change)
    {
        IShape before = getPlacedShape();
        Map<IEdge, Integer> pins = new HashMap<IEdge, Integer>();
        // Kept apart: the shape may be the same object after the change, placed otherwise
        List<ShapeConnectionPin> pinsBefore = before == null ? List.of() : new ArrayList<ShapeConnectionPin>(before.getConnectionPins());
        if (getGraph() != null && before != null && !before.isContourLinked() && !before.getConnectionPins().isEmpty())
        {
            AffineTransform toGraph = getToGraph();
            for (IEdge anEdge : getGraph().getAllEdges())
            {
                if ((anEdge.getStartNode() == this) != (anEdge.getEndNode() == this) && getEndLocationOnGraph(anEdge) != null)
                {
                    pins.put(anEdge, getPinIndex(anEdge, before, toGraph));
                }
            }
        }
        change.run();
        if (pins.isEmpty())
        {
            return;
        }
        IShape after = getPlacedShape();
        if (after == null || after.getConnectionPins().isEmpty())
        {
            return;
        }
        List<ShapeConnectionPin> pinsAfter = after.getConnectionPins();
        AffineTransform toGraph = getToGraph();
        for (Map.Entry<IEdge, Integer> anEntry : pins.entrySet())
        {
            int index = getSamePin(pinsBefore.get(anEntry.getValue()), pinsAfter, anEntry.getValue());
            setEndLocation(anEntry.getKey(), toGraph.transform(pinsAfter.get(index).location(), null));
        }
    }

    /**
     * @param pin a pin of the drawing before a change
     * @param pinsAfter the pins of the drawing after it
     * @param index the number of the pin before
     * @return the same pin after the change: the one at the same place in the drawing (a drawing made again with more ports
     *         numbers them otherwise), else the one with the same number, else the last one
     */
    private int getSamePin(ShapeConnectionPin pin, List<ShapeConnectionPin> pinsAfter, int index)
    {
        for (int i = 0; i < pinsAfter.size(); i++)
        {
            if (Objects.equals(pinsAfter.get(i).id(), pin.id()))
            {
                return i;
            }
        }
        return Math.min(index, pinsAfter.size() - 1);
    }

    /**
     * Replaces the drawing of this node and its size, for the nodes that draw themselves from their properties (equipment of a
     * rack whose height or number of ports changes): each link keeps its pin, by its number
     *
     * @param newDefinition the shape as a library of one shape
     * @param size the size of the node before it turns
     */
    protected void replaceDrawing(String newDefinition, Rectangle2D size)
    {
        keepLinksOnPins(() -> {
            this.definition = newDefinition;
            super.setPreferredSize(size);
        });
    }

    /**
     * @return where the link ends on this node, on the graph, or null if it has no end location
     */
    private Point2D getEndLocationOnGraph(IEdge e)
    {
        return e.getStartNode() == this ? e.getStartLocationOnGraph() : e.getEndLocationOnGraph();
    }

    /**
     * Puts the end of the link on this node at this point of the graph
     */
    private void setEndLocation(IEdge e, Point2D pointOnGraph)
    {
        Point2D location = getLocationOnGraph();
        Point2D relative = new Point2D.Double(pointOnGraph.getX() - location.getX(), pointOnGraph.getY() - location.getY());
        if (e.getStartNode() == this)
        {
            e.setStartLocation(relative);
        }
        else
        {
            e.setEndLocation(relative);
        }
    }

    /**
     * Links attach only to its pins, if its shape has some
     */
    @Override
    public List<Point2D> getConnectionPins()
    {
        List<Point2D> result = new ArrayList<Point2D>();
        IShape aGeometry = getPlacedShape();
        if (aGeometry == null || aGeometry.isContourLinked())
        {
            return result;
        }
        AffineTransform toGraph = getToGraph();
        for (ShapeConnectionPin aPin : aGeometry.getConnectionPins())
        {
            result.add(toGraph.transform(aPin.location(), null));
        }
        return result;
    }

    /**
     * Nothing to look for far from its bounds (asked for every node at each mouse move)
     */
    @Override
    public Point2D findPin(Point2D point)
    {
        Point2D location = getLocationOnGraph();
        Rectangle2D bounds = getBounds();
        double margin = PIN_HIT_DISTANCE;
        if (point.getX() < location.getX() - margin || point.getY() < location.getY() - margin
                || point.getX() > location.getX() + bounds.getWidth() + margin
                || point.getY() > location.getY() + bounds.getHeight() + margin)
        {
            return null;
        }
        return IContainingNode.super.findPin(point);
    }

    /**
     * @return the pins taken by the other links of this node
     */
    private Set<Integer> getUsedPins(IEdge e, IShape aGeometry, AffineTransform toGraph)
    {
        Set<Integer> used = new HashSet<Integer>();
        if (getGraph() == null)
        {
            return used;
        }
        for (IEdge anEdge : getConnectedEdges()) // kept during a pass over the graph
        {
            if (anEdge != e && (anEdge.getStartNode() == this || anEdge.getEndNode() == this) && getEndLocationOnGraph(anEdge) != null)
            {
                used.add(getPinIndex(anEdge, aGeometry, toGraph));
            }
        }
        return used;
    }

    /**
     * @return the free pin closest to the other end of the link, each pin taken a little out along its leg so that the pins
     *         turned toward it win (a link coming from the left takes the left pin of a resistor); a taken pin only if all are
     */
    private int getFacingPin(IEdge e, IShape aGeometry, AffineTransform toGraph, Set<Integer> used)
    {
        Point2D target = getOtherEnd(e);
        int best = 0;
        double bestScore = Double.MAX_VALUE;
        List<ShapeConnectionPin> pins = aGeometry.getConnectionPins();
        for (int i = 0; i < pins.size(); i++)
        {
            ShapeConnectionPin aPin = pins.get(i);
            Point2D p = toGraph.transform(aPin.location(), null);
            Point2D out = toGraph.deltaTransform(new Point2D.Double(aPin.dx(), aPin.dy()), null);
            double length = Math.hypot(out.getX(), out.getY());
            double reach = length == 0 ? 0 : PIN_REACH / length;
            double score = Point2D.distance(p.getX() + out.getX() * reach, p.getY() + out.getY() * reach, target.getX(), target.getY());
            if (used.contains(i))
            {
                score += USED_PIN_PENALTY;
            }
            if (score < bestScore)
            {
                bestScore = score;
                best = i;
            }
        }
        return best;
    }

    /**
     * An automatic link leaves a pin along its leg
     */
    @Override
    public Direction getConnectionDirection(IEdge e)
    {
        IShape aGeometry = getPlacedShape();
        if (aGeometry == null || aGeometry.isContourLinked() || aGeometry.getConnectionPins().isEmpty())
        {
            return null;
        }
        AffineTransform toGraph = getToGraph();
        ShapeConnectionPin aPin = aGeometry.getConnectionPins().get(getPinIndex(e, aGeometry, toGraph));
        if (aPin.dx() == 0 && aPin.dy() == 0)
        {
            return null;
        }
        Point2D out = toGraph.deltaTransform(new Point2D.Double(aPin.dx(), aPin.dy()), null);
        return new Direction(out.getX(), out.getY());
    }

    /**
     * @return toward what the link goes from this node: its nearest transition point, else the center of its other node
     */
    private Point2D getOtherEnd(IEdge e)
    {
        boolean isStart = e.getStartNode() == this;
        ITransitionPoint[] points = e.getTransitionPoints();
        if (points != null && points.length > 0)
        {
            return (isStart ? points[0] : points[points.length - 1]).toPoint2D();
        }
        INode other = isStart ? e.getEndNode() : e.getStartNode();
        if (other == null || other == this)
        {
            Rectangle2D bounds = getBounds();
            Point2D location = getLocationOnGraph();
            return new Point2D.Double(location.getX() + bounds.getWidth(), location.getY() + bounds.getHeight() / 2);
        }
        Point2D location = other.getLocationOnGraph();
        Rectangle2D bounds = other.getBounds();
        return new Point2D.Double(location.getX() + bounds.getWidth() / 2, location.getY() + bounds.getHeight() / 2);
    }

    /**
     * @return the name of the pin of a link and its role ("8 · VCC"), or null if the link isn't on a named pin
     */
    public String getPinLabel(IEdge e)
    {
        IShape aGeometry = getPlacedShape();
        if (aGeometry == null || aGeometry.isContourLinked() || aGeometry.getConnectionPins().isEmpty())
        {
            return null;
        }
        ShapeConnectionPin pin = aGeometry.getConnectionPins().get(getPinIndex(e, aGeometry, getToGraph()));
        if (pin.name() == null)
        {
            return null;
        }
        return pin.role() == null ? pin.name() : pin.name() + " · " + pin.role();
    }

    // ---------- Identity ----------

    /**
     * @return the name of its shape, from the copy it keeps; null if it can't be read
     */
    public String getShapeName()
    {
        IShape aShape = getLibraryShape();
        return aShape == null ? null : aShape.getName();
    }

    // ---------- Split ----------

    /**
     * @return true if this node is a shape made of several shapes (an imported group in Visio), which {@link #split()} separates
     */
    public boolean isSplittable()
    {
        IShape aShape = getPlacedShape();
        return aShape != null && !aShape.getParts().isEmpty();
    }

    /**
     * Separates a shape made of several shapes (an imported group in Visio) into one node per shape, one level of grouping at a
     * time (see {@link IShape#getParts()}): each new node draws its shape exactly where it was drawn, at the same angle, with
     * the style of this node; the largest one takes its text. Nothing changes in this node nor in the graph.
     *
     * @return the new nodes, in drawing order, located on the graph but not added to it; empty if this node can't be split
     */
    public List<ShapeNode> split()
    {
        List<ShapeNode> parts = new ArrayList<ShapeNode>();
        IShape aShape = getPlacedShape();
        if (aShape == null || aShape.getParts().isEmpty())
        {
            return parts;
        }
        AffineTransform toGraph = getToGraph();
        ShapeNode largest = null;
        double largestArea = -1;
        for (IShape aPartShape : aShape.getParts())
        {
            double partWidth = aPartShape.getDefaultWidth();
            double partHeight = aPartShape.getDefaultHeight();
            ShapeNode part = clone();
            part.definition = aPartShape.getSource();
            part.setPreferredSizeUnturned(new Rectangle2D.Double(0, 0, partWidth, partHeight));
            part.text = null;
            part.text2 = null;
            part.text3 = null;
            part.text4 = null;
            part.textOffset = null;
            part.text2Offset = null;
            part.text3Offset = null;
            part.text4Offset = null;
            part.handles = null;
            Rectangle2D box = aPartShape.getBounds();
            Point2D center = toGraph.transform(new Point2D.Double(box.getCenterX(), box.getCenterY()), null);
            Rectangle2D bounds = part.getBounds();
            part.setLocation(new Point2D.Double(round(center.getX() - bounds.getWidth() / 2),
                    round(center.getY() - bounds.getHeight() / 2)));
            parts.add(part);
            if (partWidth * partHeight > largestArea)
            {
                largestArea = partWidth * partHeight;
                largest = part;
            }
        }
        largest.text = this.text == null ? null : this.text.clone();
        return parts;
    }

    /**
     * @return the value to the thousandth, so that the parts of a shape fall exactly where computing errors would leave them a hair
     *         away
     */
    private double round(double value)
    {
        return Math.round(value * 1000) / 1000.0;
    }

    @Override
    public ShapeNode clone()
    {
        ShapeNode cloned = (ShapeNode) super.clone();
        cloned.text = this.text == null ? null : this.text.clone();
        cloned.text2 = this.text2 == null ? null : this.text2.clone();
        cloned.text3 = this.text3 == null ? null : this.text3.clone();
        cloned.text4 = this.text4 == null ? null : this.text4.clone();
        cloned.textOffset = copy(this.textOffset);
        cloned.text2Offset = copy(this.text2Offset);
        cloned.text3Offset = copy(this.text3Offset);
        cloned.text4Offset = copy(this.text4Offset);
        // Each node sizes a shape of its own: read again by the copy
        cloned.parsedShape = null;
        cloned.parsedDefinition = null;
        cloned.placedHandles = null;
        cloned.labelTexts = null;
        if (getPreferredSize() != null)
        {
            Rectangle2D size = getPreferredSize();
            cloned.setPreferredSizeUnturned(new Rectangle2D.Double(0, 0, size.getWidth(), size.getHeight()));
        }
        if (this.toolPrototype)
        {
            cloned.toolPrototype = false;
            cloned.nameAfterTool(getToolTip());
        }
        return cloned;
    }

    /**
     * A tool's prototype is the only node given a tool tip: its copies, the nodes the tools add, are named after it
     */
    @Override
    public void setToolTip(String s)
    {
        super.setToolTip(s);
        this.toolPrototype = true;
    }

    /**
     * Writes the name of the tool in the main text, so that the new node says what it is, not only by its drawing; nothing
     * if the shape has no text zone
     */
    private void nameAfterTool(String toolName)
    {
        IShape aShape = getLibraryShape();
        if (toolName == null || toolName.isBlank() || aShape == null || aShape.getTextZones().isEmpty()
                || !getText().isBlank())
        {
            return;
        }
        getText().setText(toolName.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"));
    }

    private Point2D.Double copy(Point2D.Double point)
    {
        return point == null ? null : new Point2D.Double(point.getX(), point.getY());
    }

    private void setPreferredSizeUnturned(Rectangle2D size)
    {
        super.setPreferredSize(size);
    }

    /** Copy of its shape, a library of one shape */
    private String definition;
    /** Shape made a container (true) or not (false) by the user; null = as its library says */
    private Boolean container;
    /** Style of the lines of the shape chosen by the user; null = its own */
    private LineStyle lineStyle;

    /** True for the prototype of a tool, whose copies are named after the tool */
    private transient boolean toolPrototype;

    /** Angle in degrees, clockwise on screen, from 0 excluded to 360 excluded; null for none (not written in files) */
    private Double rotation;

    /** Positions of the handles moved by the user, "a=0.7;b=0.3"; null when none moved */
    private String handles;

    private MultiLineString text;
    private MultiLineString text2;
    private MultiLineString text3;
    private MultiLineString text4;

    /** Offsets on the graph of the texts the user moved from their automatic place; null where they are there (not written) */
    private Point2D.Double textOffset;
    private Point2D.Double text2Offset;
    private Point2D.Double text3Offset;
    private Point2D.Double text4Offset;

    private transient String parsedDefinition;
    private transient IShape parsedShape;
    /** The handle positions last given to the shape ("" for none), null until given */
    private transient String placedHandles;
    private transient List<MultiLineString> labelTexts;

    private static final double DEFAULT_SIZE = 60;

    /** Space between a node and a text it draws outside */
    private static final double OUTSIDE_GAP = 3;

    /** How far out along its leg a pin is taken to find the one facing a link */
    private static final double PIN_REACH = 20;

    /** Added to the distance of a pin already taken by another link */
    private static final double USED_PIN_PENALTY = 100000;

    /** Below the other nodes */
    private static final int BACKGROUND_Z_LEVEL = -1;
}
