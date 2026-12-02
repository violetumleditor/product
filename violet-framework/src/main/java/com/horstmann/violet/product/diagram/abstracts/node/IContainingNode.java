package com.horstmann.violet.product.diagram.abstracts.node;

import java.util.List;

/**
 * A node lying in background that carries the nodes it surrounds, without being their parent: the grouping area, the window of a
 * screen mockup. It is drawn before the other nodes (the smallest upon the largest), found under a point only where no other node
 * lies, and dragging or turning it moves the nodes it contains too.
 */
public interface IContainingNode extends INode
{
    /**
     * @return true while this node lies in background and carries what it surrounds (a node may do so only for some shapes)
     */
    default boolean isContaining()
    {
        return true;
    }

    /**
     * @return the top-level nodes lying inside this node, which move with it
     */
    List<INode> getContainedNodes();

    /**
     * @return the surface of this node, to draw the smallest containing nodes upon the largest ones
     */
    double getArea();

    /**
     * @param node any node
     * @return true if it is a containing node lying in background now
     */
    static boolean isContaining(INode node)
    {
        return node instanceof IContainingNode && ((IContainingNode) node).isContaining();
    }
}
