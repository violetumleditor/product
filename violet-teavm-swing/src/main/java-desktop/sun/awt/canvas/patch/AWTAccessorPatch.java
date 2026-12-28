package sun.awt.canvas.patch;


import sun.awt.canvas.Patch;

@Patch("sun.awt.AWTAccessor")
final class AWTAccessorPatch
{
    static void ensureClassInitialized(Class<?> c)
    {
        ClassAccess.initialize(c);
    }
}
