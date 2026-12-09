package com.horstmann.violet.platform.teavm.graphics;

import org.teavm.jso.canvas.CanvasRenderingContext2D;

import com.horstmann.violet.framework.graphics.Color;
import com.horstmann.violet.framework.graphics.Font;
import com.horstmann.violet.framework.graphics.Graphics2D;
import com.horstmann.violet.framework.graphics.Image;
import com.horstmann.violet.framework.graphics.Rectangle;
import com.horstmann.violet.framework.graphics.Shape;
import com.horstmann.violet.framework.graphics.Stroke;
import com.horstmann.violet.framework.graphics.Transform;

public class CanvasGraphics2D implements Graphics2D
{

    public CanvasGraphics2D(CanvasRenderingContext2D context)
    {
        this.context = context;
    }

    @Override
    public void setColor(Color color)
    {
        this.color = color;
        String css = CanvasColor.toCss(color);
        context.setStrokeStyle(css);
        context.setFillStyle(css);
    }

    @Override
    public Color getColor()
    {
        return color;
    }

    @Override
    public void setStroke(Stroke stroke)
    {
        this.stroke = stroke;
        context.setLineWidth(stroke.width());
    }

    @Override
    public Stroke getStroke()
    {
        return stroke;
    }

    @Override
    public void setFont(Font font)
    {
        this.font = font;
        context.setFont(font.size() + "px " + font.family());
    }

    @Override
    public Font getFont()
    {
        return font;
    }

    @Override
    public void draw(Shape shape)
    {
        Rectangle bounds = shape.getBounds();
        context.strokeRect(bounds.x(), bounds.y(), bounds.width(), bounds.height());
    }

    @Override
    public void fill(Shape shape)
    {
        Rectangle bounds = shape.getBounds();
        context.fillRect(bounds.x(), bounds.y(), bounds.width(), bounds.height());
    }

    @Override
    public void drawString(String text, float x, float y)
    {
        context.fillText(text, x, y);
    }

    @Override
    public void drawImage(Image image, double x, double y, double width, double height)
    {
        if (image instanceof CanvasImage canvasImage)
        {
            context.drawImage(canvasImage.delegate(), x, y, width, height);
        }
    }

    @Override
    public void setTransform(Transform transform)
    {
        this.transform = transform;
        context.setTransform(transform.m00(), transform.m10(), transform.m01(), transform.m11(), transform.m02(),
                transform.m12());
    }

    @Override
    public Transform getTransform()
    {
        return transform;
    }

    @Override
    public void translate(double tx, double ty)
    {
        context.translate(tx, ty);
    }

    @Override
    public void scale(double sx, double sy)
    {
        context.scale(sx, sy);
    }

    @Override
    public void rotate(double radians)
    {
        context.rotate(radians);
    }

    @Override
    public void clip(Shape shape)
    {
        Rectangle bounds = shape.getBounds();
        context.beginPath();
        context.rect(bounds.x(), bounds.y(), bounds.width(), bounds.height());
        context.clip();
    }

    @Override
    public Rectangle getClipBounds()
    {
        return new Rectangle(0, 0, 0, 0);
    }

    @Override
    public Graphics2D create()
    {
        return this;
    }

    @Override
    public void dispose()
    {
    }

    private final CanvasRenderingContext2D context;
    private Color color = new Color(0, 0, 0, 255);
    private Stroke stroke = new Stroke(1f);
    private Font font = new Font("sans-serif", Font.PLAIN, 12f);
    private Transform transform = Transform.identity();
}
