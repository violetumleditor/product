package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Color;

/**
 * What a slope of a roof or a wall is covered with, with the size of what it is made of, in cm: rows across it, joints up it
 */
interface SurfacePattern
{
    /**
     * @return what it is, in words
     */
    String getName();

    Color getColor();

    Color getLineColor();

    /**
     * @return how far a row is from the next one, 0 without rows
     */
    double getRow();

    /**
     * @return how far a joint is from the next one, 0 without joints
     */
    double getJoint();

    /**
     * @return true if the joints of a row lie between those of the next one
     */
    boolean isStaggered();

    /**
     * @return true if the lower edges of the rows are arcs
     */
    boolean isRound();

    /**
     * How the tiles are drawn at a scale
     *
     * @param rough how many times larger than the real ones, so that they are seen one by one
     * @param isRound true if their round edges are large enough to be seen
     */
    record Detail(double rough, boolean isRound)
    {
    }

    /**
     * @param scale pixels per cm where it is drawn
     * @return how it is drawn there, null if there is nothing to draw
     */
    default Detail getDetail(double scale)
    {
        double size = getRow() > 0 ? getJoint() > 0 ? Math.min(getRow(), getJoint()) : getRow() : getJoint();
        if (size == 0)
        {
            return null;
        }
        double rough = 1;
        while (size * rough * scale < MIN_PIXELS && rough <= MAX_ROUGH)
        {
            rough *= 2;
        }
        return rough > MAX_ROUGH ? null : new Detail(rough, isRound() && getJoint() * rough * scale > ROUND_PIXELS);
    }

    /** A tile as wide shows its round edge */
    double ROUND_PIXELS = 9;

    double MIN_PIXELS = 4;

    double MAX_ROUGH = 4;
}
