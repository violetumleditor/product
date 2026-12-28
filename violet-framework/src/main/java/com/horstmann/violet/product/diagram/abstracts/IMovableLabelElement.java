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
import java.awt.geom.Rectangle2D;
import java.util.List;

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
    String findLabel(Point2D aPoint);

    /**
     * @param labelName the name of a text of this element
     * @return its bounds on the graph at its automatic place, or null if this text is empty
     */
    Rectangle2D getDefaultLabelBounds(String labelName);

    /**
     * @param labelName the name of a text of this element
     * @return its bounds on the graph, moved by the user if it was, or null if it is empty
     */
    Rectangle2D getLabelBounds(String labelName);

    /**
     * @param labelName the name of a text of this element
     * @return the point of the element this text belongs to
     */
    Point2D getLabelAnchor(String labelName);

    /**
     * @param labelName the name of a text of this element
     * @return the offset from its automatic place, or null if this text is there
     */
    Point2D.Double getLabelOffset(String labelName);

    /**
     * @param labelName the name of a text of this element
     * @param offset the offset from its automatic place, or null to put it back there
     */
    void setLabelOffset(String labelName, Point2D.Double offset);

    /**
     * @param labelName the name of a text of this element
     * @return the name of the bean property holding its offset (for an undoable property edit)
     */
    default String getLabelOffsetPropertyName(String labelName)
    {
        return labelName + "Offset";
    }
}
