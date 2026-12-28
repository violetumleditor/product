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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.BasicStroke;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import org.junit.jupiter.api.Test;

import com.horstmann.violet.product.diagram.abstracts.property.ArrowHead;
import com.horstmann.violet.product.diagram.abstracts.property.LineStyle;

/**
 * The arrow heads keep their proportions whatever the thickness: exact tip, length growing slower than the line; dashes stay short
 */
class ArrowHeadTest
{

    private final Point2D start = new Point2D.Double(0, 0);

    private final Point2D end = new Point2D.Double(200, 0);

    @Test
    void shouldEndAtTheTipWithTheExpectedLength()
    {
        for (int width = 1; width <= 10; width++)
        {
            float headWidth = headWidth(width);
            checkLength(ArrowHead.BLACK_TRIANGLE, width, 5 + 2 * headWidth, Math.min(headWidth, 1.5f));
            checkLength(ArrowHead.TRIANGLE, width, 4.3 + 2.7 * headWidth, headWidth);
            for (ArrowHead head : new ArrowHead[] { ArrowHead.DIAMOND, ArrowHead.BLACK_DIAMOND })
            {
                checkLength(head, width, 5 + 2.7 * headWidth, headWidth);
            }
        }
    }

    @Test
    void shouldGiveTheSameShapeToOpenWhiteAndBlackArrows()
    {
        Rectangle2D black = drawnBounds(ArrowHead.BLACK_TRIANGLE, 1, 1);
        assertEquals(black, drawnBounds(ArrowHead.TRIANGLE, 1, 1));
        for (int width = 1; width <= 10; width++)
        {
            black = drawnBounds(ArrowHead.BLACK_TRIANGLE, width, Math.min(headWidth(width), 1.5f));
            Rectangle2D open = drawnBounds(ArrowHead.V, width, headWidth(width));
            assertEquals(black.getHeight(), open.getHeight(), 0.1);
            assertEquals(black.getWidth(), open.getWidth(), 0.1);
        }
    }

    @Test
    void shouldStayHollow()
    {
        for (int width = 1; width <= 10; width++)
        {
            for (ArrowHead head : new ArrowHead[] { ArrowHead.TRIANGLE, ArrowHead.DIAMOND })
            {
                Rectangle2D b = head.getPath(this.start, this.end, width).getBounds2D();
                double x = head == ArrowHead.DIAMOND ? b.getCenterX() : b.getX() + b.getWidth() / 3;
                assertFalse(stroke(headWidth(width)).createStrokedShape(head.getPath(this.start, this.end, width)).contains(x, 0));
            }
        }
    }

    @Test
    void shouldGrowSlowerThanTheLineButStayWiderThanIt()
    {
        assertEquals(7, ArrowHead.BLACK_TRIANGLE.getTotalLength(1), 0.01);
        assertEquals(8, ArrowHead.BLACK_TRIANGLE.getTotalLength(2), 0.01);
        assertEquals(10, ArrowHead.BLACK_TRIANGLE.getTotalLength(4), 0.01);
        for (int width = 1; width <= 10; width++)
        {
            for (ArrowHead head : new ArrowHead[] { ArrowHead.V, ArrowHead.TRIANGLE, ArrowHead.BLACK_TRIANGLE, ArrowHead.DIAMOND,
                    ArrowHead.BLACK_DIAMOND })
            {
                double size = head.getTotalLength(width);
                assertTrue(size >= 1.5 * width, head + " at " + width + ": " + size);
            }
        }
    }

    @Test
    void shouldKeepShortDashesOnAThickLine()
    {
        float[] dotted = ((BasicStroke) LineStyle.DOTTED.getStroke(4)).getDashArray();
        assertEquals(8.5f, dotted[0], 0.01);
        assertEquals(5.5f, dotted[1], 0.01);
        assertEquals(BasicStroke.CAP_BUTT, ((BasicStroke) LineStyle.DOTTED.getStroke(4)).getEndCap());
        float[] dashed = ((BasicStroke) LineStyle.DASHED.getStroke(4)).getDashArray();
        assertEquals(17f, dashed[0], 0.01);
        assertEquals(11f, dashed[1], 0.01);
    }

    @Test
    void shouldDrawTheLineUpToTheTipOfAnOpenHead()
    {
        assertEquals(1, ArrowHead.V.getLineCut(this.start, this.end, 1));
        assertEquals(10, ArrowHead.V.getLineCut(this.start, this.end, 10));
    }

    @Test
    void shouldKeepTheSameSizeOnAShortSegment()
    {
        Point2D near = new Point2D.Double(12, 0);
        for (ArrowHead head : new ArrowHead[] { ArrowHead.V, ArrowHead.TRIANGLE, ArrowHead.BLACK_TRIANGLE, ArrowHead.DIAMOND,
                ArrowHead.BLACK_DIAMOND })
        {
            for (int width = 1; width <= 10; width++)
            {
                Rectangle2D expected = head.getPath(this.start, this.end, width).getBounds2D();
                Rectangle2D actual = head.getPath(this.start, near, width).getBounds2D();
                assertEquals(expected.getWidth(), actual.getWidth(), 0.01);
                assertEquals(expected.getHeight(), actual.getHeight(), 0.01);
                assertTrue(head.getLineCut(this.start, near, width) <= 12);
            }
        }
    }

    private void checkLength(ArrowHead head, int width, double expectedLength, float outline)
    {
        Rectangle2D drawn = drawnBounds(head, width, outline);
        assertEquals(200, drawn.getMaxX(), 0.1);
        assertEquals(expectedLength, drawn.getWidth(), 0.1);
    }

    private Rectangle2D drawnBounds(ArrowHead head, int width, float outline)
    {
        return stroke(outline).createStrokedShape(head.getPath(this.start, this.end, width)).getBounds2D();
    }

    /** The width a head is drawn for: half the pace of the line beyond 1, never under 60 % of it */
    private float headWidth(int lineWidth)
    {
        return (float) Math.max(1 + 0.5 * (lineWidth - 1), 0.6 * lineWidth);
    }

    private BasicStroke stroke(float width)
    {
        return new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    }
}
