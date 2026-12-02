package com.horstmann.violet.product.diagram.abstracts.node;

/**
 * A node whose state may change as a side effect of adding an element (a table of a database diagram gets a foreign key column
 * when a relationship reaches it, see {@code IGraph.completeNewEdge}). The undo of an addition records the state of such nodes
 * before the addition and puts it back.
 */
public interface IUndoableStateNode
{
    /**
     * @return the state that may change, as a value that never changes itself (a String)
     */
    Object getUndoState();

    /**
     * Puts back a state given by {@link #getUndoState()}
     */
    void setUndoState(Object state);
}
