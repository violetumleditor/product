/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.shape.library.visio;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import com.horstmann.violet.framework.shape.IShape;
import com.horstmann.violet.framework.shape.library.ShapeLibrary;
import com.horstmann.violet.framework.shape.ShapeTextZone;
import com.horstmann.violet.framework.shape.library.vector.VectorFigure;
import com.horstmann.violet.framework.shape.library.vector.VectorLibraryReader;
import com.horstmann.violet.framework.shape.library.vector.VectorShape;
import com.horstmann.violet.framework.shape.library.vector.VectorShapeWriter;

/**
 * A library exported as a Visio stencil, then imported again, gives the same shapes
 */
class VisioLibraryExporterTest
{

    /**
     * @return the library a stencil exported then imported again gives
     */
    private ShapeLibrary exportAndImport(ShapeLibrary library) throws IOException
    {
        byte[] stencil = VisioLibraryExporter.write(library.getLocalizedName(), library.getShapes());
        VisioLibraryImporter.Result result = VisioLibraryImporter.convert(stencil, "exported.vssx");
        ShapeLibrary imported = new VectorLibraryReader().read(result.text(), "exported.vssx");
        assertEquals(List.of(), imported.getErrors());
        return imported;
    }

    @Test
    void shouldGiveBackTheShapesOfAnImportedStencil() throws IOException
    {
        ShapeLibrary library = new VectorLibraryReader().read(VisioLibraryImporter.convert(VisioLibraryImporterTest.createStencil(), "network.vssx")
                .text(), "network.vssx");
        ShapeLibrary again = exportAndImport(library);

        assertEquals("Network test", again.getName());
        assertEquals(library.getShapes().size(), again.getShapes().size());
        for (IShape aShape : library.getShapes())
        {
            VectorShape other = vector(again.getShape(aShape.getName()));
            assertNotNull(other, aShape.getName());
            assertEquals(aShape.getDefaultWidth(), other.getDefaultWidth());
            assertEquals(aShape.getDefaultHeight(), other.getDefaultHeight());
            assertSameFigures(vector(aShape).getFigures(), other.getFigures());
        }
    }

    @Test
    void shouldKeepCurvesGradientsDashesPicturesAndParts() throws IOException
    {
        Path2D frame = new Path2D.Double(Path2D.WIND_EVEN_ODD);
        frame.moveTo(0, 0);
        frame.lineTo(1, 0);
        frame.lineTo(1, 1);
        frame.lineTo(0, 1);
        frame.closePath();
        Path2D wave = new Path2D.Double();
        wave.moveTo(0.1, 0.5);
        wave.curveTo(0.3, 0.2, 0.5, 0.8, 0.7, 0.5);
        wave.quadTo(0.8, 0.3, 0.9, 0.5);
        Path2D box = new Path2D.Double(new Rectangle2D.Double(0.6, 0.1, 0.3, 0.3));
        BufferedImage image = new BufferedImage(4, 4, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(1, 1, 0xff336699);
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(image, "png", png);
        VectorFigure.Gradient gradient = VectorFigure.Gradient.create(List.of(new Color(0xc8511b), new Color(0xff9900)),
                List.of(0f, 1f), -0.7854);
        String text = "library: Mixed\nlibrary_en: Mixed\nvector: yes\n\n=== Panel ===\nsize: 120 x 80\ntext: below\n"
                + new VectorShapeWriter().formatFigure(frame, null, new Color(0x102040), 1, false, gradient, null, "0") + "\n"
                + new VectorShapeWriter().formatFigure(wave, null, new Color(0x00aa00), 2, true, null, null, "0.0") + "\n"
                + new VectorShapeWriter().formatFigure(box, null, null, 0, false, null, png.toByteArray(), "0.1") + "\n";
        ShapeLibrary library = new VectorLibraryReader().read(text, "mixed");
        assertEquals(List.of(), library.getErrors());

        VectorShape panel = vector(exportAndImport(library).getShape("Panel"));

        assertEquals(120, panel.getDefaultWidth());
        assertEquals(80, panel.getDefaultHeight());
        List<VectorFigure> figures = panel.getFigures();
        assertEquals(3, figures.size());
        assertNotNull(figures.get(0).gradient());
        assertEquals(gradient.colors(), figures.get(0).gradient().colors());
        assertEquals(-0.7854, figures.get(0).gradient().angle(), 1e-4);
        assertTrue(figures.get(1).dashed());
        assertEquals(new Color(0x00aa00), figures.get(1).line());
        assertNull(figures.get(1).fill());
        assertNotNull(figures.get(2).image());
        assertBounds(box.getBounds2D(), figures.get(2).path().getBounds2D());
        assertBounds(wave.getBounds2D(), figures.get(1).path().getBounds2D());
        // The group and its two shapes, as Dissocier splits them
        assertEquals("0", figures.get(0).part());
        assertEquals("0.0", figures.get(1).part());
        assertEquals("0.1", figures.get(2).part());
    }

    @Test
    void shouldWriteAPackageVisioCanOpen() throws IOException
    {
        ShapeLibrary library = new VectorLibraryReader().read(VisioLibraryImporter.convert(VisioLibraryImporterTest.createStencil(), "network.vssx")
                .text(), "network.vssx");
        byte[] stencil = VisioLibraryExporter.write("Network & co", library.getShapes());
        Set<String> names = new HashSet<String>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(stencil)))
        {
            for (ZipEntry anEntry = zip.getNextEntry(); anEntry != null; anEntry = zip.getNextEntry())
            {
                names.add(anEntry.getName());
            }
        }
        assertTrue(names.containsAll(List.of("[Content_Types].xml", "_rels/.rels", "docProps/core.xml", "visio/document.xml",
                "visio/_rels/document.xml.rels", "visio/pages/pages.xml", "visio/masters/masters.xml",
                "visio/masters/_rels/masters.xml.rels", "visio/masters/master1.xml", "visio/masters/master2.xml")), names.toString());
        assertEquals("Network & co", VisioLibraryImporter.convert(stencil, "x.vssx").name());
        assertEquals("Network _ co.vssx", VisioLibraryExporter.getFileName("Network / co"));
    }

    private void assertSameFigures(List<VectorFigure> expected, List<VectorFigure> actual)
    {
        assertEquals(expected.size(), actual.size());
        for (int i = 0; i < expected.size(); i++)
        {
            VectorFigure a = expected.get(i);
            VectorFigure b = actual.get(i);
            assertEquals(a.fill(), b.fill(), "fill of figure " + i);
            assertEquals(a.line(), b.line(), "line of figure " + i);
            assertEquals(a.dashed(), b.dashed());
            assertEquals(a.weight(), b.weight(), 0.01);
            assertBounds(a.path().getBounds2D(), b.path().getBounds2D());
        }
    }

    private void assertBounds(Rectangle2D expected, Rectangle2D actual)
    {
        assertArrayEquals(new double[] { expected.getMinX(), expected.getMinY(), expected.getMaxX(), expected.getMaxY() },
                new double[] { actual.getMinX(), actual.getMinY(), actual.getMaxX(), actual.getMaxY() }, 2e-3);
    }

    /**
     * @return the shape as the vector shape it is
     */
    private static VectorShape vector(IShape shape)
    {
        return (VectorShape) shape;
    }
}
