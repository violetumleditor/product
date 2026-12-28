package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * Properties of a terrace or a balcony in its dialog, in this order
 */
public class PlatformNodeBeanInfo extends PlanBeanInfo
{
    public PlatformNodeBeanInfo()
    {
        super(PlatformNode.class, "name", null, "width", PlanEditors.CentimeterEditor.class, "depth", PlanEditors.CentimeterEditor.class, "guardRail",
                PlanEditors.YesNoEditor.class, "posts", PlanEditors.YesNoEditor.class, "offset", PlanEditors.AltitudeEditor.class);
    }
}
