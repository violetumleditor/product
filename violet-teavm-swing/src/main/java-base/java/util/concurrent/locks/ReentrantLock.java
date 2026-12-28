package java.util.concurrent.locks;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;


/**
 * A lock for threads which run in turn, and are never interrupted by another one but where they wait: taking it never waits, so
 * the methods using it may be called from the listeners of the browser, which can't wait.
 */
public class ReentrantLock implements Lock, java.io.Serializable
{
    public ReentrantLock()
    {
    }

    public ReentrantLock(boolean fair)
    {
        this();
    }

    @Override
    public void lock()
    {
        this.owner = Thread.currentThread();
        this.count++;
    }

    @Override
    public void lockInterruptibly()
    {
        lock();
    }

    @Override
    public boolean tryLock()
    {
        lock();
        return true;
    }

    @Override
    public boolean tryLock(long time, TimeUnit unit)
    {
        lock();
        return true;
    }

    @Override
    public void unlock()
    {
        if (this.count > 0 && --this.count == 0)
        {
            this.owner = null;
        }
    }

    @Override
    public Condition newCondition()
    {
        return new WaitingRoom();
    }

    public boolean isLocked()
    {
        return this.count > 0;
    }

    public boolean isHeldByCurrentThread()
    {
        return this.count > 0;
    }

    public int getHoldCount()
    {
        return this.count;
    }

    private Thread owner;
    private int count;

    /** Threads waiting for a signal */
    private final class WaitingRoom implements Condition
    {
        @Override
        public void await() throws InterruptedException
        {
            waitForSignal(0);
        }

        @Override
        public void awaitUninterruptibly()
        {
            waitForSignal(0);
        }

        @Override
        public long awaitNanos(long nanosTimeout)
        {
            long start = System.currentTimeMillis();
            if (nanosTimeout > 0)
            {
                waitForSignal((int) Math.max(1, Math.min(Integer.MAX_VALUE, nanosTimeout / 1000000)));
            }
            return nanosTimeout - (System.currentTimeMillis() - start) * 1000000;
        }

        @Override
        public boolean await(long time, TimeUnit unit)
        {
            return awaitNanos(unit.toNanos(time)) > 0;
        }

        @Override
        public boolean awaitUntil(Date deadline)
        {
            return awaitNanos((deadline.getTime() - System.currentTimeMillis()) * 1000000) > 0;
        }

        private void waitForSignal(int delay)
        {
            int savedCount = ReentrantLock.this.count;
            ReentrantLock.this.count = 0;
            ReentrantLock.this.owner = null;
            Waiter waiter = new Waiter(this.waiters);
            this.waiters.add(waiter);
            waiter.park(delay);
            ReentrantLock.this.count = savedCount;
            ReentrantLock.this.owner = Thread.currentThread();
        }

        @Override
        public void signal()
        {
            if (!this.waiters.isEmpty())
            {
                this.waiters.remove(0).wakeUp();
            }
        }

        @Override
        public void signalAll()
        {
            while (!this.waiters.isEmpty())
            {
                signal();
            }
        }

        private final List<Waiter> waiters = new ArrayList<Waiter>();
    }

    private static final class Waiter
    {
        Waiter(List<Waiter> waiters)
        {
            this.waiters = waiters;
        }

        void park(int delay)
        {
            if (delay > 0)
            {
                this.timer = ThreadAccess.schedule(this::giveUp, delay);
            }
            ThreadAccess.park(this.waiter);
        }

        /** The time is over */
        private void giveUp()
        {
            this.timer = -1;
            if (this.waiters.remove(this))
            {
                wakeUp();
            }
        }

        void wakeUp()
        {
            if (this.timer >= 0)
            {
                ThreadAccess.cancel(this.timer);
                this.timer = -1;
            }
            this.waiter.wakeUp();
        }

        private final List<Waiter> waiters;
        private final ThreadAccess.Waiter waiter = new ThreadAccess.Waiter();
        private int timer = -1;
    }
}
