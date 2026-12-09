package com.horstmann.violet.framework.graphics;

public record Font(String family, int style, float size)
{

    public static final int PLAIN = 0;
    public static final int BOLD = 1;
    public static final int ITALIC = 2;

}
