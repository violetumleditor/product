package sun.awt.canvas.patch;

import sun.awt.canvas.Patch;

@Patch("sun.awt.SunToolkit")
final class SunToolkitPatch
{
    static void closeSplashScreen()
    {
    }
}
