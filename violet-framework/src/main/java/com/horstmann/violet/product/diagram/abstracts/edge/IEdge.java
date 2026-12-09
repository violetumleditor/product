/*
 Violet - A program for editing UML diagrams.

 Copyright (C) 2007 Cay S. Horstmann (http://horstmann.com)
 Alexandre de Pellegrin (http://alexdp.free.fr);

 This program is free software; you can redistribute it and/or modify
 it under the terms of the GNU General Public License as published by
 the Free Software Foundation; either version 2 of the License, or
 (at your option) any later version.

 This program is distributed in the hope that it will be useful,
 but WITHOUT ANY WARRANTY; without even the implied warranty of
 MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 GNU General Public License for more details.

 You should have received a copy of the GNU General Public License
 along with this program; if not, write to the Free Software
 Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA  02111-1307  USA
 */

package com.horstmann.violet.product.diagram.abstracts.edge;

import java.io.Serializable;

import com.horstmann.violet.framework.graphics.Point;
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
    void setStartLocation(java.awt.geom.Point2D startingLocation);

    /**
     * @return the point from where this end begins location (relative to the starting node_old)
     */
    java.awt.geom.Point2D getStartLocation();

    /**
     * @return the point from where this end begins location (absolute location on graph)
     */
    java.awt.geom.Point2D getStartLocationOnGraph();

    /**
     * @return the point from where this end begins location (absolute location on graph), with framework geometry
     */
    default Point getStartLocationOnGraphPoint()
    {
        java.awt.geom.Point2D location = getStartLocationOnGraph();
        return new Point(location.getX(), location.getY());
    }

    /**
     * Sets the point where this node_old ends (relative to the ending node_old)
     * 
     * @param endingLocation
     */
    void setEndLocation(java.awt.geom.Point2D endingLocation);

    /**
     * @return the point where this node_old ends (relative to the ending node_old)
     */
    java.awt.geom.Point2D getEndLocation();

    /**
     * @return the point where this node_old ends (absolute location on graph)
     */
    java.awt.geom.Point2D getEndLocationOnGraph();

    /**
     * @return the point where this end ends location (absolute location on graph), with framework geometry
     */
    default Point getEndLocationOnGraphPoint()
    {
        java.awt.geom.Point2D location = getEndLocationOnGraph();
        return new Point(location.getX(), location.getY());
    }
    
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
    ITransitionPoint findTransitionPoint(java.awt.geom.Point2D p);
    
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
    java.awt.geom.Line2D getConnectionPoints();

    /**
     * Gets the start connection point with framework geometry.
     *
     * @return the start connection point
     */
    default Point getStartConnectionPoint()
    {
        java.awt.geom.Point2D point = getConnectionPoints().getP1();
        return new Point(point.getX(), point.getY());
    }

    /**
     * Gets the end connection point with framework geometry.
     *
     * @return the end connection point
     */
    default Point getEndConnectionPoint()
    {
        java.awt.geom.Point2D point = getConnectionPoints().getP2();
        return new Point(point.getX(), point.getY());
    }

    /**
     * Tests whether the edge contains a point.
     * 
     * @param aPoint the point to test
     * @return true if this edge contains aPoint
     */
    boolean contains(java.awt.geom.Point2D aPoint);

    /**
     * Gets the smallest rectangle that bounds this edge. The bounding rectangle contains all labels.
     * 
     * @return the bounding rectangle
     */
    java.awt.geom.Rectangle2D getBounds();

    /**
     * Gets the bounds of the text drawn at the middle of this edge, so that the editor doesn't cover it (with its edit button).
     *
     * @return the bounds of the middle text on the graph, or null if this edge has no such text or it is empty
     */
    default java.awt.geom.Rectangle2D getMiddleLabelBounds()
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
    void draw(java.awt.Graphics2D g2);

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
