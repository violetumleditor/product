package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * Properties of a beam in its dialog, in this order
 */
public class BeamNodeBeanInfo extends PlanBeanInfo
{
    public BeamNodeBeanInfo()
    {
        super(BeamNode.class, "length", PlanEditors.LengthEditor.class, "width", PlanEditors.CentimeterEditor.class, "height",
                PlanEditors.CentimeterEditor.class);
    }
}
