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
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;

import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicGraphicsUtils;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import javax.swing.text.View;

/**
 * Tabbed panes with underlined tabs: no border around the tabs, a colored line under the selected one, a background under the
 * hovered one, and a thin line between the tabs and their content
 */
public class VioletTabbedPaneUI extends BasicTabbedPaneUI
{

    public static ComponentUI createUI(JComponent c)
    {
        return new VioletTabbedPaneUI();
    }

    private final FocusListener repaintOnFocus = new FocusAdapter()
    {
        @Override
        public void focusGained(FocusEvent e)
        {
            VioletTabbedPaneUI.this.tabPane.repaint();
        }

        @Override
        public void focusLost(FocusEvent e)
        {
            VioletTabbedPaneUI.this.tabPane.repaint();
        }
    };

    @Override
    protected void installDefaults()
    {
        super.installDefaults();
        this.tabInsets = VioletStyle.scale(UIManager.getInsets("TabbedPane.tabInsets"));
        this.selectedTabPadInsets = new Insets(0, 0, 0, 0);
        this.tabAreaInsets = new Insets(0, 0, 0, 0);
        this.textIconGap = VioletStyle.scale(4);
    }

    @Override
    protected void installListeners()
    {
        super.installListeners();
        this.tabPane.addFocusListener(this.repaintOnFocus);
    }

    @Override
    protected void uninstallListeners()
    {
        this.tabPane.removeFocusListener(this.repaintOnFocus);
        super.uninstallListeners();
    }

    private boolean isContentSeparatorShown()
    {
        return !Boolean.FALSE.equals(this.tabPane.getClientProperty(VioletStyle.TABBED_PANE_SHOW_CONTENT_SEPARATOR));
    }

    private boolean isIconTrailing()
    {
        Object placement = this.tabPane.getClientProperty(VioletStyle.TABBED_PANE_TAB_ICON_PLACEMENT);
        return placement instanceof Integer && ((Integer) placement == SwingConstants.TRAILING || (Integer) placement == SwingConstants.RIGHT);
    }

    @Override
    protected Insets getContentBorderInsets(int tabPlacement)
    {
        int line = isContentSeparatorShown() ? VioletStyle.scale(1) : 0;
        switch (tabPlacement)
        {
        case BOTTOM:
            return new Insets(0, 0, line, 0);
        case LEFT:
            return new Insets(0, line, 0, 0);
        case RIGHT:
            return new Insets(0, 0, 0, line);
        default:
            return new Insets(line, 0, 0, 0);
        }
    }

    @Override
    protected int calculateTabHeight(int tabPlacement, int tabIndex, int fontHeight)
    {
        Object height = this.tabPane.getClientProperty(VioletStyle.TABBED_PANE_TAB_HEIGHT);
        int tabHeight = VioletStyle.scale(height instanceof Integer ? (Integer) height : VioletStyle.getInt("TabbedPane.tabHeight", 32));
        return Math.max(tabHeight, super.calculateTabHeight(tabPlacement, tabIndex, fontHeight));
    }

    @Override
    protected void setRolloverTab(int index)
    {
        int former = getRolloverTab();
        super.setRolloverTab(index);
        if (former != index)
        {
            repaintTab(former);
            repaintTab(index);
        }
    }

    private void repaintTab(int index)
    {
        if (index >= 0 && index < this.tabPane.getTabCount())
        {
            Rectangle r = getTabBounds(this.tabPane, index);
            if (r != null)
            {
                this.tabPane.repaint(r);
            }
        }
    }

    @Override
    protected void paintTabBackground(Graphics g, int tabPlacement, int tabIndex, int x, int y, int w, int h, boolean isSelected)
    {
        Color color = null;
        if (getRolloverTab() == tabIndex && this.tabPane.isEnabledAt(tabIndex))
        {
            color = UIManager.getColor("TabbedPane.hoverColor");
        }
        if (color != null)
        {
            g.setColor(color);
            g.fillRect(x, y, w, h);
        }
    }

    @Override
    protected void paintTabBorder(Graphics g, int tabPlacement, int tabIndex, int x, int y, int w, int h, boolean isSelected)
    {
        if (!isSelected)
        {
            return;
        }
        String key = !this.tabPane.isEnabled() || !this.tabPane.isEnabledAt(tabIndex) ? "TabbedPane.disabledUnderlineColor"
                : VioletStyle.isFocused(this.tabPane) ? "TabbedPane.underlineColor" : "TabbedPane.inactiveUnderlineColor";
        g.setColor(UIManager.getColor(key));
        int t = VioletStyle.scale(VioletStyle.getInt("TabbedPane.tabSelectionHeight", 3));
        switch (tabPlacement)
        {
        case BOTTOM:
            g.fillRect(x, y, w, t);
            break;
        case LEFT:
            g.fillRect(x + w - t, y, t, h);
            break;
        case RIGHT:
            g.fillRect(x, y, t, h);
            break;
        default:
            g.fillRect(x, y + h - t, w, t);
            break;
        }
    }

    @Override
    protected void paintFocusIndicator(Graphics g, int tabPlacement, Rectangle[] rects, int tabIndex, Rectangle iconRect, Rectangle textRect,
            boolean isSelected)
    {
        // The underline tells it
    }

    @Override
    protected void paintContentBorder(Graphics g, int tabPlacement, int selectedIndex)
    {
        if (!isContentSeparatorShown() || this.tabPane.getTabCount() == 0)
        {
            return;
        }
        Insets insets = this.tabPane.getInsets();
        int w = this.tabPane.getWidth() - insets.left - insets.right;
        int h = this.tabPane.getHeight() - insets.top - insets.bottom;
        int line = VioletStyle.scale(1);
        g.setColor(UIManager.getColor("TabbedPane.contentAreaColor"));
        switch (tabPlacement)
        {
        case BOTTOM:
        {
            int y = insets.top + h - calculateTabAreaHeight(tabPlacement, this.runCount, this.maxTabHeight) - line;
            g.fillRect(insets.left, y, w, line);
            break;
        }
        case LEFT:
        {
            int x = insets.left + calculateTabAreaWidth(tabPlacement, this.runCount, this.maxTabWidth);
            g.fillRect(x, insets.top, line, h);
            break;
        }
        case RIGHT:
        {
            int x = insets.left + w - calculateTabAreaWidth(tabPlacement, this.runCount, this.maxTabWidth) - line;
            g.fillRect(x, insets.top, line, h);
            break;
        }
        default:
        {
            int y = insets.top + calculateTabAreaHeight(tabPlacement, this.runCount, this.maxTabHeight);
            g.fillRect(insets.left, y, w, line);
            break;
        }
        }
    }

    @Override
    protected void layoutLabel(int tabPlacement, FontMetrics metrics, int tabIndex, String title, Icon icon, Rectangle tabRect,
            Rectangle iconRect, Rectangle textRect, boolean isSelected)
    {
        textRect.x = textRect.y = iconRect.x = iconRect.y = 0;
        View v = getTextViewForTab(tabIndex);
        if (v != null)
        {
            this.tabPane.putClientProperty("html", v);
        }
        SwingUtilities.layoutCompoundLabel(this.tabPane, metrics, title, icon, SwingConstants.CENTER, SwingConstants.CENTER,
                SwingConstants.CENTER, isIconTrailing() ? SwingConstants.LEADING : SwingConstants.TRAILING, tabRect, iconRect, textRect,
                this.textIconGap);
        this.tabPane.putClientProperty("html", null);
    }

    @Override
    protected void paintText(Graphics g, int tabPlacement, java.awt.Font font, FontMetrics metrics, int tabIndex, String title,
            Rectangle textRect, boolean isSelected)
    {
        g.setFont(font);
        View v = getTextViewForTab(tabIndex);
        if (v != null)
        {
            v.paint(g, textRect);
            return;
        }
        boolean enabled = this.tabPane.isEnabled() && this.tabPane.isEnabledAt(tabIndex);
        Color fg = this.tabPane.getForegroundAt(tabIndex);
        g.setColor(enabled ? fg : UIManager.getColor("TabbedPane.disabledForeground"));
        int mnemonic = VioletStyle.getShownMnemonicIndex(this.tabPane.getDisplayedMnemonicIndexAt(tabIndex));
        BasicGraphicsUtils.drawStringUnderlineCharAt(this.tabPane, (Graphics2D) g, title, mnemonic, textRect.x,
                textRect.y + metrics.getAscent());
    }

    @Override
    protected int getTabLabelShiftX(int tabPlacement, int tabIndex, boolean isSelected)
    {
        return 0;
    }

    @Override
    protected int getTabLabelShiftY(int tabPlacement, int tabIndex, boolean isSelected)
    {
        return 0;
    }

    @Override
    public void paint(Graphics g, JComponent c)
    {
        Graphics2D g2 = (Graphics2D) g;
        Object aa = g2.getRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING);
        super.paint(g, c);
        g2.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, aa);
    }
}
