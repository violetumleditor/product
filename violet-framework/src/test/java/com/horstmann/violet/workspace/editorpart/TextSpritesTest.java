/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.editorpart;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.function.Function;

import org.junit.jupiter.api.Test;

import com.horstmann.violet.framework.theme.DarkDiagramGraphics2D;
import com.horstmann.violet.product.diagram.abstracts.property.MultiLineString;

/**
 * The texts drawn on the screen from the images of their characters have exactly the pixels of a direct drawing, in the light
 * and the dark themes, at any zoom, fraction of pixel or rotation.
 */
class TextSpritesTest
{
    private static final String TEXT = "<html><div style=\"text-align:center;font-size:12pt;\">VLAN: MTR<br>https 443<br>"
            + "<b>flux d'&#233;tat</b> <font color=\"#c0392b\">des barres AV</font></div></html>";

    @Test
    void shouldDrawTheSamePixelsAsADirectFilling()
    {
        double[][] transforms = { { 1, 0, 0, 0 }, { 1, 0.3, 0.7, 0 }, { 1.1892, 0.25, 0.5, 0 }, { 0.8409, 0.61, 0.13, 0 },
                { 2, 0.5, 0.5, 0 }, { 1, 0.4, 0.2, 0.35 }, { 1.4142, 0, 0, -0.8 } };
        for (boolean isDark : new boolean[] { false, true })
        {
            Function<Graphics2D, Graphics2D> theme = isDark ? DarkDiagramGraphics2D::new : g -> g;
            for (double[] transform : transforms)
            {
                MultiLineString text = text();
                BufferedImage expected = draw(text, transform, theme, null);
                TextSprites sprites = new TextSprites();
                // First time drawn directly, then from the images, which must not change anything
                for (int i = 0; i < 3; i++)
                {
                    BufferedImage actual = draw(text, transform, theme, sprites);
                    assertSameImage((isDark ? "dark " : "light ") + java.util.Arrays.toString(transform) + " #" + i, expected,
                            actual);
                }
                assertTrue(sprites.getImageCount() > 0, "the images are used");
            }
        }
    }

    @Test
    void shouldKeepTheImagesOfAMovingTextByWholePixels()
    {
        MultiLineString text = text();
        TextSprites sprites = new TextSprites();
        draw(text, new double[] { 1, 0.25, 0.5, 0 }, g -> g, sprites);
        draw(text, new double[] { 1, 0.25, 0.5, 0 }, g -> g, sprites);
        int images = sprites.getImageCount();
        // Moved by whole pixels: the same images
        for (int i = 1; i <= 5; i++)
        {
            BufferedImage expected = draw(text, new double[] { 1, 0.25 + i * 7, 0.5 + i * 3, 0 }, g -> g, null);
            BufferedImage actual = draw(text, new double[] { 1, 0.25 + i * 7, 0.5 + i * 3, 0 }, g -> g, sprites);
            assertSameImage("moved " + i, expected, actual);
        }
        assertEquals(images, sprites.getImageCount());
    }

    private static MultiLineString text()
    {
        MultiLineString text = new MultiLineString();
        text.setText(TEXT);
        return text;
    }

    /**
     * @param transform zoom, translation x, translation y, rotation
     * @param sprites null to draw directly
     */
    private static BufferedImage draw(MultiLineString text, double[] transform, Function<Graphics2D, Graphics2D> theme,
            TextSprites sprites)
    {
        BufferedImage image = new BufferedImage(400, 260, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        g2.setColor(new Color(0xF6F6F8));
        g2.fillRect(0, 0, 400, 260);
        g2.setClip(7, 5, 380, 240);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        AffineTransform t = new AffineTransform();
        t.translate(40 + transform[1], 30 + transform[2]);
        t.scale(transform[0], transform[0]);
        t.rotate(transform[3], 80, 40);
        g2.transform(t);
        Graphics2D screen = sprites == null ? g2 : new TextSpriteGraphics2D(g2, sprites);
        Graphics2D diagram = theme.apply(screen);
        diagram.setColor(new Color(91, 91, 91));
        text.draw(diagram, new Rectangle2D.Double(0, 0, 160, 80));
        g2.dispose();
        return image;
    }

    private static void assertSameImage(String name, BufferedImage expected, BufferedImage actual)
    {
        int differences = 0;
        for (int x = 0; x < expected.getWidth(); x++)
        {
            for (int y = 0; y < expected.getHeight(); y++)
            {
                if (expected.getRGB(x, y) != actual.getRGB(x, y))
                {
                    differences++;
                }
            }
        }
        assertEquals(0, differences, name + ": pixels differing");
    }
}
