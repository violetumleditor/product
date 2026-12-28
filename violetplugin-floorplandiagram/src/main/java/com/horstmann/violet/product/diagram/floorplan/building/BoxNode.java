package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Area;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/**
 * A rectangle inside the walls, as wide and deep as the user wants: a side standing against a wall stays there when its size changes
 */
abstract class BoxNode extends PlacedNode
{
    protected abstract int getDefaultWidth();

    protected abstract int getDefaultDepth();

    /**
     * @return the smallest size its sides may be given
     */
    protected int getSmallest()
    {
        return MIN_SIZE;
    }

    /**
     * @return what attracts its sides
     */
    protected abstract List<PlanFace> getAttractingFaces();

    public Integer getWidth()
    {
        return this.width == null ? getDefaultWidth() : this.width;
    }

    public void setWidth(Integer newValue)
    {
        int former = getWidth();
        boolean isRightFixed = isAgainstWall(true, former / 2.0) && !isAgainstWall(true, -former / 2.0);
        boolean isLeftFixed = !isRightFixed && isAgainstWall(true, -former / 2.0);
        this.width = newValue == null || newValue == getDefaultWidth() ? null : Math.max(getSmallest(), newValue);
        double grown = (getWidth() - former) / 2.0;
        if (isLeftFixed || isRightFixed)
        {
            layAt(PlanGeometry.clean(toPlan(isLeftFixed ? grown : -grown, 0)));
        }
    }

    public Integer getDepth()
    {
        return this.depth == null ? getDefaultDepth() : this.depth;
    }

    public void setDepth(Integer newValue)
    {
        int former = getDepth();
        boolean isFrontFixed = isAgainstWall(false, former) && !isAgainstWall(false, 0);
        this.depth = newValue == null || newValue == getDefaultDepth() ? null : Math.max(getSmallest(), newValue);
        if (isFrontFixed)
        {
            layAt(PlanGeometry.clean(toPlan(0, former - getDepth())));
        }
    }

    /**
     * @param isAcross true for a side of its width, false for its back or front
     * @param side where this side lies in its own coordinates
     * @return true if a wall stands there: this side stays when its size changes
     */
    private boolean isAgainstWall(boolean isAcross, double side)
    {
        if (getLevel() == null)
        {
            return false;
        }
        for (PlanFace aFace : getAttractingFaces())
        {
            Point2D p = toOwn(aFace.p());
            Point2D q = toOwn(aFace.q());
            double a = isAcross ? p.getX() : p.getY();
            double b = isAcross ? q.getX() : q.getY();
            double from = isAcross ? Math.min(p.getY(), q.getY()) : Math.min(p.getX(), q.getX());
            double to = isAcross ? Math.max(p.getY(), q.getY()) : Math.max(p.getX(), q.getX());
            double start = isAcross ? 0 : -getWidth() / 2.0;
            double end = isAcross ? getDepth() : getWidth() / 2.0;
            if (Math.abs(a - side) < TOUCHING && Math.abs(b - side) < TOUCHING && from < end - TOUCHING && to > start + TOUCHING)
            {
                return true;
            }
        }
        return false;
    }

    @Override
    protected boolean isAlwaysOutside()
    {
        return false;
    }

    @Override
    boolean isOutside()
    {
        return false;
    }

    @Override
    protected Area getOwnShape()
    {
        return new Area(new Rectangle2D.Double(-getWidth() / 2.0, 0, getWidth(), getDepth()));
    }

    @Override
    List<Handle> getHandles()
    {
        double w = getWidth() / 2.0;
        double h = getDepth() / 2.0;
        return List.of(new Handle(toPlan(-w, h), getAngle()), new Handle(toPlan(w, h), getAngle()),
                new Handle(toPlan(0, 0), getAngle() + 90), new Handle(toPlan(0, 2 * h), getAngle() + 90));
    }

    @Override
    void moveHandle(int index, Point2D point, double reach)
    {
        boolean isAcross = index < 2;
        boolean isFirst = index % 2 == 0;
        Point2D own = toOwn(point);
        double w = getWidth() / 2.0;
        double wanted = isAcross ? own.getX() : own.getY();
        double fixed = isAcross ? isFirst ? w : -w : isFirst ? getDepth() : 0;
        double sign = isFirst ? -1 : 1;
        double size = Math.abs(wanted - fixed);
        size = wanted * sign < fixed * sign ? getSmallest() : reach > 0 ? Math.round(size / 5) * 5 : Math.round(size);
        double nearest = reach;
        for (PlanFace aFace : getAttractingFaces())
        {
            Point2D p = toOwn(aFace.p());
            Point2D q = toOwn(aFace.q());
            double a = isAcross ? p.getX() : p.getY();
            double b = isAcross ? q.getX() : q.getY();
            if (Math.abs(a - b) < 0.5 && Math.abs(a - wanted) < nearest && (a - fixed) * sign >= getSmallest())
            {
                nearest = Math.abs(a - wanted);
                size = Math.abs(a - fixed);
            }
        }
        int newSize = Math.max(getSmallest(), (int) Math.round(size));
        double moved = fixed + sign * newSize;
        Point2D anchor = isAcross ? toPlan((fixed + moved) / 2, 0) : toPlan(0, Math.min(fixed, moved));
        if (isAcross)
        {
            setWidth(newSize);
        }
        else
        {
            setDepth(newSize);
        }
        layAt(PlanGeometry.clean(anchor));
    }

    @Override
    String getSizeText()
    {
        return PlanDrawing.formatCentimeters(getWidth()) + " \u00d7 " + PlanDrawing.formatCentimeters(getDepth());
    }

    protected Integer width;

    protected Integer depth;

    protected static final int MIN_SIZE = 40;

    private static final double TOUCHING = 1.5;
}
