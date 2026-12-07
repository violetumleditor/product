package com.horstmann.violet.framework.shape.visio;

import java.awt.Color;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.horstmann.violet.framework.shape.ShapeLibrary;
import com.horstmann.violet.framework.shape.VectorDrawing;
import com.horstmann.violet.framework.shape.visio.VisioModel.Geometry;
import com.horstmann.violet.framework.shape.visio.VisioModel.Master;
import com.horstmann.violet.framework.shape.visio.VisioModel.Row;
import com.horstmann.violet.framework.shape.visio.VisioModel.Shape;
import com.horstmann.violet.framework.shape.visio.VisioModel.Stencil;
import com.horstmann.violet.framework.shape.visio.VisioModel.StyleSheet;

/**
 * Turns a Visio stencil into a library of shapes of Violet (see {@link ShapeLibrary}), each master becoming a vector shape
 * ({@link VectorDrawing}): its geometry (lines, arcs, elliptical arcs, Bézier curves, NURBS, ellipses, groups with their
 * transformations) and its colors, line weights and dashes. What Violet doesn't draw is left out: texts (the node has its own),
 * pictures embedded in a master, shadows, gradients (drawn with their first color), connection points (links reach what is
 * drawn). A master with nothing left to draw is skipped and counted.
 */
public final class VisioLibraryImporter
{
    /** Extensions of the stencils that can be imported, the most usual first */
    public static final List<String> EXTENSIONS = List.of(".vssx", ".vssm", ".vsdx", ".vsdm", ".vstx", ".vstm", ".vsx", ".vdx",
            ".vtx");

    /** Why a file can't be imported */
    public enum Problem
    {
        /** Binary format of Visio 2003 to 2010 (.vss, .vsd), to be saved again as .vssx */
        BINARY_VISIO,
        /** Not a Visio file */
        NOT_A_STENCIL,
        /** A Visio file whose parts can't be read */
        DAMAGED,
        /** A stencil without any shape Violet can draw */
        NO_SHAPE
    }

    /** A file that can't be imported, and why */
    public static final class ImportException extends IOException
    {
        private static final long serialVersionUID = 1L;

        private final Problem problem;

        ImportException(Problem problem, String message, Throwable cause)
        {
            super(message, cause);
            this.problem = problem;
        }

        public Problem getProblem()
        {
            return this.problem;
        }
    }

    /**
     * A library made from a stencil
     *
     * @param name of the library: the title of the stencil, else the name of its file
     * @param text the library file (see {@link ShapeLibrary})
     * @param shapeCount shapes in the library
     * @param skippedCount masters left out, nothing being left to draw (pictures, texts only)
     */
    public record Result(String name, String text, int shapeCount, int skippedCount)
    {
    }

    /** Pixels of a diagram per inch of Visio, at the size the shapes are dropped */
    private static final double PIXELS_PER_INCH = 72;
    /** Size of the largest side of a shape at creation, in pixels */
    private static final double MAX_SIDE = 160;
    private static final double MIN_SIDE = 40;
    /** Grid of the diagrams: sizes are rounded to it */
    private static final double GRID = 10;
    /** Points per curve of a NURBS approximated by lines */
    private static final int NURBS_SAMPLES = 24;

    /** The colors of Visio named by their index (cells written "0" to "23") */
    private static final int[] VISIO_PALETTE = { 0x000000, 0xFFFFFF, 0xFF0000, 0x00FF00, 0x0000FF, 0xFFFF00, 0xFF00FF, 0x00FFFF,
            0x800000, 0x008000, 0x000080, 0x808000, 0x800080, 0x008080, 0xC0C0C0, 0xE6E6E6, 0xCDCDCD, 0xB3B3B3, 0x9A9A9A, 0x808080,
            0x666666, 0x4D4D4D, 0x333333, 0x1A1A1A };

    private VisioLibraryImporter()
    {
    }

    /**
     * @param data the bytes of the stencil file
     * @param fileName its name, the name of the library if the stencil has no title
     * @return the library
     * @throws ImportException if the file is no stencil Violet can read, or has no shape it can draw
     */
    public static Result convert(byte[] data, String fileName) throws ImportException
    {
        Stencil stencil;
        try
        {
            stencil = VisioStencilReader.read(data);
        }
        catch (VisioStencilReader.UnsupportedFormatException e)
        {
            throw new ImportException(e.binaryVisio ? Problem.BINARY_VISIO : Problem.NOT_A_STENCIL, e.getMessage(), e);
        }
        catch (IOException | RuntimeException e)
        {
            throw new ImportException(Problem.DAMAGED, e.getMessage(), e);
        }
        String libraryName = stencil.title != null && !stencil.title.isBlank() ? stencil.title.trim()
                : getBaseName(fileName).replace('_', ' ').trim();
        StringBuilder text = new StringBuilder();
        text.append("# Imported from the Visio stencil ").append(fileName == null ? "" : fileName.replace('\n', ' ')).append('\n');
        text.append("library: ").append(oneLine(libraryName)).append('\n');
        text.append("library_en: ").append(oneLine(libraryName)).append('\n');
        text.append("vector: yes\n");
        int shapeCount = 0;
        int skippedCount = 0;
        Set<String> names = new HashSet<String>();
        for (Master aMaster : stencil.masters)
        {
            String block;
            try
            {
                block = convertMaster(stencil, aMaster);
            }
            catch (RuntimeException e)
            {
                block = null;
            }
            if (block == null)
            {
                skippedCount++;
                continue;
            }
            String name = uniqueName(oneLine(aMaster.name).replace("===", "=").trim(), names);
            text.append('\n').append("=== ").append(name).append(" ===\n").append(block);
            shapeCount++;
        }
        if (shapeCount == 0)
        {
            throw new ImportException(Problem.NO_SHAPE, "no shape to draw", null);
        }
        return new Result(libraryName, text.toString(), shapeCount, skippedCount);
    }

    /**
     * @return the name of a file without its folder nor its extension
     */
    public static String getBaseName(String fileName)
    {
        if (fileName == null || fileName.isBlank())
        {
            return "Visio";
        }
        String name = fileName.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1);
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }

    /**
     * @return true if the name of this file is the one of a stencil Violet imports
     */
    public static boolean isStencilFileName(String fileName)
    {
        String lower = fileName == null ? "" : fileName.toLowerCase(Locale.ROOT);
        for (String anExtension : EXTENSIONS)
        {
            if (lower.endsWith(anExtension))
            {
                return true;
            }
        }
        return false;
    }

    private static String oneLine(String text)
    {
        return text == null ? "" : text.replaceAll("[\\r\\n\\t]+", " ").trim();
    }

    private static String uniqueName(String name, Set<String> names)
    {
        String base = name.isEmpty() ? "Shape" : name;
        String result = base;
        for (int i = 2; !names.add(result.toLowerCase(Locale.ROOT)); i++)
        {
            result = base + " (" + i + ")";
        }
        return result;
    }

    // ---------------------------------------------------------------- a master

    /** A figure in the coordinates of the master page (inches, y upwards) */
    private record RawFigure(Path2D path, Color fill, Color line, double lineWeight, boolean dashed, VectorDrawing.Gradient gradient,
            byte[] png, String part)
    {
    }

    /** A path between two MoveTo, with whether it comes back to its start */
    private record SubPath(Path2D path, boolean closed)
    {
    }

    /**
     * @return the block of the shape in the library, properties then figures, or null if nothing is left to draw
     */
    private static String convertMaster(Stencil stencil, Master master)
    {
        List<RawFigure> figures = new ArrayList<RawFigure>();
        for (int i = 0; i < master.shapes.size(); i++)
        {
            collectFigures(stencil, master.shapes.get(i), new AffineTransform(), String.valueOf(i), figures);
        }
        if (figures.isEmpty())
        {
            return null;
        }
        Rectangle2D bounds = null;
        for (RawFigure aFigure : figures)
        {
            Rectangle2D figureBounds = aFigure.path().getBounds2D();
            bounds = bounds == null ? figureBounds : bounds.createUnion(figureBounds);
        }
        double width = bounds.getWidth();
        double height = bounds.getHeight();
        if (width <= 1e-9 && height <= 1e-9)
        {
            return null;
        }
        // A drawing of a single horizontal or vertical line still gets a little room across it
        double minExtent = Math.max(width, height) * 0.1;
        if (width < minExtent)
        {
            bounds = new Rectangle2D.Double(bounds.getCenterX() - minExtent / 2, bounds.getY(), minExtent, height);
            width = minExtent;
        }
        if (height < minExtent)
        {
            bounds = new Rectangle2D.Double(bounds.getX(), bounds.getCenterY() - minExtent / 2, width, minExtent);
            height = minExtent;
        }
        double pixelsPerInch = PIXELS_PER_INCH;
        double largest = Math.max(width, height) * pixelsPerInch;
        if (largest > MAX_SIDE)
        {
            pixelsPerInch *= MAX_SIDE / largest;
        }
        else if (largest < MIN_SIDE)
        {
            pixelsPerInch *= MIN_SIDE / largest;
        }
        double nodeWidth = Math.max(GRID, Math.round(width * pixelsPerInch / GRID) * GRID);
        double nodeHeight = Math.max(GRID, Math.round(height * pixelsPerInch / GRID) * GRID);
        // From the master page (inches, y upwards) to fractions of the node (y downwards)
        AffineTransform toFractions = new AffineTransform(1 / width, 0, 0, -1 / height, -bounds.getX() / width,
                (bounds.getY() + height) / height);
        StringBuilder block = new StringBuilder();
        block.append("size: ").append(VectorDrawingFormat.number(nodeWidth)).append(" x ")
                .append(VectorDrawingFormat.number(nodeHeight)).append('\n');
        block.append("text: ").append(isTextInside(master) ? "inside" : "below").append('\n');
        for (RawFigure aFigure : figures)
        {
            Path2D path = new Path2D.Double(aFigure.path(), toFractions);
            double weight = Math.max(0.4, Math.min(4, aFigure.lineWeight() * pixelsPerInch));
            block.append(VectorDrawing.format(path, aFigure.fill(), aFigure.line(), weight, aFigure.dashed(), aFigure.gradient(),
                    aFigure.png(), aFigure.part()))
                    .append('\n');
        }
        return block.toString();
    }

    /**
     * @return true if the text of the master goes inside it: a single shape (a box of a flowchart) whose text isn't placed
     *         below it, rather than an icon made of several parts named below
     */
    private static boolean isTextInside(Master master)
    {
        if (master.shapes.size() != 1)
        {
            return false;
        }
        Shape shape = master.shapes.get(0);
        if (shape.isGroup() || !shape.children.isEmpty())
        {
            return false;
        }
        double textY = number(shape.cells.get("TxtPinY"), Double.NaN);
        double height = number(shape.cells.get("Height"), Double.NaN);
        return Double.isNaN(textY) || Double.isNaN(height) || (textY >= 0 && textY <= height);
    }

    /**
     * Adds the figures of a shape and of the shapes it groups, behind them, in the coordinates of the master page
     *
     * @param part the path of the shape in its groups ("0.2": shape 2 of the shape 0), told by its figures
     */
    private static void collectFigures(Stencil stencil, Shape shape, AffineTransform parentTransform, String part,
            List<RawFigure> figures)
    {
        double width = number(shape.cells.get("Width"), 0);
        double height = number(shape.cells.get("Height"), 0);
        AffineTransform transform = new AffineTransform(parentTransform);
        transform.translate(number(shape.cells.get("PinX"), 0), number(shape.cells.get("PinY"), 0));
        transform.rotate(number(shape.cells.get("Angle"), 0));
        transform.scale(isTrue(shape.cells.get("FlipX")) ? -1 : 1, isTrue(shape.cells.get("FlipY")) ? -1 : 1);
        transform.translate(-number(shape.cells.get("LocPinX"), width / 2), -number(shape.cells.get("LocPinY"), height / 2));

        VectorDrawing.Gradient gradient = resolveGradient(stencil, shape);
        Color fill = gradient != null ? gradient.colors().get(0) : resolveFill(stencil, shape);
        Color line = resolveLine(stencil, shape);
        double lineWeight = number(lookUp(stencil, shape, "LineWeight", true), 0.01);
        String linePattern = lookUp(stencil, shape, "LinePattern", true);
        boolean dashed = linePattern != null && number(linePattern, 1) > 1;

        if (shape.picture != null)
        {
            addPicture(shape, width, height, transform, part, figures);
        }
        Path2D fillPath = new Path2D.Double(Path2D.WIND_EVEN_ODD);
        Path2D linePath = new Path2D.Double(Path2D.WIND_EVEN_ODD);
        boolean isSamePath = true;
        for (Geometry aGeometry : shape.geometries)
        {
            if (isTrue(aGeometry.cells.get("NoShow")))
            {
                continue;
            }
            boolean hasFill = fill != null && !isTrue(aGeometry.cells.get("NoFill"));
            boolean hasLine = line != null && !isTrue(aGeometry.cells.get("NoLine"));
            if (!hasFill && !hasLine)
            {
                continue;
            }
            for (SubPath aSubPath : toSubPaths(aGeometry, width, height))
            {
                Path2D placed = new Path2D.Double(aSubPath.path(), transform);
                boolean isFilled = hasFill && aSubPath.closed();
                if (isFilled)
                {
                    fillPath.append(placed, false);
                }
                if (hasLine)
                {
                    linePath.append(placed, false);
                }
                if (isFilled != hasLine)
                {
                    isSamePath = false;
                }
            }
        }
        boolean hasFillPath = !isEmpty(fillPath);
        boolean hasLinePath = !isEmpty(linePath);
        if (hasFillPath && hasLinePath && isSamePath)
        {
            figures.add(new RawFigure(fillPath, fill, line, lineWeight, dashed, gradient, null, part));
        }
        else
        {
            if (hasFillPath)
            {
                figures.add(new RawFigure(fillPath, fill, null, lineWeight, false, gradient, null, part));
            }
            if (hasLinePath)
            {
                figures.add(new RawFigure(linePath, null, line, lineWeight, dashed, null, null, part));
            }
        }
        for (int i = 0; i < shape.children.size(); i++)
        {
            collectFigures(stencil, shape.children.get(i), transform, part + "." + i, figures);
        }
    }

    /**
     * Adds the picture of a foreign shape, in the box of the picture within the shape (ImgOffsetX, ImgWidth...), as a PNG of at
     * most {@link #MAX_PICTURE_SIDE} pixels; nothing if it can't be decoded (a JPEG in the browser)
     */
    private static void addPicture(Shape shape, double width, double height, AffineTransform transform, String part,
            List<RawFigure> figures)
    {
        byte[] png = toPng(shape.picture);
        if (png == null)
        {
            return;
        }
        double x = number(shape.cells.get("ImgOffsetX"), 0);
        double y = number(shape.cells.get("ImgOffsetY"), 0);
        double w = number(shape.cells.get("ImgWidth"), width);
        double h = number(shape.cells.get("ImgHeight"), height);
        if (w <= 0 || h <= 0)
        {
            return;
        }
        Rectangle2D box = transform.createTransformedShape(new Rectangle2D.Double(x, y, w, h)).getBounds2D();
        figures.add(new RawFigure(new Path2D.Double(box), null, null, 0, false, null, png, part));
    }

    /** Largest side of a picture kept in a library, in pixels: twice the largest shape, for sharp screens */
    private static final int MAX_PICTURE_SIDE = 320;

    /**
     * @return the picture as a PNG, made smaller if needed; null if it can't be decoded
     */
    private static byte[] toPng(byte[] data)
    {
        try
        {
            java.awt.image.BufferedImage image = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(data));
            if (image == null)
            {
                return null;
            }
            double scale = Math.min(1, (double) MAX_PICTURE_SIDE / Math.max(image.getWidth(), image.getHeight()));
            boolean isPng = data.length > 4 && (data[0] & 0xff) == 0x89 && data[1] == 'P' && data[2] == 'N' && data[3] == 'G';
            if (scale >= 1 && isPng)
            {
                return data;
            }
            int w = Math.max(1, (int) Math.round(image.getWidth() * scale));
            int h = Math.max(1, (int) Math.round(image.getHeight() * scale));
            java.awt.image.BufferedImage smaller = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D g2 = smaller.createGraphics();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2.setRenderingHint(java.awt.RenderingHints.KEY_RENDERING, java.awt.RenderingHints.VALUE_RENDER_QUALITY);
            g2.drawImage(image, 0, 0, w, h, null);
            g2.dispose();
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            javax.imageio.ImageIO.write(smaller, "png", out);
            return out.toByteArray();
        }
        catch (Exception | LinkageError e)
        {
            // No JPEG decoder in the browser, or a damaged picture
            return null;
        }
    }

    private static boolean isEmpty(Path2D path)
    {
        PathIterator it = path.getPathIterator(null);
        return it.isDone();
    }

    // ---------------------------------------------------------------- styles

    /**
     * @return the value of a cell of the shape, else of its line (or fill) style sheets, up to the first one giving it
     */
    private static String lookUp(Stencil stencil, Shape shape, String cell, boolean isLineCell)
    {
        String value = shape.cells.get(cell);
        if (value != null)
        {
            return value;
        }
        String styleId = isLineCell ? shape.lineStyle : shape.fillStyle;
        Set<String> visited = new HashSet<String>();
        while (styleId != null && visited.add(styleId))
        {
            StyleSheet style = stencil.styleSheets.get(styleId);
            if (style == null)
            {
                return null;
            }
            value = style.cells.get(cell);
            if (value != null)
            {
                return value;
            }
            styleId = isLineCell ? style.lineStyle : style.fillStyle;
        }
        return null;
    }

    /**
     * @return the gradient filling the shape (FillGradientEnabled, stops of its FillGradient section), null if it has none
     */
    private static VectorDrawing.Gradient resolveGradient(Stencil stencil, Shape shape)
    {
        if (!isTrue(lookUp(stencil, shape, "FillGradientEnabled", false)) || shape.gradientStops.size() < 2)
        {
            return null;
        }
        List<Color> colors = new ArrayList<Color>();
        List<Float> positions = new ArrayList<Float>();
        for (int i = 0; i < shape.gradientStops.size(); i++)
        {
            String[] aStop = shape.gradientStops.get(i);
            Color color = parseColor(stencil, aStop[0]);
            if (color == null)
            {
                continue;
            }
            Color stopColor = withTransparency(color, number(aStop[1], 0));
            colors.add(stopColor == null ? new Color(color.getRed(), color.getGreen(), color.getBlue(), 0) : stopColor);
            positions.add((float) number(aStop[2], (double) i / (shape.gradientStops.size() - 1)));
        }
        return VectorDrawing.createGradient(colors, positions, number(lookUp(stencil, shape, "FillGradientAngle", false), 0));
    }

    /**
     * @return the color filling the shape, null if it isn't filled
     */
    private static Color resolveFill(Stencil stencil, Shape shape)
    {
        String pattern = lookUp(stencil, shape, "FillPattern", false);
        if (pattern != null && number(pattern, 1) == 0)
        {
            return null;
        }
        Color color = parseColor(stencil, lookUp(stencil, shape, "FillForegnd", false));
        if (color == null)
        {
            color = Color.WHITE;
        }
        double transparency = number(lookUp(stencil, shape, "FillForegndTrans", false), 0);
        return withTransparency(color, transparency);
    }

    /**
     * @return the color of the lines of the shape, null if they aren't drawn
     */
    private static Color resolveLine(Stencil stencil, Shape shape)
    {
        String pattern = lookUp(stencil, shape, "LinePattern", true);
        if (pattern != null && number(pattern, 1) == 0)
        {
            return null;
        }
        Color color = parseColor(stencil, lookUp(stencil, shape, "LineColor", true));
        if (color == null)
        {
            color = Color.BLACK;
        }
        double transparency = number(lookUp(stencil, shape, "LineColorTrans", true), 0);
        return withTransparency(color, transparency);
    }

    private static Color withTransparency(Color color, double transparency)
    {
        if (transparency >= 0.99)
        {
            return null;
        }
        if (transparency <= 0.01)
        {
            return color;
        }
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), (int) Math.round(255 * (1 - transparency)));
    }

    /**
     * @return the color of a cell: #rrggbb, or the index of a color of the document or of Visio; null when the file gives none
     *         (a color of a theme Violet doesn't read)
     */
    private static Color parseColor(Stencil stencil, String value)
    {
        if (value == null)
        {
            return null;
        }
        String text = value.trim();
        if (text.matches("#[0-9a-fA-F]{6}"))
        {
            return new Color(Integer.parseInt(text.substring(1), 16));
        }
        if (text.matches("\\d+"))
        {
            String rgb = stencil.colors.get(text);
            if (rgb != null && rgb.matches("#[0-9a-fA-F]{6}"))
            {
                return new Color(Integer.parseInt(rgb.substring(1), 16));
            }
            int index = Integer.parseInt(text);
            return index < VISIO_PALETTE.length ? new Color(VISIO_PALETTE[index]) : null;
        }
        return null;
    }

    // ---------------------------------------------------------------- geometry

    /**
     * @return the paths of a geometry section, in the coordinates of its shape (inches, y upwards)
     */
    private static List<SubPath> toSubPaths(Geometry geometry, double width, double height)
    {
        List<SubPath> result = new ArrayList<SubPath>();
        Path2D.Double current = null;
        Point2D.Double start = null;
        Point2D.Double point = new Point2D.Double();
        for (Row aRow : geometry.rows)
        {
            String type = aRow.type == null ? "" : aRow.type;
            boolean relative = type.startsWith("Rel");
            double sx = relative ? width : 1;
            double sy = relative ? height : 1;
            double x = number(aRow.cells.get("X"), 0) * sx;
            double y = number(aRow.cells.get("Y"), 0) * sy;
            switch (type)
            {
            case "MoveTo":
            case "RelMoveTo":
                addSubPath(result, current, start);
                current = new Path2D.Double();
                current.moveTo(x, y);
                start = new Point2D.Double(x, y);
                point.setLocation(x, y);
                continue;
            case "Ellipse":
            {
                addSubPath(result, current, start);
                current = null;
                start = null;
                double ax = number(aRow.cells.get("A"), 0);
                double ay = number(aRow.cells.get("B"), 0);
                double bx = number(aRow.cells.get("C"), 0);
                double by = number(aRow.cells.get("D"), 0);
                AffineTransform toEllipse = new AffineTransform(ax - x, ay - y, bx - x, by - y, x, y);
                Path2D.Double ellipse = new Path2D.Double();
                ellipse.moveTo(1, 0);
                appendCircleArc(ellipse, 0, 0, 1, 0, 2 * Math.PI);
                ellipse.closePath();
                result.add(new SubPath(new Path2D.Double(ellipse, toEllipse), true));
                continue;
            }
            case "InfiniteLine":
                continue;
            default:
                break;
            }
            if (current == null)
            {
                // A geometry starting without MoveTo starts where its first row goes
                current = new Path2D.Double();
                current.moveTo(point.x, point.y);
                start = new Point2D.Double(point.x, point.y);
            }
            switch (type)
            {
            case "LineTo":
            case "RelLineTo":
            case "SplineStart":
            case "SplineKnot":
                current.lineTo(x, y);
                break;
            case "ArcTo":
                appendArcTo(current, point, x, y, number(aRow.cells.get("A"), 0));
                break;
            case "EllipticalArcTo":
            case "RelEllipticalArcTo":
                appendEllipticalArcTo(current, point, x, y, number(aRow.cells.get("A"), 0) * sx, number(aRow.cells.get("B"), 0) * sy,
                        number(aRow.cells.get("C"), 0), number(aRow.cells.get("D"), 1));
                break;
            case "RelCubBezTo":
                current.curveTo(number(aRow.cells.get("A"), 0) * sx, number(aRow.cells.get("B"), 0) * sy,
                        number(aRow.cells.get("C"), 0) * sx, number(aRow.cells.get("D"), 0) * sy, x, y);
                break;
            case "RelQuadBezTo":
                current.quadTo(number(aRow.cells.get("A"), 0) * sx, number(aRow.cells.get("B"), 0) * sy, x, y);
                break;
            case "NURBSTo":
                appendNurbs(current, point, x, y, aRow, width, height);
                break;
            case "PolylineTo":
                appendPolyline(current, x, y, aRow, width, height);
                break;
            default:
                if (aRow.cells.containsKey("X") && aRow.cells.containsKey("Y"))
                {
                    current.lineTo(x, y);
                }
                else
                {
                    continue;
                }
                break;
            }
            point.setLocation(x, y);
        }
        addSubPath(result, current, start);
        return result;
    }

    private static void addSubPath(List<SubPath> result, Path2D.Double path, Point2D start)
    {
        if (path == null || start == null)
        {
            return;
        }
        Point2D end = path.getCurrentPoint();
        if (end == null)
        {
            return;
        }
        double size = Math.max(path.getBounds2D().getWidth(), path.getBounds2D().getHeight());
        if (size <= 0)
        {
            return;
        }
        boolean closed = end.distance(start) <= Math.max(1e-6, size * 1e-4);
        if (closed)
        {
            path.closePath();
        }
        result.add(new SubPath(path, closed));
    }

    /**
     * Appends a circular arc from the current point to (x, y), bulging by {@code bow} from the middle of its chord: to the right
     * of the chord's direction when positive (y upwards), so counterclockwise
     */
    private static void appendArcTo(Path2D path, Point2D from, double x, double y, double bow)
    {
        double dx = x - from.getX();
        double dy = y - from.getY();
        double chord = Math.hypot(dx, dy);
        if (Math.abs(bow) < 1e-9 || chord < 1e-9)
        {
            path.lineTo(x, y);
            return;
        }
        double mx = (from.getX() + x) / 2 + bow * dy / chord;
        double my = (from.getY() + y) / 2 - bow * dx / chord;
        appendArcThrough(path, from.getX(), from.getY(), mx, my, x, y, new AffineTransform());
    }

    /**
     * Appends an arc of ellipse from the current point to (x, y) through (a, b), the ellipse's major axis making the angle c with
     * the x axis and being d times as long as its minor axis
     */
    private static void appendEllipticalArcTo(Path2D path, Point2D from, double x, double y, double a, double b, double c, double d)
    {
        if (!(d > 1e-9) || Double.isInfinite(d))
        {
            path.lineTo(x, y);
            return;
        }
        // To the space where the ellipse is a circle: turned by -c, major axis divided by d
        AffineTransform toCircle = AffineTransform.getScaleInstance(1 / d, 1);
        toCircle.rotate(-c);
        AffineTransform back;
        try
        {
            back = toCircle.createInverse();
        }
        catch (Exception e)
        {
            path.lineTo(x, y);
            return;
        }
        Point2D p0 = toCircle.transform(from, null);
        Point2D p1 = toCircle.transform(new Point2D.Double(a, b), null);
        Point2D p2 = toCircle.transform(new Point2D.Double(x, y), null);
        appendArcThrough(path, p0.getX(), p0.getY(), p1.getX(), p1.getY(), p2.getX(), p2.getY(), back);
    }

    /**
     * Appends the arc of circle from (x0, y0) through (x1, y1) to (x2, y2), all given in a space mapped to the path's by
     * {@code back}; a line if the points are aligned
     */
    private static void appendArcThrough(Path2D path, double x0, double y0, double x1, double y1, double x2, double y2,
            AffineTransform back)
    {
        double determinant = 2 * (x0 * (y1 - y2) + x1 * (y2 - y0) + x2 * (y0 - y1));
        Point2D end = back.transform(new Point2D.Double(x2, y2), null);
        if (Math.abs(determinant) < 1e-12)
        {
            path.lineTo(end.getX(), end.getY());
            return;
        }
        double s0 = x0 * x0 + y0 * y0;
        double s1 = x1 * x1 + y1 * y1;
        double s2 = x2 * x2 + y2 * y2;
        double cx = (s0 * (y1 - y2) + s1 * (y2 - y0) + s2 * (y0 - y1)) / determinant;
        double cy = (s0 * (x2 - x1) + s1 * (x0 - x2) + s2 * (x1 - x0)) / determinant;
        double r = Math.hypot(x0 - cx, y0 - cy);
        double a0 = Math.atan2(y0 - cy, x0 - cx);
        double a1 = Math.atan2(y1 - cy, x1 - cx);
        double a2 = Math.atan2(y2 - cy, x2 - cx);
        double counterclockwise = normalize(a2 - a0);
        double sweep = normalize(a1 - a0) < counterclockwise ? counterclockwise : counterclockwise - 2 * Math.PI;
        Path2D.Double arc = new Path2D.Double();
        arc.moveTo(x0, y0);
        appendCircleArc(arc, cx, cy, r, a0, sweep);
        double[] coords = new double[6];
        PathIterator it = arc.getPathIterator(back);
        it.next(); // the move to the start, where the path already is
        for (; !it.isDone(); it.next())
        {
            if (it.currentSegment(coords) == PathIterator.SEG_CUBICTO)
            {
                path.curveTo(coords[0], coords[1], coords[2], coords[3], coords[4], coords[5]);
            }
        }
    }

    /** @return the angle in [0, 2 pi) */
    private static double normalize(double angle)
    {
        double result = angle % (2 * Math.PI);
        return result < 0 ? result + 2 * Math.PI : result;
    }

    /**
     * Appends an arc of circle as cubic curves, at most a quarter of turn each, from the angle start (where the path is)
     */
    private static void appendCircleArc(Path2D path, double cx, double cy, double r, double start, double sweep)
    {
        int segments = Math.max(1, (int) Math.ceil(Math.abs(sweep) / (Math.PI / 2) - 1e-9));
        double step = sweep / segments;
        double k = 4.0 / 3 * Math.tan(step / 4);
        double angle = start;
        for (int i = 0; i < segments; i++)
        {
            double cos0 = Math.cos(angle);
            double sin0 = Math.sin(angle);
            double cos1 = Math.cos(angle + step);
            double sin1 = Math.sin(angle + step);
            path.curveTo(cx + r * (cos0 - k * sin0), cy + r * (sin0 + k * cos0), cx + r * (cos1 + k * sin1),
                    cy + r * (sin1 - k * cos1), cx + r * cos1, cy + r * sin1);
            angle += step;
        }
    }

    /**
     * Appends a NURBS curve (NURBSTo row): its formula NURBS(knotLast, degree, xType, yType, x1, y1, knot1, weight1, ...) gives
     * the control points between the current point (first knot C, first weight D) and (x, y) (second to last knot A, last
     * weight B); approximated by lines, or by a line through its control points if it can't be computed
     */
    private static void appendNurbs(Path2D path, Point2D from, double x, double y, Row row, double width, double height)
    {
        List<Double> values = readFunction(row, "E", "NURBS");
        List<double[]> points = new ArrayList<double[]>();
        List<Double> knots = new ArrayList<Double>();
        List<Double> weights = new ArrayList<Double>();
        points.add(new double[] { from.getX(), from.getY() });
        knots.add(number(row.cells.get("C"), 0));
        weights.add(number(row.cells.get("D"), 1));
        int degree = 3;
        if (values.size() >= 4)
        {
            double lastKnot = values.get(0);
            degree = (int) Math.round(values.get(1));
            boolean xRelative = values.get(2) == 0;
            boolean yRelative = values.get(3) == 0;
            for (int i = 4; i + 3 < values.size(); i += 4)
            {
                points.add(new double[] { values.get(i) * (xRelative ? width : 1), values.get(i + 1) * (yRelative ? height : 1) });
                knots.add(values.get(i + 2));
                weights.add(values.get(i + 3));
            }
            // A is the second to last knot, the formula gives the last one
            knots.add(number(row.cells.get("A"), lastKnot));
            knots.add(lastKnot);
        }
        else
        {
            knots.add(number(row.cells.get("A"), 1));
        }
        points.add(new double[] { x, y });
        weights.add(number(row.cells.get("B"), 1));
        List<double[]> curve = evaluateNurbs(points, knots, weights, degree);
        if (curve == null)
        {
            for (int i = 1; i < points.size(); i++)
            {
                path.lineTo(points.get(i)[0], points.get(i)[1]);
            }
            return;
        }
        for (double[] aPoint : curve)
        {
            path.lineTo(aPoint[0], aPoint[1]);
        }
        path.lineTo(x, y);
    }

    /**
     * @return points along the rational B-spline, without its start; null if its knots don't make one
     */
    private static List<double[]> evaluateNurbs(List<double[]> points, List<Double> givenKnots, List<Double> weights, int degree)
    {
        int n = points.size();
        int p = Math.max(1, Math.min(degree, n - 1));
        List<Double> knots = new ArrayList<Double>(givenKnots);
        while (knots.size() < n + p + 1)
        {
            knots.add(knots.get(knots.size() - 1));
        }
        while (knots.size() > n + p + 1)
        {
            knots.remove(knots.size() - 1);
        }
        for (int i = 1; i < knots.size(); i++)
        {
            if (knots.get(i) < knots.get(i - 1))
            {
                return null;
            }
        }
        double low = knots.get(p);
        double high = knots.get(n);
        if (!(high > low))
        {
            return null;
        }
        List<double[]> result = new ArrayList<double[]>();
        int samples = NURBS_SAMPLES * Math.max(1, n - p);
        for (int s = 1; s < samples; s++)
        {
            double u = low + (high - low) * s / samples;
            int k = p;
            while (k < n - 1 && u >= knots.get(k + 1))
            {
                k++;
            }
            double[][] d = new double[p + 1][3];
            for (int j = 0; j <= p; j++)
            {
                int index = Math.max(0, Math.min(n - 1, k - p + j));
                double w = weights.get(index);
                d[j][0] = points.get(index)[0] * w;
                d[j][1] = points.get(index)[1] * w;
                d[j][2] = w;
            }
            for (int r = 1; r <= p; r++)
            {
                for (int j = p; j >= r; j--)
                {
                    int i = k - p + j;
                    double denominator = knots.get(i + p - r + 1) - knots.get(i);
                    double alpha = denominator == 0 ? 0 : (u - knots.get(i)) / denominator;
                    for (int c = 0; c < 3; c++)
                    {
                        d[j][c] = (1 - alpha) * d[j - 1][c] + alpha * d[j][c];
                    }
                }
            }
            if (d[p][2] == 0 || Double.isNaN(d[p][0]) || Double.isNaN(d[p][1]))
            {
                return null;
            }
            result.add(new double[] { d[p][0] / d[p][2], d[p][1] / d[p][2] });
        }
        return result;
    }

    /**
     * Appends a polyline (PolylineTo row): its formula POLYLINE(xType, yType, x1, y1, ...) gives the points before (x, y)
     */
    private static void appendPolyline(Path2D path, double x, double y, Row row, double width, double height)
    {
        List<Double> values = readFunction(row, "A", "POLYLINE");
        if (values.size() >= 2)
        {
            boolean xRelative = values.get(0) == 0;
            boolean yRelative = values.get(1) == 0;
            for (int i = 2; i + 1 < values.size(); i += 2)
            {
                path.lineTo(values.get(i) * (xRelative ? width : 1), values.get(i + 1) * (yRelative ? height : 1));
            }
        }
        path.lineTo(x, y);
    }

    /**
     * @return the numbers given to a function written in a cell ("NURBS(1, 3, 0, 0, ...)"), from its formula or its value
     */
    private static List<Double> readFunction(Row row, String cell, String function)
    {
        List<Double> values = new ArrayList<Double>();
        String text = null;
        for (String aCandidate : new String[] { row.formulas.get(cell), row.cells.get(cell) })
        {
            if (aCandidate != null && aCandidate.trim().toUpperCase(Locale.ROOT).startsWith(function))
            {
                text = aCandidate.trim();
                break;
            }
        }
        if (text == null)
        {
            return values;
        }
        int open = text.indexOf('(');
        int close = text.lastIndexOf(')');
        if (open < 0 || close < open)
        {
            return values;
        }
        for (String aValue : text.substring(open + 1, close).split(","))
        {
            values.add(number(aValue.trim(), 0));
        }
        return values;
    }

    // ---------------------------------------------------------------- cells

    private static double number(String value, double defaultValue)
    {
        if (value == null)
        {
            return defaultValue;
        }
        String text = value.trim();
        if (text.isEmpty())
        {
            return defaultValue;
        }
        try
        {
            return Double.parseDouble(text);
        }
        catch (NumberFormatException e)
        {
            // A value with its unit ("12 mm"), as some files write it: its number, taken as inches
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("^-?\\d+(\\.\\d+)?([eE]-?\\d+)?").matcher(text);
            return m.find() ? Double.parseDouble(m.group()) : defaultValue;
        }
    }

    private static boolean isTrue(String value)
    {
        if (value == null)
        {
            return false;
        }
        String text = value.trim();
        return text.equals("1") || text.equalsIgnoreCase("true");
    }

    /** Formatting of the numbers of the size */
    private static final class VectorDrawingFormat
    {
        static String number(double value)
        {
            return value == Math.rint(value) ? Long.toString((long) value) : String.format(Locale.ROOT, "%.1f", value);
        }
    }
}
