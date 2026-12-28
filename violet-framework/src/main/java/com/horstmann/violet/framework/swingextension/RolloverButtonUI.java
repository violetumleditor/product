/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.swingextension;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.geom.Rectangle2D;

import javax.swing.AbstractButton;
import javax.swing.ButtonModel;
import javax.swing.JComponent;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;

import com.horstmann.violet.framework.theme.ThemeManager;

public class RolloverButtonUI extends BasicButtonUI
{

    public RolloverButtonUI(Color rolloverColor, Color rolloverBorderColor, Color defaultColor)
    {
        super();
        this.defaultColor = defaultColor;
        this.rolloverColor = rolloverColor;
        this.rolloverBorderColor = rolloverBorderColor;
    }

    protected void installDefaults(AbstractButton b)
    {
        super.installDefaults(b);
        b.setOpaque(true);
        b.setBorderPainted(false);
        b.setRolloverEnabled(true);
        b.setFont(b.getFont().deriveFont(Font.PLAIN));
        b.setBorder(new EmptyBorder(VGAP, HGAP, VGAP, HGAP));
    }

    // public Dimension getPreferredSize(JComponent c)
    // {
    // Dimension preferredSize = super.getPreferredSize(c);
    // return new Dimension((int) preferredSize.getWidth() + 2 * HGAP, (int) preferredSize.getHeight() + 2 * VGAP);
    // }

    public void paint(Graphics g, JComponent c)
    {
        AbstractButton b = (AbstractButton) c;
        ButtonModel model = b.getModel();
        clearTextShiftOffset();

        Color borderColor = defaultColor;
        Color startColor = defaultColor;
        Color endColor = defaultColor;

        if (model.isArmed() && model.isPressed())
        {
            borderColor = rolloverBorderColor;
            startColor = rolloverColor;
            endColor = rolloverColor.brighter().brighter();
        }
        else if (model.isRollover())
        {
            borderColor = rolloverBorderColor;
            startColor = rolloverColor.brighter().brighter();
            endColor = rolloverColor;
        }

        paintBackground(g, startColor, endColor, c);
        paintBorder(g, borderColor, c);
        paintText(g, c);

    }

    private void paintText(Graphics g, JComponent c)
    {
        AbstractButton b = (AbstractButton) c;
        String text = b.getText();
        Color currentColor = g.getColor();
        g.setColor(rolloverBorderColor);
        FontMetrics fontMetrics = g.getFontMetrics();
        Rectangle2D stringBounds = fontMetrics.getStringBounds(text, g);
        g.setFont(ThemeManager.getInstance().getTheme().getToggleButtonFont());
        g.drawString(text, (int) (c.getWidth() / 2 - stringBounds.getWidth() / 2), (int) (c.getHeight() / 2
                + stringBounds.getHeight() / 2 - 2));
        g.setColor(currentColor);
    }

    private void paintBackground(Graphics g, Color startColor, Color endColor, JComponent c)
    {

        Graphics2D g2 = (Graphics2D) g;
        Paint currentPaint = g2.getPaint();
        GradientPaint paint = new GradientPaint(c.getWidth() / 2, -c.getHeight() * 2, startColor, c.getWidth() / 2, c.getHeight()
                + c.getHeight() / 4, endColor);
        g2.setPaint(paint);
        g2.fillRect(0, 0, c.getWidth(), c.getHeight());
        g2.setPaint(currentPaint);
    }

    private void paintBorder(Graphics g, Color borderColor, JComponent c)
    {
        Color currentColor = g.getColor();
        g.setColor(borderColor);
        g.drawRect(0, 0, c.getWidth() - 1, c.getHeight() - 1);
        g.setColor(currentColor);
    }

    private Color defaultColor;
    private Color rolloverColor;
    private Color rolloverBorderColor;

    private static final int HGAP = 6;
    private static final int VGAP = 2;

}
