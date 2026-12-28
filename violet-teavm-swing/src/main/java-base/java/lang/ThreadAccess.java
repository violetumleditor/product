package java.lang;

/**
 * Makes a thread wait and go on. Only for the compiler: TeaVM takes org.teavm.classlib.java.lang.TThreadAccess.
 */
public final class ThreadAccess
{
    private ThreadAccess()
    {
    }

    /** A thread waiting until it is woken up */
    public static final class Waiter
    {
        public native void wakeUp();
    }

    public static native void park(Waiter waiter);

    public static native void giveWay();

    public static native int schedule(Runnable action, int delay);

    public static native void cancel(int id);
}
