package sun.awt.canvas.patch;

import sun.awt.canvas.Patch;

@Patch("sun.awt.image.NativeLibLoader")
final class ImageLibLoaderPatch
{
    static void loadLibraries()
    {
    }
}
