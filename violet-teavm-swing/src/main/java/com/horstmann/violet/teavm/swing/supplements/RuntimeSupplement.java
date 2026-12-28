package com.horstmann.violet.teavm.swing.supplements;

import com.horstmann.violet.teavm.swing.Supplement;

@Supplement("java.lang.Runtime")
final class RuntimeSupplement
{
    static void addShutdownHook(Runtime runtime, Thread hook)
    {
        // A page is closed without a word
    }
}
