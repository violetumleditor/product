package sun.awt.canvas.patch;

import sun.awt.canvas.Patch;

@Patch("com.sun.beans.TypeResolver")
final class TypeResolverPatch
{
    /** The declared type: the type parameters are not followed */
    static java.lang.reflect.Type resolveInClass(Class<?> inClass, java.lang.reflect.Type type)
    {
        return type;
    }

    static java.lang.reflect.Type[] resolveInClass(Class<?> inClass, java.lang.reflect.Type[] types)
    {
        return types;
    }
}
