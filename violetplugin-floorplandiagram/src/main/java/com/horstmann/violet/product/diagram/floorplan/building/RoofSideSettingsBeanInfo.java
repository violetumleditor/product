package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * Properties of a side of a roof in its dialog, in this order
 */
public class RoofSideSettingsBeanInfo extends PlanBeanInfo
{
    public RoofSideSettingsBeanInfo()
    {
        super(RoofSideSettings.class, "sloping", PlanEditors.SideKindEditor.class, "pitch", PlanEditors.PitchEditor.class, "overhang",
                PlanEditors.CentimeterEditor.class, "startChoice", PlanEditors.RoofChoiceEditor.class);
    }
}
