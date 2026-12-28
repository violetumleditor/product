package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.undo.AbstractUndoableEdit;
import javax.swing.undo.UndoableEdit;

import com.horstmann.violet.product.diagram.abstracts.Id;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;

/**
 * What the menu of the walls does to the selected ones: links them (brings their ends to each other), unlinks them (each then
 * moves alone), splits one in two and merges those in line into one. Each change is made at once and given back as an undoable edit, null if nothing changed.
 */
public class WallEditor
{
    /**
     * @param sheet the plan
     * @param walls the selected walls
     */
    public WallEditor(PlanSheet sheet, List<WallNode> walls)
    {
        this.sheet = sheet;
        this.walls = walls;
    }

    /**
     * An end of a wall
     */
    private record WallEnd(WallNode wall, boolean isStart)
    {
    }

    /**
     * Where two walls are brought together: the ends that move, and their common place
     */
    private record Meeting(List<WallEnd> ends, Point2D place)
    {
    }

    /**
     * @return true if the two walls selected aren't linked to each other, or if some ends unlinked by the user still touch
     */
    public boolean canLink()
    {
        return !findEndsToLinkAgain().isEmpty() || (this.walls.size() == 2
                && findLinkedEnds(this.walls.get(0), this.walls.get(1)).isEmpty() && findMeeting() != null);
    }

    /**
     * @return the ends by which two walls are linked (that of the second one at a corner)
     */
    private List<WallEnd> findLinkedEnds(WallNode a, WallNode b)
    {
        List<WallEnd> ends = new ArrayList<WallEnd>();
        for (boolean isStart : new boolean[] { true, false })
        {
            if (b.isLinkedAtCorner(isStart, a, true) || b.isLinkedAtCorner(isStart, a, false) || b.isLinkedAlong(isStart, a))
            {
                ends.add(new WallEnd(b, isStart));
            }
            if (a.isLinkedAlong(isStart, b))
            {
                ends.add(new WallEnd(a, isStart));
            }
        }
        return ends;
    }

    /**
     * @return the unlinked ends touching each other: among the selected walls, or around the single one
     */
    private List<WallEnd> findEndsToLinkAgain()
    {
        List<WallEnd> found = new ArrayList<WallEnd>();
        List<WallNode> others = this.walls.size() == 1 ? WallLinks.findWalls(this.sheet) : this.walls;
        for (WallNode aWall : this.walls)
        {
            for (WallNode anotherWall : others)
            {
                if (aWall == anotherWall)
                {
                    continue;
                }
                for (boolean isStart : new boolean[] { true, false })
                {
                    addUnlinkedEnd(found, aWall, isStart, anotherWall);
                    addUnlinkedEnd(found, anotherWall, isStart, aWall);
                }
            }
        }
        return found;
    }

    private void addUnlinkedEnd(List<WallEnd> found, WallNode wall, boolean isStart, WallNode touched)
    {
        WallEnd end = new WallEnd(wall, isStart);
        if (wall.isUnlinked(isStart) && wall.isTouching(isStart, touched) && !found.contains(end))
        {
            found.add(end);
        }
    }

    /**
     * Links the selected walls: those unlinked where they touch are linked again; else the nearest ends of two walls are brought
     * to where their lines meet, or the end of one of them onto the other when they meet along it
     */
    public UndoableEdit link()
    {
        List<WallEnd> toLinkAgain = findEndsToLinkAgain();
        if (!toLinkAgain.isEmpty())
        {
            return setUnlinked(toLinkAgain, false);
        }
        if (!canLink())
        {
            return null;
        }
        Meeting meeting = findMeeting();
        WallLinks links = new WallLinks(this.sheet, this.walls);
        for (WallNode aWall : this.walls)
        {
            Point2D start = aWall.getStartOnGraph();
            Point2D end = aWall.getEndOnGraph();
            for (WallEnd anEnd : meeting.ends)
            {
                if (anEnd.wall == aWall)
                {
                    start = anEnd.isStart ? meeting.place : start;
                    end = anEnd.isStart ? end : meeting.place;
                }
            }
            links.moveEnds(aWall, start, end);
        }
        links.follow();
        links.settle();
        for (WallEnd anEnd : meeting.ends)
        {
            anEnd.wall.setUnlinked(anEnd.isStart, false);
        }
        return toEdit(links.createEdit());
    }

    private UndoableEdit toEdit(PlanStateEdit edit)
    {
        return edit.isChanging() ? edit : null;
    }

    private UndoableEdit setUnlinked(List<WallEnd> ends, boolean isUnlinked)
    {
        List<WallNode> changed = new ArrayList<WallNode>();
        for (WallEnd anEnd : ends)
        {
            if (!changed.contains(anEnd.wall))
            {
                changed.add(anEnd.wall);
            }
        }
        List<Object> before = PlanStateEdit.getStates(changed);
        for (WallEnd anEnd : ends)
        {
            anEnd.wall.setUnlinked(anEnd.isStart, isUnlinked);
        }
        return toEdit(new PlanStateEdit(changed, before));
    }

    /**
     * @return how both selected walls meet, null if they can't
     */
    private Meeting findMeeting()
    {
        WallNode a = this.walls.get(0);
        WallNode b = this.walls.get(1);
        if (a.getDistance() < 1 || b.getDistance() < 1)
        {
            return null;
        }
        Point2D directionA = getDirection(a);
        Point2D directionB = getDirection(b);
        double sine = Math.abs(directionA.getX() * directionB.getY() - directionA.getY() * directionB.getX());
        Meeting meeting;
        if (sine < PARALLEL_SINE)
        {
            meeting = findMeetingOfParallels(a, b);
        }
        else
        {
            Point2D crossing = PlanGeometry.intersect(a.getStartOnGraph(), directionA, b.getStartOnGraph(), directionB);
            double margin = Math.max(a.getThickness(), b.getThickness());
            boolean isAlongA = isWithin(a, crossing, margin);
            boolean isAlongB = isWithin(b, crossing, margin);
            if (isAlongA == isAlongB)
            {
                meeting = new Meeting(List.of(findNearestEnd(a, crossing), findNearestEnd(b, crossing)), crossing);
            }
            else
            {
                meeting = isAlongA ? findMeetingAlong(b, a, crossing) : findMeetingAlong(a, b, crossing);
            }
        }
        for (WallEnd anEnd : meeting.ends)
        {
            if (anEnd.wall.getEnd(!anEnd.isStart).distance(meeting.place) < 1)
            {
                return null; // nothing would be left of that wall
            }
        }
        return meeting;
    }

    private Point2D getDirection(WallNode wall)
    {
        Point2D start = wall.getStartOnGraph();
        Point2D end = wall.getEndOnGraph();
        double length = start.distance(end);
        return new Point2D.Double((end.getX() - start.getX()) / length, (end.getY() - start.getY()) / length);
    }

    private boolean isWithin(WallNode wall, Point2D point, double margin)
    {
        double along = wall.getPlaceOf(point).getX();
        return along > margin && along < wall.getDistance() - margin;
    }

    /**
     * Two walls in line meet halfway; beside each other, the end of the second one goes onto the end of the first one
     */
    private Meeting findMeetingOfParallels(WallNode a, WallNode b)
    {
        WallEnd nearestOfA = null;
        WallEnd nearestOfB = null;
        double nearest = Double.MAX_VALUE;
        for (WallEnd anEndOfA : getFreeEnds(a))
        {
            for (WallEnd anEndOfB : getFreeEnds(b))
            {
                double distance = a.getEnd(anEndOfA.isStart).distance(b.getEnd(anEndOfB.isStart));
                if (distance < nearest)
                {
                    nearest = distance;
                    nearestOfA = anEndOfA;
                    nearestOfB = anEndOfB;
                }
            }
        }
        Point2D placeOfA = a.getEnd(nearestOfA.isStart);
        Point2D placeOfB = b.getEnd(nearestOfB.isStart);
        if (Math.abs(a.getPlaceOf(placeOfB).getY()) >= 1)
        {
            return new Meeting(List.of(nearestOfB), placeOfA);
        }
        return new Meeting(List.of(nearestOfA, nearestOfB),
                new Point2D.Double((placeOfA.getX() + placeOfB.getX()) / 2, (placeOfA.getY() + placeOfB.getY()) / 2));
    }

    /**
     * A wall stops on another one: a partition on its face, a bearing wall in its blocks, through the insulation
     */
    private Meeting findMeetingAlong(WallNode wall, WallNode host, Point2D crossing)
    {
        WallEnd end = findNearestEnd(wall, crossing);
        double[] faces = host.getFaceOffsets();
        double low = faces[0];
        double high = faces[1];
        if (wall.getKind() != WallKind.PARTITION)
        {
            for (double[] aLayer : host.getLayers())
            {
                if (aLayer[2] == WallNode.MATERIAL_BLOCK)
                {
                    low = aLayer[0];
                    high = aLayer[1];
                }
            }
        }
        boolean isFromHigh = host.getPlaceOf(wall.getEnd(!end.isStart)).getY() > (faces[0] + faces[1]) / 2;
        double offset = isFromHigh ? high : low;
        Point2D start = host.getStartOnGraph();
        Point2D direction = getDirection(host);
        Point2D onFace = new Point2D.Double(start.getX() - direction.getY() * offset, start.getY() + direction.getX() * offset);
        Point2D place = PlanGeometry.intersect(crossing, getDirection(wall), onFace, direction);
        return new Meeting(List.of(end), place == null ? crossing : place);
    }

    private WallEnd findNearestEnd(WallNode wall, Point2D point)
    {
        WallEnd nearest = null;
        for (WallEnd anEnd : getFreeEnds(wall))
        {
            if (nearest == null || wall.getEnd(anEnd.isStart).distance(point) < wall.getEnd(nearest.isStart).distance(point))
            {
                nearest = anEnd;
            }
        }
        return nearest;
    }

    /**
     * @return the ends of a wall linked to nothing yet, both if there is none
     */
    private List<WallEnd> getFreeEnds(WallNode wall)
    {
        List<WallEnd> ends = new ArrayList<WallEnd>();
        for (boolean isStart : new boolean[] { true, false })
        {
            if (!wall.isLinked(isStart))
            {
                ends.add(new WallEnd(wall, isStart));
            }
        }
        return ends.isEmpty() ? List.of(new WallEnd(wall, true), new WallEnd(wall, false)) : ends;
    }

    public boolean canUnlink()
    {
        return !findEndsToUnlink().isEmpty();
    }

    /**
     * @return the ends linking the selected walls to each other; for a single wall, or walls not linked to each other, the ends
     *         linking them to any wall
     */
    private List<WallEnd> findEndsToUnlink()
    {
        List<WallEnd> ends = new ArrayList<WallEnd>();
        for (int i = 0; i < this.walls.size(); i++)
        {
            for (int j = i + 1; j < this.walls.size(); j++)
            {
                ends.addAll(findLinkedEnds(this.walls.get(i), this.walls.get(j)));
            }
        }
        if (!ends.isEmpty())
        {
            return ends;
        }
        for (WallNode aWall : this.walls)
        {
            for (WallNode anotherWall : WallLinks.findWalls(this.sheet))
            {
                if (anotherWall != aWall)
                {
                    ends.addAll(findLinkedEnds(anotherWall, aWall));
                }
            }
        }
        return ends;
    }

    /**
     * Unlinks the selected walls from each other, or the single one from all the others: they stay where they are, and each then
     * moves alone
     */
    public UndoableEdit unlink()
    {
        return setUnlinked(findEndsToUnlink(), true);
    }

    public boolean canSplit()
    {
        return this.walls.size() == 1 && findCut(this.walls.get(0)) != null;
    }

    /**
     * @return where a wall is cut in two, from its start: its middle, or the nearest place beside the openings lying there; null
     *         if there is none
     */
    private Double findCut(WallNode wall)
    {
        double length = wall.getDistance();
        double middle = Math.round(length / 2);
        List<OpeningNode> openings = new ArrayList<OpeningNode>();
        List<Double> places = new ArrayList<Double>();
        places.add(middle);
        for (INode aChild : wall.getChildren())
        {
            if (aChild instanceof OpeningNode)
            {
                OpeningNode opening = (OpeningNode) aChild;
                openings.add(opening);
                places.add(opening.getOffsetAlong());
                places.add(opening.getOffsetAlong() + opening.getWidth());
            }
        }
        Double best = null;
        for (double aPlace : places)
        {
            boolean isFree = aPlace >= SHORTEST_PIECE && aPlace <= length - SHORTEST_PIECE;
            for (OpeningNode anOpening : openings)
            {
                isFree &= aPlace <= anOpening.getOffsetAlong() || aPlace >= anOpening.getOffsetAlong() + anOpening.getWidth();
            }
            if (isFree && (best == null || Math.abs(aPlace - middle) < Math.abs(best - middle)))
            {
                best = aPlace;
            }
        }
        return best;
    }

    /**
     * Splits the selected wall in two walls linked to each other, each keeping its openings
     */
    public UndoableEdit split()
    {
        if (!canSplit())
        {
            return null;
        }
        WallNode wall = this.walls.get(0);
        SplitEdit edit = new SplitEdit(this.sheet, wall, findCut(wall));
        edit.split();
        return edit;
    }

    /**
     * Splits a wall, puts it back in one piece, splits it again
     */
    private static final class SplitEdit extends AbstractUndoableEdit
    {
        SplitEdit(PlanSheet sheet, WallNode wall, double cut)
        {
            this.sheet = sheet;
            this.wall = wall;
            this.cut = cut;
            this.before = wall.getUndoState();
            this.children = new ArrayList<INode>(wall.getChildren());
            for (INode aChild : this.children)
            {
                if (aChild instanceof OpeningNode && ((OpeningNode) aChild).getOffsetAlong() >= cut)
                {
                    this.movedOpenings.add((OpeningNode) aChild);
                }
            }
            this.second = wall.clone();
            this.second.setId(new Id());
            this.second.getChildren().clear();
            this.second.setGraph(sheet);
            this.secondBefore = this.second.getUndoState();
        }

        void split()
        {
            Point2D start = this.wall.getStartOnGraph();
            Point2D end = this.wall.getEndOnGraph();
            double ratio = this.cut / start.distance(end);
            Point2D middle = new Point2D.Double(start.getX() + (end.getX() - start.getX()) * ratio,
                    start.getY() + (end.getY() - start.getY()) * ratio);
            List<Double> offsets = new ArrayList<Double>();
            for (OpeningNode anOpening : this.movedOpenings)
            {
                offsets.add(anOpening.getOffsetAlong() - this.cut);
            }
            this.sheet.changeParent(this.second, null, -1);
            this.second.setUndoState(this.secondBefore);
            this.second.setEndsOnGraph(middle, end);
            this.second.setUnlinked(true, false);
            this.second.keepInsideDimensions(this.cut, Double.MAX_VALUE, -this.cut);
            for (int i = 0; i < this.movedOpenings.size(); i++)
            {
                this.second.addChild(this.movedOpenings.get(i), i);
                this.movedOpenings.get(i).setPosition(offsets.get(i));
            }
            this.wall.setEndsOnGraph(start, middle);
            this.wall.setUnlinked(false, false);
            this.wall.keepInsideDimensions(0, this.cut, 0);
        }

        @Override
        public void undo()
        {
            super.undo();
            for (int i = 0; i < this.children.size(); i++)
            {
                this.wall.addChild(this.children.get(i), i);
            }
            this.sheet.removeNode(this.second);
            this.wall.setUndoState(this.before);
            show(this.sheet);
        }

        @Override
        public void redo()
        {
            super.redo();
            split();
            show(this.sheet);
        }

        private final PlanSheet sheet;

        private final WallNode wall;

        private final WallNode second;

        private final double cut;

        private final Object before;

        private final Object secondBefore;

        private final List<INode> children;

        /** The openings going to the second piece */
        private final List<OpeningNode> movedOpenings = new ArrayList<OpeningNode>();
    }

    /**
     * @return true if the selected walls are of the same kind, in line, each touching the next one, their thickness on the same
     *         side
     */
    public boolean canMerge()
    {
        if (this.walls.size() < 2)
        {
            return false;
        }
        WallNode main = findLongest();
        List<double[]> intervals = new ArrayList<double[]>();
        for (WallNode aWall : this.walls)
        {
            Point2D start = main.getPlaceOf(aWall.getStartOnGraph());
            Point2D end = main.getPlaceOf(aWall.getEndOnGraph());
            boolean isInLine = Math.abs(start.getY()) < IN_LINE && Math.abs(end.getY()) < IN_LINE;
            boolean isSameSide = aWall.getKind() != WallKind.EXTERIOR || !isInsideTurned(main, aWall);
            if (aWall.getKind() != main.getKind() || aWall.getDistance() < 1 || !isInLine || !isSameSide)
            {
                return false;
            }
            intervals.add(new double[] { Math.min(start.getX(), end.getX()), Math.max(start.getX(), end.getX()) });
        }
        intervals.sort((a, b) -> Double.compare(a[0], b[0]));
        double reached = intervals.get(0)[1];
        for (double[] anInterval : intervals)
        {
            if (anInterval[0] > reached + IN_LINE)
            {
                return false;
            }
            reached = Math.max(reached, anInterval[1]);
        }
        return true;
    }

    /**
     * @return the wall giving its properties (thickness, height, dimensions) to the merged one
     */
    private WallNode findLongest()
    {
        WallNode longest = this.walls.get(0);
        for (WallNode aWall : this.walls)
        {
            longest = aWall.getDistance() > longest.getDistance() + IN_LINE ? aWall : longest;
        }
        return longest;
    }

    /**
     * @return true if two walls in line were drawn in opposite ways
     */
    private static boolean isReversed(WallNode main, WallNode wall)
    {
        return main.getPlaceOf(wall.getEndOnGraph()).getX() < main.getPlaceOf(wall.getStartOnGraph()).getX();
    }

    /**
     * @return true if the inside of two walls in line isn't on the same side
     */
    private static boolean isInsideTurned(WallNode main, WallNode wall)
    {
        return main.getInsideSign() != (isReversed(main, wall) ? -wall.getInsideSign() : wall.getInsideSign());
    }

    /**
     * Merges the selected walls into the longest one, which takes their openings, each staying where it is
     */
    public UndoableEdit merge()
    {
        if (!canMerge())
        {
            return null;
        }
        MergeEdit edit = new MergeEdit(this.sheet, this.walls, findLongest());
        edit.merge();
        return edit;
    }

    /**
     * Merges walls in line, puts them back, merges them again
     */
    private static final class MergeEdit extends AbstractUndoableEdit
    {
        MergeEdit(PlanSheet sheet, List<WallNode> walls, WallNode main)
        {
            this.sheet = sheet;
            this.walls = new ArrayList<WallNode>(walls);
            this.main = main;
            this.before = PlanStateEdit.getStates(walls);
            for (WallNode aWall : walls)
            {
                this.children.add(new ArrayList<INode>(aWall.getChildren()));
            }
        }

        void merge()
        {
            WallEnd first = new WallEnd(this.main, true);
            WallEnd last = new WallEnd(this.main, false);
            for (WallNode aWall : this.walls)
            {
                for (boolean isStart : new boolean[] { true, false })
                {
                    double along = this.main.getPlaceOf(aWall.getEnd(isStart)).getX();
                    first = along < getAlong(first) - UNMOVED ? new WallEnd(aWall, isStart) : first;
                    last = along > getAlong(last) + UNMOVED ? new WallEnd(aWall, isStart) : last;
                }
            }
            double origin = getAlong(first);
            Point2D start = first.wall.getEnd(first.isStart);
            Point2D end = last.wall.getEnd(last.isStart);
            boolean isStartUnlinked = first.wall.isUnlinked(first.isStart);
            boolean isEndUnlinked = last.wall.isUnlinked(last.isStart);
            // Where each opening goes, before anything moves
            List<OpeningNode> openings = new ArrayList<OpeningNode>();
            List<Double> offsets = new ArrayList<Double>();
            this.turnedOpenings.clear();
            this.movedStarts.clear();
            this.movedEnds.clear();
            for (WallNode aWall : this.walls)
            {
                double wallStart = this.main.getPlaceOf(aWall.getStartOnGraph()).getX() - origin;
                boolean isReversed = isReversed(this.main, aWall);
                for (INode aChild : aWall.getChildren())
                {
                    if (aChild instanceof OpeningNode)
                    {
                        OpeningNode opening = (OpeningNode) aChild;
                        openings.add(opening);
                        offsets.add(isReversed ? wallStart - opening.getOffsetAlong() - opening.getWidth()
                                : wallStart + opening.getOffsetAlong());
                        if (isInsideTurned(this.main, aWall))
                        {
                            this.turnedOpenings.add(opening);
                        }
                    }
                }
                if (aWall == this.main)
                {
                    aWall.keepInsideDimensions(-Double.MAX_VALUE, Double.MAX_VALUE, -origin);
                }
                else if (!isReversed)
                {
                    // Drawn the other way, its faces are exchanged: its dimensions go back to their places
                    aWall.keepInsideDimensions(-Double.MAX_VALUE, Double.MAX_VALUE, wallStart);
                    this.main.addInsideDimensions(aWall);
                }
            }
            this.main.setEndsOnGraph(start, end);
            this.main.setUnlinked(true, isStartUnlinked);
            this.main.setUnlinked(false, isEndUnlinked);
            for (int i = 0; i < openings.size(); i++)
            {
                if (openings.get(i).getParent() != this.main)
                {
                    this.main.addChild(openings.get(i), this.main.getChildren().size());
                }
                openings.get(i).setPosition(offsets.get(i));
            }
            turnOpenings();
            moveLinks();
            for (WallNode aWall : this.walls)
            {
                if (aWall != this.main)
                {
                    this.sheet.removeNode(aWall);
                }
            }
        }

        private double getAlong(WallEnd end)
        {
            return this.main.getPlaceOf(end.wall.getEnd(end.isStart)).getX();
        }

        private void turnOpenings()
        {
            for (OpeningNode anOpening : this.turnedOpenings)
            {
                anOpening.setOutward(!anOpening.getOutward());
            }
        }

        /**
         * The links to the notes go to the merged wall
         */
        private void moveLinks()
        {
            for (IEdge anEdge : this.sheet.getAllEdges())
            {
                INode start = anEdge.getStartNode();
                INode end = anEdge.getEndNode();
                if (start != this.main && this.walls.contains(start))
                {
                    this.movedStarts.put(anEdge, start);
                    anEdge.setStartNode(this.main);
                }
                if (end != this.main && this.walls.contains(end))
                {
                    this.movedEnds.put(anEdge, end);
                    anEdge.setEndNode(this.main);
                }
            }
        }

        @Override
        public void undo()
        {
            super.undo();
            for (WallNode aWall : this.walls)
            {
                if (aWall != this.main)
                {
                    this.sheet.changeParent(aWall, null, -1);
                }
            }
            this.movedStarts.forEach(IEdge::setStartNode);
            this.movedEnds.forEach(IEdge::setEndNode);
            turnOpenings();
            for (int i = 0; i < this.walls.size(); i++)
            {
                for (int j = 0; j < this.children.get(i).size(); j++)
                {
                    this.walls.get(i).addChild(this.children.get(i).get(j), j);
                }
            }
            for (int i = 0; i < this.walls.size(); i++)
            {
                this.walls.get(i).setUndoState(this.before.get(i));
            }
            show(this.sheet);
        }

        @Override
        public void redo()
        {
            super.redo();
            merge();
            show(this.sheet);
        }

        private final PlanSheet sheet;

        private final List<WallNode> walls;

        /** The wall that stays */
        private final WallNode main;

        private final List<Object> before;

        /** The openings of each wall */
        private final List<List<INode>> children = new ArrayList<List<INode>>();

        /** The openings of walls drawn the other way: their inside is the outside of the merged wall */
        private final List<OpeningNode> turnedOpenings = new ArrayList<OpeningNode>();

        private final Map<IEdge, INode> movedStarts = new IdentityHashMap<IEdge, INode>();

        private final Map<IEdge, INode> movedEnds = new IdentityHashMap<IEdge, INode>();

        private static final double UNMOVED = 1e-6;
    }

    /**
     * An undone or redone change is seen: its sheet is shown
     */
    private static void show(PlanSheet sheet)
    {
        if (sheet.getBuilding() != null)
        {
            sheet.getBuilding().activate(sheet);
        }
    }

    private final PlanSheet sheet;

    private final List<WallNode> walls;

    /** Walls nearer than this, in cm, are in line and touch each other */
    private static final double IN_LINE = 1;

    /** Sine of the angle under which two walls never meet */
    private static final double PARALLEL_SINE = 0.05;

    /** No piece of a split wall is shorter, in cm */
    private static final double SHORTEST_PIECE = 10;
}
