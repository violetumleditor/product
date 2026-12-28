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
