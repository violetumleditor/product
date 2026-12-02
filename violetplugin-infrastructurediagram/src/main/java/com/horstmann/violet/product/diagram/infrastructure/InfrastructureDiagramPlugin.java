package com.horstmann.violet.product.diagram.infrastructure;

import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

import com.horstmann.violet.framework.plugin.IDiagramPlugin;
import com.horstmann.violet.product.diagram.abstracts.IGraph;

/**
 * Describes the infrastructure diagram: servers, workstations and network equipment, drawn in ASCII in the libraries of this plugin
 */
public class InfrastructureDiagramPlugin implements IDiagramPlugin
{

    @Override
    public String getDescription()
    {
        return "Infrastructure diagram: servers, workstations and network equipment";
    }

    @Override
    public String getProvider()
    {
        return "Alexandre de Pellegrin";
    }

    @Override
    public String getVersion()
    {
        return "1.0.0";
    }

    @Override
    public String getName()
    {
        return getResourceBundle().getString("menu.infrastructure_diagram.name");
    }

    @Override
    public List<String> getPath()
    {
        return List.of(getResourceBundle().getString("menu.infrastructure_diagram.category"));
    }

    @Override
    public String getFileExtension()
    {
        return getResourceBundle().getString("files.infrastructure.extension");
    }

    @Override
    public String getFileExtensionName()
    {
        return getResourceBundle().getString("files.infrastructure.name");
    }

    @Override
    public Class<? extends IGraph> getGraphClass()
    {
        return InfrastructureDiagramGraph.class;
    }

    private ResourceBundle getResourceBundle()
    {
        if (this.resourceBundle == null)
        {
            this.resourceBundle = ResourceBundle.getBundle("properties.InfrastructureDiagramGraphStrings", Locale.getDefault());
        }
        return this.resourceBundle;
    }

    private ResourceBundle resourceBundle;

}
