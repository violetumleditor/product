/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.data;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;

/**
 * Completes what a relationship the user just drew between two tables means:
 * <ul>
 * <li>one to many, or one to one: the table on the side of "many" (the end table for one to one) gets a foreign key column
 * referring to the primary key of the other table (created if it has none): the column the relationship was dropped on, if it
 * isn't a primary key, else a column of that name if it exists, else a new one ("customer_id", the type of the key, not null
 * when required, unique for one to one), placed after the keys; the relationship then goes from the key to the foreign key;</li>
 * <li>many to many: a junction table between both tables ("customer_product"), created below them or, if it exists, completed,
 * whose primary key is made of a foreign key to each table; the relationship becomes two one to many relationships, from each
 * table to the junction table.</li>
 * </ul>
 * What it changes is either added (columns of the tables, junction table, relationship) or the columns of existing tables, which
 * the undo of the addition puts back (see {@code IUndoableStateNode}).
 */
class RelationshipCompletion
{
    RelationshipCompletion(IGraph graph)
    {
        this.graph = graph;
    }

    void complete(RelationshipEdge edge)
    {
        if (!(edge.getStartNode() instanceof EntityNode) || !(edge.getEndNode() instanceof EntityNode))
        {
            return;
        }
        EntityNode start = (EntityNode) edge.getStartNode();
        EntityNode end = (EntityNode) edge.getEndNode();
        if (edge.getStartCardinality().isMany() && edge.getEndCardinality().isMany() && start != end)
        {
            completeManyToMany(edge, start, end);
            return;
        }
        boolean isStartChild = edge.getStartCardinality().isMany() && !edge.getEndCardinality().isMany();
        EntityNode parent = isStartChild ? end : start;
        EntityNode child = isStartChild ? start : end;
        boolean isOptional = (isStartChild ? edge.getEndCardinality() : edge.getStartCardinality()).isOptional();
        boolean isOneToOne = !edge.getStartCardinality().isMany() && !edge.getEndCardinality().isMany();
        addForeignKey(edge, parent, child, isOptional, isOneToOne);
    }

    /**
     * Gives the child table a foreign key referring to the key of the parent table, and attaches the relationship to both
     */
    private void addForeignKey(IEdge edge, EntityNode parent, EntityNode child, boolean isOptional, boolean isOneToOne)
    {
        int keyIndex = getParentKey(edge, parent);
        EntityColumn key = parent.getColumns().list().get(keyIndex);
        List<EntityColumn> columns = new ArrayList<EntityColumn>(child.getColumns().list());
        int attached = parent == child ? -1 : child.getLinkedColumnIndex(edge);
        int foreignIndex;
        if (attached >= 0 && !columns.get(attached).primaryKey())
        {
            foreignIndex = attached;
        }
        else
        {
            String name = parent == child ? "parent_" + key.name() : toIdentifier(parent.getName().getPlainText()) + "_" + key.name();
            foreignIndex = indexOfName(columns, name);
            if (foreignIndex < 0)
            {
                foreignIndex = getIndexAfterKeys(columns);
                columns.add(foreignIndex, new EntityColumn(newId(), name, key.type(), false, true, !isOptional, isOneToOne));
            }
        }
        EntityColumn c = columns.get(foreignIndex);
        String type = c.type() == null || c.type().isBlank() ? key.type() : c.type();
        columns.set(foreignIndex, new EntityColumn(c.id(), c.name(), type, c.primaryKey(), true, c.notNull() || !isOptional,
                c.unique() || isOneToOne));
        child.setColumns(new EntityColumns(columns));
        if (parent != child)
        {
            parent.attachToColumn(edge, keyIndex);
            child.attachToColumn(edge, foreignIndex);
        }
    }

    /**
     * @return the primary key of the parent table the relationship refers to: the key column it is attached to, else the first
     *         primary key, created ("id INTEGER") if the table has none
     */
    private int getParentKey(IEdge edge, EntityNode parent)
    {
        List<EntityColumn> columns = parent.getColumns().list();
        int attached = parent.getLinkedColumnIndex(edge);
        if (attached >= 0 && columns.get(attached).primaryKey())
        {
            return attached;
        }
        for (int i = 0; i < columns.size(); i++)
        {
            if (columns.get(i).primaryKey())
            {
                return i;
            }
        }
        List<EntityColumn> withKey = new ArrayList<EntityColumn>(columns);
        withKey.add(0, new EntityColumn(newId(), "id", "INTEGER", true, false, true, false));
        parent.setColumns(new EntityColumns(withKey));
        return 0;
    }

    /**
     * Replaces a many to many relationship by a junction table and two one to many relationships
     */
    private void completeManyToMany(RelationshipEdge edge, EntityNode first, EntityNode second)
    {
        EntityNode junction = findJunction(first, second);
        if (junction == null)
        {
            junction = createJunction(first, second);
        }
        boolean isFirstLinked = isLinked(first, junction);
        boolean isSecondLinked = isLinked(second, junction);
        RelationshipEdge reused = edge;
        if (!isFirstLinked)
        {
            linkToJunction(reused, first, junction);
            reused = null;
        }
        if (!isSecondLinked)
        {
            if (reused != null)
            {
                linkToJunction(reused, second, junction);
                reused = null;
            }
            else
            {
                RelationshipEdge other = (RelationshipEdge) edge.clone();
                other.setStartNode(null);
                other.setEndNode(null);
                if (this.graph.connect(other, second, new Point2D.Double(0, 0), junction, new Point2D.Double(0, 0)))
                {
                    linkToJunction(other, second, junction);
                }
            }
        }
        if (reused != null)
        {
            // Both tables already go to the junction table: the new relationship adds nothing
            this.graph.removeEdge(reused);
        }
    }

    /**
     * Makes a relationship go from a table to the junction table, from its key to the foreign key referring to it
     */
    private void linkToJunction(RelationshipEdge edge, EntityNode table, EntityNode junction)
    {
        edge.setStartNode(table);
        edge.setEndNode(junction);
        edge.setStartCardinality(Cardinality.ONE);
        edge.setEndCardinality(Cardinality.ZERO_OR_MANY);
        int keyIndex = getParentKey(edge, table);
        EntityColumn key = table.getColumns().list().get(keyIndex);
        String name = toIdentifier(table.getName().getPlainText()) + "_" + key.name();
        List<EntityColumn> columns = new ArrayList<EntityColumn>(junction.getColumns().list());
        int index = indexOfName(columns, name);
        if (index < 0)
        {
            index = getIndexAfterKeys(columns);
            columns.add(index, new EntityColumn(newId(), name, key.type(), true, true, true, false));
        }
        else
        {
            EntityColumn c = columns.get(index);
            columns.set(index, new EntityColumn(c.id(), c.name(), c.type(), c.primaryKey(), true, true, c.unique()));
        }
        junction.setColumns(new EntityColumns(columns));
        table.attachToColumn(edge, keyIndex);
        junction.attachToColumn(edge, index);
    }

    /**
     * @return the junction table of both tables: a table named after both ("customer_product" or "product_customer"), or null
     */
    private EntityNode findJunction(EntityNode first, EntityNode second)
    {
        String name = getJunctionName(first, second);
        String reversed = getJunctionName(second, first);
        for (INode aNode : this.graph.getAllNodes())
        {
            if (aNode instanceof EntityNode && aNode != first && aNode != second)
            {
                String aName = toIdentifier(((EntityNode) aNode).getName().getPlainText());
                if (aName.equals(name) || aName.equals(reversed))
                {
                    return (EntityNode) aNode;
                }
            }
        }
        return null;
    }

    /**
     * @return a new junction table: below both tables and between them when they are side by side, on their right when one is
     *         above the other (so that its two relationships don't run along the same line)
     */
    private EntityNode createJunction(EntityNode first, EntityNode second)
    {
        EntityNode junction = new EntityNode();
        junction.getName().setText(getJunctionName(first, second));
        Rectangle2D a = new Rectangle2D.Double(first.getLocationOnGraph().getX(), first.getLocationOnGraph().getY(), first.getBounds()
                .getWidth(), first.getBounds().getHeight());
        Rectangle2D b = new Rectangle2D.Double(second.getLocationOnGraph().getX(), second.getLocationOnGraph().getY(), second
                .getBounds().getWidth(), second.getBounds().getHeight());
        double x;
        double y;
        if (a.getMinX() < b.getMaxX() && b.getMinX() < a.getMaxX())
        {
            // One above the other: beside them, on the right, halfway
            x = Math.round((Math.max(a.getMaxX(), b.getMaxX()) + 100) / 10) * 10;
            y = Math.round(((a.getCenterY() + b.getCenterY()) / 2 - 40) / 10) * 10;
        }
        else
        {
            // Side by side: below them, between them
            x = Math.round(((a.getCenterX() + b.getCenterX()) / 2 - 70) / 10) * 10;
            y = Math.round((Math.max(a.getMaxY(), b.getMaxY()) + 60) / 10) * 10;
        }
        this.graph.addNode(junction, new Point2D.Double(x, y));
        return junction;
    }

    private String getJunctionName(EntityNode first, EntityNode second)
    {
        return toIdentifier(first.getName().getPlainText()) + "_" + toIdentifier(second.getName().getPlainText());
    }

    /**
     * @return true if a relationship already links both tables
     */
    private boolean isLinked(EntityNode table, EntityNode other)
    {
        for (IEdge anEdge : this.graph.getAllEdges())
        {
            if (anEdge instanceof RelationshipEdge && ((anEdge.getStartNode() == table && anEdge.getEndNode() == other)
                    || (anEdge.getStartNode() == other && anEdge.getEndNode() == table)))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * @return the index of the column of this name (case ignored), or -1
     */
    private int indexOfName(List<EntityColumn> columns, String name)
    {
        for (int i = 0; i < columns.size(); i++)
        {
            if (columns.get(i).name().equalsIgnoreCase(name))
            {
                return i;
            }
        }
        return -1;
    }

    /**
     * @return the place after the last key column (primary or foreign)
     */
    private int getIndexAfterKeys(List<EntityColumn> columns)
    {
        int index = 0;
        for (int i = 0; i < columns.size(); i++)
        {
            if (columns.get(i).primaryKey() || columns.get(i).foreignKey())
            {
                index = i + 1;
            }
        }
        return index;
    }

    /**
     * @return a name as an SQL identifier: lower case, spaces as underscores ("Order line" gives "order_line"), "table" if empty
     */
    private String toIdentifier(String name)
    {
        String identifier = name == null ? "" : name.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", "_");
        return identifier.isEmpty() ? "table" : identifier;
    }

    private String newId()
    {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private final IGraph graph;
}
