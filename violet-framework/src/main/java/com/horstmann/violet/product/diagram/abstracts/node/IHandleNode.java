/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.abstracts.node;

import java.util.List;

import java.awt.geom.Point2D;

/**
 * A node whose shape has salient points the user moves with a handle (the tip of an arrow, the corner of a parallelogram): while
 * it alone is selected, a round amber handle is drawn on each of them ({@code MoveHandleBehavior}), and dragging one moves that
 * point. One drag is one undoable edit.
 */
public interface IHandleNode extends INode
{
    /**
     * @return the handles, in graph coordinates; empty when the node has none
     */
    List<Point2D> getHandles();

    /**
     * Moves a handle toward a point; the node keeps it within its own limits
     *
     * @param index of the handle, as in {@link #getHandles()}
     * @param location the wished location, in graph coordinates
     */
    void moveHandle(int index, Point2D location);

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
