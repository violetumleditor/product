package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * Properties of an opening in its dialog, in this order
 */
public class OpeningNodeBeanInfo extends PlanBeanInfo
{
    public OpeningNodeBeanInfo()
    {
        super(OpeningNode.class, "widthSize", PlanEditors.StandardSizeEditor.class, "heightSize", PlanEditors.StandardSizeEditor.class, "arch", PlanEditors.ArchEditor.class, "archHeight", PlanEditors.CentimeterEditor.class, "triangleHeight", PlanEditors.CentimeterEditor.class, "sill", PlanEditors.CentimeterEditor.class, "leaves", PlanEditors.LeavesEditor.class, "doorLeaves", PlanEditors.DoorLeavesEditor.class, "bayLeaves", PlanEditors.BayLeavesEditor.class, "hand", PlanEditors.HandEditor.class, "outward", PlanEditors.SwingEditor.class, "shutters", PlanEditors.ShuttersEditor.class, "joinery", PlanEditors.JoineryEditor.class, "grille", PlanEditors.YesNoEditor.class, "position", PlanEditors.DistanceEditor.class);
    }
}
