/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.product.diagram.infrastructure.datacenter;

/**
 * Draws a rack and its equipment, seen from the front, in the ASCII language of the shapes (see {@code AsciiShapeReader}), at the
 * proportions of a real rack: equipment 320 px wide (5 px per column), 1U = 30 px (6 rows of 5 px). Each port or outlet is a pin
 * on the 10 px grid, with its socket ({@code #}) on one side and a short leg on the other, which gives the cable its direction.
 */
class RackDrawings
{
    /** Columns of rack-mount equipment, 5 px each: 320 px */
    static final int COLUMNS = 65;

    /** Width of rack-mount equipment */
    static final int EQUIPMENT_WIDTH = 320;

    /** Height of one unit */
    static final int UNIT_HEIGHT = 30;

    /** Rows of 5 px per unit */
    private static final int ROWS_PER_UNIT = 6;

    /**
     * A rack: a background frame (it carries what is placed in it), its name in its top cap, two rails 20 px wide marked at each
     * unit, the room for the equipment 320 px wide
     *
     * @return the rack as a library of one shape
     */
    String rack(int units)
    {
        int columns = 37; // 360 px, 10 px per column
        int rows = units + 4; // top cap of 2 rows, one row per unit, bottom cap, 30 px per row
        Grid g = new Grid(rows, columns);
        g.box(0, 0, rows - 1, columns - 1);
        g.hline(2, 0, columns - 1);
        g.hline(rows - 2, 0, columns - 1);
        g.vline(2, 2, rows - 2);
        g.vline(columns - 3, 2, rows - 2);
        g.put(1, 1, ":");
        g.put(1, 4, "[ name" + " ".repeat(columns - 12) + "]");
        for (int r = 3; r < rows - 2; r++)
        {
            if (r % 2 == 0)
            {
                g.put(r, 1, "o");
                g.put(r, columns - 2, "o");
            }
        }
        g.put(3, 1, "%");
        g.put(3, columns - 2, "%");
        return "background: yes\n\n=== Rack " + units + "U ===\nsize: 360 x " + ((rows - 1) * 30) + "\n" + g.text();
    }

    /**
     * @return the number of units this equipment needs at least for so many ports and uplinks
     */
    int getRequiredUnits(EquipmentKind kind, int ports, int uplinks, PortType portType)
    {
        PortArea area = getPortArea(kind, portType);
        int required = 1;
        if (area != null && ports > 0)
        {
            required = Math.max(required, (int) Math.ceil(ports / (2.0 * area.perRow())));
        }
        if (kind == EquipmentKind.SWITCH && uplinks > 0)
        {
            required = Math.max(required, (int) Math.ceil(uplinks / 4.0));
        }
        return required;
    }

    /**
     * @return a piece of rack-mount equipment as a library of one shape
     */
    String equipment(EquipmentKind kind, int units, int ports, int uplinks, PortType portType, String shapeName)
    {
        int rows = units * ROWS_PER_UNIT + 1;
        Grid g = new Grid(rows, COLUMNS);
        g.box(0, 0, rows - 1, COLUMNS - 1);
        // rack ears and their screws
        g.vline(3, 0, rows - 1);
        g.vline(COLUMNS - 4, 0, rows - 1);
        for (int u = 0; u < units; u++)
        {
            g.put(u * ROWS_PER_UNIT + 3, 1, "o");
            g.put(u * ROWS_PER_UNIT + 3, COLUMNS - 2, "o");
        }
        g.put(1, 5, kind == EquipmentKind.UPS ? "%" : ":");
        int lastRow = (units - 1) * ROWS_PER_UNIT + 4;
        PortArea area = getPortArea(kind, portType);
        switch (kind)
        {
        case SERVER:
            for (int u = 0; u < units; u++)
            {
                for (int i = 0; i < 4; i++)
                {
                    g.box(u * ROWS_PER_UNIT + 1, 6 + i * 6, u * ROWS_PER_UNIT + 5, 12 + i * 6);
                }
            }
            placePorts(g, units, ports, area);
            port(g, lastRow, 54, lastRow + 1);
            port(g, lastRow, 58, lastRow + 1);
            break;
        case STORAGE:
            for (int i = 0; i < 12; i++)
            {
                g.box(1, 6 + i * 3, rows - 2, 9 + i * 3);
            }
            placePorts(g, units, ports, area);
            port(g, lastRow, 54, lastRow + 1);
            port(g, lastRow, 58, lastRow + 1);
            break;
        case SWITCH:
            placePorts(g, units, ports, area);
            placePorts(g, units, uplinks, new PortArea(56, 58, 2));
            break;
        case PATCH_PANEL:
            g.put(3, 5, portType == PortType.FIBER ? "\"LC\"" : "");
            placePorts(g, units, ports, area);
            break;
        case ROUTER:
            g.put(2, 6, "\"Routeur\"");
            placePorts(g, units, ports, area);
            break;
        case FIREWALL:
            g.put(2, 6, "\"Pare-feu\"");
            placePorts(g, units, ports, area);
            break;
        case UPS:
            g.box(1, 6, Math.min(rows - 2, 5), 22);
            g.put(2, 7, ":");
            placePorts(g, units, ports, area);
            port(g, lastRow, 56, lastRow + 1);
            break;
        case PDU:
            port(g, 4, 8, 5);
            placePorts(g, units, ports, area);
            break;
        case KVM_SWITCH:
            g.put(2, 6, "\"KVM\"");
            placePorts(g, units, ports, area);
            port(g, lastRow, 56, lastRow + 1);
            break;
        case KVM_CONSOLE:
            g.box(1, 18, rows - 2, 46);
            g.put(2, 19, "%");
            break;
        case CABLE_MANAGER:
            for (int u = 0; u < units; u++)
            {
                for (int c = 8; c <= 53; c += 6)
                {
                    g.box(u * ROWS_PER_UNIT + 2, c, u * ROWS_PER_UNIT + 4, c + 3);
                }
            }
            break;
        case SHELF:
            g.hline(rows - 3, 6, COLUMNS - 7);
            break;
        default:
            break;
        }
        g.addOutsideZone(rows / 2, "[<name         ]");
        String head = area != null || kind == EquipmentKind.SERVER || kind == EquipmentKind.STORAGE ? "links: pins\n\n" : "\n";
        return head + "=== " + shapeName + " ===\nsize: " + EQUIPMENT_WIDTH + " x " + (units * UNIT_HEIGHT) + "\n" + g.text();
    }

    /**
     * A vertical PDU (0U), fixed on the side of a rack: 30 px wide, an outlet every 30 px, its input at the bottom
     *
     * @return the PDU as a library of one shape
     */
    String verticalPdu(int outlets, String shapeName)
    {
        int count = Math.max(1, outlets);
        int rows = count * 3 + 4; // 10 px per row
        Grid g = new Grid(rows, 7); // 5 px per column
        g.box(0, 0, rows - 1, 6);
        g.put(1, 1, "%");
        for (int i = 0; i < count; i++)
        {
            int r = 3 + i * 3;
            g.put(r, 2, "#");
            g.put(r, 3, "*");
            g.put(r, 4, "-");
        }
        g.put(rows - 1, 3, "*");
        g.addOutsideZone(rows / 2, "[<name  ]");
        return "links: pins\n\n=== " + shapeName + " ===\nsize: 30 x " + ((rows - 1) * 10) + "\n" + g.text();
    }

    /**
     * Where the ports of a kind of equipment go: columns from first to last, every pitch columns, two rows per unit
     */
    private record PortArea(int first, int last, int pitch)
    {
        int perRow()
        {
            return (this.last - this.first) / this.pitch + 1;
        }
    }

    /**
     * @return where the ports go, or null for equipment without ports
     */
    private PortArea getPortArea(EquipmentKind kind, PortType portType)
    {
        switch (kind)
        {
        case SWITCH:
            return new PortArea(8, 54, 2);
        case PATCH_PANEL:
            return portType == PortType.FIBER ? new PortArea(10, 54, 4) : new PortArea(8, 54, 2);
        case ROUTER:
        case FIREWALL:
            return new PortArea(30, 58, 2);
        case SERVER:
            return new PortArea(36, 50, 2);
        case STORAGE:
            return new PortArea(46, 50, 2);
        case UPS:
            return new PortArea(28, 50, 2);
        case PDU:
            return new PortArea(16, 58, 4);
        case KVM_SWITCH:
            return new PortArea(30, 50, 2);
        default:
            return null;
        }
    }

    /**
     * Places so many ports in an area, row after row from the top: in each unit, an upper row (socket above, cable leaving
     * upwards) and a lower row (socket below, cable leaving downwards)
     */
    private void placePorts(Grid g, int units, int count, PortArea area)
    {
        int placed = 0;
        for (int u = 0; u < units && placed < count; u++)
        {
            for (int side = 0; side < 2 && placed < count; side++)
            {
                int row = u * ROWS_PER_UNIT + (side == 0 ? 2 : 4);
                int socketRow = side == 0 ? row - 1 : row + 1;
                for (int c = area.first(); c <= area.last() && placed < count; c += area.pitch())
                {
                    port(g, row, c, socketRow);
                    placed++;
                }
            }
        }
    }

    /**
     * A port: its pin, its socket, and its leg on the other side of the pin
     */
    private void port(Grid g, int row, int column, int socketRow)
    {
        g.put(row, column, "*");
        g.put(socketRow, column, "#");
        g.put(row + (row - socketRow), column, "|");
    }

    /**
     * Characters of an ASCII drawing
     */
    private class Grid
    {
        Grid(int rows, int columns)
        {
            this.cells = new char[rows][columns];
            for (char[] aRow : this.cells)
            {
                java.util.Arrays.fill(aRow, ' ');
            }
            this.outside = new String[rows];
        }

        void put(int row, int column, String text)
        {
            for (int i = 0; i < text.length(); i++)
            {
                this.cells[row][column + i] = text.charAt(i);
            }
        }

        void box(int r1, int c1, int r2, int c2)
        {
            hline(r1, c1, c2);
            hline(r2, c1, c2);
            vline(c1, r1, r2);
            vline(c2, r1, r2);
        }

        void hline(int row, int c1, int c2)
        {
            for (int c = c1; c <= c2; c++)
            {
                char ch = this.cells[row][c];
                this.cells[row][c] = ch == '|' || ch == '+' || c == c1 || c == c2 ? '+' : '-';
            }
        }

        void vline(int column, int r1, int r2)
        {
            for (int r = r1; r <= r2; r++)
            {
                char ch = this.cells[r][column];
                this.cells[r][column] = ch == '-' || ch == '+' || r == r1 || r == r2 ? '+' : '|';
            }
        }

        /**
         * A text zone after the right side of the drawing, on a row: drawn outside the node
         */
        void addOutsideZone(int row, String zone)
        {
            this.outside[row] = zone;
        }

        String text()
        {
            StringBuilder result = new StringBuilder();
            for (int r = 0; r < this.cells.length; r++)
            {
                String line = new String(this.cells[r]);
                if (this.outside[r] != null)
                {
                    line = line + " " + this.outside[r];
                }
                result.append(line.replaceAll("\\s+$", "")).append('\n');
            }
            return result.toString();
        }

        private final char[][] cells;

        private final String[] outside;
    }
}
