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
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.ButtonModel;
import javax.swing.Icon;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JComponent;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.KeyStroke;
import javax.swing.LookAndFeel;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.border.AbstractBorder;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.UIResource;
import javax.swing.plaf.basic.BasicCheckBoxMenuItemUI;
import javax.swing.plaf.basic.BasicGraphicsUtils;
import javax.swing.plaf.basic.BasicHTML;
import javax.swing.plaf.basic.BasicMenuBarUI;
import javax.swing.plaf.basic.BasicMenuItemUI;
import javax.swing.plaf.basic.BasicMenuUI;
import javax.swing.plaf.basic.BasicPopupMenuUI;
import javax.swing.plaf.basic.BasicRadioButtonMenuItemUI;
import javax.swing.text.View;

/**
 * Menu bar, menus, menu items and pop-up menus. A menu item lays out an icon column (16 at least, as wide as the widest icon of
 * its menu), its text, its accelerator on the right and the chevron of a submenu; a check mark takes the icon column, behind the
 * icon if there is one.
 */
public final class VioletMenuUI
{

    private VioletMenuUI()
    {
    }

    // ------------------------------------------------------------------ layout and painting of the items

    private static final int MIN_ICON = 16;
    private static final int ICON_TEXT_GAP = 6;
    private static final int TEXT_ACCELERATOR_GAP = 24;
    private static final int TEXT_ARROW_GAP = 6;
    private static final int ACCELERATOR_ARROW_GAP = 2;
    private static final int ARROW_WIDTH = 8;

    private static boolean isTopLevelMenu(JMenuItem item)
    {
        return item instanceof JMenu && ((JMenu) item).isTopLevelMenu();
    }

    /** @return the font of the item; a menu of the menu bar takes the font given to the bar */
    private static Font getFont(JMenuItem item)
    {
        Font font = item.getFont();
        if (isTopLevelMenu(item) && (font == null || font instanceof UIResource) && item.getParent() != null)
        {
            Font barFont = item.getParent().getFont();
            if (barFont != null && !(barFont instanceof UIResource))
            {
                return barFont;
            }
        }
        return font;
    }

    private static Insets getMargins(JMenuItem item)
    {
        if (isTopLevelMenu(item))
        {
            return VioletStyle.scale(UIManager.getInsets("MenuBar.itemMargins"));
        }
        Insets margin = item.getMargin();
        if (margin == null || margin instanceof UIResource)
        {
            margin = new Insets(3, 6, 3, 6);
        }
        return VioletStyle.scale(margin);
    }

    /** @return the icon an item shows: its own, else its check mark */
    private static Icon getIcon(JMenuItem item)
    {
        Icon icon = item.isEnabled() ? item.getIcon() : item.getDisabledIcon();
        if (icon == null && item.isEnabled())
        {
            icon = item.getIcon();
        }
        return icon;
    }

    private static Icon getCheckIcon(JMenuItem item)
    {
        if (item instanceof JCheckBoxMenuItem)
        {
            return UIManager.getIcon("CheckBoxMenuItem.checkIcon");
        }
        if (item instanceof JRadioButtonMenuItem)
        {
            return UIManager.getIcon("RadioButtonMenuItem.checkIcon");
        }
        return null;
    }

    /** @return the width of the icon column of the menu holding the item */
    private static int getIconColumnWidth(JMenuItem item)
    {
        int width = VioletStyle.scale(MIN_ICON);
        Container parent = item.getParent();
        if (parent instanceof JPopupMenu)
        {
            for (Component c : parent.getComponents())
            {
                if (c instanceof JMenuItem)
                {
                    Icon icon = ((JMenuItem) c).getIcon();
                    if (icon != null)
                    {
                        width = Math.max(width, icon.getIconWidth());
                    }
                }
            }
        }
        else
        {
            Icon icon = item.getIcon();
            if (icon != null)
            {
                width = Math.max(width, icon.getIconWidth());
            }
        }
        return width;
    }

    /** @return true if the item, or another item of its menu, opens a submenu: the chevron column is kept for all */
    private static boolean hasArrowColumn(JMenuItem item)
    {
        if (item instanceof JMenu)
        {
            return true;
        }
        Container parent = item.getParent();
        if (parent instanceof JPopupMenu)
        {
            for (Component c : parent.getComponents())
            {
                if (c instanceof JMenu)
                {
                    return true;
                }
            }
        }
        return false;
    }

    private static String getAcceleratorText(JMenuItem item)
    {
        if (item instanceof JMenu)
        {
            return null;
        }
        KeyStroke ks = item.getAccelerator();
        if (ks == null)
        {
            return null;
        }
        String text = "";
        int modifiers = ks.getModifiers();
        if (modifiers != 0)
        {
            text = InputEvent.getModifiersExText(modifiers);
            if (!text.isEmpty())
            {
                Object delimiter = UIManager.get("MenuItem.acceleratorDelimiter");
                text = text + (delimiter instanceof String ? (String) delimiter : "+");
            }
        }
        int keyCode = ks.getKeyCode();
        text += keyCode != 0 ? KeyEvent.getKeyText(keyCode) : String.valueOf(ks.getKeyChar());
        return text;
    }

    private static Font getAcceleratorFont(JMenuItem item)
    {
        Font font = UIManager.getFont("MenuItem.acceleratorFont");
        return font != null ? font : item.getFont();
    }

    static Dimension getPreferredSize(JMenuItem item)
    {
        Insets m = getMargins(item);
        FontMetrics fm = item.getFontMetrics(getFont(item));
        View view = (View) item.getClientProperty(BasicHTML.propertyKey);
        String text = item.getText();
        int textWidth = view != null ? (int) view.getPreferredSpan(View.X_AXIS) : (text != null ? fm.stringWidth(text) : 0);
        int textHeight = view != null ? (int) view.getPreferredSpan(View.Y_AXIS) : fm.getHeight();
        if (isTopLevelMenu(item))
        {
            Icon icon = item.getIcon();
            int width = m.left + textWidth + m.right;
            int height = textHeight;
            if (icon != null)
            {
                width += icon.getIconWidth() + (textWidth > 0 ? VioletStyle.scale(4) : 0);
                height = Math.max(height, icon.getIconHeight());
            }
            return new Dimension(width, m.top + height + m.bottom);
        }
        int iconColumn = getIconColumnWidth(item);
        int width = m.left + iconColumn + VioletStyle.scale(ICON_TEXT_GAP) + textWidth;
        String accelerator = getAcceleratorText(item);
        if (accelerator != null)
        {
            width += VioletStyle.scale(TEXT_ACCELERATOR_GAP) + item.getFontMetrics(getAcceleratorFont(item)).stringWidth(accelerator);
        }
        if (hasArrowColumn(item))
        {
            width += VioletStyle.scale(accelerator != null ? ACCELERATOR_ARROW_GAP : TEXT_ARROW_GAP) + VioletStyle.scale(ARROW_WIDTH);
        }
        width += m.right;
        Icon icon = item.getIcon();
        int height = Math.max(textHeight, Math.max(VioletStyle.scale(MIN_ICON), icon != null ? icon.getIconHeight() : 0));
        return new Dimension(Math.max(width, VioletStyle.scale(72)), m.top + height + m.bottom);
    }

    static void paint(Graphics g, JMenuItem item)
    {
        Graphics2D g2 = (Graphics2D) g;
        ButtonModel model = item.getModel();
        boolean topLevel = isTopLevelMenu(item);
        boolean armed = item.isEnabled() && (model.isArmed() || (item instanceof JMenu && model.isSelected()));
        int w = item.getWidth(), h = item.getHeight();

        // Background
        Color background = null;
        if (topLevel)
        {
            if (model.isSelected() && item.isEnabled())
            {
                background = UIManager.getColor("MenuBar.selectionBackground");
            }
            else if (model.isRollover() && item.isEnabled())
            {
                background = UIManager.getColor("MenuBar.hoverBackground");
            }
            else if (item.isOpaque())
            {
                background = item.getBackground();
            }
        }
        else if (armed)
        {
            background = UIManager.getColor(prefix(item) + "selectionBackground");
        }
        else if (item.isOpaque())
        {
            background = item.getBackground();
        }
        if (background != null)
        {
            g2.setColor(background);
            g2.fillRect(0, 0, w, h);
        }

        // Colors
        Color foreground;
        if (!item.isEnabled())
        {
            foreground = UIManager.getColor(prefix(item) + "disabledForeground");
        }
        else if (topLevel)
        {
            foreground = UIManager.getColor(model.isSelected() || model.isRollover() ? "MenuBar.selectionForeground" : "MenuBar.foreground");
            if (!(item.getForeground() instanceof UIResource))
            {
                foreground = item.getForeground();
            }
        }
        else if (armed)
        {
            foreground = UIManager.getColor(prefix(item) + "selectionForeground");
        }
        else
        {
            foreground = item.getForeground();
        }

        Insets m = getMargins(item);
        FontMetrics fm = item.getFontMetrics(getFont(item));
        View view = (View) item.getClientProperty(BasicHTML.propertyKey);
        String text = item.getText();
        int innerHeight = h - m.top - m.bottom;
        int x = m.left;

        if (topLevel)
        {
            Icon icon = getIcon(item);
            if (icon != null)
            {
                icon.paintIcon(item, g, x, m.top + (innerHeight - icon.getIconHeight()) / 2);
                x += icon.getIconWidth() + VioletStyle.scale(4);
            }
            paintText(g2, item, text, view, fm, foreground, x, m.top, innerHeight);
            return;
        }

        // Icon column: the icon, else the check mark; a selected check item with an icon gets a background behind it
        int iconColumn = getIconColumnWidth(item);
        Icon icon = getIcon(item);
        Icon check = getCheckIcon(item);
        if (icon != null)
        {
            if (check != null && model.isSelected())
            {
                Graphics2D gc = VioletStyle.createGraphics(g);
                gc.setColor(UIManager.getColor("MenuItem.checkBackground"));
                int pad = VioletStyle.scale(2);
                gc.fill(VioletStyle.roundRect(x - pad, m.top + (innerHeight - icon.getIconHeight()) / 2 - pad, icon.getIconWidth() + pad * 2,
                        icon.getIconHeight() + pad * 2, VioletStyle.scale(4f)));
                gc.dispose();
            }
            icon.paintIcon(item, g, x + (iconColumn - icon.getIconWidth()) / 2, m.top + (innerHeight - icon.getIconHeight()) / 2);
        }
        else if (check != null)
        {
            check.paintIcon(item, g, x + (iconColumn - check.getIconWidth()) / 2, m.top + (innerHeight - check.getIconHeight()) / 2);
        }
        x += iconColumn + VioletStyle.scale(ICON_TEXT_GAP);
        paintText(g2, item, text, view, fm, foreground, x, m.top, innerHeight);

        int right = w - m.right;
        if (item instanceof JMenu)
        {
            Graphics2D ga = VioletStyle.createGraphics(g);
            ga.setColor(UIManager.getColor(item.isEnabled() ? "Menu.icon.arrowColor" : "Menu.icon.disabledArrowColor"));
            if (armed)
            {
                ga.setColor(foreground);
            }
            float factor = VioletStyle.getScaleFactor();
            ga.translate(right - VioletStyle.scale(ARROW_WIDTH), m.top + innerHeight / 2.0);
            ga.scale(factor, factor);
            VioletIcons.paintChevron(ga, SwingConstants.EAST, ARROW_WIDTH / 2f, 0, 8);
            ga.dispose();
        }
        String accelerator = getAcceleratorText(item);
        if (hasArrowColumn(item))
        {
            right -= VioletStyle.scale(ARROW_WIDTH) + VioletStyle.scale(accelerator != null ? ACCELERATOR_ARROW_GAP : TEXT_ARROW_GAP);
        }
        if (accelerator != null)
        {
            Font font = getAcceleratorFont(item);
            FontMetrics afm = item.getFontMetrics(font);
            g2.setFont(font);
            g2.setColor(!item.isEnabled() ? foreground
                    : UIManager.getColor(prefix(item) + (armed ? "acceleratorSelectionForeground" : "acceleratorForeground")));
            int ax = right - afm.stringWidth(accelerator);
            BasicGraphicsUtils.drawString(item, g2, accelerator, ax, m.top + (innerHeight - afm.getHeight()) / 2 + afm.getAscent());
        }
    }

    private static void paintText(Graphics2D g2, JMenuItem item, String text, View view, FontMetrics fm, Color foreground, int x, int top,
            int innerHeight)
    {
        if (view != null)
        {
            int textHeight = (int) view.getPreferredSpan(View.Y_AXIS);
            view.paint(g2, new Rectangle(x, top + (innerHeight - textHeight) / 2, (int) view.getPreferredSpan(View.X_AXIS), textHeight));
            return;
        }
        if (text == null || text.isEmpty())
        {
            return;
        }
        g2.setFont(fm.getFont());
        g2.setColor(foreground);
        int y = top + (innerHeight - fm.getHeight()) / 2 + fm.getAscent();
        BasicGraphicsUtils.drawStringUnderlineCharAt(item, g2, text, VioletStyle.getShownMnemonicIndex(item.getDisplayedMnemonicIndex()), x, y);
    }

    private static String prefix(JMenuItem item)
    {
        if (item instanceof JMenu)
        {
            return "Menu.";
        }
        if (item instanceof JCheckBoxMenuItem)
        {
            return "CheckBoxMenuItem.";
        }
        if (item instanceof JRadioButtonMenuItem)
        {
            return "RadioButtonMenuItem.";
        }
        return "MenuItem.";
    }

    // ------------------------------------------------------------------ the UIs

    public static class MenuItemUI extends BasicMenuItemUI
    {
        public static ComponentUI createUI(JComponent c)
        {
            return new MenuItemUI();
        }

        @Override
        protected void installDefaults()
        {
            super.installDefaults();
            LookAndFeel.installProperty(this.menuItem, "opaque", Boolean.FALSE);
        }

        @Override
        protected Dimension getPreferredMenuItemSize(JComponent c, Icon checkIcon, Icon arrowIcon, int defaultTextIconGap)
        {
            return VioletMenuUI.getPreferredSize((JMenuItem) c);
        }

        @Override
        protected void paintMenuItem(Graphics g, JComponent c, Icon checkIcon, Icon arrowIcon, Color background, Color foreground,
                int defaultTextIconGap)
        {
            VioletMenuUI.paint(g, (JMenuItem) c);
        }
    }

    public static class CheckBoxMenuItemUI extends BasicCheckBoxMenuItemUI
    {
        public static ComponentUI createUI(JComponent c)
        {
            return new CheckBoxMenuItemUI();
        }

        @Override
        protected void installDefaults()
        {
            super.installDefaults();
            LookAndFeel.installProperty(this.menuItem, "opaque", Boolean.FALSE);
        }

        @Override
        protected Dimension getPreferredMenuItemSize(JComponent c, Icon checkIcon, Icon arrowIcon, int defaultTextIconGap)
        {
            return VioletMenuUI.getPreferredSize((JMenuItem) c);
        }

        @Override
        protected void paintMenuItem(Graphics g, JComponent c, Icon checkIcon, Icon arrowIcon, Color background, Color foreground,
                int defaultTextIconGap)
        {
            VioletMenuUI.paint(g, (JMenuItem) c);
        }
    }

    public static class RadioButtonMenuItemUI extends BasicRadioButtonMenuItemUI
    {
        public static ComponentUI createUI(JComponent c)
        {
            return new RadioButtonMenuItemUI();
        }

        @Override
        protected void installDefaults()
        {
            super.installDefaults();
            LookAndFeel.installProperty(this.menuItem, "opaque", Boolean.FALSE);
        }

        @Override
        protected Dimension getPreferredMenuItemSize(JComponent c, Icon checkIcon, Icon arrowIcon, int defaultTextIconGap)
        {
            return VioletMenuUI.getPreferredSize((JMenuItem) c);
        }

        @Override
        protected void paintMenuItem(Graphics g, JComponent c, Icon checkIcon, Icon arrowIcon, Color background, Color foreground,
                int defaultTextIconGap)
        {
            VioletMenuUI.paint(g, (JMenuItem) c);
        }
    }

    public static class MenuUI extends BasicMenuUI
    {
        public static ComponentUI createUI(JComponent c)
        {
            return new MenuUI();
        }

        @Override
        protected void installDefaults()
        {
            super.installDefaults();
            LookAndFeel.installProperty(this.menuItem, "opaque", Boolean.FALSE);
            this.menuItem.setRolloverEnabled(true);
        }

        @Override
        protected Dimension getPreferredMenuItemSize(JComponent c, Icon checkIcon, Icon arrowIcon, int defaultTextIconGap)
        {
            return VioletMenuUI.getPreferredSize((JMenuItem) c);
        }

        @Override
        protected void paintMenuItem(Graphics g, JComponent c, Icon checkIcon, Icon arrowIcon, Color background, Color foreground,
                int defaultTextIconGap)
        {
            VioletMenuUI.paint(g, (JMenuItem) c);
        }

        @Override
        protected javax.swing.event.MouseInputListener createMouseInputListener(JComponent c)
        {
            final javax.swing.event.MouseInputListener basic = super.createMouseInputListener(c);
            return new javax.swing.event.MouseInputListener()
            {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e)
                {
                    basic.mouseClicked(e);
                }

                @Override
                public void mousePressed(java.awt.event.MouseEvent e)
                {
                    basic.mousePressed(e);
                }

                @Override
                public void mouseReleased(java.awt.event.MouseEvent e)
                {
                    basic.mouseReleased(e);
                }

                @Override
                public void mouseEntered(java.awt.event.MouseEvent e)
                {
                    basic.mouseEntered(e);
                    setRollover(e, true);
                }

                @Override
                public void mouseExited(java.awt.event.MouseEvent e)
                {
                    basic.mouseExited(e);
                    setRollover(e, false);
                }

                @Override
                public void mouseDragged(java.awt.event.MouseEvent e)
                {
                    basic.mouseDragged(e);
                }

                @Override
                public void mouseMoved(java.awt.event.MouseEvent e)
                {
                    basic.mouseMoved(e);
                }

                private void setRollover(java.awt.event.MouseEvent e, boolean rollover)
                {
                    JMenu menu = (JMenu) e.getSource();
                    if (menu.isTopLevelMenu())
                    {
                        menu.getModel().setRollover(rollover);
                        menu.repaint();
                    }
                }
            };
        }
    }

    public static class MenuBarUI extends BasicMenuBarUI
    {
        public static ComponentUI createUI(JComponent c)
        {
            return new MenuBarUI();
        }

        @Override
        public void update(Graphics g, JComponent c)
        {
            if (c.isOpaque())
            {
                g.setColor(c.getBackground());
                g.fillRect(0, 0, c.getWidth(), c.getHeight());
            }
            paint(g, c);
        }
    }

    public static class PopupMenuUI extends BasicPopupMenuUI
    {
        public static ComponentUI createUI(JComponent c)
        {
            return new PopupMenuUI();
        }
    }

    // ------------------------------------------------------------------ borders

    /** A line at the bottom of the menu bar */
    public static class MenuBarBorder extends AbstractBorder implements UIResource
    {
        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height)
        {
            Color color = UIManager.getColor("MenuBar.borderColor");
            if (color != null)
            {
                int line = VioletStyle.scale(1);
                g.setColor(color);
                g.fillRect(x, y + height - line, width, line);
            }
        }

        @Override
        public Insets getBorderInsets(Component c, Insets insets)
        {
            insets.set(0, 0, VioletStyle.scale(1), 0);
            return insets;
        }
    }

    /** A thin line around the pop-up menus, with room above and below the items */
    public static class PopupMenuBorder extends AbstractBorder implements UIResource
    {
        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height)
        {
            int line = VioletStyle.scale(1);
            g.setColor(UIManager.getColor("PopupMenu.borderColor"));
            g.fillRect(x, y, width, line);
            g.fillRect(x, y + height - line, width, line);
            g.fillRect(x, y, line, height);
            g.fillRect(x + width - line, y, line, height);
        }

        @Override
        public Insets getBorderInsets(Component c, Insets insets)
        {
            insets.set(VioletStyle.scale(4), VioletStyle.scale(1), VioletStyle.scale(4), VioletStyle.scale(1));
            return insets;
        }
    }

    static boolean isInMenuBar(Component c)
    {
        return c.getParent() instanceof JMenuBar;
    }
}
