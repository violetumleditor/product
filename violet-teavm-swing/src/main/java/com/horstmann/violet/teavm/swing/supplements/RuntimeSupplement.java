package com.horstmann.violet.teavm.swing.supplements;

import java.io.IOException;

import com.horstmann.violet.teavm.swing.Supplement;

@Supplement("java.lang.Runtime")
final class RuntimeSupplement
{
    static void addShutdownHook(Runtime runtime, Thread hook)
    {
        // A page is closed without a word
    }

    static Process exec(Runtime runtime, String[] command) throws IOException
    {
        return new ProcessBuilder(command).start();
    }
}
