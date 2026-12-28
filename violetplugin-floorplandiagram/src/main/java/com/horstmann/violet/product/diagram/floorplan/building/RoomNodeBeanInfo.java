package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * Properties of a room in its dialog, in this order
 */
public class RoomNodeBeanInfo extends PlanBeanInfo
{
    public RoomNodeBeanInfo()
    {
        super(RoomNode.class, "name", null, "floorOffset", PlanEditors.AltitudeEditor.class, "ceilingHeight",
                PlanEditors.CentimeterEditor.class, "crawlSpace", PlanEditors.CentimeterEditor.class, "garage", PlanEditors.YesNoEditor.class,
                "habitable", PlanEditors.YesNoEditor.class, "dimensions", PlanEditors.YesNoEditor.class);
    }
}
