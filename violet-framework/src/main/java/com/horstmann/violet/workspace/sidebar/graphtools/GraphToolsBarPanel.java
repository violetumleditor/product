/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.sidebar.graphtools;

import java.awt.AWTEvent;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.EventQueue;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;

import com.horstmann.violet.framework.swingextension.DragScrollSupport;
import com.horstmann.violet.framework.theme.ITheme;
import com.horstmann.violet.framework.theme.ThemeManager;

/**
 * Vertical list of tool buttons, with optional headers and grids. A graph tools bar shows several of them (selection tool,
 * diagram tools, common tools), each in its own side bar section.
 */
public class GraphToolsBarPanel extends JPanel
{

    private static final int GRID_COLUMNS = 5;
    private static final int GRID_GAP = 2;
    private static final int HEADER_ALPHA = 170;
    private static final int HEADER_LINE_ALPHA = 45;
    private static final int HEADER_TOP_GAP = 8;
    private static final int HEADER_BOTTOM_GAP = 3;
    private static final int HEADER_SIDE_GAP = 8;
    private static final int HEADER_LINE_GAP = 8;

    public GraphToolsBarPanel(GraphToolsBar graphToolsBar)
    {
        super(new GridBagLayout());
        this.graphToolsBar = graphToolsBar;
        setOpaque(true);
        setBackground(ThemeManager.getInstance().getTheme().getSidebarElementBackgroundColor());
        this.toolListener = new IGraphToolsBarListener()
        {
            @Override
            public void toolSelectionChanged(GraphTool selectedTool)
            {
                for (GraphToolsBarButton aButton : buttons)
                {
                    aButton.setSelected(aButton.getTool().equals(selectedTool));
                }
                refreshCategoryButtons();
            }
        };
        this.graphToolsBar.addListener(this.toolListener);
        setUI(new GraphToolsBarPanelUI());
    }

    /**
     * Stops following the tool selected, for a panel replaced by another one (the tiles of the imported shapes, rebuilt as the
     * user browses them)
     */
    public void dispose()
    {
        this.graphToolsBar.removeListener(this.toolListener);
    }

    /**
     * Keeps the custom UI, and takes the colors of the new theme, when the look and feel changes
     */
    @Override
    public void updateUI()
    {
        if (getUI() instanceof GraphToolsBarPanelUI)
        {
            setUI(new GraphToolsBarPanelUI());
            return;
        }
        super.updateUI();
    }

    /**
     * Adds a small title above a group of tools, if this group isn't empty
     *
     * @param title
     * @param tools of the group
     */
    public void addHeader(String title, List<GraphTool> tools)
    {
        if (title == null || tools.isEmpty())
        {
            return;
        }
        addRow(new HeaderLabel(title));
    }

    /**
     * Adds one row (icon and label) per tool
     *
     * @param tools
     */
    public void addTools(List<GraphTool> tools)
    {
        for (GraphTool aTool : tools)
        {
            addRow(createButton(aTool));
        }
    }

    /**
     * Adds tools as a grid of icons with a short label below each one, on as many rows as needed
     *
     * @param tools
     * @param shortLabels one per tool; the full label stays in the tool tip
     */
    public void addToolGrid(List<GraphTool> tools, List<String> shortLabels)
    {
        addToolGrid(tools, shortLabels, List.of());
    }

    /**
     * Adds tools then action buttons as a grid of icons with a short label below each one, on as many rows as needed
     *
     * @param tools
     * @param shortLabels one per tool; the full label stays in the tool tip
     * @param actions after the tools, their short label already set
     */
    public void addToolGrid(List<GraphTool> tools, List<String> shortLabels, List<GraphToolsBarActionButton> actions)
    {
        if (tools.isEmpty() && actions.isEmpty())
        {
            return;
        }
        JPanel grid = new JPanel(new GridLayout(0, GRID_COLUMNS, GRID_GAP, GRID_GAP));
        grid.setOpaque(false);
        for (int i = 0; i < tools.size(); i++)
        {
            GraphToolsBarButton button = createButton(tools.get(i));
            button.setText(shortLabels.get(i));
            button.setTextBelowIcon();
            grid.add(button);
        }
        for (GraphToolsBarActionButton anAction : actions)
        {
            anAction.setTextBelowIcon();
            grid.add(anAction);
        }
        addRow(grid);
    }

    /**
     * Adds one icon per tool, without text: the label stays in the tool tip. For the narrow column shown when the side bar is
     * reduced.
     *
     * @param tools
     */
    public void addIconTools(List<GraphTool> tools)
    {
        for (GraphTool aTool : tools)
        {
            GraphToolsBarButton button = createButton(aTool);
            button.setTextVisible(false);
            button.setPreferredSize(ICON_BUTTON_SIZE);
            addRow(button);
        }
    }

    /**
     * Adds action buttons as icons only, like {@link #addIconTools(List)}
     *
     * @param actions
     */
    public void addIconActions(List<GraphToolsBarActionButton> actions)
    {
        for (GraphToolsBarActionButton anAction : actions)
        {
            anAction.setTextVisible(false);
            anAction.setPreferredSize(ICON_BUTTON_SIZE);
            addRow(anAction);
        }
    }

    /**
     * Adds a group of tools under a small title, like the groups of the common tools: a grid of icons with the tool name below
     * each one, denser than one row per tool when the diagram has many kinds of elements
     *
     * @param title
     * @param tools of the group
     */
    public void addCategory(String title, List<GraphTool> tools)
    {
        if (tools.isEmpty())
        {
            return;
        }
        addHeader(title, tools);
        addRow(createTileGrid(tools));
    }

    /**
     * Adds tools as a grid of icons with the tool name below each one
     *
     * @param tools
     */
    public void addTiles(List<GraphTool> tools)
    {
        if (tools.isEmpty())
        {
            return;
        }
        if (this.tileGrid == null)
        {
            this.tileGrid = createTileGrid(tools);
            addRow(this.tileGrid);
            return;
        }
        for (GraphTool aTool : tools)
        {
            this.tileGrid.add(createTile(aTool));
        }
        revalidate();
    }

    /**
     * Adds a tile running an action after the tiles of the tools (the "+" of the custom library section), as large as them
     *
     * @param tile the button
     * @param label shown below its icon
     */
    void addActionTile(GraphToolsBarActionButton tile, String label)
    {
        tile.setText(getWrappedLabel(label));
        tile.setTextBelowIcon();
        if (this.tileGrid == null)
        {
            this.tileGrid = createTileGrid(List.of());
            addRow(this.tileGrid);
        }
        this.tileGrid.add(tile);
        revalidate();
    }

    private JPanel createTileGrid(List<GraphTool> tools)
    {
        JPanel grid = new JPanel(new TileGridLayout(TILE_COLUMNS, GRID_GAP));
        grid.setOpaque(false);
        for (GraphTool aTool : tools)
        {
            grid.add(createTile(aTool));
        }
        return grid;
    }

    private GraphToolsBarButton createTile(GraphTool tool)
    {
        GraphToolsBarButton button = createButton(tool);
        button.setText(getWrappedLabel(tool.getLabel()));
        button.setToolTipText(tool.getDescription());
        button.setTextBelowIcon();
        return button;
    }

    /**
     * @return the label centered, on several lines if it is longer than a tile
     */
    private String getWrappedLabel(String label)
    {
        String text = label == null ? "" : label.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        return "<html><div style='text-align:center;width:" + TILE_LABEL_WIDTH + "px'>" + text + "</div></html>";
    }

    /**
     * Shows only the tools whose name or description contains a text, whatever the case and the accents
     *
     * @param text typed by the user, empty to show all the tools
     * @return the number of tools shown
     */
    public int setFilter(String text)
    {
        String filter = normalize(text);
        int count = 0;
        for (GraphToolsBarButton aButton : this.buttons)
        {
            boolean isMatching = normalize(aButton.getTool().getLabel()).contains(filter)
                    || normalize(aButton.getTool().getDescription()).contains(filter);
            aButton.setVisible(isMatching);
            if (isMatching)
            {
                count++;
            }
        }
        revalidate();
        repaint();
        return count;
    }

    private String normalize(String text)
    {
        if (text == null)
        {
            return "";
        }
        String withoutAccents = Normalizer.normalize(text.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return withoutAccents.toLowerCase();
    }

    /**
     * Adds one button for a whole group of tools, for the narrow column shown when the side bar is reduced and the diagram has
     * too many tools for it. It shows the icon of the tool of the group used last, and opens the tools of the group, with their
     * names, beside it.
     *
     * @param category
     */
    public void addCategoryButton(GraphToolCategory category)
    {
        if (category.getTools().isEmpty())
        {
            return;
        }
        CategoryButton button = new CategoryButton(category);
        this.categoryButtons.add(button);
        addRow(button);
    }

    private void refreshCategoryButtons()
    {
        for (CategoryButton aButton : this.categoryButtons)
        {
            aButton.refresh();
        }
    }

    private void showCategoryPopup(final CategoryButton button)
    {
        GraphToolCategory category = button.getCategory();
        final JPopupMenu popup = new JPopupMenu();
        popup.setLayout(new BorderLayout());
        JLabel title = new JLabel(category.getName());
        title.setFont(title.getFont().deriveFont(Font.BOLD));
        title.setBorder(new EmptyBorder(POPUP_GAP, POPUP_GAP, POPUP_GAP, POPUP_GAP));
        int columns = Math.min(category.getTools().size(), POPUP_COLUMNS);
        JPanel grid = new JPanel(new GridLayout(0, columns, GRID_GAP, GRID_GAP));
        grid.setOpaque(false);
        for (final GraphTool aTool : category.getTools())
        {
            JButton choice = new JButton(getWrappedLabel(aTool.getLabel()), aTool.getIcon());
            choice.setToolTipText(aTool.getDescription());
            choice.getAccessibleContext().setAccessibleName(aTool.getLabel());
            choice.putClientProperty("JButton.buttonType", "toolBarButton");
            choice.setFocusable(false);
            choice.setVerticalTextPosition(SwingConstants.BOTTOM);
            choice.setHorizontalTextPosition(SwingConstants.CENTER);
            choice.setFont(choice.getFont().deriveFont(choice.getFont().getSize2D() - 1));
            choice.setMargin(new Insets(4, 2, 4, 2));
            choice.addActionListener(e -> {
                popup.setVisible(false);
                this.graphToolsBar.setSelectedTool(aTool);
            });
            grid.add(choice);
        }
        popup.add(title, BorderLayout.NORTH);
        popup.add(grid, BorderLayout.CENTER);
        popup.addPopupMenuListener(new PopupMenuListener()
        {
            @Override
            public void popupMenuWillBecomeVisible(PopupMenuEvent e)
            {
            }

            @Override
            public void popupMenuWillBecomeInvisible(PopupMenuEvent e)
            {
                button.rememberClosingPress();
                // The click which opened the choice selected the button, whatever the tool
                SwingUtilities.invokeLater(GraphToolsBarPanel.this::refreshCategoryButtons);
            }

            @Override
            public void popupMenuCanceled(PopupMenuEvent e)
            {
            }
        });
        popup.show(button, button.getWidth() + POPUP_GAP, 0);
    }

    /**
     * Adds a thin horizontal line between two groups of tools
     */
    public void addSeparatorLine()
    {
        addRow(new SeparatorLine());
    }

    /**
     * @return all buttons of this panel
     */
    public List<GraphToolsBarButton> getButtons()
    {
        return this.buttons;
    }

    private void addRow(Component c)
    {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = this.rowCount++;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.FIRST_LINE_START;
        add(c, gbc);
        revalidate();
    }

    private GraphToolsBarButton createButton(final GraphTool tool)
    {
        final GraphToolsBarButton button = new GraphToolsBarButton(tool);
        button.setSelected(tool.equals(this.graphToolsBar.getSelectedTool()));
        button.addMouseListener(new MouseAdapter()
        {
            @Override
            public void mousePressed(MouseEvent event)
            {
                stopLongPress();
                if (tileMenu != null && (event.isPopupTrigger() || SwingUtilities.isRightMouseButton(event)))
                {
                    // The menu of the tile, not the tool
                    isPressCancelled = true;
                    tileMenu.show(tool, button, event.getX(), event.getY());
                    return;
                }
                toolBeforePress = graphToolsBar.getSelectedTool();
                isPressCancelled = false;
                graphToolsBar.setSelectedTool(tool);
                graphToolsBar.notifyMouseEvent(tool, event);
                if (tileMenu != null && isTileMenuOnLongPress && SwingUtilities.isLeftMouseButton(event))
                {
                    startLongPress(button, tool, event);
                }
            }

            @Override
            public void mouseReleased(MouseEvent event)
            {
                stopLongPress();
                if (isPressCancelled)
                {
                    return;
                }
                graphToolsBar.notifyMouseEvent(tool, event);
            }
        });
        button.addMouseMotionListener(new MouseAdapter()
        {
            @Override
            public void mouseDragged(MouseEvent event)
            {
                if (longPressEvent != null && longPressEvent.getPoint().distance(event.getPoint()) > LONG_PRESS_SLOP)
                {
                    stopLongPress();
                }
                if (isPressCancelled)
                {
                    return;
                }
                DragScrollSupport scrollSupport = getDragScrollSupport(button);
                if (scrollSupport != null && scrollSupport.isScrollGesture())
                {
                    cancelPress(button, tool, event);
                    return;
                }
                if (scrollSupport != null && !scrollSupport.isDragLeftToComponents())
                {
                    return; // still a tap or a scroll: not yet a drag toward the diagram
                }
                graphToolsBar.notifyMouseEvent(tool, event);
            }
        });
        this.buttons.add(button);
        return button;
    }

    /**
     * @return what tells whether the finger drags the side bar to scroll it or drags the tool toward the diagram, null if the
     *         side bar can't be scrolled this way
     */
    private DragScrollSupport getDragScrollSupport(Component button)
    {
        JScrollPane scrollPane = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, button);
        if (scrollPane == null)
        {
            return null;
        }
        Object support = scrollPane.getClientProperty(DragScrollSupport.CLIENT_PROPERTY);
        return support instanceof DragScrollSupport ? (DragScrollSupport) support : null;
    }

    /**
     * Undoes what the press started once the gesture turns out to be a scroll: ends the drag toward the diagram in the side bar,
     * which removes the node it prepared, and selects the former tool again
     */
    /**
     * @param tileMenu shows the menu of a tile on a right click, null for none
     * @param isOnLongPress true to show it on a long press too (touch screens, where there is no right click)
     */
    public void setTileMenu(TileMenu tileMenu, boolean isOnLongPress)
    {
        this.tileMenu = tileMenu;
        this.isTileMenuOnLongPress = isOnLongPress;
    }

    /**
     * Shows the menu of a tile
     */
    public interface TileMenu
    {
        /**
         * @param tool the tool of the tile
         * @param tile the tile
         * @param x where to show it, in the tile
         * @param y where to show it, in the tile
         */
        void show(GraphTool tool, Component tile, int x, int y);
    }

    /**
     * Shows the menu of the tile if the press lasts without moving: the press given to the tool is then cancelled
     */
    private void startLongPress(Component button, GraphTool tool, MouseEvent press)
    {
        this.longPressEvent = press;
        this.longPressTimer = new javax.swing.Timer(LONG_PRESS_DELAY, e -> {
            MouseEvent event = this.longPressEvent;
            stopLongPress();
            if (event == null || this.isPressCancelled || this.tileMenu == null)
            {
                return;
            }
            cancelPress(button, tool, event);
            this.tileMenu.show(tool, button, event.getX(), event.getY());
        });
        this.longPressTimer.setRepeats(false);
        this.longPressTimer.start();
    }

    private void stopLongPress()
    {
        if (this.longPressTimer != null)
        {
            this.longPressTimer.stop();
            this.longPressTimer = null;
        }
        this.longPressEvent = null;
    }

    private void cancelPress(Component button, GraphTool tool, MouseEvent event)
    {
        this.isPressCancelled = true;
        MouseEvent release = new MouseEvent(button, MouseEvent.MOUSE_RELEASED, event.getWhen(), event.getModifiersEx(), event.getX(),
                event.getY(), 1, false, MouseEvent.BUTTON1);
        this.graphToolsBar.notifyMouseEvent(tool, release);
        if (this.toolBeforePress != null)
        {
            this.graphToolsBar.setSelectedTool(this.toolBeforePress);
        }
    }

    /**
     * Title of a group of tools, smaller and lighter than the tools, followed by a thin line up to the right edge
     */
    private static class HeaderLabel extends JLabel
    {
        HeaderLabel(String text)
        {
            super(text);
            setBorder(new EmptyBorder(HEADER_TOP_GAP, HEADER_SIDE_GAP, HEADER_BOTTOM_GAP, HEADER_SIDE_GAP));
            updateHeaderFont();
        }

        @Override
        public void updateUI()
        {
            super.updateUI();
            updateHeaderFont();
        }

        private void updateHeaderFont()
        {
            ITheme theme = ThemeManager.getInstance().getTheme();
            if (theme != null && theme.getToggleButtonFont() != null)
            {
                Font font = theme.getToggleButtonFont();
                setFont(font.deriveFont(Font.PLAIN, font.getSize2D() - 1f));
            }
        }

        @Override
        public Color getForeground()
        {
            ITheme theme = ThemeManager.getInstance().getTheme();
            return theme != null ? theme.getContrastColor(HEADER_ALPHA) : super.getForeground();
        }

        @Override
        protected void paintComponent(Graphics g)
        {
            super.paintComponent(g);
            ITheme theme = ThemeManager.getInstance().getTheme();
            if (theme == null)
            {
                return;
            }
            Insets insets = getInsets();
            FontMetrics metrics = g.getFontMetrics(getFont());
            int lineStart = insets.left + metrics.stringWidth(getText()) + HEADER_LINE_GAP;
            int lineEnd = getWidth() - insets.right;
            if (lineStart >= lineEnd)
            {
                return;
            }
            int textTop = insets.top + (getHeight() - insets.top - insets.bottom - metrics.getHeight()) / 2;
            int lineY = textTop + metrics.getAscent() - metrics.getAscent() * 2 / 5;
            g.setColor(theme.getContrastColor(HEADER_LINE_ALPHA));
            g.drawLine(lineStart, lineY, lineEnd, lineY);
        }
    }

    /**
     * Button of a group of tools in the reduced side bar, marked by a small corner as it opens a choice
     */
    private class CategoryButton extends GraphToolsBarButton
    {
        CategoryButton(GraphToolCategory category)
        {
            super(category.getTools().get(0));
            this.category = category;
            this.shownTool = category.getTools().get(0);
            setTextVisible(false);
            setPreferredSize(ICON_BUTTON_SIZE);
            setToolTipText(category.getName());
            addMouseListener(new MouseAdapter()
            {
                @Override
                public void mousePressed(MouseEvent e)
                {
                    // The choice closes on this press before the button gets it: the click that follows must not open it again
                    CategoryButton.this.isClickClosingChoice = e.getWhen() == CategoryButton.this.choiceClosingPressTime;
                    CategoryButton.this.isDraggingTool = false;
                    CategoryButton.this.isDragCancelled = false;
                }

                @Override
                public void mouseReleased(MouseEvent e)
                {
                    if (CategoryButton.this.isDraggingTool)
                    {
                        graphToolsBar.notifyMouseEvent(CategoryButton.this.shownTool, e);
                    }
                }

                @Override
                public void mouseClicked(MouseEvent e)
                {
                    if (!CategoryButton.this.isClickClosingChoice && !CategoryButton.this.isDraggingTool)
                    {
                        showCategoryPopup(CategoryButton.this);
                    }
                }
            });
            addMouseMotionListener(new MouseAdapter()
            {
                @Override
                public void mouseDragged(MouseEvent e)
                {
                    dragShownTool(e);
                }
            });
            refresh();
        }

        /**
         * Drags the tool shown by the button toward the diagram, like a tool button of the open side bar. The press is sent only
         * once the gesture turns out to be such a drag, so that a click which opens the choice leaves the selected tool as it is.
         */
        private void dragShownTool(MouseEvent event)
        {
            if (this.isDragCancelled)
            {
                return;
            }
            if (!this.isDraggingTool)
            {
                DragScrollSupport scrollSupport = getDragScrollSupport(this);
                if (scrollSupport != null && scrollSupport.isScrollGesture())
                {
                    this.isDragCancelled = true;
                    return;
                }
                if (scrollSupport != null && !scrollSupport.isDragLeftToComponents())
                {
                    return; // still a tap or a scroll: not yet a drag toward the diagram
                }
                this.isDraggingTool = true;
                graphToolsBar.setSelectedTool(this.shownTool);
                MouseEvent press = new MouseEvent(this, MouseEvent.MOUSE_PRESSED, event.getWhen(), event.getModifiersEx(),
                        event.getX(), event.getY(), 1, false, MouseEvent.BUTTON1);
                graphToolsBar.notifyMouseEvent(this.shownTool, press);
            }
            graphToolsBar.notifyMouseEvent(this.shownTool, event);
        }

        /**
         * Remembers the time of the press that closes the choice, if it is made on this button
         */
        void rememberClosingPress()
        {
            AWTEvent event = EventQueue.getCurrentEvent();
            if (event instanceof MouseEvent && event.getID() == MouseEvent.MOUSE_PRESSED)
            {
                MouseEvent mouseEvent = (MouseEvent) event;
                if (SwingUtilities.isDescendingFrom(mouseEvent.getComponent(), this))
                {
                    this.choiceClosingPressTime = mouseEvent.getWhen();
                }
            }
        }

        GraphToolCategory getCategory()
        {
            return this.category;
        }

        /**
         * Selected while the selected tool is one of the group, whose icon it then takes
         */
        void refresh()
        {
            GraphTool selectedTool = graphToolsBar.getSelectedTool();
            boolean isSelected = selectedTool != null && this.category.getTools().contains(selectedTool);
            if (isSelected)
            {
                this.shownTool = selectedTool;
                setIcon(selectedTool.getIcon());
            }
            setSelected(isSelected);
        }

        @Override
        public void paint(Graphics g)
        {
            super.paint(g);
            ITheme theme = ThemeManager.getInstance().getTheme();
            if (theme == null)
            {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(theme.getToggleButtonSelectedBorderColor());
            int right = getWidth() - CORNER_MARK_GAP;
            int bottom = getHeight() - CORNER_MARK_GAP;
            g2.fillPolygon(new int[] { right, right, right - CORNER_MARK_SIZE }, new int[] { bottom - CORNER_MARK_SIZE, bottom,
                    bottom }, 3);
            g2.dispose();
        }

        /** Time of the last press on this button which closed its choice */
        private long choiceClosingPressTime = -1;
        /** Whether the current click closed the choice, so must not open it again */
        private boolean isClickClosingChoice = false;
        /** Whether the current gesture drags the shown tool toward the diagram */
        private boolean isDraggingTool = false;
        /** Whether the current gesture turned out to scroll the side bar */
        private boolean isDragCancelled = false;
        private final GraphToolCategory category;
        /** Tool whose icon the button shows: the one of the group used last, else the first one */
        private GraphTool shownTool;
    }

    /**
     * Line between two groups of icons, in the color of the group headers
     */
    private static class SeparatorLine extends JComponent
    {
        @Override
        public Dimension getPreferredSize()
        {
            return new Dimension(ICON_BUTTON_SIZE.width, SEPARATOR_HEIGHT);
        }

        @Override
        protected void paintComponent(Graphics g)
        {
            ITheme theme = ThemeManager.getInstance().getTheme();
            if (theme == null)
            {
                return;
            }
            g.setColor(theme.getContrastColor(HEADER_LINE_ALPHA));
            int y = getHeight() / 2;
            g.drawLine(SEPARATOR_SIDE_GAP, y, getWidth() - 1 - SEPARATOR_SIDE_GAP, y);
        }
    }

    private static final Dimension ICON_BUTTON_SIZE = new Dimension(40, 36);
    private static final int SEPARATOR_HEIGHT = 9;
    private static final int SEPARATOR_SIDE_GAP = 6;
    /** Tiles per row in a group of tools */
    private static final int TILE_COLUMNS = 3;
    /** Duration of a press showing the menu of a tile, in milliseconds */
    private static final int LONG_PRESS_DELAY = 600;
    /** Distance the finger may move during a long press, in pixels */
    private static final int LONG_PRESS_SLOP = 8;
    private TileMenu tileMenu;
    private boolean isTileMenuOnLongPress;
    private javax.swing.Timer longPressTimer;
    private MouseEvent longPressEvent;
    /** Width of a tile label, in pixels: a longer name goes on several lines */
    private static final int TILE_LABEL_WIDTH = 60;
    /** Tools per row in the choice opened by the button of a group: it stays narrower than a phone screen */
    private static final int POPUP_COLUMNS = 4;
    private static final int POPUP_GAP = 6;
    private static final int CORNER_MARK_SIZE = 6;
    private static final int CORNER_MARK_GAP = 3;

    private final GraphToolsBar graphToolsBar;
    private final IGraphToolsBarListener toolListener;
    private final List<GraphToolsBarButton> buttons = new ArrayList<GraphToolsBarButton>();
    private final List<CategoryButton> categoryButtons = new ArrayList<CategoryButton>();
    /** Grid filled by addTiles(), null until its first call */
    private JPanel tileGrid;
    private int rowCount = 0;
    /** Tool selected before the current press on a button, selected again if the gesture scrolls the side bar */
    private GraphTool toolBeforePress;
    /** True once the current gesture turned out to be a scroll: the button ignores its last events */
    private boolean isPressCancelled = false;

}
