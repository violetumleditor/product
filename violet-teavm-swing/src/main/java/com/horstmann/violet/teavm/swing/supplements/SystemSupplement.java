package com.horstmann.violet.teavm.swing.supplements;

import com.horstmann.violet.teavm.swing.Supplement;

@Supplement("java.lang.System")
final class SystemSupplement
{
    static void loadLibrary(String name)
    {
        // Its native methods are written here
    }
}
