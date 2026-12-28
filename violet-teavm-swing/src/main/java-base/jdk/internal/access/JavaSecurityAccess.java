package jdk.internal.access;

import java.security.AccessControlContext;
import java.security.PrivilegedAction;

/**
 * Runs an action with rights: every one, in a page
 */
public interface JavaSecurityAccess
{
    <T> T doIntersectionPrivilege(PrivilegedAction<T> action, AccessControlContext stack, AccessControlContext context);

    <T> T doIntersectionPrivilege(PrivilegedAction<T> action, AccessControlContext context);
}
