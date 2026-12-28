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
import java.awt.geom.PathIterator;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

/**
 * Writes the lines of a vector shape (see {@link VectorShapeReader} for their syntax)
 */
public class VectorShapeWriter
{
    /**
     * @return the line of a figure, whose path is already in fractions of the size
     */
    public String formatFigure(Path2D path, Color fill, Color line, double weight, boolean dashed, VectorFigure.Gradient gradient,
            byte[] png)
    {
        return formatFigure(path, fill, line, weight, dashed, gradient, png, null);
    }

    /**
     * @param part the shape of the original drawing the figure comes from (see {@link VectorFigure#part()}), or null
     * @return the line of a figure, whose path is already in fractions of the size
     */
    public String formatFigure(Path2D path, Color fill, Color line, double weight, boolean dashed, VectorFigure.Gradient gradient,
            byte[] png, String part)
    {
        return formatFigure(path, fill, line, weight, dashed, gradient, png, part, DEFAULT_DECIMALS);
    }

    /**
     * @param decimals of the coordinates: more for a figure taken out of a larger drawing (a shape split from its group), whose
     *            fractions would otherwise lose a little at each split
     * @return the line of a figure, whose path is already in fractions of the size
     */
    public String formatFigure(Path2D path, Color fill, Color line, double weight, boolean dashed, VectorFigure.Gradient gradient,
            byte[] png, String part, int decimals)
    {
        StringBuilder text = new StringBuilder(VectorShapeReader.FIGURE_KEYWORD);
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

    /**
     * @param source a library of one vector shape
     * @param figureLines its new figures
     * @return the same shape with these figures and this size, its other properties kept
     */
    public String withFigures(String source, List<String> figureLines, double width, double height)
    {
        StringBuilder result = new StringBuilder();
        boolean isInShape = false;
        boolean isSizeWritten = false;
        for (String aLine : source.split("\\R", -1))
        {
            String trimmed = aLine.trim();
            if (trimmed.startsWith(VectorShapeReader.FIGURE_KEYWORD + " ") || trimmed.equals(VectorShapeReader.FIGURE_KEYWORD))
            {
                continue;
            }
            if (trimmed.startsWith("==="))
            {
                isInShape = true;
            }
            else if (isInShape && trimmed.toLowerCase(Locale.ROOT).startsWith("size:"))
            {
                aLine = formatSize(width, height);
                isSizeWritten = true;
            }
            result.append(aLine).append('\n');
        }
        String text = result.toString().stripTrailing() + "\n";
        if (!isSizeWritten)
        {
            text += formatSize(width, height) + "\n";
        }
        return text + String.join("\n", figureLines) + "\n";
    }

    /**
     * @return the property giving the size of a shape
     */
    public String formatSize(double width, double height)
    {
        return "size: " + formatNumber(width) + " x " + formatNumber(height);
    }

    private void appendNumbers(StringBuilder text, double[] c, int count, int decimals)
    {
        for (int k = 0; k < count; k++)
        {
            text.append(' ').append(formatNumber(c[k], decimals));
        }
    }

    private String formatColor(Color color)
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
    public String formatNumber(double value)
    {
        return formatNumber(value, DEFAULT_DECIMALS);
    }

    /**
     * @return the number with at most these decimals, without useless zeros
     */
    public String formatNumber(double value, int decimalCount)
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

    /** Decimals of the coordinates of the figures */
    private static final int DEFAULT_DECIMALS = 4;
}
