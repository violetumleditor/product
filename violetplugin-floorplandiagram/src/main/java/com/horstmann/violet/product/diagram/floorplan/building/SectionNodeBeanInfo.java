package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * Properties of a section in its dialog, in this order
 */
public class SectionNodeBeanInfo extends PlanBeanInfo
{
    public SectionNodeBeanInfo()
    {
        super(SectionNode.class, "floorAboveGround", PlanEditors.AltitudeEditor.class, "ngf",
                PlanEditors.NgfEditor.class);
    }
}
