package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * The kinds of walls, one tool each: an exterior wall is made of blocks and insulation and drawn along its outside face, an
 * interior wall and a partition are drawn along their axis
 */
public enum WallKind
{
    EXTERIOR(20, 12), INTERIOR(20, 0), PARTITION(7, 0);

    WallKind(int defaultBlockThickness, int defaultInsulationThickness)
    {
        this.defaultBlockThickness = defaultBlockThickness;
        this.defaultInsulationThickness = defaultInsulationThickness;
    }

    /**
     * @return the thickness of its blocks (or of the partition), in cm, for a new wall
     */
    public int getDefaultBlockThickness()
    {
        return this.defaultBlockThickness;
    }

    /**
     * @return the thickness of its insulation, in cm, for a new wall (0 without insulation)
     */
    public int getDefaultInsulationThickness()
    {
        return this.defaultInsulationThickness;
    }

    private final int defaultBlockThickness;

    private final int defaultInsulationThickness;
}
