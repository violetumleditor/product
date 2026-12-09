package com.horstmann.violet.product.diagram.abstracts.node;

import java.util.ArrayList;
import java.util.List;

import com.horstmann.violet.framework.graphics.Line;
import com.horstmann.violet.framework.graphics.Point;

/**
 * A node split into parts by separators (the lanes of a BPMN pool...) that the user moves by dragging them (see
 * MoveSeparatorBehavior), which changes the size of the parts on both sides of the separator.
 * <p>
 * A separator is a line, horizontal or vertical: a horizontal one moves up and down, a vertical one left and right.
 */
public interface ISplittableNode extends INode
{

    /**
     * @return the separators, in graph coordinates, each a horizontal or vertical line; empty when the node isn't split
     */
    List<Line> getFrameworkSeparators();

    /**
     * @return the separators, in graph coordinates, each a horizontal or vertical line; empty when the node isn't split
     */
    default List<java.awt.geom.Line2D> getSeparators()
    {
        List<java.awt.geom.Line2D> separators = new ArrayList<java.awt.geom.Line2D>();
        for (Line separator : getFrameworkSeparators())
        {
            separators.add(new java.awt.geom.Line2D.Double(separator.start().x(), separator.start().y(), separator.end().x(),
                    separator.end().y()));
        }
        return separators;
    }

    /**
     * Moves a separator toward a point: along the y axis for a horizontal separator, along the x axis for a vertical one. The node
     * may limit the move (a minimum size for the parts...).
     *
     * @param index of the separator, as in {@link #getSeparators()}
     * @param location the wished location, in graph coordinates
     */
    void moveFrameworkSeparator(int index, Point location);

    /**
     * Moves a separator toward a point: along the y axis for a horizontal separator, along the x axis for a vertical one.
     *
     * @param index of the separator, as in {@link #getSeparators()}
     * @param location the wished location, in graph coordinates
     */
    default void moveSeparator(int index, java.awt.geom.Point2D location)
    {
        moveFrameworkSeparator(index, new Point(location.getX(), location.getY()));
    }

    /**
     * @return the positions of the separators, as saved in the file, so that a move can be undone; null when never moved
     */
    String getSeparatorPositions();

    /**
     * @param separatorPositions positions formerly given by {@link #getSeparatorPositions()}
     */
    void setSeparatorPositions(String separatorPositions);

}
