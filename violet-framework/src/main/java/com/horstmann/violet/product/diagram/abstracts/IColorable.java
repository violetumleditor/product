package com.horstmann.violet.product.diagram.abstracts;

import com.horstmann.violet.framework.graphics.Color;

public interface IColorable
{

    default void setBackgroundColor(java.awt.Color bgColor)
    {
        setFrameworkBackgroundColor(toFrameworkColor(bgColor));
    }

    default java.awt.Color getBackgroundColor()
    {
        return toAwtColor(getFrameworkBackgroundColor());
    }

    default void setBorderColor(java.awt.Color borderColor)
    {
        setFrameworkBorderColor(toFrameworkColor(borderColor));
    }

    default java.awt.Color getBorderColor()
    {
        return toAwtColor(getFrameworkBorderColor());
    }

    default void setTextColor(java.awt.Color textColor)
    {
        setFrameworkTextColor(toFrameworkColor(textColor));
    }

    default java.awt.Color getTextColor()
    {
        return toAwtColor(getFrameworkTextColor());
    }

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

    private static java.awt.Color toAwtColor(com.horstmann.violet.framework.graphics.Color color)
    {
        return color == null ? null : new java.awt.Color(color.red(), color.green(), color.blue(), color.alpha());
    }

    private static com.horstmann.violet.framework.graphics.Color toFrameworkColor(java.awt.Color color)
    {
        return color == null ? null : new com.horstmann.violet.framework.graphics.Color(color.getRed(), color.getGreen(),
                color.getBlue(), color.getAlpha());
    }
    
}
