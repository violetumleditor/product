package com.horstmann.violet.framework.shape;

import java.awt.Color;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

import javax.imageio.ImageIO;

import com.horstmann.violet.framework.util.SmoothImage;

/**
 * The drawing of a shape given by vector paths instead of an ASCII drawing (property "vector: yes"): what a library imported
 * from another tool (a Visio stencil) is converted to. Each line of the drawing is one figure:
 *
 * <pre>
 * figure fill=#222931 line=#121212 weight=1.5 dash=no : M 0.5 1 C 0.22 1 0 0.78 0 0.5 ... Z
 * </pre>
 * <p>
 * Coordinates are fractions of the size of the node (0 to 1, y downwards), so the drawing stretches with the node. Commands:
 * {@code M x y}, {@code L x y}, {@code Q x1 y1 x y}, {@code C x1 y1 x2 y2 x y}, {@code Z}. {@code fill} fills the closed parts
 * of the path (even-odd rule, so that a figure can have holes), {@code line} draws all of it, either one may be {@code none};
 * {@code weight} multiplies the thickness of the lines chosen for the node, {@code dash=yes} draws them dashed;
 * {@code gradient=#c8511b@0;#ff9900@1 angle=-0.79} fills with a linear gradient across the figure instead (colors at their
 * positions from 0 to 1, along the angle in radians, y downwards), {@code fill} being its plain color; {@code image=} (a PNG in
 * base 64) draws a picture in the box of the path instead; {@code part=0.2} tells which shape of the original drawing the figure
 * comes from, as the path of its groups (the shape 2 of the group 0), so that a group can be split into its shapes (see
 * {@link #getParts()}). The figures are
 * drawn in their order, each one in its own colors while the node keeps the default colors, else in the colors chosen for it.
 * </p>
 */
public class VectorDrawing
{
    /** Start of a line of the drawing */
    public static final String FIGURE_KEYWORD = "figure";

    /**
     * A figure: one path, filled and/or drawn
     *
     * @param path in fractions of the size of the node, even-odd winding
     * @param fill color of its closed parts, or null
     * @param line color of its lines, or null
     * @param weight multiplies the thickness of the lines of the node
     * @param dashed true to draw its lines dashed
     * @param gradient the gradient filling it instead of its fill color, or null
     * @param image the picture drawn in the box of its path, or null
     * @param part the shape of the original drawing it comes from, as the path of its groups ("0.2"), or null if unknown
     */
    public record Figure(Path2D path, Color fill, Color line, double weight, boolean dashed, Gradient gradient, Picture image,
            String part)
    {
    }

    /**
     * A picture of a figure: a PNG, decoded on first use
     */
    public static final class Picture
    {
        public Picture(byte[] png)
        {
            this.png = png;
        }

        /**
         * @return the picture, null if it can't be decoded
         */
        public synchronized BufferedImage getImage()
        {
            if (!this.isDecoded)
            {
                this.isDecoded = true;
                try
                {
                    this.image = ImageIO.read(new ByteArrayInputStream(this.png));
                }
                catch (IOException | RuntimeException | LinkageError e)
                {
                    this.image = null;
                }
            }
            return this.image;
        }

        /**
         * @return the picture drawn smoothly at any size, null if it can't be decoded
         */
        public synchronized SmoothImage getSmoothImage()
        {
            if (this.smoothImage == null && getImage() != null)
            {
                this.smoothImage = new SmoothImage(getImage());
            }
            return this.smoothImage;
        }

        /**
         * @return the PNG
         */
        public byte[] getPng()
        {
            return this.png;
        }

        private final byte[] png;
        private BufferedImage image;
        private SmoothImage smoothImage;
        private boolean isDecoded;
    }

    /**
     * A linear gradient across a figure
     *
     * @param colors at least two
     * @param positions of the colors, increasing from 0 to 1
     * @param angle of the direction from the first color to the last, in radians, y downwards
     */
    public record Gradient(List<Color> colors, float[] positions, double angle)
    {
    }

    private VectorDrawing(List<Figure> figures)
    {
        this.figures = figures;
    }

    /**
     * @param lines the lines of the drawing, a figure each; blank lines and comments ( # ) skipped
     * @param errors where to tell what can't be read
     * @return the drawing read
     */
    public static VectorDrawing parse(List<String> lines, List<String> errors)
    {
        List<Figure> figures = new ArrayList<Figure>();
        for (String aLine : lines)
        {
            String line = aLine.trim();
            if (line.isEmpty() || line.startsWith("#"))
            {
                continue;
            }
            try
            {
                figures.add(parseFigure(line));
            }
            catch (RuntimeException e)
            {
                errors.add("unreadable figure: " + line);
            }
        }
        return new VectorDrawing(List.copyOf(figures));
    }

    private static Figure parseFigure(String line)
    {
        if (!line.startsWith(FIGURE_KEYWORD))
        {
            throw new IllegalArgumentException(line);
        }
        int colon = line.indexOf(':');
        if (colon < 0)
        {
            throw new IllegalArgumentException(line);
        }
        Color fill = null;
        Color stroke = null;
        double weight = 1;
        boolean dashed = false;
        String gradientStops = null;
        double angle = 0;
        Picture picture = null;
        String part = null;
        for (String anAttribute : line.substring(FIGURE_KEYWORD.length(), colon).trim().split("\\s+"))
        {
            int equal = anAttribute.indexOf('=');
            if (equal < 0)
            {
                continue;
            }
            String key = anAttribute.substring(0, equal).toLowerCase(Locale.ROOT);
            String value = anAttribute.substring(equal + 1);
            switch (key)
            {
            case "fill":
                fill = parseColor(value);
                break;
            case "line":
                stroke = parseColor(value);
                break;
            case "weight":
                weight = Double.parseDouble(value);
                break;
            case "dash":
                dashed = value.equalsIgnoreCase("yes") || value.equalsIgnoreCase("true");
                break;
            case "gradient":
                gradientStops = value;
                break;
            case "angle":
                angle = Double.parseDouble(value);
                break;
            case "image":
                picture = new Picture(Base64.getDecoder().decode(value));
                break;
            case "part":
                part = value.isEmpty() ? null : value;
                break;
            default:
                break;
            }
        }
        Gradient gradient = gradientStops == null ? null : parseGradient(gradientStops, angle);
        return new Figure(parsePath(line.substring(colon + 1)), fill, stroke, weight, dashed, gradient, picture, part);
    }

    /**
     * @return the gradient of stops written color@position;color@position..., null if it has less than two
     */
    private static Gradient parseGradient(String stops, double angle)
    {
        List<Color> colors = new ArrayList<Color>();
        List<Float> positions = new ArrayList<Float>();
        for (String aStop : stops.split(";"))
        {
            int at = aStop.indexOf('@');
            Color color = parseColor(at < 0 ? aStop : aStop.substring(0, at));
            if (color == null)
            {
                continue;
            }
            float position = at < 0 ? (colors.isEmpty() ? 0 : 1) : Float.parseFloat(aStop.substring(at + 1));
            colors.add(color);
            positions.add(position);
        }
        return createGradient(colors, positions, angle);
    }

    /**
     * @return a gradient of these stops, their positions put in order within 0 to 1 and made strictly increasing, null if they are
     *         less than two
     */
    public static Gradient createGradient(List<Color> colors, List<Float> positions, double angle)
    {
        if (colors.size() < 2 || colors.size() != positions.size())
        {
            return null;
        }
        List<Integer> order = new ArrayList<Integer>();
        for (int i = 0; i < colors.size(); i++)
        {
            order.add(i);
        }
        order.sort((a, b) -> Float.compare(positions.get(a), positions.get(b)));
        List<Color> sortedColors = new ArrayList<Color>();
        float[] sortedPositions = new float[colors.size()];
        float previous = -1;
        for (int i = 0; i < order.size(); i++)
        {
            float position = Math.max(0, Math.min(1, positions.get(order.get(i))));
            if (position <= previous)
            {
                position = previous + 1e-4f;
            }
            sortedColors.add(colors.get(order.get(i)));
            sortedPositions[i] = position;
            previous = position;
        }
        if (sortedPositions[sortedPositions.length - 1] > 1)
        {
            // Pushed beyond the end by equal positions there: squeezed back
            float last = sortedPositions[sortedPositions.length - 1];
            for (int i = 0; i < sortedPositions.length; i++)
            {
                sortedPositions[i] /= last;
            }
        }
        return new Gradient(List.copyOf(sortedColors), sortedPositions, angle);
    }

    /**
     * @return the color written #rrggbb or #aarrggbb, null for "none"
     */
    private static Color parseColor(String value)
    {
        if (value.equalsIgnoreCase("none") || !value.startsWith("#"))
        {
            return null;
        }
        long argb = Long.parseLong(value.substring(1), 16);
        return value.length() > 7 ? new Color((int) argb, true) : new Color((int) argb);
    }

    /**
     * @return the path of the commands M, L, Q, C, Z
     */
    public static Path2D parsePath(String data)
    {
        Path2D.Double path = new Path2D.Double(Path2D.WIND_EVEN_ODD);
        String[] tokens = data.trim().split("[\\s,]+");
        int i = 0;
        boolean started = false;
        while (i < tokens.length)
        {
            String command = tokens[i++];
            switch (command)
            {
            case "M":
                path.moveTo(number(tokens[i]), number(tokens[i + 1]));
                i += 2;
                started = true;
                break;
            case "L":
                checkStarted(started);
                path.lineTo(number(tokens[i]), number(tokens[i + 1]));
                i += 2;
                break;
            case "Q":
                checkStarted(started);
                path.quadTo(number(tokens[i]), number(tokens[i + 1]), number(tokens[i + 2]), number(tokens[i + 3]));
                i += 4;
                break;
            case "C":
                checkStarted(started);
                path.curveTo(number(tokens[i]), number(tokens[i + 1]), number(tokens[i + 2]), number(tokens[i + 3]),
                        number(tokens[i + 4]), number(tokens[i + 5]));
                i += 6;
                break;
            case "Z":
                checkStarted(started);
                path.closePath();
                break;
            case "":
                break;
            default:
                throw new IllegalArgumentException(command);
            }
        }
        return path;
    }

    private static void checkStarted(boolean started)
    {
        if (!started)
        {
            throw new IllegalArgumentException("no M");
        }
    }

    private static double number(String token)
    {
        return Double.parseDouble(token);
    }

    /**
     * @return the line of the drawing of a figure, whose path is already in fractions of the size
     */
    public static String format(Path2D path, Color fill, Color line, double weight, boolean dashed, Gradient gradient,
            byte[] png)
    {
        return format(path, fill, line, weight, dashed, gradient, png, null);
    }

    /**
     * @param part the shape of the original drawing the figure comes from (see {@link Figure#part()}), or null
     * @return the line of the drawing of a figure, whose path is already in fractions of the size
     */
    public static String format(Path2D path, Color fill, Color line, double weight, boolean dashed, Gradient gradient,
            byte[] png, String part)
    {
        return format(path, fill, line, weight, dashed, gradient, png, part, 4);
    }

    /**
     * @param decimals of the coordinates: more for a figure taken out of a larger drawing (a shape split from its group), whose
     *            fractions would otherwise lose a little at each split
     * @return the line of the drawing of a figure, whose path is already in fractions of the size
     */
    public static String format(Path2D path, Color fill, Color line, double weight, boolean dashed, Gradient gradient,
            byte[] png, String part, int decimals)
    {
        StringBuilder text = new StringBuilder(FIGURE_KEYWORD);
        text.append(" fill=").append(formatColor(fill));
        text.append(" line=").append(formatColor(line));
        text.append(" weight=").append(formatNumber(weight));
        text.append(" dash=").append(dashed ? "yes" : "no");
        if (gradient != null)
        {
            text.append(" gradient=");
            for (int i = 0; i < gradient.colors().size(); i++)
            {
                text.append(i > 0 ? ";" : "").append(formatColor(gradient.colors().get(i))).append('@')
                        .append(formatNumber(gradient.positions()[i]));
            }
            text.append(" angle=").append(formatNumber(gradient.angle()));
        }
        if (part != null)
        {
            text.append(" part=").append(part);
        }
        if (png != null)
        {
            text.append(" image=").append(Base64.getEncoder().encodeToString(png));
        }
        text.append(" :");
        double[] c = new double[6];
        for (PathIterator it = path.getPathIterator(null); !it.isDone(); it.next())
        {
            switch (it.currentSegment(c))
            {
            case PathIterator.SEG_MOVETO:
                text.append(" M");
                appendNumbers(text, c, 2, decimals);
                break;
            case PathIterator.SEG_LINETO:
                text.append(" L");
                appendNumbers(text, c, 2, decimals);
                break;
            case PathIterator.SEG_QUADTO:
                text.append(" Q");
                appendNumbers(text, c, 4, decimals);
                break;
            case PathIterator.SEG_CUBICTO:
                text.append(" C");
                appendNumbers(text, c, 6, decimals);
                break;
            default:
                text.append(" Z");
                break;
            }
        }
        return text.toString();
    }

    private static void appendNumbers(StringBuilder text, double[] c, int count, int decimals)
    {
        for (int k = 0; k < count; k++)
        {
            text.append(' ').append(formatNumber(c[k], decimals));
        }
    }

    private static String formatColor(Color color)
    {
        if (color == null)
        {
            return "none";
        }
        if (color.getAlpha() < 255)
        {
            return String.format(Locale.ROOT, "#%08x", color.getRGB());
        }
        return String.format(Locale.ROOT, "#%06x", color.getRGB() & 0xffffff);
    }

    /**
     * @return the number with at most 4 decimals, without useless zeros
     */
    public static String formatNumber(double value)
    {
        return formatNumber(value, 4);
    }

    /**
     * @return the number with at most these decimals, without useless zeros
     */
    public static String formatNumber(double value, int decimalCount)
    {
        long unit = (long) Math.pow(10, decimalCount);
        long scaled = Math.round(value * unit);
        if (scaled == 0)
        {
            return "0";
        }
        String sign = scaled < 0 ? "-" : "";
        scaled = Math.abs(scaled);
        long whole = scaled / unit;
        long fraction = scaled % unit;
        if (fraction == 0)
        {
            return sign + whole;
        }
        String decimals = String.format(Locale.ROOT, "%0" + decimalCount + "d", fraction).replaceAll("0+$", "");
        return sign + whole + "." + decimals;
    }

    /**
     * The shapes the drawing can be split into, as a group in Visio is: the figures are grouped by the shape they come from one
     * level below the group holding them all (their parts "0.1", "0.2.0", "0.2.1" give "0.1" and "0.2", the latter splitting
     * again into its two shapes; the figures of the group itself, "0", make one more). Figures of an unknown part (a library
     * imported by an older version) each make a part of their own.
     *
     * @return the indexes of the figures of each part, in drawing order; a single part when the drawing can't be split
     */
    public List<List<Integer>> getParts()
    {
        List<String[]> paths = new ArrayList<String[]>();
        int prefix = Integer.MAX_VALUE;
        String[] first = null;
        for (Figure aFigure : this.figures)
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
        java.util.Map<String, List<Integer>> parts = new java.util.LinkedHashMap<String, List<Integer>>();
        for (int i = 0; i < paths.size(); i++)
        {
            String[] path = paths.get(i);
            String key = path == null ? "#" + i : path.length > prefix ? path[prefix] : "";
            parts.computeIfAbsent(key, k -> new ArrayList<Integer>()).add(i);
        }
        List<List<Integer>> result = new ArrayList<List<Integer>>();
        for (List<Integer> aPart : parts.values())
        {
            result.add(List.copyOf(aPart));
        }
        return result;
    }

    /**
     * @return the figures, in drawing order
     */
    public List<Figure> getFigures()
    {
        return this.figures;
    }

    private final List<Figure> figures;
}
