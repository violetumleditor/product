package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Graphics2D;
import java.util.List;

/**
 * A sheet of a building, as the elements drawn on it see it: the layout of its walls (computed once while they don't change), the
 * drawing of all its walls at once
 */
public interface IBuildingPlan
{
    /**
     * @return the building this sheet belongs to
     */
    IBuilding getBuilding();

    /**
     * @return the walls, their corners, openings and dimensions, as they are now
     */
    WallLayout getWallLayout();

    /**
     * @return true while the graph is drawn: the first wall drawn then draws them all, the others nothing
     */
    boolean isPaintingWalls();

    /**
     * Draws all the walls, merged at their corners, the first time it is called in a drawing of the graph; nothing afterwards
     */
    void paintWallsOnce(Graphics2D g2);

    /**
     * @return the dimensions drawn inside the rooms, but for the rooms whose label hides them
     */
    List<RoomDimension> getRoomDimensions();
}
