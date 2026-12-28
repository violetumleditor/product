package sun.awt.canvas.patch;

import sun.awt.canvas.Patch;

@Patch("javax.swing.ImageIcon")
final class ImageIconPatch
{
    static java.awt.Component createNoPermsComponent()
    {
        return new java.awt.Component()
        {
        };
    }
}
