package sun.awt.canvas.patch;

import sun.awt.canvas.Patch;

@Patch("sun.java2d.pipe.RenderingEngine")
final class RenderingEnginePatch
{
    /** Only outlines the strokes */
    static sun.java2d.pipe.RenderingEngine getInstance()
    {
        if (sun.java2d.pipe.RenderingEngine.reImpl == null)
        {
            sun.java2d.pipe.RenderingEngine.reImpl = new sun.java2d.marlin.DMarlinRenderingEngine();
        }
        return sun.java2d.pipe.RenderingEngine.reImpl;
    }
}
