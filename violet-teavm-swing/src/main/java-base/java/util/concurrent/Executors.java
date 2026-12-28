package java.util.concurrent;

/**
 * Makes the executors
 */
public final class Executors
{
    private Executors()
    {
    }

    public static ExecutorService newSingleThreadExecutor()
    {
        return newFixedThreadPool(1);
    }

    public static ExecutorService newSingleThreadExecutor(ThreadFactory factory)
    {
        return newFixedThreadPool(1, factory);
    }

    public static ExecutorService newFixedThreadPool(int size)
    {
        return newFixedThreadPool(size, defaultThreadFactory());
    }

    public static ExecutorService newFixedThreadPool(int size, ThreadFactory factory)
    {
        return new ThreadPoolExecutor(size, size, 0, TimeUnit.MILLISECONDS, null, factory);
    }

    public static ExecutorService newCachedThreadPool()
    {
        return newFixedThreadPool(8);
    }

    public static ThreadFactory defaultThreadFactory()
    {
        return action -> new Thread(action);
    }

    public static <T> Callable<T> callable(Runnable action, T result)
    {
        return () ->
        {
            action.run();
            return result;
        };
    }
}
