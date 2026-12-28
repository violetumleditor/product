package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.horstmann.violet.workspace.sidebar.colortools.ColorChoice;

/**
 * A piece of furniture or a fitting at its real size. It arranges itself: chairs around a table, sink, cooktop and refrigerator along
 * a kitchen, one or two pillows, one or two basins, all after its size.
 */
public class FurnitureNode extends StandingNode
{
    public FurnitureNode()
    {
        this(FurnitureKind.TABLE);
    }

    public FurnitureNode(FurnitureKind kind)
    {
        this.kind = kind;
    }

    public FurnitureKind getKind()
    {
        return this.kind == null ? FurnitureKind.TABLE : this.kind;
    }

    /**
     * @return its look, null if its kind has only one
     */
    public FurnitureStyle getStyle()
    {
        List<FurnitureStyle> styles = getKind().getStyles();
        return this.style != null && styles.contains(this.style) ? this.style : styles.isEmpty() ? null : styles.get(0);
    }

    public void setStyle(FurnitureStyle newValue)
    {
        List<FurnitureStyle> styles = getKind().getStyles();
        this.style = newValue != null && styles.contains(newValue) && newValue != styles.get(0) ? newValue : null;
    }

    // The same style, asked with the choices of its kind

    public FurnitureStyle getTableStyle()
    {
        return getStyle();
    }

    public void setTableStyle(FurnitureStyle newValue)
    {
        setStyle(newValue);
    }

    public FurnitureStyle getSofaStyle()
    {
        return getStyle();
    }

    public void setSofaStyle(FurnitureStyle newValue)
    {
        setStyle(newValue);
    }

    public FurnitureStyle getStorageStyle()
    {
        return getStyle();
    }

    public void setStorageStyle(FurnitureStyle newValue)
    {
        setStyle(newValue);
    }

    public FurnitureStyle getFireplaceStyle()
    {
        return getStyle();
    }

    public void setFireplaceStyle(FurnitureStyle newValue)
    {
        setStyle(newValue);
    }

    public FurnitureStyle getTreeStyle()
    {
        return getStyle();
    }

    public void setTreeStyle(FurnitureStyle newValue)
    {
        setStyle(newValue);
    }

    public FurnitureStyle getKitchenStyle()
    {
        return getStyle();
    }

    public void setKitchenStyle(FurnitureStyle newValue)
    {
        setStyle(newValue);
    }

    /**
     * @return how many chairs stand around it: as many as it holds, unless told otherwise
     */
    public Integer getSeats()
    {
        return this.seats == null ? countSeats() : this.seats;
    }

    public void setSeats(Integer newValue)
    {
        this.seats = newValue == null || newValue == countSeats() ? null : Math.max(0, newValue);
    }

    private int countSeats()
    {
        if (!getKind().isWithSeats())
        {
            return 0;
        }
        int along = getWidth() / SEAT_WIDTH;
        if (getKind() == FurnitureKind.ISLAND)
        {
            return along;
        }
        if (getStyle() == FurnitureStyle.ROUND)
        {
            return (int) (Math.PI * (getWidth() + getDepth()) / 2 / SEAT_WIDTH);
        }
        return 2 * along + 2 * (getDepth() / (SEAT_WIDTH + 20));
    }

    /**
     * A chair around a table
     *
     * @param x middle of the edge of the table it stands at
     * @param angle direction it stands away from the table, in radians
     */
    record Seat(double x, double y, double angle)
    {
    }

    /**
     * @return the chairs, evenly spread: along both long sides first, then at the ends
     */
    List<Seat> getSeatPlaces()
    {
        List<Seat> places = new ArrayList<Seat>();
        if (getKind() == FurnitureKind.DESK)
        {
            places.add(new Seat(0, getDepth() - 6, Math.PI / 2));
            return places;
        }
        int count = getSeats();
        if (!getKind().isWithSeats() || count == 0)
        {
            return places;
        }
        double w = getWidth() / 2.0;
        double d = getDepth();
        if (getKind() == FurnitureKind.ISLAND)
        {
            addSeats(places, count, -w, d, w, d, Math.PI / 2);
            return places;
        }
        if (getStyle() == FurnitureStyle.ROUND)
        {
            for (int i = 0; i < count; i++)
            {
                double angle = Math.PI / 2 + 2 * Math.PI * i / count;
                places.add(new Seat(w * Math.cos(angle), d / 2 + d / 2 * Math.sin(angle), angle));
            }
            return places;
        }
        // The ends take their share of a long table only
        int along = Math.max(1, getWidth() / SEAT_WIDTH);
        int atEnds = Math.min(2 * Math.max(1, getDepth() / (SEAT_WIDTH + 20)), Math.max(0, count - 2 * along));
        int alongBoth = count - atEnds;
        addSeats(places, alongBoth / 2, -w, 0, w, 0, -Math.PI / 2);
        addSeats(places, alongBoth - alongBoth / 2, -w, d, w, d, Math.PI / 2);
        addSeats(places, atEnds - atEnds / 2, -w, 0, -w, d, Math.PI);
        addSeats(places, atEnds / 2, w, 0, w, d, 0);
        return places;
    }

    private void addSeats(List<Seat> places, int count, double x1, double y1, double x2, double y2, double angle)
    {
        for (int i = 0; i < count; i++)
        {
            double share = (i + 0.5) / count;
            places.add(new Seat(x1 + (x2 - x1) * share, y1 + (y2 - y1) * share, angle));
        }
    }

    @Override
    protected int getDefaultWidth()
    {
        return getKind().getWidth(getStyle());
    }

    @Override
    protected int getDefaultDepth()
    {
        return getKind().getDepth(getStyle());
    }

    /**
     * A hedge doubles the fence of its side
     */
    @Override
    protected void standAgainst(PlanLevel level, PlanFace face, double along, double openingReach)
    {
        super.standAgainst(level, face, along, openingReach);
        if (getStyle() != FurnitureStyle.HEDGE || !(getGraph() instanceof PlanSite))
        {
            return;
        }
        Point2D back = getBackMiddle();
        Point2D inFence = new Point2D.Double(back.getX() + face.nx() * FenceNode.THICKNESS / 2, back.getY() + face.ny() * FenceNode.THICKNESS / 2);
        if (PlacedNode.findAll((PlanSite) getGraph(), FenceNode.class).stream().anyMatch(aFence -> aFence.getArea().contains(inFence)))
        {
            layAt(PlanGeometry.clean(new Point2D.Double(back.getX() + face.nx() * FenceNode.THICKNESS, back.getY() + face.ny() * FenceNode.THICKNESS)));
        }
    }

    @Override
    protected boolean isStretchedAlongItsSide()
    {
        return getStyle() == FurnitureStyle.HEDGE;
    }

    @Override
    protected boolean isStandingAgainstWalls()
    {
        // A hedge stands along the boundaries of the plot
        return getKind().isAgainstWalls() || getStyle() == FurnitureStyle.HEDGE && getGraph() instanceof PlanSite;
    }

    @Override
    protected boolean isFillingAlcoves()
    {
        return getKind() == FurnitureKind.KITCHEN;
    }

    /**
     * The corner of an L-shaped one is free, the chairs are part of a table
     */
    @Override
    protected Area getOwnShape()
    {
        double w = getWidth() / 2.0;
        double d = getDepth();
        if (getKind() == FurnitureKind.TREE && getStyle() != FurnitureStyle.HEDGE || getStyle() == FurnitureStyle.ROUND)
        {
            Area round = new Area(new Ellipse2D.Double(-w, 0, 2 * w, d));
            addChairs(round);
            return round;
        }
        Area shape = super.getOwnShape();
        double arm = getArmDepth();
        if (d > arm && (getKind() == FurnitureKind.KITCHEN || getKind() == FurnitureKind.SOFA))
        {
            double left = getStyle() == FurnitureStyle.CORNER_LEFT || getStyle() == FurnitureStyle.U_SHAPED ? arm : 0;
            double right = getStyle() == FurnitureStyle.CORNER_RIGHT || getStyle() == FurnitureStyle.U_SHAPED ? arm : 0;
            if (left + right > 0)
            {
                shape.subtract(new Area(new Rectangle2D.Double(-w + left, arm, 2 * w - left - right, d - arm)));
            }
        }
        addChairs(shape);
        return shape;
    }

    private void addChairs(Area shape)
    {
        for (Seat aSeat : getSeatPlaces())
        {
            shape.add(new Area(FurnitureDrawing.getSeatShape(aSeat)));
        }
    }

    /**
     * @return how deep the arms of a corner sofa or kitchen are
     */
    double getArmDepth()
    {
        return getKind() == FurnitureKind.KITCHEN ? 60 : 95;
    }

    /**
     * Its middle is the one of the table, whatever the chairs around
     */
    @Override
    Point2D getCenter()
    {
        return toPlan(0, getDepth() / 2.0);
    }

    @Override
    protected List<Object> getSettings()
    {
        return Arrays.asList(this.width, this.depth, this.style, this.seats);
    }

    @Override
    protected void setSettings(List<?> settings)
    {
        super.setSettings(settings);
        this.style = (FurnitureStyle) settings.get(2);
        this.seats = (Integer) settings.get(3);
    }

    @Override
    public void draw(Graphics2D g2)
    {
        Graphics2D own = (Graphics2D) g2.create();
        own.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        FurnitureDrawing drawing = new FurnitureDrawing(own, this);
        if (isToolIcon())
        {
            drawing.drawIcon(new Rectangle2D.Double(super.getLocation().getX(), super.getLocation().getY(), TOOL_ICON_SIZE, TOOL_ICON_SIZE));
        }
        else
        {
            own.transform(getToPlan());
            drawing.draw();
        }
        own.dispose();
    }

    /**
     * @return the color the user gave it, or null for its own
     */
    Color getChosenColor()
    {
        Color background = getBackgroundColor();
        return background == null || background.equals(ColorChoice.DEFAULT.getBackgroundColor()) ? null : background;
    }

    @Override
    public boolean isPropertyShown(String propertyName)
    {
        switch (propertyName)
        {
        case "tableStyle":
            return getKind() == FurnitureKind.TABLE;
        case "sofaStyle":
            return getKind() == FurnitureKind.SOFA;
        case "storageStyle":
            return getKind() == FurnitureKind.STORAGE;
        case "fireplaceStyle":
            return getKind() == FurnitureKind.FIREPLACE;
        case "kitchenStyle":
            return getKind() == FurnitureKind.KITCHEN;
        case "treeStyle":
            return getKind() == FurnitureKind.TREE;
        case "seats":
            return getKind().isWithSeats();
        default:
            return true;
        }
    }

    @Override
    protected String getTitlePrefix()
    {
        return "furniture";
    }

    @Override
    public FurnitureNode clone()
    {
        return (FurnitureNode) super.clone();
    }

    private FurnitureKind kind;

    /** Null for the usual one */
    private FurnitureStyle style;

    /** Null for as many as it holds */
    private Integer seats;

    /** What a person needs along a table */
    private static final int SEAT_WIDTH = 60;
}
