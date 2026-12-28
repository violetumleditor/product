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

import javax.swing.plaf.metal.DefaultMetalTheme;
import javax.swing.plaf.metal.MetalLookAndFeel;
import javax.swing.plaf.metal.MetalTheme;

/**
 * Java Metal based theme
 * 
 * @author ALexandre de Pellegrin
 * 
 */
public class ClassicMetalTheme extends AbstractTheme
{

    /**
     * Default constructor
     */
    public ClassicMetalTheme()
    {
        initializeLookAndFeel();
    }

    @Override
    public ThemeInfo getThemeInfo() {
    	return new ThemeInfo("Metal", ClassicMetalTheme.class, MetalLookAndFeel.class);
    }
    
    
    /**
     * Inits Metal laf
     */
    private void initializeLookAndFeel()
    {
        MetalTheme defaultMetalTheme = new DefaultMetalTheme();
        MetalLookAndFeel.setCurrentTheme(defaultMetalTheme);
    }

    /*
     * (non-Javadoc)
     * 
     * @see com.horstmann.violet.framework.display.clipboard.theme.AbstractTheme#setup()
     */
    protected void configure()
    {
    }

    public Color getBlackColor()
    {
        return MetalLookAndFeel.getBlack();
    }

    public Color getWhiteColor()
    {
        return MetalLookAndFeel.getWhite();
    }

    public Color getGridColor()
    {
        return new Color(250, 250, 250);
    }

    public Color getBackgroundColor()
    {
        return MetalLookAndFeel.getMenuBackground();
    }

    public Font getMenubarFont()
    {
        return MetalLookAndFeel.getMenuTextFont();
    }

    public Color getMenubarBackgroundColor()
    {
        return MetalLookAndFeel.getMenuBackground();
    }

    public Color getMenubarForegroundColor()
    {
        return MetalLookAndFeel.getMenuForeground();
    }

    public Color getRolloverButtonDefaultColor()
    {
        return MetalLookAndFeel.getMenuBackground();
    }

    public Color getRolloverButtonRolloverBorderColor()
    {
        return MetalLookAndFeel.getMenuForeground();
    }

    public Color getRolloverButtonRolloverColor()
    {
        return MetalLookAndFeel.getMenuBackground();
    }

    public Color getSidebarBackgroundEndColor()
    {
        return MetalLookAndFeel.getMenuSelectedBackground();
    }

    public Color getSidebarBackgroundStartColor()
    {
        return MetalLookAndFeel.getMenuSelectedBackground();
    }

    public Color getSidebarBorderColor()
    {
        return MetalLookAndFeel.getMenuBackground();
    }

    public Color getSidebarElementBackgroundColor()
    {
        return MetalLookAndFeel.getMenuBackground();
    }

    public Color getSidebarElementTitleBackgroundEndColor()
    {
        return MetalLookAndFeel.getMenuBackground();
    }

    public Color getSidebarElementTitleBackgroundStartColor()
    {
        return MetalLookAndFeel.getMenuBackground().darker();
    }

    public Color getSidebarElementForegroundColor()
    {
        return MetalLookAndFeel.getWindowBackground();
    }

    public Color getSidebarElementTitleOverColor()
    {
        return MetalLookAndFeel.getWindowBackground().brighter();
    }

    public Color getStatusbarBackgroundColor()
    {
        return MetalLookAndFeel.getMenuBackground();
    }

    public Color getStatusbarBorderColor()
    {
        return MetalLookAndFeel.getMenuBackground();
    }

    public Font getToggleButtonFont()
    {
        return MetalLookAndFeel.getMenuTextFont().deriveFont(Font.PLAIN);
    }

    public Color getToggleButtonSelectedBorderColor()
    {
        return MetalLookAndFeel.getMenuSelectedBackground();
    }

    public Color getToggleButtonSelectedColor()
    {
        return MetalLookAndFeel.getMenuSelectedBackground();
    }

    public Color getToggleButtonUnselectedColor()
    {
        return MetalLookAndFeel.getMenuBackground();
    }

    public Font getWelcomeSmallFont()
    {
        return MetalLookAndFeel.getWindowTitleFont().deriveFont((float) 12.0).deriveFont(Font.PLAIN);
    }

    public Font getWelcomeBigFont()
    {
        return MetalLookAndFeel.getWindowTitleFont().deriveFont((float) 28.0);
    }

    public Color getWelcomeBackgroundEndColor()
    {
        return MetalLookAndFeel.getMenuBackground();
    }

    public Color getWelcomeBackgroundStartColor()
    {
        return MetalLookAndFeel.getMenuBackground().brighter();
    }

    public Color getWelcomeBigForegroundColor()
    {
        return MetalLookAndFeel.getMenuSelectedBackground();
    }

    public Color getWelcomeBigRolloverForegroundColor()
    {
        return getWelcomeBigForegroundColor().darker();
    }

}
