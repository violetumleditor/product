package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * Properties of a post in its dialog, in this order
 */
public class PostNodeBeanInfo extends PlanBeanInfo
{
    public PostNodeBeanInfo()
    {
        super(PostNode.class, "width", PlanEditors.CentimeterEditor.class, "depth", PlanEditors.CentimeterEditor.class);
    }
}
