package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * Properties of the table of surfaces in its dialog, in this order
 */
public class SurfaceTableNodeBeanInfo extends PlanBeanInfo
{
    public SurfaceTableNodeBeanInfo()
    {
        super(SurfaceTableNode.class, "lines", SurfaceLinesEditor.class, "totals", PlanEditors.YesNoEditor.class);
    }
}
