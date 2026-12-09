package com.horstmann.violet.platform.teavm.graphics;

import com.horstmann.violet.framework.graphics.Color;

public final class CanvasColor
{

    private CanvasColor()
    {
    }

    public static String toCss(Color color)
    {
        return "rgba(" + color.red() + "," + color.green() + "," + color.blue() + "," + (color.alpha() / 255.0) + ")";
    }
}
