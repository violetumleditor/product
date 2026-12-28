package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * Properties of a piece of furniture in its dialog, in this order
 */
public class FurnitureNodeBeanInfo extends PlanBeanInfo
{
    public FurnitureNodeBeanInfo()
    {
        super(FurnitureNode.class, "tableStyle", PlanEditors.TableStyleEditor.class, "sofaStyle", PlanEditors.SofaStyleEditor.class,
                "storageStyle", PlanEditors.StorageStyleEditor.class, "fireplaceStyle", PlanEditors.FireplaceStyleEditor.class,
                "kitchenStyle", PlanEditors.KitchenStyleEditor.class, "treeStyle", PlanEditors.TreeStyleEditor.class, "width", PlanEditors.CentimeterEditor.class, "depth",
                PlanEditors.CentimeterEditor.class, "seats", PlanEditors.SeatCountEditor.class);
    }
}
