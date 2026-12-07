package com.horstmann.violet.workspace.sidebar.graphtools;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.io.IOException;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.geom.Path2D;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

import com.horstmann.violet.framework.dialog.DialogFactory;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.injection.resources.ResourceBundleInjector;
import com.horstmann.violet.framework.injection.resources.annotation.ResourceBundleBean;
import com.horstmann.violet.framework.shape.ImportedShapeLibraries;
import com.horstmann.violet.framework.shape.ImportedShapeLibraries.ImportedLibrary;
import com.horstmann.violet.framework.shape.ShapeDefinition;
import com.horstmann.violet.framework.swingextension.ShapeIcon;
import com.horstmann.violet.framework.theme.ITheme;
import com.horstmann.violet.framework.userpreferences.LaunchingPreferences;
import com.horstmann.violet.framework.theme.ThemeManager;
import com.horstmann.violet.framework.theme.laf.VioletStyle;
import com.horstmann.violet.product.diagram.common.ShapeNode;
import com.horstmann.violet.workspace.sidebar.SideBar;

/**
 * The shapes of the libraries the user imported (Library &gt; Import from &gt; This device &gt; Visio library), in a section of the side bar of every
 * diagram. A library may hold hundreds of shapes, so the section shows only a few of them: the library chosen in a list, its
 * shapes used last then its first ones as tiles like the other tools (dragged onto the diagram, or chosen then placed by a click),
 * and a link showing all of its shapes as tiles there (then fewer again). While the side bar searches, the section shows the
 * imported shapes found instead, with a link opening all of them in {@link ImportedShapesDialog}. Built by the {@link GraphToolsBar} of a diagram, it follows the libraries added or removed.
 * <p>
 * Elements of the diagram dragged onto this section are added to the library chosen, as a vector shape
 * ({@link #isDropPoint(Point)}, {@link #addShape(String, String)}, from DragToLibraryBehavior); the menu of a tile (right click,
 * long press on a touch screen) renames or removes its shape.
 * </p>
 */
@ResourceBundleBean(resourceReference = SideBar.class)
public class ImportedShapesPanel extends JPanel
{
    /** Tiles shown at most, as many as four rows of the side bar */
    private static final int MAX_TILES = 12;

    /** Violet of the drop targets of the diagram (BehaviorUtils.drawDropTarget) */
    private static final Color DROP_COLOR = new Color(0.7f, 0.4f, 0.7f);

    ImportedShapesPanel(GraphToolsBar graphToolsBar)
    {
        ResourceBundleInjector.getInjector().inject(this);
        BeanInjector.getInjector().inject(this);
        this.graphToolsBar = graphToolsBar;
        setLayout(new BoxLayout(this, BoxLayout.PAGE_AXIS));
        setOpaque(true);
        setBackground(ThemeManager.getInstance().getTheme().getSidebarElementBackgroundColor());
        // The look and feel's own renderer, so the colors of the current item are the theme's; smaller font, as the tiles
        this.libraryChoice.setFont(ThemeManager.getInstance().getTheme().getToggleButtonFont());
        this.libraryChoice.setFocusable(false);
        this.libraryChoice.addActionListener(e -> {
            if (!this.isRefreshing)
            {
                refreshTiles();
            }
        });
        this.menuButton.setIcon(new ShapeIcon(createDotsIcon(), 18));
        this.menuButton.putClientProperty(VioletStyle.BUTTON_TYPE, VioletStyle.BUTTON_TYPE_TOOLBAR_BUTTON);
        this.menuButton.setFocusable(false);
        this.menuButton.setToolTipText(this.moreToolTip);
        this.menuButton.addActionListener(e -> showMenu());
        JPanel header = new JPanel(new BorderLayout(4, 0));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 2, 6, 0));
        header.add(this.libraryChoice, BorderLayout.CENTER);
        header.add(this.menuButton, BorderLayout.EAST);
        this.header = header;
        this.tilesHolder.setOpaque(false);
        this.browseButton.putClientProperty(VioletStyle.BUTTON_TYPE, VioletStyle.BUTTON_TYPE_TOOLBAR_BUTTON);
        this.browseButton.setFocusable(false);
        this.browseButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        this.browseButton.setFont(this.browseButton.getFont().deriveFont(Font.BOLD));
        this.browseButton.addActionListener(e -> onBrowseButton());
        this.emptyHint.setBorder(new EmptyBorder(6, 6, 8, 6));
        this.emptyHint.setFont(ThemeManager.getInstance().getTheme().getToggleButtonFont());
        add(alignLeft(header));
        add(alignLeft(this.emptyHint));
        add(alignLeft(this.tilesHolder));
        add(alignLeft(this.browseButton));
        ImportedShapeLibraries.getInstance().addChangeListener(this.librariesListener);
        refresh();
    }

    private static <T extends javax.swing.JComponent> T alignLeft(T component)
    {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        return component;
    }

    /**
     * Shows the imported shapes whose name contains a text instead of those of the library chosen
     *
     * @param text searched by the side bar, empty to show the library chosen again
     * @return the number of shapes found, or of shapes of all the libraries when nothing is searched
     */
    public int setSearchText(String text)
    {
        this.searchText = text == null ? "" : text.trim();
        refreshTiles();
        if (this.searchText.isEmpty())
        {
            int count = 0;
            for (ImportedLibrary aLibrary : ImportedShapeLibraries.getInstance().getLibraries())
            {
                count += aLibrary.getShapes().size();
            }
            return count;
        }
        return this.foundCount;
    }

    /**
     * @return the number of imported shapes found by the text searched last
     */
    public int getFoundCount()
    {
        return this.searchText.isEmpty() ? 0 : this.foundCount;
    }

    /**
     * @return true if at least one library was imported
     */
    public boolean hasLibraries()
    {
        return ImportedShapeLibraries.getInstance().hasLibraries();
    }

    /**
     * @return true if the section of this panel (and its button in the rail) is shown: a library was imported and the user
     *         didn't hide them (Library &gt; Show in tools)
     */
    public boolean isShownInTools()
    {
        return ImportedShapeLibraries.getInstance().isShownInTools() && hasLibraries();
    }

    /**
     * @param listener told when the libraries change, so that the side bar shows or hides the section of this panel
     */
    public void setVisibilityListener(Runnable listener)
    {
        this.visibilityListener = listener;
    }

    /**
     * Reads the libraries again: list of libraries, then tiles
     */
    private void refresh()
    {
        List<ImportedLibrary> libraries = ImportedShapeLibraries.getInstance().getLibraries();
        ImportedLibrary chosen = getChosenLibrary();
        this.isRefreshing = true;
        try
        {
            this.libraryChoice.removeAllItems();
            for (ImportedLibrary aLibrary : libraries)
            {
                this.libraryChoice.addItem(new LibraryItem(aLibrary));
            }
            ImportedLibrary toChoose = chosen == null ? null : ImportedShapeLibraries.getInstance().findLibrary(chosen.getName());
            if (this.libraryToShow != null)
            {
                toChoose = ImportedShapeLibraries.getInstance().findLibrary(this.libraryToShow);
                this.libraryToShow = null;
            }
            if (toChoose != null)
            {
                selectLibrary(toChoose);
            }
        }
        finally
        {
            this.isRefreshing = false;
        }
        refreshTiles();
    }

    /**
     * @param name of a library to choose once it is read, the one just imported
     */
    public void showLibraryOnNextRefresh(String name)
    {
        this.libraryToShow = name;
    }

    /**
     * @return the library chosen in the list, or null if there is none
     */
    public ImportedLibrary getChosenLibrary()
    {
        Object item = this.libraryChoice.getSelectedItem();
        return item instanceof LibraryItem ? ((LibraryItem) item).library() : null;
    }

    private void selectLibrary(ImportedLibrary library)
    {
        for (int i = 0; i < this.libraryChoice.getItemCount(); i++)
        {
            if (this.libraryChoice.getItemAt(i).library() == library)
            {
                this.libraryChoice.setSelectedIndex(i);
                return;
            }
        }
    }

    /**
     * An item of the list of the libraries: its name and how many shapes it holds
     */
    record LibraryItem(ImportedLibrary library)
    {
        @Override
        public String toString()
        {
            return this.library.getName() + "  (" + this.library.getShapes().size() + ")";
        }
    }

    /**
     * The link below the tiles: while searching, opens the shapes found in the dialog; else shows all the shapes of the library
     * chosen as tiles, or only a few of them again
     */
    private void onBrowseButton()
    {
        if (!this.searchText.isEmpty())
        {
            openBrowser(this.searchText);
            return;
        }
        ImportedLibrary library = getChosenLibrary();
        this.expandedLibrary = this.expandedLibrary == library ? null : library;
        refreshTiles();
    }

    /**
     * Shows as tiles the shapes found by the search, else the shapes used last then the first ones of the library chosen, or all
     * its shapes in their order once expanded (so that the tiles don't move when one is used)
     */
    private void refreshTiles()
    {
        List<GraphTool> tools = new ArrayList<GraphTool>();
        int total;
        boolean isSearching = !this.searchText.isEmpty();
        if (isSearching)
        {
            total = 0;
            for (Map.Entry<ImportedLibrary, List<ShapeDefinition>> anEntry : ImportedShapeLibraries.getInstance()
                    .search(this.searchText).entrySet())
            {
                for (ShapeDefinition aShape : anEntry.getValue())
                {
                    if (tools.size() < MAX_TILES)
                    {
                        tools.add(getTool(anEntry.getKey(), aShape));
                    }
                    total++;
                }
            }
            this.foundCount = total;
        }
        else if (isExpanded())
        {
            ImportedLibrary library = getChosenLibrary();
            total = library.getShapes().size();
            for (ShapeDefinition aShape : library.getShapes())
            {
                tools.add(getTool(library, aShape));
            }
        }
        else
        {
            ImportedLibrary library = getChosenLibrary();
            total = library == null ? 0 : library.getShapes().size();
            if (library != null)
            {
                List<ShapeDefinition> shown = new ArrayList<ShapeDefinition>(library.getRecentShapes());
                for (ShapeDefinition aShape : library.getShapes())
                {
                    if (shown.size() >= MAX_TILES)
                    {
                        break;
                    }
                    if (!shown.contains(aShape))
                    {
                        shown.add(aShape);
                    }
                }
                for (ShapeDefinition aShape : shown.subList(0, Math.min(MAX_TILES, shown.size())))
                {
                    tools.add(getTool(library, aShape));
                }
            }
        }
        if (this.tilesPanel != null)
        {
            this.tilesPanel.dispose();
            this.tilesHolder.remove(this.tilesPanel);
        }
        this.tilesPanel = new GraphToolsBarPanel(this.graphToolsBar);
        this.tilesPanel.setOpaque(false);
        this.tilesPanel.setTileMenu(this::showTileMenu, this.launchingPreferences != null && this.launchingPreferences.isTouchScreen());
        this.tilesPanel.addTiles(tools);
        ImportedLibrary chosen = getChosenLibrary();
        boolean isEmpty = !isSearching && chosen != null && chosen.getShapes().isEmpty();
        this.emptyHint.setText("<html>" + escape(this.emptyText) + "</html>");
        this.emptyHint.setVisible(isEmpty);
        this.tilesHolder.add(this.tilesPanel, BorderLayout.CENTER);
        this.header.setVisible(!isSearching && this.libraryChoice.getItemCount() > 0);
        this.browseButton.setVisible(isSearching ? total > 0 : total > MAX_TILES);
        String text = isSearching ? this.resultsText : isExpanded() ? this.collapseText : this.expandText;
        this.browseButton.setText(MessageFormat.format(text, total));
        revalidate();
        repaint();
        if (this.visibilityListener != null)
        {
            this.visibilityListener.run();
        }
    }

    /**
     * @return true if all the shapes of the library chosen are shown as tiles
     */
    boolean isExpanded()
    {
        return this.expandedLibrary != null && this.expandedLibrary == getChosenLibrary();
    }

    /**
     * @return the tool of a shape, the same each time, so that it shows as selected wherever it appears
     */
    GraphTool getTool(ImportedLibrary library, ShapeDefinition shape)
    {
        ShapeNode prototype = library.getPrototype(shape);
        GraphTool tool = this.tools.get(prototype);
        if (tool == null)
        {
            tool = new GraphTool(prototype, shape.getLocalizedName());
            this.tools.put(prototype, tool);
        }
        this.toolItems.put(tool, new ImportedShapesDialog.Item(library, shape));
        return tool;
    }

    /**
     * Starts dragging a shape of the dialog toward the diagram, as a tile of the side bar would: its library is chosen in this
     * section, its tool selected and told the press, then the drags and the release go through
     * {@link GraphToolsBar#notifyMouseEvent(GraphTool, java.awt.event.MouseEvent)}
     *
     * @return the tool of the shape, to which the next events of the gesture go
     */
    GraphTool startDraggingShape(ImportedLibrary library, ShapeDefinition shape, java.awt.event.MouseEvent press)
    {
        GraphTool tool = getTool(library, shape);
        library.markUsed(shape);
        if (this.searchText.isEmpty() && library != getChosenLibrary())
        {
            this.isRefreshing = true;
            selectLibrary(library);
            this.isRefreshing = false;
        }
        refreshTiles();
        this.graphToolsBar.setSelectedTool(tool);
        this.graphToolsBar.notifyMouseEvent(tool, press);
        return tool;
    }

    /**
     * Tells the tool bar an event of a gesture started by {@link #startDraggingShape}
     */
    void notifyDragEvent(GraphTool tool, java.awt.event.MouseEvent event)
    {
        this.graphToolsBar.notifyMouseEvent(tool, event);
    }

    /**
     * Opens all the imported shapes, of every library (user's choice: whatever library the section shows)
     *
     * @param text searched first, empty for none
     */
    public void openBrowser(String text)
    {
        ImportedShapesDialog dialog = new ImportedShapesDialog(this, text);
        dialog.show(this.dialogFactory);
    }

    /**
     * Opens the shapes of one library (Library menu), which becomes the library chosen in this section
     *
     * @param library the library to show
     */
    public void openBrowser(ImportedLibrary library)
    {
        ImportedLibrary current = ImportedShapeLibraries.getInstance().findLibrary(library.getName());
        if (current != null && current != getChosenLibrary())
        {
            this.isRefreshing = true;
            selectLibrary(current);
            this.isRefreshing = false;
            refreshTiles();
        }
        ImportedShapesDialog dialog = new ImportedShapesDialog(this, "");
        dialog.showLibrary(current);
        dialog.show(this.dialogFactory);
    }

    /**
     * The menu of a tile: rename or remove its shape
     */
    private void showTileMenu(GraphTool tool, Component tile, int x, int y)
    {
        ImportedShapesDialog.Item item = this.toolItems.get(tool);
        if (item == null)
        {
            return;
        }
        createShapeMenu(item.library(), item.shape(), null).show(tile, x, y);
    }

    /**
     * @param afterChange run once the shape was renamed or removed, null for nothing
     * @return the menu of a shape of a library: rename it, remove it
     */
    JPopupMenu createShapeMenu(ImportedLibrary library, ShapeDefinition shape, Runnable afterChange)
    {
        JPopupMenu menu = new JPopupMenu();
        JMenuItem renameItem = new JMenuItem(this.renameShapeText);
        renameItem.addActionListener(e -> {
            if (getActions().renameShape(library, shape) != null && afterChange != null)
            {
                afterChange.run();
            }
        });
        menu.add(renameItem);
        JMenuItem removeItem = new JMenuItem(this.removeShapeText);
        removeItem.addActionListener(e -> {
            if (getActions().removeShape(library, shape) != null && afterChange != null)
            {
                afterChange.run();
            }
        });
        menu.add(removeItem);
        return menu;
    }

    /**
     * Asks the name of a new library, creates it and chooses it in this section
     */
    public void createLibrary()
    {
        ImportedLibrary created = getActions().create();
        if (created != null)
        {
            chooseLibrary(created);
        }
    }

    /**
     * Chooses a library in this section
     */
    public void chooseLibrary(ImportedLibrary library)
    {
        ImportedLibrary current = ImportedShapeLibraries.getInstance().findLibrary(library.getName());
        if (current != null)
        {
            selectRenamedLibrary(current);
        }
    }

    /**
     * @param screenPoint a point on the screen
     * @return true if elements of the diagram released there are added to the library chosen: the point is on the visible part of
     *         this section, which shows a library
     */
    public boolean isDropPoint(Point screenPoint)
    {
        if (!isShowing() || !isShownInTools() || getChosenLibrary() == null || !this.searchText.isEmpty())
        {
            return false;
        }
        Point p = new Point(screenPoint);
        SwingUtilities.convertPointFromScreen(p, this);
        return getVisibleRect().contains(p);
    }

    /**
     * @param isHighlighted true while elements of the diagram dragged over this section would be added to its library
     */
    public void setDropHighlighted(boolean isHighlighted)
    {
        if (this.isDropHighlighted != isHighlighted)
        {
            this.isDropHighlighted = isHighlighted;
            repaint();
        }
    }

    /**
     * @return true while this section shows that elements released now would be added to its library
     */
    public boolean isDropHighlighted()
    {
        return this.isDropHighlighted;
    }

    /**
     * Adds a shape made of elements of the diagram to the library chosen; it then shows first among the tiles
     *
     * @param block the lines of the shape (see DiagramShapeCapture)
     * @param name wanted for it, null for a default name
     * @return true if it was added
     */
    public boolean addShape(String block, String name)
    {
        ImportedLibrary library = getChosenLibrary();
        if (library == null)
        {
            return false;
        }
        try
        {
            ImportedLibrary result = ImportedShapeLibraries.getInstance().addShape(library,
                    name == null || name.isBlank() ? this.newShapeName : name, block);
            chooseLibrary(result);
            return true;
        }
        catch (IOException | RuntimeException e)
        {
            this.dialogFactory.showErrorDialog(MessageFormat.format(this.addErrorText, e.getMessage()));
            return false;
        }
    }

    @Override
    public void paint(java.awt.Graphics g)
    {
        super.paint(g);
        if (!this.isDropHighlighted)
        {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        try
        {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Rectangle area = getVisibleRect();
            Color accent = DROP_COLOR;
            g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 28));
            g2.fillRoundRect(area.x + 2, area.y + 2, area.width - 4, area.height - 4, 12, 12);
            g2.setColor(accent);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10f, new float[] { 5f, 4f }, 0f));
            g2.drawRoundRect(area.x + 2, area.y + 2, area.width - 5, area.height - 5, 12, 12);
            // A pill telling where the elements go
            ImportedLibrary library = getChosenLibrary();
            String text = MessageFormat.format(this.dropText, library == null ? "" : library.getName());
            g2.setFont(getFont().deriveFont(Font.BOLD));
            java.awt.FontMetrics metrics = g2.getFontMetrics();
            int maxWidth = area.width - 24;
            while (metrics.stringWidth(text) > maxWidth && text.length() > 2)
            {
                text = text.substring(0, text.length() - 2) + "\u2026";
            }
            int width = metrics.stringWidth(text) + 20;
            int height = metrics.getHeight() + 8;
            int x = area.x + (area.width - width) / 2;
            int y = area.y + (area.height - height) / 2;
            g2.fillRoundRect(x, y, width, height, height, height);
            g2.setColor(Color.WHITE);
            g2.drawString(text, x + 10, y + 4 + metrics.getAscent());
        }
        finally
        {
            g2.dispose();
        }
    }

    private static String escape(String text)
    {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private void showMenu()
    {
        JPopupMenu menu = new JPopupMenu();
        ImportedLibrary library = getChosenLibrary();
        JMenuItem browseItem = new JMenuItem(MessageFormat.format(this.browseText, library == null ? 0 : library.getShapes().size()));
        browseItem.addActionListener(e -> openBrowser(""));
        menu.add(browseItem);
        JMenuItem createItem = new JMenuItem(this.createText);
        createItem.addActionListener(e -> createLibrary());
        menu.add(createItem);
        menu.addSeparator();
        JMenuItem renameItem = new JMenuItem(this.renameText);
        renameItem.setEnabled(library != null);
        renameItem.addActionListener(e -> {
            ImportedLibrary renamed = getActions().rename(library);
            if (renamed != null)
            {
                selectRenamedLibrary(renamed);
            }
        });
        menu.add(renameItem);
        JMenuItem exportItem = new JMenuItem(this.exportText);
        exportItem.setEnabled(library != null);
        exportItem.addActionListener(e -> getActions().export(library));
        menu.add(exportItem);
        JMenuItem removeItem = new JMenuItem(this.removeText);
        removeItem.setEnabled(library != null);
        removeItem.addActionListener(e -> getActions().remove(library));
        menu.add(removeItem);
        menu.show(this.menuButton, 0, this.menuButton.getHeight());
    }

    /**
     * Keeps a renamed library chosen: the list, read again, no longer knows its former name
     */
    private void selectRenamedLibrary(ImportedLibrary renamed)
    {
        this.isRefreshing = true;
        selectLibrary(renamed);
        this.isRefreshing = false;
        refreshTiles();
    }

    private CustomLibraryActions getActions()
    {
        if (this.actions == null)
        {
            this.actions = new CustomLibraryActions();
        }
        return this.actions;
    }

    /**
     * @return three dots in a row, for the button of the menu
     */
    private static Path2D createDotsIcon()
    {
        Path2D path = new Path2D.Double();
        for (double x : new double[] { 6, 12, 18 })
        {
            path.append(new java.awt.geom.Ellipse2D.Double(x - 1.6, 10.4, 3.2, 3.2), false);
        }
        return path;
    }

    @Override
    public Dimension getMaximumSize()
    {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    @Override
    public void updateUI()
    {
        super.updateUI();
        ITheme theme = ThemeManager.getInstance() == null ? null : ThemeManager.getInstance().getTheme();
        if (theme != null)
        {
            setBackground(theme.getSidebarElementBackgroundColor());
        }
        if (this.browseButton != null)
        {
            SwingUtilities.updateComponentTreeUI(this.browseButton);
        }
    }

    /**
     * @return the panel of the tiles shown now (tests)
     */
    GraphToolsBarPanel getTilesPanel()
    {
        return this.tilesPanel;
    }

    /**
     * @return the link below the tiles (tests)
     */
    JButton getBrowseButton()
    {
        return this.browseButton;
    }

    private final GraphToolsBar graphToolsBar;
    private final JComboBox<LibraryItem> libraryChoice = new JComboBox<LibraryItem>();
    private final JButton menuButton = new JButton();
    private final JPanel header;
    private final JPanel tilesHolder = new JPanel(new BorderLayout());
    private final JButton browseButton = new JButton();
    private GraphToolsBarPanel tilesPanel;
    private final Map<ShapeNode, GraphTool> tools = new IdentityHashMap<ShapeNode, GraphTool>();
    /** The shape of each tool, for the menu of its tile */
    private final Map<GraphTool, ImportedShapesDialog.Item> toolItems = new IdentityHashMap<GraphTool, ImportedShapesDialog.Item>();
    /** Shown instead of the tiles while the library chosen is empty */
    private final javax.swing.JLabel emptyHint = new javax.swing.JLabel();
    private boolean isDropHighlighted;
    private String searchText = "";
    private int foundCount;
    private boolean isRefreshing;
    private String libraryToShow;
    /** Library whose shapes are all shown as tiles, null if none: only while it stays the library chosen */
    private ImportedLibrary expandedLibrary;
    private Runnable visibilityListener;
    private CustomLibraryActions actions;
    /** Kept as long as this panel: the libraries only keep a weak reference to it */
    private final Runnable librariesListener = () -> {
        if (SwingUtilities.isEventDispatchThread())
        {
            refresh();
        }
        else
        {
            SwingUtilities.invokeLater(this::refresh);
        }
    };

    @InjectedBean
    private DialogFactory dialogFactory;

    @InjectedBean
    private LaunchingPreferences launchingPreferences;

    @ResourceBundleBean(key = "imported.create")
    private String createText;

    @ResourceBundleBean(key = "imported.empty")
    private String emptyText;

    @ResourceBundleBean(key = "imported.drop")
    private String dropText;

    @ResourceBundleBean(key = "imported.drop.name")
    private String newShapeName;

    @ResourceBundleBean(key = "imported.drop.error")
    private String addErrorText;

    @ResourceBundleBean(key = "imported.shape.rename")
    private String renameShapeText;

    @ResourceBundleBean(key = "imported.shape.remove")
    private String removeShapeText;

    @ResourceBundleBean(key = "imported.browse")
    private String browseText;

    @ResourceBundleBean(key = "imported.expand")
    private String expandText;

    @ResourceBundleBean(key = "imported.collapse")
    private String collapseText;

    @ResourceBundleBean(key = "imported.results")
    private String resultsText;

    @ResourceBundleBean(key = "imported.more")
    private String moreToolTip;

    @ResourceBundleBean(key = "imported.remove")
    private String removeText;

    @ResourceBundleBean(key = "imported.rename")
    private String renameText;

    @ResourceBundleBean(key = "imported.export")
    private String exportText;
}
