package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.font.GlyphVector;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.MissingResourceException;
import java.util.ResourceBundle;
import java.util.TreeMap;

import com.horstmann.violet.product.diagram.abstracts.property.text.DiagramFont;
import com.horstmann.violet.product.diagram.abstracts.property.text.DiagramTextFonts;
import com.horstmann.violet.workspace.editorpart.IEditorPart;

/**
 * Drawing helpers shared by the elements of a building plan, which are unrelated classes: texts in the bundled font (the same
 * on the desktop and in the browser), hatches, dimension lines, numbers written the French way. Everything is in graph units,
 * one per centimeter.
 */
public final class PlanDrawing
{
    private PlanDrawing()
    {
    }

    /** Black ink of the plans */
    public static final Color INK = new Color(0x1B1B1B);

    /** Thin grey of the extension lines */
    public static final Color THIN = new Color(0x8A8A84);

    /** Red of the section line and of the altitudes */
    public static final Color RED = new Color(0xD62A1E);

    /** Pale yellow of the insulation */
    public static final Color INSULATION = new Color(0xF2E6A6);

    /** Grey of the partitions */
    public static final Color PARTITION = new Color(0x5A5A5A);

    /** Concrete of the slabs and foundations */
    public static final Color CONCRETE = new Color(0xD6D6D1);

    /** Violet of the gestures */
    public static final Color VIOLET = new Color(0x6C4EBE);

    /**
     * @param text a text
     * @param size its size, in graph units
     * @param bold true for bold
     * @return its outline, its baseline at y = 0 and starting at x = 0
     */
    public static Shape getTextOutline(String text, double size, boolean bold)
    {
        Path2D.Double outline = new Path2D.Double();
        if (text == null || text.isEmpty())
        {
            return outline;
        }
        DiagramTextFonts fonts = DiagramTextFonts.getInstance();
        List<GlyphVector> glyphs = fonts.createGlyphs(DiagramFont.STANDARD, bold, false, (float) size, text);
        double x = 0;
        for (GlyphVector aPart : glyphs)
        {
            outline.append(AffineTransform.getTranslateInstance(x, 0).createTransformedShape(aPart.getOutline()), false);
            x += fonts.getWidth(aPart);
        }
        return outline;
    }

    /**
     * @return the width of the text, as drawn by {@link #drawText}
     */
    public static double getTextWidth(String text, double size, boolean bold)
    {
        if (text == null || text.isEmpty())
        {
            return 0;
        }
        DiagramTextFonts fonts = DiagramTextFonts.getInstance();
        double width = 0;
        for (GlyphVector aPart : fonts.createGlyphs(DiagramFont.STANDARD, bold, false, (float) size, text))
        {
            width += fonts.getWidth(aPart);
        }
        return width;
    }

    /**
     * @param center where the middle of the text goes, halfway up its capital letters
     * @param angle in radians, clockwise on the screen
     * @return the text, centered, turned, as filled
     */
    public static Shape getCenteredText(String text, double size, boolean bold, Point2D center, double angle)
    {
        double width = getTextWidth(text, size, bold);
        AffineTransform transform = AffineTransform.getTranslateInstance(center.getX(), center.getY());
        transform.rotate(angle);
        transform.translate(-width / 2, size * 0.36);
        return transform.createTransformedShape(getTextOutline(text, size, bold));
    }

    /**
     * @return the box around the text placed by {@link #getCenteredText}, turned the same way (to catch the mouse)
     */
    public static Shape getCenteredTextBox(String text, double size, boolean bold, Point2D center, double angle)
    {
        double width = getTextWidth(text, size, bold);
        AffineTransform transform = AffineTransform.getTranslateInstance(center.getX(), center.getY());
        transform.rotate(angle);
        return transform.createTransformedShape(new Rectangle2D.Double(-width / 2 - 3, -size * 0.6, width + 6, size * 1.2));
    }

    /**
     * Fills a text centered on a point
     */
    public static void drawText(Graphics2D g2, String text, double size, boolean bold, Point2D center, double angle, Color color)
    {
        Color oldColor = g2.getColor();
        g2.setColor(color);
        g2.fill(getCenteredText(text, size, bold, center, angle));
        g2.setColor(oldColor);
    }

    /**
     * Fills a text whose baseline starts at a point (left aligned)
     */
    public static void drawTextAt(Graphics2D g2, String text, double size, boolean bold, double x, double baseline, Color color)
    {
        Color oldColor = g2.getColor();
        g2.setColor(color);
        g2.fill(AffineTransform.getTranslateInstance(x, baseline).createTransformedShape(getTextOutline(text, size, bold)));
        g2.setColor(oldColor);
    }

    /**
     * Draws a dimension measured from face to face inside a room: a thin line between both points, a stroke at 45° at each end,
     * the length written above it as read
     */
    public static void drawInsideDimension(Graphics2D g2, Point2D from, Point2D to, double textSize)
    {
        drawInsideDimension(g2, from, to, textSize, INK);
    }

    /**
     * Same, in a color
     */
    public static void drawInsideDimension(Graphics2D g2, Point2D from, Point2D to, double textSize, Color color)
    {
        double length = from.distance(to);
        if (length < 1e-6)
        {
            return;
        }
        double dx = (to.getX() - from.getX()) / length;
        double dy = (to.getY() - from.getY()) / length;
        double nx = dy;
        double ny = -dx;
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.setColor(color);
        g2.setStroke(new BasicStroke(0.8f));
        g2.draw(new Line2D.Double(from, to));
        g2.setStroke(new BasicStroke(1.3f));
        for (Point2D p : new Point2D[] { from, to })
        {
            double tx = (dx + nx) * 4;
            double ty = (dy + ny) * 4;
            g2.draw(new Line2D.Double(p.getX() - tx, p.getY() - ty, p.getX() + tx, p.getY() + ty));
        }
        double textAngle = getReadableAngle(Math.atan2(dy, dx));
        double distance = textSize * 0.75;
        Point2D center = new Point2D.Double((from.getX() + to.getX()) / 2 + Math.sin(textAngle) * distance,
                (from.getY() + to.getY()) / 2 - Math.cos(textAngle) * distance);
        drawText(g2, formatCentimeters(length), textSize, false, center, textAngle, color);
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    /**
     * @param angle of a direction, in radians
     * @return the angle of a text along this direction, never upside down
     */
    public static double getReadableAngle(double angle)
    {
        double a = Math.IEEEremainder(angle, 2 * Math.PI);
        if (a > Math.PI / 2 + 1e-6 || a <= -Math.PI / 2 + 1e-6)
        {
            a += Math.PI;
        }
        return Math.IEEEremainder(a, 2 * Math.PI);
    }

    /**
     * Draws parallel lines at 45° inside a shape: the hatch of the blocks
     */
    public static void hatch(Graphics2D g2, Shape shape, double spacing, Color color, float width)
    {
        Rectangle2D bounds = shape.getBounds2D();
        if (bounds.isEmpty())
        {
            return;
        }
        Shape oldClip = g2.getClip();
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.clip(shape);
        g2.setColor(color);
        g2.setStroke(new BasicStroke(width));
        GeneralPath lines = new GeneralPath();
        for (Rectangle2D aPlace : getSeparatePlaces(shape, spacing))
        {
            // Only where the shape lies: lines across a whole building for its two end walls take long to clip
            double end = Math.ceil((aPlace.getMaxX() + aPlace.getMaxY()) / spacing);
            for (double i = Math.floor((aPlace.getMinX() + aPlace.getMinY()) / spacing); i <= end; i++)
            {
                // x + y = c
                double c = i * spacing;
                double top = Math.max(aPlace.getMinY(), c - aPlace.getMaxX());
                double bottom = Math.min(aPlace.getMaxY(), c - aPlace.getMinX());
                if (top < bottom)
                {
                    lines.moveTo(c - top, top);
                    lines.lineTo(c - bottom, bottom);
                }
            }
        }
        g2.draw(lines);
        g2.setClip(oldClip);
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    /**
     * @return the lines of the hatch of a shape, cut at its border: to be kept when it is drawn again and again, as clipping them at each
     *         drawing takes long
     */
    static Shape getHatch(Area shape, double spacing)
    {
        // Where each line x + y = rank * spacing crosses the border: inside from one crossing to the next one, by pairs
        Map<Integer, List<Double>> crossings = new TreeMap<Integer, List<Double>>();
        for (List<Point2D> aLoop : PlanGeometry.getLoops(shape))
        {
            for (int i = 0; i < aLoop.size(); i++)
            {
                Point2D p = aLoop.get(i);
                Point2D q = aLoop.get((i + 1) % aLoop.size());
                double from = (p.getX() + p.getY()) / spacing;
                double to = (q.getX() + q.getY()) / spacing;
                for (int aRank = (int) Math.ceil(Math.min(from, to)); aRank < Math.max(from, to); aRank++)
                {
                    double y = p.getY() + (aRank - from) / (to - from) * (q.getY() - p.getY());
                    crossings.computeIfAbsent(aRank, r -> new ArrayList<Double>()).add(y);
                }
            }
        }
        GeneralPath lines = new GeneralPath();
        crossings.forEach((aRank, ys) -> {
            ys.sort(null);
            for (int i = 0; i + 1 < ys.size(); i += 2)
            {
                lines.moveTo(aRank * spacing - ys.get(i), ys.get(i));
                lines.lineTo(aRank * spacing - ys.get(i + 1), ys.get(i + 1));
            }
        });
        return lines;
    }

    /**
     * @param margin kept around each part of the shape
     * @return the boxes around the parts of the shape, those that touch each other put together
     */
    private static List<Rectangle2D> getSeparatePlaces(Shape shape, double margin)
    {
        List<Rectangle2D> places = new ArrayList<Rectangle2D>();
        for (List<Point2D> aLoop : PlanGeometry.getLoops(shape))
        {
            Rectangle2D place = new Rectangle2D.Double(aLoop.get(0).getX(), aLoop.get(0).getY(), 0, 0);
            aLoop.forEach(place::add);
            place.setRect(place.getX() - margin, place.getY() - margin, place.getWidth() + 2 * margin, place.getHeight() + 2 * margin);
            for (int i = 0; i < places.size(); i++)
            {
                if (places.get(i).intersects(place))
                {
                    place.add(places.remove(i));
                    i = -1; // larger, it may now touch one seen before
                }
            }
            places.add(place);
        }
        return places;
    }

    /**
     * @return where {@link #drawDimensionLine} draws its line
     */
    static Point2D[] getDimensionLine(Point2D from, Point2D to, double offset)
    {
        double length = Math.max(1e-6, from.distance(to));
        double nx = (to.getY() - from.getY()) / length * offset;
        double ny = -(to.getX() - from.getX()) / length * offset;
        return new Point2D[] { new Point2D.Double(from.getX() + nx, from.getY() + ny), new Point2D.Double(to.getX() + nx, to.getY() + ny) };
    }

    /**
     * Draws a dimension line between two points with its ticks (oblique strokes) and its extension lines from where it measures
     *
     * @param from first point measured
     * @param to second point measured
     * @param offset distance of the dimension line from the measured points, along the left normal of from → to (negative
     *            for the other side)
     * @param color of the line and of the ticks
     */
    public static void drawDimensionLine(Graphics2D g2, Point2D from, Point2D to, double offset, Color color)
    {
        double length = from.distance(to);
        if (length < 1e-6)
        {
            return;
        }
        double dx = (to.getX() - from.getX()) / length;
        double dy = (to.getY() - from.getY()) / length;
        double nx = dy;
        double ny = -dx;
        Point2D a = new Point2D.Double(from.getX() + nx * offset, from.getY() + ny * offset);
        Point2D b = new Point2D.Double(to.getX() + nx * offset, to.getY() + ny * offset);
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        double sign = Math.signum(offset) == 0 ? 1 : Math.signum(offset);
        g2.setColor(THIN);
        g2.setStroke(new BasicStroke(0.7f));
        double gap = Math.min(8, Math.abs(offset) / 3);
        for (Point2D[] anEnd : new Point2D[][] { { from, a }, { to, b } })
        {
            Point2D p = anEnd[0];
            Point2D q = anEnd[1];
            g2.draw(new Line2D.Double(p.getX() + nx * sign * gap, p.getY() + ny * sign * gap, q.getX() + nx * sign * 6,
                    q.getY() + ny * sign * 6));
        }
        g2.setColor(color);
        g2.setStroke(new BasicStroke(0.9f));
        g2.draw(new Line2D.Double(a.getX() - dx * 8, a.getY() - dy * 8, b.getX() + dx * 8, b.getY() + dy * 8));
        g2.setStroke(new BasicStroke(1.4f));
        for (Point2D p : new Point2D[] { a, b })
        {
            // A stroke at 45° from the line
            double tx = (dx + nx) * 4.5;
            double ty = (dy + ny) * 4.5;
            g2.draw(new Line2D.Double(p.getX() - tx, p.getY() - ty, p.getX() + tx, p.getY() + ty));
        }
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    /**
     * @param centimeters a length
     * @return it as written on a plan: whole centimeters, one decimal if needed ("227", "7,5")
     */
    public static String formatCentimeters(double centimeters)
    {
        double rounded = Math.round(centimeters * 10) / 10.0;
        if (Math.abs(rounded - Math.rint(rounded)) < 1e-9)
        {
            return Long.toString(Math.round(rounded));
        }
        return String.format(Locale.FRANCE, "%.1f", rounded);
    }

    /**
     * @param centimeters an altitude
     * @return it in meters with its sign, as on a section: "+0,70", "±0,00", "-2,50"
     */
    public static String formatAltitude(double centimeters)
    {
        double meters = Math.round(centimeters) / 100.0;
        if (Math.abs(meters) < 0.005)
        {
            return "±0,00";
        }
        return (meters > 0 ? "+" : "-") + String.format(Locale.FRANCE, "%.2f", Math.abs(meters));
    }

    /**
     * @param meters an altitude NGF
     * @return it with two decimals, French style
     */
    public static String formatMeters(double meters)
    {
        return String.format(Locale.FRANCE, "%.2f", meters);
    }

    /**
     * @param squareCentimeters an area
     * @return it in square meters, "12,37 m²"
     */
    public static String formatArea(double squareCentimeters)
    {
        return String.format(Locale.FRANCE, "%.2f m²", squareCentimeters / 10000.0);
    }

    /**
     * @param area a closed shape
     * @return its surface (holes taken out)
     */
    public static double getSurface(Area area)
    {
        double surface = 0;
        for (List<Point2D> aLoop : PlanGeometry.getLoops(area))
        {
            surface += PlanGeometry.getSignedArea(aLoop);
        }
        return Math.abs(surface);
    }

    /**
     * @return an angle, to a tenth of a degree
     */
    public static String formatDegrees(double degrees)
    {
        double rounded = Math.round(degrees * 10) / 10.0;
        return (rounded == Math.rint(rounded) ? String.valueOf((long) rounded) : String.format("%.1f", rounded)) + "\u00b0";
    }

    /**
     * Draws a length in a violet pill, of the same size on the screen whatever the zoom
     */
    public static void drawPill(Graphics2D g2, String text, Point2D center, double zoom, boolean isTyping)
    {
        double size = 12 / zoom;
        double width = getTextWidth(text, size, true) + 14 / zoom;
        double height = 20 / zoom;
        Point2D place = new Point2D.Double(center.getX(), center.getY() - 22 / zoom);
        RoundRectangle2D pill = new RoundRectangle2D.Double(place.getX() - width / 2, place.getY() - height / 2, width, height, height,
                height);
        Color oldColor = g2.getColor();
        g2.setColor(isTyping ? Color.WHITE : VIOLET);
        g2.fill(pill);
        g2.setColor(VIOLET);
        g2.setStroke(new BasicStroke((float) (1.5 / zoom)));
        g2.draw(pill);
        drawText(g2, text, size, true, place, 0, isTyping ? VIOLET : Color.WHITE);
        g2.setColor(oldColor);
    }

    /**
     * Draws the whole length of a line in a pill, near the middle of the part of the line the user sees: it can always be read
     * while a long wall is drawn, its start out of the view
     *
     * @param visible the part of the plan shown
     */
    public static void drawLengthPill(Graphics2D g2, String text, Point2D start, Point2D end, Rectangle2D visible, double zoom,
            boolean isTyping)
    {
        Point2D middle = getVisibleMiddle(start, end, visible);
        if (middle == null)
        {
            middle = new Point2D.Double((start.getX() + end.getX()) / 2, (start.getY() + end.getY()) / 2);
        }
        else
        {
            // The pill is drawn above this point: kept wholly inside the view
            double halfWidth = (getTextWidth(text, 12 / zoom, true) + 22 / zoom) / 2;
            double x = Math.max(visible.getMinX() + halfWidth, Math.min(visible.getMaxX() - halfWidth, middle.getX()));
            middle = new Point2D.Double(x, Math.max(visible.getMinY() + 36 / zoom, middle.getY()));
        }
        drawPill(g2, text, middle, zoom, isTyping);
    }

    /**
     * @return the middle of the part of a line inside a view, null if it isn't in it
     */
    public static Point2D getVisibleMiddle(Point2D start, Point2D end, Rectangle2D visible)
    {
        double dx = end.getX() - start.getX();
        double dy = end.getY() - start.getY();
        double from = 0;
        double to = 1;
        double[][] axes = { { start.getX(), dx, visible.getMinX(), visible.getMaxX() },
                { start.getY(), dy, visible.getMinY(), visible.getMaxY() } };
        for (double[] anAxis : axes)
        {
            if (Math.abs(anAxis[1]) < 1e-9)
            {
                if (anAxis[0] < anAxis[2] || anAxis[0] > anAxis[3])
                {
                    return null;
                }
                continue;
            }
            double a = (anAxis[2] - anAxis[0]) / anAxis[1];
            double b = (anAxis[3] - anAxis[0]) / anAxis[1];
            from = Math.max(from, Math.min(a, b));
            to = Math.min(to, Math.max(a, b));
        }
        double middle = (from + to) / 2;
        return from > to ? null : new Point2D.Double(start.getX() + dx * middle, start.getY() + dy * middle);
    }

    /**
     * @return the part of the plan an editor shows, on the graph
     */
    public static Rectangle2D getVisiblePart(IEditorPart editorPart)
    {
        Rectangle visible = editorPart.getSwingComponent().getVisibleRect();
        Rectangle2D part = new Rectangle2D.Double();
        part.setFrameFromDiagonal(editorPart.toGraphPoint(new Point2D.Double(visible.getMinX(), visible.getMinY())),
                editorPart.toGraphPoint(new Point2D.Double(visible.getMaxX(), visible.getMaxY())));
        return part;
    }

    /**
     * @param slope 1 for 100 %
     * @return a pitch as roofers write it, then as builders do
     */
    static String formatPitch(double slope)
    {
        return Math.round(slope * 100) + " % (" + Math.round(Math.toDegrees(Math.atan(slope))) + "\u00b0)";
    }

    /**
     * @return how many pixels a centimeter takes where something is drawn
     */
    static double getScale(Graphics2D g2)
    {
        return Math.max(1e-3, Math.sqrt(Math.abs(g2.getTransform().getDeterminant())));
    }

    /**
     * @param key of a string of the building plan
     * @return it in the user's language, the key itself if missing
     */
    public static String getString(String key)
    {
        try
        {
            return ResourceBundle.getBundle(STRINGS, Locale.getDefault()).getString(key);
        }
        catch (MissingResourceException e)
        {
            return key;
        }
    }

    /** The strings of the plugin */
    public static final String STRINGS = "properties.FloorPlanDiagramGraphStrings";
}
