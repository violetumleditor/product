package sun.awt.canvas.patch;

import java.awt.Image;

import sun.awt.canvas.Patch;
import sun.awt.image.SurfaceManager;

/** The surfaces of the JDK aren't used */
@Patch("sun.awt.image.SurfaceManager")
final class SurfaceManagerPatch
{
    static SurfaceManager getManager(Image image)
    {
        throw new UnsupportedOperationException();
    }
}
