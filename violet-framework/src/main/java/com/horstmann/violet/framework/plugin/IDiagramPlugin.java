package com.horstmann.violet.framework.plugin;

import java.util.List;

import com.horstmann.violet.product.diagram.abstracts.IGraph;

/**
 * Describes a Violet's plugin embedding a new kind of diagram. File &gt; New lists each diagram by its name, at the end of its path
 * of menus (UML &gt; Static view &gt; Class diagram).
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
     * @return the menus of File &gt; New this diagram lies in, from the outermost (ex : "1.UML", "1.Static view"), each name after an
     *         optional order prefix that sorts it; empty to list the diagram right in File &gt; New
     */
    public abstract List<String> getPath();

    /**
     * @return file extension associated to this graph (ex : .class.violet)
     */
    public abstract String getFileExtension();

    /**
     * @return file extension textual name (ex : Class Diagram Files)
     */
    public abstract String getFileExtensionName();

    /**
     * @return corresponding graph class
     */
    public abstract Class<? extends IGraph> getGraphClass();

}
