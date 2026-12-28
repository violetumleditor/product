package java.text;

import java.util.Locale;

/**
 * Finds the limits of the characters, words, lines and sentences of a text, with simple rules which suit the languages separating
 * their words by spaces
 */
public class BreakIterator implements Cloneable
{
    public static final int DONE = -1;

    private static final int CHARACTER = 0;
    private static final int WORD = 1;
    private static final int LINE = 2;
    private static final int SENTENCE = 3;

    private BreakIterator(int kind)
    {
        this.kind = kind;
    }

    public static BreakIterator getCharacterInstance()
    {
        return new BreakIterator(CHARACTER);
    }

    public static BreakIterator getCharacterInstance(Locale locale)
    {
        return getCharacterInstance();
    }

    public static BreakIterator getWordInstance()
    {
        return new BreakIterator(WORD);
    }

    public static BreakIterator getWordInstance(Locale locale)
    {
        return getWordInstance();
    }

    public static BreakIterator getLineInstance()
    {
        return new BreakIterator(LINE);
    }

    public static BreakIterator getLineInstance(Locale locale)
    {
        return getLineInstance();
    }

    public static BreakIterator getSentenceInstance()
    {
        return new BreakIterator(SENTENCE);
    }

    public static BreakIterator getSentenceInstance(Locale locale)
    {
        return getSentenceInstance();
    }

    @Override
    public Object clone()
    {
        BreakIterator result = new BreakIterator(this.kind);
        result.iterator = this.iterator;
        result.text = this.text;
        result.start = this.start;
        result.position = this.position;
        return result;
    }

    public CharacterIterator getText()
    {
        return this.iterator;
    }

    public void setText(String newText)
    {
        setText(new StringCharacterIterator(newText));
    }

    public void setText(CharacterIterator newText)
    {
        this.iterator = newText;
        this.start = newText.getBeginIndex();
        StringBuilder builder = new StringBuilder();
        int saved = newText.getIndex();
        for (int i = this.start; i < newText.getEndIndex(); i++)
        {
            builder.append(newText.setIndex(i));
        }
        newText.setIndex(saved);
        this.text = builder.toString();
        this.position = 0;
    }

    /** Whether something ends between two characters */
    private boolean isLimit(int index)
    {
        if (index <= 0 || index >= this.text.length())
        {
            return true;
        }
        char before = this.text.charAt(index - 1);
        char after = this.text.charAt(index);
        if (Character.isLowSurrogate(after) && Character.isHighSurrogate(before) || isMark(after))
        {
            return false;
        }
        if (before == '\r' && after == '\n')
        {
            return false;
        }
        switch (this.kind)
        {
        case WORD:
            return isWordLimit(index, before, after);
        case LINE:
            return isLineLimit(before, after);
        case SENTENCE:
            return before == '\n' || Character.isWhitespace(before) && !Character.isWhitespace(after) && isAfterFullStop(index);
        default:
            return true;
        }
    }

    private static boolean isMark(char character)
    {
        int type = Character.getType(character);
        return type == Character.NON_SPACING_MARK || type == Character.ENCLOSING_MARK || character == '\u200d';
    }

    private boolean isWordLimit(int index, char before, char after)
    {
        boolean isLetterBefore = Character.isLetterOrDigit(before) || before == '_' || isMark(before);
        boolean isLetterAfter = Character.isLetterOrDigit(after) || after == '_';
        if (isLetterBefore && isLetterAfter)
        {
            return false;
        }
        // An apostrophe or a decimal point inside a word
        if (isLetterBefore && isInner(after) && index + 1 < this.text.length()
                && Character.isLetterOrDigit(this.text.charAt(index + 1)))
        {
            return false;
        }
        if (isLetterAfter && isInner(before) && index > 1 && Character.isLetterOrDigit(this.text.charAt(index - 2)))
        {
            return false;
        }
        return !(before == ' ' && after == ' ');
    }

    private static boolean isInner(char character)
    {
        return character == '\'' || character == '\u2019' || character == '.';
    }

    private static boolean isLineLimit(char before, char after)
    {
        if (before == '\n' || before == '\r')
        {
            return true;
        }
        boolean isSpaceAfter = Character.isWhitespace(after) && after != '\u00a0';
        if (isSpaceAfter)
        {
            return false;
        }
        if (Character.isWhitespace(before) && before != '\u00a0')
        {
            return true;
        }
        if (before == '-' && Character.isLetter(after) || before == '\u200b' || before == '\u00ad')
        {
            return true;
        }
        return isIdeograph(before) && !isClosing(after) || isIdeograph(after) && !isOpening(before);
    }

    private static boolean isIdeograph(char character)
    {
        return character >= 0x2e80 && character <= 0x9fff || character >= 0xac00 && character <= 0xd7af
                || character >= 0xf900 && character <= 0xfaff;
    }

    private static boolean isClosing(char character)
    {
        return ")]}.,;:!?\u3001\u3002\u300d\u300f".indexOf(character) >= 0;
    }

    private static boolean isOpening(char character)
    {
        return "([{\u300c\u300e".indexOf(character) >= 0;
    }

    private boolean isAfterFullStop(int index)
    {
        int i = index - 1;
        while (i >= 0 && Character.isWhitespace(this.text.charAt(i)))
        {
            i--;
        }
        return i >= 0 && ".!?".indexOf(this.text.charAt(i)) >= 0;
    }

    public int first()
    {
        return moveTo(0);
    }

    public int last()
    {
        return moveTo(this.text.length());
    }

    private int moveTo(int newPosition)
    {
        this.position = newPosition;
        if (this.iterator != null)
        {
            this.iterator.setIndex(this.start + newPosition);
        }
        return this.start + newPosition;
    }

    public int next(int count)
    {
        int result = current();
        for (int i = 0; i < Math.abs(count) && result != DONE; i++)
        {
            result = count > 0 ? next() : previous();
        }
        return result;
    }

    public int next()
    {
        if (this.position >= this.text.length())
        {
            return DONE;
        }
        int index = this.position + 1;
        while (!isLimit(index))
        {
            index++;
        }
        return moveTo(index);
    }

    public int previous()
    {
        if (this.position <= 0)
        {
            return DONE;
        }
        int index = this.position - 1;
        while (!isLimit(index))
        {
            index--;
        }
        return moveTo(index);
    }

    public int following(int offset)
    {
        this.position = check(offset);
        return next();
    }

    public int preceding(int offset)
    {
        this.position = check(offset);
        return previous();
    }

    public boolean isBoundary(int offset)
    {
        int index = check(offset);
        if (isLimit(index))
        {
            moveTo(index);
            return true;
        }
        following(offset);
        return false;
    }

    private int check(int offset)
    {
        if (offset < this.start || offset > this.start + this.text.length())
        {
            throw new IllegalArgumentException("offset out of bounds");
        }
        return offset - this.start;
    }

    public int current()
    {
        return this.start + this.position;
    }

    private final int kind;
    private CharacterIterator iterator;
    private String text = "";
    private int start;
    private int position;
}
