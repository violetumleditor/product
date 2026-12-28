package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Point2D;

/**
 * Where the building is cut for its section, on the plans: from the left end of the section to its right one
 */
public record SectionLine(Point2D start, Point2D end)
{
    public double getDistance()
    {
        return this.start.distance(this.end);
    }

    /**
     * @return its direction, a unit vector
     */
    public Point2D getDirection()
    {
        double length = Math.max(getDistance(), 1e-9);
        return new Point2D.Double((this.end.getX() - this.start.getX()) / length, (this.end.getY() - this.start.getY()) / length);
    }

    /**
     * @return the direction one looks at, a unit vector across the line
     */
    public Point2D getViewDirection()
    {
        Point2D direction = getDirection();
        return new Point2D.Double(direction.getY(), -direction.getX());
    }
}
