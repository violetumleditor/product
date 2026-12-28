/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.horstmann.violet.framework.file.persistence.XHTMLPersistenceService;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.product.diagram.abstracts.IGraph;

/**
 * The auto-save of the desktop draws the images of the file band by band, a few ms at a time on the event thread
 * (XHTMLPersistenceService.prepareInSteps, GraphFile.saveInBackground): the file must be exactly the one written at once.
 */
class StepwiseSavePreparationTest
{
    static Stream<Arguments> diagrams() throws IOException
    {
        List<Arguments> diagrams = new ArrayList<Arguments>();
        diagrams.add(Arguments.of("class sample", RenderingOptimizationTest.readSampleGraph("sample.class.violet.html")));
        diagrams.add(Arguments.of("sequence sample", RenderingOptimizationTest.readSampleGraph("sample.seq.violet.html")));
        diagrams.add(Arguments.of("activity sample", RenderingOptimizationTest.readSampleGraph("sample.activity.violet.html")));
        diagrams.add(Arguments.of("large class diagram", RenderingOptimizationTest.createClassDiagram(6, 4, true)));
        diagrams.add(Arguments.of("large process diagram", LayeredDrawingTest.createLargeProcessDiagram(3)));
        diagrams.add(Arguments.of("shape diagram", LayeredDrawingTest.fillShapeDiagram(
                new com.horstmann.violet.product.diagram.free.FreeDiagramGraph())));
        return diagrams.stream();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("diagrams")
    void shouldWriteTheSameFileStepByStepAsAtOnce(String name, IGraph graph)
    {
        XHTMLPersistenceService service = new XHTMLPersistenceService();
        BeanInjector.getInjector().inject(service);
        // Drawn once first, as a diagram on screen always is: some elements settle what they write when first drawn (the
        // location of a child), and the step by step preparation writes the XML after the images
        service.write(graph, new ByteArrayOutputStream());
        ByteArrayOutputStream atOnce = new ByteArrayOutputStream();
        service.write(graph, atOnce);

        XHTMLPersistenceService.StepwisePreparation preparation = service.prepareInSteps(graph);
        int steps = 0;
        // A budget of 0: one band per step, the most steps
        while (!preparation.step(0))
        {
            steps++;
        }
        ByteArrayOutputStream stepByStep = new ByteArrayOutputStream();
        preparation.getPreparedFile().writeTo(stepByStep);

        assertTrue(steps > 1, "drawn in several steps");
        assertArrayEquals(atOnce.toByteArray(), stepByStep.toByteArray(), "same file, image pixels included");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("diagrams")
    void shouldWriteTheSameFileWithoutImages(String name, IGraph graph)
    {
        XHTMLPersistenceService service = new XHTMLPersistenceService(false);
        BeanInjector.getInjector().inject(service);
        ByteArrayOutputStream atOnce = new ByteArrayOutputStream();
        service.write(graph, atOnce);
        XHTMLPersistenceService.StepwisePreparation preparation = service.prepareInSteps(graph);
        assertTrue(preparation.step(0), "nothing to draw: prepared at once");
        ByteArrayOutputStream stepByStep = new ByteArrayOutputStream();
        preparation.getPreparedFile().writeTo(stepByStep);
        assertFalse(service.isWithImages());
        assertArrayEquals(atOnce.toByteArray(), stepByStep.toByteArray());
    }
}
