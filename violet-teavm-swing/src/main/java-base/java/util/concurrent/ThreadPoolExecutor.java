package java.util.concurrent;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

/**
 * Runs actions in a few threads, each ending once nothing is left to do
 */
public class ThreadPoolExecutor extends AbstractExecutorService
{
    public ThreadPoolExecutor(int coreSize, int maximumSize, long keepAliveTime, TimeUnit unit, BlockingQueue<Runnable> queue)
    {
        this(coreSize, maximumSize, keepAliveTime, unit, queue, Executors.defaultThreadFactory());
    }

    public ThreadPoolExecutor(int coreSize, int maximumSize, long keepAliveTime, TimeUnit unit, BlockingQueue<Runnable> queue,
            ThreadFactory factory)
    {
        this.size = Math.max(1, coreSize);
        this.factory = factory;
    }

    @Override
    public void execute(Runnable action)
    {
        if (this.isShutdown)
        {
            throw new RejectedExecutionException();
        }
        this.actions.add(action);
        if (this.threads.size() < this.size)
        {
            Thread[] thread = new Thread[1];
            thread[0] = this.factory.newThread(() -> work(thread[0]));
            this.threads.add(thread[0]);
            thread[0].start();
        }
    }

    private void work(Thread thread)
    {
        try
        {
            while (!this.actions.isEmpty())
            {
                this.actions.removeFirst().run();
            }
        }
        finally
        {
            synchronized (this)
            {
                this.threads.remove(thread);
                notifyAll();
            }
        }
    }

    @Override
    public void shutdown()
    {
        this.isShutdown = true;
    }

    @Override
    public List<Runnable> shutdownNow()
    {
        this.isShutdown = true;
        List<Runnable> result = new ArrayList<Runnable>(this.actions);
        this.actions.clear();
        for (Thread thread : new ArrayList<Thread>(this.threads))
        {
            thread.interrupt();
        }
        return result;
    }

    @Override
    public boolean isShutdown()
    {
        return this.isShutdown;
    }

    @Override
    public boolean isTerminated()
    {
        return this.isShutdown && this.threads.isEmpty();
    }

    @Override
    public boolean awaitTermination(long timeout, TimeUnit unit) throws InterruptedException
    {
        long end = System.currentTimeMillis() + unit.toMillis(timeout);
        synchronized (this)
        {
            while (!isTerminated())
            {
                long remaining = end - System.currentTimeMillis();
                if (remaining <= 0)
                {
                    return false;
                }
                wait(remaining);
            }
        }
        return true;
    }

    private final int size;
    private final ThreadFactory factory;
    private final LinkedList<Runnable> actions = new LinkedList<Runnable>();
    private final List<Thread> threads = new ArrayList<Thread>();
    private boolean isShutdown;
}
