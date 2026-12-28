package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * What the dialog shows of a level of the ground
 */
public class GroundLevelNodeBeanInfo extends PlanBeanInfo
{
    public GroundLevelNodeBeanInfo()
    {
        super(GroundLevelNode.class, "height", PlanEditors.AltitudeEditor.class);
    }
}
