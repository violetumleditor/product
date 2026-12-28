/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import org.junit.jupiter.api.Test;

import com.horstmann.violet.framework.file.persistence.IFilePersistenceService;
import com.horstmann.violet.framework.file.persistence.XMLPersistenceService;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.IGridSticker;
import com.horstmann.violet.product.diagram.classes.ClassDiagramGraph;

class GridStickerSerializationTest
{

    @Test
    void shouldSaveGraphWithAnonymousGridStickerWithoutEncoderInstantiationErrors() throws IOException
    {
        IGraph graph = new ClassDiagramGraph();
        graph.setGridSticker(new IGridSticker()
        {
            @Override
            public Rectangle2D snap(Rectangle2D r)
            {
                return r;
            }

            @Override
            public Point2D snap(Point2D p)
            {
                return p;
            }
        });

        IFilePersistenceService persistenceService = new XMLPersistenceService();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        persistenceService.write(graph, out);

        assertNotNull(out.toByteArray(), "Serialized bytes should not be null");
    }
}
