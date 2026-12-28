package com.horstmann.violet.teavm.swing.supplements;

import com.horstmann.violet.teavm.swing.Supplement;

@Supplement("java.nio.charset.Charset")
final class CharsetSupplement
{
    static boolean isSupported(String name)
    {
        try
        {
            return java.nio.charset.Charset.forName(name) != null;
        }
        catch (IllegalArgumentException e)
        {
            return false;
        }
    }
}
