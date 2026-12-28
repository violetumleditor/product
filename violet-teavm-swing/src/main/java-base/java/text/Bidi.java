package java.text;

/**
 * Texts are written from the left to the right
 */
public final class Bidi
{
    public static final int DIRECTION_LEFT_TO_RIGHT = 0;
    public static final int DIRECTION_RIGHT_TO_LEFT = 1;
    public static final int DIRECTION_DEFAULT_LEFT_TO_RIGHT = -2;
    public static final int DIRECTION_DEFAULT_RIGHT_TO_LEFT = -1;

    public Bidi(String paragraph, int flags)
    {
        this.length = paragraph.length();
    }

    public static boolean requiresBidi(char[] text, int start, int limit)
    {
        return false;
    }

    public boolean isLeftToRight()
    {
        return true;
    }

    public boolean isMixed()
    {
        return false;
    }

    public int getLength()
    {
        return this.length;
    }

    public int getLevelAt(int offset)
    {
        return 0;
    }

    public int getRunCount()
    {
        return 1;
    }

    private final int length;
}
