package java.awt.font;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.text.AttributedCharacterIterator;
import java.text.AttributedString;
import java.util.Map;

/**
 * A line of text whose characters may have different fonts and colors, written from the left to the right
 */
public final class TextLayout implements Cloneable
{
    public static class CaretPolicy
    {
        public TextHitInfo getStrongCaret(TextHitInfo first, TextHitInfo second, TextLayout layout)
        {
            return first;
        }
    }

    public static final CaretPolicy DEFAULT_CARET_POLICY = new CaretPolicy();

    public TextLayout(String text, Font font, FontRenderContext context)
    {
        this(new TextRuns(text, font, context));
    }

    public TextLayout(String text, Map<? extends AttributedCharacterIterator.Attribute, ?> attributes, FontRenderContext context)
    {
        this(new AttributedString(text, attributes).getIterator(), context);
    }

    public TextLayout(AttributedCharacterIterator text, FontRenderContext context)
    {
        this(new TextRuns(text, context));
    }

    TextLayout(TextRuns runs)
    {
        this.runs = runs;
        for (TextRuns.Run run : runs.getRuns())
        {
            LineMetrics metrics = run.font.getLineMetrics(run.text, runs.getContext());
            this.ascent = Math.max(this.ascent, metrics.getAscent());
            this.descent = Math.max(this.descent, metrics.getDescent());
            this.leading = Math.max(this.leading, metrics.getLeading());
        }
    }

    @Override
    protected Object clone()
    {
        return new TextLayout(this.runs);
    }

    public TextLayout getJustifiedLayout(float justificationWidth)
    {
        return this;
    }

    public byte getBaseline()
    {
        return Font.ROMAN_BASELINE;
    }

    public float[] getBaselineOffsets()
    {
        return new float[] { 0, 0, 0 };
    }

    public float getAdvance()
    {
        return (float) this.runs.getAdvance(0, getCharacterCount());
    }

    public float getVisibleAdvance()
    {
        int end = getCharacterCount();
        while (end > 0 && Character.isWhitespace(this.runs.getText().charAt(end - 1)))
        {
            end--;
        }
        return (float) this.runs.getAdvance(0, end);
    }

    public float getAscent()
    {
        return this.ascent;
    }

    public float getDescent()
    {
        return this.descent;
    }

    public float getLeading()
    {
        return this.leading;
    }

    public Rectangle2D getBounds()
    {
        return getOutline(null).getBounds2D();
    }

    public Rectangle2D getPixelBounds(FontRenderContext context, float x, float y)
    {
        return getOutline(AffineTransform.getTranslateInstance(x, y)).getBounds();
    }

    public boolean isLeftToRight()
    {
        return true;
    }

    public boolean isVertical()
    {
        return false;
    }

    public int getCharacterCount()
    {
        return this.runs.getText().length();
    }

    public float[] getCaretInfo(TextHitInfo hit)
    {
        return new float[] { (float) this.runs.getAdvance(0, hit.getInsertionIndex()), 0 };
    }

    public Shape getCaretShape(TextHitInfo hit)
    {
        float x = getCaretInfo(hit)[0];
        return new Line2D.Float(x, this.descent, x, -this.ascent);
    }

    public Shape[] getCaretShapes(int offset)
    {
        return new Shape[] { getCaretShape(TextHitInfo.beforeOffset(offset)), null };
    }

    public byte getCharacterLevel(int index)
    {
        return 0;
    }

    public TextHitInfo getNextRightHit(int offset)
    {
        return offset >= getCharacterCount() ? null : TextHitInfo.afterOffset(offset + 1);
    }

    public TextHitInfo getNextRightHit(TextHitInfo hit)
    {
        return getNextRightHit(hit.getInsertionIndex());
    }

    public TextHitInfo getNextLeftHit(int offset)
    {
        return offset <= 0 ? null : TextHitInfo.beforeOffset(offset - 1);
    }

    public TextHitInfo getNextLeftHit(TextHitInfo hit)
    {
        return getNextLeftHit(hit.getInsertionIndex());
    }

    public Shape getLogicalHighlightShape(int first, int last)
    {
        double start = this.runs.getAdvance(0, first);
        return new Rectangle2D.Double(start, -this.ascent, this.runs.getAdvance(first, last), this.ascent + this.descent);
    }

    public Shape getVisualHighlightShape(TextHitInfo first, TextHitInfo second)
    {
        return getLogicalHighlightShape(first.getInsertionIndex(), second.getInsertionIndex());
    }

    public TextHitInfo hitTestChar(float x, float y)
    {
        double width = 0;
        for (int i = 0; i < getCharacterCount(); i++)
        {
            double advance = this.runs.getAdvance(i, i + 1);
            if (x < width + advance)
            {
                return x < width + advance / 2 ? TextHitInfo.leading(i) : TextHitInfo.trailing(i);
            }
            width += advance;
        }
        return TextHitInfo.trailing(getCharacterCount() - 1);
    }

    public TextHitInfo hitTestChar(float x, float y, Rectangle2D bounds)
    {
        return hitTestChar(x, y);
    }

    public void draw(Graphics2D g2, float x, float y)
    {
        Font savedFont = g2.getFont();
        Paint savedPaint = g2.getPaint();
        double left = x;
        for (TextRuns.Run run : this.runs.getRuns())
        {
            double advance = run.font.getWidth(run.text, 0, run.text.length());
            if (run.background != null)
            {
                g2.setPaint(run.background);
                g2.fill(new Rectangle2D.Double(left, y - this.ascent, advance, this.ascent + this.descent));
            }
            g2.setPaint(run.foreground == null ? savedPaint : run.foreground);
            g2.setFont(run.font);
            g2.drawString(run.text, (float) left, y);
            LineMetrics metrics = run.font.getLineMetrics(run.text, this.runs.getContext());
            if (run.isUnderlined)
            {
                g2.fill(new Rectangle2D.Double(left, y + metrics.getUnderlineOffset(), advance, metrics.getUnderlineThickness()));
            }
            if (run.isStruck)
            {
                g2.fill(new Rectangle2D.Double(left, y + metrics.getStrikethroughOffset(), advance,
                        metrics.getStrikethroughThickness()));
            }
            left += advance;
        }
        g2.setFont(savedFont);
        g2.setPaint(savedPaint);
    }

    public Shape getOutline(AffineTransform transform)
    {
        GeneralPath result = new GeneralPath();
        double left = 0;
        for (TextRuns.Run run : this.runs.getRuns())
        {
            result.append(run.font.createGlyphVector(this.runs.getContext(), run.text).getOutline((float) left, 0), false);
            left += run.font.getWidth(run.text, 0, run.text.length());
        }
        if (transform != null)
        {
            result.transform(transform);
        }
        return result;
    }

    public void hitToPoint(TextHitInfo hit, Point2D point)
    {
        point.setLocation(getCaretInfo(hit)[0], 0);
    }

    @Override
    public String toString()
    {
        return "TextLayout[" + this.runs.getText() + "]";
    }

    private final TextRuns runs;
    private float ascent;
    private float descent;
    private float leading;
}
