/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.theme;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

/**
 * GUI theme. It includes look and feel and colors
 * 
 * @author Alexandre de Pellegrin
 * 
 */
public interface ITheme
{

    /**
     * Method called to apply look and feel theme
     */
    public void activate();
    
    public abstract ThemeInfo getThemeInfo();

    public abstract Color getWhiteColor();

    public abstract Color getBlackColor();

    public abstract Color getGridColor();

    public abstract Color getBackgroundColor();

    public abstract Font getWelcomeBigFont();

    public abstract Font getWelcomeSmallFont();

    public abstract Color getWelcomeBackgroundStartColor();

    public abstract Color getWelcomeBackgroundEndColor();

    public abstract Color getWelcomeBigForegroundColor();

    public abstract Color getWelcomeBigRolloverForegroundColor();

    public abstract Font getMenubarFont();

    public abstract Color getMenubarBackgroundColor();

    public abstract Color getMenubarForegroundColor();

    public abstract Color getSidebarBackgroundStartColor();

    public abstract Color getSidebarBackgroundEndColor();

    public abstract Color getSidebarElementBackgroundColor();

    public abstract Color getSidebarElementTitleBackgroundStartColor();

    public abstract Color getSidebarElementTitleBackgroundEndColor();

    public abstract Color getSidebarElementForegroundColor();

    public abstract Color getSidebarElementTitleOverColor();

    public abstract Color getSidebarBorderColor();

    public abstract Color getStatusbarBackgroundColor();

    public abstract Color getStatusbarBorderColor();

    public abstract Color getToggleButtonSelectedColor();

    public abstract Color getToggleButtonSelectedBorderColor();

    public abstract Color getToggleButtonUnselectedColor();

    public abstract Font getToggleButtonFont();

    public abstract Color getRolloverButtonDefaultColor();

    public abstract Color getRolloverButtonRolloverColor();

    public abstract Color getRolloverButtonRolloverBorderColor();

    /**
     * @return true if this theme shows light content on dark backgrounds
     */
    public default boolean isDark()
    {
        return false;
    }

    /**
     * @return the background of the diagram canvas
     */
    public default Color getDiagramBackgroundColor()
    {
        return Color.WHITE;
    }

    /**
     * @param alpha from 0 (transparent) to 255 (opaque)
     * @return a color which stands out from the theme backgrounds, for outlines, separators or light overlays
     */
    public default Color getContrastColor(int alpha)
    {
        int level = isDark() ? 255 : 0;
        return new Color(level, level, level, alpha);
    }

    /**
     * Diagrams always define the colors of their printed version, so a theme can adapt them on screen only.
     *
     * @param g2 graphics of the screen
     * @return the graphics to use to draw a diagram element on screen
     */
    public default Graphics2D getDiagramGraphics(Graphics2D g2)
    {
        return g2;
    }

    public interface WelcomePanelTheme
    {

    }

}