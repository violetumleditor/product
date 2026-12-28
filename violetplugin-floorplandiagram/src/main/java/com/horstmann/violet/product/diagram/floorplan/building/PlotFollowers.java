package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

/**
 * What stands along the sides of a plot about to change (fences, hedges, parking spaces): each stays at the same distance from the
 * corners of its side, a fence or a hedge taking most of the side getting longer or shorter with it
 */
final class PlotFollowers
{
    private record Place(StandingNode node, int side, double ahead, double fromStart, double fromEnd, boolean isStretched)
    {
    }

    PlotFollowers(PlotNode plot)
    {
        this.plot = plot;
        for (StandingNode aNode : PlacedNode.findAll((PlanSheet) plot.getGraph(), StandingNode.class))
        {
            for (int i = 0; i < plot.getCorners().size(); i++)
            {
                PlanFace side = plot.getSide(i);
                Point2D back = aNode.getBackMiddle();
                double along = side.getAlong(back);
                double half = aNode.getWidth() / 2.0;
                if (Math.abs(side.getAhead(back)) < NEAR && along > 0 && along < side.getLength()
                        && aNode.isSameAngle(side.getAngle(), aNode.getAngle()))
                {
                    this.places.add(new Place(aNode, i, side.getAhead(back), along - half, side.getLength() - along - half,
                            aNode.isStretchedAlongItsSide() && 2 * half > side.getLength() / 2));
                    break;
                }
            }
        }
        for (GroundLevelNode aLevel : PlacedNode.findAll((PlanSheet) plot.getGraph(), GroundLevelNode.class))
        {
            for (int i = 0; i < plot.getCorners().size(); i++)
            {
                PlanFace side = plot.getSide(i);
                if (side.getDistance(aLevel.getAnchor()) < ON_SIDE)
                {
                    this.levels.add(new LevelPlace(aLevel, i, Math.max(0, Math.min(1, side.getAlong(aLevel.getAnchor()) / side.getLength()))));
                    break;
                }
            }
        }
    }

    /**
     * A level of the ground told on a side
     *
     * @param share how far along, 0 for its first corner, 1 for its last one
     */
    private record LevelPlace(GroundLevelNode node, int side, double share)
    {
    }

    List<PlacedNode> getNodes()
    {
        List<PlacedNode> nodes = new ArrayList<PlacedNode>();
        this.levels.forEach(aPlace -> nodes.add(aPlace.node()));
        this.places.forEach(aPlace -> nodes.add(aPlace.node()));
        return nodes;
    }

    void follow()
    {
        for (LevelPlace aPlace : this.levels)
        {
            PlanFace side = this.plot.getSide(aPlace.side());
            aPlace.node().layAt(PlanGeometry.clean(side.getPoint(aPlace.share() * side.getLength())));
        }
        for (Place aPlace : this.places)
        {
            PlanFace side = this.plot.getSide(aPlace.side());
            if (aPlace.isStretched())
            {
                aPlace.node().setWidth((int) Math.round(side.getLength() - aPlace.fromStart() - aPlace.fromEnd()));
            }
            double half = aPlace.node().getWidth() / 2.0;
            double along = aPlace.isStretched() || aPlace.fromStart() <= aPlace.fromEnd() ? aPlace.fromStart() + half
                    : side.getLength() - aPlace.fromEnd() - half;
            Point2D foot = side.getPoint(along);
            aPlace.node().setAngle(side.getAngle());
            aPlace.node().layAt(PlanGeometry.clean(
                    new Point2D.Double(foot.getX() + side.nx() * aPlace.ahead(), foot.getY() + side.ny() * aPlace.ahead())));
        }
    }

    private final PlotNode plot;

    private final List<Place> places = new ArrayList<Place>();

    private final List<LevelPlace> levels = new ArrayList<LevelPlace>();

    private static final double ON_SIDE = 1;

    private static final double NEAR = FenceNode.THICKNESS + 5;
}
