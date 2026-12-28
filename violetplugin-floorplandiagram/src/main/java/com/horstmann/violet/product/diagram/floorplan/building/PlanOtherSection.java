package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * The section a permit asks for beside the one shown in the panel: along the ridge when that one goes across it, and the other way
 * round. Made for the pages of the document and of the saved file; nothing is laid on it nor saved.
 */
public class PlanOtherSection extends PlanSection
{
    @Override
    public boolean isLengthwise()
    {
        return !getBuilding().getSection().isLengthwise();
    }

    /**
     * What was chosen while the section was cut this way
     */
    @Override
    DimensionStyles getDimensionStyles()
    {
        return getBuilding().getSection().getDimensionStyles();
    }
}
