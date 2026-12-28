package sun.awt.canvas.patch;

import sun.awt.canvas.Patch;

@Patch("java.awt.Window")
final class WindowPatch
{
    static java.awt.im.InputContext getInputContext(java.awt.Window window)
    {
        return null;
    }
}
