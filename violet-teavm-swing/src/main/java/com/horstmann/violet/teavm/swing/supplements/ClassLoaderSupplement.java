package com.horstmann.violet.teavm.swing.supplements;

import java.io.InputStream;
import java.net.URL;

import com.horstmann.violet.teavm.swing.PageResources;
import com.horstmann.violet.teavm.swing.Supplement;

@Supplement("java.lang.ClassLoader")
final class ClassLoaderSupplement
{
    static URL getResource(ClassLoader loader, String name)
    {
        return PageResources.getUrl(name);
    }

    @Supplement.Replacing
    static InputStream getResourceAsStream(ClassLoader loader, String name)
    {
        return PageResources.open(name);
    }
}
