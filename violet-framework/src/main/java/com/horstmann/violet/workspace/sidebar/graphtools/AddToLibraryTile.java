package com.horstmann.violet.workspace.sidebar.graphtools;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;

import com.horstmann.violet.framework.swingextension.ShapeIcon;
import com.horstmann.violet.framework.theme.ThemeManager;

/**
 * The last tile of the custom library section (user's choice among proposals, 2026-12-08: a tile, as large as the shapes', so
 * easy to tap, rather than a link): a "+" in a dashed frame, read as "add a shape here". A tap adds the selection of the diagram
 * to the library, or lets the user pick an element (AddToLibraryBehavior). The number of selected elements shows in a badge;
 * while picking, the tile is tinted teal, the color of the highlight on the diagram, and reads "Cancel".
 */
class AddToLibraryTile extends GraphToolsBarActionButton
{
    /** Teal of the elements highlighted while picking (AddToLibraryBehavior) */
    private static final Color PICK_COLOR = new Color(0, 153, 128);

    private static final int ARC = 10;

    /**
     * @param action run by a tap
     */
    AddToLibraryTile(Runnable action)
    {
        super(new ShapeIcon(createPlusIcon(), 20), action);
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
            int w = getWidth() - 3;
            int h = getHeight() - 3;
            if (this.isPicking)
            {
                g2.setColor(new Color(PICK_COLOR.getRed(), PICK_COLOR.getGreen(), PICK_COLOR.getBlue(), 40));
                g2.fillRoundRect(1, 1, w, h, ARC, ARC);
                g2.setColor(PICK_COLOR);
                g2.setStroke(new BasicStroke(1.5f));
            }
            else
            {
                g2.setColor(ThemeManager.getInstance().getTheme().getContrastColor(90));
                g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10f, new float[] { 4f, 3f }, 0f));
            }
            g2.drawRoundRect(1, 1, w, h, ARC, ARC);
        }
        finally
        {
            g2.dispose();
        }
    }

    @Override
    protected void paintChildren(Graphics g)
    {
        super.paintChildren(g);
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
            int x = getWidth() - width - 4;
            int y = 4;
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

    private static Path2D createPlusIcon()
    {
        Path2D path = new Path2D.Double();
        path.moveTo(12, 5);
        path.lineTo(12, 19);
        path.moveTo(5, 12);
        path.lineTo(19, 12);
        return path;
    }

    private final Runnable action;
    private int selectedCount;
    private boolean isPicking;
}
