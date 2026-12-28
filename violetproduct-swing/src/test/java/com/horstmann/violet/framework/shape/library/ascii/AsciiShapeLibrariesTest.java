/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.shape.library.ascii;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.horstmann.violet.framework.shape.ShapeTextZone;
import com.horstmann.violet.framework.shape.library.ShapeLibrary;
import com.horstmann.violet.framework.shape.library.common.ShapeReader;
import com.horstmann.violet.product.diagram.common.ShapeNode;

/**
 * The reading of the ASCII drawings of the libraries of the plugins, down to what only the ASCII side knows (fills, dots, arrows,
 * fixed parts): in this package, on the classpath of the plugins
 */
class AsciiShapeLibrariesTest
{
    @Test
    void shouldReadFillsDotsArrowsAndEllipses()
    {
        AsciiShape switchShape = shape("/shapes/infrastructure/network.ascii-shapes.txt", "Switch");
        assertEquals(1, switchShape.getFills().size());
        assertEquals(AsciiShape.FillKind.LIGHT, switchShape.getFills().get(0).kind());
        assertEquals(40, switchShape.getBlocks().size());
        assertEquals(4, switchShape.getDots().size());
        AsciiShape balancer = shape("/shapes/infrastructure/network.ascii-shapes.txt", "Load balancer");
        assertEquals(3, balancer.getArrows().size());
        assertTrue(balancer.getArrows().stream().allMatch(a -> a.dx() == 1 && a.dy() == 0));
        AsciiShape lamp = shape("/shapes/electronic/sources.ascii-shapes.txt", "Lamp");
        // The circle with its leads: the leads are not part of the contour, which is drawn as an ellipse
        assertTrue(lamp.isEllipse(lamp.getContour()));
        lamp.setSize(40, 20);
        Rectangle2D circle = lamp.getOutline().getBounds2D();
        assertEquals(10, circle.getX(), 0.01);
        assertEquals(20, circle.getWidth(), 0.01);
        assertEquals(20, circle.getHeight(), 0.01);
    }

    @Test
    void shouldKeepTheFixedPartsWhenStretched()
    {
        AsciiShape subprocess = shape("/shapes/flowchart/flowchart.ascii-shapes.txt", "Subprocess");
        subprocess.setSize(120, 60);
        Rectangle2D normalBars = subprocess.getGeometry().getInnerLines().getBounds2D();
        double normalZone = subprocess.getTextZoneAreas().get(0).getWidth();
        subprocess.setSize(300, 60);
        Rectangle2D wideBars = subprocess.getGeometry().getInnerLines().getBounds2D();
        double wideZone = subprocess.getTextZoneAreas().get(0).getWidth();
        // The side bars keep their width (columns between two "="), the middle gets wider
        assertEquals(normalBars.getX(), wideBars.getX(), 0.001);
        assertEquals(120 - normalBars.getMaxX(), 300 - wideBars.getMaxX(), 0.001);
        assertTrue(wideZone > normalZone + 100);
        // The pins stay at the ends of the legs
        AsciiShape resistor = shape("/shapes/electronic/passives.ascii-shapes.txt", "Resistor");
        resistor.setSize(200, 20);
        assertEquals(0, resistor.getConnectionPins().get(0).location().getX(), 0.001);
        assertEquals(200, resistor.getConnectionPins().get(1).location().getX(), 0.001);
        assertEquals(10, resistor.getConnectionPins().get(1).location().getY(), 0.001);
    }

    @Test
    void shouldReadTheShapesOlderDiagramsKeptInFrench()
    {
        Locale former = Locale.getDefault();
        try
        {
            Locale.setDefault(Locale.ENGLISH);
            AsciiShape room = (AsciiShape) ShapeReader.read("fond: oui\ntextes: droits\n\n=== Pièce ===\ntaille: 200 x 100\narrondi: 4\n"
                    + "+----------------+\n|:               |\n|  [   surface  ]|\n|  [   nom      ]|\n+----------------+\n");
            assertNotNull(room);
            assertTrue(room.isBackground());
            assertTrue(room.isUprightText());
            assertEquals(200, room.getDefaultWidth(), 0.01);
            assertEquals(4, room.getSettings().cornerRadius(), 0.01);
            // The zone "nom" is still the main text, typed on the node
            assertEquals(List.of("nom", "surface"), room.getTextZones().stream().map(ShapeTextZone::name).collect(Collectors.toList()));
            assertEquals("Pièce", room.getLocalizedName());
            ShapeNode node = ShapeNode.createPrototype(room);
            assertEquals("Name", node.getPropertyTitle("text"));
            assertEquals("Area", node.getPropertyTitle("text2"));
        }
        finally
        {
            Locale.setDefault(former);
        }
    }

    /**
     * @return a shape of a library of the plugins, a new instance
     */
    private AsciiShape shape(String resource, String name)
    {
        ShapeLibrary library = AsciiLibraryImporter.load(getClass().getResource(resource)).get(0);
        AsciiShape shape = (AsciiShape) library.getShape(name);
        assertNotNull(shape, name);
        return shape;
    }
}
