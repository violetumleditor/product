package java.util.concurrent;

import java.util.Collection;

/**
 * A queue threads wait for
 */
public class LinkedBlockingQueue<E> extends LinkedBlockingDeque<E>
{
    public LinkedBlockingQueue()
    {
    }

    public LinkedBlockingQueue(int capacity)
    {
        super(capacity);
    }

    public LinkedBlockingQueue(Collection<? extends E> elements)
    {
        super(elements);
    }
}
