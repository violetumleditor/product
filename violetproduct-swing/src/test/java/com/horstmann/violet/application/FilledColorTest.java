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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.function.IntPredicate;
import java.util.function.Predicate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.horstmann.violet.framework.file.GraphFile;
import com.horstmann.violet.product.diagram.abstracts.ChangingElements;
import com.horstmann.violet.product.diagram.abstracts.IColorable;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;
import com.horstmann.violet.product.diagram.classes.ClassDiagramGraph;
import com.horstmann.violet.product.diagram.classes.nodes.ClassNode;
import com.horstmann.violet.product.diagram.common.BasicRectangleNode;
import com.horstmann.violet.product.diagram.common.FreeTextNode;
import com.horstmann.violet.workspace.Workspace;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.sidebar.colortools.ColorChoice;
import com.horstmann.violet.workspace.sidebar.colortools.ColorToolsBarPanel;

/**
 * A color chosen a third time fills the selected node with its border color. The texts are then drawn white wherever they lie
 * upon that dark fill, whatever their colors, and keep their colors elsewhere; nothing is stored for that.
 */
@ExtendWith(OnEventDispatchThread.class)
class FilledColorTest
{
    private Workspace workspace;
    private IEditorPart editorPart;
    private IGraph graph;
    private ColorToolsBarPanel palette;

    @BeforeEach
    void createDiagram()
    {
        GroupAndOrderTest.registerBeans();
        this.workspace = new Workspace(new GraphFile(ClassDiagramGraph.class));
        this.editorPart = this.workspace.getEditorPart();
        this.graph = this.editorPart.getGraph();
        this.palette = (ColorToolsBarPanel) this.workspace.getSideBar().getColorChoiceBar();
    }

    @Test
    void shouldFillANodeWithoutChangingTheColorOfItsText()
    {
        ClassNode node = addClass("Commande", 100, 100);
        this.editorPart.getSelectionHandler().setSelectedElement(node);
        ColorChoice blue = ColorChoice.PASTEL_BLUE;

        this.palette.toggleColorChoice(blue);
        this.palette.toggleColorChoice(blue);
        this.palette.toggleColorChoice(blue);
        // Third click: no background at all
        assertEquals(0, node.getBackgroundColor().getAlpha());
        this.palette.toggleColorChoice(blue);

        assertEquals(blue.getBorderColor(), node.getBackgroundColor());
        assertEquals(blue.getBorderColor(), node.getBorderColor());
        assertEquals(ColorChoice.DEFAULT_TEXT_COLOR, node.getTextColor());
    }

    @Test
    void shouldDrawTheTextOfAFilledNodeWhite()
    {
        ClassNode node = addClass("Commande", 100, 100);
        fill(node, ColorChoice.PASTEL_BLUE);

        BufferedImage image = draw();

        Rectangle inside = shrink(getBoundsOnGraph(node), 3);
        assertTrue(count(image, inside, this::isWhite) > 20, "white letters");
        assertEquals(0, count(image, inside, this::isDark), "no dark letter");
    }

    @Test
    void shouldDrawWhiteATextOfItsOwnColor()
    {
        ClassNode node = addClass("Commande", 100, 100);
        node.setTextColor(Color.RED);
        fill(node, ColorChoice.PASTEL_BLUE);

        BufferedImage image = draw();

        Rectangle inside = shrink(getBoundsOnGraph(node), 3);
        assertTrue(count(image, inside, this::isWhite) > 20, "white letters");
        assertEquals(0, count(image, inside, this::isReddish), "no red letter");
    }

    @Test
    void shouldInvertOnlyThePartOfATextUponTheFill()
    {
        BasicRectangleNode rectangle = new BasicRectangleNode();
        assertTrue(this.graph.addNode(rectangle, new Point2D.Double(100, 300)));
        fill(rectangle, ColorChoice.PASTEL_BLUE);
        Rectangle fillBounds = getBoundsOnGraph(rectangle);
        FreeTextNode freeText = new FreeTextNode();
        MultiLineString text = new MultiLineString();
        text.setText("Un texte qui déborde largement");
        freeText.setText(text);
        assertTrue(this.graph.addNode(freeText, new Point2D.Double(fillBounds.getMaxX() - 40, fillBounds.getCenterY() - 10)));

        BufferedImage image = draw();

        Rectangle textBounds = getBoundsOnGraph(freeText);
        Rectangle upon = shrink(textBounds.intersection(fillBounds), 2);
        Rectangle beside = new Rectangle((int) fillBounds.getMaxX() + 2, textBounds.y, (int) textBounds.getMaxX() - (int) fillBounds.getMaxX() - 2,
                textBounds.height);
        assertTrue(count(image, upon, this::isWhite) > 10, "white letters upon the fill");
        assertEquals(0, count(image, upon, this::isDark), "no dark letter upon the fill");
        assertTrue(count(image, beside, this::isDark) > 10, "dark letters beside the fill");
    }

    @Test
    void shouldKeepTheTextOfANodeDrawnUponAFilledNode()
    {
        BasicRectangleNode rectangle = new BasicRectangleNode();
        assertTrue(this.graph.addNode(rectangle, new Point2D.Double(100, 300)));
        rectangle.setPreferredSize(new Rectangle2D.Double(0, 0, 400, 300));
        fill(rectangle, ColorChoice.PASTEL_BLUE);
        // Added beside it (a point upon it would ask the rectangle to take it), then moved upon it
        ClassNode node = addClass("Commande", 600, 600);
        node.setLocation(new Point2D.Double(150, 350));

        BufferedImage image = draw();

        Rectangle inside = shrink(getBoundsOnGraph(node), 3);
        assertTrue(count(image, inside, this::isDark) > 20, "dark letters upon the white class");
        assertTrue(getBoundsOnGraph(rectangle).contains(getBoundsOnGraph(node)));
    }

    @Test
    void shouldDrawInLayersAFilledNodeMovedFarFromTheTextsUntilItComesUponOne()
    {
        // A pixel art: filled rectangles without text; a class with its name elsewhere
        BasicRectangleNode pixel = new BasicRectangleNode();
        assertTrue(this.graph.addNode(pixel, new Point2D.Double(100, 300)));
        fill(pixel, ColorChoice.PASTEL_BLUE);
        BasicRectangleNode neighbor = new BasicRectangleNode();
        assertTrue(this.graph.addNode(neighbor, new Point2D.Double(400, 300)));
        fill(neighbor, ColorChoice.PASTEL_RED);
        ClassNode node = addClass("Commande", 100, 600);

        Predicate<Object> changing = this.graph.getChangingElements(List.of(pixel), List.of());

        assertNotNull(changing, "no text near the filled node: drawn in layers");
        assertTrue(changing.test(pixel));
        assertFalse(changing.test(node));
        ChangingElements watched = assertInstanceOf(ChangingElements.class, changing);
        assertTrue(watched.isValid());
        // Moved upon the name of the class, which it would draw white: asked again
        pixel.setLocation(new Point2D.Double(getBoundsOnGraph(node).x, getBoundsOnGraph(node).y));
        assertFalse(watched.isValid());
        assertNull(this.graph.getChangingElements(List.of(pixel), List.of()), "upon a text that doesn't move: everything drawn");
    }

    @Test
    void shouldNotDrawWhiteNorInvertABlankText()
    {
        BasicRectangleNode rectangle = new BasicRectangleNode();
        assertTrue(this.graph.addNode(rectangle, new Point2D.Double(100, 300)));
        fill(rectangle, ColorChoice.PASTEL_BLUE);

        BufferedImage image = draw();

        assertEquals(0, count(image, shrink(getBoundsOnGraph(rectangle), 3), this::isWhite), "a blank text draws nothing");
    }

    private ClassNode addClass(String name, double x, double y)
    {
        ClassNode node = new ClassNode();
        MultiLineString text = new MultiLineString();
        text.setText(name);
        node.setName(text);
        assertTrue(this.graph.addNode(node, new Point2D.Double(x, y)));
        return node;
    }

    private void fill(INode node, ColorChoice choice)
    {
        ColorChoice filled = choice.filled();
        ((IColorable) node).setBackgroundColor(filled.getBackgroundColor());
        ((IColorable) node).setBorderColor(filled.getBorderColor());
    }

    private BufferedImage draw()
    {
        BufferedImage image = new BufferedImage(800, 800, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, image.getWidth(), image.getHeight());
        this.graph.draw(g2);
        g2.dispose();
        return image;
    }

    private Rectangle getBoundsOnGraph(INode node)
    {
        Point2D location = node.getLocationOnGraph();
        Rectangle2D bounds = node.getBounds();
        return new Rectangle2D.Double(location.getX(), location.getY(), bounds.getWidth(), bounds.getHeight()).getBounds();
    }

    private Rectangle shrink(Rectangle r, int gap)
    {
        return new Rectangle(r.x + gap, r.y + gap, r.width - 2 * gap, r.height - 2 * gap);
    }

    private int count(BufferedImage image, Rectangle area, IntPredicate test)
    {
        int count = 0;
        for (int y = area.y; y < area.getMaxY(); y++)
        {
            for (int x = area.x; x < area.getMaxX(); x++)
            {
                if (test.test(image.getRGB(x, y)))
                {
                    count++;
                }
            }
        }
        return count;
    }

    private boolean isWhite(int rgb)
    {
        return red(rgb) > 240 && green(rgb) > 240 && blue(rgb) > 240;
    }

    /** A dark grey: a letter in the default color, never the fill, which has a hue */
    private boolean isDark(int rgb)
    {
        boolean isGrey = Math.abs(red(rgb) - green(rgb)) < 25 && Math.abs(green(rgb) - blue(rgb)) < 25;
        return isGrey && red(rgb) + green(rgb) + blue(rgb) < 330;
    }

    private boolean isReddish(int rgb)
    {
        return red(rgb) > green(rgb) + 60;
    }

    private int red(int rgb)
    {
        return (rgb >> 16) & 0xFF;
    }

    private int green(int rgb)
    {
        return (rgb >> 8) & 0xFF;
    }

    private int blue(int rgb)
    {
        return rgb & 0xFF;
    }
}
