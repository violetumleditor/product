package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Arrays;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.ScrollPaneLayout;
import javax.swing.Scrollable;
import javax.swing.border.AbstractBorder;

import com.horstmann.violet.workspace.sidebar.SideBarHandle;

/**
 * The building beside its plan, at the right of the view: its volume and its section, both always there, with its plans in front of
 * their storeys, then its surfaces and heights. A tab hung on its left edge, the one of the side bar, folds and unfolds it; this edge is dragged to change its
 * width. It lies in the right border of the scroll pane of the plan, beside it, so it never hides any of it.
 */
final class BuildingPanel extends PanelComponent
{
    /**
     * @param surfacesCard below the others
     */
    BuildingPanel(SurfacesCard surfacesCard, PictureCard... cards)
    {
        this.surfacesCard = surfacesCard;
        this.cards = List.of(cards);
        this.cards.forEach(this.content::add);
        this.content.add(surfacesCard);
        setOpaque(true);
        this.scrollPane = new JScrollPane(this.content, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        this.scrollPane.setBorder(BorderFactory.createEmptyBorder());
        this.scrollPane.setOpaque(false);
        this.scrollPane.getViewport().setOpaque(false);
        this.scrollPane.getVerticalScrollBar().setUnitIncrement(PanelButton.ROW_HEIGHT / 2);
        add(this.edge);
        add(this.scrollPane);
        this.edge.setToolTipText(PlanDrawing.getString("plan.panel.width.tooltip"));
        // Dragged by its tab too
        WidthDragger dragger = new WidthDragger();
        for (Component aComponent : List.of(this.edge, this.handle))
        {
            aComponent.addMouseListener(dragger);
            aComponent.addMouseMotionListener(dragger);
        }
        updateHandle();
    }

    /**
     * Puts this panel at the right of a plan
     */
    void install(JScrollPane planPane)
    {
        planPane.setLayout(new PlanPaneLayout());
        planPane.add(this, KEY);
        // Over the edge of the plan
        planPane.add(this.handle, HANDLE_KEY, 0);
        planPane.revalidate();
    }

    /**
     * The scroll pane of the plan, with this panel in its right border
     */
    private final class PlanPaneLayout extends ScrollPaneLayout
    {
        @Override
        public void addLayoutComponent(String name, Component component)
        {
            if (!KEY.equals(name) && !HANDLE_KEY.equals(name))
            {
                super.addLayoutComponent(name, component);
            }
        }

        @Override
        public void layoutContainer(Container parent)
        {
            // Its owner sets its own border, empty, once this panel is there
            if (!(((JComponent) parent).getBorder() instanceof RoomAtTheRight))
            {
                ((JComponent) parent).setBorder(new RoomAtTheRight());
            }
            super.layoutContainer(parent);
            int width = getWidthIn(parent.getWidth());
            BuildingPanel.this.setBounds(parent.getWidth() - width, 0, width, parent.getHeight());
            // Beside the scroll bar of the plan, not upon it
            Dimension size = BuildingPanel.this.handle.getPreferredSize();
            Rectangle plan = getViewport().getBounds();
            BuildingPanel.this.handle.setBounds(plan.x + plan.width - size.width, (parent.getHeight() - size.height) / 2, size.width,
                    size.height);
        }
    }

    private final class RoomAtTheRight extends AbstractBorder
    {
        @Override
        public Insets getBorderInsets(Component c, Insets insets)
        {
            insets.set(0, 0, 0, getWidthIn(c.getWidth()));
            return insets;
        }
    }

    /**
     * @return the width this panel takes, leaving some room to the plan
     */
    private int getWidthIn(int wholeWidth)
    {
        return this.isOpen ? Math.max(EDGE_WIDTH, Math.min(this.openWidth, wholeWidth - PLAN_MIN_WIDTH)) : 0;
    }

    boolean isOpen()
    {
        return this.isOpen;
    }

    void setOpen(boolean newValue)
    {
        this.isOpen = newValue;
        updateHandle();
        updateWidth();
    }

    private void updateHandle()
    {
        this.scrollPane.setVisible(this.isOpen);
        this.handle.setSideBarOpen(this.isOpen);
        this.handle.setToolTipText(PlanDrawing.getString(this.isOpen ? "plan.panel.fold.tooltip" : "plan.panel.unfold.tooltip"));
    }

    private void updateWidth()
    {
        if (getParent() != null)
        {
            ((JComponent) getParent()).revalidate();
            getParent().repaint();
        }
    }

    /**
     * What the cards show has changed
     */
    void updateContent()
    {
        this.cards.forEach(PictureCard::invalidate);
        this.content.revalidate();
        this.content.repaint();
    }

    List<PictureCard> getCards()
    {
        return this.cards;
    }

    @Override
    public void doLayout()
    {
        this.edge.setBounds(0, 0, EDGE_WIDTH, getHeight());
        this.scrollPane.setBounds(EDGE_WIDTH, 0, Math.max(0, getWidth() - EDGE_WIDTH), getHeight());
    }

    @Override
    protected void paintComponent(Graphics g)
    {
        g.setColor(getPanelColor());
        g.fillRect(0, 0, getWidth(), getHeight());
    }

    /**
     * All the parts below each other, scrolled when they are too tall
     */
    private final class Content extends PanelComponent implements Scrollable
    {
        /**
         * @return the height they take
         */
        private int place(boolean isPlacing)
        {
            int width = Math.max(1, getWidth() - 2 * MARGIN);
            int available = BuildingPanel.this.getHeight() - MARGIN * (BuildingPanel.this.cards.size() + 2);
            int least = BuildingPanel.this.cards.stream().mapToInt(PictureCard::getMinHeight).sum();
            SurfacesCard surfaces = BuildingPanel.this.surfacesCard;
            surfaces.setRoomAvailable(least + surfaces.getOpenHeight(width) <= available);
            int surfacesHeight = surfaces.getHeightFor(width);
            available -= surfacesHeight;
            int[] heights = BuildingPanel.this.cards.stream().mapToInt(aCard -> aCard.getBestHeight(width)).toArray();
            for (int i = 0; i < heights.length; i++)
            {
                // The first ones give up some height when they are too tall together
                int excess = Arrays.stream(heights).sum() - available;
                heights[i] = Math.max(BuildingPanel.this.cards.get(i).getMinHeight(), heights[i] - Math.max(0, excess));
            }
            // The room left makes the views larger
            int left = available - Arrays.stream(heights).sum();
            for (int i = 0; i < heights.length && left > 0; i++)
            {
                heights[i] += left / heights.length;
            }
            int y = MARGIN;
            for (int i = 0; i < heights.length; i++)
            {
                if (isPlacing)
                {
                    BuildingPanel.this.cards.get(i).setBounds(MARGIN, y, width, heights[i]);
                }
                y += heights[i] + MARGIN;
            }
            if (isPlacing)
            {
                surfaces.setBounds(MARGIN, y, width, surfacesHeight);
            }
            return y + surfacesHeight + MARGIN;
        }

        @Override
        public void doLayout()
        {
            place(true);
        }

        @Override
        public Dimension getPreferredSize()
        {
            return new Dimension(BuildingPanel.this.openWidth - EDGE_WIDTH, place(false));
        }

        @Override
        public Dimension getPreferredScrollableViewportSize()
        {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction)
        {
            return PanelButton.ROW_HEIGHT / 2;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction)
        {
            return visibleRect.height;
        }

        @Override
        public boolean getScrollableTracksViewportWidth()
        {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight()
        {
            return false;
        }
    }

    /**
     * The left edge, dragged to change the width of the panel
     */
    private final class Edge extends PanelComponent
    {
        Edge()
        {
            setCursor(Cursor.getPredefinedCursor(Cursor.W_RESIZE_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g)
        {
            g.setColor(getLineColor());
            g.fillRect(0, 0, 1, getHeight());
        }
    }

    /**
     * Changes the width of the panel, by a drag of its edge or of its tab
     */
    private final class WidthDragger extends MouseAdapter
    {
        @Override
        public void mousePressed(MouseEvent e)
        {
            this.pressX = e.getXOnScreen();
            this.widthAtPress = BuildingPanel.this.getWidth();
            this.isDragging = false;
        }

        @Override
        public void mouseDragged(MouseEvent e)
        {
            int moved = this.pressX - e.getXOnScreen();
            this.isDragging = this.isDragging || Math.abs(moved) > DRAG_PIXELS;
            if (this.isDragging && BuildingPanel.this.isOpen)
            {
                BuildingPanel.this.openWidth = Math.max(MIN_WIDTH, Math.min(MAX_WIDTH, this.widthAtPress + moved));
                updateWidth();
            }
        }

        private int pressX;

        private int widthAtPress;

        private boolean isDragging;
    }

    private final List<PictureCard> cards;

    private final SurfacesCard surfacesCard;

    private final Content content = new Content();

    private final Edge edge = new Edge();

    private final SideBarHandle handle = new SideBarHandle(() -> setOpen(!isOpen()), true);

    private final JScrollPane scrollPane;

    private boolean isOpen = true;

    /** Its width once open, chosen by the user */
    private int openWidth = 350;

    private static final String KEY = "BUILDING_PANEL";

    private static final String HANDLE_KEY = "BUILDING_PANEL_HANDLE";

    private static final int EDGE_WIDTH = 6;

    private static final int MIN_WIDTH = 270;

    private static final int MAX_WIDTH = 700;

    /** Left to the plan in a narrow window */
    private static final int PLAN_MIN_WIDTH = 120;

    private static final int MARGIN = 8;

    private static final int DRAG_PIXELS = 3;
}
