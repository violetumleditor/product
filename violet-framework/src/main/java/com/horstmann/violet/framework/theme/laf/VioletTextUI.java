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

import javax.swing.Icon;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.LookAndFeel;
import javax.swing.UIManager;
import javax.swing.border.AbstractBorder;
import javax.swing.border.Border;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.UIResource;
import javax.swing.plaf.basic.BasicEditorPaneUI;
import javax.swing.plaf.basic.BasicFormattedTextFieldUI;
import javax.swing.plaf.basic.BasicPasswordFieldUI;
import javax.swing.plaf.basic.BasicTextAreaUI;
import javax.swing.plaf.basic.BasicTextFieldUI;
import javax.swing.plaf.basic.BasicTextPaneUI;
import javax.swing.text.JTextComponent;

/**
 * Text components: fields with a rounded border, a placeholder text and an optional clear button; areas and panes with a margin
 * only.
 */
public final class VioletTextUI
{

    private VioletTextUI()
    {
    }

    // ------------------------------------------------------------------ shared behavior

    private static final Icon CLEAR_ICON = new VioletIcons.ClearIcon();

    /**
     * Repaints on focus changes (border) and text changes (placeholder, clear button), handles the clear button
     */
    private static class Handler extends MouseAdapter implements FocusListener, DocumentListener
    {
        private final JTextComponent c;

        Handler(JTextComponent c)
        {
            this.c = c;
        }

        @Override
        public void focusGained(FocusEvent e)
        {
            repaintBorder();
        }

        @Override
        public void focusLost(FocusEvent e)
        {
            repaintBorder();
        }

        private void repaintBorder()
        {
            Container parent = this.c.getParent();
            // A field in a combo box or spinner: the border is theirs
            if (parent instanceof JComboBox || (parent != null && parent.getParent() instanceof JSpinner))
            {
                parent = parent instanceof JComboBox ? parent : parent.getParent();
                parent.repaint();
            }
            this.c.repaint();
        }

        @Override
        public void insertUpdate(DocumentEvent e)
        {
            this.c.repaint();
        }

        @Override
        public void removeUpdate(DocumentEvent e)
        {
            this.c.repaint();
        }

        @Override
        public void changedUpdate(DocumentEvent e)
        {
            this.c.repaint();
        }

        @Override
        public void mouseMoved(MouseEvent e)
        {
            boolean over = isOverClearButton(this.c, e.getX(), e.getY());
            if (over != Boolean.TRUE.equals(this.c.getClientProperty("violet.clearHover")))
            {
                this.c.putClientProperty("violet.clearHover", over);
                this.c.setCursor(over ? Cursor.getDefaultCursor() : Cursor.getPredefinedCursor(Cursor.TEXT_CURSOR));
                this.c.repaint();
            }
        }

        @Override
        public void mouseExited(MouseEvent e)
        {
            if (Boolean.TRUE.equals(this.c.getClientProperty("violet.clearHover")))
            {
                this.c.putClientProperty("violet.clearHover", false);
                this.c.setCursor(Cursor.getPredefinedCursor(Cursor.TEXT_CURSOR));
                this.c.repaint();
            }
        }

        @Override
        public void mouseClicked(MouseEvent e)
        {
            if (isOverClearButton(this.c, e.getX(), e.getY()))
            {
                this.c.setText("");
                e.consume();
            }
        }
    }

    static boolean hasClearButton(JComponent c)
    {
        return Boolean.TRUE.equals(c.getClientProperty(VioletStyle.SHOW_CLEAR_BUTTON));
    }

    private static Rectangle getClearButtonBounds(JTextComponent c)
    {
        int size = CLEAR_ICON.getIconWidth();
        int x = c.getWidth() - VioletStyle.scale(6) - size;
        return new Rectangle(x, (c.getHeight() - size) / 2, size, size);
    }

    static boolean isOverClearButton(JTextComponent c, int x, int y)
    {
        return hasClearButton(c) && c.isEditable() && c.isEnabled() && c.getDocument().getLength() > 0
                && getClearButtonBounds(c).contains(x, y);
    }

    static void install(JTextComponent c, Handler[] holder)
    {
        LookAndFeel.installProperty(c, "opaque", Boolean.FALSE);
        holder[0] = new Handler(c);
        c.addFocusListener(holder[0]);
        c.addMouseListener(holder[0]);
        c.addMouseMotionListener(holder[0]);
        c.getDocument().addDocumentListener(holder[0]);
    }

    static void uninstall(JTextComponent c, Handler[] holder)
    {
        if (holder[0] != null)
        {
            c.removeFocusListener(holder[0]);
            c.removeMouseListener(holder[0]);
            c.removeMouseMotionListener(holder[0]);
            c.getDocument().removeDocumentListener(holder[0]);
            holder[0] = null;
        }
    }

    static Color getBackground(JTextComponent c, String prefix)
    {
        Color own = c.getBackground();
        if (own != null && !(own instanceof UIResource))
        {
            return own;
        }
        if (!c.isEnabled())
        {
            return UIManager.getColor(prefix + ".disabledBackground");
        }
        if (!c.isEditable())
        {
            return UIManager.getColor(prefix + ".inactiveBackground");
        }
        return own;
    }

    static void paintBackground(Graphics g, JTextComponent c, String prefix)
    {
        Container parent = c.getParent();
        if (parent instanceof JComboBox || (parent != null && parent.getParent() instanceof JSpinner))
        {
            // The editor of a combo box or spinner: its owner paints the background
            if (c.isOpaque())
            {
                g.setColor(getBackground(c, prefix));
                g.fillRect(0, 0, c.getWidth(), c.getHeight());
            }
            return;
        }
        Border border = c.getBorder();
        Color background = getBackground(c, prefix);
        if (background == null)
        {
            return;
        }
        if (border instanceof TextBorder)
        {
            Graphics2D g2 = VioletStyle.createGraphics(g);
            g2.setColor(background);
            float bw = VioletStyle.scale(1f);
            g2.fill(VioletStyle.roundRect(bw / 2, bw / 2, c.getWidth() - bw, c.getHeight() - bw, VioletStyle.scale(5f) - bw / 2));
            g2.dispose();
        }
        else if (c.isOpaque() || !(background instanceof UIResource) || border instanceof MarginBorder || border == null)
        {
            g.setColor(background);
            g.fillRect(0, 0, c.getWidth(), c.getHeight());
        }
    }

    static void paintExtras(Graphics g, JTextComponent c, String prefix)
    {
        if (c.getDocument().getLength() == 0)
        {
            Object placeholder = c.getClientProperty(VioletStyle.PLACEHOLDER_TEXT);
            if (placeholder instanceof String)
            {
                Insets insets = c.getInsets();
                FontMetrics fm = c.getFontMetrics(c.getFont());
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, getTextAntialiasing());
                g2.setColor(UIManager.getColor(prefix + ".placeholderForeground"));
                int innerHeight = c.getHeight() - insets.top - insets.bottom;
                int y = insets.top + (innerHeight - fm.getHeight()) / 2 + fm.getAscent();
                if (!(c instanceof JTextField))
                {
                    y = insets.top + fm.getAscent();
                }
                g2.drawString((String) placeholder, insets.left, y);
                g2.dispose();
            }
        }
        else if (hasClearButton(c) && c.isEditable() && c.isEnabled())
        {
            Rectangle r = getClearButtonBounds(c);
            CLEAR_ICON.paintIcon(c, g, r.x, r.y);
        }
    }

    private static Object getTextAntialiasing()
    {
        Object hints = java.awt.Toolkit.getDefaultToolkit().getDesktopProperty("awt.font.desktophints");
        if (hints instanceof java.util.Map)
        {
            Object aa = ((java.util.Map<?, ?>) hints).get(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING);
            if (aa != null)
            {
                return aa;
            }
        }
        return java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON;
    }

    static Dimension applyMinimumWidth(JTextComponent c, Dimension size)
    {
        if (size == null || !(c instanceof JTextField) || ((JTextField) c).getColumns() > 0)
        {
            return size;
        }
        Container parent = c.getParent();
        if (parent instanceof JComboBox || (parent != null && parent.getParent() instanceof JSpinner))
        {
            return size;
        }
        size.width = Math.max(size.width, VioletStyle.scale(64));
        return size;
    }

    // ------------------------------------------------------------------ the UIs

    public static class TextFieldUI extends BasicTextFieldUI
    {
        private final Handler[] handler = new Handler[1];

        public static ComponentUI createUI(JComponent c)
        {
            return new TextFieldUI();
        }

        @Override
        protected void installListeners()
        {
            super.installListeners();
            install(getComponent(), this.handler);
        }

        @Override
        protected void uninstallListeners()
        {
            uninstall(getComponent(), this.handler);
            super.uninstallListeners();
        }

        @Override
        protected void paintBackground(Graphics g)
        {
            // Painted by update, opaque or not
        }

        @Override
        public void update(Graphics g, JComponent c)
        {
            VioletTextUI.paintBackground(g, getComponent(), getPropertyPrefix());
            paint(g, c);
        }

        @Override
        protected void paintSafely(Graphics g)
        {
            super.paintSafely(g);
            paintExtras(g, getComponent(), getPropertyPrefix());
        }

        @Override
        public Dimension getPreferredSize(JComponent c)
        {
            return applyMinimumWidth(getComponent(), super.getPreferredSize(c));
        }
    }

    public static class FormattedTextFieldUI extends BasicFormattedTextFieldUI
    {
        private final Handler[] handler = new Handler[1];

        public static ComponentUI createUI(JComponent c)
        {
            return new FormattedTextFieldUI();
        }

        @Override
        protected void installListeners()
        {
            super.installListeners();
            install(getComponent(), this.handler);
        }

        @Override
        protected void uninstallListeners()
        {
            uninstall(getComponent(), this.handler);
            super.uninstallListeners();
        }

        @Override
        protected void paintBackground(Graphics g)
        {
            // Painted by update, opaque or not
        }

        @Override
        public void update(Graphics g, JComponent c)
        {
            VioletTextUI.paintBackground(g, getComponent(), getPropertyPrefix());
            paint(g, c);
        }

        @Override
        protected void paintSafely(Graphics g)
        {
            super.paintSafely(g);
            paintExtras(g, getComponent(), getPropertyPrefix());
        }
    }

    public static class PasswordFieldUI extends BasicPasswordFieldUI
    {
        private final Handler[] handler = new Handler[1];

        public static ComponentUI createUI(JComponent c)
        {
            return new PasswordFieldUI();
        }

        @Override
        protected void installListeners()
        {
            super.installListeners();
            install(getComponent(), this.handler);
        }

        @Override
        protected void uninstallListeners()
        {
            uninstall(getComponent(), this.handler);
            super.uninstallListeners();
        }

        @Override
        protected void paintBackground(Graphics g)
        {
            // Painted by update, opaque or not
        }

        @Override
        public void update(Graphics g, JComponent c)
        {
            VioletTextUI.paintBackground(g, getComponent(), getPropertyPrefix());
            paint(g, c);
        }

        @Override
        protected void paintSafely(Graphics g)
        {
            super.paintSafely(g);
            paintExtras(g, getComponent(), getPropertyPrefix());
        }

        @Override
        public Dimension getPreferredSize(JComponent c)
        {
            return applyMinimumWidth(getComponent(), super.getPreferredSize(c));
        }
    }

    public static class TextAreaUI extends BasicTextAreaUI
    {
        private final Handler[] handler = new Handler[1];

        public static ComponentUI createUI(JComponent c)
        {
            return new TextAreaUI();
        }

        @Override
        protected void installListeners()
        {
            super.installListeners();
            install(getComponent(), this.handler);
        }

        @Override
        protected void uninstallListeners()
        {
            uninstall(getComponent(), this.handler);
            super.uninstallListeners();
        }

        @Override
        protected void paintBackground(Graphics g)
        {
            // Painted by update, opaque or not
        }

        @Override
        public void update(Graphics g, JComponent c)
        {
            VioletTextUI.paintBackground(g, getComponent(), getPropertyPrefix());
            paint(g, c);
        }

        @Override
        protected void paintSafely(Graphics g)
        {
            super.paintSafely(g);
            paintExtras(g, getComponent(), getPropertyPrefix());
        }
    }

    public static class TextPaneUI extends BasicTextPaneUI
    {
        private final Handler[] handler = new Handler[1];

        public static ComponentUI createUI(JComponent c)
        {
            return new TextPaneUI();
        }

        @Override
        protected void installListeners()
        {
            super.installListeners();
            install(getComponent(), this.handler);
        }

        @Override
        protected void uninstallListeners()
        {
            uninstall(getComponent(), this.handler);
            super.uninstallListeners();
        }

        @Override
        protected void paintBackground(Graphics g)
        {
            // Painted by update, opaque or not
        }

        @Override
        public void update(Graphics g, JComponent c)
        {
            VioletTextUI.paintBackground(g, getComponent(), getPropertyPrefix());
            paint(g, c);
        }

        @Override
        protected void paintSafely(Graphics g)
        {
            super.paintSafely(g);
            paintExtras(g, getComponent(), getPropertyPrefix());
        }
    }

    public static class EditorPaneUI extends BasicEditorPaneUI
    {
        private final Handler[] handler = new Handler[1];

        public static ComponentUI createUI(JComponent c)
        {
            return new EditorPaneUI();
        }

        @Override
        protected void installListeners()
        {
            super.installListeners();
            install(getComponent(), this.handler);
        }

        @Override
        protected void uninstallListeners()
        {
            uninstall(getComponent(), this.handler);
            super.uninstallListeners();
        }

        @Override
        protected void paintBackground(Graphics g)
        {
            // Painted by update, opaque or not
        }

        @Override
        public void update(Graphics g, JComponent c)
        {
            VioletTextUI.paintBackground(g, getComponent(), getPropertyPrefix());
            paint(g, c);
        }
    }

    // ------------------------------------------------------------------ borders

    /**
     * Rounded border of fields, combo boxes and spinners: a line, focused colored with a thin focus line inside
     */
    public static class TextBorder extends AbstractBorder implements UIResource
    {
        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height)
        {
            boolean focused = isFocusedField(c);
            Color color;
            if (!c.isEnabled())
            {
                color = UIManager.getColor("Component.disabledBorderColor");
            }
            else if (focused)
            {
                color = UIManager.getColor("Component.focusedBorderColor");
            }
            else
            {
                color = UIManager.getColor("Component.borderColor");
            }
            if (c instanceof JComponent)
            {
                color = VioletStyle.getStyleColor((JComponent) c, focused ? "focusedBorderColor" : "borderColor", color);
            }
            Graphics2D g2 = VioletStyle.createGraphics(g);
            VioletStyle.paintComponentBorder(g2, x, y, width, height, VioletStyle.getInt("Component.arc", 5), color, focused && c.isEnabled(), 1);
            g2.dispose();
        }

        static boolean isFocusedField(Component c)
        {
            if (c instanceof JComboBox && ((JComboBox<?>) c).isPopupVisible())
            {
                return true;
            }
            return VioletStyle.isFocused(c);
        }

        @Override
        public Insets getBorderInsets(Component c, Insets insets)
        {
            Insets margin = null;
            if (c instanceof JTextComponent)
            {
                margin = ((JTextComponent) c).getMargin();
            }
            else if (c instanceof JComboBox)
            {
                margin = UIManager.getInsets("ComboBox.padding");
            }
            else if (c instanceof JSpinner)
            {
                margin = UIManager.getInsets("Spinner.padding");
            }
            if (margin == null)
            {
                margin = new Insets(2, 6, 2, 6);
            }
            if (c instanceof JComponent)
            {
                margin = VioletStyle.getStyleInsets((JComponent) c, "margin", margin);
            }
            int bw = VioletStyle.scale(1);
            insets.top = bw + VioletStyle.scale(margin.top);
            insets.left = bw + VioletStyle.scale(margin.left);
            insets.bottom = bw + VioletStyle.scale(margin.bottom);
            insets.right = bw + VioletStyle.scale(margin.right);
            if (c instanceof JTextComponent && hasClearButton((JComponent) c))
            {
                insets.right += CLEAR_ICON.getIconWidth() + VioletStyle.scale(4);
            }
            if (c instanceof JComboBox || c instanceof JSpinner)
            {
                // Their editor and button are laid out by their UI, inside the line
                insets.top = bw;
                insets.left = bw;
                insets.bottom = bw;
                insets.right = bw;
            }
            return insets;
        }
    }

    /**
     * Border of text areas and panes: their margin only
     */
    public static class MarginBorder extends AbstractBorder implements UIResource
    {
        @Override
        public Insets getBorderInsets(Component c, Insets insets)
        {
            Insets margin = c instanceof JTextComponent ? ((JTextComponent) c).getMargin() : null;
            if (margin == null)
            {
                margin = new Insets(0, 0, 0, 0);
            }
            insets.top = VioletStyle.scale(margin.top);
            insets.left = VioletStyle.scale(margin.left);
            insets.bottom = VioletStyle.scale(margin.bottom);
            insets.right = VioletStyle.scale(margin.right);
            return insets;
        }
    }
}
