/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.sidebar.graphtools;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;

import javax.swing.Icon;
import javax.swing.UIManager;

import com.horstmann.violet.framework.theme.ThemeManager;

/**
 * The last tile of the custom library section (user's choices among proposals, 2026-12-08: a tile, as large as the shapes', so
 * easy to tap, rather than a link; then, among six drawings, "1": an empty place): a small "+" in a dashed circle, in a very pale
 * dashed frame, grey, the circle and the "+" in the accent color while hovered. A tap adds the selection of the diagram to the library, or lets the
 * user pick an element (AddToShapeLibraryBehavior); what it does is told by its tool tip. The number of selected elements shows in a
 * badge; while picking, the tile is tinted teal, the color of the highlight on the diagram, and shows a "×" (a tap gives up).
 */
class AddToLibraryTile extends GraphToolsBarActionButton
{
    /** Teal of the elements highlighted while picking (AddToShapeLibraryBehavior) */
    private static final Color PICK_COLOR = new Color(0, 153, 128);

    private static final int ARC = 10;

    /** Half the length of the arms of the "+", in pixels */
    private static final double PLUS_HALF = 5.5;

    /** Diameter of the dashed circle around the "+" */
    private static final double RING_DIAMETER = 28;

    /** Size of a tool icon (GraphTool), so that the tile is as high as a tile with an icon and one line of label */
    private static final int ICON_SIZE = 20;

    /**
     * @param action run by a tap
     */
    AddToLibraryTile(Runnable action)
    {
        super(new EmptyIcon(), action);
        this.action = action;
        setEnabled(true);
    }

    /**
     * Runs its action as a tap does (tests: a tap needs the tile on the screen)
     */
    void tap()
    {
        this.action.run();
    }

    /**
     * @param selectedCount shown in a badge when not 0
     * @param isPicking true while the diagram waits for the click on the element to add
     */
    void setState(int selectedCount, boolean isPicking)
    {
        this.selectedCount = selectedCount;
        this.isPicking = isPicking;
        repaint();
    }

    /**
     * @return true while it shows that the diagram waits for the element to add (tests)
     */
    boolean isPicking()
    {
        return this.isPicking;
    }

    /**
     * @return the number shown in the badge, 0 for none (tests)
     */
    int getShownCount()
    {
        return this.isPicking ? 0 : this.selectedCount;
    }

    @Override
    protected void paintComponent(Graphics g)
    {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try
        {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            int w = getWidth() - 3;
            int h = getHeight() - 3;
            Color glyphColor;
            if (this.isPicking)
            {
                g2.setColor(new Color(PICK_COLOR.getRed(), PICK_COLOR.getGreen(), PICK_COLOR.getBlue(), 36));
                g2.fillRoundRect(1, 1, w, h, ARC, ARC);
                g2.setColor(PICK_COLOR);
                g2.setStroke(new BasicStroke(1.5f));
                glyphColor = PICK_COLOR;
            }
            else
            {
                g2.setColor(ThemeManager.getInstance().getTheme().getContrastColor(isRollover() ? 90 : 60));
                g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10f, new float[] { 4f, 3f }, 0f));
                Color accent = UIManager.getColor("Component.focusColor");
                glyphColor = isRollover() && accent != null ? accent : ThemeManager.getInstance().getTheme().getContrastColor(120);
            }
            g2.drawRoundRect(1, 1, w, h, ARC, ARC);
            drawGlyph(g2, glyphColor);
        }
        finally
        {
            g2.dispose();
        }
    }

    /**
     * Draws the dashed circle and the "+", or the "×" while picking, in the middle of the tile
     */
    private void drawGlyph(Graphics2D g2, Color color)
    {
        double cx = getWidth() / 2.0;
        double cy = getHeight() / 2.0;
        g2.setColor(color);
        double r = RING_DIAMETER / 2;
        g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10f, new float[] { 3f, 2.5f }, 0f));
        g2.draw(new Ellipse2D.Double(cx - r, cy - r, RING_DIAMETER, RING_DIAMETER));
        g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (this.isPicking)
        {
            double d = PLUS_HALF * 0.75;
            g2.draw(new Line2D.Double(cx - d, cy - d, cx + d, cy + d));
            g2.draw(new Line2D.Double(cx - d, cy + d, cx + d, cy - d));
            return;
        }
        g2.draw(new Line2D.Double(cx, cy - PLUS_HALF, cx, cy + PLUS_HALF));
        g2.draw(new Line2D.Double(cx - PLUS_HALF, cy, cx + PLUS_HALF, cy));
    }

    @Override
    protected void paintChildren(Graphics g)
    {
        // The labels hold nothing visible: they only give the tile the height of the others
        int count = getShownCount();
        if (count <= 0)
        {
            return;
        }
        // The number of elements a tap adds, at the top right corner
        Graphics2D g2 = (Graphics2D) g.create();
        try
        {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setFont(getFont().deriveFont(Font.BOLD, 10f));
            FontMetrics metrics = g2.getFontMetrics();
            String text = count > 99 ? "99+" : String.valueOf(count);
            int height = metrics.getHeight() + 2;
            int width = Math.max(height, metrics.stringWidth(text) + 8);
            int x = getWidth() - width - 5;
            int y = 5;
            g2.setColor(PICK_COLOR);
            g2.fillRoundRect(x, y, width, height, height, height);
            g2.setColor(Color.WHITE);
            g2.drawString(text, x + (width - metrics.stringWidth(text)) / 2, y + 1 + metrics.getAscent());
        }
        finally
        {
            g2.dispose();
        }
    }

    /**
     * Takes the room of a tool icon, drawing nothing
     */
    private static class EmptyIcon implements Icon
    {
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y)
        {
        }

        @Override
        public int getIconWidth()
        {
            return ICON_SIZE;
        }

        @Override
        public int getIconHeight()
        {
            return ICON_SIZE;
        }
    }

    private final Runnable action;
    private int selectedCount;
    private boolean isPicking;
}
