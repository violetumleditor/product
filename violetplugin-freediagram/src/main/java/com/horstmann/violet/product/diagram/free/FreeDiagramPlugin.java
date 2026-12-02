package com.horstmann.violet.product.diagram.free;

import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

import com.horstmann.violet.framework.plugin.IDiagramPlugin;
import com.horstmann.violet.product.diagram.abstracts.IGraph;

/**
 * Describes the free diagram: basic shapes drawn in ASCII, right in File &gt; New after UML and BPMN
 */
public class FreeDiagramPlugin implements IDiagramPlugin
{

    @Override
    public String getDescription()
    {
        return "Free diagram of shapes drawn in ASCII";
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
        return getResourceBundle().getString("menu.free_diagram.name");
    }

    @Override
    public List<String> getPath()
    {
        return List.of();
    }

    @Override
    public String getFileExtension()
    {
        return getResourceBundle().getString("files.free.extension");
    }

    @Override
    public String getFileExtensionName()
    {
        return getResourceBundle().getString("files.free.name");
    }

    @Override
    public Class<? extends IGraph> getGraphClass()
    {
        return FreeDiagramGraph.class;
    }

    private ResourceBundle getResourceBundle()
    {
        if (this.resourceBundle == null)
        {
            this.resourceBundle = ResourceBundle.getBundle("properties.FreeDiagramGraphStrings", Locale.getDefault());
        }
        return this.resourceBundle;
    }

    private ResourceBundle resourceBundle;

}
