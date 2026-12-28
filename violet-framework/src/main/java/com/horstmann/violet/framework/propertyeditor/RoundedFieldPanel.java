/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.propertyeditor;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.UIManager;

/**
 * A panel drawn like a text field (background, thin rounded border), holding small buttons in the property editor. Colors are read
 * when painting, so that it follows the theme.
 */
public class RoundedFieldPanel extends JPanel
{
    /**
     * @param layout of the content
     * @param padding between the border and the content
     */
    public RoundedFieldPanel(LayoutManager layout, int padding)
    {
        super(layout);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(padding, padding, padding, padding));
    }

    @Override
    protected void paintComponent(Graphics g)
    {
        Graphics2D g2 = (Graphics2D) g.create();
        try
        {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            RoundRectangle2D shape = new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1, getHeight() - 1, ARC, ARC);
            Color background = UIManager.getColor("TextField.background");
            if (background != null)
            {
                g2.setColor(background);
                g2.fill(shape);
            }
            Color border = UIManager.getColor("Component.borderColor");
            g2.setColor(border != null ? border : Color.GRAY);
            g2.setStroke(new BasicStroke(1));
            g2.draw(shape);
        }
        finally
        {
            g2.dispose();
        }
        super.paintComponent(g);
    }

    private static final int ARC = 8;
}
