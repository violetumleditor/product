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

package com.horstmann.violet.product.diagram.abstracts.node;

import java.io.Serializable;
import java.util.List;

import com.horstmann.violet.framework.graphics.Point;
import com.horstmann.violet.framework.graphics.Rectangle;
import com.horstmann.violet.product.diagram.abstracts.Direction;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.IIdentifiable;
import com.horstmann.violet.product.diagram.abstracts.ISelectable;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;

/**
 * A node in a graph. To be more precise, a node is an graphical entity that represents a class, a sequence, a state or all other
 * type of entities that can or not handle edges.
 * 
 * @author Cay Horstmann
 */
public interface INode extends Serializable, Cloneable, IIdentifiable, ISelectable
{
    
    /**
     * Checks whether to add an edge that originates at this node.
     * 
     * @param e the edge to add
     * @return true if the edge was added
     */
    boolean addConnection(IEdge e);

    /**
     * Notifies this node that an edge is being removed.
     * 
     * @param g the ambient graph
     * @param e the edge to be removed
     */
    void removeConnection(IEdge e);

    /**
     * Adds a node as a child node to this node.
     * 
     * @param n the child node
     * @param p the point at which the node is being added
     * @return true if this node accepts the given node as a child
     */
    boolean addChild(INode n, java.awt.geom.Point2D p);

    /**
     * Tells, without changing anything, whether {@link #addChild(INode, java.awt.geom.Point2D)} would accept this node as a child. Implemented
     * with the same test as {@code addChild}, which calls it.
     *
     * @param n the would-be child node
     * @return true if this node accepts the given node as a child
     */
    boolean canAddChild(INode n);

    /**
     * Adds a child node and fires the graph modification event.
     * @param node the child node to add
     * @param index the position at which to add the child
     * @return true if this node accepts the given node as a child
     */
    boolean addChild(INode node, int index);

    /**
     * Notifies this node that a node is being removed.
     * 
     * @param g the ambient graph
     * @param n the node to be removed
     */
    void removeChild(INode n);

    /**
     * Gets the children of this node.
     * 
     * @return an unmodifiable list of the children
     */
    List<INode> getChildren();

    /**
     * Gets the parent of this node.
     * 
     * @return the parent node, or null if the node has no parent
     */
    INode getParent();

    /**
     * Sets node's parent (for decoder)
     * 
     * @param parentNode p
     */
    void setParent(INode parentNode);

    /**
     * Sets the graph that contains this node.
     * @param g the graph
     */
    void setGraph(IGraph g);

    /**
     * Gets the graph that contains this node, or null if this node is not contained in any graph.
     * @return
     */
    IGraph getGraph();

    /**
     * Translates the node by a given amount
     * 
     * @param dx the amount to translate in the x-direction
     * @param dy the amount to translate in the y-direction
     */
    void translate(double dx, double dy);
    
    /**
     * Tests whether the node contains a point.
     * 
     * @param aPoint the point to test
     * @return true if this node contains aPoint
     */
    boolean contains(java.awt.geom.Point2D aPoint);

    /**
     * Tests whether the node contains a framework point.
     *
     * @param point the point to test
     * @return true if this node contains point
     */
    default boolean contains(Point point)
    {
        return contains(new java.awt.geom.Point2D.Double(point.x(), point.y()));
    }

    /**
     * Gets the bounds of the text this node draws outside its own bounds (the name below an event). This text belongs to the node
     * for the mouse: it is found there (IGraph.findNode), unless another node lies there.
     *
     * @return the bounds on the graph, or null if this node draws no text outside its bounds
     */
    default java.awt.geom.Rectangle2D getOutsideLabelBounds()
    {
        return null;
    }

    /**
     * Get the best connection point to connect this node with another node. This should be a point on the boundary of the shape of
     * this node.
     * 
     * @param d the direction from the center of the bounding rectangle towards the boundary
     * @return the recommended connection point
     */
    java.awt.geom.Point2D getConnectionPoint(IEdge e);

    /**
     * Gets the best connection point to connect this node with another node, with framework geometry.
     *
     * @param e an edge connected to this node
     * @return the recommended connection point
     */
    default Point getConnectionPointOnGraph(IEdge e)
    {
        java.awt.geom.Point2D point = getConnectionPoint(e);
        return new Point(point.getX(), point.getY());
    }

    /**
     * Gets the direction in which an edge must leave its connection point: a pin of an electronic component is only reached along
     * its leg. An automatic path (BentStyle.AUTO) then starts this way.
     *
     * @param e an edge connected to this node
     * @return the direction outwards from this node, or null to let the edge choose (toward its other end)
     */
    default Direction getConnectionDirection(IEdge e)
    {
        return null;
    }

    /**
     * Gets the pins of this node: the only points where its edges attach (electronic components). An edge keeps its pin; it
     * takes the pin it is dropped on (within PIN_HIT_DISTANCE), and its end dragged onto another pin of the node changes it. The
     * link gestures show them.
     *
     * @return the pins on the graph, empty for a node whose edges attach anywhere on its border
     */
    default List<java.awt.geom.Point2D> getConnectionPins()
    {
        return java.util.Collections.emptyList();
    }

    /**
     * Gets the pins of this node, with framework points.
     *
     * @return the pins on the graph, empty for a node whose edges attach anywhere on its border
     */
    default List<Point> getConnectionPinPoints()
    {
        List<Point> points = new java.util.ArrayList<Point>();
        for (java.awt.geom.Point2D pin : getConnectionPins())
        {
            points.add(new Point(pin.getX(), pin.getY()));
        }
        return points;
    }

    /**
     * @return the pin under the point (within PIN_HIT_DISTANCE), the closest one; null if none
     */
    default java.awt.geom.Point2D findPin(java.awt.geom.Point2D point)
    {
        java.awt.geom.Point2D best = null;
        double bestDistance = PIN_HIT_DISTANCE;
        for (java.awt.geom.Point2D aPin : getConnectionPins())
        {
            double distance = aPin.distance(point);
            if (distance <= bestDistance)
            {
                best = aPin;
                bestDistance = distance;
            }
        }
        return best;
    }

    /**
     * @return the pin under the point (within PIN_HIT_DISTANCE), with framework geometry; null if none
     */
    default Point findPin(Point point)
    {
        java.awt.geom.Point2D found = findPin(new java.awt.geom.Point2D.Double(point.x(), point.y()));
        return found == null ? null : new Point(found.getX(), found.getY());
    }

    /**
     * Called by IGraph.connect once the edge links this node: a node with pins puts the end of the edge on the pin it takes (the
     * pin it was dropped on, else the one facing its other end). The end location of the edge is then the only record of its pin,
     * kept by copies and files. Nothing by default.
     *
     * @param e an edge just connected to this node
     */
    default void attachToPin(IEdge e)
    {
        // Edges attach anywhere on the border
    }

    /** A point this close to a pin (graph units) is on it */
    double PIN_HIT_DISTANCE = 10;

    /**
     * Set or change node location
     * @param aPoint
     */
    void setLocation(java.awt.geom.Point2D aPoint);

    /**
     * Sets or changes node location, with framework geometry.
     *
     * @param point the desired location
     */
    default void setLocation(Point point)
    {
        setLocation(new java.awt.geom.Point2D.Double(point.x(), point.y()));
    }

    /**
     * Gets the location of this node on its parent (i.e. relative location)
     * @return the location
     */
    java.awt.geom.Point2D getLocation();

    /**
     * Gets the location of this node on its parent, with framework geometry.
     *
     * @return the relative location
     */
    default Point getLocationPoint()
    {
        java.awt.geom.Point2D location = getLocation();
        return new Point(location.getX(), location.getY());
    }

    /**
     * Gets the location of this node on the whole graph. (i.e. absolute location)
     * @return
     */
    java.awt.geom.Point2D getLocationOnGraph();

    /**
     * Gets the location of this node on the whole graph, with framework geometry.
     *
     * @return the absolute location
     */
    default Point getLocationOnGraphPoint()
    {
        java.awt.geom.Point2D location = getLocationOnGraph();
        return new Point(location.getX(), location.getY());
    }

    /**
     * Get the visual bounding rectangle of the shape of this node
     * 
     * @return the bounding rectangle
     */
    java.awt.geom.Rectangle2D getBounds();

    /**
     * Gets the visual bounding rectangle of this node, with framework geometry.
     *
     * @return the bounds
     */
    default Rectangle getFrameworkBounds()
    {
        java.awt.geom.Rectangle2D bounds = getBounds();
        return new Rectangle(bounds.getX(), bounds.getY(), bounds.getWidth(), bounds.getHeight());
    }

    /**
     * Draw the node.
     * 
     * @param g2 the graphics context
     * @param grid the grid to snap to
     */
    void draw(java.awt.Graphics2D g2);


    /**
        
     * Gets the z-order. Nodes with higher z-order are drawn above those with lower z-order.
     * @return the z-order.
     */
    int getZ();
    
    /**
     * Sets the z-order.
     * @param z the desired z-order.
     */
    void setZ(int z);
    
    
    /**
     * Gets current node tool tip
     * @return
     */
    String getToolTip();

    /**
     * @return the name of the group this node belongs to (nodes of a group are selected and moved together), null if none
     */
    default String getGroup()
    {
        return null;
    }

    /**
     * Not a setter, so that the properties dialog doesn't show the group
     *
     * @param group the name of the group this node joins, null to leave its group
     */
    default void joinGroup(String group)
    {
        // No group by default
    }

    /**
     * Leaves the group of this node, if it has one
     */
    default void leaveGroup()
    {
        joinGroup(null);
    }

    /**
     * @return a deep copy of this object
     */
    INode clone();
}
