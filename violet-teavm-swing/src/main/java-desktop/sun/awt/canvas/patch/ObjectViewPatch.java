package sun.awt.canvas.patch;

import sun.awt.canvas.Patch;

@Patch("javax.swing.text.html.ObjectView")
final class ObjectViewPatch
{
    static void setParameters(javax.swing.text.html.ObjectView view, java.awt.Component component,
            javax.swing.text.AttributeSet attributes)
    {
    }
}
