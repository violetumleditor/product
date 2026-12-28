package sun.awt.canvas;

import java.awt.Component;
import java.awt.KeyboardFocusManager;
import java.awt.TextComponent;
import java.awt.Window;
import java.awt.event.FocusEvent;

import javax.swing.text.JTextComponent;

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
        if (!this.isFollowed)
        {
            this.isFollowed = true;
            KeyboardFocusManager.getCurrentKeyboardFocusManager().addPropertyChangeListener("focusOwner",
                    event -> followFocusOwner((Component) event.getNewValue()));
        }
    }

    /** The text area of the page takes the keys: on a touch screen, it shows the keyboard for a text only */
    private static void followFocusOwner(Component owner)
    {
        if (owner != null)
        {
            Browser.focusKeyboard(owner.isEnabled() && (owner instanceof JTextComponent && ((JTextComponent) owner).isEditable()
                    || owner instanceof TextComponent && ((TextComponent) owner).isEditable()));
        }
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
    private boolean isFollowed;
}
