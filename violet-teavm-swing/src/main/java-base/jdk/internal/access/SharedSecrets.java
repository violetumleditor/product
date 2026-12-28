package jdk.internal.access;

import java.security.AccessControlContext;
import java.security.PrivilegedAction;

/**
 * What AWT and Swing ask to the internals of the JDK
 */
public class SharedSecrets
{
    public static JavaSecurityAccess getJavaSecurityAccess()
    {
        return SECURITY;
    }

    public static JavaAWTFontAccess getJavaAWTFontAccess()
    {
        return fontAccess;
    }

    public static void setJavaAWTFontAccess(JavaAWTFontAccess access)
    {
        fontAccess = access;
    }

    public static void setJavaBeansAccess(JavaBeansAccess access)
    {
    }

    private static final class DirectAccess implements JavaSecurityAccess
    {
        @Override
        public <T> T doIntersectionPrivilege(PrivilegedAction<T> action, AccessControlContext stack, AccessControlContext context)
        {
            return action.run();
        }

        @Override
        public <T> T doIntersectionPrivilege(PrivilegedAction<T> action, AccessControlContext context)
        {
            return action.run();
        }
    }

    private static final JavaSecurityAccess SECURITY = new DirectAccess();
    private static JavaAWTFontAccess fontAccess;
}
