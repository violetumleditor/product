package com.horstmann.violet.product.diagram.abstracts.edge;


import com.horstmann.violet.framework.graphics.Point;
import com.horstmann.violet.framework.graphics.Rectangle;
import com.horstmann.violet.product.diagram.abstracts.Direction;

/**
 * Where the user attached an end of an edge on its node: a side of the node and a place along it, as a fraction of its length from
 * its left or top end, so that the place follows a resize. Only the end is fixed: the rest of the path stays automatic.
 * <p>
 * It applies only while the other node reaches beyond that side ({@link #isFacing}): otherwise the path would have to go back
 * around the node, so the automatic end comes back, and the anchor applies again as soon as the side faces the other node.
 *
 * @param side the side of the node, as the direction leaving it (NORTH = top side)
 * @param fraction the place along the side, from 0 (left or top end) to 1
 */
public record EdgeAnchor(Direction side, double fraction)
{

    /**
     * @param bounds the bounds of the node on the graph
     * @param point where the user dropped the end, on the graph
     * @return the anchor on the side of the bounds nearest to the point, kept off the corners
     */
    public static EdgeAnchor at(java.awt.geom.Rectangle2D bounds, java.awt.geom.Point2D point)
    {
        double x = Math.max(bounds.getMinX(), Math.min(bounds.getMaxX(), point.getX()));
        double y = Math.max(bounds.getMinY(), Math.min(bounds.getMaxY(), point.getY()));
        double toTop = Math.abs(point.getY() - bounds.getMinY()) + Math.abs(point.getX() - x);
        double toBottom = Math.abs(point.getY() - bounds.getMaxY()) + Math.abs(point.getX() - x);
        double toLeft = Math.abs(point.getX() - bounds.getMinX()) + Math.abs(point.getY() - y);
        double toRight = Math.abs(point.getX() - bounds.getMaxX()) + Math.abs(point.getY() - y);
        double closest = Math.min(Math.min(toTop, toBottom), Math.min(toLeft, toRight));
        if (closest == toTop || closest == toBottom)
        {
            return new EdgeAnchor(closest == toTop ? Direction.NORTH : Direction.SOUTH,
                    getFraction(x - bounds.getMinX(), bounds.getWidth()));
        }
        return new EdgeAnchor(closest == toLeft ? Direction.WEST : Direction.EAST, getFraction(y - bounds.getMinY(), bounds.getHeight()));
    }

    /**
     * @param bounds the bounds of the node on the graph, with framework geometry
     * @param point where the user dropped the end, on the graph
     * @return the anchor on the side of the bounds nearest to the point, kept off the corners
     */
    public static EdgeAnchor at(Rectangle bounds, Point point)
    {
        return at(new java.awt.geom.Rectangle2D.Double(bounds.x(), bounds.y(), bounds.width(), bounds.height()),
                new java.awt.geom.Point2D.Double(point.x(), point.y()));
    }

    private static double getFraction(double offset, double length)
    {
        if (length <= 0)
        {
            return 0.5;
        }
        double margin = Math.min(CORNER_MARGIN, length / 2);
        return Math.max(margin, Math.min(length - margin, offset)) / length;
    }

    /**
     * @param text as written by {@link #toText()}
     * @return the anchor, or null if the text can't be read
     */
    public static EdgeAnchor fromText(String text)
    {
        if (text == null || text.length() < 3 || text.charAt(1) != ':')
        {
            return null;
        }
        Direction side = switch (text.charAt(0))
        {
            case 'N' -> Direction.NORTH;
            case 'S' -> Direction.SOUTH;
            case 'E' -> Direction.EAST;
            case 'W' -> Direction.WEST;
            default -> null;
        };
        if (side == null)
        {
            return null;
        }
        try
        {
            double fraction = Double.parseDouble(text.substring(2));
            return fraction >= 0 && fraction <= 1 ? new EdgeAnchor(side, fraction) : null;
        }
        catch (NumberFormatException e)
        {
            return null;
        }
    }

    /**
     * @return the text saved in the file: the side (N, S, E or W) then the fraction, such as "E:0.25"
     */
    public String toText()
    {
        return getSideLetter() + ":" + this.fraction;
    }

    private char getSideLetter()
    {
        if (Direction.NORTH.equals(this.side))
        {
            return 'N';
        }
        if (Direction.SOUTH.equals(this.side))
        {
            return 'S';
        }
        return Direction.EAST.equals(this.side) ? 'E' : 'W';
    }

    /**
     * @param bounds the bounds of the node on the graph
     * @return the anchor on these bounds
     */
    public java.awt.geom.Point2D getPoint(java.awt.geom.Rectangle2D bounds)
    {
        if (isVerticalSide())
        {
            double x = Direction.EAST.equals(this.side) ? bounds.getMaxX() : bounds.getMinX();
            return new java.awt.geom.Point2D.Double(x, bounds.getMinY() + this.fraction * bounds.getHeight());
        }
        double y = Direction.SOUTH.equals(this.side) ? bounds.getMaxY() : bounds.getMinY();
        return new java.awt.geom.Point2D.Double(bounds.getMinX() + this.fraction * bounds.getWidth(), y);
    }

    /**
     * @param bounds the bounds of the node on the graph, with framework geometry
     * @return the anchor on these bounds
     */
    public Point getPoint(Rectangle bounds)
    {
        java.awt.geom.Point2D point = getPoint(new java.awt.geom.Rectangle2D.Double(bounds.x(), bounds.y(), bounds.width(), bounds.height()));
        return new Point(point.getX(), point.getY());
    }

    /**
     * @return true for the left or right side
     */
    public boolean isVerticalSide()
    {
        return Direction.EAST.equals(this.side) || Direction.WEST.equals(this.side);
    }

    /**
     * @return the direction of an edge reaching the node by this side, as IEdge.getDirection gives it
     */
    public Direction getEnteringDirection()
    {
        return new Direction(-this.side.getX(), -this.side.getY());
    }

    /**
     * @param bounds the bounds of the node on the graph
     * @param otherBounds the bounds of the node at the other end of the edge, on the graph
     * @return true if the other node reaches beyond this side, so that the edge can leave by it without going back around the node
     */
    public boolean isFacing(java.awt.geom.Rectangle2D bounds, java.awt.geom.Rectangle2D otherBounds)
    {
        if (Direction.NORTH.equals(this.side))
        {
            return otherBounds.getMinY() <= bounds.getMinY() - FACING_DISTANCE;
        }
        if (Direction.SOUTH.equals(this.side))
        {
            return otherBounds.getMaxY() >= bounds.getMaxY() + FACING_DISTANCE;
        }
        if (Direction.WEST.equals(this.side))
        {
            return otherBounds.getMinX() <= bounds.getMinX() - FACING_DISTANCE;
        }
        return otherBounds.getMaxX() >= bounds.getMaxX() + FACING_DISTANCE;
    }

    /**
     * @param bounds the bounds of the node on the graph, with framework geometry
     * @param otherBounds the bounds of the node at the other end of the edge, with framework geometry
     * @return true if the other node reaches beyond this side
     */
    public boolean isFacing(Rectangle bounds, Rectangle otherBounds)
    {
        return isFacing(new java.awt.geom.Rectangle2D.Double(bounds.x(), bounds.y(), bounds.width(), bounds.height()),
                new java.awt.geom.Rectangle2D.Double(otherBounds.x(), otherBounds.y(), otherBounds.width(), otherBounds.height()));
    }

    /** How far beyond the side the other node must reach (one grid step) */
    private static final double FACING_DISTANCE = 10;

    /** Distance kept to the corners of the side */
    private static final double CORNER_MARGIN = 5;

}
