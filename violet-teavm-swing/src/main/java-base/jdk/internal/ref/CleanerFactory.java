package jdk.internal.ref;

import java.lang.ref.Cleaner;

/**
 * What is done once an object is forgotten
 */
public final class CleanerFactory
{
    private CleanerFactory()
    {
    }

    public static Cleaner cleaner()
    {
        return CLEANER;
    }

    private static final Cleaner CLEANER = Cleaner.create();
}
