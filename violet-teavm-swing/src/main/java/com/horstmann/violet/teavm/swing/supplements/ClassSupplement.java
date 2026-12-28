package com.horstmann.violet.teavm.swing.supplements;

import java.io.InputStream;
import java.net.URL;
import java.security.ProtectionDomain;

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
