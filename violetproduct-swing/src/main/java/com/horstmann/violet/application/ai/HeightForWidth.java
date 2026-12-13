package com.horstmann.violet.application.ai;

import java.awt.Component;

/**
 * A component whose height follows the width it is given (wrapped texts and what holds them), so that the artificial
 * intelligence dialog lays out the same on a desktop and on a phone, where it is a page.
 */
interface HeightForWidth
{
    /**
     * @return the height this component needs at this width
     */
    int getHeightForWidth(int width);

    /**
     * @return the height this component needs at this width: its own answer if it has one, else its preferred height; 0 when
     *         hidden
     */
    static int of(Component component, int width)
    {
        if (!component.isVisible())
        {
            return 0;
        }
        if (component instanceof HeightForWidth heightForWidth)
        {
            return heightForWidth.getHeightForWidth(width);
        }
        return component.getPreferredSize().height;
    }
}
