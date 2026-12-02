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
        for (IDiagramPlugin aPlugin : this.diagramPlugins)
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


}
