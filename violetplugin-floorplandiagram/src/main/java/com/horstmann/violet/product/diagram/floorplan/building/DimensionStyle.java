package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Color;
import java.awt.Graphics2D;

import com.horstmann.violet.framework.util.ScreenDrawing;

/**
 * How a dimension is drawn: as usual, lighter (grey, printed too), or only on the screen (blue, as in drafting software, left out
 * of the images, PDF and printings)
 */
public enum DimensionStyle
{
    NORMAL(PlanDrawing.INK), LIGHT(new Color(0xA3A39D)), SCREEN_ONLY(new Color(0x5B8FD6));

    DimensionStyle(Color color)
    {
        this.color = color;
    }

    /**
     * @return the color of its lines and numbers
     */
    public Color getColor()
    {
        return this.color;
    }

    /**
     * @return true if it is drawn with these graphics (a dimension only for the screen is not printed nor exported)
     */
    public boolean isDrawn(Graphics2D g2)
    {
        return this != SCREEN_ONLY || ScreenDrawing.isOnScreen(g2);
    }

    /**
     * @param style a style, null for the usual one
     * @return the style, never null
     */
    public static DimensionStyle of(DimensionStyle style)
    {
        return style == null ? NORMAL : style;
    }

    private final Color color;
}
