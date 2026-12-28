package sun.awt.canvas;

import java.awt.Font;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphJustificationInfo;
import java.awt.font.GlyphMetrics;
import java.awt.font.GlyphVector;
import java.awt.font.LineMetrics;
import java.awt.geom.AffineTransform;
import java.awt.geom.GeneralPath;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

/** Characters laid one after the other */
public final class CanvasGlyphVector extends GlyphVector
{
    public CanvasGlyphVector(Font font, FontRenderContext context, String text)
    {
        this.font = font;
        this.context = context;
        this.text = text;
        this.characters = text.codePoints().toArray();
        this.positions = new float[this.characters.length * 2 + 2];
        performDefaultLayout();
    }

    @Override
    public void performDefaultLayout()
    {
        FontFace face = this.font.getFace();
        AffineTransform transform = this.font.isTransformed() ? this.font.getTransform() : null;
        double x = 0;
        double size = this.font.getSize2D() * (transform == null ? 1 : transform.getScaleX());
        for (int i = 0; i < this.characters.length; i++)
        {
            this.positions[i * 2] = (float) x;
            this.positions[i * 2 + 1] = 0;
            x += face.getAdvance(this.characters[i]) * size;
        }
        this.positions[this.characters.length * 2] = (float) x;
        this.isMoved = false;
    }

    /** @return its text when the characters lie as the font puts them, null once one was moved */
    String getPlainText()
    {
        return this.isMoved ? null : this.text;
    }

    @Override
    public Font getFont()
    {
        return this.font;
    }

    @Override
    public FontRenderContext getFontRenderContext()
    {
        return this.context;
    }

    @Override
    public int getNumGlyphs()
    {
        return this.characters.length;
    }

    @Override
    public int getGlyphCode(int glyphIndex)
    {
        return this.font.getFace().getGlyphCode(this.characters[glyphIndex]);
    }

    @Override
    public int[] getGlyphCodes(int beginGlyphIndex, int numEntries, int[] codeReturn)
    {
        int[] result = codeReturn == null ? new int[numEntries] : codeReturn;
        for (int i = 0; i < numEntries; i++)
        {
            result[i] = getGlyphCode(beginGlyphIndex + i);
        }
        return result;
    }

    @Override
    public Rectangle2D getLogicalBounds()
    {
        LineMetrics metrics = new CanvasLineMetrics(this.font, this.characters.length);
        return new Rectangle2D.Float(0, -metrics.getAscent(), this.positions[this.characters.length * 2], metrics.getHeight());
    }

    @Override
    public Rectangle2D getVisualBounds()
    {
        return getOutline().getBounds2D();
    }

    @Override
    public Shape getOutline()
    {
        return getOutline(0, 0);
    }

    @Override
    public Shape getOutline(float x, float y)
    {
        GeneralPath result = new GeneralPath(GeneralPath.WIND_NON_ZERO);
        for (int i = 0; i < this.characters.length; i++)
        {
            result.append(getOutline(i, x, y), false);
        }
        return result;
    }

    @Override
    public Shape getGlyphOutline(int glyphIndex)
    {
        return new GeneralPath(getOutline(glyphIndex, 0, 0));
    }

    private Shape getOutline(int index, float x, float y)
    {
        AffineTransform transform = AffineTransform.getTranslateInstance(x + this.positions[index * 2],
                y + this.positions[index * 2 + 1]);
        if (this.font.isTransformed())
        {
            transform.concatenate(this.font.getTransform());
        }
        transform.scale(this.font.getSize2D(), this.font.getSize2D());
        GeneralPath glyph = this.font.getFace().getOutline(this.characters[index]);
        return glyph.createTransformedShape(transform);
    }

    @Override
    public Point2D getGlyphPosition(int glyphIndex)
    {
        return new Point2D.Float(this.positions[glyphIndex * 2], this.positions[glyphIndex * 2 + 1]);
    }

    @Override
    public void setGlyphPosition(int glyphIndex, Point2D newPos)
    {
        this.positions[glyphIndex * 2] = (float) newPos.getX();
        this.positions[glyphIndex * 2 + 1] = (float) newPos.getY();
        this.isMoved = true;
    }

    @Override
    public float[] getGlyphPositions(int beginGlyphIndex, int numEntries, float[] positionReturn)
    {
        float[] result = positionReturn == null ? new float[numEntries * 2] : positionReturn;
        System.arraycopy(this.positions, beginGlyphIndex * 2, result, 0, numEntries * 2);
        return result;
    }

    @Override
    public AffineTransform getGlyphTransform(int glyphIndex)
    {
        return null;
    }

    @Override
    public void setGlyphTransform(int glyphIndex, AffineTransform newTX)
    {
        if (newTX != null && !newTX.isIdentity())
        {
            throw new UnsupportedOperationException("Transform of a character");
        }
    }

    private float getAdvance(int index)
    {
        return this.positions[index * 2 + 2] - this.positions[index * 2];
    }

    @Override
    public Shape getGlyphLogicalBounds(int glyphIndex)
    {
        LineMetrics metrics = new CanvasLineMetrics(this.font, 1);
        return new Rectangle2D.Float(this.positions[glyphIndex * 2], this.positions[glyphIndex * 2 + 1] - metrics.getAscent(),
                getAdvance(glyphIndex), metrics.getHeight());
    }

    @Override
    public Shape getGlyphVisualBounds(int glyphIndex)
    {
        return getOutline(glyphIndex, 0, 0).getBounds2D();
    }

    @Override
    public GlyphMetrics getGlyphMetrics(int glyphIndex)
    {
        Rectangle2D bounds = getOutline(glyphIndex, -this.positions[glyphIndex * 2], -this.positions[glyphIndex * 2 + 1]).getBounds2D();
        return new GlyphMetrics(getAdvance(glyphIndex), bounds, GlyphMetrics.STANDARD);
    }

    @Override
    public GlyphJustificationInfo getGlyphJustificationInfo(int glyphIndex)
    {
        return null;
    }

    @Override
    public boolean equals(GlyphVector set)
    {
        return set instanceof CanvasGlyphVector && ((CanvasGlyphVector) set).text.equals(this.text)
                && ((CanvasGlyphVector) set).font.equals(this.font)
                && java.util.Arrays.equals(((CanvasGlyphVector) set).positions, this.positions);
    }

    private final Font font;
    private final FontRenderContext context;
    private final String text;
    private final int[] characters;
    /** x, y of each character, then of the end */
    private final float[] positions;
    private boolean isMoved;
}
