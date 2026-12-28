package java.security;

/**
 * Where the classes come from: not known in a page
 */
public class ProtectionDomain
{
    public ProtectionDomain(CodeSource source, PermissionCollection permissions)
    {
    }

    public CodeSource getCodeSource()
    {
        return new CodeSource();
    }
}
