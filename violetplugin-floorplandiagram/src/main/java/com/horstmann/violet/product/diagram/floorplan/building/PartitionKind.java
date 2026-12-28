package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * What a partition is made of: a light one between two rooms, a thicker one, or an insulated one between the garage (or any other
 * room that isn't heated) and the rooms one lives in, as the French rules for new houses (RE2020) ask for
 */
public enum PartitionKind
{
    SIMPLE(7), THICK(10), INSULATED(14);

    PartitionKind(int thickness)
    {
        this.thickness = thickness;
    }

    /**
     * @return its usual thickness, in cm
     */
    public int getThickness()
    {
        return this.thickness;
    }

    private final int thickness;
}
