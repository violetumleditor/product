package com.horstmann.violet.product.diagram.abstracts;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import com.horstmann.violet.framework.graphics.Point;
import com.horstmann.violet.framework.graphics.Rectangle;

public interface IGridSticker
{
    /**
     * Snaps a point to the nearest grid point
     * 
     * @param p the point to snap. After the call, the coordinates of p are changed so that p falls on the grid.
     * @return the point after modification
     */
    public abstract Point2D snap(Point2D p);

    /**
     * Snaps a framework point to the nearest grid point
     *
     * @param point the point to snap
     * @return the snapped point
     */
    default Point snapPoint(Point point)
    {
        Point2D snapped = snap(new Point2D.Double(point.x(), point.y()));
        return new Point(snapped.getX(), snapped.getY());
    }

    /**
     * Snaps a rectangle to the nearest grid points
     * 
     * @param r the rectangle to snap. After the call, the coordinates of r are changed so that all of its corners falls on the
     *            grid.
     * @return r (for convenience)
     */
    public abstract Rectangle2D snap(Rectangle2D r);

    /**
     * Snaps a framework rectangle to the nearest grid points
     *
     * @param rectangle the rectangle to snap
     * @return the snapped rectangle
     */
    default Rectangle snapRectangle(Rectangle rectangle)
    {
        Rectangle2D snapped = snap(new Rectangle2D.Double(rectangle.x(), rectangle.y(), rectangle.width(), rectangle.height()));
        return new Rectangle(snapped.getX(), snapped.getY(), snapped.getWidth(), snapped.getHeight());
    }

    /**
     * Rounds the size of a rectangle as {@link #snap(Rectangle2D)} does, but keeps its location: a node placed by a magnet of a
     * drag (DragSelectedBehavior) may lie off the grid, and its bounds must stay where it is.
     *
     * @param r the rectangle, changed by the call
     * @return r (for convenience)
     */
    default Rectangle2D snapSize(Rectangle2D r)
    {
        Rectangle2D size = snap(new Rectangle2D.Double(0, 0, r.getWidth(), r.getHeight()));
        r.setFrame(r.getX(), r.getY(), size.getWidth(), size.getHeight());
        return r;
    }

    /**
     * Rounds the size of a framework rectangle as {@link #snapSize(Rectangle2D)} does, but keeps its location.
     *
     * @param rectangle the rectangle
     * @return the snapped rectangle
     */
    default Rectangle snapRectangleSize(Rectangle rectangle)
    {
        Rectangle2D snapped = snapSize(
                new Rectangle2D.Double(rectangle.x(), rectangle.y(), rectangle.width(), rectangle.height()));
        return new Rectangle(snapped.getX(), snapped.getY(), snapped.getWidth(), snapped.getHeight());
    }

}
