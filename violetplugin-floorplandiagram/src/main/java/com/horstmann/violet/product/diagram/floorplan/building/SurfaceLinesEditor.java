package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.beans.PropertyEditorSupport;
import java.util.function.Function;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

/**
 * Edits the table of surfaces in its dialog: every cell is typed in freely, lines are added, removed and moved. A cell emptied, or the
 * button "Automatic", gives back what the plans tell; what was typed is shown in violet.
 */
public class SurfaceLinesEditor extends PropertyEditorSupport
{
    @Override
    public boolean supportsCustomEditor()
    {
        return true;
    }

    @Override
    public Component getCustomEditor()
    {
        LinesModel model = new LinesModel();
        JTable table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(Math.max(table.getRowHeight(), 24));
        table.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        table.setDefaultRenderer(Object.class, new CellRenderer());
        table.getColumnModel().getColumn(0).setPreferredWidth(260);
        table.getColumnModel().getColumn(1).setPreferredWidth(110);
        table.getColumnModel().getColumn(2).setPreferredWidth(110);
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setPreferredSize(new Dimension(480, 300));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        buttons.setOpaque(false);
        buttons.add(createButton("add", table, line -> getLines().add(line), 1));
        buttons.add(createButton("remove", table, line -> line < 0 ? getLines() : getLines().remove(line), 0));
        buttons.add(createButton("up", table, line -> line < 0 ? getLines() : getLines().move(line, -1), -1));
        buttons.add(createButton("down", table, line -> line < 0 ? getLines() : getLines().move(line, 1), 1));
        buttons.add(createButton("reset", table, line -> getLines().reset(), 0));

        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setOpaque(false);
        panel.add(scrollPane, BorderLayout.CENTER);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    /**
     * @param step where the selection goes, from the line it was on
     */
    private JButton createButton(String name, JTable table, Function<Integer, SurfaceLines> action, int step)
    {
        JButton button = new JButton(PlanDrawing.getString("plan.table.edit." + name));
        button.addActionListener(event -> {
            if (table.isEditing())
            {
                table.getCellEditor().stopCellEditing();
            }
            int line = table.getSelectedRow();
            setValue(action.apply(line));
            ((AbstractTableModel) table.getModel()).fireTableDataChanged();
            int count = table.getRowCount();
            int selected = line < 0 ? count - 1 : Math.max(0, Math.min(count - 1, line + step));
            if (count > 0)
            {
                table.setRowSelectionInterval(selected, selected);
                table.scrollRectToVisible(table.getCellRect(selected, 0, true));
                if (name.equals("add"))
                {
                    table.editCellAt(selected, 0);
                    table.getEditorComponent().requestFocusInWindow();
                }
            }
        });
        return button;
    }

    private SurfaceLines getLines()
    {
        return (SurfaceLines) getValue();
    }

    private class LinesModel extends AbstractTableModel
    {
        @Override
        public int getRowCount()
        {
            return getLines() == null ? 0 : getLines().getLines().size();
        }

        @Override
        public int getColumnCount()
        {
            return 3;
        }

        @Override
        public String getColumnName(int column)
        {
            return PlanDrawing.getString(column == 0 ? "plan.table.edit.name" : column == 1 ? "plan.table.column.habitable" : "plan.table.column.total");
        }

        @Override
        public boolean isCellEditable(int row, int column)
        {
            return true;
        }

        @Override
        public Object getValueAt(int row, int column)
        {
            SurfaceLines.Line line = getLines().getLines().get(row);
            return column == 0 ? line.name() : column == 1 ? line.surface() : line.floor();
        }

        @Override
        public void setValueAt(Object value, int row, int column)
        {
            String text = value == null ? "" : value.toString();
            if (row < getRowCount() && !text.equals(getValueAt(row, column)))
            {
                setValue(getLines().type(row, column, text));
                fireTableRowsUpdated(0, getRowCount() - 1); // the totals too
            }
        }
    }

    private class CellRenderer extends DefaultTableCellRenderer
    {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column)
        {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            SurfaceLines.Line line = getLines().getLines().get(row);
            SurfaceLines.Correction typed = line.correction();
            boolean isTyped = !(column == 0 ? typed.name() : column == 1 ? typed.surface() : typed.floor()).isEmpty();
            label.setHorizontalAlignment(column == 0 ? SwingConstants.LEFT : SwingConstants.RIGHT);
            label.setFont(label.getFont().deriveFont(line.style() == SurfaceLines.Style.ROOM ? Font.PLAIN : Font.BOLD));
            if (!isSelected)
            {
                label.setForeground(isTyped ? getTypedColor(table) : table.getForeground());
            }
            return label;
        }
    }

    /**
     * @return the violet of what was typed, readable on the background of the theme
     */
    private Color getTypedColor(JTable table)
    {
        Color back = table.getBackground();
        boolean isDark = back.getRed() + back.getGreen() + back.getBlue() < 384;
        return isDark ? VIOLET_ON_DARK : PlanDrawing.VIOLET;
    }

    private static final Color VIOLET_ON_DARK = new Color(0xB9A4F0);
}
