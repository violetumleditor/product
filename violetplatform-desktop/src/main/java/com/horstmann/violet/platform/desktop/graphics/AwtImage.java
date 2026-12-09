package com.horstmann.violet.platform.desktop.graphics;

import com.horstmann.violet.framework.graphics.Image;

public record AwtImage(java.awt.Image delegate) implements Image
{

    @Override
    public int getWidth()
    {
        return delegate.getWidth(null);
    }

    @Override
    public int getHeight()
    {
        return delegate.getHeight(null);
    }
}
