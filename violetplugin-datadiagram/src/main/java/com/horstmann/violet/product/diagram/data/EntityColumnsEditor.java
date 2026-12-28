/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.data;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.beans.PropertyEditorSupport;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;
import java.util.UUID;

import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableColumn;

/**
 * Edits the columns of a table in its dialog: a table of the columns (primary key, name, type, foreign key, not null, unique),
 * buttons to add, remove and move them. The type is chosen among the usual SQL types or typed freely. Each change gives the
 * property a new value, so that it can be undone.
 */
public class EntityColumnsEditor extends PropertyEditorSupport
{

    @Override
    public boolean supportsCustomEditor()
    {
        return true;
    }

    @Override
    public Component getCustomEditor()
    {
        Object value = getValue();
        List<EntityColumn> rows = new ArrayList<EntityColumn>(value instanceof EntityColumns ? ((EntityColumns) value).list() : List.of());
        ColumnsTableModel model = new ColumnsTableModel(rows);
        JTable table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(Math.max(table.getRowHeight(), 24));
        table.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        JComboBox<String> types = new JComboBox<String>(SQL_TYPES);
        types.setEditable(true);
        table.getColumnModel().getColumn(TYPE).setCellEditor(new DefaultCellEditor(types));
        int[] widths = { 40, 150, 120, 40, 60, 60 };
        for (int i = 0; i < widths.length; i++)
        {
            TableColumn aColumn = table.getColumnModel().getColumn(i);
            aColumn.setPreferredWidth(widths[i]);
            if (i != NAME && i != TYPE)
            {
                aColumn.setMaxWidth(widths[i] + 30);
            }
        }
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setPreferredSize(new Dimension(470, 180));

        JButton add = new JButton(getString("columns.add"));
        add.addActionListener(e -> {
            stopEditing(table);
            int at = table.getSelectedRow() < 0 ? rows.size() : table.getSelectedRow() + 1;
            boolean isFirst = rows.isEmpty();
            rows.add(at, new EntityColumn(newId(), isFirst ? "id" : "", isFirst ? "INTEGER" : "VARCHAR(255)", isFirst, false, isFirst,
                    false));
            model.fireTableDataChanged();
            table.setRowSelectionInterval(at, at);
            table.editCellAt(at, NAME);
            changed(rows);
        });
        JButton remove = new JButton(getString("columns.remove"));
        remove.addActionListener(e -> {
            stopEditing(table);
            int row = table.getSelectedRow();
            if (row >= 0)
            {
                rows.remove(row);
                model.fireTableDataChanged();
                changed(rows);
            }
        });
        JButton up = new JButton(getString("columns.up"));
        up.addActionListener(e -> move(table, model, rows, -1));
        JButton down = new JButton(getString("columns.down"));
        down.addActionListener(e -> move(table, model, rows, 1));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        buttons.setOpaque(false);
        buttons.add(add);
        buttons.add(remove);
        buttons.add(up);
        buttons.add(down);

        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setOpaque(false);
        panel.add(scrollPane, BorderLayout.CENTER);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private void move(JTable table, ColumnsTableModel model, List<EntityColumn> rows, int offset)
    {
        stopEditing(table);
        int row = table.getSelectedRow();
        int target = row + offset;
        if (row < 0 || target < 0 || target >= rows.size())
        {
            return;
        }
        rows.add(target, rows.remove(row));
        model.fireTableDataChanged();
        table.setRowSelectionInterval(target, target);
        changed(rows);
    }

    private void stopEditing(JTable table)
    {
        if (table.isEditing())
        {
            table.getCellEditor().stopCellEditing();
        }
    }

    /**
     * Gives the property a new value
     */
    private void changed(List<EntityColumn> rows)
    {
        setValue(new EntityColumns(rows));
    }

    private String newId()
    {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private String getString(String key)
    {
        try
        {
            return ResourceBundle.getBundle(DataDiagramConstant.DATA_DIAGRAM_STRINGS, Locale.getDefault()).getString(key);
        }
        catch (MissingResourceException e)
        {
            return key;
        }
    }

    /**
     * The columns of the table, one per row, edited in place
     */
    private class ColumnsTableModel extends AbstractTableModel
    {
        ColumnsTableModel(List<EntityColumn> rows)
        {
            this.rows = rows;
        }

        @Override
        public int getRowCount()
        {
            return this.rows.size();
        }

        @Override
        public int getColumnCount()
        {
            return 6;
        }

        @Override
        public String getColumnName(int column)
        {
            return getString(HEADERS[column]);
        }

        @Override
        public Class<?> getColumnClass(int column)
        {
            return column == NAME || column == TYPE ? String.class : Boolean.class;
        }

        @Override
        public boolean isCellEditable(int row, int column)
        {
            return true;
        }

        @Override
        public Object getValueAt(int row, int column)
        {
            EntityColumn c = this.rows.get(row);
            switch (column)
            {
            case PRIMARY_KEY:
                return c.primaryKey();
            case NAME:
                return c.name();
            case TYPE:
                return c.type();
            case FOREIGN_KEY:
                return c.foreignKey();
            case NOT_NULL:
                return c.notNull();
            default:
                return c.unique();
            }
        }

        @Override
        public void setValueAt(Object value, int row, int column)
        {
            EntityColumn c = this.rows.get(row);
            String text = value == null ? "" : value.toString().replaceAll("[\\r\\n]+", " ").trim();
            boolean flag = Boolean.TRUE.equals(value);
            EntityColumn updated;
            switch (column)
            {
            case PRIMARY_KEY:
                // A primary key is never null
                updated = new EntityColumn(c.id(), c.name(), c.type(), flag, c.foreignKey(), flag || c.notNull(), c.unique());
                break;
            case NAME:
                updated = new EntityColumn(c.id(), text, c.type(), c.primaryKey(), c.foreignKey(), c.notNull(), c.unique());
                break;
            case TYPE:
                updated = new EntityColumn(c.id(), c.name(), text, c.primaryKey(), c.foreignKey(), c.notNull(), c.unique());
                break;
            case FOREIGN_KEY:
                updated = new EntityColumn(c.id(), c.name(), c.type(), c.primaryKey(), flag, c.notNull(), c.unique());
                break;
            case NOT_NULL:
                updated = new EntityColumn(c.id(), c.name(), c.type(), c.primaryKey(), c.foreignKey(), flag, c.unique());
                break;
            default:
                updated = new EntityColumn(c.id(), c.name(), c.type(), c.primaryKey(), c.foreignKey(), c.notNull(), flag);
                break;
            }
            if (!updated.equals(c))
            {
                this.rows.set(row, updated);
                fireTableRowsUpdated(row, row);
                changed(this.rows);
            }
        }

        private final List<EntityColumn> rows;
    }

    private static final int PRIMARY_KEY = 0;

    private static final int NAME = 1;

    private static final int TYPE = 2;

    private static final int FOREIGN_KEY = 3;

    private static final int NOT_NULL = 4;

    private static final String[] HEADERS = { "columns.pk", "columns.name", "columns.type", "columns.fk", "columns.notnull",
            "columns.unique" };

    /** The usual SQL types offered; any other one can be typed */
    private static final String[] SQL_TYPES = { "INTEGER", "BIGINT", "SMALLINT", "DECIMAL(10,2)", "NUMERIC", "REAL", "DOUBLE",
            "BOOLEAN", "CHAR(1)", "VARCHAR(255)", "TEXT", "DATE", "TIME", "TIMESTAMP", "UUID", "JSON", "BLOB" };

}
