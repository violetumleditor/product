package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Point2D;

/**
 * The way from the section to the plans: a point of the section, given by its distance along it and its altitude, is a point of the
 * building once it is known how far it lies in the direction one looks at
 */
final class SectionSpace
{
    SectionSpace(PlanSection section)
    {
        this.section = section;
        this.main = section.getLine();
        this.along = this.main.getDirection();
        this.view = this.main.getViewDirection();
    }

    Point2D getAlong()
    {
        return this.along;
    }

    Point2D getView()
    {
        return this.view;
    }

    /**
     * @return the point of the plans where the section is cut
     */
    Point2D getCutPoint(double t)
    {
        SectionLine line = this.main;
        for (SectionCuts.Cut aCut : this.section.getCuts())
        {
            if (aCut.contains(t))
            {
                line = aCut.line();
                break;
            }
        }
        return move(line.start(), t, 0);
    }

    /**
     * @return the point of the plans seen on an outside face
     */
    Point2D getPointOn(VolumeFace face, double t, double altitude)
    {
        Point2D p = move(this.main.start(), t, 0);
        double[] normal = face.getNormal();
        double facing = normal[0] * this.view.getX() + normal[1] * this.view.getY();
        double distance = face.getDistance(new double[] { p.getX(), p.getY(), altitude });
        return move(p, 0, -distance / facing);
    }

    /**
     * @return a point of the plans moved along the section and in the direction one looks at
     */
    Point2D move(Point2D point, double distance, double ahead)
    {
        return new Point2D.Double(point.getX() + this.along.getX() * distance + this.view.getX() * ahead,
                point.getY() + this.along.getY() * distance + this.view.getY() * ahead);
    }

    /**
     * @return where a point of the plans lies along the section
     */
    double getPlace(Point2D point)
    {
        return (point.getX() - this.main.start().getX()) * this.along.getX() + (point.getY() - this.main.start().getY()) * this.along.getY();
    }

    /**
     * @return how much of a direction of the plans goes along the section, from -1 to 1
     */
    double getShareAlong(double dx, double dy)
    {
        return (dx * this.along.getX() + dy * this.along.getY()) / Math.max(1e-9, Math.hypot(dx, dy));
    }

    private final PlanSection section;

    private final SectionLine main;

    private final Point2D along;

    private final Point2D view;
}
