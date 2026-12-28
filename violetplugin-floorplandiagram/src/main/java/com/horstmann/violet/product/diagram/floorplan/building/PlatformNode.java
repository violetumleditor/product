package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.Area;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * What one walks on outside, at the height of the floor: on the ground floor a terrace, lying on the ground, on an upper floor a
 * balcony, carried by the facade or by posts. Its guard rail is there where one could fall.
 */
public class PlatformNode extends PlacedNode
{
    /**
     * @return what is written on it: a porch, a carport... empty for what it is by itself
     */
    public String getName()
    {
        return this.name == null ? "" : this.name;
    }

    public void setName(String newValue)
    {
        this.name = newValue == null || newValue.isBlank() ? null : newValue.trim();
    }

    /**
     * @return its length along the facade, in cm
     */
    public Integer getWidth()
    {
        return this.width == null ? isBalcony() ? BALCONY_WIDTH : TERRACE_WIDTH : this.width;
    }

    public void setWidth(Integer newValue)
    {
        this.width = newValue == null ? null : Math.max(MIN_SIZE, newValue);
    }

    /**
     * @return how far it goes from the facade, in cm
     */
    public Integer getDepth()
    {
        return this.depth == null ? isBalcony() ? BALCONY_DEPTH : TERRACE_DEPTH : this.depth;
    }

    public void setDepth(Integer newValue)
    {
        this.depth = newValue == null ? null : Math.max(MIN_SIZE, newValue);
    }

    /**
     * @return how much higher than the floor of its level it lies, in cm; negative below it
     */
    public Integer getOffset()
    {
        return this.offset == null ? 0 : this.offset;
    }

    public void setOffset(Integer newValue)
    {
        this.offset = newValue == null || newValue == 0 ? null : newValue;
    }

    /**
     * @return true with guard rails on its free sides: by default when one could fall from 1 m or more
     */
    public Boolean getGuardRail()
    {
        return this.guardRail == null ? getTopAltitude() - getGround() >= RAIL_FALL : this.guardRail;
    }

    public void setGuardRail(Boolean newValue)
    {
        this.guardRail = null;
        this.guardRail = newValue == null || newValue.equals(getGuardRail()) ? null : newValue;
    }

    /**
     * @return true if posts carry a balcony
     */
    public Boolean getPosts()
    {
        return this.posts != null;
    }

    public void setPosts(Boolean newValue)
    {
        this.posts = Boolean.TRUE.equals(newValue) ? Boolean.TRUE : null;
    }

    /**
     * @return true above the ground floor, where nothing lies below it
     */
    boolean isBalcony()
    {
        PlanLevel level = getLevel();
        return level != null && level.getBuilding() != null && level.getBuilding().getLevelNumber(level) > 0;
    }

    double getTopAltitude()
    {
        return (getLevel() == null ? 0 : getLevel().getElevation()) + getOffset();
    }

    /**
     * @return the altitude of the underside of its slab
     */
    double getSlabBottom()
    {
        return getTopAltitude() - (isBalcony() ? BALCONY_THICKNESS : TERRACE_THICKNESS);
    }

    /**
     * @return where it stands on the ground, or the underside of its slab for a balcony
     */
    double getBottomAltitude()
    {
        double lowest = getSlabBottom();
        for (List<Point2D> aLoop : isBalcony() ? List.<List<Point2D>> of() : PlanGeometry.getLoops(getArea()))
        {
            for (int i = 0; i < aLoop.size(); i++)
            {
                PlanFace side = new PlanFace(aLoop.get(i), aLoop.get((i + 1) % aLoop.size()), 0, 0);
                for (double along = 0; along < side.getLength(); along += GROUND_STEP)
                {
                    lowest = Math.min(lowest, getGroundAt(side.getPoint(along)));
                }
            }
        }
        return lowest;
    }

    /**
     * @return the squares its posts take on the plan
     */
    List<Area> getPostShapes()
    {
        List<Area> shapes = new ArrayList<Area>();
        if (this.posts == null || !isBalcony())
        {
            return shapes;
        }
        double w = getWidth() / 2.0 - POST_SIZE - POST_INSET;
        double y = getDepth() - POST_SIZE - POST_INSET;
        int gaps = (int) Math.max(1, Math.ceil(2 * w / POST_GAP));
        for (int i = 0; i <= gaps; i++)
        {
            double x = -w + 2 * w * i / gaps;
            shapes.add(new Area(new Rectangle2D.Double(x - POST_SIZE / 2, y, POST_SIZE, POST_SIZE)).createTransformedArea(getToPlan()));
        }
        return shapes;
    }

    @Override
    protected boolean isAlwaysOutside()
    {
        return true;
    }

    @Override
    protected Area getOwnShape()
    {
        return new Area(new Rectangle2D.Double(-getWidth() / 2.0, 0, getWidth(), getDepth()));
    }

    @Override
    protected List<PlanFace> getBackFaces(PlanLevel level)
    {
        return PlanFace.around(level.getFootprint(), false);
    }

    @Override
    List<Rail> getRails()
    {
        List<Rail> rails = new ArrayList<Rail>();
        PlanLevel level = getLevel();
        if (level == null || !getGuardRail())
        {
            return rails;
        }
        Area obstacles = level.getFootprint();
        for (PlatformNode another : level.getPlatforms())
        {
            if (another != this && Math.abs(another.getTopAltitude() - getTopAltitude()) < RAIL_FALL)
            {
                obstacles.add(another.getArea());
            }
        }
        for (StairsNode aStaircase : level.getStairs())
        {
            // Open where the steps arrive
            obstacles.add(aStaircase.getArea());
        }
        double top = getTopAltitude();
        for (PlanFace aSide : PlanFace.around(getArea(), false))
        {
            aSide.getFreeParts(obstacles).forEach(aPart -> rails.add(new Rail(aPart.p(), aPart.q(), top, top)));
        }
        return rails;
    }

    @Override
    List<Handle> getHandles()
    {
        double w = getWidth() / 2.0;
        return List.of(new Handle(toPlan(-w, getDepth() / 2.0), getAngle()), new Handle(toPlan(w, getDepth() / 2.0), getAngle()),
                new Handle(toPlan(0, getDepth()), getAngle() + 90));
    }

    @Override
    void moveHandle(int index, Point2D point, double reach)
    {
        Point2D own = toOwn(point);
        if (index == 2)
        {
            setDepth(round(own.getY(), reach));
            return;
        }
        double sign = index == 0 ? -1 : 1;
        double wanted = own.getX() * sign;
        double before = getWidth() / 2.0;
        double side = -before + round(wanted + before, reach);
        // The ends of the facade, the sides of the other terraces and of the openings
        double nearest = reach;
        for (Point2D aCorner : getAttractingPoints())
        {
            double x = toOwn(aCorner).getX() * sign;
            if (Math.abs(x - wanted) < nearest)
            {
                nearest = Math.abs(x - wanted);
                side = x;
            }
        }
        setWidth((int) Math.round(side + before));
        layAt(PlanGeometry.clean(toPlan(sign * (getWidth() / 2.0 - before), 0)));
    }

    private List<Point2D> getAttractingPoints()
    {
        List<Point2D> points = new ArrayList<Point2D>();
        PlanFace face = findBackFace();
        if (face == null)
        {
            return points;
        }
        points.add(face.p());
        points.add(face.q());
        for (PlatformNode another : getLevel().getPlatforms())
        {
            if (another != this)
            {
                PlanGeometry.getLoops(another.getArea()).forEach(points::addAll);
            }
        }
        for (OpeningNode anOpening : getLevel().getFacingOpenings())
        {
            if (anOpening.getWall() != null && face.getDistance(anOpening.getCutPoint(0.5)) < OPENING_REACH)
            {
                points.add(anOpening.getCutPoint(0));
                points.add(anOpening.getCutPoint(1));
            }
        }
        return points;
    }

    private int round(double length, double reach)
    {
        return (int) (reach > 0 ? Math.round(length / 5) * 5 : Math.round(length));
    }

    @Override
    protected List<Object> getSettings()
    {
        return Arrays.asList(this.width, this.depth, this.offset, this.guardRail, this.posts, this.name);
    }

    @Override
    protected void setSettings(List<?> settings)
    {
        this.width = (Integer) settings.get(0);
        this.depth = (Integer) settings.get(1);
        this.offset = (Integer) settings.get(2);
        this.guardRail = (Boolean) settings.get(3);
        this.posts = (Boolean) settings.get(4);
        this.name = (String) settings.get(5);
    }

    /**
     * Below the steps leaving it
     */
    @Override
    public int getZ()
    {
        return -21;
    }

    @Override
    public void draw(Graphics2D g2)
    {
        if (isToolIcon())
        {
            new PlanToolIcons(g2).drawPlatform(super.getLocation());
            return;
        }
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Area area = getArea();
        g2.setColor(FILL);
        g2.fill(area);
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(new BasicStroke(1.4f));
        g2.draw(area);
        g2.setStroke(DASHES);
        getPostShapes().forEach(g2::draw);
        drawLabel(g2, this.name != null ? this.name : PlanDrawing.getString(isBalcony() ? "plan.platform.balcony" : "plan.platform.terrace"),
                getSizeText() + "   " + PlanDrawing.formatArea((double) getWidth() * getDepth()), getWidth(), getDepth(), null);
        for (Rail aRail : getRails())
        {
            drawRail(g2, aRail.p(), aRail.q());
        }
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    @Override
    String getSizeText()
    {
        return PlanDrawing.formatCentimeters(getWidth()) + " \u00d7 " + PlanDrawing.formatCentimeters(getDepth());
    }

    @Override
    public boolean isPropertyShown(String propertyName)
    {
        return !"posts".equals(propertyName) || isBalcony();
    }

    @Override
    protected String getTitlePrefix()
    {
        return "platform";
    }

    @Override
    public PlatformNode clone()
    {
        return (PlatformNode) super.clone();
    }

    /** Null for what it is: a terrace, a balcony... */
    private String name;

    private Integer width;

    private Integer depth;

    private Integer offset;

    private Boolean guardRail;

    private Boolean posts;

    /** How often the ground is measured around it */
    private static final double GROUND_STEP = 50;

    private static final int TERRACE_WIDTH = 400;

    private static final int TERRACE_DEPTH = 300;

    private static final int BALCONY_WIDTH = 300;

    private static final int BALCONY_DEPTH = 120;

    private static final int MIN_SIZE = 40;

    private static final double BALCONY_THICKNESS = 20;

    private static final double TERRACE_THICKNESS = 15;

    private static final double POST_SIZE = 20;

    private static final double POST_INSET = 5;

    /** Between two posts at most */
    private static final double POST_GAP = 400;

    private static final double OPENING_REACH = 60;

    private static final Color FILL = new Color(0xF3EEE4);

    private static final Stroke DASHES = new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 6, 4 }, 0);
}
