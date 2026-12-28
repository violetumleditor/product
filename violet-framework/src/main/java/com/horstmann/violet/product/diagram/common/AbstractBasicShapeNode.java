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
import java.awt.geom.NoninvertibleTransformException;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.TreeMap;

import com.horstmann.violet.framework.util.GeometryUtils;
import com.horstmann.violet.framework.injection.resources.ResourceBundleConstant;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.IMovableLabelElement;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.edge.ITransitionPoint;
import com.horstmann.violet.product.diagram.abstracts.node.IHandleNode;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.node.IResizableNode;
import com.horstmann.violet.product.diagram.abstracts.node.IRotatableNode;
import com.horstmann.violet.product.diagram.abstracts.node.RectangularNode;
import com.horstmann.violet.product.diagram.abstracts.property.AngleStyle;
import com.horstmann.violet.product.diagram.abstracts.property.LineStyle;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;
import com.horstmann.violet.product.diagram.abstracts.property.text.StyledTextLayout;
import com.horstmann.violet.workspace.sidebar.colortools.ColorChoice;
import com.horstmann.violet.framework.util.LineThickness;

/**
 * A basic shape of the common tools (rectangle, polygon, ellipse, big arrow), drawn by the application itself, not read from a
 * library like a {@link ShapeNode}.
 * <p>
 * Its text is a title: centered horizontally and vertically, bold and a little larger than the standard text, all of which the
 * text editor can change. The text can be dragged anywhere, even outside it (once the shape is selected where it lies upon it; {@link
 * IMovableLabelElement}: offset from its automatic place, saved as {@code textOffset}); released near its place, it goes back
 * there. The border is chosen like the one of a grouping area: line style and angle style, color and thickness from the style
 * tools. Every shape can be resized; some have salient points moved by amber handles ({@link IHandleNode}, positions saved as one
 * String, {@code handles}).
 * </p>
 * <p>
 * Like the other common elements, it always goes on the graph, never takes children, and only generic edges link it; links
 * reach its contour toward their other end.
 * </p>
 * <p>
 * It turns around its center by its round handle ({@link IRotatableNode}, angle saved as {@code rotation}): its bounds are then
 * the box of the turned shape, starting at its location; the text turns with it but is never upside down.
 * </p>
 */
public abstract class AbstractBasicShapeNode extends RectangularNode
        implements IResizableNode, IHandleNode, IMovableLabelElement, IRotatableNode
{
    /** Name of the text for {@link IMovableLabelElement} (its offset is the property {@code textOffset}) */
    public static final String TEXT = "text";

    /**
     * @return the prototypes of the common tools: rectangle, polygon (a triangle), circle and big arrow, with their tool tips
     */
    public static List<INode> createToolPrototypes()
    {
        ResourceBundle rs = ResourceBundle.getBundle(ResourceBundleConstant.NODE_AND_EDGE_STRINGS, Locale.getDefault());
        List<INode> prototypes = new ArrayList<INode>();
        for (AbstractBasicShapeNode aNode : List.of(new BasicRectangleNode(), new BasicPolygonNode(), new BasicEllipseNode(),
                new BasicArrowNode()))
        {
            aNode.setToolTip(rs.getString(aNode.getToolTipKey()));
            aNode.toolIcon = true;
            prototypes.add(aNode);
        }
        return prototypes;
    }

    /**
     * @return the key of the tool tip in the node and edge strings
     */
    protected abstract String getToolTipKey();

    /**
     * @return the width of a new shape
     */
    protected abstract double getDefaultWidth();

    /**
     * @return the height of a new shape
     */
    protected abstract double getDefaultHeight();

    /**
     * @param width of the shape
     * @param height of the shape
     * @return the outline of the shape, its top left corner at (0, 0), within width x height
     */
    protected abstract Shape getOutline(double width, double height);

    /**
     * @param width of the shape
     * @param height of the shape
     * @return the automatic center of the text, from the top left corner of the shape: its center by default
     */
    protected Point2D getTextCenter(double width, double height)
    {
        return new Point2D.Double(width / 2, height / 2);
    }

    // ---------- Geometry ----------

    /**
     * @return the size of the shape before it turns: the size wished, else the default one, never smaller than the text it holds
     */
    private Point2D getUnrotatedSize()
    {
        double width = getDefaultWidth();
        double height = getDefaultHeight();
        Rectangle2D preferredSize = getPreferredSize();
        if (preferredSize != null && preferredSize.getWidth() > 0 && preferredSize.getHeight() > 0)
        {
            width = preferredSize.getWidth();
            height = preferredSize.getHeight();
        }
        if (getTextOffset() == null)
        {
            // Never smaller than the text it holds, kept off its sides
            Rectangle2D textBounds = getText().getBoundsWithMargins();
            width = Math.max(width, textBounds.getWidth());
            height = Math.max(height, textBounds.getHeight());
        }
        return new Point2D.Double(width, height);
    }

    @Override
    public double getUnrotatedWidth()
    {
        return getUnrotatedSize().getX();
    }

    @Override
    public double getUnrotatedHeight()
    {
        return getUnrotatedSize().getY();
    }

    /**
     * Its bounds hold the turned shape: they start at its location, and the shape is centered in them
     */
    @Override
    public Rectangle2D getBounds()
    {
        Point2D location = getLocation();
        Point2D size = getUnrotatedSize();
        double radians = Math.toRadians(getRotationDegrees());
        double cos = Math.abs(Math.cos(radians));
        double sin = Math.abs(Math.sin(radians));
        double width = size.getX();
        double height = size.getY();
        // Rounded, so that a quarter turn gives exactly the size exchanged
        return new Rectangle2D.Double(location.getX(), location.getY(), round(width * cos + height * sin),
                round(width * sin + height * cos));
    }

    private double round(double value)
    {
        return Math.round(value * 1e6) / 1e6;
    }

    /**
     * @return from the coordinates of the shape before it turns (top left corner at (0, 0)) to the graph
     */
    private AffineTransform getToGraph()
    {
        Point2D locationOnGraph = getLocationOnGraph();
        Rectangle2D bounds = getBounds();
        Point2D size = getUnrotatedSize();
        AffineTransform transform = AffineTransform.getTranslateInstance(locationOnGraph.getX() + bounds.getWidth() / 2,
                locationOnGraph.getY() + bounds.getHeight() / 2);
        transform.rotate(Math.toRadians(getRotationDegrees()));
        transform.translate(-size.getX() / 2, -size.getY() / 2);
        return transform;
    }

    /**
     * @param point a point on the graph
     * @return the same point in the coordinates of the shape before it turns
     */
    private Point2D toLocal(Point2D point)
    {
        try
        {
            return getToGraph().inverseTransform(point, null);
        }
        catch (NoninvertibleTransformException e)
        {
            return point; // never: a translation and a rotation
        }
    }

    @Override
    public Shape getShape()
    {
        Point2D size = getUnrotatedSize();
        return getToGraph().createTransformedShape(getOutline(size.getX(), size.getY()));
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
        Point2D size = getUnrotatedSize();
        double[] corners = { 0, 0, size.getX(), 0, 0, size.getY(), size.getX(), size.getY() };
        getToGraph().transform(corners, 0, corners, 0, 4);
        List<Point2D> points = new ArrayList<Point2D>();
        for (int i = 0; i < corners.length; i += 2)
        {
            points.add(new Point2D.Double(corners[i], corners[i + 1]));
        }
        return points;
    }

    @Override
    public boolean contains(Point2D p)
    {
        return getShape().contains(p);
    }

    /**
     * @param points the corners of a polygon, in order
     * @param radius of the rounded corners, 0 for sharp corners; smaller where a side is too short
     * @return the closed polygon
     */
    protected Path2D roundedPolygon(List<Point2D> points, double radius)
    {
        Path2D.Double path = new Path2D.Double();
        int count = points.size();
        if (radius <= 0)
        {
            for (int i = 0; i < count; i++)
            {
                Point2D p = points.get(i);
                if (i == 0)
                {
                    path.moveTo(p.getX(), p.getY());
                }
                else
                {
                    path.lineTo(p.getX(), p.getY());
                }
            }
            path.closePath();
            return path;
        }
        Point2D[] before = new Point2D[count];
        Point2D[] after = new Point2D[count];
        for (int i = 0; i < count; i++)
        {
            Point2D previous = points.get((i - 1 + count) % count);
            Point2D corner = points.get(i);
            Point2D next = points.get((i + 1) % count);
            double toPrevious = corner.distance(previous);
            double toNext = corner.distance(next);
            double r = Math.min(radius, Math.min(toPrevious, toNext) / 2);
            before[i] = toPrevious > 0 ? interpolate(corner, previous, r / toPrevious) : corner;
            after[i] = toNext > 0 ? interpolate(corner, next, r / toNext) : corner;
        }
        path.moveTo(before[0].getX(), before[0].getY());
        for (int i = 0; i < count; i++)
        {
            Point2D corner = points.get(i);
            // A cubic curve close to a quarter of a circle
            Point2D control1 = interpolate(before[i], corner, CIRCLE_KAPPA);
            Point2D control2 = interpolate(after[i], corner, CIRCLE_KAPPA);
            path.curveTo(control1.getX(), control1.getY(), control2.getX(), control2.getY(), after[i].getX(), after[i].getY());
            Point2D nextBefore = before[(i + 1) % count];
            path.lineTo(nextBefore.getX(), nextBefore.getY());
        }
        path.closePath();
        return path;
    }

    /**
     * @return the point at the given fraction of the way from a to b
     */
    protected Point2D interpolate(Point2D a, Point2D b, double fraction)
    {
        return new Point2D.Double(a.getX() + (b.getX() - a.getX()) * fraction, a.getY() + (b.getY() - a.getY()) * fraction);
    }

    /**
     * @return the radius of the rounded corners chosen with the angle style
     */
    protected double getCornerRadius()
    {
        return getAngleStyle().getRadius();
    }

    // ---------- Drawing ----------

    @Override
    public void draw(Graphics2D g2)
    {
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();

        Shape shape = getShape();
        if (this.toolIcon)
        {
            drawToolIcon(g2, shape);
        }
        else
        {
            g2.setColor(getBackgroundColor());
            g2.fill(shape);
            g2.setColor(getBorderColor());
            g2.setStroke(getLineStyle().getStroke(LineThickness.getDrawnWidth(getBorderWidth())));
            g2.draw(shape);
            g2.setColor(getTextColor());
            AffineTransform oldTransform = g2.getTransform();
            g2.transform(getTextToGraph());
            getText().draw(g2, getTextArea());
            g2.setTransform(oldTransform);
        }
        g2.setStroke(oldStroke);
        g2.setColor(oldColor);
    }

    /**
     * Drawn small in the side bar: very light grey inside, a light grey line as thick as those of the other tools, no text
     */
    private void drawToolIcon(Graphics2D g2, Shape shape)
    {
        Point2D size = getUnrotatedSize();
        g2.setColor(TOOL_ICON_FILL_COLOR);
        g2.fill(shape);
        g2.setColor(TOOL_ICON_BORDER_COLOR);
        g2.setStroke(new BasicStroke((float) (TOOL_ICON_STROKE * Math.max(size.getX(), size.getY()) / TOOL_ICON_GRID),
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(shape);
    }

    /**
     * @return from the coordinates of the shape before it turns to the graph, for its text: moved by its offset (on the graph),
     *         turned with the shape but never upside down
     */
    private AffineTransform getTextToGraph()
    {
        AffineTransform transform = getUnmovedTextToGraph();
        Point2D offset = getTextOffset();
        if (offset != null)
        {
            transform.preConcatenate(AffineTransform.getTranslateInstance(offset.getX(), offset.getY()));
        }
        return transform;
    }

    /**
     * @return the same for the text at its automatic place
     */
    private AffineTransform getUnmovedTextToGraph()
    {
        AffineTransform transform = getToGraph();
        double degrees = getRotationDegrees();
        if (degrees > 90 && degrees <= 270)
        {
            Rectangle2D area = getTextArea();
            transform.rotate(Math.PI, area.getCenterX(), area.getCenterY());
        }
        return transform;
    }

    /**
     * @return the band the text is drawn in, in the coordinates of the shape before it turns: as wide as the shape, as high as the
     *         text (a line while it is empty, so that a double click there edits it in place), centered on the center of the text
     */
    private Rectangle2D getTextArea()
    {
        Point2D size = getUnrotatedSize();
        Point2D center = getTextCenter(size.getX(), size.getY());
        double height = getTextHeight();
        return new Rectangle2D.Double(center.getX() - size.getX() / 2, center.getY() - height / 2, size.getX(), height);
    }

    /**
     * @return the height of the lines of the text, or of a line while it is empty
     */
    private double getTextHeight()
    {
        MultiLineString text = getText();
        double emptyHeight = Math.ceil(text.getSize() * StyledTextLayout.LINE_HEIGHT);
        return Math.max(text.getBounds().getHeight(), emptyHeight);
    }

    // ---------- Movable text ----------

    @Override
    public List<String> getLabelNames()
    {
        return List.of(TEXT);
    }

    @Override
    public String findLabel(Point2D aPoint)
    {
        Rectangle2D bounds = getLabelBounds(TEXT);
        return bounds != null && bounds.contains(aPoint) ? TEXT : null;
    }

    @Override
    public Rectangle2D getDefaultLabelBounds(String labelName)
    {
        MultiLineString text = getText();
        if (text.isBlank())
        {
            return null;
        }
        Rectangle2D area = getTextArea();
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
        Rectangle2D local = new Rectangle2D.Double(x, y, lines.getWidth(), lines.getHeight());
        // On the graph; turned, the box around the turned text
        return getUnmovedTextToGraph().createTransformedShape(local).getBounds2D();
    }

    @Override
    public Rectangle2D getLabelBounds(String labelName)
    {
        Rectangle2D bounds = getDefaultLabelBounds(labelName);
        Point2D offset = getTextOffset();
        if (bounds == null || offset == null)
        {
            return bounds;
        }
        return new Rectangle2D.Double(bounds.getX() + offset.getX(), bounds.getY() + offset.getY(), bounds.getWidth(),
                bounds.getHeight());
    }

    @Override
    public Point2D getLabelAnchor(String labelName)
    {
        Point2D size = getUnrotatedSize();
        return getToGraph().transform(getTextCenter(size.getX(), size.getY()), null);
    }

    @Override
    public Point2D.Double getLabelOffset(String labelName)
    {
        return getTextOffset();
    }

    @Override
    public void setLabelOffset(String labelName, Point2D.Double offset)
    {
        setTextOffset(offset);
    }

    /**
     * A moved text belongs to the shape for the mouse, even outside it
     */
    @Override
    public Rectangle2D getOutsideLabelBounds()
    {
        return getTextOffset() != null ? getLabelBounds(TEXT) : null;
    }

    // ---------- Links ----------

    /**
     * Its links never slide along its sides: each one reaches the contour toward its other end
     */
    @Override
    public boolean isConnectionPointFixed()
    {
        return true;
    }

    @Override
    public Point2D getConnectionPoint(IEdge e)
    {
        Rectangle2D bounds = getBounds();
        Point2D center = new Point2D.Double(bounds.getCenterX(), bounds.getCenterY());
        Point2D onContour = GeometryUtils.getContourPointToward(getShape(), center, getOtherEnd(e));
        return onContour != null ? GeometryUtils.moveAwayFrom(center, onContour, LineThickness.getLinkEndOffset(this, e)) : center;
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
        Rectangle2D bounds = getBounds();
        if (other == null || other == this)
        {
            return new Point2D.Double(bounds.getMaxX(), bounds.getCenterY());
        }
        Point2D location = other.getLocationOnGraph();
        Rectangle2D otherBounds = other.getBounds();
        return new Point2D.Double(location.getX() + otherBounds.getWidth() / 2, location.getY() + otherBounds.getHeight() / 2);
    }

    @Override
    public boolean addConnection(IEdge e)
    {
        // Only generic edges, which AbstractGraph.connect never submits to the nodes
        return false;
    }

    // ---------- Handles ----------

    /**
     * The handles of {@link #getLocalHandles(double, double)}, turned with the shape
     */
    @Override
    public final List<Point2D> getHandles()
    {
        Point2D size = getUnrotatedSize();
        List<Point2D> localHandles = getLocalHandles(size.getX(), size.getY());
        if (localHandles.isEmpty())
        {
            return localHandles;
        }
        AffineTransform toGraph = getToGraph();
        List<Point2D> handles = new ArrayList<Point2D>();
        for (Point2D aHandle : localHandles)
        {
            handles.add(toGraph.transform(aHandle, null));
        }
        return handles;
    }

    /**
     * The point is taken on the grid while the shape isn't turned, then given to {@link #moveLocalHandle(int, Point2D, double,
     * double)} in the coordinates of the shape before it turns
     */
    @Override
    public final void moveHandle(int index, Point2D location)
    {
        Point2D point = getRotationDegrees() == 0 ? snapToGrid(location) : location;
        Point2D size = getUnrotatedSize();
        moveLocalHandle(index, toLocal(point), size.getX(), size.getY());
    }

    /**
     * @param width of the shape before it turns
     * @param height of the shape before it turns
     * @return the salient points, in the coordinates of the shape before it turns; none by default
     */
    protected List<Point2D> getLocalHandles(double width, double height)
    {
        return Collections.emptyList();
    }

    /**
     * @param index of the handle moved
     * @param location where it is, in the coordinates of the shape before it turns
     * @param width of the shape before it turns
     * @param height of the shape before it turns
     */
    protected void moveLocalHandle(int index, Point2D location, double width, double height)
    {
        // No handle by default
    }

    /**
     * Moves and sizes the shape to a frame given in its coordinates before it turns (a side of a rectangle pushed out moves its
     * top left corner): the shape turns around the center of this frame
     *
     * @param x of the new frame, from the top left corner of the shape before it turns
     * @param y of the new frame
     * @param width of the shape before it turns
     * @param height of the shape before it turns
     */
    protected void setLocalFrame(double x, double y, double width, double height)
    {
        Point2D newCenter = getToGraph().transform(new Point2D.Double(x + width / 2, y + height / 2), null);
        super.setPreferredSize(new Rectangle2D.Double(0, 0, width, height));
        Rectangle2D bounds = getBounds();
        Point2D location = getLocation();
        Point2D locationOnGraph = getLocationOnGraph();
        setLocation(new Point2D.Double(newCenter.getX() - bounds.getWidth() / 2 - (locationOnGraph.getX() - location.getX()),
                newCenter.getY() - bounds.getHeight() / 2 - (locationOnGraph.getY() - location.getY())));
    }

    /**
     * @param index of a handle, as in {@link #getLocalHandles(double, double)}
     * @return the direction along which the handle slides, in degrees clockwise on the shape before it turns (0 = sideways, 90 =
     *         up and down); null for a handle moved freely, by default
     */
    protected Double getLocalHandleSlideDirection(int index)
    {
        return null;
    }

    @Override
    public Double getHandleSlideDirection(int index)
    {
        Double local = getLocalHandleSlideDirection(index);
        return local == null ? null : local + getRotationDegrees();
    }

    @Override
    public String getHandlePositions()
    {
        return this.handles;
    }

    @Override
    public void setHandlePositions(String handlePositions)
    {
        this.handles = handlePositions;
    }

    /**
     * @param key one letter naming a value
     * @param defaultValue the value while it was never moved
     * @return the value saved under this key
     */
    protected double getHandleValue(char key, double defaultValue)
    {
        Double value = getHandleValues().get(key);
        return value != null ? value : defaultValue;
    }

    /**
     * @param key one letter naming a value
     * @param value its new value; the default value removes it, so that an unchanged shape saves nothing
     * @param defaultValue the value while it was never moved
     */
    protected void setHandleValue(char key, double value, double defaultValue)
    {
        Map<Character, Double> values = getHandleValues();
        double rounded = Math.round(value * 100) / 100.0;
        if (rounded == defaultValue)
        {
            values.remove(key);
        }
        else
        {
            values.put(key, rounded);
        }
        StringBuilder text = new StringBuilder();
        for (Map.Entry<Character, Double> anEntry : values.entrySet())
        {
            text.append(text.length() == 0 ? "" : ";").append(anEntry.getKey()).append('=');
            double aValue = anEntry.getValue();
            text.append(aValue == Math.rint(aValue) ? String.valueOf((long) aValue) : String.valueOf(aValue));
        }
        setHandlePositions(text.length() == 0 ? null : text.toString());
    }

    private Map<Character, Double> getHandleValues()
    {
        Map<Character, Double> values = new TreeMap<Character, Double>();
        String positions = getHandlePositions();
        if (positions == null)
        {
            return values;
        }
        for (String anItem : positions.split(";"))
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
                    // ignored: the point keeps its default place
                }
            }
        }
        return values;
    }

    /**
     * @param point a point on the graph
     * @return the point on the grid of the graph, or the point itself without graph
     */
    protected Point2D snapToGrid(Point2D point)
    {
        IGraph graph = getGraph();
        return graph != null && graph.getGridSticker() != null ? graph.getGridSticker().snap(point) : point;
    }

    // ---------- Rotation ----------

    @Override
    public Double getRotation()
    {
        return this.rotation;
    }

    /**
     * Turns the shape around its center, which stays where it is (its location, the top left corner of its bounds, moves)
     */
    @Override
    public void setRotation(Double degrees)
    {
        Double newValue = normalizeRotation(degrees);
        if (Objects.equals(newValue, this.rotation))
        {
            return;
        }
        Rectangle2D before = getBounds();
        this.rotation = newValue;
        Rectangle2D after = getBounds();
        setLocation(new Point2D.Double(before.getCenterX() - after.getWidth() / 2, before.getCenterY() - after.getHeight() / 2));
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

    /**
     * The size wished by a resize, which gives the bounds: once turned by about a quarter, width and height are exchanged
     */
    @Override
    public void setPreferredSize(Rectangle2D size)
    {
        if (size != null && isTurnedAcross())
        {
            super.setPreferredSize(new Rectangle2D.Double(0, 0, size.getHeight(), size.getWidth()));
            return;
        }
        super.setPreferredSize(size);
    }

    // ---------- Properties ----------

    @Override
    public void setGraph(IGraph g)
    {
        super.setGraph(g);
        keepTextDefaultsWhileEmpty();
    }

    /**
     * A text saved empty tells no style: an empty text read from a file would be plain, of standard size. It gets the defaults of a
     * new text again, so that a text typed later looks like the others.
     */
    private void keepTextDefaultsWhileEmpty()
    {
        if (getText().isBlank())
        {
            setText(createDefaultText());
        }
    }

    /**
     * @return an empty text, centered, bold and a little larger than the standard text, like the title of a grouping area
     */
    private MultiLineString createDefaultText()
    {
        MultiLineString defaultText = new MultiLineString();
        defaultText.setSize(TEXT_SIZE);
        defaultText.setBold(true);
        return defaultText;
    }

    /**
     * @return the text, drawn at the center of the shape unless moved
     */
    public MultiLineString getText()
    {
        if (this.text == null)
        {
            this.text = createDefaultText();
        }
        return this.text;
    }

    /**
     * @param newValue the text
     */
    public void setText(MultiLineString newValue)
    {
        this.text = newValue;
    }

    /**
     * @return the offset of the text from its automatic place, or null while it is there
     */
    public Point2D.Double getTextOffset()
    {
        return this.textOffset;
    }

    /**
     * @param newValue the offset of the text from its automatic place, or null to put it back there
     */
    public void setTextOffset(Point2D.Double newValue)
    {
        this.textOffset = newValue;
    }

    /**
     * @return the line style (solid by default)
     */
    public LineStyle getLineStyle()
    {
        if (this.lineStyle == null)
        {
            this.lineStyle = LineStyle.SOLID;
        }
        return this.lineStyle;
    }

    /**
     * @param newValue the line style
     */
    public void setLineStyle(LineStyle newValue)
    {
        this.lineStyle = newValue;
    }

    /**
     * @return the angle style (sharp corners by default)
     */
    public AngleStyle getAngleStyle()
    {
        if (this.angleStyle == null)
        {
            this.angleStyle = AngleStyle.RAW;
        }
        return this.angleStyle;
    }

    /**
     * @param newValue the angle style
     */
    public void setAngleStyle(AngleStyle newValue)
    {
        this.angleStyle = newValue;
    }

    @Override
    public AbstractBasicShapeNode clone()
    {
        AbstractBasicShapeNode cloned = (AbstractBasicShapeNode) super.clone();
        cloned.text = getText().clone();
        cloned.textOffset = this.textOffset == null ? null : new Point2D.Double(this.textOffset.getX(), this.textOffset.getY());
        cloned.toolIcon = false;
        Rectangle2D size = getPreferredSize();
        if (size != null)
        {
            // Its own copy, as it is (setPreferredSize would exchange width and height of a shape turned by a quarter)
            cloned.setUnturnedPreferredSize(new Rectangle2D.Double(0, 0, size.getWidth(), size.getHeight()));
        }
        return cloned;
    }

    private void setUnturnedPreferredSize(Rectangle2D size)
    {
        super.setPreferredSize(size);
    }

    private MultiLineString text;

    /** Offset of the text from its automatic place; null while it is there (not written in files) */
    private Point2D.Double textOffset;

    private LineStyle lineStyle;

    private AngleStyle angleStyle;

    /** Salient points moved by the user, "t=20;p=-10"; null when none moved (not written in files) */
    private String handles;

    /** Angle in degrees, clockwise; null when not turned (not written in files) */
    private Double rotation;

    /** True for the prototype of the side bar, drawn as a tool icon */
    private transient boolean toolIcon;

    /** The light grey of the palette, the default border of the nodes (user's choice: the color of the links was too dark) */
    private static final Color TOOL_ICON_BORDER_COLOR = ColorChoice.DEFAULT.getBorderColor();

    private static final Color TOOL_ICON_FILL_COLOR = new Color(0xEFEFEF);

    /** Thickness of the line of a tool icon, on a grid of this size (as the grouping area's icon) */
    private static final double TOOL_ICON_STROKE = 3;

    private static final double TOOL_ICON_GRID = 64;

    /** A little larger than the standard text (12), like the title of a grouping area */
    private static final int TEXT_SIZE = 14;

    /** Distance of the control points of a cubic curve drawing a quarter of a circle, as a share of the radius */
    private static final double CIRCLE_KAPPA = 0.5523;
}
