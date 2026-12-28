package javax.swing;

import java.awt.Graphics;

/**
 * Slow drawings to find mistakes: not available in a page
 */
public abstract class DebugGraphics extends Graphics
{
    public static final int LOG_OPTION = 1 << 0;
    public static final int FLASH_OPTION = 1 << 1;
    public static final int BUFFERED_OPTION = 1 << 2;
    public static final int NONE_OPTION = -1;

    DebugGraphics(Graphics graphics, JComponent component)
    {
    }

    static int debugComponentCount()
    {
        return 0;
    }

    static int shouldComponentDebug(JComponent component)
    {
        return 0;
    }

    static void setDebugOptions(JComponent component, int options)
    {
    }

    static int getDebugOptions(JComponent component)
    {
        return 0;
    }
}
