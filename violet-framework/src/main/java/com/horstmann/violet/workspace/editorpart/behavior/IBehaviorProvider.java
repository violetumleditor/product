package com.horstmann.violet.workspace.editorpart.behavior;

import java.util.List;

import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBar;

/**
 * A graph whose diagram has gestures of its own, beyond those common to all the diagrams: the workspace adds its
 * behaviors right after the line tool's ({@link DrawLineBehavior}), so they come before the "+", the selection, the addition of a
 * node by a click and the drag of the selection, and may consume the gestures of their own tools.
 */
public interface IBehaviorProvider
{
    /**
     * @param editorPart the editor of a diagram of this graph
     * @param graphToolsBar its tool bar
     * @return the behaviors of this diagram, in the order they are called
     */
    List<IEditorPartBehavior> createBehaviors(IEditorPart editorPart, IGraphToolsBar graphToolsBar);
}
