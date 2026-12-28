package sun.awt.canvas;

import java.awt.Font;
import java.awt.FontMetrics;

/** Sizes of the characters of a font, in whole units as Swing uses them */
public final class CanvasFontMetrics extends FontMetrics
{
    public CanvasFontMetrics(Font font)
    {
        super(font);
        CanvasLineMetrics metrics = new CanvasLineMetrics(font, 1);
        this.ascent = round(metrics.getAscent());
        this.descent = round(metrics.getDescent());
        this.leading = Math.max(0, round(metrics.getLeading()));
    }

    private static int round(double value)
    {
        return (int) (value + 0.95);
    }

    @Override
    public int getAscent()
    {
        return this.ascent;
    }

    @Override
    public int getDescent()
    {
        return this.descent;
    }

    @Override
    public int getLeading()
    {
        return this.leading;
    }

    @Override
    public int getMaxAdvance()
    {
        return charWidth('W') + 2;
    }

    @Override
    public int charWidth(char character)
    {
        return (int) (0.5 + this.font.getWidth(String.valueOf(character), 0, 1));
    }

    @Override
    public int charWidth(int codePoint)
    {
        String text = new String(Character.toChars(codePoint));
        return (int) (0.5 + this.font.getWidth(text, 0, text.length()));
    }

    @Override
    public int stringWidth(String text)
    {
        return (int) (0.5 + this.font.getWidth(text, 0, text.length()));
    }

    @Override
    public int charsWidth(char[] data, int off, int len)
    {
        return stringWidth(new String(data, off, len));
    }

    @Override
    public int[] getWidths()
    {
        int[] result = new int[256];
        for (char i = 0; i < 256; i++)
        {
            result[i] = charWidth(i);
        }
        return result;
    }

    private final int ascent;
    private final int descent;
    private final int leading;
}
