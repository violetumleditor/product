package com.horstmann.violet.product.diagram.electronic;

import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

import com.horstmann.violet.framework.plugin.IDiagramPlugin;
import com.horstmann.violet.product.diagram.abstracts.IGraph;

/**
 * Describes the electronic schematic: components linked by their pins, drawn in ASCII in the libraries of this plugin
 */
public class ElectronicDiagramPlugin implements IDiagramPlugin
{

    @Override
    public String getDescription()
    {
        return "Electronic schematic: components linked by their pins";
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
        return getResourceBundle().getString("menu.electronic_diagram.name");
    }

    @Override
    public List<String> getPath()
    {
        return List.of(getResourceBundle().getString("menu.electronic_diagram.category"));
    }

    @Override
    public String getFileExtension()
    {
        return getResourceBundle().getString("files.electronic.extension");
    }

    @Override
    public String getFileExtensionName()
    {
        return getResourceBundle().getString("files.electronic.name");
    }

    @Override
    public Class<? extends IGraph> getGraphClass()
    {
        return ElectronicDiagramGraph.class;
    }

    private ResourceBundle getResourceBundle()
    {
        if (this.resourceBundle == null)
        {
            this.resourceBundle = ResourceBundle.getBundle("properties.ElectronicDiagramGraphStrings", Locale.getDefault());
        }
        return this.resourceBundle;
    }

    private ResourceBundle resourceBundle;

}
