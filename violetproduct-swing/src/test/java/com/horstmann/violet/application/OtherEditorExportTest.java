/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.Inflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.jupiter.params.ParameterizedTest;
import java.util.stream.Stream;

import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import com.horstmann.violet.framework.file.export.FileExportService;
import com.horstmann.violet.framework.file.persistence.XHTMLPersistenceService;
import com.horstmann.violet.framework.file.export.DiagramExport;
import com.horstmann.violet.framework.file.export.DiagramExport.ExportedConnector;
import com.horstmann.violet.framework.file.export.DiagramExport.ExportedShape;
import com.horstmann.violet.framework.file.export.DiagramExport.Text;
import com.horstmann.violet.framework.file.export.drawio.DrawioDiagramWriter;
import com.horstmann.violet.framework.file.export.visio.VisioDiagramWriter;
import com.horstmann.violet.product.diagram.electronic.ElectronicDiagramGraph;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;
import com.horstmann.violet.product.diagram.abstracts.property.text.TextRun;

/**
 * The export of a diagram to draw.io and Visio: every node is a shape, every link a connector attached to its nodes or a shape,
 * every text drawn is a text, once; the files are well-formed and their connectors refer to existing shapes. With
 * -Dviolet.otherEditorExportDir=<dir>, the files of each diagram are written there, to open them in draw.io and Visio.
 */
class OtherEditorExportTest
{
    static Stream<Arguments> diagrams() throws IOException
    {
        return Stream.of(Arguments.of("class", RenderingOptimizationTest.createClassDiagram(3, 3, true)),
                Arguments.of("sequence", RenderingOptimizationTest.createSequenceDiagram(3, 2)),
                Arguments.of("activity", LayeredDrawingTest.createActivityDiagramWithBars()),
                Arguments.of("process", LayeredDrawingTest.createProcessDiagram()),
                Arguments.of("data", LayeredDrawingTest.createDataDiagram()),
                Arguments.of("electronic", LayeredDrawingTest.fillShapeDiagram(new ElectronicDiagramGraph())),
                Arguments.of("framework", readFile("../docs/images/framework.class.violet.html")));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("diagrams")
    void shouldExportEveryElementWithItsTextsAsTexts(String resourceName, IGraph graph) throws Exception
    {
        DiagramExport export = DiagramExport.of(graph);

        Set<INode> nodes = new HashSet<INode>();
        Set<String> texts = new HashSet<String>();
        int edgeCount = 0;
        for (Object anElement : export.getElements())
        {
            List<Text> elementTexts;
            if (anElement instanceof ExportedShape)
            {
                ExportedShape shape = (ExportedShape) anElement;
                if (shape.getNode() != null)
                {
                    assertTrue(nodes.add(shape.getNode()), "each node once");
                    assertNotNull(shape.getBox());
                    if (shape.getParent() != null)
                    {
                        assertTrue(export.getElements().indexOf(shape.getParent()) < export.getElements().indexOf(shape),
                                "a parent before its children");
                    }
                }
                else
                {
                    edgeCount++;
                }
                elementTexts = shape.getTexts();
            }
            else
            {
                ExportedConnector connector = (ExportedConnector) anElement;
                assertTrue(connector.getPoints().size() >= 2);
                edgeCount++;
                elementTexts = connector.getTexts();
            }
            for (Text aText : elementTexts)
            {
                assertTrue(texts.add(plainText(aText) + "@" + Math.round(aText.box().getCenterX()) + "," + Math.round(aText.box().getCenterY())),
                        "each text once: " + plainText(aText));
            }
        }
        assertEquals(new HashSet<INode>(graph.getAllNodes()), nodes);
        assertEquals(graph.getAllEdges().size(), edgeCount);

        // Every text of the elements is exported as a text, not as outlines
        Set<String> exportedPlainTexts = new HashSet<String>();
        for (String aText : texts)
        {
            exportedPlainTexts.add(aText.substring(0, aText.lastIndexOf('@')).replaceAll("\\s+", " ").trim());
        }
        for (String anExpected : getTexts(graph))
        {
            assertTrue(exportedPlainTexts.contains(anExpected), "text \"" + anExpected + "\" in " + exportedPlainTexts);
        }

        checkDrawio(export, graph, resourceName);
        checkVisio(export, graph, resourceName);
    }

    private void checkDrawio(DiagramExport export, IGraph graph, String resourceName) throws Exception
    {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        FileExportService.exportToDrawio(graph, "sample", out);
        byte[] file = out.toByteArray();
        write(resourceName + DrawioDiagramWriter.EXTENSION, file);
        Document document = parse(file);
        NodeList cells = document.getElementsByTagName("mxCell");
        Map<String, Element> byId = new HashMap<String, Element>();
        for (int i = 0; i < cells.getLength(); i++)
        {
            Element cell = (Element) cells.item(i);
            assertTrue(byId.put(cell.getAttribute("id"), cell) == null, "unique id " + cell.getAttribute("id"));
        }
        int edges = 0;
        for (Element aCell : byId.values())
        {
            if (!aCell.getAttribute("parent").isEmpty())
            {
                assertTrue(byId.containsKey(aCell.getAttribute("parent")), "parent of " + aCell.getAttribute("id"));
            }
            if ("1".equals(aCell.getAttribute("edge")))
            {
                edges++;
                assertTrue(byId.containsKey(aCell.getAttribute("source")));
                assertTrue(byId.containsKey(aCell.getAttribute("target")));
            }
            Matcher stencil = Pattern.compile("shape=stencil\\(([^)]*)\\)").matcher(aCell.getAttribute("style"));
            if (stencil.find())
            {
                // As draw.io reads it: base 64, inflated, then decodeURIComponent
                Inflater inflater = new Inflater(true);
                inflater.setInput(Base64.getDecoder().decode(stencil.group(1)));
                ByteArrayOutputStream inflated = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                while (!inflater.finished())
                {
                    int count = inflater.inflate(buffer);
                    if (count == 0 && inflater.needsInput())
                    {
                        break;
                    }
                    inflated.write(buffer, 0, count);
                }
                String xml = URLDecoder.decode(inflated.toString(StandardCharsets.US_ASCII).replace("+", "%2B"), StandardCharsets.UTF_8);
                Element shape = parse(xml.getBytes(StandardCharsets.UTF_8)).getDocumentElement();
                assertEquals("shape", shape.getTagName());
            }
        }
        assertEquals(count(export, ExportedConnector.class), edges);
    }

    private void checkVisio(DiagramExport export, IGraph graph, String resourceName) throws Exception
    {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        FileExportService.exportToVisio(graph, "sample", out);
        byte[] file = out.toByteArray();
        write(resourceName + VisioDiagramWriter.EXTENSION, file);
        Map<String, byte[]> parts = new HashMap<String, byte[]>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(file)))
        {
            for (ZipEntry anEntry = zip.getNextEntry(); anEntry != null; anEntry = zip.getNextEntry())
            {
                parts.put(anEntry.getName(), zip.readAllBytes());
            }
        }
        for (Map.Entry<String, byte[]> aPart : parts.entrySet())
        {
            if (aPart.getKey().endsWith(".xml") || aPart.getKey().endsWith(".rels"))
            {
                parse(aPart.getValue());
            }
        }
        Document page = parse(parts.get("visio/pages/page1.xml"));
        Map<String, Element> shapes = new HashMap<String, Element>();
        NodeList shapeList = page.getElementsByTagName("Shape");
        for (int i = 0; i < shapeList.getLength(); i++)
        {
            Element shape = (Element) shapeList.item(i);
            assertTrue(shapes.put(shape.getAttribute("ID"), shape) == null, "unique id " + shape.getAttribute("ID"));
        }
        NodeList connects = page.getElementsByTagName("Connect");
        assertEquals(2 * count(export, ExportedConnector.class), connects.getLength());
        for (int i = 0; i < connects.getLength(); i++)
        {
            Element connect = (Element) connects.item(i);
            assertTrue(shapes.containsKey(connect.getAttribute("FromSheet")));
            Element target = shapes.get(connect.getAttribute("ToSheet"));
            assertNotNull(target);
            int row = Integer.parseInt(connect.getAttribute("ToCell").substring("Connections.X".length())) - 1;
            assertEquals(100 + row, Integer.parseInt(connect.getAttribute("ToPart")));
            assertTrue(countConnectionRows(target) > row, "connection point " + row + " of shape " + target.getAttribute("ID"));
        }
        int textCount = 0;
        for (Object anElement : export.getElements())
        {
            textCount += anElement instanceof ExportedShape ? ((ExportedShape) anElement).getTexts().size()
                    : ((ExportedConnector) anElement).getTexts().size();
        }
        assertEquals(textCount, page.getElementsByTagName("Text").getLength(), "a Visio text for each text");
    }

    private int countConnectionRows(Element shape)
    {
        NodeList sections = shape.getChildNodes();
        for (int i = 0; i < sections.getLength(); i++)
        {
            if (sections.item(i) instanceof Element && "Connection".equals(((Element) sections.item(i)).getAttribute("N")))
            {
                return ((Element) sections.item(i)).getElementsByTagName("Row").getLength();
            }
        }
        return 0;
    }

    private int count(DiagramExport export, Class<?> type)
    {
        int count = 0;
        for (Object anElement : export.getElements())
        {
            count += type.isInstance(anElement) ? 1 : 0;
        }
        return count;
    }

    /**
     * @return the first line of each non blank text the nodes and edges give through a getter
     */
    private Set<String> getTexts(IGraph graph) throws Exception
    {
        List<Object> elements = new ArrayList<Object>(graph.getAllNodes());
        elements.addAll(graph.getAllEdges());
        Set<String> texts = new HashSet<String>();
        for (Object anElement : elements)
        {
            for (Method aMethod : anElement.getClass().getMethods())
            {
                if (aMethod.getParameterCount() == 0 && MultiLineString.class.equals(aMethod.getReturnType())
                        && aMethod.getName().startsWith("get"))
                {
                    MultiLineString text = (MultiLineString) aMethod.invoke(anElement);
                    if (text != null && !text.isBlank())
                    {
                        texts.add(text.getPlainText().replaceAll("\\s+", " ").trim());
                    }
                }
            }
        }

        return texts;
    }

    private String plainText(Text text)
    {
        StringBuilder plain = new StringBuilder();
        for (List<TextRun> aLine : text.lines())
        {
            if (plain.length() > 0)
            {
                plain.append('\n');
            }
            for (TextRun aRun : aLine)
            {
                plain.append(aRun.text());
            }
        }
        return plain.toString();
    }

    private static IGraph readFile(String path) throws IOException
    {
        try (InputStream in = new java.io.FileInputStream(path))
        {
            return new XHTMLPersistenceService().read(in);
        }
    }

    private Document parse(byte[] xml) throws Exception
    {
        return DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new ByteArrayInputStream(xml));
    }

    private void write(String name, byte[] bytes) throws IOException
    {
        String dir = System.getProperty("violet.otherEditorExportDir");
        if (dir != null)
        {
            new File(dir).mkdirs();
            Files.write(new File(dir, name).toPath(), bytes);
        }
    }
}
