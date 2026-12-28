/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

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
