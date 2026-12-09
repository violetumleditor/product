package com.horstmann.violet.product.diagram.abstracts;

import java.awt.Color;

public interface IColorable
{

    public void setBackgroundColor(Color bgColor);
    
    public Color getBackgroundColor();
    
    public void setBorderColor(Color borderColor);

    public Color getBorderColor();
    
    public void setTextColor(Color textColor);
    
    public Color getTextColor();

    /**
     * Sets the background color with framework color.
     *
     * @param color the background color
     */
    default void setFrameworkBackgroundColor(com.horstmann.violet.framework.graphics.Color color)
    {
        setBackgroundColor(toAwtColor(color));
    }

    /**
     * @return the background color with framework color
     */
    default com.horstmann.violet.framework.graphics.Color getFrameworkBackgroundColor()
    {
        return toFrameworkColor(getBackgroundColor());
    }

    /**
     * Sets the border color with framework color.
     *
     * @param color the border color
     */
    default void setFrameworkBorderColor(com.horstmann.violet.framework.graphics.Color color)
    {
        setBorderColor(toAwtColor(color));
    }

    /**
     * @return the border color with framework color
     */
    default com.horstmann.violet.framework.graphics.Color getFrameworkBorderColor()
    {
        return toFrameworkColor(getBorderColor());
    }

    /**
     * Sets the text color with framework color.
     *
     * @param color the text color
     */
    default void setFrameworkTextColor(com.horstmann.violet.framework.graphics.Color color)
    {
        setTextColor(toAwtColor(color));
    }

    /**
     * @return the text color with framework color
     */
    default com.horstmann.violet.framework.graphics.Color getFrameworkTextColor()
    {
        return toFrameworkColor(getTextColor());
    }

    private static Color toAwtColor(com.horstmann.violet.framework.graphics.Color color)
    {
        return color == null ? null : new Color(color.red(), color.green(), color.blue(), color.alpha());
    }

    private static com.horstmann.violet.framework.graphics.Color toFrameworkColor(Color color)
    {
        return color == null ? null : new com.horstmann.violet.framework.graphics.Color(color.getRed(), color.getGreen(),
                color.getBlue(), color.getAlpha());
    }
    
}
