package sun.awt.canvas.patch;

import sun.awt.canvas.Patch;

@Patch("javax.swing.text.StyleContext")
final class StyleContextPatch
{
    static java.awt.Font getFont(javax.swing.text.StyleContext context, String family, int style, int size)
    {
        return new java.awt.Font(family, style, size);
    }
}
