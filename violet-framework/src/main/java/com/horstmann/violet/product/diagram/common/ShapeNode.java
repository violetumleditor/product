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

import com.horstmann.violet.framework.graphics.Point;
import com.horstmann.violet.framework.util.GeometryUtils;
import com.horstmann.violet.framework.propertyeditor.IDynamicPropertyBean;
import com.horstmann.violet.framework.shape.ShapeDefinition;
import com.horstmann.violet.framework.shape.ShapeGeometry;
import com.horstmann.violet.framework.shape.ShapeLibrary;
import com.horstmann.violet.framework.shape.VectorDrawing;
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
import com.horstmann.violet.framework.util.SmoothImage;

/**
 * The node of the diagrams of shapes (free diagram, electronic schematic...): it draws whatever shape it is given, read from an
 * ASCII drawing of a library (see {@link com.horstmann.violet.framework.shape.ShapeLibraryFactory}). It keeps a copy of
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
     * @param shape a shape of a library
     * @return the prototype of the tool of this shape
     */
    public static ShapeNode createPrototype(ShapeDefinition shape)
    {
        ShapeNode node = new ShapeNode();
        node.definition = shape.getSource();
        node.parsedDefinition = node.definition;
        node.parsedShape = shape;
        node.setPreferredSize(new Rectangle2D.Double(0, 0, shape.getWidth(), shape.getHeight()));
        node.setToolTip(shape.getLocalizedName());
        return node;
    }

    /**
     * @return the shape drawn, read from the copy this node keeps; null if it can't be read
     */
    public ShapeDefinition getShapeDefinition()
    {
        if (this.parsedShape == null || !Objects.equals(this.parsedDefinition, this.definition))
        {
            this.parsedDefinition = this.definition;
            this.parsedShape = this.definition == null ? null : ShapeLibrary.parseSingleShape(this.definition);
            this.geometry = null;
            this.labelTexts = null;
        }
        return this.parsedShape;
    }

    /**
     * @return the shape at the current size and handles, in the coordinates of the node before it turns; null if unreadable
     */
    private ShapeGeometry getGeometry()
    {
        ShapeDefinition aShape = getShapeDefinition();
        if (aShape == null)
        {
            return null;
        }
        double w = getUnrotatedWidth();
        double h = getUnrotatedHeight();
        if (this.geometry == null || w != this.geometryWidth || h != this.geometryHeight
                || !Objects.equals(this.handles, this.geometryHandles))
        {
            this.geometry = new ShapeGeometry(aShape, w, h, getHandleValues());
            this.geometryWidth = w;
            this.geometryHeight = h;
            this.geometryHandles = this.handles;
        }
        return this.geometry;
    }

    @Override
    public double getUnrotatedWidth()
    {
        Rectangle2D size = getPreferredSize();
        if (size != null && size.getWidth() > 0)
        {
            return size.getWidth();
        }
        ShapeDefinition aShape = getShapeDefinition();
        return aShape == null ? DEFAULT_SIZE : aShape.getWidth();
    }

    @Override
    public double getUnrotatedHeight()
    {
        Rectangle2D size = getPreferredSize();
        if (size != null && size.getHeight() > 0)
        {
            return size.getHeight();
        }
        ShapeDefinition aShape = getShapeDefinition();
        return aShape == null ? DEFAULT_SIZE : aShape.getHeight();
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
        ShapeGeometry aGeometry = getGeometry();
        if (aGeometry == null)
        {
            return;
        }
        ShapeDefinition aShape = aGeometry.getShape();
        AffineTransform toGraph = getToGraph();
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        if (LineThickness.getDrawnWidth(getBorderWidth()) > 1)
        {
            g2.setStroke(new BasicStroke(LineThickness.getDrawnWidth(getBorderWidth()), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        }
        Shape outline = toGraph.createTransformedShape(aGeometry.getOutline());
        if (aShape.isVector())
        {
            drawVectorFigures(g2, aShape.getVectorDrawing(), aGeometry, toGraph);
        }
        else if (aShape.isPoint())
        {
            g2.setColor(getLineColor(aShape));
            g2.fill(outline);
        }
        else
        {
            Color background = isContaining() ? getContainerBackgroundColor() : getBackgroundColor();
            Color line = getLineColor(aShape);
            g2.setColor(background);
            g2.fill(outline);
            List<Area> fills = aGeometry.getFills();
            for (int i = 0; i < fills.size(); i++)
            {
                g2.setColor(getFillColor(aGeometry.getFillKinds().get(i), background, line));
                g2.fill(toGraph.createTransformedShape(fills.get(i)));
            }
            g2.setColor(line);
            g2.fill(toGraph.createTransformedShape(aGeometry.getBlocks()));
            g2.fill(toGraph.createTransformedShape(aGeometry.getDots()));
            g2.draw(outline);
            g2.draw(toGraph.createTransformedShape(aGeometry.getInnerLines()));
        }
        g2.setStroke(oldStroke);
        g2.setColor(getTextColor());
        List<Rectangle2D> zones = aGeometry.getZones();
        for (int i = 0; i < zones.size() && i < MAX_ZONES; i++)
        {
            TextPlacement placement = getTextPlacement(i, aGeometry, toGraph);
            AffineTransform oldTransform = g2.getTransform();
            g2.transform(placement.toGraph());
            getZoneText(i).draw(g2, placement.area());
            g2.setTransform(oldTransform);
        }
        List<Rectangle2D> labelAreas = aGeometry.getLabels();
        List<MultiLineString> labels = getLabelTexts(aShape);
        for (int i = 0; i < labelAreas.size(); i++)
        {
            drawText(g2, labels.get(i), labelAreas.get(i), toGraph, aShape.isUprightText());
        }
        g2.setColor(oldColor);
    }

    /**
     * Draws the figures of a vector shape (imported library) in their order: in their own colors while the node keeps the default
     * colors, else in the colors chosen for the node (lines in the border color, fills as tints of it, darker where the figure was
     * darker), so that an imported shape follows the style of the diagram like the others
     */
    private void drawVectorFigures(Graphics2D g2, VectorDrawing drawing, ShapeGeometry aGeometry, AffineTransform toGraph)
    {
        boolean isOwnColors = ColorChoice.DEFAULT.getBorderColor().equals(getBorderColor())
                && ColorChoice.DEFAULT.getBackgroundColor().equals(getBackgroundColor());
        // A container keeps the lighter background of the grouping areas, so that what it carries stands out
        Color background = isContaining() ? getContainerBackgroundColor() : getBackgroundColor();
        Color line = getBorderColor();
        Stroke base = g2.getStroke();
        float baseWidth = base instanceof BasicStroke ? ((BasicStroke) base).getLineWidth() : 1f;
        List<VectorDrawing.Figure> figures = drawing.getFigures();
        List<java.awt.geom.Path2D> paths = aGeometry.getVectorFigures();
        for (int i = 0; i < figures.size() && i < paths.size(); i++)
        {
            VectorDrawing.Figure aFigure = figures.get(i);
            Shape path = toGraph.createTransformedShape(paths.get(i));
            if (aFigure.image() != null)
            {
                drawPicture(g2, aFigure.image().getSmoothImage(), paths.get(i).getBounds2D(), toGraph);
                continue;
            }
            if (aFigure.fill() != null)
            {
                VectorDrawing.Gradient gradient = aFigure.gradient();
                if (isOwnColors && gradient != null)
                {
                    java.awt.Paint oldPaint = g2.getPaint();
                    g2.setPaint(createGradientPaint(gradient, paths.get(i), toGraph));
                    g2.fill(path);
                    g2.setPaint(oldPaint);
                }
                else
                {
                    g2.setColor(isOwnColors ? aFigure.fill() : getVectorTint(aFigure.fill(), background, line));
                    g2.fill(path);
                }
            }
            if (aFigure.line() != null)
            {
                g2.setColor(isOwnColors ? aFigure.line() : line);
                float width = (float) Math.max(0.25, baseWidth * aFigure.weight());
                if (this.lineStyle != null)
                {
                    // Chosen by the user for every line, as for the basic shapes
                    g2.setStroke(this.lineStyle.getStroke(width));
                }
                else
                {
                    g2.setStroke(aFigure.dashed()
                            ? new BasicStroke(width, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10f, new float[] { 3 * width, 2 * width }, 0f)
                            : new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                }
                g2.draw(path);
                g2.setStroke(base);
            }
        }
    }

    /**
     * Draws a picture of a vector shape (imported from a stencil) stretched to its box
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
    private java.awt.Paint createGradientPaint(VectorDrawing.Gradient gradient, java.awt.geom.Path2D figure, AffineTransform toGraph)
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
        return new java.awt.LinearGradientPaint(start, end, gradient.positions(), gradient.colors().toArray(new Color[0]));
    }

    /**
     * @return the color a fill of a vector shape takes in the colors chosen for the node: between the background (white figure)
     *         and the border color (black figure), after its lightness; its transparency kept
     */
    private Color getVectorTint(Color original, Color background, Color line)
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
     * @return the color of the lines: the border color, but the default color of the links while no color was chosen for a shape
     *         of a library saying so ("couleur: liens"), so that the components of a schematic look like its wires
     */
    private Color getLineColor(ShapeDefinition aShape)
    {
        Color border = getBorderColor();
        if (aShape.isLinkColored() && ColorChoice.DEFAULT.getBorderColor().equals(border))
        {
            return ColorChoice.DEFAULT_EDGE_COLOR;
        }
        return border;
    }

    /**
     * @return the color of an area filled with the line color, or a tint of it
     */
    private Color getFillColor(ShapeDefinition.FillKind kind, Color background, Color line)
    {
        double ratio = kind == ShapeDefinition.FillKind.SOLID ? 1 : (kind == ShapeDefinition.FillKind.MEDIUM ? MEDIUM_TINT : LIGHT_TINT);
        return new Color((int) Math.round(background.getRed() + (line.getRed() - background.getRed()) * ratio),
                (int) Math.round(background.getGreen() + (line.getGreen() - background.getGreen()) * ratio),
                (int) Math.round(background.getBlue() + (line.getBlue() - background.getBlue()) * ratio));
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
    private TextPlacement getTextPlacement(int index, ShapeGeometry aGeometry, AffineTransform toGraph)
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
    private TextPlacement getUnmovedTextPlacement(int index, ShapeGeometry aGeometry, AffineTransform toGraph)
    {
        ShapeDefinition aShape = aGeometry.getShape();
        MultiLineString text = getZoneText(index);
        boolean outside = isZoneOutside(aShape, index);
        if (outside && aShape.isUprightText())
        {
            return new TextPlacement(getUprightOutsideArea(text, aGeometry, index, toGraph), new AffineTransform());
        }
        Rectangle2D area = outside ? getOutsideArea(text, aGeometry, index) : aGeometry.getZones().get(index);
        if (!outside && aShape.isVector() && isContaining())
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
     * @return true if the text of a zone lies outside the drawing (a name below an icon); an imported shape made a container
     *         keeps its text inside, as a title at the top
     */
    private boolean isZoneOutside(ShapeDefinition aShape, int index)
    {
        return aShape.getZones().get(index).isOutside() && !(aShape.isVector() && isContaining());
    }

    /**
     * @return where a zone outside the drawing is drawn, in the coordinates of the node before it turns
     */
    private Rectangle2D getOutsideArea(MultiLineString text, ShapeGeometry aGeometry, int index)
    {
        ShapeDefinition.Zone zone = aGeometry.getShape().getZones().get(index);
        Rectangle2D band = aGeometry.getZones().get(index);
        Rectangle2D textBounds = text.getBounds();
        double textWidth = Math.max(textBounds.getWidth(), 1);
        double textHeight = Math.max(textBounds.getHeight(), 1);
        double w = getUnrotatedWidth();
        double h = getUnrotatedHeight();
        switch (zone.side())
        {
        case ShapeDefinition.ABOVE:
        case ShapeDefinition.BELOW:
            double width = Math.max(band.getWidth(), textWidth);
            double x = zone.justification() == ShapeDefinition.LEFT ? band.getX()
                    : (zone.justification() == ShapeDefinition.RIGHT ? band.getMaxX() - width : band.getCenterX() - width / 2);
            double y = zone.side() == ShapeDefinition.ABOVE ? -OUTSIDE_GAP - textHeight : h + OUTSIDE_GAP;
            return new Rectangle2D.Double(x, y, width, textHeight);
        case ShapeDefinition.LEFT_SIDE:
            return new Rectangle2D.Double(-OUTSIDE_GAP - textWidth, band.getCenterY() - textHeight / 2, textWidth, textHeight);
        default:
            return new Rectangle2D.Double(w + OUTSIDE_GAP, band.getCenterY() - textHeight / 2, textWidth, textHeight);
        }
    }

    /**
     * @return where a zone outside the drawing is drawn on the graph when the texts stay upright: beside the side of the turned
     *         node it faces now
     */
    private Rectangle2D getUprightOutsideArea(MultiLineString text, ShapeGeometry aGeometry, int index, AffineTransform toGraph)
    {
        ShapeDefinition.Zone zone = aGeometry.getShape().getZones().get(index);
        Rectangle2D band = aGeometry.getZones().get(index);
        double w = getUnrotatedWidth();
        double h = getUnrotatedHeight();
        Point2D anchor;
        Point2D outwards;
        switch (zone.side())
        {
        case ShapeDefinition.ABOVE:
            anchor = new Point2D.Double(band.getCenterX(), 0);
            outwards = new Point2D.Double(0, -1);
            break;
        case ShapeDefinition.BELOW:
            anchor = new Point2D.Double(band.getCenterX(), h);
            outwards = new Point2D.Double(0, 1);
            break;
        case ShapeDefinition.LEFT_SIDE:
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
        ShapeGeometry aGeometry = getGeometry();
        if (aGeometry == null)
        {
            return null;
        }
        List<ShapeDefinition.Zone> zones = aGeometry.getShape().getZones();
        Rectangle2D result = null;
        Rectangle2D frame = null;
        for (int i = 0; i < zones.size() && i < MAX_ZONES; i++)
        {
            Rectangle2D area = getLabelBounds(ZONE_PROPERTIES[i]);
            if (area == null)
            {
                continue;
            }
            if (!isZoneOutside(aGeometry.getShape(), i) && getZoneOffset(i) == null)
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
        ShapeDefinition aShape = getShapeDefinition();
        int count = aShape == null ? 0 : Math.min(aShape.getZones().size(), MAX_ZONES);
        return List.of(ZONE_PROPERTIES).subList(0, count);
    }

    @Override
    public String findLabel(Point2D aPoint)
    {
        ShapeDefinition aShape = getShapeDefinition();
        if (aShape == null)
        {
            return null;
        }
        String found = null;
        double foundArea = Double.MAX_VALUE;
        for (int i = 0; i < aShape.getZones().size() && i < MAX_ZONES; i++)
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
        ShapeGeometry aGeometry = getGeometry();
        if (index < 0 || aGeometry == null || index >= aGeometry.getShape().getZones().size())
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
        ShapeGeometry aGeometry = getGeometry();
        AffineTransform toGraph = getToGraph();
        if (index >= 0 && aGeometry != null && index < aGeometry.getZones().size()
                && !isZoneOutside(aGeometry.getShape(), index))
        {
            Rectangle2D zone = aGeometry.getZones().get(index);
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
    private List<MultiLineString> getLabelTexts(ShapeDefinition aShape)
    {
        if (this.labelTexts == null)
        {
            this.labelTexts = new ArrayList<MultiLineString>();
            for (ShapeDefinition.Label aLabel : aShape.getLabels())
            {
                MultiLineString text = new MultiLineString();
                text.setSize(MultiLineString.FontSize.SMALL);
                text.setJustification(MultiLineString.Justification.CENTER);
                text.setText(aShape.getLocalizedLabel(aLabel.text()).replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"));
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
        ShapeDefinition aShape = getShapeDefinition();
        if (aShape != null && index < aShape.getZones().size())
        {
            text.setJustification(aShape.getZones().get(index).justification());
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
            // Imported shapes only: those of the built-in libraries are drawn for their role
            ShapeDefinition aShape = getShapeDefinition();
            return aShape != null && aShape.isVector();
        }
        int index = getZoneIndex(propertyName);
        if (index < 0)
        {
            return true;
        }
        ShapeDefinition aShape = getShapeDefinition();
        return aShape != null && index < aShape.getZones().size();
    }

    @Override
    public String getPropertyTitle(String propertyName)
    {
        int index = getZoneIndex(propertyName);
        ShapeDefinition aShape = getShapeDefinition();
        if (index < 0 || aShape == null || index >= aShape.getZones().size())
        {
            return null;
        }
        String zoneName = aShape.getZones().get(index).name();
        // The zones are named in French in the libraries; the usual names are translated
        ResourceBundle rs = ResourceBundle.getBundle("properties.ShapeDiagramStrings", Locale.getDefault());
        String key = "zone." + ShapeDefinition.normalizeKey(zoneName).replace(' ', '_');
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
    public List<Point> getFrameworkHandles()
    {
        List<Point> result = new ArrayList<Point>();
        ShapeGeometry aGeometry = getGeometry();
        if (aGeometry == null)
        {
            return result;
        }
        AffineTransform toGraph = getToGraph();
        for (Point2D aHandle : aGeometry.getHandles())
        {
            Point2D handle = toGraph.transform(aHandle, null);
            result.add(new Point(handle.getX(), handle.getY()));
        }
        return result;
    }

    @Override
    public void moveFrameworkHandle(int index, Point location)
    {
        ShapeDefinition aShape = getShapeDefinition();
        if (aShape == null || index < 0 || index >= aShape.getGuides().size())
        {
            return;
        }
        ShapeDefinition.Guide guide = aShape.getGuides().get(index);
        Point2D local;
        try
        {
            local = getToGraph().inverseTransform(new Point2D.Double(location.x(), location.y()), null);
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
        ShapeDefinition aShape = getShapeDefinition();
        if (aShape != null && aShape.isVector() && this.container != null)
        {
            // An imported shape the user made a container, or not
            return this.container.booleanValue();
        }
        return aShape != null && aShape.isBackground();
    }

    /**
     * @return true if this imported shape is a container: drawn in background, it carries what it surrounds like a grouping area
     *         (its library decides until the user chooses)
     */
    public Boolean getContainer()
    {
        return Boolean.valueOf(isContaining());
    }

    /**
     * @param newValue true to make this imported shape a container
     */
    public void setContainer(Boolean newValue)
    {
        this.container = newValue;
    }

    /**
     * @return the style of the lines of this imported shape: solid unless chosen (its figures keep their own dashes then)
     */
    public LineStyle getLineStyle()
    {
        return this.lineStyle == null ? LineStyle.SOLID : this.lineStyle;
    }

    /**
     * @param newValue the style of every line of this imported shape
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
        ShapeDefinition aShape = getShapeDefinition();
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
        ShapeGeometry aGeometry = getGeometry();
        if (aGeometry == null)
        {
            return super.getConnectionPoint(e);
        }
        AffineTransform toGraph = getToGraph();
        if (!aGeometry.getShape().isContourLinked() && !aGeometry.getPins().isEmpty())
        {
            int pin = getPinIndex(e, aGeometry, toGraph);
            return toGraph.transform(aGeometry.getPins().get(pin).location(), null);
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
        ShapeGeometry aGeometry = getGeometry();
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
    private int getPinIndex(IEdge e, ShapeGeometry aGeometry, AffineTransform toGraph)
    {
        Point2D end = getEndLocationOnGraph(e);
        if (end == null)
        {
            return getFacingPin(e, aGeometry, toGraph, Set.of());
        }
        int best = 0;
        double bestDistance = Double.MAX_VALUE;
        List<ShapeGeometry.PlacedPin> pins = aGeometry.getPins();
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
        ShapeGeometry aGeometry = getGeometry();
        if (aGeometry == null || aGeometry.getShape().isContourLinked() || aGeometry.getPins().isEmpty())
        {
            return;
        }
        Point2D dropped = getEndLocationOnGraph(e);
        Point2D pin = dropped == null ? null : findPin(dropped);
        if (pin == null)
        {
            AffineTransform toGraph = getToGraph();
            int index = getFacingPin(e, aGeometry, toGraph, getUsedPins(e, aGeometry, toGraph));
            pin = toGraph.transform(aGeometry.getPins().get(index).location(), null);
        }
        setEndLocation(e, pin);
    }

    /**
     * Changes what places the pins (turn, size, handles), the links following their pins
     */
    private void keepLinksOnPins(Runnable change)
    {
        ShapeGeometry before = getGeometry();
        Map<IEdge, Integer> pins = new HashMap<IEdge, Integer>();
        if (getGraph() != null && before != null && !before.getShape().isContourLinked() && !before.getPins().isEmpty())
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
        ShapeGeometry after = getGeometry();
        if (after == null || after.getPins().isEmpty())
        {
            return;
        }
        List<ShapeDefinition.Pin> pinsBefore = before.getShape().getPins();
        List<ShapeDefinition.Pin> pinsAfter = after.getShape().getPins();
        AffineTransform toGraph = getToGraph();
        for (Map.Entry<IEdge, Integer> anEntry : pins.entrySet())
        {
            int index = getSamePin(pinsBefore.get(anEntry.getValue()), pinsAfter, anEntry.getValue());
            setEndLocation(anEntry.getKey(), toGraph.transform(after.getPins().get(index).location(), null));
        }
    }

    /**
     * @param pin a pin of the drawing before a change
     * @param pinsAfter the pins of the drawing after it
     * @param index the number of the pin before
     * @return the same pin after the change: the one at the same place in the drawing (a drawing made again with more ports
     *         numbers them otherwise), else the one with the same number, else the last one
     */
    private int getSamePin(ShapeDefinition.Pin pin, List<ShapeDefinition.Pin> pinsAfter, int index)
    {
        if (pinsAfter.size() == getGeometry().getPins().size())
        {
            for (int i = 0; i < pinsAfter.size(); i++)
            {
                if (pinsAfter.get(i).column() == pin.column() && pinsAfter.get(i).row() == pin.row())
                {
                    return i;
                }
            }
        }
        return Math.min(index, getGeometry().getPins().size() - 1);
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
        ShapeGeometry aGeometry = getGeometry();
        if (aGeometry == null || aGeometry.getShape().isContourLinked())
        {
            return result;
        }
        AffineTransform toGraph = getToGraph();
        for (ShapeGeometry.PlacedPin aPin : aGeometry.getPins())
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
    private Set<Integer> getUsedPins(IEdge e, ShapeGeometry aGeometry, AffineTransform toGraph)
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
    private int getFacingPin(IEdge e, ShapeGeometry aGeometry, AffineTransform toGraph, Set<Integer> used)
    {
        Point2D target = getOtherEnd(e);
        int best = 0;
        double bestScore = Double.MAX_VALUE;
        List<ShapeGeometry.PlacedPin> pins = aGeometry.getPins();
        for (int i = 0; i < pins.size(); i++)
        {
            ShapeGeometry.PlacedPin aPin = pins.get(i);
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
        ShapeGeometry aGeometry = getGeometry();
        if (aGeometry == null || aGeometry.getShape().isContourLinked() || aGeometry.getPins().isEmpty())
        {
            return null;
        }
        AffineTransform toGraph = getToGraph();
        ShapeGeometry.PlacedPin aPin = aGeometry.getPins().get(getPinIndex(e, aGeometry, toGraph));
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
        ShapeGeometry aGeometry = getGeometry();
        if (aGeometry == null || aGeometry.getShape().isContourLinked() || aGeometry.getPins().isEmpty())
        {
            return null;
        }
        ShapeGeometry.PlacedPin pin = aGeometry.getPins().get(getPinIndex(e, aGeometry, getToGraph()));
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
        ShapeDefinition aShape = getShapeDefinition();
        return aShape == null ? null : aShape.getName();
    }

    // ---------- Split ----------

    /**
     * @return true if this node is an imported shape made of several shapes (a group in Visio), which {@link #split()} separates
     */
    public boolean isSplittable()
    {
        ShapeDefinition aShape = getShapeDefinition();
        return aShape != null && aShape.isVector() && aShape.getVectorDrawing().getParts().size() > 1;
    }

    /**
     * Separates an imported shape made of several shapes (a group in Visio) into one node per shape, one level of grouping at a
     * time (see {@link VectorDrawing#getParts()}): each new node draws its shape exactly where it was drawn, at the same angle,
     * with the style of this node; the largest one takes its text. Nothing changes in this node nor in the graph.
     *
     * @return the new nodes, in drawing order, located on the graph but not added to it; empty if this node can't be split
     */
    public List<ShapeNode> split()
    {
        List<ShapeNode> parts = new ArrayList<ShapeNode>();
        if (!isSplittable())
        {
            return parts;
        }
        ShapeDefinition aShape = getShapeDefinition();
        List<VectorDrawing.Figure> figures = aShape.getVectorDrawing().getFigures();
        double w = getUnrotatedWidth();
        double h = getUnrotatedHeight();
        AffineTransform toGraph = getToGraph();
        ShapeNode largest = null;
        double largestArea = -1;
        for (List<Integer> aPart : aShape.getVectorDrawing().getParts())
        {
            Rectangle2D box = null;
            for (int index : aPart)
            {
                Rectangle2D figureBox = figures.get(index).path().getBounds2D();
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
            for (int index : aPart)
            {
                VectorDrawing.Figure aFigure = figures.get(index);
                figureLines.add(VectorDrawing.format(new java.awt.geom.Path2D.Double(aFigure.path(), toPart), aFigure.fill(),
                        aFigure.line(), aFigure.weight(), aFigure.dashed(), aFigure.gradient(),
                        aFigure.image() == null ? null : aFigure.image().getPng(), aFigure.part(), PART_DECIMALS));
            }
            double partWidth = round(box.getWidth() * w);
            double partHeight = round(box.getHeight() * h);
            ShapeNode part = clone();
            part.definition = replaceFigures(this.definition, figureLines, partWidth, partHeight);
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
            Point2D center = toGraph.transform(new Point2D.Double(box.getCenterX() * w, box.getCenterY() * h), null);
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
    private static double round(double value)
    {
        return Math.round(value * 1000) / 1000.0;
    }

    /**
     * @return the shape given as a library of one shape with other figures and size
     */
    private static String replaceFigures(String source, List<String> figureLines, double width, double height)
    {
        StringBuilder result = new StringBuilder();
        boolean isInShape = false;
        boolean isSizeWritten = false;
        for (String aLine : source.split("\\R", -1))
        {
            String trimmed = aLine.trim();
            if (trimmed.startsWith(VectorDrawing.FIGURE_KEYWORD + " ") || trimmed.equals(VectorDrawing.FIGURE_KEYWORD))
            {
                continue;
            }
            if (trimmed.startsWith("==="))
            {
                isInShape = true;
            }
            else if (isInShape && trimmed.toLowerCase(java.util.Locale.ROOT).startsWith("size:"))
            {
                aLine = "size: " + VectorDrawing.formatNumber(width) + " x " + VectorDrawing.formatNumber(height);
                isSizeWritten = true;
            }
            result.append(aLine).append('\n');
        }
        String text = result.toString().stripTrailing() + "\n";
        if (!isSizeWritten)
        {
            text += "size: " + VectorDrawing.formatNumber(width) + " x " + VectorDrawing.formatNumber(height) + "\n";
        }
        return text + String.join("\n", figureLines) + "\n";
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
        // The shape read is shared (it never changes), its geometry isn't
        cloned.geometry = null;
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
        ShapeDefinition aShape = getShapeDefinition();
        if (toolName == null || toolName.isBlank() || aShape == null || aShape.getZones().isEmpty()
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
    /** Imported shape made a container (true) or not (false) by the user; null = as its library says */
    private Boolean container;
    /** Style of the lines of an imported shape chosen by the user; null = the figures' own */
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
    private transient ShapeDefinition parsedShape;
    private transient ShapeGeometry geometry;
    private transient double geometryWidth;
    private transient double geometryHeight;
    private transient String geometryHandles;
    private transient List<MultiLineString> labelTexts;

    private static final double DEFAULT_SIZE = 60;

    /** Least width or height of a shape split from a group, in pixels: a line gets a little room across it */
    private static final double MIN_PART_SIZE = 4;

    /** Decimals of the coordinates of a shape split from its group, which would otherwise lose a little at each split */
    private static final int PART_DECIMALS = 7;

    /** Space between a node and a text it draws outside */
    private static final double OUTSIDE_GAP = 3;

    /** Share of the line color in the tints of the fills ( % and : ) */
    private static final double MEDIUM_TINT = 0.45;
    private static final double LIGHT_TINT = 0.16;

    /** How far out along its leg a pin is taken to find the one facing a link */
    private static final double PIN_REACH = 20;

    /** Added to the distance of a pin already taken by another link */
    private static final double USED_PIN_PENALTY = 100000;

    /** Below the other nodes */
    private static final int BACKGROUND_Z_LEVEL = -1;
}
