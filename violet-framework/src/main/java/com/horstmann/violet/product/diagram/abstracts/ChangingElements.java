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
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;

/**
 * What a gesture may change ({@link IGraph#getChangingElements}), valid only while the moved nodes stay in a reach around the
 * place they had when it was computed (beyond it, other elements may change), and while nothing that changes comes upon a note,
 * a free text or a marker left out (drawn upon the edges, they must stay upon it): else the editor asks the graph again (see
 * EditorPart). Given by a diagram whose edges are routed according to the nodes they pass by, where what may change depends on
 * where the moved nodes are.
 */
public final class ChangingElements implements Predicate<Object>
{

    /**
     * @param elements the elements that may change while the moved nodes stay in reach
     * @param movedNodes the nodes that move during the gesture, or are moved by it
     * @param reach where the moved nodes may go, on the graph; null if they may go anywhere
     */
    public ChangingElements(Set<Object> elements, List<INode> movedNodes, Rectangle2D reach)
    {
        this(elements, movedNodes, reach, List.of(), List.of());
    }

    /**
     * @param elements the elements that may change while the moved nodes stay in reach
     * @param movedNodes the nodes that move during the gesture, or are moved by it
     * @param reach where the moved nodes may go, on the graph; null if they may go anywhere
     * @param changingEdges the edges among the elements
     * @param staticOverlays the bounds of the elements drawn upon the edges (notes, free texts) left out: valid only while no moved
     *            node nor changing edge comes upon them
     */
    public ChangingElements(Set<Object> elements, List<INode> movedNodes, Rectangle2D reach, List<IEdge> changingEdges,
            List<Rectangle2D> staticOverlays)
    {
        this(elements, movedNodes, reach, changingEdges, staticOverlays, List.of());
    }

    /**
     * @param elements the elements that may change while the moved nodes stay in reach
     * @param movedNodes the nodes that move during the gesture, or are moved by it
     * @param reach where the moved nodes may go, on the graph; null if they may go anywhere
     * @param changingEdges the edges among the elements
     * @param staticOverlays the bounds of the elements drawn upon the edges (notes, free texts) left out: valid only while no moved
     *            node nor changing edge comes upon them
     * @param nodesDrawnUpon the bounds of the nodes left out but drawn upon a changing node: valid only while no moved node comes
     *            upon them (it would be drawn upon them)
     */
    public ChangingElements(Set<Object> elements, List<INode> movedNodes, Rectangle2D reach, List<IEdge> changingEdges,
            List<Rectangle2D> staticOverlays, List<Rectangle2D> nodesDrawnUpon)
    {
        this.elements = elements;
        this.movedNodes = movedNodes;
        this.reach = reach;
        this.changingEdges = changingEdges;
        this.staticOverlays = staticOverlays;
        this.nodesDrawnUpon = nodesDrawnUpon;
    }

    @Override
    public boolean test(Object anElement)
    {
        return this.elements.contains(anElement);
    }

    /**
     * @return true while every moved node lies in the reach: the elements told stay the only ones that may change
     */
    public boolean isValid()
    {
        for (INode aNode : this.movedNodes)
        {
            Point2D location = aNode.getLocationOnGraph();
            Rectangle2D bounds = aNode.getBounds();
            Rectangle2D onGraph = new Rectangle2D.Double(location.getX(), location.getY(), bounds.getWidth(), bounds.getHeight());
            if ((this.reach != null && !this.reach.contains(onGraph)) || isUponStaticOverlay(onGraph))
            {
                return false;
            }
            if (!this.nodesDrawnUpon.isEmpty())
            {
                // With the text it draws outside, which may be the moved part (a dragged name)
                Rectangle2D drawn = onGraph;
                Rectangle2D outside = aNode.getOutsideLabelBounds();
                if (outside != null && !outside.isEmpty())
                {
                    drawn = drawn.createUnion(outside);
                }
                for (Rectangle2D aNodeDrawnUpon : this.nodesDrawnUpon)
                {
                    if (aNodeDrawnUpon.intersects(drawn))
                    {
                        return false;
                    }
                }
            }
        }
        if (!this.staticOverlays.isEmpty())
        {
            for (IEdge anEdge : this.changingEdges)
            {
                if (isUponStaticOverlay(anEdge.getBounds()))
                {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * @return true when a moved node comes near the end of the reach (within {@link #RENEWAL_MARGIN}), while this is still
     *         valid: what may change is better asked again now, as what doesn't change is still drawn right and only the
     *         elements of both answers have to be drawn again (else, once beyond the reach, everything is)
     */
    public boolean isRenewalDue()
    {
        if (this.reach == null)
        {
            return false;
        }
        Rectangle2D inner = new Rectangle2D.Double(this.reach.getX() + RENEWAL_MARGIN, this.reach.getY() + RENEWAL_MARGIN,
                this.reach.getWidth() - 2 * RENEWAL_MARGIN, this.reach.getHeight() - 2 * RENEWAL_MARGIN);
        for (INode aNode : this.movedNodes)
        {
            Point2D location = aNode.getLocationOnGraph();
            Rectangle2D bounds = aNode.getBounds();
            if (!inner.contains(new Rectangle2D.Double(location.getX(), location.getY(), bounds.getWidth(), bounds.getHeight())))
            {
                return true;
            }
        }
        return false;
    }

    private boolean isUponStaticOverlay(Rectangle2D bounds)
    {
        for (Rectangle2D anOverlay : this.staticOverlays)
        {
            if (anOverlay.intersects(bounds))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * @return the nodes that move during the gesture, or are moved by it
     */
    public Collection<INode> getMovedNodes()
    {
        return this.movedNodes;
    }

    /** How far the moved nodes may go, on the graph, before what may change is asked again */
    public static final double REACH_MARGIN = 150;

    /** How near the end of the reach a moved node may come before what may change is asked again, see {@link #isRenewalDue()} */
    public static final double RENEWAL_MARGIN = 60;

    private final Set<Object> elements;

    private final List<INode> movedNodes;

    private final Rectangle2D reach;

    private final List<IEdge> changingEdges;

    private final List<Rectangle2D> staticOverlays;

    private final List<Rectangle2D> nodesDrawnUpon;
}
