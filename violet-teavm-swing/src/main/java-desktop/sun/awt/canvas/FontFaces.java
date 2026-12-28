package sun.awt.canvas;

import java.awt.Font;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The fonts known: those of the browser under the logical names of Java, and those the application loads
 */
public final class FontFaces
{
    private FontFaces()
    {
    }

    /**
     * @param name of a family, or of a font
     * @param style of Font
     */
    public static FontFace find(String name, int style)
    {
        String key = (name == null ? "dialog" : name.toLowerCase(Locale.ENGLISH)) + style;
        FontFace result = FACES.get(key);
        if (result == null)
        {
            result = create(name == null ? Font.DIALOG : name, (style & Font.BOLD) != 0, (style & Font.ITALIC) != 0);
            FACES.put(key, result);
        }
        return result;
    }

    private static FontFace create(String name, boolean isBold, boolean isItalic)
    {
        FontFace best = null;
        for (FontFace face : LOADED)
        {
            if (face.getFamily().equalsIgnoreCase(name) || face.getFullName().equalsIgnoreCase(name))
            {
                boolean isExact = face.isBold() == isBold && face.isItalic() == isItalic;
                if (best == null || isExact)
                {
                    best = face;
                }
            }
        }
        if (best != null)
        {
            return best;
        }
        String css;
        String family = name;
        switch (name.toLowerCase(Locale.ENGLISH))
        {
        case "dialog":
        case "sansserif":
        case "default":
            css = System.getProperty("swing.canvas.sansSerif", "'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif");
            break;
        case "dialoginput":
        case "monospaced":
            css = "Consolas, Menlo, 'DejaVu Sans Mono', monospace";
            break;
        case "serif":
            css = "'Times New Roman', Times, serif";
            break;
        default:
            css = "'" + name.replace("'", "") + "', sans-serif";
        }
        return new BrowserFontFace(family, css, isBold, isItalic);
    }

    /** Font.createFont */
    public static FontFace load(byte[] content)
    {
        FontFace result = new TrueTypeFontFace(content);
        LOADED.add(result);
        return result;
    }

    /** @return the font loaded first, in this style if there is one: its outlines stand for those the browser keeps for itself */
    static FontFace getSubstitute(boolean isBold, boolean isItalic)
    {
        FontFace result = null;
        for (FontFace face : LOADED)
        {
            if (result == null || (face.getFamily().equals(result.getFamily()) && face.isBold() == isBold
                    && face.isItalic() == isItalic))
            {
                result = face;
            }
        }
        return result;
    }

    public static String[] getFamilies()
    {
        Set<String> result = new LinkedHashSet<String>();
        result.add(Font.DIALOG);
        result.add(Font.SANS_SERIF);
        result.add(Font.SERIF);
        result.add(Font.MONOSPACED);
        for (FontFace face : LOADED)
        {
            result.add(face.getFamily());
        }
        return result.toArray(new String[0]);
    }

    private static final Map<String, FontFace> FACES = new HashMap<String, FontFace>();
    private static final List<FontFace> LOADED = new ArrayList<FontFace>();
}
