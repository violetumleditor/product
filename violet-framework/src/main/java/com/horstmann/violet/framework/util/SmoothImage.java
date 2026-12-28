/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.util;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import javax.swing.ImageIcon;

/**
 * A picture drawn smoothly at any size.
 * <p>
 * Java2D shrinks an image in one step, its bilinear or bicubic interpolation reading only 2 x 2 or 4 x 4 pixels of the source
 * for each pixel drawn: an image drawn at a quarter of its size or less skips most of its pixels and looks jagged. Here the
 * image is first halved as many times as possible (each halving averages 2 x 2 pixels, so every pixel counts), these halves
 * kept, then shrunk once more to the exact number of pixels it covers on the device, kept too until another size is asked:
 * the drawing itself is then nearly one pixel for one pixel.
 * </p>
 */
public class SmoothImage
{
    /**
     * @param source the image, turned into a {@link BufferedImage} if it isn't one
     */
    public SmoothImage(Image source)
    {
        this.levels.add(toBufferedImage(source));
    }

    /**
     * @return the image given, at its own size
     */
    public BufferedImage getSource()
    {
        return this.levels.get(0);
    }

    /**
     * @return the image at this size in pixels: the source itself at its own size, else made from its smallest half larger than
     *         this size (shrunk), or from the source (enlarged)
     */
    public BufferedImage getScaled(int width, int height)
    {
        int w = Math.max(1, width);
        int h = Math.max(1, height);
        BufferedImage source = getSource();
        if (w == source.getWidth() && h == source.getHeight())
        {
            return source;
        }
        if (this.scaled != null && this.scaled.getWidth() == w && this.scaled.getHeight() == h)
        {
            return this.scaled;
        }
        boolean isEnlarged = w > source.getWidth() || h > source.getHeight();
        BufferedImage from = isEnlarged ? source : getLevelAbove(w, h);
        this.scaled = resize(from, w, h, isEnlarged ? RenderingHints.VALUE_INTERPOLATION_BICUBIC
                : RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        return this.scaled;
    }

    /**
     * @return a new image at this size, made like {@link #getScaled(int, int)}, in plain ARGB (not premultiplied), to be kept or
     *         written to a file
     */
    public BufferedImage createScaledCopy(int width, int height)
    {
        BufferedImage scaledImage = getScaled(width, height);
        BufferedImage copy = new BufferedImage(scaledImage.getWidth(), scaledImage.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = copy.createGraphics();
        g2.drawImage(scaledImage, 0, 0, null);
        g2.dispose();
        return copy;
    }

    /**
     * Draws the image stretched to this box of the graphics' user space. Shrunk, it is first made at the size it covers on the
     * device (scale of the graphics' transform, rotation included), so that it is drawn nearly pixel for pixel.
     */
    public void draw(Graphics2D g2, Rectangle2D box)
    {
        if (box.getWidth() <= 0 || box.getHeight() <= 0)
        {
            return;
        }
        BufferedImage source = getSource();
        AffineTransform transform = g2.getTransform();
        double scaleX = Math.hypot(transform.getScaleX(), transform.getShearY());
        double scaleY = Math.hypot(transform.getShearX(), transform.getScaleY());
        int deviceWidth = (int) Math.ceil(box.getWidth() * scaleX - 0.01);
        int deviceHeight = (int) Math.ceil(box.getHeight() * scaleY - 0.01);
        boolean isShrunk = deviceWidth < source.getWidth() || deviceHeight < source.getHeight();
        BufferedImage image = isShrunk
                ? getScaled(Math.min(deviceWidth, source.getWidth()), Math.min(deviceHeight, source.getHeight()))
                : source;
        AffineTransform toBox = AffineTransform.getTranslateInstance(box.getX(), box.getY());
        toBox.scale(box.getWidth() / image.getWidth(), box.getHeight() / image.getHeight());
        Object interpolation = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                isShrunk ? RenderingHints.VALUE_INTERPOLATION_BILINEAR : RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.drawImage(image, toBox, null);
        if (interpolation != null)
        {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, interpolation);
        }
        else
        {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        }
    }

    /**
     * @return the smallest half of the source (or the source itself) at least as large as this size, made when first needed
     */
    private BufferedImage getLevelAbove(int width, int height)
    {
        int index = 0;
        while (true)
        {
            BufferedImage level = this.levels.get(index);
            int halfWidth = Math.max(1, (level.getWidth() + 1) / 2);
            int halfHeight = Math.max(1, (level.getHeight() + 1) / 2);
            if (halfWidth < width || halfHeight < height || (halfWidth == level.getWidth() && halfHeight == level.getHeight()))
            {
                return level;
            }
            if (index + 1 == this.levels.size())
            {
                // Halving with bilinear interpolation reads each pixel between four source pixels: their exact average
                this.levels.add(resize(level, halfWidth, halfHeight, RenderingHints.VALUE_INTERPOLATION_BILINEAR));
            }
            index++;
        }
    }

    private BufferedImage resize(BufferedImage image, int width, int height, Object interpolation)
    {
        // Premultiplied, so that the transparent pixels darken nothing around them when averaged
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g2 = result.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, interpolation);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.drawImage(image, 0, 0, width, height, null);
        g2.dispose();
        return result;
    }

    private BufferedImage toBufferedImage(Image image)
    {
        if (image instanceof BufferedImage)
        {
            return (BufferedImage) image;
        }
        ImageIcon loader = new ImageIcon(image);
        int width = Math.max(1, loader.getIconWidth());
        int height = Math.max(1, loader.getIconHeight());
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = result.createGraphics();
        g2.drawImage(image, 0, 0, null);
        g2.dispose();
        return result;
    }

    /** The source, then its successive halves, made when first needed */
    private final List<BufferedImage> levels = new ArrayList<BufferedImage>();

    /** The image made last at another size than the source's */
    private BufferedImage scaled;
}
