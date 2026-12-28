package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Color;
import java.util.Locale;

/**
 * What the outside of a wall is covered with
 */
public enum WallCladding
{
    RENDER(new Color(0xF7F3EA), new Color(0xF7F3EA), 0, 0, false),

    DARK_RENDER(new Color(0xA9A8A4), new Color(0xA9A8A4), 0, 0, false),

    /** Upright boards */
    WOOD(new Color(0xD9B68C), new Color(0xA98055), 0, 14, false),

    BRICK(new Color(0xD29A82), new Color(0xF0DDD2), 7, 22, true),

    STONE(new Color(0xE2D8C4), new Color(0xB5A88E), 20, 38, true),

    /** Dark sheets joined by their standing seams */
    METAL(new Color(0x7C848C), new Color(0x596067), 0, 40, false);

    WallCladding(Color color, Color lineColor, double row, double joint, boolean isStaggered)
    {
        this.pattern = new SurfacePattern()
        {
            @Override
            public String getName()
            {
                return PlanDrawing.getString("plan.choice.cladding." + name().toLowerCase(Locale.ROOT));
            }

            @Override
            public Color getColor()
            {
                return color;
            }

            @Override
            public Color getLineColor()
            {
                return lineColor;
            }

            @Override
            public double getRow()
            {
                return row;
            }

            @Override
            public double getJoint()
            {
                return joint;
            }

            @Override
            public boolean isStaggered()
            {
                return isStaggered;
            }

            @Override
            public boolean isRound()
            {
                return false;
            }
        };
    }

    SurfacePattern getPattern()
    {
        return this.pattern;
    }

    private final SurfacePattern pattern;
}
