/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.shape.library.visio;

import java.awt.Color;
import java.awt.geom.PathIterator;
import java.awt.geom.Rectangle2D;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import com.horstmann.violet.framework.shape.IShape;
import com.horstmann.violet.framework.shape.library.vector.VectorFigure;
import com.horstmann.violet.framework.shape.library.vector.VectorShape;

/**
 * Writes a library of vector shapes (those {@link VisioLibraryImporter} made of a stencil) as a Visio stencil of Visio 2013 and
 * later (.vssx): one master per shape, at its size (72 px per inch). Each part of a shape ({@link VectorFigure#part()}: "0.2" = shape 2
 * of the group 0) becomes a Visio shape, nested in groups as the parts are, so that a stencil read again is split the same way;
 * each figure is a geometry section (relative coordinates, even-odd holes), with its fill, line, weight, dashes and gradient;
 * pictures are foreign shapes holding their PNG. Texts and connection points are not written: the shapes have none.
 */
public final class VisioLibraryExporter
{
    /** Extension of the files written */
    public static final String EXTENSION = ".vssx";

    public static final double PIXELS_PER_INCH = 72;

    public static final String VISIO_NAMESPACE = "http://schemas.microsoft.com/office/visio/2012/main";
    public static final String RELATIONSHIP_NAMESPACE = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";
    public static final String PACKAGE_RELATIONSHIPS = "http://schemas.openxmlformats.org/package/2006/relationships";

    private VisioLibraryExporter()
    {
    }

    /**
     * @param title name of the library, the title of the stencil
     * @param shapes its shapes; those not drawn by vector paths are left out
     * @return the bytes of the .vssx file
     * @throws IOException never in practice (all is written in memory)
     */
    public static byte[] write(String title, List<IShape> shapes) throws IOException
    {
        List<VectorShape> written = new ArrayList<VectorShape>();
        for (IShape aShape : shapes)
        {
            if (aShape instanceof VectorShape && !((VectorShape) aShape).getFigures().isEmpty())
            {
                written.add((VectorShape) aShape);
            }
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes))
        {
            put(zip, "[Content_Types].xml", contentTypes(written.size()));
            put(zip, "_rels/.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<Relationships xmlns=\""
                    + PACKAGE_RELATIONSHIPS + "\">"
                    + "<Relationship Id=\"rId1\" Type=\"http://schemas.microsoft.com/visio/2010/relationships/document\" Target=\"visio/document.xml\"/>"
                    + "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties\" Target=\"docProps/core.xml\"/>"
                    + "<Relationship Id=\"rId3\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/extended-properties\" Target=\"docProps/app.xml\"/>"
                    + "</Relationships>");
            put(zip, "docProps/core.xml", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                    + "<cp:coreProperties xmlns:cp=\"http://schemas.openxmlformats.org/package/2006/metadata/core-properties\""
                    + " xmlns:dc=\"http://purl.org/dc/elements/1.1/\"><dc:title>" + escape(title) + "</dc:title>"
                    + "<dc:creator>Violet UML Editor</dc:creator></cp:coreProperties>");
            put(zip, "docProps/app.xml", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                    + "<Properties xmlns=\"http://schemas.openxmlformats.org/officeDocument/2006/extended-properties\">"
                    + "<Application>Violet UML Editor</Application><Template/></Properties>");
            put(zip, "visio/document.xml", document());
            put(zip, "visio/_rels/document.xml.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<Relationships xmlns=\""
                    + PACKAGE_RELATIONSHIPS + "\">"
                    + "<Relationship Id=\"rId1\" Type=\"http://schemas.microsoft.com/visio/2010/relationships/masters\" Target=\"masters/masters.xml\"/>"
                    + "<Relationship Id=\"rId2\" Type=\"http://schemas.microsoft.com/visio/2010/relationships/pages\" Target=\"pages/pages.xml\"/>"
                    + "</Relationships>");
            put(zip, "visio/pages/pages.xml", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<Pages xmlns=\""
                    + VISIO_NAMESPACE + "\" xmlns:r=\"" + RELATIONSHIP_NAMESPACE + "\"/>");
            StringBuilder masters = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<Masters xmlns=\"")
                    .append(VISIO_NAMESPACE).append("\" xmlns:r=\"").append(RELATIONSHIP_NAMESPACE).append("\">");
            StringBuilder mastersRels = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<Relationships xmlns=\"")
                    .append(PACKAGE_RELATIONSHIPS).append("\">");
            int pictureCount = 0;
            for (int i = 0; i < written.size(); i++)
            {
                VectorShape shape = written.get(i);
                int id = i + 1;
                double width = Math.max(1, shape.getDefaultWidth()) / PIXELS_PER_INCH;
                double height = Math.max(1, shape.getDefaultHeight()) / PIXELS_PER_INCH;
                String name = escape(shape.getLocalizedName());
                masters.append("<Master ID=\"").append(id).append("\" NameU=\"").append(name).append("\" Name=\"").append(name)
                        .append("\" IsCustomNameU=\"1\" IsCustomName=\"1\" Prompt=\"\" IconSize=\"1\" AlignName=\"2\" MatchByName=\"0\"")
                        .append(" IconUpdate=\"1\" PatternFlags=\"0\">")
                        .append("<PageSheet LineStyle=\"0\" FillStyle=\"0\" TextStyle=\"0\">")
                        .append(cell("PageWidth", width)).append(cell("PageHeight", height))
                        .append(cell("PageScale", 1)).append(cell("DrawingScale", 1)).append("</PageSheet>")
                        .append("<Rel r:id=\"rId").append(id).append("\"/></Master>");
                mastersRels.append("<Relationship Id=\"rId").append(id)
                        .append("\" Type=\"http://schemas.microsoft.com/visio/2010/relationships/master\" Target=\"master").append(id)
                        .append(".xml\"/>");
                MasterContent content = new MasterContent(width, height);
                put(zip, "visio/masters/master" + id + ".xml", content.write(shape.getFigures()));
                if (!content.pictures.isEmpty())
                {
                    StringBuilder rels = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<Relationships xmlns=\"")
                            .append(PACKAGE_RELATIONSHIPS).append("\">");
                    for (Map.Entry<String, byte[]> aPicture : content.pictures.entrySet())
                    {
                        pictureCount++;
                        String file = "image" + pictureCount + ".png";
                        rels.append("<Relationship Id=\"").append(aPicture.getKey())
                                .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/image\" Target=\"../media/")
                                .append(file).append("\"/>");
                        putBytes(zip, "visio/media/" + file, aPicture.getValue());
                    }
                    rels.append("</Relationships>");
                    put(zip, "visio/masters/_rels/master" + id + ".xml.rels", rels.toString());
                }
            }
            masters.append("</Masters>");
            mastersRels.append("</Relationships>");
            put(zip, "visio/masters/masters.xml", masters.toString());
            put(zip, "visio/masters/_rels/masters.xml.rels", mastersRels.toString());
        }
        return bytes.toByteArray();
    }

    /**
     * @return the name of a file for a library: its name without the characters a file name refuses, then .vssx
     */
    public static String getFileName(String libraryName)
    {
        String base = libraryName == null ? "" : libraryName.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
        return (base.isEmpty() ? "library" : base) + EXTENSION;
    }

    private static String contentTypes(int masterCount)
    {
        StringBuilder text = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n")
                .append("<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">")
                .append("<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>")
                .append("<Default Extension=\"xml\" ContentType=\"application/xml\"/>")
                .append("<Default Extension=\"png\" ContentType=\"image/png\"/>")
                .append("<Override PartName=\"/visio/document.xml\" ContentType=\"application/vnd.ms-visio.stencil.main+xml\"/>")
                .append("<Override PartName=\"/visio/masters/masters.xml\" ContentType=\"application/vnd.ms-visio.masters+xml\"/>")
                .append("<Override PartName=\"/visio/pages/pages.xml\" ContentType=\"application/vnd.ms-visio.pages+xml\"/>")
                .append("<Override PartName=\"/docProps/core.xml\" ContentType=\"application/vnd.openxmlformats-package.core-properties+xml\"/>")
                .append("<Override PartName=\"/docProps/app.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.extended-properties+xml\"/>");
        for (int i = 1; i <= masterCount; i++)
        {
            text.append("<Override PartName=\"/visio/masters/master").append(i)
                    .append(".xml\" ContentType=\"application/vnd.ms-visio.master+xml\"/>");
        }
        return text.append("</Types>").toString();
    }

    /**
     * @return the document part: the style sheet every shape refers to, black lines and white fill, which each shape overrides
     */
    public static String document()
    {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<VisioDocument xmlns=\"" + VISIO_NAMESPACE
                + "\" xmlns:r=\"" + RELATIONSHIP_NAMESPACE + "\"><DocumentSettings TopPage=\"0\" DefaultTextStyle=\"0\""
                + " DefaultLineStyle=\"0\" DefaultFillStyle=\"0\" DefaultGuideStyle=\"0\"/>"
                + "<Colors><ColorEntry IX=\"0\" RGB=\"#000000\"/><ColorEntry IX=\"1\" RGB=\"#FFFFFF\"/></Colors>"
                + "<FaceNames><FaceName NameU=\"Calibri\" UnicodeRanges=\"-536859905 -1073732485 9 0\" CharSets=\"536871423 0\""
                + " Panos=\"2 15 5 2 2 2 4 3 2 4\" Flags=\"325\"/></FaceNames>"
                + "<StyleSheets><StyleSheet ID=\"0\" NameU=\"No Style\" IsCustomNameU=\"1\" Name=\"No Style\" IsCustomName=\"1\">"
                + cell("LineWeight", 0.01) + cell("LineColor", "#000000") + cell("LinePattern", 1)
                + cell("FillForegnd", "#FFFFFF") + cell("FillBkgnd", "#FFFFFF") + cell("FillPattern", 1)
                + "</StyleSheet></StyleSheets></VisioDocument>";
    }

    /**
     * The shapes of one master, made from the figures of a vector shape
     */
    public static final class MasterContent
    {
        MasterContent(double width, double height)
        {
            this(width, height, new int[] { 1 }, new LinkedHashMap<String, byte[]>());
        }

        /**
         * The shapes of figures in a box, to write inside a shape of that size (a group on a page)
         *
         * @param nextId the next identifier of a shape, shared by the shapes of a page
         * @param pictures the PNG of the pictures of a page, by relationship, shared by its shapes
         */
        public MasterContent(double width, double height, int[] nextId, Map<String, byte[]> pictures)
        {
            this.width = width;
            this.height = height;
            this.nextId = nextId;
            this.pictures = pictures;
        }

        /**
         * @return the master part
         */
        String write(List<VectorFigure> figures)
        {
            StringBuilder text = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<MasterContents xmlns=\"")
                    .append(VISIO_NAMESPACE).append("\" xmlns:r=\"").append(RELATIONSHIP_NAMESPACE).append("\"><Shapes>");
            writeShapes(text, figures);
            return text.append("</Shapes></MasterContents>").toString();
        }

        /**
         * Writes the shapes drawing figures given in fractions of the box, in the coordinates of the shape holding them
         */
        public void writeShapes(StringBuilder text, List<VectorFigure> figures)
        {
            // The parts as a tree: a part "0.2" is a child of the part "0"; figures without part are parts of their own
            Part root = new Part();
            int anonymous = 0;
            for (VectorFigure aFigure : figures)
            {
                String path = aFigure.part() == null || aFigure.part().isBlank() ? "x" + anonymous++ : aFigure.part().trim();
                Part part = root;
                for (String aStep : path.split("\\."))
                {
                    part = part.children.computeIfAbsent(aStep, k -> new Part());
                }
                part.figures.add(aFigure);
            }
            for (Part aPart : root.children.values())
            {
                writePart(text, aPart);
            }
        }

        /**
         * Writes a part: a shape holding its figures as geometry sections (or several shapes when their styles differ), a group
         * when parts lie within it
         */
        private void writePart(StringBuilder text, Part part)
        {
            List<List<VectorFigure>> shapes = new ArrayList<List<VectorFigure>>();
            List<VectorFigure> pictures = new ArrayList<VectorFigure>();
            for (VectorFigure aFigure : part.figures)
            {
                if (aFigure.image() != null)
                {
                    pictures.add(aFigure);
                    continue;
                }
                List<VectorFigure> sameStyle = null;
                for (List<VectorFigure> aShape : shapes)
                {
                    if (isCompatible(aShape, aFigure))
                    {
                        sameStyle = aShape;
                        break;
                    }
                }
                if (sameStyle == null)
                {
                    sameStyle = new ArrayList<VectorFigure>();
                    shapes.add(sameStyle);
                }
                sameStyle.add(aFigure);
            }
            if (part.children.isEmpty() && shapes.size() == 1 && pictures.isEmpty())
            {
                writeShape(text, shapes.get(0), null);
                return;
            }
            if (part.children.isEmpty() && shapes.isEmpty() && pictures.size() == 1)
            {
                writePicture(text, pictures.get(0));
                return;
            }
            // A group: its own figures first (as its geometry when they share a style), then the shapes it holds
            List<VectorFigure> own = shapes.size() == 1 ? shapes.remove(0) : List.of();
            StringBuilder inside = new StringBuilder();
            for (List<VectorFigure> aShape : shapes)
            {
                writeShape(inside, aShape, null);
            }
            for (VectorFigure aPicture : pictures)
            {
                writePicture(inside, aPicture);
            }
            for (Part aChild : part.children.values())
            {
                writePart(inside, aChild);
            }
            writeShape(text, own, inside.toString());
        }

        /**
         * @return true if a figure can be a geometry section of the shape of others: a Visio shape has one fill and one line
         */
        private boolean isCompatible(List<VectorFigure> shape, VectorFigure figure)
        {
            for (VectorFigure anOther : shape)
            {
                if (anOther.fill() != null && figure.fill() != null && !anOther.fill().equals(figure.fill()))
                {
                    return false;
                }
                if (anOther.line() != null && figure.line() != null && (!anOther.line().equals(figure.line())
                        || anOther.weight() != figure.weight() || anOther.dashed() != figure.dashed()))
                {
                    return false;
                }
                if (anOther.gradient() != null || figure.gradient() != null)
                {
                    return false;
                }
            }
            return true;
        }

        /**
         * Writes a shape covering the whole master, drawing figures of one style
         *
         * @param children the shapes it groups, null for a plain shape
         */
        private void writeShape(StringBuilder text, List<VectorFigure> figures, String children)
        {
            Color fill = null;
            Color line = null;
            double weight = 1;
            boolean dashed = false;
            VectorFigure.Gradient gradient = null;
            for (VectorFigure aFigure : figures)
            {
                fill = fill != null ? fill : aFigure.fill();
                if (aFigure.line() != null && line == null)
                {
                    line = aFigure.line();
                    weight = aFigure.weight();
                    dashed = aFigure.dashed();
                }
                gradient = gradient != null ? gradient : aFigure.gradient();
            }
            text.append("<Shape ID=\"").append(this.nextId[0]++).append("\" Type=\"").append(children != null ? "Group" : "Shape")
                    .append("\" LineStyle=\"0\" FillStyle=\"0\" TextStyle=\"0\">");
            text.append(cell("PinX", this.width / 2)).append(cell("PinY", this.height / 2)).append(cell("Width", this.width))
                    .append(cell("Height", this.height)).append(cell("LocPinX", this.width / 2)).append(cell("LocPinY", this.height / 2))
                    .append(cell("Angle", 0));
            if (line != null)
            {
                text.append(cell("LineColor", hex(line))).append(cell("LineColorTrans", transparency(line)))
                        .append(cell("LinePattern", dashed ? 2 : 1)).append(cell("LineWeight", weight / PIXELS_PER_INCH));
            }
            else
            {
                text.append(cell("LinePattern", 0));
            }
            Color shownFill = gradient != null ? gradient.colors().get(0) : fill;
            if (shownFill != null)
            {
                text.append(cell("FillForegnd", hex(shownFill))).append(cell("FillForegndTrans", transparency(shownFill)))
                        .append(cell("FillPattern", 1));
            }
            else
            {
                text.append(cell("FillPattern", 0));
            }
            if (gradient != null)
            {
                text.append(cell("FillGradientEnabled", 1)).append(cell("FillGradientAngle", gradient.angle()))
                        .append("<Section N=\"FillGradient\">");
                for (int i = 0; i < gradient.colors().size(); i++)
                {
                    Color color = gradient.colors().get(i);
                    text.append("<Row IX=\"").append(i).append("\">").append(cell("GradientStopColor", hex(color)))
                            .append(cell("GradientStopColorTrans", transparency(color)))
                            .append(cell("GradientStopPosition", gradient.positions()[i])).append("</Row>");
                }
                text.append("</Section>");
            }
            int section = 0;
            for (VectorFigure aFigure : figures)
            {
                writeGeometry(text, aFigure, section++);
            }
            if (children != null)
            {
                text.append("<Shapes>").append(children).append("</Shapes>");
            }
            text.append("</Shape>");
        }

        /**
         * Writes a figure as a geometry section, in coordinates relative to the shape (y upwards)
         */
        private void writeGeometry(StringBuilder text, VectorFigure figure, int index)
        {
            text.append("<Section N=\"Geometry\" IX=\"").append(index).append("\">")
                    .append(cell("NoFill", figure.fill() == null && figure.gradient() == null ? 1 : 0))
                    .append(cell("NoLine", figure.line() == null ? 1 : 0)).append(cell("NoShow", 0)).append(cell("NoSnap", 0));
            int row = 1;
            double[] c = new double[6];
            double startX = 0;
            double startY = 0;
            for (PathIterator it = figure.path().getPathIterator(null); !it.isDone(); it.next())
            {
                switch (it.currentSegment(c))
                {
                case PathIterator.SEG_MOVETO:
                    startX = c[0];
                    startY = c[1];
                    text.append("<Row T=\"RelMoveTo\" IX=\"").append(row++).append("\">").append(point(c[0], c[1])).append("</Row>");
                    break;
                case PathIterator.SEG_LINETO:
                    text.append("<Row T=\"RelLineTo\" IX=\"").append(row++).append("\">").append(point(c[0], c[1])).append("</Row>");
                    break;
                case PathIterator.SEG_QUADTO:
                    text.append("<Row T=\"RelQuadBezTo\" IX=\"").append(row++).append("\">").append(point(c[2], c[3]))
                            .append(cell("A", c[0])).append(cell("B", 1 - c[1])).append("</Row>");
                    break;
                case PathIterator.SEG_CUBICTO:
                    text.append("<Row T=\"RelCubBezTo\" IX=\"").append(row++).append("\">").append(point(c[4], c[5]))
                            .append(cell("A", c[0])).append(cell("B", 1 - c[1])).append(cell("C", c[2]))
                            .append(cell("D", 1 - c[3])).append("</Row>");
                    break;
                case PathIterator.SEG_CLOSE:
                    text.append("<Row T=\"RelLineTo\" IX=\"").append(row++).append("\">").append(point(startX, startY)).append("</Row>");
                    break;
                default:
                    break;
                }
            }
            text.append("</Section>");
        }

        /**
         * Writes a picture as a foreign shape in the box of its figure
         */
        private void writePicture(StringBuilder text, VectorFigure figure)
        {
            Rectangle2D box = figure.path().getBounds2D();
            double w = Math.max(1e-6, box.getWidth() * this.width);
            double h = Math.max(1e-6, box.getHeight() * this.height);
            String relationship = "rId" + (this.pictures.size() + 1);
            this.pictures.put(relationship, figure.image().getPng());
            text.append("<Shape ID=\"").append(this.nextId[0]++).append("\" Type=\"Foreign\" LineStyle=\"0\" FillStyle=\"0\" TextStyle=\"0\">")
                    .append(cell("PinX", box.getCenterX() * this.width)).append(cell("PinY", (1 - box.getCenterY()) * this.height))
                    .append(cell("Width", w)).append(cell("Height", h)).append(cell("LocPinX", w / 2)).append(cell("LocPinY", h / 2))
                    .append(cell("Angle", 0)).append(cell("ImgOffsetX", 0)).append(cell("ImgOffsetY", 0)).append(cell("ImgWidth", w))
                    .append(cell("ImgHeight", h)).append(cell("LinePattern", 0)).append(cell("FillPattern", 0))
                    .append("<ForeignData ForeignType=\"Bitmap\" CompressionType=\"PNG\"><Rel r:id=\"").append(relationship)
                    .append("\"/></ForeignData></Shape>");
        }

        private final double width;
        private final double height;
        private final int[] nextId;
        /** PNG of the pictures of this master, by relationship */
        final Map<String, byte[]> pictures;
    }

    /** A part of a shape: its figures and the parts it groups */
    private static final class Part
    {
        final List<VectorFigure> figures = new ArrayList<VectorFigure>();
        final Map<String, Part> children = new LinkedHashMap<String, Part>();
    }

    private static String point(double x, double y)
    {
        return cell("X", x) + cell("Y", 1 - y);
    }

    public static String cell(String name, double value)
    {
        return "<Cell N=\"" + name + "\" V=\"" + number(value) + "\"/>";
    }

    public static String cell(String name, String value)
    {
        return "<Cell N=\"" + name + "\" V=\"" + escape(value) + "\"/>";
    }

    public static String number(double value)
    {
        if (Double.isNaN(value) || Double.isInfinite(value))
        {
            return "0";
        }
        String text = String.format(Locale.ROOT, "%.8f", value);
        text = text.contains(".") ? text.replaceAll("0+$", "").replaceAll("\\.$", "") : text;
        return text.equals("-0") ? "0" : text;
    }

    public static String hex(Color color)
    {
        return String.format(Locale.ROOT, "#%02X%02X%02X", color.getRed(), color.getGreen(), color.getBlue());
    }

    public static double transparency(Color color)
    {
        return 1 - color.getAlpha() / 255.0;
    }

    public static String escape(String text)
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
            default:
                if (c >= 0x20 || c == '\t')
                {
                    result.append(c);
                }
            }
        }
        return result.toString();
    }

    public static void put(ZipOutputStream zip, String name, String text) throws IOException
    {
        putBytes(zip, name, text.getBytes(StandardCharsets.UTF_8));
    }

    public static void putBytes(ZipOutputStream zip, String name, byte[] bytes) throws IOException
    {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(bytes);
        zip.closeEntry();
    }
}
