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
import java.util.Collections;
import java.util.List;

/**
 * The plot of land the building stands on: its boundaries, their lengths written along them. Its corners and its sides are dragged,
 * corners are added and removed by a right click. Its coordinates of its own are those of its outline.
 */
public class PlotNode extends PlacedNode
{
    public PlotNode()
    {
    }

    /**
     * @param bounds on the plan
     */
    PlotNode(Rectangle2D bounds)
    {
        double w = bounds.getWidth() / 2;
        double h = bounds.getHeight() / 2;
        setCorners(List.of(new Point2D.Double(-w, -h), new Point2D.Double(w, -h), new Point2D.Double(w, h), new Point2D.Double(-w, h)));
        layAt(new Point2D.Double(bounds.getCenterX(), bounds.getCenterY()));
    }

    /**
     * @return its corners, in its own coordinates
     */
    List<Point2D> getCorners()
    {
        List<Point2D> corners = this.outline == null ? List.of() : PlanGeometry.parsePoints(this.outline);
        if (corners.size() < 3)
        {
            double w = DEFAULT_WIDTH / 2.0;
            double h = DEFAULT_DEPTH / 2.0;
            return List.of(new Point2D.Double(-w, -h), new Point2D.Double(w, -h), new Point2D.Double(w, h), new Point2D.Double(-w, h));
        }
        return corners;
    }

    private void setCorners(List<Point2D> corners)
    {
        this.outline = PlanGeometry.formatPoints(corners);
    }

    /**
     * @return the name of the street along its front
     */
    public String getStreet()
    {
        return this.street == null ? PlanDrawing.getString("plan.site.street") : this.street;
    }

    public void setStreet(String newValue)
    {
        String trimmed = newValue == null ? "" : newValue.trim();
        this.street = trimmed.equals(PlanDrawing.getString("plan.site.street")) ? null : trimmed;
    }

    /**
     * @return true while it is a rectangle, whose sizes can be typed
     */
    boolean isRectangle()
    {
        List<Point2D> c = getCorners();
        return c.size() == 4 && c.get(0).distance(c.get(1)) > 1 && Math.abs(c.get(0).getY() - c.get(1).getY()) < 0.01
                && Math.abs(c.get(1).getX() - c.get(2).getX()) < 0.01 && Math.abs(c.get(2).getY() - c.get(3).getY()) < 0.01
                && Math.abs(c.get(3).getX() - c.get(0).getX()) < 0.01;
    }

    public Integer getWidth()
    {
        return (int) Math.round(getOwnShape().getBounds2D().getWidth());
    }

    public void setWidth(Integer newValue)
    {
        resize(newValue, getDepth());
    }

    public Integer getDepth()
    {
        return (int) Math.round(getOwnShape().getBounds2D().getHeight());
    }

    public void setDepth(Integer newValue)
    {
        resize(getWidth(), newValue);
    }

    private void resize(Integer newWidth, Integer newDepth)
    {
        if (!isRectangle() || newWidth == null || newDepth == null || newWidth < SMALLEST || newDepth < SMALLEST)
        {
            return;
        }
        Rectangle2D box = getOwnShape().getBounds2D();
        double x = box.getCenterX() - newWidth / 2.0;
        double y = box.getCenterY() - newDepth / 2.0;
        setCorners(List.of(new Point2D.Double(x, y), new Point2D.Double(x + newWidth, y), new Point2D.Double(x + newWidth, y + newDepth),
                new Point2D.Double(x, y + newDepth)));
    }

    /**
     * @return the boundaries, each seen from inside
     */
    List<PlanFace> getSides()
    {
        return PlanFace.around(getArea(), true);
    }

    /**
     * @return the boundary going from a corner to the next one, seen from inside
     */
    PlanFace getSide(int index)
    {
        List<Point2D> corners = getCorners();
        Point2D from = corners.get(index % corners.size());
        Point2D to = corners.get((index + 1) % corners.size());
        Point2D p = toPlan(from.getX(), from.getY());
        Point2D q = toPlan(to.getX(), to.getY());
        double length = Math.max(1e-6, p.distance(q));
        double nx = (q.getY() - p.getY()) / length;
        double ny = -(q.getX() - p.getX()) / length;
        boolean isIn = getArea().contains((p.getX() + q.getX()) / 2 + nx, (p.getY() + q.getY()) / 2 + ny);
        return new PlanFace(p, q, isIn ? nx : -nx, isIn ? ny : -ny);
    }

    /**
     * @return the side something has its back to, null if none
     */
    PlanFace findSide(PlacedNode node)
    {
        Point2D back = node.getBackMiddle();
        for (PlanFace aSide : getSides())
        {
            if (Math.abs(aSide.getAhead(back)) < TOUCHING && aSide.getDistance(back) < TOUCHING && node.isSameAngle(aSide.getAngle(), node.getAngle()))
            {
                return aSide;
            }
        }
        return null;
    }

    @Override
    protected Area getOwnShape()
    {
        return PlanGeometry.toArea(getCorners());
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

    /**
     * The corners, then the "+" in the middle of each side, which breaks it, then the sides themselves, dragged by their line
     */
    @Override
    List<Handle> getHandles()
    {
        List<Point2D> corners = getCorners();
        List<Handle> handles = new ArrayList<Handle>();
        for (int i = 0; i < corners.size(); i++)
        {
            Point2D before = corners.get((i + corners.size() - 1) % corners.size());
            Point2D after = corners.get((i + 1) % corners.size());
            double toBefore = Math.atan2(before.getY() - corners.get(i).getY(), before.getX() - corners.get(i).getX());
            double toAfter = Math.atan2(after.getY() - corners.get(i).getY(), after.getX() - corners.get(i).getX());
            double x = Math.cos(toBefore) + Math.cos(toAfter);
            double y = Math.sin(toBefore) + Math.sin(toAfter);
            handles.add(new Handle(toPlan(corners.get(i).getX(), corners.get(i).getY()), getAngle() + Math.toDegrees(Math.atan2(y, x))));
        }
        for (int k = 0; k < 2 * corners.size(); k++)
        {
            int i = k % corners.size();
            Point2D p = corners.get(i);
            Point2D q = corners.get((i + 1) % corners.size());
            handles.add(new Handle(toPlan((p.getX() + q.getX()) / 2, (p.getY() + q.getY()) / 2),
                    getAngle() + 90 + Math.toDegrees(Math.atan2(q.getY() - p.getY(), q.getX() - p.getX()))));
        }
        return handles;
    }

    @Override
    boolean isAddingHandle(int index)
    {
        int size = getCorners().size();
        return index >= size && index < 2 * size;
    }

    @Override
    boolean isHiddenHandle(int index)
    {
        return index >= 2 * getCorners().size();
    }

    @Override
    int findHiddenHandle(Point2D point, double reach)
    {
        List<Point2D> corners = getCorners();
        int found = -1;
        double nearest = reach;
        for (int i = 0; i < corners.size(); i++)
        {
            double distance = getSide(i).getDistance(point);
            if (distance < nearest)
            {
                nearest = distance;
                found = 2 * corners.size() + i;
            }
        }
        return found;
    }

    /**
     * A "+" adds a corner in the middle of its side; the fence or the hedge standing along that side is cut there too
     */
    @Override
    int takeHandle(int index, Point2D point)
    {
        if (!isAddingHandle(index))
        {
            return index;
        }
        List<Point2D> corners = new ArrayList<Point2D>(getCorners());
        int side = index - corners.size();
        PlanFace line = getSide(side);
        Point2D p = corners.get(side);
        Point2D q = corners.get((side + 1) % corners.size());
        corners.add(side + 1, new Point2D.Double((p.getX() + q.getX()) / 2, (p.getY() + q.getY()) / 2));
        setCorners(corners);
        for (StandingNode aNode : PlacedNode.findAll((PlanSheet) getGraph(), StandingNode.class))
        {
            double along = line.getAlong(aNode.getBackMiddle());
            double half = aNode.getWidth() / 2.0;
            double middle = line.getLength() / 2;
            if (aNode.isStretchedAlongItsSide() && Math.abs(line.getAhead(aNode.getBackMiddle())) < FenceNode.THICKNESS + 5
                    && aNode.isSameAngle(line.getAngle(), aNode.getAngle()) && along - half < middle - SMALLEST && along + half > middle + SMALLEST)
            {
                double ahead = line.getAhead(aNode.getBackMiddle());
                StandingNode other = (StandingNode) aNode.clone();
                getGraph().addNode(other, aNode.getLocation());
                layBetween(aNode, line, along - half, middle, ahead);
                layBetween(other, line, middle, along + half, ahead);
            }
        }
        return side + 1;
    }

    private void layBetween(StandingNode node, PlanFace side, double from, double to, double ahead)
    {
        node.setWidth((int) Math.round(to - from));
        Point2D foot = side.getPoint((from + to) / 2);
        node.layAt(PlanGeometry.clean(new Point2D.Double(foot.getX() + side.nx() * ahead, foot.getY() + side.ny() * ahead)));
    }

    /**
     * A corner brought back in line with the ones beside it is of no use any more
     */
    @Override
    void leaveHandle(int index)
    {
        List<Point2D> corners = new ArrayList<Point2D>(getCorners());
        int size = corners.size();
        if (index < size && size > 3 && new PlanFace(corners.get((index + size - 1) % size), corners.get((index + 1) % size), 0, 0)
                .getDistance(corners.get(index)) < IN_LINE)
        {
            corners.remove(index);
            this.movedHandle = 0;
            setCorners(corners);
        }
    }

    @Override
    void moveHandle(int index, Point2D point, double reach)
    {
        List<Point2D> corners = new ArrayList<Point2D>(getCorners());
        int size = corners.size();
        Point2D own = toOwn(point);
        this.movedHandle = index;
        if (index < size)
        {
            // In line with the corners beside it: straight angles come by themselves
            Point2D before = corners.get((index + size - 1) % size);
            Point2D after = corners.get((index + 1) % size);
            PlanFace straight = new PlanFace(before, after, 0, 0);
            double along = straight.getAlong(own);
            boolean isInLine = size > 3 && straight.getDistance(own) < reach && along > 0 && along < straight.getLength();
            corners.set(index, isInLine ? straight.getPoint(along) : new Point2D.Double(attract(own.getX(), before.getX(), after.getX(), reach),
                    attract(own.getY(), before.getY(), after.getY(), reach)));
        }
        else
        {
            // A side goes straight ahead, its corners sliding along the sides beside it
            int i = index - 2 * size;
            Point2D p = corners.get(i);
            Point2D q = corners.get((i + 1) % size);
            double length = Math.max(1e-6, p.distance(q));
            double nx = -(q.getY() - p.getY()) / length;
            double ny = (q.getX() - p.getX()) / length;
            double moved = (own.getX() - p.getX()) * nx + (own.getY() - p.getY()) * ny;
            moved = reach > 0 ? Math.rint(moved / STEP) * STEP : Math.rint(moved);
            Point2D a = slide(p, corners.get((i + size - 1) % size), nx, ny, moved);
            Point2D b = slide(q, corners.get((i + 2) % size), nx, ny, moved);
            if (a == null || b == null)
            {
                return;
            }
            corners.set(i, a);
            corners.set((i + 1) % size, b);
        }
        if (isSound(corners))
        {
            setCorners(corners);
        }
    }

    private double attract(double value, double first, double second, double reach)
    {
        double nearest = Math.abs(value - first) < Math.abs(value - second) ? first : second;
        return Math.abs(value - nearest) < reach ? nearest : reach > 0 ? Math.rint(value / STEP) * STEP : Math.rint(value);
    }

    /**
     * @return where a corner goes along the side leading to it when the side starting there moves ahead, null if it can't
     */
    private Point2D slide(Point2D corner, Point2D beside, double nx, double ny, double moved)
    {
        double dx = corner.getX() - beside.getX();
        double dy = corner.getY() - beside.getY();
        double ahead = dx * nx + dy * ny;
        double length = Math.hypot(dx, dy);
        if (Math.abs(ahead) < 0.1 * length)
        {
            return null; // nearly in line
        }
        double share = moved / ahead;
        return share <= -1 ? null : new Point2D.Double(corner.getX() + dx * share, corner.getY() + dy * share);
    }

    /**
     * @return false when its sides cross each other or nothing is left of it
     */
    private boolean isSound(List<Point2D> corners)
    {
        double surface = Math.abs(PlanGeometry.getSignedArea(corners));
        return surface > SMALLEST * SMALLEST && Math.abs(PlanDrawing.getSurface(PlanGeometry.toArea(corners)) - surface) < surface / 1000;
    }

    @Override
    List<MenuChoice> getMenuChoices(Point2D point, double reach)
    {
        List<Point2D> corners = getCorners();
        Point2D own = toOwn(point);
        for (int i = 0; i < corners.size(); i++)
        {
            int corner = i;
            if (corners.get(i).distance(own) < reach)
            {
                return corners.size() < 4 ? List.of() : List.of(new MenuChoice("plan.roof.corner.remove", () -> {
                    List<Point2D> left = new ArrayList<Point2D>(corners);
                    left.remove(corner);
                    if (isSound(left))
                    {
                        setCorners(left);
                    }
                }));
            }
        }
        int nearest = 0;
        double[] distances = new double[corners.size()];
        for (int i = 0; i < corners.size(); i++)
        {
            Point2D p = corners.get(i);
            Point2D q = corners.get((i + 1) % corners.size());
            distances[i] = new PlanFace(p, q, 0, 0).getDistance(own);
            nearest = distances[i] < distances[nearest] ? i : nearest;
        }
        int side = nearest;
        return List.of(new MenuChoice("plan.roof.corner.add", () -> {
            List<Point2D> more = new ArrayList<Point2D>(corners);
            Point2D p = corners.get(side);
            Point2D q = corners.get((side + 1) % corners.size());
            PlanFace line = new PlanFace(p, q, 0, 0);
            double along = Math.max(line.getLength() * 0.1, Math.min(line.getLength() * 0.9, line.getAlong(own)));
            more.add(side + 1, PlanGeometry.clean(line.getPoint(along)));
            setCorners(more);
        }));
    }

    @Override
    String getSizeText()
    {
        List<Point2D> corners = getCorners();
        int size = corners.size();
        if (this.movedHandle >= size)
        {
            int i = this.movedHandle % size;
            return PlanDrawing.formatCentimeters(corners.get(i).distance(corners.get((i + size - 1) % size))) + " / "
                    + PlanDrawing.formatCentimeters(corners.get((i + 1) % size).distance(corners.get((i + 2) % size)));
        }
        int i = Math.max(0, this.movedHandle);
        return PlanDrawing.formatCentimeters(corners.get(i).distance(corners.get((i + size - 1) % size))) + " / "
                + PlanDrawing.formatCentimeters(corners.get(i).distance(corners.get((i + 1) % size)));
    }

    /**
     * Placed by hand, never by itself
     */
    @Override
    void dragTo(Point2D center, boolean wasOutside, boolean wasStanding, double reach)
    {
        putCenter(new Point2D.Double(Math.rint(center.getX()), Math.rint(center.getY())));
    }

    @Override
    protected List<Object> getSettings()
    {
        return Arrays.asList(this.outline, this.street);
    }

    @Override
    protected void setSettings(List<?> settings)
    {
        this.outline = (String) settings.get(0);
        this.street = (String) settings.get(1);
    }

    @Override
    public int getZ()
    {
        return -40;
    }

    /**
     * With the texts around it
     */
    @Override
    public Rectangle2D getOutsideLabelBounds()
    {
        if (isToolIcon())
        {
            return null;
        }
        Rectangle2D box = getArea().getBounds2D();
        PlanSite site = getGraph() instanceof PlanSite ? (PlanSite) getGraph() : null;
        double legend = site == null ? PlanSite.LEGEND_ROOM : site.getLegendRoom();
        double width = Math.max(box.getWidth() + 2 * TEXT_ROOM, site == null ? PlanSite.TITLE_ROOM : site.getTitleRoom());
        return new Rectangle2D.Double(box.getCenterX() - width / 2, box.getY() - TEXT_ROOM - legend, width,
                box.getHeight() + 2 * TEXT_ROOM + legend);
    }

    /**
     * Its ground is painted by the sheet, below the building
     */
    @Override
    public void draw(Graphics2D g2)
    {
        if (isToolIcon())
        {
            new PlanToolIcons(g2).drawPlot(super.getLocation());
            return;
        }
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(BOUNDARY);
        g2.setStroke(new BasicStroke(5, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 60, 14, 10, 14 }, 0));
        g2.draw(getArea());
        g2.setStroke(new BasicStroke(2));
        for (PlanFace aSide : getSides())
        {
            double angle = PlanDrawing.getReadableAngle(Math.atan2(aSide.q().getY() - aSide.p().getY(), aSide.q().getX() - aSide.p().getX()));
            Point2D middle = aSide.getPoint(aSide.getLength() / 2);
            PlanDrawing.drawText(g2, PlanDrawing.formatCentimeters(aSide.getLength()), PlanSite.TEXT_SIZE, true,
                    new Point2D.Double(middle.getX() - aSide.nx() * PlanSite.TEXT_SIZE, middle.getY() - aSide.ny() * PlanSite.TEXT_SIZE), angle,
                    BOUNDARY);
        }
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    @Override
    public boolean isPropertyShown(String propertyName)
    {
        return "street".equals(propertyName) || isRectangle();
    }

    @Override
    protected String getTitlePrefix()
    {
        return "plot";
    }

    @Override
    public PlotNode clone()
    {
        return (PlotNode) super.clone();
    }

    /** Within a centimeter */
    private static final double IN_LINE = 1;

    private static final double TOUCHING = 5;

    private String outline;

    private String street;

    private transient int movedHandle;

    static final int DEFAULT_WIDTH = 2000;

    static final int DEFAULT_DEPTH = 3000;

    private static final int SMALLEST = 300;

    private static final double STEP = 5;

    private static final double TEXT_ROOM = 120;

    static final Color BOUNDARY = new Color(0xA8322A);
}
