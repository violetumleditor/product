package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A staircase. Inside, it goes up to the level above, whose floor it opens; outside, from the natural ground up to the floor of its
 * level or to the terrace it stands against. The number of its steps and their depth come from this height, unless they are given.
 */
public class StairsNode extends PlacedNode
{
    public StairsKind getKind()
    {
        return this.kind == null ? StairsKind.STRAIGHT : this.kind;
    }

    public void setKind(StairsKind newValue)
    {
        this.kind = newValue == StairsKind.STRAIGHT ? null : newValue;
        this.lowerSteps = null;
        this.middleSteps = null;
        if (getLevel() != null && !isOutside())
        {
            lineUp(getLevel(), SAME_WALL_REACH); // its box has changed, it stays against its wall
        }
    }

    /**
     * @return the way one turns going up
     */
    public Hand getTurn()
    {
        return this.turn == null ? Hand.RIGHT : this.turn;
    }

    public void setTurn(Hand newValue)
    {
        this.turn = newValue == Hand.RIGHT ? null : newValue;
    }

    public int getWidth()
    {
        return this.width == null ? getDefaultWidth() : this.width;
    }

    public void setWidth(int newValue)
    {
        int value = Math.max(MIN_WIDTH, Math.min(MAX_WIDTH, newValue));
        this.width = value == getDefaultWidth() ? null : value;
    }

    /** How far from its wall another form may bring it */
    private static final double SAME_WALL_REACH = 15;

    private int getDefaultWidth()
    {
        return getKind() == StairsKind.SPIRAL ? 70 : isOutside() ? 120 : 90;
    }

    public StandardSize getStandardWidth()
    {
        return new StandardSize(getWidth(), WIDTHS);
    }

    public void setStandardWidth(StandardSize newValue)
    {
        setWidth(newValue.getValue());
    }

    /**
     * @return how many times one goes up, one height of step each
     */
    public Integer getStepCount()
    {
        return this.stepCount == null ? getAutomaticStepCount() : this.stepCount;
    }

    public void setStepCount(Integer newValue)
    {
        this.stepCount = newValue == null || newValue == getAutomaticStepCount() ? null : Math.max(1, Math.min(60, newValue));
        this.lowerSteps = null;
        this.middleSteps = null;
    }

    private int getAutomaticStepCount()
    {
        double rise = getTopAltitude() - getBottomAltitude();
        return Math.max(1, isOutside() ? (int) Math.ceil(rise / OUTSIDE_RISER - 1e-6) : (int) Math.round(rise / INSIDE_RISER));
    }

    /**
     * @return the depth of a step, in cm: by default the one giving a comfortable stride with its height
     */
    public Integer getTreadDepth()
    {
        return this.treadDepth == null ? getAutomaticTreadDepth() : this.treadDepth;
    }

    public void setTreadDepth(Integer newValue)
    {
        this.treadDepth = newValue == null || newValue == getAutomaticTreadDepth() ? null : Math.max(15, Math.min(60, newValue));
    }

    private int getAutomaticTreadDepth()
    {
        double riser = (getTopAltitude() - getBottomAltitude()) / getStepCount();
        return isOutside() ? 30 : (int) Math.max(24, Math.min(30, Math.round(STRIDE - 2 * riser)));
    }

    /**
     * @return true for a flat landing where it turns, false for wedge shaped steps
     */
    public Boolean getLanding()
    {
        return this.landing != null;
    }

    public void setLanding(Boolean newValue)
    {
        this.landing = Boolean.TRUE.equals(newValue) ? Boolean.TRUE : null;
        this.lowerSteps = null;
        this.middleSteps = null;
    }

    /**
     * @return true for a landing before the door it goes up to: by default against a facade
     */
    public Boolean getDoorLanding()
    {
        return isWithDoorLanding(isOutside());
    }

    public void setDoorLanding(Boolean newValue)
    {
        this.doorLanding = null;
        this.doorLanding = newValue == null || newValue.equals(getDoorLanding()) ? null : newValue;
    }

    private boolean isWithDoorLanding(boolean isOutside)
    {
        return isOutside && !isFootAtBack() && (this.doorLanding == null ? findPlatform() == null : this.doorLanding);
    }

    /**
     * @return the height it goes up, in cm: by default the one between both levels, or from the ground
     */
    public Integer getRise()
    {
        return (int) Math.round(getTopAltitude() - getBottomAltitude());
    }

    public void setRise(Integer newValue)
    {
        this.rise = null;
        this.rise = newValue == null || newValue <= 0 || newValue.equals(getRise()) ? null : Math.max((int) MIN_RISE, newValue);
    }

    /**
     * @return true with guard rails on its free sides: by default outside, when one could fall from 1 m or more
     */
    public Boolean getGuardRail()
    {
        return this.guardRail == null ? isOutside() && getTopAltitude() - getBottomAltitude() >= RAIL_FALL : this.guardRail;
    }

    public void setGuardRail(Boolean newValue)
    {
        this.guardRail = null;
        this.guardRail = newValue == null || newValue.equals(getGuardRail()) ? null : newValue;
    }

    /**
     * @return true if its dimensions and its distances to the walls are drawn
     */
    public Boolean getDimensions()
    {
        return this.dimensions == null;
    }

    public void setDimensions(Boolean newValue)
    {
        this.dimensions = Boolean.FALSE.equals(newValue) ? Boolean.FALSE : null;
    }

    /**
     * @return the terrace it goes up to, null if none
     */
    PlatformNode findPlatform()
    {
        PlanLevel level = getLevel();
        if (level != null)
        {
            Point2D behind = toPlan(0, -3);
            for (PlatformNode aPlatform : level.getPlatforms())
            {
                if (aPlatform.getArea().contains(behind))
                {
                    return aPlatform;
                }
            }
        }
        return null;
    }

    @Override
    protected boolean isAlwaysOutside()
    {
        return false;
    }

    @Override
    protected boolean isFootAtBack()
    {
        PlanLevel level = getLevel();
        return level != null && level.getElevation() < 0 && level.getElevation() < getGround() && isOutside();
    }

    /**
     * @return the altitude of its foot
     */
    double getBottomAltitude()
    {
        return PlanCache.get(this, "bottom", this::findBottomAltitude);
    }

    private double findBottomAltitude()
    {
        PlanLevel level = getLevel();
        if (level == null)
        {
            return 0;
        }
        return isOutside() ? isFootAtBack() ? level.getElevation() : getGroundBefore(level) : level.getFloorAt(toPlan(0, BESIDE_BACK));
    }

    /**
     * @return the altitude of the ground where outside steps begin, about as far from the wall as flat ground would put it
     */
    private double getGroundBefore(PlanLevel level)
    {
        double rise = Math.abs(level.getFloorAt(toPlan(0, -INSIDE_FACADE)) - getGround());
        return getGroundAt(toPlan(0, rise / OUTSIDE_RISER * getAutomaticOutsideDepth()));
    }

    private double getAutomaticOutsideDepth()
    {
        return this.treadDepth == null ? 30 : this.treadDepth;
    }

    /**
     * @return the altitude of the floor it goes up to
     */
    double getTopAltitude()
    {
        return PlanCache.get(this, "top", this::findTopAltitude);
    }

    private double findTopAltitude()
    {
        double bottom = getBottomAltitude();
        if (this.rise != null)
        {
            return bottom + this.rise;
        }
        PlanLevel level = getLevel();
        if (level == null)
        {
            return bottom + DEFAULT_RISE;
        }
        double top;
        if (isFootAtBack())
        {
            top = getGroundBefore(level);
        }
        else if (isOutside())
        {
            PlatformNode platform = findPlatform();
            top = platform == null ? level.getFloorAt(toPlan(0, -INSIDE_FACADE)) : platform.getTopAltitude();
        }
        else
        {
            PlanLevel above = level.getLevelAbove();
            top = above == null ? level.getElevation() + level.getStructureHeight() + PlanLevel.DEFAULT_FLOOR_THICKNESS
                    : above.getFloorAt(toPlan(0, -BESIDE_BACK));
        }
        return Math.max(bottom + MIN_RISE, top);
    }

    /**
     * @return its steps, in its own coordinates
     */
    StairsLayout getLayout()
    {
        return PlanCache.get(this, "steps", this::findLayout);
    }

    private StairsLayout findLayout()
    {
        double rise = getTopAltitude() - getBottomAltitude();
        boolean isOutside = isOutside();
        double topLanding = isWithDoorLanding(isOutside) ? DOOR_LANDING : 0;
        // Without step nor landing nothing would be left of it
        int risers = topLanding > 0 || getKind() == StairsKind.SPIRAL ? getStepCount() : Math.max(2, getStepCount());
        StairsLayout.Sizes sizes = new StairsLayout.Sizes(getKind(), getWidth(), rise, risers, getTreadDepth(), getTurn() == Hand.RIGHT,
                this.landing != null, this.lowerSteps, this.middleSteps, topLanding,
                !isOutside && getKind() != StairsKind.SPIRAL, isOutside && rise <= SOLID_RISE);
        if (this.layout == null || !this.layout.getSizes().equals(sizes))
        {
            this.layout = new StairsLayout(sizes);
        }
        return this.layout;
    }

    @Override
    protected Area getOwnShape()
    {
        return getLayout().getOutline();
    }

    @Override
    protected List<PlanFace> getBackFaces(PlanLevel level)
    {
        Area footprint = level.getFootprint();
        Area platforms = new Area();
        level.getPlatforms().forEach(aPlatform -> platforms.add(aPlatform.getArea()));
        List<PlanFace> faces = new ArrayList<PlanFace>();
        PlanFace.around(footprint, false).forEach(aFace -> faces.addAll(aFace.getFreeParts(platforms)));
        PlanFace.around(platforms, false).forEach(aFace -> faces.addAll(aFace.getFreeParts(footprint)));
        return faces;
    }

    /**
     * @return its steps under which one can't stand, on the plan: what they cover counts in no habitable surface
     */
    Area getLowPart()
    {
        return new Area(PlanCache.get(this, "low", this::findLowPart));
    }

    private Area findLowPart()
    {
        StairsLayout itsLayout = getLayout();
        Area low = new Area();
        for (StairsLayout.Step aStep : itsLayout.getSteps())
        {
            if (itsLayout.getUnderside(aStep, true) < RoofModel.LIVING_HEIGHT)
            {
                low.add(PlanGeometry.toArea(aStep.getCorners()));
            }
        }
        return low.createTransformedArea(getToPlan());
    }

    /**
     * @return true if one steps on it from this room
     */
    boolean isStartingIn(Area room)
    {
        Rectangle2D first = PlanGeometry.toArea(getLayout().getSteps().get(0).getCorners()).getBounds2D();
        return room.contains(toPlan(first.getCenterX(), first.getCenterY()));
    }

    /**
     * @return what its steps cover on the plan, without what lies between its flights
     */
    Area getStepsArea()
    {
        Area steps = new Area();
        getLayout().getSteps().forEach(aStep -> steps.add(PlanGeometry.toArea(aStep.getCorners())));
        return steps.createTransformedArea(getToPlan());
    }

    /**
     * @return the hole it needs in the floor above, on the plan: where one going up it would hit this floor; empty if there is none
     */
    Area getStairwell()
    {
        return new Area(PlanCache.get(this, "stairwell", this::findStairwell));
    }

    private Area findStairwell()
    {
        PlanLevel level = getLevel();
        if (level == null || level.getLevelAbove() == null || isOutside())
        {
            return new Area();
        }
        StairsLayout itsLayout = getLayout();
        Area well = new Area();
        Area landing = new Area();
        double ceiling = level.getElevation() + level.getCeilingHeight() - getBottomAltitude();
        double rise = getTopAltitude() - getBottomAltitude();
        for (StairsLayout.Step aStep : itsLayout.getSteps())
        {
            if (aStep.isFlat() && aStep.top() > rise - 1)
            {
                landing.add(PlanGeometry.toArea(aStep.getCorners()));
            }
            else if (aStep.top() + HEADROOM > ceiling)
            {
                well.add(PlanGeometry.toArea(aStep.getCorners()));
            }
        }
        if ((getKind() == StairsKind.HALF_TURN || getKind() == StairsKind.TWO_QUARTER_TURNS) && !well.isEmpty())
        {
            well = new Area(well.getBounds2D()); // with what lies between the flights
        }
        else if (getKind() == StairsKind.SPIRAL)
        {
            well = itsLayout.getOutline();
        }
        well.subtract(landing);
        return well.createTransformedArea(getToPlan());
    }

    @Override
    List<Rail> getRails()
    {
        List<Rail> rails = new ArrayList<Rail>();
        PlanLevel level = getLevel();
        if (!getGuardRail() || level == null)
        {
            return rails;
        }
        Area footprint = level.getFootprint();
        Area own = getArea();
        double bottom = getBottomAltitude();
        for (boolean isLeft : new boolean[] { true, false })
        {
            List<double[]> line = getLayout().getSideLine(isLeft);
            for (int i = 0; i + 1 < line.size(); i++)
            {
                double[] a = line.get(i);
                double[] b = line.get(i + 1);
                Point2D p = toPlan(a[0], a[1]);
                Point2D q = toPlan(b[0], b[1]);
                double length = p.distance(q);
                if (length < 1)
                {
                    continue;
                }
                double nx = (q.getY() - p.getY()) / length;
                double ny = -(q.getX() - p.getX()) / length;
                boolean isIn = own.contains((p.getX() + q.getX()) / 2 + nx, (p.getY() + q.getY()) / 2 + ny);
                PlanFace side = new PlanFace(p, q, isIn ? -nx : nx, isIn ? -ny : ny);
                for (PlanFace aPart : side.getFreeParts(footprint))
                {
                    rails.add(new Rail(aPart.p(), aPart.q(), bottom + a[2] + (b[2] - a[2]) * side.getAlong(aPart.p()) / length,
                            bottom + a[2] + (b[2] - a[2]) * side.getAlong(aPart.q()) / length));
                }
            }
        }
        return rails;
    }

    @Override
    List<Handle> getHandles()
    {
        StairsLayout itsLayout = getLayout();
        double w = getWidth() / 2.0;
        List<Handle> handles = new ArrayList<Handle>();
        if (getKind() == StairsKind.SPIRAL)
        {
            Point2D pole = itsLayout.getPole();
            handles.add(new Handle(toPlan(pole.getX(), pole.getY() + getWidth() + StairsLayout.POLE), getAngle() + 90));
            return handles;
        }
        double along = itsLayout.getTurnDistance() / 2;
        handles.add(new Handle(toPlan(-w, along), getAngle()));
        handles.add(new Handle(toPlan(w, along), getAngle()));
        if (itsLayout.getSizes().risers() > 1)
        {
            // The foot, or where it turns
            handles.add(new Handle(toPlan(0, itsLayout.getTurnDistance() + (isTurning() ? 2 * w : 0)), getAngle() + 90));
        }
        if (getKind() == StairsKind.TWO_QUARTER_TURNS && isTurning())
        {
            // How far the first flight lies from the last one
            double side = getTurn() == Hand.RIGHT ? 1 : -1;
            handles.add(new Handle(toPlan(side * (3 * w + itsLayout.getMiddleSteps() * getTreadDepth()), itsLayout.getTurnDistance() + w), getAngle()));
        }
        return handles;
    }

    private boolean isTurning()
    {
        return getKind() != StairsKind.SPIRAL && getLayout().getSteps().stream().anyMatch(aStep -> aStep.left().size() == 1 || aStep.right().size() == 1);
    }

    @Override
    void moveHandle(int index, Point2D point, double reach)
    {
        Point2D own = toOwn(point);
        StairsLayout itsLayout = getLayout();
        if (getKind() == StairsKind.SPIRAL)
        {
            setWidth(round(own.distance(itsLayout.getPole()) - StairsLayout.POLE, reach));
            return;
        }
        if (index < 2)
        {
            double sign = index == 0 ? -1 : 1;
            int before = getWidth();
            if (isOutside())
            {
                setWidth(round(2 * own.getX() * sign, reach)); // on both sides of the door
                return;
            }
            setWidth(round(own.getX() * sign + before / 2.0, reach));
            layAt(toPlan(sign * (getWidth() - before) / 2.0, 0));
            return;
        }
        double start = itsLayout.getSizes().topLanding();
        int treads = itsLayout.getStepCount();
        if (index == 3)
        {
            double side = getTurn() == Hand.RIGHT ? 1 : -1;
            int middle = (int) Math.round((own.getX() * side - 1.5 * getWidth()) / getTreadDepth());
            this.middleSteps = Math.max(0, Math.min(itsLayout.getOuterSteps() + itsLayout.getMiddleSteps(), middle));
            this.lowerSteps = null;
        }
        else if (isTurning())
        {
            int upper = (int) Math.round((own.getY() - getWidth() - start) / getTreadDepth());
            int straight = itsLayout.getOuterSteps();
            int lower = straight - Math.max(0, Math.min(straight, upper));
            this.lowerSteps = lower == straight / 2 ? null : lower;
        }
        else if (treads > 0)
        {
            setTreadDepth((int) Math.round((own.getY() - start) / treads));
        }
    }

    private int round(double length, double reach)
    {
        return (int) (reach > 0 ? Math.round(length / 5) * 5 : Math.round(length));
    }

    @Override
    protected List<Object> getSettings()
    {
        return Arrays.asList(this.kind, this.turn, this.width, this.stepCount, this.treadDepth, this.landing, this.lowerSteps, this.doorLanding,
                this.rise, this.guardRail, this.middleSteps, this.dimensions);
    }

    @Override
    protected void setSettings(List<?> settings)
    {
        this.kind = (StairsKind) settings.get(0);
        this.turn = (Hand) settings.get(1);
        this.width = (Integer) settings.get(2);
        this.stepCount = (Integer) settings.get(3);
        this.treadDepth = (Integer) settings.get(4);
        this.landing = (Boolean) settings.get(5);
        this.lowerSteps = (Integer) settings.get(6);
        this.doorLanding = (Boolean) settings.get(7);
        this.rise = (Integer) settings.get(8);
        this.guardRail = (Boolean) settings.get(9);
        this.middleSteps = (Integer) settings.get(10);
        this.dimensions = (Boolean) settings.get(11);
    }

    @Override
    public int getZ()
    {
        return -20;
    }

    @Override
    public void draw(Graphics2D g2)
    {
        if (isToolIcon())
        {
            new PlanToolIcons(g2).drawStairs(super.getLocation());
            return;
        }
        boolean isCut = !isOutside() && getTopAltitude() - getBottomAltitude() > CUT_RISE;
        drawSteps(g2, isCut ? CUT_HEIGHT : Double.MAX_VALUE, true);
        for (Rail aRail : getRails())
        {
            drawRail(g2, aRail.p(), aRail.q());
        }
        if (getDimensions())
        {
            new StairsDimensions(this).draw(g2);
        }
    }

    /**
     * The place of its dimensions counts to know where it is drawn
     */
    @Override
    public Rectangle2D getOutsideLabelBounds()
    {
        return isToolIcon() || !getDimensions() ? null : new StairsDimensions(this).getBounds();
    }

    @Override
    String getSizeText()
    {
        return PlanDrawing.formatCentimeters(getWidth()) + "  \u2013  " + getDescription();
    }

    /**
     * @return where no guard rail stands around the hole it opens in the floor above: one arrives by the back of the last step
     */
    Area getRailGaps()
    {
        double w = getWidth() / 2.0 + 1;
        Area gaps = PlanGeometry.toArea(List.of(toPlan(-w, 0), toPlan(w, 0), toPlan(w, -10), toPlan(-w, -10)));
        if (getKind() == StairsKind.SPIRAL)
        {
            gaps = PlanGeometry.toArea(getLayout().getSteps().get(getLayout().getSteps().size() - 1).getCorners()).createTransformedArea(getToPlan());
        }
        Point2D pole = getLayout().getPole();
        if (pole != null)
        {
            Point2D p = toPlan(pole.getX(), pole.getY());
            double radius = StairsLayout.POLE + 3;
            gaps.add(new Area(new Ellipse2D.Double(p.getX() - radius, p.getY() - radius, 2 * radius, 2 * radius)));
        }
        return gaps;
    }

    /**
     * Draws it on the plan of the level above, through the hole it opens in the floor
     */
    void drawFromAbove(Graphics2D g2)
    {
        Area well = getStairwell();
        if (well.isEmpty())
        {
            return;
        }
        Shape oldClip = g2.getClip();
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.clip(well);
        drawSteps(g2, Double.MAX_VALUE, false);
        g2.setClip(oldClip);
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(well);
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    /**
     * Draws its steps only, as seen on the plan of the whole plot
     */
    void drawFromFar(Graphics2D g2)
    {
        drawSteps(g2, Double.MAX_VALUE, false);
    }

    /**
     * @param cutHeight height the plan is cut at: what lies higher is dashed
     */
    private void drawSteps(Graphics2D g2, double cutHeight, boolean isWithText)
    {
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        StairsLayout itsLayout = getLayout();
        g2.setColor(FILL);
        g2.fill(getArea());
        g2.setColor(PlanDrawing.INK);
        StairsLayout.Step firstHidden = null;
        Area low = new Area();
        for (StairsLayout.Step aStep : itsLayout.getSteps())
        {
            boolean isHidden = aStep.top() > cutHeight;
            // The front of a dashed step is the back of the one before: drawn twice, its dashes would mix
            Path2D path = isHidden ? toOpenPath(aStep.getCorners()) : toPath(aStep.getCorners());
            firstHidden = isHidden && firstHidden == null ? aStep : firstHidden;
            g2.setStroke(isHidden ? DASHES : new BasicStroke(0.9f));
            g2.draw(path);
            if (!isHidden)
            {
                low.add(new Area(path));
            }
        }
        g2.setStroke(new BasicStroke(1.4f));
        g2.draw(low);
        if (itsLayout.getPole() != null)
        {
            Point2D pole = toPlan(itsLayout.getPole().getX(), itsLayout.getPole().getY());
            g2.fill(new Ellipse2D.Double(pole.getX() - StairsLayout.POLE, pole.getY() - StairsLayout.POLE, 2 * StairsLayout.POLE, 2 * StairsLayout.POLE));
        }
        if (firstHidden != null)
        {
            drawBreak(g2, firstHidden);
        }
        drawWay(g2);
        if (isWithText)
        {
            drawText(g2);
        }
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    private Path2D toPath(List<Point2D> corners)
    {
        List<Point2D> onPlan = new ArrayList<Point2D>();
        corners.forEach(p -> onPlan.add(toPlan(p.getX(), p.getY())));
        return PlanGeometry.toPath(onPlan);
    }

    private Path2D toOpenPath(List<Point2D> corners)
    {
        Path2D path = new Path2D.Double();
        for (Point2D aCorner : corners)
        {
            Point2D p = toPlan(aCorner.getX(), aCorner.getY());
            if (path.getCurrentPoint() == null)
            {
                path.moveTo(p.getX(), p.getY());
            }
            path.lineTo(p.getX(), p.getY());
        }
        return path;
    }

    /**
     * Where the plan cuts it: a line with a zigzag, inside the first step above the cut, so upon none of the edges of the steps
     */
    private void drawBreak(Graphics2D g2, StairsLayout.Step step)
    {
        Point2D from;
        Point2D to;
        if (isTurn(step))
        {
            // From the point it turns around: to the corner of a landing, else through the middle of the step
            boolean isLeftOuter = step.right().size() == 1;
            List<Point2D> outer = isLeftOuter ? step.left() : step.right();
            from = isLeftOuter ? step.right().get(0) : step.left().get(0);
            to = step.isFlat() ? outer.get(1) : findMiddle(outer);
        }
        else if (getKind() == StairsKind.SPIRAL)
        {
            boolean isRight = getTurn() == Hand.RIGHT;
            from = findMiddle(isRight ? step.right() : step.left());
            to = findMiddle(isRight ? step.left() : step.right());
        }
        else
        {
            from = getPointBetween(step.left().get(0), step.left().get(step.left().size() - 1), 0.3);
            to = getPointBetween(step.right().get(0), step.right().get(step.right().size() - 1), 0.7);
        }
        from = toPlan(from.getX(), from.getY());
        to = toPlan(to.getX(), to.getY());
        double length = Math.max(1, from.distance(to));
        double ux = (to.getX() - from.getX()) / length;
        double uy = (to.getY() - from.getY()) / length;
        Path2D.Double line = new Path2D.Double();
        line.moveTo(from.getX(), from.getY());
        // The zigzag lies between the line of the way up and the outer side
        double[][] points = { { -6, 0 }, { -2, -7 }, { 2, 7 }, { 6, 0 } };
        for (double[] aPoint : points)
        {
            double along = length * 0.74 + aPoint[0];
            line.lineTo(from.getX() + ux * along - uy * aPoint[1], from.getY() + uy * along + ux * aPoint[1]);
        }
        line.lineTo(to.getX(), to.getY());
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(line);
    }

    private boolean isTurn(StairsLayout.Step step)
    {
        return step.left().size() == 1 || step.right().size() == 1;
    }

    private Point2D getPointBetween(Point2D p, Point2D q, double share)
    {
        return new Point2D.Double(p.getX() + (q.getX() - p.getX()) * share, p.getY() + (q.getY() - p.getY()) * share);
    }

    /**
     * @return the point halfway along a line
     */
    private Point2D findMiddle(List<Point2D> line)
    {
        double length = 0;
        for (int i = 0; i + 1 < line.size(); i++)
        {
            length += line.get(i).distance(line.get(i + 1));
        }
        double left = length / 2;
        for (int i = 0; i + 1 < line.size(); i++)
        {
            double part = line.get(i).distance(line.get(i + 1));
            if (part > 0 && left <= part)
            {
                return getPointBetween(line.get(i), line.get(i + 1), left / part);
            }
            left -= part;
        }
        return line.get(line.size() - 1);
    }

    /**
     * The way up: a line in the middle of the steps, with an arrow
     */
    private void drawWay(Graphics2D g2)
    {
        List<Point2D> way = new ArrayList<Point2D>();
        List<StairsLayout.Step> steps = getLayout().getSteps();
        for (StairsLayout.Step aStep : steps)
        {
            if (isTurn(aStep))
            {
                addWayAroundTurn(way, aStep);
            }
            else
            {
                way.add(aStep.getFrontMiddle());
            }
        }
        StairsLayout.Step last = steps.get(steps.size() - 1);
        way.add(last.getBackMiddle());
        way.replaceAll(p -> toPlan(p.getX(), p.getY()));
        Path2D.Double line = new Path2D.Double();
        line.moveTo(way.get(0).getX(), way.get(0).getY());
        way.forEach(p -> line.lineTo(p.getX(), p.getY()));
        g2.setStroke(new BasicStroke(1f));
        g2.draw(line);
        g2.fill(new Ellipse2D.Double(way.get(0).getX() - 3, way.get(0).getY() - 3, 6, 6));
        Point2D tip = way.get(way.size() - 1);
        Point2D before = way.get(way.size() - 2);
        double direction = Math.atan2(tip.getY() - before.getY(), tip.getX() - before.getX());
        Path2D.Double arrow = new Path2D.Double();
        arrow.moveTo(tip.getX() - 11 * Math.cos(direction - 0.4), tip.getY() - 11 * Math.sin(direction - 0.4));
        arrow.lineTo(tip.getX(), tip.getY());
        arrow.lineTo(tip.getX() - 11 * Math.cos(direction + 0.4), tip.getY() - 11 * Math.sin(direction + 0.4));
        g2.setStroke(new BasicStroke(1.4f));
        g2.draw(arrow);
    }

    /**
     * Adds the way over a step which turns: always as far from the point it turns around as in the middle of the flights
     */
    private void addWayAroundTurn(List<Point2D> way, StairsLayout.Step step)
    {
        boolean isLeftOuter = step.right().size() == 1;
        List<Point2D> outer = isLeftOuter ? step.left() : step.right();
        Point2D pivot = isLeftOuter ? step.right().get(0) : step.left().get(0);
        double half = getWidth() / 2.0;
        double radius = half + (getKind() == StairsKind.HALF_TURN ? StairsLayout.GAP / 2 : 0);
        Point2D first = outer.get(0);
        Point2D entry = getPointBetween(pivot, first, radius / Math.max(1, pivot.distance(first)));
        way.add(entry);
        if (!step.isFlat())
        {
            return;
        }
        // Straight on to the middle of the landing, and across it to the other flight if it is beside
        Point2D corner = outer.get(1);
        double depth = Math.max(1, first.distance(corner));
        double dx = (corner.getX() - first.getX()) / depth * half;
        double dy = (corner.getY() - first.getY()) / depth * half;
        way.add(new Point2D.Double(entry.getX() + dx, entry.getY() + dy));
        if (getKind() == StairsKind.HALF_TURN)
        {
            Point2D last = outer.get(outer.size() - 1);
            Point2D exit = getPointBetween(pivot, last, radius / Math.max(1, pivot.distance(last)));
            way.add(new Point2D.Double(exit.getX() + dx, exit.getY() + dy));
        }
    }

    /**
     * How many steps, their height and depth, along its longest flight: "15 x 18 / 26"
     */
    private void drawText(Graphics2D g2)
    {
        StairsLayout.Flight longest = null;
        for (StairsLayout.Flight aFlight : getLayout().getFlights())
        {
            longest = longest == null || aFlight.from().distance(aFlight.to()) > longest.from().distance(longest.to()) + 1 ? aFlight : longest;
        }
        String text = getDescription();
        if (longest == null || PlanDrawing.getTextWidth(text, TEXT_SIZE, false) > longest.from().distance(longest.to()) - 4)
        {
            return;
        }
        Point2D p = toPlan(longest.from().getX(), longest.from().getY());
        Point2D q = toPlan(longest.to().getX(), longest.to().getY());
        double angle = PlanDrawing.getReadableAngle(Math.atan2(q.getY() - p.getY(), q.getX() - p.getX()));
        double away = getWidth() / 4.0;
        // Beyond the place where the plan cuts it
        double room = (p.distance(q) - PlanDrawing.getTextWidth(text, TEXT_SIZE, false)) / 2 / p.distance(q);
        double share = getKind() == StairsKind.STRAIGHT && !isOutside() ? 0.5 + Math.min(0.2, room) : 0.5;
        Point2D center = new Point2D.Double(p.getX() + (q.getX() - p.getX()) * share + Math.sin(angle) * away,
                p.getY() + (q.getY() - p.getY()) * share - Math.cos(angle) * away);
        Shape box = PlanDrawing.getCenteredTextBox(text, TEXT_SIZE, false, center, angle);
        g2.setColor(FILL);
        g2.fill(box);
        PlanDrawing.drawText(g2, text, TEXT_SIZE, false, center, angle, PlanDrawing.INK);
    }

    /**
     * @return its steps in words: "15 x 18 / 26"
     */
    String getDescription()
    {
        StairsLayout itsLayout = getLayout();
        String text = itsLayout.getSizes().risers() + " \u00d7 " + PlanDrawing.formatCentimeters(Math.round(itsLayout.getRiser() * 10) / 10.0);
        return getKind() == StairsKind.SPIRAL ? text : text + " / " + getTreadDepth();
    }

    @Override
    public boolean isPropertyShown(String propertyName)
    {
        StairsKind form = getKind();
        switch (propertyName)
        {
        case "turn":
            return form != StairsKind.STRAIGHT;
        case "treadDepth":
            return form != StairsKind.SPIRAL;
        case "landing":
            return form != StairsKind.STRAIGHT && form != StairsKind.SPIRAL;
        case "doorLanding":
            return isOutside() && !isFootAtBack() && form != StairsKind.SPIRAL;
        case "guardRail":
            return isOutside();
        default:
            return true;
        }
    }

    @Override
    protected String getTitlePrefix()
    {
        return "stairs";
    }

    @Override
    public StairsNode clone()
    {
        StairsNode cloned = (StairsNode) super.clone();
        cloned.layout = null;
        return cloned;
    }

    private StairsKind kind;

    private Hand turn;

    private Integer width;

    private Integer stepCount;

    private Integer treadDepth;

    private Boolean landing;

    /** How many steps come before the turn, null for half of them */
    private Integer lowerSteps;

    /** Between two quarter turns, null for the automatic number */
    private Integer middleSteps;

    private Boolean doorLanding;

    private Integer rise;

    private Boolean guardRail;

    /** False to hide them */
    private Boolean dimensions;

    private transient StairsLayout layout;

    private static final int[] WIDTHS = { 70, 80, 90, 100, 120, 150 };

    private static final int MIN_WIDTH = 50;

    private static final int MAX_WIDTH = 1000;

    /** Heights of a step: the usual one inside, the highest one outside */
    private static final double INSIDE_RISER = 18;

    private static final double OUTSIDE_RISER = 17.5;

    /** Twice the height of a step and its depth: Blondel's rule */
    private static final double STRIDE = 62;

    private static final double MIN_RISE = 10;

    private static final double DEFAULT_RISE = 270;

    private static final double DOOR_LANDING = 100;

    /** Up to this height, outside steps are built up from the ground */
    private static final double SOLID_RISE = 120;

    /** Free height left above the steps under the floor above */
    private static final double HEADROOM = 200;

    /** Behind the outside face of a wall, the room it encloses */
    private static final double INSIDE_FACADE = 50;

    private static final double CUT_RISE = 150;

    private static final double CUT_HEIGHT = 110;

    private static final double TEXT_SIZE = 11;

    private static final Color FILL = new Color(0xFCF8F1);

    private static final Stroke DASHES = new BasicStroke(0.8f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 6, 4 }, 0);
}
