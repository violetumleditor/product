package com.horstmann.violet.mcpserver;

import java.nio.file.Path;

/**
 * Shows a diagram file to the user: the Violet window, when the server runs inside the editor. Without one (server started
 * alone, from the command line), the tool {@code show_diagram} isn't offered.
 */
public interface IDiagramViewer
{
    /**
     * Opens the diagram in the editor, in place of the one already open from this file if any, and brings the window to the front
     *
     * @param file a {@code .violet.html} file
     * @throws Exception if it can't be shown
     */
    void show(Path file) throws Exception;

    /**
     * @param file a {@code .violet.html} file
     * @return true while the diagram open from this file has changes of the user not saved yet: its auto-save would write them
     *         over a new content of the file
     */
    default boolean isBeingEdited(Path file)
    {
        return false;
    }
}
