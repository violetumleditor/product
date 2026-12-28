/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.theme.laf;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.Insets;
import java.awt.LayoutManager2;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.beans.PropertyChangeEvent;
import java.util.List;
import java.util.Locale;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLayeredPane;
import javax.swing.JMenuBar;
import javax.swing.JRootPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.AbstractBorder;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.UIResource;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicGraphicsUtils;
import javax.swing.plaf.basic.BasicRootPaneUI;

/**
 * Root panes of windows decorated by the look and feel (on Windows): a title bar holding the menu bar, the title and the window
 * buttons, a thin line around the window, and edges that resize it. The window is dragged by the empty parts of the title bar and
 * of its menu bar, and a double click there maximizes or restores it.
 *
 * Elsewhere, and with -Dviolet.nativeDecorations=true, the windows keep the decorations of the system; -Dviolet.lafDecorations=true
 * gives them these decorations on any system.
 */
public class VioletRootPaneUI extends BasicRootPaneUI
{

    /**
     * @return true if the look and feel decorates the windows itself
     */
    public static boolean isDecorated()
    {
        if (Boolean.getBoolean("violet.nativeDecorations") || GraphicsEnvironment.isHeadless())
        {
            return false;
        }
        if (Boolean.getBoolean("violet.lafDecorations"))
        {
            return true;
        }
        return System.getProperty("os.name", "").toLowerCase(Locale.ENGLISH).startsWith("windows");
    }

    public static ComponentUI createUI(JComponent c)
    {
        return new VioletRootPaneUI();
    }

    private JRootPane rootPane;
    private TitlePane titlePane;
    private LayoutManager2 formerLayout;
    private Resizer resizer;
    private Window window;
    private final WindowAdapter windowListener = new WindowAdapter()
    {
        @Override
        public void windowActivated(WindowEvent e)
        {
            repaintDecorations();
        }

        @Override
        public void windowDeactivated(WindowEvent e)
        {
            repaintDecorations();
        }

        @Override
        public void windowStateChanged(WindowEvent e)
        {
            updateState();
        }
    };
    private final ComponentAdapter boundsListener = new ComponentAdapter()
    {
        @Override
        public void componentResized(ComponentEvent e)
        {
            updateState();
        }

        @Override
        public void componentMoved(ComponentEvent e)
        {
            updateMaximizedBounds();
        }
    };

    @Override
    public void installUI(JComponent c)
    {
        super.installUI(c);
        this.rootPane = (JRootPane) c;
        if (this.rootPane.getWindowDecorationStyle() != JRootPane.NONE)
        {
            installDecorations();
        }
    }

    @Override
    public void uninstallUI(JComponent c)
    {
        uninstallDecorations();
        super.uninstallUI(c);
        this.rootPane = null;
    }

    @Override
    public void propertyChange(PropertyChangeEvent e)
    {
        super.propertyChange(e);
        String name = e.getPropertyName();
        if ("windowDecorationStyle".equals(name))
        {
            uninstallDecorations();
            if (this.rootPane.getWindowDecorationStyle() != JRootPane.NONE)
            {
                installDecorations();
            }
        }
        else if ("ancestor".equals(name))
        {
            attachToWindow();
        }
        else if (VioletStyle.TITLE_BAR_SHOW_TITLE.equals(name) && this.titlePane != null)
        {
            this.titlePane.repaint();
        }
    }

    private void installDecorations()
    {
        if (this.titlePane != null)
        {
            return;
        }
        this.titlePane = new TitlePane();
        this.rootPane.getLayeredPane().add(this.titlePane, JLayeredPane.FRAME_CONTENT_LAYER, -1);
        java.awt.LayoutManager layout = this.rootPane.getLayout();
        if (layout instanceof LayoutManager2 && !(layout instanceof DecoratedLayout))
        {
            this.formerLayout = (LayoutManager2) layout;
        }
        this.rootPane.setLayout(new DecoratedLayout());
        if (this.rootPane.getBorder() == null || this.rootPane.getBorder() instanceof UIResource)
        {
            this.rootPane.setBorder(new WindowBorder());
        }
        this.resizer = new Resizer();
        attachToWindow();
        this.rootPane.revalidate();
    }

    private void uninstallDecorations()
    {
        if (this.titlePane == null)
        {
            return;
        }
        detachFromWindow();
        if (this.resizer != null)
        {
            this.resizer.uninstall();
            this.resizer = null;
        }
        this.rootPane.getLayeredPane().remove(this.titlePane);
        this.titlePane = null;
        if (this.rootPane.getBorder() instanceof WindowBorder)
        {
            this.rootPane.setBorder(null);
        }
        if (this.formerLayout != null)
        {
            this.rootPane.setLayout(this.formerLayout);
            this.formerLayout = null;
        }
        this.rootPane.revalidate();
    }

    private void attachToWindow()
    {
        if (this.titlePane == null)
        {
            return;
        }
        Window w = SwingUtilities.getWindowAncestor(this.rootPane);
        if (w == this.window)
        {
            return;
        }
        detachFromWindow();
        this.window = w;
        if (w != null)
        {
            w.addWindowListener(this.windowListener);
            w.addWindowStateListener(this.windowListener);
            w.addComponentListener(this.boundsListener);
            updateMaximizedBounds();
            updateState();
        }
    }

    private void detachFromWindow()
    {
        if (this.window != null)
        {
            this.window.removeWindowListener(this.windowListener);
            this.window.removeWindowStateListener(this.windowListener);
            this.window.removeComponentListener(this.boundsListener);
            this.window = null;
        }
    }

    private boolean isMaximized()
    {
        return this.window instanceof Frame && (((Frame) this.window).getExtendedState() & Frame.MAXIMIZED_BOTH) == Frame.MAXIMIZED_BOTH;
    }

    private boolean isFullScreen()
    {
        if (this.window == null || this.window.getGraphicsConfiguration() == null)
        {
            return false;
        }
        return this.window.getGraphicsConfiguration().getDevice().getFullScreenWindow() == this.window;
    }

    private boolean isResizable()
    {
        if (this.window instanceof Frame)
        {
            return ((Frame) this.window).isResizable();
        }
        return this.window instanceof Dialog && ((Dialog) this.window).isResizable();
    }

    private void updateState()
    {
        if (this.titlePane == null)
        {
            return;
        }
        this.titlePane.updateButtons();
        if (this.resizer != null)
        {
            this.resizer.setEnabled(isResizable() && !isMaximized() && !isFullScreen());
        }
        this.rootPane.revalidate();
        this.rootPane.repaint();
    }

    private void repaintDecorations()
    {
        if (this.titlePane != null)
        {
            this.titlePane.repaint();
            this.rootPane.repaint();
        }
    }

    /**
     * An undecorated frame maximized by the system would cover the task bar: maximized bounds stop at the usable area of its screen
     */
    private void updateMaximizedBounds()
    {
        if (!(this.window instanceof Frame))
        {
            return;
        }
        GraphicsConfiguration gc = this.window.getGraphicsConfiguration();
        if (gc == null)
        {
            return;
        }
        Rectangle screen = gc.getBounds();
        Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(gc);
        Rectangle usable = new Rectangle(screen.x + insets.left, screen.y + insets.top, screen.width - insets.left - insets.right,
                screen.height - insets.top - insets.bottom);
        Frame frame = (Frame) this.window;
        if (!usable.equals(frame.getMaximizedBounds()))
        {
            frame.setMaximizedBounds(usable);
        }
    }

    private void toggleMaximized()
    {
        if (!(this.window instanceof Frame) || !isResizable())
        {
            return;
        }
        Frame frame = (Frame) this.window;
        updateMaximizedBounds();
        frame.setExtendedState(isMaximized() ? frame.getExtendedState() & ~Frame.MAXIMIZED_BOTH : frame.getExtendedState() | Frame.MAXIMIZED_BOTH);
    }

    private boolean isActive()
    {
        return this.window == null || this.window.isActive();
    }

    // ------------------------------------------------------------------ layout

    private int getTitleHeight()
    {
        if (this.titlePane == null || isFullScreen())
        {
            return 0;
        }
        int height = VioletStyle.scale(30);
        JMenuBar menuBar = this.rootPane.getJMenuBar();
        if (menuBar != null && menuBar.isVisible())
        {
            height = Math.max(height, menuBar.getPreferredSize().height);
        }
        return height;
    }

    /**
     * Title bar on top, the menu bar inside it between the icon and the window buttons, the content below
     */
    private class DecoratedLayout implements LayoutManager2
    {
        @Override
        public void addLayoutComponent(String name, Component comp)
        {
        }

        @Override
        public void addLayoutComponent(Component comp, Object constraints)
        {
        }

        @Override
        public void removeLayoutComponent(Component comp)
        {
        }

        private Dimension size(Container parent, boolean preferred)
        {
            Insets insets = parent.getInsets();
            Container content = VioletRootPaneUI.this.rootPane.getContentPane();
            Dimension c = content == null ? new Dimension() : preferred ? content.getPreferredSize() : content.getMinimumSize();
            JMenuBar menuBar = VioletRootPaneUI.this.rootPane.getJMenuBar();
            int titleWidth = VioletStyle.scale(44) * 3;
            if (menuBar != null && menuBar.isVisible())
            {
                titleWidth += preferred ? menuBar.getPreferredSize().width : menuBar.getMinimumSize().width;
            }
            return new Dimension(Math.max(c.width, titleWidth) + insets.left + insets.right, c.height + getTitleHeight() + insets.top + insets.bottom);
        }

        @Override
        public Dimension preferredLayoutSize(Container parent)
        {
            return size(parent, true);
        }

        @Override
        public Dimension minimumLayoutSize(Container parent)
        {
            return size(parent, false);
        }

        @Override
        public Dimension maximumLayoutSize(Container target)
        {
            return new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE);
        }

        @Override
        public void layoutContainer(Container parent)
        {
            JRootPane root = VioletRootPaneUI.this.rootPane;
            Insets insets = parent.getInsets();
            int w = parent.getWidth() - insets.left - insets.right;
            int h = parent.getHeight() - insets.top - insets.bottom;
            if (root.getLayeredPane() != null)
            {
                root.getLayeredPane().setBounds(insets.left, insets.top, w, h);
            }
            if (root.getGlassPane() != null)
            {
                root.getGlassPane().setBounds(insets.left, insets.top, w, h);
            }
            int titleHeight = getTitleHeight();
            TitlePane title = VioletRootPaneUI.this.titlePane;
            if (title != null)
            {
                // Under the menu bar, which JRootPane adds later in the same layer
                JLayeredPane layered = root.getLayeredPane();
                if (layered.getPosition(title) != layered.getComponentCountInLayer(JLayeredPane.FRAME_CONTENT_LAYER) - 1)
                {
                    layered.moveToBack(title);
                }
                title.listenToMenuBar();
                title.setVisible(titleHeight > 0);
                title.setBounds(0, 0, w, titleHeight);
            }
            JMenuBar menuBar = root.getJMenuBar();
            int contentY = titleHeight;
            if (menuBar != null && menuBar.isVisible())
            {
                if (titleHeight > 0 && title != null)
                {
                    int left = title.getMenuBarLeft();
                    menuBar.setBounds(left, 0, Math.max(0, title.getButtonsLeft() - left), titleHeight);
                }
                else
                {
                    int mh = menuBar.getPreferredSize().height;
                    menuBar.setBounds(0, 0, w, mh);
                    contentY = mh;
                }
            }
            if (root.getContentPane() != null)
            {
                root.getContentPane().setBounds(0, contentY, w, Math.max(0, h - contentY));
            }
            if (VioletRootPaneUI.this.resizer != null)
            {
                VioletRootPaneUI.this.resizer.layout(w, h);
            }
        }

        @Override
        public float getLayoutAlignmentX(Container target)
        {
            return 0;
        }

        @Override
        public float getLayoutAlignmentY(Container target)
        {
            return 0;
        }

        @Override
        public void invalidateLayout(Container target)
        {
        }
    }

    // ------------------------------------------------------------------ title bar

    private class TitlePane extends JComponent
    {
        private final JButton iconify = new WindowButton('_');
        private final JButton maximize = new WindowButton('m');
        private final JButton close = new WindowButton('x');
        private Point dragOffset;
        private final MouseAdapter dragger = new MouseAdapter()
        {
            @Override
            public void mousePressed(MouseEvent e)
            {
                if (SwingUtilities.isLeftMouseButton(e) && VioletRootPaneUI.this.window != null)
                {
                    TitlePane.this.dragOffset = e.getLocationOnScreen();
                    Point location = VioletRootPaneUI.this.window.getLocation();
                    TitlePane.this.dragOffset.translate(-location.x, -location.y);
                }
            }

            @Override
            public void mouseDragged(MouseEvent e)
            {
                Window w = VioletRootPaneUI.this.window;
                if (TitlePane.this.dragOffset == null || w == null || isFullScreen())
                {
                    return;
                }
                Point screen = e.getLocationOnScreen();
                if (isMaximized())
                {
                    // Restored under the mouse, at the same proportion of its width
                    Frame frame = (Frame) w;
                    int formerWidth = w.getWidth();
                    frame.setExtendedState(frame.getExtendedState() & ~Frame.MAXIMIZED_BOTH);
                    int width = w.getWidth();
                    int x = TitlePane.this.dragOffset.x * width / Math.max(1, formerWidth);
                    TitlePane.this.dragOffset = new Point(x, TitlePane.this.dragOffset.y);
                }
                w.setLocation(screen.x - TitlePane.this.dragOffset.x, screen.y - TitlePane.this.dragOffset.y);
            }

            @Override
            public void mouseReleased(MouseEvent e)
            {
                TitlePane.this.dragOffset = null;
            }

            @Override
            public void mouseClicked(MouseEvent e)
            {
                if (SwingUtilities.isLeftMouseButton(e) && e.getClickCount() == 2)
                {
                    toggleMaximized();
                }
            }
        };
        private JMenuBar listenedMenuBar;

        TitlePane()
        {
            setOpaque(true);
            setLayout(null);
            add(this.iconify);
            add(this.maximize);
            add(this.close);
            this.iconify.addActionListener(e -> {
                if (VioletRootPaneUI.this.window instanceof Frame)
                {
                    Frame frame = (Frame) VioletRootPaneUI.this.window;
                    frame.setExtendedState(frame.getExtendedState() | Frame.ICONIFIED);
                }
            });
            this.maximize.addActionListener(e -> toggleMaximized());
            this.close.addActionListener(e -> {
                Window w = VioletRootPaneUI.this.window;
                if (w != null)
                {
                    w.dispatchEvent(new WindowEvent(w, WindowEvent.WINDOW_CLOSING));
                }
            });
            addMouseListener(this.dragger);
            addMouseMotionListener(this.dragger);
        }

        void updateButtons()
        {
            boolean frame = VioletRootPaneUI.this.window instanceof Frame;
            this.iconify.setVisible(frame);
            this.maximize.setVisible(frame && isResizable());
            ((WindowButton) this.maximize).setSymbol(isMaximized() ? 'r' : 'm');
            listenToMenuBar();
            revalidate();
            repaint();
        }

        /** The empty parts of the menu bar drag the window too */
        void listenToMenuBar()
        {
            JMenuBar menuBar = VioletRootPaneUI.this.rootPane.getJMenuBar();
            if (menuBar != this.listenedMenuBar)
            {
                if (this.listenedMenuBar != null)
                {
                    this.listenedMenuBar.removeMouseListener(this.dragger);
                    this.listenedMenuBar.removeMouseMotionListener(this.dragger);
                }
                this.listenedMenuBar = menuBar;
                if (menuBar != null)
                {
                    menuBar.addMouseListener(this.dragger);
                    menuBar.addMouseMotionListener(this.dragger);
                }
            }
        }

        int getButtonsLeft()
        {
            int x = getWidth();
            for (JButton b : new JButton[] { this.iconify, this.maximize, this.close })
            {
                if (b.isVisible())
                {
                    x -= VioletStyle.scale(44);
                }
            }
            return x;
        }

        int getMenuBarLeft()
        {
            Image icon = getIcon();
            return icon != null ? VioletStyle.scale(32) : 0;
        }

        private Image getIcon()
        {
            boolean frame = VioletRootPaneUI.this.window instanceof Frame;
            if (!UIManager.getBoolean("TitlePane.showIcon") || VioletRootPaneUI.this.window == null)
            {
                return null;
            }
            List<Image> images = VioletRootPaneUI.this.window.getIconImages();
            if ((images == null || images.isEmpty()) && !frame && VioletRootPaneUI.this.window.getOwner() != null)
            {
                images = VioletRootPaneUI.this.window.getOwner().getIconImages();
            }
            return images == null || images.isEmpty() ? null : images.get(0);
        }

        @Override
        public void doLayout()
        {
            int x = getWidth();
            int h = getHeight();
            int bw = VioletStyle.scale(44);
            for (JButton b : new JButton[] { this.close, this.maximize, this.iconify })
            {
                if (b.isVisible())
                {
                    x -= bw;
                    b.setBounds(x, 0, bw, h);
                }
            }
        }

        @Override
        protected void paintComponent(Graphics g)
        {
            boolean active = isActive();
            g.setColor(UIManager.getColor(active ? "TitlePane.background" : "TitlePane.inactiveBackground"));
            g.fillRect(0, 0, getWidth(), getHeight());
            Image icon = getIcon();
            int x = VioletStyle.scale(8);
            if (icon != null)
            {
                int size = VioletStyle.scale(16);
                Graphics2D g2 = VioletStyle.createGraphics(g);
                g2.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g2.drawImage(icon, x, (getHeight() - size) / 2, size, size, null);
                g2.dispose();
                x = VioletStyle.scale(32);
            }
            JMenuBar menuBar = VioletRootPaneUI.this.rootPane.getJMenuBar();
            boolean showTitle = !Boolean.FALSE.equals(VioletRootPaneUI.this.rootPane.getClientProperty(VioletStyle.TITLE_BAR_SHOW_TITLE));
            if (showTitle && (menuBar == null || !menuBar.isVisible()))
            {
                String title = getTitle();
                if (title != null && !title.isEmpty())
                {
                    g.setFont(UIManager.getFont("Label.font"));
                    g.setColor(UIManager.getColor(active ? "TitlePane.foreground" : "TitlePane.inactiveForeground"));
                    java.awt.FontMetrics fm = g.getFontMetrics();
                    String clipped = clip(title, fm, getButtonsLeft() - x - VioletStyle.scale(8));
                    BasicGraphicsUtils.drawString(this, (Graphics2D) g, clipped, x, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                }
            }
        }

        private String clip(String text, java.awt.FontMetrics fm, int width)
        {
            if (fm.stringWidth(text) <= width)
            {
                return text;
            }
            String ellipsis = "…";
            for (int n = text.length() - 1; n > 0; n--)
            {
                String s = text.substring(0, n) + ellipsis;
                if (fm.stringWidth(s) <= width)
                {
                    return s;
                }
            }
            return ellipsis;
        }

        private String getTitle()
        {
            Window w = VioletRootPaneUI.this.window;
            if (w instanceof Frame)
            {
                return ((Frame) w).getTitle();
            }
            if (w instanceof Dialog)
            {
                return ((Dialog) w).getTitle();
            }
            return null;
        }
    }

    /**
     * Minimize, maximize, restore and close buttons of the title bar
     */
    private class WindowButton extends JButton implements UIResource
    {
        private char symbol;

        WindowButton(char symbol)
        {
            this.symbol = symbol;
            setFocusable(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setRolloverEnabled(true);
        }

        void setSymbol(char symbol)
        {
            if (this.symbol != symbol)
            {
                this.symbol = symbol;
                repaint();
            }
        }

        @Override
        public void updateUI()
        {
            setUI(new BasicButtonUI());
        }

        @Override
        protected void paintComponent(Graphics g)
        {
            boolean closing = this.symbol == 'x';
            Color background = null;
            Color foreground = UIManager.getColor(isActive() ? "TitlePane.foreground" : "TitlePane.inactiveForeground");
            if (getModel().isPressed() && getModel().isArmed())
            {
                background = UIManager.getColor(closing ? "TitlePane.closePressedBackground" : "TitlePane.buttonPressedBackground");
                foreground = closing ? UIManager.getColor("TitlePane.closeHoverForeground") : foreground;
            }
            else if (getModel().isRollover())
            {
                background = UIManager.getColor(closing ? "TitlePane.closeHoverBackground" : "TitlePane.buttonHoverBackground");
                foreground = closing ? UIManager.getColor("TitlePane.closeHoverForeground") : foreground;
            }
            if (background != null)
            {
                g.setColor(background);
                g.fillRect(0, 0, getWidth(), getHeight());
            }
            setForeground(foreground);
            VioletIcons.WindowIcon icon = new VioletIcons.WindowIcon(this.symbol);
            icon.paintIcon(this, g, (getWidth() - icon.getIconWidth()) / 2, (getHeight() - icon.getIconHeight()) / 2);
        }
    }

    // ------------------------------------------------------------------ border and resizing

    /** A thin line around a window that isn't maximized */
    private class WindowBorder extends AbstractBorder implements UIResource
    {
        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height)
        {
            if (isMaximized() || isFullScreen())
            {
                return;
            }
            g.setColor(UIManager.getColor(isActive() ? "RootPane.activeBorderColor" : "RootPane.inactiveBorderColor"));
            g.drawRect(x, y, width - 1, height - 1);
        }

        @Override
        public Insets getBorderInsets(Component c, Insets insets)
        {
            int line = isMaximized() || isFullScreen() ? 0 : 1;
            insets.set(line, line, line, line);
            return insets;
        }
    }

    /**
     * Invisible strips along the edges of the window, upon its content, that resize it
     */
    private class Resizer
    {
        private final Edge[] edges = { new Edge(Cursor.N_RESIZE_CURSOR), new Edge(Cursor.S_RESIZE_CURSOR), new Edge(Cursor.W_RESIZE_CURSOR),
                new Edge(Cursor.E_RESIZE_CURSOR) };
        private boolean enabled = true;

        Resizer()
        {
            for (Edge edge : this.edges)
            {
                VioletRootPaneUI.this.rootPane.getLayeredPane().add(edge, Integer.valueOf(JLayeredPane.DRAG_LAYER + 1));
            }
        }

        void uninstall()
        {
            for (Edge edge : this.edges)
            {
                Container parent = edge.getParent();
                if (parent != null)
                {
                    parent.remove(edge);
                }
            }
        }

        void setEnabled(boolean enabled)
        {
            this.enabled = enabled;
            for (Edge edge : this.edges)
            {
                edge.setVisible(enabled);
            }
        }

        void layout(int w, int h)
        {
            int t = VioletStyle.scale(5);
            this.edges[0].setBounds(0, 0, w, t);
            this.edges[1].setBounds(0, h - t, w, t);
            this.edges[2].setBounds(0, t, t, h - t * 2);
            this.edges[3].setBounds(w - t, t, t, h - t * 2);
            for (Edge edge : this.edges)
            {
                edge.setVisible(this.enabled);
            }
        }
    }

    private class Edge extends JComponent
    {
        private final int side;
        private int direction;
        private Point pressScreen;
        private Rectangle pressBounds;

        Edge(int side)
        {
            this.side = side;
            MouseAdapter mouse = new MouseAdapter()
            {
                @Override
                public void mouseMoved(MouseEvent e)
                {
                    setCursor(Cursor.getPredefinedCursor(getDirection(e.getX(), e.getY())));
                }

                @Override
                public void mousePressed(MouseEvent e)
                {
                    if (VioletRootPaneUI.this.window == null)
                    {
                        return;
                    }
                    Edge.this.direction = getDirection(e.getX(), e.getY());
                    Edge.this.pressScreen = e.getLocationOnScreen();
                    Edge.this.pressBounds = VioletRootPaneUI.this.window.getBounds();
                }

                @Override
                public void mouseDragged(MouseEvent e)
                {
                    if (Edge.this.pressScreen != null)
                    {
                        resize(e.getLocationOnScreen());
                    }
                }

                @Override
                public void mouseReleased(MouseEvent e)
                {
                    Edge.this.pressScreen = null;
                }
            };
            addMouseListener(mouse);
            addMouseMotionListener(mouse);
        }

        /** @return the cursor of the edge, a corner one within 16 pixels of a corner of the window */
        private int getDirection(int x, int y)
        {
            Point p = SwingUtilities.convertPoint(this, x, y, VioletRootPaneUI.this.rootPane.getLayeredPane());
            int w = VioletRootPaneUI.this.rootPane.getLayeredPane().getWidth();
            int h = VioletRootPaneUI.this.rootPane.getLayeredPane().getHeight();
            int corner = VioletStyle.scale(16);
            boolean top = p.y < corner, bottom = p.y >= h - corner, left = p.x < corner, right = p.x >= w - corner;
            if (top && left)
            {
                return Cursor.NW_RESIZE_CURSOR;
            }
            if (top && right)
            {
                return Cursor.NE_RESIZE_CURSOR;
            }
            if (bottom && left)
            {
                return Cursor.SW_RESIZE_CURSOR;
            }
            if (bottom && right)
            {
                return Cursor.SE_RESIZE_CURSOR;
            }
            return this.side;
        }

        private void resize(Point screen)
        {
            Window w = VioletRootPaneUI.this.window;
            int dx = screen.x - this.pressScreen.x, dy = screen.y - this.pressScreen.y;
            Rectangle r = new Rectangle(this.pressBounds);
            Dimension min = w.getMinimumSize();
            int minW = Math.max(min.width, VioletStyle.scale(200)), minH = Math.max(min.height, VioletStyle.scale(100));
            boolean north = this.direction == Cursor.N_RESIZE_CURSOR || this.direction == Cursor.NW_RESIZE_CURSOR || this.direction == Cursor.NE_RESIZE_CURSOR;
            boolean south = this.direction == Cursor.S_RESIZE_CURSOR || this.direction == Cursor.SW_RESIZE_CURSOR || this.direction == Cursor.SE_RESIZE_CURSOR;
            boolean west = this.direction == Cursor.W_RESIZE_CURSOR || this.direction == Cursor.NW_RESIZE_CURSOR || this.direction == Cursor.SW_RESIZE_CURSOR;
            boolean east = this.direction == Cursor.E_RESIZE_CURSOR || this.direction == Cursor.NE_RESIZE_CURSOR || this.direction == Cursor.SE_RESIZE_CURSOR;
            if (north)
            {
                int height = Math.max(minH, r.height - dy);
                r.y += r.height - height;
                r.height = height;
            }
            if (south)
            {
                r.height = Math.max(minH, r.height + dy);
            }
            if (west)
            {
                int width = Math.max(minW, r.width - dx);
                r.x += r.width - width;
                r.width = width;
            }
            if (east)
            {
                r.width = Math.max(minW, r.width + dx);
            }
            w.setBounds(r);
            w.validate();
        }
    }
}
