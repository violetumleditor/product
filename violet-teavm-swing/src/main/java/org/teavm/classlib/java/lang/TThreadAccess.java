package org.teavm.classlib.java.lang;

import org.teavm.interop.Async;
import org.teavm.interop.AsyncCallback;

import com.horstmann.violet.teavm.swing.BrowserTasks;

/**
 * Makes a thread wait and go on. Named so that TeaVM puts it in the package java.lang, as it keeps
 * for itself which thread runs.
 */
public final class TThreadAccess
{
    private TThreadAccess()
    {
    }

    /** A thread waiting until it is woken up */
    public static final class Waiter
    {
        public void wakeUp()
        {
            if (this.callback == null)
            {
                this.isWokenUp = true;
                return;
            }
            AsyncCallback<Void> woken = this.callback;
            this.callback = null;
            BrowserTasks.postTask(() ->
            {
                TThread.setCurrentThread(this.thread);
                woken.complete(null);
            });
        }

        private AsyncCallback<Void> callback;
        private TThread thread;
        private boolean isWokenUp;
    }

    /** Makes the current thread wait */
    @Async
    public static native void park(Waiter waiter);

    static void park(Waiter waiter, AsyncCallback<Void> callback)
    {
        waiter.thread = TThread.currentThread();
        waiter.callback = callback;
        if (waiter.isWokenUp)
        {
            waiter.isWokenUp = false;
            waiter.wakeUp();
        }
    }

    /** Lets the browser draw, and receive the mouse and the keyboard */
    public static void giveWay()
    {
        Waiter waiter = new Waiter();
        waiter.wakeUp();
        park(waiter);
    }

    /** Runs an action after a delay in milliseconds, on no thread: it can only wake one up */
    public static int schedule(Runnable action, int delay)
    {
        return BrowserTasks.schedule(action::run, delay);
    }

    public static void cancel(int id)
    {
        BrowserTasks.cancel(id);
    }
}
