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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.IGridSticker;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.RectangularNode;
import com.horstmann.violet.product.diagram.classes.ClassDiagramGraph;
import com.horstmann.violet.product.diagram.common.GenericEdge;

/**
 * Links sharing a side of a node whose middle is off the grid (a shape 128 px high) end on the grid of the graph, not at a
 * distance from the middle that is a multiple of the grid.
 */
class SideConnectionGridTest
{

    private static final double GRID = 10;

    @Test
    void linksSharingASideWhoseMiddleIsOffTheGridEndOnTheGrid()
    {
        IGraph graph = new ClassDiagramGraph();
        graph.setGridSticker(new RoundingGridSticker());
        FixedSizeNode source = add(graph, new FixedSizeNode(80, 128), new Point2D.Double(0, 100));
        assertTrue(Math.IEEEremainder(source.getBounds().getCenterY(), GRID) != 0, "the middle of the side is off the grid");
        List<IEdge> links = new ArrayList<IEdge>();
        for (int i = 0; i < 3; i++)
        {
            FixedSizeNode target = add(graph, new FixedSizeNode(80, 60), new Point2D.Double(400, 40 + 100 * i));
            IEdge link = new GenericEdge();
            assertTrue(graph.connect(link, source, new Point2D.Double(), target, new Point2D.Double()));
            links.add(link);
        }
        double previous = Double.NEGATIVE_INFINITY;
        for (IEdge link : links)
        {
            Point2D start = link.getConnectionPoints().getP1();
            assertEquals(80, start.getX(), 1.001, "leaves the right side (just outside the border): " + start);
            assertEquals(0, Math.IEEEremainder(start.getY(), GRID), 0.001, "end on the grid: " + start);
            assertTrue(start.getY() > previous, "ends kept apart, in order: " + start);
            previous = start.getY();
        }
    }

    private FixedSizeNode add(IGraph graph, FixedSizeNode node, Point2D location)
    {
        graph.addNode(node, new Point2D.Double(0, 0));
        node.setLocation(location);
        return node;
    }

    private static final class FixedSizeNode extends RectangularNode
    {
        private final double width;
        private final double height;

        FixedSizeNode(double width, double height)
        {
            this.width = width;
            this.height = height;
        }

        @Override
        public Rectangle2D getBounds()
        {
            Point2D location = getLocation();
            return new Rectangle2D.Double(location.getX(), location.getY(), width, height);
        }
    }

    private static final class RoundingGridSticker implements IGridSticker
    {
        @Override
        public Rectangle2D snap(Rectangle2D r)
        {
            return r;
        }

        @Override
        public Point2D snap(Point2D p)
        {
            return new Point2D.Double(Math.round(p.getX() / GRID) * GRID, Math.round(p.getY() / GRID) * GRID);
        }
    }
}
