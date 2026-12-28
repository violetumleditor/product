/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.data;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.horstmann.violet.product.diagram.abstracts.Direction;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.node.IUndoableStateNode;
import com.horstmann.violet.product.diagram.abstracts.node.RectangularNode;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;
import com.horstmann.violet.product.diagram.common.PointNode;

/**
 * A table (an entity) of a database diagram: its name in bold in a tinted header, then a row per column, its name on the left and
 * its type in grey on the right, a filled key before a primary key, a hollow key before a foreign key. A column is a foreign key
 * when it says so, or when a relationship from a primary key column ends on it.
 * <p>
 * Each column has a pin on each side (on the 10 px grid: header 30 px high, rows 20 px high): a relationship dropped on a row is
 * attached to that column, leaves it horizontally, and follows it when the columns are reordered in the dialog. A table without
 * column is linked by its contour.
 * </p>
 */
public class EntityNode extends RectangularNode implements IUndoableStateNode
{

    public EntityNode()
    {
        super();
    }

    // ---------- Size and drawing ----------

    @Override
    public Rectangle2D getBounds()
    {
        List<EntityColumn> columns = getColumns().list();
        double width = Math.max(DEFAULT_WIDTH, getName().getBoundsWithMargins().getWidth());
        List<MultiLineString[]> cells = getCells();
        for (MultiLineString[] aRow : cells)
        {
            width = Math.max(width, ICON_COLUMN + aRow[0].getBounds().getWidth() + GAP + aRow[1].getBounds().getWidth() + MARGIN);
        }
        double height = getHeaderHeight() + ROW_HEIGHT * Math.max(1, columns.size());
        Point2D location = getLocation();
        Rectangle2D result = new Rectangle2D.Double(location.getX(), location.getY(), width, height);
        return getGraph().getGridSticker().snapSize(result);
    }

    /**
     * @return the height of the header: 30 px, more for a name of several lines
     */
    private double getHeaderHeight()
    {
        double nameHeight = getName().getBounds().getHeight() + 10;
        return Math.max(HEADER_HEIGHT, Math.ceil(nameHeight / 10) * 10);
    }

    @Override
    public void draw(Graphics2D g2)
    {
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();
        Point2D locationOnGraph = getLocationOnGraph();
        Point2D location = getLocation();
        double dx = locationOnGraph.getX() - location.getX();
        double dy = locationOnGraph.getY() - location.getY();
        g2.translate(dx, dy);
        super.draw(g2);
        Rectangle2D bounds = getBounds();
        double headerHeight = getHeaderHeight();
        Rectangle2D header = new Rectangle2D.Double(bounds.getX(), bounds.getY(), bounds.getWidth(), headerHeight);
        g2.setColor(getBackgroundColor());
        g2.fill(bounds);
        g2.setColor(tint(getBackgroundColor(), getBorderColor(), HEADER_TINT));
        g2.fill(header);
        g2.setColor(getBorderColor());
        g2.draw(bounds);
        g2.draw(new Line2D.Double(bounds.getX(), header.getMaxY(), bounds.getMaxX(), header.getMaxY()));
        g2.setColor(getTextColor());
        getName().draw(g2, header);
        List<EntityColumn> columns = getColumns().list();
        List<MultiLineString[]> cells = getCells();
        Set<Integer> linkedForeignKeys = getForeignKeysByLink();
        Color typeColor = tint(getTextColor(), getBackgroundColor(), 0.45);
        for (int i = 0; i < columns.size(); i++)
        {
            EntityColumn aColumn = columns.get(i);
            double top = header.getMaxY() + i * ROW_HEIGHT;
            if (i > 0 && aColumn.primaryKey() != columns.get(i - 1).primaryKey())
            {
                // The keys first, then a line, then the other columns, as most tools show them
                g2.setColor(tint(getBackgroundColor(), getBorderColor(), 0.5));
                g2.draw(new Line2D.Double(bounds.getX(), top, bounds.getMaxX(), top));
            }
            boolean isForeign = aColumn.foreignKey() || linkedForeignKeys.contains(i);
            if (aColumn.primaryKey() || isForeign)
            {
                g2.setColor(getBorderColor());
                drawKey(g2, bounds.getX() + 6, top + ROW_HEIGHT / 2, aColumn.primaryKey());
            }
            Rectangle2D nameArea = new Rectangle2D.Double(bounds.getX() + ICON_COLUMN, top, bounds.getWidth() - ICON_COLUMN - MARGIN,
                    ROW_HEIGHT);
            g2.setColor(getTextColor());
            cells.get(i)[0].draw(g2, nameArea);
            g2.setColor(typeColor);
            cells.get(i)[1].draw(g2, nameArea);
        }
        g2.translate(-dx, -dy);
        g2.setStroke(oldStroke);
        g2.setColor(oldColor);
    }

    /**
     * Draws a key, 12 px long, its ring centered vertically: filled for a primary key, hollow for a foreign key
     */
    private void drawKey(Graphics2D g2, double x, double centerY, boolean isFilled)
    {
        Stroke oldStroke = g2.getStroke();
        g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Ellipse2D ring = new Ellipse2D.Double(x, centerY - 3, 6, 6);
        Path2D stem = new Path2D.Double();
        stem.moveTo(x + 6, centerY);
        stem.lineTo(x + 12, centerY);
        stem.moveTo(x + 10, centerY);
        stem.lineTo(x + 10, centerY + 2.5);
        stem.moveTo(x + 12, centerY);
        stem.lineTo(x + 12, centerY + 2.5);
        if (isFilled)
        {
            g2.fill(ring);
        }
        g2.draw(ring);
        g2.draw(stem);
        g2.setStroke(oldStroke);
    }

    private Color tint(Color from, Color to, double ratio)
    {
        return new Color((int) Math.round(from.getRed() + (to.getRed() - from.getRed()) * ratio),
                (int) Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * ratio),
                (int) Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * ratio));
    }

    /**
     * @return for each column, its name (left aligned, bold for a primary key) and its type (right aligned), made again when
     *         the columns change
     */
    private List<MultiLineString[]> getCells()
    {
        EntityColumns columns = getColumns();
        if (this.cells == null || !columns.equals(this.cellsColumns))
        {
            List<MultiLineString[]> result = new ArrayList<MultiLineString[]>();
            for (EntityColumn aColumn : columns.list())
            {
                MultiLineString name = new MultiLineString();
                name.setText(aColumn.name());
                name.setJustification(MultiLineString.Justification.LEFT);
                name.setBold(aColumn.primaryKey());
                MultiLineString type = new MultiLineString();
                type.setText(aColumn.type());
                type.setJustification(MultiLineString.Justification.RIGHT);
                type.setSize(MultiLineString.FontSize.SMALL);
                result.add(new MultiLineString[] { name, type });
            }
            this.cells = result;
            this.cellsColumns = columns;
        }
        return this.cells;
    }

    /**
     * @param index of a column
     * @return true if the column is a foreign key: it says so, or a relationship from a primary key column of another table ends
     *         on it
     */
    public boolean isForeignKey(int index)
    {
        return getColumns().list().get(index).foreignKey() || getForeignKeysByLink().contains(index);
    }

    /**
     * @return the columns on which a relationship from a primary key column of another table ends: foreign keys, even if they
     *         don't say so
     */
    private Set<Integer> getForeignKeysByLink()
    {
        Set<Integer> result = new HashSet<Integer>();
        if (getGraph() == null || getColumns().list().isEmpty())
        {
            return result;
        }
        // The edges of this table, kept during a pass over the graph: asked at each drawing of each table
        for (IEdge anEdge : getConnectedEdges())
        {
            if (!(anEdge instanceof RelationshipEdge) || anEdge.getStartNode() == anEdge.getEndNode())
            {
                continue;
            }
            INode other = anEdge.getStartNode() == this ? anEdge.getEndNode() : (anEdge.getEndNode() == this ? anEdge.getStartNode() : null);
            if (!(other instanceof EntityNode))
            {
                continue;
            }
            EntityColumn otherColumn = ((EntityNode) other).getLinkedColumn(anEdge);
            int index = getLinkedColumnIndex(anEdge);
            if (otherColumn != null && otherColumn.primaryKey() && index >= 0 && !getColumns().list().get(index).primaryKey())
            {
                result.add(index);
            }
        }
        return result;
    }

    // ---------- Pins: two per column ----------

    /**
     * Pins in this order: the left then the right one of the first column, and so on
     */
    @Override
    public List<Point2D> getConnectionPins()
    {
        List<Point2D> pins = new ArrayList<Point2D>();
        int count = getColumns().list().size();
        if (count == 0)
        {
            return pins;
        }
        Point2D location = getLocationOnGraph();
        Rectangle2D bounds = getBounds();
        double headerHeight = getHeaderHeight();
        for (int i = 0; i < count; i++)
        {
            double y = location.getY() + headerHeight + i * ROW_HEIGHT + ROW_HEIGHT / 2;
            pins.add(new Point2D.Double(location.getX(), y));
            pins.add(new Point2D.Double(location.getX() + bounds.getWidth(), y));
        }
        return pins;
    }

    @Override
    public boolean isConnectionPointFixed()
    {
        return !getColumns().list().isEmpty();
    }

    /**
     * The pin of the column the relationship is attached to; the contour for a table without column, or a relationship from a
     * table to itself
     */
    @Override
    public Point2D getConnectionPoint(IEdge e)
    {
        int pin = getPinIndex(e);
        if (pin < 0)
        {
            return super.getConnectionPoint(e);
        }
        return getConnectionPins().get(pin);
    }

    @Override
    public Direction getConnectionDirection(IEdge e)
    {
        int pin = getPinIndex(e);
        if (pin < 0)
        {
            return null;
        }
        return pin % 2 == 0 ? new Direction(-1, 0) : new Direction(1, 0);
    }

    /**
     * A relationship just connected is attached to the pin it was dropped on, else to the column under the point where it was
     * dropped (the first primary key column when dropped on the header), on the side facing its other end
     */
    @Override
    public void attachToPin(IEdge e)
    {
        List<Point2D> pins = getConnectionPins();
        if (pins.isEmpty() || e.getStartNode() == e.getEndNode())
        {
            return;
        }
        Point2D dropped = getEndLocationOnGraph(e);
        Point2D pin = dropped == null ? null : findPin(dropped);
        if (pin == null)
        {
            int row = dropped == null ? -1 : getRowAt(dropped);
            if (row < 0)
            {
                row = Math.max(0, getFirstPrimaryKey());
            }
            pin = pins.get(2 * row + (isOtherEndOnTheRight(e) ? 1 : 0));
        }
        setEndLocation(e, pin);
    }

    /**
     * Attaches the end of a relationship on this table to a column, on the side facing its other end
     *
     * @param e a relationship connected to this table and to another one
     * @param row the index of the column
     */
    public void attachToColumn(IEdge e, int row)
    {
        List<Point2D> pins = getConnectionPins();
        if (row < 0 || 2 * row + 1 >= pins.size() || e.getStartNode() == e.getEndNode())
        {
            return;
        }
        setEndLocation(e, pins.get(2 * row + (isOtherEndOnTheRight(e) ? 1 : 0)));
    }

    /**
     * @return the column of the table under a point of the graph, or -1 (header, outside)
     */
    private int getRowAt(Point2D point)
    {
        Point2D location = getLocationOnGraph();
        double y = point.getY() - location.getY() - getHeaderHeight();
        int row = (int) Math.floor(y / ROW_HEIGHT);
        return y >= 0 && row < getColumns().list().size() ? row : -1;
    }

    private int getFirstPrimaryKey()
    {
        List<EntityColumn> columns = getColumns().list();
        for (int i = 0; i < columns.size(); i++)
        {
            if (columns.get(i).primaryKey())
            {
                return i;
            }
        }
        return -1;
    }

    /**
     * @return true if a relationship should leave this table by its right side: toward the other table when they are side by
     *         side; when one is above the other, the side where their borders are closest, the same for both tables, so that the
     *         relationship goes around them instead of crossing them
     */
    private boolean isOtherEndOnTheRight(IEdge e)
    {
        INode other = e.getStartNode() == this ? e.getEndNode() : e.getStartNode();
        double left = getLocationOnGraph().getX();
        double right = left + getBounds().getWidth();
        double otherLeft = other.getLocationOnGraph().getX();
        double otherRight = otherLeft + other.getBounds().getWidth();
        if (otherLeft >= right)
        {
            return true;
        }
        if (otherRight <= left)
        {
            return false;
        }
        return Math.abs(otherRight - right) < Math.abs(otherLeft - left);
    }

    /**
     * @return the pin of a relationship: the one closest to its end location on this table; -1 for a table without column or a
     *         relationship from a table to itself, linked by the contour
     */
    private int getPinIndex(IEdge e)
    {
        List<Point2D> pins = getConnectionPins();
        if (pins.isEmpty() || e.getStartNode() == e.getEndNode())
        {
            return -1;
        }
        Point2D end = getEndLocationOnGraph(e);
        if (end == null)
        {
            // No location yet: the first column, on the side of the other end
            return isOtherEndOnTheRight(e) ? 1 : 0;
        }
        int best = 0;
        double bestDistance = Double.MAX_VALUE;
        for (int i = 0; i < pins.size(); i++)
        {
            // Vertical distance first: a row keeps its relationships when the table gets wider
            double distance = Math.abs(pins.get(i).getY() - end.getY()) * 1000 + Math.abs(pins.get(i).getX() - end.getX());
            if (distance < bestDistance)
            {
                bestDistance = distance;
                best = i;
            }
        }
        return best;
    }

    /**
     * @return the index of the column a relationship is attached to, or -1
     */
    public int getLinkedColumnIndex(IEdge e)
    {
        int pin = getPinIndex(e);
        return pin < 0 ? -1 : pin / 2;
    }

    /**
     * @return the column a relationship is attached to, or null
     */
    public EntityColumn getLinkedColumn(IEdge e)
    {
        int index = getLinkedColumnIndex(e);
        return index < 0 ? null : getColumns().list().get(index);
    }

    private Point2D getEndLocationOnGraph(IEdge e)
    {
        return e.getStartNode() == this ? e.getStartLocationOnGraph() : e.getEndLocationOnGraph();
    }

    /**
     * Puts the end of a relationship on this table at a point of the graph
     */
    private void setEndLocation(IEdge e, Point2D pointOnGraph)
    {
        Point2D location = getLocationOnGraph();
        Point2D relative = new Point2D.Double(pointOnGraph.getX() - location.getX(), pointOnGraph.getY() - location.getY());
        if (e.getStartNode() == this)
        {
            e.setStartLocation(relative);
        }
        else
        {
            e.setEndLocation(relative);
        }
    }

    // ---------- Children ----------

    @Override
    public boolean addChild(INode node, Point2D point)
    {
        return canAddChild(node);
    }

    @Override
    public boolean canAddChild(INode node)
    {
        return node instanceof PointNode;
    }

    // ---------- Properties ----------

    /**
     * @return the name of the table, in bold
     */
    public MultiLineString getName()
    {
        if (this.name == null)
        {
            this.name = new MultiLineString();
            this.name.setBold(true);
        }
        return this.name;
    }

    public void setName(MultiLineString newValue)
    {
        this.name = newValue;
    }

    /**
     * @return the columns, in their order
     */
    public EntityColumns getColumns()
    {
        if (this.parsedColumns == null || !String.valueOf(this.columns).equals(String.valueOf(this.parsedColumnsText)))
        {
            this.parsedColumns = new ColumnsFormat().parse(this.columns);
            this.parsedColumnsText = this.columns;
        }
        return this.parsedColumns;
    }

    /**
     * Changes the columns: each relationship attached to a column follows it (same side), whatever its new place; those of a
     * removed column go to the contour
     */
    public void setColumns(EntityColumns newValue)
    {
        EntityColumns oldColumns = getColumns();
        Map<IEdge, String> linkedColumns = new HashMap<IEdge, String>();
        Map<IEdge, Boolean> rightSides = new HashMap<IEdge, Boolean>();
        if (getGraph() != null)
        {
            for (IEdge anEdge : getGraph().getAllEdges())
            {
                boolean isAttached = (anEdge.getStartNode() == this) != (anEdge.getEndNode() == this);
                int pin = isAttached && getEndLocationOnGraph(anEdge) != null ? getPinIndex(anEdge) : -1;
                if (pin >= 0)
                {
                    linkedColumns.put(anEdge, oldColumns.list().get(pin / 2).id());
                    rightSides.put(anEdge, pin % 2 == 1);
                }
            }
        }
        this.columns = new ColumnsFormat().format(newValue == null ? new EntityColumns(List.of()) : newValue);
        EntityColumns updated = getColumns();
        List<Point2D> pins = getConnectionPins();
        for (Map.Entry<IEdge, String> anEntry : linkedColumns.entrySet())
        {
            int row = updated.indexOf(anEntry.getValue());
            if (row >= 0)
            {
                setEndLocation(anEntry.getKey(), pins.get(2 * row + (rightSides.get(anEntry.getKey()) ? 1 : 0)));
            }
            else if (anEntry.getKey().getStartNode() == this)
            {
                anEntry.getKey().setStartLocation(null);
            }
            else
            {
                anEntry.getKey().setEndLocation(null);
            }
        }
    }

    /**
     * The columns, which a new relationship may complete (foreign key): put back when it is undone
     */
    @Override
    public Object getUndoState()
    {
        return this.columns;
    }

    @Override
    public void setUndoState(Object state)
    {
        this.columns = (String) state;
    }

    @Override
    public EntityNode clone()
    {
        EntityNode cloned = (EntityNode) super.clone();
        cloned.name = getName().clone();
        cloned.cells = null;
        return cloned;
    }

    private MultiLineString name;

    /** The columns as saved (see {@link ColumnsFormat}) */
    private String columns;

    private transient EntityColumns parsedColumns;

    private transient String parsedColumnsText;

    private transient List<MultiLineString[]> cells;

    private transient EntityColumns cellsColumns;

    private static final int DEFAULT_WIDTH = 140;

    private static final int HEADER_HEIGHT = 30;

    private static final int ROW_HEIGHT = 20;

    /** Room for the key before the name of a column */
    private static final int ICON_COLUMN = 24;

    /** Space between the name and the type of a column */
    private static final int GAP = 16;

    private static final int MARGIN = 8;

    /** How much of the border color tints the header */
    private static final double HEADER_TINT = 0.18;

}
