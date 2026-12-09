package com.horstmann.violet.framework.graphics;

public record LineShape(double x1, double y1, double x2, double y2) implements Shape
{
    @Override
    public Rectangle getBounds()
    {
        double x = Math.min(x1, x2);
        double y = Math.min(y1, y2);
        return new Rectangle(x, y, Math.abs(x2 - x1), Math.abs(y2 - y1));
    }

    @Override
    public boolean contains(Point point)
    {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double lengthSquared = dx * dx + dy * dy;
        if (lengthSquared == 0.0)
        {
            return point.x() == x1 && point.y() == y1;
        }
        double t = ((point.x() - x1) * dx + (point.y() - y1) * dy) / lengthSquared;
        t = Math.max(0.0, Math.min(1.0, t));
        double nearestX = x1 + t * dx;
        double nearestY = y1 + t * dy;
        return Math.hypot(point.x() - nearestX, point.y() - nearestY) <= 3.0;
    }
}
