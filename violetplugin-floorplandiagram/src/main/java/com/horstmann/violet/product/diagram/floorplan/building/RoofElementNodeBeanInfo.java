package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * Properties of what is laid on a roof in its dialog, in this order
 */
public class RoofElementNodeBeanInfo extends PlanBeanInfo
{
    public RoofElementNodeBeanInfo()
    {
        super(RoofElementNode.class, "form", PlanEditors.DormerKindEditor.class, "standardWidth", PlanEditors.StandardSizeEditor.class,
                "standardHeight", PlanEditors.StandardSizeEditor.class, "pitch", PlanEditors.PitchEditor.class, "windowCount", PlanEditors.WindowCountEditor.class, "above",
                PlanEditors.CentimeterEditor.class, "dimensions", PlanEditors.YesNoEditor.class);
    }
}
