package sun.awt.canvas.patch;

import java.awt.AWTEvent;
import java.awt.EventQueue;

import sun.awt.canvas.Patch;

@Patch("java.awt.EventQueue")
final class EventQueuePatch
{
    static void dispatchEvent(EventQueue queue, AWTEvent event)
    {
        queue.dispatchEventImpl(event, event.getSource());
    }
}
