/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.shape.library.vector;

import java.awt.Color;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;

import com.horstmann.violet.framework.util.SmoothImage;

/**
 * A figure of a vector shape: one path, filled and/or drawn
 *
 * @param path in fractions of the size of the shape, even-odd winding
 * @param fill color of its closed parts, or null
 * @param line color of its lines, or null
 * @param weight multiplies the thickness of the lines of the node
 * @param dashed true to draw its lines dashed
 * @param gradient the gradient filling it instead of its fill color, or null
 * @param image the picture drawn in the box of its path, or null
 * @param part the shape of the original drawing it comes from, as the path of its groups ("0.2"), or null if unknown
 */
public record VectorFigure(Path2D path, Color fill, Color line, double weight, boolean dashed, Gradient gradient, Picture image,
        String part)
{
    /**
     * A linear gradient across a figure
     *
     * @param colors at least two
     * @param positions of the colors, increasing from 0 to 1
     * @param angle of the direction from the first color to the last, in radians, y downwards
     */
    public record Gradient(List<Color> colors, float[] positions, double angle)
    {
        /**
         * @return a gradient of these stops, their positions put in order within 0 to 1 and made strictly increasing, null if
         *         they are less than two
         */
        public static Gradient create(List<Color> colors, List<Float> positions, double angle)
        {
            if (colors.size() < 2 || colors.size() != positions.size())
            {
                return null;
            }
            List<Integer> order = new ArrayList<Integer>();
            for (int i = 0; i < colors.size(); i++)
            {
                order.add(i);
            }
            order.sort((a, b) -> Float.compare(positions.get(a), positions.get(b)));
            List<Color> sortedColors = new ArrayList<Color>();
            float[] sortedPositions = new float[colors.size()];
            float previous = -1;
            for (int i = 0; i < order.size(); i++)
            {
                float position = Math.max(0, Math.min(1, positions.get(order.get(i))));
                if (position <= previous)
                {
                    position = previous + 1e-4f;
                }
                sortedColors.add(colors.get(order.get(i)));
                sortedPositions[i] = position;
                previous = position;
            }
            if (sortedPositions[sortedPositions.length - 1] > 1)
            {
                // Pushed beyond the end by equal positions there: squeezed back
                float last = sortedPositions[sortedPositions.length - 1];
                for (int i = 0; i < sortedPositions.length; i++)
                {
                    sortedPositions[i] /= last;
                }
            }
            return new Gradient(List.copyOf(sortedColors), sortedPositions, angle);
        }
    }

    /**
     * A picture of a figure: a PNG, decoded on first use
     */
    public static final class Picture
    {
        public Picture(byte[] png)
        {
            this.png = png;
        }

        /**
         * @return the picture, null if it can't be decoded
         */
        public synchronized BufferedImage getImage()
        {
            if (!this.isDecoded)
            {
                this.isDecoded = true;
                try
                {
                    this.image = ImageIO.read(new ByteArrayInputStream(this.png));
                }
                catch (IOException | RuntimeException | LinkageError e)
                {
                    this.image = null;
                }
            }
            return this.image;
        }

        /**
         * @return the picture drawn smoothly at any size, null if it can't be decoded
         */
        public synchronized SmoothImage getSmoothImage()
        {
            if (this.smoothImage == null && getImage() != null)
            {
                this.smoothImage = new SmoothImage(getImage());
            }
            return this.smoothImage;
        }

        /**
         * @return the PNG
         */
        public byte[] getPng()
        {
            return this.png;
        }

        private final byte[] png;
        private BufferedImage image;
        private SmoothImage smoothImage;
        private boolean isDecoded;
    }
}
