package sun.awt.canvas.patch;

import sun.awt.canvas.Patch;

@Patch("javax.swing.JComponent")
final class JComponentPatch
{
    static java.awt.Graphics getComponentGraphics(javax.swing.JComponent component, java.awt.Graphics g)
    {
        g.setColor(component.getForeground());
        g.setFont(component.getFont());
        return g;
    }

    static int shouldDebugGraphics(javax.swing.JComponent component)
    {
        return 0;
    }

    static void setDebugGraphicsOptions(javax.swing.JComponent component, int debugOptions)
    {
    }

    static int getDebugGraphicsOptions(javax.swing.JComponent component)
    {
        return 0;
    }
}
