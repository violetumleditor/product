/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.shape.library.visio;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import com.horstmann.violet.framework.shape.library.visio.VisioModel.Geometry;
import com.horstmann.violet.framework.shape.library.visio.VisioModel.Master;
import com.horstmann.violet.framework.shape.library.visio.VisioModel.Row;
import com.horstmann.violet.framework.shape.library.visio.VisioModel.Shape;
import com.horstmann.violet.framework.shape.library.visio.VisioModel.Stencil;
import com.horstmann.violet.framework.shape.library.visio.VisioModel.StyleSheet;

/**
 * Reads the masters of a Visio stencil: the Open Packaging format of Visio 2013 and later (.vssx, also .vsdx, .vstx and their
 * macro variants: a zip of XML parts), and the XML format of Visio 2003 to 2010 (.vsx, .vdx, .vtx). The binary format of Visio
 * 2003 to 2010 (.vss, .vsd) is not documented: it is refused with {@link UnsupportedFormatException}, the user saving the file
 * again as .vssx in Visio.
 */
final class VisioStencilReader
{
    /** The binary format of Visio 2003 to 2010, or any file that is no stencil */
    static final class UnsupportedFormatException extends IOException
    {
        private static final long serialVersionUID = 1L;

        /** True for the binary format of Visio (an OLE compound file): .vss, .vsd */
        final boolean binaryVisio;

        UnsupportedFormatException(String message, boolean binaryVisio)
        {
            super(message);
            this.binaryVisio = binaryVisio;
        }
    }

    private VisioStencilReader()
    {
    }

    /**
     * @param data the bytes of the file
     * @return the stencil read
     * @throws UnsupportedFormatException for the binary format of Visio or a file that is no stencil
     * @throws IOException if the file is damaged
     */
    static Stencil read(byte[] data) throws IOException
    {
        if (data.length >= 4 && (data[0] & 0xff) == 0xD0 && (data[1] & 0xff) == 0xCF && (data[2] & 0xff) == 0x11
                && (data[3] & 0xff) == 0xE0)
        {
            throw new UnsupportedFormatException("binary Visio file (.vss, .vsd)", true);
        }
        if (data.length >= 2 && data[0] == 'P' && data[1] == 'K')
        {
            return readPackage(data);
        }
        if (data.length >= 2 && (data[0] & 0xff) == 0x1f && (data[1] & 0xff) == 0x8b)
        {
            try (InputStream in = new GZIPInputStream(new ByteArrayInputStream(data)))
            {
                return readXml2003(parse(in.readAllBytes()));
            }
        }
        String start = new String(data, 0, Math.min(data.length, 2048), StandardCharsets.UTF_8);
        if (start.contains("VisioDocument"))
        {
            return readXml2003(parse(data));
        }
        throw new UnsupportedFormatException("not a Visio stencil", false);
    }

    // ---------------------------------------------------------------- Visio 2013 and later (.vssx)

    private static Stencil readPackage(byte[] data) throws IOException
    {
        Map<String, byte[]> parts = new HashMap<String, byte[]>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(data)))
        {
            for (ZipEntry anEntry = zip.getNextEntry(); anEntry != null; anEntry = zip.getNextEntry())
            {
                if (!anEntry.isDirectory())
                {
                    parts.put(anEntry.getName().replace('\\', '/'), zip.readAllBytes());
                }
            }
        }
        byte[] mastersPart = parts.get("visio/masters/masters.xml");
        if (mastersPart == null)
        {
            throw new UnsupportedFormatException("no master in this package", false);
        }
        Stencil stencil = new Stencil();
        stencil.title = readTitle(parts.get("docProps/core.xml"));
        byte[] documentPart = parts.get("visio/document.xml");
        if (documentPart != null)
        {
            Element document = parse(documentPart).getDocumentElement();
            for (Element aStyle : descendants(document, "StyleSheet"))
            {
                StyleSheet style = new StyleSheet();
                style.lineStyle = attribute(aStyle, "LineStyle");
                style.fillStyle = attribute(aStyle, "FillStyle");
                readCells2013(aStyle, style.cells);
                stencil.styleSheets.put(attribute(aStyle, "ID"), style);
            }
        }
        Map<String, String> targets = readRelationships(parts.get("visio/masters/_rels/masters.xml.rels"));
        Element masters = parse(mastersPart).getDocumentElement();
        for (Element aMaster : children(masters, "Master"))
        {
            if ("1".equals(attribute(aMaster, "Hidden")))
            {
                continue;
            }
            Element rel = first(aMaster, "Rel");
            String target = rel == null ? null : targets.get(relationshipId(rel));
            byte[] content = target == null ? null : parts.get(resolve("visio/masters/", target));
            if (content == null)
            {
                continue;
            }
            Master master = new Master();
            master.name = firstNonEmpty(attribute(aMaster, "Name"), attribute(aMaster, "NameU"), "Shape " + attribute(aMaster, "ID"));
            String masterPath = resolve("visio/masters/", target);
            String masterFolder = masterPath.substring(0, masterPath.lastIndexOf('/') + 1);
            String masterFile = masterPath.substring(masterPath.lastIndexOf('/') + 1);
            Map<String, String> masterTargets = readRelationships(parts.get(masterFolder + "_rels/" + masterFile + ".rels"));
            Map<String, byte[]> pictures = new HashMap<String, byte[]>();
            for (Map.Entry<String, String> aTarget : masterTargets.entrySet())
            {
                byte[] picture = parts.get(resolve(masterFolder, aTarget.getValue()));
                if (picture != null)
                {
                    pictures.put(aTarget.getKey(), picture);
                }
            }
            Element shapes = first(parse(content).getDocumentElement(), "Shapes");
            if (shapes != null)
            {
                for (Element aShape : children(shapes, "Shape"))
                {
                    master.shapes.add(readShape2013(aShape, pictures));
                }
            }
            stencil.masters.add(master);
        }
        return stencil;
    }

    private static Shape readShape2013(Element element, Map<String, byte[]> pictures)
    {
        Shape shape = new Shape();
        shape.type = attribute(element, "Type");
        shape.lineStyle = attribute(element, "LineStyle");
        shape.fillStyle = attribute(element, "FillStyle");
        readCells2013(element, shape.cells);
        for (Element aSection : children(element, "Section"))
        {
            if ("FillGradient".equals(attribute(aSection, "N")))
            {
                for (Element aRow : children(aSection, "Row"))
                {
                    Map<String, String> stop = new HashMap<String, String>();
                    readCells2013(aRow, stop);
                    shape.gradientStops.add(new String[] { stop.get("GradientStopColor"), stop.get("GradientStopColorTrans"),
                            stop.get("GradientStopPosition") });
                }
                continue;
            }
            if (!"Geometry".equals(attribute(aSection, "N")) || "1".equals(attribute(aSection, "Del")))
            {
                continue;
            }
            Geometry geometry = new Geometry();
            readCells2013(aSection, geometry.cells);
            for (Element aRow : children(aSection, "Row"))
            {
                if ("1".equals(attribute(aRow, "Del")))
                {
                    continue;
                }
                Row row = new Row();
                row.type = attribute(aRow, "T");
                for (Element aCell : children(aRow, "Cell"))
                {
                    String name = attribute(aCell, "N");
                    putIfPresent(row.cells, name, attribute(aCell, "V"));
                    putIfPresent(row.formulas, name, attribute(aCell, "F"));
                }
                geometry.rows.add(row);
            }
            shape.geometries.add(geometry);
        }
        Element foreign = first(element, "ForeignData");
        if (foreign != null && isBitmap(foreign))
        {
            Element rel = first(foreign, "Rel");
            shape.picture = rel == null ? null : pictures.get(relationshipId(rel));
        }
        Element shapes = first(element, "Shapes");
        if (shapes != null)
        {
            for (Element aChild : children(shapes, "Shape"))
            {
                shape.children.add(readShape2013(aChild, pictures));
            }
        }
        return shape;
    }

    private static void readCells2013(Element element, Map<String, String> cells)
    {
        for (Element aCell : children(element, "Cell"))
        {
            putIfPresent(cells, attribute(aCell, "N"), attribute(aCell, "V"));
        }
    }

    private static Map<String, String> readRelationships(byte[] part) throws IOException
    {
        Map<String, String> targets = new HashMap<String, String>();
        if (part == null)
        {
            return targets;
        }
        for (Element aRelationship : descendants(parse(part).getDocumentElement(), "Relationship"))
        {
            targets.put(attribute(aRelationship, "Id"), attribute(aRelationship, "Target"));
        }
        return targets;
    }

    private static String relationshipId(Element rel)
    {
        String id = rel.getAttributeNS("http://schemas.openxmlformats.org/officeDocument/2006/relationships", "id");
        return id == null || id.isEmpty() ? rel.getAttribute("r:id") : id;
    }

    /**
     * @return the path of a part named relative to a folder ("master1.xml", "../media/image1.png")
     */
    private static String resolve(String folder, String target)
    {
        if (target.startsWith("/"))
        {
            return target.substring(1);
        }
        List<String> path = new ArrayList<String>(List.of(folder.split("/")));
        for (String aPart : target.split("/"))
        {
            if (aPart.equals(".."))
            {
                if (!path.isEmpty())
                {
                    path.remove(path.size() - 1);
                }
            }
            else if (!aPart.equals("."))
            {
                path.add(aPart);
            }
        }
        return String.join("/", path);
    }

    private static String readTitle(byte[] corePart)
    {
        if (corePart == null)
        {
            return null;
        }
        try
        {
            Element title = first(parse(corePart).getDocumentElement(), "title");
            return title == null ? null : title.getTextContent().trim();
        }
        catch (IOException e)
        {
            return null;
        }
    }

    // ---------------------------------------------------------------- Visio 2003 to 2010 in XML (.vsx)

    /** The sections of a shape (or a style sheet) whose cells the converter reads */
    private static final List<String> SECTIONS_2003 = List.of("XForm", "Line", "Fill", "TextXForm");

    private static Stencil readXml2003(Document document) throws IOException
    {
        Element root = document.getDocumentElement();
        if (!"VisioDocument".equals(name(root)))
        {
            throw new UnsupportedFormatException("not a Visio stencil", false);
        }
        Stencil stencil = new Stencil();
        Element properties = first(root, "DocumentProperties");
        Element title = properties == null ? null : first(properties, "Title");
        stencil.title = title == null ? null : title.getTextContent().trim();
        Element colors = first(root, "Colors");
        if (colors != null)
        {
            for (Element anEntry : children(colors, "ColorEntry"))
            {
                stencil.colors.put(attribute(anEntry, "IX"), attribute(anEntry, "RGB"));
            }
        }
        Element styleSheets = first(root, "StyleSheets");
        if (styleSheets != null)
        {
            for (Element aStyle : children(styleSheets, "StyleSheet"))
            {
                StyleSheet style = new StyleSheet();
                style.lineStyle = attribute(aStyle, "LineStyle");
                style.fillStyle = attribute(aStyle, "FillStyle");
                readCells2003(aStyle, style.cells);
                stencil.styleSheets.put(attribute(aStyle, "ID"), style);
            }
        }
        Element masters = first(root, "Masters");
        if (masters != null)
        {
            for (Element aMaster : children(masters, "Master"))
            {
                if ("1".equals(attribute(aMaster, "Hidden")))
                {
                    continue;
                }
                Master master = new Master();
                master.name = firstNonEmpty(attribute(aMaster, "Name"), attribute(aMaster, "NameU"), "Shape " + attribute(aMaster, "ID"));
                Element shapes = first(aMaster, "Shapes");
                if (shapes != null)
                {
                    for (Element aShape : children(shapes, "Shape"))
                    {
                        master.shapes.add(readShape2003(aShape));
                    }
                }
                stencil.masters.add(master);
            }
        }
        return stencil;
    }

    private static Shape readShape2003(Element element)
    {
        Shape shape = new Shape();
        shape.type = attribute(element, "Type");
        shape.lineStyle = attribute(element, "LineStyle");
        shape.fillStyle = attribute(element, "FillStyle");
        readCells2003(element, shape.cells);
        for (Element aGeom : children(element, "Geom"))
        {
            if ("1".equals(attribute(aGeom, "Del")))
            {
                continue;
            }
            Geometry geometry = new Geometry();
            for (Element aChild : childElements(aGeom))
            {
                if ("1".equals(attribute(aChild, "Del")))
                {
                    continue;
                }
                List<Element> rowCells = childElements(aChild);
                if (rowCells.isEmpty())
                {
                    geometry.cells.put(name(aChild), aChild.getTextContent().trim());
                    continue;
                }
                Row row = new Row();
                row.type = name(aChild);
                for (Element aCell : rowCells)
                {
                    row.cells.put(name(aCell), aCell.getTextContent().trim());
                    putIfPresent(row.formulas, name(aCell), attribute(aCell, "F"));
                }
                geometry.rows.add(row);
            }
            shape.geometries.add(geometry);
        }
        Element foreign = first(element, "ForeignData");
        if (foreign != null && isBitmap(foreign))
        {
            try
            {
                // Without its line breaks, for the plain decoder: the web version has no other
                shape.picture = java.util.Base64.getDecoder().decode(foreign.getTextContent().replaceAll("\\s", ""));
            }
            catch (IllegalArgumentException e)
            {
                shape.picture = null;
            }
        }
        Element shapes = first(element, "Shapes");
        if (shapes != null)
        {
            for (Element aChild : children(shapes, "Shape"))
            {
                shape.children.add(readShape2003(aChild));
            }
        }
        return shape;
    }

    private static void readCells2003(Element element, Map<String, String> cells)
    {
        for (Element aSection : childElements(element))
        {
            if (!SECTIONS_2003.contains(name(aSection)))
            {
                continue;
            }
            for (Element aCell : childElements(aSection))
            {
                cells.put(name(aCell), aCell.getTextContent().trim());
            }
        }
    }

    /**
     * @return true for the data of a bitmap (PNG, JPEG, GIF, BMP), not of a metafile (EMF, WMF), which Violet can't draw
     */
    private static boolean isBitmap(Element foreignData)
    {
        String type = attribute(foreignData, "ForeignType");
        return type != null && type.equalsIgnoreCase("Bitmap");
    }

    // ---------------------------------------------------------------- XML helpers

    private static Document parse(byte[] data) throws IOException
    {
        try
        {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setExpandEntityReferences(false);
            try
            {
                factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
                factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            }
            catch (Exception e)
            {
                // Features unknown to this parser: the files are only read, never trusted further
            }
            DocumentBuilder builder = factory.newDocumentBuilder();
            builder.setErrorHandler(null);
            return builder.parse(new ByteArrayInputStream(data));
        }
        catch (IOException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            throw new IOException("damaged XML part: " + e.getMessage(), e);
        }
    }

    private static String name(Node node)
    {
        String local = node.getLocalName();
        return local != null ? local : node.getNodeName();
    }

    private static List<Element> childElements(Element parent)
    {
        List<Element> result = new ArrayList<Element>();
        for (Node aChild = parent.getFirstChild(); aChild != null; aChild = aChild.getNextSibling())
        {
            if (aChild.getNodeType() == Node.ELEMENT_NODE)
            {
                result.add((Element) aChild);
            }
        }
        return result;
    }

    private static List<Element> children(Element parent, String childName)
    {
        List<Element> result = new ArrayList<Element>();
        for (Element aChild : childElements(parent))
        {
            if (childName.equals(name(aChild)))
            {
                result.add(aChild);
            }
        }
        return result;
    }

    private static Element first(Element parent, String childName)
    {
        for (Element aChild : childElements(parent))
        {
            if (childName.equals(name(aChild)))
            {
                return aChild;
            }
        }
        return null;
    }

    private static List<Element> descendants(Element parent, String descendantName)
    {
        List<Element> result = new ArrayList<Element>();
        NodeList all = parent.getElementsByTagNameNS("*", descendantName);
        for (int i = 0; i < all.getLength(); i++)
        {
            result.add((Element) all.item(i));
        }
        return result;
    }

    private static String attribute(Element element, String attributeName)
    {
        if (!element.hasAttribute(attributeName))
        {
            return null;
        }
        return element.getAttribute(attributeName);
    }

    private static void putIfPresent(Map<String, String> map, String key, String value)
    {
        if (key != null && value != null)
        {
            map.put(key, value);
        }
    }

    private static String firstNonEmpty(String... values)
    {
        for (String aValue : values)
        {
            if (aValue != null && !aValue.trim().isEmpty())
            {
                return aValue.trim();
            }
        }
        return "";
    }
}
