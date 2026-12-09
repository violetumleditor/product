package com.horstmann.violet.platform.desktop.graphics;

import com.horstmann.violet.framework.graphics.Point;
import com.horstmann.violet.framework.graphics.Rectangle;
import com.horstmann.violet.framework.graphics.Shape;

public record AwtShape(java.awt.Shape delegate) implements Shape
{

    @Override
    public Rectangle getBounds()
    {
        java.awt.Rectangle bounds = delegate.getBounds();
        return AwtBridge.fromAwtRectangle(bounds);
    }

    @Override
    public boolean contains(Point point)
    {
        return delegate.contains(point.x(), point.y());
    }
}
