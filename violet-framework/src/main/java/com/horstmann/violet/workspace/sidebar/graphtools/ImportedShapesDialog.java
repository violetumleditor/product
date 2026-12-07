package com.horstmann.violet.workspace.sidebar.graphtools;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import com.horstmann.violet.framework.dialog.DialogFactory;
import com.horstmann.violet.framework.injection.resources.ResourceBundleInjector;
import com.horstmann.violet.framework.injection.resources.annotation.ResourceBundleBean;
import com.horstmann.violet.framework.shape.ImportedShapeLibraries;
import com.horstmann.violet.framework.shape.ImportedShapeLibraries.ImportedLibrary;
import com.horstmann.violet.framework.shape.ShapeDefinition;
import com.horstmann.violet.framework.theme.ThemeManager;
import com.horstmann.violet.framework.theme.laf.VioletStyle;
import com.horstmann.violet.product.diagram.common.ShapeNode;
import com.horstmann.violet.workspace.sidebar.SideBar;

/**
 * All the shapes of the imported libraries, or of one of them, as a grid that only draws what it shows (a stencil may hold
 * hundreds of shapes), with a search by name. It opens on all the libraries. A shape is dragged from the grid onto the diagram
 * (the dialog stays open, so several shapes are dropped in a row), or chosen (button, double click or Enter): it then becomes the
 * tool of the side bar, and the next click on the diagram places it. A page on a phone, like the other dialogs.
 */
@ResourceBundleBean(resourceReference = SideBar.class)
class ImportedShapesDialog
{
    private static final int CELL_WIDTH = 96;
    private static final int CELL_HEIGHT = 96;
    private static final int PREVIEW_SIZE = 44;
    /** Distance the mouse must go, in pixels, before a press on a shape becomes a drag toward the diagram */
    private static final int DRAG_THRESHOLD = 5;

    /** A shape of a library */
    record Item(ImportedLibrary library, ShapeDefinition shape)
    {
    }

    /**
     * @param panel the section of the side bar, which selects the shape chosen
     * @param text searched first
     */
    ImportedShapesDialog(ImportedShapesPanel panel, String text)
    {
        ResourceBundleInjector.getInjector().inject(this);
        this.panel = panel;
        this.libraryChoice.addItem(this.allLibrariesText);
        for (ImportedLibrary aLibrary : ImportedShapeLibraries.getInstance().getLibraries())
        {
            this.libraryChoice.addItem(new ImportedShapesPanel.LibraryItem(aLibrary));
        }
        this.libraryChoice.addActionListener(e -> refresh());
        this.searchField.setText(text == null ? "" : text);
        this.searchField.putClientProperty(VioletStyle.PLACEHOLDER_TEXT, this.searchPlaceholder);
        this.searchField.putClientProperty(VioletStyle.SHOW_CLEAR_BUTTON, Boolean.TRUE);
        this.searchField.getDocument().addDocumentListener(new DocumentListener()
        {
            @Override
            public void insertUpdate(DocumentEvent e)
            {
                refresh();
            }

            @Override
            public void removeUpdate(DocumentEvent e)
            {
                refresh();
            }

            @Override
            public void changedUpdate(DocumentEvent e)
            {
                refresh();
            }
        });
        this.searchField.addKeyListener(new KeyAdapter()
        {
            @Override
            public void keyPressed(KeyEvent e)
            {
                if (e.getKeyCode() == KeyEvent.VK_DOWN && ImportedShapesDialog.this.model.getSize() > 0)
                {
                    ImportedShapesDialog.this.list.requestFocusInWindow();
                    if (ImportedShapesDialog.this.list.getSelectedIndex() < 0)
                    {
                        ImportedShapesDialog.this.list.setSelectedIndex(0);
                    }
                }
                else if (e.getKeyCode() == KeyEvent.VK_ENTER && ImportedShapesDialog.this.model.getSize() > 0)
                {
                    if (ImportedShapesDialog.this.list.getSelectedIndex() < 0)
                    {
                        ImportedShapesDialog.this.list.setSelectedIndex(0);
                    }
                    choose();
                }
            }
        });
        this.list.setLayoutOrientation(JList.HORIZONTAL_WRAP);
        this.list.setVisibleRowCount(-1);
        this.list.setFixedCellWidth(CELL_WIDTH);
        this.list.setFixedCellHeight(CELL_HEIGHT);
        this.list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        this.list.setCellRenderer(new ItemRenderer());
        this.list.addListSelectionListener(e -> this.chooseButton.setEnabled(this.list.getSelectedValue() != null));
        this.list.addMouseListener(new MouseAdapter()
        {
            @Override
            public void mousePressed(MouseEvent e)
            {
                rememberPressedItem(e);
            }

            @Override
            public void mouseClicked(MouseEvent e)
            {
                if (e.getClickCount() >= 2 && ImportedShapesDialog.this.list.getSelectedValue() != null)
                {
                    choose();
                }
            }
        });
        this.list.addKeyListener(new KeyAdapter()
        {
            @Override
            public void keyPressed(KeyEvent e)
            {
                if (e.getKeyCode() == KeyEvent.VK_ENTER && ImportedShapesDialog.this.list.getSelectedValue() != null)
                {
                    choose();
                }
            }
        });
        this.chooseButton.setText(this.chooseText);
        this.chooseButton.setEnabled(false);
        this.chooseButton.addActionListener(e -> choose());
        this.closeButton.setText(this.closeText);
        this.closeButton.addActionListener(e -> this.optionPane.setValue(this.closeButton));
        refresh();
    }

    /**
     * Shows the dialog, until a shape is chosen or the dialog closed
     */
    /**
     * Shows only the shapes of a library, chosen in the list of the dialog
     *
     * @param library the library to show, null for all of them
     */
    void showLibrary(ImportedLibrary library)
    {
        for (int i = 0; i < this.libraryChoice.getItemCount(); i++)
        {
            Object item = this.libraryChoice.getItemAt(i);
            if (library == null ? i == 0 : item instanceof ImportedShapesPanel.LibraryItem
                    && ((ImportedShapesPanel.LibraryItem) item).library() == library)
            {
                this.libraryChoice.setSelectedIndex(i);
                return;
            }
        }
    }

    void show(DialogFactory dialogFactory)
    {
        JPanel top = new JPanel(new BorderLayout(8, 0));
        top.setOpaque(false);
        top.add(this.searchField, BorderLayout.CENTER);
        top.add(this.libraryChoice, BorderLayout.EAST);
        JScrollPane scrollPane = new JScrollPane(this.list);
        scrollPane.setPreferredSize(new Dimension(CELL_WIDTH * 6 + 24, CELL_HEIGHT * 4 + 8));
        scrollPane.getVerticalScrollBar().setUnitIncrement(CELL_HEIGHT / 3);
        scrollPane.setBorder(BorderFactory.createLineBorder(ThemeManager.getInstance().getTheme().getContrastColor(40)));
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        this.countLabel.setBorder(new EmptyBorder(0, 2, 0, 0));
        bottom.add(this.countLabel, BorderLayout.WEST);
        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setOpaque(false);
        content.add(top, BorderLayout.NORTH);
        content.add(scrollPane, BorderLayout.CENTER);
        content.add(bottom, BorderLayout.SOUTH);
        this.optionPane = new JOptionPane(content, JOptionPane.PLAIN_MESSAGE, JOptionPane.DEFAULT_OPTION, null,
                new Object[] { this.chooseButton, this.closeButton }, this.chooseButton);
        dialogFactory.showDialog(this.optionPane, this.titleText, true);
    }

    /**
     * Shows the shapes of the library chosen whose name contains the text searched
     */
    private void refresh()
    {
        String filter = ImportedShapeLibraries.normalize(this.searchField.getText());
        Object item = this.libraryChoice.getSelectedItem();
        Object chosen = item instanceof ImportedShapesPanel.LibraryItem ? ((ImportedShapesPanel.LibraryItem) item).library() : item;
        List<Item> items = new ArrayList<Item>();
        for (ImportedLibrary aLibrary : ImportedShapeLibraries.getInstance().getLibraries())
        {
            if (chosen instanceof ImportedLibrary && chosen != aLibrary)
            {
                continue;
            }
            for (ShapeDefinition aShape : aLibrary.getShapes())
            {
                if (filter.isEmpty() || ImportedShapeLibraries.normalize(aShape.getLocalizedName()).contains(filter))
                {
                    items.add(new Item(aLibrary, aShape));
                }
            }
        }
        this.model.clear();
        this.model.addAll(items);
        this.countLabel.setText(MessageFormat.format(this.countText, items.size()) + "  ·  " + this.hintText);
        if (!items.isEmpty())
        {
            this.list.ensureIndexIsVisible(0);
        }
    }

    /**
     * Makes the shape selected the tool of the side bar and closes the dialog
     */
    private void choose()
    {
        Item item = this.list.getSelectedValue();
        if (item == null)
        {
            return;
        }
        this.panel.chooseShape(item.library(), item.shape());
        if (this.optionPane != null)
        {
            this.optionPane.setValue(this.chooseButton);
        }
    }

    /**
     * Remembers the shape under a press, which a drag may then take onto the diagram
     */
    private void rememberPressedItem(MouseEvent event)
    {
        this.pressedItem = null;
        this.draggedTool = null;
        if (!SwingUtilities.isLeftMouseButton(event))
        {
            return;
        }
        int index = this.list.locationToIndex(event.getPoint());
        Rectangle cell = index < 0 ? null : this.list.getCellBounds(index, index);
        if (cell != null && cell.contains(event.getPoint()))
        {
            this.pressedItem = this.model.get(index);
            this.pressPoint = event.getPoint();
        }
    }

    /**
     * Takes the drags of the list: past a few pixels from a press on a shape, the shape is dragged toward the diagram as from a
     * tile of the side bar (its node follows the mouse there, dropped on release). The list never gets them: it would select the
     * cells under the mouse and scroll.
     */
    private void dragPressedItem(MouseEvent event)
    {
        if (this.pressedItem == null)
        {
            return;
        }
        if (this.draggedTool == null)
        {
            if (this.pressPoint.distance(event.getPoint()) < DRAG_THRESHOLD)
            {
                return;
            }
            MouseEvent press = new MouseEvent(this.list, MouseEvent.MOUSE_PRESSED, event.getWhen(), event.getModifiersEx(),
                    this.pressPoint.x, this.pressPoint.y, 1, false, MouseEvent.BUTTON1);
            this.draggedTool = this.panel.startDraggingShape(this.pressedItem.library(), this.pressedItem.shape(), press);
        }
        this.panel.notifyDragEvent(this.draggedTool, event);
    }

    /**
     * Ends a drag toward the diagram: the shape is dropped there if released over the diagram, outside this dialog
     */
    private void releasePressedItem(MouseEvent event)
    {
        if (this.draggedTool != null)
        {
            this.panel.notifyDragEvent(this.draggedTool, event);
        }
        this.pressedItem = null;
        this.draggedTool = null;
    }

    /**
     * @return true while a shape of the list is dragged toward the diagram (tests)
     */
    boolean isDraggingShape()
    {
        return this.draggedTool != null;
    }

    /**
     * @return the shapes listed now (tests)
     */
    List<Item> getItems()
    {
        List<Item> items = new ArrayList<Item>();
        for (int i = 0; i < this.model.getSize(); i++)
        {
            items.add(this.model.get(i));
        }
        return items;
    }

    JTextField getSearchField()
    {
        return this.searchField;
    }

    JList<Item> getList()
    {
        return this.list;
    }

    void chooseSelected()
    {
        choose();
    }

    /** A cell: the shape drawn above its name */
    private static class ItemRenderer extends DefaultListCellRenderer
    {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected,
                boolean cellHasFocus)
        {
            Item item = (Item) value;
            JLabel label = (JLabel) super.getListCellRendererComponent(list, "", index, isSelected, cellHasFocus);
            List<String> lines = wrap(item.shape().getLocalizedName(), label.getFontMetrics(label.getFont()), CELL_WIDTH - 12);
            StringBuilder text = new StringBuilder("<html><div style='text-align:center'>");
            for (int i = 0; i < lines.size(); i++)
            {
                text.append(i > 0 ? "<br>" : "").append(lines.get(i).replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"));
            }
            label.setText(text.append("</div></html>").toString());
            label.setIcon(new PreviewIcon(item.library().getPrototype(item.shape())));
            label.setHorizontalAlignment(SwingConstants.CENTER);
            label.setVerticalAlignment(SwingConstants.TOP);
            label.setHorizontalTextPosition(SwingConstants.CENTER);
            label.setVerticalTextPosition(SwingConstants.BOTTOM);
            label.setIconTextGap(4);
            label.setBorder(new EmptyBorder(8, 4, 4, 4));
            label.setToolTipText(item.shape().getLocalizedName() + " — " + item.library().getName());
            return label;
        }
    }

    /**
     * @return the name on two lines at most, cut between words where it can, else anywhere (stencils name their masters
     *         "C_PathLine-01"), the end replaced by "…" if it is still too long
     */
    static List<String> wrap(String name, java.awt.FontMetrics metrics, int width)
    {
        List<String> lines = new ArrayList<String>();
        String rest = name.trim();
        while (!rest.isEmpty() && lines.size() < 2)
        {
            if (metrics.stringWidth(rest) <= width)
            {
                lines.add(rest);
                rest = "";
                break;
            }
            int end = 1;
            while (end < rest.length() && metrics.stringWidth(rest.substring(0, end + 1)) <= width)
            {
                end++;
            }
            if (lines.size() == 1)
            {
                // Last line: as much as fits with the ellipsis
                while (end > 1 && metrics.stringWidth(rest.substring(0, end) + "\u2026") > width)
                {
                    end--;
                }
                lines.add(rest.substring(0, end).trim() + "\u2026");
                rest = "";
                break;
            }
            int space = rest.lastIndexOf(' ', end);
            int cut = space > 0 ? space : end;
            lines.add(rest.substring(0, cut).trim());
            rest = rest.substring(cut).trim();
        }
        return lines;
    }

    /** The shape of a prototype drawn in a square, in the colors of the diagrams of the theme */
    private static class PreviewIcon implements Icon
    {
        PreviewIcon(ShapeNode prototype)
        {
            this.prototype = prototype;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y)
        {
            Graphics2D g2 = ThemeManager.getInstance().getTheme().getDiagramGraphics((Graphics2D) g.create());
            try
            {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Rectangle2D bounds = this.prototype.getBounds();
                double scale = Math.min(PREVIEW_SIZE / bounds.getWidth(), PREVIEW_SIZE / bounds.getHeight());
                AffineTransform transform = g2.getTransform();
                g2.translate(x + (PREVIEW_SIZE - bounds.getWidth() * scale) / 2, y + (PREVIEW_SIZE - bounds.getHeight() * scale) / 2);
                g2.scale(scale, scale);
                g2.setColor(Color.BLACK);
                g2.setStroke(new BasicStroke((float) (1 / scale)));
                this.prototype.draw(g2);
                g2.setTransform(transform);
            }
            finally
            {
                g2.dispose();
            }
        }

        @Override
        public int getIconWidth()
        {
            return PREVIEW_SIZE;
        }

        @Override
        public int getIconHeight()
        {
            return PREVIEW_SIZE;
        }

        private final ShapeNode prototype;
    }

    private final ImportedShapesPanel panel;
    private final JTextField searchField = new JTextField(16);
    private final JComboBox<Object> libraryChoice = new JComboBox<Object>();
    private final DefaultListModel<Item> model = new DefaultListModel<Item>();
    private final JList<Item> list = new JList<Item>(this.model)
    {
        @Override
        protected void processMouseMotionEvent(MouseEvent e)
        {
            if (e.getID() == MouseEvent.MOUSE_DRAGGED)
            {
                dragPressedItem(e);
                return; // single selection: the list has nothing to do with a drag
            }
            super.processMouseMotionEvent(e);
        }

        @Override
        protected void processMouseEvent(MouseEvent e)
        {
            super.processMouseEvent(e);
            if (e.getID() == MouseEvent.MOUSE_RELEASED)
            {
                releasePressedItem(e);
            }
        }
    };
    /** Shape under the last press of the list, null if none */
    private Item pressedItem;
    private java.awt.Point pressPoint;
    /** Tool of the shape dragged toward the diagram, null while no shape is dragged */
    private GraphTool draggedTool;
    private final JLabel countLabel = new JLabel();
    private final JButton chooseButton = new JButton();
    private final JButton closeButton = new JButton();
    private JOptionPane optionPane;

    @ResourceBundleBean(key = "imported.dialog.title")
    private String titleText;

    @ResourceBundleBean(key = "imported.dialog.all")
    private String allLibrariesText;

    @ResourceBundleBean(key = "imported.dialog.search")
    private String searchPlaceholder;

    @ResourceBundleBean(key = "imported.dialog.count")
    private String countText;

    @ResourceBundleBean(key = "imported.dialog.hint")
    private String hintText;

    @ResourceBundleBean(key = "imported.dialog.choose")
    private String chooseText;

    @ResourceBundleBean(key = "imported.dialog.close")
    private String closeText;
}
