package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * Properties of a fixed cupboard in its dialog, in this order
 */
public class ClosetNodeBeanInfo extends PlanBeanInfo
{
    public ClosetNodeBeanInfo()
    {
        super(ClosetNode.class, "width", PlanEditors.CentimeterEditor.class, "depth", PlanEditors.CentimeterEditor.class);
    }
}
