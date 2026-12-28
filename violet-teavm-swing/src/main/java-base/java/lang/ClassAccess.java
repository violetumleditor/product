package java.lang;

/**
 * Runs the static initializer of a class. Only for the compiler: TeaVM takes org.teavm.classlib.java.lang.TClassAccess.
 */
public final class ClassAccess
{
    private ClassAccess()
    {
    }

    public static native void initialize(Object cls);
}
