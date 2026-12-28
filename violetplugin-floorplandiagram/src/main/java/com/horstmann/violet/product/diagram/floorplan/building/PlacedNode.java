package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import com.horstmann.violet.framework.propertyeditor.IDynamicPropertyBean;
import com.horstmann.violet.product.diagram.abstracts.GeometryCache;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.node.IUndoableStateNode;
import com.horstmann.violet.product.diagram.abstracts.node.RectangularNode;

/**
 * What stands against the walls of a level, turned after them: a staircase, a terrace or a balcony. Dropped from the tools it finds
 * its place by itself, its back to the facade or its side along the wall of a room; dragged, it goes on doing so.
 * <p>
 * It is drawn in coordinates of its own: x along its back, y away from it. The location it keeps is its anchor, the middle of its
 * back, where the origin of these coordinates lies.
 */
public abstract class PlacedNode extends RectangularNode implements IDynamicPropertyBean, IUndoableStateNode
{
    /**
     * A point dragged to change its size
     *
     * @param point on the plan
     * @param direction in which it goes, in degrees clockwise from the x axis of the plan
     */
    record Handle(Point2D point, double direction)
    {
    }

    /**
     * An action of its right click menu
     *
     * @param key of its text
     */
    record MenuChoice(String key, Runnable action)
    {
    }

    /**
     * @param point where the menu is asked for
     * @param reach how near a corner the mouse must be to be on it
     * @return what can be done there, nothing by default
     */
    List<MenuChoice> getMenuChoices(Point2D point, double reach)
    {
        return Collections.emptyList();
    }

    /**
     * @return what it covers, in its own coordinates
     */
    protected abstract Area getOwnShape();

    /**
     * @return the faces it may stand against, its back to them
     */
    protected abstract List<PlanFace> getBackFaces(PlanLevel level);

    /**
     * @return true if it may only stand outside
     */
    protected abstract boolean isAlwaysOutside();

    abstract List<Handle> getHandles();

    /**
     * @return its sizes, told while one of its handles is dragged
     */
    abstract String getSizeText();

    /**
     * Changes its size by one of its handles
     *
     * @param reach how near what attracts it does so, in cm
     */
    abstract void moveHandle(int index, Point2D point, double reach);

    /**
     * @return true for a handle adding something when it is dragged, shown as a "+"
     */
    boolean isAddingHandle(int index)
    {
        return false;
    }

    /**
     * @return true for a handle not shown: the line it moves is dragged itself
     */
    boolean isHiddenHandle(int index)
    {
        return false;
    }

    /**
     * @return the hidden handle of the line a point lies on, -1 for none
     */
    int findHiddenHandle(Point2D point, double reach)
    {
        return -1;
    }

    /**
     * A handle begins to be dragged
     *
     * @return the handle to move from now on: the one of what a "+" added
     */
    int takeHandle(int index, Point2D point)
    {
        return index;
    }

    /**
     * A handle was dropped
     */
    void leaveHandle(int index)
    {
        // Nothing more to do by default
    }

    /**
     * @return false for what is always read upright, hence without a handle to turn it
     */
    boolean isTurnable()
    {
        return true;
    }

    /**
     * @return true if its size is typed as soon as it is selected
     */
    boolean isTypedIn()
    {
        return false;
    }

    void typeIn(String text)
    {
        // Nothing to type by default
    }

    /**
     * @return what is told beside it while its size is still to be typed, null for nothing
     */
    String getTypingHint()
    {
        return null;
    }

    /**
     * A guard rail standing on one of its sides, as high as {@link #RAIL_HEIGHT}
     *
     * @param pBottom altitude of its foot at p
     */
    record Rail(Point2D p, Point2D q, double pBottom, double qBottom)
    {
    }

    /**
     * @return its guard rails, on the plan
     */
    abstract List<Rail> getRails();

    /**
     * @return its settings but where it lies, for an undo
     */
    protected abstract List<Object> getSettings();

    protected abstract void setSettings(List<?> settings);

    /**
     * @return true if what stands against a facade is its foot, not its back: the steps going down to a basement
     */
    protected boolean isFootAtBack()
    {
        return false;
    }

    /**
     * @return how far its back, or its foot, lies from its anchor, away from the facade
     */
    private double getBackDistance()
    {
        Rectangle2D box = getOwnShape().getBounds2D();
        return isFootAtBack() ? box.getMaxY() : -box.getMinY();
    }

    private double getAngleAgainst(PlanFace face)
    {
        return face.getAngle() + (isFootAtBack() ? 180 : 0);
    }

    @Override
    public Object getUndoState()
    {
        List<Object> state = new ArrayList<Object>(getSettings());
        state.add(getAnchor());
        state.add(this.angle);
        return state;
    }

    @Override
    public void setUndoState(Object state)
    {
        GeometryCache.forget();
        List<?> values = (List<?>) state;
        setSettings(values);
        this.angle = (Double) values.get(values.size() - 1);
        layAt((Point2D) values.get(values.size() - 2));
    }

    /**
     * Draws a guard rail seen from above: two thin lines
     */
    static void drawRail(Graphics2D g2, Point2D p, Point2D q)
    {
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        Line2D line = new Line2D.Double(p, q);
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(new BasicStroke(5.4f, BasicStroke.CAP_SQUARE, BasicStroke.JOIN_MITER));
        g2.draw(line);
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(3.6f, BasicStroke.CAP_SQUARE, BasicStroke.JOIN_MITER));
        g2.draw(line);
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    /**
     * @return its angle, clockwise in degrees: 0 when its back is at the top
     */
    public double getAngle()
    {
        return this.angle == null ? 0 : this.angle;
    }

    void setAngle(double newValue)
    {
        GeometryCache.forget(); // what was measured before, if a pass runs
        double normalized = normalize(newValue);
        this.angle = normalized == 0 ? null : normalized;
    }

    static double normalize(double degrees)
    {
        double value = Math.rint((degrees % 360 + 360) % 360 * 1000) / 1000;
        return value >= 360 ? 0 : value;
    }

    /**
     * @return the middle of its back on the plan
     */
    Point2D getAnchor()
    {
        return super.getLocation();
    }

    void layAt(Point2D point)
    {
        GeometryCache.forget();
        super.setLocation(new Point2D.Double(point.getX(), point.getY()));
    }

    AffineTransform getToPlan()
    {
        AffineTransform transform = AffineTransform.getTranslateInstance(getAnchor().getX(), getAnchor().getY());
        double degrees = getAngle();
        if (degrees % 90 == 0)
        {
            transform.quadrantRotate((int) (degrees / 90));
        }
        else
        {
            transform.rotate(Math.toRadians(degrees));
        }
        return transform;
    }

    Point2D toPlan(double x, double y)
    {
        return getToPlan().transform(new Point2D.Double(x, y), null);
    }

    /**
     * @return a point of the plan in its own coordinates
     */
    Point2D toOwn(Point2D point)
    {
        double radians = Math.toRadians(getAngle());
        double dx = point.getX() - getAnchor().getX();
        double dy = point.getY() - getAnchor().getY();
        return new Point2D.Double(dx * Math.cos(radians) + dy * Math.sin(radians), -dx * Math.sin(radians) + dy * Math.cos(radians));
    }

    @Override
    public Shape getShape()
    {
        return getArea();
    }

    /**
     * @return what it covers on the plan
     */
    Area getArea()
    {
        return new Area(PlanCache.get(this, "area", () -> getOwnShape().createTransformedArea(getToPlan())));
    }

    private Rectangle2D getBox()
    {
        return getArea().getBounds2D();
    }

    /**
     * @return the middle of the box around it in its own coordinates, on the plan
     */
    Point2D getCenter()
    {
        Rectangle2D box = getOwnShape().getBounds2D();
        return toPlan(box.getCenterX(), box.getCenterY());
    }

    /**
     * Moves it so that its middle comes to a point; its size may change on the way, inside or outside the walls
     */
    void putCenter(Point2D center)
    {
        for (int i = 0; i < 2; i++)
        {
            Point2D now = getCenter();
            layAt(PlanGeometry.clean(new Point2D.Double(getAnchor().getX() + center.getX() - now.getX(),
                    getAnchor().getY() + center.getY() - now.getY())));
        }
    }

    /**
     * Turns it around its middle
     */
    void turnTo(double degrees)
    {
        Point2D center = getCenter();
        setAngle(degrees);
        putCenter(center);
    }

    PlanLevel getLevel()
    {
        return getGraph() instanceof PlanLevel ? (PlanLevel) getGraph() : null;
    }

    /**
     * @return the altitude of the natural ground
     */
    double getGround()
    {
        PlanLevel level = getLevel();
        return level == null || level.getBuilding() == null ? 0 : level.getBuilding().getSection().getDrawing().getGround();
    }

    /**
     * @return the altitude of the ground of the plot at a point of the plan
     */
    double getGroundAt(Point2D point)
    {
        PlanSite site = getLevel() == null || getLevel().getBuilding() == null ? null : getLevel().getBuilding().getSite();
        return getGround() + (site == null ? 0 : site.getGroundHeight(point));
    }

    /**
     * @return true if it lies outside the walls of its level
     */
    boolean isOutside()
    {
        return PlanCache.get(this, "outside", this::findOutside);
    }

    private boolean findOutside()
    {
        PlanLevel level = getLevel();
        if (level == null)
        {
            return isAlwaysOutside();
        }
        Area footprint = level.getFootprint();
        return isAlwaysOutside() || !footprint.isEmpty() && !footprint.contains(toPlan(0, BESIDE_BACK));
    }

    /**
     * Lays it where it is dropped from the tools: its back to the nearest facade when it is outside, else its side along the nearest
     * wall of the room
     */
    private void fitAt(Point2D point)
    {
        PlanLevel level = getLevel();
        layAt(point);
        if (level == null)
        {
            putCenter(point);
            return;
        }
        boolean isOutside = isAlwaysOutside() || !level.getFootprint().contains(point);
        PlanFace face = null;
        if (isOutside)
        {
            for (PlanFace aFace : getBackFaces(level))
            {
                face = face == null || aFace.getDistance(point) < face.getDistance(point) ? aFace : face;
            }
            if (face != null && face.getDistance(point) < TOOL_REACH)
            {
                standAgainst(level, face, face.getAlong(point), OPENING_REACH);
                return;
            }
            putCenter(point);
            return;
        }
        for (Area aRoom : level.getWallLayout().getRooms())
        {
            if (aRoom.contains(point))
            {
                for (PlanFace aFace : PlanFace.around(aRoom, true))
                {
                    face = face == null || aFace.getDistance(point) < face.getDistance(point) ? aFace : face;
                }
            }
        }
        if (face != null)
        {
            // Along the wall, on the way it already goes as far as possible
            double along = face.getAngle() + 90;
            double difference = normalize(along - getAngle());
            setAngle(difference > 90 && difference < 270 ? along + 180 : along);
        }
        putCenter(point);
        if (face != null && face.getDistance(point) < TOOL_REACH)
        {
            Rectangle2D box = getOwnShape().getBounds2D();
            double half = box.getHeight() / 2;
            double s = face.getAlong(point);
            s = face.getLength() < 2 * half ? s : Math.max(half, Math.min(face.getLength() - half, s));
            Point2D foot = face.getPoint(s);
            double away = box.getWidth() / 2;
            putCenter(new Point2D.Double(foot.getX() + face.nx() * away, foot.getY() + face.ny() * away));
        }
    }

    /**
     * Stands it with its back to a face, within its ends if there is room
     *
     * @param along where its middle is wanted along the face
     * @param openingReach how near the middle of a door or window attracts it
     */
    protected void standAgainst(PlanLevel level, PlanFace face, double along, double openingReach)
    {
        setAngle(getAngleAgainst(face));
        // Outside from now on, which its size may depend on
        layAt(face.getPoint(along));
        Rectangle2D box = getOwnShape().getBounds2D();
        // Along the face, its own x goes to its end or to its start
        double sign = isGoingAlong(face) ? 1 : -1;
        double from = Math.min(sign * box.getMinX(), sign * box.getMaxX());
        double to = Math.max(sign * box.getMinX(), sign * box.getMaxX());
        double lowest = -from;
        double highest = face.getLength() - to;
        double s = Math.max(Math.min(lowest, highest), Math.min(Math.max(lowest, highest), along));
        double nearest = openingReach;
        for (OpeningNode anOpening : level == null ? List.<OpeningNode> of() : level.getFacingOpenings())
        {
            Point2D middle = anOpening.getCutPoint(0.5);
            boolean isInFace = anOpening.getWall() != null && face.getAhead(middle) < 1 && face.getAhead(middle) > -OPENING_DEPTH;
            double itsPlace = face.getAlong(middle);
            if (isInFace && Math.abs(itsPlace - along) < nearest && itsPlace > 0 && itsPlace < face.getLength())
            {
                nearest = Math.abs(itsPlace - along);
                s = itsPlace;
            }
        }
        Point2D foot = face.getPoint(s);
        double back = getBackDistance();
        layAt(PlanGeometry.clean(new Point2D.Double(foot.getX() + face.nx() * back, foot.getY() + face.ny() * back)));
    }

    /**
     * @return true if its own x goes from the start of the face to its end
     */
    private boolean isGoingAlong(PlanFace face)
    {
        double radians = Math.toRadians(getAngle());
        return (face.q().getX() - face.p().getX()) * Math.cos(radians) + (face.q().getY() - face.p().getY()) * Math.sin(radians) > 0;
    }

    /**
     * @return the face its back stands against, null if none
     */
    PlanFace findBackFace()
    {
        PlanLevel level = getLevel();
        if (level == null || !isOutside())
        {
            return null;
        }
        Point2D middle = getBackMiddle();
        for (PlanFace aFace : getBackFaces(level))
        {
            if (Math.abs(aFace.getAhead(middle)) < TOUCHING && aFace.getDistance(middle) < TOUCHING && isSameAngle(getAngleAgainst(aFace), getAngle()))
            {
                return aFace;
            }
        }
        return null;
    }

    /**
     * @return the middle of what stands against the facade, on the plan
     */
    Point2D getBackMiddle()
    {
        return toPlan(0, isFootAtBack() ? getBackDistance() : -getBackDistance());
    }

    protected boolean isSameAngle(double a, double b)
    {
        double difference = normalize(a - b);
        return difference < 0.5 || difference > 359.5;
    }

    /**
     * Drags it
     *
     * @param center where its middle is wanted
     * @param wasOutside where it was before
     * @param wasStanding true if its back was against a face: it takes the direction of any other one
     * @param reach how near a wall attracts it, in cm; 0 for not at all
     */
    void dragTo(Point2D center, boolean wasOutside, boolean wasStanding, double reach)
    {
        PlanLevel level = getLevel();
        if (level == null || reach <= 0)
        {
            putCenter(center);
            return;
        }
        boolean isOutside = isAlwaysOutside() || !level.getFootprint().isEmpty() && !level.getFootprint().contains(center);
        if (isOutside != wasOutside)
        {
            fitAt(center);
            return;
        }
        putCenter(center);
        if (isOutside)
        {
            PlanFace nearest = null;
            double nearestDistance = DRAG_REACH;
            double depth = getOwnShape().getBounds2D().getHeight();
            for (PlanFace aFace : getBackFaces(level))
            {
                Point2D back = new Point2D.Double(center.getX() - aFace.nx() * depth / 2, center.getY() - aFace.ny() * depth / 2);
                if ((wasStanding || isSameAngle(getAngleAgainst(aFace), getAngle())) && aFace.getDistance(back) < nearestDistance)
                {
                    nearest = aFace;
                    nearestDistance = aFace.getDistance(back);
                }
            }
            if (nearest != null)
            {
                standAgainst(level, nearest, nearest.getAlong(center), reach);
                return;
            }
        }
        lineUp(level, reach);
    }

    /**
     * Brings its sides against the walls along them, when they are near
     */
    protected void lineUp(PlanLevel level, double reach)
    {
        List<PlanFace> faces = new ArrayList<PlanFace>(getBackFaces(level));
        for (Area aRoom : level == null ? List.<Area> of() : level.getWallLayout().getRooms())
        {
            faces.addAll(PlanFace.around(aRoom, true));
        }
        Rectangle2D box = getOwnShape().getBounds2D();
        double[][] sides = { { box.getMinX(), 0 }, { box.getMaxX(), 0 }, { box.getMinY(), 1 }, { box.getMaxY(), 1 } };
        double[] shift = new double[2];
        double[] nearest = { reach, reach };
        for (int i = 0; i < 4; i++)
        {
            int axis = (int) sides[i][1];
            Point2D middle = axis == 0 ? toPlan(sides[i][0], box.getCenterY()) : toPlan(box.getCenterX(), sides[i][0]);
            double looking = getAngle() + (axis == 0 ? -90 : 0) + (i % 2 == 0 ? 0 : 180);
            double half = (axis == 0 ? box.getHeight() : box.getWidth()) / 2;
            for (PlanFace aFace : faces)
            {
                double ahead = aFace.getAhead(middle);
                double along = aFace.getAlong(middle);
                if (isSameAngle(aFace.getAngle(), looking) && Math.abs(ahead) < nearest[axis] && along > -half && along < aFace.getLength() + half)
                {
                    nearest[axis] = Math.abs(ahead);
                    shift[axis] = i % 2 == 0 ? -ahead : ahead;
                }
            }
        }
        layAt(PlanGeometry.clean(toPlan(shift[0], shift[1])));
    }

    /**
     * While it is dropped from the tools it follows the mouse, finding its place; else it moves as any element
     */
    void setFollowingMouse(boolean newValue)
    {
        this.isFollowingMouse = newValue;
    }

    @Override
    public Point2D getLocation()
    {
        if (this.toolIcon)
        {
            return super.getLocation();
        }
        Rectangle2D box = getBox();
        return new Point2D.Double(box.getX(), box.getY());
    }

    @Override
    public void setLocation(Point2D aPoint)
    {
        if (this.toolIcon)
        {
            super.setLocation(aPoint);
        }
        else if (this.isFollowingMouse)
        {
            fitAt(aPoint);
        }
        else
        {
            Point2D location = getLocation();
            translate(aPoint.getX() - location.getX(), aPoint.getY() - location.getY());
        }
    }

    @Override
    public void translate(double dx, double dy)
    {
        layAt(new Point2D.Double(getAnchor().getX() + dx, getAnchor().getY() + dy));
    }

    @Override
    public Rectangle2D getBounds()
    {
        if (this.toolIcon)
        {
            return new Rectangle2D.Double(super.getLocation().getX(), super.getLocation().getY(), TOOL_ICON_SIZE, TOOL_ICON_SIZE);
        }
        return getBox();
    }

    /**
     * It shows it is selected by its own shape
     */
    @Override
    public List<Point2D> getSelectionPoints()
    {
        return Collections.emptyList();
    }

    @Override
    public boolean contains(Point2D p)
    {
        return this.toolIcon ? super.contains(p) : getArea().contains(p);
    }

    @Override
    public boolean addConnection(IEdge e)
    {
        return false;
    }

    @Override
    public String getPropertyTitle(String propertyName)
    {
        return PlanDrawing.getString("plan.property." + getTitlePrefix() + propertyName.toLowerCase(Locale.ROOT));
    }

    protected abstract String getTitlePrefix();

    /**
     * Writes what it is and its sizes in its middle, if there is room
     *
     * @param background behind the text, null for none
     */
    protected void drawLabel(Graphics2D g2, String name, String sizes, double width, double depth, Color background)
    {
        double angle = PlanDrawing.getReadableAngle(Math.toRadians(getAngle()));
        double w = Math.max(PlanDrawing.getTextWidth(name, 14, true), PlanDrawing.getTextWidth(sizes, 12, false));
        if (w > width - 10 || depth < 45)
        {
            return;
        }
        Point2D center = getCenter();
        double dx = Math.sin(angle);
        double dy = -Math.cos(angle);
        Point2D first = new Point2D.Double(center.getX() + dx * 9, center.getY() + dy * 9);
        Point2D second = new Point2D.Double(center.getX() - dx * 9, center.getY() - dy * 9);
        if (background != null)
        {
            g2.setColor(background);
            g2.fill(PlanDrawing.getCenteredTextBox(name, 14, true, first, angle));
            g2.fill(PlanDrawing.getCenteredTextBox(sizes, 12, false, second, angle));
        }
        PlanDrawing.drawText(g2, name, 14, true, first, angle, PlanDrawing.INK);
        PlanDrawing.drawText(g2, sizes, 12, false, second, angle, PlanDrawing.INK);
    }

    protected boolean isToolIcon()
    {
        return this.toolIcon;
    }

    /**
     * Makes this node drawn as an icon of the tool bar (only for its prototype)
     */
    public void enableToolIcon()
    {
        this.toolIcon = true;
    }

    @Override
    public PlacedNode clone()
    {
        Point2D anchor = getAnchor();
        PlacedNode cloned = (PlacedNode) super.clone();
        cloned.toolIcon = false;
        cloned.isFollowingMouse = this.toolIcon;
        cloned.layAt(anchor);
        return cloned;
    }

    /**
     * @return those of a level
     */
    static <T extends INode> List<T> findAll(PlanSheet sheet, Class<T> type)
    {
        List<T> found = new ArrayList<T>();
        for (INode aNode : sheet.getAllNodes())
        {
            if (type.isInstance(aNode))
            {
                found.add(type.cast(aNode));
            }
        }
        return found;
    }

    /** Height of a guard rail, as the French standard NF P01-012 asks for */
    static final double RAIL_HEIGHT = 100;

    /** A guard rail is asked for from this fall on, by the same standard */
    static final double RAIL_FALL = 100;

    /** Null for 0 */
    protected Double angle;

    private transient boolean toolIcon;

    protected transient boolean isFollowingMouse;

    static final int TOOL_ICON_SIZE = 40;

    /** How far in front of its back it is told whether it lies outside */
    static final double BESIDE_BACK = 20;

    /** How far from a wall it is still laid against it, from the tools */
    private static final double TOOL_REACH = 250;

    /** How near its back it finds a facade again while it is dragged */
    private static final double DRAG_REACH = 60;

    private static final double OPENING_REACH = 60;

    /** The middle of an opening lies at most this far behind the outside face */
    private static final double OPENING_DEPTH = 60;

    private static final double TOUCHING = 1.5;
}
