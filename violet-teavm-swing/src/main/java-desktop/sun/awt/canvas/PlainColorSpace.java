package sun.awt.canvas;

import java.awt.color.ColorSpace;

/**
 * The colors of a screen, and the greys, computed without the color profiles of the JDK
 */
public final class PlainColorSpace extends ColorSpace
{
    private PlainColorSpace(int kind, int type, int components)
    {
        super(type, components);
        this.kind = kind;
    }

    public static ColorSpace get(int kind)
    {
        switch (kind)
        {
        case CS_sRGB:
            return SRGB;
        case CS_GRAY:
            return GRAY;
        case CS_LINEAR_RGB:
            return LINEAR;
        case CS_CIEXYZ:
            return XYZ;
        default:
            throw new IllegalArgumentException("Unknown color space");
        }
    }

    @Override
    public boolean isCS_sRGB()
    {
        return this.kind == CS_sRGB;
    }

    @Override
    public float[] toRGB(float[] value)
    {
        switch (this.kind)
        {
        case CS_GRAY:
            float grey = encode(value[0]);
            return new float[] { grey, grey, grey };
        case CS_LINEAR_RGB:
            return new float[] { encode(value[0]), encode(value[1]), encode(value[2]) };
        case CS_CIEXYZ:
            float x = value[0];
            float y = value[1];
            float z = value[2];
            return new float[] { encode(3.1338561f * x - 1.6168667f * y - 0.4906146f * z),
                    encode(-0.9787684f * x + 1.9161415f * y + 0.0334540f * z),
                    encode(0.0719453f * x - 0.2289914f * y + 1.4052427f * z) };
        default:
            return value.clone();
        }
    }

    @Override
    public float[] fromRGB(float[] rgb)
    {
        switch (this.kind)
        {
        case CS_GRAY:
            return new float[] { 0.2225045f * decode(rgb[0]) + 0.7168786f * decode(rgb[1]) + 0.0606169f * decode(rgb[2]) };
        case CS_LINEAR_RGB:
            return new float[] { decode(rgb[0]), decode(rgb[1]), decode(rgb[2]) };
        case CS_CIEXYZ:
            return getXyz(rgb);
        default:
            return rgb.clone();
        }
    }

    @Override
    public float[] toCIEXYZ(float[] value)
    {
        return this.kind == CS_CIEXYZ ? value.clone() : getXyz(toRGB(value));
    }

    private static float[] getXyz(float[] rgb)
    {
        float r = decode(rgb[0]);
        float g = decode(rgb[1]);
        float b = decode(rgb[2]);
        return new float[] { 0.4360747f * r + 0.3850649f * g + 0.1430804f * b, 0.2225045f * r + 0.7168786f * g + 0.0606169f * b,
                0.0139322f * r + 0.0971045f * g + 0.7141733f * b };
    }

    @Override
    public float[] fromCIEXYZ(float[] value)
    {
        return this.kind == CS_CIEXYZ ? value.clone() : fromRGB(XYZ.toRGB(value));
    }

    private static float encode(float linear)
    {
        float value = Math.max(0, Math.min(1, linear));
        return value <= 0.0031308f ? 12.92f * value : (float) (1.055 * Math.pow(value, 1 / 2.4) - 0.055);
    }

    private static float decode(float value)
    {
        return value <= 0.04045f ? value / 12.92f : (float) Math.pow((value + 0.055) / 1.055, 2.4);
    }

    private static final PlainColorSpace SRGB = new PlainColorSpace(CS_sRGB, TYPE_RGB, 3);
    private static final PlainColorSpace GRAY = new PlainColorSpace(CS_GRAY, TYPE_GRAY, 1);
    private static final PlainColorSpace LINEAR = new PlainColorSpace(CS_LINEAR_RGB, TYPE_RGB, 3);
    private static final PlainColorSpace XYZ = new PlainColorSpace(CS_CIEXYZ, TYPE_XYZ, 3);

    private final int kind;
}
