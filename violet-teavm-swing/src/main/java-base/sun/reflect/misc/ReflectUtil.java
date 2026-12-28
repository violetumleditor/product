package sun.reflect.misc;

/**
 * Nothing is forbidden in a page
 */
public final class ReflectUtil
{
    private ReflectUtil()
    {
    }

    public static Class<?> forName(String name) throws ClassNotFoundException
    {
        return Class.forName(name);
    }

    public static void checkPackageAccess(Class<?> cls)
    {
    }

    public static void checkPackageAccess(String name)
    {
    }

    public static boolean isPackageAccessible(Class<?> cls)
    {
        return true;
    }

    public static boolean isNonPublicProxyClass(Class<?> cls)
    {
        return false;
    }

    public static boolean isVMAnonymousClass(Class<?> cls)
    {
        return false;
    }
}
