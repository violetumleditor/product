package sun.awt.canvas.patch;

import sun.awt.canvas.Patch;

@Patch("java.awt.event.NativeLibLoader")
final class NativeLibLoaderPatch
{
    static void loadLibraries()
    {
    }
}
