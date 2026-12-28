package sun.reflect.misc;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * Calls methods, without the checks of the JDK
 */
public final class MethodUtil
{
    private MethodUtil()
    {
    }

    public static Method getMethod(Class<?> cls, String name, Class<?>[] types) throws NoSuchMethodException
    {
        return cls.getMethod(name, types);
    }

    public static Method[] getMethods(Class<?> cls)
    {
        return cls.getMethods();
    }

    public static Object invoke(Method method, Object target, Object[] arguments)
            throws InvocationTargetException, IllegalAccessException
    {
        return method.invoke(target, arguments);
    }
}
