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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.horstmann.violet.framework.file.export.FileExportService;
import com.horstmann.violet.framework.file.persistence.XHTMLPersistenceService;
import com.horstmann.violet.product.diagram.abstracts.IGraph;

/**
 * The PDF export, written without library: a well-formed document of the size of the diagram. With
 * -Dviolet.pdfExportDir=<dir>, the PDF and the PNG export of each sample are written there to compare them.
 */
class PdfExportTest
{

    @ParameterizedTest
    @ValueSource(strings = { "sample.class.violet.html", "sample.activity.violet.html", "sample.seq.violet.html", "sample.state.violet.html",
            "sample.object.violet.html", "sample.ucase.violet.html" })
    void shouldWriteAWellFormedPdfOfTheDiagram(String resourceName) throws IOException
    {
        IGraph graph;
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(resourceName))
        {
            assertNotNull(in, resourceName);
            graph = new XHTMLPersistenceService().read(in);
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        FileExportService.exportToPdf(graph, out);
        byte[] pdf = out.toByteArray();
        String text = new String(pdf, StandardCharsets.ISO_8859_1);

        assertTrue(text.startsWith("%PDF-1.4"), "header");
        assertTrue(text.endsWith("%%EOF\n"), "trailer");
        // Every object is where the cross-reference table says
        Matcher startxref = Pattern.compile("startxref\n(\\d+)\n%%EOF\n$").matcher(text);
        assertTrue(startxref.find());
        int xref = Integer.parseInt(startxref.group(1));
        assertTrue(text.startsWith("xref\n", xref));
        Matcher entry = Pattern.compile("(\\d{10}) 00000 n ").matcher(text.substring(xref));
        int number = 1;
        while (entry.find())
        {
            int offset = Integer.parseInt(entry.group(1));
            assertTrue(text.startsWith(number + " 0 obj\n", offset), "object " + number);
            number++;
        }
        assertTrue(number > 4);
        // Page of the size of the diagram
        Matcher box = Pattern.compile("/MediaBox \\[0 0 ([0-9.]+) ([0-9.]+)\\]").matcher(text);
        assertTrue(box.find());
        assertEquals(graph.getClipBounds().getWidth(), Double.parseDouble(box.group(1)), 0.001);
        assertEquals(graph.getClipBounds().getHeight(), Double.parseDouble(box.group(2)), 0.001);

        String dir = System.getProperty("violet.pdfExportDir");
        if (dir != null)
        {
            new File(dir).mkdirs();
            Files.write(new File(dir, resourceName + ".pdf").toPath(), pdf);
            ImageIO.write(FileExportService.getImage(graph, 2), "png", new File(dir, resourceName + ".png"));
        }
    }
}
