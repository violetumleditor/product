package com.horstmann.violet.product.diagram.abstracts;

import java.util.List;

import com.horstmann.violet.framework.graphics.Point;
import com.horstmann.violet.framework.graphics.Rectangle;

/**
 * An element (edge, or node with a text outside) whose texts can be dragged by the user (MoveLabelBehavior). Each text is named
 * after its property. It keeps its offset from its automatic place, which follows the element; the offset is a property too, named after the text (see
 * {@link #getLabelOffsetPropertyName(String)}), so that a move can be undone.
 */
public interface IMovableLabelElement
{
    /**
     * @return the names of the texts of this element, empty ones included (their bounds are null)
     */
    List<String> getLabelNames();

    /**
     * @param aPoint a point on the graph
     * @return the name of the text of this element a press at the point takes, or null
     */
    String findLabel(java.awt.geom.Point2D aPoint);

    /**
     * @param point a point on the graph, with framework geometry
     * @return the name of the text of this element a press at the point takes, or null
     */
    default String findLabel(Point point)
    {
        return findLabel(new java.awt.geom.Point2D.Double(point.x(), point.y()));
    }

    /**
     * @param labelName the name of a text of this element
     * @return its bounds on the graph at its automatic place, or null if this text is empty
     */
    java.awt.geom.Rectangle2D getDefaultLabelBounds(String labelName);

    /**
     * @param labelName the name of a text of this element
     * @return its default bounds on the graph with framework geometry, or null if this text is empty
     */
    default Rectangle getDefaultFrameworkLabelBounds(String labelName)
    {
        java.awt.geom.Rectangle2D bounds = getDefaultLabelBounds(labelName);
        return bounds == null ? null : new Rectangle(bounds.getX(), bounds.getY(), bounds.getWidth(), bounds.getHeight());
    }

    /**
     * @param labelName the name of a text of this element
     * @return its bounds on the graph, moved by the user if it was, or null if it is empty
     */
    java.awt.geom.Rectangle2D getLabelBounds(String labelName);

    /**
     * @param labelName the name of a text of this element
     * @return its bounds on the graph with framework geometry, or null if this text is empty
     */
    default Rectangle getFrameworkLabelBounds(String labelName)
    {
        java.awt.geom.Rectangle2D bounds = getLabelBounds(labelName);
        return bounds == null ? null : new Rectangle(bounds.getX(), bounds.getY(), bounds.getWidth(), bounds.getHeight());
    }

    /**
     * @param labelName the name of a text of this element
     * @return the point of the element this text belongs to
     */
    java.awt.geom.Point2D getLabelAnchor(String labelName);

    /**
     * @param labelName the name of a text of this element
     * @return the point of the element this text belongs to, with framework geometry
     */
    default Point getFrameworkLabelAnchor(String labelName)
    {
        java.awt.geom.Point2D anchor = getLabelAnchor(labelName);
        return new Point(anchor.getX(), anchor.getY());
    }

    /**
     * @param labelName the name of a text of this element
     * @return the offset from its automatic place, or null if this text is there
     */
    java.awt.geom.Point2D.Double getLabelOffset(String labelName);

    /**
     * @param labelName the name of a text of this element
     * @return the offset from its automatic place with framework geometry, or null if this text is there
     */
    default Point getFrameworkLabelOffset(String labelName)
    {
        java.awt.geom.Point2D.Double offset = getLabelOffset(labelName);
        return offset == null ? null : new Point(offset.getX(), offset.getY());
    }

    /**
     * @param labelName the name of a text of this element
     * @param offset the offset from its automatic place, or null to put it back there
     */
    void setLabelOffset(String labelName, java.awt.geom.Point2D.Double offset);

    /**
     * @param labelName the name of a text of this element
     * @param offset the offset from its automatic place with framework geometry, or null to put it back there
     */
    default void setFrameworkLabelOffset(String labelName, Point offset)
    {
        setLabelOffset(labelName, offset == null ? null : new java.awt.geom.Point2D.Double(offset.x(), offset.y()));
    }

    /**
     * @param labelName the name of a text of this element
     * @return the name of the bean property holding its offset (for an undoable property edit)
     */
    default String getLabelOffsetPropertyName(String labelName)
    {
        return labelName + "Offset";
    }
}
