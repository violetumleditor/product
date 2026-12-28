package sun.awt.canvas;

import java.awt.Font;
import java.awt.font.LineMetrics;

/** Height of a line of text */
public final class CanvasLineMetrics extends LineMetrics
{
    public CanvasLineMetrics(Font font, int characterCount)
    {
        FontFace face = font.getFace();
        double scale = font.getSize2D() * (font.isTransformed() ? font.getTransform().getScaleY() : 1);
        this.ascent = (float) (face.getAscent() * scale);
        this.descent = (float) (face.getDescent() * scale);
        this.leading = (float) (face.getLeading() * scale);
        this.size = (float) scale;
        this.characterCount = characterCount;
    }

    @Override
    public int getNumChars()
    {
        return this.characterCount;
    }

    @Override
    public float getAscent()
    {
        return this.ascent;
    }

    @Override
    public float getDescent()
    {
        return this.descent;
    }

    @Override
    public float getLeading()
    {
        return this.leading;
    }

    @Override
    public float getHeight()
    {
        return this.ascent + this.descent + this.leading;
    }

    @Override
    public int getBaselineIndex()
    {
        return Font.ROMAN_BASELINE;
    }

    @Override
    public float[] getBaselineOffsets()
    {
        return new float[] { 0, (this.descent / 2 - this.ascent) / 2, -this.ascent };
    }

    @Override
    public float getStrikethroughOffset()
    {
        return -this.size * 0.27f;
    }

    @Override
    public float getStrikethroughThickness()
    {
        return this.size * 0.05f;
    }

    @Override
    public float getUnderlineOffset()
    {
        return this.size * 0.1f;
    }

    @Override
    public float getUnderlineThickness()
    {
        return this.size * 0.05f;
    }

    private final float ascent;
    private final float descent;
    private final float leading;
    private final float size;
    private final int characterCount;
}
