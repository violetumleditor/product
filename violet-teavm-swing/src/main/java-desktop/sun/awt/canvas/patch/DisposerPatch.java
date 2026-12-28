package sun.awt.canvas.patch;

import sun.awt.canvas.Patch;

@Patch("sun.java2d.Disposer")
final class DisposerPatch
{
    static void staticInit()
    {
    }

    static void addRecord(Object target, sun.java2d.DisposerRecord record)
    {
        // Nothing to free: the browser does it
    }

    static void addObjectRecord(Object target, sun.java2d.DisposerRecord record)
    {
    }
}
