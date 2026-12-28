package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/**
 * A view of the building in its panel: its name with its buttons, what can be chosen about it, its picture, and the plans of the
 * building beside this one, each in front of its own storey
 */
final class PictureCard extends PanelComponent
{
    /**
     * A line beside the picture
     *
     * @param plan the one it shows; null for a place where a level can be added
     */
    record Row(PanelButton button, PlanSheet plan)
    {
    }

    PictureCard(BuildingPicture picture)
    {
        this.picture = picture;
    }

    /**
     * @param newTitle its name
     * @param newDetail a few words beside it, may be empty
     * @param newTools small buttons at the right of its name
     * @param newChoices buttons side by side below its name, the first ones joined as a switch
     * @param newRows the plans beside the picture, from the top to the bottom
     */
    void setContent(String newTitle, String newDetail, List<PanelButton> newTools, List<PanelButton> newChoices, List<Row> newRows)
    {
        this.title = newTitle;
        this.detail = newDetail;
        this.tools = new ArrayList<PanelButton>(newTools);
        this.choices = new ArrayList<PanelButton>(newChoices);
        this.rows = new ArrayList<Row>(newRows);
        removeAll();
        this.tools.forEach(this::add);
        this.choices.forEach(this::add);
        this.rows.forEach(aRow -> add(aRow.button()));
        add(this.picture);
    }

    BuildingPicture getPicture()
    {
        return this.picture;
    }

    String getTitle()
    {
        return this.title;
    }

    List<Row> getRows()
    {
        return this.rows;
    }

    private int getTop()
    {
        return HEADER_HEIGHT + (this.choices.isEmpty() ? 0 : PanelButton.BUTTON_HEIGHT + GAP);
    }

    private int getRowsHeight()
    {
        int height = 0;
        for (Row aRow : this.rows)
        {
            height += aRow.button().getPreferredSize().height + ROW_GAP;
        }
        return height;
    }

    /**
     * @return the least height it needs
     */
    int getMinHeight()
    {
        return getTop() + Math.max(PICTURE_MIN_HEIGHT, getRowsHeight()) + PADDING;
    }

    /**
     * @return the height its picture fills well
     */
    int getBestHeight(int width)
    {
        int pictureWidth = width - 2 * PADDING - getRowsWidth(width);
        return Math.max(getMinHeight(), getTop() + pictureWidth * (this.rows.isEmpty() ? 8 : 14) / 10 + PADDING);
    }

    private int getRowsWidth(int width)
    {
        return this.rows.isEmpty() ? 0 : Math.max(ROWS_MIN_WIDTH, Math.min(ROWS_MAX_WIDTH, width * 2 / 5));
    }

    @Override
    public void doLayout()
    {
        int right = getWidth() - PADDING / 2;
        for (int i = this.tools.size() - 1; i >= 0; i--)
        {
            Dimension size = this.tools.get(i).getPreferredSize();
            right -= size.width;
            this.tools.get(i).setBounds(right, (HEADER_HEIGHT - size.height) / 2, size.width, size.height);
        }
        int x = PADDING;
        int wanted = this.choices.stream().mapToInt(aChoice -> aChoice.getPreferredSize().width).sum();
        double share = Math.min(1, (getWidth() - 2.0 * PADDING) / Math.max(1, wanted));
        for (PanelButton aChoice : this.choices)
        {
            Dimension size = aChoice.getPreferredSize();
            size.width = (int) (size.width * share);
            aChoice.setBounds(x, HEADER_HEIGHT, size.width, size.height);
            x += size.width + (aChoice.getLook() == PanelButton.Look.SWITCH ? -1 : GAP);
        }
        int top = getTop();
        int height = Math.max(1, getHeight() - top - PADDING);
        int rowsWidth = getRowsWidth(getWidth());
        this.picture.setBounds(PADDING, top, Math.max(1, getWidth() - 2 * PADDING - (rowsWidth == 0 ? 0 : rowsWidth + GAP)), height);
        if (!this.rows.isEmpty())
        {
            PlanCache.run(() -> layRows(getWidth() - PADDING - rowsWidth, top, rowsWidth, height));
        }
    }

    /**
     * Puts each plan in front of its storey in the picture, as near as the others allow
     */
    private void layRows(int x, int top, int width, int height)
    {
        int count = this.rows.size();
        int[] ys = new int[count];
        int free = 0; // the first place not taken yet
        for (int i = 0; i < count; i++)
        {
            Row row = this.rows.get(i);
            int rowHeight = row.button().getPreferredSize().height;
            double middle = row.plan() == null ? Double.NaN : this.picture.getStoreyMiddle(row.plan());
            if (Double.isNaN(middle) && i + 1 < count && i == 0 && this.rows.get(1).plan() != null)
            {
                // Right above the roofs
                Row next = this.rows.get(1);
                middle = this.picture.getStoreyMiddle(next.plan()) - (next.button().getPreferredSize().height + rowHeight) / 2.0 - ROW_GAP;
            }
            ys[i] = Double.isNaN(middle) ? free : Math.max(free, (int) Math.round(middle - rowHeight / 2.0));
            free = ys[i] + rowHeight + ROW_GAP;
        }
        int limit = height + ROW_GAP;
        for (int i = count - 1; i >= 0; i--)
        {
            int rowHeight = this.rows.get(i).button().getPreferredSize().height;
            ys[i] = Math.min(ys[i], limit - rowHeight - ROW_GAP);
            limit = ys[i];
            this.rows.get(i).button().setBounds(x, top + ys[i], width, rowHeight);
        }
    }

    @Override
    protected void paintComponent(Graphics g)
    {
        Graphics2D g2 = createGraphics(g);
        paintCard(g2);
        Color color = getTextColor();
        g2.setFont(getTextFont(true, 13f));
        FontMetrics metrics = g2.getFontMetrics();
        int baseline = (HEADER_HEIGHT + metrics.getAscent() - metrics.getDescent()) / 2;
        g2.setColor(color);
        g2.drawString(this.title, PADDING + 2, baseline);
        int x = PADDING + 2 + metrics.stringWidth(this.title) + 8;
        g2.setFont(getTextFont(false, 11f));
        int right = this.tools.isEmpty() ? getWidth() : this.tools.get(0).getX();
        if (x + g2.getFontMetrics().stringWidth(this.detail) < right)
        {
            g2.setColor(getSoftTextColor());
            g2.drawString(this.detail, x, baseline);
        }
        g2.dispose();
    }

    private final BuildingPicture picture;

    private String title = "";

    private String detail = "";

    private List<PanelButton> tools = new ArrayList<PanelButton>();

    private List<PanelButton> choices = new ArrayList<PanelButton>();

    private List<Row> rows = new ArrayList<Row>();

    private static final int PADDING = 8;

    private static final int GAP = 6;

    private static final int ROW_GAP = 3;

    private static final int PICTURE_MIN_HEIGHT = 130;

    private static final int ROWS_MIN_WIDTH = 108;

    private static final int ROWS_MAX_WIDTH = 170;
}
