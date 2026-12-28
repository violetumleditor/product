package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * The kinds of joinery laid in a wall, with the standard sizes of the French market (cm): the dialog offers them, the first
 * default being chosen, and any other width typed
 */
public enum OpeningKind
{
    WINDOW(new int[] { 40, 50, 60, 80, 100, 120, 140, 160, 180, 210, 240 }, new int[] { 45, 60, 75, 95, 115, 125, 135, 145 }, true),
    FRENCH_WINDOW(new int[] { 80, 90, 120, 140, 160, 180, 210, 240 }, new int[] { 205, 215, 225 }, false),
    SLIDING_BAY(new int[] { 180, 210, 240, 300, 360, 400 }, new int[] { 205, 215, 225 }, false),
    ENTRY_DOOR(new int[] { 80, 90, 100 }, new int[] { 205, 215 }, false),
    INTERIOR_DOOR(new int[] { 63, 73, 83, 93 }, new int[] { 204 }, false),
    GARAGE_DOOR(new int[] { 240, 250, 300 }, new int[] { 200, 212, 225 }, false),

    /** An opening in a wall that nothing closes */
    DOORWAY(new int[] { 80, 90, 100, 120, 140, 160, 180, 210, 240, 300 }, new int[] { 205, 215, 225, 250 }, false),

    /** A round window that doesn't open: its width is its diameter */
    PORTHOLE(new int[] { 40, 50, 60, 80, 100 }, new int[] { 40, 50, 60, 80, 100 }, true);

    OpeningKind(int[] standardWidths, int[] standardHeights, boolean hasSill)
    {
        this.standardWidths = standardWidths;
        this.standardHeights = standardHeights;
        this.hasSill = hasSill;
    }

    /**
     * @return the standard widths of the market, in cm, smallest first
     */
    public int[] getStandardWidths()
    {
        return this.standardWidths.clone();
    }

    /**
     * @return the standard heights of the market, in cm, smallest first
     */
    public int[] getStandardHeights()
    {
        return this.standardHeights.clone();
    }

    /**
     * @return true for a window, laid above the floor on its sill; doors, French windows and bays start at the floor
     */
    public boolean hasSill()
    {
        return this.hasSill;
    }

    /**
     * @return true for the kinds whose leaves swing (doors, windows), false for a sliding bay, a garage door, a doorway and a porthole
     */
    public boolean isSwinging()
    {
        return this != SLIDING_BAY && this != GARAGE_DOOR && this != PORTHOLE && this != DOORWAY;
    }

    /**
     * @return true for the kinds shutters may close
     */
    public boolean hasShutters()
    {
        return this == WINDOW || this == FRENCH_WINDOW || this == SLIDING_BAY || this == ENTRY_DOOR;
    }

    /**
     * @return true for the kinds whose head may be an arch
     */
    public boolean hasArch()
    {
        return this != GARAGE_DOOR && this != PORTHOLE;
    }

    private final int[] standardWidths;

    private final int[] standardHeights;

    private final boolean hasSill;
}
