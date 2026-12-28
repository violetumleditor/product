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
 * A light flat roof outside, or a pergola: over the entrance, over a terrace, over a car. A short one is carried by the facade, a deeper
 * one by posts, a free one by posts all around.
 */
public class CanopyNode extends PlacedNode
{
    public CanopyKind getKind()
    {
        return this.kind == null ? CanopyKind.ROOF : this.kind;
    }

    public void setKind(CanopyKind newValue)
    {
        this.kind = newValue == CanopyKind.ROOF ? null : newValue;
    }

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
        return this.width == null ? DEFAULT_WIDTH : this.width;
    }

    public void setWidth(Integer newValue)
    {
        this.width = newValue == null || newValue == DEFAULT_WIDTH ? null : Math.max(MIN_SIZE, newValue);
    }

    /**
     * @return how far it goes from the facade, in cm
     */
    public Integer getDepth()
    {
        return this.depth == null ? DEFAULT_DEPTH : this.depth;
    }

    public void setDepth(Integer newValue)
    {
        this.depth = newValue == null || newValue == DEFAULT_DEPTH ? null : Math.max(MIN_SIZE, newValue);
    }

    /**
     * @return the room left under it, in cm, from the floor of its level
     */
    public Integer getHeight()
    {
        return this.height == null ? DEFAULT_HEIGHT : this.height;
    }

    public void setHeight(Integer newValue)
    {
        this.height = newValue == null || newValue == DEFAULT_HEIGHT ? null : Math.max(MIN_SIZE, newValue);
    }

    /**
     * @return true if posts carry it: by default once it goes too far from its facade
     */
    public Boolean getPosts()
    {
        return this.posts == null ? isNeedingPosts() : this.posts;
    }

    public void setPosts(Boolean newValue)
    {
        this.posts = newValue == null || newValue == isNeedingPosts() ? null : newValue;
    }

    private boolean isNeedingPosts()
    {
        return getDepth() > WIDEST_CARRIED || getLevel() != null && findBackFace() == null;
    }

    double getUnderside()
    {
        return (getLevel() == null ? 0 : getLevel().getElevation()) + getHeight();
    }

    double getTop()
    {
        return getUnderside() + THICKNESS;
    }

    /**
     * @return the squares its posts take on the plan
     */
    List<Area> getPostShapes()
    {
        List<Area> shapes = new ArrayList<Area>();
        if (!getPosts())
        {
            return shapes;
        }
        double w = getWidth() / 2.0 - POST_SIZE / 2;
        int gaps = (int) Math.max(1, Math.ceil(2 * w / POST_GAP));
        for (int i = 0; i <= gaps; i++)
        {
            double x = -w + 2 * w * i / gaps;
            shapes.add(createPost(x, getDepth() - POST_SIZE / 2));
            if (getLevel() == null || findBackFace() == null)
            {
                shapes.add(createPost(x, POST_SIZE / 2));
            }
        }
        return shapes;
    }

    private Area createPost(double x, double y)
    {
        return new Area(new Rectangle2D.Double(x - POST_SIZE / 2, y - POST_SIZE / 2, POST_SIZE, POST_SIZE)).createTransformedArea(getToPlan());
    }

    /**
     * @return what it is made of seen from above: a roof is one piece, a pergola its frame and its slats
     */
    List<Area> getBeams()
    {
        double w = getWidth() / 2.0;
        double d = getDepth();
        List<Area> beams = new ArrayList<Area>();
        if (getKind() == CanopyKind.ROOF)
        {
            beams.add(getArea());
            return beams;
        }
        List<Rectangle2D> boxes = new ArrayList<Rectangle2D>(List.of(new Rectangle2D.Double(-w, 0, 2 * w, BEAM),
                new Rectangle2D.Double(-w, d - BEAM, 2 * w, BEAM), new Rectangle2D.Double(-w, BEAM, BEAM, d - 2 * BEAM),
                new Rectangle2D.Double(w - BEAM, BEAM, BEAM, d - 2 * BEAM)));
        int gaps = (int) Math.max(1, Math.round((2 * w - 2 * BEAM) / SLAT_GAP));
        for (int i = 1; i < gaps; i++)
        {
            boxes.add(new Rectangle2D.Double(-w + BEAM + (2 * w - 2 * BEAM) * i / gaps - SLAT / 2, BEAM, SLAT, d - 2 * BEAM));
        }
        boxes.forEach(aBox -> beams.add(new Area(aBox).createTransformedArea(getToPlan())));
        return beams;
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
        return List.of();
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
        int step = reach > 0 ? 5 : 1;
        if (index == 2)
        {
            setDepth((int) Math.round(own.getY() / step) * step);
            return;
        }
        double sign = index == 0 ? -1 : 1;
        double before = getWidth() / 2.0;
        setWidth((int) Math.round((own.getX() * sign + before) / step) * step);
        layAt(PlanGeometry.clean(toPlan(sign * (getWidth() / 2.0 - before), 0)));
    }

    @Override
    protected List<Object> getSettings()
    {
        return Arrays.asList(this.kind, this.width, this.depth, this.height, this.posts, this.name);
    }

    @Override
    protected void setSettings(List<?> settings)
    {
        this.kind = (CanopyKind) settings.get(0);
        this.width = (Integer) settings.get(1);
        this.depth = (Integer) settings.get(2);
        this.height = (Integer) settings.get(3);
        this.posts = (Boolean) settings.get(4);
        this.name = (String) settings.get(5);
    }

    /**
     * Above the terrace and the steps it covers
     */
    @Override
    public int getZ()
    {
        return -19;
    }

    /**
     * By its edges, its posts and its name: what it covers stays within reach
     */
    @Override
    public boolean contains(Point2D p)
    {
        if (isToolIcon())
        {
            return super.contains(p);
        }
        Point2D own = toOwn(p);
        double w = getWidth() / 2.0;
        double inside = Math.min(w - Math.abs(own.getX()), Math.min(own.getY(), getDepth() - own.getY()));
        return inside >= 0 && (inside < EDGE || Math.abs(own.getX()) < 60 && Math.abs(own.getY() - getDepth() / 2.0) < 20);
    }

    @Override
    public void draw(Graphics2D g2)
    {
        if (isToolIcon())
        {
            new PlanToolIcons(g2).drawCanopy(super.getLocation());
            return;
        }
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(PlanDrawing.INK);
        // Above the plane of the cut
        g2.setStroke(DASHES);
        if (getKind() == CanopyKind.PERGOLA)
        {
            g2.setColor(SLATS);
            getBeams().forEach(g2::draw);
            g2.setColor(PlanDrawing.INK);
        }
        g2.draw(getArea());
        g2.setStroke(new BasicStroke(1.2f));
        for (Area aPost : getPostShapes())
        {
            g2.setColor(PlanDrawing.CONCRETE);
            g2.fill(aPost);
            g2.setColor(PlanDrawing.INK);
            g2.draw(aPost);
        }
        drawLabel(g2, this.name != null ? this.name : getKind() == CanopyKind.PERGOLA ? PlanDrawing.getString("plan.choice.canopy.pergola")
                : PlanDrawing.getString("plan.canopy.roof"), getSizeText(), getWidth(), getDepth(), BEHIND_TEXT);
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
        return true;
    }

    @Override
    protected String getTitlePrefix()
    {
        return "canopy";
    }

    @Override
    public CanopyNode clone()
    {
        return (CanopyNode) super.clone();
    }

    private CanopyKind kind;

    /** Null for what it is: a terrace, a balcony... */
    private String name;

    private Integer width;

    private Integer depth;

    private Integer height;

    private Boolean posts;

    static final double THICKNESS = 20;

    private static final int DEFAULT_WIDTH = 350;

    private static final int DEFAULT_DEPTH = 300;

    private static final int DEFAULT_HEIGHT = 230;

    private static final int MIN_SIZE = 40;

    /** Deeper than this, a facade alone doesn't carry it */
    private static final int WIDEST_CARRIED = 150;

    private static final double POST_SIZE = 15;

    /** Between two posts at most */
    private static final double POST_GAP = 400;

    private static final double BEAM = 12;

    private static final double SLAT = 5;

    private static final double SLAT_GAP = 40;

    /** Width of its edge under the mouse */
    private static final double EDGE = 14;

    private static final Color SLATS = new Color(0xB49B7C);

    private static final Color BEHIND_TEXT = new Color(255, 255, 255, 200);

    private static final Stroke DASHES = new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 8, 4 }, 0);
}
