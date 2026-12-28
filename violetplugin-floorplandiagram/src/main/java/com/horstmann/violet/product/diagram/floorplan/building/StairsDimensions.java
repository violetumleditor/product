package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Area;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * The dimensions of a staircase and of where it stands: its sides, but those against a wall, and how far they are from the walls in
 * front of them; outside, how far it is from the end of the facade.
 */
final class StairsDimensions
{
    /**
     * @param name tells it from the others of the staircase
     * @param offset how far beside the line measured the dimension is written, 0 for upon it
     */
    private record Line(String name, Point2D from, Point2D to, double offset)
    {
    }

    /**
     * A side of the box around the staircase, in its own coordinates
     *
     * @param nx direction away from the staircase
     */
    private record Side(Point2D from, Point2D to, double nx, double ny)
    {
        Point2D at(double share, double away)
        {
            return new Point2D.Double(this.from.getX() + (this.to.getX() - this.from.getX()) * share + this.nx * away,
                    this.from.getY() + (this.to.getY() - this.from.getY()) * share + this.ny * away);
        }
    }

    StairsDimensions(StairsNode staircase)
    {
        this.staircase = staircase;
        PlanLevel level = staircase.getLevel();
        if (level == null)
        {
            return;
        }
        this.isOutside = staircase.isOutside();
        this.obstacles = level.getWallLayout().getSolidUnion();
        this.rooms = level.getWallLayout().getRooms();
        this.shape = staircase.getOwnShape();
        level.getPlatforms().forEach(aPlatform -> this.platforms.add(aPlatform.getArea()));
        Rectangle2D box = this.shape.getBounds2D();
        Point2D topLeft = new Point2D.Double(box.getMinX(), box.getMinY());
        Point2D topRight = new Point2D.Double(box.getMaxX(), box.getMinY());
        Point2D bottomLeft = new Point2D.Double(box.getMinX(), box.getMaxY());
        Point2D bottomRight = new Point2D.Double(box.getMaxX(), box.getMaxY());
        Side foot = new Side(bottomLeft, bottomRight, 0, 1);
        Side back = new Side(topLeft, topRight, 0, -1);
        Side left = new Side(topLeft, bottomLeft, -1, 0);
        Side right = new Side(topRight, bottomRight, 1, 0);
        StairsKind kind = staircase.getKind();
        Side flight = kind == StairsKind.STRAIGHT || kind == StairsKind.SPIRAL ? null : getFootOfFlight();
        if (flight != null)
        {
            addSize("flight", flight, NEAR);
        }
        Side along = choose(foot, back);
        if (along != null)
        {
            addSize("along", along, isSameWay(flight, along) ? FAR : NEAR);
        }
        Side across = kind == StairsKind.SPIRAL && along != null ? null : choose(right, left);
        if (across != null)
        {
            addSize("across", across, isSameWay(flight, across) ? FAR : NEAR);
        }
        if (this.isOutside)
        {
            addPlaceOnFacade(box);
        }
        else
        {
            for (Side aSide : new Side[] { foot, back, left, right })
            {
                addDistance(aSide == foot ? "foot" : aSide == back ? "back" : aSide == left ? "left" : "right", aSide);
            }
        }
    }

    /**
     * @return the front of the first step, where one walks: the width of the stairs is told there
     */
    private Side getFootOfFlight()
    {
        StairsLayout.Step first = this.staircase.getLayout().getSteps().get(0);
        Point2D front = first.getFrontMiddle();
        Point2D back = first.getBackMiddle();
        double length = Math.max(1e-6, front.distance(back));
        return new Side(first.left().get(0), first.right().get(0), (front.getX() - back.getX()) / length, (front.getY() - back.getY()) / length);
    }

    private boolean isSameWay(Side flight, Side side)
    {
        return flight != null && flight.nx() * side.nx() + flight.ny() * side.ny() > 0.7;
    }

    /**
     * @return the first side standing against no wall, null if both do: the walls tell its size then
     */
    private Side choose(Side first, Side second)
    {
        return !isAgainstWall(first) ? first : !isAgainstWall(second) ? second : null;
    }

    private boolean isAgainstWall(Side side)
    {
        int touching = 0;
        int all = 0;
        for (double aShare : PROBES)
        {
            if (isReachingSide(side, aShare))
            {
                all++;
                touching += isBlocked(toPlan(side.at(aShare, BESIDE))) ? 1 : 0;
            }
        }
        return touching * 2 > all;
    }

    /**
     * @return true if the staircase goes up to the side of its box there
     */
    private boolean isReachingSide(Side side, double share)
    {
        return this.shape.contains(side.at(share, -1));
    }

    private boolean isBlocked(Point2D point)
    {
        return this.obstacles.contains(point) || this.platforms.stream().anyMatch(aPlatform -> aPlatform.contains(point))
                || !this.isOutside && !this.rooms.isEmpty() && this.rooms.stream().noneMatch(aRoom -> aRoom.contains(point));
    }

    private void addSize(String name, Side side, double offset)
    {
        Point2D from = toPlan(side.from());
        Point2D to = toPlan(side.to());
        Point2D away = toPlan(side.at(0, 1));
        // The left normal of the line measured
        double normal = (to.getY() - from.getY()) * (away.getX() - from.getX()) - (to.getX() - from.getX()) * (away.getY() - from.getY());
        this.lines.add(new Line(name, from, to, normal > 0 ? offset : -offset));
    }

    /**
     * How far a side is from the wall in front of it, measured at a quarter of its length so as to stay off the text in its middle
     */
    private void addDistance(String name, Side side)
    {
        if (isAgainstWall(side))
        {
            return;
        }
        for (double aShare : PROBES)
        {
            Point2D p = toPlan(side.at(aShare, 0));
            Point2D beside = toPlan(side.at(aShare, BESIDE));
            if (!isReachingSide(side, aShare) || isBlocked(beside))
            {
                continue;
            }
            Point2D end = toPlan(side.at(aShare, LONGEST));
            for (Area aRoom : this.rooms)
            {
                if (aRoom.contains(beside))
                {
                    List<double[]> free = PlanGeometry.getInsideIntervals(beside, end, aRoom);
                    if (free.isEmpty() || free.get(0)[0] > 1e-6)
                    {
                        continue; // exactly on the side of the room, which lies behind
                    }
                    double reached = free.get(0)[1];
                    this.lines.add(new Line(name, p, new Point2D.Double(beside.getX() + (end.getX() - beside.getX()) * reached,
                            beside.getY() + (end.getY() - beside.getY()) * reached), 0));
                    return;
                }
            }
        }
    }

    /**
     * How far it is from the nearest end of the facade
     */
    private void addPlaceOnFacade(Rectangle2D box)
    {
        PlanFace face = this.staircase.findBackFace();
        if (face == null)
        {
            return;
        }
        double a = face.getAlong(this.staircase.toPlan(box.getMinX(), 0));
        double b = face.getAlong(this.staircase.toPlan(box.getMaxX(), 0));
        double before = Math.min(a, b);
        double after = Math.max(a, b);
        double away = Math.min(ON_FACADE, box.getHeight() / 2);
        boolean isAtStart = before <= face.getLength() - after;
        double from = isAtStart ? 0 : after;
        double to = isAtStart ? before : face.getLength();
        if (to - from > BESIDE)
        {
            this.lines.add(new Line("facade", move(face.getPoint(from), face, away), move(face.getPoint(to), face, away), 0));
        }
    }

    private Point2D move(Point2D p, PlanFace face, double away)
    {
        return new Point2D.Double(p.getX() + face.nx() * away, p.getY() + face.ny() * away);
    }

    private Point2D toPlan(Point2D own)
    {
        return this.staircase.toPlan(own.getX(), own.getY());
    }

    void draw(Graphics2D g2)
    {
        for (Line aLine : this.lines)
        {
            Point2D[] drawn = PlanDrawing.getDimensionLine(aLine.from(), aLine.to(), aLine.offset());
            Color ink = this.staircase.getLevel().getDimensionStyles().getInk(g2, null,
                    this.staircase.getId().getValue() + ":" + aLine.name(), drawn[0], drawn[1]);
            if (ink == null)
            {
                continue;
            }
            if (aLine.offset() == 0)
            {
                PlanDrawing.drawInsideDimension(g2, aLine.from(), aLine.to(), TEXT_SIZE, ink);
                continue;
            }
            PlanDrawing.drawDimensionLine(g2, aLine.from(), aLine.to(), aLine.offset(), ink);
            double length = aLine.from().distance(aLine.to());
            double nx = (aLine.to().getY() - aLine.from().getY()) / length;
            double ny = -(aLine.to().getX() - aLine.from().getX()) / length;
            double away = aLine.offset() + Math.signum(aLine.offset()) * TEXT_SIZE * 0.75;
            Point2D center = new Point2D.Double((aLine.from().getX() + aLine.to().getX()) / 2 + nx * away,
                    (aLine.from().getY() + aLine.to().getY()) / 2 + ny * away);
            PlanDrawing.drawText(g2, PlanDrawing.formatCentimeters(length), TEXT_SIZE, false, center,
                    PlanDrawing.getReadableAngle(Math.atan2(-nx, ny) + Math.PI), ink);
        }
    }

    /**
     * @return the place they take, null without any
     */
    Rectangle2D getBounds()
    {
        Rectangle2D bounds = null;
        for (Line aLine : this.lines)
        {
            Rectangle2D r = new Rectangle2D.Double(aLine.from().getX(), aLine.from().getY(), 0, 0);
            r.add(aLine.to());
            double room = FAR + 2 * TEXT_SIZE;
            r.setRect(r.getX() - room, r.getY() - room, r.getWidth() + 2 * room, r.getHeight() + 2 * room);
            bounds = bounds == null ? r : bounds.createUnion(r);
        }
        return bounds;
    }

    /**
     * @return the lengths written, in cm
     */
    List<Double> getLengths()
    {
        List<Double> lengths = new ArrayList<Double>();
        this.lines.forEach(aLine -> lengths.add(aLine.from().distance(aLine.to())));
        return lengths;
    }

    private final StairsNode staircase;

    private boolean isOutside;

    private Area obstacles;

    private List<Area> rooms;

    private Area shape;

    private final List<Area> platforms = new ArrayList<Area>();

    private final List<Line> lines = new ArrayList<Line>();

    private static final double[] PROBES = { 0.25, 0.75, 0.5, 0.1, 0.9 };

    /** Nearer than this a wall is against it */
    private static final double BESIDE = 1.5;

    private static final double NEAR = 14;

    /** Beyond another dimension */
    private static final double FAR = 38;

    private static final double LONGEST = 3000;

    private static final double ON_FACADE = 20;

    private static final double TEXT_SIZE = 11;
}
