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
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JProgressBar;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JSlider;
import javax.swing.JTable;
import javax.swing.JViewport;
import javax.swing.LookAndFeel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.AbstractBorder;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.UIResource;
import javax.swing.plaf.basic.BasicCheckBoxUI;
import javax.swing.plaf.basic.BasicGraphicsUtils;
import javax.swing.plaf.basic.BasicLabelUI;
import javax.swing.plaf.basic.BasicListUI;
import javax.swing.plaf.basic.BasicOptionPaneUI;
import javax.swing.plaf.basic.BasicPopupMenuSeparatorUI;
import javax.swing.plaf.basic.BasicProgressBarUI;
import javax.swing.plaf.basic.BasicRadioButtonUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicScrollPaneUI;
import javax.swing.plaf.basic.BasicSeparatorUI;
import javax.swing.plaf.basic.BasicSliderUI;
import javax.swing.plaf.basic.BasicTableHeaderUI;
import javax.swing.plaf.basic.BasicTableUI;
import javax.swing.plaf.basic.BasicToolTipUI;
import javax.swing.text.JTextComponent;

/**
 * The smaller delegates of the look and feel
 */
public final class VioletMiscUI
{

    private VioletMiscUI()
    {
    }

    // ------------------------------------------------------------------ check boxes, radio buttons, labels

    static void paintToggleText(Graphics g, AbstractButton b, Rectangle textRect, String text, String prefix)
    {
        FontMetrics fm = b.getFontMetrics(b.getFont());
        Color fg = b.isEnabled() ? b.getForeground() : UIManager.getColor(prefix + "disabledText");
        g.setColor(fg);
        BasicGraphicsUtils.drawStringUnderlineCharAt(b, (Graphics2D) g, text, VioletStyle.getShownMnemonicIndex(b.getDisplayedMnemonicIndex()),
                textRect.x, textRect.y + fm.getAscent());
    }

    public static class CheckBoxUI extends BasicCheckBoxUI
    {
        public static ComponentUI createUI(JComponent c)
        {
            return new CheckBoxUI();
        }

        @Override
        protected void installDefaults(AbstractButton b)
        {
            super.installDefaults(b);
            LookAndFeel.installProperty(b, "opaque", Boolean.FALSE);
        }

        @Override
        protected void paintText(Graphics g, AbstractButton b, Rectangle textRect, String text)
        {
            paintToggleText(g, b, textRect, text, getPropertyPrefix());
        }

        @Override
        protected void paintFocus(Graphics g, Rectangle textRect, Dimension size)
        {
            // The icon tells it
        }
    }

    public static class RadioButtonUI extends BasicRadioButtonUI
    {
        public static ComponentUI createUI(JComponent c)
        {
            return new RadioButtonUI();
        }

        @Override
        protected void installDefaults(AbstractButton b)
        {
            super.installDefaults(b);
            LookAndFeel.installProperty(b, "opaque", Boolean.FALSE);
        }

        @Override
        protected void paintText(Graphics g, AbstractButton b, Rectangle textRect, String text)
        {
            paintToggleText(g, b, textRect, text, getPropertyPrefix());
        }

        @Override
        protected void paintFocus(Graphics g, Rectangle textRect, Dimension size)
        {
            // The icon tells it
        }
    }

    public static class LabelUI extends BasicLabelUI
    {
        private static final LabelUI INSTANCE = new LabelUI();

        public static ComponentUI createUI(JComponent c)
        {
            return INSTANCE;
        }

        @Override
        protected void paintEnabledText(JLabel l, Graphics g, String s, int textX, int textY)
        {
            g.setColor(l.getForeground());
            BasicGraphicsUtils.drawStringUnderlineCharAt(l, (Graphics2D) g, s, VioletStyle.getShownMnemonicIndex(l.getDisplayedMnemonicIndex()),
                    textX, textY);
        }

        @Override
        protected void paintDisabledText(JLabel l, Graphics g, String s, int textX, int textY)
        {
            g.setColor(UIManager.getColor("Label.disabledForeground"));
            BasicGraphicsUtils.drawStringUnderlineCharAt(l, (Graphics2D) g, s, VioletStyle.getShownMnemonicIndex(l.getDisplayedMnemonicIndex()),
                    textX, textY);
        }
    }

    // ------------------------------------------------------------------ slider and progress bar

    public static class SliderUI extends BasicSliderUI
    {
        private boolean hover;

        public SliderUI()
        {
            super(null);
        }

        public static ComponentUI createUI(JComponent c)
        {
            return new SliderUI();
        }

        private final MouseAdapter hoverListener = new MouseAdapter()
        {
            @Override
            public void mouseMoved(MouseEvent e)
            {
                setHover(SliderUI.this.thumbRect.contains(e.getPoint()));
            }

            @Override
            public void mouseExited(MouseEvent e)
            {
                setHover(false);
            }
        };

        private void setHover(boolean hover)
        {
            if (this.hover != hover)
            {
                this.hover = hover;
                this.slider.repaint();
            }
        }

        @Override
        protected void installListeners(JSlider slider)
        {
            super.installListeners(slider);
            slider.addMouseListener(this.hoverListener);
            slider.addMouseMotionListener(this.hoverListener);
        }

        @Override
        protected void uninstallListeners(JSlider slider)
        {
            slider.removeMouseListener(this.hoverListener);
            slider.removeMouseMotionListener(this.hoverListener);
            super.uninstallListeners(slider);
        }

        /** Room for a focus ring around the thumb, as the track ends leave it */
        private static final int FOCUS_WIDTH = 4;

        @Override
        protected Dimension getThumbSize()
        {
            int size = VioletStyle.scale(12 + FOCUS_WIDTH * 2);
            return new Dimension(size, size);
        }

        @Override
        public void paintTrack(Graphics g)
        {
            Graphics2D g2 = VioletStyle.createGraphics(g);
            float tw = VioletStyle.scale(2f);
            boolean enabled = this.slider.isEnabled();
            Color track = UIManager.getColor(enabled ? "Slider.trackColor" : "Slider.disabledTrackColor");
            Color value = UIManager.getColor(enabled ? "Slider.trackValueColor" : "Slider.disabledTrackColor");
            Rectangle r = this.trackRect;
            if (this.slider.getOrientation() == SwingConstants.HORIZONTAL)
            {
                float y = r.y + (r.height - tw) / 2f;
                int thumbCenter = this.thumbRect.x + this.thumbRect.width / 2;
                boolean ltr = this.slider.getComponentOrientation().isLeftToRight() ^ this.slider.getInverted();
                g2.setColor(track);
                g2.fill(VioletStyle.roundRect(r.x, y, r.width, tw, tw));
                g2.setColor(value);
                if (ltr)
                {
                    g2.fill(VioletStyle.roundRect(r.x, y, thumbCenter - r.x, tw, tw));
                }
                else
                {
                    g2.fill(VioletStyle.roundRect(thumbCenter, y, r.x + r.width - thumbCenter, tw, tw));
                }
            }
            else
            {
                float x = r.x + (r.width - tw) / 2f;
                int thumbCenter = this.thumbRect.y + this.thumbRect.height / 2;
                g2.setColor(track);
                g2.fill(VioletStyle.roundRect(x, r.y, tw, r.height, tw));
                g2.setColor(value);
                if (!this.slider.getInverted())
                {
                    g2.fill(VioletStyle.roundRect(x, thumbCenter, tw, r.y + r.height - thumbCenter, tw));
                }
                else
                {
                    g2.fill(VioletStyle.roundRect(x, r.y, tw, thumbCenter - r.y, tw));
                }
            }
            g2.dispose();
        }

        @Override
        public void paintThumb(Graphics g)
        {
            Graphics2D g2 = VioletStyle.createGraphics(g);
            String key = !this.slider.isEnabled() ? "Slider.disabledThumbColor" : isDragging() ? "Slider.pressedThumbColor"
                    : this.hover ? "Slider.hoverThumbColor" : "Slider.thumbColor";
            Color color = UIManager.getColor(key);
            g2.setColor(color != null ? color : UIManager.getColor("Slider.disabledTrackColor"));
            Rectangle r = this.thumbRect;
            float f = VioletStyle.scale((float) FOCUS_WIDTH);
            g2.fill(new java.awt.geom.Ellipse2D.Float(r.x + f, r.y + f, r.width - f * 2, r.height - f * 2));
            g2.dispose();
        }

        @Override
        public void paintFocus(Graphics g)
        {
            // The thumb tells it
        }
    }

    public static class ProgressBarUI extends BasicProgressBarUI
    {
        public static ComponentUI createUI(JComponent c)
        {
            return new ProgressBarUI();
        }

        @Override
        protected void installDefaults()
        {
            super.installDefaults();
            LookAndFeel.installProperty(this.progressBar, "opaque", Boolean.FALSE);
        }

        @Override
        protected void paintDeterminate(Graphics g, JComponent c)
        {
            Insets b = this.progressBar.getInsets();
            int w = this.progressBar.getWidth() - b.left - b.right;
            int h = this.progressBar.getHeight() - b.top - b.bottom;
            Graphics2D g2 = VioletStyle.createGraphics(g);
            boolean horizontal = this.progressBar.getOrientation() == JProgressBar.HORIZONTAL;
            float arc = Math.min(VioletStyle.scale(4f), horizontal ? h : w);
            g2.setColor(this.progressBar.getBackground());
            g2.fill(VioletStyle.roundRect(b.left, b.top, w, h, arc));
            int amount = getAmountFull(b, w, h);
            g2.setColor(this.progressBar.getForeground());
            if (horizontal)
            {
                boolean ltr = this.progressBar.getComponentOrientation().isLeftToRight();
                g2.fill(VioletStyle.roundRect(ltr ? b.left : b.left + w - amount, b.top, amount, h, arc));
            }
            else
            {
                g2.fill(VioletStyle.roundRect(b.left, b.top + h - amount, w, amount, arc));
            }
            g2.dispose();
            if (this.progressBar.isStringPainted())
            {
                paintString(g, b.left, b.top, w, h, amount, b);
            }
        }

        @Override
        protected void paintIndeterminate(Graphics g, JComponent c)
        {
            Insets b = this.progressBar.getInsets();
            int w = this.progressBar.getWidth() - b.left - b.right;
            int h = this.progressBar.getHeight() - b.top - b.bottom;
            Graphics2D g2 = VioletStyle.createGraphics(g);
            boolean horizontal = this.progressBar.getOrientation() == JProgressBar.HORIZONTAL;
            float arc = Math.min(VioletStyle.scale(4f), horizontal ? h : w);
            g2.setColor(this.progressBar.getBackground());
            g2.fill(VioletStyle.roundRect(b.left, b.top, w, h, arc));
            this.boxRect = getBox(this.boxRect);
            if (this.boxRect != null)
            {
                g2.setColor(this.progressBar.getForeground());
                g2.fill(VioletStyle.roundRect(this.boxRect.x, this.boxRect.y, this.boxRect.width, this.boxRect.height, arc));
            }
            g2.dispose();
        }

        @Override
        protected Color getSelectionBackground()
        {
            return UIManager.getColor("ProgressBar.selectionBackground");
        }

        @Override
        protected Color getSelectionForeground()
        {
            return UIManager.getColor("ProgressBar.selectionForeground");
        }
    }

    // ------------------------------------------------------------------ scroll bars and panes

    public static class ScrollBarUI extends BasicScrollBarUI
    {
        private boolean hoverTrack;

        public static ComponentUI createUI(JComponent c)
        {
            return new ScrollBarUI();
        }

        private final MouseAdapter hoverListener = new MouseAdapter()
        {
            @Override
            public void mouseEntered(MouseEvent e)
            {
                setHoverTrack(true);
            }

            @Override
            public void mouseExited(MouseEvent e)
            {
                setHoverTrack(false);
            }
        };

        private void setHoverTrack(boolean hover)
        {
            if (this.hoverTrack != hover)
            {
                this.hoverTrack = hover;
                this.scrollbar.repaint();
            }
        }

        @Override
        protected void installDefaults()
        {
            super.installDefaults();
            this.scrollBarWidth = VioletStyle.scale(VioletStyle.getInt("ScrollBar.width", 10));
            this.minimumThumbSize = new Dimension(VioletStyle.scale(10), VioletStyle.scale(10));
        }

        @Override
        protected void installListeners()
        {
            super.installListeners();
            this.scrollbar.addMouseListener(this.hoverListener);
        }

        @Override
        protected void uninstallListeners()
        {
            this.scrollbar.removeMouseListener(this.hoverListener);
            super.uninstallListeners();
        }

        @Override
        protected JButton createDecreaseButton(int orientation)
        {
            return new NoButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation)
        {
            return new NoButton();
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds)
        {
            Color color = UIManager.getColor(this.hoverTrack ? "ScrollBar.hoverTrackColor" : "ScrollBar.track");
            Color own = c.getBackground();
            if (own != null && !(own instanceof UIResource))
            {
                color = own;
            }
            g.setColor(color);
            g.fillRect(0, 0, c.getWidth(), c.getHeight());
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle thumbBounds)
        {
            if (thumbBounds.isEmpty() || !this.scrollbar.isEnabled())
            {
                return;
            }
            String key = this.isDragging ? "ScrollBar.pressedThumbColor" : isThumbRollover() ? "ScrollBar.hoverThumbColor" : "ScrollBar.thumb";
            g.setColor(UIManager.getColor(key));
            g.fillRect(thumbBounds.x, thumbBounds.y, thumbBounds.width, thumbBounds.height);
        }

        @Override
        public Dimension getPreferredSize(JComponent c)
        {
            return this.scrollbar.getOrientation() == JScrollBar.VERTICAL ? new Dimension(this.scrollBarWidth, 48)
                    : new Dimension(48, this.scrollBarWidth);
        }

        @Override
        protected void setThumbRollover(boolean active)
        {
            if (isThumbRollover() != active)
            {
                super.setThumbRollover(active);
                this.scrollbar.repaint();
            }
        }
    }

    private static class NoButton extends JButton implements UIResource
    {
        NoButton()
        {
            setFocusable(false);
            setRequestFocusEnabled(false);
        }

        @Override
        public Dimension getPreferredSize()
        {
            return new Dimension(0, 0);
        }

        @Override
        public Dimension getMinimumSize()
        {
            return new Dimension(0, 0);
        }

        @Override
        public Dimension getMaximumSize()
        {
            return new Dimension(0, 0);
        }
    }

    public static class ScrollPaneUI extends BasicScrollPaneUI
    {
        private final FocusListener repaintOnFocus = new FocusListener()
        {
            @Override
            public void focusGained(FocusEvent e)
            {
                ScrollPaneUI.this.scrollpane.repaint();
            }

            @Override
            public void focusLost(FocusEvent e)
            {
                ScrollPaneUI.this.scrollpane.repaint();
            }
        };

        private Component listenedView;

        public static ComponentUI createUI(JComponent c)
        {
            return new ScrollPaneUI();
        }

        @Override
        public void update(Graphics g, JComponent c)
        {
            JViewport viewport = this.scrollpane.getViewport();
            Component view = viewport != null ? viewport.getView() : null;
            if (view != this.listenedView)
            {
                if (this.listenedView != null)
                {
                    this.listenedView.removeFocusListener(this.repaintOnFocus);
                }
                this.listenedView = view;
                if (view != null)
                {
                    view.addFocusListener(this.repaintOnFocus);
                }
            }
            // The empty part of the view port takes the background of a table, a list or a text
            if (view instanceof JTable || view instanceof JList || view instanceof JTextComponent)
            {
                Color background = view.getBackground();
                if (background != null && viewport.getBackground() instanceof UIResource && !background.equals(viewport.getBackground()))
                {
                    viewport.setBackground(background instanceof UIResource ? background : new javax.swing.plaf.ColorUIResource(background));
                }
            }
            super.update(g, c);
        }

        @Override
        public void uninstallUI(JComponent c)
        {
            if (this.listenedView != null)
            {
                this.listenedView.removeFocusListener(this.repaintOnFocus);
                this.listenedView = null;
            }
            super.uninstallUI(c);
        }
    }

    /** A thin line around a scroll pane, colored when its view has the focus */
    public static class ScrollPaneBorder extends AbstractBorder implements UIResource
    {
        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height)
        {
            boolean focused = false;
            if (c instanceof JScrollPane && ((JScrollPane) c).getViewport() != null)
            {
                Component view = ((JScrollPane) c).getViewport().getView();
                focused = view instanceof JTextComponent && ((JTextComponent) view).isEditable() && VioletStyle.isFocused(view);
            }
            Color color = UIManager.getColor(!c.isEnabled() ? "Component.disabledBorderColor"
                    : focused ? "Component.focusedBorderColor" : "Component.borderColor");
            Graphics2D g2 = VioletStyle.createGraphics(g);
            VioletStyle.paintComponentBorder(g2, x, y, width, height, 0, color, focused, 1);
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c, Insets insets)
        {
            int line = VioletStyle.scale(1);
            insets.set(line, line, line, line);
            return insets;
        }
    }

    // ------------------------------------------------------------------ tables and lists

    /**
     * Gives the component the inactive selection colors while it hasn't the focus
     */
    private static class SelectionColors implements FocusListener
    {
        private final JComponent c;
        private final String prefix;

        SelectionColors(JComponent c, String prefix)
        {
            this.c = c;
            this.prefix = prefix;
        }

        @Override
        public void focusGained(FocusEvent e)
        {
            update(true);
        }

        @Override
        public void focusLost(FocusEvent e)
        {
            update(false);
        }

        void update(boolean focused)
        {
            Color bg = UIManager.getColor(this.prefix + (focused ? ".selectionBackground" : ".selectionInactiveBackground"));
            Color fg = UIManager.getColor(this.prefix + (focused ? ".selectionForeground" : ".selectionInactiveForeground"));
            if (this.c instanceof JTable)
            {
                JTable t = (JTable) this.c;
                if (t.getSelectionBackground() instanceof UIResource && bg != null)
                {
                    t.setSelectionBackground(bg);
                }
                if (t.getSelectionForeground() instanceof UIResource && fg != null)
                {
                    t.setSelectionForeground(fg);
                }
            }
            else if (this.c instanceof JList)
            {
                JList<?> l = (JList<?>) this.c;
                if (l.getSelectionBackground() instanceof UIResource && bg != null)
                {
                    l.setSelectionBackground(bg);
                }
                if (l.getSelectionForeground() instanceof UIResource && fg != null)
                {
                    l.setSelectionForeground(fg);
                }
            }
        }
    }

    public static class TableUI extends BasicTableUI
    {
        private SelectionColors selectionColors;

        public static ComponentUI createUI(JComponent c)
        {
            return new TableUI();
        }

        @Override
        protected void installDefaults()
        {
            super.installDefaults();
            int rowHeight = VioletStyle.scale(VioletStyle.getInt("Table.rowHeight", 20));
            LookAndFeel.installProperty(this.table, "rowHeight", rowHeight);
            this.table.setShowHorizontalLines(UIManager.getBoolean("Table.showHorizontalLines"));
            this.table.setShowVerticalLines(UIManager.getBoolean("Table.showVerticalLines"));
            Dimension spacing = (Dimension) UIManager.get("Table.intercellSpacing");
            if (spacing != null)
            {
                this.table.setIntercellSpacing(spacing);
            }
        }

        @Override
        protected void installListeners()
        {
            super.installListeners();
            this.selectionColors = new SelectionColors(this.table, "Table");
            this.table.addFocusListener(this.selectionColors);
            this.selectionColors.update(this.table.hasFocus());
        }

        @Override
        protected void uninstallListeners()
        {
            this.table.removeFocusListener(this.selectionColors);
            super.uninstallListeners();
        }
    }

    public static class TableHeaderUI extends BasicTableHeaderUI
    {
        public static ComponentUI createUI(JComponent c)
        {
            return new TableHeaderUI();
        }

        @Override
        public Dimension getPreferredSize(JComponent c)
        {
            Dimension size = super.getPreferredSize(c);
            if (size != null && size.height > 0)
            {
                size.height = Math.max(size.height, VioletStyle.scale(VioletStyle.getInt("TableHeader.height", 25)));
            }
            return size;
        }
    }

    /** Cell border of the table headers: a line between the columns and a line below them */
    public static class TableHeaderBorder extends AbstractBorder implements UIResource
    {
        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height)
        {
            int line = VioletStyle.scale(1);
            Component header = c.getParent() != null ? c.getParent().getParent() : null;
            boolean last = header != null && c.getX() + width >= header.getWidth() - 1;
            Color separator = UIManager.getColor("TableHeader.separatorColor");
            if (!last && separator != null)
            {
                g.setColor(separator);
                g.fillRect(x + width - line, y, line, height - line);
            }
            Color bottom = UIManager.getColor("TableHeader.bottomSeparatorColor");
            if (bottom != null)
            {
                g.setColor(bottom);
                g.fillRect(x, y + height - line, width, line);
            }
        }

        @Override
        public Insets getBorderInsets(Component c, Insets insets)
        {
            insets.set(VioletStyle.scale(2), VioletStyle.scale(3), VioletStyle.scale(2), VioletStyle.scale(3));
            return insets;
        }
    }

    public static class ListUI extends BasicListUI
    {
        private SelectionColors selectionColors;

        public static ComponentUI createUI(JComponent c)
        {
            return new ListUI();
        }

        @Override
        protected void installListeners()
        {
            super.installListeners();
            this.selectionColors = new SelectionColors(this.list, "List");
            this.list.addFocusListener(this.selectionColors);
            this.selectionColors.update(this.list.hasFocus());
        }

        @Override
        protected void uninstallListeners()
        {
            this.list.removeFocusListener(this.selectionColors);
            super.uninstallListeners();
        }
    }

    // ------------------------------------------------------------------ tool tips, separators, option panes

    public static class ToolTipUI extends BasicToolTipUI
    {
        public static ComponentUI createUI(JComponent c)
        {
            return new ToolTipUI();
        }
    }

    /** Line and padding of the tool tips */
    public static class ToolTipBorder extends AbstractBorder implements UIResource
    {
        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height)
        {
            int line = VioletStyle.scale(1);
            g.setColor(UIManager.getColor("ToolTip.borderColor"));
            g.fillRect(x, y, width, line);
            g.fillRect(x, y + height - line, width, line);
            g.fillRect(x, y, line, height);
            g.fillRect(x + width - line, y, line, height);
        }

        @Override
        public Insets getBorderInsets(Component c, Insets insets)
        {
            insets.set(VioletStyle.scale(4), VioletStyle.scale(6), VioletStyle.scale(4), VioletStyle.scale(6));
            return insets;
        }
    }

    public static class SeparatorUI extends BasicSeparatorUI
    {
        public static ComponentUI createUI(JComponent c)
        {
            return new SeparatorUI();
        }

        @Override
        public void paint(Graphics g, JComponent c)
        {
            g.setColor(c.getForeground());
            int line = VioletStyle.scale(1);
            if (((JSeparator) c).getOrientation() == SwingConstants.VERTICAL)
            {
                g.fillRect((c.getWidth() - line) / 2, 0, line, c.getHeight());
            }
            else
            {
                g.fillRect(0, (c.getHeight() - line) / 2, c.getWidth(), line);
            }
        }

        @Override
        public Dimension getPreferredSize(JComponent c)
        {
            int size = VioletStyle.scale(VioletStyle.getInt("Separator.height", 3));
            return ((JSeparator) c).getOrientation() == SwingConstants.VERTICAL ? new Dimension(size, 0) : new Dimension(0, size);
        }
    }

    public static class PopupMenuSeparatorUI extends BasicPopupMenuSeparatorUI
    {
        public static ComponentUI createUI(JComponent c)
        {
            return new PopupMenuSeparatorUI();
        }

        @Override
        public void paint(Graphics g, JComponent c)
        {
            Color color = UIManager.getColor("PopupMenuSeparator.foreground");
            g.setColor(color != null ? color : c.getForeground());
            int line = VioletStyle.scale(1);
            g.fillRect(0, (c.getHeight() - line) / 2, c.getWidth(), line);
        }

        @Override
        public Dimension getPreferredSize(JComponent c)
        {
            return new Dimension(0, VioletStyle.scale(VioletStyle.getInt("PopupMenuSeparator.height", 9)));
        }
    }

    public static class OptionPaneUI extends BasicOptionPaneUI
    {
        public static ComponentUI createUI(JComponent c)
        {
            return new OptionPaneUI();
        }

        @Override
        protected java.awt.Container createButtonArea()
        {
            java.awt.Container area = super.createButtonArea();
            if (area instanceof JComponent)
            {
                ((JComponent) area).setOpaque(false);
            }
            return area;
        }

        @Override
        protected java.awt.Container createMessageArea()
        {
            java.awt.Container area = super.createMessageArea();
            if (area instanceof JComponent)
            {
                makeNonOpaque((JComponent) area);
            }
            return area;
        }

        private static void makeNonOpaque(JComponent c)
        {
            if (c instanceof javax.swing.JPanel)
            {
                c.setOpaque(false);
            }
            for (Component child : c.getComponents())
            {
                if (child instanceof javax.swing.JPanel)
                {
                    makeNonOpaque((JComponent) child);
                }
            }
        }
    }

    static boolean isInScrollPane(Component c)
    {
        return SwingUtilities.getAncestorOfClass(JScrollPane.class, c) != null;
    }
}
