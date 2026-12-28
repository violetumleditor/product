package sun.awt.canvas.patch;

import sun.awt.canvas.Patch;

@Patch("java.awt.Component")
final class ComponentPatch
{
    static java.awt.im.InputContext getInputContext(java.awt.Component component)
    {
        // The browser handles the input methods
        return null;
    }

    static java.awt.FontMetrics getFontMetrics(java.awt.Component component, java.awt.Font font)
    {
        return java.awt.Toolkit.getDefaultToolkit().getFontMetrics(font);
    }

    static boolean checkCoalescing(java.awt.Component component)
    {
        return false;
    }
}
