package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A fence. Dropped near a side of the plot it takes all of it by itself, but where the house stands on it, where another fence is
 * already and where cars come in from the street; the driveway goes through it by a gate. Away from the sides it is a fence as any
 * other, between a garden and a parking space.
 */
public class FenceNode extends StandingNode
{
    public FenceKind getKind()
    {
        return this.kind == null ? FenceKind.LOW_WALL_AND_PANELS : this.kind;
    }

    public void setKind(FenceKind newValue)
    {
        this.kind = newValue == FenceKind.LOW_WALL_AND_PANELS ? null : newValue;
    }

    /**
     * @return its whole height, low wall included
     */
    public Integer getHeight()
    {
        return this.height == null ? DEFAULT_HEIGHT : this.height;
    }

    public void setHeight(Integer newValue)
    {
        this.height = newValue == null || newValue == DEFAULT_HEIGHT ? null : Math.max(MIN_HEIGHT, newValue);
    }

    public Integer getLowWallHeight()
    {
        return Math.min(getHeight(), this.lowWallHeight == null ? DEFAULT_LOW_WALL : this.lowWallHeight);
    }

    public void setLowWallHeight(Integer newValue)
    {
        this.lowWallHeight = newValue == null || newValue == DEFAULT_LOW_WALL ? null : Math.max(1, newValue);
    }

    /**
     * @return true if a gate closes it where the driveway goes through, false to leave it open there
     */
    public Boolean getGate()
    {
        return !Boolean.FALSE.equals(this.gate);
    }

    public void setGate(Boolean newValue)
    {
        this.gate = Boolean.FALSE.equals(newValue) ? Boolean.FALSE : null;
    }

    /**
     * @return how high its masonry goes, 0 for none
     */
    double getMasonryHeight()
    {
        return getKind() == FenceKind.WALL ? getHeight() : getKind() == FenceKind.LOW_WALL_AND_PANELS ? getLowWallHeight() : 0;
    }

    @Override
    protected int getDefaultWidth()
    {
        return DEFAULT_WIDTH;
    }

    @Override
    protected int getDefaultDepth()
    {
        return THICKNESS;
    }

    @Override
    protected boolean isStretchedAlongItsSide()
    {
        return true;
    }

    @Override
    List<Handle> getHandles()
    {
        return super.getHandles().subList(0, 2);
    }

    @Override
    String getSizeText()
    {
        return PlanDrawing.formatCentimeters(getWidth());
    }

    /**
     * A part of its length
     *
     * @param from in its own coordinates
     */
    record Part(double from, double to, boolean isGate)
    {
    }

    /**
     * @return what stands: it leaves the way to the parking spaces along the street, and to the driveway
     */
    List<Part> getParts()
    {
        return PlanCache.get(this, "parts", this::findParts);
    }

    private List<Part> findParts()
    {
        double half = getWidth() / 2.0;
        List<double[]> gates = new ArrayList<double[]>();
        List<double[]> openings = new ArrayList<double[]>();
        if (getGraph() instanceof PlanSite)
        {
            PlanSite site = (PlanSite) getGraph();
            for (DrivewayNode aDriveway : PlacedNode.findAll(site, DrivewayNode.class))
            {
                if (isAcross(aDriveway))
                {
                    gates.addAll(getIntervals(aDriveway.getArea()));
                }
            }
            for (ParkingNode aParking : site.isAlongStreet(this) ? PlacedNode.findAll(site, ParkingNode.class) : List.<ParkingNode> of())
            {
                if (isAcross(aParking))
                {
                    openings.addAll(getIntervals(aParking.getArea()));
                }
            }
        }
        // A driveway only grazing its end asks for no gate
        gates.removeIf(aGate -> aGate[1] - aGate[0] < MIN_GATE);
        List<double[]> whole = List.of(new double[] { -half, half });
        List<double[]> open = new ArrayList<double[]>(openings);
        open.addAll(gates);
        List<Part> parts = new ArrayList<Part>();
        for (double[] aPart : SectionCuts.subtract(whole, open))
        {
            if (aPart[1] - aPart[0] > 1)
            {
                parts.add(new Part(aPart[0], aPart[1], false));
            }
        }
        for (double[] aGate : getGate() ? SectionCuts.subtract(gates, openings) : List.<double[]> of())
        {
            parts.add(new Part(aGate[0], aGate[1], true));
        }
        return parts;
    }

    /**
     * @return true if one enters this place through the fence, false if it lies along it
     */
    private boolean isAcross(PlacedNode place)
    {
        double turned = PlacedNode.normalize(place.getAngle() - getAngle()) % 180;
        return turned < 45 || turned > 135;
    }

    private List<double[]> getIntervals(Area area)
    {
        double half = getWidth() / 2.0;
        List<double[]> intervals = new ArrayList<double[]>();
        for (double[] anInterval : PlanGeometry.getInsideIntervals(toPlan(-half, THICKNESS / 2.0), toPlan(half, THICKNESS / 2.0), area))
        {
            intervals.add(new double[] { -half + anInterval[0] * 2 * half, -half + anInterval[1] * 2 * half });
        }
        return intervals;
    }

    /**
     * Dropped from the tools near a side of the plot, it takes what is free of it around the mouse
     */
    @Override
    public void setLocation(Point2D aPoint)
    {
        super.setLocation(aPoint);
        PlotNode plot = this.isFollowingMouse && getGraph() instanceof PlanSite ? ((PlanSite) getGraph()).getPlot() : null;
        PlanFace side = plot == null ? null : plot.findSide(this);
        if (side == null)
        {
            return;
        }
        Point2D p = getInside(side, 0);
        Point2D q = getInside(side, side.getLength());
        PlanSite site = (PlanSite) getGraph();
        List<double[]> taken = new ArrayList<double[]>(PlanGeometry.getInsideIntervals(p, q, site.getHouse()));
        for (FenceNode aFence : PlacedNode.findAll(site, FenceNode.class))
        {
            if (aFence != this)
            {
                taken.addAll(PlanGeometry.getInsideIntervals(p, q, aFence.getArea()));
            }
        }
        double along = side.getAlong(aPoint) / side.getLength();
        double[] nearest = null;
        for (double[] aPart : SectionCuts.subtract(List.of(new double[] { 0, 1 }), taken))
        {
            boolean isLongEnough = (aPart[1] - aPart[0]) * side.getLength() >= MIN_SIZE;
            if (isLongEnough && (nearest == null || getDistance(aPart, along) < getDistance(nearest, along)))
            {
                nearest = aPart;
            }
        }
        if (nearest != null)
        {
            setWidth((int) Math.round((nearest[1] - nearest[0]) * side.getLength()));
            layAt(PlanGeometry.clean(side.getPoint((nearest[0] + nearest[1]) / 2 * side.getLength())));
        }
    }

    private double getDistance(double[] part, double along)
    {
        return Math.max(0, Math.max(part[0] - along, along - part[1]));
    }

    private Point2D getInside(PlanFace side, double along)
    {
        Point2D point = side.getPoint(along);
        return new Point2D.Double(point.getX() + side.nx() * THICKNESS / 2, point.getY() + side.ny() * THICKNESS / 2);
    }

    /**
     * @return what it is made of and its height, for the legend of the plot
     */
    String getDescription()
    {
        String text = PlanDrawing.getString("plan.site.fence") + " : " + PlanDrawing.getString("plan.fence." + getKind().name().toLowerCase());
        text = getKind() == FenceKind.LOW_WALL_AND_PANELS ? text.replace("{0}", PlanDrawing.formatMeters(getLowWallHeight() / 100.0)) : text;
        return text + ", " + PlanDrawing.getString("plan.site.fence.height") + " " + PlanDrawing.formatMeters(getHeight() / 100.0) + " m";
    }

    @Override
    protected List<Object> getSettings()
    {
        return Arrays.asList(this.width, this.kind, this.height, this.lowWallHeight, this.gate);
    }

    @Override
    protected void setSettings(List<?> settings)
    {
        this.width = (Integer) settings.get(0);
        this.kind = (FenceKind) settings.get(1);
        this.height = (Integer) settings.get(2);
        this.lowWallHeight = (Integer) settings.get(3);
        this.gate = (Boolean) settings.get(4);
    }

    /**
     * Above the hedge that doubles it
     */
    @Override
    public int getZ()
    {
        return -19;
    }

    @Override
    public void draw(Graphics2D g2)
    {
        if (isToolIcon())
        {
            new PlanToolIcons(g2).drawFence(super.getLocation());
            return;
        }
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        AffineTransform saved = g2.getTransform();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.transform(getToPlan());
        for (Part aPart : getParts())
        {
            drawPart(g2, aPart);
        }
        g2.setTransform(saved);
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    private void drawPart(Graphics2D g2, Part part)
    {
        double middle = THICKNESS / 2.0;
        g2.setStroke(new BasicStroke(2));
        if (part.isGate())
        {
            // A gate sliding along the fence
            g2.setColor(Color.WHITE);
            Rectangle2D leaf = new Rectangle2D.Double(part.from(), middle - 4, part.to() - part.from(), 8);
            g2.fill(leaf);
            g2.setColor(PlanDrawing.INK);
            g2.draw(leaf);
            for (double x : new double[] { part.from(), part.to() })
            {
                g2.fill(new Rectangle2D.Double(x - middle, 0, THICKNESS, THICKNESS));
            }
            return;
        }
        if (getKind().isMasonry())
        {
            Rectangle2D wall = new Rectangle2D.Double(part.from(), 0, part.to() - part.from(), THICKNESS);
            g2.setColor(getKind() == FenceKind.WALL ? PlanDrawing.CONCRETE : Color.WHITE);
            g2.fill(wall);
            g2.setColor(PlanDrawing.INK);
            g2.draw(wall);
        }
        g2.setColor(getKind() == FenceKind.WOOD ? WOOD : PlanDrawing.INK);
        if (getKind() == FenceKind.WALL)
        {
            return;
        }
        g2.setStroke(new BasicStroke(getKind() == FenceKind.WOOD ? 6 : 3));
        g2.draw(new Line2D.Double(part.from(), middle, part.to(), middle));
        int gaps = (int) Math.max(1, Math.round((part.to() - part.from()) / POST_GAP));
        for (int i = 0; i <= gaps; i++)
        {
            double x = part.from() + (part.to() - part.from()) * i / gaps;
            double inside = Math.max(part.from() + 5, Math.min(part.to() - 5, x));
            g2.fill(new Rectangle2D.Double(inside - 5, middle - 5, 10, 10));
        }
    }

    @Override
    public boolean isPropertyShown(String propertyName)
    {
        return !"lowWallHeight".equals(propertyName) || getKind() == FenceKind.LOW_WALL_AND_PANELS;
    }

    @Override
    protected String getTitlePrefix()
    {
        return "fence";
    }

    @Override
    public FenceNode clone()
    {
        return (FenceNode) super.clone();
    }

    private FenceKind kind;

    private Integer height;

    private Integer lowWallHeight;

    /** False to leave it open at the driveway, else null */
    private Boolean gate;

    static final int THICKNESS = 20;

    static final double POST_GAP = 250;

    private static final int DEFAULT_WIDTH = 500;

    private static final int DEFAULT_HEIGHT = 160;

    private static final int DEFAULT_LOW_WALL = 60;

    private static final double MIN_GATE = 80;

    private static final int MIN_HEIGHT = 20;

    private static final Color WOOD = new Color(0x9A7650);
}
