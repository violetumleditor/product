package sun.awt.canvas.patch;

import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.Locale;

import sun.awt.canvas.Patch;

/** The formats of the language, asked without the providers of the JDK */
final class SpinnerPatches
{
    @Patch("javax.swing.JSpinner$NumberEditor")
    static final class NumberEditorPatch
    {
        static String getDefaultPattern(Locale locale)
        {
            NumberFormat format = NumberFormat.getNumberInstance(locale);
            return format instanceof DecimalFormat ? ((DecimalFormat) format).toPattern() : "#,##0.###";
        }
    }

    @Patch("javax.swing.JSpinner$DateEditor")
    static final class DateEditorPatch
    {
        static String getDefaultPattern(Locale locale)
        {
            return "yyyy-MM-dd HH:mm";
        }
    }
}
