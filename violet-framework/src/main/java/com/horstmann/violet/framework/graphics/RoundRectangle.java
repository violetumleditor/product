package com.horstmann.violet.framework.graphics;

public record RoundRectangle(double x, double y, double width, double height, double arcWidth, double arcHeight) implements Shape
{
    @Override
    public Rectangle getBounds()
    {
        return new Rectangle(x, y, width, height);
    }

    @Override
    public boolean contains(Point point)
    {
        Rectangle bounds = getBounds();
        if (!bounds.contains(point))
        {
            return false;
        }
        double rx = Math.min(arcWidth / 2.0, width / 2.0);
        double ry = Math.min(arcHeight / 2.0, height / 2.0);
        if (rx <= 0.0 || ry <= 0.0)
        {
            return true;
        }

        double localX = point.x() - x;
        double localY = point.y() - y;
        if (localX < rx && localY < ry)
        {
            return ellipseContains(localX - rx, localY - ry, rx, ry);
        }
        if (localX > width - rx && localY < ry)
        {
            return ellipseContains(localX - (width - rx), localY - ry, rx, ry);
        }
        if (localX < rx && localY > height - ry)
        {
            return ellipseContains(localX - rx, localY - (height - ry), rx, ry);
        }
        if (localX > width - rx && localY > height - ry)
        {
            return ellipseContains(localX - (width - rx), localY - (height - ry), rx, ry);
        }
        return true;
    }

    private boolean ellipseContains(double dx, double dy, double rx, double ry)
    {
        double dxRatio = dx / rx;
        double dyRatio = dy / ry;
        return dxRatio * dxRatio + dyRatio * dyRatio <= 1.0;
    }
}
