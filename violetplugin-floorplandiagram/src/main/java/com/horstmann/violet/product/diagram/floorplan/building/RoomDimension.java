package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

/**
 * A dimension drawn inside a room by itself: either the distance from one side of the room to the side facing it (across), or
 * the chain of the piers and openings of a side (chain). The user drags it elsewhere: an across dimension slides along its
 * side, a chain goes nearer to or farther from its side; where it lies and its style are kept by the wall carrying that side,
 * anchored at a point of the side, so that they stay with their side when the plan changes elsewhere.
 */
public class RoomDimension
{
    /**
     * @param owner the wall carrying the side it belongs to, null if none (then it can't be moved)
     * @param faceAndKind the face of the owner it lies along and its kind ("1A", "0C")
     * @param isChain true for the chain of the openings of the side, false for the distance across the room
     * @param sideStart the start of the side
     * @param sideDirection the unit direction of the side
     * @param inside the unit normal of the side toward the inside of the room
     * @param sideLength the length of the side
     * @param value where it lies: along the side from its start (across), from the side (chain)
     * @param defaultValue where it lies by default
     * @param sideStartOnOwner where the start of the side lies along the owner, from its start
     * @param ownerSign 1 if the side goes the way of its owner, -1 if the other way
     * @param style how it is drawn
     */
    RoomDimension(WallNode owner, String faceAndKind, boolean isChain, Point2D sideStart, Point2D sideDirection, Point2D inside,
            double sideLength, double value, double defaultValue, double sideStartOnOwner, double ownerSign,
            DimensionStyle style)
    {
        this.style = style;
        this.sideStartOnOwner = sideStartOnOwner;
        this.ownerSign = ownerSign;
        this.owner = owner;
        this.faceAndKind = faceAndKind;
        this.isChain = isChain;
        this.sideStart = sideStart;
        this.sideDirection = sideDirection;
        this.inside = inside;
        this.sideLength = sideLength;
        this.value = value;
        this.defaultValue = defaultValue;
    }

    /**
     * Adds a measured piece: for an across dimension its line, for a chain a piece of the side (the line is drawn at the
     * distance of the chain)
     *
     * @param name the one of the piece among the dimensions of the sheet, null when it has no other style than this dimension
     */
    void addPiece(Point2D from, Point2D to, String name)
    {
        this.pieces.add(new Point2D[] { from, to });
        this.names.add(name);
    }

    public WallNode getOwner()
    {
        return this.owner;
    }

    /**
     * @return what tells it from the other dimensions of its owner (face, kind and side)
     */
    public String getKey()
    {
        return this.faceAndKind + "@" + Math.round(getOnOwner(0) * 10) + "-" + Math.round(getOnOwner(this.sideLength) * 10);
    }

    public boolean isChain()
    {
        return this.isChain;
    }

    /**
     * @return how it is drawn
     */
    public DimensionStyle getStyle()
    {
        return this.style;
    }

    /**
     * @return true if the user moved it away from its default place
     */
    public boolean isMoved()
    {
        return Math.abs(this.value - this.defaultValue) > 1e-6;
    }

    /**
     * @return the direction it moves in when dragged
     */
    public Point2D getMoveDirection()
    {
        return this.isChain ? this.inside : this.sideDirection;
    }

    /**
     * @return the lines it draws, on the graph
     */
    public List<Line2D> getLines()
    {
        List<Line2D> lines = new ArrayList<Line2D>();
        for (Point2D[] aPiece : this.pieces)
        {
            if (this.isChain)
            {
                lines.add(new Line2D.Double(shift(aPiece[0], this.value), shift(aPiece[1], this.value)));
            }
            else
            {
                lines.add(new Line2D.Double(aPiece[0], aPiece[1]));
            }
        }
        return lines;
    }

    /**
     * @return the distance from a point to its lines
     */
    public double getDistance(Point2D point)
    {
        double distance = Double.MAX_VALUE;
        for (Line2D aLine : getLines())
        {
            distance = Math.min(distance, aLine.ptSegDist(point));
        }
        return distance;
    }

    /**
     * Moves it where the mouse drags it: along its side (across), nearer to or farther from its side (chain); dropped near its
     * default place, it goes back there
     */
    public void moveTo(Point2D point)
    {
        double along = (point.getX() - this.sideStart.getX()) * this.sideDirection.getX()
                + (point.getY() - this.sideStart.getY()) * this.sideDirection.getY();
        double across = (point.getX() - this.sideStart.getX()) * this.inside.getX()
                + (point.getY() - this.sideStart.getY()) * this.inside.getY();
        double wanted = this.isChain ? Math.max(MIN_CHAIN, Math.min(MAX_CHAIN, Math.round(across)))
                : Math.max(1, Math.min(this.sideLength - 1, Math.round(along)));
        keep(Math.abs(wanted - this.defaultValue) < BACK_HOME ? null : wanted, this.style);
    }

    /**
     * Puts it back at its default place, its style kept
     */
    public void moveBackHome()
    {
        keep(null, this.style);
    }

    /**
     * Gives it another style, its place kept
     */
    public void setStyle(DimensionStyle style)
    {
        keep(isMoved() ? this.value : null, style == null ? DimensionStyle.NORMAL : style);
    }

    /**
     * Keeps a place and a style in its owner, in place of what it kept for this side
     *
     * @param place where it lies (along its side for an across dimension, from its side for a chain), null for its default
     *            place
     */
    private void keep(Double place, DimensionStyle aStyle)
    {
        if (this.owner == null)
        {
            return;
        }
        // An across dimension is anchored where it lies, kept along its owner, so that it stays in place when the side grows or
        // shrinks; otherwise the anchor is the middle of the side
        double anchor = !this.isChain && place != null ? getOnOwner(place) : getOnOwner(this.sideLength / 2);
        Double kept = place == null ? null : this.isChain ? place : Double.valueOf(anchor);
        this.owner.setInsideDimension(this.faceAndKind, getOnOwner(0), getOnOwner(this.sideLength), anchor, kept,
                aStyle.ordinal());
    }

    /**
     * @return where a point of its side, at some distance from the start of the side, lies along its owner
     */
    private double getOnOwner(double alongSide)
    {
        return this.sideStartOnOwner + this.ownerSign * alongSide;
    }

    private Point2D shift(Point2D p, double distance)
    {
        return new Point2D.Double(p.getX() + this.inside.getX() * distance, p.getY() + this.inside.getY() * distance);
    }

    /**
     * Draws it
     *
     * @param styles what the user chose for some of its pieces only
     */
    void draw(Graphics2D g2, DimensionStyles styles)
    {
        String row = (this.owner == null ? "" : this.owner.getId().getValue()) + ":" + getKey();
        List<Line2D> lines = getLines();
        if (!this.isChain)
        {
            for (int i = 0; i < this.pieces.size(); i++)
            {
                Point2D[] piece = this.pieces.get(i);
                Color color = styles.getInk(g2, row, this.names.get(i), this.style, piece[0], piece[1], this);
                if (color != null)
                {
                    PlanDrawing.drawInsideDimension(g2, piece[0], piece[1], WallLayout.INNER_TEXT_SIZE, color);
                }
            }
            return;
        }
        double dx = this.sideDirection.getX();
        double dy = this.sideDirection.getY();
        // drawDimensionLine offsets along the left normal of the side: toward the inside of the room or away from it
        int sign = this.inside.getX() * dy - this.inside.getY() * dx > 0 ? 1 : -1;
        double offset = sign * this.value;
        double textAngle = PlanDrawing.getReadableAngle(Math.atan2(dy, dx));
        double upX = Math.sin(textAngle);
        double upY = -Math.cos(textAngle);
        // The numbers away from the wall, toward the inside of the room
        double side = upX * this.inside.getX() + upY * this.inside.getY() > 0 ? 1 : -1;
        for (int i = 0; i < this.pieces.size(); i++)
        {
            Point2D[] aPiece = this.pieces.get(i);
            Color color = styles.getInk(g2, row, this.names.get(i), this.style, lines.get(i).getP1(), lines.get(i).getP2(), this);
            if (color == null)
            {
                continue;
            }
            PlanDrawing.drawDimensionLine(g2, aPiece[0], aPiece[1], offset, color);
            Point2D middle = shift(new Point2D.Double((aPiece[0].getX() + aPiece[1].getX()) / 2,
                    (aPiece[0].getY() + aPiece[1].getY()) / 2), this.value);
            double distance = side * WallLayout.INNER_TEXT_SIZE * 0.75;
            PlanDrawing.drawText(g2, PlanDrawing.formatCentimeters(aPiece[0].distance(aPiece[1])), WallLayout.INNER_TEXT_SIZE,
                    false, new Point2D.Double(middle.getX() + upX * distance, middle.getY() + upY * distance), textAngle, color);
        }
    }

    private final WallNode owner;

    private final String faceAndKind;

    private final boolean isChain;

    private final Point2D sideStart;

    private final Point2D sideDirection;

    private final Point2D inside;

    private final double sideLength;

    private final double value;

    private final double defaultValue;

    private final DimensionStyle style;

    private final double sideStartOnOwner;

    private final double ownerSign;

    private final List<Point2D[]> pieces = new ArrayList<Point2D[]>();

    private final List<String> names = new ArrayList<String>();

    /** Dropped this near its default place, it goes back there (and follows the plan again) */
    private static final double BACK_HOME = 3;

    private static final double MIN_CHAIN = 8;

    private static final double MAX_CHAIN = 400;
}
