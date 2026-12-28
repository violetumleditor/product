package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Area;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

import com.horstmann.violet.product.diagram.abstracts.node.INode;

/**
 * A flat roof one can walk on: a door of the storey above opens onto it, or the user says so. A guard rail goes around it, above its
 * parapet, but along the walls standing on it or beside it.
 */
final class RoofTerrace
{
    RoofTerrace(RoofNode roof)
    {
        this.roof = roof;
        this.level = roof.findLevel();
    }

    /**
     * @return true if a door of a higher storey opens onto the roof
     */
    boolean isBehindDoor()
    {
        List<PlanLevel> higher = getHigherLevels();
        for (PlanLevel aLevel : higher)
        {
            for (INode aNode : aLevel.getAllNodes())
            {
                if (!(aNode instanceof OpeningNode))
                {
                    continue;
                }
                OpeningNode anOpening = (OpeningNode) aNode;
                boolean isDoor = anOpening.getKind() == OpeningKind.FRENCH_WINDOW || anOpening.getKind() == OpeningKind.SLIDING_BAY
                        || anOpening.getKind() == OpeningKind.ENTRY_DOOR || anOpening.getKind() == OpeningKind.DOORWAY;
                if (isDoor && isOnto(anOpening, aLevel.getFootprint()))
                {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isOnto(OpeningNode opening, Area footprint)
    {
        Point2D p = opening.getCutPoint(0);
        Point2D q = opening.getCutPoint(1);
        double length = Math.max(1, p.distance(q));
        for (int aSign : new int[] { 1, -1 })
        {
            double x = (p.getX() + q.getX()) / 2 + (q.getY() - p.getY()) / length * STEP * aSign;
            double y = (p.getY() + q.getY()) / 2 - (q.getX() - p.getX()) / length * STEP * aSign;
            if (!footprint.contains(x, y) && RoofFitter.getDepth(this.roof.getOutlineOnGraph(), x, y) > 0)
            {
                return true;
            }
        }
        return false;
    }

    private List<PlanLevel> getHigherLevels()
    {
        List<PlanLevel> all = this.level == null ? List.of() : this.level.getBuilding().getLevels();
        return this.level == null ? all : all.subList(all.indexOf(this.level) + 1, all.size());
    }

    /**
     * @return how high the rail goes above the parapet
     */
    double getRailHeight()
    {
        return Math.max(LOWEST_RAIL, PlacedNode.RAIL_HEIGHT - this.roof.getParapet());
    }

    /**
     * @return its guard rails, none if it has none
     */
    List<PlacedNode.Rail> getRails()
    {
        List<PlacedNode.Rail> rails = new ArrayList<PlacedNode.Rail>();
        if (this.level == null || this.roof.getKind() != RoofKind.FLAT || !this.roof.getGuardRail())
        {
            return rails;
        }
        Area walls = new Area();
        getHigherLevels().forEach(aLevel -> walls.add(aLevel.getFootprint()));
        Area terrace = PlanGeometry.toArea(PlanGeometry.inset(this.roof.getOutlineOnGraph(), INSET));
        terrace.subtract(walls);
        double foot = this.level.getElevation() + this.roof.getStart() + this.roof.getThickness() + this.roof.getParapet();
        for (PlanFace aFace : PlanFace.around(terrace, false))
        {
            // What stands right behind it: a little beyond its edge
            double dx = aFace.nx() * INSET;
            double dy = aFace.ny() * INSET;
            PlanFace edge = new PlanFace(new Point2D.Double(aFace.p().getX() + dx, aFace.p().getY() + dy),
                    new Point2D.Double(aFace.q().getX() + dx, aFace.q().getY() + dy), aFace.nx(), aFace.ny());
            for (PlanFace aPart : edge.getFreeParts(walls))
            {
                rails.add(new PlacedNode.Rail(new Point2D.Double(aPart.p().getX() - dx, aPart.p().getY() - dy),
                        new Point2D.Double(aPart.q().getX() - dx, aPart.q().getY() - dy), foot, foot));
            }
        }
        return rails;
    }

    private final RoofNode roof;

    private final PlanLevel level;

    /** How far before a door its threshold is looked for */
    private static final double STEP = 60;

    private static final double INSET = 8;

    private static final double LOWEST_RAIL = 40;
}
