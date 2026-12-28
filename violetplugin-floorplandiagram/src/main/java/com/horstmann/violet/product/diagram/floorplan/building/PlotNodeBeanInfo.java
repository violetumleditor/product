package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * What the dialog shows of a plot of land
 */
public class PlotNodeBeanInfo extends PlanBeanInfo
{
    public PlotNodeBeanInfo()
    {
        super(PlotNode.class, "street", null, "width", PlanEditors.CentimeterEditor.class, "depth", PlanEditors.CentimeterEditor.class);
    }
}
