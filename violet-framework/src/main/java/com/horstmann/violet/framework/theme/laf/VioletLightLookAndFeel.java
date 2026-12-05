package com.horstmann.violet.framework.theme.laf;

/**
 * Light variant of the Violet look and feel
 */
public class VioletLightLookAndFeel extends VioletLookAndFeel
{
    @Override
    public String getName()
    {
        return "Violet Light";
    }

    @Override
    public boolean isDark()
    {
        return false;
    }
}
