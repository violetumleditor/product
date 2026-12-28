package sun.awt.canvas.patch;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

import javax.swing.JComponent;
import javax.swing.UIDefaults;
import javax.swing.plaf.ComponentUI;

import sun.awt.canvas.Patch;

@Patch("javax.swing.UIDefaults")
final class UIDefaultsPatch
{
    static Class<? extends ComponentUI> getUIClass(UIDefaults defaults, String uiClassID, ClassLoader uiClassLoader)
    {
        Object name = defaults.get(uiClassID);
        if (name == null)
        {
            return null;
        }
        try
        {
            return Class.forName((String) name).asSubclass(ComponentUI.class);
        }
        catch (ClassNotFoundException e)
        {
            return null;
        }
    }

    /** The texts of the look and feel, and the letters underlined in them */
    static Map<String, Object> getResourceCache(UIDefaults defaults, Locale locale)
    {
        Map<String, Object> result = defaults.resourceCache.get(locale);
        if (result == null)
        {
            result = new UIDefaults.TextAndMnemonicHashMap();
            for (int i = defaults.resourceBundles.size() - 1; i >= 0; i--)
            {
                try
                {
                    ResourceBundle bundle = ResourceBundle.getBundle(defaults.resourceBundles.get(i), locale);
                    for (String key : Collections.list(bundle.getKeys()))
                    {
                        if (!result.containsKey(key))
                        {
                            result.put(key, bundle.getObject(key));
                        }
                    }
                }
                catch (MissingResourceException e)
                {
                    // Texts of their own then
                }
            }
            defaults.resourceCache.put(locale, result);
        }
        return result;
    }

    static ComponentUI getUI(UIDefaults defaults, JComponent target)
    {
        Class<? extends ComponentUI> uiClass = defaults.getUIClass(target.getUIClassID(), null);
        if (uiClass == null)
        {
            System.err.println("No look for " + target.getUIClassID() + ": " + defaults.get(target.getUIClassID()));
            return null;
        }
        try
        {
            Method method = (Method) defaults.get(uiClass);
            if (method == null)
            {
                method = uiClass.getMethod("createUI", JComponent.class);
                defaults.put(uiClass, method);
            }
            return (ComponentUI) method.invoke(null, target);
        }
        catch (InvocationTargetException e)
        {
            if (e.getTargetException() instanceof RuntimeException)
            {
                throw (RuntimeException) e.getTargetException();
            }
            throw new IllegalStateException(e.getTargetException());
        }
        catch (ReflectiveOperationException e)
        {
            throw new IllegalStateException("createUI() of " + uiClass.getName(), e);
        }
    }
}
