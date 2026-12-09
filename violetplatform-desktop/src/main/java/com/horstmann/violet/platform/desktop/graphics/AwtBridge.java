package com.horstmann.violet.platform.desktop.graphics;

import java.awt.BasicStroke;
import java.awt.geom.AffineTransform;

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
        return new BasicStroke(stroke.width());
    }

    static Stroke fromAwtStroke(java.awt.Stroke stroke)
    {
        if (stroke instanceof BasicStroke basicStroke)
        {
            return new Stroke(basicStroke.getLineWidth());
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
}
