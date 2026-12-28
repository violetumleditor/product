/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.abstracts;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;

public interface IGraph
{

    /**
     * Gets the node types of a particular graph type.
     * 
     * @return a list of node prototypes
     */
    public abstract List<INode> getNodePrototypes();

    /**
     * @return the classes of the nodes a file may hold though no tool makes them: laid by the graph itself
     */
    default List<Class<? extends INode>> getNodeClassesWithoutTool()
    {
        return List.of();
    }


    /**
     * Gets the edge types of a particular graph type.
     * 
     * @return a list of edge prototypes
     */
    public abstract List<IEdge> getEdgePrototypes();

    /**
     * Gives the categories the side bar groups the prototypes by, for a type of diagram which has many of them. The prototypes
     * left out of every category go to two default ones: elements and links.
     *
     * @return the categories in display order, empty (the default) to only get the two default ones
     */
    public default List<ToolCategory> getToolCategories()
    {
        return List.of();
    }

    /**
     * Gives the kinds of edges that can link two nodes of this graph, as defined by each type of diagram (see
     * {@code AbstractGraph.getConnectionRules()}). The generic edge is only given when no edge specific to the diagram fits, or
     * for an element common to all diagrams (note, free text, image, grouping area). Used by the link handle, which offers these
     * kinds of edges.
     *
     * @param start the start node
     * @param end the end node, maybe the start node itself
     * @return edge prototypes, among {@link #getEdgePrototypes()} and in the same order
     */
    public abstract List<IEdge> getEdgePrototypes(INode start, INode end);

    /**
     * Tells, without changing anything, whether an edge of the same kind as the given one may link both nodes: by the rules of
     * the diagram for its own edges (see {@link #getEdgePrototypes(INode, INode)}), any nodes for a generic edge, never a marker.
     * The links made by the user (a link tool dropped on a node, a moved end) go through it, so that they never break
     * the rules of UML or BPMN. {@link #connect} may still refuse what only a node can tell (a loop on some nodes).
     *
     * @param edge an edge, or a copy of a prototype; it isn't changed
     * @param start the start node
     * @param end the end node, maybe the start node itself
     * @return true if such an edge may go from start to end
     */
    public default boolean isEdgeAllowed(IEdge edge, INode start, INode end)
    {
        return false;
    }

    /**
     * Completes what an edge the user just created means: called by the gestures that create an edge (link tool, link handle,
     * link drawn from a pin, dropped link tool, moved end), once connected and still inside their adding events, so that the
     * whole is one undo step; never by {@link #connect}, which undo, paste and loading call too. Nothing by default; a database
     * diagram adds a foreign key column, or a junction table. What it changes must be nodes or edges added, or the state of
     * nodes implementing {@code IUndoableStateNode}.
     *
     * @param edge the edge just connected
     */
    public default void completeNewEdge(IEdge edge)
    {
    }

    /**
     * Tells, without changing anything, whether an edge of the same kind as the given one may leave this node, whatever node it
     * reaches: a link tool dropped on a node starts a link from it only if so.
     *
     * @param edge an edge, or a copy of a prototype; it isn't changed
     * @param start the start node
     * @return true if at least one rule of the diagram lets such an edge leave this node
     */
    public default boolean canStartEdge(IEdge edge, INode start)
    {
        return false;
    }

    /**
     * @param node a node of this graph
     * @return true (the default) to show, while this node is selected alone, the handle drawing a link from it
     */
    public default boolean isLinkHandleShown(INode node)
    {
        return true;
    }

    /**
     * @return true to move the view by a drag from an empty spot with the selection tool, as on a touch screen; false (the default)
     *         to draw a lasso, which its own tool draws in both cases
     */
    public default boolean isViewMovedByDrag()
    {
        return false;
    }

    /**
     * @param node a node dragged from the tools, refused off the screen: it is only added where it is released
     * @param p where the mouse is
     * @return what it would take if it was released there; null (the default) to show its bounds at the mouse
     */
    public default Shape getDropShape(INode node, Point2D p)
    {
        return null;
    }

    /**
     * @param edge an edge of this graph
     * @return true if the user may move its start or its end to another node (see {@link #isEdgeAllowed}); false for the
     *         edges whose ends make other elements (the messages of a sequence diagram create and size activation bars)
     */
    public default boolean isReconnectable(IEdge edge)
    {
        return true;
    }


    /**
     * Gets ALL the nodes of this graph.
     * 
     * @return an unmodifiable collection of the nodes
     */
    public abstract Collection<INode> getAllNodes();


    /**
     * Gets ALL the edges of this graph.
     * 
     * @return an unmodifiable collection of the edges
     */
    public abstract Collection<IEdge> getAllEdges();


    /**
     * Removes one or more edges from this graph.
     * 
     * @param edgesToRemove
     */
    public abstract void removeEdge(IEdge... edgesToRemove);
    
    /**
     * Removes one or more nodes from this graph.
     * 
     * @param nodesToRemove
     */
    public abstract void removeNode(INode... nodesToRemove);    
    
    /**
     * Adds a node to the graph so that the top left corner of the bounding rectangle is at the given point.
     * This method is called by a decoder when reading a data file.
     * 
     * @param n the node to add
     * @param p the desired location
     */
    public abstract boolean addNode(INode n, Point2D p);

    /**
     * Tells, without changing anything, whether {@link #addNode(INode, Point2D)} would accept this node at this point: as a child
     * of the node found there if it takes children, or on the graph itself. Used to offer only the kinds of nodes that can be added
     * on a spot ("+" button).
     *
     * @param n the node to add, not on the graph
     * @param p the desired location
     * @return true if the node would be added
     */
    public abstract boolean canAddNode(INode n, Point2D p);

    /**
     * @return the room kept above the elements on the drawing area, in pixels
     */
    public default int getTopMargin()
    {
        return DEFAULT_MARGIN;
    }

    /** Room kept around the elements on the drawing area, in pixels */
    public static final int DEFAULT_MARGIN = 40;

    /**
     * Tells which node a node of this graph, dragged alone and dropped at this point, moves into (an activation bar into a lifeline,
     * a class into a package). Side-effect free. By default, a dragged node never changes its parent.
     *
     * @param draggedNode the node being dragged, already on this graph
     * @param p the drop point (graph coordinates)
     * @return the node that takes it as a child (it accepts it, see {@link INode#canAddChild(INode)}, and is neither the node nor
     *         one of its descendants); null (or its current parent) to leave it where it is
     */
    public default INode findNewParentOnDrop(INode draggedNode, Point2D p)
    {
        return null;
    }

    /**
     * Moves a node of this graph into another node, keeping its location relative to its parent. Undoing such a move (see
     * {@link #findNewParentOnDrop}) may put a node back on the graph itself.
     *
     * @param node the node to move
     * @param newParent the node that takes it as a child; null for the graph itself (a top-level node, when undoing)
     * @param rank its rank among its new siblings (bottom to top), clamped; -1 to put it last (on top)
     */
    public default void changeParent(INode node, INode newParent, int rank)
    {
        if (newParent == null)
        {
            throw new UnsupportedOperationException("This graph has no top-level nodes list");
        }
        newParent.addChild(node, rank < 0 ? newParent.getChildren().size() : Math.min(rank, newParent.getChildren().size()));
    }

    /**
     * @param node a node of this graph
     * @return its rank among its siblings: the children of its parent, or the top-level nodes of the graph
     */
    public default int getRank(INode node)
    {
        INode parent = node.getParent();
        return parent == null ? -1 : parent.getChildren().indexOf(node);
    }

    /**
     * @param node a node of this graph
     * @return the nodes of its group (see {@link INode#getGroup()}), itself included; itself alone if it has no group
     */
    public default List<INode> getGroupMembers(INode node)
    {
        String group = node.getGroup();
        if (group == null)
        {
            return List.of(node);
        }
        List<INode> members = new ArrayList<INode>();
        for (INode aNode : getAllNodes())
        {
            if (group.equals(aNode.getGroup()))
            {
                members.add(aNode);
            }
        }
        if (!members.contains(node))
        {
            members.add(node);
        }
        return members;
    }

    /**
     * @return a name for a new group of nodes, unlikely to be the name of another group, even of another graph
     */
    public default String createGroupName()
    {
        return "g" + UUID.randomUUID().toString().substring(0, 8);
    }


    /**
     * Adds an edge to this graph. 
     * 
     * @param e the new edge to add (don't forget to populate it with the following nodes and points!)
     * @param start the start node of the edge
     * @param startLocation the point inside the start node where the edge begins
     * @param end the end node of the edge
     * @param endLocation the point inside the end node where the edge ends
     * @param list a points for edge that supports free path 
     * @return isOK as true if successfully connected
     */
    public abstract boolean connect(IEdge e, INode start, Point2D startLocation, INode end, Point2D endLocation);


    /**
     * Finds a node by its id. This internal method should only be used by network features (for the moment because
     * node ids are still generated automatically)
     * 
     * @param id 
     * @return the found node or null if no one found
     */
    public abstract INode findNode(Id id);


    /**
     * Finds a node containing the given point.
     * 
     * @param p a point
     * @return a node containing p or null if no nodes contain p
     */
    public abstract INode findNode(Point2D p);

    /**
     * Same as {@link #findNode(Point2D)}, leaving out the marker strokes drawn upon the other elements: for what takes a child, a
     * link or a text.
     *
     * @param p a point
     * @return a node containing p or null if no nodes contain p
     */
    public default INode findNodeUnderMarkers(Point2D p)
    {
        return findNode(p);
    }

    /**
     * Finds an adge by its id. This internal method should only be used by network features (for the moment because
     * edge ids are still generated automatically)
     * 
     * @param id
     * @return the found edge or null if no one found
     */
    public abstract IEdge findEdge(Id id);


    /**
     * Finds an edge containing the given point.
     * 
     * @param p a point
     * @return an edge containing p or null if no edges contain p
     */
    public abstract IEdge findEdge(Point2D p);

    /**
     * Draws the graph
     * 
     * @param g2 the graphics context
     */
    public abstract void draw(Graphics2D g2);

    /**
     * Draws only some elements, in the order {@link #draw(Graphics2D)} draws them: while something is dragged, the editor draws
     * the elements that don't change once in an image, then only those that change at each step. Only called when
     * {@link #getChangingElements(java.util.Collection, java.util.Collection)} returned a filter.
     *
     * @param g2 the graphics context
     * @param isDrawn tells which nodes and edges to draw
     */
    public default void draw(Graphics2D g2, java.util.function.Predicate<Object> isDrawn)
    {
        draw(g2);
    }

    /**
     * Tells which elements may change while the given ones are changed by the mouse (moved, resized, their segments, transition
     * points or texts moved), all the others staying exactly as they are, so that they may be drawn once in an image.
     *
     * @param nodes the nodes the user moves or resizes
     * @param edges the edges whose path or texts the user moves
     * @return a filter accepting the elements that may change, or null when anything may change (everything is then drawn at
     *         each step)
     */
    public default java.util.function.Predicate<Object> getChangingElements(java.util.Collection<INode> nodes,
            java.util.Collection<IEdge> edges)
    {
        return null;
    }


    /**
     * Gets the smallest rectangle enclosing the graph
     * 
     * @return the bounding rectangle
     */
    public abstract Rectangle2D getClipBounds();
    
    
    /**
     * Sets desired bound
     * 
     * @param newValue
     */
    public abstract void setBounds(Rectangle2D newValue);
    
    
    /**
     * Returns the corrector used to stick points on the grid
     */
    public IGridSticker getGridSticker();

    /**
     * Sets the corrector used to stick points on the grid
     * 
     * @param newGrid
     */
    public void setGridSticker(IGridSticker newCorrector);
    
    
}