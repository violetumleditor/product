package sun.awt.canvas.patch;

import sun.awt.canvas.Patch;

@Patch("com.sun.beans.finder.MethodFinder")
final class MethodFinderPatch
{
    static java.lang.reflect.Method findAccessibleMethod(java.lang.reflect.Method method)
    {
        return method;
    }
}
