package sun.awt.canvas.patch;

import sun.awt.canvas.Patch;

@Patch("sun.awt.OSInfo")
final class OSInfoPatch
{
    static sun.awt.OSInfo.OSType getOSTypeImpl()
    {
        return sun.awt.OSInfo.OSType.UNKNOWN;
    }
}
