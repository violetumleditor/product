/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.abstracts.edge;

import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.io.Serializable;

import com.horstmann.violet.product.diagram.abstracts.Direction;
import com.horstmann.violet.product.diagram.abstracts.IIdentifiable;
import com.horstmann.violet.product.diagram.abstracts.ISelectable;
import com.horstmann.violet.product.diagram.abstracts.node.INode;

/**
 * An edge in a graph.
 */
public interface IEdge extends Serializable, Cloneable, IIdentifiable, ISelectable
{

    /**
     * Sets the starting node_old
     * 
     * @param startingNode
     */
    void setStartNode(INode startingNode);

    /**
     * Gets the starting node_old.
     * 
     * @return the starting node_old
     */
    INode getStartNode();

    /**
     * Sets the ending node_old
     * 
     * @param endingNode
     */
    void setEndNode(INode endingNode);

    /**
     * Gets the ending node_old.
     * 
     * @return the ending node_old
     */
    INode getEndNode();

    /**
     * Sets the point from where this edge begins (relative to the starting node_old)
     * 
     * @param startingLocation
     */
    void setStartLocation(Point2D startingLocation);

    /**
     * @return the point from where this end begins location (relative to the starting node_old)
     */
    Point2D getStartLocation();

    /**
     * @return the point from where this end begins location (absolute location on graph)
     */
    Point2D getStartLocationOnGraph();

    /**
     * Sets the point where this node_old ends (relative to the ending node_old)
     * 
     * @param endingLocation
     */
    void setEndLocation(Point2D endingLocation);

    /**
     * @return the point where this node_old ends (relative to the ending node_old)
     */
    Point2D getEndLocation();

    /**
     * @return the point where this node_old ends (absolute location on graph)
     */
    Point2D getEndLocationOnGraph();
    
    /**
     * Sets transition points for edge which supports free path 
     * @param transitionPoints
     */
    void setTransitionPoints(ITransitionPoint[] transitionPoints);
    
    /**
     * @return transition points for edge which supports free path
     */
    ITransitionPoint[] getTransitionPoints();
    
    
    /**
     * Finds a transition point on this edge for the given point.
     * 
     * @param p a point
     * @return a transition point t or null if nothing
     */
    ITransitionPoint findTransitionPoint(Point2D p);
    
    /**
     * Remove transition points
     * 
     * @param iTransitionPoints
     */
    void removeTransitionPoint(ITransitionPoint... iTransitionPoints);
    
    /**
     * @return true if the edge supports free path
     */
    boolean isTransitionPointsSupported();
    
    /**
     * Remove all current transition points
     */
    void clearTransitionPoints();

    /**
     * Gets the points at which this edge is connected to its node.
     * 
     * @return a line joining the two connection points
     */
    Line2D getConnectionPoints();

    /**
     * Tests whether the edge contains a point.
     * 
     * @param aPoint the point to test
     * @return true if this edge contains aPoint
     */
    boolean contains(Point2D aPoint);

    /**
     * Gets the smallest rectangle that bounds this edge. The bounding rectangle contains all labels.
     * 
     * @return the bounding rectangle
     */
    Rectangle2D getBounds();

    /**
     * Gets the bounds of the text drawn at the middle of this edge, so that the editor doesn't cover it (with its edit button).
     *
     * @return the bounds of the middle text on the graph, or null if this edge has no such text or it is empty
     */
    default Rectangle2D getMiddleLabelBounds()
    {
        return null;
    }

    /**
     * Tells whether the tool bar icon of this edge goes from right to left instead of left to right (a return message,
     * for instance).
     *
     * @return true to draw the tool bar icon from right to left
     */
    default boolean isToolIconReversed()
    {
        return false;
    }

    /**
     * Tells how far the end of the tool bar icon of this edge goes down, as a share of its length: 0 for a horizontal edge,
     * more for an edge whose bends must show.
     *
     * @return the height of the tool bar icon divided by its length
     */
    default double getToolIconSlope()
    {
        return 0;
    }


    /**
     * Gets edge's direction for this node_old
     * 
     * @return direction or null if this edge is not connected to this node_old
     */
    Direction getDirection(INode node);

    /**
     * Draw the edge.
     * 
     * @param g2 the graphics context
     */
    void draw(Graphics2D g2);

    /**
     * Gets current edge tool tip
     * 
     * @return s
     */
    String getToolTip();

    /**
     * @return a deep copy of this object
     */
    IEdge clone();

}
