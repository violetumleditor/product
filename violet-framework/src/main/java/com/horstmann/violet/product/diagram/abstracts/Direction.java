/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.abstracts;

import java.awt.geom.Point2D;
import java.util.Objects;

/**
 * Where something heads for, on the plane of a diagram (y goes down): a unit vector, or the null one when it goes nowhere. Never
 * changes once made.
 */
public class Direction
{
    public static final Direction NORTH = new Direction(0, -1);
    public static final Direction SOUTH = new Direction(0, 1);
    public static final Direction EAST = new Direction(1, 0);
    public static final Direction WEST = new Direction(-1, 0);

    private final double horizontal;
    private final double vertical;

    /**
     * @param dx how far it goes to the right, at any scale
     * @param dy how far it goes down, at the same scale
     */
    public Direction(double dx, double dy)
    {
        double norm = Math.sqrt(dx * dx + dy * dy);
        boolean isNull = norm == 0;
        this.horizontal = isNull ? dx : dx / norm;
        this.vertical = isNull ? dy : dy / norm;
    }

    /**
     * From one point toward another
     */
    public Direction(Point2D from, Point2D to)
    {
        this(to.getX() - from.getX(), to.getY() - from.getY());
    }

    /**
     * @param angle in degrees, clockwise on the screen
     * @return this direction turned by the angle
     */
    public Direction turn(double angle)
    {
        double cos = Math.cos(Math.toRadians(angle));
        double sin = Math.sin(Math.toRadians(angle));
        return new Direction(this.horizontal * cos - this.vertical * sin, this.horizontal * sin + this.vertical * cos);
    }

    /**
     * @return its part to the right, from -1 to 1
     */
    public double getX()
    {
        return this.horizontal;
    }

    /**
     * @return its part downwards, from -1 to 1
     */
    public double getY()
    {
        return this.vertical;
    }

    /**
     * @return the cardinal direction it is the closest to, east or west when halfway; itself when it is null
     */
    public Direction getNearestCardinalDirection()
    {
        double width = Math.abs(this.horizontal);
        double height = Math.abs(this.vertical);
        if (width == 0 && height == 0)
        {
            return this;
        }
        if (width >= height)
        {
            return this.horizontal > 0 ? EAST : WEST;
        }
        return this.vertical > 0 ? SOUTH : NORTH;
    }

    @Override
    public boolean equals(Object other)
    {
        return other != null && other.getClass() == getClass() && Double.compare(((Direction) other).horizontal, this.horizontal) == 0
                && Double.compare(((Direction) other).vertical, this.vertical) == 0;
    }

    @Override
    public int hashCode()
    {
        return Objects.hash(this.horizontal, this.vertical);
    }
}
