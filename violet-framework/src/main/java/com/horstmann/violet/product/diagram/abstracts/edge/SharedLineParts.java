/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.abstracts.edge;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import com.horstmann.violet.framework.util.LineThickness;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.property.ArrowHead;

/**
 * The parts of the line of an edge that lie exactly upon the line of another edge of the same nodes (segments put upon each other
 * by the user, sharing their attachment point), computed when drawing. Both lines would be drawn there, and their antialiased
 * borders, painted twice, would make the line look thicker: the edge that comes later in the graph leaves these parts to the
 * other one, and doesn't draw its arrow head where the other one draws the same. Only between edges of the same drawn width and
 * line style: otherwise the thicker or plain line shows anyway.
 */
public class SharedLineParts
{

    /**
     * @param edge the edge being drawn
     */
    public SharedLineParts(SegmentedLineEdge edge)
    {
        this.edge = edge;
    }

    /**
     * @param g2 where the edge is drawn, for the size of a pixel
     * @return the area where the line of the edge must not be drawn, or null if there is none
     */
    public Shape getHiddenArea(Graphics2D g2)
    {
        double pixel = getPixelSize(g2);
        Path2D hidden = new Path2D.Double();
        boolean isEmpty = true;
        List<Point2D> points = this.edge.getPoints();
        for (SegmentedLineEdge other : getEarlierNeighbors())
        {
            if (!isSameLine(other))
            {
                continue;
            }
            List<Point2D> otherPoints = other.getPoints();
            for (int i = 0; i + 1 < points.size(); i++)
            {
                for (int j = 0; j + 1 < otherPoints.size(); j++)
                {
                    Shape part = getSharedPart(points, i, other, otherPoints, j, pixel);
                    if (part != null)
                    {
                        hidden.append(part, false);
                        isEmpty = false;
                    }
                }
            }
        }
        return isEmpty ? null : new Area(hidden);
    }

    /**
     * @param isAmong tells the edges to look at
     * @return true if a part of the line or an arrow head of this edge is left to one of these edges (what this edge draws then
     *         changes with it)
     */
    public boolean isLyingUpon(Predicate<Object> isAmong)
    {
        List<SegmentedLineEdge> earlierNeighbors = new ArrayList<SegmentedLineEdge>(getEarlierNeighbors());
        earlierNeighbors.removeIf(isAmong.negate());
        if (earlierNeighbors.isEmpty())
        {
            return false;
        }
        List<Point2D> points = this.edge.getPoints();
        for (SegmentedLineEdge other : earlierNeighbors)
        {
            if (!isSameLine(other))
            {
                continue;
            }
            List<Point2D> otherPoints = other.getPoints();
            for (int i = 0; i + 1 < points.size(); i++)
            {
                for (int j = 0; j + 1 < otherPoints.size(); j++)
                {
                    if (getSharedPart(points, i, other, otherPoints, j, 1) != null)
                    {
                        return true;
                    }
                }
            }
        }
        // The arrow heads (looked for among all the earlier edges: rare enough)
        return isArrowHeadHidden(true) || isArrowHeadHidden(false);
    }

    /**
     * @param isStart true for the arrow head at the start of the edge
     * @return true if another edge draws the same arrow head at the same place
     */
    public boolean isArrowHeadHidden(boolean isStart)
    {
        List<Point2D> points = this.edge.getPoints();
        ArrowHead arrowHead = isStart ? this.edge.getStartArrowHead() : this.edge.getEndArrowHead();
        if (arrowHead == null || arrowHead == ArrowHead.NONE || points.size() < 2)
        {
            return false;
        }
        Point2D end = isStart ? points.get(0) : points.get(points.size() - 1);
        Point2D next = isStart ? points.get(1) : points.get(points.size() - 2);
        for (SegmentedLineEdge other : getEarlierNeighbors())
        {
            if (getDrawnWidth(other) != getDrawnWidth(this.edge))
            {
                continue;
            }
            List<Point2D> otherPoints = other.getPoints();
            if (otherPoints.size() < 2)
            {
                continue;
            }
            int last = otherPoints.size() - 1;
            if (arrowHead.equals(other.getStartArrowHead()) && isSameHead(end, next, otherPoints.get(0), otherPoints.get(1)))
            {
                return true;
            }
            if (arrowHead.equals(other.getEndArrowHead()) && isSameHead(end, next, otherPoints.get(last), otherPoints.get(last - 1)))
            {
                return true;
            }
        }
        return false;
    }

    private boolean isSameHead(Point2D end, Point2D next, Point2D otherEnd, Point2D otherNext)
    {
        if (end.distance(otherEnd) > TOLERANCE)
        {
            return false;
        }
        double length = end.distance(next);
        double otherLength = otherEnd.distance(otherNext);
        if (length < TOLERANCE || otherLength < TOLERANCE)
        {
            return false;
        }
        double dx = (next.getX() - end.getX()) / length - (otherNext.getX() - otherEnd.getX()) / otherLength;
        double dy = (next.getY() - end.getY()) / length - (otherNext.getY() - otherEnd.getY()) / otherLength;
        return Math.abs(dx) < DIRECTION_TOLERANCE && Math.abs(dy) < DIRECTION_TOLERANCE;
    }

    /**
     * @return the band around the part of segment i of this edge lying upon segment j of the other one, or null
     */
    private Shape getSharedPart(List<Point2D> points, int i, SegmentedLineEdge other, List<Point2D> otherPoints, int j, double pixel)
    {
        Point2D p = points.get(i);
        Point2D q = points.get(i + 1);
        double length = p.distance(q);
        if (length < TOLERANCE)
        {
            return null;
        }
        double ux = (q.getX() - p.getX()) / length;
        double uy = (q.getY() - p.getY()) / length;
        Point2D t0 = otherPoints.get(j);
        Point2D t1 = otherPoints.get(j + 1);
        if (Math.abs(getAcross(p, ux, uy, t0)) > TOLERANCE || Math.abs(getAcross(p, ux, uy, t1)) > TOLERANCE
                || t0.distance(t1) < TOLERANCE)
        {
            return null;
        }
        double s0 = getAlong(p, ux, uy, t0);
        double s1 = getAlong(p, ux, uy, t1);
        double from = Math.max(0, Math.min(s0, s1));
        double to = Math.min(length, Math.max(s0, s1));
        if (to - from < TOLERANCE)
        {
            return null;
        }
        // The point of the other edge at each end of the shared part
        int otherAtFrom = s0 <= s1 ? j : j + 1;
        int otherAtTo = s0 <= s1 ? j + 1 : j;
        double halfWidth = getDrawnWidth(this.edge) / 2.0 + pixel;
        double sharedLength = to - from;
        boolean isAtOwnStart = from < TOLERANCE;
        boolean isAtOwnEnd = to > length - TOLERANCE;
        PartEnd atFrom = new PartEnd(points, i, isAtOwnStart && i > 0, isAtOwnStart && i == 0, other, otherPoints, otherAtFrom,
                isPointOnPart(from, s0, s1), halfWidth, sharedLength);
        PartEnd atTo = new PartEnd(points, i + 1, isAtOwnEnd && i + 1 < points.size() - 1,
                isAtOwnEnd && i + 1 == points.size() - 1, other, otherPoints, otherAtTo, isPointOnPart(to, s0, s1), halfWidth,
                sharedLength);
        double start = from + atFrom.getCut();
        double end = to - atTo.getCut();
        if (end - start < TOLERANCE)
        {
            return null;
        }
        double nx = -uy * halfWidth;
        double ny = ux * halfWidth;
        Path2D band = new Path2D.Double();
        band.moveTo(p.getX() + ux * start + nx, p.getY() + uy * start + ny);
        band.lineTo(p.getX() + ux * end + nx, p.getY() + uy * end + ny);
        band.lineTo(p.getX() + ux * end - nx, p.getY() + uy * end - ny);
        band.lineTo(p.getX() + ux * start - nx, p.getY() + uy * start - ny);
        band.closePath();
        for (PartEnd partEnd : List.of(atFrom, atTo))
        {
            Shape corner = partEnd.getSharedCorner();
            if (corner != null)
            {
                band.append(corner, false);
            }
        }
        return band;
    }

    private boolean isPointOnPart(double place, double s0, double s1)
    {
        return Math.abs(place - s0) < TOLERANCE || Math.abs(place - s1) < TOLERANCE;
    }

    /**
     * An end of the part of a segment of this edge lying upon a segment of the other one
     */
    private class PartEnd
    {
        /**
         * @param ownIndex the point of this edge at that end of its segment
         * @param isOwnTurn true if the shared part ends at that point and it is a corner of this edge (not one of its ends)
         * @param isOwnEnd true if the shared part ends at that point and it is an end of this edge
         * @param otherIndex the point of the other edge at that end of its segment
         * @param isOtherPoint true if the shared part ends at that point
         */
        PartEnd(List<Point2D> points, int ownIndex, boolean isOwnTurn, boolean isOwnEnd, SegmentedLineEdge other,
                List<Point2D> otherPoints, int otherIndex, boolean isOtherPoint, double halfWidth, double sharedLength)
        {
            boolean isOtherCorner = isOtherPoint && otherIndex > 0 && otherIndex < otherPoints.size() - 1;
            this.corner = points.get(ownIndex);
            this.halfWidth = halfWidth;
            this.isOwnTurn = isOwnTurn;
            this.ownRadius = isOwnTurn ? getCornerRadius(edge, points, ownIndex) : 0;
            this.otherRadius = isOtherCorner ? getCornerRadius(other, otherPoints, otherIndex) : 0;
            this.isSameCorner = isOwnTurn && isOtherCorner && isSameTurn(points, ownIndex, otherPoints, otherIndex)
                    && Math.abs(this.ownRadius - this.otherRadius) < TOLERANCE && sharedLength >= this.ownRadius + halfWidth;
            this.isSameEnd = isOwnEnd && isOtherPoint && (otherIndex == 0 || otherIndex == otherPoints.size() - 1);
        }

        /**
         * @return how much of the shared part is left drawn at this end, so that the line of this edge isn't cut where it turns
         *         away from the other one: nothing where only the other one turns with a sharp corner (its join covers the
         *         corner); where both turn the same way at the same point, or end there, the band goes beyond it, over the outer
         *         part of the join or the cap of the line
         */
        double getCut()
        {
            if (this.isSameCorner || this.isSameEnd)
            {
                return -this.halfWidth;
            }
            if (this.isOwnTurn)
            {
                return this.ownRadius + this.halfWidth;
            }
            return this.otherRadius;
        }

        /**
         * @return the square around a rounded corner both edges draw the same, whose arc leaves the bands of the segments, or null
         */
        Shape getSharedCorner()
        {
            if (!this.isSameCorner || this.ownRadius <= 0)
            {
                return null;
            }
            double size = this.ownRadius + this.halfWidth;
            return new Rectangle2D.Double(this.corner.getX() - size, this.corner.getY() - size, 2 * size, 2 * size);
        }

        private final Point2D corner;

        private final double halfWidth;

        private final boolean isOwnTurn;

        private final double ownRadius;

        private final double otherRadius;

        private final boolean isSameCorner;

        private final boolean isSameEnd;
    }

    /**
     * @return true if both edges go on to the same point from their common corner, whatever the direction they came from
     */
    private boolean isSameTurn(List<Point2D> points, int index, List<Point2D> otherPoints, int otherIndex)
    {
        Point2D corner = points.get(index);
        List<Point2D> ownNeighbors = List.of(points.get(index - 1), points.get(index + 1));
        List<Point2D> otherNeighbors = List.of(otherPoints.get(otherIndex - 1), otherPoints.get(otherIndex + 1));
        for (Point2D ownNeighbor : ownNeighbors)
        {
            boolean isFound = false;
            for (Point2D otherNeighbor : otherNeighbors)
            {
                isFound = isFound || isSameHead(corner, ownNeighbor, otherPoints.get(otherIndex), otherNeighbor);
            }
            if (!isFound)
            {
                return false;
            }
        }
        return true;
    }

    /**
     * @return the radius of the rounded corner the edge draws at this point (see SegmentedLineEdge.getSegmentPath)
     */
    private double getCornerRadius(SegmentedLineEdge anEdge, List<Point2D> points, int index)
    {
        int radius = anEdge.getAngleStyle().getRadius();
        if (radius <= 0)
        {
            return 0;
        }
        double r = Math.min(radius, Math.min(points.get(index - 1).distance(points.get(index)) / 2.0,
                points.get(index).distance(points.get(index + 1)) / 2.0));
        return r < 1 ? 0 : r;
    }

    private double getAlong(Point2D origin, double ux, double uy, Point2D point)
    {
        return (point.getX() - origin.getX()) * ux + (point.getY() - origin.getY()) * uy;
    }

    private double getAcross(Point2D origin, double ux, double uy, Point2D point)
    {
        return (point.getY() - origin.getY()) * ux - (point.getX() - origin.getX()) * uy;
    }

    private boolean isSameLine(SegmentedLineEdge other)
    {
        return getDrawnWidth(other) == getDrawnWidth(this.edge) && other.getLineStyle().equals(this.edge.getLineStyle());
    }

    private float getDrawnWidth(SegmentedLineEdge anEdge)
    {
        return LineThickness.getDrawnWidth(anEdge.getBorderWidth());
    }

    private double getPixelSize(Graphics2D g2)
    {
        AffineTransform transform = g2.getTransform();
        double scale = Math.sqrt(Math.abs(transform.getDeterminant()));
        return scale > 0 ? 1 / scale : 1;
    }

    /**
     * @return the edges coming before this one in the graph (drawn before it) that share one of its nodes
     */
    private List<SegmentedLineEdge> getEarlierNeighbors()
    {
        if (this.earlierNeighbors == null)
        {
            this.earlierNeighbors = new ArrayList<SegmentedLineEdge>();
            INode start = this.edge.getStartNode();
            INode end = this.edge.getEndNode();
            IGraph graph = start != null ? start.getGraph() : null;
            if (graph == null || end == null)
            {
                return this.earlierNeighbors;
            }
            for (IEdge anEdge : graph.getAllEdges())
            {
                if (anEdge == this.edge)
                {
                    break;
                }
                if (anEdge instanceof SegmentedLineEdge && (start == anEdge.getStartNode() || start == anEdge.getEndNode()
                        || end == anEdge.getStartNode() || end == anEdge.getEndNode()))
                {
                    this.earlierNeighbors.add((SegmentedLineEdge) anEdge);
                }
            }
        }
        return this.earlierNeighbors;
    }

    private final SegmentedLineEdge edge;

    private List<SegmentedLineEdge> earlierNeighbors;

    /** Distance under which two points or lines are the same */
    private static final double TOLERANCE = 0.05;

    private static final double DIRECTION_TOLERANCE = 0.001;

}
