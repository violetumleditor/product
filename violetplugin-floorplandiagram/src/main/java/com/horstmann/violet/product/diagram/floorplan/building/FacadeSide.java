package com.horstmann.violet.product.diagram.floorplan.building;

/**
 * A side of the building, seen from outside: the bottom of the plans is its front
 */
public enum FacadeSide
{
    FRONT(0), RIGHT(270), BACK(180), LEFT(90);

    FacadeSide(double angle)
    {
        this.angle = angle;
    }

    /**
     * @return the direction from the left end of the facade to its right one, in degrees on the plans of a building square with them
     */
    double getAngle()
    {
        return this.angle;
    }

    private final double angle;
}
