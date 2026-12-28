package sun.awt;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.lang.ref.SoftReference;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * What the application shares: there is one application in a page
 */
public final class AppContext
{
    public static final Object EVENT_QUEUE_KEY = "EventQueue";
    public static final Object EVENT_QUEUE_LOCK_KEY = "EventQueue.Lock";
    public static final Object EVENT_QUEUE_COND_KEY = "EventQueue.Condition";
    public static final String DISPOSED_PROPERTY_NAME = "disposed";
    public static final String GUI_DISPOSED = "guidisposed";

    AppContext(ThreadGroup threadGroup)
    {
        this.threadGroup = threadGroup;
        Lock lock = new ReentrantLock();
        put(EVENT_QUEUE_LOCK_KEY, lock);
        Condition condition = lock.newCondition();
        put(EVENT_QUEUE_COND_KEY, condition);
    }

    public static Set<AppContext> getAppContexts()
    {
        return Collections.singleton(getAppContext());
    }

    public static AppContext getAppContext()
    {
        if (context == null)
        {
            // Known before the event queue is made, which asks for it
            context = new AppContext(Thread.currentThread().getThreadGroup());
            SunToolkit.initEQ(context);
        }
        return context;
    }

    public static boolean isMainContext(AppContext ctx)
    {
        return true;
    }

    public boolean isDisposed()
    {
        return false;
    }

    public void dispose()
    {
    }

    public Object get(Object key)
    {
        return this.table.get(key);
    }

    public Object put(Object key, Object value)
    {
        return this.table.put(key, value);
    }

    public Object remove(Object key)
    {
        return this.table.remove(key);
    }

    public ThreadGroup getThreadGroup()
    {
        return this.threadGroup;
    }

    public ClassLoader getContextClassLoader()
    {
        return ClassLoader.getSystemClassLoader();
    }

    public PropertyChangeListener[] getPropertyChangeListeners()
    {
        return this.support.getPropertyChangeListeners();
    }

    public void addPropertyChangeListener(String propertyName, PropertyChangeListener listener)
    {
        this.support.addPropertyChangeListener(propertyName, listener);
    }

    public void removePropertyChangeListener(String propertyName, PropertyChangeListener listener)
    {
        this.support.removePropertyChangeListener(propertyName, listener);
    }

    public PropertyChangeListener[] getPropertyChangeListeners(String propertyName)
    {
        return this.support.getPropertyChangeListeners(propertyName);
    }

    @SuppressWarnings("unchecked")
    public static <T> T getSoftReferenceValue(Object key, Supplier<T> supplier)
    {
        AppContext shared = getAppContext();
        SoftReference<T> reference = (SoftReference<T>) shared.get(key);
        T result = reference == null ? null : reference.get();
        if (result == null)
        {
            result = supplier.get();
            shared.put(key, new SoftReference<T>(result));
        }
        return result;
    }

    private static AppContext context;

    private final ThreadGroup threadGroup;
    private final Map<Object, Object> table = new HashMap<Object, Object>();
    private final PropertyChangeSupport support = new PropertyChangeSupport(this);
}
