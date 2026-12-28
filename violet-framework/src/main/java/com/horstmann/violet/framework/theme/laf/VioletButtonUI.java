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

import javax.swing.AbstractButton;
import javax.swing.ButtonModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JToggleButton;
import javax.swing.JToolBar;
import javax.swing.LookAndFeel;
import javax.swing.UIManager;
import javax.swing.border.AbstractBorder;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.UIResource;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicGraphicsUtils;

/**
 * Buttons and toggle buttons: a rounded background with a thin border, or, for tool bar buttons, only a background when hovered,
 * pressed or selected. Understands the style keys arc, margin, minimumWidth, background, borderColor, hoverBorderColor,
 * selectedBackground, toolbar.margin, toolbar.spacingInsets and toolbar.selectedBackground.
 */
public class VioletButtonUI extends BasicButtonUI
{

    public static ComponentUI createUI(JComponent c)
    {
        return new VioletButtonUI();
    }

    @Override
    protected void installDefaults(AbstractButton b)
    {
        super.installDefaults(b);
        LookAndFeel.installProperty(b, "opaque", Boolean.FALSE);
        LookAndFeel.installProperty(b, "iconTextGap", VioletStyle.scale(4));
    }

    static boolean isToolBarButton(Component c)
    {
        return c instanceof JComponent && (VioletStyle.BUTTON_TYPE_TOOLBAR_BUTTON.equals(((JComponent) c).getClientProperty(VioletStyle.BUTTON_TYPE))
                || c.getParent() instanceof JToolBar);
    }

    static boolean isDefaultButton(Component c)
    {
        return c instanceof JButton && ((JButton) c).isDefaultButton();
    }

    static boolean isBoldDefault(AbstractButton b)
    {
        return isDefaultButton(b) && UIManager.getBoolean("Button.default.boldText") && b.getFont() instanceof UIResource
                && b.getText() != null && !javax.swing.plaf.basic.BasicHTML.isHTMLString(b.getText());
    }

    static String prefix(Component c)
    {
        return c instanceof JToggleButton ? "ToggleButton." : "Button.";
    }

    static int getArc(JComponent c)
    {
        return VioletStyle.getStyleInt(c, "arc", VioletStyle.getInt(prefix(c) + "arc", 6));
    }

    @Override
    public void update(Graphics g, JComponent c)
    {
        AbstractButton b = (AbstractButton) c;
        if (b.isContentAreaFilled())
        {
            Color background = getBackground(b);
            if (background != null)
            {
                Graphics2D g2 = VioletStyle.createGraphics(g);
                g2.setColor(background);
                float arc = VioletStyle.scale((float) getArc(c));
                if (isToolBarButton(c))
                {
                    Insets s = VioletStyle.scale(VioletStyle.getStyleInsets(c, "toolbar.spacingInsets", UIManager.getInsets(prefix(c) + "toolbar.spacingInsets")));
                    g2.fill(VioletStyle.roundRect(s.left, s.top, c.getWidth() - s.left - s.right, c.getHeight() - s.top - s.bottom, arc));
                }
                else
                {
                    float bw = b.isBorderPainted() ? VioletStyle.scale(1f) : 0;
                    // Under the border, without letting its anti-aliased corners show the background
                    g2.fill(VioletStyle.roundRect(bw / 2, bw / 2, c.getWidth() - bw, c.getHeight() - bw, arc - bw / 2));
                }
                g2.dispose();
            }
        }
        paint(g, c);
    }

    /**
     * @return the background for the state of the button, or null for none
     */
    static Color getBackground(AbstractButton b)
    {
        String prefix = prefix(b);
        ButtonModel m = b.getModel();
        boolean toolbar = isToolBarButton(b);
        Color own = b.getBackground();
        boolean custom = own != null && !(own instanceof UIResource);
        Color styled = VioletStyle.getStyleColor(b, "background", null);
        Color base = styled != null ? styled : custom ? own : UIManager.getColor(prefix + "background");
        if (!b.isEnabled())
        {
            if (b.isSelected())
            {
                return UIManager.getColor(prefix + "disabledSelectedBackground");
            }
            return toolbar ? null : UIManager.getColor("Panel.background");
        }
        boolean dark = VioletStyle.isDark();
        if (toolbar)
        {
            if (m.isPressed() && m.isArmed())
            {
                return UIManager.getColor(prefix + "toolbar.pressedBackground");
            }
            if (m.isRollover())
            {
                return UIManager.getColor(prefix + "toolbar.hoverBackground");
            }
            if (b.isSelected())
            {
                return VioletStyle.getStyleColor(b, "toolbar.selectedBackground", UIManager.getColor(prefix + "toolbar.selectedBackground"));
            }
            return null;
        }
        if (b.isSelected())
        {
            Color selected = VioletStyle.getStyleColor(b, "selectedBackground", UIManager.getColor(prefix + "selectedBackground"));
            if (m.isPressed() && m.isArmed())
            {
                return dark ? VioletColors.lighten(selected, 3) : VioletColors.darken(selected, 3);
            }
            return selected;
        }
        boolean isDefault = isDefaultButton(b);
        if (isDefault && styled == null && !custom)
        {
            base = UIManager.getColor("Button.default.background");
        }
        if (m.isPressed() && m.isArmed())
        {
            return dark ? VioletColors.lighten(base, 6) : VioletColors.darken(base, 10);
        }
        if (m.isRollover())
        {
            return dark ? VioletColors.lighten(base, 3) : VioletColors.darken(base, 3);
        }
        if (VioletStyle.isFocused(b) && b.isFocusPainted() && styled == null && !custom && (!isDefault || !dark))
        {
            Color focused = UIManager.getColor(prefix + "focusedBackground");
            if (focused != null)
            {
                return focused;
            }
        }
        return base;
    }

    static Color getForeground(AbstractButton b)
    {
        String prefix = prefix(b);
        if (!b.isEnabled())
        {
            return UIManager.getColor(prefix + "disabledText");
        }
        Color own = b.getForeground();
        if (own != null && !(own instanceof UIResource))
        {
            return own;
        }
        if (b.isSelected() && !isToolBarButton(b))
        {
            Color selected = UIManager.getColor(prefix + "selectedForeground");
            if (selected != null)
            {
                return selected;
            }
        }
        if (isDefaultButton(b))
        {
            return UIManager.getColor("Button.default.foreground");
        }
        return own;
    }

    @Override
    protected void paintText(Graphics g, AbstractButton b, Rectangle textRect, String text)
    {
        int x = textRect.x;
        if (isBoldDefault(b))
        {
            // Laid out in the plain font: centered again
            java.awt.Font bold = b.getFont().deriveFont(java.awt.Font.BOLD);
            x -= (b.getFontMetrics(bold).stringWidth(text) - b.getFontMetrics(b.getFont()).stringWidth(text)) / 2;
            g.setFont(bold);
        }
        FontMetrics fm = b.getFontMetrics(g.getFont());
        g.setColor(getForeground(b));
        BasicGraphicsUtils.drawStringUnderlineCharAt(b, (Graphics2D) g, text,
                VioletStyle.getShownMnemonicIndex(b.getDisplayedMnemonicIndex()), x + getTextShiftOffset(),
                textRect.y + fm.getAscent() + getTextShiftOffset());
    }

    @Override
    protected void paintButtonPressed(Graphics g, AbstractButton b)
    {
        // The background tells it
    }

    @Override
    protected void paintFocus(Graphics g, AbstractButton b, Rectangle viewRect, Rectangle textRect, Rectangle iconRect)
    {
        // The border tells it
    }

    @Override
    public Dimension getPreferredSize(JComponent c)
    {
        Dimension size = super.getPreferredSize(c);
        if (size == null)
        {
            return null;
        }
        AbstractButton b = (AbstractButton) c;
        String text = b.getText();
        if (isBoldDefault(b) && text != null)
        {
            size.width += b.getFontMetrics(b.getFont().deriveFont(java.awt.Font.BOLD)).stringWidth(text) - b.getFontMetrics(b.getFont()).stringWidth(text);
        }
        boolean iconOnlyOrSingleCharacter = text == null || text.length() <= 1;
        if (!iconOnlyOrSingleCharacter && !isToolBarButton(c))
        {
            int minimum = VioletStyle.getStyleInt(c, "minimumWidth", VioletStyle.getInt(prefix(c) + "minimumWidth", 72));
            size.width = Math.max(size.width, VioletStyle.scale(minimum));
        }
        return size;
    }

    /**
     * Border of the buttons: insets of the margin, a line of 1 (2 for the default light button) colored for the state
     */
    public static class ButtonBorder extends AbstractBorder implements UIResource
    {
        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height)
        {
            if (isToolBarButton(c) || !(c instanceof AbstractButton))
            {
                return;
            }
            AbstractButton b = (AbstractButton) c;
            String prefix = prefix(c);
            boolean isDefault = isDefaultButton(c);
            boolean focused = VioletStyle.isFocused(c) && b.isFocusPainted();
            Color color;
            if (!c.isEnabled())
            {
                color = UIManager.getColor(prefix + "disabledBorderColor");
            }
            else if (focused)
            {
                color = UIManager.getColor(prefix + "focusedBorderColor");
            }
            else if (b.getModel().isRollover())
            {
                color = VioletStyle.getStyleColor(b, "hoverBorderColor", UIManager.getColor(prefix + "hoverBorderColor"));
            }
            else if (isDefault)
            {
                color = UIManager.getColor("Button.default.borderColor");
            }
            else
            {
                color = VioletStyle.getStyleColor(b, "borderColor", UIManager.getColor(prefix + "borderColor"));
            }
            float width2 = isDefault && c.isEnabled() ? VioletStyle.getInt("Button.default.borderWidth", 1) : 1;
            Graphics2D g2 = VioletStyle.createGraphics(g);
            boolean innerFocus = focused && VioletStyle.isDark();
            VioletStyle.paintComponentBorder(g2, x, y, width, height, getArc(b), color, innerFocus, width2);
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c, Insets insets)
        {
            JComponent jc = (JComponent) c;
            String prefix = prefix(c);
            if (isToolBarButton(c))
            {
                Insets spacing = VioletStyle.getStyleInsets(jc, "toolbar.spacingInsets", UIManager.getInsets(prefix + "toolbar.spacingInsets"));
                Insets margin = VioletStyle.getStyleInsets(jc, "toolbar.margin", UIManager.getInsets(prefix + "toolbar.margin"));
                return set(insets, spacing.top + margin.top, spacing.left + margin.left, spacing.bottom + margin.bottom, spacing.right + margin.right);
            }
            Insets margin = c instanceof AbstractButton ? ((AbstractButton) c).getMargin() : null;
            if (margin == null || margin instanceof UIResource)
            {
                margin = VioletStyle.getStyleInsets(jc, "margin", UIManager.getInsets(prefix + "margin"));
            }
            return set(insets, 1 + margin.top, 1 + margin.left, 1 + margin.bottom, 1 + margin.right);
        }

        private static Insets set(Insets insets, int top, int left, int bottom, int right)
        {
            insets.top = VioletStyle.scale(top);
            insets.left = VioletStyle.scale(left);
            insets.bottom = VioletStyle.scale(bottom);
            insets.right = VioletStyle.scale(right);
            return insets;
        }
    }
}
