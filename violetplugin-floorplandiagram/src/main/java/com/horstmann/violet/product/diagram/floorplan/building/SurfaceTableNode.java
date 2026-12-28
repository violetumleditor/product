package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import com.horstmann.violet.framework.propertyeditor.IDynamicPropertyBean;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.RectangularNode;

/**
 * The table of surfaces of a building permit: the rooms of each level with their surface, the habitable surface and the
 * surface of the annexes of each level and of the whole building. Filled from the rooms of the plans; the user may correct any cell, add,
 * remove and move lines ({@link SurfaceLines}).
 */
public class SurfaceTableNode extends RectangularNode implements IDynamicPropertyBean
{
    /**
     * @return the lines of the table, as made from the plans and corrected by the user
     */
    public SurfaceLines getLines()
    {
        return new SurfaceLines(createAutomaticLines(), SurfaceLines.read(this.lines));
    }

    public void setLines(SurfaceLines newValue)
    {
        this.lines = newValue == null ? null : newValue.write();
    }

    /**
     * @return true if the whole surface of the floors is told beside the one at least 1.80 m high; by default when a room has less of
     *         this one (under a roof, with cupboards)
     */
    public Boolean getTotals()
    {
        return this.totals == null ? isVaried() : this.totals;
    }

    public void setTotals(Boolean newValue)
    {
        this.totals = newValue == null || newValue == isVaried() ? null : newValue;
    }

    private boolean isVaried()
    {
        return createAutomaticLines().stream().anyMatch(aRow -> aRow.style() == SurfaceLines.Style.ROOM
                && new PlanLevel.RoomSurfaces(aRow.surface(), aRow.floor()).isVaried());
    }

    /**
     * @return the title, then for each level its rooms and their total, then the totals of the building
     */
    private List<SurfaceLines.Row> createAutomaticLines()
    {
        return PlanCache.get(this, "rows", this::findAutomaticLines);
    }

    private List<SurfaceLines.Row> findAutomaticLines()
    {
        List<SurfaceLines.Row> rows = new ArrayList<SurfaceLines.Row>();
        rows.add(new SurfaceLines.Row("title", SurfaceLines.Style.TITLE, PlanDrawing.getString("plan.table.title"), "", null, null));
        IGraph graph = getGraph();
        IBuilding building = graph instanceof IBuildingPlan && !this.toolIcon ? ((IBuildingPlan) graph).getBuilding() : null;
        if (building == null)
        {
            return rows;
        }
        List<PlanLevel> levels = building.getLevels();
        boolean isWithAnnexes = false;
        for (PlanLevel aLevel : levels)
        {
            List<RoomNode> rooms = new ArrayList<RoomNode>(PlacedNode.findAll(aLevel, RoomNode.class));
            if (rooms.isEmpty())
            {
                continue;
            }
            rooms.sort(Comparator.comparing(RoomNode::getPlainName));
            String place = building.getLevelNumber(aLevel) + ";";
            if (levels.size() > 1)
            {
                rows.add(new SurfaceLines.Row("level" + place, SurfaceLines.Style.TITLE, aLevel.getName(), "", null, null));
            }
            boolean isLevelWithAnnexes = false;
            for (RoomNode aRoom : rooms)
            {
                String counted = (aRoom.getHabitable() ? HABITABLE : ANNEXE) + place;
                isLevelWithAnnexes |= !aRoom.getHabitable() && aRoom.getTotalSurface() > 0;
                rows.add(new SurfaceLines.Row(aRoom.getId().getValue(), SurfaceLines.Style.ROOM, aRoom.getPlainName(), counted,
                        aRoom.getSurface(), aRoom.getTotalSurface()));
            }
            if (levels.size() > 1)
            {
                rows.add(createTotal(SurfaceLines.Style.TOTAL, "plan.table.habitable", HABITABLE + place));
                if (isLevelWithAnnexes)
                {
                    rows.add(createTotal(SurfaceLines.Style.TOTAL, "plan.table.annexes", ANNEXE + place));
                }
            }
            isWithAnnexes |= isLevelWithAnnexes;
        }
        rows.add(createTotal(SurfaceLines.Style.BUILDING_TOTAL, "plan.table.total.habitable", HABITABLE));
        if (isWithAnnexes)
        {
            rows.add(createTotal(SurfaceLines.Style.BUILDING_TOTAL, "plan.table.total.annexes", ANNEXE));
        }
        return rows;
    }

    private SurfaceLines.Row createTotal(SurfaceLines.Style style, String text, String counted)
    {
        return new SurfaceLines.Row("total" + counted, style, PlanDrawing.getString(text), counted, null, null);
    }

    private Layout getLayout()
    {
        return PlanCache.get(this, "layout", Layout::new);
    }

    /**
     * What is drawn: the lines, with the width of the columns
     */
    private final class Layout
    {
        Layout()
        {
            this.lines = new ArrayList<SurfaceLines.Line>(getLines().getLines());
            this.isWithTotals = getTotals();
            // The names of the columns go on the line of the first level, else on one of their own
            if (this.isWithTotals && (this.lines.size() < 2 || this.lines.get(1).style() != SurfaceLines.Style.TITLE))
            {
                this.lines.add(Math.min(1, this.lines.size()), new SurfaceLines.Line(SurfaceLines.Style.TITLE, "", "", "", null));
            }
            double name = NAME_WIDTH;
            double surface = SURFACE_WIDTH;
            for (SurfaceLines.Line aLine : this.lines)
            {
                boolean isBold = aLine.style() != SurfaceLines.Style.ROOM;
                name = Math.max(name, PlanDrawing.getTextWidth(aLine.name(), TEXT_SIZE, isBold) + 16);
                surface = Math.max(surface, PlanDrawing.getTextWidth(aLine.surface(), TEXT_SIZE, isBold) + 16);
                surface = this.isWithTotals ? Math.max(surface, PlanDrawing.getTextWidth(aLine.floor(), TEXT_SIZE, isBold) + 16) : surface;
            }
            this.nameWidth = Math.ceil(name);
            this.surfaceWidth = Math.ceil(surface);
        }

        double getWidth()
        {
            return this.nameWidth + this.surfaceWidth * (this.isWithTotals ? 2 : 1);
        }

        double getHeight()
        {
            return Math.max(1, this.lines.size()) * LINE_HEIGHT;
        }

        private final List<SurfaceLines.Line> lines;

        private final boolean isWithTotals;

        private final double nameWidth;

        private final double surfaceWidth;
    }

    @Override
    public boolean isPropertyShown(String propertyName)
    {
        return true;
    }

    @Override
    public String getPropertyTitle(String propertyName)
    {
        return PlanDrawing.getString("plan.property.table" + propertyName.toLowerCase(Locale.ROOT));
    }

    @Override
    public Rectangle2D getBounds()
    {
        Point2D location = getLocation();
        if (this.toolIcon)
        {
            return new Rectangle2D.Double(location.getX(), location.getY(), TOOL_ICON_SIZE, TOOL_ICON_SIZE);
        }
        Layout layout = getLayout();
        return new Rectangle2D.Double(location.getX(), location.getY(), layout.getWidth(), layout.getHeight());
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
        Point2D location = getLocationOnGraph();
        double x = location.getX();
        double y = location.getY();
        if (this.toolIcon)
        {
            new PlanToolIcons(g2).drawTable(location);
        }
        else
        {
            drawTable(g2, getLayout(), x, y);
        }
        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }

    private void drawTable(Graphics2D g2, Layout layout, double x, double y)
    {
        double width = layout.getWidth();
        double height = layout.getHeight();
        double right = x + layout.nameWidth + layout.surfaceWidth - 8;
        g2.setColor(Color.WHITE);
        g2.fill(new Rectangle2D.Double(x, y, width, height));
        for (int i = 0; i < layout.lines.size(); i++)
        {
            SurfaceLines.Line line = layout.lines.get(i);
            double top = y + i * LINE_HEIGHT;
            if (line.style() == SurfaceLines.Style.TITLE || line.style() == SurfaceLines.Style.BUILDING_TOTAL)
            {
                g2.setColor(SHADE);
                g2.fill(new Rectangle2D.Double(x, top, width, LINE_HEIGHT));
            }
            boolean isBold = line.style() != SurfaceLines.Style.ROOM;
            double baseline = top + LINE_HEIGHT / 2 + TEXT_SIZE * 0.36;
            if (i == 0 && line.style() == SurfaceLines.Style.TITLE)
            {
                PlanDrawing.drawText(g2, line.name(), TEXT_SIZE, true, new Point2D.Double(x + width / 2, top + LINE_HEIGHT / 2), 0,
                        PlanDrawing.INK);
            }
            else
            {
                PlanDrawing.drawTextAt(g2, line.name(), TEXT_SIZE, isBold, x + 8, baseline, PlanDrawing.INK);
            }
            drawRight(g2, line.surface(), TEXT_SIZE, isBold, right, baseline);
            if (layout.isWithTotals)
            {
                drawRight(g2, line.floor(), TEXT_SIZE, isBold, right + layout.surfaceWidth, baseline);
            }
            if (i == 1 && layout.isWithTotals)
            {
                drawRight(g2, PlanDrawing.getString("plan.table.column.habitable"), HEADING_SIZE, false, right, baseline);
                drawRight(g2, PlanDrawing.getString("plan.table.column.total"), HEADING_SIZE, false, right + layout.surfaceWidth, baseline);
            }
            g2.setColor(PlanDrawing.THIN);
            g2.setStroke(new BasicStroke(0.6f));
            g2.draw(new Line2D.Double(x, top + LINE_HEIGHT, x + width, top + LINE_HEIGHT));
        }
        g2.setColor(PlanDrawing.INK);
        g2.setStroke(new BasicStroke(0.6f));
        for (double aColumn = x + layout.nameWidth; aColumn < x + width - 1; aColumn += layout.surfaceWidth)
        {
            g2.draw(new Line2D.Double(aColumn, y + LINE_HEIGHT, aColumn, y + height));
        }
        g2.setStroke(new BasicStroke(1.4f));
        g2.draw(new Rectangle2D.Double(x, y, width, height));
    }

    private void drawRight(Graphics2D g2, String text, double size, boolean bold, double right, double baseline)
    {
        PlanDrawing.drawTextAt(g2, text, size, bold, right - PlanDrawing.getTextWidth(text, size, bold), baseline, PlanDrawing.INK);
    }

    /**
     * Makes this node drawn as an icon of the tool bar (only for its prototype)
     */
    public void enableToolIcon()
    {
        this.toolIcon = true;
    }

    @Override
    public SurfaceTableNode clone()
    {
        SurfaceTableNode cloned = (SurfaceTableNode) super.clone();
        cloned.toolIcon = false;
        return cloned;
    }

    private transient boolean toolIcon;

    /** What the user changed in the lines ({@link SurfaceLines#write()}), null = nothing */
    private String lines;

    /** Null = when they differ from the surfaces */
    private Boolean totals;

    private static final String HABITABLE = "H";

    private static final String ANNEXE = "A";

    private static final Color SHADE = new Color(0xF1F1EE);

    private static final double NAME_WIDTH = 240;

    private static final double SURFACE_WIDTH = 110;

    private static final double LINE_HEIGHT = 24;

    private static final double TEXT_SIZE = 13;

    private static final double HEADING_SIZE = 11;

    private static final int TOOL_ICON_SIZE = 40;
}
