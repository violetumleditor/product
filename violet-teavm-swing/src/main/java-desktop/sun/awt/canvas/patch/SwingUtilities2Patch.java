package sun.awt.canvas.patch;

import sun.awt.canvas.Patch;

@Patch("sun.swing.SwingUtilities2")
final class SwingUtilities2Patch
{
    static java.awt.FontMetrics getFontMetrics(javax.swing.JComponent component, java.awt.Graphics g)
    {
        return java.awt.Toolkit.getDefaultToolkit().getFontMetrics(g.getFont());
    }

    static java.awt.FontMetrics getFontMetrics(javax.swing.JComponent component, java.awt.Graphics g, java.awt.Font font)
    {
        return java.awt.Toolkit.getDefaultToolkit().getFontMetrics(font);
    }

    static java.awt.FontMetrics getFontMetrics(javax.swing.JComponent component, java.awt.Font font)
    {
        return java.awt.Toolkit.getDefaultToolkit().getFontMetrics(font);
    }

    static boolean isComplexLayout(char[] text, int start, int limit)
    {
        return false;
    }
}
