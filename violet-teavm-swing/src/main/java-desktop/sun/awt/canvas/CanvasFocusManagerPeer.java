package sun.awt.canvas;

import java.awt.Component;
import java.awt.Window;
import java.awt.event.FocusEvent;

import sun.awt.KeyboardFocusManagerPeerImpl;

/**
 * Remembers which window and component the keyboard goes to
 */
final class CanvasFocusManagerPeer extends KeyboardFocusManagerPeerImpl
{
    static CanvasFocusManagerPeer getInstance()
    {
        return INSTANCE;
    }

    @Override
    public void setCurrentFocusedWindow(Window win)
    {
        this.focusedWindow = win;
    }

    @Override
    public Window getCurrentFocusedWindow()
    {
        return this.focusedWindow;
    }

    @Override
    public void setCurrentFocusOwner(Component comp)
    {
        this.focusOwner = comp;
    }

    @Override
    public Component getCurrentFocusOwner()
    {
        return this.focusOwner;
    }

    static boolean deliverFocus(Component lightweightChild, Component target, boolean temporary, boolean focusedWindowChangeAllowed,
            long time, FocusEvent.Cause cause)
    {
        return KeyboardFocusManagerPeerImpl.deliverFocus(lightweightChild, target, temporary, focusedWindowChangeAllowed, time, cause,
                INSTANCE.getCurrentFocusOwner());
    }

    private static final CanvasFocusManagerPeer INSTANCE = new CanvasFocusManagerPeer();

    private Window focusedWindow;
    private Component focusOwner;
}
