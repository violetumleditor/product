package java.io;

/**
 * Tells how a class is serialized, which is not done in a page
 */
public class ObjectStreamField
{
    public ObjectStreamField(String name, Class<?> type)
    {
        this(name, type, false);
    }

    public ObjectStreamField(String name, Class<?> type, boolean unshared)
    {
        this.name = name;
        this.type = type;
    }

    public String getName()
    {
        return this.name;
    }

    public Class<?> getType()
    {
        return this.type;
    }

    private final String name;
    private final Class<?> type;
}
