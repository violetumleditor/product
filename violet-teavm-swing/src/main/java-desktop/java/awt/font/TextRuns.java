package java.awt.font;

import java.awt.Font;
import java.awt.Paint;
import java.text.AttributedCharacterIterator;
import java.util.ArrayList;
import java.util.List;

/**
 * A text cut where its attributes change, written from the left to the right
 */
final class TextRuns
{
    /** Characters with the same attributes */
    static final class Run
    {
        Run(int start, String text, Font font, Paint foreground, Paint background, boolean isUnderlined, boolean isStruck)
        {
            this.start = start;
            this.text = text;
            this.font = font;
            this.foreground = foreground;
            this.background = background;
            this.isUnderlined = isUnderlined;
            this.isStruck = isStruck;
        }

        int getEnd()
        {
            return this.start + this.text.length();
        }

        final int start;
        final String text;
        final Font font;
        final Paint foreground;
        final Paint background;
        final boolean isUnderlined;
        final boolean isStruck;
    }

    TextRuns(String text, Font font, FontRenderContext context)
    {
        this.text = text;
        this.context = context;
        this.runs = List.of(new Run(0, text, font, null, null, false, false));
    }

    TextRuns(AttributedCharacterIterator iterator, FontRenderContext context)
    {
        this.context = context;
        this.runs = new ArrayList<Run>();
        StringBuilder all = new StringBuilder();
        for (int index = iterator.getBeginIndex(); index < iterator.getEndIndex();)
        {
            iterator.setIndex(index);
            int end = iterator.getRunLimit();
            StringBuilder part = new StringBuilder();
            for (int i = index; i < end; i++)
            {
                part.append(iterator.setIndex(i));
            }
            iterator.setIndex(index);
            Font font = (Font) iterator.getAttribute(TextAttribute.FONT);
            this.runs.add(new Run(all.length(), part.toString(), font != null ? font : Font.getFont(iterator.getAttributes()),
                    (Paint) iterator.getAttribute(TextAttribute.FOREGROUND), (Paint) iterator.getAttribute(TextAttribute.BACKGROUND),
                    TextAttribute.UNDERLINE_ON.equals(iterator.getAttribute(TextAttribute.UNDERLINE)),
                    TextAttribute.STRIKETHROUGH_ON.equals(iterator.getAttribute(TextAttribute.STRIKETHROUGH))));
            all.append(part);
            index = end;
        }
        iterator.first();
        this.text = all.toString();
    }

    private TextRuns(String text, List<Run> runs, FontRenderContext context)
    {
        this.text = text;
        this.runs = runs;
        this.context = context;
    }

    TextRuns getPart(int from, int to)
    {
        List<Run> parts = new ArrayList<Run>();
        for (Run run : this.runs)
        {
            int start = Math.max(from, run.start);
            int end = Math.min(to, run.getEnd());
            if (start < end)
            {
                parts.add(new Run(start - from, this.text.substring(start, end), run.font, run.foreground, run.background,
                        run.isUnderlined, run.isStruck));
            }
        }
        return new TextRuns(this.text.substring(from, to), parts, this.context);
    }

    double getAdvance(int from, int to)
    {
        double result = 0;
        for (Run run : this.runs)
        {
            int start = Math.max(from, run.start);
            int end = Math.min(to, run.getEnd());
            if (start < end)
            {
                result += run.font.getWidth(run.text, start - run.start, end - run.start);
            }
        }
        return result;
    }

    String getText()
    {
        return this.text;
    }

    List<Run> getRuns()
    {
        return this.runs;
    }

    FontRenderContext getContext()
    {
        return this.context;
    }

    private final String text;
    private final List<Run> runs;
    private final FontRenderContext context;
}
