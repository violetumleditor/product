package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * What the dialog shows of a compass
 */
public class CompassNodeBeanInfo extends PlanBeanInfo
{
    public CompassNodeBeanInfo()
    {
        super(CompassNode.class, "north", PlanEditors.DegreesEditor.class);
    }
}
