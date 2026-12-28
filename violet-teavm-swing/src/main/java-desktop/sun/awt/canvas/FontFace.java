package sun.awt.canvas;

import java.awt.geom.GeneralPath;

/**
 * A font of one style. Everything is measured for a size of 1.
 */
public abstract class FontFace
{
    public abstract String getFamily();

    public abstract String getFullName();

    public abstract boolean isBold();

    public abstract boolean isItalic();

    public abstract boolean canDisplay(int character);

    /** @return the width of a character */
    public abstract double getAdvance(int character);

    public abstract double getAscent();

    public abstract double getDescent();

    public abstract double getLeading();

    /**
     * @return the outline of a character, never changed, y going down from the baseline
     */
    public abstract GeneralPath getOutline(int character);

    /**
     * @return the font as CSS writes it, "italic bold 12px sans-serif" without the size, null when the characters are drawn by
     *         their outlines
     */
    public String getCssFont(double size)
    {
        return null;
    }

    public abstract int getGlyphCount();

    public abstract int getGlyphCode(int character);
}
