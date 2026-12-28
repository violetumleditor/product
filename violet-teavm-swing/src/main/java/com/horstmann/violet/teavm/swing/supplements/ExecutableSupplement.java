package com.horstmann.violet.teavm.swing.supplements;

import java.lang.reflect.Executable;
import java.lang.reflect.Type;

import com.horstmann.violet.teavm.swing.Supplement;

@Supplement("java.lang.reflect.Executable")
final class ExecutableSupplement
{
    /** TeaVM gives no type at all for a method without generic type: those declared are enough here */
    @Supplement.Replacing
    static Type[] getGenericParameterTypes(Executable executable)
    {
        return executable.getParameterTypes();
    }
}
