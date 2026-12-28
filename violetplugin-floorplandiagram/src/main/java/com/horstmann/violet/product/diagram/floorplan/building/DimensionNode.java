package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

/**
 * A dimension between two points, written with its length, as the dimension chains of the walls are: an inside dimension, the
 * width of a room, a distance to the boundary of the land
 */
public class DimensionNode extends TwoPointNode
{
    /**
     * @return how it is drawn: as usual, lighter, or only on the screen (not printed)
     */
    public DimensionStyle getStyle()
    {
        return DimensionStyle.of(this.style);
    }

    public void setStyle(DimensionStyle newValue)
    {
        this.style = DimensionStyle.NORMAL.equals(newValue) ? null : newValue;
    }

    /**
     * @return the distance of the dimension line from the measured points, at the left of the way it was drawn
     */
    public Double getOffset()
    {
        return this.offset == null ? DEFAULT_OFFSET : this.offset;
    }

    public void setOffset(Double newValue)
    {
        keepEndsInPlace(() -> this.offset = newValue == null || newValue == DEFAULT_OFFSET ? null : newValue);
    }

    /**
     * @return the measured length, in cm
     */
    public Double getLength()
    {
        return getDistance();
    }

    /**
     * Changes the length, its first point staying
     */
    public void setLength(Double newValue)
    {
        if (newValue == null || newValue < 1)
        {
            return;
        }
        Point2D start = getStartOnGraph();
        Point2D end = getEndOnGraph();
        double length = start.distance(end);
        double dx = length < 1e-9 ? 1 : (end.getX() - start.getX()) / length;
        double dy = length < 1e-9 ? 0 : (end.getY() - start.getY()) / length;
        setEndsOnGraph(start, new Point2D.Double(start.getX() + dx * newValue, start.getY() + dy * newValue));
    }

    @Override
    protected double getMargin()
    {
        return Math.ceil((Math.abs(getOffset()) + 30) / 10.0) * 10;
    }

    Point2D[] getDimensionLine()
    {
        Point2D start = getStartOnGraph();
        Point2D end = getEndOnGraph();
        double length = Math.max(start.distance(end), 1e-9);
        double nx = (end.getY() - start.getY()) / length * getOffset();
        double ny = -(end.getX() - start.getX()) / length * getOffset();
        return new Point2D[] { new Point2D.Double(start.getX() + nx, start.getY() + ny),
                new Point2D.Double(end.getX() + nx, end.getY() + ny) };
    }

    private Point2D getTextCenter()
    {
        Point2D[] line = getDimensionLine();
        double angle = PlanDrawing.getReadableAngle(
                Math.atan2(line[1].getY() - line[0].getY(), line[1].getX() - line[0].getX()));
        double distance = TEXT_SIZE * 0.75;
        return new Point2D.Double((line[0].getX() + line[1].getX()) / 2 + Math.sin(angle) * distance,
                (line[0].getY() + line[1].getY()) / 2 - Math.cos(angle) * distance);
    }

    private double getTextAngle()
    {
        Point2D start = getStartOnGraph();
        Point2D end = getEndOnGraph();
        return PlanDrawing.getReadableAngle(Math.atan2(end.getY() - start.getY(), end.getX() - start.getX()));
    }

    private String getText()
    {
        return PlanDrawing.formatCentimeters(getDistance());
    }

    @Override
    public boolean contains(Point2D p)
    {
        Point2D[] line = getDimensionLine();
        if (Line2D.ptSegDist(line[0].getX(), line[0].getY(), line[1].getX(), line[1].getY(), p.getX(), p.getY()) < HIT_DISTANCE)
        {
            return true;
        }
        return PlanDrawing.getCenteredTextBox(getText(), TEXT_SIZE, false, getTextCenter(), getTextAngle()).contains(p);
    }

    @Override
    public Shape getShape()
    {
        Point2D[] line = getDimensionLine();
        Area area = new Area(new java.awt.BasicStroke(6f).createStrokedShape(new Line2D.Double(line[0], line[1])));
        area.add(new Area(PlanDrawing.getCenteredTextBox(getText(), TEXT_SIZE, false, getTextCenter(), getTextAngle())));
        return area;
    }

    @Override
    public void draw(Graphics2D g2)
    {
        if (isToolIcon())
        {
            new PlanToolIcons(g2).drawDimension(getLocation());
            return;
        }
        DimensionStyle style = getStyle();
        if (!style.isDrawn(g2))
        {
            return;
        }
        PlanDrawing.drawDimensionLine(g2, getStartOnGraph(), getEndOnGraph(), getOffset(), style.getColor());
        PlanDrawing.drawText(g2, getText(), TEXT_SIZE, false, getTextCenter(), getTextAngle(), style.getColor());
    }

    @Override
    protected String getOwnUndoState()
    {
        return getStyle().name();
    }

    @Override
    protected void setOwnUndoState(String state)
    {
        setStyle(DimensionStyle.valueOf(state));
    }

    @Override
    public DimensionNode clone()
    {
        return (DimensionNode) super.clone();
    }

    private Double offset;

    private DimensionStyle style;

    private static final double DEFAULT_OFFSET = 40;

    private static final double TEXT_SIZE = 14;

    private static final double HIT_DISTANCE = 6;
}
