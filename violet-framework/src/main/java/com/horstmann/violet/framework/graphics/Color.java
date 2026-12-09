package com.horstmann.violet.framework.graphics;

public record Color(int red, int green, int blue, int alpha)
{

    public Color(int red, int green, int blue)
    {
        this(red, green, blue, 255);
    }

    public static final Color WHITE = new Color(255, 255, 255, 255);
    public static final Color BLACK = new Color(0, 0, 0, 255);

}
