package com.horstmann.violet.platform.desktop.graphics;

import com.horstmann.violet.framework.graphics.Color;
import com.horstmann.violet.framework.graphics.Font;
import com.horstmann.violet.framework.graphics.Graphics2D;
import com.horstmann.violet.framework.graphics.Image;
import com.horstmann.violet.framework.graphics.Rectangle;
import com.horstmann.violet.framework.graphics.Shape;
import com.horstmann.violet.framework.graphics.Stroke;
import com.horstmann.violet.framework.graphics.Transform;

public class AwtGraphics2D implements Graphics2D
{

    public AwtGraphics2D(java.awt.Graphics2D delegate)
    {
        this.delegate = delegate;
    }

    @Override
    public void setColor(Color color)
    {
        delegate.setColor(AwtBridge.toAwtColor(color));
    }

    @Override
    public Color getColor()
    {
        return AwtBridge.fromAwtColor(delegate.getColor());
    }

    @Override
    public void setStroke(Stroke stroke)
    {
        delegate.setStroke(AwtBridge.toAwtStroke(stroke));
    }

    @Override
    public Stroke getStroke()
    {
        return AwtBridge.fromAwtStroke(delegate.getStroke());
    }

    @Override
    public void setFont(Font font)
    {
        delegate.setFont(AwtBridge.toAwtFont(font));
    }

    @Override
    public Font getFont()
    {
        return AwtBridge.fromAwtFont(delegate.getFont());
    }

    @Override
    public void draw(Shape shape)
    {
        if (shape instanceof AwtShape awtShape)
        {
            delegate.draw(awtShape.delegate());
        }
    }

    @Override
    public void fill(Shape shape)
    {
        if (shape instanceof AwtShape awtShape)
        {
            delegate.fill(awtShape.delegate());
        }
    }

    @Override
    public void drawString(String text, float x, float y)
    {
        delegate.drawString(text, x, y);
    }

    @Override
    public void drawImage(Image image, double x, double y, double width, double height)
    {
        if (image instanceof AwtImage awtImage)
        {
            delegate.drawImage(awtImage.delegate(), (int) Math.round(x), (int) Math.round(y), (int) Math.round(width),
                    (int) Math.round(height), null);
        }
    }

    @Override
    public void setTransform(Transform transform)
    {
        delegate.setTransform(AwtBridge.toAwtTransform(transform));
    }

    @Override
    public Transform getTransform()
    {
        return AwtBridge.fromAwtTransform(delegate.getTransform());
    }

    @Override
    public void translate(double tx, double ty)
    {
        delegate.translate(tx, ty);
    }

    @Override
    public void scale(double sx, double sy)
    {
        delegate.scale(sx, sy);
    }

    @Override
    public void rotate(double radians)
    {
        delegate.rotate(radians);
    }

    @Override
    public void clip(Shape shape)
    {
        if (shape instanceof AwtShape awtShape)
        {
            delegate.clip(awtShape.delegate());
        }
    }

    @Override
    public Rectangle getClipBounds()
    {
        java.awt.Rectangle clip = delegate.getClipBounds();
        if (clip == null)
        {
            return new Rectangle(0, 0, 0, 0);
        }
        return AwtBridge.fromAwtRectangle(clip);
    }

    @Override
    public Graphics2D create()
    {
        return new AwtGraphics2D((java.awt.Graphics2D) delegate.create());
    }

    @Override
    public void dispose()
    {
        delegate.dispose();
    }

    public java.awt.Graphics2D unwrap()
    {
        return delegate;
    }

    private final java.awt.Graphics2D delegate;
}
