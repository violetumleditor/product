package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * Properties of a dimension in its dialog, in this order
 */
public class DimensionNodeBeanInfo extends PlanBeanInfo
{
    public DimensionNodeBeanInfo()
    {
        super(DimensionNode.class, "length", PlanEditors.LengthEditor.class, "offset", PlanEditors.OffsetEditor.class, "style",
                PlanEditors.DimensionStyleEditor.class);
    }
}
