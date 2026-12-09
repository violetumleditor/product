package com.horstmann.violet.platform.desktop.graphics;

import java.awt.BasicStroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.GeneralPath;

import com.horstmann.violet.framework.graphics.Path;
import com.horstmann.violet.framework.graphics.Color;
import com.horstmann.violet.framework.graphics.Font;
import com.horstmann.violet.framework.graphics.Rectangle;
import com.horstmann.violet.framework.graphics.Stroke;
import com.horstmann.violet.framework.graphics.Transform;

final class AwtBridge
{

    private AwtBridge()
    {
    }

    static java.awt.Color toAwtColor(Color color)
    {
        return new java.awt.Color(color.red(), color.green(), color.blue(), color.alpha());
    }

    static Color fromAwtColor(java.awt.Color color)
    {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), color.getAlpha());
    }

    static java.awt.Font toAwtFont(Font font)
    {
        return new java.awt.Font(font.family(), font.style(), Math.max(1, Math.round(font.size())));
    }

    static Font fromAwtFont(java.awt.Font font)
    {
        return new Font(font.getFamily(), font.getStyle(), font.getSize2D());
    }

    static java.awt.Stroke toAwtStroke(Stroke stroke)
    {
        int cap = switch (stroke.cap())
        {
            case Stroke.CAP_BUTT -> BasicStroke.CAP_BUTT;
            case Stroke.CAP_ROUND -> BasicStroke.CAP_ROUND;
            default -> BasicStroke.CAP_SQUARE;
        };
        int join = switch (stroke.join())
        {
            case Stroke.JOIN_BEVEL -> BasicStroke.JOIN_BEVEL;
            case Stroke.JOIN_ROUND -> BasicStroke.JOIN_ROUND;
            default -> BasicStroke.JOIN_MITER;
        };
        return new BasicStroke(stroke.width(), cap, join, stroke.miterLimit(), stroke.dashArray(), stroke.dashPhase());
    }

    static Stroke fromAwtStroke(java.awt.Stroke stroke)
    {
        if (stroke instanceof BasicStroke basicStroke)
        {
            int cap = switch (basicStroke.getEndCap())
            {
                case BasicStroke.CAP_BUTT -> Stroke.CAP_BUTT;
                case BasicStroke.CAP_ROUND -> Stroke.CAP_ROUND;
                default -> Stroke.CAP_SQUARE;
            };
            int join = switch (basicStroke.getLineJoin())
            {
                case BasicStroke.JOIN_BEVEL -> Stroke.JOIN_BEVEL;
                case BasicStroke.JOIN_ROUND -> Stroke.JOIN_ROUND;
                default -> Stroke.JOIN_MITER;
            };
            return new Stroke(basicStroke.getLineWidth(), cap, join, basicStroke.getMiterLimit(), basicStroke.getDashArray(),
                    basicStroke.getDashPhase());
        }
        return new Stroke(1f);
    }

    static Transform fromAwtTransform(AffineTransform transform)
    {
        double[] values = new double[6];
        transform.getMatrix(values);
        return new Transform(values[0], values[1], values[2], values[3], values[4], values[5]);
    }

    static AffineTransform toAwtTransform(Transform transform)
    {
        return new AffineTransform(transform.m00(), transform.m10(), transform.m01(), transform.m11(), transform.m02(),
                transform.m12());
    }

    static Rectangle fromAwtRectangle(java.awt.Rectangle rectangle)
    {
        return new Rectangle(rectangle.getX(), rectangle.getY(), rectangle.getWidth(), rectangle.getHeight());
    }

    static java.awt.Shape toAwtShape(com.horstmann.violet.framework.graphics.Shape shape)
    {
        if (shape instanceof AwtShape awtShape)
        {
            return awtShape.delegate();
        }
        if (shape instanceof Path path)
        {
            return toGeneralPath(path);
        }
        if (shape instanceof com.horstmann.violet.framework.graphics.Ellipse ellipse)
        {
            return new java.awt.geom.Ellipse2D.Double(ellipse.x(), ellipse.y(), ellipse.width(), ellipse.height());
        }
        if (shape instanceof com.horstmann.violet.framework.graphics.RoundRectangle roundRectangle)
        {
            return new java.awt.geom.RoundRectangle2D.Double(roundRectangle.x(), roundRectangle.y(),
                    roundRectangle.width(), roundRectangle.height(), roundRectangle.arcWidth(), roundRectangle.arcHeight());
        }
        if (shape instanceof com.horstmann.violet.framework.graphics.LineShape line)
        {
            return new java.awt.geom.Line2D.Double(line.x1(), line.y1(), line.x2(), line.y2());
        }
        Rectangle bounds = shape.getBounds();
        return new java.awt.geom.Rectangle2D.Double(bounds.x(), bounds.y(), bounds.width(), bounds.height());
    }

    static GeneralPath toGeneralPath(Path path)
    {
        GeneralPath generalPath = new GeneralPath();
        for (Path.Segment segment : path.getSegments())
        {
            switch (segment.command())
            {
                case MOVE_TO -> generalPath.moveTo(segment.x(), segment.y());
                case LINE_TO -> generalPath.lineTo(segment.x(), segment.y());
                case CLOSE -> generalPath.closePath();
                default -> throw new IllegalStateException("Unsupported path command " + segment.command());
            }
        }
        return generalPath;
    }
}
