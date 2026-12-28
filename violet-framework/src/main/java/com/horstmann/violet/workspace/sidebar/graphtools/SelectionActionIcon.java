/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.sidebar.graphtools;

import java.awt.BasicStroke;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.Icon;

import com.horstmann.violet.framework.theme.ThemeManager;

/**
 * Icons of the actions on the selection, drawn like the icons of the selection, lasso and navigation tools: a shape filled in the
 * accent color of the theme
 */
public enum SelectionActionIcon implements Icon
{
    /** A square and a circle in a dashed frame */
    GROUP
    {
        @Override
        Shape createShape()
        {
            Stroke dashes = new BasicStroke(1.6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[] { 3f, 2f }, 0f);
            Area shape = new Area(dashes.createStrokedShape(new Rectangle2D.Double(1, 1, 18, 18)));
            shape.add(new Area(new RoundRectangle2D.Double(4.5, 4.5, 6, 6, 1.5, 1.5)));
            shape.add(new Area(new Ellipse2D.Double(10, 10, 5.5, 5.5)));
            return shape;
        }
    },

    /** The square and the circle of the group, apart, without frame */
    UNGROUP
    {
        @Override
        Shape createShape()
        {
            Area shape = new Area(new RoundRectangle2D.Double(1, 1, 8, 8, 2, 2));
            shape.add(new Area(new Ellipse2D.Double(11, 11, 8, 8)));
            return shape;
        }
    },

    /** A filled square behind an outlined one */
    SEND_TO_BACK
    {
        @Override
        Shape createShape()
        {
            Shape front = new RoundRectangle2D.Double(1.5, 1.5, 11, 11, 2.5, 2.5);
            Area shape = new Area(new RoundRectangle2D.Double(7.5, 7.5, 11, 11, 2.5, 2.5));
            // Room around the front square, so that the one behind shows below it
            shape.subtract(new Area(new BasicStroke(4.5f).createStrokedShape(front)));
            shape.subtract(new Area(front));
            shape.add(new Area(new BasicStroke(1.6f).createStrokedShape(front)));
            return shape;
        }
    };

    abstract Shape createShape();

    @Override
    public int getIconWidth()
    {
        return ICON_SIZE;
    }

    @Override
    public int getIconHeight()
    {
        return ICON_SIZE;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y)
    {
        Shape shape = createShape();
        Rectangle2D shapeBounds = shape.getBounds2D();
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.translate(x + ICON_SIZE / 2.0, y + ICON_SIZE / 2.0);
        g2.scale(ICON_SCALE, ICON_SCALE);
        g2.translate(-shapeBounds.getCenterX(), -shapeBounds.getCenterY());
        g2.setColor(ThemeManager.getInstance().getTheme().getToggleButtonSelectedBorderColor());
        g2.fill(shape);
        g2.dispose();
    }

    private static final int ICON_SIZE = 20;
    /** As the icons of the selection, lasso and navigation tools */
    private static final double ICON_SCALE = 0.75;
}
