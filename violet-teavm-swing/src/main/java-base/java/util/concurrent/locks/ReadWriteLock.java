package java.util.concurrent.locks;

/**
 * The interface of the JDK, that TeaVM doesn't have
 */
public interface ReadWriteLock
{
    Lock readLock();

    Lock writeLock();
}
