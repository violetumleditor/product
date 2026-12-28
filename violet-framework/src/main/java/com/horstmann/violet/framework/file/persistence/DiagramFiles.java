/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.file.persistence;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.product.diagram.abstracts.IGraph;

/**
 * Reads a diagram given as a file (the XML content of a Violet file, or a whole {@code .violet.html} file) and writes it as
 * Violet saves it, the self-contained {@code .violet.html} page with its light and dark pictures, without any window. Used by the
 * command line ({@code -writeDiagram}), which the skill violet runs.
 */
public class DiagramFiles
{
    /** Keeps the element names of the diagram types it has read */
    private XMLPersistenceService xmlPersistenceService;

    private XHTMLPersistenceService htmlPersistenceService;

    /**
     * @param text the XML content of a diagram (root element = its type, such as {@code <classDiagramGraph>}) or a whole
     *            {@code .violet.html} file
     * @return the diagram, drawn once so that every element has settled its geometry
     * @throws IOException with the reason, if the text isn't a diagram
     */
    public IGraph read(String text) throws IOException
    {
        if (text == null || text.isBlank())
        {
            throw new IOException("The diagram is empty");
        }
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        IGraph graph;
        if (isHtml(text))
        {
            graph = getHtmlPersistenceService().read(new ByteArrayInputStream(bytes));
        }
        else
        {
            graph = getXmlPersistenceService().read(new ByteArrayInputStream(bytes));
        }
        settle(graph);
        return graph;
    }

    /**
     * @param path a {@code .violet.html} file (or a file holding the XML content alone)
     * @return its diagram
     */
    public IGraph read(Path path) throws IOException
    {
        if (!Files.isRegularFile(path))
        {
            throw new IOException("No such file: " + path.toAbsolutePath());
        }
        return read(Files.readString(path, StandardCharsets.UTF_8));
    }

    /**
     * Writes the diagram as a {@code .violet.html} page holding its light and dark pictures, which Violet opens and any web
     * browser shows
     */
    public void writeHtml(IGraph graph, Path path) throws IOException
    {
        ByteArrayOutputStream page = new ByteArrayOutputStream();
        getHtmlPersistenceService().write(graph, page);
        Path parent = path.toAbsolutePath().getParent();
        if (parent != null)
        {
            Files.createDirectories(parent);
        }
        try (OutputStream out = Files.newOutputStream(path))
        {
            page.writeTo(out);
        }
    }

    /**
     * Some elements settle what they draw and write (sizes, places of the activation bars, ends of the lifelines) the first time
     * they are drawn, as in the editor
     */
    private void settle(IGraph graph)
    {
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        try
        {
            graph.draw(g2);
        }
        finally
        {
            g2.dispose();
        }
    }

    private boolean isHtml(String text)
    {
        String start = text.stripLeading();
        int length = Math.min(start.length(), 200);
        String head = start.substring(0, length).toLowerCase();
        return head.startsWith("<!doctype html") || head.startsWith("<html") || text.contains("id=\"content\"");
    }

    private XMLPersistenceService getXmlPersistenceService()
    {
        if (this.xmlPersistenceService == null)
        {
            this.xmlPersistenceService = new XMLPersistenceService();
        }
        return this.xmlPersistenceService;
    }

    private XHTMLPersistenceService getHtmlPersistenceService()
    {
        if (this.htmlPersistenceService == null)
        {
            this.htmlPersistenceService = new XHTMLPersistenceService(true);
            // Its version checker writes the version of Violet in the page
            BeanInjector.getInjector().inject(this.htmlPersistenceService);
        }
        return this.htmlPersistenceService;
    }
}
