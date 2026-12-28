/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.editorpart.behavior;

/**
 * A behavior keeping a selection of its own beside the one of the editor: what a diagram shows without being one of its elements at
 * this place (an element of the plans seen on a section)
 */
public interface IOwnSelectionBehavior
{
    /**
     * Removes what is selected there, asked by the Delete menu and the delete button before the selection of the editor
     *
     * @return false if nothing is selected there
     */
    boolean removeOwnSelection();
}
