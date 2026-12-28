package sun.awt.canvas.patch;

import java.awt.Component;
import java.awt.GraphicsConfiguration;
import java.awt.Image;
import java.awt.image.BufferedImage;

import sun.awt.canvas.Patch;
import sun.swing.CachedPainter;

@Patch("sun.swing.CachedPainter")
final class CachedPainterPatch
{
    static Image createImage(CachedPainter painter, Component c, int w, int h, GraphicsConfiguration config, Object[] args)
    {
        return new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    }
}
