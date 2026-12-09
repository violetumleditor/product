package com.horstmann.violet.product.diagram.abstracts.node;

import java.util.List;
import java.util.ArrayList;


import com.horstmann.violet.framework.graphics.Point;

/**
 * A node whose shape has salient points the user moves with a handle (the tip of an arrow, the corner of a parallelogram): while
 * it alone is selected, a round amber handle is drawn on each of them ({@code MoveHandleBehavior}), and dragging one moves that
 * point. One drag is one undoable edit.
 */
public interface IHandleNode extends INode
{
    /**
     * @return the handles, in graph coordinates with framework geometry; empty when the node has none
     */
    List<Point> getFrameworkHandles();

    /**
     * @return the handles, in graph coordinates; empty when the node has none
     */
    default List<java.awt.geom.Point2D> getHandles()
    {
        List<java.awt.geom.Point2D> handles = new ArrayList<java.awt.geom.Point2D>();
        for (Point handle : getFrameworkHandles())
        {
            handles.add(new java.awt.geom.Point2D.Double(handle.x(), handle.y()));
        }
        return handles;
    }

    /**
     * Moves a handle toward a point; the node keeps it within its own limits
     *
     * @param index of the handle, as in {@link #getHandles()}
     * @param location the wished location, in graph coordinates
     */
    void moveFrameworkHandle(int index, Point location);

    /**
     * Moves a handle toward a framework point; the node keeps it within its own limits
     *
     * @param index of the handle, as in {@link #getHandles()}
     * @param location the wished location, in graph coordinates
     */
    default void moveHandle(int index, java.awt.geom.Point2D location)
    {
        moveFrameworkHandle(index, new Point(location.getX(), location.getY()));
    }

    /**
     * @return the positions of the handles, as saved in the file, so that a move can be undone; null when never moved
     */
    String getHandlePositions();

    /**
     * @param handlePositions positions formerly given by {@link #getHandlePositions()}
     */
    void setHandlePositions(String handlePositions);

    /**
     * @param index of a handle, as in {@link #getHandles()}
     * @return the direction, in degrees clockwise on screen, along which the handle slides (the corner of a parallelogram moved
     *         sideways): it is then drawn as a pill pointing both ways along it; null for a handle moved freely, drawn as a disc
     */
    default Double getHandleSlideDirection(int index)
    {
        return null;
    }
}
