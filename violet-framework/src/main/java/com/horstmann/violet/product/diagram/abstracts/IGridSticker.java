package com.horstmann.violet.product.diagram.abstracts;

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
    default java.awt.geom.Point2D snap(java.awt.geom.Point2D p)
    {
        Point snapped = snapPoint(new Point(p.getX(), p.getY()));
        p.setLocation(snapped.x(), snapped.y());
        return p;
    }

    /**
     * Snaps a framework point to the nearest grid point
     *
     * @param point the point to snap
     * @return the snapped point
     */
    Point snapPoint(Point point);

    /**
     * Snaps a rectangle to the nearest grid points
     * 
     * @param r the rectangle to snap. After the call, the coordinates of r are changed so that all of its corners falls on the
     *            grid.
     * @return r (for convenience)
     */
    default java.awt.geom.Rectangle2D snap(java.awt.geom.Rectangle2D r)
    {
        Rectangle snapped = snapRectangle(new Rectangle(r.getX(), r.getY(), r.getWidth(), r.getHeight()));
        r.setFrame(snapped.x(), snapped.y(), snapped.width(), snapped.height());
        return r;
    }

    /**
     * Snaps a framework rectangle to the nearest grid points
     *
     * @param rectangle the rectangle to snap
     * @return the snapped rectangle
     */
    Rectangle snapRectangle(Rectangle rectangle);

    /**
     * Rounds the size of a rectangle as {@link #snap(java.awt.geom.Rectangle2D)} does, but keeps its location: a node placed by a magnet of a
     * drag (DragSelectedBehavior) may lie off the grid, and its bounds must stay where it is.
     *
     * @param r the rectangle, changed by the call
     * @return r (for convenience)
     */
    default java.awt.geom.Rectangle2D snapSize(java.awt.geom.Rectangle2D r)
    {
        java.awt.geom.Rectangle2D size = snap(new java.awt.geom.Rectangle2D.Double(0, 0, r.getWidth(), r.getHeight()));
        r.setFrame(r.getX(), r.getY(), size.getWidth(), size.getHeight());
        return r;
    }

    /**
     * Rounds the size of a framework rectangle as {@link #snapSize(java.awt.geom.Rectangle2D)} does, but keeps its location.
     *
     * @param rectangle the rectangle
     * @return the snapped rectangle
     */
    default Rectangle snapRectangleSize(Rectangle rectangle)
    {
        java.awt.geom.Rectangle2D snapped = snapSize(
                new java.awt.geom.Rectangle2D.Double(rectangle.x(), rectangle.y(), rectangle.width(), rectangle.height()));
        return new Rectangle(snapped.getX(), snapped.getY(), snapped.getWidth(), snapped.getHeight());
    }

}
