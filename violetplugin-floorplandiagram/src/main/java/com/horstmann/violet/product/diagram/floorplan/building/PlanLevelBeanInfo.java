package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * Properties of a level in its dialog, in this order
 */
public class PlanLevelBeanInfo extends PlanBeanInfo
{
    public PlanLevelBeanInfo()
    {
        super(PlanLevel.class, "name", null, "ceilingHeight", PlanEditors.CentimeterEditor.class, "technicalSpace",
                PlanEditors.CentimeterEditor.class, "floorThickness",
                PlanEditors.CentimeterEditor.class, "crawlSpace", PlanEditors.CentimeterEditor.class, "attic", PlanEditors.YesNoEditor.class);
    }
}
