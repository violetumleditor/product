package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * What the dialog shows of a fence
 */
public class FenceNodeBeanInfo extends PlanBeanInfo
{
    public FenceNodeBeanInfo()
    {
        super(FenceNode.class, "kind", PlanEditors.FenceKindEditor.class, "height", PlanEditors.CentimeterEditor.class, "lowWallHeight",
                PlanEditors.CentimeterEditor.class, "width", PlanEditors.CentimeterEditor.class, "gate", PlanEditors.YesNoEditor.class);
    }
}
