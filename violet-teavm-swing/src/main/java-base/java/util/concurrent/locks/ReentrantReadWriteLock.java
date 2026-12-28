package java.util.concurrent.locks;

/**
 * See {@link ReentrantLock}: nothing ever waits for this lock
 */
public class ReentrantReadWriteLock implements ReadWriteLock, java.io.Serializable
{
    public ReentrantReadWriteLock()
    {
    }

    public ReentrantReadWriteLock(boolean fair)
    {
        this();
    }

    @Override
    public ReadLock readLock()
    {
        return this.readLock;
    }

    @Override
    public WriteLock writeLock()
    {
        return this.writeLock;
    }

    public static class ReadLock extends ReentrantLock
    {
    }

    public static class WriteLock extends ReentrantLock
    {
    }

    private final ReadLock readLock = new ReadLock();
    private final WriteLock writeLock = new WriteLock();
}
