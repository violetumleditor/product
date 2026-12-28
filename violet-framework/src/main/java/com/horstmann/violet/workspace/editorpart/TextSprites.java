/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.editorpart;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import com.horstmann.violet.product.diagram.abstracts.property.text.GlyphOutline;

/**
 * The texts of the diagram drawn on the screen from images of their characters, kept from one paint to the next: filling the
 * outlines of the characters with antialiasing is most of the time a paint takes, far more than copying an image.
 * <p>
 * An image is the outline filled exactly as on the screen, with the same transform up to whole pixels, the same color and the
 * same hints, then copied on it: the pixels are the very same as a direct filling. It is made the second time an outline is drawn
 * in the same way, so that drawings made once (each step of a zoom) cost nothing more; a few ways are kept per outline (fractions
 * of pixel of a moving text, two zooms). The outlines are the objects kept by the texts ({@link GlyphOutline}), so their images
 * go away with them.
 */
class TextSprites
{
    /**
     * Fills an outline from its image when it is one of a text and the graphics allows it (opaque color, usual composite,
     * antialiasing)
     *
     * @param g2 the graphics to fill on, its state left unchanged
     * @param shape the shape to fill
     * @return false if nothing was done: the caller fills the shape itself
     */
    boolean fill(Graphics2D g2, Shape shape)
    {
        if (!(shape instanceof GlyphOutline))
        {
            return false;
        }
        Paint paint = g2.getPaint();
        if (!(paint instanceof Color) || ((Color) paint).getAlpha() != 255)
        {
            return false;
        }
        Composite composite = g2.getComposite();
        if (!(composite instanceof AlphaComposite) || ((AlphaComposite) composite).getRule() != AlphaComposite.SRC_OVER
                || ((AlphaComposite) composite).getAlpha() != 1f)
        {
            return false;
        }
        if (!RenderingHints.VALUE_ANTIALIAS_ON.equals(g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING)))
        {
            return false;
        }
        AffineTransform transform = g2.getTransform();
        double wholeX = Math.floor(transform.getTranslateX());
        double wholeY = Math.floor(transform.getTranslateY());
        if (Math.abs(wholeX) > MAX_COORDINATE || Math.abs(wholeY) > MAX_COORDINATE)
        {
            return false;
        }
        Way way = new Way(transform.getScaleX(), transform.getShearY(), transform.getShearX(), transform.getScaleY(),
                transform.getTranslateX() - wholeX, transform.getTranslateY() - wholeY, ((Color) paint).getRGB(),
                g2.getRenderingHint(RenderingHints.KEY_STROKE_CONTROL));
        GlyphOutline outline = (GlyphOutline) shape;
        Drawings drawings = this.drawings.get(outline);
        if (drawings == null)
        {
            drawings = new Drawings();
            this.drawings.put(outline, drawings);
        }
        Sprite sprite = drawings.find(way);
        if (sprite == null)
        {
            if (!way.equals(drawings.lastDirectWay))
            {
                // Drawn this way for the first time: as usual
                drawings.lastDirectWay = way;
                return false;
            }
            sprite = createSprite(g2, outline, way);
            if (sprite == null)
            {
                return false; // too large
            }
            drawings.add(sprite);
        }
        if (sprite.image() != null)
        {
            g2.setTransform(IDENTITY);
            try
            {
                g2.drawImage(sprite.image(), (int) wholeX + sprite.x(), (int) wholeY + sprite.y(), null);
            }
            finally
            {
                g2.setTransform(transform);
            }
        }
        return true;
    }

    /**
     * Forgets every image
     */
    void clear()
    {
        this.drawings.clear();
        this.pixels = 0;
    }

    /**
     * @return the number of images kept, for the tests
     */
    int getImageCount()
    {
        int count = 0;
        for (Drawings someDrawings : this.drawings.values())
        {
            count += someDrawings.sprites.size();
        }
        return count;
    }

    /**
     * @return the outline filled in an image, transparent around it, with the fraction of pixel of the way, or null if it would be
     *         too large; an image without pixel for an outline without area
     */
    private Sprite createSprite(Graphics2D g2, GlyphOutline outline, Way way)
    {
        AffineTransform transform = new AffineTransform(way.scaleX(), way.shearY(), way.shearX(), way.scaleY(), way.fractionX(),
                way.fractionY());
        Rectangle2D bounds = transform.createTransformedShape(outline).getBounds2D();
        if (bounds.isEmpty())
        {
            return new Sprite(way, null, 0, 0);
        }
        // A margin: the normalization of the strokes may move the outline a little
        int left = (int) Math.floor(bounds.getMinX()) - MARGIN;
        int top = (int) Math.floor(bounds.getMinY()) - MARGIN;
        int width = (int) Math.ceil(bounds.getMaxX()) + MARGIN - left;
        int height = (int) Math.ceil(bounds.getMaxY()) + MARGIN - top;
        long spritePixels = (long) width * height;
        if (spritePixels > MAX_SPRITE_PIXELS)
        {
            return null;
        }
        if (this.pixels + spritePixels > MAX_PIXELS)
        {
            clear();
        }
        this.pixels += spritePixels;
        // Premultiplied: copied with the same arithmetic as a filling with antialiasing
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D imageGraphics = image.createGraphics();
        try
        {
            imageGraphics.setRenderingHints(g2.getRenderingHints());
            imageGraphics.translate(-left, -top);
            imageGraphics.transform(transform);
            imageGraphics.setColor(new Color(way.rgb(), true));
            imageGraphics.fill(outline);
        }
        finally
        {
            imageGraphics.dispose();
        }
        return new Sprite(way, image, left, top);
    }

    /**
     * How an outline is drawn on the screen
     *
     * @param scaleX, shearY, shearX, scaleY the transform of the graphics, without its translation
     * @param fractionX, fractionY the fraction of pixel of its translation
     * @param rgb the color
     * @param strokeControl the hint that may move the outline by a part of a pixel
     */
    private record Way(double scaleX, double shearY, double shearX, double scaleY, double fractionX, double fractionY, int rgb,
            Object strokeControl)
    {
    }

    /**
     * An outline drawn in an image
     *
     * @param way how
     * @param image the image, null when there is nothing to draw
     * @param x, y where its top left corner goes, from the whole pixels of the translation
     */
    private record Sprite(Way way, BufferedImage image, int x, int y)
    {
    }

    /**
     * The ways an outline was drawn
     */
    private static class Drawings
    {
        Sprite find(Way way)
        {
            for (int i = 0; i < this.sprites.size(); i++)
            {
                Sprite sprite = this.sprites.get(i);
                if (sprite.way().equals(way))
                {
                    if (i > 0)
                    {
                        // The most recent first
                        this.sprites.remove(i);
                        this.sprites.add(0, sprite);
                    }
                    return sprite;
                }
            }
            return null;
        }

        void add(Sprite sprite)
        {
            this.sprites.add(0, sprite);
            if (this.sprites.size() > MAX_WAYS)
            {
                this.sprites.remove(this.sprites.size() - 1);
            }
        }

        /** The last way not found among the images, drawn directly */
        Way lastDirectWay;

        private final List<Sprite> sprites = new ArrayList<Sprite>(2);
    }

    private static final AffineTransform IDENTITY = new AffineTransform();

    /** Images kept per outline */
    private static final int MAX_WAYS = 4;

    /** In pixels around the outline */
    private static final int MARGIN = 2;

    /** A text larger than this (very high zoom) is filled directly */
    private static final long MAX_SPRITE_PIXELS = 512 * 512;

    /** All the images together (4 bytes each): beyond, they are all forgotten and made again as needed */
    private static final long MAX_PIXELS = 4 * 1024 * 1024;

    /** Beyond, the translation could lose its fraction of pixel */
    private static final double MAX_COORDINATE = 1e7;

    /** Weak keys: the images of a text go away with its outlines, once the text has changed */
    private final Map<GlyphOutline, Drawings> drawings = new WeakHashMap<GlyphOutline, Drawings>();

    private long pixels;
}
