package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Area;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.util.List;

/**
 * A beam, drawn along its axis from a wall or a post to another one: two dashed lines on the plan, as it lies above the head. It goes
 * right below what it carries, the floor above or the roof.
 */
public class BeamNode extends TwoPointNode
{
    /**
     * @return its width seen from above, in cm
     */
    public Integer getWidth()
    {
        return this.width == null ? DEFAULT_SIZE : this.width;
    }

    public void setWidth(Integer newValue)
    {
        keepEndsInPlace(() -> this.width = newValue == null || newValue == DEFAULT_SIZE ? null : Math.max(MIN_SIZE, newValue));
    }

    /**
     * @return how far it comes down, in cm
     */
    public Integer getHeight()
    {
        return this.height == null ? DEFAULT_SIZE : this.height;
    }

    public void setHeight(Integer newValue)
    {
        this.height = newValue == null || newValue == DEFAULT_SIZE ? null : Math.max(MIN_SIZE, newValue);
    }

    /**
     * @return its length, in cm
     */
    public Double getLength()
    {
        return getDistance();
    }

    /**
     * Changes its length, its first end staying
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

    private PlanLevel getLevel()
    {
        return getGraph() instanceof PlanLevel ? (PlanLevel) getGraph() : null;
    }

    /**
     * @return the altitude of its top: it is level, so it stays below the lowest part of what it carries
     */
    double getTopAltitude()
    {
        PlanLevel level = getLevel();
        if (level == null)
        {
            return PlanLevel.DEFAULT_CEILING_HEIGHT;
        }
        double top = Double.POSITIVE_INFINITY;
        for (double aShare : new double[] { 0.02, 0.5, 0.98 })
        {
            for (double anOffset : new double[] { -0.45, 0.45 })
            {
                top = Math.min(top, level.getUndersideAbove(at(aShare * getDistance(), anOffset * getWidth())));
            }
        }
        return top;
    }

    double getUnderside()
    {
        return getTopAltitude() - getHeight();
    }

    private Point2D at(double along, double across)
    {
        Point2D start = getStartOnGraph();
        Point2D end = getEndOnGraph();
        double length = Math.max(1e-9, start.distance(end));
        double dx = (end.getX() - start.getX()) / length;
        double dy = (end.getY() - start.getY()) / length;
        return new Point2D.Double(start.getX() + dx * along - dy * across, start.getY() + dy * along + dx * across);
    }

    /**
     * @return what it covers on the plan
     */
    Area getArea()
    {
        double w = getWidth() / 2.0;
        double length = getDistance();
        return PlanGeometry.toArea(List.of(at(0, -w), at(length, -w), at(length, w), at(0, w)));
    }

    /**
     * @return the offsets of its sides from its axis, which line up with the faces of the walls
     */
    double[] getFaceOffsets()
    {
        return new double[] { -getWidth() / 2.0, getWidth() / 2.0 };
    }

    @Override
    protected double getMargin()
    {
        return Math.ceil((getWidth() / 2.0 + 2) / 10.0) * 10;
    }

    @Override
    public Shape getShape()
    {
        return getArea();
    }

    @Override
    public boolean contains(Point2D p)
    {
        return isToolIcon() ? super.contains(p) : getArea().contains(p);
    }

    @Override
    public int getZ()
    {
        return WallNode.WALL_Z + 1;
    }

    @Override
    public void draw(Graphics2D g2)
    {
        if (isToolIcon())
        {
            new PlanToolIcons(g2).drawBeam(getLocation());
            return;
        }
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(COLOR);
        g2.setStroke(DASHES);
        double w = getWidth() / 2.0;
        double length = getDistance();
        g2.draw(new Line2D.Double(at(0, -w), at(length, -w)));
        g2.draw(new Line2D.Double(at(0, w), at(length, w)));
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    @Override
    public String getPropertyTitle(String propertyName)
    {
        return PlanDrawing.getString("plan.property.beam" + propertyName.toLowerCase(java.util.Locale.ROOT));
    }

    @Override
    public BeamNode clone()
    {
        return (BeamNode) super.clone();
    }

    private Integer width;

    private Integer height;

    private static final int DEFAULT_SIZE = 20;

    private static final int MIN_SIZE = 4;

    private static final Color COLOR = new Color(0x2F5D9B);

    private static final Stroke DASHES = new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 9, 5 }, 0);
}
