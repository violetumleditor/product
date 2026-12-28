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
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

/**
 * A regular polygon of the common tools: a triangle by default, whose number of sides is chosen in its properties (a square
 * standing on a corner, a pentagon, a hexagon...). A corner points up; the polygon is stretched to fill its bounds, so that it
 * can be resized freely. Its text is centered on the center of its corners (lower than the middle of a triangle).
 */
public class BasicPolygonNode extends AbstractBasicShapeNode
{
    @Override
    protected String getToolTipKey()
    {
        return "basicpolygonnode.tooltip";
    }

    @Override
    protected double getDefaultWidth()
    {
        return DEFAULT_WIDTH;
    }

    @Override
    protected double getDefaultHeight()
    {
        return DEFAULT_HEIGHT;
    }

    @Override
    protected Shape getOutline(double width, double height)
    {
        return roundedPolygon(getCorners(width, height), getCornerRadius());
    }

    @Override
    protected Point2D getTextCenter(double width, double height)
    {
        double x = 0;
        double y = 0;
        List<Point2D> corners = getCorners(width, height);
        for (Point2D aCorner : corners)
        {
            x += aCorner.getX();
            y += aCorner.getY();
        }
        return new Point2D.Double(x / corners.size(), y / corners.size());
    }

    /**
     * @return the corners of the regular polygon, a corner up, stretched to fill width x height
     */
    private List<Point2D> getCorners(double width, double height)
    {
        int count = getSides();
        List<Point2D> unit = new ArrayList<Point2D>();
        double minX = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        for (int i = 0; i < count; i++)
        {
            double angle = -Math.PI / 2 + i * 2 * Math.PI / count;
            Point2D aCorner = new Point2D.Double(Math.cos(angle), Math.sin(angle));
            unit.add(aCorner);
            minX = Math.min(minX, aCorner.getX());
            maxX = Math.max(maxX, aCorner.getX());
            minY = Math.min(minY, aCorner.getY());
            maxY = Math.max(maxY, aCorner.getY());
        }
        List<Point2D> corners = new ArrayList<Point2D>();
        for (Point2D aCorner : unit)
        {
            corners.add(new Point2D.Double((aCorner.getX() - minX) / (maxX - minX) * width,
                    (aCorner.getY() - minY) / (maxY - minY) * height));
        }
        return corners;
    }

    /**
     * @return the number of sides, 3 (a triangle) by default
     */
    public Integer getSides()
    {
        if (this.sides == null)
        {
            return DEFAULT_SIDES;
        }
        return Math.max(MIN_SIDES, Math.min(MAX_SIDES, this.sides));
    }

    /**
     * @param newValue the number of sides, from 3 to 12; the default (3) saves nothing
     */
    public void setSides(Integer newValue)
    {
        this.sides = newValue == null || newValue == DEFAULT_SIDES ? null : newValue;
    }

    /** Number of sides; null for a triangle (not written in files) */
    private Integer sides;

    public static final int MIN_SIDES = 3;
    public static final int MAX_SIDES = 12;
    private static final int DEFAULT_SIDES = 3;

    private static final double DEFAULT_WIDTH = 100;
    private static final double DEFAULT_HEIGHT = 80;
}
