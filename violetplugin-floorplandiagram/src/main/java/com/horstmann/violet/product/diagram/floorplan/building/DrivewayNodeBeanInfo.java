package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * What the dialog shows of a driveway
 */
public class DrivewayNodeBeanInfo extends PlanBeanInfo
{
    public DrivewayNodeBeanInfo()
    {
        super(DrivewayNode.class, "surface", PlanEditors.DrivewaySurfaceEditor.class, "width", PlanEditors.CentimeterEditor.class, "length",
                PlanEditors.CentimeterEditor.class, "startHeight", PlanEditors.AltitudeEditor.class);
    }
}
