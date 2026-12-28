package sun.awt.canvas.patch;

import sun.awt.canvas.Patch;

@Patch("javax.swing.text.PlainView")
final class PlainViewPatch
{
    static boolean isFPMethodOverridden(String method, Class<?> cls, Class<?>[] intTypes, Class<?>[] fpTypes)
    {
        return true;
    }
}
