package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * What the dialog shows of soakaways
 */
public class SoakawayNodeBeanInfo extends PlanBeanInfo
{
    public SoakawayNodeBeanInfo()
    {
        super(SoakawayNode.class, "count", PlanEditors.SpaceCountEditor.class, "volume", PlanEditors.CubicMeterEditor.class);
    }
}
