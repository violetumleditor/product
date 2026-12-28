package sun.awt;

/**
 * Nothing to shut down in a page
 */
public final class AWTAutoShutdown
{
    private AWTAutoShutdown()
    {
    }

    public static AWTAutoShutdown getInstance()
    {
        return INSTANCE;
    }

    public static void notifyToolkitThreadBusy()
    {
    }

    public static void notifyToolkitThreadFree()
    {
    }

    public void notifyThreadBusy(Thread thread)
    {
    }

    public void notifyThreadFree(Thread thread)
    {
    }

    void notifyPeerMapUpdated()
    {
    }

    void registerPeer(Object target, Object peer)
    {
    }

    void unregisterPeer(Object target, Object peer)
    {
    }

    Object getPeer(Object target)
    {
        return target instanceof java.awt.Component ? AWTAccessor.getComponentAccessor().getPeer((java.awt.Component) target) : null;
    }

    private static final AWTAutoShutdown INSTANCE = new AWTAutoShutdown();
}
