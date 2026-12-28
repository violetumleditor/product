package java.util.concurrent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedList;

/**
 * Threads run in turn: a plain list, that may be changed while it is read
 */
public class ConcurrentLinkedQueue<E> extends LinkedList<E> implements java.util.Queue<E>
{
    public ConcurrentLinkedQueue()
    {
    }

    public ConcurrentLinkedQueue(Collection<? extends E> elements)
    {
        super(elements);
    }

    @Override
    public Iterator<E> iterator()
    {
        Iterator<E> snapshot = new ArrayList<E>(this).iterator();
        return new Iterator<E>()
        {
            @Override
            public boolean hasNext()
            {
                return snapshot.hasNext();
            }

            @Override
            public E next()
            {
                this.last = snapshot.next();
                return this.last;
            }

            @Override
            public void remove()
            {
                ConcurrentLinkedQueue.this.remove(this.last);
            }

            private E last;
        };
    }
}
