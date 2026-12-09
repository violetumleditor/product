package com.horstmann.violet.framework.graphics;

public record Point(double x, double y)
{
    public double getX()
    {
        return x;
    }

    public double getY()
    {
        return y;
    }

    public Point getLocation()
    {
        return this;
    }

    public void setLocation(double x, double y)
    {
        throw new UnsupportedOperationException("Immutable framework point");
    }
}
