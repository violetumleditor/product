package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.node.IUndoableStateNode;

/**
 * The roofs carried by some walls about to move, as they are before they move: once the walls are at their new places,
 * {@link #follow()} brings along the sides of the roofs lying on them, the slopes, overhangs and starts staying what they are. A
 * roof going into another one (the roof of a bay, a gable on a facade) keeps its end at the same place of this one: on its ridge.
 * What lies on a slope follows the foot of this slope, but for the chimneys, which go through the house.
 */
final class RoofFollowers
{
    /**
     * @param graph the plan of the walls
     * @param moved the walls that may move
     */
    RoofFollowers(IGraph graph, List<WallNode> moved)
    {
        IBuilding building = graph instanceof PlanLevel ? ((PlanLevel) graph).getBuilding() : null;
        PlanRoofs plan = building == null ? null : building.getRoofs();
        if (plan == null || moved.isEmpty() || plan.getRoofNodes().isEmpty())
        {
            return;
        }
        List<WallNode> walls = WallLinks.findWalls(graph);
        for (RoofNode aRoof : plan.getRoofNodes())
        {
            if (aRoof.findLevel() == graph)
            {
                this.roofs.add(new Roof(aRoof, walls));
            }
        }
        for (Roof aRoof : this.roofs)
        {
            findHost(aRoof);
        }
        this.roofs.removeIf(aRoof -> !isFollowing(aRoof, moved) && (aRoof.host == null || !isFollowing(aRoof.host, moved)));
        for (RoofElementNode anElement : plan.getElements())
        {
            addElement(anElement);
        }
        this.roofs.forEach(aRoof -> this.nodes.add(aRoof.node));
        this.elements.forEach(anElement -> this.nodes.add(anElement.node));
        this.before = PlanStateEdit.getStates(this.nodes);
    }

    /**
     * A wall under a side of a roof
     */
    private static final class Carrier
    {
        WallNode wall;

        /** Distance of the side from the line of the wall, along its normal */
        double offset;

        Point2D start;

        Point2D end;

        /**
         * @return how it moved, null if it turned or changed its length
         */
        Point2D getShift()
        {
            double x = this.wall.getStartOnGraph().getX() - this.start.getX();
            double y = this.wall.getStartOnGraph().getY() - this.start.getY();
            boolean isWhole = this.wall.getEndOnGraph().distance(this.end.getX() + x, this.end.getY() + y) < UNMOVED;
            return isWhole ? new Point2D.Double(x, y) : null;
        }
    }

    /**
     * A roof, and what each of its sides lies on
     */
    private static final class Roof
    {
        Roof(RoofNode node, List<WallNode> walls)
        {
            this.node = node;
            this.outline = node.getOutlineOnGraph();
            for (int i = 0; i < this.outline.size(); i++)
            {
                List<Carrier> carriers = new ArrayList<Carrier>();
                for (WallNode aWall : walls)
                {
                    Carrier carrier = findCarrier(aWall, getCorner(i), getCorner(i + 1));
                    if (carrier != null)
                    {
                        carriers.add(carrier);
                    }
                }
                this.carriers.add(carriers);
            }
        }

        private Carrier findCarrier(WallNode wall, Point2D p, Point2D q)
        {
            Point2D from = wall.getPlaceOf(p);
            Point2D to = wall.getPlaceOf(q);
            double shared = Math.min(wall.getDistance(), Math.max(from.getX(), to.getX())) - Math.max(0, Math.min(from.getX(), to.getX()));
            if (Math.abs(from.getY() - to.getY()) > TOUCHING || shared < SHORTEST)
            {
                return null;
            }
            double[] faces = wall.getFaceOffsets();
            for (double anOffset : new double[] { 0, faces[0], faces[1] })
            {
                if (Math.abs(from.getY() - anOffset) < TOUCHING)
                {
                    Carrier carrier = new Carrier();
                    carrier.wall = wall;
                    carrier.offset = from.getY();
                    carrier.start = wall.getStartOnGraph();
                    carrier.end = wall.getEndOnGraph();
                    return carrier;
                }
            }
            return null;
        }

        Point2D getCorner(int i)
        {
            return this.outline.get(Math.floorMod(i, this.outline.size()));
        }

        Point2D getMiddle(int side)
        {
            return new Point2D.Double((getCorner(side).getX() + getCorner(side + 1).getX()) / 2,
                    (getCorner(side).getY() + getCorner(side + 1).getY()) / 2);
        }

        /**
         * @return the direction of a side, the inside of the roof on its right
         */
        Point2D getDirection(int side)
        {
            double length = Math.max(1e-9, getCorner(side).distance(getCorner(side + 1)));
            return new Point2D.Double((getCorner(side + 1).getX() - getCorner(side).getX()) / length,
                    (getCorner(side + 1).getY() - getCorner(side).getY()) / length);
        }

        final RoofNode node;

        /** Before the walls move */
        final List<Point2D> outline;

        final List<List<Carrier>> carriers = new ArrayList<List<Carrier>>();

        /** The roof it goes into, null if none, and the side it goes into it by */
        Roof host;

        int back;
    }

    /**
     * What lies on a slope
     */
    private static final class Element
    {
        RoofElementNode node;

        Roof roof;

        /** The side its slope rises from, -1 if it doesn't follow it */
        int side = -1;

        Point2D anchor;
    }

    private void findHost(Roof roof)
    {
        for (Roof anOther : this.roofs)
        {
            for (int i = 0; i < roof.outline.size() && anOther != roof && anOther.host != roof; i++)
            {
                if (roof.carriers.get(i).isEmpty() && !roof.node.getSides().get(i).isSloping()
                        && RoofFitter.isGoingInto(roof.outline, i, anOther.outline))
                {
                    roof.host = anOther;
                    roof.back = i;
                }
            }
        }
    }

    private boolean isFollowing(Roof roof, List<WallNode> moved)
    {
        return roof.carriers.stream().flatMap(List::stream).anyMatch(aCarrier -> moved.contains(aCarrier.wall));
    }

    private void addElement(RoofElementNode node)
    {
        RoofModel.Host host = node.findHost();
        for (Roof aRoof : host == null ? List.<Roof> of() : this.roofs)
        {
            if (aRoof.node != host.body().getRoof())
            {
                continue;
            }
            Element element = new Element();
            element.node = node;
            element.roof = aRoof;
            element.anchor = node.getAnchor();
            int[] side = aRoof.node.getTurn() == 0 ? aRoof.node.findSide(host.body().getPlanes().indexOf(host.plane())) : null;
            element.side = side == null || node.getKind() == RoofElementKind.CHIMNEY ? -1 : side[0];
            this.elements.add(element);
        }
    }

    /**
     * Brings them along, once the walls are at their new places
     */
    void follow()
    {
        for (int i = 0; i < this.nodes.size(); i++)
        {
            this.nodes.get(i).setUndoState(this.before.get(i));
        }
        for (Roof aRoof : this.roofs)
        {
            if (aRoof.host == null)
            {
                follow(aRoof);
            }
        }
        // They go into the others
        for (Roof aRoof : this.roofs)
        {
            if (aRoof.host != null)
            {
                follow(aRoof);
            }
        }
        this.elements.forEach(this::follow);
    }

    /**
     * @return how the whole roof moved with all its walls, null if they didn't move together
     */
    private Point2D getShift(Roof roof)
    {
        Point2D shift = roof.host == null ? null : getShift(roof.host);
        if (roof.host != null && shift == null)
        {
            return null;
        }
        for (List<Carrier> someCarriers : roof.carriers)
        {
            for (Carrier aCarrier : someCarriers)
            {
                Point2D itsShift = aCarrier.getShift();
                if (itsShift == null || shift != null && shift.distance(itsShift) > UNMOVED)
                {
                    return null;
                }
                shift = itsShift;
            }
        }
        return shift;
    }

    private void follow(Roof roof)
    {
        Point2D shift = getShift(roof);
        List<Point2D> corners = new ArrayList<Point2D>();
        if (shift != null)
        {
            roof.outline.forEach(p -> corners.add(new Point2D.Double(p.getX() + shift.getX(), p.getY() + shift.getY())));
        }
        else
        {
            int count = roof.outline.size();
            List<Point2D[]> lines = new ArrayList<Point2D[]>();
            for (int i = 0; i < count; i++)
            {
                lines.add(findLine(roof, i));
            }
            for (int i = 0; i < count; i++)
            {
                Point2D[] line = lines.get(i);
                Point2D[] former = lines.get((i + count - 1) % count);
                Point2D corner = PlanGeometry.intersect(former[0], former[1], line[0], line[1]);
                if (corner == null)
                {
                    return;
                }
                corners.add(new Point2D.Double(Math.round(corner.getX() * 100) / 100.0, Math.round(corner.getY() * 100) / 100.0));
            }
            for (int i = 0; i < count; i++)
            {
                Point2D direction = roof.getDirection(i);
                Point2D p = corners.get(i);
                Point2D q = corners.get((i + 1) % count);
                if ((q.getX() - p.getX()) * direction.getX() + (q.getY() - p.getY()) * direction.getY() < SHORTEST)
                {
                    return; // nothing left of this side
                }
            }
        }
        if (!corners.equals(roof.outline))
        {
            roof.node.setOutlineOnGraph(corners);
        }
    }

    /**
     * @return a point of the line of a side, and its direction
     */
    private Point2D[] findLine(Roof roof, int side)
    {
        Point2D direction = roof.getDirection(side);
        Point2D middle = roof.getMiddle(side);
        if (roof.host != null && roof.back == side)
        {
            return new Point2D[] { findPlaceInHost(roof, middle, direction), direction };
        }
        Point2D[] line = new Point2D[] { middle, direction };
        Point2D out = new Point2D.Double(direction.getY(), -direction.getX());
        double farthest = -Double.MAX_VALUE;
        // On several walls in line, the one lying the farthest out: every room stays covered
        for (Carrier aCarrier : roof.carriers.get(side))
        {
            Point2D start = aCarrier.wall.getStartOnGraph();
            Point2D end = aCarrier.wall.getEndOnGraph();
            boolean isUnmoved = start.distance(aCarrier.start) < UNMOVED && end.distance(aCarrier.end) < UNMOVED;
            double length = Math.max(1e-9, start.distance(end));
            double dx = (end.getX() - start.getX()) / length;
            double dy = (end.getY() - start.getY()) / length;
            Point2D onSide = new Point2D.Double(start.getX() - dy * aCarrier.offset, start.getY() + dx * aCarrier.offset);
            Point2D along = new Point2D.Double(dx, dy);
            Point2D place = isUnmoved ? middle : PlanGeometry.intersect(middle, out, onSide, along);
            if (place == null)
            {
                continue;
            }
            double distance = (place.getX() - middle.getX()) * out.getX() + (place.getY() - middle.getY()) * out.getY();
            if (distance > farthest)
            {
                farthest = distance;
                line = new Point2D[] { place, isUnmoved ? direction : along };
            }
        }
        return line;
    }

    /**
     * @return where the end of a roof lies in the one it goes into: at the same share of its depth
     */
    private Point2D findPlaceInHost(Roof roof, Point2D middle, Point2D direction)
    {
        Point2D in = new Point2D.Double(-direction.getY(), direction.getX());
        double[] former = getExtent(roof.host.outline, in);
        double[] current = getExtent(roof.host.node.getOutlineOnGraph(), in);
        double place = middle.getX() * in.getX() + middle.getY() * in.getY();
        double share = (place - former[0]) / Math.max(1e-9, former[1] - former[0]);
        double shift = current[0] + share * (current[1] - current[0]) - place;
        return new Point2D.Double(middle.getX() + in.getX() * shift, middle.getY() + in.getY() * shift);
    }

    private double[] getExtent(List<Point2D> outline, Point2D direction)
    {
        double[] extent = { Double.MAX_VALUE, -Double.MAX_VALUE };
        for (Point2D p : outline)
        {
            double place = p.getX() * direction.getX() + p.getY() * direction.getY();
            extent[0] = Math.min(extent[0], place);
            extent[1] = Math.max(extent[1], place);
        }
        return extent;
    }

    private void follow(Element element)
    {
        Point2D shift = getShift(element.roof);
        Point2D anchor = element.anchor;
        if (shift != null)
        {
            anchor = new Point2D.Double(anchor.getX() + shift.getX(), anchor.getY() + shift.getY());
        }
        else if (element.side >= 0)
        {
            List<Point2D> corners = element.roof.node.getOutlineOnGraph();
            Point2D p = element.roof.getCorner(element.side);
            Point2D direction = element.roof.getDirection(element.side);
            double x = anchor.getX() - p.getX();
            double y = anchor.getY() - p.getY();
            double along = x * direction.getX() + y * direction.getY();
            double up = -x * direction.getY() + y * direction.getX();
            Point2D foot = new Point2D.Double(p.getX() + direction.getX() * along, p.getY() + direction.getY() * along);
            Point2D start = corners.get(element.side);
            Point2D end = corners.get((element.side + 1) % corners.size());
            Point2D newDirection = new Point2D.Double((end.getX() - start.getX()) / start.distance(end), (end.getY() - start.getY()) / start.distance(end));
            Point2D newFoot = PlanGeometry.intersect(foot, new Point2D.Double(-direction.getY(), direction.getX()), start, newDirection);
            if (newFoot == null)
            {
                return;
            }
            anchor = new Point2D.Double(newFoot.getX() - newDirection.getY() * up, newFoot.getY() + newDirection.getX() * up);
        }
        if (anchor.distance(element.anchor) > UNMOVED)
        {
            element.node.layAt(PlanGeometry.clean(anchor));
        }
    }

    /**
     * @return the roofs and what lies on them, which may change
     */
    List<INode> getNodes()
    {
        List<INode> all = new ArrayList<INode>();
        this.nodes.forEach(aNode -> all.add((INode) aNode));
        return all;
    }

    /**
     * @return their states before the walls moved, in the same order
     */
    List<Object> getStatesBefore()
    {
        return this.before;
    }

    private final List<Roof> roofs = new ArrayList<Roof>();

    private final List<Element> elements = new ArrayList<Element>();

    /** The roofs, then the elements */
    private final List<IUndoableStateNode> nodes = new ArrayList<IUndoableStateNode>();

    private List<Object> before = new ArrayList<Object>();

    private static final double TOUCHING = 2;

    private static final double SHORTEST = 10;

    private static final double UNMOVED = 1e-6;
}
