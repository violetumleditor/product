/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.plugin;

import java.util.List;

import com.horstmann.violet.product.diagram.abstracts.IGraph;

/**
 * Describes a Violet's plugin embedding a new kind of diagram. File &gt; New lists each diagram by its name, at the end of its path
 * of menus (Software &amp; IT &gt; UML diagram &gt; Class diagram).
 *
 * @author Alexandre de Pellegrin
 *
 */
public interface IDiagramPlugin extends AbstractPlugin
{

    /**
     * @return graph type name, after an optional order prefix that sorts it in its menu (ex : 1.Class Diagram)
     */
    public abstract String getName();

    /**
     * @return the menus of File &gt; New this diagram lies in, from the outermost (ex : "1.Software & IT", "1.UML diagram"), each name after an
     *         optional order prefix that sorts it; empty to list the diagram right in File &gt; New
     */
    public abstract List<String> getPath();

    /**
     * @return true while this kind of diagram is a preview: File &gt; New shows a "Preview" pill after its name
     */
    public default boolean isPreview()
    {
        return false;
    }

    /**
     * @return corresponding graph class. Every diagram file ends with ".violet.html", whatever its type: the type is the graph
     *         class written as the root element of its content (see {@link PluginRegistry#findDiagramPlugin(String)})
     */
    public abstract Class<? extends IGraph> getGraphClass();

}
