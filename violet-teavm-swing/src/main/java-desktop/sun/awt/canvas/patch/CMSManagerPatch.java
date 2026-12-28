package sun.awt.canvas.patch;

import sun.awt.canvas.Patch;

@Patch("sun.java2d.cmm.CMSManager")
final class CMSManagerPatch
{
    static sun.java2d.cmm.PCMM getModule()
    {
        throw new UnsupportedOperationException("Color profiles");
    }
}
