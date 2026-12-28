package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Where the north lies, turned by its handle: it tells how the building is exposed. The half the sun goes through is yellow.
 */
public class CompassNode extends PlacedNode
{
    /**
     * @return the direction of the north, in degrees clockwise from the top of the plans
     */
    public Integer getNorth()
    {
        return (int) Math.round(getAngle());
    }

    public void setNorth(Integer newValue)
    {
        setAngle(newValue == null ? 0 : newValue);
    }

    @Override
    protected Area getOwnShape()
    {
        return new Area(new Ellipse2D.Double(-RADIUS, -RADIUS, 2 * RADIUS, 2 * RADIUS));
    }

    @Override
    protected List<PlanFace> getBackFaces(PlanLevel level)
    {
        return Collections.emptyList();
    }

    @Override
    protected boolean isAlwaysOutside()
    {
        return true;
    }

    @Override
    List<Rail> getRails()
    {
        return Collections.emptyList();
    }

    @Override
    List<Handle> getHandles()
    {
        return Collections.emptyList();
    }

    @Override
    void moveHandle(int index, Point2D point, double reach)
    {
        // It is only turned
    }

    @Override
    String getSizeText()
    {
        return "";
    }

    @Override
    void dragTo(Point2D center, boolean wasOutside, boolean wasStanding, double reach)
    {
        putCenter(center);
    }

    @Override
    protected List<Object> getSettings()
    {
        return Arrays.asList();
    }

    @Override
    protected void setSettings(List<?> settings)
    {
        // Its place and its direction only
    }

    @Override
    public int getZ()
    {
        return -20;
    }

    @Override
    public void draw(Graphics2D g2)
    {
        draw(g2, getAnchor(), RADIUS, getAngle());
    }

    /**
     * Draws a compass
     *
     * @param north in degrees clockwise from the top
     */
    static void draw(Graphics2D g2, Point2D center, double radius, double north)
    {
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        AffineTransform saved = g2.getTransform();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.translate(center.getX(), center.getY());
        g2.rotate(Math.toRadians(north));
        double r = radius * 0.68;
        g2.setColor(Color.WHITE);
        g2.fill(new Ellipse2D.Double(-r, -r, 2 * r, 2 * r));
        // From where it rises to where it sets, through the south
        g2.setColor(SUNNY);
        g2.fill(new Arc2D.Double(-r, -r, 2 * r, 2 * r, 180, 180, Arc2D.PIE));
        g2.setColor(SUN);
        double sun = radius * 0.1;
        double sunY = r * 0.68;
        g2.fill(new Ellipse2D.Double(-sun, sunY - sun, 2 * sun, 2 * sun));
        g2.setStroke(new BasicStroke((float) (radius * 0.022), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 8; i++)
        {
            double angle = Math.PI * i / 4;
            g2.draw(new Line2D.Double(sun * 1.45 * Math.cos(angle), sunY + sun * 1.45 * Math.sin(angle), sun * 1.9 * Math.cos(angle),
                    sunY + sun * 1.9 * Math.sin(angle)));
        }
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(new BasicStroke((float) (radius * 0.018)));
        g2.draw(new Ellipse2D.Double(-r, -r, 2 * r, 2 * r));
        for (int aSide : new int[] { -1, 1 })
        {
            Path2D.Double half = new Path2D.Double();
            half.moveTo(0, -r * 0.94);
            half.lineTo(aSide * r * 0.2, 0);
            half.lineTo(0, 0);
            half.closePath();
            g2.setColor(aSide < 0 ? PlanDrawing.INK : Color.WHITE);
            g2.fill(half);
            g2.setColor(PlanDrawing.INK);
            g2.draw(half);
        }
        g2.setTransform(saved);
        String[] names = { "n", "e", "s", "w" };
        for (int i = 0; i < 4; i++)
        {
            // Never upside down, wherever the north lies
            double angle = Math.toRadians(north + 90 * i);
            Point2D place = new Point2D.Double(center.getX() + radius * 0.85 * Math.sin(angle), center.getY() - radius * 0.85 * Math.cos(angle));
            PlanDrawing.drawText(g2, PlanDrawing.getString("plan.compass.letter." + names[i]), radius * (i == 0 ? 0.3 : 0.22), i == 0, place, 0,
                    i == 0 ? PlanDrawing.RED : PlanDrawing.INK);
        }
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    /**
     * @param bearing in degrees clockwise from the north
     * @return its name, among the eight ones of a compass
     */
    static String getName(double bearing)
    {
        return PlanDrawing.getString("plan.compass." + Math.floorMod(Math.round(bearing / 45), 8));
    }

    @Override
    public boolean isPropertyShown(String propertyName)
    {
        return true;
    }

    @Override
    protected String getTitlePrefix()
    {
        return "compass";
    }

    @Override
    public CompassNode clone()
    {
        return (CompassNode) super.clone();
    }

    static final double RADIUS = 150;

    private static final Color SUNNY = new Color(0xFFF1BF);

    private static final Color SUN = new Color(0xF2A71B);
}
