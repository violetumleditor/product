/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.file.export.visio;

import static com.horstmann.violet.framework.shape.library.visio.VisioLibraryExporter.PACKAGE_RELATIONSHIPS;
import static com.horstmann.violet.framework.shape.library.visio.VisioLibraryExporter.PIXELS_PER_INCH;
import static com.horstmann.violet.framework.shape.library.visio.VisioLibraryExporter.RELATIONSHIP_NAMESPACE;
import static com.horstmann.violet.framework.shape.library.visio.VisioLibraryExporter.VISIO_NAMESPACE;
import static com.horstmann.violet.framework.shape.library.visio.VisioLibraryExporter.cell;
import static com.horstmann.violet.framework.shape.library.visio.VisioLibraryExporter.escape;
import static com.horstmann.violet.framework.shape.library.visio.VisioLibraryExporter.hex;
import static com.horstmann.violet.framework.shape.library.visio.VisioLibraryExporter.number;
import static com.horstmann.violet.framework.shape.library.visio.VisioLibraryExporter.put;
import static com.horstmann.violet.framework.shape.library.visio.VisioLibraryExporter.putBytes;

import java.awt.Color;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipOutputStream;

import com.horstmann.violet.framework.file.export.DiagramExport;
import com.horstmann.violet.framework.file.export.DiagramExport.ExportedConnector;
import com.horstmann.violet.framework.file.export.DiagramExport.ExportedShape;
import com.horstmann.violet.framework.file.export.DiagramExport.Text;
import com.horstmann.violet.framework.shape.library.visio.VisioLibraryExporter;
import com.horstmann.violet.framework.shape.library.vector.VectorFigure;
import com.horstmann.violet.product.diagram.abstracts.property.ArrowHead;
import com.horstmann.violet.product.diagram.abstracts.property.LineStyle;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;
import com.horstmann.violet.product.diagram.abstracts.property.text.TextRun;
import com.horstmann.violet.product.diagram.abstracts.property.text.TextStyle;

/**
 * Writes a diagram as a Visio drawing of Visio 2013 and later (.vsdx), one page at 72 px per inch: each node is a group holding
 * the shapes of its figures (as {@link VisioLibraryExporter} writes a master) and its texts as Visio texts (color, size, bold,
 * italic, underline of each piece, alignment of each line); each plain link is a 1-D connector glued to a connection point of each
 * node at the very place Violet draws its end, with its corner points (which stretch with it), color, weight, dashes and arrow heads
 * (Visio's own, but for the black diamond, which Visio lacks: drawn by the connector); other links are groups drawing their
 * figures. Every shape lies on the page, a child node's upon its parent's.
 */
public final class VisioDiagramWriter
{
    /** Extension of the files written */
    public static final String EXTENSION = ".vsdx";

    /** Room around the diagram on the page, in pixels */
    private static final double MARGIN = 20;

    /**
     * @param export the diagram
     * @param title name of the diagram, the name of its page and the title of the document
     * @return the bytes of the .vsdx file
     * @throws IOException never in practice (all is written in memory)
     */
    public static byte[] write(DiagramExport export, String title) throws IOException
    {
        VisioDiagramWriter writer = new VisioDiagramWriter(export);
        String page = writer.writePage();
        String name = title == null || title.isBlank() ? "Diagram" : title;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes))
        {
            put(zip, "[Content_Types].xml", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                    + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                    + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                    + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                    + "<Default Extension=\"png\" ContentType=\"image/png\"/>"
                    + "<Override PartName=\"/visio/document.xml\" ContentType=\"application/vnd.ms-visio.drawing.main+xml\"/>"
                    + "<Override PartName=\"/visio/pages/pages.xml\" ContentType=\"application/vnd.ms-visio.pages+xml\"/>"
                    + "<Override PartName=\"/visio/pages/page1.xml\" ContentType=\"application/vnd.ms-visio.page+xml\"/>"
                    + "<Override PartName=\"/docProps/core.xml\" ContentType=\"application/vnd.openxmlformats-package.core-properties+xml\"/>"
                    + "<Override PartName=\"/docProps/app.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.extended-properties+xml\"/>"
                    + "</Types>");
            put(zip, "_rels/.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<Relationships xmlns=\""
                    + PACKAGE_RELATIONSHIPS + "\">"
                    + "<Relationship Id=\"rId1\" Type=\"http://schemas.microsoft.com/visio/2010/relationships/document\" Target=\"visio/document.xml\"/>"
                    + "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties\" Target=\"docProps/core.xml\"/>"
                    + "<Relationship Id=\"rId3\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/extended-properties\" Target=\"docProps/app.xml\"/>"
                    + "</Relationships>");
            put(zip, "docProps/core.xml", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                    + "<cp:coreProperties xmlns:cp=\"http://schemas.openxmlformats.org/package/2006/metadata/core-properties\""
                    + " xmlns:dc=\"http://purl.org/dc/elements/1.1/\"><dc:title>" + escape(name) + "</dc:title>"
                    + "<dc:creator>Violet UML Editor</dc:creator></cp:coreProperties>");
            put(zip, "docProps/app.xml", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                    + "<Properties xmlns=\"http://schemas.openxmlformats.org/officeDocument/2006/extended-properties\">"
                    + "<Application>Violet UML Editor</Application><Template/></Properties>");
            put(zip, "visio/document.xml", VisioLibraryExporter.document());
            put(zip, "visio/_rels/document.xml.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<Relationships xmlns=\""
                    + PACKAGE_RELATIONSHIPS + "\">"
                    + "<Relationship Id=\"rId1\" Type=\"http://schemas.microsoft.com/visio/2010/relationships/pages\" Target=\"pages/pages.xml\"/>"
                    + "</Relationships>");
            put(zip, "visio/pages/pages.xml", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<Pages xmlns=\""
                    + VISIO_NAMESPACE + "\" xmlns:r=\"" + RELATIONSHIP_NAMESPACE + "\"><Page ID=\"0\" NameU=\"" + escape(name)
                    + "\" Name=\"" + escape(name) + "\" IsCustomNameU=\"1\" IsCustomName=\"1\">"
                    + "<PageSheet LineStyle=\"0\" FillStyle=\"0\" TextStyle=\"0\">" + cell("PageWidth", writer.pageWidth / PIXELS_PER_INCH)
                    + cell("PageHeight", writer.pageHeight / PIXELS_PER_INCH) + cell("PageScale", 1) + cell("DrawingScale", 1)
                    + cell("DrawingSizeType", 0) + "</PageSheet><Rel r:id=\"rId1\"/></Page></Pages>");
            put(zip, "visio/pages/_rels/pages.xml.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<Relationships xmlns=\""
                    + PACKAGE_RELATIONSHIPS + "\">"
                    + "<Relationship Id=\"rId1\" Type=\"http://schemas.microsoft.com/visio/2010/relationships/page\" Target=\"page1.xml\"/>"
                    + "</Relationships>");
            put(zip, "visio/pages/page1.xml", page);
            if (!writer.pictures.isEmpty())
            {
                StringBuilder rels = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<Relationships xmlns=\"")
                        .append(PACKAGE_RELATIONSHIPS).append("\">");
                int count = 0;
                for (Map.Entry<String, byte[]> aPicture : writer.pictures.entrySet())
                {
                    count++;
                    String file = "image" + count + ".png";
                    rels.append("<Relationship Id=\"").append(aPicture.getKey())
                            .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/image\" Target=\"../media/")
                            .append(file).append("\"/>");
                    putBytes(zip, "visio/media/" + file, aPicture.getValue());
                }
                put(zip, "visio/pages/_rels/page1.xml.rels", rels.append("</Relationships>").toString());
            }
        }
        return bytes.toByteArray();
    }

    /**
     * @return the name of a file for a diagram: its name without the characters a file name refuses, then .vsdx
     */
    public static String getFileName(String diagramName)
    {
        String base = diagramName == null ? "" : diagramName.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
        return (base.isEmpty() ? "diagram" : base) + EXTENSION;
    }

    private VisioDiagramWriter(DiagramExport export)
    {
        this.export = export;
        Rectangle2D bounds = export.getBounds();
        this.left = bounds.getX() - MARGIN;
        this.top = bounds.getY() - MARGIN;
        this.pageWidth = Math.max(1, bounds.getWidth()) + 2 * MARGIN;
        this.pageHeight = Math.max(1, bounds.getHeight()) + 2 * MARGIN;
    }

    private String writePage()
    {
        // The connection points of each node: one per end of a connector, where Violet draws it
        Map<ExportedShape, List<Point2D>> connectionPoints = new IdentityHashMap<ExportedShape, List<Point2D>>();
        for (Object anElement : this.export.getElements())
        {
            if (anElement instanceof ExportedConnector)
            {
                ExportedConnector connector = (ExportedConnector) anElement;
                List<Point2D> points = connector.getPoints();
                connectionPoints.computeIfAbsent(connector.getStart(), k -> new ArrayList<Point2D>()).add(points.get(0));
                connectionPoints.computeIfAbsent(connector.getEnd(), k -> new ArrayList<Point2D>()).add(points.get(points.size() - 1));
            }
        }
        StringBuilder shapes = new StringBuilder();
        StringBuilder connects = new StringBuilder();
        // The sheets of the nodes and connectors first: a connector may be drawn before one of its nodes (a note)
        Map<Object, Integer> sheetIds = new IdentityHashMap<Object, Integer>();
        for (Object anElement : this.export.getElements())
        {
            if (anElement instanceof ExportedConnector || ((ExportedShape) anElement).getBox() != null)
            {
                sheetIds.put(anElement, this.nextId[0]++);
            }
        }
        Map<ExportedShape, Integer> usedPoints = new IdentityHashMap<ExportedShape, Integer>();
        for (Object anElement : this.export.getElements())
        {
            if (anElement instanceof ExportedShape)
            {
                ExportedShape shape = (ExportedShape) anElement;
                List<Point2D> points = connectionPoints.getOrDefault(shape, List.of());
                if (shape.getBox() != null)
                {
                    writeShape(shapes, shape, sheetIds.get(shape), points);
                }
                else
                {
                    for (Text aText : shape.getTexts())
                    {
                        writeText(shapes, aText, null);
                    }
                }
            }
            else
            {
                ExportedConnector connector = (ExportedConnector) anElement;
                // The rows in the order the connection points were listed above: its start, then its end (the next row for a loop)
                int startRow = usedPoints.merge(connector.getStart(), 1, Integer::sum) - 1;
                int endRow = usedPoints.merge(connector.getEnd(), 1, Integer::sum) - 1;
                writeConnector(shapes, connects, connector, sheetIds.get(connector), sheetIds.get(connector.getStart()), startRow,
                        sheetIds.get(connector.getEnd()), endRow);
                for (Text aText : connector.getTexts())
                {
                    writeText(shapes, aText, null);
                }
            }
        }
        StringBuilder page = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<PageContents xmlns=\"")
                .append(VISIO_NAMESPACE).append("\" xmlns:r=\"").append(RELATIONSHIP_NAMESPACE).append("\"><Shapes>").append(shapes)
                .append("</Shapes>");
        if (connects.length() > 0)
        {
            page.append("<Connects>").append(connects).append("</Connects>");
        }
        return page.append("</PageContents>").toString();
    }

    /**
     * Writes a node, or a link drawn as it is: a group of its figures and texts at its box
     *
     * @param id the identifier of its sheet
     * @param connectionPoints where connectors are glued to it, on the graph
     */
    private void writeShape(StringBuilder text, ExportedShape shape, int id, List<Point2D> connectionPoints)
    {
        Rectangle2D box = shape.getBox();
        double width = Math.max(1, box.getWidth()) / PIXELS_PER_INCH;
        double height = Math.max(1, box.getHeight()) / PIXELS_PER_INCH;
        StringBuilder inside = new StringBuilder();
        if (!shape.getFigures().isEmpty())
        {
            // The figures in fractions of the box, as the shapes of a master
            AffineTransform toFractions = new AffineTransform(1 / Math.max(1, box.getWidth()), 0, 0, 1 / Math.max(1, box.getHeight()),
                    -box.getX() / Math.max(1, box.getWidth()), -box.getY() / Math.max(1, box.getHeight()));
            List<VectorFigure> figures = new ArrayList<VectorFigure>();
            for (VectorFigure aFigure : shape.getFigures())
            {
                figures.add(new VectorFigure(new Path2D.Double(aFigure.path(), toFractions), aFigure.fill(), aFigure.line(), aFigure.weight(),
                        aFigure.dashed(), aFigure.gradient(), aFigure.image(), "0"));
            }
            new VisioLibraryExporter.MasterContent(width, height, this.nextId, this.pictures).writeShapes(inside, figures);
        }
        for (Text aText : shape.getTexts())
        {
            writeText(inside, aText, box);
        }
        boolean isGroup = inside.length() > 0;
        text.append("<Shape ID=\"").append(id).append("\" Type=\"").append(isGroup ? "Group" : "Shape")
                .append("\" LineStyle=\"0\" FillStyle=\"0\" TextStyle=\"0\">")
                .append(cell("PinX", toPageX(box.getCenterX()))).append(cell("PinY", toPageY(box.getCenterY())))
                .append(cell("Width", width)).append(cell("Height", height)).append(cell("LocPinX", width / 2))
                .append(cell("LocPinY", height / 2)).append(cell("Angle", 0)).append(cell("LinePattern", 0))
                .append(cell("FillPattern", 0));
        if (!connectionPoints.isEmpty())
        {
            text.append("<Section N=\"Connection\">");
            for (int i = 0; i < connectionPoints.size(); i++)
            {
                Point2D aPoint = connectionPoints.get(i);
                text.append("<Row IX=\"").append(i).append("\">")
                        .append(cell("X", (aPoint.getX() - box.getX()) / PIXELS_PER_INCH))
                        .append(cell("Y", (box.getMaxY() - aPoint.getY()) / PIXELS_PER_INCH)).append(cell("DirX", 0))
                        .append(cell("DirY", 0)).append(cell("Type", 0)).append("</Row>");
            }
            text.append("</Section>");
        }
        if (isGroup)
        {
            text.append("<Shapes>").append(inside).append("</Shapes>");
        }
        text.append("</Shape>");
    }

    /**
     * Writes a text as a shape of its own, without line nor fill
     *
     * @param box the box of the group holding it, null for one lying on the page
     */
    private void writeText(StringBuilder text, Text aText, Rectangle2D box)
    {
        Rectangle2D textBox = aText.box();
        // A little room, so that Visio's font doesn't break the lines
        double width = (textBox.getWidth() + 4) / PIXELS_PER_INCH;
        double height = Math.max(1, textBox.getHeight()) / PIXELS_PER_INCH;
        double pinX = box == null ? toPageX(textBox.getCenterX()) : (textBox.getCenterX() - box.getX()) / PIXELS_PER_INCH;
        double pinY = box == null ? toPageY(textBox.getCenterY()) : (box.getMaxY() - textBox.getCenterY()) / PIXELS_PER_INCH;
        text.append("<Shape ID=\"").append(this.nextId[0]++).append("\" Type=\"Shape\" LineStyle=\"0\" FillStyle=\"0\" TextStyle=\"0\">")
                .append(cell("PinX", pinX)).append(cell("PinY", pinY)).append(cell("Width", width)).append(cell("Height", height))
                .append(cell("LocPinX", width / 2)).append(cell("LocPinY", height / 2))
                .append(cell("Angle", -Math.toRadians(aText.rotation()))).append(cell("LinePattern", 0))
                .append(cell("FillPattern", 0)).append(cell("LeftMargin", 0)).append(cell("RightMargin", 0))
                .append(cell("TopMargin", 0)).append(cell("BottomMargin", 0)).append(cell("VerticalAlign", 1));
        // One character row per style met, one paragraph row per line
        List<String> characterRows = new ArrayList<String>();
        StringBuilder characters = new StringBuilder();
        StringBuilder paragraphs = new StringBuilder("<Section N=\"Paragraph\">");
        int lastRow = -1;
        for (int i = 0; i < aText.lines().size(); i++)
        {
            Integer alignment = i < aText.lineJustifications().size() ? aText.lineJustifications().get(i) : null;
            paragraphs.append("<Row IX=\"").append(i).append("\">").append(cell("SpLine", -1.3333))
                    .append(cell("HorzAlign", horizontalAlign(alignment == null ? aText.justification() : alignment))).append("</Row>");
            if (i > 0)
            {
                characters.append('\n');
            }
            characters.append("<pp IX=\"").append(i).append("\"/>");
            for (TextRun aRun : aText.lines().get(i))
            {
                String row = characterRow(aRun.style(), aText);
                int index = characterRows.indexOf(row);
                if (index < 0)
                {
                    index = characterRows.size();
                    characterRows.add(row);
                }
                if (index != lastRow)
                {
                    characters.append("<cp IX=\"").append(index).append("\"/>");
                    lastRow = index;
                }
                characters.append(escape(aRun.text()));
            }
        }
        if (characterRows.isEmpty())
        {
            characterRows.add(characterRow(TextStyle.PLAIN, aText));
        }
        text.append("<Section N=\"Character\">");
        for (int i = 0; i < characterRows.size(); i++)
        {
            text.append("<Row IX=\"").append(i).append("\">").append(characterRows.get(i)).append("</Row>");
        }
        text.append("</Section>").append(paragraphs).append("</Section>");
        text.append("<Text>").append(characters).append("</Text></Shape>");
    }

    private String characterRow(TextStyle style, Text text)
    {
        Color color = style.color() != null ? style.color() : text.color();
        float size = style.size() > 0 ? style.size() : text.size();
        int bits = (style.bold() || text.bold() ? 1 : 0) + (style.italic() ? 2 : 0) + (style.underlined() || text.underlined() ? 4 : 0);
        return cell("Color", hex(color)) + cell("Size", size / PIXELS_PER_INCH) + cell("Style", bits);
    }

    private int horizontalAlign(int justification)
    {
        return justification == MultiLineString.Justification.LEFT ? 0 : justification == MultiLineString.Justification.RIGHT ? 2 : 1;
    }

    /**
     * Writes a connector glued to a connection point of each node
     *
     * @param id the identifier of its sheet
     * @param startSheet the sheet of its start node; startRow its connection point there
     * @param endSheet the sheet of its end node; endRow its connection point there
     */
    private void writeConnector(StringBuilder text, StringBuilder connects, ExportedConnector connector, int id, int startSheet, int startRow,
            int endSheet, int endRow)
    {
        List<Point2D> points = connector.getPoints();
        float lineWidth = connector.getWidth();
        ArrowHead startHead = connector.getStartArrowHead();
        ArrowHead endHead = connector.getEndArrowHead();
        // The line stops before a black diamond, which the connector draws
        List<Point2D> linePoints = new ArrayList<Point2D>(points);
        if (ArrowHead.BLACK_DIAMOND.equals(startHead))
        {
            linePoints.set(0, cut(points.get(1), points.get(0), startHead.getLineCut(points.get(1), points.get(0), lineWidth)));
        }
        if (ArrowHead.BLACK_DIAMOND.equals(endHead))
        {
            int n = points.size();
            linePoints.set(n - 1, cut(points.get(n - 2), points.get(n - 1), endHead.getLineCut(points.get(n - 2), points.get(n - 1), lineWidth)));
        }
        double beginX = toPageX(points.get(0).getX());
        double beginY = toPageY(points.get(0).getY());
        double endX = toPageX(points.get(points.size() - 1).getX());
        double endY = toPageY(points.get(points.size() - 1).getY());
        double length = Math.hypot(endX - beginX, endY - beginY);
        double angle = length < 1e-9 ? 0 : Math.atan2(endY - beginY, endX - beginX);
        String beginFormula = "PAR(PNT(Sheet." + startSheet + "!Connections.X" + (startRow + 1) + ",Sheet." + startSheet
                + "!Connections.Y" + (startRow + 1) + "))";
        String endFormula = "PAR(PNT(Sheet." + endSheet + "!Connections.X" + (endRow + 1) + ",Sheet." + endSheet
                + "!Connections.Y" + (endRow + 1) + "))";
        text.append("<Shape ID=\"").append(id).append("\" Type=\"Shape\" LineStyle=\"0\" FillStyle=\"0\" TextStyle=\"0\">")
                .append(formulaCell("PinX", (beginX + endX) / 2, "GUARD((BeginX+EndX)/2)"))
                .append(formulaCell("PinY", (beginY + endY) / 2, "GUARD((BeginY+EndY)/2)"))
                .append(formulaCell("Width", length, "GUARD(SQRT((EndX-BeginX)^2+(EndY-BeginY)^2))"))
                .append(cell("Height", 0)).append(formulaCell("LocPinX", length / 2, "GUARD(Width*0.5)"))
                .append(formulaCell("LocPinY", 0, "GUARD(Height*0.5)"))
                .append(formulaCell("Angle", angle, "GUARD(ATAN2(EndY-BeginY,EndX-BeginX))"))
                .append(formulaCell("BeginX", beginX, beginFormula)).append(formulaCell("BeginY", beginY, beginFormula))
                .append(formulaCell("EndX", endX, endFormula)).append(formulaCell("EndY", endY, endFormula))
                .append(cell("ObjType", 2)).append(cell("LineColor", hex(connector.getColor())))
                .append(cell("LineWeight", lineWidth / PIXELS_PER_INCH)).append(cell("LinePattern", linePattern(connector.getLineStyle())))
                .append(cell("BeginArrow", arrow(startHead))).append(cell("EndArrow", arrow(endHead)))
                .append(cell("BeginArrowSize", lineWidth > 2 ? 2 : 1)).append(cell("EndArrowSize", lineWidth > 2 ? 2 : 1))
                .append(cell("Rounding", connector.getCornerRadius() / PIXELS_PER_INCH))
                .append(cell("FillForegnd", hex(connector.getColor()))).append(cell("FillPattern", 1));
        double[] origin = { beginX, beginY };
        double[] axis = { Math.cos(angle), Math.sin(angle) };
        // The line, its points stretching with the connector along its axis
        text.append("<Section N=\"Geometry\" IX=\"0\">").append(cell("NoFill", 1)).append(cell("NoLine", 0)).append(cell("NoShow", 0))
                .append(cell("NoSnap", 0));
        for (int i = 0; i < linePoints.size(); i++)
        {
            double[] local = toLocal(linePoints.get(i), origin, axis);
            String x = length < 1e-9 ? cell("X", local[0]) : formulaCell("X", local[0], "Width*" + number(local[0] / length));
            text.append("<Row T=\"").append(i == 0 ? "MoveTo" : "LineTo").append("\" IX=\"").append(i + 1).append("\">").append(x)
                    .append(cell("Y", local[1])).append("</Row>");
        }
        text.append("</Section>");
        int section = 1;
        if (ArrowHead.BLACK_DIAMOND.equals(startHead))
        {
            writeHead(text, section++, startHead.getPath(points.get(1), points.get(0), lineWidth), origin, axis, length, false);
        }
        if (ArrowHead.BLACK_DIAMOND.equals(endHead))
        {
            int n = points.size();
            writeHead(text, section, endHead.getPath(points.get(n - 2), points.get(n - 1), lineWidth), origin, axis, length, true);
        }
        text.append("</Shape>");
        connects.append("<Connect FromSheet=\"").append(id).append("\" FromCell=\"BeginX\" FromPart=\"9\" ToSheet=\"").append(startSheet)
                .append("\" ToCell=\"Connections.X").append(startRow + 1).append("\" ToPart=\"").append(100 + startRow).append("\"/>");
        connects.append("<Connect FromSheet=\"").append(id).append("\" FromCell=\"EndX\" FromPart=\"12\" ToSheet=\"").append(endSheet)
                .append("\" ToCell=\"Connections.X").append(endRow + 1).append("\" ToPart=\"").append(100 + endRow).append("\"/>");
    }

    /**
     * Writes an arrow head drawn by the connector, filled with its line color, which keeps its distance to its end of the
     * connector
     */
    private void writeHead(StringBuilder text, int index, Path2D head, double[] origin, double[] axis, double length, boolean isAtEnd)
    {
        text.append("<Section N=\"Geometry\" IX=\"").append(index).append("\">").append(cell("NoFill", 0)).append(cell("NoLine", 0))
                .append(cell("NoShow", 0)).append(cell("NoSnap", 0));
        int row = 1;
        double[] c = new double[6];
        double[] start = null;
        for (PathIterator it = head.getPathIterator(null, 0.1); !it.isDone(); it.next())
        {
            int type = it.currentSegment(c);
            double[] local;
            if (type == PathIterator.SEG_CLOSE)
            {
                if (start == null)
                {
                    continue;
                }
                local = start;
            }
            else
            {
                local = toLocal(new Point2D.Double(c[0], c[1]), origin, axis);
            }
            String x = isAtEnd ? formulaCell("X", local[0], "Width-" + number(length - local[0])) : cell("X", local[0]);
            boolean isMove = type == PathIterator.SEG_MOVETO;
            if (isMove)
            {
                start = local;
            }
            text.append("<Row T=\"").append(isMove ? "MoveTo" : "LineTo").append("\" IX=\"").append(row++).append("\">").append(x)
                    .append(cell("Y", local[1])).append("</Row>");
        }
        text.append("</Section>");
    }

    /**
     * @return a point of the graph in the coordinates of a connector: x along its axis from its begin point, y across it, in
     *         inches, y upwards
     */
    private double[] toLocal(Point2D point, double[] origin, double[] axis)
    {
        double dx = toPageX(point.getX()) - origin[0];
        double dy = toPageY(point.getY()) - origin[1];
        return new double[] { dx * axis[0] + dy * axis[1], -dx * axis[1] + dy * axis[0] };
    }

    /**
     * @return the point at a distance from the end q of the segment pq, toward p
     */
    private Point2D cut(Point2D p, Point2D q, double distance)
    {
        double length = p.distance(q);
        if (length < 1e-9)
        {
            return q;
        }
        double t = Math.min(1, distance / length);
        return new Point2D.Double(q.getX() + (p.getX() - q.getX()) * t, q.getY() + (p.getY() - q.getY()) * t);
    }

    /**
     * @return Visio's line end for an arrow head: 1 open arrow, 4 filled triangle, 16 hollow triangle, 22 hollow diamond; none for
     *         the black diamond, drawn by the connector
     */
    private int arrow(ArrowHead head)
    {
        if (ArrowHead.V.equals(head) || ArrowHead.HALF_V.equals(head))
        {
            return 1;
        }
        if (ArrowHead.BLACK_TRIANGLE.equals(head))
        {
            return 4;
        }
        if (ArrowHead.TRIANGLE.equals(head))
        {
            return 16;
        }
        if (ArrowHead.DIAMOND.equals(head))
        {
            return 22;
        }
        return 0;
    }

    private int linePattern(LineStyle style)
    {
        if (LineStyle.DASHED.equals(style))
        {
            return 2;
        }
        if (LineStyle.DOTTED.equals(style))
        {
            return 3;
        }
        return 1;
    }

    private String formulaCell(String name, double value, String formula)
    {
        return "<Cell N=\"" + name + "\" V=\"" + number(value) + "\" F=\"" + escape(formula) + "\"/>";
    }

    private double toPageX(double x)
    {
        return (x - this.left) / PIXELS_PER_INCH;
    }

    private double toPageY(double y)
    {
        return (this.top + this.pageHeight - y) / PIXELS_PER_INCH;
    }

    private final DiagramExport export;
    private final double left;
    private final double top;
    private final double pageWidth;
    private final double pageHeight;
    /** The next identifier of a shape of the page */
    private final int[] nextId = { 1 };
    /** PNG of the pictures of the page, by relationship */
    private final Map<String, byte[]> pictures = new LinkedHashMap<String, byte[]>();
}
