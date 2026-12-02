package com.horstmann.violet.product.diagram.floorplan;

import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

import com.horstmann.violet.framework.plugin.IDiagramPlugin;
import com.horstmann.violet.product.diagram.abstracts.IGraph;

/**
 * Describes the building plan: walls, doors, windows, rooms and furniture, at 50 px per meter
 */
public class FloorPlanDiagramPlugin implements IDiagramPlugin
{

    @Override
    public String getDescription()
    {
        return "Building plan: walls, doors, windows and furniture";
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
        return getResourceBundle().getString("menu.floorplan_diagram.name");
    }

    @Override
    public List<String> getPath()
    {
        return List.of(getResourceBundle().getString("menu.floorplan_diagram.category"));
    }

    /**
     * New kind of diagram: shown as a preview in File &gt; New
     */
    @Override
    public boolean isPreview()
    {
        return true;
    }

    @Override
    public Class<? extends IGraph> getGraphClass()
    {
        return FloorPlanDiagramGraph.class;
    }

    private ResourceBundle getResourceBundle()
    {
        if (this.resourceBundle == null)
        {
            this.resourceBundle = ResourceBundle.getBundle("properties.FloorPlanDiagramGraphStrings", Locale.getDefault());
        }
        return this.resourceBundle;
    }

    private ResourceBundle resourceBundle;

}
