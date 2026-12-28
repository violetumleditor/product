package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.horstmann.violet.framework.propertyeditor.IDynamicPropertyBean;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.node.IUndoableStateNode;
import com.horstmann.violet.product.diagram.abstracts.node.RectangularNode;

/**
 * What lies on the slopes of a roof: a roof window, at the standard sizes of the market, a dormer under a roof of its own, or a
 * chimney, higher than the ridge. It takes the direction and the pitch of the slope it is laid on, again whenever it or the roof
 * changes, so it can be dragged from a slope to another.
 * <p>
 * The location it keeps is its anchor: its center, or for a dormer the middle of the foot of its front wall.
 */
public class RoofElementNode extends RectangularNode implements IDynamicPropertyBean, IUndoableStateNode
{
    /**
     * For a file being read
     */
    public RoofElementNode()
    {
    }

    public RoofElementNode(RoofElementKind kind)
    {
        this.kind = kind;
        this.isAnchorGiven = true;
    }

    public RoofElementNode(DormerKind form)
    {
        this(RoofElementKind.DORMER);
        setForm(form);
    }

    public RoofElementKind getKind()
    {
        return this.kind == null ? RoofElementKind.SKYLIGHT : this.kind;
    }

    /**
     * @return the form of the roof of a dormer
     */
    public DormerKind getForm()
    {
        // A triangle goes below two slopes
        return this.form == null || hasTriangle() && this.form != DormerKind.HIPPED ? DormerKind.GABLED : this.form;
    }

    public void setForm(DormerKind newValue)
    {
        this.form = newValue == DormerKind.GABLED ? null : newValue;
    }

    /**
     * @return its width along the slope's level lines, in cm
     */
    public int getWidth()
    {
        return this.width != null ? this.width : getKind() == RoofElementKind.SKYLIGHT ? 78 : getKind() == RoofElementKind.DORMER ? 140
                : getKind() == RoofElementKind.SOLAR_PANELS ? 4 * PANEL_WIDTH : 70;
    }

    public void setWidth(int newValue)
    {
        this.width = Math.max(20, Math.min(MAX_WIDTH, newValue));
        if (getKind() == RoofElementKind.DORMER && !getWindows().isEmpty() && getWindows().stream().allMatch(OpeningNode::isAutomatic))
        {
            setWindowCount(getUsualWindowCount());
        }
    }

    private int getUsualWindowCount()
    {
        return (int) Math.max(1, Math.round(getWidth() / WIDTH_OF_A_WINDOW));
    }

    /**
     * @return the windows in the front of a dormer
     */
    public List<OpeningNode> getWindows()
    {
        List<OpeningNode> windows = new ArrayList<OpeningNode>();
        for (INode aChild : getChildren())
        {
            if (aChild instanceof OpeningNode)
            {
                windows.add((OpeningNode) aChild);
            }
        }
        return windows;
    }

    /**
     * @return how many windows the front of a dormer has
     */
    public Integer getWindowCount()
    {
        return getWindows().size();
    }

    /**
     * Changes how many windows it has, spread along its front by themselves; those of a former number come back as they were
     */
    public void setWindowCount(Integer newValue)
    {
        int count = newValue == null ? getUsualWindowCount() : Math.max(0, Math.min(MAX_WINDOWS, newValue));
        List<OpeningNode> windows = getWindows();
        if (count == windows.size())
        {
            return;
        }
        this.formerWindows.put(windows.size(), windows);
        List<OpeningNode> newWindows = this.formerWindows.get(count);
        if (newWindows == null)
        {
            newWindows = new ArrayList<OpeningNode>();
            for (int i = 0; i < count; i++)
            {
                newWindows.add(OpeningNode.createAutomatic());
            }
        }
        putWindows(newWindows);
    }

    private void putWindows(List<OpeningNode> windows)
    {
        getChildren().clear();
        for (OpeningNode aWindow : windows)
        {
            getChildren().add(aWindow);
            aWindow.setParent(this);
            aWindow.setGraph(getGraph());
        }
        this.blank = windows.isEmpty() ? Boolean.TRUE : null;
    }

    /**
     * @return the width of a window that doesn't have its own: its share of the front
     */
    int getWindowWidth()
    {
        return (int) Math.max(20, Math.min(MAX_WINDOW_WIDTH, getWidth() / Math.max(1, getWindows().size()) - WINDOW_SPACE));
    }

    /**
     * @return where a window that wasn't moved starts along the front: in the middle of its share
     */
    double getWindowOffset(OpeningNode window)
    {
        List<OpeningNode> windows = getWindows();
        double share = getWidth() / (double) Math.max(1, windows.size());
        return share * windows.indexOf(window) + (share - window.getWidth()) / 2;
    }

    private boolean hasTriangle()
    {
        return getWindows().stream().anyMatch(aWindow -> aWindow.getArch() == ArchKind.TRIANGLE);
    }

    /**
     * @return its front wall, where its windows are; null if it is no dormer
     */
    DormerFront getFront()
    {
        if (getKind() != RoofElementKind.DORMER)
        {
            return null;
        }
        if (this.front == null)
        {
            this.front = new DormerFront(this);
        }
        this.front.follow();
        return this.front;
    }

    /**
     * @return the altitude of the slope at the foot of the front of a dormer
     */
    double getFootAltitude()
    {
        RoofModel.Host host = findHost();
        return host == null ? 0 : host.body().getTop(getAnchor().getX(), getAnchor().getY());
    }

    /**
     * @return its roof above a part of its front
     */
    RoofOverWall getRoofOver(Point2D from, Point2D to)
    {
        RoofModel.Dormer dormer = getModel() == null ? null : getModel().findDormer(this);
        return dormer == null ? new RoofOverWall(null, List.of(), List.of())
                : new RoofOverWall(getModel(), List.of(dormer.outer()), List.<Point2D[]> of(new Point2D[] { from, to }));
    }

    /**
     * A new dormer, or one read from a file that says nothing of its windows, gets the usual ones
     */
    @Override
    public void setGraph(IGraph newGraph)
    {
        super.setGraph(newGraph);
        if (getKind() == RoofElementKind.DORMER && !Boolean.TRUE.equals(this.blank) && getChildren().isEmpty() && !this.toolIcon)
        {
            setWindowCount(getUsualWindowCount());
        }
    }

    @Override
    public boolean canAddChild(INode n)
    {
        return getKind() == RoofElementKind.DORMER && n instanceof OpeningNode && isForDormer(((OpeningNode) n).getKind());
    }

    /**
     * @return true for the windows, which may be laid in the front of a dormer
     */
    static boolean isForDormer(OpeningKind kind)
    {
        return kind.hasSill() || kind == OpeningKind.FRENCH_WINDOW || kind == OpeningKind.SLIDING_BAY;
    }

    @Override
    public boolean addChild(INode node, int index)
    {
        this.blank = null;
        return super.addChild(node, Math.min(index, getChildren().size()));
    }

    @Override
    public void removeChild(INode node)
    {
        super.removeChild(node);
        this.blank = getChildren().isEmpty() ? Boolean.TRUE : null;
    }

    /**
     * @return the length of a roof window along the slope, the height of the front of a dormer above the slope, the depth of a
     *         chimney, in cm
     */
    public int getHeight()
    {
        return this.height != null ? this.height : hasTriangle() ? 0 : getKind() == RoofElementKind.SKYLIGHT ? 98
                : getKind() == RoofElementKind.DORMER ? 130 : getKind() == RoofElementKind.SOLAR_PANELS ? 2 * PANEL_LENGTH : 50;
    }

    public void setHeight(int newValue)
    {
        this.height = Math.max(getKind() == RoofElementKind.DORMER ? 0 : 20, Math.min(getKind() == RoofElementKind.SOLAR_PANELS ? MAX_WIDTH : 500, newValue));
    }

    public StandardSize getStandardWidth()
    {
        return new StandardSize(getWidth(), getKind() == RoofElementKind.SKYLIGHT ? SKYLIGHT_WIDTHS
                : getKind() == RoofElementKind.DORMER ? DORMER_WIDTHS
                        : getKind() == RoofElementKind.SOLAR_PANELS ? getMultiples(PANEL_WIDTH, 10) : CHIMNEY_WIDTHS);
    }

    private int[] getMultiples(int size, int count)
    {
        int[] sizes = new int[count];
        for (int i = 0; i < count; i++)
        {
            sizes[i] = size * (i + 1);
        }
        return sizes;
    }

    /**
     * @param outline of solar panels, seen from above
     * @return each of the panels
     */
    List<List<Point2D>> getPanels(List<Point2D> outline)
    {
        int columns = (int) Math.max(1, Math.round(getWidth() / (double) PANEL_WIDTH));
        int rows = (int) Math.max(1, Math.round(getHeight() / (double) PANEL_LENGTH));
        List<List<Point2D>> panels = new ArrayList<List<Point2D>>();
        for (int i = 0; i < columns; i++)
        {
            for (int j = 0; j < rows; j++)
            {
                List<Point2D> panel = new ArrayList<Point2D>();
                for (int[] aCorner : new int[][] { { i, j }, { i + 1, j }, { i + 1, j + 1 }, { i, j + 1 } })
                {
                    double x = aCorner[0] / (double) columns;
                    double y = aCorner[1] / (double) rows;
                    Point2D o = outline.get(0);
                    panel.add(new Point2D.Double(
                            o.getX() + (outline.get(1).getX() - o.getX()) * x + (outline.get(3).getX() - o.getX()) * y,
                            o.getY() + (outline.get(1).getY() - o.getY()) * x + (outline.get(3).getY() - o.getY()) * y));
                }
                panels.add(panel);
            }
        }
        return panels;
    }

    public void setStandardWidth(StandardSize newValue)
    {
        setWidth(newValue.getValue());
    }

    public StandardSize getStandardHeight()
    {
        return new StandardSize(getHeight(), getKind() == RoofElementKind.SKYLIGHT ? SKYLIGHT_HEIGHTS
                : getKind() == RoofElementKind.DORMER ? DORMER_HEIGHTS
                        : getKind() == RoofElementKind.SOLAR_PANELS ? getMultiples(PANEL_LENGTH, 4) : CHIMNEY_DEPTHS);
    }

    public void setStandardHeight(StandardSize newValue)
    {
        setHeight(newValue.getValue());
    }

    /**
     * @return the pitch of the roof of a dormer, in percent: the usual one of its form unless the user chose another
     */
    public Integer getPitch()
    {
        return this.pitch != null ? this.pitch
                : hasTriangle() ? 100 : getForm() == DormerKind.FLAT ? 0
                        : getForm() == DormerKind.SHED || getForm() == DormerKind.SHED_WITH_SIDES ? 10 : getForm() == DormerKind.INVERTED ? 15
                                : getForm() == DormerKind.ARCHED ? 50 : 60;
    }

    public void setPitch(Integer newValue)
    {
        this.pitch = null;
        this.pitch = newValue == null || newValue.equals(getPitch()) ? null : Math.max(0, Math.min(RoofSide.MAX_PITCH, newValue));
    }

    /**
     * @return how much higher than the ridge a chimney goes, in cm
     */
    public Integer getAbove()
    {
        return this.above == null ? DEFAULT_ABOVE : this.above;
    }

    public void setAbove(Integer newValue)
    {
        this.above = newValue == null || newValue == DEFAULT_ABOVE ? null : Math.max(0, Math.min(500, newValue));
    }

    /**
     * @return its anchor on the plan
     */
    Point2D getAnchor()
    {
        return super.getLocation();
    }

    private RoofModel getModel()
    {
        return getGraph() instanceof PlanRoofs ? ((PlanRoofs) getGraph()).getRoofModel() : null;
    }

    /**
     * @return the slope it lies on, null if there is none
     */
    RoofModel.Host findHost()
    {
        RoofModel model = getModel();
        return model == null ? null : model.findHost(getAnchor());
    }

    /**
     * @return the direction of the slope upwards, a unit vector (to the top of the plan on a flat roof)
     */
    private double[] getUp(RoofModel.Host host)
    {
        double slope = host == null ? 0 : host.plane().getSlope();
        return slope < 1e-6 ? new double[] { 0, -1 } : new double[] { host.plane().a() / slope, host.plane().b() / slope };
    }

    /**
     * @return its corners seen from above: front left, front right, back right, back left
     */
    List<Point2D> getOutline()
    {
        return getOutline(findHost());
    }

    List<Point2D> getOutline(RoofModel.Host host)
    {
        double slope = host == null ? 0 : host.plane().getSlope();
        double front;
        double back;
        switch (getKind())
        {
        case DORMER:
            front = 0;
            back = host == null ? DORMER_DEPTH : getDormerDepth(host);
            break;
        case SKYLIGHT:
        case SOLAR_PANELS:
            back = getHeight() / Math.sqrt(1 + slope * slope) / 2;
            front = -back;
            break;
        default:
            back = getHeight() / 2.0;
            front = -back;
        }
        Point2D anchor = getAnchor();
        double[] up = getUp(host);
        double half = getWidth() / 2.0;
        List<Point2D> corners = new ArrayList<Point2D>();
        for (double[] aCorner : new double[][] { { -half, front }, { half, front }, { half, back }, { -half, back } })
        {
            // Across: to the right when looking up the slope
            corners.add(new Point2D.Double(anchor.getX() - up[1] * aCorner[0] + up[0] * aCorner[1],
                    anchor.getY() + up[0] * aCorner[0] + up[1] * aCorner[1]));
        }
        return corners;
    }

    /**
     * @return the planes of the roof of a dormer
     */
    private List<RoofPlane> createDormerPlanes(RoofModel.Host host)
    {
        Point2D foot = getAnchor();
        double[] up = getUp(host);
        double half = getWidth() / 2.0;
        double eaves = host.body().getTop(foot.getX(), foot.getY()) + getHeight();
        double slope = getPitch() / 100.0;
        double sideSlope = getForm() == DormerKind.SHED_WITH_SIDES ? Math.max(MIN_SIDE_SLOPE, host.plane().getSlope()) : slope;
        List<RoofPlane> planes = new ArrayList<RoofPlane>();
        switch (getForm())
        {
        case GABLED:
        case HIPPED:
        case SHED_WITH_SIDES:
            planes.add(RoofPlane.rising(new Point2D.Double(foot.getX() + up[1] * half, foot.getY() - up[0] * half), -up[1], up[0], sideSlope,
                    eaves, DORMER_THICKNESS));
            planes.add(RoofPlane.rising(new Point2D.Double(foot.getX() - up[1] * half, foot.getY() + up[0] * half), up[1], -up[0], sideSlope,
                    eaves, DORMER_THICKNESS));
            if (getForm() != DormerKind.GABLED)
            {
                planes.add(RoofPlane.rising(foot, up[0], up[1], slope, eaves, DORMER_THICKNESS));
            }
            break;
        case ARCHED:
            addArch(planes, foot, up, half, eaves);
            break;
        default:
            planes.add(RoofPlane.rising(foot, up[0], up[1], getForm() == DormerKind.INVERTED ? -slope : slope, eaves, DORMER_THICKNESS));
        }
        return planes;
    }

    /**
     * Rounds a roof: narrow planes, each one touching the same arc, which rises by the pitch between the sides and the middle
     */
    private void addArch(List<RoofPlane> planes, Point2D foot, double[] up, double half, double eaves)
    {
        double rise = Math.max(1, half * Math.min(0.9, getPitch() / 100.0));
        double radius = (half * half + rise * rise) / (2 * rise);
        for (double aShare : ARCH_SHARES)
        {
            double across = half * aShare;
            double above = Math.sqrt(radius * radius - across * across);
            double altitude = eaves + above - (radius - rise);
            for (int aSign : aShare == 0 ? new int[] { 1 } : new int[] { 1, -1 })
            {
                Point2D touched = new Point2D.Double(foot.getX() - up[1] * across * aSign, foot.getY() + up[0] * across * aSign);
                planes.add(RoofPlane.rising(touched, up[1] * aSign, -up[0] * aSign, across / above, altitude, DORMER_THICKNESS));
            }
        }
    }

    /**
     * @return true if the front of a dormer stands on the facade: its wall goes on up through the eaves
     */
    boolean isInFacade(RoofModel.Host host)
    {
        return Math.abs(getDistanceToFacade(host)) < 1.5;
    }

    /**
     * @return how far its anchor lies up the slope from the wall this slope starts at, infinite if there is none
     */
    private double getDistanceToFacade(RoofModel.Host host)
    {
        double[] up = getUp(host);
        RoofNode roof = host == null ? null : host.body().getRoof();
        List<Point2D> corners = roof == null ? List.of() : roof.getOutlineOnGraph();
        double nearest = Double.POSITIVE_INFINITY;
        for (int i = 0; i < corners.size(); i++)
        {
            Point2D p = corners.get(i);
            Point2D q = corners.get((i + 1) % corners.size());
            double length = Math.max(1e-9, p.distance(q));
            double nx = -(q.getY() - p.getY()) / length;
            double ny = (q.getX() - p.getX()) / length;
            double distance = (getAnchor().getX() - p.getX()) * nx + (getAnchor().getY() - p.getY()) * ny;
            if (nx * up[0] + ny * up[1] > 0.999 && Math.abs(distance) < Math.abs(nearest))
            {
                nearest = distance;
            }
        }
        return nearest;
    }

    /**
     * The front of a dormer laid near the facade goes right on it
     */
    private void snapToFacade(double reach)
    {
        RoofModel.Host host = getKind() == RoofElementKind.DORMER ? findHost() : null;
        double distance = host == null ? Double.POSITIVE_INFINITY : getDistanceToFacade(host);
        if (Math.abs(distance) <= reach)
        {
            double[] up = getUp(host);
            super.setLocation(new Point2D.Double(getAnchor().getX() - up[0] * distance, getAnchor().getY() - up[1] * distance));
        }
    }

    /**
     * @return how far behind its front wall a dormer meets the slope, at most up to the ridge of the roof
     */
    private double getDormerDepth(RoofModel.Host host)
    {
        Point2D foot = getAnchor();
        double[] up = getUp(host);
        if (host.plane().getSlope() < 1e-6)
        {
            return DORMER_DEPTH;
        }
        List<RoofPlane> dormerPlanes = createDormerPlanes(host);
        List<Double> candidates = new ArrayList<Double>();
        List<RoofPlane> hostPlanes = host.body().getPlanes();
        for (RoofPlane aHostPlane : hostPlanes)
        {
            List<RoofPlane> others = new ArrayList<RoofPlane>(dormerPlanes);
            others.addAll(hostPlanes);
            for (RoofPlane anOther : others)
            {
                double gap = anOther.getTop(foot.getX(), foot.getY()) - aHostPlane.getTop(foot.getX(), foot.getY());
                double closing = (aHostPlane.a() - anOther.a()) * up[0] + (aHostPlane.b() - anOther.b()) * up[1];
                if (Math.abs(closing) > 1e-9 && gap / closing > 1)
                {
                    candidates.add(gap / closing);
                }
            }
        }
        candidates.sort(null);
        double depth = 1;
        for (double aCandidate : candidates)
        {
            Point2D p = new Point2D.Double(foot.getX() + up[0] * aCandidate, foot.getY() + up[1] * aCandidate);
            double hostTop = host.body().getTop(p.getX(), p.getY());
            if (hostTop < host.body().getTop(foot.getX() + up[0] * depth, foot.getY() + up[1] * depth) - 1e-6
                    || !host.body().contains(p.getX(), p.getY()))
            {
                break; // down the other side
            }
            depth = aCandidate;
            double dormerTop = Double.MAX_VALUE;
            for (RoofPlane aPlane : dormerPlanes)
            {
                dormerTop = Math.min(dormerTop, aPlane.getTop(p.getX(), p.getY()));
            }
            if (dormerTop <= hostTop + 1e-6)
            {
                break;
            }
        }
        return Math.max(20, depth);
    }

    /**
     * @param isInner true for what lies inside its walls, without the overhangs of its roof
     * @return the roof of a dormer
     */
    RoofBody createDormerBody(RoofModel.Host host, boolean isInner)
    {
        Point2D foot = getAnchor();
        double[] up = getUp(host);
        double half = getWidth() / 2.0 + (isInner ? 0 : DORMER_SIDE_OVERHANG);
        double front = isInner ? 0 : DORMER_FRONT_OVERHANG;
        double alongFoot = foot.getX() * up[0] + foot.getY() * up[1];
        double acrossFoot = -foot.getX() * up[1] + foot.getY() * up[0];
        List<double[]> halves = new ArrayList<double[]>();
        halves.add(new double[] { up[0], up[1], front - alongFoot });
        halves.add(new double[] { up[1], -up[0], half + acrossFoot });
        halves.add(new double[] { -up[0], -up[1], getDormerDepth(host) + alongFoot });
        halves.add(new double[] { -up[1], up[0], half - acrossFoot });
        return new RoofBody(host.body().getRoof(), this, halves, Arrays.asList(false, false, false, false), createDormerPlanes(host), 0);
    }

    /**
     * @return the part of the roof under a dormer that is open: inside its walls, and before them the eaves it interrupts
     */
    RoofBody createDormerOpening(RoofModel.Host host, RoofBody inner)
    {
        return isInFacade(host) ? inner.stopBefore(0, -THROUGH_EAVES) : inner;
    }

    /**
     * @return the altitude of the top of a chimney, without its cowl
     */
    double getChimneyTop(RoofModel.Host host)
    {
        return getModel().getRidgeAltitude(host.body()) + getAbove();
    }

    private Rectangle2D getBox()
    {
        return PlanGeometry.toPath(getOutline()).getBounds2D();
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

    /**
     * Moves it so that the box around it would start at the point, as it lies now: upon another slope it may then turn
     */
    @Override
    public void setLocation(Point2D aPoint)
    {
        if (this.toolIcon || this.isAnchorGiven)
        {
            super.setLocation(aPoint);
            if (!this.toolIcon)
            {
                snapToFacade(FACADE_REACH);
            }
            return;
        }
        Point2D location = getLocation();
        Point2D anchor = getAnchor();
        super.setLocation(new Point2D.Double(anchor.getX() + aPoint.getX() - location.getX(), anchor.getY() + aPoint.getY() - location.getY()));
        snapToFacade(FACADE_REACH / 3);
    }

    /**
     * Lays its anchor on a point of the plan
     */
    public void layAt(Point2D point)
    {
        super.setLocation(new Point2D.Double(point.getX(), point.getY()));
    }

    /**
     * While it is dropped from the tools, its anchor follows the mouse; else it moves as any element
     */
    void setFollowingMouse(boolean newValue)
    {
        this.isAnchorGiven = newValue;
    }

    @Override
    public void translate(double dx, double dy)
    {
        Point2D anchor = getAnchor();
        super.setLocation(new Point2D.Double(anchor.getX() + dx, anchor.getY() + dy));
    }

    /**
     * @return true if its dimensions and its distances to the ends of the facade and up the slope are drawn
     */
    public Boolean getDimensions()
    {
        return this.dimensions == null;
    }

    public void setDimensions(Boolean newValue)
    {
        this.dimensions = Boolean.FALSE.equals(newValue) ? Boolean.FALSE : null;
    }

    @Override
    public Object getUndoState()
    {
        return Arrays.asList(getAnchor(), this.form, this.width, this.height, this.pitch, this.above, getWindows(), this.dimensions);
    }

    /**
     * @return all that its roof depends on
     */
    List<Object> getRoofKey()
    {
        return Arrays.asList(getAnchor(), getKind(), getWidth(), getHeight(), getForm(), getPitch(), getAbove());
    }

    @Override
    public void setUndoState(Object state)
    {
        List<?> values = (List<?>) state;
        layAt((Point2D) values.get(0));
        this.form = (DormerKind) values.get(1);
        this.width = (Integer) values.get(2);
        this.height = (Integer) values.get(3);
        this.pitch = (Integer) values.get(4);
        this.above = (Integer) values.get(5);
        this.dimensions = (Boolean) values.get(7);
        List<OpeningNode> windows = new ArrayList<OpeningNode>();
        ((List<?>) values.get(6)).forEach(aWindow -> windows.add((OpeningNode) aWindow));
        if (getKind() == RoofElementKind.DORMER && !windows.equals(getWindows()))
        {
            putWindows(windows);
        }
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

    @Override
    public Rectangle2D getOutsideLabelBounds()
    {
        Rectangle2D written = !this.toolIcon && getGraph() instanceof PlanRoofs ? ((PlanRoofs) getGraph()).getDimensions().getBounds() : null;
        if (this.toolIcon || getKind() != RoofElementKind.DORMER)
        {
            return written;
        }
        Rectangle2D box = getBox();
        double margin = DORMER_FRONT_OVERHANG + DORMER_SIDE_OVERHANG;
        Rectangle2D bounds = new Rectangle2D.Double(box.getX() - margin, box.getY() - margin, box.getWidth() + 2 * margin,
                box.getHeight() + 2 * margin);
        return written == null ? bounds : bounds.createUnion(written);
    }

    @Override
    public Shape getShape()
    {
        return PlanGeometry.toPath(getOutline());
    }

    @Override
    public boolean contains(Point2D p)
    {
        return this.toolIcon ? super.contains(p) : getShape().contains(p);
    }

    @Override
    public boolean addConnection(IEdge e)
    {
        return false;
    }

    @Override
    public void draw(Graphics2D g2)
    {
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        if (this.toolIcon)
        {
            drawToolIcon(g2);
        }
        else
        {
            RoofModel.Host host = findHost();
            List<Point2D> outline = getOutline(host);
            if (host == null)
            {
                // On no roof: only where it would be
                g2.setColor(PlanDrawing.THIN);
                g2.setStroke(DASHES);
                g2.draw(PlanGeometry.toPath(outline));
            }
            else if (getKind() == RoofElementKind.DORMER)
            {
                RoofNode.drawPieces(g2, getModel().getVisiblePieces(this));
                // Its front wall, below the overhang of its roof
                g2.setColor(PlanDrawing.INK);
                g2.setStroke(DASHES);
                g2.draw(new Line2D.Double(outline.get(0), outline.get(1)));
            }
            else if (getKind() == RoofElementKind.SOLAR_PANELS)
            {
                g2.setStroke(new BasicStroke(1f));
                for (List<Point2D> aPanel : getPanels(outline))
                {
                    g2.setColor(PANEL);
                    g2.fill(PlanGeometry.toPath(aPanel));
                    g2.setColor(PANEL_EDGE);
                    g2.draw(PlanGeometry.toPath(aPanel));
                }
            }
            else
            {
                drawOnSlope(g2, outline);
            }
        }
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    private void drawOnSlope(Graphics2D g2, List<Point2D> outline)
    {
        boolean isChimney = getKind() == RoofElementKind.CHIMNEY;
        Path2D shape = PlanGeometry.toPath(outline);
        g2.setColor(isChimney ? MASONRY : GLASS);
        g2.fill(shape);
        Path2D inside = PlanGeometry.toPath(shrink(outline, isChimney ? 12 : 6));
        if (isChimney)
        {
            g2.setColor(FLUE);
            g2.fill(inside);
        }
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(new BasicStroke(0.8f));
        g2.draw(inside);
        g2.setStroke(new BasicStroke(1.6f));
        g2.draw(shape);
        if (!isChimney)
        {
            double angle = PlanDrawing.getReadableAngle(Math.atan2(outline.get(1).getY() - outline.get(0).getY(),
                    outline.get(1).getX() - outline.get(0).getX()));
            PlanDrawing.drawText(g2, getWidth() + "×" + getHeight(), LABEL_SIZE, false, PlanGeometry.getCenter(outline), angle,
                    PlanDrawing.INK);
        }
    }

    /**
     * @return a rectangle smaller by a margin on every side
     */
    private List<Point2D> shrink(List<Point2D> rectangle, double margin)
    {
        List<Point2D> smaller = new ArrayList<Point2D>();
        for (int i = 0; i < 4; i++)
        {
            Point2D p = rectangle.get(i);
            Point2D next = rectangle.get((i + 1) % 4);
            Point2D before = rectangle.get((i + 3) % 4);
            double toNext = Math.max(1e-9, p.distance(next));
            double toBefore = Math.max(1e-9, p.distance(before));
            double kn = Math.min(margin, toNext / 3) / toNext;
            double kb = Math.min(margin, toBefore / 3) / toBefore;
            smaller.add(new Point2D.Double(p.getX() + (next.getX() - p.getX()) * kn + (before.getX() - p.getX()) * kb,
                    p.getY() + (next.getY() - p.getY()) * kn + (before.getY() - p.getY()) * kb));
        }
        return smaller;
    }

    /**
     * Draws it on the plan of the level under its roof: dashed, above the plane of the cut
     */
    void drawAbove(Graphics2D g2)
    {
        if (getKind() == RoofElementKind.SOLAR_PANELS)
        {
            return; // nothing of it is felt inside
        }
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        List<Point2D> outline = getOutline();
        g2.setColor(getKind() == RoofElementKind.CHIMNEY ? PlanDrawing.INK : ABOVE);
        g2.setStroke(DASHES);
        g2.draw(PlanGeometry.toPath(outline));
        if (getKind() != RoofElementKind.DORMER)
        {
            g2.draw(new Line2D.Double(outline.get(0), outline.get(2)));
            g2.draw(new Line2D.Double(outline.get(1), outline.get(3)));
        }
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    private void drawToolIcon(Graphics2D g2)
    {
        Point2D location = super.getLocation();
        AffineTransform saved = g2.getTransform();
        g2.translate(location.getX(), location.getY());
        double[][] shape;
        double[][] inside;
        switch (getKind())
        {
        case SOLAR_PANELS:
            shape = new double[][] { { 4, 32 }, { 12, 9 }, { 37, 9 }, { 29, 32 } };
            inside = null;
            break;
        case CHIMNEY:
            shape = new double[][] { { 13, 32 }, { 13, 12 }, { 10, 12 }, { 10, 7 }, { 30, 7 }, { 30, 12 }, { 27, 12 }, { 27, 24 } };
            inside = null;
            break;
        case DORMER:
            switch (getForm())
            {
            case INVERTED:
                shape = new double[][] { { 8, 33 }, { 8, 12 }, { 5, 8 }, { 36, 16 }, { 36, 33 } };
                break;
            default:
                shape = new double[][] { { 10, 33 }, { 10, 17 }, { 6, 17 }, { 20, 6 }, { 34, 17 }, { 30, 17 }, { 30, 33 } };
            }
            inside = new double[][] { { 14, 30 }, { 14, 19 }, { 26, 19 }, { 26, 30 } };
            break;
        default:
            shape = new double[][] { { 8, 33 }, { 16, 7 }, { 34, 7 }, { 26, 33 } };
            inside = new double[][] { { 13, 29 }, { 19, 11 }, { 29, 11 }, { 23, 29 } };
        }
        g2.setColor(getKind() == RoofElementKind.SKYLIGHT ? Color.WHITE
                : getKind() == RoofElementKind.SOLAR_PANELS ? PANEL : RoofNode.ROOF_FILL);
        g2.fill(toPath(shape));
        if (inside != null)
        {
            g2.setColor(GLASS);
            g2.fill(toPath(inside));
        }
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(toPath(shape));
        if (getKind() == RoofElementKind.SOLAR_PANELS)
        {
            g2.setColor(PANEL_EDGE);
            g2.draw(new Line2D.Double(8, 20.5, 33, 20.5));
            g2.draw(new Line2D.Double(12.3, 32, 20.3, 9));
            g2.draw(new Line2D.Double(20.7, 32, 28.7, 9));
        }
        if (inside != null)
        {
            g2.draw(toPath(inside));
        }
        g2.setTransform(saved);
    }

    private Path2D toPath(double[][] points)
    {
        List<Point2D> corners = new ArrayList<Point2D>();
        for (double[] aPoint : points)
        {
            corners.add(new Point2D.Double(aPoint[0], aPoint[1]));
        }
        return PlanGeometry.toPath(corners);
    }

    @Override
    public boolean isPropertyShown(String propertyName)
    {
        switch (propertyName)
        {
        case "form":
        case "pitch":
        case "windowCount":
            return getKind() == RoofElementKind.DORMER;
        case "above":
            return getKind() == RoofElementKind.CHIMNEY;
        default:
            return true;
        }
    }

    @Override
    public String getPropertyTitle(String propertyName)
    {
        return PlanDrawing.getString("dimensions".equals(propertyName) ? "plan.property.roofdimensions" :
                "plan.property." + getKind().name().toLowerCase(Locale.ROOT) + propertyName.toLowerCase(Locale.ROOT));
    }

    /**
     * Makes this node drawn as an icon of the tool bar (only for its prototype)
     */
    public void enableToolIcon()
    {
        this.toolIcon = true;
    }

    @Override
    public RoofElementNode clone()
    {
        Point2D anchor = getAnchor();
        RoofElementNode cloned = (RoofElementNode) super.clone();
        cloned.toolIcon = false;
        cloned.front = null;
        cloned.formerWindows = new HashMap<Integer, List<OpeningNode>>();
        cloned.isAnchorGiven = this.toolIcon;
        cloned.layAt(anchor);
        return cloned;
    }

    private RoofElementKind kind;

    private DormerKind form;

    private Integer width;

    private Integer height;

    private Integer pitch;

    private Integer above;

    /** False to hide them */
    private Boolean dimensions;

    /** True for a dormer the user removed the windows of, null for one that has some or takes the usual ones */
    private Boolean blank;

    private transient DormerFront front;

    /** The windows it had, by their number, which come back with it */
    private transient Map<Integer, List<OpeningNode>> formerWindows = new HashMap<Integer, List<OpeningNode>>();

    private transient boolean toolIcon;

    private transient boolean isAnchorGiven;

    private static final int[] SKYLIGHT_WIDTHS = { 55, 78, 94, 114, 134 };

    private static final int[] SKYLIGHT_HEIGHTS = { 78, 98, 118, 140, 160 };

    private static final int[] DORMER_WIDTHS = { 100, 120, 140, 160, 180, 240 };

    private static final int[] DORMER_HEIGHTS = { 100, 115, 130, 145, 160, 200 };

    private static final int[] CHIMNEY_WIDTHS = { 50, 60, 70, 80, 100 };

    private static final int[] CHIMNEY_DEPTHS = { 40, 50, 60 };

    /** A solar panel, upright on the slope, in cm */
    private static final int PANEL_WIDTH = 113;

    private static final int PANEL_LENGTH = 172;

    static final Color PANEL = new Color(0x34465E);

    static final Color PANEL_EDGE = new Color(0xB9C4D0);

    /** Where, from the middle to the sides, the planes of a rounded roof touch its arc */
    private static final double[] ARCH_SHARES = { 0, 0.3, 0.6, 0.88 };

    /** Within this distance, a dormer goes on the facade */
    private static final double FACADE_REACH = 40;

    /** More than any overhang */
    private static final double THROUGH_EAVES = 300;

    private static final int DEFAULT_ABOVE = 40;

    private static final int MAX_WIDTH = 2000;

    private static final int MAX_WINDOWS = 10;

    /** A dormer as wide gets one more window */
    private static final double WIDTH_OF_A_WINDOW = 180;

    private static final int MAX_WINDOW_WIDTH = 140;

    /** Between two windows of a dormer, in cm */
    private static final int WINDOW_SPACE = 30;

    private static final double MIN_SIDE_SLOPE = 0.3;

    static final double DORMER_THICKNESS = 12;

    private static final double DORMER_SIDE_OVERHANG = 12;

    private static final double DORMER_FRONT_OVERHANG = 20;

    /** Depth of a dormer where no slope tells it */
    private static final double DORMER_DEPTH = 150;

    private static final double LABEL_SIZE = 11;

    private static final int TOOL_ICON_SIZE = 40;

    static final Color GLASS = new Color(0xD3E6F2);

    static final Color MASONRY = new Color(0xE3D2C6);

    static final Color FLUE = new Color(0x77706B);

    private static final Color ABOVE = new Color(0x3E7CA6);

    private static final Stroke DASHES = new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 7, 4 }, 0);
}
