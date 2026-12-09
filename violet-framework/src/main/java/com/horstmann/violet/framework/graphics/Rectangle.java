package com.horstmann.violet.framework.graphics;

public record Rectangle(double x, double y, double width, double height) implements Shape
{
    public double getX()
    {
        return x;
    }

    public double getY()
    {
        return y;
    }

    public double getWidth()
    {
        return width;
    }

    public double getHeight()
    {
        return height;
    }

    public double getMinX()
    {
        return x;
    }

    public double getMinY()
    {
        return y;
    }

    public double getMaxX()
    {
        return x + width;
    }

    public double getMaxY()
    {
        return y + height;
    }

    public Rectangle getBounds()
    {
        return this;
    }

    @Override
    public boolean contains(Point point)
    {
        return point.x() >= x
                && point.y() >= y
                && point.x() <= x + width
                && point.y() <= y + height;
    }

    public boolean contains(double x, double y)
    {
        return contains(new Point(x, y));
    }

    public boolean intersects(Rectangle other)
    {
        return x < other.x + other.width
                && x + width > other.x
                && y < other.y + other.height
                && y + height > other.y;
    }
}
