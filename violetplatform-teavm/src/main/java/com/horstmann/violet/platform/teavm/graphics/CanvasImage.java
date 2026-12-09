package com.horstmann.violet.platform.teavm.graphics;

import org.teavm.jso.dom.html.HTMLImageElement;

import com.horstmann.violet.framework.graphics.Image;

public record CanvasImage(HTMLImageElement delegate) implements Image
{

    @Override
    public int getWidth()
    {
        return delegate.getWidth();
    }

    @Override
    public int getHeight()
    {
        return delegate.getHeight();
    }
}
