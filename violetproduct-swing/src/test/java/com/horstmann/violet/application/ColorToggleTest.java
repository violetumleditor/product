/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.application;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.horstmann.violet.framework.theme.FlatLightTheme;
import com.horstmann.violet.framework.theme.ITheme;
import com.horstmann.violet.framework.theme.ThemeManager;
import com.horstmann.violet.workspace.sidebar.colortools.ColorChoice;
import com.horstmann.violet.workspace.sidebar.colortools.ColorToolsBarPanel;

/**
 * A color chosen again loses its background (white), then any background (transparent), then is filled with its border color,
 * then gets its own colors back
 */
class ColorToggleTest
{

    @BeforeAll
    static void installTheme()
    {
        FlatLightTheme theme = new FlatLightTheme();
        new ThemeManager()
        {
            @Override
            public ITheme getTheme()
            {
                return theme;
            }
        };
    }

    @Test
    void shouldCycleThroughTheStatesOfTheCurrentColor()
    {
        ColorToolsBarPanel panel = new ColorToolsBarPanel();
        List<ColorChoice> applied = new ArrayList<ColorChoice>();
        panel.addColorChoiceChangeListener(applied::add);
        ColorChoice red = ColorChoice.PASTEL_RED;
        ColorChoice blue = ColorChoice.PASTEL_BLUE;
        panel.toggleColorChoice(red);
        panel.toggleColorChoice(red);
        panel.toggleColorChoice(red);
        panel.toggleColorChoice(red);
        panel.toggleColorChoice(red);
        panel.toggleColorChoice(blue);
        assertEquals(Arrays.asList(red, red.withoutBackground(), red.withTransparentBackground(), red.filled(), red, blue), applied);
        assertEquals(0, red.withTransparentBackground().getBackgroundColor().getAlpha());
        assertEquals(red.getBorderColor(), red.withTransparentBackground().getBorderColor());
    }

    @Test
    void shouldFillAnElementShownWithItsBorderOnly()
    {
        ColorToolsBarPanel panel = new ColorToolsBarPanel();
        panel.setShownColorChoice(ColorChoice.PASTEL_RED.withoutBackground());
        panel.toggleColorChoice(ColorChoice.PASTEL_RED);
        assertEquals(ColorChoice.PASTEL_RED.withTransparentBackground(), panel.getShownColorChoice());
        panel.toggleColorChoice(ColorChoice.PASTEL_RED);
        assertEquals(ColorChoice.PASTEL_RED.filled(), panel.getShownColorChoice());
        panel.toggleColorChoice(ColorChoice.PASTEL_RED);
        assertEquals(ColorChoice.PASTEL_RED, panel.getShownColorChoice());
    }

    @Test
    void shouldKeepTheDefaultColorAsItIs()
    {
        ColorToolsBarPanel panel = new ColorToolsBarPanel();
        panel.toggleColorChoice(ColorChoice.DEFAULT);
        panel.toggleColorChoice(ColorChoice.DEFAULT);
        panel.toggleColorChoice(ColorChoice.DEFAULT);
        assertEquals(ColorChoice.DEFAULT, panel.getShownColorChoice());
    }


    @Test
    void shouldLetWhatLiesBehindShowThroughATransparentBackground()
    {
        com.horstmann.violet.product.diagram.abstracts.IGraph graph = new com.horstmann.violet.product.diagram.classes.ClassDiagramGraph();
        com.horstmann.violet.product.diagram.classes.nodes.ClassNode node = new com.horstmann.violet.product.diagram.classes.nodes.ClassNode();
        graph.addNode(node, new java.awt.geom.Point2D.Double(0, 0));
        ColorChoice transparent = ColorChoice.PASTEL_RED.withTransparentBackground();
        node.setBackgroundColor(transparent.getBackgroundColor());
        node.setBorderColor(transparent.getBorderColor());
        java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(200, 200, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g2 = image.createGraphics();
        g2.setColor(java.awt.Color.GREEN);
        g2.fillRect(0, 0, 200, 200);
        node.draw(g2);
        g2.dispose();
        java.awt.geom.Rectangle2D bounds = node.getBounds();
        // Inside the class, away from its texts and lines: the green behind it
        assertEquals(java.awt.Color.GREEN.getRGB(), image.getRGB((int) bounds.getMaxX() - 4, (int) bounds.getMaxY() - 4));
    }

    @Test
    void shouldFillAGroupingAreaWithWhiteWhenItsBorderIsColoredAndItsBackgroundWhite()
    {
        com.horstmann.violet.product.diagram.abstracts.IGraph graph = new com.horstmann.violet.product.diagram.classes.ClassDiagramGraph();
        com.horstmann.violet.product.diagram.common.ContainerNode area = new com.horstmann.violet.product.diagram.common.ContainerNode();
        graph.addNode(area, new java.awt.geom.Point2D.Double(0, 0));
        java.awt.geom.Rectangle2D bounds = area.getBounds();
        int x = (int) bounds.getCenterX();
        int y = (int) bounds.getMaxY() - 6;
        // Default colors: only the frame, what lies behind shows through
        assertEquals(java.awt.Color.GREEN.getRGB(), drawOnGreen(area).getRGB(x, y));
        ColorChoice white = ColorChoice.PASTEL_RED.withoutBackground();
        area.setBackgroundColor(white.getBackgroundColor());
        area.setBorderColor(white.getBorderColor());
        assertEquals(java.awt.Color.WHITE.getRGB(), drawOnGreen(area).getRGB(x, y));
        ColorChoice transparent = ColorChoice.PASTEL_RED.withTransparentBackground();
        area.setBackgroundColor(transparent.getBackgroundColor());
        assertEquals(java.awt.Color.GREEN.getRGB(), drawOnGreen(area).getRGB(x, y));
    }

    private java.awt.image.BufferedImage drawOnGreen(com.horstmann.violet.product.diagram.abstracts.node.INode node)
    {
        java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(400, 400, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g2 = image.createGraphics();
        g2.setColor(java.awt.Color.GREEN);
        g2.fillRect(0, 0, 400, 400);
        node.draw(g2);
        g2.dispose();
        return image;
    }
}
