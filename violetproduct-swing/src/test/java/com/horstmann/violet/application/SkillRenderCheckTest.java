/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import com.horstmann.violet.framework.file.export.FileExportService;
import com.horstmann.violet.framework.file.persistence.XHTMLPersistenceService;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;

/** Temporary: loads every .violet.html of a folder with Violet itself, renders it and reports what it sees. */
class SkillRenderCheckTest
{
    @Test
    void check() throws Exception
    {
        String dir = System.getProperty("skill.check");
        if (dir == null)
        {
            return;
        }
        List<Path> files;
        try (Stream<Path> s = Files.walk(Path.of(dir)))
        {
            files = s.filter(p -> p.toString().endsWith(".violet.html")).collect(Collectors.toList());
        }
        StringBuilder report = new StringBuilder();
        for (Path file : files)
        {
            report.append("== ").append(file).append('\n');
            try (InputStream in = Files.newInputStream(file))
            {
                IGraph graph = new XHTMLPersistenceService(false).read(in);
                int edgesNotAllowed = 0;
                StringBuilder refused = new StringBuilder();
                for (IEdge e : graph.getAllEdges())
                {
                    if (e.getStartNode() == null || e.getEndNode() == null)
                    {
                        refused.append("   edge without node: ").append(e.getClass().getSimpleName()).append('\n');
                        continue;
                    }
                    if (!graph.isEdgeAllowed(e, e.getStartNode(), e.getEndNode()))
                    {
                        edgesNotAllowed++;
                        refused.append("   edge not allowed now: ").append(e.getClass().getSimpleName()).append(' ')
                                .append(e.getStartNode().getClass().getSimpleName()).append(" -> ")
                                .append(e.getEndNode().getClass().getSimpleName()).append('\n');
                    }
                }
                BufferedImage image = FileExportService.getImage(graph, 1.0);
                Path png = Path.of(file.toString().replace(".violet.html", ".png"));
                ImageIO.write(image, "png", png.toFile());
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                new com.horstmann.violet.framework.file.persistence.XMLPersistenceService().write(graph, out);
                IGraph again = new com.horstmann.violet.framework.file.persistence.XMLPersistenceService().read(new java.io.ByteArrayInputStream(out.toByteArray()));
                report.append("   OK graph=").append(graph.getClass().getSimpleName()).append(" nodes=")
                        .append(graph.getAllNodes().size()).append(" edges=").append(graph.getAllEdges().size())
                        .append(" image=").append(image.getWidth()).append('x').append(image.getHeight())
                        .append(" reloaded nodes=").append(again.getAllNodes().size()).append(" edges=")
                        .append(again.getAllEdges().size()).append(" notAllowed=").append(edgesNotAllowed).append('\n');
                report.append(refused);
                for (INode n : graph.getAllNodes())
                {
                    if (n.getId() == null)
                    {
                        report.append("   node without id: ").append(n.getClass().getSimpleName()).append('\n');
                    }
                }
            }
            catch (Throwable t)
            {
                report.append("   FAILED: ").append(t).append('\n');
                for (Throwable c = t.getCause(); c != null; c = c.getCause())
                {
                    report.append("     caused by ").append(c).append('\n');
                }
            }
        }
        Files.writeString(Path.of(dir, "render-report.txt"), report.toString(), StandardCharsets.UTF_8);
    }
}
