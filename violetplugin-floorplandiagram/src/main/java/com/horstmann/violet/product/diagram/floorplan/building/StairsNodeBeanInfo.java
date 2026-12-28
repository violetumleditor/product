package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * Properties of a staircase in its dialog, in this order
 */
public class StairsNodeBeanInfo extends PlanBeanInfo
{
    public StairsNodeBeanInfo()
    {
        super(StairsNode.class, "kind", PlanEditors.StairsKindEditor.class, "turn", PlanEditors.StairsTurnEditor.class, "standardWidth",
                PlanEditors.StandardSizeEditor.class, "stepCount", PlanEditors.StepCountEditor.class, "treadDepth",
                PlanEditors.CentimeterEditor.class, "landing", PlanEditors.YesNoEditor.class, "doorLanding", PlanEditors.YesNoEditor.class,
                "guardRail", PlanEditors.YesNoEditor.class, "rise", PlanEditors.CentimeterEditor.class,
                "dimensions", PlanEditors.YesNoEditor.class);
    }
}
