package com.horstmann.violet.teavm.swing.supplements;

import java.io.InputStream;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.security.ProtectionDomain;
import java.util.Arrays;

import com.horstmann.violet.teavm.swing.PageResources;
import com.horstmann.violet.teavm.swing.Supplement;

@Supplement("java.lang.Class")
final class ClassSupplement
{
    static String getPackageName(Class<?> cls)
    {
        String name = cls.getName();
        return name.substring(0, Math.max(0, name.lastIndexOf('.')));
    }

    /** That of TeaVM ends its name with a dot */
    @SuppressWarnings("deprecation")
    @Supplement.Replacing
    static Package getPackage(Class<?> cls)
    {
        return Package.getPackage(getPackageName(cls));
    }

    /** The one of the class itself before those it inherits: TeaVM gives the static method of the superclass instead */
    @Supplement.Replacing
    static Method getMethod(Class<?> cls, String name, Class<?>[] parameterTypes) throws NoSuchMethodException
    {
        Method method = findMethod(cls, name, parameterTypes);
        if (method == null)
        {
            throw new NoSuchMethodException(cls.getName() + "." + name);
        }
        return method;
    }

    private static Method findMethod(Class<?> cls, String name, Class<?>[] parameterTypes)
    {
        Method result = null;
        for (Method method : cls.getDeclaredMethods())
        {
            if (Modifier.isPublic(method.getModifiers()) && method.getName().equals(name)
                    && Arrays.equals(method.getParameterTypes(), parameterTypes)
                    && (result == null || result.getReturnType().isAssignableFrom(method.getReturnType())))
            {
                result = method;
            }
        }
        if (result == null && cls.getSuperclass() != null)
        {
            result = findMethod(cls.getSuperclass(), name, parameterTypes);
        }
        Class<?>[] interfaces = cls.getInterfaces();
        for (int i = 0; result == null && i < interfaces.length; i++)
        {
            result = findMethod(interfaces[i], name, parameterTypes);
        }
        return result;
    }

    static ProtectionDomain getProtectionDomain(Class<?> cls)
    {
        return new ProtectionDomain(null, null);
    }

    static URL getResource(Class<?> cls, String name)
    {
        return PageResources.getUrl(getPath(cls, name));
    }

    @Supplement.Replacing
    static InputStream getResourceAsStream(Class<?> cls, String name)
    {
        return PageResources.open(getPath(cls, name));
    }

    private static String getPath(Class<?> cls, String name)
    {
        String start = getPackageName(cls);
        return name.startsWith("/") ? name.substring(1) : start.isEmpty() ? name : start.replace('.', '/') + "/" + name;
    }
}
