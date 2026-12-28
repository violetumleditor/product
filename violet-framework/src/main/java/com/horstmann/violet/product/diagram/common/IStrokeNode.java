/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.common;

import java.awt.geom.Point2D;

import com.horstmann.violet.product.diagram.abstracts.node.INode;

/**
 * A node drawn as a stroke upon the diagram (marker, line): always attached to the graph, drawn upon all other elements, found
 * first by {@code findNode} but only along its stroke, never a parent and never linked.
 */
public interface IStrokeNode extends INode
{
    /**
     * @param p a point on the graph
     * @return true if the point lies on the stroke itself
     */
    boolean isOnStroke(Point2D p);
}
