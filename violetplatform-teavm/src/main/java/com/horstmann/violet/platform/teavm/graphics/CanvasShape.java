package com.horstmann.violet.platform.teavm.graphics;

import com.horstmann.violet.framework.graphics.Point;
import com.horstmann.violet.framework.graphics.Rectangle;
import com.horstmann.violet.framework.graphics.Shape;

public class CanvasShape implements Shape
{

    public CanvasShape(Rectangle bounds)
    {
        this.bounds = bounds;
    }

    @Override
    public Rectangle getBounds()
    {
        return bounds;
    }

    @Override
    public boolean contains(Point point)
    {
        return point.x() >= bounds.x()
                && point.y() >= bounds.y()
                && point.x() <= bounds.x() + bounds.width()
                && point.y() <= bounds.y() + bounds.height();
    }

    private final Rectangle bounds;
}
