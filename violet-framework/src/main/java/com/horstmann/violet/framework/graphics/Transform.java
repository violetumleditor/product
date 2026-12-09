package com.horstmann.violet.framework.graphics;

public record Transform(double m00, double m10, double m01, double m11, double m02, double m12)
{

    public static Transform identity()
    {
        return new Transform(1, 0, 0, 1, 0, 0);
    }

}
