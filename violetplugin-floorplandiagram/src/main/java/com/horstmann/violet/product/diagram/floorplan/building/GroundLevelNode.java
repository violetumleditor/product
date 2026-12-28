package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * How high the ground of the plot lies at a point, from the natural ground (0). Laid where it is known, its height typed at once or its
 * handle dragged: the ground slopes by itself from a level to the next one (see {@link GroundRelief}). Until a height is given it only
 * tells the one the ground has there.
 */
public class GroundLevelNode extends PlacedNode
{
    /**
     * @return in cm; the one of the ground there while none was given
     */
    public Integer getHeight()
    {
        if (this.height != null)
        {
            return this.height;
        }
        GroundRelief relief = getGraph() instanceof PlanSite ? ((PlanSite) getGraph()).getRelief() : null;
        return relief == null ? 0 : (int) Math.round(relief.getHeight(getAnchor()));
    }

    public void setHeight(Integer newValue)
    {
        this.height = newValue == null || this.height == null && newValue.equals(getHeight()) ? null : newValue;
    }

    /**
     * @return true once its height was given: 0 may be
     */
    boolean isKnown()
    {
        return this.height != null;
    }

    @Override
    protected Area getOwnShape()
    {
        double width = PlanDrawing.getTextWidth(getText(), PlanSite.TEXT_SIZE, true) + MARK + 2 * GAP;
        String ngf = getNgfText();
        double nextLine = ngf == null ? 0 : PlanSite.TEXT_SIZE * 0.8;
        width = ngf == null ? width : Math.max(width, PlanDrawing.getTextWidth(ngf, PlanSite.TEXT_SIZE * 0.7, false) + MARK + 2 * GAP);
        return new Area(new Rectangle2D.Double(isOnTheLeft() ? MARK / 2 - width : -MARK / 2, -MARK - GAP - nextLine, width,
                MARK + 2 * GAP + nextLine));
    }

    private String getText()
    {
        return PlanDrawing.formatAltitude(getHeight());
    }

    private String getNgfText()
    {
        PlanSite site = getGraph() instanceof PlanSite ? (PlanSite) getGraph() : null;
        Double ngf = site == null ? null : site.getBuilding().getSection().getDrawing().getNgf();
        return ngf == null ? null : "NGF " + PlanDrawing.formatMeters(ngf + getHeight() / 100.0);
    }

    /**
     * @return true when its text would lie upon the building on the right of its mark
     */
    private boolean isOnTheLeft()
    {
        if (!(getGraph() instanceof PlanSite))
        {
            return false;
        }
        double width = PlanDrawing.getTextWidth(getText(), PlanSite.TEXT_SIZE, true) + GAP;
        double x = getAnchor().getX();
        double y = getAnchor().getY() - MARK;
        Area house = ((PlanSite) getGraph()).getHouse();
        return house.intersects(x + 2, y, width + MARK / 2, MARK - 2) && !house.intersects(x - 2 - width - MARK / 2, y, width + MARK / 2, MARK - 2);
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
    boolean isTurnable()
    {
        return false;
    }

    @Override
    void turnTo(double degrees)
    {
        // Always read upright
    }

    @Override
    List<Rail> getRails()
    {
        return Collections.emptyList();
    }

    /**
     * Above its mark, dragged up or down
     */
    @Override
    List<Handle> getHandles()
    {
        return List.of(new Handle(new Point2D.Double(getAnchor().getX(), getOwnShape().getBounds2D().getMinY() + getAnchor().getY() - HANDLE), 90));
    }

    @Override
    int takeHandle(int index, Point2D point)
    {
        this.zeroY = point.getY() + getHeight();
        return index;
    }

    @Override
    void moveHandle(int index, Point2D point, double reach)
    {
        double step = reach > 0 ? STEP : 1;
        this.height = (int) (Math.rint((this.zeroY - point.getY()) / step) * step);
    }

    @Override
    String getSizeText()
    {
        return getText();
    }

    @Override
    boolean isTypedIn()
    {
        return true;
    }

    /**
     * In centimeters, as every size; in meters with a comma or a point: "120" and "1,2" are the same
     */
    @Override
    void typeIn(String text)
    {
        String number = text.replace(',', '.').replace("+", "");
        try
        {
            this.height = (int) Math.round(Double.parseDouble(number) * (number.contains(".") ? 100 : 1));
        }
        catch (NumberFormatException e)
        {
            return; // "-", to be continued
        }
    }

    @Override
    String getTypingHint()
    {
        return isKnown() ? null : PlanDrawing.getString("plan.groundlevel.hint");
    }

    @Override
    void dragTo(Point2D center, boolean wasOutside, boolean wasStanding, double reach)
    {
        Point2D now = getCenter();
        layNear(new Point2D.Double(getAnchor().getX() + center.getX() - now.getX(), getAnchor().getY() + center.getY() - now.getY()), reach);
    }

    @Override
    public void setLocation(Point2D aPoint)
    {
        if (this.isFollowingMouse && getGraph() instanceof PlanSite)
        {
            layNear(aPoint, TOOL_REACH);
            return;
        }
        super.setLocation(aPoint);
    }

    /**
     * Onto a corner of the plot or of the building, else onto one of their sides, else where it is asked
     */
    private void layNear(Point2D point, double reach)
    {
        PlanSite site = getGraph() instanceof PlanSite ? (PlanSite) getGraph() : null;
        List<List<Point2D>> loops = new ArrayList<List<Point2D>>();
        if (site != null && site.getPlot() != null)
        {
            loops.addAll(PlanGeometry.getLoops(site.getPlot().getArea()));
            loops.addAll(PlanGeometry.getLoops(site.getHouse()));
        }
        Point2D nearest = null;
        for (List<Point2D> aLoop : loops)
        {
            for (Point2D aCorner : aLoop)
            {
                nearest = aCorner.distance(point) < (nearest == null ? reach : nearest.distance(point)) ? aCorner : nearest;
            }
        }
        if (nearest == null)
        {
            for (List<Point2D> aLoop : loops)
            {
                for (int i = 0; i < aLoop.size(); i++)
                {
                    PlanFace side = new PlanFace(aLoop.get(i), aLoop.get((i + 1) % aLoop.size()), 0, 0);
                    if (side.getDistance(point) < (nearest == null ? reach : nearest.distance(point)))
                    {
                        nearest = side.getPoint(Math.max(0, Math.min(side.getLength(), side.getAlong(point))));
                    }
                }
            }
        }
        layAt(PlanGeometry.clean(nearest == null ? point : nearest));
    }

    @Override
    protected List<Object> getSettings()
    {
        return Arrays.asList(this.height);
    }

    @Override
    protected void setSettings(List<?> settings)
    {
        this.height = (Integer) settings.get(0);
    }

    @Override
    public int getZ()
    {
        return -15;
    }

    @Override
    public void draw(Graphics2D g2)
    {
        if (isToolIcon())
        {
            new PlanToolIcons(g2).drawGroundLevel(super.getLocation());
            return;
        }
        Color oldColor = g2.getColor();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(BEHIND);
        g2.fill(getArea());
        Color color = isKnown() ? COLOR : PlanDrawing.THIN;
        double x = getAnchor().getX();
        double y = getAnchor().getY();
        Path2D.Double mark = new Path2D.Double();
        mark.moveTo(x, y);
        mark.lineTo(x - MARK / 2, y - MARK);
        mark.lineTo(x + MARK / 2, y - MARK);
        mark.closePath();
        g2.setColor(color);
        g2.fill(mark);
        drawText(g2, getText(), PlanSite.TEXT_SIZE, true, y - MARK / 2, color);
        String ngf = getNgfText();
        if (ngf != null)
        {
            drawText(g2, ngf, PlanSite.TEXT_SIZE * 0.7, false, y - MARK - PlanSite.TEXT_SIZE * 0.4, PlanDrawing.THIN);
        }
        g2.setColor(oldColor);
    }

    private void drawText(Graphics2D g2, String text, double size, boolean isBold, double y, Color color)
    {
        double half = PlanDrawing.getTextWidth(text, size, isBold) / 2 + MARK / 2 + GAP;
        PlanDrawing.drawText(g2, text, size, isBold, new Point2D.Double(getAnchor().getX() + (isOnTheLeft() ? -half : half), y), 0, color);
    }

    @Override
    public boolean isPropertyShown(String propertyName)
    {
        return true;
    }

    @Override
    protected String getTitlePrefix()
    {
        return "groundlevel";
    }

    @Override
    public GroundLevelNode clone()
    {
        return (GroundLevelNode) super.clone();
    }

    /** Null until it is given */
    private Integer height;

    /** Where the mouse would give 0, while the handle is dragged */
    private transient double zeroY;

    private static final double MARK = 32;

    private static final double GAP = 8;

    private static final double HANDLE = 30;

    private static final int STEP = 5;

    private static final double TOOL_REACH = 60;

    static final Color COLOR = new Color(0x8A5A2B);

    private static final Color BEHIND = new Color(255, 255, 255, 190);
}
