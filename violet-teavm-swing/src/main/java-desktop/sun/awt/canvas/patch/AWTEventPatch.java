package sun.awt.canvas.patch;

import sun.awt.canvas.Patch;

@Patch("java.awt.AWTEvent")
final class AWTEventPatch
{
    static void nativeSetSource(java.awt.AWTEvent event, java.awt.peer.ComponentPeer peer)
    {
    }
}
