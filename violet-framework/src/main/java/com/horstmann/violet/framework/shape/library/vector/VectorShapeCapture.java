/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.shape.library.vector;

import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;

/**
 * Turns elements of a diagram into a vector shape of a custom library (elements added by the button of its section): what
 * they draw is recorded as figures (see {@link VectorShape}), as the diagram draws them, then written as the block of a shape
 * of a library file ("vector: yes", no text zone: their texts are part of the drawing). When several elements are taken, each one
 * is a part of the shape, which the side bar's "Ungroup" splits again.
 */
public class VectorShapeCapture
{
    /** Grid of the size of the shape */
    private static final double GRID = 10;

    /**
     * The shape made of elements
     *
     * @param block the lines of its block in a library file, after its "=== name ===" line
     * @param suggestedName a name for it: the main text of a single element, else null
     */
    public record Result(String block, String suggestedName)
    {
    }

    /**
     * @param graph the diagram of the elements
     */
    public VectorShapeCapture(IGraph graph)
    {
        this.graph = graph;
    }

    /**
     * @param nodes the nodes taken (their children and the content of a grouping area go with them as drawn)
     * @param edges the edges taken; the edges between the nodes taken are added
     * @return the shape they draw, null if they draw nothing
     */
    public Result capture(Collection<INode> nodes, Collection<IEdge> edges)
    {
        Set<INode> nodeSet = Collections.newSetFromMap(new IdentityHashMap<INode, Boolean>());
        nodeSet.addAll(nodes);
        // Each element taken, without a taken ancestor, is a part; its descendants are drawn for it
        Map<Object, String> parts = new IdentityHashMap<Object, String>();
        List<Object> roots = new ArrayList<Object>();
        for (INode aNode : nodes)
        {
            if (!hasAncestorIn(aNode, nodeSet) && !parts.containsKey(aNode))
            {
                roots.add(aNode);
                parts.put(aNode, null);
            }
        }
        List<IEdge> takenEdges = new ArrayList<IEdge>();
        for (IEdge anEdge : this.graph.getAllEdges())
        {
            boolean isBetweenTakenNodes = isTaken(anEdge.getStartNode(), nodeSet) && isTaken(anEdge.getEndNode(), nodeSet);
            if (isBetweenTakenNodes || containsByIdentity(edges, anEdge))
            {
                takenEdges.add(anEdge);
                roots.add(anEdge);
            }
        }
        if (roots.isEmpty())
        {
            return null;
        }
        for (int i = 0; i < roots.size(); i++)
        {
            // A single element is one part: "0", so that its figures are not taken for parts of their own
            parts.put(roots.get(i), roots.size() > 1 ? "0." + i : "0");
        }
        VectorRecordingGraphics2D recorder = new VectorRecordingGraphics2D();
        this.graph.draw(recorder, anElement -> {
            if (anElement instanceof INode && isTaken((INode) anElement, nodeSet))
            {
                recorder.setPart(parts.get(getRoot((INode) anElement, nodeSet)));
                return true;
            }
            if (anElement instanceof IEdge && parts.containsKey(anElement))
            {
                recorder.setPart(parts.get(anElement));
                return true;
            }
            return false;
        });
        String block = toBlock(recorder.getFigures());
        if (block == null)
        {
            return null;
        }
        String name = roots.size() == 1 && roots.get(0) instanceof INode ? getMainText((INode) roots.get(0)) : null;
        return new Result(block, name);
    }

    /**
     * @return the block of the shape of these figures, null if they draw nothing
     */
    private String toBlock(List<VectorRecordingGraphics2D.RecordedFigure> figures)
    {
        Rectangle2D bounds = null;
        for (VectorRecordingGraphics2D.RecordedFigure aFigure : figures)
        {
            Rectangle2D figureBounds = aFigure.path().getBounds2D();
            bounds = bounds == null ? figureBounds : bounds.createUnion(figureBounds);
        }
        if (bounds == null || bounds.getWidth() <= 1e-6 && bounds.getHeight() <= 1e-6)
        {
            return null;
        }
        // A drawing of a single horizontal or vertical line still gets a little room across it
        double minExtent = Math.max(1, Math.max(bounds.getWidth(), bounds.getHeight()) * 0.1);
        if (bounds.getWidth() < minExtent)
        {
            bounds = new Rectangle2D.Double(bounds.getCenterX() - minExtent / 2, bounds.getY(), minExtent, bounds.getHeight());
        }
        if (bounds.getHeight() < minExtent)
        {
            bounds = new Rectangle2D.Double(bounds.getX(), bounds.getCenterY() - minExtent / 2, bounds.getWidth(), minExtent);
        }
        double width = bounds.getWidth();
        double height = bounds.getHeight();
        AffineTransform toFractions = new AffineTransform(1 / width, 0, 0, 1 / height, -bounds.getX() / width,
                -bounds.getY() / height);
        VectorShapeWriter writer = new VectorShapeWriter();
        StringBuilder block = new StringBuilder();
        block.append("size: ").append(writer.formatNumber(Math.max(GRID, Math.round(width)), 0)).append(" x ")
                .append(writer.formatNumber(Math.max(GRID, Math.round(height)), 0)).append('\n');
        block.append("vector: yes\n");
        // Its texts are part of the drawing
        block.append("text: none\n");
        for (VectorRecordingGraphics2D.RecordedFigure aFigure : figures)
        {
            Path2D path = new Path2D.Double(aFigure.path(), toFractions);
            double weight = Math.max(0.25, Math.min(10, aFigure.weight()));
            block.append(writer.formatFigure(path, aFigure.fill(), aFigure.line(), weight, aFigure.dashed(), null, aFigure.png(),
                    aFigure.part(), 5)).append('\n');
        }
        return block.toString();
    }

    private boolean hasAncestorIn(INode node, Set<INode> nodes)
    {
        for (INode aParent = node.getParent(); aParent != null; aParent = aParent.getParent())
        {
            if (nodes.contains(aParent))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * @return true if the node or one of its ancestors is taken
     */
    private boolean isTaken(INode node, Set<INode> nodes)
    {
        return node != null && (nodes.contains(node) || hasAncestorIn(node, nodes));
    }

    /**
     * @return the outermost taken node among the node and its ancestors
     */
    private INode getRoot(INode node, Set<INode> nodes)
    {
        INode root = node;
        for (INode aParent = node.getParent(); aParent != null; aParent = aParent.getParent())
        {
            if (nodes.contains(aParent))
            {
                root = aParent;
            }
        }
        return root;
    }

    private boolean containsByIdentity(Collection<IEdge> edges, IEdge edge)
    {
        for (IEdge anEdge : edges)
        {
            if (anEdge == edge)
            {
                return true;
            }
        }
        return false;
    }

    /**
     * @return the first line of the first text the node declares (the name of a class, the text of a note...), null if empty
     */
    private String getMainText(INode node)
    {
        for (Class<?> c = node.getClass(); c != null && c != Object.class; c = c.getSuperclass())
        {
            for (Field aField : c.getDeclaredFields())
            {
                if (!MultiLineString.class.equals(aField.getType()) || Modifier.isStatic(aField.getModifiers()))
                {
                    continue;
                }
                String fieldName = aField.getName();
                try
                {
                    Method getter = node.getClass().getMethod("get" + Character.toUpperCase(fieldName.charAt(0)) + fieldName.substring(1));
                    Object value = getter.invoke(node);
                    String text = value instanceof MultiLineString ? ((MultiLineString) value).getPlainText() : null;
                    if (text != null && !text.trim().isEmpty())
                    {
                        String firstLine = text.trim().split("\\R", 2)[0].replace("===", "=").trim();
                        return firstLine.length() > 60 ? firstLine.substring(0, 60).trim() : firstLine;
                    }
                }
                catch (ReflectiveOperationException | RuntimeException e)
                {
                    // Not a property: the next one
                }
            }
        }
        return null;
    }

    private final IGraph graph;
}
