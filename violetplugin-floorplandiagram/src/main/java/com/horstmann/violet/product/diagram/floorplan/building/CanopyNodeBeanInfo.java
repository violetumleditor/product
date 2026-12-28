package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * Properties of a canopy in its dialog, in this order
 */
public class CanopyNodeBeanInfo extends PlanBeanInfo
{
    public CanopyNodeBeanInfo()
    {
        super(CanopyNode.class, "name", null, "kind", PlanEditors.CanopyKindEditor.class, "width", PlanEditors.CentimeterEditor.class, "depth",
                PlanEditors.CentimeterEditor.class, "height", PlanEditors.CentimeterEditor.class, "posts", PlanEditors.YesNoEditor.class);
    }
}
