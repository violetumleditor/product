package sun.awt.canvas;

import java.awt.geom.GeneralPath;
import java.util.HashMap;
import java.util.Map;

/**
 * A font of the browser: measured and drawn by it. It doesn't give the outlines of its characters: those of a font loaded by the
 * application stand for them.
 */
final class BrowserFontFace extends FontFace
{
    BrowserFontFace(String family, String css, boolean isBold, boolean isItalic)
    {
        this.family = family;
        this.css = css;
        this.isBold = isBold;
        this.isItalic = isItalic;
        java.util.Arrays.fill(this.latinAdvances, -1);
    }

    @Override
    public String getFamily()
    {
        return this.family;
    }

    @Override
    public String getFullName()
    {
        return this.family + (this.isBold ? " Bold" : "") + (this.isItalic ? " Italic" : "");
    }

    @Override
    public boolean isBold()
    {
        return this.isBold;
    }

    @Override
    public boolean isItalic()
    {
        return this.isItalic;
    }

    @Override
    public boolean canDisplay(int character)
    {
        // The browser looks for the character in all its fonts
        return true;
    }

    @Override
    public double getAdvance(int character)
    {
        if (character < this.latinAdvances.length)
        {
            double result = this.latinAdvances[character];
            if (result < 0)
            {
                result = measure(character);
                this.latinAdvances[character] = result;
            }
            return result;
        }
        Double result = this.advances.get(character);
        if (result == null)
        {
            result = measure(character);
            this.advances.put(character, result);
        }
        return result;
    }

    private double measure(int character)
    {
        if (character < 32)
        {
            return 0;
        }
        prepare();
        return Canvas2D.measureText(getMeasuringSurface().context, new String(Character.toChars(character))) / MEASURED_SIZE;
    }

    private void prepare()
    {
        CanvasSurface surface = getMeasuringSurface();
        if (measuredFace != this)
        {
            measuredFace = this;
            Canvas2D.setFont(surface.context, getCssFont(MEASURED_SIZE));
        }
    }

    private static CanvasSurface getMeasuringSurface()
    {
        if (measuringSurface == null)
        {
            measuringSurface = new CanvasSurface(1, 1, true);
        }
        return measuringSurface;
    }

    @Override
    public double getAscent()
    {
        measureHeight();
        return this.ascent;
    }

    @Override
    public double getDescent()
    {
        measureHeight();
        return this.descent;
    }

    private void measureHeight()
    {
        if (this.ascent == 0)
        {
            prepare();
            this.ascent = Canvas2D.getFontAscent(getMeasuringSurface().context) / MEASURED_SIZE;
            this.descent = Canvas2D.getFontDescent(getMeasuringSurface().context) / MEASURED_SIZE;
            if (this.ascent == 0)
            {
                this.ascent = 0.93;
                this.descent = 0.24;
            }
        }
    }

    @Override
    public double getLeading()
    {
        return 0;
    }

    @Override
    public GeneralPath getOutline(int character)
    {
        FontFace substitute = FontFaces.getSubstitute(this.isBold, this.isItalic);
        return substitute == null ? new GeneralPath() : substitute.getOutline(character);
    }

    @Override
    public String getCssFont(double size)
    {
        return (this.isItalic ? "italic " : "") + (this.isBold ? "bold " : "") + size + "px " + this.css;
    }

    @Override
    public int getGlyphCount()
    {
        return 0x10000;
    }

    @Override
    public int getGlyphCode(int character)
    {
        return character;
    }

    private static final double MEASURED_SIZE = 200;
    private static CanvasSurface measuringSurface;
    private static BrowserFontFace measuredFace;

    private final String family;
    private final String css;
    private final boolean isBold;
    private final boolean isItalic;
    private final double[] latinAdvances = new double[0x250];
    private final Map<Integer, Double> advances = new HashMap<Integer, Double>();
    private double ascent;
    private double descent;
}
