/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.theme.laf;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.font.GlyphVector;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.io.Serializable;

import javax.swing.AbstractButton;
import javax.swing.ButtonModel;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JMenuItem;
import javax.swing.UIManager;
import javax.swing.plaf.UIResource;

/**
 * The icons of the look and feel, all drawn with Java2D at any scale
 */
public final class VioletIcons
{

    private VioletIcons()
    {
    }

    /**
     * An icon drawn in a box of width x height units (scaled), anti-aliased
     */
    public abstract static class PaintedIcon implements Icon, UIResource, Serializable
    {
        private final int width;
        private final int height;

        protected PaintedIcon(int width, int height)
        {
            this.width = width;
            this.height = height;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y)
        {
            Graphics2D g2 = VioletStyle.createGraphics(g);
            g2.setRenderingHint(java.awt.RenderingHints.KEY_STROKE_CONTROL, java.awt.RenderingHints.VALUE_STROKE_PURE);
            g2.translate(x, y);
            float factor = VioletStyle.getScaleFactor();
            g2.scale(factor, factor);
            paint(c, g2);
            g2.dispose();
        }

        /** Paints in unscaled units, from 0,0 */
        protected abstract void paint(Component c, Graphics2D g2);

        @Override
        public int getIconWidth()
        {
            return VioletStyle.scale(this.width);
        }

        @Override
        public int getIconHeight()
        {
            return VioletStyle.scale(this.height);
        }
    }

    // ------------------------------------------------------------------ check box and radio button

    private abstract static class ToggleIcon extends PaintedIcon
    {
        ToggleIcon()
        {
            super(15, 15);
        }

        Color[] getColors(Component c)
        {
            AbstractButton b = (AbstractButton) c;
            ButtonModel m = b.getModel();
            boolean selected = m.isSelected();
            Color border, background, mark;
            if (!b.isEnabled())
            {
                border = UIManager.getColor("CheckBox.icon.disabledBorderColor");
                background = UIManager.getColor("CheckBox.icon.disabledBackground");
                mark = UIManager.getColor("CheckBox.icon.disabledCheckmarkColor");
            }
            else
            {
                boolean focused = VioletStyle.isFocused(b) && b.isFocusPainted();
                border = UIManager.getColor(selected ? "CheckBox.icon.selectedBorderColor" : "CheckBox.icon.borderColor");
                if (m.isPressed() || (m.isRollover() && !selected) || focused)
                {
                    border = UIManager.getColor("CheckBox.icon.focusedBorderColor");
                }
                background = UIManager.getColor(m.isPressed() && m.isArmed() ? "CheckBox.icon.pressedBackground"
                        : m.isRollover() ? "CheckBox.icon.hoverBackground" : focused ? "CheckBox.icon.focusedBackground"
                                : "CheckBox.icon.background");
                mark = UIManager.getColor("CheckBox.icon.checkmarkColor");
            }
            return new Color[] { border, background, mark };
        }
    }

    /** 15 x 15 square with rounded corners and a check mark */
    public static class CheckBoxIcon extends ToggleIcon
    {
        @Override
        protected void paint(Component c, Graphics2D g2)
        {
            Color[] colors = getColors(c);
            g2.setColor(colors[0]);
            g2.fill(VioletStyle.roundRect(1, 1, 13, 13, 4));
            g2.setColor(colors[1]);
            g2.fill(VioletStyle.roundRect(2, 2, 11, 11, 2));
            if (((AbstractButton) c).isSelected())
            {
                g2.setColor(colors[2]);
                paintCheckmark(g2, 1.5f, 0.6f);
            }
        }
    }

    static void paintCheckmark(Graphics2D g2, float dx, float dy)
    {
        Path2D path = new Path2D.Float();
        path.moveTo(dx + 3, dy + 6.5f);
        path.lineTo(dx + 5.25f, dy + 9);
        path.lineTo(dx + 9.5f, dy + 3.5f);
        g2.setStroke(new BasicStroke(1.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(path);
    }

    /** 15 x 15 circle with a dot */
    public static class RadioButtonIcon extends ToggleIcon
    {
        @Override
        protected void paint(Component c, Graphics2D g2)
        {
            Color[] colors = getColors(c);
            g2.setColor(colors[0]);
            g2.fill(new Ellipse2D.Float(1, 1, 13, 13));
            g2.setColor(colors[1]);
            g2.fill(new Ellipse2D.Float(2, 2, 11, 11));
            if (((AbstractButton) c).isSelected())
            {
                g2.setColor(colors[2]);
                float d = 8;
                g2.fill(new Ellipse2D.Float(7.5f - d / 2, 7.5f - d / 2, d, d));
            }
        }
    }

    // ------------------------------------------------------------------ menus

    /** Check mark of a check box menu item */
    public static class MenuCheckIcon extends PaintedIcon
    {
        public MenuCheckIcon()
        {
            super(15, 15);
        }

        @Override
        protected void paint(Component c, Graphics2D g2)
        {
            if (c instanceof AbstractButton && !((AbstractButton) c).isSelected())
            {
                return;
            }
            g2.setColor(getMenuMarkColor(c));
            paintCheckmark(g2, 1.5f, 0.6f);
        }
    }

    /** Dot of a radio button menu item */
    public static class MenuRadioIcon extends PaintedIcon
    {
        public MenuRadioIcon()
        {
            super(15, 15);
        }

        @Override
        protected void paint(Component c, Graphics2D g2)
        {
            if (c instanceof AbstractButton && !((AbstractButton) c).isSelected())
            {
                return;
            }
            g2.setColor(getMenuMarkColor(c));
            g2.fill(new Ellipse2D.Float(4, 4, 7, 7));
        }
    }

    static Color getMenuMarkColor(Component c)
    {
        if (!c.isEnabled())
        {
            return UIManager.getColor("CheckBoxMenuItem.icon.disabledCheckmarkColor");
        }
        if (c instanceof JMenuItem && ((JMenuItem) c).isArmed() && VioletStyle.isDark())
        {
            return UIManager.getColor("MenuItem.selectionForeground");
        }
        return UIManager.getColor("CheckBoxMenuItem.icon.checkmarkColor");
    }

    /** Chevron pointing in a direction (SwingConstants.NORTH, SOUTH, EAST, WEST), drawn in the middle of its box */
    public static class ChevronIcon extends PaintedIcon
    {
        private final int direction;
        private final String colorKey;
        private final float size;

        public ChevronIcon(int width, int height, int direction, float size, String colorKey)
        {
            super(width, height);
            this.direction = direction;
            this.size = size;
            this.colorKey = colorKey;
        }

        @Override
        protected void paint(Component c, Graphics2D g2)
        {
            Color color = UIManager.getColor(this.colorKey);
            if (c != null && !c.isEnabled())
            {
                Color disabled = UIManager.getColor("Menu.icon.disabledArrowColor");
                color = disabled != null ? disabled : color;
            }
            else if (c instanceof JMenuItem && ((JMenuItem) c).isArmed() && ((JMenuItem) c).getParent() instanceof javax.swing.JPopupMenu)
            {
                Color fg = UIManager.getColor("MenuItem.selectionForeground");
                if (VioletStyle.isDark() && fg != null)
                {
                    color = fg;
                }
            }
            g2.setColor(color);
            paintChevron(g2, this.direction, getIconWidth() / VioletStyle.getScaleFactor() / 2f,
                    getIconHeight() / VioletStyle.getScaleFactor() / 2f, this.size);
        }
    }

    /**
     * Paints a chevron of the given width (across its direction), centered on cx, cy
     */
    public static void paintChevron(Graphics2D g2, int direction, float cx, float cy, float width)
    {
        float half = width / 2, depth = width / 4;
        Path2D path = new Path2D.Float();
        switch (direction)
        {
        case javax.swing.SwingConstants.NORTH:
            path.moveTo(cx - half, cy + depth);
            path.lineTo(cx, cy - depth);
            path.lineTo(cx + half, cy + depth);
            break;
        case javax.swing.SwingConstants.SOUTH:
            path.moveTo(cx - half, cy - depth);
            path.lineTo(cx, cy + depth);
            path.lineTo(cx + half, cy - depth);
            break;
        case javax.swing.SwingConstants.WEST:
            path.moveTo(cx + depth, cy - half);
            path.lineTo(cx - depth, cy);
            path.lineTo(cx + depth, cy + half);
            break;
        default:
            path.moveTo(cx - depth, cy - half);
            path.lineTo(cx + depth, cy);
            path.lineTo(cx - depth, cy + half);
            break;
        }
        g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(path);
    }

    // ------------------------------------------------------------------ option pane

    /** 32 x 32 colored sign: i, !, x or ? */
    public static class OptionPaneIcon extends PaintedIcon
    {
        private final char sign;

        public OptionPaneIcon(char sign)
        {
            super(32, 32);
            this.sign = sign;
        }

        @Override
        protected void paint(Component c, Graphics2D g2)
        {
            Color color = this.sign == '!' ? new Color(0xEDA200) : this.sign == 'x' ? new Color(0xDB5860) : new Color(0x389FD6);
            g2.setColor(color);
            if (this.sign == '!')
            {
                Path2D triangle = new Path2D.Float();
                triangle.moveTo(16, 3);
                triangle.quadTo(18, 3, 19, 5);
                triangle.lineTo(30, 26);
                triangle.quadTo(31, 29, 28, 29);
                triangle.lineTo(4, 29);
                triangle.quadTo(1, 29, 2, 26);
                triangle.lineTo(13, 5);
                triangle.quadTo(14, 3, 16, 3);
                g2.fill(triangle);
                g2.setColor(Color.WHITE);
                g2.fill(VioletStyle.roundRect(14.5f, 10, 3, 11, 3));
                g2.fill(new Ellipse2D.Float(14.4f, 23, 3.2f, 3.2f));
                return;
            }
            g2.fill(new Ellipse2D.Float(2, 2, 28, 28));
            g2.setColor(Color.WHITE);
            if (this.sign == 'x')
            {
                g2.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(new Line2D.Float(11, 11, 21, 21));
                g2.draw(new Line2D.Float(21, 11, 11, 21));
            }
            else if (this.sign == 'i')
            {
                g2.fill(new Ellipse2D.Float(14.3f, 7.5f, 3.4f, 3.4f));
                g2.fill(VioletStyle.roundRect(14.5f, 13, 3, 12, 3));
            }
            else
            {
                Font font = new Font(Font.SANS_SERIF, Font.BOLD, 20);
                GlyphVector gv = font.createGlyphVector(g2.getFontRenderContext(), "?");
                Rectangle2D b = gv.getVisualBounds();
                g2.fill(gv.getOutline((float) (16 - b.getCenterX()), (float) (16 - b.getCenterY())));
            }
        }
    }

    // ------------------------------------------------------------------ title bar

    /** Window button symbols: 'x' close, 'm' maximize, 'r' restore, '_' iconify */
    public static class WindowIcon extends PaintedIcon
    {
        private final char symbol;

        public WindowIcon(char symbol)
        {
            super(44, 30);
            this.symbol = symbol;
        }

        @Override
        protected void paint(Component c, Graphics2D g2)
        {
            g2.setColor(c != null ? c.getForeground() : Color.WHITE);
            g2.setStroke(new BasicStroke(1f));
            float cx = 22, cy = 15, s = 10;
            switch (this.symbol)
            {
            case 'x':
                g2.draw(new Line2D.Float(cx - s / 2, cy - s / 2, cx + s / 2, cy + s / 2));
                g2.draw(new Line2D.Float(cx + s / 2, cy - s / 2, cx - s / 2, cy + s / 2));
                break;
            case 'm':
                g2.draw(VioletStyle.roundRect(cx - s / 2 + 0.5f, cy - s / 2 + 0.5f, s - 1, s - 1, 2));
                break;
            case 'r':
                g2.draw(VioletStyle.roundRect(cx - s / 2 + 0.5f, cy - s / 2 + 2.5f, s - 3, s - 3, 2));
                Path2D back = new Path2D.Float();
                back.moveTo(cx - s / 2 + 2.5f, cy - s / 2 + 0.5f);
                back.lineTo(cx + s / 2 - 1.5f, cy - s / 2 + 0.5f);
                back.quadTo(cx + s / 2 - 0.5f, cy - s / 2 + 0.5f, cx + s / 2 - 0.5f, cy - s / 2 + 1.5f);
                back.lineTo(cx + s / 2 - 0.5f, cy + s / 2 - 2.5f);
                g2.draw(back);
                break;
            default:
                g2.draw(new Line2D.Float(cx - s / 2, cy + 0.5f, cx + s / 2, cy + 0.5f));
                break;
            }
        }
    }

    // ------------------------------------------------------------------ text field clear button

    /** Small grey disc with a cross */
    public static class ClearIcon extends PaintedIcon
    {
        public ClearIcon()
        {
            super(16, 16);
        }

        @Override
        protected void paint(Component c, Graphics2D g2)
        {
            Color fg = UIManager.getColor("TextField.foreground");
            boolean hover = c instanceof JComponent && Boolean.TRUE.equals(((JComponent) c).getClientProperty("violet.clearHover"));
            g2.setColor(VioletColors.fade(fg != null ? fg : Color.GRAY, hover ? 45 : 30));
            g2.fill(new Ellipse2D.Float(1.5f, 1.5f, 13, 13));
            g2.setColor(UIManager.getColor("TextField.background"));
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Line2D.Float(5.5f, 5.5f, 10.5f, 10.5f));
            g2.draw(new Line2D.Float(10.5f, 5.5f, 5.5f, 10.5f));
        }
    }

    // ------------------------------------------------------------------ file chooser

    /**
     * File chooser icons: 'd' folder, 'f' file, 'c' computer, 'h' hard drive, 'u' up folder, 'H' home, 'n' new folder, 'l' list,
     * 'D' details
     */
    public static class FileIcon extends PaintedIcon
    {
        private final char kind;

        public FileIcon(char kind)
        {
            super(16, 16);
            this.kind = kind;
        }

        @Override
        protected void paint(Component c, Graphics2D g2)
        {
            Color line = VioletStyle.isDark() ? new Color(0xAFB1B3) : new Color(0x6E6E6E);
            g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (this.kind)
            {
            case 'd':
            case 'u':
            case 'n':
            {
                Path2D folder = new Path2D.Float();
                folder.moveTo(1.5f, 3.5f);
                folder.lineTo(6, 3.5f);
                folder.lineTo(7.5f, 5);
                folder.lineTo(14.5f, 5);
                folder.lineTo(14.5f, 13.5f);
                folder.lineTo(1.5f, 13.5f);
                folder.closePath();
                g2.setColor(this.kind == 'd' ? new Color(0xF4C34E) : line);
                if (this.kind == 'd')
                {
                    g2.fill(folder);
                }
                else
                {
                    g2.draw(folder);
                    if (this.kind == 'u')
                    {
                        g2.draw(new Line2D.Float(8, 7.5f, 8, 11.5f));
                        paintChevron(g2, javax.swing.SwingConstants.NORTH, 8, 8.5f, 4);
                    }
                    else
                    {
                        g2.draw(new Line2D.Float(8, 7.5f, 8, 11.5f));
                        g2.draw(new Line2D.Float(6, 9.5f, 10, 9.5f));
                    }
                }
                break;
            }
            case 'c':
                g2.setColor(line);
                g2.draw(VioletStyle.roundRect(1.5f, 2.5f, 13, 9, 2));
                g2.draw(new Line2D.Float(5, 14, 11, 14));
                break;
            case 'h':
                g2.setColor(line);
                g2.draw(VioletStyle.roundRect(1.5f, 5.5f, 13, 6, 2));
                g2.fill(new Ellipse2D.Float(11, 8, 1.6f, 1.6f));
                break;
            case 'H':
            {
                g2.setColor(line);
                Path2D house = new Path2D.Float();
                house.moveTo(2, 8);
                house.lineTo(8, 2.5f);
                house.lineTo(14, 8);
                house.moveTo(3.5f, 7);
                house.lineTo(3.5f, 13.5f);
                house.lineTo(12.5f, 13.5f);
                house.lineTo(12.5f, 7);
                g2.draw(house);
                break;
            }
            case 'l':
                g2.setColor(line);
                for (int i = 0; i < 3; i++)
                {
                    g2.fill(new Rectangle2D.Float(2, 3 + i * 4, 2, 2));
                    g2.draw(new Line2D.Float(6, 4 + i * 4, 14, 4 + i * 4));
                }
                break;
            case 'D':
                g2.setColor(line);
                g2.draw(VioletStyle.roundRect(1.5f, 2.5f, 13, 11, 1));
                g2.draw(new Line2D.Float(1.5f, 6, 14.5f, 6));
                g2.draw(new Line2D.Float(6, 2.5f, 6, 13.5f));
                break;
            default:
            {
                Path2D file = new Path2D.Float();
                file.moveTo(3.5f, 1.5f);
                file.lineTo(9.5f, 1.5f);
                file.lineTo(12.5f, 4.5f);
                file.lineTo(12.5f, 14.5f);
                file.lineTo(3.5f, 14.5f);
                file.closePath();
                g2.setColor(line);
                g2.draw(file);
                g2.draw(new Line2D.Float(9.5f, 1.5f, 9.5f, 4.5f));
                g2.draw(new Line2D.Float(9.5f, 4.5f, 12.5f, 4.5f));
                break;
            }
            }
        }
    }
}
