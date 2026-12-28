package sun.awt.canvas.patch;

import sun.awt.canvas.Patch;

@Patch("javax.swing.RepaintManager")
final class RepaintManagerPatch
{
    /** Without buffer: the browser shows a canvas only once an event is over */
    static javax.swing.RepaintManager.PaintManager getPaintManager(javax.swing.RepaintManager manager)
    {
        if (manager.paintManager == null)
        {
            manager.doubleBufferingEnabled = false;
            manager.setPaintManager(null);
        }
        return manager.paintManager;
    }
}
