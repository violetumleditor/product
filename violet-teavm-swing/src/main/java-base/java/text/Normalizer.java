package java.text;

import com.horstmann.violet.teavm.swing.BrowserTexts;

/**
 * Separates the letters and their accents, or puts them together
 */
public final class Normalizer
{
    public enum Form
    {
        NFD, NFC, NFKD, NFKC
    }

    private Normalizer()
    {
    }

    public static String normalize(CharSequence text, Form form)
    {
        return BrowserTexts.normalize(text.toString(), form.name());
    }

    public static boolean isNormalized(CharSequence text, Form form)
    {
        return normalize(text, form).equals(text.toString());
    }
}
