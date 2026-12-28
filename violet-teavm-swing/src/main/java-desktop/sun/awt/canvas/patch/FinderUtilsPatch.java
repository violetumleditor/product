package sun.awt.canvas.patch;

import sun.awt.canvas.Patch;

@Patch("com.sun.beans.finder.FinderUtils")
final class FinderUtilsPatch
{
    static boolean isExported(Class<?> c)
    {
        return true;
    }
}
