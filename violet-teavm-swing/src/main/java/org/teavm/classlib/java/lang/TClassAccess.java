package org.teavm.classlib.java.lang;

/**
 * Runs the static initializer of a class. Named so that TeaVM puts it in the package java.lang.
 */
public final class TClassAccess
{
    private TClassAccess()
    {
    }

    public static void initialize(Object cls)
    {
        ((TClass<?>) cls).initialize();
    }
}
