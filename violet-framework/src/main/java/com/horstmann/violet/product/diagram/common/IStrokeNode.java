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
