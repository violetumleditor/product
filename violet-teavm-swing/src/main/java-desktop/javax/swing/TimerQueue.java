package javax.swing;

import sun.awt.canvas.Browser;

/**
 * The timers of Swing, each one a timer of the browser
 */
class TimerQueue
{
    public static TimerQueue sharedInstance()
    {
        return INSTANCE;
    }

    void startIfNeeded()
    {
    }

    void addTimer(Timer timer, long delayMillis)
    {
        if (!containsTimer(timer))
        {
            schedule(new DelayedTimer(timer), delayMillis);
        }
    }

    private void schedule(DelayedTimer delayed, long delay)
    {
        delayed.timer.delayedTimer = delayed;
        delayed.id = Browser.setTimeout(delayed::fire, (int) Math.max(0, Math.min(Integer.MAX_VALUE, delay)));
    }

    void removeTimer(Timer timer)
    {
        DelayedTimer delayed = timer.delayedTimer;
        if (delayed != null)
        {
            timer.delayedTimer = null;
            Browser.clearTimeout(delayed.id);
        }
    }

    boolean containsTimer(Timer timer)
    {
        return timer.delayedTimer != null;
    }

    static class DelayedTimer
    {
        DelayedTimer(Timer timer)
        {
            this.timer = timer;
        }

        private void fire()
        {
            if (this.timer.delayedTimer != this)
            {
                return;
            }
            this.timer.post();
            this.timer.delayedTimer = null;
            if (this.timer.isRepeats())
            {
                INSTANCE.schedule(this, this.timer.getDelay());
            }
        }

        private final Timer timer;
        private int id;
    }

    private static final TimerQueue INSTANCE = new TimerQueue();
}
