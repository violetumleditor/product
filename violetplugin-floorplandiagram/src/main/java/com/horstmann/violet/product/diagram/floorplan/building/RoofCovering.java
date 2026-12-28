package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Color;
import java.util.Locale;

/**
 * What covers a roof, with the size of what it is made of as it is seen on the slope, in cm: the rows go across the slope, the joints
 * up it
 */
public enum RoofCovering implements SurfacePattern
{
    /** Half round tiles of the south, on low slopes: their channels go up the slope */
    CANAL(new Color(0xEBC3A2), new Color(0xB98260), 38, 20, false, true),

    /** Interlocking tiles, large ones */
    INTERLOCKING(new Color(0xE3B49C), new Color(0xAE7257), 36, 23, false, true),

    /** Small flat tiles, on steep slopes */
    FLAT_TILES(new Color(0xD9A48D), new Color(0xA2674E), 13, 18, true, false),

    SLATE(new Color(0xB4BCC8), new Color(0x7D8797), 13, 22, true, false),

    /** Long sheets joined by their standing seams */
    METAL(new Color(0xC9CDD1), new Color(0x868D94), 0, 50, false, false),

    /** Nothing to see: a flat roof */
    TERRACE(new Color(0xE4E5E3), new Color(0xB9BBB8), 0, 0, false, false);

    RoofCovering(Color color, Color lineColor, double row, double joint, boolean isStaggered, boolean isRound)
    {
        this.color = color;
        this.lineColor = lineColor;
        this.row = row;
        this.joint = joint;
        this.isStaggered = isStaggered;
        this.isRound = isRound;
    }

    @Override
    public String getName()
    {
        return PlanDrawing.getString("plan.choice.covering." + name().toLowerCase(Locale.ROOT));
    }

    @Override
    public Color getColor()
    {
        return this.color;
    }

    @Override
    public Color getLineColor()
    {
        return this.lineColor;
    }

    @Override
    public double getRow()
    {
        return this.row;
    }

    @Override
    public double getJoint()
    {
        return this.joint;
    }

    @Override
    public boolean isStaggered()
    {
        return this.isStaggered;
    }

    @Override
    public boolean isRound()
    {
        return this.isRound;
    }

    private final Color color;

    private final Color lineColor;

    private final double row;

    private final double joint;

    private final boolean isStaggered;

    private final boolean isRound;
}
