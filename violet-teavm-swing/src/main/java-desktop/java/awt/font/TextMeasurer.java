package java.awt.font;

import java.text.AttributedCharacterIterator;

/**
 * Measures the parts of a paragraph, to cut it in lines
 */
public final class TextMeasurer implements Cloneable
{
    public TextMeasurer(AttributedCharacterIterator text, FontRenderContext context)
    {
        this.context = context;
        setText(text);
    }

    private void setText(AttributedCharacterIterator text)
    {
        this.start = text.getBeginIndex();
        this.runs = new TextRuns(text, this.context);
    }

    @Override
    protected Object clone()
    {
        try
        {
            return super.clone();
        }
        catch (CloneNotSupportedException e)
        {
            throw new IllegalStateException(e);
        }
    }

    char[] getChars()
    {
        return this.runs.getText().toCharArray();
    }

    public int getLineBreakIndex(int position, float maximumAdvance)
    {
        int size = this.runs.getText().length();
        double width = 0;
        int index = position - this.start;
        while (index < size)
        {
            int next = index + Character.charCount(this.runs.getText().codePointAt(index));
            width += this.runs.getAdvance(index, next);
            if (width > maximumAdvance + EPSILON)
            {
                break;
            }
            index = next;
        }
        return this.start + index;
    }

    public float getAdvanceBetween(int from, int to)
    {
        return (float) this.runs.getAdvance(from - this.start, to - this.start);
    }

    public TextLayout getLayout(int from, int to)
    {
        return new TextLayout(this.runs.getPart(from - this.start, to - this.start));
    }

    public void insertChar(AttributedCharacterIterator newParagraph, int position)
    {
        setText(newParagraph);
    }

    public void deleteChar(AttributedCharacterIterator newParagraph, int position)
    {
        setText(newParagraph);
    }

    private static final double EPSILON = 0.001;

    private final FontRenderContext context;
    private int start;
    private TextRuns runs;
}
