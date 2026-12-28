package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * Properties of a hole in a floor in its dialog, in this order
 */
public class VoidNodeBeanInfo extends PlanBeanInfo
{
    public VoidNodeBeanInfo()
    {
        super(VoidNode.class, "width", PlanEditors.CentimeterEditor.class, "depth", PlanEditors.CentimeterEditor.class, "openCeiling",
                PlanEditors.YesNoEditor.class);
    }
}
