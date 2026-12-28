package java.beans;

import java.lang.reflect.Method;

/**
 * Keeps a method
 */
final class MethodRef
{
    void set(Method newMethod)
    {
        this.method = newMethod;
    }

    boolean isSet()
    {
        return this.method != null;
    }

    Method get()
    {
        return this.method;
    }

    private Method method;
}
