package com.horstmann.violet.application.product;

import com.horstmann.violet.framework.plugin.IDiagramPlugin;

/**
 * The applications of the family, and which one offers a kind of diagram. The applications themselves don't know each other.
 */
public final class ProductFamily
{
    public static final String UML_EDITOR = "Violet UML Editor";

    public static final String HOME_EDITOR = "Violet Home Editor";

    /** The graph class of the plans of houses, by its name: this module knows no plugin */
    private static final String HOUSE_PLAN = "FloorPlanDiagramGraph";

    private ProductFamily()
    {
        // Names only
    }

    /**
     * @return the name of the application which creates and opens this kind of diagram
     */
    public static String getProductOffering(IDiagramPlugin plugin)
    {
        return HOUSE_PLAN.equals(plugin.getGraphClass().getSimpleName()) ? HOME_EDITOR : UML_EDITOR;
    }
}
