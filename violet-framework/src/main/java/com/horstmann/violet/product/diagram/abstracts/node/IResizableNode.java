package com.horstmann.violet.product.diagram.abstracts.node;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Node size is automatic. However, by implementing this interface,
 * the user is able to add extra width and extra height to this diagram element.
 * Resize handles are provided at all four corners and four edge midpoints.
 *
 * @author Alexandre de Pellegrin
 */
public interface IResizableNode
{
    static final int RESIZABLE_POINT_SIZE = 20;

    void setPreferredSize(java.awt.geom.Rectangle2D size);

    java.awt.geom.Rectangle2D getPreferredSize();

    java.awt.geom.Rectangle2D getBounds();

    /**
     * Returns a hit-test rectangle for every resize direction.
     * Each entry maps a {@link ResizeDirection} to a {@link Rectangle2D} that
     * represents the draggable anchor zone for that corner or edge.
     *
     * @return ordered map of resize direction → drag-handle bounding box
     */
    default Map<ResizeDirection, java.awt.geom.Rectangle2D> getResizableDragPoints()
    {
        java.awt.geom.Rectangle2D b = getBounds();
        int s = RESIZABLE_POINT_SIZE;
        Map<ResizeDirection, java.awt.geom.Rectangle2D> points = new LinkedHashMap<>();
        points.put(ResizeDirection.NW, makeHandle(b.getMinX(), b.getMinY(), s));
        points.put(ResizeDirection.NE, makeHandle(b.getMaxX(), b.getMinY(), s));
        points.put(ResizeDirection.SW, makeHandle(b.getMinX(), b.getMaxY(), s));
        points.put(ResizeDirection.SE, makeHandle(b.getMaxX(), b.getMaxY(), s));
        // The middles of the sides resize along one axis only (BehaviorUtils.getResizeHandles leaves out those in the way)
        points.put(ResizeDirection.N, makeHandle(b.getCenterX(), b.getMinY(), s));
        points.put(ResizeDirection.E, makeHandle(b.getMaxX(), b.getCenterY(), s));
        points.put(ResizeDirection.S, makeHandle(b.getCenterX(), b.getMaxY(), s));
        points.put(ResizeDirection.W, makeHandle(b.getMinX(), b.getCenterY(), s));
        return points;
    }

    /**
     * @param direction the handle dragged
     * @return true if a resize by this handle keeps the ratio of the node (a circle by its corners), false by default
     */
    default boolean isRatioKept(ResizeDirection direction)
    {
        return false;
    }

    /**
     * @deprecated Use {@link #getResizableDragPoints()} for full eight-direction support.
     */
    @Deprecated
    default java.awt.geom.Rectangle2D getResizableDragPoint()
    {
        return getResizableDragPoints().get(ResizeDirection.SE);
    }

    private static java.awt.geom.Rectangle2D makeHandle(double cx, double cy, int size)
    {
        return new java.awt.geom.Rectangle2D.Double(cx - size / 2.0, cy - size / 2.0, size, size);
    }
}