package java.lang;

/**
 * There is one group of threads
 */
public class ThreadGroup
{
    public ThreadGroup(String name)
    {
        this(MAIN, name);
    }

    public ThreadGroup(ThreadGroup parent, String name)
    {
        this.parent = parent;
        this.name = name;
    }

    public final String getName()
    {
        return this.name;
    }

    public final ThreadGroup getParent()
    {
        return this.parent;
    }

    public boolean isDestroyed()
    {
        return false;
    }

    public static final ThreadGroup MAIN = new ThreadGroup(null, "main");

    private final ThreadGroup parent;
    private final String name;
}
