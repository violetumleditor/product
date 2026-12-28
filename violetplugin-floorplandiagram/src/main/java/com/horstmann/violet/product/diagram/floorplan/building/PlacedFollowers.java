package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

import com.horstmann.violet.product.diagram.abstracts.IGraph;

/**
 * What stands outside against some walls about to move (terraces, balconies, steps), and the steps standing against these terraces, as
 * they are before the walls move. Once these have moved, {@link #follow()} brings them along: each stays at the same place before its
 * wall, as the doors in it do, and turns with it.
 */
final class PlacedFollowers
{
    /**
     * @param walls the walls that may move
     */
    PlacedFollowers(IGraph graph, List<WallNode> walls)
    {
        if (!(graph instanceof PlanSheet))
        {
            return;
        }
        for (PlatformNode aPlatform : PlacedNode.findAll((PlanSheet) graph, PlatformNode.class))
        {
            addAgainstWall(aPlatform, walls);
        }
        int platformCount = this.followers.size();
        for (StairsNode aStaircase : PlacedNode.findAll((PlanSheet) graph, StairsNode.class))
        {
            PlatformNode platform = aStaircase.isOutside() ? aStaircase.findPlatform() : null;
            if (platform == null)
            {
                addAgainstWall(aStaircase, walls);
                continue;
            }
            for (int i = 0; i < platformCount; i++)
            {
                if (this.followers.get(i).node == platform)
                {
                    Follower follower = new Follower(aStaircase);
                    follower.platform = platform;
                    follower.place = platform.toOwn(aStaircase.getAnchor());
                    follower.angle = aStaircase.getAngle() - platform.getAngle();
                    this.followers.add(follower);
                }
            }
        }
        PlacedNode.findAll((PlanSheet) graph, CanopyNode.class).forEach(aNode -> addAgainstWall(aNode, walls));
        PlacedNode.findAll((PlanSheet) graph, StandingNode.class).forEach(aNode -> addAgainstWall(aNode, walls));
        this.before = PlanStateEdit.getStates(getNodes());
    }

    /**
     * An element, and where it stands before its wall or its terrace
     */
    private static final class Follower
    {
        Follower(PlacedNode node)
        {
            this.node = node;
        }

        final PlacedNode node;

        WallNode wall;

        Point2D wallStart;

        Point2D wallEnd;

        PlatformNode platform;

        /** Place of its anchor, along its wall and across it, or in the coordinates of its terrace */
        Point2D place;

        /** Its angle from the one of its wall or terrace */
        double angle;
    }

    private void addAgainstWall(PlacedNode node, List<WallNode> walls)
    {
        Point2D back = node.findBackFace() == null ? null : node.getBackMiddle();
        for (WallNode aWall : back == null ? List.<WallNode> of() : walls)
        {
            Point2D place = aWall.getPlaceOf(back);
            double lowest = 0;
            double highest = 0;
            for (double[] aLayer : aWall.getLayers())
            {
                lowest = Math.min(lowest, Math.min(aLayer[0], aLayer[1]));
                highest = Math.max(highest, Math.max(aLayer[0], aLayer[1]));
            }
            boolean isOnFace = Math.min(Math.abs(place.getY() - lowest), Math.abs(place.getY() - highest)) < TOUCHING;
            boolean isAlong = Math.abs(Math.sin(Math.toRadians(node.getAngle() - getAngle(aWall)))) < 0.02;
            if (isOnFace && isAlong && place.getX() > -TOUCHING && place.getX() < aWall.getStartOnGraph().distance(aWall.getEndOnGraph()) + TOUCHING)
            {
                Follower follower = new Follower(node);
                follower.wall = aWall;
                follower.wallStart = aWall.getStartOnGraph();
                follower.wallEnd = aWall.getEndOnGraph();
                follower.place = aWall.getPlaceOf(node.getAnchor());
                follower.angle = node.getAngle() - getAngle(aWall);
                this.followers.add(follower);
                return;
            }
        }
    }

    private double getAngle(WallNode wall)
    {
        Point2D start = wall.getStartOnGraph();
        Point2D end = wall.getEndOnGraph();
        return Math.toDegrees(Math.atan2(end.getY() - start.getY(), end.getX() - start.getX()));
    }

    /**
     * Brings them along, once the walls are at their new places
     */
    void follow()
    {
        for (int i = 0; i < this.followers.size(); i++)
        {
            Follower aFollower = this.followers.get(i);
            aFollower.node.setUndoState(this.before.get(i));
            if (aFollower.platform != null)
            {
                aFollower.node.setAngle(aFollower.platform.getAngle() + aFollower.angle);
                aFollower.node.layAt(aFollower.platform.toPlan(aFollower.place.getX(), aFollower.place.getY()));
                continue;
            }
            Point2D start = aFollower.wall.getStartOnGraph();
            Point2D end = aFollower.wall.getEndOnGraph();
            if (start.distance(aFollower.wallStart) < UNMOVED && end.distance(aFollower.wallEnd) < UNMOVED)
            {
                continue;
            }
            double length = Math.max(1e-9, start.distance(end));
            double dx = (end.getX() - start.getX()) / length;
            double dy = (end.getY() - start.getY()) / length;
            // As the openings of the wall: when its start alone moves, they stay where they are
            boolean isStartAlone = start.distance(aFollower.wallStart) >= UNMOVED && end.distance(aFollower.wallEnd) < UNMOVED;
            double along = aFollower.place.getX() + (isStartAlone ? length - aFollower.wallStart.distance(aFollower.wallEnd) : 0);
            // Never beyond the ends of a shortened wall
            along = Math.max(0, Math.min(length, along));
            double across = aFollower.place.getY();
            aFollower.node.setAngle(aFollower.angle + getAngle(aFollower.wall));
            aFollower.node.layAt(PlanGeometry.clean(new Point2D.Double(start.getX() + dx * along - dy * across, start.getY() + dy * along + dx * across)));
        }
    }

    List<PlacedNode> getNodes()
    {
        List<PlacedNode> nodes = new ArrayList<PlacedNode>();
        this.followers.forEach(aFollower -> nodes.add(aFollower.node));
        return nodes;
    }

    /**
     * @return their states before the walls moved, in the same order
     */
    List<Object> getStatesBefore()
    {
        return this.before;
    }

    private final List<Follower> followers = new ArrayList<Follower>();

    private List<Object> before = new ArrayList<Object>();

    private static final double TOUCHING = 2;

    private static final double UNMOVED = 1e-6;
}
