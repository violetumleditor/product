package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.Area;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * The way from the street to the garage, or the ramp down to a basement. By itself it stands before the nearest garage door, wherever
 * it goes, and leads to the boundary of the plot; its slope comes from the level of the garage. Dragged away from the door, it is a
 * way as any other. Its origin lies at the door, y goes to the street.
 */
public class DrivewayNode extends PlacedNode
{
    /**
     * @param foot the middle of the door, on the outside of the wall
     * @param angle in which one leaves the garage
     * @param width of the door
     * @param altitude of its threshold, from the natural ground
     */
    private record Door(Point2D foot, double angle, int width, double altitude)
    {
    }

    private Door findDoor()
    {
        if (this.free != null || !(getGraph() instanceof PlanSite) || ((PlanSite) getGraph()).getBuilding() == null)
        {
            return null;
        }
        return PlanCache.get(this, "door", () -> Optional.ofNullable(findNearestDoor(super.getAnchor()))).orElse(null);
    }

    /**
     * @return true while it stands before a garage door
     */
    boolean isAtDoor()
    {
        return findDoor() != null;
    }

    private Door findNearestDoor(Point2D point)
    {
        IBuilding building = ((PlanSite) getGraph()).getBuilding();
        Door nearest = null;
        for (PlanLevel aLevel : building.getLevels())
        {
            for (OpeningNode anOpening : PlacedNode.findAll(aLevel, OpeningNode.class))
            {
                if (anOpening.getKind() != OpeningKind.GARAGE_DOOR || anOpening.getWall() == null)
                {
                    continue;
                }
                Point2D middle = anOpening.getCutPoint(0.5);
                PlanFace face = null;
                for (PlanFace aFace : PlanFace.around(aLevel.getFootprint(), false))
                {
                    face = face == null || aFace.getDistance(middle) < face.getDistance(middle) ? aFace : face;
                }
                if (face == null || face.getDistance(middle) > THICKEST_WALL)
                {
                    continue;
                }
                Point2D foot = PlanGeometry.clean(face.getPoint(face.getAlong(middle)));
                if (nearest == null || foot.distance(point) < nearest.foot().distance(point))
                {
                    double altitude = aLevel.getElevation() + aLevel.getFloorOffset(anOpening) - building.getSection().getDrawing().getGround();
                    nearest = new Door(foot, face.getAngle(), anOpening.getWidth(), altitude);
                }
            }
        }
        return nearest;
    }

    @Override
    Point2D getAnchor()
    {
        Door door = findDoor();
        if (door == null)
        {
            return super.getAnchor();
        }
        double radians = Math.toRadians(door.angle());
        return new Point2D.Double(door.foot().getX() + Math.cos(radians) * getShift(), door.foot().getY() + Math.sin(radians) * getShift());
    }

    @Override
    public double getAngle()
    {
        Door door = findDoor();
        return door == null ? super.getAngle() : door.angle();
    }

    /**
     * Leaves its door, staying where it is
     */
    private void leaveDoor()
    {
        Door door = findDoor();
        if (door != null)
        {
            int formerWidth = getWidth();
            Point2D formerAnchor = getAnchor();
            this.free = Boolean.TRUE;
            this.shift = null;
            setAngle(door.angle());
            layAt(formerAnchor);
            setWidth(formerWidth);
        }
    }

    public Integer getWidth()
    {
        if (this.width != null)
        {
            return this.width;
        }
        Door door = findDoor();
        return door == null ? DEFAULT_WIDTH : Math.max(DEFAULT_WIDTH, door.width() + 2 * BESIDE_DOOR);
    }

    public void setWidth(Integer newValue)
    {
        this.width = null;
        this.width = newValue == null || newValue.equals(getWidth()) ? null : Math.max(MIN_SIZE, newValue);
    }

    /**
     * @return how far it goes: to the boundary of the plot by default
     */
    public Integer getLength()
    {
        return this.length != null ? this.length : (int) Math.round(getWholeLength());
    }

    public void setLength(Integer newValue)
    {
        this.length = newValue == null || Math.abs(newValue - getWholeLength()) < 1 ? null : Math.max(MIN_SIZE, newValue);
    }

    private double getWholeLength()
    {
        PlotNode plot = getGraph() instanceof PlanSite ? ((PlanSite) getGraph()).getPlot() : null;
        if (plot == null)
        {
            return DEFAULT_LENGTH;
        }
        double radians = Math.toRadians(getAngle());
        Point2D from = getAnchor();
        Point2D far = new Point2D.Double(from.getX() - Math.sin(radians) * FAR, from.getY() + Math.cos(radians) * FAR);
        List<double[]> inside = PlanGeometry.getInsideIntervals(from, far, plot.getArea());
        double end = inside.isEmpty() || inside.get(0)[0] > 1e-6 ? 0 : inside.get(0)[1] * FAR;
        return end < MIN_SIZE ? DEFAULT_LENGTH : end;
    }

    public DrivewaySurface getSurface()
    {
        return this.surface == null ? DrivewaySurface.GRAVEL : this.surface;
    }

    public void setSurface(DrivewaySurface newValue)
    {
        this.surface = newValue == DrivewaySurface.GRAVEL ? null : newValue;
    }

    /**
     * @return the altitude of its end at the garage, from the natural ground: below it before a basement
     */
    double getDoorAltitude()
    {
        return this.startHeight != null ? this.startHeight : getAutomaticAltitude();
    }

    /**
     * @return the one of the garage it stands before, turned or moved a little too, else the one of the ground
     */
    private double getAutomaticAltitude()
    {
        Door door = findDoor();
        if (door == null && getGraph() instanceof PlanSite && ((PlanSite) getGraph()).getBuilding() != null)
        {
            Door nearest = findNearestDoor(super.getAnchor());
            Point2D foot = nearest == null ? null : toOwn(nearest.foot());
            door = foot != null && Math.abs(foot.getX()) <= getWidth() / 2.0 && Math.abs(foot.getY()) <= DOOR_REACH ? nearest : null;
        }
        return door == null ? getGroundHeight(getAnchorOfDriveway()) : door.altitude();
    }

    private Point2D getAnchorOfDriveway()
    {
        return super.getAnchor();
    }

    private double getGroundHeight(Point2D point)
    {
        return getGraph() instanceof PlanSite && ((PlanSite) getGraph()).getBuilding() != null ? ((PlanSite) getGraph()).getGroundHeight(point) : 0;
    }

    /**
     * @return the height of the ground at its other end, from the natural ground
     */
    double getEndHeight()
    {
        return getGroundHeight(toPlan(0, getLength()));
    }

    /**
     * @return how much one goes up to the garage, in cm
     */
    double getRise()
    {
        return getDoorAltitude() - getEndHeight();
    }

    /**
     * @return the same one, for the dialog: null, or the automatic one, to follow the garage
     */
    public Integer getStartHeight()
    {
        return (int) Math.round(getDoorAltitude());
    }

    public void setStartHeight(Integer newValue)
    {
        this.startHeight = newValue == null || newValue == Math.round(getAutomaticAltitude()) ? null : newValue;
    }

    /**
     * @return how far aside of the middle of its door its own middle lies
     */
    private double getShift()
    {
        return this.shift == null ? 0 : this.shift;
    }

    private void setShift(double newValue)
    {
        this.shift = Math.abs(newValue) < 0.25 ? null : newValue;
    }

    /**
     * @return in %, positive when one goes up to the garage
     */
    double getSlope()
    {
        return getRise() * 100 / getLength();
    }

    @Override
    protected Area getOwnShape()
    {
        return new Area(new Rectangle2D.Double(-getWidth() / 2.0, 0, getWidth(), getLength()));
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
        double w = getWidth() / 2.0;
        double y = getLength() / 2.0;
        return List.of(new Handle(toPlan(-w, y), getAngle()), new Handle(toPlan(w, y), getAngle()),
                new Handle(toPlan(0, getLength()), getAngle() + 90));
    }

    @Override
    void moveHandle(int index, Point2D point, double reach)
    {
        Point2D own = toOwn(point);
        double step = reach > 0 ? STEP : 1;
        if (index == 2)
        {
            double whole = getWholeLength();
            setLength((int) (Math.abs(own.getY() - whole) < reach ? Math.round(whole) : Math.round(own.getY() / step) * step));
        }
        else
        {
            moveSide(index == 0 ? -1 : 1, own.getX(), step, reach);
        }
    }

    /**
     * Moves one side, the other one staying: up to what lies along it (parking spaces, fence, boundary), never leaving the door
     */
    private void moveSide(int sign, double wanted, double step, double reach)
    {
        double fixed = -sign * getWidth() / 2.0;
        double size = Math.round((wanted - fixed) * sign / step) * step;
        double nearest = reach;
        PlanSite site = (PlanSite) getGraph();
        List<PlacedNode> beside = new ArrayList<PlacedNode>(PlacedNode.findAll(site, ParkingNode.class));
        beside.addAll(PlacedNode.findAll(site, FenceNode.class));
        beside.addAll(PlacedNode.findAll(site, PlotNode.class));
        for (PlacedNode aNode : beside)
        {
            for (List<Point2D> aLoop : PlanGeometry.getLoops(aNode.getArea()))
            {
                for (Point2D aCorner : aLoop)
                {
                    double x = toOwn(aCorner).getX();
                    if (Math.abs(x - wanted) < nearest)
                    {
                        nearest = Math.abs(x - wanted);
                        size = Math.round((x - fixed) * sign);
                    }
                }
            }
        }
        boolean isAtDoor = isAtDoor();
        // The middle of the door lies at -shift
        double smallest = isAtDoor ? Math.max(MIN_SIZE, (-getShift() - fixed) * sign + MIN_SIZE / 2.0) : MIN_SIZE;
        int newWidth = (int) Math.ceil(Math.max(size, smallest));
        double middle = fixed + sign * newWidth / 2.0;
        Point2D anchor = toPlan(middle, 0);
        setWidth(newWidth);
        if (isAtDoor)
        {
            setShift(getShift() + middle);
        }
        else
        {
            layAt(PlanGeometry.clean(anchor));
        }
    }

    /**
     * Brought back before the garage, as it comes by itself
     */
    @Override
    List<MenuChoice> getMenuChoices(Point2D point, double reach)
    {
        boolean isAutomatic = this.free == null && this.shift == null && this.startHeight == null;
        if (isAutomatic || !(getGraph() instanceof PlanSite) || findNearestDoor(getAnchor()) == null)
        {
            return super.getMenuChoices(point, reach);
        }
        return List.of(new MenuChoice("plan.driveway.reset", () -> {
            this.free = null;
            this.shift = null;
            this.startHeight = null;
        }));
    }

    @Override
    void dragTo(Point2D center, boolean wasOutside, boolean wasStanding, double reach)
    {
        leaveDoor();
        putCenter(center);
        Door door = reach > 0 && getGraph() instanceof PlanSite ? findNearestDoor(getAnchor()) : null;
        if (door == null)
        {
            return;
        }
        // Along the facade it slides before its door
        double radians = Math.toRadians(door.angle());
        double x = getAnchor().getX() - door.foot().getX();
        double y = getAnchor().getY() - door.foot().getY();
        double aside = x * Math.cos(radians) + y * Math.sin(radians);
        double ahead = y * Math.cos(radians) - x * Math.sin(radians);
        if (Math.abs(ahead) < DOOR_REACH && Math.abs(aside) <= Math.max(DOOR_REACH, (getWidth() - MIN_SIZE) / 2.0))
        {
            this.free = null;
            setShift(Math.abs(aside) < Math.max(reach, STEP) ? 0 : Math.round(aside / STEP) * STEP);
        }
    }

    @Override
    void turnTo(double degrees)
    {
        leaveDoor();
        super.turnTo(degrees);
    }

    /**
     * Dropped from the tools, wherever it is, it goes before the garage door if there is one
     */
    @Override
    public void setLocation(Point2D aPoint)
    {
        if (this.isFollowingMouse && getGraph() instanceof PlanSite)
        {
            this.free = null;
            this.shift = null;
            layAt(aPoint);
            this.free = findDoor() == null ? Boolean.TRUE : null;
            return;
        }
        super.setLocation(aPoint);
    }

    @Override
    String getSizeText()
    {
        return PlanDrawing.formatCentimeters(getWidth()) + " \u00d7 " + PlanDrawing.formatCentimeters(getLength());
    }

    @Override
    protected List<Object> getSettings()
    {
        return Arrays.asList(this.width, this.length, this.surface, this.free, this.shift, this.startHeight);
    }

    @Override
    protected void setSettings(List<?> settings)
    {
        this.width = (Integer) settings.get(0);
        this.length = (Integer) settings.get(1);
        this.surface = (DrivewaySurface) settings.get(2);
        this.free = (Boolean) settings.get(3);
        this.shift = (Double) settings.get(4);
        this.startHeight = (Integer) settings.get(5);
    }

    @Override
    public int getZ()
    {
        return -35;
    }

    @Override
    public void draw(Graphics2D g2)
    {
        if (isToolIcon())
        {
            new PlanToolIcons(g2).drawDriveway(super.getLocation());
            return;
        }
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(getSurface().getColor());
        g2.fill(getArea());
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(new BasicStroke(2));
        g2.draw(getArea());
        double angle = PlanDrawing.getReadableAngle(Math.toRadians(getAngle() + 90));
        double altitude = getRise();
        double y = getLength() / 2.0;
        double beside = PlanSite.TEXT_SIZE * 0.75;
        boolean isSloping = Math.abs(altitude) >= FLAT;
        Point2D middle = toPlan(0, y);
        Point2D first = new Point2D.Double(middle.getX() + Math.sin(angle) * beside, middle.getY() - Math.cos(angle) * beside);
        Point2D second = new Point2D.Double(middle.getX() - Math.sin(angle) * beside, middle.getY() + Math.cos(angle) * beside);
        PlanDrawing.drawText(g2, PlanDrawing.getString(altitude < -FLAT ? "plan.site.ramp" : "plan.site.driveway"), PlanSite.TEXT_SIZE, true,
                isSloping ? first : middle, angle, PlanDrawing.INK);
        if (isSloping)
        {
            PlanDrawing.drawText(g2, getSlopeText(), PlanSite.TEXT_SIZE, false, second, angle, getSlopeColor());
            drawArrow(g2, altitude > 0);
        }
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    private String getSlopeText()
    {
        return PlanDrawing.getString("plan.site.slope") + " " + PlanDrawing.formatMeters(Math.abs(getSlope())).replaceAll("(?<=\\d)0$", "") + " %";
    }

    private Color getSlopeColor()
    {
        return Math.abs(getSlope()) > STEEPEST ? PlanDrawing.RED : PlanDrawing.INK;
    }

    /**
     * @return true for its first meter from the house
     */
    boolean isAtHouseEnd(Point2D point)
    {
        Point2D own = toOwn(point);
        return Math.abs(own.getX()) <= getWidth() / 2.0 && own.getY() >= 0 && own.getY() <= HOUSE_END;
    }

    /**
     * Draws its end at the house, with its slope, upon the parking spaces hiding it
     */
    void drawHouseEnd(Graphics2D g2)
    {
        double w = getWidth() / 2.0;
        Area end = new Area(new Rectangle2D.Double(-w, 0, 2 * w, HOUSE_END)).createTransformedArea(getToPlan());
        g2.setColor(getSurface().getColor());
        g2.fill(end);
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(new BasicStroke(2));
        g2.draw(end);
        g2.setStroke(new BasicStroke(2, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 12, 7 }, 0));
        g2.draw(getArea());
        boolean isSloping = Math.abs(getRise()) >= FLAT;
        PlanDrawing.drawText(g2, isSloping ? getSlopeText() : PlanDrawing.getString("plan.site.driveway"), PlanSite.TEXT_SIZE, false,
                toPlan(0, HOUSE_END / 2), PlanDrawing.getReadableAngle(Math.toRadians(getAngle())), getSlopeColor());
    }

    /**
     * The way up, as on the stairs
     */
    private void drawArrow(Graphics2D g2, boolean isUpToDoor)
    {
        double half = Math.min(getLength() * 0.42, 250);
        double x = getWidth() / 2.0 - 35;
        double middle = getLength() / 2.0;
        double from = isUpToDoor ? middle + half : middle - half;
        double to = isUpToDoor ? middle - half : middle + half;
        double back = to > from ? -22 : 22;
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Line2D.Double(toPlan(x, from), toPlan(x, to)));
        g2.draw(new Line2D.Double(toPlan(x, to), toPlan(x - 12, to + back)));
        g2.draw(new Line2D.Double(toPlan(x, to), toPlan(x + 12, to + back)));
    }

    @Override
    public boolean isPropertyShown(String propertyName)
    {
        return true;
    }

    @Override
    protected String getTitlePrefix()
    {
        return "driveway";
    }

    @Override
    public DrivewayNode clone()
    {
        return (DrivewayNode) super.clone();
    }

    private Integer width;

    private Integer length;

    private DrivewaySurface surface;

    /** True once taken away from the garage door, else null */
    private Boolean free;

    /** Null in the middle of its door */
    private Double shift;

    /** Altitude of its end at the house, null to follow the garage */
    private Integer startHeight;

    private static final int DEFAULT_WIDTH = 300;

    private static final int DEFAULT_LENGTH = 600;

    private static final int BESIDE_DOOR = 30;

    private static final int MIN_SIZE = 80;

    private static final double HOUSE_END = 80;

    private static final double FAR = 20000;

    private static final double STEP = 5;

    private static final double DOOR_REACH = 100;

    private static final double THICKEST_WALL = 80;

    /** Under this height it is not told from flat */
    static final double FLAT = 5;

    /** In %: steeper, a car scrapes the ground */
    static final double STEEPEST = 18;
}
