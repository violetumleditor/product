package com.horstmann.violet.teavm.swing.supplements;

import java.security.AccessControlContext;
import java.security.PrivilegedAction;
import java.security.PrivilegedActionException;
import java.security.PrivilegedExceptionAction;

import com.horstmann.violet.teavm.swing.Supplement;

@Supplement("java.security.AccessController")
@SuppressWarnings("removal")
final class AccessControllerSupplement
{
    static <T> T doPrivileged(PrivilegedAction<T> action, AccessControlContext context)
    {
        return action.run();
    }

    static <T> T doPrivileged(PrivilegedExceptionAction<T> action, AccessControlContext context) throws PrivilegedActionException
    {
        try
        {
            return action.run();
        }
        catch (RuntimeException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            throw new PrivilegedActionException(e);
        }
    }

    static AccessControlContext getContext()
    {
        return null;
    }
}
