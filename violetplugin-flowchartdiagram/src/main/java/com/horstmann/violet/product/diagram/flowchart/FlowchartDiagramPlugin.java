package com.horstmann.violet.product.diagram.flowchart;

import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

import com.horstmann.violet.framework.plugin.IDiagramPlugin;
import com.horstmann.violet.product.diagram.abstracts.IGraph;

/**
 * Describes the flowchart: steps, decisions and documents of a process, drawn in ASCII in the libraries of this plugin
 */
public class FlowchartDiagramPlugin implements IDiagramPlugin
{

    @Override
    public String getDescription()
    {
        return "Flowchart: steps, decisions and documents of a process";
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
        return getResourceBundle().getString("menu.flowchart_diagram.name");
    }

    @Override
    public List<String> getPath()
    {
        return List.of(getResourceBundle().getString("menu.flowchart_diagram.category"));
    }

    @Override
    public String getFileExtension()
    {
        return getResourceBundle().getString("files.flowchart.extension");
    }

    @Override
    public String getFileExtensionName()
    {
        return getResourceBundle().getString("files.flowchart.name");
    }

    @Override
    public Class<? extends IGraph> getGraphClass()
    {
        return FlowchartDiagramGraph.class;
    }

    private ResourceBundle getResourceBundle()
    {
        if (this.resourceBundle == null)
        {
            this.resourceBundle = ResourceBundle.getBundle("properties.FlowchartDiagramGraphStrings", Locale.getDefault());
        }
        return this.resourceBundle;
    }

    private ResourceBundle resourceBundle;

}
