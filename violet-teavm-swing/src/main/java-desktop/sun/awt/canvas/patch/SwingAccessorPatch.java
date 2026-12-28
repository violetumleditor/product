package sun.awt.canvas.patch;

import sun.awt.canvas.Patch;

@Patch("sun.swing.SwingAccessor")
final class SwingAccessorPatch
{
    static void ensureClassInitialized(Class<?> c)
    {
        ClassAccess.initialize(c);
    }
}
