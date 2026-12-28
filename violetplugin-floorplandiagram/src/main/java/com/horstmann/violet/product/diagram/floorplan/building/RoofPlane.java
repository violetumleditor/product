package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Color;
import java.awt.geom.Point2D;

/**
 * The plane of a slope of a roof: the altitude of its underside is a x + b y + c at the point (x, y) of the plan, in cm, the top of
 * the roof lying higher by its thickness, measured vertically
 */
record RoofPlane(double a, double b, double c, double lift)
{
    /**
     * @param origin a point of the line the plane rises from
     * @param inX direction it rises to, a unit vector with inY
     * @param slope how much it rises per centimeter
     * @param altitude of its underside on that line
     * @param thickness of the roof, across it
     */
    static RoofPlane rising(Point2D origin, double inX, double inY, double slope, double altitude, double thickness)
    {
        return new RoofPlane(inX * slope, inY * slope, altitude - (origin.getX() * inX + origin.getY() * inY) * slope,
                thickness * Math.sqrt(1 + slope * slope));
    }

    double getUnderside(double x, double y)
    {
        return this.a * x + this.b * y + this.c;
    }

    double getTop(double x, double y)
    {
        return getUnderside(x, y) + this.lift;
    }

    /**
     * @return its slope, 1 for 100 %
     */
    double getSlope()
    {
        return Math.hypot(this.a, this.b);
    }

    /**
     * @return a color in the light this plane gets, coming from the top left of the plan
     */
    Color shade(Color color)
    {
        double slope = getSlope();
        double light = slope < 1e-6 ? 0 : (this.a + this.b * 1.4) / slope / 1.72;
        double factor = 0.93 + 0.07 * light;
        return new Color((int) Math.round(color.getRed() * factor), (int) Math.round(color.getGreen() * factor),
                (int) Math.round(color.getBlue() * factor));
    }

    boolean isSame(RoofPlane other)
    {
        return Math.abs(this.a - other.a) < 1e-9 && Math.abs(this.b - other.b) < 1e-9
                && Math.abs(this.c + this.lift - other.c - other.lift) < 1e-6;
    }
}
