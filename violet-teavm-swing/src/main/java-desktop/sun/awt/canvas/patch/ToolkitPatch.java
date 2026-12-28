package sun.awt.canvas.patch;

import java.awt.Toolkit;

import sun.awt.canvas.CanvasToolkit;
import sun.awt.canvas.Patch;

@Patch("java.awt.Toolkit")
final class ToolkitPatch
{
    static void staticInit()
    {
    }

    static void loadLibraries()
    {
    }

    static Toolkit getDefaultToolkit()
    {
        return CanvasToolkit.getInstance();
    }

    static String getProperty(String key, String defaultValue)
    {
        return defaultValue;
    }
}
