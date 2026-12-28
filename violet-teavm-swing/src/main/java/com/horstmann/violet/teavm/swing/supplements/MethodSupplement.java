package com.horstmann.violet.teavm.swing.supplements;

import com.horstmann.violet.teavm.swing.Supplement;

@Supplement("java.lang.reflect.Method")
final class MethodSupplement
{
    static boolean isDefault(java.lang.reflect.Method method)
    {
        return method.getDeclaringClass().isInterface() && !java.lang.reflect.Modifier.isAbstract(method.getModifiers())
                && !java.lang.reflect.Modifier.isStatic(method.getModifiers());
    }
}
