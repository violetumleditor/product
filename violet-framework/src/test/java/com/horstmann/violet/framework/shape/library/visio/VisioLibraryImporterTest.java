/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.shape.library.visio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.jupiter.api.Test;

import com.horstmann.violet.framework.shape.IShape;
import com.horstmann.violet.framework.shape.library.ShapeLibrary;
import com.horstmann.violet.framework.shape.ShapeTextZone;
import com.horstmann.violet.framework.shape.library.vector.VectorFigure;
import com.horstmann.violet.framework.shape.library.vector.VectorLibraryReader;
import com.horstmann.violet.framework.shape.library.vector.VectorShape;
import com.horstmann.violet.framework.shape.library.vector.VectorShapeWriter;

/**
 * A Visio stencil becomes a library of vector shapes: geometry, groups, colors, styles, gradients; masters with nothing to draw
 * left out; the binary format and other files refused with their reason
 */
class VisioLibraryImporterTest
{
    private static final String NS = "http://schemas.microsoft.com/office/visio/2012/main";
    private static final String R = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";

    /**
     * A stencil of Visio 2013: a box (one shape), an icon (a group of a filled disc and a white cross, text below,
     * line color from a style sheet), a master of text only, a hidden master
     */
    static byte[] createStencil() throws IOException
    {
        Map<String, String> parts = new LinkedHashMap<String, String>();
        parts.put("[Content_Types].xml", "<?xml version='1.0'?><Types xmlns='http://schemas.openxmlformats.org/package/2006/content-types'/>");
        parts.put("docProps/core.xml", "<?xml version='1.0'?><cp:coreProperties xmlns:cp='http://schemas.openxmlformats.org/package/2006/metadata/core-properties'"
                + " xmlns:dc='http://purl.org/dc/elements/1.1/'><dc:title>Network test</dc:title></cp:coreProperties>");
        parts.put("visio/document.xml", "<?xml version='1.0'?><VisioDocument xmlns='" + NS + "'><StyleSheets>"
                + "<StyleSheet ID='0'><Cell N='LineWeight' V='0.01'/><Cell N='LineColor' V='0'/><Cell N='LinePattern' V='1'/>"
                + "<Cell N='FillForegnd' V='1'/><Cell N='FillPattern' V='1'/></StyleSheet>"
                + "<StyleSheet ID='3' LineStyle='0' FillStyle='0'><Cell N='LineColor' V='#336699'/></StyleSheet>"
                + "</StyleSheets></VisioDocument>");
        parts.put("visio/masters/masters.xml", "<?xml version='1.0'?><Masters xmlns='" + NS + "' xmlns:r='" + R + "'>"
                + "<Master ID='1' Name='Process box' NameU='Process'><Rel r:id='rId1'/></Master>"
                + "<Master ID='2' Name='Router icon'><Rel r:id='rId2'/></Master>"
                + "<Master ID='3' Name='Just a text'><Rel r:id='rId3'/></Master>"
                + "<Master ID='4' Name='Hidden one' Hidden='1'><Rel r:id='rId1'/></Master>"
                + "</Masters>");
        parts.put("visio/masters/_rels/masters.xml.rels", "<?xml version='1.0'?><Relationships xmlns='http://schemas.openxmlformats.org/package/2006/relationships'>"
                + "<Relationship Id='rId1' Target='master1.xml'/><Relationship Id='rId2' Target='master2.xml'/>"
                + "<Relationship Id='rId3' Target='master3.xml'/></Relationships>");
        // A box of 1.5 x 0.75 inches with rounded right side (ArcTo)
        parts.put("visio/masters/master1.xml", "<?xml version='1.0'?><MasterContents xmlns='" + NS + "'><Shapes>"
                + "<Shape ID='1' Type='Shape' LineStyle='0' FillStyle='0'>" + xform(0.75, 0.375, 1.5, 0.75)
                + "<Cell N='FillForegnd' V='#ffcc00'/>"
                + "<Section N='Geometry' IX='0'><Cell N='NoFill' V='0'/><Cell N='NoLine' V='0'/>"
                + row("MoveTo", "X", "0", "Y", "0") + row("LineTo", "X", "1.2", "Y", "0")
                + row("ArcTo", "X", "1.2", "Y", "0.75", "A", "0.2") + row("LineTo", "X", "0", "Y", "0.75")
                + row("LineTo", "X", "0", "Y", "0") + "</Section></Shape></Shapes></MasterContents>");
        // A group: a dark disc (Ellipse) and a white cross (Rel coordinates, no line), the group's line color from style 3
        parts.put("visio/masters/master2.xml", "<?xml version='1.0'?><MasterContents xmlns='" + NS + "'><Shapes>"
                + "<Shape ID='5' Type='Group' LineStyle='3' FillStyle='3'>" + xform(0.5, 0.5, 1, 1) + "<Cell N='TxtPinY' V='-0.2'/>"
                + "<Shapes><Shape ID='6' Type='Shape' LineStyle='3' FillStyle='3'>" + xform(0.5, 0.5, 1, 1)
                + "<Cell N='FillForegnd' V='#222222'/><Section N='Geometry' IX='0'>"
                + row("Ellipse", "X", "0.5", "Y", "0.5", "A", "1", "B", "0.5", "C", "0.5", "D", "1") + "</Section></Shape>"
                + "<Shape ID='7' Type='Shape' LineStyle='3' FillStyle='3'>" + xform(0.5, 0.5, 0.5, 0.5)
                + "<Cell N='FillForegnd' V='#ffffff'/><Section N='Geometry' IX='0'><Cell N='NoLine' V='1'/>"
                + row("RelMoveTo", "X", "0.4", "Y", "0") + row("RelLineTo", "X", "0.6", "Y", "0") + row("RelLineTo", "X", "0.6", "Y", "1")
                + row("RelLineTo", "X", "0.4", "Y", "1") + row("RelLineTo", "X", "0.4", "Y", "0")
                + "</Section></Shape></Shapes></Shape></Shapes></MasterContents>");
        // Text only: no geometry
        parts.put("visio/masters/master3.xml", "<?xml version='1.0'?><MasterContents xmlns='" + NS + "'><Shapes>"
                + "<Shape ID='1' Type='Shape'>" + xform(0.5, 0.5, 1, 0.3) + "<Text>Hello</Text></Shape></Shapes></MasterContents>");
        return zip(parts);
    }

    private static String xform(double pinX, double pinY, double width, double height)
    {
        return "<Cell N='PinX' V='" + pinX + "'/><Cell N='PinY' V='" + pinY + "'/><Cell N='Width' V='" + width + "'/><Cell N='Height' V='"
                + height + "'/><Cell N='LocPinX' V='" + width / 2 + "'/><Cell N='LocPinY' V='" + height / 2 + "'/>";
    }

    private static String row(String type, String... cells)
    {
        StringBuilder text = new StringBuilder("<Row T='" + type + "'>");
        for (int i = 0; i < cells.length; i += 2)
        {
            text.append("<Cell N='").append(cells[i]).append("' V='").append(cells[i + 1]).append("'/>");
        }
        return text.append("</Row>").toString();
    }

    static byte[] zip(Map<String, String> parts) throws IOException
    {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes))
        {
            for (Map.Entry<String, String> aPart : parts.entrySet())
            {
                zip.putNextEntry(new ZipEntry(aPart.getKey()));
                zip.write(aPart.getValue().getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        return bytes.toByteArray();
    }

    @Test
    void shouldTurnEachVisibleMasterIntoAVectorShape() throws IOException
    {
        VisioLibraryImporter.Result result = VisioLibraryImporter.convert(createStencil(), "network.vssx");

        assertEquals("Network test", result.name());
        assertEquals(2, result.shapeCount());
        assertEquals(1, result.skippedCount()); // the text only; the hidden master isn't offered at all
        ShapeLibrary library = new VectorLibraryReader().read(result.text(), "network.vssx");
        assertEquals("Network test", library.getName());
        assertEquals(List.of(), library.getErrors());
        assertEquals(2, library.getShapes().size());
        VectorShape box = vector(library.getShape("Process box"));
        VectorShape icon = vector(library.getShape("Router icon"));
        assertNotNull(box);
        assertNotNull(icon);
                // 72 pixels per inch, rounded to the grid of the diagrams; the arc bulges 0.2 inch beyond the box
        assertEquals(100, box.getDefaultWidth());
        assertEquals(50, box.getDefaultHeight());
        assertEquals(70, icon.getDefaultWidth());
        assertEquals(70, icon.getDefaultHeight());
    }

    @Test
    void shouldPutTheTextBelowABoxAsBelowAnIcon() throws IOException
    {
        ShapeLibrary library = new VectorLibraryReader().read(VisioLibraryImporter.convert(createStencil(), "network.vssx").text(), "");
        assertEquals(ShapeTextZone.Side.BELOW, library.getShape("Process box").getTextZones().get(0).side());
        assertEquals(ShapeTextZone.Side.BELOW, library.getShape("Router icon").getTextZones().get(0).side());
    }

    @Test
    void shouldKeepTheColorsOfTheShapesAndOfTheirStyleSheets() throws IOException
    {
        ShapeLibrary library = new VectorLibraryReader().read(VisioLibraryImporter.convert(createStencil(), "network.vssx").text(), "");
        List<VectorFigure> box = vector(library.getShape("Process box")).getFigures();
        assertEquals(1, box.size());
        assertEquals(new Color(0xffcc00), box.get(0).fill());
        assertEquals(Color.BLACK, box.get(0).line()); // index 0 of the style sheet "No style"
        List<VectorFigure> icon = vector(library.getShape("Router icon")).getFigures();
        assertEquals(2, icon.size());
        assertEquals(new Color(0x222222), icon.get(0).fill());
        assertEquals(new Color(0x336699), icon.get(0).line()); // from its style sheet, line color only
        assertEquals(Color.WHITE, icon.get(1).fill());
        assertNull(icon.get(1).line()); // NoLine
    }

    @Test
    void shouldPlaceTheGeometryOfGroupsAndArcs() throws IOException
    {
        ShapeLibrary library = new VectorLibraryReader().read(VisioLibraryImporter.convert(createStencil(), "network.vssx").text(), "");
        // The disc fills the whole icon, y downwards, in fractions of the node
        Rectangle2D disc = vector(library.getShape("Router icon")).getFigures().get(0).path().getBounds2D();
        assertEquals(0, disc.getMinX(), 1e-3);
        assertEquals(1, disc.getMaxX(), 1e-3);
        assertEquals(0, disc.getMinY(), 1e-3);
        assertEquals(1, disc.getMaxY(), 1e-3);
        // The cross: a bar from 0.4 to 0.6 of a half-size shape centered in the icon
        Rectangle2D cross = vector(library.getShape("Router icon")).getFigures().get(1).path().getBounds2D();
        assertEquals(0.45, cross.getMinX(), 1e-3);
        assertEquals(0.55, cross.getMaxX(), 1e-3);
        assertEquals(0.25, cross.getMinY(), 1e-3);
        assertEquals(0.75, cross.getMaxY(), 1e-3);
        // The arc of the box reaches its right side at mid-height (1.4 inches of 1.4)
        VectorFigure box = vector(library.getShape("Process box")).getFigures().get(0);
        assertTrue(box.path().contains(new Point2D.Double(0.99, 0.5)));
        assertFalse(box.path().contains(new Point2D.Double(0.99, 0.05)));
    }

    @Test
    void shouldFillWithTheGradientOfAShape() throws IOException
    {
        Map<String, String> parts = new LinkedHashMap<String, String>();
        parts.put("visio/masters/masters.xml", "<?xml version='1.0'?><Masters xmlns='" + NS + "' xmlns:r='" + R + "'>"
                + "<Master ID='1' Name='Tile'><Rel r:id='rId1'/></Master></Masters>");
        parts.put("visio/masters/_rels/masters.xml.rels", "<?xml version='1.0'?><Relationships xmlns='http://schemas.openxmlformats.org/package/2006/relationships'>"
                + "<Relationship Id='rId1' Target='master1.xml'/></Relationships>");
        parts.put("visio/masters/master1.xml", "<?xml version='1.0'?><MasterContents xmlns='" + NS + "'><Shapes>"
                + "<Shape ID='1' Type='Shape'>" + xform(0.5, 0.5, 1, 1)
                + "<Cell N='FillPattern' V='0'/><Cell N='FillGradientEnabled' V='1'/><Cell N='FillGradientAngle' V='-0.785398'/>"
                + "<Section N='FillGradient'><Row IX='0'><Cell N='GradientStopColor' V='#c8511b'/></Row>"
                + "<Row IX='1'><Cell N='GradientStopColor' V='#ff9900'/><Cell N='GradientStopPosition' V='1'/></Row></Section>"
                + "<Section N='Geometry' IX='0'>" + row("MoveTo", "X", "0", "Y", "0") + row("LineTo", "X", "1", "Y", "0")
                + row("LineTo", "X", "1", "Y", "1") + row("LineTo", "X", "0", "Y", "1") + row("LineTo", "X", "0", "Y", "0")
                + "</Section></Shape></Shapes></MasterContents>");
        ShapeLibrary library = new VectorLibraryReader().read(VisioLibraryImporter.convert(zip(parts), "tiles.vssx").text(), "");
        VectorFigure tile = vector(library.getShapes().get(0)).getFigures().get(0);
        assertNotNull(tile.gradient());
        assertEquals(List.of(new Color(0xc8511b), new Color(0xff9900)), tile.gradient().colors());
        assertEquals(-0.7854, tile.gradient().angle(), 1e-4);
        assertEquals(new Color(0xc8511b), tile.fill());
    }

    @Test
    void shouldReadTheXmlFormatOfVisio2003() throws IOException
    {
        String vsx = "<?xml version='1.0' encoding='utf-8'?><VisioDocument xmlns='http://schemas.microsoft.com/visio/2003/core'>"
                + "<Colors><ColorEntry IX='0' RGB='#000000'/><ColorEntry IX='24' RGB='#4080C0'/></Colors>"
                + "<StyleSheets><StyleSheet ID='0'><Line><LineWeight>0.01</LineWeight><LineColor>0</LineColor><LinePattern>1</LinePattern></Line>"
                + "<Fill><FillForegnd>1</FillForegnd><FillPattern>1</FillPattern></Fill></StyleSheet></StyleSheets>"
                + "<Masters><Master ID='2' Name='Old box'><Shapes><Shape ID='1' Type='Shape' LineStyle='0' FillStyle='0'>"
                + "<XForm><PinX>0.5</PinX><PinY>0.25</PinY><Width>1</Width><Height>0.5</Height><LocPinX>0.5</LocPinX><LocPinY>0.25</LocPinY></XForm>"
                + "<Fill><FillForegnd>24</FillForegnd></Fill>"
                + "<Geom IX='0'><NoFill>0</NoFill><MoveTo IX='1'><X>0</X><Y>0</Y></MoveTo><LineTo IX='2'><X>1</X><Y>0</Y></LineTo>"
                + "<LineTo IX='3'><X>1</X><Y>0.5</Y></LineTo><LineTo IX='4'><X>0</X><Y>0.5</Y></LineTo><LineTo IX='5'><X>0</X><Y>0</Y></LineTo></Geom>"
                + "</Shape></Shapes></Master></Masters></VisioDocument>";
        VisioLibraryImporter.Result result = VisioLibraryImporter.convert(vsx.getBytes(StandardCharsets.UTF_8), "old.vsx");
        assertEquals("old", result.name());
        ShapeLibrary library = new VectorLibraryReader().read(result.text(), "");
        VectorFigure box = vector(library.getShape("Old box")).getFigures().get(0);
        assertEquals(new Color(0x4080C0), box.fill());
        assertEquals(Color.BLACK, box.line());
    }

    @Test
    void shouldRefuseTheBinaryFormatAndOtherFiles()
    {
        byte[] binary = { (byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0, (byte) 0xA1, (byte) 0xB1, 0x1A, (byte) 0xE1 };
        assertEquals(VisioLibraryImporter.Problem.BINARY_VISIO,
                assertThrows(VisioLibraryImporter.ImportException.class, () -> VisioLibraryImporter.convert(binary, "a.vss")).getProblem());
        assertEquals(VisioLibraryImporter.Problem.NOT_A_STENCIL, assertThrows(VisioLibraryImporter.ImportException.class,
                () -> VisioLibraryImporter.convert("hello".getBytes(StandardCharsets.UTF_8), "a.vssx")).getProblem());
        assertEquals(VisioLibraryImporter.Problem.NOT_A_STENCIL, assertThrows(VisioLibraryImporter.ImportException.class,
                () -> VisioLibraryImporter.convert(zip(Map.of("a.txt", "a")), "a.vssx")).getProblem());
        assertEquals(VisioLibraryImporter.Problem.DAMAGED, assertThrows(VisioLibraryImporter.ImportException.class,
                () -> VisioLibraryImporter.convert(zip(Map.of("visio/masters/masters.xml", "<Masters")), "a.vssx")).getProblem());
    }

    @Test
    void shouldRefuseAStencilWithoutAnyShapeToDraw() throws IOException
    {
        Map<String, String> parts = new LinkedHashMap<String, String>();
        parts.put("visio/masters/masters.xml", "<?xml version='1.0'?><Masters xmlns='" + NS + "'/>");
        assertEquals(VisioLibraryImporter.Problem.NO_SHAPE, assertThrows(VisioLibraryImporter.ImportException.class,
                () -> VisioLibraryImporter.convert(zip(parts), "empty.vssx")).getProblem());
    }

    @Test
    void shouldKnowTheNamesOfTheStencils()
    {
        assertTrue(VisioLibraryImporter.isStencilFileName("Cisco Routing.VSSX"));
        assertTrue(VisioLibraryImporter.isStencilFileName("old.vsx"));
        assertFalse(VisioLibraryImporter.isStencilFileName("old.vss"));
        assertEquals("Cisco Routing", VisioLibraryImporter.getBaseName("C:\\stencils\\Cisco Routing.vssx"));
    }

    /**
     * @return the shape as the vector shape it is
     */
    private static VectorShape vector(IShape shape)
    {
        return (VectorShape) shape;
    }
}
