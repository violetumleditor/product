package sun.awt.canvas;

import java.awt.AWTEvent;
import java.awt.BufferCapabilities;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.GraphicsConfiguration;
import java.awt.Image;
import java.awt.Insets;
import java.awt.MenuBar;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Transparency;
import java.awt.Window;
import java.awt.event.ComponentEvent;
import java.awt.event.FocusEvent;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.event.PaintEvent;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.awt.image.ColorModel;
import java.awt.image.VolatileImage;
import java.awt.peer.ComponentPeer;
import java.awt.peer.ContainerPeer;
import java.awt.peer.DialogPeer;
import java.awt.peer.FramePeer;
import java.util.ArrayList;
import java.util.List;

import org.teavm.jso.JSObject;

import sun.awt.AWTAccessor;
import sun.awt.PaintEventDispatcher;
import sun.awt.RepaintArea;
import sun.awt.UngrabEvent;
import sun.java2d.pipe.Region;

/**
 * A window: a canvas of the page, below a title bar made by the browser when it is decorated
 */
final class CanvasWindowPeer implements FramePeer, DialogPeer
{
    CanvasWindowPeer(Window target, boolean isDecorated)
    {
        this.target = target;
        this.top = isDecorated ? TITLE_BAR_HEIGHT : 0;
        boolean isResizable = target instanceof Frame && ((Frame) target).isResizable()
                || target instanceof Dialog && ((Dialog) target).isResizable();
        this.element = Browser.createWindow(isDecorated, isResizable);
        this.surface = new CanvasSurface(Browser.getCanvas(this.element));
        Browser.listenToPointer(this.element, this::onPointer, this::onWheel);
        if (isDecorated)
        {
            Browser.listenToDecorations(this.element, this::onMoved, this::onClosed);
        }
        if (target instanceof Frame)
        {
            setTitle(((Frame) target).getTitle());
            this.state = ((Frame) target).getExtendedState();
        }
        else if (target instanceof Dialog)
        {
            setTitle(((Dialog) target).getTitle());
        }
        setOpacity(target.getOpacity());
        this.bounds = target.getBounds();
        if (isMaximized())
        {
            this.normalBounds = this.bounds;
            changeBounds(getMaximizedBounds());
        }
        else
        {
            applyBounds();
        }
        AWTAccessor.getComponentAccessor().setGraphicsConfiguration(target, CanvasGraphicsEnvironment.getConfiguration());
        WINDOWS.add(this);
    }

    static CanvasWindowPeer of(Window window)
    {
        ComponentPeer peer = window == null ? null : AWTAccessor.getComponentAccessor().getPeer(window);
        return peer instanceof CanvasWindowPeer ? (CanvasWindowPeer) peer : null;
    }

    // Place of the window

    private boolean isMaximized()
    {
        return (this.state & Frame.MAXIMIZED_BOTH) != 0;
    }

    private Rectangle getMaximizedBounds()
    {
        Rectangle screen = new Rectangle(0, 0, CanvasToolkit.getScreenWidth(), CanvasToolkit.getScreenHeight());
        return this.maximizedBounds == null ? screen : screen.intersection(this.maximizedBounds);
    }

    /** Gives the canvas its size, its content staying where it was */
    private void applyBounds()
    {
        int width = Math.max(1, this.bounds.width);
        int height = Math.max(1, this.bounds.height);
        double scale = CanvasToolkit.getScale();
        this.surface.resize((int) Math.round(width * scale), (int) Math.round(Math.max(1, height - this.top) * scale));
        this.scaleX = (double) this.surface.width / width;
        this.scaleY = (double) this.surface.height / Math.max(1, height - this.top);
        Browser.setWindowBounds(this.element, this.bounds.x, this.bounds.y, width, height, this.top);
    }

    @Override
    public void setBounds(int x, int y, int width, int height, int op)
    {
        Rectangle wanted = new Rectangle(x, y, width, height);
        if (op == SET_LOCATION)
        {
            wanted.setSize(this.bounds.width, this.bounds.height);
        }
        else if (op == SET_SIZE)
        {
            wanted.setLocation(this.bounds.x, this.bounds.y);
        }
        else if (op == SET_CLIENT_SIZE)
        {
            wanted.setBounds(this.bounds.x, this.bounds.y, width, height + this.top);
        }
        if (isMaximized() && this.target.isVisible() && !isFullScreen())
        {
            this.normalBounds = wanted;
            return;
        }
        boolean isMoved = !wanted.getLocation().equals(this.bounds.getLocation());
        boolean isResized = !wanted.getSize().equals(this.bounds.getSize());
        this.bounds = wanted;
        if (isMoved || isResized)
        {
            applyBounds();
            tellBounds(isMoved, isResized);
        }
    }

    private boolean isFullScreen()
    {
        return CanvasGraphicsEnvironment.getConfiguration().getDevice().getFullScreenWindow() == this.target;
    }

    /** Bounds decided by the user or the page */
    private void changeBounds(Rectangle newBounds)
    {
        boolean isMoved = !newBounds.getLocation().equals(this.bounds.getLocation());
        boolean isResized = !newBounds.getSize().equals(this.bounds.getSize());
        if (!isMoved && !isResized)
        {
            applyBounds();
            return;
        }
        this.bounds = new Rectangle(newBounds);
        AWTAccessor.ComponentAccessor accessor = AWTAccessor.getComponentAccessor();
        accessor.setLocation(this.target, newBounds.x, newBounds.y);
        accessor.setSize(this.target, newBounds.width, newBounds.height);
        applyBounds();
        tellBounds(isMoved, isResized);
    }

    private void tellBounds(boolean isMoved, boolean isResized)
    {
        if (isResized)
        {
            CanvasToolkit.postComponentEvent(this.target, ComponentEvent.COMPONENT_RESIZED);
            postPaint();
        }
        if (isMoved)
        {
            CanvasToolkit.postComponentEvent(this.target, ComponentEvent.COMPONENT_MOVED);
        }
    }

    static void onScreenResized()
    {
        double scale = CanvasToolkit.getScale();
        boolean isScaleChanged = scale != lastScale;
        lastScale = scale;
        for (CanvasWindowPeer peer : new ArrayList<CanvasWindowPeer>(WINDOWS))
        {
            if (peer.isMaximized() || peer.isFullScreen())
            {
                peer.changeBounds(peer.getMaximizedBounds());
            }
            if (isScaleChanged)
            {
                peer.applyBounds();
                peer.postPaint();
            }
        }
    }

    private void onMoved(int x, int y)
    {
        endGrab(null);
        if (!isBlocked())
        {
            changeBounds(new Rectangle(x, y, this.bounds.width, this.bounds.height));
            focusByUser();
        }
    }

    private void onClosed()
    {
        if (!isBlocked())
        {
            CanvasToolkit.post(new WindowEvent(this.target, WindowEvent.WINDOW_CLOSING));
        }
    }

    @Override
    public Point getLocationOnScreen()
    {
        return this.bounds.getLocation();
    }

    @Override
    public Insets getInsets()
    {
        return new Insets(this.top, 0, 0, 0);
    }

    // Order of the windows

    private boolean isAbove()
    {
        return this.target.getType() == Window.Type.POPUP || this.target.isAlwaysOnTop();
    }

    @Override
    public void toFront()
    {
        raise(this, new ArrayList<CanvasWindowPeer>());
        arrange();
        if (this.target.isVisible() && this.target.isAutoRequestFocus())
        {
            requestWindowFocus();
        }
    }

    /** Puts a window over the others, those it owns over it */
    private static void raise(CanvasWindowPeer peer, List<CanvasWindowPeer> done)
    {
        if (done.contains(peer))
        {
            return;
        }
        done.add(peer);
        if (WINDOWS.remove(peer))
        {
            WINDOWS.add(peer);
        }
        for (CanvasWindowPeer other : new ArrayList<CanvasWindowPeer>(WINDOWS))
        {
            if (other.target.getOwner() == peer.target)
            {
                raise(other, done);
            }
        }
    }

    private static void arrange()
    {
        int layer = 1;
        for (CanvasWindowPeer peer : WINDOWS)
        {
            peer.setLayer(layer++ + (peer.isAbove() ? 10000 : 0));
        }
    }

    private void setLayer(int newLayer)
    {
        if (newLayer != this.layer)
        {
            this.layer = newLayer;
            Browser.setWindowLayer(this.element, newLayer);
        }
    }

    @Override
    public void toBack()
    {
        if (WINDOWS.remove(this))
        {
            WINDOWS.add(0, this);
            arrange();
        }
    }

    @Override
    public void updateAlwaysOnTopState()
    {
        arrange();
    }

    @Override
    public void setVisible(boolean v)
    {
        if (v == this.isShown)
        {
            if (v)
            {
                toFront();
            }
            return;
        }
        this.isShown = v;
        Browser.setWindowVisible(this.element, v);
        if (v)
        {
            raise(this, new ArrayList<CanvasWindowPeer>());
            arrange();
            postPaint();
            if (this.target.isAutoRequestFocus())
            {
                requestWindowFocus();
            }
        }
        else
        {
            if (mousePeer == this)
            {
                mousePeer = null;
            }
            giveFocusBack();
        }
    }

    @Override
    public void dispose()
    {
        if (this.isShown)
        {
            setVisible(false);
        }
        WINDOWS.remove(this);
        if (grabbed == this.target)
        {
            grabbed = null;
        }
        Browser.removeWindow(this.element);
        // Its memory, at once
        this.surface.resize(1, 1);
    }

    // Focus

    private boolean isFocusableByUser()
    {
        return this.isShown && this.target.isFocusableWindow() && !isBlocked();
    }

    /** @return true if the window has the focus or will get it */
    private boolean requestWindowFocus()
    {
        if (!isFocusableByUser())
        {
            return false;
        }
        CanvasFocusManagerPeer manager = CanvasFocusManagerPeer.getInstance();
        if (manager.getCurrentFocusedWindow() != this.target)
        {
            manager.setCurrentFocusedWindow(this.target);
            WindowEvent event = new WindowEvent(this.target, WindowEvent.WINDOW_GAINED_FOCUS);
            CanvasToolkit.post(event);
        }
        return true;
    }

    private void focusByUser()
    {
        raise(this, new ArrayList<CanvasWindowPeer>());
        arrange();
        requestWindowFocus();
    }

    /** When this window goes: to its owner, else to the window seen the most */
    private void giveFocusBack()
    {
        CanvasFocusManagerPeer manager = CanvasFocusManagerPeer.getInstance();
        if (manager.getCurrentFocusedWindow() != this.target)
        {
            return;
        }
        for (Window owner = this.target.getOwner(); owner != null; owner = owner.getOwner())
        {
            CanvasWindowPeer peer = of(owner);
            if (peer != null && peer.requestWindowFocus())
            {
                return;
            }
        }
        for (int i = WINDOWS.size() - 1; i >= 0; i--)
        {
            CanvasWindowPeer peer = WINDOWS.get(i);
            if (peer != this && peer.requestWindowFocus())
            {
                return;
            }
        }
        manager.setCurrentFocusedWindow(null);
        manager.setCurrentFocusOwner(null);
        CanvasToolkit.post(new WindowEvent(this.target, WindowEvent.WINDOW_LOST_FOCUS, null));
    }

    @Override
    public boolean requestFocus(Component lightweightChild, boolean temporary, boolean focusedWindowChangeAllowed, long time,
            FocusEvent.Cause cause)
    {
        if (CanvasFocusManagerPeer.processSynchronousLightweightTransfer(this.target, lightweightChild, temporary,
                focusedWindowChangeAllowed, time))
        {
            return true;
        }
        int result = CanvasFocusManagerPeer.shouldNativelyFocusHeavyweight(this.target, lightweightChild, temporary,
                focusedWindowChangeAllowed, time, cause);
        if (result == CanvasFocusManagerPeer.SNFH_SUCCESS_HANDLED)
        {
            return true;
        }
        if (result == CanvasFocusManagerPeer.SNFH_FAILURE)
        {
            return false;
        }
        if (requestWindowFocus() && this.target.isFocused())
        {
            return CanvasFocusManagerPeer.deliverFocus(lightweightChild, this.target, temporary, focusedWindowChangeAllowed, time, cause);
        }
        CanvasFocusManagerPeer.removeLastFocusRequest(this.target);
        return false;
    }

    @Override
    public boolean isFocusable()
    {
        return false;
    }

    @Override
    public void updateFocusableWindowState()
    {
    }

    // Windows blocked by a dialog

    @Override
    public void setModalBlocked(Dialog newBlocker, boolean isBlocked)
    {
        this.blocker = isBlocked ? newBlocker : null;
    }

    @Override
    public void blockWindows(List<Window> windows)
    {
        for (Window window : windows)
        {
            CanvasWindowPeer peer = of(window);
            if (peer != null)
            {
                peer.setModalBlocked((Dialog) this.target, true);
            }
        }
    }

    private boolean isBlocked()
    {
        return this.blocker != null;
    }

    // Popups close when the user presses elsewhere

    static void grab(Window window)
    {
        if (grabbed != null && grabbed != window)
        {
            endGrab(null);
        }
        grabbed = window;
    }

    static void ungrab(Window window)
    {
        if (grabbed == window)
        {
            grabbed = null;
        }
    }

    /** @param pressed window pressed, null for a part of the page which is not one */
    private static void endGrab(Window pressed)
    {
        if (grabbed == null)
        {
            return;
        }
        for (Window window = pressed; window != null; window = window.getOwner())
        {
            if (window == grabbed)
            {
                return;
            }
        }
        Window former = grabbed;
        grabbed = null;
        CanvasToolkit.post(new UngrabEvent(former));
    }

    // Mouse

    static Point getMouseLocation()
    {
        return new Point(mouseX, mouseY);
    }

    static boolean isUnderMouse(Window window)
    {
        return mousePeer != null && mousePeer.target == window;
    }

    private void onPointer(int type, double x, double y, int button, int modifiers, boolean isTouch)
    {
        int px = (int) Math.floor(x);
        int py = (int) Math.floor(y);
        mouseX = this.bounds.x + px;
        mouseY = this.bounds.y + py;
        mousePeer = type == 4 ? null : this;
        if (isBlocked())
        {
            if (type == 0)
            {
                showBlocker();
            }
            return;
        }
        long when = System.currentTimeMillis();
        boolean isDown = (modifiers & BUTTONS) != 0;
        switch (type)
        {
        case 0:
            endGrab(this.target);
            if (!this.isTopmost())
            {
                raise(this, new ArrayList<CanvasWindowPeer>());
                arrange();
            }
            requestWindowFocus();
            int tolerance = isTouch ? TOUCH_TOLERANCE : CLICK_TOLERANCE;
            boolean isAgain = button == lastButton && when - lastPressTime < CanvasToolkit.MULTI_CLICK_INTERVAL
                    && Math.abs(mouseX - pressX) <= tolerance && Math.abs(mouseY - pressY) <= tolerance;
            clickCount = isAgain ? clickCount + 1 : 1;
            lastButton = button;
            lastPressTime = when;
            pressX = mouseX;
            pressY = mouseY;
            isClick = true;
            clickTolerance = tolerance;
            postMouse(MouseEvent.MOUSE_PRESSED, when, modifiers, px, py, clickCount, button == 3, button);
            break;
        case 1:
            postMouse(MouseEvent.MOUSE_RELEASED, when, modifiers, px, py, clickCount, false, button);
            if (isClick)
            {
                postMouse(MouseEvent.MOUSE_CLICKED, when, modifiers, px, py, clickCount, false, button);
            }
            break;
        case 2:
            if (isDown)
            {
                if (isClick && Math.abs(mouseX - pressX) <= clickTolerance && Math.abs(mouseY - pressY) <= clickTolerance && isTouch)
                {
                    // A finger always moves a little
                    break;
                }
                if (Math.abs(mouseX - pressX) > clickTolerance || Math.abs(mouseY - pressY) > clickTolerance)
                {
                    isClick = false;
                }
            }
            postMouse(isDown ? MouseEvent.MOUSE_DRAGGED : MouseEvent.MOUSE_MOVED, when, modifiers, px, py, isDown ? clickCount : 0, false,
                    0);
            break;
        case 3:
            postMouse(MouseEvent.MOUSE_ENTERED, when, modifiers, px, py, 0, false, 0);
            break;
        default:
            postMouse(MouseEvent.MOUSE_EXITED, when, modifiers, px, py, 0, false, 0);
        }
    }

    private boolean isTopmost()
    {
        return WINDOWS.get(WINDOWS.size() - 1) == this;
    }

    private void showBlocker()
    {
        CanvasWindowPeer peer = of(this.blocker);
        while (peer != null && peer.isBlocked())
        {
            peer = of(peer.blocker);
        }
        if (peer != null)
        {
            peer.focusByUser();
        }
    }

    private void postMouse(int id, long when, int modifiers, int x, int y, int clicks, boolean isPopupTrigger, int button)
    {
        CanvasToolkit.post(new MouseEvent(this.target, id, when, modifiers, x, y, this.bounds.x + x, this.bounds.y + y, clicks,
                isPopupTrigger, button));
    }

    private void onWheel(double x, double y, double rotation, int modifiers)
    {
        if (isBlocked())
        {
            return;
        }
        int px = (int) Math.floor(x);
        int py = (int) Math.floor(y);
        // Whole steps are told as they come, a fine wheel adds up to them
        this.wheelRest += rotation;
        int steps = (int) this.wheelRest;
        this.wheelRest -= steps;
        CanvasToolkit.post(new MouseWheelEvent(this.target, MouseEvent.MOUSE_WHEEL, System.currentTimeMillis(), modifiers, px, py,
                this.bounds.x + px, this.bounds.y + py, 0, false, MouseWheelEvent.WHEEL_UNIT_SCROLL, 3, steps, rotation));
    }

    @Override
    public void updateCursorImmediately()
    {
        if (mousePeer == this)
        {
            updateCursor(mouseX - this.bounds.x, mouseY - this.bounds.y);
        }
    }

    private void updateCursor(int x, int y)
    {
        Component component = this.target.findComponentAt(x, y);
        Cursor cursor = AWTAccessor.getComponentAccessor().getCursor(component == null ? this.target : component);
        if (cursor != this.shownCursor)
        {
            this.shownCursor = cursor;
            Browser.setCursor(this.element, CanvasCursor.toCss(cursor));
        }
    }

    // Drawing

    private void postPaint()
    {
        if (this.isShown)
        {
            PaintEvent event = PaintEventDispatcher.getPaintEventDispatcher().createPaintEvent(this.target, 0, this.top, this.bounds.width,
                    this.bounds.height - this.top);
            if (event != null)
            {
                CanvasToolkit.post(event);
            }
        }
    }

    @Override
    public void handleEvent(AWTEvent e)
    {
        switch (e.getID())
        {
        case PaintEvent.PAINT:
        case PaintEvent.UPDATE:
            this.paintArea.paint(this.target, false);
            break;
        case MouseEvent.MOUSE_MOVED:
        case MouseEvent.MOUSE_ENTERED:
        case MouseEvent.MOUSE_RELEASED:
        case MouseEvent.MOUSE_DRAGGED:
        case MouseEvent.MOUSE_PRESSED:
            updateCursorImmediately();
            break;
        default:
        }
    }

    @Override
    public void coalescePaintEvent(PaintEvent e)
    {
        this.paintArea.add(e.getUpdateRect(), e.getID());
    }

    @Override
    public void paint(Graphics g)
    {
        this.target.paint(g);
    }

    @Override
    public void print(Graphics g)
    {
        this.target.print(g);
    }

    @Override
    public Graphics getGraphics()
    {
        CanvasGraphics2D result = new CanvasGraphics2D(this.surface, this.scaleX, this.scaleY, this.target.getForeground(),
                this.target.getBackground(), this.target.getFont());
        if (this.top > 0)
        {
            result.translate(0, -this.top);
        }
        return result;
    }

    @Override
    public FontMetrics getFontMetrics(Font font)
    {
        return CanvasToolkit.getMetrics(font);
    }

    @Override
    public ColorModel getColorModel()
    {
        return getGraphicsConfiguration().getColorModel();
    }

    @Override
    public GraphicsConfiguration getGraphicsConfiguration()
    {
        return CanvasGraphicsEnvironment.getConfiguration();
    }

    @Override
    public Image createImage(int width, int height)
    {
        return new BufferedImage(Math.max(1, width), Math.max(1, height), BufferedImage.TYPE_INT_RGB);
    }

    @Override
    public VolatileImage createVolatileImage(int width, int height)
    {
        return new CanvasVolatileImage(width, height, Transparency.OPAQUE);
    }

    // The frame

    @Override
    public void setTitle(String title)
    {
        Browser.setTitle(this.element, title == null ? "" : title);
    }

    @Override
    public void setState(int newState)
    {
        int former = this.state;
        if (former == newState)
        {
            return;
        }
        boolean wasMaximized = isMaximized();
        this.state = newState;
        if (isMaximized() && !wasMaximized)
        {
            this.normalBounds = new Rectangle(this.bounds);
            changeBounds(getMaximizedBounds());
        }
        else if (!isMaximized() && wasMaximized && this.normalBounds != null)
        {
            changeBounds(this.normalBounds);
        }
        CanvasToolkit.post(new WindowEvent(this.target, WindowEvent.WINDOW_STATE_CHANGED, former, newState));
    }

    @Override
    public int getState()
    {
        return this.state;
    }

    @Override
    public void setMaximizedBounds(Rectangle newBounds)
    {
        this.maximizedBounds = newBounds;
        if (isMaximized())
        {
            changeBounds(getMaximizedBounds());
        }
    }

    @Override
    public void setBoundsPrivate(int x, int y, int width, int height)
    {
        setBounds(x, y, width, height, SET_BOUNDS);
    }

    @Override
    public Rectangle getBoundsPrivate()
    {
        return new Rectangle(this.bounds);
    }

    @Override
    public void setOpacity(float opacity)
    {
        Browser.setWindowOpacity(this.element, opacity);
    }

    // What means nothing here

    @Override
    public void setMenuBar(MenuBar mb)
    {
    }

    @Override
    public void setResizable(boolean resizeable)
    {
    }

    @Override
    public void emulateActivation(boolean activate)
    {
    }

    @Override
    public void updateMinimumSize()
    {
    }

    @Override
    public void updateIconImages()
    {
    }

    @Override
    public void setOpaque(boolean isOpaque)
    {
    }

    @Override
    public void updateWindow()
    {
    }

    @Override
    public void repositionSecurityWarning()
    {
    }

    @Override
    public void beginValidate()
    {
    }

    @Override
    public void endValidate()
    {
    }

    @Override
    public void beginLayout()
    {
    }

    @Override
    public void endLayout()
    {
    }

    @Override
    public boolean isObscured()
    {
        return false;
    }

    @Override
    public boolean canDetermineObscurity()
    {
        return false;
    }

    @Override
    public void setEnabled(boolean e)
    {
    }

    @Override
    public Dimension getPreferredSize()
    {
        return this.bounds.getSize();
    }

    @Override
    public Dimension getMinimumSize()
    {
        return this.bounds.getSize();
    }

    @Override
    public void setForeground(Color c)
    {
    }

    @Override
    public void setBackground(Color c)
    {
    }

    @Override
    public void setFont(Font f)
    {
    }

    @Override
    public boolean handlesWheelScrolling()
    {
        return false;
    }

    @Override
    public void createBuffers(int numBuffers, BufferCapabilities caps)
    {
    }

    @Override
    public Image getBackBuffer()
    {
        return null;
    }

    @Override
    public void flip(int x1, int y1, int x2, int y2, BufferCapabilities.FlipContents flipAction)
    {
    }

    @Override
    public void destroyBuffers()
    {
    }

    @Override
    public void reparent(ContainerPeer newContainer)
    {
    }

    @Override
    public boolean isReparentSupported()
    {
        return false;
    }

    @Override
    public void layout()
    {
    }

    @Override
    public void applyShape(Region shape)
    {
    }

    @Override
    public void setZOrder(ComponentPeer above)
    {
    }

    @Override
    public boolean updateGraphicsData(GraphicsConfiguration gc)
    {
        return false;
    }

    private static final int TITLE_BAR_HEIGHT = 30;
    /** Farther, a press then a release is no click */
    private static final int CLICK_TOLERANCE = 4;
    private static final int TOUCH_TOLERANCE = 12;
    private static final int BUTTONS = InputEvent.BUTTON1_DOWN_MASK | InputEvent.BUTTON2_DOWN_MASK | InputEvent.BUTTON3_DOWN_MASK;

    /** From the lowest to the highest */
    private static final List<CanvasWindowPeer> WINDOWS = new ArrayList<CanvasWindowPeer>();
    private static Window grabbed;
    private static double lastScale = CanvasToolkit.getScale();

    // The mouse, on the page
    private static CanvasWindowPeer mousePeer;
    private static int mouseX;
    private static int mouseY;
    private static int pressX;
    private static int pressY;
    private static int lastButton;
    private static long lastPressTime;
    private static int clickCount;
    private static boolean isClick;
    private static int clickTolerance;

    private final Window target;
    private final JSObject element;
    private final CanvasSurface surface;
    private final RepaintArea paintArea = new RepaintArea();
    /** Height of the title bar */
    private final int top;
    private Rectangle bounds;
    private double scaleX = 1;
    private double scaleY = 1;
    private int state;
    private Rectangle normalBounds;
    private Rectangle maximizedBounds;
    private boolean isShown;
    private int layer;
    private Dialog blocker;
    private Cursor shownCursor;
    private double wheelRest;
}
