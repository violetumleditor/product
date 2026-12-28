package com.horstmann.violet.product.diagram.floorplan.building;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Area;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * The figures of the building permit below the views of the building, brought up to date while the plan is drawn: the floor surface
 * with how far it is from the one asking for an architect, the ground covered, the heights, then the rooms of the plan shown. Reduced
 * to its first line when it is folded.
 */
final class SurfacesCard extends PanelComponent
{
    /**
     * A line of the list: a room, or a level while the roofs are shown
     */
    private record Entry(String name, double surface, BuildingSurfaces.Room room)
    {
    }

    /**
     * @param onHovered given the place of the room under the mouse, null for none
     * @param onChosen given the label of the room clicked
     * @param onResized run when this card needs another height
     */
    SurfacesCard(IBuilding building, Consumer<Area> onHovered, Consumer<RoomNode> onChosen, Runnable onResized)
    {
        this.building = building;
        this.onHovered = onHovered;
        this.onChosen = onChosen;
        this.onResized = onResized;
        this.timer = new Timer(MIN_DELAY, e -> refresh());
        this.timer.setRepeats(false);
        setToolTipText("");
        MouseAdapter mouse = new RoomMouse();
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        updateFoldButton();
    }

    BuildingSurfaces getSurfaces()
    {
        return this.surfaces;
    }

    /**
     * Something may have changed on the plan: measured again soon if so, leaving most of the time to the plan itself
     */
    void update()
    {
        if (!this.timer.isRunning() && isShowing())
        {
            this.timer.setInitialDelay((int) Math.max(MIN_DELAY, Math.min(MAX_DELAY, this.computingTime * 3)));
            this.timer.start();
        }
    }

    /**
     * Measures the building again if it changed
     */
    void refresh()
    {
        PlanCache.run(this::measure);
    }

    private void measure()
    {
        long start = System.nanoTime();
        List<Object> newKey = BuildingSurfaces.createKey(this.building);
        newKey.add(this.building.getLastPlan());
        if (newKey.equals(this.key))
        {
            return;
        }
        this.surfaces = new BuildingSurfaces(this.building);
        this.key = newKey;
        int count = this.entries.size();
        boolean wasEmpty = this.isEmpty;
        this.entries = createEntries();
        this.isEmpty = this.surfaces.getGroundSurface() <= 0 && this.surfaces.getFloorSurface() <= 0;
        setHovered(null);
        this.computingTime = (System.nanoTime() - start) / 1e6;
        if (count != this.entries.size() || wasEmpty != this.isEmpty)
        {
            this.onResized.run();
        }
        repaint();
    }

    private List<Entry> createEntries()
    {
        List<Entry> found = new ArrayList<Entry>();
        if (this.building.getLastPlan() instanceof PlanLevel)
        {
            for (BuildingSurfaces.Room aRoom : this.surfaces.getRooms((PlanLevel) this.building.getLastPlan()))
            {
                String name = aRoom.label() == null ? "" : aRoom.label().getPlainName().replace('\n', ' ');
                found.add(new Entry(name.isEmpty() ? PlanDrawing.getString("plan.surfaces.unnamed") : name, aRoom.surfaces().habitable(), aRoom));
            }
            return found;
        }
        List<PlanLevel> levels = this.building.getLevels();
        for (int i = levels.size() - 1; i >= 0; i--)
        {
            found.add(new Entry(levels.get(i).getTitle(), this.surfaces.getFloorSurface(levels.get(i)), null));
        }
        return found;
    }

    /**
     * Folds or unfolds this card when the user hasn't chosen
     *
     * @param hasRoom true if the views keep a good size beside it
     */
    void setRoomAvailable(boolean hasRoom)
    {
        this.hasRoom = hasRoom;
        updateFoldButton();
    }

    boolean isOpen()
    {
        return this.chosenOpen == null ? this.hasRoom : this.chosenOpen;
    }

    private void updateFoldButton()
    {
        if (this.foldButton != null && this.foldButton.isOn() == isOpen())
        {
            return;
        }
        if (this.foldButton != null)
        {
            remove(this.foldButton);
        }
        boolean isOpen = isOpen();
        this.foldButton = new PanelButton(PanelButton.Look.FOLD, "",
                PlanDrawing.getString(isOpen ? "plan.surfaces.fold.tooltip" : "plan.surfaces.unfold.tooltip"), isOpen, (button, event) -> {
                    this.chosenOpen = !isOpen;
                    updateFoldButton();
                    this.onResized.run();
                });
        add(this.foldButton);
    }

    /**
     * @return the height it takes once unfolded
     */
    int getOpenHeight(int width)
    {
        if (this.isEmpty)
        {
            return HEADER_HEIGHT + LINE_HEIGHT + PADDING;
        }
        int lines = (this.entries.size() + getColumnCount(width) - 1) / getColumnCount(width);
        return LIST_TOP + lines * LINE_HEIGHT + PADDING;
    }

    int getHeightFor(int width)
    {
        return isOpen() ? getOpenHeight(width) : HEADER_HEIGHT;
    }

    private int getColumnCount(int width)
    {
        // A room with two surfaces needs the whole line
        boolean isVaried = this.entries.stream().anyMatch(anEntry -> anEntry.room() != null && anEntry.room().surfaces().isVaried());
        return width < TWO_COLUMNS_WIDTH || isVaried ? 1 : 2;
    }

    @Override
    public void doLayout()
    {
        Dimension size = this.foldButton.getPreferredSize();
        this.foldButton.setBounds(getWidth() - PADDING / 2 - size.width, (HEADER_HEIGHT - size.height) / 2, size.width, size.height);
    }

    private Rectangle getEntryBounds(int index)
    {
        int columns = getColumnCount(getWidth());
        int width = (getWidth() - 2 * PADDING - (columns - 1) * COLUMN_GAP) / columns;
        return new Rectangle(PADDING + index % columns * (width + COLUMN_GAP), LIST_TOP + index / columns * LINE_HEIGHT, width, LINE_HEIGHT);
    }

    private Entry findEntry(Point point)
    {
        for (int i = 0; isOpen() && !this.isEmpty && i < this.entries.size(); i++)
        {
            if (getEntryBounds(i).contains(point))
            {
                return this.entries.get(i);
            }
        }
        return null;
    }

    private void setHovered(Entry newValue)
    {
        if (newValue == this.hovered)
        {
            return;
        }
        this.hovered = newValue;
        boolean isRoom = newValue != null && newValue.room() != null;
        setCursor(Cursor.getPredefinedCursor(isRoom && newValue.room().label() != null ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        this.onHovered.accept(isRoom ? newValue.room().area() : null);
        repaint();
    }

    @Override
    public String getToolTipText(MouseEvent event)
    {
        Entry entry = findEntry(event.getPoint());
        if (entry != null)
        {
            return entry.room() == null ? null
                    : PlanDrawing.getString(entry.room().isGarage() ? "plan.surfaces.garage.tooltip"
                            : entry.room().label() == null ? "plan.surfaces.unnamed.tooltip" : "plan.surfaces.room.tooltip");
        }
        if (this.isEmpty)
        {
            return null;
        }
        int y = event.getY();
        return PlanDrawing.getString(!isOpen() || y < FIGURES_TOP - PADDING / 2 ? "plan.surfaces.floor.tooltip"
                : event.getX() < getWidth() / 3 ? "plan.surfaces.covered.tooltip" : "plan.surfaces.heights.tooltip");
    }

    @Override
    protected void paintComponent(Graphics g)
    {
        Graphics2D g2 = createGraphics(g);
        paintCard(g2);
        String title = PlanDrawing.getString("plan.surfaces.title");
        g2.setFont(getTextFont(true, 13f));
        g2.setColor(getTextColor());
        int baseline = getBaseline(g2, 0, HEADER_HEIGHT);
        g2.drawString(title, LEFT, baseline);
        int x = LEFT + g2.getFontMetrics().stringWidth(title) + 8;
        if (this.isEmpty)
        {
            if (isOpen())
            {
                g2.setFont(getTextFont(false, SMALL_SIZE));
                g2.setColor(getSoftTextColor());
                g2.drawString(shorten(PlanDrawing.getString("plan.surfaces.empty"), g2.getFontMetrics(), getWidth() - 2 * LEFT), LEFT,
                        getBaseline(g2, HEADER_HEIGHT, LINE_HEIGHT));
            }
            g2.dispose();
            return;
        }
        String floor = PlanDrawing.formatArea(this.surfaces.getFloorSurface());
        if (!isOpen())
        {
            g2.setFont(getTextFont(false, SMALL_SIZE));
            g2.setColor(isArchitectNeeded() ? getWarningColor() : getSoftTextColor());
            String text = floor + " " + PlanDrawing.getString("plan.surfaces.floor.short");
            g2.drawString(shorten(text, g2.getFontMetrics(), this.foldButton.getX() - x), x, baseline);
            g2.dispose();
            return;
        }
        paintFloorSurface(g2, floor);
        paintFigures(g2);
        for (int i = 0; i < this.entries.size(); i++)
        {
            paintEntry(g2, this.entries.get(i), getEntryBounds(i));
        }
        g2.dispose();
    }

    private boolean isArchitectNeeded()
    {
        return this.surfaces.getFloorSurface() > BuildingSurfaces.ARCHITECT_SURFACE;
    }

    /**
     * The floor surface, and how far it is from the one asking for an architect
     */
    private void paintFloorSurface(Graphics2D g2, String floor)
    {
        int right = getWidth() - LEFT;
        g2.setFont(getTextFont(true, LARGE_SIZE));
        int width = g2.getFontMetrics().stringWidth(floor);
        int baseline = getBaseline(g2, HEADER_HEIGHT, FLOOR_HEIGHT);
        g2.setColor(getTextColor());
        g2.drawString(floor, right - width, baseline);
        g2.setFont(getTextFont(false, TEXT_SIZE));
        g2.drawString(shorten(PlanDrawing.getString("plan.surfaces.floor"), g2.getFontMetrics(), right - width - LEFT - 6), LEFT, baseline);
        Color color = isArchitectNeeded() ? getWarningColor() : getAccent();
        double share = Math.min(1, this.surfaces.getFloorSurface() / BuildingSurfaces.ARCHITECT_SURFACE);
        g2.setColor(mix(getTextColor(), getPanelColor(), 0.12));
        g2.fill(new RoundRectangle2D.Double(LEFT, GAUGE_TOP, right - LEFT, GAUGE_HEIGHT, GAUGE_HEIGHT, GAUGE_HEIGHT));
        g2.setColor(color);
        g2.fill(new RoundRectangle2D.Double(LEFT, GAUGE_TOP, (right - LEFT) * share, GAUGE_HEIGHT, GAUGE_HEIGHT, GAUGE_HEIGHT));
        g2.setFont(getTextFont(isArchitectNeeded(), SMALL_SIZE));
        g2.setColor(isArchitectNeeded() ? color : getSoftTextColor());
        String text = isArchitectNeeded() ? PlanDrawing.getString("plan.surfaces.architect.needed")
                : PlanDrawing.getString("plan.surfaces.architect.left").replace("{0}",
                        PlanDrawing.formatArea(BuildingSurfaces.ARCHITECT_SURFACE - this.surfaces.getFloorSurface()));
        g2.drawString(shorten(text, g2.getFontMetrics(), right - LEFT), LEFT, getBaseline(g2, GAUGE_TOP + GAUGE_HEIGHT, 20));
    }

    /**
     * The ground covered and the heights, side by side between two lines
     */
    private void paintFigures(Graphics2D g2)
    {
        List<String[]> figures = new ArrayList<String[]>();
        figures.add(new String[] { PlanDrawing.formatArea(this.surfaces.getGroundSurface()), "plan.surfaces.covered" });
        if (!Double.isNaN(this.surfaces.getEavesHeight()))
        {
            figures.add(new String[] { formatHeight(this.surfaces.getEavesHeight()), "plan.surfaces.eaves" });
            figures.add(new String[] { formatHeight(this.surfaces.getTopHeight()), "plan.surfaces.ridge" });
        }
        else if (!Double.isNaN(this.surfaces.getTopHeight()))
        {
            figures.add(new String[] { formatHeight(this.surfaces.getTopHeight()),
                    this.surfaces.isRoofed() ? "plan.surfaces.top" : "plan.surfaces.walls" });
        }
        g2.setColor(getLineColor());
        g2.drawLine(LEFT, FIGURES_TOP, getWidth() - LEFT, FIGURES_TOP);
        g2.drawLine(LEFT, LIST_TOP - 6, getWidth() - LEFT, LIST_TOP - 6);
        double step = (getWidth() - 2.0 * LEFT) / 3;
        for (int i = 0; i < figures.size(); i++)
        {
            float x = (float) (LEFT + i * step + (i == 0 ? 0 : 8));
            int room = (int) (i == figures.size() - 1 ? getWidth() - LEFT - x : step);
            g2.setFont(getTextFont(true, TEXT_SIZE + 0.5f));
            g2.setColor(getTextColor());
            g2.drawString(shorten(figures.get(i)[0], g2.getFontMetrics(), room), x, getBaseline(g2, FIGURES_TOP + 5, 16));
            g2.setFont(getTextFont(false, SMALL_SIZE));
            g2.setColor(getSoftTextColor());
            g2.drawString(shorten(PlanDrawing.getString(figures.get(i)[1]), g2.getFontMetrics(), room), x, getBaseline(g2, FIGURES_TOP + 21, 15));
        }
    }

    private String formatHeight(double centimeters)
    {
        return String.format(Locale.FRANCE, "%.2f m", centimeters / 100);
    }

    private void paintEntry(Graphics2D g2, Entry entry, Rectangle bounds)
    {
        if (entry == this.hovered && entry.room() != null)
        {
            g2.setColor(mix(getAccent(), getPanelColor(), 0.2));
            g2.fillRoundRect(bounds.x, bounds.y, bounds.width, bounds.height, 8, 8);
        }
        boolean isGarage = entry.room() != null && entry.room().isGarage();
        g2.setColor(isGarage ? getSoftTextColor() : getTextColor());
        g2.setFont(getTextFont(!isGarage, SMALL_SIZE));
        FontMetrics metrics = g2.getFontMetrics();
        String surface = PlanDrawing.formatArea(entry.surface());
        int baseline = getBaseline(g2, bounds.y, bounds.height);
        int right = bounds.x + bounds.width - 4;
        g2.drawString(surface, right - metrics.stringWidth(surface), baseline);
        g2.setFont(getTextFont(false, SMALL_SIZE));
        int room = right - metrics.stringWidth(surface) - bounds.x - 10;
        String name = entry.name();
        String excluded = " " + PlanDrawing.getString("plan.surfaces.excluded");
        name = isGarage && g2.getFontMetrics().stringWidth(name + excluded) <= room ? name + excluded : name;
        g2.drawString(shorten(name, g2.getFontMetrics(), room), bounds.x + 4, baseline);
        if (entry.room() != null && entry.room().surfaces().isVaried())
        {
            String total = RoomNode.getTotalText(entry.room().surfaces().total());
            int nameWidth = g2.getFontMetrics().stringWidth(name) + 10;
            if (nameWidth + g2.getFontMetrics().stringWidth(total) <= room)
            {
                g2.setColor(getSoftTextColor());
                g2.drawString(total, bounds.x + 4 + room - g2.getFontMetrics().stringWidth(total), baseline);
            }
        }
    }

    private int getBaseline(Graphics2D g2, int top, int height)
    {
        FontMetrics metrics = g2.getFontMetrics();
        return top + (height + metrics.getAscent() - metrics.getDescent()) / 2;
    }

    /**
     * @return an orange readable on the panel, light or dark
     */
    private Color getWarningColor()
    {
        Color panel = getPanelColor();
        return panel.getRed() + panel.getGreen() + panel.getBlue() > 3 * 128 ? new Color(0xB3420E) : new Color(0xFFAB7A);
    }

    private final class RoomMouse extends MouseAdapter
    {
        @Override
        public void mouseMoved(MouseEvent e)
        {
            setHovered(findEntry(e.getPoint()));
        }

        @Override
        public void mouseExited(MouseEvent e)
        {
            setHovered(null);
        }

        @Override
        public void mouseReleased(MouseEvent e)
        {
            Entry entry = findEntry(e.getPoint());
            if (SwingUtilities.isLeftMouseButton(e) && entry != null && entry.room() != null && entry.room().label() != null)
            {
                onChosen.accept(entry.room().label());
            }
        }
    }

    private final IBuilding building;

    private final Consumer<Area> onHovered;

    private final Consumer<RoomNode> onChosen;

    private final Runnable onResized;

    private final Timer timer;

    private BuildingSurfaces surfaces;

    /** What the figures were measured from */
    private List<Object> key;

    private List<Entry> entries = List.of();

    private boolean isEmpty = true;

    private Entry hovered;

    private PanelButton foldButton;

    /** Null until the user folds or unfolds it */
    private Boolean chosenOpen;

    private boolean hasRoom = true;

    /** How long the last measure took, in ms */
    private double computingTime;

    private static final int MIN_DELAY = 40;

    private static final int MAX_DELAY = 600;

    private static final int PADDING = 8;

    private static final int LEFT = PADDING + 2;

    private static final int FLOOR_HEIGHT = 26;

    private static final int GAUGE_TOP = HEADER_HEIGHT + FLOOR_HEIGHT + 1;

    private static final int GAUGE_HEIGHT = 6;

    private static final int FIGURES_TOP = GAUGE_TOP + GAUGE_HEIGHT + 24;

    private static final int LIST_TOP = FIGURES_TOP + 50;

    private static final int LINE_HEIGHT = 20;

    private static final int COLUMN_GAP = 8;

    private static final int TWO_COLUMNS_WIDTH = 290;

    private static final float LARGE_SIZE = 18f;

    private static final float TEXT_SIZE = 12.5f;

    private static final float SMALL_SIZE = 11f;
}
