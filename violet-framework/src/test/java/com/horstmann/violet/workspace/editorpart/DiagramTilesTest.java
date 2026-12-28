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
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.awt.image.DataBuffer;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * Tiles drawn together hold pixels of their own: sub-images of the image drawn for them all kept that whole image in memory as
 * long as any of them was kept, beyond the budget of the tiles.
 */
class DiagramTilesTest
{
    @Test
    void shouldKeepEachTileInAnImageOfItsOwnWithThePixelsDrawn() throws Exception
    {
        DiagramTiles tiles = new DiagramTiles();
        int size = DiagramTiles.TILE_SIZE;
        BufferedImage screen = new BufferedImage(3 * size, 2 * size, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = screen.createGraphics();
        Rectangle visible = new Rectangle(0, 0, 3 * size, 2 * size);
        g2.setClip(visible);
        List<Object> key = List.of("content");

        tiles.paint(g2, visible, visible, new Point(0, 0), key, imageGraphics -> {
            // A different color in each tile, to check where its pixels come from
            for (int column = 0; column < 3; column++)
            {
                for (int row = 0; row < 2; row++)
                {
                    imageGraphics.setColor(new Color(40 * column + 1, 60 * row + 1, 7));
                    imageGraphics.fillRect(column * size, row * size, size, size);
                }
            }
        });
        g2.dispose();

        Map<Long, BufferedImage> kept = getTiles(tiles);
        assertEquals(6, kept.size());
        Set<DataBuffer> buffers = Collections.newSetFromMap(new IdentityHashMap<DataBuffer, Boolean>());
        for (BufferedImage aTile : kept.values())
        {
            assertEquals(size, aTile.getWidth());
            assertEquals(size, aTile.getHeight());
            assertEquals(size * size, aTile.getRaster().getDataBuffer().getSize(), "no pixel of another tile");
            buffers.add(aTile.getRaster().getDataBuffer());
        }
        assertEquals(6, buffers.size(), "no pixels shared");
        for (int column = 0; column < 3; column++)
        {
            for (int row = 0; row < 2; row++)
            {
                int expected = new Color(40 * column + 1, 60 * row + 1, 7).getRGB();
                assertEquals(expected, screen.getRGB(column * size + 5, row * size + 9));
                assertEquals(expected, screen.getRGB(column * size + size - 1, row * size + size - 1));
            }
        }
        assertTrue(tiles.getTileCount() > 0);
    }

    /**
     * The tiles just outside the view are drawn ahead while nothing else happens (scroll bars moving the view faster than the hand:
     * user's report, 2026-12-08), with the same pixels as a paint there, so that a move of the view only copies them
     */
    @Test
    void shouldDrawTheTilesAroundTheViewAheadWithThePixelsOfAPaint()
    {
        int size = DiagramTiles.TILE_SIZE;
        Rectangle whole = new Rectangle(0, 0, 10 * size, 10 * size);
        int[] passes = new int[1];
        DiagramTiles.Painter painter = imageGraphics -> {
            passes[0]++;
            drawPattern(imageGraphics, whole);
        };
        List<Object> key = List.of("content");
        DiagramTiles tiles = new DiagramTiles();
        // The view: 3 x 2 tiles, not on their edges, in the middle of the editor
        Rectangle visible = new Rectangle(4 * size + 100, 4 * size + 50, 3 * size - 40, 2 * size - 60);
        paint(tiles, visible, whole, key, painter);
        // The view moves down by a few pixels: rows below are drawn ahead first
        visible.translate(0, 30);
        paint(tiles, visible, whole, key, painter);
        int steps = 0;
        while (tiles.drawAhead(key, painter, 0))
        {
            steps++;
        }
        assertTrue(steps > 3, "a few tiles at a time");
        assertTrue(!tiles.drawAhead(List.of("other content"), painter, 0), "nothing drawn ahead for another content");

        // A move of the view by about one tile in any direction, and two downwards, now only copies tiles
        for (int[] move : new int[][] { { 0, 2 * size }, { 0, -2 * size }, { size, 0 }, { -size, 0 }, { -size, 0 }, { size, -size } })
        {
            int before = passes[0];
            visible.translate(move[0], move[1]);
            BufferedImage shown = paint(tiles, visible, whole, key, painter);
            assertEquals(before, passes[0], "nothing drawn for the move " + move[0] + ", " + move[1]);
            // The same pixels as tiles drawn by a paint at that place
            BufferedImage painted = paint(new DiagramTiles(), visible, whole, key, imageGraphics -> drawPattern(imageGraphics, whole));
            for (int y = 0; y < shown.getHeight(); y++)
            {
                for (int x = 0; x < shown.getWidth(); x++)
                {
                    assertEquals(painted.getRGB(x, y), shown.getRGB(x, y), "pixel " + x + ", " + y);
                }
            }
            // Back to rest: what is now around the view is drawn ahead in turn
            while (tiles.drawAhead(key, painter, 0))
            {
            }
        }
    }

    /**
     * While the thumb of a scroll bar is dragged, what comes into view is not drawn at once: a placeholder stands for it, and the
     * tiles of the view are drawn ahead first, then shown
     */
    @Test
    void shouldLeaveTheMissingTilesOfTheViewToThePlaceholderThenDrawThemFirst()
    {
        int size = DiagramTiles.TILE_SIZE;
        Rectangle whole = new Rectangle(0, 0, 20 * size, 20 * size);
        int[] passes = new int[2];
        DiagramTiles.Painter painter = imageGraphics -> {
            passes[0]++;
            drawPattern(imageGraphics, whole);
        };
        DiagramTiles.Painter placeholder = imageGraphics -> {
            passes[1]++;
            imageGraphics.setColor(Color.MAGENTA);
            imageGraphics.fill(whole);
        };
        List<Object> key = List.of("content");
        DiagramTiles tiles = new DiagramTiles();
        Rectangle visible = new Rectangle(2 * size + 10, 2 * size + 20, 3 * size, 2 * size);
        paint(tiles, visible, whole, key, painter);
        int drawn = passes[0];
        // A jump of the thumb: far from the tiles drawn
        visible.translate(0, 10 * size);
        BufferedImage shown = paint(tiles, visible, whole, key, painter, placeholder);
        assertEquals(drawn, passes[0], "nothing drawn by the paint");
        assertTrue(passes[1] > 0, "the placeholder stands for the missing tiles");
        assertEquals(Color.MAGENTA.getRGB(), shown.getRGB(5, 5));
        assertTrue(!tiles.takeViewDrawnAhead());
        // The tiles of the view come first
        int steps = 0;
        java.awt.geom.Rectangle2D drawnInView = null;
        while (drawnInView == null && tiles.drawAhead(key, painter, 0))
        {
            steps++;
            drawnInView = tiles.takeViewDrawnAheadOnEditor(new Point(0, 0));
        }
        assertTrue(drawnInView != null, "tiles of the view drawn ahead");
        // Only where the tile drawn lies is to be painted again: one tile of the view, on the editor
        assertTrue(drawnInView.intersects(visible), "in the view");
        assertEquals(size + 2, drawnInView.getWidth(), 1e-9);
        assertEquals(0, (drawnInView.getX() + 1) % size, 1e-9, "on a tile");
        while (tiles.drawAhead(key, painter, 0))
        {
            tiles.takeViewDrawnAhead();
        }
        int before = passes[0];
        shown = paint(tiles, visible, whole, key, painter, placeholder);
        assertEquals(before, passes[0], "all drawn ahead");
        BufferedImage painted = paint(new DiagramTiles(), visible, whole, key, imageGraphics -> drawPattern(imageGraphics, whole));
        for (int y = 0; y < shown.getHeight(); y++)
        {
            for (int x = 0; x < shown.getWidth(); x++)
            {
                assertEquals(painted.getRGB(x, y), shown.getRGB(x, y), "pixel " + x + ", " + y);
            }
        }
    }

    private static BufferedImage paint(DiagramTiles tiles, Rectangle visible, Rectangle whole, List<Object> key, DiagramTiles.Painter painter,
            DiagramTiles.Painter placeholder)
    {
        BufferedImage screen = new BufferedImage(visible.width, visible.height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = screen.createGraphics();
        g2.translate(-visible.x, -visible.y);
        g2.setClip(visible);
        assertTrue(tiles.paint(g2, visible, whole, new Point(0, 0), key, painter, placeholder));
        g2.dispose();
        return screen;
    }

    /** Paints the editor's visible part, as the screen would: in the coordinates of the editor, clipped to the visible part */
    private static BufferedImage paint(DiagramTiles tiles, Rectangle visible, Rectangle whole, List<Object> key, DiagramTiles.Painter painter)
    {
        BufferedImage screen = new BufferedImage(visible.width, visible.height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = screen.createGraphics();
        g2.translate(-visible.x, -visible.y);
        g2.setClip(visible);
        assertTrue(tiles.paint(g2, visible, whole, new Point(0, 0), key, painter));
        g2.dispose();
        return screen;
    }

    /** A drawing whose pixels tell where they are, with antialiased shapes across the edges of the tiles, of the size of elements */
    private static void drawPattern(Graphics2D g2, Rectangle whole)
    {
        g2.setColor(Color.WHITE);
        g2.fill(whole);
        g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
        for (int i = 0; i < 60; i++)
        {
            double x = (i * 173.3) % whole.width;
            double y = (i * 97.7) % whole.height;
            g2.setColor(new Color(i * 4, 255 - i * 4, (i * 37) % 255));
            g2.draw(new java.awt.geom.RoundRectangle2D.Double(x, y, 120 + i, 60 + i / 2.0, 12, 12));
            g2.draw(new java.awt.geom.Line2D.Double(x + 120 + i, y + 30, x + 400, y + 260));
            g2.fill(new java.awt.geom.Ellipse2D.Double(x + 30.5, y + 20.3, 14, 14));
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<Long, BufferedImage> getTiles(DiagramTiles tiles) throws Exception
    {
        Field field = DiagramTiles.class.getDeclaredField("tiles");
        field.setAccessible(true);
        return (Map<Long, BufferedImage>) field.get(tiles);
    }
}
