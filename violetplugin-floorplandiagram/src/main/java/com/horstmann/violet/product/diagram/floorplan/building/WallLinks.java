package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.node.IUndoableStateNode;

/**
 * The walls linked to some walls about to move, as they are before they move: the ends lying on the same corner, and the ends
 * stopping on a wall (a partition against an exterior wall). Once the walls have moved, {@link #follow()} brings these ends
 * along, so the plan stays closed: an end goes with its corner, an end stopping on a wall slides along its own line until that
 * wall. What stands outside against these walls follows too ({@link PlacedFollowers}), and the
 * roofs they carry ({@link RoofFollowers}). Every step of a gesture starts again from the beginning, so no rounding adds up.
 */
public class WallLinks
{
    /**
     * @param graph the plan
     * @param moved the walls about to move
     */
    public WallLinks(IGraph graph, List<WallNode> moved)
    {
        this.walls = findWalls(graph);
        this.changed.addAll(moved);
        findFollowers(moved.size());
        this.placed = new PlacedFollowers(graph, new ArrayList<WallNode>(this.changed));
        this.roofs = new RoofFollowers(graph, new ArrayList<WallNode>(this.changed));
        rememberUnlinkedEnds();
        this.before = PlanStateEdit.getStates(this.changed);
        for (WallNode aWall : this.changed)
        {
            this.starts.add(aWall.getStartOnGraph());
            this.ends.add(aWall.getEndOnGraph());
        }
        findAttic(graph);
    }

    /**
     * The outside walls of the rooms under the roof stand on those of the level below: they go with them, partitions included
     */
    private void findAttic(IGraph graph)
    {
        PlanLevel level = graph instanceof PlanLevel ? (PlanLevel) graph : null;
        PlanLevel above = level == null ? null : level.getLevelAbove();
        if (above == null || !above.isAttic())
        {
            return;
        }
        List<WallNode> standing = new ArrayList<WallNode>();
        for (WallNode aWall : findWalls(above))
        {
            for (int i = 0; i < this.followingCount && aWall.getKind() == WallKind.EXTERIOR; i++)
            {
                if (aWall.getStartOnGraph().distance(this.starts.get(i)) < SAME_PLACE && aWall.getEndOnGraph().distance(this.ends.get(i)) < SAME_PLACE)
                {
                    standing.add(aWall);
                    this.carriers.add(this.changed.get(i));
                    break;
                }
            }
        }
        this.attic = standing.isEmpty() ? null : new WallLinks(above, standing);
    }

    /**
     * @return the walls of a plan
     */
    public static List<WallNode> findWalls(IGraph graph)
    {
        List<WallNode> walls = new ArrayList<WallNode>();
        if (graph != null)
        {
            for (INode aNode : graph.getAllNodes())
            {
                if (aNode instanceof WallNode)
                {
                    walls.add((WallNode) aNode);
                }
            }
        }
        return walls;
    }

    /**
     * An end of a wall that doesn't move by itself, linked to a wall that may move
     */
    private static final class Follower
    {
        WallNode wall;

        boolean isStart;

        WallNode host;

        /** True if it lies on a corner of its host, false if it stops along it */
        boolean isAtCorner;

        /** That corner is the start of its host */
        boolean isHostStart;

        /** Distance from the line of its host, when it stops along it */
        double across;
    }

    /**
     * Finds the ends linked to the moved walls, then those stopping on the walls following them
     */
    private void findFollowers(int movedCount)
    {
        for (int i = 0; i < this.changed.size(); i++)
        {
            WallNode host = this.changed.get(i);
            for (WallNode aWall : this.walls)
            {
                int index = this.changed.indexOf(aWall);
                if (aWall == host || (index >= 0 && index < movedCount))
                {
                    continue; // moves by itself
                }
                for (boolean isStart : new boolean[] { true, false })
                {
                    Follower follower = isFollowing(aWall, isStart) ? null : createFollower(aWall, isStart, host, i < movedCount);
                    if (follower == null)
                    {
                        continue;
                    }
                    this.followers.add(follower);
                    if (!this.changed.contains(aWall))
                    {
                        this.changed.add(aWall);
                    }
                }
            }
        }
        this.movedCount = movedCount;
        this.followingCount = this.changed.size();
    }

    private Follower createFollower(WallNode wall, boolean isStart, WallNode host, boolean isHostMoved)
    {
        Follower follower = new Follower();
        follower.wall = wall;
        follower.isStart = isStart;
        follower.host = host;
        for (boolean isHostStart : new boolean[] { true, false })
        {
            // The corners of a wall that only follows are already those of a moved wall
            if (isHostMoved && wall.isLinkedAtCorner(isStart, host, isHostStart))
            {
                follower.isAtCorner = true;
                follower.isHostStart = isHostStart;
                return follower;
            }
        }
        if (wall.isLinkedAlong(isStart, host))
        {
            follower.across = host.getPlaceOf(wall.getEnd(isStart)).getY();
            return follower;
        }
        return null;
    }

    private boolean isFollowing(WallNode wall, boolean isStart)
    {
        for (Follower aFollower : this.followers)
        {
            if (aFollower.wall == wall && aFollower.isStart == isStart)
            {
                return true;
            }
        }
        return false;
    }

    /**
     * An end unlinked by the user, with the walls it touches: it is unlinked from these only, see {@link WallLinks#settle()}
     */
    private static final class UnlinkedEnd
    {
        WallNode wall;

        boolean isStart;

        final List<WallNode> touchedWalls = new ArrayList<WallNode>();
    }

    private void rememberUnlinkedEnds()
    {
        for (WallNode aWall : this.walls)
        {
            for (boolean isStart : new boolean[] { true, false })
            {
                if (!aWall.isUnlinked(isStart))
                {
                    continue;
                }
                UnlinkedEnd end = new UnlinkedEnd();
                end.wall = aWall;
                end.isStart = isStart;
                for (WallNode anotherWall : this.walls)
                {
                    if (anotherWall != aWall && aWall.isTouching(isStart, anotherWall))
                    {
                        end.touchedWalls.add(anotherWall);
                    }
                }
                this.unlinkedEnds.add(end);
                if (!this.changed.contains(aWall))
                {
                    this.changed.add(aWall);
                }
            }
        }
    }

    /**
     * @return the moved walls, then those that may change with them
     */
    public List<WallNode> getChangedWalls()
    {
        return this.changed;
    }

    /**
     * @return everything that may change: these walls, what stands outside against them, and the roofs they carry
     */
    public List<INode> getChangedNodes()
    {
        List<INode> nodes = new ArrayList<INode>(this.changed);
        nodes.addAll(this.placed.getNodes());
        nodes.addAll(this.roofs.getNodes());
        nodes.addAll(this.attic == null ? List.of() : this.attic.getChangedNodes());
        return nodes;
    }

    /**
     * Moves the ends of a wall from where they were at the beginning; its openings stay where they are when only its start moves
     */
    public void moveEnds(WallNode wall, Point2D start, Point2D end)
    {
        int index = this.changed.indexOf(wall);
        Point2D formerStart = this.starts.get(index);
        Point2D formerEnd = this.ends.get(index);
        wall.setUndoState(this.before.get(index));
        wall.setEndsOnGraph(start, end);
        if (formerStart.distance(start) > UNMOVED && formerEnd.distance(end) <= UNMOVED)
        {
            wall.shiftAlong(start.distance(end) - formerStart.distance(formerEnd));
        }
    }

    /**
     * Brings the linked ends along, once the moved walls are at their new places
     */
    public void follow()
    {
        // Twice: a wall may stop on another one that follows too, later in the list
        for (int pass = 0; pass < 2; pass++)
        {
            for (int i = this.movedCount; i < this.followingCount; i++)
            {
                follow(i);
            }
        }
        this.placed.follow();
        this.roofs.follow();
        if (this.attic != null)
        {
            for (int i = 0; i < this.carriers.size(); i++)
            {
                this.attic.moveEnds(this.attic.changed.get(i), this.carriers.get(i).getStartOnGraph(), this.carriers.get(i).getEndOnGraph());
            }
            this.attic.follow();
        }
    }

    private void follow(int index)
    {
        WallNode wall = this.changed.get(index);
        Point2D start = this.starts.get(index);
        Point2D end = this.ends.get(index);
        Point2D newStart = start;
        Point2D newEnd = end;
        for (Follower aFollower : this.followers)
        {
            if (aFollower.wall == wall)
            {
                Point2D place = aFollower.isAtCorner ? aFollower.host.getEnd(aFollower.isHostStart)
                        : findPlaceAlong(aFollower, start, end);
                newStart = aFollower.isStart ? place : newStart;
                newEnd = aFollower.isStart ? newEnd : place;
            }
        }
        boolean isKept = newStart.distance(newEnd) >= 1;
        moveEnds(wall, isKept ? newStart : start, isKept ? newEnd : end);
    }

    /**
     * @return where an end stopping along its host goes: on the line of its wall, at the same depth in the host; where it was if
     *         the host isn't there any more
     */
    private Point2D findPlaceAlong(Follower follower, Point2D start, Point2D end)
    {
        Point2D former = follower.isStart ? start : end;
        Point2D other = follower.isStart ? end : start;
        Point2D hostStart = follower.host.getStartOnGraph();
        Point2D hostEnd = follower.host.getEndOnGraph();
        double length = Math.max(hostStart.distance(hostEnd), 1e-9);
        double dx = (hostEnd.getX() - hostStart.getX()) / length;
        double dy = (hostEnd.getY() - hostStart.getY()) / length;
        Point2D onHost = new Point2D.Double(hostStart.getX() - dy * follower.across, hostStart.getY() + dx * follower.across);
        double formerX = former.getX() - other.getX();
        double formerY = former.getY() - other.getY();
        Point2D place = PlanGeometry.intersect(former, new Point2D.Double(formerX, formerY), onHost, new Point2D.Double(dx, dy));
        if (place == null)
        {
            return former;
        }
        double along = follower.host.getPlaceOf(place).getX();
        double beyond = follower.host.getThickness();
        boolean isSameWay = (place.getX() - other.getX()) * formerX + (place.getY() - other.getY()) * formerY > 0;
        if (along < -beyond || along > length + beyond || !isSameWay || place.distance(other) < 1
                || place.distance(former) < UNMOVED)
        {
            return former;
        }
        return place;
    }

    /**
     * Once the gesture is done: an unlinked end taken away from the walls it was unlinked from has nothing more to remember, it
     * links again with what it is brought onto
     */
    public void settle()
    {
        for (UnlinkedEnd anEnd : this.unlinkedEnds)
        {
            boolean isStillTouching = false;
            for (WallNode aTouchedWall : anEnd.touchedWalls)
            {
                isStillTouching |= anEnd.wall.isTouching(anEnd.isStart, aTouchedWall);
            }
            if (!isStillTouching)
            {
                anEnd.wall.setUnlinked(anEnd.isStart, false);
            }
        }
    }

    /**
     * @return the undoable edit of what changed since the beginning
     */
    public PlanStateEdit createEdit()
    {
        List<IUndoableStateNode> nodes = new ArrayList<IUndoableStateNode>();
        List<Object> states = new ArrayList<Object>();
        addStates(nodes, states);
        return new PlanStateEdit(nodes, states);
    }

    private void addStates(List<IUndoableStateNode> nodes, List<Object> states)
    {
        nodes.addAll(this.changed);
        nodes.addAll(this.placed.getNodes());
        this.roofs.getNodes().forEach(aNode -> nodes.add((IUndoableStateNode) aNode));
        states.addAll(this.before);
        states.addAll(this.placed.getStatesBefore());
        states.addAll(this.roofs.getStatesBefore());
        if (this.attic != null)
        {
            this.attic.addStates(nodes, states);
        }
    }

    private final List<WallNode> walls;

    /** The moved walls, then those following them, then the others having an unlinked end */
    private final List<WallNode> changed = new ArrayList<WallNode>();

    /** The terraces, balconies and steps standing against them */
    private final PlacedFollowers placed;

    /** The roofs lying on them */
    private final RoofFollowers roofs;

    private int movedCount;

    /** How many of them move or follow */
    private int followingCount;

    private final List<Follower> followers = new ArrayList<Follower>();

    private final List<UnlinkedEnd> unlinkedEnds = new ArrayList<UnlinkedEnd>();

    /** The changed walls at the beginning, in the same order: their states and their ends */
    private final List<Object> before;

    private final List<Point2D> starts = new ArrayList<Point2D>();

    private final List<Point2D> ends = new ArrayList<Point2D>();

    /** The walls of the rooms under the roof standing on moved ones, null if there are none */
    private WallLinks attic;

    /** The walls carrying the moved ones of {@link #attic}, in the same order */
    private final List<WallNode> carriers = new ArrayList<WallNode>();

    private static final double SAME_PLACE = 0.5;

    private static final double UNMOVED = 1e-6;
}
