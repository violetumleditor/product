package java.text;

/**
 * Goes through the characters of a string
 */
public final class StringCharacterIterator implements CharacterIterator
{
    public StringCharacterIterator(String text)
    {
        this(text, 0);
    }

    public StringCharacterIterator(String text, int position)
    {
        this(text, 0, text.length(), position);
    }

    public StringCharacterIterator(String text, int begin, int end, int position)
    {
        this.text = text;
        this.begin = begin;
        this.end = end;
        this.position = position;
    }

    public void setText(String newText)
    {
        this.text = newText;
        this.begin = 0;
        this.end = newText.length();
        this.position = 0;
    }

    @Override
    public char first()
    {
        return setIndex(this.begin);
    }

    @Override
    public char last()
    {
        return setIndex(this.end == this.begin ? this.end : this.end - 1);
    }

    @Override
    public char setIndex(int newPosition)
    {
        if (newPosition < this.begin || newPosition > this.end)
        {
            throw new IllegalArgumentException("Invalid index");
        }
        this.position = newPosition;
        return current();
    }

    @Override
    public char current()
    {
        return this.position >= this.begin && this.position < this.end ? this.text.charAt(this.position) : DONE;
    }

    @Override
    public char next()
    {
        this.position = Math.min(this.end, this.position + 1);
        return current();
    }

    @Override
    public char previous()
    {
        if (this.position <= this.begin)
        {
            return DONE;
        }
        this.position--;
        return current();
    }

    @Override
    public int getBeginIndex()
    {
        return this.begin;
    }

    @Override
    public int getEndIndex()
    {
        return this.end;
    }

    @Override
    public int getIndex()
    {
        return this.position;
    }

    @Override
    public Object clone()
    {
        return new StringCharacterIterator(this.text, this.begin, this.end, this.position);
    }

    private String text;
    private int begin;
    private int end;
    private int position;
}
