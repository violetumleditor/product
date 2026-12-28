package com.horstmann.violet.teavm.swing.supplements;

import com.horstmann.violet.teavm.swing.Supplement;

@Supplement("java.lang.Thread")
final class ThreadSupplement
{
    static ThreadGroup getThreadGroup(Thread thread)
    {
        return GROUP;
    }

    static void setContextClassLoader(Thread thread, ClassLoader classLoader)
    {
    }

    static void dumpStack()
    {
    }

    private static final ThreadGroup GROUP = new ThreadGroup("main");
}
