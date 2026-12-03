package com.horstmann.violet.product.diagram.common;

import java.awt.Shape;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

/**
 * A rectangle of the common tools, which becomes a parallelogram, a trapezoid or gets pointed or hollow sides.
 * <p>
 * Six amber handles: one in the middle of each side pushes that side out into a point or pulls it in, the opposite side staying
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
                double side = clampSide(top - y, bottom - top);
                double newTop = side > 0 ? top - side : top;
                setHandleValue(TOP_KEY, side, 0);
                setFrame(0, newTop, width, height - newTop);
                break;
            }
            case RIGHT:
            {
                double side = clampSide(x - (right - Math.abs(geometry.rightLean) / 2), right - left);
                setHandleValue(RIGHT_KEY, side, 0);
                setFrame(0, 0, right + Math.max(0, side), height);
                break;
            }
            case BOTTOM:
            {
                double side = clampSide(y - bottom, bottom - top);
                setHandleValue(BOTTOM_KEY, side, 0);
                setFrame(0, 0, width, bottom + Math.max(0, side));
                break;
            }
            case LEFT:
            {
                double side = clampSide(left + Math.abs(geometry.leftLean) / 2 - x, right - left);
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
     * The handles near the top corners slide sideways
     */
    @Override
    protected boolean isLocalHandleSliding(int index)
    {
        return index == LEFT_LEAN || index == RIGHT_LEAN;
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
         * @return the handles, in the order of their indexes
         */
        List<Point2D> getHandles()
        {
            return List.of(topMiddle(), rightMiddle(), bottomMiddle(), leftMiddle(),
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
