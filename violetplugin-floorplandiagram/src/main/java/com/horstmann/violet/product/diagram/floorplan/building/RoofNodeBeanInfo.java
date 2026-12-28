package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * Properties of a roof in its dialog, in this order
 */
public class RoofNodeBeanInfo extends PlanBeanInfo
{
    public RoofNodeBeanInfo()
    {
        super(RoofNode.class, "kind", PlanEditors.RoofKindEditor.class, "levelChoice", PlanEditors.RoofChoiceEditor.class, "startChoice",
                PlanEditors.RoofChoiceEditor.class, "pitch", PlanEditors.PitchEditor.class, "breakHeight", PlanEditors.CentimeterEditor.class,
                "upperPitch", PlanEditors.PitchEditor.class, "overhang", PlanEditors.CentimeterEditor.class, "thickness",
                PlanEditors.CentimeterEditor.class, "parapet", PlanEditors.CentimeterEditor.class, "guardRail", PlanEditors.YesNoEditor.class, "posts", PlanEditors.YesNoEditor.class,
                "openCeiling", PlanEditors.YesNoEditor.class,
                "covering", PlanEditors.RoofCoveringEditor.class, "dimensions", PlanEditors.YesNoEditor.class);
    }
}
