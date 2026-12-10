package com.horstmann.violet.framework.shape;

/**
 * A zone of a shape where a text of its node is written
 *
 * @param name of the zone, its title in the dialog ("name", "value")
 * @param justification of its text, as in MultiLineString (0 left, 1 center, 2 right)
 * @param side where it lies: inside the shape, or outside one of its sides (a name below an icon)
 */
public record ShapeTextZone(String name, int justification, Side side)
{
    /** Where a text zone lies */
    public enum Side
    {
        INSIDE, ABOVE, BELOW, LEFT, RIGHT
    }

    /**
     * @return true if it lies outside the drawing
     */
    public boolean isOutside()
    {
        return this.side != Side.INSIDE;
    }
}
