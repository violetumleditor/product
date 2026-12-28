/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.theme.laf;

import java.awt.Color;

/**
 * Color functions of the look and feel, as the designers of flat themes write them: lightness changes in HSL (percentage points),
 * tints (mixed with white), shades (mixed with black), mixes, transparency and contrast.
 */
public final class VioletColors
{

    private VioletColors()
    {
    }

    /** @return the color with its HSL lightness raised by the given percentage points */
    public static Color lighten(Color c, float percent)
    {
        return changeLightness(c, getLightness(c) + percent);
    }

    /** @return the color with its HSL lightness lowered by the given percentage points */
    public static Color darken(Color c, float percent)
    {
        return changeLightness(c, getLightness(c) - percent);
    }

    /** @return the color mixed with white, the given percentage of white */
    public static Color tint(Color c, float percent)
    {
        return mix(Color.WHITE, c, percent);
    }

    /** @return the color mixed with black, the given percentage of black */
    public static Color shade(Color c, float percent)
    {
        return mix(Color.BLACK, c, percent);
    }

    /**
     * @return c1 * weight + c2 * (1 - weight), weight in percent
     */
    public static Color mix(Color c1, Color c2, float weightPercent)
    {
        float w = weightPercent / 100f;
        return new Color(Math.round(c1.getRed() * w + c2.getRed() * (1 - w)), Math.round(c1.getGreen() * w + c2.getGreen() * (1 - w)),
                Math.round(c1.getBlue() * w + c2.getBlue() * (1 - w)), Math.round(c1.getAlpha() * w + c2.getAlpha() * (1 - w)));
    }

    /** @return the color with the given opacity, in percent */
    public static Color fade(Color c, float percent)
    {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.round(255 * percent / 100f));
    }

    /** @return dark if the color is light (luma over the threshold, in percent), light otherwise */
    public static Color contrast(Color c, Color dark, Color light, float thresholdPercent)
    {
        return luma(c) * 100 < thresholdPercent ? light : dark;
    }

    /** @return the relative luminance of the color, 0 to 1 */
    public static float luma(Color c)
    {
        return 0.2126f * linear(c.getRed()) + 0.7152f * linear(c.getGreen()) + 0.0722f * linear(c.getBlue());
    }

    private static float linear(int component)
    {
        float v = component / 255f;
        return v <= 0.03928f ? v / 12.92f : (float) Math.pow((v + 0.055) / 1.055, 2.4);
    }

    /** @return the color with its HSL saturation raised by the given percentage points */
    public static Color saturate(Color c, float percent)
    {
        float[] hsl = toHsl(c);
        return fromHsl(hsl[0], Math.max(0, Math.min(100, hsl[1] + percent)), hsl[2], c.getAlpha());
    }

    /** @return the color with its hue turned by the given degrees */
    public static Color spin(Color c, float degrees)
    {
        float[] hsl = toHsl(c);
        return fromHsl(((hsl[0] + degrees) % 360 + 360) % 360, hsl[1], hsl[2], c.getAlpha());
    }

    /** @return the lightness in HSL, 0 to 100 */
    public static float getLightness(Color c)
    {
        return toHsl(c)[2];
    }

    /** @return the color with this HSL lightness, 0 to 100 */
    public static Color changeLightness(Color c, float lightness)
    {
        float[] hsl = toHsl(c);
        return fromHsl(hsl[0], hsl[1], Math.max(0, Math.min(100, lightness)), c.getAlpha());
    }

    /** @return hue (0 to 360), saturation and lightness (0 to 100) */
    public static float[] toHsl(Color c)
    {
        float r = c.getRed() / 255f, g = c.getGreen() / 255f, b = c.getBlue() / 255f;
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        float h = 0, s = 0, l = (max + min) / 2;
        if (max != min)
        {
            float d = max - min;
            s = l > 0.5f ? d / (2 - max - min) : d / (max + min);
            if (max == r)
            {
                h = (g - b) / d + (g < b ? 6 : 0);
            }
            else if (max == g)
            {
                h = (b - r) / d + 2;
            }
            else
            {
                h = (r - g) / d + 4;
            }
            h *= 60;
        }
        return new float[] { h, s * 100, l * 100 };
    }

    public static Color fromHsl(float h, float s, float l, int alpha)
    {
        s /= 100f;
        l /= 100f;
        float q = l < 0.5f ? l * (1 + s) : l + s - l * s;
        float p = 2 * l - q;
        float hk = h / 360f;
        return new Color(Math.round(hue(p, q, hk + 1 / 3f) * 255), Math.round(hue(p, q, hk) * 255), Math.round(hue(p, q, hk - 1 / 3f) * 255),
                alpha);
    }

    private static float hue(float p, float q, float t)
    {
        if (t < 0)
        {
            t += 1;
        }
        if (t > 1)
        {
            t -= 1;
        }
        if (t < 1 / 6f)
        {
            return p + (q - p) * 6 * t;
        }
        if (t < 1 / 2f)
        {
            return q;
        }
        if (t < 2 / 3f)
        {
            return p + (q - p) * (2 / 3f - t) * 6;
        }
        return p;
    }

    /** @return the color written #RRGGBB or #RRGGBBAA, or null */
    public static Color parse(String text)
    {
        if (text == null)
        {
            return null;
        }
        String s = text.trim();
        if (!s.startsWith("#"))
        {
            return null;
        }
        s = s.substring(1);
        if (s.length() == 3)
        {
            s = "" + s.charAt(0) + s.charAt(0) + s.charAt(1) + s.charAt(1) + s.charAt(2) + s.charAt(2);
        }
        try
        {
            if (s.length() == 6)
            {
                return new Color(Integer.parseInt(s, 16));
            }
            if (s.length() == 8)
            {
                long v = Long.parseLong(s, 16);
                return new Color((int) (v >> 24) & 0xFF, (int) (v >> 16) & 0xFF, (int) (v >> 8) & 0xFF, (int) v & 0xFF);
            }
        }
        catch (NumberFormatException e)
        {
            // not a color
        }
        return null;
    }
}
