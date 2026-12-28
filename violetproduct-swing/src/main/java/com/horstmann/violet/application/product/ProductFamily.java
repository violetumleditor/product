package com.horstmann.violet.application.product;

import com.horstmann.violet.framework.plugin.IDiagramPlugin;
import com.horstmann.violet.product.diagram.floorplan.FloorPlanDiagramPlugin;

/**
 * The applications of the family, and which one offers a kind of diagram. The applications themselves don't know each other.
 */
public final class ProductFamily
{
    public static final String UML_EDITOR = "Violet UML Editor";

    public static final String HOME_EDITOR = "Violet Home Editor";

    private ProductFamily()
    {
        // Names only
    }

    /**
     * @return the name of the application which creates and opens this kind of diagram
     */
    public static String getProductOffering(IDiagramPlugin plugin)
    {
        return plugin instanceof FloorPlanDiagramPlugin ? HOME_EDITOR : UML_EDITOR;
    }
}
