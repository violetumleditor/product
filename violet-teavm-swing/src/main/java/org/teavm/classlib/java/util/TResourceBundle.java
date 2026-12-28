package org.teavm.classlib.java.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.MissingResourceException;
import java.util.Properties;
import java.util.Set;

import com.horstmann.violet.teavm.swing.PageResources;

/**
 * Texts in the language of the user, read from the files of the application when they are asked for. Takes the place of the class of
 * TeaVM, which needs the names of the bundles when it compiles.
 */
public abstract class TResourceBundle
{
    /** @return the bundle of the language of the user */
    public static TResourceBundle getBundle(String baseName)
    {
        return getBundle(baseName, Locale.getDefault());
    }

    public static TResourceBundle getBundle(String baseName, Locale locale, ClassLoader loader)
    {
        return getBundle(baseName, locale);
    }

    public static TResourceBundle getBundle(String baseName, Locale locale)
    {
        TResourceBundle result = find(baseName, locale);
        if (result == null || result.locale == Locale.ROOT)
        {
            TResourceBundle own = locale.equals(Locale.getDefault()) || locale.equals(Locale.ROOT) ? null
                    : find(baseName, Locale.getDefault());
            result = own == null ? result : own;
        }
        if (result == null)
        {
            throw new MissingResourceException("Can't find bundle for base name " + baseName + ", locale " + locale, baseName, "");
        }
        return result;
    }

    /** The most precise bundle of a language, tied to the more general ones */
    private static TResourceBundle find(String baseName, Locale locale)
    {
        TResourceBundle result = load(baseName, "", Locale.ROOT, null);
        if (!locale.getLanguage().isEmpty())
        {
            result = load(baseName, "_" + locale.getLanguage(), new Locale(locale.getLanguage()), result);
            if (!locale.getCountry().isEmpty())
            {
                result = load(baseName, "_" + locale.getLanguage() + "_" + locale.getCountry(), locale, result);
            }
        }
        return result;
    }

    private static TResourceBundle load(String baseName, String suffix, Locale locale, TResourceBundle parent)
    {
        String name = baseName + suffix;
        if (!BUNDLES.containsKey(name))
        {
            TResourceBundle bundle = loadProperties(name);
            if (bundle == null)
            {
                bundle = loadClass(name);
            }
            if (bundle != null)
            {
                bundle.parent = parent;
                bundle.locale = locale;
                bundle.baseName = baseName;
            }
            BUNDLES.put(name, bundle);
        }
        TResourceBundle result = BUNDLES.get(name);
        return result == null ? parent : result;
    }

    private static TResourceBundle loadProperties(String name)
    {
        try (InputStream input = PageResources.open(name.replace('.', '/') + ".properties"))
        {
            if (input == null)
            {
                return null;
            }
            byte[] content = input.readAllBytes();
            String text = new String(content, StandardCharsets.UTF_8);
            if (text.indexOf('\ufffd') >= 0)
            {
                // Written as before Java 9
                text = new String(content, StandardCharsets.ISO_8859_1);
            }
            Properties properties = new Properties();
            properties.load(new StringReader(escape(text)));
            return new TextBundle(properties);
        }
        catch (IOException e)
        {
            throw new MissingResourceException(e.getMessage(), name, "");
        }
    }

    /** The properties of TeaVM only keep the last byte of a character */
    private static String escape(String text)
    {
        StringBuilder result = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++)
        {
            char c = text.charAt(i);
            if (c > 255)
            {
                result.append("\\u").append(Integer.toHexString(0x10000 | c), 1, 5);
            }
            else
            {
                result.append(c);
            }
        }
        return result.toString();
    }

    private static TResourceBundle loadClass(String name)
    {
        try
        {
            return (TResourceBundle) (Object) Class.forName(name).newInstance();
        }
        catch (ReflectiveOperationException e)
        {
            return null;
        }
    }

    public static void clearCache()
    {
        BUNDLES.clear();
    }

    public static void clearCache(ClassLoader loader)
    {
        clearCache();
    }

    public String getBaseBundleName()
    {
        return this.baseName;
    }

    public Locale getLocale()
    {
        return this.locale;
    }

    public final Object getObject(String key)
    {
        for (TResourceBundle bundle = this; bundle != null; bundle = bundle.parent)
        {
            Object result = bundle.handleGetObject(key);
            if (result != null)
            {
                return result;
            }
        }
        throw new MissingResourceException("Can't find resource for bundle " + this.baseName + ", key " + key, this.baseName, key);
    }

    public final String getString(String key)
    {
        return (String) getObject(key);
    }

    public final String[] getStringArray(String key)
    {
        return (String[]) getObject(key);
    }

    public boolean containsKey(String key)
    {
        for (TResourceBundle bundle = this; bundle != null; bundle = bundle.parent)
        {
            if (bundle.handleGetObject(key) != null)
            {
                return true;
            }
        }
        return false;
    }

    public Set<String> keySet()
    {
        return new LinkedHashSet<String>(Collections.list(getKeys()));
    }

    protected Set<String> handleKeySet()
    {
        return keySet();
    }

    protected void setParent(TResourceBundle newParent)
    {
        this.parent = newParent;
    }

    public abstract Enumeration<String> getKeys();

    protected abstract Object handleGetObject(String key);

    private static final class TextBundle extends TResourceBundle
    {
        TextBundle(Properties properties)
        {
            this.properties = properties;
        }

        @Override
        protected Object handleGetObject(String key)
        {
            return this.properties.getProperty(key);
        }

        @Override
        public Enumeration<String> getKeys()
        {
            Set<String> result = new LinkedHashSet<String>(this.properties.stringPropertyNames());
            if (this.parent != null)
            {
                result.addAll(this.parent.keySet());
            }
            return Collections.enumeration(result);
        }

        private final Properties properties;
    }

    private static final Map<String, TResourceBundle> BUNDLES = new HashMap<String, TResourceBundle>();

    protected TResourceBundle parent;
    private Locale locale;
    private String baseName;
}
