package com.horstmann.violet.framework.graphics;

public interface Shape
{

    Rectangle getBounds();

    boolean contains(Point point);
}
