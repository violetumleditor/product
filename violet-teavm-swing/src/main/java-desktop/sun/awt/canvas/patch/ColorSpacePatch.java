package sun.awt.canvas.patch;

import java.awt.color.ColorSpace;

import sun.awt.canvas.Patch;
import sun.awt.canvas.PlainColorSpace;

@Patch("java.awt.color.ColorSpace")
final class ColorSpacePatch
{
    static ColorSpace getInstance(int cspace)
    {
        return PlainColorSpace.get(cspace);
    }
}
