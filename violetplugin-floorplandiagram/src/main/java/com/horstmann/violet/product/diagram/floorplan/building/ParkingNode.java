package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.util.Arrays;
import java.util.List;

/**
 * Parking spaces side by side on the plot, at their usual sizes: their sides are dragged to have more or fewer of them
 */
public class ParkingNode extends StandingNode
{
    public Integer getSpaces()
    {
        return this.spaces == null ? DEFAULT_SPACES : this.spaces;
    }

    public void setSpaces(Integer newValue)
    {
        int count = newValue == null ? DEFAULT_SPACES : Math.max(1, newValue);
        this.spaces = count == DEFAULT_SPACES ? null : count;
    }

    /**
     * @return true for spaces wide enough for someone in a wheelchair
     */
    public Boolean getAccessible()
    {
        return Boolean.TRUE.equals(this.accessible);
    }

    public void setAccessible(Boolean newValue)
    {
        this.accessible = Boolean.TRUE.equals(newValue) ? Boolean.TRUE : null;
    }

    /**
     * @return the width of each space, in centimeters: the usual one by default
     */
    public Integer getSpaceWidth()
    {
        return this.spaceWidth != null ? this.spaceWidth : getAccessible() ? ACCESSIBLE_WIDTH : SPACE_WIDTH;
    }

    public void setSpaceWidth(Integer newValue)
    {
        this.spaceWidth = null;
        this.spaceWidth = newValue == null || newValue.equals(getSpaceWidth()) ? null : Math.max(MIN_SPACE_WIDTH, newValue);
    }

    @Override
    protected int getDefaultWidth()
    {
        return getSpaces() * getSpaceWidth();
    }

    @Override
    protected int getDefaultDepth()
    {
        return SPACE_DEPTH;
    }

    @Override
    List<Handle> getHandles()
    {
        return super.getHandles().subList(0, 2);
    }

    @Override
    void moveHandle(int index, Point2D point, double reach)
    {
        double sign = index == 0 ? -1 : 1;
        double fixed = -sign * getWidth() / 2.0;
        setSpaces((int) Math.max(1, Math.round((toOwn(point).getX() - fixed) * sign / getSpaceWidth())));
        layAt(PlanGeometry.clean(toPlan(fixed + sign * getWidth() / 2.0, 0)));
    }

    @Override
    String getSizeText()
    {
        return getSpaces() + " \u00d7 " + PlanDrawing.formatCentimeters(getSpaceWidth()) + " \u00d7 " + PlanDrawing.formatCentimeters(getDepth());
    }

    @Override
    protected List<Object> getSettings()
    {
        return Arrays.asList(this.spaces, this.accessible, this.spaceWidth);
    }

    @Override
    protected void setSettings(List<?> settings)
    {
        this.spaces = (Integer) settings.get(0);
        this.accessible = (Boolean) settings.get(1);
        this.spaceWidth = (Integer) settings.get(2);
    }

    @Override
    public int getZ()
    {
        return -30;
    }

    @Override
    public void draw(Graphics2D g2)
    {
        if (isToolIcon())
        {
            new PlanToolIcons(g2).drawParking(super.getLocation());
            return;
        }
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        AffineTransform saved = g2.getTransform();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(GROUND);
        g2.fill(getArea());
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(new BasicStroke(2.5f));
        g2.draw(getArea());
        g2.transform(getToPlan());
        for (int i = 1; i < getSpaces(); i++)
        {
            double x = -getWidth() / 2.0 + i * getSpaceWidth();
            g2.draw(new Line2D.Double(x, 0, x, getDepth()));
        }
        g2.setTransform(saved);
        double angle = PlanDrawing.getReadableAngle(Math.toRadians(getAngle()));
        for (int i = 0; i < getSpaces(); i++)
        {
            double x = -getWidth() / 2.0 + (i + 0.5) * getSpaceWidth();
            PlanDrawing.drawText(g2, getAccessible() ? PlanDrawing.getString("plan.site.accessible") : "P", getAccessible() ? 60 : 90, true, toPlan(x, getDepth() / 2.0), angle, BLUE);
        }
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    @Override
    protected String getTitlePrefix()
    {
        return "parking";
    }

    @Override
    public ParkingNode clone()
    {
        return (ParkingNode) super.clone();
    }

    private Integer spaces;

    private Boolean accessible;

    private Integer spaceWidth;

    private static final int DEFAULT_SPACES = 1;

    private static final int SPACE_WIDTH = 250;

    private static final int ACCESSIBLE_WIDTH = 330;

    private static final int MIN_SPACE_WIDTH = 200;

    private static final int SPACE_DEPTH = 500;

    static final Color GROUND = new Color(0xE3E4E6);

    private static final Color BLUE = new Color(0x5B7FB5);
}
