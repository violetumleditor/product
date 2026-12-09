package com.horstmann.violet.platform.teavm.graphics;

import org.teavm.jso.canvas.CanvasRenderingContext2D;
import org.teavm.jso.JSObject;
import org.teavm.jso.core.JSArray;
import org.teavm.jso.core.JSNumber;

import com.horstmann.violet.framework.graphics.Color;
import com.horstmann.violet.framework.graphics.Font;
import com.horstmann.violet.framework.graphics.Graphics2D;
import com.horstmann.violet.framework.graphics.Image;
import com.horstmann.violet.framework.graphics.Path;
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
        context.setLineCap(toCanvasCap(stroke.cap()));
        context.setLineJoin(toCanvasJoin(stroke.join()));
        context.setMiterLimit(stroke.miterLimit());
        if (stroke.dashArray() != null)
        {
            JSArray<JSObject> dash = JSArray.create();
            for (float value : stroke.dashArray())
            {
                dash.push(JSNumber.valueOf(value));
            }
            context.setLineDash(dash);
            context.setLineDashOffset(stroke.dashPhase());
        }
        else
        {
            context.setLineDash(JSArray.create());
            context.setLineDashOffset(0);
        }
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
        if (shape instanceof Path path)
        {
            drawPath(path, false);
            return;
        }
        if (shape instanceof com.horstmann.violet.framework.graphics.Ellipse ellipse)
        {
            drawEllipse(ellipse, false);
            return;
        }
        if (shape instanceof com.horstmann.violet.framework.graphics.RoundRectangle roundRectangle)
        {
            drawRoundRectangle(roundRectangle, false);
            return;
        }
        if (shape instanceof com.horstmann.violet.framework.graphics.LineShape line)
        {
            context.beginPath();
            context.moveTo(line.x1(), line.y1());
            context.lineTo(line.x2(), line.y2());
            context.stroke();
            return;
        }
        Rectangle bounds = shape.getBounds();
        context.strokeRect(bounds.x(), bounds.y(), bounds.width(), bounds.height());
    }

    @Override
    public void fill(Shape shape)
    {
        if (shape instanceof Path path)
        {
            drawPath(path, true);
            return;
        }
        if (shape instanceof com.horstmann.violet.framework.graphics.Ellipse ellipse)
        {
            drawEllipse(ellipse, true);
            return;
        }
        if (shape instanceof com.horstmann.violet.framework.graphics.RoundRectangle roundRectangle)
        {
            drawRoundRectangle(roundRectangle, true);
            return;
        }
        if (shape instanceof com.horstmann.violet.framework.graphics.LineShape line)
        {
            context.beginPath();
            context.moveTo(line.x1(), line.y1());
            context.lineTo(line.x2(), line.y2());
            context.stroke();
            return;
        }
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

    private String toCanvasCap(int cap)
    {
        return switch (cap)
        {
            case Stroke.CAP_BUTT -> "butt";
            case Stroke.CAP_ROUND -> "round";
            default -> "square";
        };
    }

    private String toCanvasJoin(int join)
    {
        return switch (join)
        {
            case Stroke.JOIN_BEVEL -> "bevel";
            case Stroke.JOIN_ROUND -> "round";
            default -> "miter";
        };
    }

    private void drawEllipse(com.horstmann.violet.framework.graphics.Ellipse ellipse, boolean fill)
    {
        double centerX = ellipse.x() + ellipse.width() / 2.0;
        double centerY = ellipse.y() + ellipse.height() / 2.0;
        double radiusX = ellipse.width() / 2.0;
        double radiusY = ellipse.height() / 2.0;
        context.save();
        context.beginPath();
        context.translate(centerX, centerY);
        if (radiusX != 0.0 && radiusY != 0.0)
        {
            context.scale(radiusX, radiusY);
            context.arc(0.0, 0.0, 1.0, 0.0, Math.PI * 2.0);
        }
        if (fill)
        {
            context.fill();
        }
        else
        {
            context.stroke();
        }
        context.restore();
    }

    private void drawRoundRectangle(com.horstmann.violet.framework.graphics.RoundRectangle shape, boolean fill)
    {
        double x = shape.x();
        double y = shape.y();
        double width = shape.width();
        double height = shape.height();
        double radiusX = Math.max(0.0, Math.min(shape.arcWidth() / 2.0, width / 2.0));
        double radiusY = Math.max(0.0, Math.min(shape.arcHeight() / 2.0, height / 2.0));

        context.beginPath();
        context.moveTo(x + radiusX, y);
        context.lineTo(x + width - radiusX, y);
        context.quadraticCurveTo(x + width, y, x + width, y + radiusY);
        context.lineTo(x + width, y + height - radiusY);
        context.quadraticCurveTo(x + width, y + height, x + width - radiusX, y + height);
        context.lineTo(x + radiusX, y + height);
        context.quadraticCurveTo(x, y + height, x, y + height - radiusY);
        context.lineTo(x, y + radiusY);
        context.quadraticCurveTo(x, y, x + radiusX, y);
        context.closePath();
        if (fill)
        {
            context.fill();
        }
        else
        {
            context.stroke();
        }
    }

    private void drawPath(Path path, boolean fill)
    {
        context.beginPath();
        for (Path.Segment segment : path.getSegments())
        {
            switch (segment.command())
            {
                case MOVE_TO -> context.moveTo(segment.x(), segment.y());
                case LINE_TO -> context.lineTo(segment.x(), segment.y());
                case CLOSE -> context.closePath();
                default -> throw new IllegalStateException("Unsupported path command " + segment.command());
            }
        }
        if (fill)
        {
            context.fill();
        }
        else
        {
            context.stroke();
        }
    }
}
