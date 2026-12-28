package com.horstmann.violet.teavm.swing.supplements;

import com.horstmann.violet.teavm.swing.Supplement;

@Supplement("java.lang.ref.Reference")
final class ReferenceSupplement
{
    @Supplement.Static
    static void reachabilityFence(Object reference)
    {
    }
}
