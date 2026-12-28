/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.shape.library.vector;

import java.awt.Color;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

import com.horstmann.violet.framework.shape.AbstractShape;
import com.horstmann.violet.framework.shape.ShapeTextZone;
import com.horstmann.violet.framework.shape.library.common.LibraryTextFile;

/**
 * Reads a vector shape ("vector: yes") from its block of a library file. Each line of its drawing is one figure:
 *
 * <pre>
 * figure fill=#222931 line=#121212 weight=1.5 dash=no : M 0.5 1 C 0.22 1 0 0.78 0 0.5 ... Z
 * </pre>
 * <p>
 * Coordinates are fractions of the size of the shape (0 to 1, y downwards), so the drawing stretches with the node. Commands:
 * {@code M x y}, {@code L x y}, {@code Q x1 y1 x y}, {@code C x1 y1 x2 y2 x y}, {@code Z}. {@code fill} fills the closed parts
 * of the path (even-odd rule, so that a figure can have holes), {@code line} draws all of it, either one may be {@code none};
 * {@code weight} multiplies the thickness of the lines chosen for the node, {@code dash=yes} draws them dashed;
 * {@code gradient=#c8511b@0;#ff9900@1 angle=-0.79} fills with a linear gradient across the figure instead (colors at their
 * positions from 0 to 1, along the angle in radians, y downwards), {@code fill} being its plain color; {@code image=} (a PNG in
 * base 64) draws a picture in the box of the path instead; {@code part=0.2} tells which shape of the original drawing the figure
 * comes from, as the path of its groups (the shape 2 of the group 0), so that a group can be split into its shapes.
 * </p>
 * <p>
 * Its only text zone is below the shape, inside it with "text: inside", none with "text: none".
 * </p>
 */
public final class VectorShapeReader
{
    /** Start of a line of the drawing */
    public static final String FIGURE_KEYWORD = "figure";

    private VectorShapeReader()
    {
    }

    /**
     * @param source a library of one vector shape
     * @return the shape, a new instance; null if it has no block or none drawn by vector paths
     */
    public static VectorShape readShape(String source)
    {
        LibraryTextFile file = LibraryTextFile.parse(source, "");
        if (file.getBlocks().isEmpty() || !file.getBlocks().get(0).isVector())
        {
            return null;
        }
        return read(file.getBlocks().get(0), new ArrayList<String>());
    }

    /**
     * @param block a block saying "vector: yes"
     * @param errors where to tell what can't be read, prefixed by the name of the shape
     * @return the shape read, null if it has no figure
     */
    public static VectorShape read(LibraryTextFile.Block block, List<String> errors)
    {
        List<VectorFigure> figures = new ArrayList<VectorFigure>();
        for (String aLine : block.drawing())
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
                errors.add(block.name() + ": unreadable figure: " + line);
            }
        }
        if (figures.isEmpty())
        {
            errors.add(block.name() + ": nothing to draw");
            return null;
        }
        double[] size = block.getSize();
        double width = size == null ? DEFAULT_SIZE : size[0];
        double height = size == null ? DEFAULT_SIZE : size[1];
        List<ShapeTextZone> zones = new ArrayList<ShapeTextZone>();
        String text = LibraryTextFile.normalizeKey(block.properties().getOrDefault("text", "below"));
        if (!text.startsWith("none"))
        {
            zones.add(new ShapeTextZone("text", CENTER, text.startsWith("inside") ? ShapeTextZone.Side.INSIDE
                    : ShapeTextZone.Side.BELOW));
        }
        AbstractShape.Identity identity = new AbstractShape.Identity(block.name(), block.getLocalizedName(), block.source());
        AbstractShape.Role role = new AbstractShape.Role(width, height, block.isBackground(), block.isUprightText(),
                block.isLinkColored());
        return new VectorShape(identity, role, zones, figures);
    }

    private static VectorFigure parseFigure(String line)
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
        VectorFigure.Picture picture = null;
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
                picture = new VectorFigure.Picture(Base64.getDecoder().decode(value));
                break;
            case "part":
                part = value.isEmpty() ? null : value;
                break;
            default:
                break;
            }
        }
        VectorFigure.Gradient gradient = gradientStops == null ? null : parseGradient(gradientStops, angle);
        return new VectorFigure(parsePath(line.substring(colon + 1)), fill, stroke, weight, dashed, gradient, picture, part);
    }

    /**
     * @return the gradient of stops written color@position;color@position..., null if it has less than two
     */
    private static VectorFigure.Gradient parseGradient(String stops, double angle)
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
        return VectorFigure.Gradient.create(colors, positions, angle);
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

    /** Alignment of its text zone: centered */
    private static final int CENTER = 1;

    /** Size of a shape that tells none */
    private static final double DEFAULT_SIZE = 16;
}
