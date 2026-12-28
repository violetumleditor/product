package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Area;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.text.MessageFormat;
import java.util.Locale;

import com.horstmann.violet.framework.propertyeditor.IDynamicPropertyBean;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.RectangularNode;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;

/**
 * The name of a room, laid where it is written, with the surface of the room: the free surface the walls enclose around it,
 * measured again whenever the walls change (nothing to type). Outside any enclosure (walls not closed yet) it shows a dash.
 * Its floor may be higher or lower than the one of its level (a garage, a sunken living room), its ceiling and the crawl space below
 * it too: the section and the openings of its walls follow.
 * Habitable or not (cellar, storage), as the table of surfaces sorts them; a garage is not, and counts in no floor surface either.
 */
public class RoomNode extends RectangularNode implements IDynamicPropertyBean
{
    public RoomNode()
    {
        this.name = new MultiLineString();
        this.name.setBold(true);
        this.name.setSize(NAME_SIZE);
        this.name.setText(PlanDrawing.getString("plan.room.default"));
    }

    public MultiLineString getName()
    {
        if (this.name == null)
        {
            this.name = new MultiLineString();
        }
        return this.name;
    }

    public void setName(MultiLineString newValue)
    {
        this.name = newValue;
    }

    /**
     * @return true for a room counted in the habitable surface, false for a garage or another annex (cellar, storage)
     */
    public Boolean getHabitable()
    {
        return !getGarage() && !Boolean.FALSE.equals(this.habitable);
    }

    public void setHabitable(Boolean newValue)
    {
        this.habitable = Boolean.FALSE.equals(newValue) ? Boolean.FALSE : null;
    }

    /**
     * @return true where cars are parked: left out of the floor surface of a building permit
     */
    public Boolean getGarage()
    {
        return Boolean.TRUE.equals(this.garage);
    }

    public void setGarage(Boolean newValue)
    {
        this.garage = Boolean.TRUE.equals(newValue) ? Boolean.TRUE : null;
    }

    /**
     * @return how much higher than the floor of its level its own floor is, in cm; negative if it is lower
     */
    public Integer getFloorOffset()
    {
        return this.floorOffset == null ? 0 : this.floorOffset;
    }

    public void setFloorOffset(Integer newValue)
    {
        this.floorOffset = newValue == null || newValue == 0 ? null : newValue;
    }

    /**
     * @return the height under its ceiling, in cm from its own floor: by default its ceiling is in line with the one of its level
     */
    public Integer getCeilingHeight()
    {
        return this.ceilingHeight == null ? getAlignedCeilingHeight() : this.ceilingHeight;
    }

    public void setCeilingHeight(Integer newValue)
    {
        this.ceilingHeight = newValue == null || newValue <= 0 || newValue == getAlignedCeilingHeight() ? null : newValue;
    }

    private int getAlignedCeilingHeight()
    {
        int height = getGraph() instanceof PlanLevel ? ((PlanLevel) getGraph()).getCeilingHeight() : PlanLevel.DEFAULT_CEILING_HEIGHT;
        return Math.max(0, height - getFloorOffset());
    }

    /**
     * @return the height of the crawl space below its floor, in cm (0 for a floor on the ground): by default the one of its level
     */
    public Integer getCrawlSpace()
    {
        return this.crawlSpace == null ? getLevelCrawlSpace() : this.crawlSpace;
    }

    public void setCrawlSpace(Integer newValue)
    {
        this.crawlSpace = newValue == null || newValue == getLevelCrawlSpace() ? null : Math.max(0, newValue);
    }

    private int getLevelCrawlSpace()
    {
        return getGraph() instanceof PlanLevel ? ((PlanLevel) getGraph()).getCrawlSpace() : PlanLevel.DEFAULT_CRAWL_SPACE;
    }

    /**
     * @return the altitude of its floor and its ceiling height, null while they are those of its level
     */
    private String getHeightsText()
    {
        if ((this.floorOffset == null && this.ceilingHeight == null) || !(getGraph() instanceof PlanLevel))
        {
            return null;
        }
        return PlanDrawing.formatAltitude(((PlanLevel) getGraph()).getAltitude() + getFloorOffset()) + "  ·  "
                + PlanDrawing.getString("plan.level.hsp") + " " + PlanDrawing.formatCentimeters(getCeilingHeight());
    }

    /**
     * @return true if the dimensions inside its room are drawn (drawn with the walls, for every room they enclose): its width
     *         and its depth from face to face, the piers and openings of its sides
     */
    public Boolean getDimensions()
    {
        return !Boolean.FALSE.equals(this.dimensions);
    }

    public void setDimensions(Boolean newValue)
    {
        this.dimensions = Boolean.FALSE.equals(newValue) ? Boolean.FALSE : null;
    }

    /**
     * @return the point the room is looked for around: the middle of its label
     */
    public Point2D getSeed()
    {
        Rectangle2D bounds = getBounds();
        Point2D location = getLocationOnGraph();
        return new Point2D.Double(location.getX() + bounds.getWidth() / 2, location.getY() + bounds.getHeight() / 2);
    }

    /**
     * @return the surface enclosed by the walls around its label, null if they don't enclose it
     */
    public Area getEnclosure()
    {
        IGraph graph = getGraph();
        if (!(graph instanceof IBuildingPlan))
        {
            return null;
        }
        return ((IBuildingPlan) graph).getWallLayout().findEnclosure(getSeed());
    }

    /**
     * @return its surface in cm², without what lies under 1.80 m below a roof nor its fixed cupboards; 0 if the walls don't enclose it
     */
    public double getSurface()
    {
        return measure().habitable();
    }

    /**
     * @return the surface of all its floor in cm², whatever the height above it
     */
    public double getTotalSurface()
    {
        return measure().total();
    }

    PlanLevel.RoomSurfaces measure()
    {
        return PlanCache.get(this, "surfaces", this::findSurfaces);
    }

    private PlanLevel.RoomSurfaces findSurfaces()
    {
        Area enclosure = getEnclosure();
        return enclosure == null || !(getGraph() instanceof PlanLevel) ? new PlanLevel.RoomSurfaces(0, 0)
                : ((PlanLevel) getGraph()).measureRoom(enclosure, this);
    }

    /**
     * @return the plain text of its name
     */
    public String getPlainName()
    {
        return getName().getPlainText().trim();
    }

    private String getSurfaceText(PlanLevel.RoomSurfaces surfaces)
    {
        return surfaces.total() <= 0 ? "– m²" : PlanDrawing.formatArea(surfaces.habitable());
    }

    @Override
    public Rectangle2D getBounds()
    {
        Point2D location = getLocation();
        if (this.toolIcon)
        {
            return new Rectangle2D.Double(location.getX(), location.getY(), TOOL_ICON_SIZE, TOOL_ICON_SIZE);
        }
        Rectangle2D nameBounds = getName().getBounds();
        double width = Math.max(nameBounds.getWidth(), PlanDrawing.getTextWidth(getSurfaceTextForSize(), SURFACE_SIZE, false));
        String heights = getHeightsText();
        width = heights == null ? width : Math.max(width, PlanDrawing.getTextWidth(heights, HEIGHTS_SIZE, false));
        width = Math.max(MIN_WIDTH, Math.ceil((width + 12) / 10) * 10);
        double height = Math.max(nameBounds.getHeight(), NAME_SIZE * 1.4) + SURFACE_SIZE * 1.5
                + (heights == null ? 0 : HEIGHTS_SIZE * 1.5);
        height = Math.ceil(height / 10) * 10;
        return new Rectangle2D.Double(location.getX(), location.getY(), width, height);
    }

    /**
     * @return a text as wide as any surface, so that the label doesn't change its size (and move) when the surface changes
     */
    private String getSurfaceTextForSize()
    {
        return "000,00 m²";
    }

    @Override
    public boolean addConnection(IEdge e)
    {
        return false;
    }

    @Override
    public void draw(Graphics2D g2)
    {
        if (this.toolIcon)
        {
            new PlanToolIcons(g2).drawRoom(getLocation());
            return;
        }
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        Rectangle2D bounds = getBounds();
        Point2D location = getLocationOnGraph();
        Rectangle2D onGraph = new Rectangle2D.Double(location.getX(), location.getY(), bounds.getWidth(), bounds.getHeight());
        String heights = getHeightsText();
        double nameHeight = onGraph.getHeight() - SURFACE_SIZE * 1.5 - (heights == null ? 0 : HEIGHTS_SIZE * 1.5);
        g2.setColor(PlanDrawing.INK);
        getName().draw(g2, new Rectangle2D.Double(onGraph.getX(), onGraph.getY(), onGraph.getWidth(), nameHeight));
        PlanLevel.RoomSurfaces surfaces = measure();
        PlanDrawing.drawText(g2, getSurfaceText(surfaces), SURFACE_SIZE, false,
                new Point2D.Double(onGraph.getCenterX(), onGraph.getY() + nameHeight + SURFACE_SIZE * 0.55), 0, PlanDrawing.INK);
        double next = onGraph.getY() + nameHeight + SURFACE_SIZE * 1.5 + HEIGHTS_SIZE * 0.55;
        if (surfaces.isVaried())
        {
            // Below its bounds, which must not depend on it: the room is looked for around their middle
            PlanDrawing.drawText(g2, getTotalText(surfaces.total()), HEIGHTS_SIZE, false, new Point2D.Double(onGraph.getCenterX(), next), 0,
                    PlanDrawing.INK);
            next += HEIGHTS_SIZE * 1.4;
        }
        if (heights != null)
        {
            PlanDrawing.drawText(g2, heights, HEIGHTS_SIZE, false, new Point2D.Double(onGraph.getCenterX(), next), 0, PlanDrawing.RED);
        }
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    /**
     * @return the surface of the whole floor, as written below the habitable one
     */
    static String getTotalText(double total)
    {
        return MessageFormat.format(PlanDrawing.getString("plan.room.total"), PlanDrawing.formatArea(total));
    }

    /**
     * Draws the outline of the surface it measures (while it is selected or hovered)
     */
    public void drawEnclosure(Graphics2D g2)
    {
        Shape enclosure = getEnclosure();
        if (enclosure == null)
        {
            return;
        }
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        g2.setColor(new Color(PlanDrawing.VIOLET.getRed(), PlanDrawing.VIOLET.getGreen(), PlanDrawing.VIOLET.getBlue(), 28));
        g2.fill(enclosure);
        g2.setColor(PlanDrawing.VIOLET);
        g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 6, 4 }, 0));
        g2.draw(enclosure);
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    @Override
    public boolean isPropertyShown(String propertyName)
    {
        if ("crawlSpace".equals(propertyName) && getGraph() instanceof PlanLevel)
        {
            return ((PlanLevel) getGraph()).isPropertyShown(propertyName);
        }
        return !"habitable".equals(propertyName) || !getGarage();
    }

    @Override
    public String getPropertyTitle(String propertyName)
    {
        if ("dimensions".equals(propertyName))
        {
            return PlanDrawing.getString("plan.property.innerdimensions");
        }
        if ("crawlSpace".equals(propertyName))
        {
            return PlanDrawing.getString("plan.property.roomcrawlspace");
        }
        return PlanDrawing.getString("plan.property." + propertyName.toLowerCase(Locale.ROOT));
    }

    @Override
    public RoomNode clone()
    {
        RoomNode cloned = (RoomNode) super.clone();
        cloned.name = getName().clone();
        cloned.toolIcon = false;
        return cloned;
    }

    /**
     * Makes this node drawn as an icon of the tool bar (only for its prototype)
     */
    public void enableToolIcon()
    {
        this.toolIcon = true;
    }

    private transient boolean toolIcon;

    private static final int TOOL_ICON_SIZE = 40;

    private MultiLineString name;

    private Boolean habitable;

    private Boolean garage;

    private Integer floorOffset;

    private Integer ceilingHeight;

    private Integer crawlSpace;

    private Boolean dimensions;

    private static final int NAME_SIZE = 16;

    private static final double SURFACE_SIZE = 13;

    private static final double HEIGHTS_SIZE = 11;

    private static final double MIN_WIDTH = 80;
}
