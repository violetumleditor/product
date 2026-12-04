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
        this.elements = elements;
        this.movedNodes = movedNodes;
        this.reach = reach;
        this.changingEdges = changingEdges;
        this.staticOverlays = staticOverlays;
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

    private final Set<Object> elements;

    private final List<INode> movedNodes;

    private final Rectangle2D reach;

    private final List<IEdge> changingEdges;

    private final List<Rectangle2D> staticOverlays;
}
