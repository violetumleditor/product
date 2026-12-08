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

        tiles.paint(g2, visible, new Point(0, 0), key, imageGraphics -> {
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

    @SuppressWarnings("unchecked")
    private static Map<Long, BufferedImage> getTiles(DiagramTiles tiles) throws Exception
    {
        Field field = DiagramTiles.class.getDeclaredField("tiles");
        field.setAccessible(true);
        return (Map<Long, BufferedImage>) field.get(tiles);
    }
}
