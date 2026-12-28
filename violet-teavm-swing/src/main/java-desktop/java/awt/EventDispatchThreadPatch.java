package java.awt;



import sun.awt.canvas.Browser;
import sun.awt.canvas.Patch;

@Patch("java.awt.EventDispatchThread")
final class EventDispatchThreadPatch
{
    /** As in the JDK, but the browser gets its turn now and then */
    static void pumpOneEventForFilters(EventDispatchThread thread, int id)
    {
        long now = System.currentTimeMillis();
        if (now - lastPause > LONGEST_RUN)
        {
            ThreadAccess.giveWay();
            lastPause = System.currentTimeMillis();
        }
        try
        {
            EventQueue queue;
            AWTEvent event;
            while (true)
            {
                queue = thread.getEventQueue();
                event = id == -1 ? queue.getNextEvent() : queue.getNextEvent(id);
                if (thread.filterAndCheckEvent(event))
                {
                    break;
                }
                event.consume();
            }
            queue.dispatchEvent(event);
        }
        catch (InterruptedException e)
        {
            thread.doDispatch = false;
        }
        catch (Throwable e)
        {
            Thread.UncaughtExceptionHandler handler = Thread.getDefaultUncaughtExceptionHandler();
            if (handler == null)
            {
                Browser.reportError(e.toString());
                e.printStackTrace();
            }
            else
            {
                handler.uncaughtException(thread, e);
            }
        }
    }

    /** Milliseconds: about a frame of the screen */
    private static final int LONGEST_RUN = 12;
    private static long lastPause;
}
