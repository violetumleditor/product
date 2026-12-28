package com.horstmann.violet.teavm.swing;

import org.teavm.jso.JSBody;

/**
 * What the browser knows of the languages
 */
public final class BrowserTexts
{
    private BrowserTexts()
    {
    }

    @JSBody(params = { "first", "second", "language", "sensitivity" }, script = "try { return first.localeCompare(second, language, { sensitivity: sensitivity }); }"
            + " catch (failure) { return first < second ? -1 : first > second ? 1 : 0; }")
    public static native int compare(String first, String second, String language, String sensitivity);

    @JSBody(params = { "text", "form" }, script = "return text.normalize(form);")
    public static native String normalize(String text, String form);
}
