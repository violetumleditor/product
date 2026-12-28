package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The drawing of a facade, as asked for a building permit: all that is seen of the building from one of its sides, laid flat, with its
 * openings, its roofs and what covers them, its heights and altitudes. It is a section cut in front of the building, so whatever is
 * laid, moved and set on a section is on a facade too.
 */
public class PlanFacade extends PlanSection
{
    /**
     * For a file being read
     */
    public PlanFacade()
    {
    }

    public PlanFacade(FacadeSide side)
    {
        this.side = side;
    }

    public FacadeSide getFacadeSide()
    {
        return this.side == null ? FacadeSide.FRONT : this.side;
    }

    @Override
    String getSide()
    {
        return getFacadeSide().name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String getTitle()
    {
        String title = PlanDrawing.getString("plan.facade.title." + getSide());
        String orientation = getOrientation();
        return orientation == null ? title : title + " (" + orientation + ")";
    }

    /**
     * @return where it looks to, as the compass of the site tells it; null without compass
     */
    String getOrientation()
    {
        // The front one looks to the bottom of the plans
        PlanSite site = getBuilding() == null ? null : getBuilding().getSite();
        return site == null ? null : site.getOrientation(180 + getMainAngle() + getFacadeSide().getAngle());
    }

    @Override
    String getEmptyText()
    {
        return PlanDrawing.getString("plan.facade.empty");
    }

    /**
     * A single line, before the whole building
     */
    @Override
    List<SectionCuts.Cut> computeCuts()
    {
        double angle = Math.toRadians(getMainAngle() + getFacadeSide().getAngle());
        double dx = Math.cos(angle);
        double dy = Math.sin(angle);
        double left = Double.MAX_VALUE;
        double right = -Double.MAX_VALUE;
        double nearest = -Double.MAX_VALUE;
        for (Point2D aPoint : getOutsidePoints())
        {
            double along = aPoint.getX() * dx + aPoint.getY() * dy;
            left = Math.min(left, along);
            right = Math.max(right, along);
            nearest = Math.max(nearest, -aPoint.getX() * dy + aPoint.getY() * dx);
        }
        if (right - left < 1)
        {
            return List.of();
        }
        left -= ROOM_BESIDE;
        right += ROOM_BESIDE;
        nearest += ROOM_BEFORE;
        SectionLine line = new SectionLine(new Point2D.Double(left * dx - nearest * dy, left * dy + nearest * dx),
                new Point2D.Double(right * dx - nearest * dy, right * dy + nearest * dx));
        return List.of(new SectionCuts.Cut(line, List.of(new double[] { 0, right - left })));
    }

    private List<Point2D> getOutsidePoints()
    {
        List<Point2D> points = new ArrayList<Point2D>();
        for (PlanLevel aLevel : getBuilding().getLevels())
        {
            List<List<Point2D>> walls = PlanGeometry.getLoops(aLevel.getWallLayout().getSolidUnion());
            walls.forEach(points::addAll);
            for (PlacedNode aNode : PlacedNode.findAll(aLevel, PlacedNode.class))
            {
                if (aNode.isOutside())
                {
                    PlanGeometry.getLoops(aNode.getArea()).forEach(points::addAll);
                }
            }
        }
        if (!points.isEmpty())
        {
            getBuilding().getRoofs().getRoofModel().getVisiblePieces().forEach(aPiece -> points.addAll(aPiece.getPoints()));
        }
        return points;
    }

    /**
     * @return how far the building is turned from the plans: the direction most of its outside walls take, from -45 to 45 degrees
     */
    private double getMainAngle()
    {
        double[] lengths = new double[90];
        double[] angles = new double[90];
        for (PlanLevel aLevel : getBuilding().getLevels())
        {
            for (WallNode aWall : PlacedNode.findAll(aLevel, WallNode.class))
            {
                Point2D from = aWall.getStartOnGraph();
                Point2D to = aWall.getEndOnGraph();
                if (aWall.getKind() == WallKind.EXTERIOR && from.distance(to) > 1)
                {
                    double angle = Math.toDegrees(Math.atan2(to.getY() - from.getY(), to.getX() - from.getX()));
                    angle -= Math.rint(angle / 90) * 90;
                    int rank = Math.floorMod((int) Math.round(angle), 90);
                    lengths[rank] += from.distance(to);
                    angles[rank] = angle;
                }
            }
        }
        int main = 0;
        for (int i = 1; i < lengths.length; i++)
        {
            main = lengths[i] > lengths[main] + 1 ? i : main;
        }
        return angles[main];
    }

    private FacadeSide side;

    private static final double ROOM_BESIDE = 60;

    /** Whatever stands before the building is seen */
    private static final double ROOM_BEFORE = 500;
}
