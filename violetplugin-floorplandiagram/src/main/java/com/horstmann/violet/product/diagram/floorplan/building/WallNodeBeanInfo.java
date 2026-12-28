package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * Properties of a wall in its dialog, in this order
 */
public class WallNodeBeanInfo extends PlanBeanInfo
{
    public WallNodeBeanInfo()
    {
        super(WallNode.class, "length", PlanEditors.LengthEditor.class, "partition", PlanEditors.PartitionKindEditor.class, "blockThickness", PlanEditors.CentimeterEditor.class, "insulationThickness", PlanEditors.CentimeterEditor.class, "insulationSide", PlanEditors.InsulationSideEditor.class, "height", PlanEditors.CentimeterEditor.class, "cladding", PlanEditors.WallCladdingEditor.class, "dimensions", PlanEditors.YesNoEditor.class, "dimensionStyle", PlanEditors.DimensionStyleEditor.class, "reversed", PlanEditors.YesNoEditor.class);
    }
}
