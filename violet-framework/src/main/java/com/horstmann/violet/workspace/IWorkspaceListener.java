/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace;

import com.horstmann.violet.framework.file.IFile;

/**
 * Interface that represents a listener to the diagram workspace. For exemple, allow Eclipse Plugin to detect Graph panel events
 * 
 * @author Alexandre de Pellegrin
 * 
 */
public interface IWorkspaceListener
{

    /**
     * Graph Panel is informed that a file needs to be opened
     * 
     * @param file
     */
    public void mustOpenfile(IFile file);

    /**
     * Graph Panel contains a graph that can be saved
     */
    public void graphCouldBeSaved();

    /**
     * Graph Panel contains a graph that has been saved
     */
    public void graphSaved();

    /**
     * Indicates that graph title has been updated
     * @param newTitle
     */
    public void titleChanged(String newTitle);

}
