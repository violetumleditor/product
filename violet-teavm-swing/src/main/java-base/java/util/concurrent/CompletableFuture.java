package java.util.concurrent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * A result given later, with the most usual methods
 */
public class CompletableFuture<T> implements Future<T>
{
    public static CompletableFuture<Void> runAsync(Runnable action)
    {
        return supplyAsync(() ->
        {
            action.run();
            return null;
        });
    }

    public static <U> CompletableFuture<U> supplyAsync(Supplier<U> supplier)
    {
        return supplyAsync(supplier, action -> new Thread(action, "Asynchronous action").start());
    }

    public static CompletableFuture<Void> runAsync(Runnable action, Executor executor)
    {
        return supplyAsync(() ->
        {
            action.run();
            return null;
        }, executor);
    }

    public static <U> CompletableFuture<U> supplyAsync(Supplier<U> supplier, Executor executor)
    {
        CompletableFuture<U> result = new CompletableFuture<U>();
        executor.execute(() ->
        {
            try
            {
                result.complete(supplier.get());
            }
            catch (Throwable e)
            {
                result.completeExceptionally(e);
            }
        });
        return result;
    }

    public static <U> CompletableFuture<U> completedFuture(U value)
    {
        CompletableFuture<U> result = new CompletableFuture<U>();
        result.complete(value);
        return result;
    }

    public boolean complete(T newValue)
    {
        return end(newValue, null);
    }

    public boolean completeExceptionally(Throwable newError)
    {
        return end(null, newError);
    }

    private boolean end(T newValue, Throwable newError)
    {
        List<BiConsumer<? super T, ? super Throwable>> toTell;
        synchronized (this)
        {
            if (this.isDone)
            {
                return false;
            }
            this.value = newValue;
            this.error = newError;
            this.isDone = true;
            toTell = new ArrayList<BiConsumer<? super T, ? super Throwable>>(this.listeners);
            this.listeners.clear();
            notifyAll();
        }
        for (BiConsumer<? super T, ? super Throwable> listener : toTell)
        {
            listener.accept(newValue, newError);
        }
        return true;
    }

    public CompletableFuture<T> whenComplete(BiConsumer<? super T, ? super Throwable> action)
    {
        CompletableFuture<T> result = new CompletableFuture<T>();
        BiConsumer<T, Throwable> listener = (newValue, newError) ->
        {
            try
            {
                action.accept(newValue, newError);
                result.end(newValue, newError);
            }
            catch (Throwable e)
            {
                result.completeExceptionally(newError == null ? e : newError);
            }
        };
        if (this.isDone)
        {
            listener.accept(this.value, this.error);
        }
        else
        {
            this.listeners.add(listener);
        }
        return result;
    }

    public <U> CompletableFuture<U> thenApply(Function<? super T, ? extends U> function)
    {
        CompletableFuture<U> result = new CompletableFuture<U>();
        whenComplete((newValue, newError) ->
        {
            if (newError != null)
            {
                result.completeExceptionally(newError);
                return;
            }
            try
            {
                result.complete(function.apply(newValue));
            }
            catch (Throwable e)
            {
                result.completeExceptionally(e);
            }
        });
        return result;
    }

    public CompletableFuture<Void> thenAccept(Consumer<? super T> action)
    {
        return thenApply(newValue ->
        {
            action.accept(newValue);
            return null;
        });
    }

    public CompletableFuture<Void> thenRun(Runnable action)
    {
        return thenAccept(newValue -> action.run());
    }

    public T join()
    {
        try
        {
            return get();
        }
        catch (ExecutionException e)
        {
            throw new CompletionException(e.getCause());
        }
        catch (InterruptedException e)
        {
            throw new CompletionException(e);
        }
    }

    @Override
    public synchronized T get() throws InterruptedException, ExecutionException
    {
        while (!this.isDone)
        {
            wait();
        }
        return getResult();
    }

    @Override
    public synchronized T get(long timeout, TimeUnit unit) throws InterruptedException, ExecutionException, TimeoutException
    {
        long end = System.currentTimeMillis() + unit.toMillis(timeout);
        while (!this.isDone)
        {
            long remaining = end - System.currentTimeMillis();
            if (remaining <= 0)
            {
                throw new TimeoutException();
            }
            wait(remaining);
        }
        return getResult();
    }

    private T getResult() throws ExecutionException
    {
        if (this.error instanceof CancellationException)
        {
            throw (CancellationException) this.error;
        }
        if (this.error != null)
        {
            throw new ExecutionException(this.error);
        }
        return this.value;
    }

    @Override
    public boolean cancel(boolean mayInterruptIfRunning)
    {
        return end(null, new CancellationException());
    }

    @Override
    public boolean isCancelled()
    {
        return this.error instanceof CancellationException;
    }

    @Override
    public boolean isDone()
    {
        return this.isDone;
    }

    private final List<BiConsumer<? super T, ? super Throwable>> listeners = new ArrayList<BiConsumer<? super T, ? super Throwable>>();
    private T value;
    private Throwable error;
    private boolean isDone;
}
