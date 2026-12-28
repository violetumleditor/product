package com.horstmann.violet.product.diagram.floorplan.building;

import java.util.List;

/**
 * The kinds of furniture and fittings, one tool each: what looks like it (a round table, a corner sofa, a bookcase) is a style of it,
 * chosen in its properties, and what follows from its size (single or double bed, one or two basins) is not even asked
 */
public enum FurnitureKind
{
    TABLE(160, 90, false, FurnitureStyle.RECTANGLE, FurnitureStyle.ROUND),
    SOFA(210, 95, true, FurnitureStyle.STRAIGHT, FurnitureStyle.CORNER_LEFT, FurnitureStyle.CORNER_RIGHT),
    BED(140, 200, true),
    STORAGE(150, 60, true, FurnitureStyle.WARDROBE, FurnitureStyle.CHEST, FurnitureStyle.BOOKCASE),
    DESK(140, 70, true),
    TELEVISION(160, 45, true),
    FIREPLACE(100, 60, true, FurnitureStyle.STOVE, FurnitureStyle.HEARTH),
    KITCHEN(300, 60, true, FurnitureStyle.STRAIGHT, FurnitureStyle.CORNER_LEFT, FurnitureStyle.CORNER_RIGHT, FurnitureStyle.U_SHAPED),
    ISLAND(180, 90, false),
    WASHING_MACHINE(60, 60, true),
    BATHTUB(170, 75, true),
    SHOWER(120, 90, true),
    TOILET(40, 70, true),
    WASHBASIN(80, 50, true),
    CAR(180, 450, false),
    TREE(300, 300, false, FurnitureStyle.DECIDUOUS, FurnitureStyle.CONIFER, FurnitureStyle.SHRUB, FurnitureStyle.HEDGE),
    POOL(800, 400, false);

    FurnitureKind(int width, int depth, boolean isAgainstWalls, FurnitureStyle... styles)
    {
        this.width = width;
        this.depth = depth;
        this.isAgainstWalls = isAgainstWalls;
        this.styles = List.of(styles);
    }

    int getWidth(FurnitureStyle style)
    {
        return style == FurnitureStyle.ROUND || style == FurnitureStyle.SHRUB ? ROUND_TABLE : style == FurnitureStyle.HEDGE ? HEDGE_WIDTH : this.width;
    }

    int getDepth(FurnitureStyle style)
    {
        if (style == FurnitureStyle.ROUND || style == FurnitureStyle.SHRUB)
        {
            return ROUND_TABLE;
        }
        if (style == FurnitureStyle.HEDGE)
        {
            return HEDGE_DEPTH;
        }
        if (this == KITCHEN && style != FurnitureStyle.STRAIGHT)
        {
            return 210;
        }
        if (this == SOFA && style != FurnitureStyle.STRAIGHT)
        {
            return 170;
        }
        return this == STORAGE && style != FurnitureStyle.WARDROBE ? style == FurnitureStyle.CHEST ? 50 : 35 : this.depth;
    }

    /**
     * @return true if its back goes to a wall
     */
    boolean isAgainstWalls()
    {
        return this.isAgainstWalls;
    }

    /**
     * @return its styles, the usual one first; none if it has only one look
     */
    List<FurnitureStyle> getStyles()
    {
        return this.styles;
    }

    /**
     * @return true if chairs stand around it
     */
    boolean isWithSeats()
    {
        return this == TABLE || this == ISLAND;
    }

    /**
     * @return true for what lies outside, on the plot
     */
    boolean isInGarden()
    {
        return this == CAR || this == TREE || this == POOL;
    }

    private static final int ROUND_TABLE = 120;

    private static final int HEDGE_WIDTH = 600;

    private static final int HEDGE_DEPTH = 80;

    private final int width;

    private final int depth;

    private final boolean isAgainstWalls;

    private final List<FurnitureStyle> styles;
}
