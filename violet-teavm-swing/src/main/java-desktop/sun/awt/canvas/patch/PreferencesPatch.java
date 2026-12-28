package sun.awt.canvas.patch;

import java.util.prefs.PreferencesFactory;

import sun.awt.canvas.BrowserPreferences;
import sun.awt.canvas.Patch;

@Patch("java.util.prefs.Preferences")
final class PreferencesPatch
{
    static PreferencesFactory factory()
    {
        return new BrowserPreferences.Factory();
    }
}
