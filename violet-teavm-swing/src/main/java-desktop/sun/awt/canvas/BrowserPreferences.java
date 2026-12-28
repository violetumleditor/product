package sun.awt.canvas;

import java.util.ArrayList;
import java.util.List;
import java.util.prefs.AbstractPreferences;
import java.util.prefs.Preferences;
import java.util.prefs.PreferencesFactory;

/**
 * Preferences kept by the browser, one item each
 */
public final class BrowserPreferences extends AbstractPreferences
{
    /** Gives the preferences of the user, those of the system being apart */
    public static final class Factory implements PreferencesFactory
    {
        @Override
        public Preferences systemRoot()
        {
            return SYSTEM;
        }

        @Override
        public Preferences userRoot()
        {
            return USER;
        }
    }

    private BrowserPreferences(AbstractPreferences parent, String name, String path)
    {
        super(parent, name);
        this.path = path;
    }

    @Override
    protected void putSpi(String key, String value)
    {
        Browser.setStoredItem(this.path + "#" + key, value);
    }

    @Override
    protected String getSpi(String key)
    {
        return Browser.getStoredItem(this.path + "#" + key);
    }

    @Override
    protected void removeSpi(String key)
    {
        Browser.setStoredItem(this.path + "#" + key, null);
    }

    @Override
    protected void removeNodeSpi()
    {
        for (String key : Browser.getStoredKeys(this.path))
        {
            Browser.setStoredItem(key, null);
        }
    }

    @Override
    protected String[] keysSpi()
    {
        String start = this.path + "#";
        String[] result = Browser.getStoredKeys(start);
        for (int i = 0; i < result.length; i++)
        {
            result[i] = result[i].substring(start.length());
        }
        return result;
    }

    @Override
    protected String[] childrenNamesSpi()
    {
        List<String> result = new ArrayList<String>();
        for (String key : Browser.getStoredKeys(this.path))
        {
            String rest = key.substring(this.path.length());
            int end = rest.indexOf('/');
            if (end > 0 && rest.indexOf('#') > end && !result.contains(rest.substring(0, end)))
            {
                result.add(rest.substring(0, end));
            }
        }
        return result.toArray(new String[0]);
    }

    @Override
    protected AbstractPreferences childSpi(String name)
    {
        return new BrowserPreferences(this, name, this.path + name + "/");
    }

    @Override
    protected void syncSpi()
    {
    }

    @Override
    protected void flushSpi()
    {
    }

    private static final BrowserPreferences USER = new BrowserPreferences(null, "", "prefs:user/");
    private static final BrowserPreferences SYSTEM = new BrowserPreferences(null, "", "prefs:system/");

    private final String path;
}
