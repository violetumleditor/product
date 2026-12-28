/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.file.export.drawio;

import java.awt.Color;
import java.awt.geom.PathIterator;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.zip.Deflater;

import com.horstmann.violet.framework.file.export.DiagramExport;
import com.horstmann.violet.framework.file.export.DiagramExport.ExportedConnector;
import com.horstmann.violet.framework.file.export.DiagramExport.ExportedShape;
import com.horstmann.violet.framework.file.export.DiagramExport.Text;
import com.horstmann.violet.framework.shape.library.vector.VectorFigure;
import com.horstmann.violet.product.diagram.abstracts.property.ArrowHead;
import com.horstmann.violet.product.diagram.abstracts.property.LineStyle;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;
import com.horstmann.violet.product.diagram.abstracts.property.text.DiagramFont;
import com.horstmann.violet.product.diagram.abstracts.property.text.TextRun;
import com.horstmann.violet.product.diagram.abstracts.property.text.TextStyle;

/**
 * Writes a diagram as a draw.io file (.drawio, uncompressed XML): each node is a cell drawing its figures through a stencil of
 * its own (the {@code shape=stencil(...)} style, compressed as draw.io compresses them), inside the cell of its parent node; its
 * texts are text cells inside it (HTML labels: bold, italic, underline, color, size and font of each piece); each plain link is
 * an edge attached to its nodes at the very points Violet draws, with its corner points, color, width, dashes and arrow heads,
 * its texts beside it; other links are cells drawing their figures.
 */
public final class DrawioDiagramWriter
{
    /** Extension of the files written */
    public static final String EXTENSION = ".drawio";

    private DrawioDiagramWriter()
    {
    }

    /**
     * @param export the diagram
     * @param title name of the diagram, the name of its page
     * @return the content of the .drawio file
     */
    public static String write(DiagramExport export, String title)
    {
        StringBuilder cells = new StringBuilder();
        int textCount = 0;
        for (Object anElement : export.getElements())
        {
            if (anElement instanceof ExportedShape)
            {
                ExportedShape shape = (ExportedShape) anElement;
                Rectangle2D box = shape.getBox();
                String parentId = shape.getParent() == null ? "1" : shape.getParent().getId();
                Rectangle2D parentBox = shape.getParent() == null ? null : shape.getParent().getBox();
                if (box != null)
                {
                    cells.append("<mxCell id=\"").append(shape.getId()).append("\" value=\"\" style=\"")
                            .append(escape(getShapeStyle(shape))).append("\" vertex=\"1\" parent=\"").append(parentId).append("\">")
                            .append(geometry(box, parentBox)).append("</mxCell>");
                }
                // Inside its node, so that they move with it
                String textParent = box != null ? shape.getId() : "1";
                Rectangle2D textParentBox = box != null ? box : null;
                for (Text aText : shape.getTexts())
                {
                    cells.append(textCell(shape.getId() + "-t" + textCount++, aText, textParent, textParentBox));
                }
            }
            else
            {
                ExportedConnector connector = (ExportedConnector) anElement;
                cells.append(edgeCell(connector));
                for (Text aText : connector.getTexts())
                {
                    cells.append(textCell(connector.getId() + "-t" + textCount++, aText, "1", null));
                }
            }
        }
        String name = escape(title == null || title.isBlank() ? "Diagram" : title);
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<mxfile host=\"Violet UML Editor\" type=\"device\">"
                + "<diagram id=\"violet\" name=\"" + name + "\"><mxGraphModel grid=\"1\" gridSize=\"10\" guides=\"1\" tooltips=\"1\""
                + " connect=\"1\" arrows=\"1\" fold=\"1\" page=\"0\" pageScale=\"1\" math=\"0\" shadow=\"0\"><root>"
                + "<mxCell id=\"0\"/><mxCell id=\"1\" parent=\"0\"/>" + cells + "</root></mxGraphModel></diagram></mxfile>\n";
    }

    /**
     * @return the name of a file for a diagram: its name without the characters a file name refuses, then .drawio
     */
    public static String getFileName(String diagramName)
    {
        String base = diagramName == null ? "" : diagramName.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
        return (base.isEmpty() ? "diagram" : base) + EXTENSION;
    }

    private static String getShapeStyle(ExportedShape shape)
    {
        StringBuilder style = new StringBuilder();
        if (!shape.getFigures().isEmpty())
        {
            style.append("shape=stencil(").append(compress(getStencil(shape))).append(");");
        }
        else
        {
            style.append("rounded=0;");
        }
        style.append("html=1;whiteSpace=wrap;fillColor=none;strokeColor=none;");
        if (shape.getNode() == null)
        {
            // A link drawn as it is: not a target of other links
            style.append("connectable=0;");
        }
        else
        {
            // Holds the shapes of its children (and its texts), moved with it
            style.append("container=1;collapsible=0;recursiveResize=0;");
        }
        return style.toString();
    }

    /**
     * @return the stencil drawing the figures of a shape, in pixels from the top left corner of its box
     */
    private static String getStencil(ExportedShape shape)
    {
        Rectangle2D box = shape.getBox();
        StringBuilder xml = new StringBuilder("<shape name=\"violet\" w=\"").append(number(Math.max(1, box.getWidth())))
                .append("\" h=\"").append(number(Math.max(1, box.getHeight()))).append("\" aspect=\"variable\"><foreground>");
        for (VectorFigure aFigure : shape.getFigures())
        {
            double dx = -box.getX();
            double dy = -box.getY();
            if (aFigure.image() != null)
            {
                Rectangle2D imageBox = aFigure.path().getBounds2D();
                xml.append("<image src=\"data:image/png;base64,").append(Base64.getEncoder().encodeToString(aFigure.image().getPng()))
                        .append("\" x=\"").append(number(imageBox.getX() + dx)).append("\" y=\"").append(number(imageBox.getY() + dy))
                        .append("\" w=\"").append(number(imageBox.getWidth())).append("\" h=\"").append(number(imageBox.getHeight()))
                        .append("\" flipH=\"0\" flipV=\"0\"/>");
                continue;
            }
            if (aFigure.fill() != null)
            {
                xml.append("<fillcolor color=\"").append(hex(aFigure.fill())).append("\"/>").append("<fillalpha alpha=\"")
                        .append(number(aFigure.fill().getAlpha() / 255.0)).append("\"/>");
            }
            if (aFigure.line() != null)
            {
                xml.append("<strokecolor color=\"").append(hex(aFigure.line())).append("\"/>").append("<strokealpha alpha=\"")
                        .append(number(aFigure.line().getAlpha() / 255.0)).append("\"/>").append("<strokewidth width=\"")
                        .append(number(aFigure.weight())).append("\"/>").append("<dashed dashed=\"")
                        .append(aFigure.dashed() ? 1 : 0).append("\"/>");
            }
            xml.append("<path>");
            double[] c = new double[6];
            for (PathIterator it = aFigure.path().getPathIterator(null); !it.isDone(); it.next())
            {
                switch (it.currentSegment(c))
                {
                case PathIterator.SEG_MOVETO:
                    xml.append("<move x=\"").append(number(c[0] + dx)).append("\" y=\"").append(number(c[1] + dy)).append("\"/>");
                    break;
                case PathIterator.SEG_LINETO:
                    xml.append("<line x=\"").append(number(c[0] + dx)).append("\" y=\"").append(number(c[1] + dy)).append("\"/>");
                    break;
                case PathIterator.SEG_QUADTO:
                    xml.append("<quad x1=\"").append(number(c[0] + dx)).append("\" y1=\"").append(number(c[1] + dy))
                            .append("\" x2=\"").append(number(c[2] + dx)).append("\" y2=\"").append(number(c[3] + dy)).append("\"/>");
                    break;
                case PathIterator.SEG_CUBICTO:
                    xml.append("<curve x1=\"").append(number(c[0] + dx)).append("\" y1=\"").append(number(c[1] + dy))
                            .append("\" x2=\"").append(number(c[2] + dx)).append("\" y2=\"").append(number(c[3] + dy))
                            .append("\" x3=\"").append(number(c[4] + dx)).append("\" y3=\"").append(number(c[5] + dy)).append("\"/>");
                    break;
                case PathIterator.SEG_CLOSE:
                    xml.append("<close/>");
                    break;
                default:
                    break;
                }
            }
            xml.append("</path>").append(aFigure.fill() != null && aFigure.line() != null ? "<fillstroke/>"
                    : aFigure.fill() != null ? "<fill/>" : "<stroke/>");
        }
        return xml.append("</foreground></shape>").toString();
    }

    private static String edgeCell(ExportedConnector connector)
    {
        List<Point2D> points = connector.getPoints();
        Point2D first = points.get(0);
        Point2D last = points.get(points.size() - 1);
        Rectangle2D startBox = connector.getStart().getBox();
        Rectangle2D endBox = connector.getEnd().getBox();
        float width = connector.getWidth();
        StringBuilder style = new StringBuilder("html=1;edgeStyle=none;");
        style.append("rounded=").append(connector.getCornerRadius() > 0 ? 1 : 0).append(';');
        if (connector.getCornerRadius() > 0)
        {
            style.append("arcSize=").append(connector.getCornerRadius() * 2).append(';');
        }
        style.append("strokeColor=").append(hex(connector.getColor())).append(";strokeWidth=").append(number(width)).append(';');
        LineStyle lineStyle = connector.getLineStyle();
        if (LineStyle.DOTTED.equals(lineStyle))
        {
            style.append("dashed=1;dashPattern=").append(number((2.5 + 1.5 * width) / width)).append(' ')
                    .append(number((1.5 + width) / width)).append(';');
        }
        else if (LineStyle.DASHED.equals(lineStyle))
        {
            style.append("dashed=1;dashPattern=").append(number((5 + 3 * width) / width)).append(' ')
                    .append(number((3 + 2 * width) / width)).append(';');
        }
        style.append(arrow("start", connector.getStartArrowHead(), width)).append(arrow("end", connector.getEndArrowHead(), width));
        style.append("exitX=").append(fraction(first.getX() - startBox.getX(), startBox.getWidth())).append(";exitY=")
                .append(fraction(first.getY() - startBox.getY(), startBox.getHeight())).append(";exitDx=0;exitDy=0;exitPerimeter=0;");
        style.append("entryX=").append(fraction(last.getX() - endBox.getX(), endBox.getWidth())).append(";entryY=")
                .append(fraction(last.getY() - endBox.getY(), endBox.getHeight())).append(";entryDx=0;entryDy=0;entryPerimeter=0;");
        StringBuilder cell = new StringBuilder("<mxCell id=\"").append(connector.getId()).append("\" value=\"\" style=\"")
                .append(escape(style.toString())).append("\" edge=\"1\" parent=\"1\" source=\"").append(connector.getStart().getId())
                .append("\" target=\"").append(connector.getEnd().getId()).append("\"><mxGeometry relative=\"1\" as=\"geometry\">")
                .append("<mxPoint x=\"").append(number(first.getX())).append("\" y=\"").append(number(first.getY()))
                .append("\" as=\"sourcePoint\"/><mxPoint x=\"").append(number(last.getX())).append("\" y=\"")
                .append(number(last.getY())).append("\" as=\"targetPoint\"/>");
        if (points.size() > 2)
        {
            cell.append("<Array as=\"points\">");
            for (int i = 1; i < points.size() - 1; i++)
            {
                cell.append("<mxPoint x=\"").append(number(points.get(i).getX())).append("\" y=\"")
                        .append(number(points.get(i).getY())).append("\"/>");
            }
            cell.append("</Array>");
        }
        return cell.append("</mxGeometry></mxCell>").toString();
    }

    /**
     * @param end "start" or "end"
     * @return the style of an arrow head: its draw.io name, filled or not, its size
     */
    private static String arrow(String end, ArrowHead head, float width)
    {
        String name = "none";
        boolean filled = false;
        if (ArrowHead.V.equals(head))
        {
            name = "open";
        }
        else if (ArrowHead.HALF_V.equals(head))
        {
            name = "openAsync";
        }
        else if (ArrowHead.TRIANGLE.equals(head))
        {
            name = "block";
        }
        else if (ArrowHead.BLACK_TRIANGLE.equals(head))
        {
            name = "block";
            filled = true;
        }
        else if (ArrowHead.DIAMOND.equals(head))
        {
            name = "diamond";
        }
        else if (ArrowHead.BLACK_DIAMOND.equals(head))
        {
            name = "diamond";
            filled = true;
        }
        StringBuilder style = new StringBuilder(end).append("Arrow=").append(name).append(';').append(end).append("Fill=")
                .append(filled ? 1 : 0).append(';');
        if (head != null && !"none".equals(name))
        {
            double length = Math.max(head.getTotalLength(width), 6);
            style.append(end).append("Size=").append(number(name.equals("diamond") ? length * 1.5 : length)).append(';');
        }
        return style.toString();
    }

    /**
     * @param parentBox the box of the cell holding it, null on the graph
     */
    private static String textCell(String id, Text text, String parentId, Rectangle2D parentBox)
    {
        StringBuilder style = new StringBuilder("text;html=1;strokeColor=none;fillColor=none;whiteSpace=nowrap;overflow=visible;");
        style.append("spacing=0;spacingTop=0;spacingBottom=0;spacingLeft=0;spacingRight=0;verticalAlign=middle;align=")
                .append(alignment(text.justification())).append(';');
        style.append("fontFamily=").append(DiagramFont.STANDARD.getFamily()).append(";fontSize=").append(number(text.size()))
                .append(";fontColor=").append(hex(text.color())).append(";fontStyle=")
                .append((text.bold() ? 1 : 0) + (text.underlined() ? 4 : 0)).append(';');
        if (text.rotation() != 0)
        {
            style.append("rotation=").append(number(text.rotation())).append(';');
        }
        // Not editable as a target of links, moved with its element
        style.append("connectable=0;");
        return "<mxCell id=\"" + id + "\" value=\"" + escape(toHtml(text)) + "\" style=\"" + escape(style.toString())
                + "\" vertex=\"1\" parent=\"" + parentId + "\">" + geometry(text.box(), parentBox) + "</mxCell>";
    }

    /**
     * @return the text as the HTML of a draw.io label: the lines separated by line breaks, each piece in a span giving its own
     *         style; the lines aligned otherwise than the text as a whole in a div of their own
     */
    private static String toHtml(Text text)
    {
        boolean hasOwnAlignments = false;
        for (Integer anAlignment : text.lineJustifications())
        {
            hasOwnAlignments |= anAlignment != null && anAlignment != text.justification();
        }
        StringBuilder html = new StringBuilder();
        for (int i = 0; i < text.lines().size(); i++)
        {
            StringBuilder line = new StringBuilder();
            for (TextRun aRun : text.lines().get(i))
            {
                line.append(span(aRun));
            }
            if (hasOwnAlignments)
            {
                Integer alignment = i < text.lineJustifications().size() ? text.lineJustifications().get(i) : null;
                html.append("<div style=\"text-align:").append(alignment(alignment == null ? text.justification() : alignment))
                        .append("\">").append(line.length() == 0 ? "<br>" : line).append("</div>");
            }
            else
            {
                if (i > 0)
                {
                    html.append("<br>");
                }
                html.append(line);
            }
        }
        return html.toString();
    }

    private static String span(TextRun run)
    {
        String characters = escape(run.text()).replace("  ", "&nbsp; ");
        TextStyle style = run.style();
        StringBuilder css = new StringBuilder();
        if (style.bold())
        {
            css.append("font-weight:bold;");
        }
        if (style.italic())
        {
            css.append("font-style:italic;");
        }
        if (style.underlined())
        {
            css.append("text-decoration:underline;");
        }
        if (style.color() != null)
        {
            css.append("color:").append(hex(style.color())).append(';');
        }
        if (style.size() > 0)
        {
            css.append("font-size:").append(number(style.size())).append("px;");
        }
        if (style.font() != null && style.font() != DiagramFont.STANDARD)
        {
            css.append("font-family:").append(style.font().getFamily()).append(';');
        }
        return css.length() == 0 ? characters : "<span style=\"" + css + "\">" + characters + "</span>";
    }

    private static String alignment(int justification)
    {
        return justification == MultiLineString.Justification.LEFT ? "left"
                : justification == MultiLineString.Justification.RIGHT ? "right" : "center";
    }

    /**
     * @param parentBox the box of the parent cell, null on the graph: a child's geometry is relative to its parent
     */
    private static String geometry(Rectangle2D box, Rectangle2D parentBox)
    {
        double x = box.getX() - (parentBox == null ? 0 : parentBox.getX());
        double y = box.getY() - (parentBox == null ? 0 : parentBox.getY());
        return "<mxGeometry x=\"" + number(x) + "\" y=\"" + number(y) + "\" width=\"" + number(Math.max(1, box.getWidth()))
                + "\" height=\"" + number(Math.max(1, box.getHeight())) + "\" as=\"geometry\"/>";
    }

    private static String fraction(double value, double size)
    {
        return number(size <= 0 ? 0.5 : value / size);
    }

    /**
     * Compresses a stencil as draw.io does (Graph.compress): its characters encoded as encodeURIComponent does, deflated without
     * header, then in base 64
     */
    static String compress(String xml)
    {
        StringBuilder encoded = new StringBuilder();
        for (byte aByte : xml.getBytes(StandardCharsets.UTF_8))
        {
            int c = aByte & 0xFF;
            if (c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c >= '0' && c <= '9' || "-_.!~*'()".indexOf(c) >= 0)
            {
                encoded.append((char) c);
            }
            else
            {
                encoded.append('%').append(String.format(Locale.ROOT, "%02X", c));
            }
        }
        Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION, true);
        deflater.setInput(encoded.toString().getBytes(StandardCharsets.US_ASCII));
        deflater.finish();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        while (!deflater.finished())
        {
            int count = deflater.deflate(buffer);
            bytes.write(buffer, 0, count);
        }
        deflater.end();
        return Base64.getEncoder().encodeToString(bytes.toByteArray());
    }

    private static String number(double value)
    {
        if (Double.isNaN(value) || Double.isInfinite(value))
        {
            return "0";
        }
        String text = String.format(Locale.ROOT, "%.2f", value);
        text = text.replaceAll("0+$", "").replaceAll("\\.$", "");
        return text.equals("-0") ? "0" : text;
    }

    private static String hex(Color color)
    {
        return color == null ? "none" : String.format(Locale.ROOT, "#%02X%02X%02X", color.getRed(), color.getGreen(), color.getBlue());
    }

    private static String escape(String text)
    {
        if (text == null)
        {
            return "";
        }
        StringBuilder result = new StringBuilder();
        for (char c : text.toCharArray())
        {
            switch (c)
            {
            case '&':
                result.append("&amp;");
                break;
            case '<':
                result.append("&lt;");
                break;
            case '>':
                result.append("&gt;");
                break;
            case '"':
                result.append("&quot;");
                break;
            case '\n':
                result.append("&#10;");
                break;
            default:
                if (c >= 0x20 || c == '\t')
                {
                    result.append(c);
                }
            }
        }
        return result.toString();
    }
}
