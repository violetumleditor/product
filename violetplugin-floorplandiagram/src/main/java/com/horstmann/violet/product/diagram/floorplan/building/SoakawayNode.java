package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.util.Arrays;
import java.util.List;

/**
 * Soakaways in a row, where the rain falling on the roofs goes into the ground: their sides are dragged to have more or fewer of them
 */
public class SoakawayNode extends StandingNode
{
    public Integer getCount()
    {
        return this.count == null ? 1 : this.count;
    }

    public void setCount(Integer newValue)
    {
        this.count = newValue == null || newValue <= 1 ? null : newValue;
    }

    /**
     * @return what each of them holds, in cubic meters
     */
    public Double getVolume()
    {
        return this.volume == null ? DEFAULT_VOLUME : this.volume;
    }

    public void setVolume(Double newValue)
    {
        this.volume = newValue == null || newValue <= 0 || newValue == DEFAULT_VOLUME ? null : newValue;
    }

    @Override
    protected boolean isStandingAgainstWalls()
    {
        return false;
    }

    @Override
    protected int getDefaultWidth()
    {
        return getCount() * STEP;
    }

    @Override
    protected int getDefaultDepth()
    {
        return STEP;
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
        setCount((int) Math.max(1, Math.round((toOwn(point).getX() - fixed) * sign / STEP)));
        layAt(PlanGeometry.clean(toPlan(fixed + sign * getWidth() / 2.0, 0)));
    }

    @Override
    String getSizeText()
    {
        return getDescription(getCount(), getVolume());
    }

    /**
     * @return "5 soakaways of 1 m³"
     */
    static String getDescription(int count, double volume)
    {
        String size = PlanDrawing.formatMeters(volume).replaceAll("[.,]?0+$", "");
        return count + " " + PlanDrawing.getString(count > 1 ? "plan.site.soakaways" : "plan.site.soakaway").replace("{0}", size + " m\u00b3");
    }

    @Override
    protected List<Object> getSettings()
    {
        return Arrays.asList(this.count, this.volume);
    }

    @Override
    protected void setSettings(List<?> settings)
    {
        this.count = (Integer) settings.get(0);
        this.volume = (Double) settings.get(1);
    }

    @Override
    public void draw(Graphics2D g2)
    {
        if (isToolIcon())
        {
            new PlanToolIcons(g2).drawSoakaway(super.getLocation());
            return;
        }
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double radius = STEP / 2.0 - 5;
        double angle = PlanDrawing.getReadableAngle(Math.toRadians(getAngle()));
        for (int i = 0; i < getCount(); i++)
        {
            Point2D center = toPlan(-getWidth() / 2.0 + (i + 0.5) * STEP, STEP / 2.0);
            Ellipse2D pit = new Ellipse2D.Double(center.getX() - radius, center.getY() - radius, 2 * radius, 2 * radius);
            g2.setColor(WATER);
            g2.fill(pit);
            g2.setColor(BLUE);
            // Buried, hence dashed
            g2.setStroke(new BasicStroke(3, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 12, 7 }, 0));
            g2.draw(pit);
            PlanDrawing.drawText(g2, PlanDrawing.getString("plan.site.soakaway.letters"), PlanSite.TEXT_SIZE, true, center, angle, BLUE);
        }
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    @Override
    protected String getTitlePrefix()
    {
        return "soakaway";
    }

    @Override
    public SoakawayNode clone()
    {
        return (SoakawayNode) super.clone();
    }

    private Integer count;

    private Double volume;

    private static final double DEFAULT_VOLUME = 1;

    /** Room taken by each of them, a little more than its diameter */
    private static final int STEP = 120;

    static final Color WATER = new Color(0xDCE6F6);

    static final Color BLUE = new Color(0x4A6FA8);
}
