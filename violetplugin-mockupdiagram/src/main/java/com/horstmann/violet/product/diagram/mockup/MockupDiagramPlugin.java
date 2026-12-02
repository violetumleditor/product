package com.horstmann.violet.product.diagram.mockup;

import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

import com.horstmann.violet.framework.plugin.IDiagramPlugin;
import com.horstmann.violet.product.diagram.abstracts.IGraph;

/**
 * Describes the screen mockup: wireframe windows and controls, drawn in ASCII in the libraries of this plugin
 */
public class MockupDiagramPlugin implements IDiagramPlugin
{

    @Override
    public String getDescription()
    {
        return "Screen mockup: wireframe windows and controls";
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
        return getResourceBundle().getString("menu.mockup_diagram.name");
    }

    @Override
    public List<String> getPath()
    {
        return List.of(getResourceBundle().getString("menu.mockup_diagram.category"));
    }

    @Override
    public String getFileExtension()
    {
        return getResourceBundle().getString("files.mockup.extension");
    }

    @Override
    public String getFileExtensionName()
    {
        return getResourceBundle().getString("files.mockup.name");
    }

    @Override
    public Class<? extends IGraph> getGraphClass()
    {
        return MockupDiagramGraph.class;
    }

    private ResourceBundle getResourceBundle()
    {
        if (this.resourceBundle == null)
        {
            this.resourceBundle = ResourceBundle.getBundle("properties.MockupDiagramGraphStrings", Locale.getDefault());
        }
        return this.resourceBundle;
    }

    private ResourceBundle resourceBundle;

}
