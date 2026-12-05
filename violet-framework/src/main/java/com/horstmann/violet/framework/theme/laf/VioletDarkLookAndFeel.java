package com.horstmann.violet.framework.theme.laf;

/**
 * Dark variant of the Violet look and feel
 */
public class VioletDarkLookAndFeel extends VioletLookAndFeel
{
    @Override
    public String getName()
    {
        return "Violet Dark";
    }

    @Override
    public boolean isDark()
    {
        return true;
    }
}
