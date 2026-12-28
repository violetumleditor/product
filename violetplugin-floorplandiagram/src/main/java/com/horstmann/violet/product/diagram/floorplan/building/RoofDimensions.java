package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * The dimensions of what is laid on the roofs: along each facade or slope, the distances between its elements and up to its ends,
 * the width of each one over its height (depth of a chimney, nothing for a roof window, which has its size written on it), and how far up the slope it starts from the
 * wall. The gable of a facade, or the roof of a wing, is one of these elements: it is measured on the roof it goes into.
 */
final class RoofDimensions
{
    /**
     * What lies on a roof, measured along two directions: across the slope, then up the slope
     *
     * @param id tells it from the others
     * @param host the roof it lies on
     * @param foot where this roof starts below it, on its wall
     */
    private record Item(String id, RoofNode host, double upX, double upY, double from, double to, double foot, double front, double back,
            double hostFrom, double hostTo, double lowest, double height)
    {
        boolean isOnFacade()
        {
            return this.front - this.foot < ON_FACADE;
        }

        /**
         * @return true if its distance to the other one may be told: both on the facade, or beside each other on the slope, where a
         *         gable of the facade counts too
         */
        boolean isBeside(Item other)
        {
            return this.host == other.host && this.upX * other.upX + this.upY * other.upY > 0.999
                    && (isOnFacade() ? other.isOnFacade() : this.front - ON_SLOPE < other.back && other.front < this.back);
        }

        Point2D getPoint(double across, double up)
        {
            return new Point2D.Double(-this.upY * across + this.upX * up, this.upX * across + this.upY * up);
        }
    }

    /**
     * @param row the line it is written on with others, null if it is alone
     * @param key tells it from the others
     * @param offset how far beside the line measured the dimension is written, 0 for upon it
     * @param below written on the other side of the line, 0 for nothing
     */
    private record Line(String row, String key, Point2D from, Point2D to, double offset, double below)
    {
    }

    RoofDimensions(PlanRoofs roofs)
    {
        this.roofs = roofs;
        this.model = roofs.getRoofModel();
        for (RoofNode aRoof : roofs.getRoofNodes())
        {
            if (aRoof.getDimensions())
            {
                addRoof(aRoof, roofs.getRoofNodes());
            }
        }
        for (RoofElementNode anElement : roofs.getElements())
        {
            RoofModel.Host host = anElement.getDimensions() ? anElement.findHost() : null;
            if (host != null)
            {
                List<Point2D> corners = anElement.getOutline(host);
                addItem(anElement.getId().getValue(), host.body().getRoof(), corners.get(0), corners.get(1), corners.get(2),
                        anElement.getKind() == RoofElementKind.SKYLIGHT ? 0 : anElement.getHeight(), List.of());
            }
        }
        for (Item anItem : this.items)
        {
            addLines(anItem);
        }
    }

    /**
     * @return the side of a roof lying in another one, -1 if it doesn't go into it
     */
    static int findEndIn(RoofNode roof, RoofNode host)
    {
        List<Point2D> outline = roof.getOutlineOnGraph();
        for (int i = 0; i < outline.size() && host != roof; i++)
        {
            if (RoofFitter.isGoingInto(outline, i, host.getOutlineOnGraph()))
            {
                return i;
            }
        }
        return -1;
    }

    private void addRoof(RoofNode roof, List<RoofNode> roofs)
    {
        for (RoofNode aHost : roofs)
        {
            int end = findEndIn(roof, aHost);
            if (end >= 0 && this.model.getLevel(aHost) == this.model.getLevel(roof))
            {
                List<Point2D> outline = roof.getOutlineOnGraph();
                Point2D left = outline.get((end + 2) % 4);
                Point2D right = outline.get((end + 3) % 4);
                RoofBody body = this.model.getBody(roof);
                double eaves = Math.min(body.getTop(left.getX(), left.getY()), body.getTop(right.getX(), right.getY()));
                // Its wall goes up through the eaves of the other one
                eaves = Math.min(eaves, this.model.getLevel(aHost).getElevation() + aHost.getStart() + eaves
                        - this.model.getLevel(roof).getElevation() - roof.getStart());
                addItem(roof.getId().getValue(), aHost, left, right, findSeenEnd(roof, left, right, outline.get(end)), this.model.getRidgeAltitude(body) - eaves, body.getDomain().getPoints());
                return;
            }
        }
    }

    /**
     * @return the point the farthest from its front where a roof still comes out of the one it goes into
     */
    private Point2D findSeenEnd(RoofNode roof, Point2D left, Point2D right, Point2D end)
    {
        Point2D farthest = null;
        for (RoofPiece aPiece : this.model.getVisiblePieces(roof))
        {
            for (Point2D p : aPiece.getPoints())
            {
                boolean isBehind = Line2D.relativeCCW(left.getX(), left.getY(), right.getX(), right.getY(), p.getX(), p.getY()) == Line2D
                        .relativeCCW(left.getX(), left.getY(), right.getX(), right.getY(), end.getX(), end.getY());
                if (isBehind && (farthest == null || Line2D.ptLineDist(left.getX(), left.getY(), right.getX(), right.getY(), p.getX(),
                        p.getY()) > Line2D.ptLineDist(left.getX(), left.getY(), right.getX(), right.getY(), farthest.getX(), farthest.getY())))
                {
                    farthest = p;
                }
            }
        }
        return farthest == null ? end : farthest;
    }

    /**
     * @param left an end of its front
     * @param right the other one
     * @param behind a point of its back
     * @param overhangs what it covers, if more than its walls
     */
    private void addItem(String id, RoofNode host, Point2D left, Point2D right, Point2D behind, double height, List<Point2D> overhangs)
    {
        double width = left.distance(right);
        if (width < 1)
        {
            return;
        }
        double upX = -(right.getY() - left.getY()) / width;
        double upY = (right.getX() - left.getX()) / width;
        double front = left.getX() * upX + left.getY() * upY;
        double back = behind.getX() * upX + behind.getY() * upY;
        if (back < front)
        {
            upX = -upX;
            upY = -upY;
            front = -front;
            back = -back;
        }
        double a = left.getY() * upX - left.getX() * upY;
        double b = right.getY() * upX - right.getX() * upY;
        Item item = new Item(id, host, upX, upY, Math.min(a, b), Math.max(a, b), 0, front, back, 0, 0, 0, height);
        double[] up = getRange(host, item.getPoint((a + b) / 2, 0), upX, upY);
        if (up == null)
        {
            return;
        }
        double level = Math.max(front, up[0]) + 1;
        double[] across = getRange(host, item.getPoint(0, level), -upY, upX);
        if (across == null)
        {
            return;
        }
        double lowest = Math.min(front, up[0]);
        List<Point2D> covered = new ArrayList<Point2D>(this.model.getBody(host).getDomain().getPoints());
        covered.addAll(overhangs);
        for (Point2D p : covered)
        {
            lowest = Math.min(lowest, p.getX() * upX + p.getY() * upY);
        }
        this.items.add(new Item(id, host, upX, upY, item.from(), item.to(), up[0], front, back, across[0], across[1], lowest, height));
    }

    /**
     * @return the part of a line inside the walls of a roof, as distances from a point of this line; null if none
     */
    private double[] getRange(RoofNode host, Point2D p, double dx, double dy)
    {
        Point2D from = new Point2D.Double(p.getX() - dx * FAR, p.getY() - dy * FAR);
        Point2D to = new Point2D.Double(p.getX() + dx * FAR, p.getY() + dy * FAR);
        List<double[]> inside = PlanGeometry.getInsideIntervals(from, to, PlanGeometry.toPath(host.getOutlineOnGraph()));
        return inside.isEmpty() ? null : new double[] { (inside.get(0)[0] * 2 - 1) * FAR, (inside.get(inside.size() - 1)[1] * 2 - 1) * FAR };
    }

    private void addLines(Item item)
    {
        double offset = item.isOnFacade() ? getOffsetOfRow(item) : ON_SLOPE;
        addAcross(item, "width", item.from(), item.to(), offset, item.height());
        Item before = findNeighbor(item, true);
        addAcross(item, "before", before == null ? item.hostFrom() : before.to(), item.from(), offset, 0);
        Item after = findNeighbor(item, false);
        // Its neighbor tells how far they are from each other
        if (after == null || findNeighbor(after, true) != item)
        {
            addAcross(item, "after", item.to(), after == null ? item.hostTo() : after.from(), offset, 0);
        }
        if (!item.isOnFacade())
        {
            this.lines.add(new Line(null, item.id() + ":foot", item.getPoint(item.to(), item.foot()), item.getPoint(item.to(), item.front()), 0, 0));
        }
    }

    /**
     * @return how far before the facade its dimensions are written: beyond the overhangs, all on one line
     */
    private double getOffsetOfRow(Item item)
    {
        double lowest = item.lowest();
        for (Item anOther : this.items)
        {
            lowest = item.isBeside(anOther) ? Math.min(lowest, anOther.lowest()) : lowest;
        }
        return item.front() - lowest + BEFORE_FACADE;
    }

    private Item findNeighbor(Item item, boolean isBefore)
    {
        Item nearest = null;
        for (Item anOther : this.items)
        {
            if (anOther == item || !item.isBeside(anOther))
            {
                continue;
            }
            if (isBefore ? anOther.to() < item.from() + 1 && (nearest == null || anOther.to() > nearest.to())
                    : anOther.from() > item.to() - 1 && (nearest == null || anOther.from() < nearest.from()))
            {
                nearest = anOther;
            }
        }
        return nearest;
    }

    private void addAcross(Item item, String name, double from, double to, double offset, double below)
    {
        if (to - from >= SHORTEST)
        {
            // On a facade, all of them are on one line
            String row = item.isOnFacade() ? item.host().getId().getValue() + ":" + Math.round(item.upX() * 10) + "," + Math.round(item.upY() * 10)
                    : item.id();
            this.lines.add(new Line(row, item.id() + ":" + name, item.getPoint(from, item.front()), item.getPoint(to, item.front()), -offset, below));
        }
    }

    void draw(Graphics2D g2)
    {
        for (Line aLine : this.lines)
        {
            Point2D[] drawn = PlanDrawing.getDimensionLine(aLine.from(), aLine.to(), aLine.offset());
            Color ink = this.roofs.getDimensionStyles().getInk(g2, aLine.row(), aLine.key(), drawn[0], drawn[1]);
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
            double dx = (aLine.to().getX() - aLine.from().getX()) / length;
            double dy = (aLine.to().getY() - aLine.from().getY()) / length;
            Point2D middle = new Point2D.Double((aLine.from().getX() + aLine.to().getX()) / 2 + dy * aLine.offset(),
                    (aLine.from().getY() + aLine.to().getY()) / 2 - dx * aLine.offset());
            drawText(g2, length, middle, Math.atan2(dy, dx), 1, ink);
            if (aLine.below() > 0)
            {
                drawText(g2, aLine.below(), middle, Math.atan2(dy, dx), -1, ink);
            }
        }
    }

    /**
     * @param side 1 above the line, -1 below it
     */
    private void drawText(Graphics2D g2, double length, Point2D middle, double direction, int side, Color ink)
    {
        double angle = PlanDrawing.getReadableAngle(direction);
        double away = side * TEXT_SIZE * 0.75;
        PlanDrawing.drawText(g2, PlanDrawing.formatCentimeters(length), TEXT_SIZE, false,
                new Point2D.Double(middle.getX() + Math.sin(angle) * away, middle.getY() - Math.cos(angle) * away), angle, ink);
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
            double room = Math.abs(aLine.offset()) + 2 * TEXT_SIZE;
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
        for (Line aLine : this.lines)
        {
            lengths.add(aLine.from().distance(aLine.to()));
            if (aLine.below() > 0)
            {
                lengths.add(aLine.below());
            }
        }
        return lengths;
    }

    private final PlanRoofs roofs;

    private final RoofModel model;

    private final List<Item> items = new ArrayList<Item>();

    private final List<Line> lines = new ArrayList<Line>();

    private static final double FAR = 1e5;

    /** Nearer than this to the wall, it stands on the facade */
    private static final double ON_FACADE = 2;

    /** Beyond the overhangs, and the labels telling them on the chosen roof */
    private static final double BEFORE_FACADE = 50;

    /** Below the front of what lies on a slope */
    private static final double ON_SLOPE = 18;

    private static final double SHORTEST = 2;

    private static final double TEXT_SIZE = 12;
}
