package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.horstmann.violet.framework.propertyeditor.IDynamicPropertyBean;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.IUndoableStateNode;
import com.horstmann.violet.product.diagram.abstracts.node.RectangularNode;

/**
 * An element of a building plan placed by two points (a wall, a dimension). Its location is the top left
 * corner of its bounds, which keep a margin around both points, a multiple of the grid step so that the points stay on the
 * grid when the element is moved with the others; the points are kept relative to the location, in centimeters (one graph
 * unit each).
 */
public abstract class TwoPointNode extends RectangularNode implements IDynamicPropertyBean, IUndoableStateNode
{
    /**
     * @return the room kept around the two points in the bounds, a multiple of 10
     */
    protected abstract double getMargin();

    /**
     * Places both points on the graph, this node around them
     */
    public void setEndsOnGraph(Point2D start, Point2D end)
    {
        start = PlanGeometry.clean(start);
        end = PlanGeometry.clean(end);
        double margin = getMargin();
        Point2D newLocation = new Point2D.Double(Math.min(start.getX(), end.getX()) - margin,
                Math.min(start.getY(), end.getY()) - margin);
        this.startX = start.getX() - newLocation.getX();
        this.startY = start.getY() - newLocation.getY();
        this.endX = end.getX() - newLocation.getX();
        this.endY = end.getY() - newLocation.getY();
        super.setLocation(newLocation);
    }

    /**
     * @return the first point, on the graph
     */
    public Point2D getStartOnGraph()
    {
        Point2D location = getLocationOnGraph();
        return new Point2D.Double(location.getX() + getStartX(), location.getY() + getStartY());
    }

    /**
     * @return the second point, on the graph
     */
    public Point2D getEndOnGraph()
    {
        Point2D location = getLocationOnGraph();
        return new Point2D.Double(location.getX() + getEndX(), location.getY() + getEndY());
    }

    /**
     * Places both points again around the same places, as the margin may have changed
     */
    protected void keepEndsInPlace(Runnable change)
    {
        Point2D start = getStartOnGraph();
        Point2D end = getEndOnGraph();
        change.run();
        setEndsOnGraph(start, end);
    }

    /**
     * @return the distance between both points
     */
    public double getDistance()
    {
        return getStartOnGraph().distance(getEndOnGraph());
    }

    private double getStartX()
    {
        return this.startX == null ? getMargin() : this.startX;
    }

    private double getStartY()
    {
        return this.startY == null ? getMargin() : this.startY;
    }

    private double getEndX()
    {
        return this.endX == null ? getMargin() + DEFAULT_LENGTH : this.endX;
    }

    private double getEndY()
    {
        return this.endY == null ? getMargin() : this.endY;
    }

    @Override
    public Rectangle2D getBounds()
    {
        Point2D location = getLocation();
        if (isToolIcon())
        {
            return new Rectangle2D.Double(location.getX(), location.getY(), TOOL_ICON_SIZE, TOOL_ICON_SIZE);
        }
        double margin = getMargin();
        double width = Math.max(getStartX(), getEndX()) + margin;
        double height = Math.max(getStartY(), getEndY()) + margin;
        return new Rectangle2D.Double(location.getX(), location.getY(), width, height);
    }

    /**
     * Its two points are its handles: no selection squares at the corners of its bounds
     */
    @Override
    public List<Point2D> getSelectionPoints()
    {
        List<Point2D> points = new ArrayList<Point2D>();
        return points;
    }

    /**
     * Linked to nothing
     */
    @Override
    public boolean addConnection(IEdge e)
    {
        return false;
    }

    @Override
    public Object getUndoState()
    {
        Point2D location = getLocation();
        return location.getX() + ";" + location.getY() + ";" + getStartX() + ";" + getStartY() + ";" + getEndX() + ";" + getEndY()
                + ";" + getOwnUndoState();
    }

    @Override
    public void setUndoState(Object state)
    {
        String[] values = ((String) state).split(";", 7);
        super.setLocation(new Point2D.Double(Double.parseDouble(values[0]), Double.parseDouble(values[1])));
        this.startX = Double.parseDouble(values[2]);
        this.startY = Double.parseDouble(values[3]);
        this.endX = Double.parseDouble(values[4]);
        this.endY = Double.parseDouble(values[5]);
        setOwnUndoState(values.length > 6 ? values[6] : "");
    }

    /**
     * @return the state of the subclass that a gesture may change, besides its points
     */
    protected String getOwnUndoState()
    {
        return "";
    }

    /**
     * Puts back the state given by {@link #getOwnUndoState()}
     */
    protected void setOwnUndoState(String state)
    {
        // Nothing by default
    }

    @Override
    public boolean isPropertyShown(String propertyName)
    {
        return true;
    }

    @Override
    public String getPropertyTitle(String propertyName)
    {
        return PlanDrawing.getString("plan.property." + propertyName.toLowerCase(Locale.ROOT));
    }

    /**
     * Makes this node drawn as an icon of the tool bar (only for its prototype)
     */
    public void enableToolIcon()
    {
        this.toolIcon = true;
    }

    protected boolean isToolIcon()
    {
        return this.toolIcon;
    }

    @Override
    public TwoPointNode clone()
    {
        TwoPointNode cloned = (TwoPointNode) super.clone();
        cloned.toolIcon = false;
        return cloned;
    }

    private Double startX;

    private Double startY;

    private Double endX;

    private Double endY;

    /** Only set on the prototype of the tool bar (never persisted) */
    private transient boolean toolIcon;

    /** Length of a new element, dropped from the tool bar */
    protected static final double DEFAULT_LENGTH = 300;

    protected static final int TOOL_ICON_SIZE = 40;
}
