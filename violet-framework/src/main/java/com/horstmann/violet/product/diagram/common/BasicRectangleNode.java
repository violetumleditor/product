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
 * A rectangle of the common tools, which becomes a parallelogram, a trapezoid or gets pointed or hollow sides.
 * <p>
 * Six amber handles, each drawn as a pill along the axis it slides on: one inside the shape near the middle of each side (the middle itself holds the resize handle) pushes that side out into a point or pulls it in, the opposite side staying
 * where it is (the shape grows or shrinks by that side); one on the top side near each top corner, drawn as a sliding pill, moves that corner
 * sideways, the bottom corner of its side staying where it is: the left and right sides lean each their own way (both the same
 * way: a parallelogram; opposite ways: a trapezoid). Saved in {@code handles} as pixels: {@code t}, {@code r}, {@code b},
 * {@code l} for the sides (positive out, negative in), {@code p} and {@code q} for the lean of the left and right sides (how far
 * the top end of the side lies right of its bottom end).
 * </p>
 * <p>
 * The bounds hold the whole shape: a side pushed out brings its two corners in, so that its point reaches the bounds.
 * </p>
 */
public class BasicRectangleNode extends AbstractBasicShapeNode
{
    @Override
    protected String getToolTipKey()
    {
        return "basicrectanglenode.tooltip";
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
        return roundedPolygon(new Geometry(width, height).getCorners(), getCornerRadius());
    }

    @Override
    protected List<Point2D> getLocalHandles(double width, double height)
    {
        return new Geometry(width, height).getHandles();
    }

    @Override
    protected void moveLocalHandle(int index, Point2D location, double width, double height)
    {
        double x = location.getX();
        double y = location.getY();
        Geometry geometry = new Geometry(width, height);
        double left = geometry.left;
        double right = geometry.right;
        double top = geometry.top;
        double bottom = geometry.bottom;
        switch (index)
        {
            case TOP:
            {
                double side = clampSide(top - geometry.middleFromHandle(y, geometry.bottomMiddle().getY(), geometry.verticalInset(), 1, false), bottom - top);
                double newTop = side > 0 ? top - side : top;
                setHandleValue(TOP_KEY, side, 0);
                setFrame(0, newTop, width, height - newTop);
                break;
            }
            case RIGHT:
            {
                double side = clampSide(geometry.middleFromHandle(x, geometry.leftMiddle().getX(), geometry.horizontalInset(), -1, true) - (right - Math.abs(geometry.rightLean) / 2), right - left);
                setHandleValue(RIGHT_KEY, side, 0);
                setFrame(0, 0, right + Math.max(0, side), height);
                break;
            }
            case BOTTOM:
            {
                double side = clampSide(geometry.middleFromHandle(y, geometry.topMiddle().getY(), geometry.verticalInset(), -1, false) - bottom, bottom - top);
                setHandleValue(BOTTOM_KEY, side, 0);
                setFrame(0, 0, width, bottom + Math.max(0, side));
                break;
            }
            case LEFT:
            {
                double side = clampSide(left + Math.abs(geometry.leftLean) / 2 - geometry.middleFromHandle(x, geometry.rightMiddle().getX(), geometry.horizontalInset(), 1, true), right - left);
                double newLeft = side > 0 ? left - side : left;
                setHandleValue(LEFT_KEY, side, 0);
                setFrame(newLeft, 0, width - newLeft, height);
                break;
            }
            case LEFT_LEAN:
            {
                // The top left corner follows the mouse, the bottom one stays: the frame grows or shrinks on the left
                double bottomCorner = geometry.bottomLeft().getX();
                double corner = Math.min(x - LEAN_HANDLE_INSET, geometry.topRight().getX() - MIN_SIZE);
                double lean = clampLean(corner - bottomCorner);
                double shift = Math.min(bottomCorner + lean, bottomCorner) - left;
                setHandleValue(LEFT_LEAN_KEY, lean, 0);
                setFrame(shift, 0, width - shift, height);
                break;
            }
            case RIGHT_LEAN:
            {
                double bottomCorner = geometry.bottomRight().getX();
                double corner = Math.max(x + LEAN_HANDLE_INSET, geometry.topLeft().getX() + MIN_SIZE);
                double lean = clampLean(corner - bottomCorner);
                double shift = Math.max(bottomCorner + lean, bottomCorner) - right;
                setHandleValue(RIGHT_LEAN_KEY, lean, 0);
                setFrame(0, 0, width + shift, height);
                break;
            }
            default:
                break;
        }
    }

    /**
     * @param inset how far inside the shape the handle of a side lies from the middle of the side
     * @return the distance from the handle to the middle of the side: rounded to the grid while the shape isn't turned, as the
     *         handle is then dragged on the grid, so the side moves by whole steps and its corners stay on the grid
     */
    private double toGrid(double inset)
    {
        return getRotationDegrees() == 0 ? snapToGrid(new Point2D.Double(0, inset)).getY() : inset;
    }

    /**
     * @param coordinate a local coordinate, along x or y
     * @return the coordinate on the grid while the shape isn't turned, else itself
     */
    private double onGrid(double coordinate, boolean isX)
    {
        if (getRotationDegrees() != 0)
        {
            return coordinate;
        }
        Point2D point = snapToGrid(new Point2D.Double(coordinate, coordinate));
        return isX ? point.getX() : point.getY();
    }

    /**
     * @param side how far the middle of a side goes out (positive) or in (negative)
     * @param across the size of the rectangle across this side
     * @return the value, rounded, a hollow never deeper than most of the rectangle
     */
    private double clampSide(double side, double across)
    {
        double rounded = Math.round(side);
        return Math.max(-across * MAX_HOLLOW, Math.min(MAX_POINT, rounded));
    }

    /**
     * @param lean how far the top end of a side lies right of its bottom end
     * @return the value, rounded, within the limits
     */
    private double clampLean(double lean)
    {
        return Math.round(Math.max(-MAX_LEAN_PIXELS, Math.min(MAX_LEAN_PIXELS, lean)));
    }

    /**
     * Moves and sizes this node, as a side pushed out or pulled in moves the bounds; the frame is given from the top left corner
     * of the shape before it turns
     */
    private void setFrame(double x, double y, double width, double height)
    {
        setLocalFrame(x, y, Math.max(MIN_SIZE, width), Math.max(MIN_SIZE, height));
    }

    /**
     * Every handle slides along one axis, so it is drawn as a pill pointing both ways along it, which tells the handles apart: those
     * near the top corners sideways, those of the sides across their side (in or out)
     */
    @Override
    protected Double getLocalHandleSlideDirection(int index)
    {
        return index == TOP || index == BOTTOM ? 90.0 : 0.0;
    }

    /**
     * The corners and handles of the shape at a size, from its saved values
     */
    private class Geometry
    {
        Geometry(double width, double height)
        {
            double t = getHandleValue(TOP_KEY, 0);
            double r = getHandleValue(RIGHT_KEY, 0);
            double b = getHandleValue(BOTTOM_KEY, 0);
            double l = getHandleValue(LEFT_KEY, 0);
            // The points never take the whole size: they share what is left
            double horizontalPoints = Math.max(0, l) + Math.max(0, r);
            double horizontalRoom = Math.max(0, width - MIN_SIZE);
            if (horizontalPoints > horizontalRoom)
            {
                double factor = horizontalRoom / horizontalPoints;
                l = l > 0 ? l * factor : l;
                r = r > 0 ? r * factor : r;
            }
            double verticalPoints = Math.max(0, t) + Math.max(0, b);
            double verticalRoom = Math.max(0, height - MIN_SIZE);
            if (verticalPoints > verticalRoom)
            {
                double factor = verticalRoom / verticalPoints;
                t = t > 0 ? t * factor : t;
                b = b > 0 ? b * factor : b;
            }
            this.left = Math.max(0, l);
            this.right = width - Math.max(0, r);
            this.top = Math.max(0, t);
            this.bottom = height - Math.max(0, b);
            double baseWidth = this.right - this.left;
            double baseHeight = this.bottom - this.top;
            this.topSide = Math.max(t, -baseHeight * MAX_HOLLOW);
            this.bottomSide = Math.max(b, -baseHeight * MAX_HOLLOW);
            this.leftSide = Math.max(l, -baseWidth * MAX_HOLLOW);
            this.rightSide = Math.max(r, -baseWidth * MAX_HOLLOW);
            // The corners brought in by the leaning sides leave some of the top and bottom sides
            double p = getHandleValue(LEFT_LEAN_KEY, 0);
            double q = getHandleValue(RIGHT_LEAN_KEY, 0);
            double limit = baseWidth * MAX_LEAN;
            double topIn = Math.max(p, 0) + Math.max(-q, 0);
            double bottomIn = Math.max(-p, 0) + Math.max(q, 0);
            double factor = Math.min(topIn > limit ? limit / topIn : 1, bottomIn > limit ? limit / bottomIn : 1);
            this.leftLean = p * factor;
            this.rightLean = q * factor;
        }

        Point2D topLeft()
        {
            return new Point2D.Double(this.left + Math.max(this.leftLean, 0), this.top);
        }

        Point2D topRight()
        {
            return new Point2D.Double(this.right + Math.min(this.rightLean, 0), this.top);
        }

        Point2D bottomRight()
        {
            return new Point2D.Double(this.right - Math.max(this.rightLean, 0), this.bottom);
        }

        Point2D bottomLeft()
        {
            return new Point2D.Double(this.left + Math.max(-this.leftLean, 0), this.bottom);
        }

        Point2D topMiddle()
        {
            return new Point2D.Double((topLeft().getX() + topRight().getX()) / 2, this.top - this.topSide);
        }

        Point2D rightMiddle()
        {
            return new Point2D.Double((topRight().getX() + bottomRight().getX()) / 2 + this.rightSide, (this.top + this.bottom) / 2);
        }

        Point2D bottomMiddle()
        {
            return new Point2D.Double((bottomLeft().getX() + bottomRight().getX()) / 2, this.bottom + this.bottomSide);
        }

        Point2D leftMiddle()
        {
            return new Point2D.Double((topLeft().getX() + bottomLeft().getX()) / 2 - this.leftSide, (this.top + this.bottom) / 2);
        }

        /**
         * @return the corners of the polygon, the middle of a side only where it is pushed or pulled
         */
        List<Point2D> getCorners()
        {
            List<Point2D> corners = new ArrayList<Point2D>();
            corners.add(topLeft());
            if (this.topSide != 0)
            {
                corners.add(topMiddle());
            }
            corners.add(topRight());
            if (this.rightSide != 0)
            {
                corners.add(rightMiddle());
            }
            corners.add(bottomRight());
            if (this.bottomSide != 0)
            {
                corners.add(bottomMiddle());
            }
            corners.add(bottomLeft());
            if (this.leftSide != 0)
            {
                corners.add(leftMiddle());
            }
            return corners;
        }

        /**
         * @return how far inside the shape the handles of the top and bottom sides lie from the middles of their sides
         */
        double verticalInset()
        {
            return getSideHandleInset(this.bottom - this.top);
        }

        /**
         * @return how far inside the shape the handles of the left and right sides lie from the middles of their sides
         */
        double horizontalInset()
        {
            return getSideHandleInset(this.right - this.left);
        }

        /**
         * @param across the size of the rectangle across the side
         * @return at most a quarter of the size, so the handles of opposite sides stay off each other and off a centered text
         */
        private double getSideHandleInset(double across)
        {
            return Math.min(SIDE_HANDLE_INSET, across / 4);
        }

        /**
         * Where the handle of a side lies along its axis: the inset inside the shape from the middle of its side, but never closer
         * than {@link #SIDE_HANDLES_HALF_GAP} to the point halfway to the middle of the opposite side, so that the handles of
         * opposite sides never lie upon each other when the sides are pulled in deep; never beyond the middle of its side
         *
         * @param middle the coordinate of the middle of the side
         * @param opposite the coordinate of the middle of the opposite side
         * @param inset how far inside the handle lies when there is room
         * @param inward 1 if going inside the shape increases the coordinate (top, left), -1 otherwise
         * @return the coordinate of the handle
         */
        double handleFromMiddle(double middle, double opposite, double inset, int inward)
        {
            double u = inward * middle;
            double v = inward * opposite;
            double h = Math.max(u, Math.min(u + inset, (u + v) / 2 - SIDE_HANDLES_HALF_GAP));
            return inward * h;
        }

        /**
         * The inverse of {@link #handleFromMiddle}, the opposite side staying where it is, so that the handle follows the mouse
         *
         * @param handle the coordinate of the handle
         * @return the coordinate of the middle of the side, on the grid while the shape isn't turned
         */
        double middleFromHandle(double handle, double opposite, double inset, int inward, boolean isX)
        {
            double h = inward * handle;
            double v = inward * opposite;
            if (h <= v - 2 * SIDE_HANDLES_HALF_GAP - inset)
            {
                // Room enough: the inset, rounded to the grid as the handle is dragged on it, so the side moves by whole steps
                return inward * (h - toGrid(inset));
            }
            double u = h <= v - 2 * SIDE_HANDLES_HALF_GAP ? 2 * (h + SIDE_HANDLES_HALF_GAP) - v : h;
            return onGrid(inward * u, isX);
        }

        /**
         * @return the handles, in the order of their indexes; those of the sides inside the shape, off the middles of the sides
         *         where the resize handles are
         */
        List<Point2D> getHandles()
        {
            Point2D top = topMiddle();
            Point2D right = rightMiddle();
            Point2D bottom = bottomMiddle();
            Point2D left = leftMiddle();
            return List.of(new Point2D.Double(top.getX(), handleFromMiddle(top.getY(), bottom.getY(), verticalInset(), 1)),
                    new Point2D.Double(handleFromMiddle(right.getX(), left.getX(), horizontalInset(), -1), right.getY()),
                    new Point2D.Double(bottom.getX(), handleFromMiddle(bottom.getY(), top.getY(), verticalInset(), -1)),
                    new Point2D.Double(handleFromMiddle(left.getX(), right.getX(), horizontalInset(), 1), left.getY()),
                    new Point2D.Double(topLeft().getX() + LEAN_HANDLE_INSET, this.top),
                    new Point2D.Double(topRight().getX() - LEAN_HANDLE_INSET, this.top));
        }

        final double left;
        final double right;
        final double top;
        final double bottom;
        final double topSide;
        final double rightSide;
        final double bottomSide;
        final double leftSide;
        final double leftLean;
        final double rightLean;
    }

    private static final int TOP = 0;
    private static final int RIGHT = 1;
    private static final int BOTTOM = 2;
    private static final int LEFT = 3;
    private static final int LEFT_LEAN = 4;
    private static final int RIGHT_LEAN = 5;

    private static final char TOP_KEY = 't';
    private static final char RIGHT_KEY = 'r';
    private static final char BOTTOM_KEY = 'b';
    private static final char LEFT_KEY = 'l';
    private static final char LEFT_LEAN_KEY = 'p';
    private static final char RIGHT_LEAN_KEY = 'q';

    /**
     * How far from its top corner, along the top side, a lean handle lies: off the resize handle of the corner and the pencil; two
     * steps of the grid, so that the corner stays on the grid with the handle
     */
    private static final double LEAN_HANDLE_INSET = 20;

    /**
     * How far inside the shape the handle of a side lies from the middle of the side, where its resize handle is (less on a small
     * rectangle)
     */
    private static final double SIDE_HANDLE_INSET = 20;

    /**
     * The handles of opposite sides keep at least twice this apart, so their pills (20 px long) never lie upon each other
     */
    private static final double SIDE_HANDLES_HALF_GAP = 12;

    /** The corners brought in by leaning sides take at most this share of the top or bottom side */
    private static final double MAX_LEAN = 0.8;

    /** A side leans at most this far */
    private static final double MAX_LEAN_PIXELS = 400;

    /** A hollow side goes in at most this share of the size across it */
    private static final double MAX_HOLLOW = 0.45;

    /** A side goes out at most this far */
    private static final double MAX_POINT = 400;

    private static final double MIN_SIZE = 10;

    private static final double DEFAULT_WIDTH = 120;
    private static final double DEFAULT_HEIGHT = 60;
}
