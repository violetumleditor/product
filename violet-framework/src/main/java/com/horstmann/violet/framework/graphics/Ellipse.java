package com.horstmann.violet.framework.graphics;

public record Ellipse(double x, double y, double width, double height) implements Shape
{
    @Override
    public Rectangle getBounds()
    {
        return new Rectangle(x, y, width, height);
    }

    @Override
    public boolean contains(Point point)
    {
        double rx = width / 2.0;
        double ry = height / 2.0;
        if (rx == 0.0 || ry == 0.0)
        {
            return false;
        }
        double dx = (point.x() - (x + rx)) / rx;
        double dy = (point.y() - (y + ry)) / ry;
        return dx * dx + dy * dy <= 1.0;
    }
}
