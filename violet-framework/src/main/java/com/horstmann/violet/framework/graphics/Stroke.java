package com.horstmann.violet.framework.graphics;

public record Stroke(float width, int cap, int join, float miterLimit, float[] dashArray, float dashPhase)
{

    public static final int CAP_BUTT = 0;
    public static final int CAP_ROUND = 1;
    public static final int CAP_SQUARE = 2;

    public static final int JOIN_MITER = 0;
    public static final int JOIN_ROUND = 1;
    public static final int JOIN_BEVEL = 2;

    public Stroke(float width)
    {
        this(width, CAP_SQUARE, JOIN_MITER, 10.0f, null, 0.0f);
    }

}
