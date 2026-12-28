package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * What the dialog shows of parking spaces
 */
public class ParkingNodeBeanInfo extends PlanBeanInfo
{
    public ParkingNodeBeanInfo()
    {
        super(ParkingNode.class, "spaces", PlanEditors.SpaceCountEditor.class, "spaceWidth", PlanEditors.CentimeterEditor.class, "accessible", PlanEditors.YesNoEditor.class);
    }
}
