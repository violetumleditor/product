package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * What a fence is made of
 */
public enum FenceKind
{
    LOW_WALL_AND_PANELS, PANELS, WOOD, WALL;

    /**
     * @return true if one sees through it
     */
    boolean isOpenwork()
    {
        return this == LOW_WALL_AND_PANELS || this == PANELS;
    }

    /**
     * @return true for blocks from the ground up, as thick as a wall
     */
    boolean isMasonry()
    {
        return this == LOW_WALL_AND_PANELS || this == WALL;
    }
}
