/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.plugin;

import java.util.ArrayList;
import java.util.List;

import com.horstmann.violet.framework.injection.bean.ManiocFramework.ManagedBean;

/**
 * Plugin registry
 * 
 * @author Alexandre de Pellegrin
 *
 */
@ManagedBean
public class PluginRegistry
{


    /**
     * Private constructor
     */
    public PluginRegistry()
    {
        // Singleton
    }

    /**
     * Registers a new diagram plugin
     * 
     * @param newDiagramPlugin
     */
    public void register(IDiagramPlugin newDiagramPlugin)
    {
        this.diagramPlugins.add(newDiagramPlugin);
    }
    
    /**
     * Remembers a diagram plugin the application doesn't offer: neither created nor opened here, only recognized
     *
     * @param plugin
     */
    public void registerLeftOut(IDiagramPlugin plugin)
    {
        this.leftOutPlugins.add(plugin);
    }

    /**
     * @return diagram plugin list
     */
    public List<IDiagramPlugin> getDiagramPlugins() {
        return this.diagramPlugins;
    }

    /**
     * @param rootElementName the root element of a diagram file's content, which names its graph class ("classDiagramGraph")
     * @return the plugin of that diagram type, or null if none has this graph class
     */
    public IDiagramPlugin findDiagramPlugin(String rootElementName)
    {
        return find(this.diagramPlugins, rootElementName);
    }

    /**
     * @param rootElementName the root element of a diagram file's content
     * @return the plugin of that diagram type if the application knows it but doesn't offer it, else null
     */
    public IDiagramPlugin findLeftOutPlugin(String rootElementName)
    {
        return find(this.leftOutPlugins, rootElementName);
    }

    private IDiagramPlugin find(List<IDiagramPlugin> plugins, String rootElementName)
    {
        for (IDiagramPlugin aPlugin : plugins)
        {
            String simpleName = aPlugin.getGraphClass().getSimpleName();
            String elementName = Character.toLowerCase(simpleName.charAt(0)) + simpleName.substring(1);
            if (elementName.equals(rootElementName))
            {
                return aPlugin;
            }
        }
        return null;
    }

    /** diagram plugins */
    private List<IDiagramPlugin> diagramPlugins = new ArrayList<IDiagramPlugin>();

    /** Those of the other applications of the family */
    private List<IDiagramPlugin> leftOutPlugins = new ArrayList<IDiagramPlugin>();


}
