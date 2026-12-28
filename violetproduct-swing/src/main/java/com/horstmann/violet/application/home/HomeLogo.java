package com.horstmann.violet.application.home;

import java.awt.BasicStroke;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;

import com.horstmann.violet.application.product.VioletFlower;

/**
 * The drawing of the icon of Violet Home Editor, on a 24 x 24 grid: the outline of a house with the violet flower in it
 */
final class HomeLogo
{
    private HomeLogo()
    {
        // Shapes only
    }

    static Shape create()
    {
        Path2D house = new Path2D.Double();
        house.moveTo(1.6, 11.6);
        house.lineTo(12, 2.2);
        house.lineTo(22.4, 11.6);
        house.moveTo(4.4, 9.4);
        house.lineTo(4.4, 21.6);
        house.lineTo(19.6, 21.6);
        house.lineTo(19.6, 9.4);
        Area logo = new Area(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(house));
        AffineTransform inside = AffineTransform.getTranslateInstance(12, 14.4);
        inside.scale(0.46, 0.46);
        inside.translate(-12, -12.5);
        logo.add(new Area(inside.createTransformedShape(VioletFlower.create())));
        return logo;
    }
}
