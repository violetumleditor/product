/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.common;

import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.util.LinkedHashMap;
import java.util.Map;

import com.horstmann.violet.product.diagram.abstracts.node.ResizeDirection;

/**
 * A circle of the common tools, which becomes an ellipse: resized by a corner it keeps its proportions (a circle stays a circle),
 * by the middle of a side it is stretched that way.
 */
public class BasicEllipseNode extends AbstractBasicShapeNode
{
    @Override
    protected String getToolTipKey()
    {
        return "basicellipsenode.tooltip";
    }

    @Override
    protected double getDefaultWidth()
    {
        return DEFAULT_SIZE;
    }

    @Override
    protected double getDefaultHeight()
    {
        return DEFAULT_SIZE;
    }

    @Override
    protected Shape getOutline(double width, double height)
    {
        return new Ellipse2D.Double(0, 0, width, height);
    }

    /**
     * The four corners, then the middle of each side, which stretches it into an ellipse
     */
    @Override
    public Map<ResizeDirection, Rectangle2D> getResizableDragPoints()
    {
        Rectangle2D b = getBounds();
        Map<ResizeDirection, Rectangle2D> points = new LinkedHashMap<ResizeDirection, Rectangle2D>();
        points.put(ResizeDirection.NW, handle(b.getMinX(), b.getMinY()));
        points.put(ResizeDirection.NE, handle(b.getMaxX(), b.getMinY()));
        points.put(ResizeDirection.SW, handle(b.getMinX(), b.getMaxY()));
        points.put(ResizeDirection.SE, handle(b.getMaxX(), b.getMaxY()));
        points.put(ResizeDirection.N, handle(b.getCenterX(), b.getMinY()));
        points.put(ResizeDirection.E, handle(b.getMaxX(), b.getCenterY()));
        points.put(ResizeDirection.S, handle(b.getCenterX(), b.getMaxY()));
        points.put(ResizeDirection.W, handle(b.getMinX(), b.getCenterY()));
        return points;
    }

    private Rectangle2D handle(double x, double y)
    {
        return new Rectangle2D.Double(x - RESIZABLE_POINT_SIZE / 2.0, y - RESIZABLE_POINT_SIZE / 2.0, RESIZABLE_POINT_SIZE,
                RESIZABLE_POINT_SIZE);
    }

    @Override
    public boolean isRatioKept(ResizeDirection direction)
    {
        return direction == ResizeDirection.NW || direction == ResizeDirection.NE || direction == ResizeDirection.SW
                || direction == ResizeDirection.SE;
    }

    private static final double DEFAULT_SIZE = 80;
}
