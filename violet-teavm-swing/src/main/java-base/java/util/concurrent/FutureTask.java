package java.util.concurrent;

/**
 * An action whose result is waited for
 */
public class FutureTask<V> implements RunnableFuture<V>
{
    public FutureTask(Callable<V> action)
    {
        this.action = action;
    }

    public FutureTask(Runnable action, V result)
    {
        this(() ->
        {
            action.run();
            return result;
        });
    }

    @Override
    public void run()
    {
        if (this.isDone || this.thread != null)
        {
            return;
        }
        this.thread = Thread.currentThread();
        try
        {
            set(this.action.call());
        }
        catch (Throwable e)
        {
            setException(e);
        }
        finally
        {
            this.thread = null;
        }
    }

    protected void set(V newValue)
    {
        end(newValue, null, false);
    }

    protected void setException(Throwable newError)
    {
        end(null, newError, false);
    }

    private boolean end(V newValue, Throwable newError, boolean isCancelling)
    {
        synchronized (this)
        {
            if (this.isDone)
            {
                return false;
            }
            this.value = newValue;
            this.error = newError;
            this.isCancelled = isCancelling;
            this.isDone = true;
            notifyAll();
        }
        done();
        return true;
    }

    protected void done()
    {
    }

    @Override
    public boolean cancel(boolean mayInterruptIfRunning)
    {
        Thread running = this.thread;
        if (!end(null, null, true))
        {
            return false;
        }
        if (mayInterruptIfRunning && running != null)
        {
            running.interrupt();
        }
        return true;
    }

    @Override
    public boolean isCancelled()
    {
        return this.isCancelled;
    }

    @Override
    public boolean isDone()
    {
        return this.isDone;
    }

    @Override
    public V get() throws InterruptedException, ExecutionException
    {
        synchronized (this)
        {
            while (!this.isDone)
            {
                wait();
            }
        }
        return getResult();
    }

    @Override
    public V get(long timeout, TimeUnit unit) throws InterruptedException, ExecutionException, TimeoutException
    {
        long end = System.currentTimeMillis() + unit.toMillis(timeout);
        synchronized (this)
        {
            while (!this.isDone)
            {
                long remaining = end - System.currentTimeMillis();
                if (remaining <= 0)
                {
                    throw new TimeoutException();
                }
                wait(remaining);
            }
        }
        return getResult();
    }

    private V getResult() throws ExecutionException
    {
        if (this.isCancelled)
        {
            throw new CancellationException();
        }
        if (this.error != null)
        {
            throw new ExecutionException(this.error);
        }
        return this.value;
    }

    private final Callable<V> action;
    private Thread thread;
    private V value;
    private Throwable error;
    private boolean isCancelled;
    private boolean isDone;
}
