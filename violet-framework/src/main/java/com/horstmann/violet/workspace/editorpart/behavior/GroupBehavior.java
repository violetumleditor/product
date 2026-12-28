/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.editorpart.behavior;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.swing.undo.AbstractUndoableEdit;
import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;

import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.common.ShapeNode;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * The group action of the side bar: groups the selected nodes, or ungroups a selected group, as one undoable edit.
 * <p>
 * An imported shape made of several shapes (a group in Visio, see {@link ShapeNode#split()}) selected alone is ungrouped too: it
 * is replaced by one node per shape, its links going to the shape nearest their end.
 * <p>
 * The nodes of a group (see {@link INode#getGroup()}) are selected together (see the selection handler), hence moved together.
 * A group is flat: grouping nodes of several groups merges them into one. While a group is selected, a dashed violet frame
 * surrounds it.
 * <p>
 * Nothing tells when the selection changes: like the style tools, the action reads it each time the diagram is painted and is
 * told whether it applies only when that changes.
 */
public class GroupBehavior extends AbstractEditorPartBehavior
{

    public GroupBehavior(IEditorPart editorPart, IGraphToolsBar graphToolsBar)
    {
        this.editorPart = editorPart;
        this.graphToolsBar = graphToolsBar;
    }

    /**
     * @return true if the selected nodes are one group, which the action would ungroup
     */
    public boolean isGroupSelected()
    {
        List<INode> nodes = BehaviorUtils.getSelectedNodes(this.editorPart);
        if (nodes.isEmpty())
        {
            return false;
        }
        String group = nodes.get(0).getGroup();
        if (group == null)
        {
            return false;
        }
        for (INode aNode : nodes)
        {
            if (!group.equals(aNode.getGroup()))
            {
                return false;
            }
        }
        return true;
    }

    /**
     * @return true if the selected nodes can be grouped, or ungrouped
     */
    public boolean canGroupOrUngroup()
    {
        return isGroupSelected() || getSplittableShape() != null || BehaviorUtils.getSelectedNodes(this.editorPart).size() >= 2;
    }

    /**
     * @return true if the action would ungroup: a group, or an imported shape made of several shapes, is selected
     */
    public boolean isUngrouping()
    {
        return isGroupSelected() || getSplittableShape() != null;
    }

    /**
     * @return the imported shape made of several shapes selected alone, which the action would split; null if none
     */
    private ShapeNode getSplittableShape()
    {
        List<INode> nodes = BehaviorUtils.getSelectedNodes(this.editorPart);
        if (nodes.size() != 1 || !(nodes.get(0) instanceof ShapeNode))
        {
            return null;
        }
        ShapeNode shape = (ShapeNode) nodes.get(0);
        return shape.getParent() == null && this.editorPart.getGraph().getAllNodes().contains(shape) && shape.isSplittable()
                ? shape
                : null;
    }

    /**
     * Ungroups the selected group, or else groups the selected nodes (two at least), as one undoable edit. They stay selected.
     */
    public void groupOrUngroup()
    {
        if (!canGroupOrUngroup())
        {
            return;
        }
        if (!isGroupSelected() && getSplittableShape() != null)
        {
            split(getSplittableShape());
            return;
        }
        // Null to ungroup
        String newGroup = isGroupSelected() ? null : this.editorPart.getGraph().createGroupName();
        final Map<INode, String> groupsBefore = new HashMap<INode, String>();
        for (INode aNode : BehaviorUtils.getSelectedNodes(this.editorPart))
        {
            groupsBefore.put(aNode, aNode.getGroup());
        }
        setGroup(groupsBefore.keySet(), newGroup);
        this.editorPart.getSwingComponent().repaint();
        BehaviorUtils.recordUndoableEdit(this.editorPart, new AbstractUndoableEdit()
        {
            @Override
            public void undo() throws CannotUndoException
            {
                super.undo();
                for (Map.Entry<INode, String> anEntry : groupsBefore.entrySet())
                {
                    anEntry.getKey().joinGroup(anEntry.getValue());
                }
            }

            @Override
            public void redo() throws CannotRedoException
            {
                super.redo();
                setGroup(groupsBefore.keySet(), newGroup);
            }
        });
    }

    /**
     * Replaces an imported shape made of several shapes by one node per shape, as one undoable edit; they are selected
     */
    private void split(final ShapeNode shape)
    {
        final IGraph graph = this.editorPart.getGraph();
        final List<ShapeNode> parts = shape.split();
        if (parts.isEmpty())
        {
            return;
        }
        final int rank = graph.getRank(shape);
        final Point2D location = shape.getLocation();
        final List<EdgeEnds> links = new ArrayList<EdgeEnds>();
        for (IEdge anEdge : graph.getAllEdges())
        {
            if (anEdge.getStartNode() == shape || anEdge.getEndNode() == shape)
            {
                links.add(new EdgeEnds(anEdge, shape, parts));
            }
        }
        final Runnable apply = () -> {
            graph.removeNode(shape);
            for (int i = 0; i < parts.size(); i++)
            {
                ShapeNode aPart = parts.get(i);
                Point2D partLocation = aPart.getLocation();
                graph.addNode(aPart, partLocation);
                aPart.setLocation(partLocation);
                graph.changeParent(aPart, null, rank + i);
            }
            for (EdgeEnds aLink : links)
            {
                aLink.connect(graph, false);
            }
            select(parts);
        };
        apply.run();
        BehaviorUtils.recordUndoableEdit(this.editorPart, new AbstractUndoableEdit()
        {
            @Override
            public void undo() throws CannotUndoException
            {
                super.undo();
                graph.removeNode(parts.toArray(new INode[0]));
                graph.addNode(shape, location);
                shape.setLocation(location);
                graph.changeParent(shape, null, rank);
                for (EdgeEnds aLink : links)
                {
                    aLink.connect(graph, true);
                }
                select(List.of(shape));
            }

            @Override
            public void redo() throws CannotRedoException
            {
                super.redo();
                apply.run();
            }
        });
    }

    private void select(List<? extends INode> nodes)
    {
        this.editorPart.getSelectionHandler().clearSelection();
        for (INode aNode : nodes)
        {
            this.editorPart.getSelectionHandler().addSelectedElement(aNode);
        }
        this.editorPart.getSwingComponent().invalidate();
        this.editorPart.getSwingComponent().repaint();
    }

    /**
     * The ends of a link of a split shape, before and after: each end on the shape goes to the part nearest it
     */
    private static final class EdgeEnds
    {
        EdgeEnds(IEdge edge, ShapeNode shape, List<ShapeNode> parts)
        {
            this.edge = edge;
            this.formerStart = edge.getStartNode();
            this.formerEnd = edge.getEndNode();
            this.formerStartLocation = copy(edge.getStartLocation());
            this.formerEndLocation = copy(edge.getEndLocation());
            this.newStart = this.formerStart;
            this.newEnd = this.formerEnd;
            this.newStartLocation = this.formerStartLocation;
            this.newEndLocation = this.formerEndLocation;
            Point2D startOnGraph = edge.getStartLocationOnGraph();
            Point2D endOnGraph = edge.getEndLocationOnGraph();
            // Where the link is drawn touching the shape: it goes to the part it touches
            java.awt.geom.Line2D drawn = edge.getConnectionPoints();
            if (this.formerStart == shape)
            {
                ShapeNode part = nearest(parts, drawn == null ? startOnGraph : drawn.getP1(), this.formerEnd);
                this.newStart = part;
                this.newStartLocation = relative(startOnGraph, part);
            }
            if (this.formerEnd == shape)
            {
                ShapeNode part = nearest(parts, drawn == null ? endOnGraph : drawn.getP2(), this.formerStart);
                this.newEnd = part;
                this.newEndLocation = relative(endOnGraph, part);
            }
        }

        void connect(IGraph graph, boolean isFormer)
        {
            graph.removeEdge(this.edge);
            if (isFormer)
            {
                graph.connect(this.edge, this.formerStart, copy(this.formerStartLocation), this.formerEnd,
                        copy(this.formerEndLocation));
            }
            else
            {
                graph.connect(this.edge, this.newStart, copy(this.newStartLocation), this.newEnd, copy(this.newEndLocation));
            }
        }

        /**
         * @param point where the link ended on the shape, on the graph, or null
         * @param other the node at the other end of the link
         * @return the part nearest the point (the smallest of those it lies on), else the one nearest the other node
         */
        private static ShapeNode nearest(List<ShapeNode> parts, Point2D point, INode other)
        {
            Point2D target = point;
            if (target == null)
            {
                Point2D otherLocation = other.getLocationOnGraph();
                Rectangle2D otherBounds = other.getBounds();
                target = new Point2D.Double(otherLocation.getX() + otherBounds.getWidth() / 2,
                        otherLocation.getY() + otherBounds.getHeight() / 2);
            }
            ShapeNode best = null;
            double bestDistance = Double.MAX_VALUE;
            for (ShapeNode aPart : parts)
            {
                Rectangle2D bounds = aPart.getBounds();
                double dx = Math.max(0, Math.max(bounds.getMinX() - target.getX(), target.getX() - bounds.getMaxX()));
                double dy = Math.max(0, Math.max(bounds.getMinY() - target.getY(), target.getY() - bounds.getMaxY()));
                // Within a pixel: the smallest part wins
                double distance = Math.max(1, dx * dx + dy * dy) + bounds.getWidth() * bounds.getHeight() * 1e-9;
                if (distance < bestDistance)
                {
                    best = aPart;
                    bestDistance = distance;
                }
            }
            return best;
        }

        private static Point2D relative(Point2D onGraph, ShapeNode part)
        {
            if (onGraph == null)
            {
                return null;
            }
            Point2D location = part.getLocation();
            return new Point2D.Double(onGraph.getX() - location.getX(), onGraph.getY() - location.getY());
        }

        private static Point2D copy(Point2D point)
        {
            return point == null ? null : new Point2D.Double(point.getX(), point.getY());
        }

        private final IEdge edge;
        private final INode formerStart;
        private final INode formerEnd;
        private final Point2D formerStartLocation;
        private final Point2D formerEndLocation;
        private INode newStart;
        private INode newEnd;
        private Point2D newStartLocation;
        private Point2D newEndLocation;
    }

    /**
     * @param group the group the nodes join, null for them to leave their groups
     */
    private void setGroup(Collection<INode> nodes, String group)
    {
        for (INode aNode : nodes)
        {
            if (group == null)
            {
                aNode.leaveGroup();
            }
            else
            {
                aNode.joinGroup(group);
            }
        }
    }

    @Override
    public void onPaint(Graphics2D g2)
    {
        drawSelectedGroups(g2);
        boolean canGroup = canGroupOrUngroup();
        boolean isGroupSelected = isUngrouping();
        List<Boolean> state = List.of(canGroup, isGroupSelected);
        if (state.equals(this.lastState))
        {
            return;
        }
        this.lastState = state;
        this.graphToolsBar.setGroupActionState(canGroup, isGroupSelected);
    }

    /**
     * Surrounds each group that has a selected node with a dashed violet frame, the same size on screen at any zoom
     */
    private void drawSelectedGroups(Graphics2D g2)
    {
        IGraph graph = this.editorPart.getGraph();
        Set<String> groups = new HashSet<String>();
        List<INode> firstMembers = new ArrayList<INode>();
        for (INode aNode : BehaviorUtils.getSelectedNodes(this.editorPart))
        {
            if (aNode.getGroup() != null && groups.add(aNode.getGroup()))
            {
                firstMembers.add(aNode);
            }
        }
        if (firstMembers.isEmpty())
        {
            return;
        }
        double zoom = this.editorPart.getZoomFactor();
        Graphics2D frameGraphics = (Graphics2D) g2.create();
        frameGraphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        frameGraphics.setColor(GROUP_FRAME_COLOR);
        Stroke dashes = new BasicStroke((float) (1 / zoom), BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10f,
                new float[] { (float) (5 / zoom), (float) (3 / zoom) }, 0f);
        frameGraphics.setStroke(dashes);
        double gap = GROUP_FRAME_GAP / zoom;
        double arc = GROUP_FRAME_ARC / zoom;
        for (INode aMember : firstMembers)
        {
            Rectangle2D bounds = null;
            for (INode aNode : graph.getGroupMembers(aMember))
            {
                Rectangle2D nodeBounds = getBoundsOnGraph(aNode);
                if (bounds == null)
                {
                    bounds = nodeBounds;
                }
                else
                {
                    bounds.add(nodeBounds);
                }
            }
            frameGraphics.draw(new RoundRectangle2D.Double(bounds.getX() - gap, bounds.getY() - gap, bounds.getWidth() + 2 * gap,
                    bounds.getHeight() + 2 * gap, arc, arc));
        }
        frameGraphics.dispose();
    }

    private Rectangle2D getBoundsOnGraph(INode node)
    {
        Point2D location = node.getLocationOnGraph();
        Rectangle2D bounds = node.getBounds();
        return new Rectangle2D.Double(location.getX(), location.getY(), bounds.getWidth(), bounds.getHeight());
    }

    private static final Color GROUP_FRAME_COLOR = new Color(0.7f, 0.4f, 0.7f);
    /** Room between the nodes of a group and its frame, in pixels on screen */
    private static final double GROUP_FRAME_GAP = 6;
    private static final double GROUP_FRAME_ARC = 10;

    private final IEditorPart editorPart;
    private final IGraphToolsBar graphToolsBar;
    /** Whether the action applied and ungrouped, as told to the side bar last */
    private List<Boolean> lastState;

}
